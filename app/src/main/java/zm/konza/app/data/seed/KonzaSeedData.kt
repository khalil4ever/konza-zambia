package zm.konza.app.data.seed

import zm.konza.app.domain.model.*

object KonzaSeedData {

    val lusakaAreas: List<LusakaArea> = listOf(
        LusakaArea("kabulonga", "Kabulonga", "Lusaka", "East"),
        LusakaArea("woodlands", "Woodlands", "Lusaka", "South-East"),
        LusakaArea("roma", "Roma", "Lusaka", "North"),
        LusakaArea("rhodes_park", "Rhodes Park", "Lusaka", "Central"),
        LusakaArea("ibex_hill", "Ibex Hill", "Lusaka", "East"),
        LusakaArea("longacres", "Longacres", "Lusaka", "Central"),
        LusakaArea("chilenje", "Chilenje", "Lusaka", "South"),
        LusakaArea("avondale", "Avondale", "Lusaka", "East"),
        LusakaArea("chalala", "Chalala", "Lusaka", "South"),
        LusakaArea("chelstone", "Chelstone", "Lusaka", "East"),
        LusakaArea("meanwood", "Meanwood Ibex", "Lusaka", "East"),
        LusakaArea("sunningdale", "Sunningdale", "Lusaka", "East"),
        LusakaArea("libala", "Libala", "Lusaka", "South"),
        LusakaArea("kalingalinga", "Kalingalinga", "Lusaka", "East"),
        LusakaArea("kamwala", "Kamwala", "Lusaka", "Central")
    )

    val demoCustomer = UserProfile(
        id = "cust_demo_01",
        phone = "+260971445566",
        name = "", // Intentionally blank until first job request per product spec!
        address = "",
        defaultAreaId = "kabulonga",
        role = UserRole.CUSTOMER,
        createdAt = System.currentTimeMillis() - 86_400_000L * 14
    )

    val demoWorkerUser = UserProfile(
        id = "worker_01",
        phone = "+260977234511",
        name = "Bwalya Mwansa",
        address = "Plot 14B, Kabulonga Road, Lusaka",
        defaultAreaId = "kabulonga",
        role = UserRole.WORKER,
        createdAt = System.currentTimeMillis() - 86_400_000L * 90
    )

    val demoAdminUser = UserProfile(
        id = "admin_01",
        phone = "+260971000200",
        name = "Chisomo Mbewe (Ops)",
        address = "Konza HQ, Rhodes Park, Lusaka",
        defaultAreaId = "rhodes_park",
        role = UserRole.ADMIN,
        createdAt = System.currentTimeMillis() - 86_400_000L * 180
    )

    val seedWorkers: List<WorkerProfile> = listOf(
        WorkerProfile(
            id = "worker_01",
            userId = "worker_01",
            name = "Bwalya Mwansa",
            phone = "+260977234511",
            photoUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300&q=75",
            nrcPhotoUrl = "https://images.unsplash.com/photo-1554224155-8d04cb21cd6c?w=600&q=75",
            trades = listOf(ServiceCategory.PLUMBER),
            workingAreaIds = listOf("kabulonga", "woodlands", "ibex_hill", "sunningdale", "rhodes_park"),
            pastJobPhotos = listOf(
                "https://images.unsplash.com/photo-1585704032915-c3400ca199e7?w=600&q=75",
                "https://images.unsplash.com/photo-1607472586893-edb57bdc0e39?w=600&q=75"
            ),
            startingPriceZmw = 200,
            bio = "9 years fixing solar geysers, booster pumps, leaking PPR pipes, and bathroom fittings across Kabulonga & Woodlands.",
            verificationStatus = WorkerVerificationStatus.VERIFIED,
            isAvailable = true,
            ratingAverage = 4.9,
            ratingCount = 64,
            jobsCompleted = 71,
            mobileMoneyProvider = PaymentMethod.AIRTEL_MONEY,
            mobileMoneyNumber = "+260977234511"
        ),
        WorkerProfile(
            id = "worker_02",
            userId = "worker_02",
            name = "Mutale Chanda",
            phone = "+260966812340",
            photoUrl = "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=300&q=75",
            nrcPhotoUrl = "https://images.unsplash.com/photo-1554224155-8d04cb21cd6c?w=600&q=75",
            trades = listOf(ServiceCategory.ELECTRICIAN),
            workingAreaIds = listOf("roma", "rhodes_park", "longacres", "kabulonga", "avondale"),
            pastJobPhotos = listOf(
                "https://images.unsplash.com/photo-1621905251189-08b45d6a269e?w=600&q=75",
                "https://images.unsplash.com/photo-1558618666-fcd25c85cd64?w=600&q=75"
            ),
            startingPriceZmw = 220,
            bio = "ERB-trained residential electrician. Inverter & solar backup changeovers, tripping DB boards, prepaid meter wiring, and security lights.",
            verificationStatus = WorkerVerificationStatus.VERIFIED,
            isAvailable = true,
            ratingAverage = 4.8,
            ratingCount = 52,
            jobsCompleted = 59,
            mobileMoneyProvider = PaymentMethod.MTN_MOMO,
            mobileMoneyNumber = "+260966812340"
        ),
        WorkerProfile(
            id = "worker_03",
            userId = "worker_03",
            name = "Kelvin Banda",
            phone = "+260978551290",
            photoUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=300&q=75",
            nrcPhotoUrl = "https://images.unsplash.com/photo-1554224155-8d04cb21cd6c?w=600&q=75",
            trades = listOf(ServiceCategory.MECHANIC),
            workingAreaIds = listOf("chilenje", "chalala", "woodlands", "libala", "kamwala", "kabulonga"),
            pastJobPhotos = listOf(
                "https://images.unsplash.com/photo-1619642751034-765dfdf7c58e?w=600&q=75",
                "https://images.unsplash.com/photo-1486262715619-67b85e0b08d3?w=600&q=75"
            ),
            startingPriceZmw = 280,
            bio = "Mobile diagnostic mechanic for Toyota, Honda, Nissan & Isuzu. Home car service, alternators, starter motors, and home standby generators.",
            verificationStatus = WorkerVerificationStatus.VERIFIED,
            isAvailable = true,
            ratingAverage = 4.7,
            ratingCount = 41,
            jobsCompleted = 46,
            mobileMoneyProvider = PaymentMethod.AIRTEL_MONEY,
            mobileMoneyNumber = "+260978551290"
        ),
        WorkerProfile(
            id = "worker_04",
            userId = "worker_04",
            name = "Patrick Lungu",
            phone = "+260965339012",
            photoUrl = "https://images.unsplash.com/photo-1519085360753-af0119f7cbe7?w=300&q=75",
            nrcPhotoUrl = "https://images.unsplash.com/photo-1554224155-8d04cb21cd6c?w=600&q=75",
            trades = listOf(ServiceCategory.WELDER),
            workingAreaIds = listOf("avondale", "chelstone", "meanwood", "ibex_hill", "kalingalinga"),
            pastJobPhotos = listOf(
                "https://images.unsplash.com/photo-1504328345606-18bbc8c9d7d1?w=600&q=75",
                "https://images.unsplash.com/photo-1513828583688-c52646db42da?w=600&q=75"
            ),
            startingPriceZmw = 320,
            bio = "Mobile inverter welding for sliding gates, gate rail repairs, burglar bars, carports, and JoJo tank stands. Neat finish guaranteed.",
            verificationStatus = WorkerVerificationStatus.VERIFIED,
            isAvailable = true,
            ratingAverage = 4.9,
            ratingCount = 33,
            jobsCompleted = 38,
            mobileMoneyProvider = PaymentMethod.MTN_MOMO,
            mobileMoneyNumber = "+260965339012"
        ),
        WorkerProfile(
            id = "worker_05",
            userId = "worker_05",
            name = "Grace Zulu",
            phone = "+260979440182",
            photoUrl = "https://images.unsplash.com/photo-1531123897727-8f129e1688ce?w=300&q=75",
            nrcPhotoUrl = "https://images.unsplash.com/photo-1554224155-8d04cb21cd6c?w=600&q=75",
            trades = listOf(ServiceCategory.CLEANER),
            workingAreaIds = listOf("kabulonga", "roma", "rhodes_park", "longacres", "woodlands", "ibex_hill"),
            pastJobPhotos = listOf(
                "https://images.unsplash.com/photo-1581578731548-c64695cc6952?w=600&q=75",
                "https://images.unsplash.com/photo-1527515637462-cff94eecc1ac?w=600&q=75"
            ),
            startingPriceZmw = 180,
            bio = "Thorough deep home cleaning, sofa steam wash, post-renovation cleanup, and move-in/move-out prep. Brings eco-safe supplies.",
            verificationStatus = WorkerVerificationStatus.VERIFIED,
            isAvailable = true,
            ratingAverage = 4.95,
            ratingCount = 87,
            jobsCompleted = 94,
            mobileMoneyProvider = PaymentMethod.AIRTEL_MONEY,
            mobileMoneyNumber = "+260979440182"
        ),
        WorkerProfile(
            id = "worker_06",
            userId = "worker_06",
            name = "Chileshe Phiri",
            phone = "+260976118822",
            photoUrl = "https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?w=300&q=75",
            nrcPhotoUrl = "https://images.unsplash.com/photo-1554224155-8d04cb21cd6c?w=600&q=75",
            trades = listOf(ServiceCategory.PLUMBER, ServiceCategory.ELECTRICIAN),
            workingAreaIds = listOf("chalala", "chilenje", "woodlands", "libala", "kabulonga"),
            pastJobPhotos = listOf(
                "https://images.unsplash.com/photo-1581092160607-ee22621dd758?w=600&q=75"
            ),
            startingPriceZmw = 190,
            bio = "Multi-skilled home technician covering borehole pump switches, geyser elements, toilet cisterns, and socket replacements.",
            verificationStatus = WorkerVerificationStatus.VERIFIED,
            isAvailable = true,
            ratingAverage = 4.6,
            ratingCount = 29,
            jobsCompleted = 31,
            mobileMoneyProvider = PaymentMethod.AIRTEL_MONEY,
            mobileMoneyNumber = "+260976118822"
        ),
        // Pending workers awaiting Admin approval (hidden from customers until verified!)
        WorkerProfile(
            id = "worker_pending_01",
            userId = "worker_pending_01",
            name = "Mwila Kapambwe",
            phone = "+260967883321",
            photoUrl = "https://images.unsplash.com/photo-1560250097-0b93528c311a?w=300&q=75",
            nrcPhotoUrl = "https://images.unsplash.com/photo-1589829085413-56de8ae18c73?w=600&q=75",
            trades = listOf(ServiceCategory.ELECTRICIAN),
            workingAreaIds = listOf("roma", "meanwood", "avondale"),
            pastJobPhotos = listOf(
                "https://images.unsplash.com/photo-1621905252507-b35492cc74b4?w=600&q=75"
            ),
            startingPriceZmw = 200,
            bio = "Solar inverter specialist with 5 years experience in Lusaka. Submitted NRC and trade certificate for Konza verification.",
            verificationStatus = WorkerVerificationStatus.PENDING,
            isAvailable = true,
            ratingAverage = 0.0,
            ratingCount = 0,
            jobsCompleted = 0,
            mobileMoneyProvider = PaymentMethod.MTN_MOMO,
            mobileMoneyNumber = "+260967883321"
        ),
        WorkerProfile(
            id = "worker_pending_02",
            userId = "worker_pending_02",
            name = "Thandiwe Nkhoma",
            phone = "+260974990011",
            photoUrl = "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=300&q=75",
            nrcPhotoUrl = "https://images.unsplash.com/photo-1589829085413-56de8ae18c73?w=600&q=75",
            trades = listOf(ServiceCategory.CLEANER),
            workingAreaIds = listOf("kabulonga", "ibex_hill", "sunningdale"),
            pastJobPhotos = listOf(
                "https://images.unsplash.com/photo-1581578731548-c64695cc6952?w=600&q=75"
            ),
            startingPriceZmw = 160,
            bio = "Experienced residential cleaner offering weekly and deep cleans in East Lusaka.",
            verificationStatus = WorkerVerificationStatus.PENDING,
            isAvailable = true,
            ratingAverage = 0.0,
            ratingCount = 0,
            jobsCompleted = 0,
            mobileMoneyProvider = PaymentMethod.AIRTEL_MONEY,
            mobileMoneyNumber = "+260974990011"
        )
    )

    val seedReviews: List<Review> = listOf(
        Review(
            id = "rev_01",
            jobId = "job_hist_01",
            workerId = "worker_01",
            customerId = "cust_other_01",
            customerName = "Lombe S.",
            rating = 5,
            comment = "Bwalya fixed our burst geyser pipe within 45 minutes and cleaned up after. Paid via Airtel Money right after testing hot water!",
            createdAt = System.currentTimeMillis() - 86_400_000L * 2
        ),
        Review(
            id = "rev_02",
            jobId = "job_hist_02",
            workerId = "worker_01",
            customerId = "cust_other_02",
            customerName = "Mulenga K.",
            rating = 5,
            comment = "Very punctual and honest about spare part prices. Highly recommend in Kabulonga.",
            createdAt = System.currentTimeMillis() - 86_400_000L * 6
        ),
        Review(
            id = "rev_03",
            jobId = "job_hist_03",
            workerId = "worker_02",
            customerId = "cust_other_03",
            customerName = "Chipo M.",
            rating = 5,
            comment = "Sorted our ZESCO / inverter changeover switch neatly. Everything labelled and tested.",
            createdAt = System.currentTimeMillis() - 86_400_000L * 4
        ),
        Review(
            id = "rev_04",
            jobId = "job_hist_04",
            workerId = "worker_05",
            customerId = "cust_other_04",
            customerName = "Natasha B.",
            rating = 5,
            comment = "Grace left our 3-bedroom house spotless before our guests arrived.",
            createdAt = System.currentTimeMillis() - 86_400_000L * 3
        )
    )

    val seedJobs: List<Job> = listOf(
        // Completed & paid job with receipt for customer history & worker earnings
        Job(
            id = "job_seed_paid_01",
            customerId = "cust_demo_01",
            customerName = "Mwangala Zulu",
            customerPhone = "+260971445566",
            customerAddress = "House 18, Leopards Hill Road, Kabulonga",
            workerId = "worker_01",
            workerName = "Bwalya Mwansa",
            workerPhone = "+260977234511",
            workerPhotoUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300&q=75",
            category = ServiceCategory.PLUMBER,
            areaId = "kabulonga",
            areaName = "Kabulonga",
            description = "Kitchen sink mixer tap leaking heavily under the counter and low water pressure.",
            status = JobStatus.PAID,
            estimatedPriceZmw = 350,
            finalPriceZmw = 350,
            commissionRate = 0.12,
            commissionAmountZmw = 42,
            workerPayoutZmw = 308,
            paymentMethod = PaymentMethod.AIRTEL_MONEY,
            paymentReference = "KNZ-AIR-904821",
            paymentStatus = PaymentStatus.PAID,
            payoutStatus = PayoutStatus.PAID_OUT,
            customerRating = 5,
            customerReview = "Arrived in 25 mins, replaced the flex hose and sealed the trap properly.",
            createdAt = System.currentTimeMillis() - 86_400_000L * 5,
            updatedAt = System.currentTimeMillis() - 86_400_000L * 5 + 5_400_000L,
            completedAt = System.currentTimeMillis() - 86_400_000L * 5 + 4_800_000L,
            paidAt = System.currentTimeMillis() - 86_400_000L * 5 + 5_400_000L
        ),
        // Second paid job for worker earnings richness
        Job(
            id = "job_seed_paid_02",
            customerId = "cust_other_02",
            customerName = "Mulenga K.",
            customerPhone = "+260966123987",
            customerAddress = "Plot 9, Twin Palm Road, Ibex Hill",
            workerId = "worker_01",
            workerName = "Bwalya Mwansa",
            workerPhone = "+260977234511",
            workerPhotoUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300&q=75",
            category = ServiceCategory.PLUMBER,
            areaId = "ibex_hill",
            areaName = "Ibex Hill",
            description = "Install new pressure booster pump on JoJo water tank.",
            status = JobStatus.PAID,
            estimatedPriceZmw = 600,
            finalPriceZmw = 600,
            commissionRate = 0.12,
            commissionAmountZmw = 72,
            workerPayoutZmw = 528,
            paymentMethod = PaymentMethod.MTN_MOMO,
            paymentReference = "KNZ-MTN-558210",
            paymentStatus = PaymentStatus.PAID,
            payoutStatus = PayoutStatus.PAID_OUT,
            customerRating = 5,
            customerReview = "Clean pipework and strong shower pressure now.",
            createdAt = System.currentTimeMillis() - 86_400_000L * 2,
            updatedAt = System.currentTimeMillis() - 86_400_000L * 2 + 7_200_000L,
            completedAt = System.currentTimeMillis() - 86_400_000L * 2 + 6_900_000L,
            paidAt = System.currentTimeMillis() - 86_400_000L * 2 + 7_200_000L
        ),
        // Open broadcast request ready in Worker Inbox
        Job(
            id = "job_seed_open_01",
            customerId = "cust_other_05",
            customerName = "Chilufya Mulenga",
            customerPhone = "+260977654321",
            customerAddress = "Flat 4, Addis Ababa Drive, Rhodes Park",
            workerId = null,
            category = ServiceCategory.PLUMBER,
            areaId = "rhodes_park",
            areaName = "Rhodes Park",
            description = "Master bathroom toilet cistern keeps running water nonstop after flushing.",
            isNearestDispatch = true,
            status = JobStatus.REQUESTED,
            estimatedPriceZmw = 250,
            commissionRate = 0.12,
            createdAt = System.currentTimeMillis() - 900_000L,
            updatedAt = System.currentTimeMillis() - 900_000L
        ),
        // Active DONE job waiting for customer confirmation & payment
        Job(
            id = "job_seed_done_01",
            customerId = "cust_demo_01",
            customerName = "Mwangala Zulu",
            customerPhone = "+260971445566",
            customerAddress = "House 18, Leopards Hill Road, Kabulonga",
            workerId = "worker_02",
            workerName = "Mutale Chanda",
            workerPhone = "+260966812340",
            workerPhotoUrl = "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=300&q=75",
            category = ServiceCategory.ELECTRICIAN,
            areaId = "kabulonga",
            areaName = "Kabulonga",
            description = "Living room wall socket sparking and main breaker trips when kettle is plugged in.",
            status = JobStatus.DONE,
            estimatedPriceZmw = 300,
            finalPriceZmw = 300,
            commissionRate = 0.12,
            commissionAmountZmw = 36,
            workerPayoutZmw = 264,
            paymentStatus = PaymentStatus.UNPAID,
            payoutStatus = PayoutStatus.PENDING,
            createdAt = System.currentTimeMillis() - 5_400_000L,
            updatedAt = System.currentTimeMillis() - 300_000L,
            completedAt = System.currentTimeMillis() - 300_000L
        )
    )

    val seedDisputes: List<Dispute> = listOf(
        Dispute(
            id = "disp_01",
            jobId = "job_hist_99",
            jobSummary = "Welder • Sliding gate rail alignment in Chalala (K 450)",
            raisedByUserId = "cust_other_09",
            raisedByName = "Kalumba N.",
            raisedByRole = UserRole.CUSTOMER,
            againstUserId = "worker_04",
            againstName = "Patrick Lungu",
            reason = "Work incomplete / gate still catches",
            details = "Gate slides better than before, but the bottom stopper was not welded back on. Requesting a quick touch-up before final release.",
            status = DisputeStatus.OPEN,
            createdAt = System.currentTimeMillis() - 86_400_000L
        )
    )
}
