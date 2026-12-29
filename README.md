# FeliApp

Production **Android retail management application** synchronized in real time with [FeliApp POS](https://github.com/aletorres73/FeliAppPos) and Firebase. Built to manage inventory, urgent restock alerts, suppliers, cashflow, customer credit accounts, and promotional flyers on the go.

## Key Features
- **Real-Time Inventory & Restock Alerts:** Live stock visibility by unit or weight synced with the counter POS, flagging urgent restocks based on sales turnover.
- **Cashflow & Suppliers:** Daily cashflow tracking, purchase records, and supplier management.
- **Customer Credit Accounts:** Running customer balances, payment tracking, and shareable summaries.
- **Promotions & Flyers:** Manage store promotions and generate ready-to-share promotional graphics.

## Tech Stack
- **Mobile & UI:** Kotlin, Jetpack Compose, Material 3, Android SDK, Coroutines
- **Cloud & Persistence:** Firebase (Auth, Cloud Firestore, Cloud Storage) synced in real time with the web POS (`FeliAppPos`)
- **Testing:** Unit test suite (9 test files)

## Local Setup
1. Clone the repository and open it in Android Studio.
2. Place your Firebase Android config file at `app/google-services.json` (excluded from version control via `.gitignore`).
3. Build and run via Android Studio or `./gradlew assembleDebug`.
