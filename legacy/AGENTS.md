# Pudding Widget App - Agent Instructions

## Key Project Facts
- Android Jetpack Compose app with Kotlin
- Gradle build system using Kotlin DSL (.kts files)
- Uses Secrets Gradle Plugin for .env file management
- Package structure: com.example (data, pet, ui, widget subpackages)

## Essential Commands
**Build & Run**
- `./gradlew.bat assembleDebug` - Build debug APK
- `./gradlew.bat installDebug` - Build and install debug APK on connected device/emulator
- `./gradlew.bat run` - Not applicable; use Android Studio or installDebug + adb

**Testing**
- `./gradlew.bat testDebugUnitTest` - Run JVM unit tests (includes Robolectric tests)
- `./gradlew.bat connectedDebugAndroidTest` - Run instrumented tests on device/emulator
- `./gradlew.bat verifyRoborazziDebug` - Run screenshot tests
- `./gradlew.bat recordRoborazziDebug` - Update screenshot test golden images

**Linting**
- `./gradlew.bat lint` - Run lint checks
- `./gradlew.bat lintFix` - Apply safe lint fixes
- `./gradlew.bat updateLintBaseline` - Update lint baseline from current issues

## Environment Setup
- Copy `.env.example` to `.env` and fill in values
- Required: `GEMINI_API_KEY` (for AI features)
- For release builds: Set `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` env vars
- Debug build uses local debug.keystore with password "android"

## Important Notes
- Lint baseline is configured (`lint-baseline.xml`)
- TestInstrumentationRunner is `androidx.test.runner.AndroidJUnitRunner`
- Jetpack Compose is enabled (`compose = true`)
- Uses Kotlin Symbol Processing (KSP) for Room and Moshi
- Firebase BOM is used for Firebase dependencies