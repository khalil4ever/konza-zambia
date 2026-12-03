import * as admin from "firebase-admin";
import { onDocumentCreated, onDocumentUpdated } from "firebase-functions/v2/firestore";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import * as logger from "firebase-functions/logger";

admin.initializeApp();
const db = admin.firestore();

const DEFAULT_COMMISSION_RATE = 0.12;
const DEFAULT_BAD_RATING_SUSPEND_THRESHOLD = 3;

interface PlatformConfig {
  commissionRate: number;
  autoSuspendBadRatingCount: number;
}

async function getPlatformConfig(): Promise<PlatformConfig> {
  const snap = await db.doc("config/platform").get();
  const data = snap.data();
  const rawRate = typeof data?.commissionRate === "number" ? data.commissionRate : DEFAULT_COMMISSION_RATE;
  const clampedRate = Math.max(0, Math.min(0.30, rawRate));
  const threshold =
    typeof data?.autoSuspendBadRatingCount === "number"
      ? data.autoSuspendBadRatingCount
      : DEFAULT_BAD_RATING_SUSPEND_THRESHOLD;

  return {
    commissionRate: clampedRate,
    autoSuspendBadRatingCount: Math.max(2, threshold),
  };
}

function calculateCommissionBreakdown(grossAmountZmw: number, commissionRate: number) {
  const safeGross = Math.max(0, Math.round(grossAmountZmw));
  const commissionAmountZmw = Math.round(safeGross * commissionRate);
  const workerPayoutZmw = safeGross - commissionAmountZmw;
  return {
    grossAmountZmw: safeGross,
    commissionRate,
    commissionAmountZmw,
    workerPayoutZmw,
  };
}

async function sendPushToUser(
  userId: string,
  title: string,
  body: string,
  data: Record<string, string>
): Promise<void> {
  const userSnap = await db.doc(`users/${userId}`).get();
  const fcmToken = userSnap.data()?.fcmToken as string | undefined;
  if (!fcmToken) {
    return;
  }

  try {
    await admin.messaging().send({
      token: fcmToken,
      notification: { title, body },
      data,
      android: {
        priority: "high",
        notification: {
          channelId: "konza_job_updates",
          color: "#14532D",
        },
      },
    });
  } catch (err) {
    logger.warn("Failed to send FCM notification", { userId, err });
  }
}

/**
 * Triggered when a new job request is created.
 * Notifies either the selected verified worker or nearby available verified workers.
 */
export const onJobCreated = onDocumentCreated("jobs/{jobId}", async (event) => {
  const job = event.data?.data();
  const jobId = event.params.jobId;
  if (!job) return;

  const category = String(job.category || "Service");
  const areaName = String(job.areaName || "Lusaka");

  if (job.workerId) {
    await sendPushToUser(
      String(job.workerId),
      `New ${category} request in ${areaName}`,
      `${job.customerName || "A customer"} needs help: ${String(job.description || "").slice(0, 80)}`,
      { type: "JOB_REQUEST", jobId }
    );
    return;
  }

  // Broadcast to verified, available workers matching the trade and area
  const matchingWorkers = await db
    .collection("workers")
    .where("verificationStatus", "==", "VERIFIED")
    .where("isAvailable", "==", true)
    .where("trades", "array-contains", category)
    .limit(15)
    .get();

  const notifications = matchingWorkers.docs
    .filter((doc) => {
      const areas = (doc.data().workingAreaIds as string[] | undefined) || [];
      return areas.length === 0 || areas.includes(String(job.areaId || ""));
    })
    .map((doc) =>
      sendPushToUser(
        doc.id,
        `Nearest ${category} needed in ${areaName}`,
        "Tap to accept this job request first.",
        { type: "JOB_BROADCAST", jobId }
      )
    );

  await Promise.all(notifications);
});

/**
 * Triggered on job status transitions:
 * 1. Sends real-time FCM push notifications to customer or worker.
 * 2. When status transitions to DONE or PAID, calculates and persists authoritative
 *    commission and worker payout figures using the configurable platform rate.
 * 3. When status transitions to PAID, increments worker completed job counter and logs payout record.
 */
export const onJobUpdated = onDocumentUpdated("jobs/{jobId}", async (event) => {
  const before = event.data?.before.data();
  const after = event.data?.after.data();
  const jobId = event.params.jobId;
  if (!before || !after) return;

  const prevStatus = String(before.status || "");
  const nextStatus = String(after.status || "");
  if (prevStatus === nextStatus) return;

  const customerId = String(after.customerId || "");
  const workerId = after.workerId ? String(after.workerId) : null;
  const workerName = String(after.workerName || "Your Konza pro");

  // Authoritative commission calculation when worker marks DONE or customer completes PAID
  if (nextStatus === "DONE" || nextStatus === "PAID") {
    const config = await getPlatformConfig();
    const amount = Number(after.finalPriceZmw || after.estimatedPriceZmw || 0);
    const breakdown = calculateCommissionBreakdown(amount, config.commissionRate);

    const updates: Record<string, unknown> = {
      commissionRate: breakdown.commissionRate,
      commissionAmountZmw: breakdown.commissionAmountZmw,
      workerPayoutZmw: breakdown.workerPayoutZmw,
      updatedAt: Date.now(),
    };

    if (nextStatus === "PAID" && prevStatus !== "PAID") {
      updates.payoutStatus = "PAID_OUT";
      updates.paidAt = after.paidAt || Date.now();

      await db.runTransaction(async (tx) => {
        tx.update(event.data!.after.ref, updates);

        if (workerId) {
          const workerRef = db.doc(`workers/${workerId}`);
          tx.update(workerRef, {
            jobsCompleted: admin.firestore.FieldValue.increment(1),
          });

          const payoutRef = db.collection("payouts").doc();
          tx.set(payoutRef, {
            id: payoutRef.id,
            jobId,
            workerId,
            grossAmountZmw: breakdown.grossAmountZmw,
            commissionRate: breakdown.commissionRate,
            commissionAmountZmw: breakdown.commissionAmountZmw,
            workerPayoutZmw: breakdown.workerPayoutZmw,
            paymentMethod: after.paymentMethod || "AIRTEL_MONEY",
            paymentReference: after.paymentReference || "",
            status: "COMPLETED",
            createdAt: Date.now(),
          });
        }
      });
    } else {
      await event.data!.after.ref.update(updates);
    }
  }

  // Send status change FCM notifications
  switch (nextStatus) {
    case "ACCEPTED":
      await sendPushToUser(
        customerId,
        `${workerName} accepted your job`,
        "Your verified worker is preparing to head over.",
        { type: "JOB_STATUS", status: nextStatus, jobId }
      );
      break;
    case "ON_THE_WAY":
      await sendPushToUser(
        customerId,
        `${workerName} is on the way`,
        "They are heading to your location now.",
        { type: "JOB_STATUS", status: nextStatus, jobId }
      );
      break;
    case "IN_PROGRESS":
      await sendPushToUser(
        customerId,
        "Work has started",
        `${workerName} has arrived and begun the job.`,
        { type: "JOB_STATUS", status: nextStatus, jobId }
      );
      break;
    case "DONE":
      await sendPushToUser(
        customerId,
        "Job done — please inspect and pay",
        `Confirm the fix before paying K${after.finalPriceZmw || after.estimatedPriceZmw}. Not fixed? You don't pay.`,
        { type: "JOB_STATUS", status: nextStatus, jobId }
      );
      break;
    case "PAID":
      if (workerId) {
        const payout = Number(after.workerPayoutZmw || 0);
        await sendPushToUser(
          workerId,
          "Payment received!",
          `Customer confirmed the job. K${payout} is scheduled to your mobile money account.`,
          { type: "PAYOUT_CONFIRMED", status: nextStatus, jobId }
        );
      }
      break;
    case "DISPUTED":
      if (workerId) {
        await sendPushToUser(
          workerId,
          "Job under review",
          "A dispute was opened for this job. Konza support will contact both parties.",
          { type: "JOB_DISPUTED", status: nextStatus, jobId }
        );
      }
      break;
  }
});

/**
 * Triggered when a customer submits a review.
 * Recalculates worker average rating and automatically suspends the worker
 * after repeated poor ratings (<= 2 stars).
 */
export const onReviewCreated = onDocumentCreated("reviews/{reviewId}", async (event) => {
  const review = event.data?.data();
  if (!review || !review.workerId) return;

  const workerId = String(review.workerId);
  const rating = Number(review.rating || 5);
  const config = await getPlatformConfig();

  const workerRef = db.doc(`workers/${workerId}`);

  await db.runTransaction(async (tx) => {
    const workerSnap = await tx.get(workerRef);
    if (!workerSnap.exists) return;

    const data = workerSnap.data()!;
    const currentCount = Number(data.ratingCount || 0);
    const currentAvg = Number(data.ratingAverage || 0);
    const currentLowCount = Number(data.lowRatingCount || 0);

    const newCount = currentCount + 1;
    const newAvg = Number((((currentAvg * currentCount) + rating) / newCount).toFixed(2));
    const newLowCount = rating <= 2 ? currentLowCount + 1 : currentLowCount;

    const updates: Record<string, unknown> = {
      ratingCount: newCount,
      ratingAverage: newAvg,
      lowRatingCount: newLowCount,
    };

    if (newLowCount >= config.autoSuspendBadRatingCount && data.verificationStatus === "VERIFIED") {
      updates.verificationStatus = "SUSPENDED";
      updates.isAvailable = false;
      logger.warn("Auto-suspending worker due to repeated low ratings", { workerId, newLowCount });
    }

    tx.update(workerRef, updates);
  });
});

/**
 * Triggered when a worker's verification status changes (approved, rejected, suspended, banned).
 */
export const onWorkerStatusUpdated = onDocumentUpdated("workers/{workerId}", async (event) => {
  const before = event.data?.before.data();
  const after = event.data?.after.data();
  const workerId = event.params.workerId;
  if (!before || !after) return;

  if (before.verificationStatus === after.verificationStatus) return;

  const status = String(after.verificationStatus);
  const messages: Record<string, { title: string; body: string }> = {
    VERIFIED: {
      title: "You are Konza Verified!",
      body: "Your profile is now live to customers across Lusaka. Toggle Online to receive jobs.",
    },
    REJECTED: {
      title: "Verification update",
      body: "Your application could not be approved. Please contact Konza support on WhatsApp.",
    },
    SUSPENDED: {
      title: "Account temporarily suspended",
      body: "Your worker profile was paused due to quality or safety alerts. Contact support.",
    },
    BANNED: {
      title: "Account permanently disabled",
      body: "Your Konza worker account has been permanently removed.",
    },
  };

  const msg = messages[status];
  if (msg) {
    await sendPushToUser(workerId, msg.title, msg.body, { type: "WORKER_STATUS", status });
  }
});

/**
 * Callable function allowing an admin to confirm and calculate a payout preview
 * or trigger mobile money payout when a real aggregator (Lipila/Flutterwave/DPO) is connected.
 */
export const calculateJobSettlement = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }

  const grossAmountZmw = Number(request.data?.grossAmountZmw || 0);
  if (grossAmountZmw <= 0) {
    throw new HttpsError("invalid-argument", "grossAmountZmw must be greater than zero.");
  }

  const config = await getPlatformConfig();
  return calculateCommissionBreakdown(grossAmountZmw, config.commissionRate);
});
