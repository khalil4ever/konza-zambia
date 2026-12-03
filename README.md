# Konza — Trusted On-Demand Home Services for Zambia

**"Not fixed? You don't pay."**

Konza is a native Android marketplace connecting Lusaka homeowners with NRC-verified plumbers, electricians, mechanics, welders, and cleaners. Customers inspect completed work first and pay **after** the job is finished via Airtel Money or MTN MoMo.

---

## Key Features & Business Logic

- **Pay-After-Fix Enforcement**: Customers can never pay before a worker taps **Job Done**. Only after confirming the repair is fixed does mobile money payment unlock.
- **Pluggable Payment Layer (`PaymentProvider`)**: Ships with `ManualConfirmationPaymentProvider` for MVP manual mobile money confirmation (Airtel Money & MTN MoMo). Swap in Lipila, Flutterwave, or DPO Pay inside [`BindingsModule`](app/src/main/java/zm/konza/app/di/AppModule.kt) with zero UI or domain changes.
- **Configurable Commission (Default 12%)**: Platform commission is calculated both client-side for live transparent breakdowns and authoritatively in Cloud Functions (`firebase/functions/src/index.ts`), and can be adjusted live (0%–30%) in the Admin Console.
- **3 Role-Based Flows**:
  1. **Customer**: Phone + SMS OTP only (no password/email); name & address requested only on first job; Lusaka neighborhood picker; **"Send me the nearest"** quick dispatch; verified-only worker directory with past job photos & reviews; 6-step live status tracker (`Requested → Accepted → On the way → In progress → Done → Paid`); Airtel/MTN confirm & pay; 1–5 star rating; receipts; WhatsApp support.
  2. **Worker**: Full KYC registration (profile photo, Zambian NRC photo, trades, Lusaka areas, past job photos, Airtel/MTN payout number); status stays **Pending** until approved by Admin; availability toggle; job requests inbox (Accept/Decline); live status progression; earnings breakdown (gross, commission, net payout) & customer ratings.
  3. **Admin**: Role-protected ops console to inspect worker NRC & job photos, Approve/Reject/Ban workers, monitor all jobs & platform stats (jobs, gross revenue, commission earned), adjust commission %, and resolve disputes.
- **Trust & Safety**: Verified badges, isolated private `worker_kyc` collection for NRC documents, report worker / report customer, job disputes holding payouts, and automatic worker suspension after 3+ poor ratings (`≤ 2` stars).
- **Built for Zambia's Android Ecosystem**: `minSdk 24`, R8 code & resource shrinking, bundled lightweight Plus Jakarta Sans TTFs, on-device photo compression (`ImageCompressor`), 50 MB Firestore offline persistence + 40 MB Coil disk cache, and live offline connectivity banner.

---

## Project Structure

```text
konza/
├── app/
│   ├── build.gradle.kts
│   ├── google-services.json                 # Demo template — replace with your Firebase project config
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── res/                         # Adaptive icon, Splash screen, bundled Plus Jakarta Sans fonts
│       │   └── java/zm/konza/app/
│       │       ├── KonzaApplication.kt      # Hilt + Coil disk/memory caching
│       │       ├── MainActivity.kt          # SplashScreen, Dark Mode, OfflineBanner
│       │       ├── core/designsystem/       # Zambian Deep Green (#14532D) + Copper (#C2591A) theme & components
│       │       ├── core/util/               # CommissionCalculator, PhoneValidator (+260), ImageCompressor, NetworkMonitor, WhatsAppHelper
│       │       ├── core/messaging/          # KonzaFirebaseMessagingService (FCM)
│       │       ├── domain/model/            # All marketplace, job, payment, dispute & admin models
│       │       ├── domain/payment/          # PaymentProvider interface + ManualConfirmationPaymentProvider
│       │       ├── domain/repository/       # Clean repository contracts
│       │       ├── data/seed/               # Seeded Lusaka areas, verified & pending pros, jobs, reviews, disputes
│       │       ├── data/local/              # KonzaDemoStore, PreferencesManager (DataStore), FirebaseConfigHelper
│       │       ├── data/remote/             # Firestore DTO mappers
│       │       ├── data/repository/         # Hybrid live-Firebase + instant demo repositories
│       │       ├── di/                      # Hilt DI modules
│       │       └── ui/                      # Auth, Customer, Worker, Admin screens & Navigation Compose
│       └── test/java/zm/konza/app/          # Unit tests (commission, phone validation, payment & trust rules)
└── firebase/
    ├── firebase.json                        # Firestore, Storage, Functions & Emulator suite config
    ├── firestore.rules                      # Strict RBAC, PII/KYC isolation, job state machine rules
    ├── firestore.indexes.json               # Composite indexes for all queries
    ├── storage.rules                        # Protects worker NRC images & enforces 5 MB image limits
    └── functions/                           # TypeScript Cloud Functions (commission, FCM push, auto-suspend)
```

---

## Running Immediately (Zero-Setup Seeded Demo Mode)

The project includes a safe demo `app/google-services.json` (`project_id: konza-zambia-demo`) and seeded Lusaka data so the app launches alive immediately without configuring Firebase first:

1. Open `konza/` in Android Studio (Ladybug / Hedgehog or newer, JDK 17+) or build via CLI:
   ```bash
   ./gradlew assembleDebug
   ```
2. Install on an emulator or Android device (`minSdk 24+`).
3. On the sign-in screen, either:
   - Enter any Zambian mobile number (e.g., `0971 234 567`) and use demo SMS OTP `123456`, **or**
   - Tap **Customer**, **Worker**, or **Admin** under *Quick Demo Access* to test all 3 roles immediately.

---

## Connecting Your Live Firebase Project

When you are ready to run against production Firebase:

1. **Create a Firebase project** in [Firebase Console](https://console.firebase.google.com).
2. **Register Android apps** for `zm.konza.app` (release) and `zm.konza.app.debug` (debug), then download the real `google-services.json` and replace `app/google-services.json`.
   - `FirebaseConfigHelper` automatically detects a non-demo `project_id` and activates live Firebase Phone Auth, Firestore listeners, Firebase Storage uploads, and FCM.
3. **Enable Phone Authentication**: Firebase Console → Authentication → Sign-in method → **Phone** (add your app's SHA-1 & SHA-256 fingerprints in Project Settings).
4. **Enable Firestore (Standard Edition) & Storage** in Firebase Console.
5. **Deploy Security Rules, Indexes & Cloud Functions**:
   ```bash
   cd firebase
   firebase login
   firebase use --add <your-project-id>
   cd functions && npm install && npm run build && cd ..
   firebase deploy --only firestore:rules,firestore:indexes,storage:rules,functions
   ```
6. **Grant Admin Role** to your ops account in Firestore (`users/{uid}.role = "ADMIN"`) and optionally set custom claim `{ admin: true }` via Firebase Admin SDK.

---

## Building a Release APK / AAB

1. Generate a signing keystore (keep it out of version control):
   ```bash
   keytool -genkey -v -keystore konza-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias konza
   ```
2. Add a `signingConfigs.release` block to `app/build.gradle.kts` pointing to your keystore credentials (via `local.properties` or CI env vars).
3. Build the minified, resource-shrunk release APK or Play Store bundle:
   ```bash
   ./gradlew assembleRelease
   # or for Google Play:
   ./gradlew bundleRelease
   ```
   Output APK: `app/build/outputs/apk/release/app-release.apk`

---

## Running Tests

```bash
# Android unit tests
./gradlew testDebugUnitTest

# Cloud Functions TypeScript typecheck & build
cd firebase/functions && npm install && npm run build
```
