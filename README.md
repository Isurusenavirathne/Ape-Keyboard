# Secure Sinhala Keyboard (Modern Dark Theme Style)

An ultra-private, offline Sinhala keyboard for Android with **Zero Internet Permissions**, featuring **Smart Wijesekara**, **Smart Phonetic (Singlish)**, a dedicated **Emoji Picker**, a **Secure Local Clipboard**, and **Keyboard Height/Size Customization**.

---

## 🔒 100% Privacy & Zero-Data-Theft Guarantee

Unlike commercial keyboard apps that bundle background web trackers, clipboard analyzers, and cloud analytics:

- **NO `android.permission.INTERNET`**: The app does not declare network permissions in `AndroidManifest.xml`.
- **Operating System Sandboxing**: Android's Linux kernel enforces that any process without network permissions cannot open sockets or transfer bytes. Keystrokes, clipboard snippets, passwords, and private chats can **NEVER leave your device**.
- **NO Third-party SDKs**: Built with pure native Android APIs and zero telemetry libraries.

---

## ⌨️ Features & Controls

1. **Smart Wijesekara Layout**:
   - Matches the Sri Lankan National standard (SLS 1134) key placement.
   - **Smart Kombuwa Reordering**: Automatically reorders `ෙ` + consonant into valid Unicode `කෙ`.
   - Correct Zero-Width Joiner (ZWJ) handling for Rakaransaya (`ක්‍ර`), Yansaya (`ක්‍ය`), Bandi Akuru (`ණ්ඩ`, `ක්ෂ`), and Sanyaka (`ඳ`, `ඟ`, `ඦ`, `ඬ`).

2. **Smart Phonetic (Singlish) Layout**:
   - Type in English phonetics with real-time candidate suggestions (`karanna` → `කරන්න`, `amma` → `අම්මා`, `sri lanka` → `ශ්‍රී ලංකා`).

3. **📐 Keyboard Size / Height Adjustment**:
   - Easily adjust height directly while typing via the `📐` button in the top bar, or in Settings:
     - **Small**: Compact (44dp rows)
     - **Normal**: Standard (52dp rows)
     - **Large**: Comfortable (60dp rows)
     - **Extra Large**: Big keys (68dp rows)

4. **🎨 Key Style Toggle (Boxed vs Borderless)**:
   - **Boxed**: Classic rounded rectangular key tiles (Screenshot 2).
   - **Borderless**: Modern flat minimalist keys (Screenshot 1).
   - Toggle instantly anytime using the `🎨` icon in the top bar.

5. **📋 Built-in Secure Local Clipboard**:
   - Tap `📋` in the top bar to open the clipboard tray.
   - Tap any copied snippet to paste it instantly.
   - Includes a red **Clear** button for immediate privacy purge.
   - 100% local: never transmits clipboard history anywhere.

6. **🔍 Context-Aware Action Button & Spacebar**:
   - When in search bars (e.g. YouTube, Browser), the bottom-right key turns into the circular teal `🔍` Search button.
   - Spacebar dynamically displays `"සිංහල"` in Sinhala mode and `"English"` in English mode.

7. **😍 Full Emoji Palette**:
   - Dedicated categorized emoji board (`Smileys`, `Hands`, `Hearts`, `Vibes`).
   - Quick one-tap switch back to `සිං` or `ABC`.

---

## 🚀 How to Build & Install

1. Open this folder in **Android Studio**.
2. Let Gradle sync dependencies.
3. Click **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Transfer the generated `.apk` to your Android phone (or run directly on an attached device via USB debugging).
5. Open the app on your phone:
   - Tap **1. Enable Keyboard in Settings** and toggle "Secure Sinhala Keyboard".
   - Tap **2. Select as Active Keyboard** and choose it.
