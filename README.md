# AI Master 100 — Multi-Agent AI Android App

**AI Master 100** একটি আধুনিক Kotlin + Jetpack Compose + Material 3 Android অ্যাপ, যেখানে **১০০টি বিশেষায়িত AI সহকারী** একই সিস্টেমের মধ্যে আলাদা নাম, ভূমিকা, আইকন, System Prompt, মডেল ও সেটিংস নিয়ে কাজ করে।

---

## প্রধান ফিচারসমূহ
- **Master AI Orchestrator (`Auto Mode`)**: আপনার নির্দেশ বুঝে, উপযুক্ত ১–৫টি সক্রিয় AI নির্বাচন করে, পরিকল্পনা দেখায়, এবং কাজ শেষে ফলাফল যাচাই ও একত্র করে।
- **১০০টি বিশেষায়িত AI সহকারী (`Manual Mode`)**: ৯টি বিভাগে সাজানো (#1 Master AI থেকে #100 Final Inspector)। প্রতিটি AI চালু/বন্ধ, এডিট, ও সরাসরি চ্যাট করা যায়।
- **Coding Mode ও Project Workspace**: একাধিক ফাইল জেনারেট (`// FILE: path`), **Static Debug Review ও সংশোধন লুপ** (Max Retries Settings থেকে নির্ধারণযোগ্য), ZIP প্রজেক্ট ইমপোর্ট/এক্সপোর্ট, কোড এডিট, আগের ভার্সনের ব্যাকআপ ও ডিফ (Diff) দেখা, এবং Revert।
- **ছবি, ভয়েস ও ফাইল সাপোর্ট**: Photo Picker (ছবি বিশ্লেষণ), SAF (PDF, TXT, CSV, ZIP, Code), Nano Banana 2.1 ইমেজ স্টুডিও, Android `SpeechRecognizer` ও `TextToSpeech`।
- **কেন্দ্রীয় Settings Menu**: অ্যাপের নাম পরিবর্তন, বাংলা/ইংরেজি ভাষা, Dark/Light/System থিম, মডেল নির্বাচন, টোকেন সীমা, আলাদা Memory ব্যবস্থাপনা, এবং JSON Backup & Restore।

---

## নিরাপত্তা ও API Setup (Firebase AI Logic)
এই অ্যাপটিতে **কোনো hardcoded API Key নেই**। সব Gemini কল নিরাপদভাবে **Firebase AI Logic (`Firebase.ai`) + Firebase App Check** এর মাধ্যমে চলে।

- **কোনো `GEMINI_API_KEY` সেট করার প্রয়োজন নেই**।
- AI Studio-তে অ্যাপটি রান করলে `google-services.json` এবং App Check ডিবাগ টোকেন স্বয়ংক্রিয়ভাবে কাজ করে।
- **ইমেজ জেনারেশন (Nano Banana 2.1)**: এর জন্য আপনার Firebase প্রজেক্টে **Blaze plan** চালু থাকতে হবে।

---

## Android Studio-তে প্রজেক্ট খোলা ও APK তৈরি করা
1. AI Studio থেকে প্রজেক্টটি **Export ZIP** বা **GitHub Push** করুন।
2. Android Studio (Ladybug বা নতুন ভার্সন) খুলে **Open** নির্বাচন করে প্রজেক্ট ফোল্ডারটি সিলেক্ট করুন।
3. Gradle Sync শেষ হলে:
   - টেস্ট করার জন্য: **Run ▶**
   - APK তৈরি করার জন্য: **Build → Build Bundle(s) / APK(s) → Build APK(s)**
   - অথবা টার্মিনালে: `./gradlew assembleDebug`

> **গুরুত্বপূর্ণ সততার নোট:** এই অ্যাপটির ভেতরে কোনো অন-ডিভাইস Gradle/APK কম্পাইলার বা ইউনিট টেস্ট রানার নেই। তাই Coding Mode-এর যাচাই ধাপটি **স্ট্যাটিক রিভিউ** হিসেবে কাজ করে; বাস্তবে APK তৈরি বা রানটাইম টেস্ট করার জন্য Android Studio বা GitHub Actions ব্যবহার করতে হবে।

---

## নতুন AI Agent যোগ বা পরিবর্তন করার উপায়
- **অ্যাপের ভেতর থেকে**: `Agents` ট্যাবে গিয়ে যেকোনো AI-এর **Settings (⚙)** আইকনে ট্যাপ করে নাম, আইকন, ভূমিকা, System Prompt, মডেল, Priority, Timeout ও Max Retries পরিবর্তন করুন। সবকিছু Room Database-এ সংরক্ষিত থাকে।
- **কোডে নতুন AI যোগ করতে**:
  - `app/src/main/java/com/example/data/agents/CoreAndDevAgents.kt` অথবা `CreativeAndBizAgents.kt` ফাইলে একটি নতুন `AiAgentConfig(...)` এন্ট্রি যোগ করুন (ইউনিক `id` দিয়ে)।
  - `AppDatabase.ensureSeeded()` পরবর্তী চালুতে স্বয়ংক্রিয়ভাবে নতুন এন্ট্রিটি Room DB-তে যুক্ত করে নেবে।

---

## Android ফোন থেকে প্রজেক্ট পরিচালনা ও সেটআপ গাইড
কম্পিউটার না থাকলেও Android ফোন থেকেই আপনি এটি পরিচালনা করতে পারবেন:
1. **ব্যবহার ও কাস্টমাইজেশন**: AI Studio-র ব্রাউজার প্রিভিউ অথবা ইনস্টল করা APK থেকে সরাসরি ১০০টি AI এডিট, চ্যাট, ZIP প্রজেক্ট আপলোড/এক্সপোর্ট ও JSON ব্যাকআপ রাখতে পারবেন।
2. **কোড পরিবর্তন ও সংরক্ষণ**: ব্রাউজারে AI Studio-র **Code Editor** খুলে ফাইল পরিবর্তন করা যাবে, অথবা প্রজেক্টটি **GitHub**-এ পুশ করে মোবাইল ব্রাউজার বা **GitHub Mobile** অ্যাপে ম্যানেজ করতে পারবেন।
3. **ফোন থেকেই APK তৈরি (GitHub Actions)**: প্রজেক্টটি GitHub-এ পুশ করে একটি `.github/workflows/android.yml` ফাইল যোগ করলে প্রতিটি পুশে GitHub ক্লাউড সার্ভার স্বয়ংক্রিয়ভাবে Debug APK তৈরি করে দেবে, যা আপনি সরাসরি ফোনে ডাউনলোড ও ইনস্টল করতে পারবেন।

---

## Limitations / যেসব ফিচারে অতিরিক্ত পরিবেশ প্রয়োজন
- **On-device APK Compilation / Emulator Tests**: Android অ্যাপের ভেতর থেকে সরাসরি APK কম্পাইল বা JUnit রান করা সম্ভব নয়; এর জন্য Android Studio বা CI/CD সার্ভার প্রয়োজন।
- **Raw Audio/Video File Editing (FFmpeg / DSP)**: #79–#84 এজেন্টরা এখন কার্যকর গাইড, স্ক্রিপ্ট, সাবটাইটেল (SRT) ও প্ল্যান তৈরি করে; সরাসরি অডিও/ভিডিও ফাইল রেন্ডারিংয়ের জন্য আলাদা সার্ভার/FFmpeg ব্যাকএন্ড প্রয়োজন।
- **Nano Banana 2.1 Image Generation**: Firebase Blaze প্ল্যান প্রয়োজন হতে পারে।
