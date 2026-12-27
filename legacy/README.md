# Pudding Widget App

An Android Jetpack Compose app that displays a pet widget with AI-powered interactions.

## Package Information

- **Namespace**: `com.involvex`
- **Application ID**: `com.involvex.pudding_widget`

## Getting Started

### Prerequisites

- Android Studio Arctic Fox or later
- JDK 11 or later
- Android SDK Platform 36
- [Bun](https://bun.sh/) (for any JavaScript/TypeScript tooling, if applicable)
- An emulator or physical device with API level 24 or higher

### Environment Setup

1. Copy `.env.example` to `.env`:
   ```bash
   cp .env.example .env
   ```

2. Fill in the required environment variables in `.env`:
   - `GEMINI_API_KEY`: Required for AI features (obtain from [Google AI Studio](https://aistudio.google.com/))
   - For release builds, also set:
     - `KEYSTORE_PATH`: Path to your release keystore
     - `STORE_PASSWORD`: Keystore password
     - `KEY_PASSWORD`: Key password

   Debug builds use a local debug keystore with password "android".

### Building and Running

#### Debug Build

To build and install the debug APK on a connected device or emulator:
```bash
./gradlew.bat installDebug
```

To just build the debug APK:
```bash
./gradlew.bat assembleDebug
```

#### Release Build

To build a release APK (ensure release signing configs are set in `.env`):
```bash
./gradlew.bat assembleRelease
```

The generated APK will be located at:
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release.apk`

### Testing

#### Unit Tests

Run JVM unit tests (including Robolectric tests):
```bash
./gradlew.bat testDebugUnitTest
```

#### Instrumented Tests

Run tests on a connected device or emulator:
```bash
./gradlew.bat connectedDebugAndroidTest
```

#### Screenshot Tests

Run screenshot tests:
```bash
./gradlew.bat verifyRoborazziDebug
```

To update screenshot test golden images:
```bash
./gradlew.bat recordRoborazziDebug
```

### Linting

Run lint checks:
```bash
./gradlew.bat lint
```

Apply safe lint fixes:
```bash
./gradlew.bat lintFix
```

Update lint baseline from current issues:
```bash
./gradlew.bat updateLintBaseline
```

## Project Structure

- `app/src/main/java/com/involvex`: Main source code
  - `data/sync`: Data synchronization logic (e.g., `PetDecayWorker`)
  - `pet/domain`: Pet state and state machine
  - `ui/theme`: Jetpack Compose theme definitions
  - `widget/engine`: Widget engine components (receiver, callbacks, state keys)
  - `widget/templates`: Widget UI templates (e.g., `PetCompanionWidget`)
- `app/src/test/java/com/involvex`: Unit tests
- `app/src/androidTest/java/com/involvex`: Instrumented tests

## Important Notes

- The lint baseline is configured (`lint-baseline.xml`)
- Test instrumentation runner is `androidx.test.runner.AndroidJUnitRunner`
- Jetpack Compose is enabled
- Uses Kotlin Symbol Processing (KSP) for Room and Moshi
- Firebase BOM is used for Firebase dependencies

## Troubleshooting

If you encounter issues with the build, try:
1. Invalidating caches and restarting Android Studio
2. Ensuring the `.env` file is correctly configured
3. Checking that the Android SDK is properly installed and licensed

For any other issues, please refer to the project documentation or open an issue.