# 🛡️ Secure Wallet: Privacy-First Expense Tracker

**Secure Wallet** is an offline-first, zero-cloud, and privacy-preserving personal finance assistant for Android. It monitors transaction alerts, categorizes expenses, monitors budgets, and features a local AI Chat Assistant—all operating 100% on-device.

---

## 🎯 The Motive (Mera Motive Kya Tha?)
Major fintech and expense tracking apps upload your financial data, bank account details, and SMS logs to the cloud for analytics. This poses a major privacy risk. 

**Mera motive yeh tha ki main ek aisa fully secure app banau jo:**
1. Aapki financial privacy ko 100% safe rakhe.
2. Kisi bhi cloud server ya internet connection ke bina kaam kare (Zero-Cloud architecture).
3. On-device AI use karke transactions detect aur categorize kare.
4. Database ko device par hi highly encrypt karke rakhe taaki koi use chura na sake.

---

## ✨ Features (Kya Kya Features Hain?)
*   **Automatic SMS Tracking:** Device par SMS receiver laga hai jo naye transaction messages ko live read karta hai.
*   **Historical SMS Sync:** Ek click me pichle 7 dino ke purane SMS scan karne ki convenience.
*   **Hybrid Category Predictor:** 
    *   Exact historical merchant matching.
    *   Keyword-based heuristics.
    *   **Naive Bayes Classifier:** Jo dynamically phone par hi train hota hai aapke previous expenses ke hisab se aur correct category guess karta hai.
*   **Secure SQLite DB (SQLCipher):** Database completely encrypted hai using military-grade security.
*   **Offline AI Chat Assistant:** Ek aisi offline chat system jo natural language queries ko locally query aggregates (SUM/COUNT) me convert karke answers deti hai.

---

## 🛠️ Developer's Journey: Kaise Kaise Banaya?

### Step 1: Base Architecture & Clean Design
Mainly model-view-viewmodel (MVVM) aur Clean Architecture use kiya taaki code maintainable rahe. Hilt DI setup kiya databases and usecases inject karne ke liye.

### Step 2: SMS Receiver & Scanner Logic
Android system standard SMS notification broadcast karta hai. Humne use capture karne ke liye BroadcastReceiver aur background scanner services banaye.

### Step 3: Local NLP Model
Naive Bayes classifier likha jo machine learning background ke bina, purely standard mathematical formulas use karke on-device predictions karta hai.

### Step 4: Database Encryption
Zetetic SQLCipher library integrate ki taaki Room database ka local sqlite file open source readers se directly read na kiya ja sake.

---

## 🚧 Problems Encountered & How We Solved Them (Ayi Huyi Problems Aur Unke Solutions)

Mera is app ko banane ka safar challenges se bhara tha. Yeh hain major problems jo ayi aur unhe humne kaise solve kiya:

### 1. SMS Alerts Not Intercepting / Missing Parser Keywords
*   **Problem:** Bahut saare bank alerts extract nahi ho rahe the. Bank messages me "debited" ya "spent" ki jagah "used for Rs. 50" ya "transaction of Rs. 100" jaise phrases likhe hote the, jinhe purana filter reject kar deta tha.
*   **Solution:** Humne `SmsParser` me debit keywords badhaye aur `"debit"`, `"transaction"`, `"used"`, aur `"payment"` jaise aur generic patterns add kiye.

### 2. Merchant Matching Fails at the End of SMS
*   **Problem:** Custom bank SMS templates me merchant ka naam aksar message ke end me hota tha bina kisi period (.) ke (e.g. "spent Rs. 500 at SWIGGY"). Regex patterns isko parse nahi kar paa rahe the kyunki wo string termination check nahi karte the.
*   **Solution:** Regex me end-of-string character matching (`$`) configure kiya taaki merchant word direct boundary ya string ke end me bhi pakda ja sake.

### 3. Duplicate Transaction Entries (Sync Issue)
*   **Problem:** Live SMS capture ke time time-stamp current systems se generate ho raha tha (`Instant.now()`), lekin jab scanner chalte the toh wo original carrier date se signature match karte the. Is mismatch ke karan unique signatures differ karte the aur sync karne par duplicates ban jate the.
*   **Solution:** Live `SmsReceiver` me humne `messages.firstOrNull()?.timestampMillis` extract karna shuru kiya. Isse receiver aur sync scanner ke timestamps match ho gaye aur duplicates aana band ho gaye.

### 4. BroadcastReceiver Crash / Null Intent Handling
*   **Problem:** SMS broad-cast parse karte waqt null/empty bundle alerts ki wajah se NullPointerException ke chances the.
*   **Solution:** `SmsReceiver` background job launch hote hi `messages.isNullOrEmpty()` validation checks lagaye taaki safely exit ho sake.

---

## 📦 How to Download & Install (Kaise Download Aur Install Karein?)

### Prerequisite
*   Android Phone (Android 8.0 / API 26 or higher).

### Steps:
1. **APK File Download Karein:**
   Computer me generated APK file ko search karein yahan:
   `app/build/outputs/apk/debug/app-debug.apk`
2. **Phone me Transfer Karein:**
   *   USB Cable se phone connect karein aur setting me **File Transfer (MTP)** select karke APK ko **Downloads** folder me paste kar dein.
   *   Ya phir Chrome/Drive par upload karke, ya WhatsApp Web/Telegram Web ke "Message Yourself" section me send karke phone me download kar lein.
3. **Install Karein:**
   *   Phone par Files manager open karein aur APK par click karke installation start karein.
   *   Agar Android security options aate hain, toh "Allow Installation from Unknown Sources" option ko turn on kar dein.
4. **Permissions:**
   *   App open karke **Sync SMS** par click karein aur prompt aane par **SMS permissions** grant karein.

---

## 💻 How to Run & Build on PC (Agar Source Code Edit Karna Hai)

1. **Android Studio** open karein aur repository path select karein.
2. Sync/Download external dependencies (Room, SQLCipher, Dagger-Hilt, Jetpack Navigation 3).
3. **Run or Test locally:**
   *   Terminal / Command Line me build create karne ke liye:
       ```bash
       gradlew assembleDebug
       ```
   *   Unit tests check karne ke liye:
       ```bash
       gradlew test
       ```

---

🛡️ *Your transactions stay on your device. Always.*
