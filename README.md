<div align="center">

<img src="app/src/main/res/drawable/exam_icon_fg_1796794951282.jpg" alt="ExamPulse App Icon" width="110" style="border-radius: 24px;" />

# ExamPulse

**100% Offline Exam Routine Manager, Night-Before Reminder & Exam-Morning Alarm**  
*পরীক্ষার রুটিন ম্যানেজার — আগের রাতে নোটিফিকেশন এবং পরীক্ষার দিন সকালে এলার্ম (সম্পূর্ণ অফলাইন)*

<p>
  <a href="https://github.com/mahircce/ExamPulse/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20APK-2EA043?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
  </a>
  <a href="https://github.com/mahircce/ExamPulse/releases">
    <img src="https://img.shields.io/github/v/release/mahircce/ExamPulse?style=for-the-badge&color=6750A4&label=Version" alt="Latest Release" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
  <img src="https://img.shields.io/badge/Mode-100%25%20Offline-0F766E?style=flat-square" alt="100% Offline" />
  <img src="https://img.shields.io/badge/Language-%E0%A6%AC%E0%A6%BE%E0%A6%82%E0%A6%B2%E0%A6%BE%20%7C%20English-F59E0B?style=flat-square" alt="Bilingual Bangla and English" />
  <img src="https://img.shields.io/badge/OCR-ML%20Kit%20On--Device-4285F4?style=flat-square" alt="Offline ML Kit OCR" />
</p>

<p>
  <a href="#-download--install">Download APK</a> •
  <a href="#-screenshots">Screenshots</a> •
  <a href="#-features">Features</a> •
  <a href="#-how-it-works">How It Works</a> •
  <a href="#-tech-stack">Tech Stack</a> •
  <a href="#-build-from-source">Build</a> •
  <a href="#-developer">Developer</a>
</p>

</div>

---

## 📥 Download & Install

> **Latest Android APK:**  
> 👉 [**Download ExamPulse APK from GitHub Releases**](https://github.com/mahircce/ExamPulse/releases/latest)

### How Users Download & Install ExamPulse

<details open>
<summary><b>🇬🇧 Installation Steps (English)</b></summary>

1. Open the [**Latest Release**]([https://github.com/mahircce/ExamPulse/releases/latest](https://github.com/mahircce/ExamPulse/releases/download/v1.0.0/ExamPulse.v1.0.0.apk)) page on your Android phone.
2. Scroll down to the **Assets** section and tap the **`ExamPulse-v1.0.0.apk`** (or latest `.apk`) file to download it.
3. Once downloaded, tap the `.apk` file from your notifications or **Downloads** folder.
4. If Android prompts *"Install unknown apps"*, tap **Settings → Allow from this source**, then go back and tap **Install**.
5. Open **ExamPulse**, grant **Notification** and **Exact Alarm** permissions when prompted, and add your exam routine!

</details>

<details>
<summary><b>🇧🇩 কীভাবে ডাউনলোড ও ইনস্টল করবেন (বাংলা নির্দেশিকা)</b></summary>

1. আপনার অ্যান্ড্রয়েড ফোন থেকে উপরের [**Download Latest APK**](https://github.com/mahircce/ExamPulse/releases/latest) বাটনে ট্যাপ করুন।
2. রিলিজ পেজের নিচে **Assets** অংশ থেকে **`.apk`** ফাইলটিতে ট্যাপ করে ডাউনলোড করুন।
3. ডাউনলোড শেষ হলে ফাইলটিতে ট্যাপ করুন।
4. প্রথমবার ইনস্টল করার সময় **"Install unknown apps"** পারমিশন চাইলে **Settings** থেকে অনুমতি দিয়ে **Install** বাটনে ট্যাপ করুন।
5. অ্যাপটি ওপেন করে **Notification** এবং **Alarm** পারমিশন দিয়ে আপনার পরীক্ষার রুটিন যুক্ত করুন!

</details>

---

## 📱 Screenshots

<div align="center">

| Routine Home & Countdown | Upload & Offline Photo OCR |
| :---: | :---: |
| <img src="public/assets/ss/screenshot_2_e7ad5c76.png" alt="ExamPulse Home Screen" width="260" /> | <img src="public/assets/ss/screenshot_4_1d579d05.png" alt="ExamPulse Upload & OCR Screen" width="260" /> |
| *Next exam countdown hero card, filters (Upcoming / All / Done), and quick schedule actions* | *Scan routine photos offline with ML Kit OCR, import CSV/TXT files, or paste routine text* |

| Add / Edit Exam Details | Alarms, Sound & Language Settings |
| :---: | :---: |
| <img src="public/assets/ss/screenshot_3_3e2a2e69.png" alt="ExamPulse Add and Edit Exam Sheet" width="260" /> | <img src="public/assets/ss/screenshot_1_f105ef40.png" alt="ExamPulse Alarms and Settings Screen" width="260" /> |
| *Customize subject, course code, room, checklist notes, night-before & morning alarm times* | *Switch Bangla/English instantly, pick system ringtone or MP3 audio, vibration & snooze* |

</div>

---

## ✨ Features

- **100% Offline Architecture** — Works with zero internet connection. All exam routines, notifications, alarms, and routine photos stay safely on your device.
- **Night-Before Reminder Notification** — Automatically sends a full, untruncated heads-up notification the night before each exam (default `9:00 PM`, customizable globally or per exam).
- **In-App Unread Notifications Inbox** — Every triggered reminder is saved inside the app with an unread badge counter and a full pop-up viewer so you never miss any detail.
- **Exam-Morning Full-Screen Alarm** — Wakes you up on exam morning (default `6:30 AM`) even over the lock screen with **Dismiss** and **Snooze (5 / 10 / 15 min)** controls.
- **Custom Alarm Sound & Vibration** — Choose any built-in Android alarm/ringtone or pick a custom `.mp3` / audio file from your phone, preview it live, and toggle continuous vibration.
- **4 Ways to Add Your Routine**:
  1. **Offline Photo OCR Scanner** — Pick a photo of your printed/PDF routine and automatically extract subjects, dates, times, and room numbers on-device.
  2. **CSV / TXT File Import** — Import routine spreadsheets or text files using Android's zero-permission file picker.
  3. **Paste Routine Text** — Paste schedules written in English or Bengali numerals/dates directly with live preview.
  4. **Manual Editor & Routine Photo Vault** — Add/edit subjects manually and keep zoomable copies of your official routine images offline.
- **Bilingual UI (বাংলা + English)** — Instant in-app toggle between Bengali and English without restarting the app.
- **Reboot-Safe Scheduling** — Alarms and night-before notifications automatically reschedule after your phone restarts.

---

## ⚙️ How It Works

<details>
<summary><b>🔔 Click to explore the Two-Stage Offline Alert Pipeline</b></summary>

1. **Schedule Creation:** When you save an exam (manually, via Photo OCR, CSV/TXT, or text paste), ExamPulse stores it in the local **Room** database and schedules two exact alarms via Android `AlarmManager`:
   - **Stage 1 — Night Before:** Fires at your chosen evening time (e.g., `9:00 PM`) with a `BigTextStyle` full notification and logs it to the in-app **Unread Notifications Inbox**.
   - **Stage 2 — Exam Morning:** Launches `AlarmService` (foreground service) and `AlarmRingActivity` over the lock screen, playing your selected ringtone/MP3 with optional vibration until you tap **Dismiss** or **Snooze**.
2. **Device Reboot Recovery:** `BootCompletedReceiver` listens for `BOOT_COMPLETED` and `TIMEZONE_CHANGED` to restore all upcoming alerts automatically.

</details>

<details>
<summary><b>📄 Click to see Supported Routine Import Formats (OCR, CSV/TXT, Paste)</b></summary>

ExamPulse's smart offline parser understands both **English** and **Bengali** digits (`০-৯`), dates, and time ranges:

**Example CSV / TXT or Pasted Text:**
```text
CSE-201 | Data Structures | 2026-05-14 | 09:00 AM | Room 302
বাংলা ১ম পত্র, ১৫/০৫/২০২৬, সকাল ১০:০০, কক্ষ ২০৪
Physics 101 - 18 May 2026 - 10:00 AM - Hall A
```

**Offline Photo OCR Tips:**
- Crop closely around the routine table for best accuracy.
- After scanning, you can edit any extracted subject name, date, time, or room inline before saving all subjects in one tap.

</details>

<details>
<summary><b>🔒 Click to view Permissions & Privacy Transparency</b></summary>

| Permission | Why It Is Used |
| :--- | :--- |
| `POST_NOTIFICATIONS` | Show night-before reminders and active alarm controls (Android 13+). |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | Trigger exam alarms at the exact minute, even in Doze mode. |
| `VIBRATE` | Vibrate alongside the exam-morning alarm when enabled. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep alarm audio playing reliably until dismissed or snoozed. |
| `USE_FULL_SCREEN_INTENT` / `WAKE_LOCK` | Wake the screen and display the exam alarm on the lock screen. |
| `RECEIVE_BOOT_COMPLETED` | Automatically restore scheduled exam reminders after phone reboot. |

*No `INTERNET`, no `READ_MEDIA_IMAGES`, and no tracking SDKs — media & file selection uses Android's zero-permission Photo Picker and Storage Access Framework.*

</details>

---

## 🛠 Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose + Material Design 3 |
| **Architecture** | MVVM + Unidirectional StateFlow |
| **Local Database** | Room (Exams, Saved Routine Photos, Unread Notification Logs) |
| **Preferences** | Jetpack DataStore (Language, Default Times, Sound URI, Vibration, Snooze) |
| **On-Device OCR** | Google ML Kit Text Recognition (`text-recognition:16.0.1`) |
| **Image Loading** | Coil Compose |
| **Scheduling & Audio** | `AlarmManager`, `BroadcastReceiver`, Foreground `Service`, `MediaPlayer`, `Vibrator` |

---

## 💻 Build from Source

<details>
<summary><b>👨‍💻 Click for Developer Build Instructions</b></summary>

### Prerequisites
- Android Studio Ladybug (or newer)
- JDK 17
- Android SDK 36 (Min SDK 24+)

### Steps
```bash
# 1. Clone the repository
git clone https://github.com/mahircce/ExamPulse.git
cd ExamPulse

# 2. Build Debug APK
./gradlew assembleDebug

# 3. Run Unit Tests
./gradlew :app:testDebugUnitTest
```

The generated APK will be located at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

</details>

---

## 👤 Developer

<div align="center">

### **T H Mahir**

<p>
  <a href="https://github.com/mahircce">
    <img src="https://img.shields.io/badge/GitHub-mahircce-181717?style=for-the-badge&logo=github&logoColor=white" alt="GitHub - mahircce" />
  </a>
  <a href="https://bio.link/thmahir">
    <img src="https://img.shields.io/badge/Portfolio%20%26%20Links-bio.link%2Fthmahir-6750A4?style=for-the-badge&logo=linktree&logoColor=white" alt="bio.link/thmahir" />
  </a>
</p>

If **ExamPulse** helps you stay prepared for your exams, consider giving this repository a ⭐!

</div>
