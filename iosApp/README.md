# Solace+ iOS Application 🕊️

This is the fully functional iOS version of **Solace+**, built with Kotlin Multiplatform (KMP), Compose Multiplatform (CMP), and native SwiftUI integration.

---

## 🌟 Overview & Architecture

- **UI Framework:** Compose Multiplatform rendered via Metal using Skiko.
- **iOS Entry Point:** Native SwiftUI `@main` (`iOSApp.swift`) wrapping `MainViewController` via `UIViewControllerRepresentable`.
- **Business Logic & Safety:** 100% shared Kotlin code including the 4-tier mental health crisis protocol (`data/safety/*`), polyvagal somatic exercises, and adaptive sanctuary dialogue engine.
- **Offline Sanctuary Engine:** Fully standalone, private offline dialogue generation for all 7 emotions (*Anxiety, Overwhelm, Fatigue, Sadness, Anger, Joy, Self-Criticism*) and 6 regulation modes (*Listen, Calm, Understand, Reflect, Refocus, Gratitude*).
- **Online Gemini AI:** Configured with Ktor HTTP client to connect to Google Gemini REST endpoints when API keys are configured.
- **Local Storage:** Reactive in-memory / persistent multiplatform repository managing moods, journals, chat messages, safety states, and user preferences.

---

## 📁 Project Structure

```
iosApp/
├── iosApp/
│   ├── iOSApp.swift            # SwiftUI App Entry Point (@main)
│   ├── ContentView.swift       # Bridges ComposeViewController into SwiftUI
│   ├── Info.plist              # Bundle ID, orientations, transport security
│   └── Assets.xcassets/        # AppIcon & visual assets
├── iosApp.xcodeproj/           # Xcode Project file (Build target: iOS 16.0+)
└── README.md                   # This documentation
```

---

## 🚀 Building & Running in Xcode

### Prerequisites
- macOS Sonoma (14.0+) or Sequoia (15.0+)
- Xcode 15.0 or later
- JDK 17 or later

### Steps
1. Open the project in Xcode:
   ```bash
   open iosApp/iosApp.xcodeproj
   ```
2. Select your desired target device or iOS Simulator (e.g. *iPhone 16 Pro*).
3. Press **Cmd + R** (Product -> Run).
   - Xcode will automatically invoke the Gradle build task `:shared:embedAndSignAppleFrameworkForXcode`.
   - The compiled `SolaceShared.framework` will be dynamically linked and the app will launch in the simulator.

---

## 🛡️ Mental Health Safety & Privacy

The iOS application preserves every clinical guardrail and privacy control from the original Android app:
1. **Immediate Crisis Override:** Level 4 critical detection triggers emergency helplines and immediate holding presence.
2. **Deterministic Graduated Screening:** 4-tier risk decision engine tracks conversational states across all dialogue turns.
3. **Memory Permissions:** Explicit user consent prompt for allowing local memory saving vs. Ephemeral Mode (session-only).
4. **Offline First:** Operates 100% offline with zero remote service requirements.
