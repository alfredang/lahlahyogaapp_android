# LahLah Yoga for Android

Yoga you watch instead of read. A native Android app where every pose is an animated demo, with short timed flows
and a guided session that moves and breathes with you.

The iOS app is [lahlahyogaapp](https://github.com/alfredang/lahlahyogaapp), also on the
[App Store](https://apps.apple.com/app/id6782540959).

![LahLah Yoga](screenshot.png)

## Features

- **27 animated poses.** A figure moves step by step into each pose. Slow it down, pause it, switch sides, or tap a picture to jump to a step.
- **Feel it here.** A warm glow shows where each pose is felt.
- **6 timed flows**, from 3 to 6 minutes. Each is one unbroken movement: every step starts from the pose before it, on both sides of the body.
- **Guided session.** The figure enters each pose, holds it and breathes until the time is up. The screen stays on.
- **Light, dark or system theme**, and layouts for phones and tablets.
- **Private.** It asks for no permissions and works offline, with no account, ads or tracking.

## How it works

Kotlin and Jetpack Compose. The poses, flows and demos are in `app/src/main/assets/`, exported from the iOS repo so
both apps share the same content. The figure is solved and drawn on a Compose `Canvas`. There are no videos.

| File | What it holds |
|---|---|
| `Motion.kt`, `FigureRenderer.kt` | Motion engine and figure drawing |
| `Library.kt` | Poses, flows and the session timer |
| `Demo.kt` | Animated, looping and still figures |
| `PosesScreen.kt`, `FlowsScreen.kt`, `InfoScreens.kt` | Screens |

## Build

Needs JDK 17 or later and the Android SDK (API 36).

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

A release build also needs your own `keystore.properties` (see `keystore.properties.example`).

## Privacy and safety

[Privacy Policy](https://www.tertiaryinfotech.com/privacy) · [Terms of Use](https://www.tertiaryinfotech.com/terms)

LahLah Yoga is for general wellness and education, not medical advice.

Built by [Tertiary Infotech Academy Pte Ltd](https://www.tertiaryinfotech.com).
