# ScrollAware: Technical & Functional Overview

ScrollAware is a mindful-scrolling assistant for Android designed to help users recognize and regulate their short-form video consumption (Reels, Shorts, TikToks). It uses non-intrusive heuristics and real-time interventions to promote digital well-being.

## 🚀 Core Functionality

### 1. Reel Detection Engine (`ReelDetectionEngine.kt`)
The heart of the app is a heuristic-based detection system that analyzes Accessibility Events. Instead of reading private content, it looks for behavioral patterns:
*   **Vertical Swipe Velocity:** Identifies the characteristic "flick" used to navigate short-form video feeds.
*   **Time-on-Screen:** Tracks how long a specific "node" (video) remains active.
*   **App Context:** Only activates when the user is within known social media packages (Instagram, YouTube, etc.).

### 2. Intervention Engine (`InterventionEngine.kt`)
When the app detects excessive scrolling or a pre-set limit is reached, it triggers the Intervention Engine:
*   **Soft Interventions:** Top-of-screen banners reminding the user of their "Daily Focus Goal."
*   **Hard Interventions:** Full-screen overlays that require a conscious "Exit" or "Take a Break" action to dismiss.
*   **Contextual Awareness:** Different triggers for "Reel Sessions" versus "Total App Usage."

### 3. Monitoring Service (`AppMonitorService.kt`)
A Foreground Service that ensures the app remains active in the background. It coordinates the Detection Engine and the Intervention Engine while maintaining a low memory footprint.

---

## 🎨 User Interface (Jetpack Compose)

The UI is built with **Material3** and follows a "Calm Tech" philosophy—using soft colors and clear typography to reduce digital anxiety.

### 📍 Dashboard Screen
*   **Hero Summary:** A large, visual progress indicator showing total device usage against a 4-hour soft limit.
*   **Focus Goal:** A prominent section where users set their "Intention for Today" (e.g., "Finish my assignment"). This goal is later used in intervention banners.
*   **Live Monitor Card:** Real-time status of the background monitoring service.
*   **App Usage List:** Breakdown of the most-used apps with visual progress bars.

### 📊 Analytics Screen
*   **Behavioral Summary:** Displays total reels watched, total sessions, and a calculated "Addiction Score" based on scrolling frequency.
*   **Session History:** A vertical timeline of usage spikes throughout the day.
*   **Usage Insights:** Comparative data (e.g., "You watched 20% more reels today than yesterday").

### ⚙️ Settings Screen
*   **Service Control:** Master toggle to start/stop the monitoring service.
*   **Permission Manager:** A centralized hub to check and request the three critical permissions required for the app to function.
*   **About Section:** Versioning and project information.

---

## 🔐 Permissions & Privacy

ScrollAware requires three specific permissions to function. We prioritize user privacy by processing all data locally on the device.

| Permission | Purpose | Why it's needed |
| :--- | :--- | :--- |
| **Usage Stats** | Data Collection | To calculate total time spent in apps and identify "Most Used" applications. |
| **Accessibility Service** | Reel Detection | To detect vertical scrolling patterns and identify when a user is "stuck" in a short-form video feed. |
| **Display Overlays** | Interventions | To show the "Break Reminders" and "Focus Goal Banners" on top of other applications. |
| **Post Notifications** | Awareness | To keep the Foreground Service active and send periodic mindfulness reminders. |

---

## 🛠 Technical Stack
*   **Language:** Kotlin (JVM 11)
*   **UI:** Jetpack Compose (Material3)
*   **Database:** Room (for persistent usage and goal tracking)
*   **Architecture:** MVVM (Model-View-ViewModel) with Kotlin Coroutines and StateFlow.
*   **Build System:** Gradle (KTS) with Version Catalogs.

---

## 🛡 Security Note
ScrollAware does **not** record your screen, log your keystrokes, or send any usage data to external servers. All behavioral analysis happens in real-time on your processor and is stored in an encrypted local Room database.
