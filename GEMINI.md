# ScrollAware Project Notes

## Running the App
I have created a `run.bat` file in the root directory. You can double-click this file to:
1. Set the correct `JAVA_HOME` (using Android Studio's bundled JDK).
2. Build and install the debug APK on your connected device.
3. Launch the `MainActivity`.

## Troubleshooting
- **Device not found:** Ensure your phone is connected via USB and USB Debugging is enabled.
- **Java Error:** The script expects Android Studio to be installed at `C:\Program Files\Android\Android Studio`. If you move it, update the `JAVA_HOME` path in `run.bat`.
- **ADB Error:** The script expects the Android SDK at `C:\Users\Mini-PC\AppData\Local\Android\Sdk`.

## Recent Fixes
- Restored missing Gradle wrapper files (`gradle-wrapper.jar`, `gradle-wrapper.properties`, `libs.versions.toml`).
- Fixed a syntax error in `build.gradle.kts` (changed `2alias` to `alias`).
