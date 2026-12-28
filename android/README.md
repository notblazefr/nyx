# NYX Android application

Native Android application built with Kotlin, Android SDK and Jetpack Compose.

## Requirements

- Android Studio with Android SDK Platform 35
- JDK 17
- Gradle 8.9 or compatible with Android Gradle Plugin 8.7.3

## Open and build

Open this `android/` directory in Android Studio. Android Studio can generate the Gradle wrapper if it is not present.

After a wrapper is generated, build with:

```bash
./gradlew :app:assembleDebug
```

The debug APK is generated at:

`app/build/outputs/apk/debug/app-debug.apk`

## Package

- Namespace/application ID: `com.nyx.assistant`
- Minimum Android version: API 26 (Android 8.0)
- Compile/target SDK: API 35

## Current scope

This is the Android project foundation only. The current Compose screen is a temporary integration shell owned for replacement by Developer 1.

Developer 3 owns the core models and voice contracts under:

- `core/model/`
- `voice/recognition/`
- `voice/speech/`

No microphone permission is requested yet. It will be added with the manual speech-recognition implementation so the permission is introduced alongside its user-facing flow.
