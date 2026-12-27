# CLAUDE.md

**LahLah Yoga** for Android: Kotlin, Jetpack Compose, min SDK 26, no backend, no permissions, no account. The iOS app
is `~/projects/tertiary/mobile/iOS/lahlahyogaapp` and must stay at the same features and version.

## Keep
- applicationId `sg.com.tertiarycourses.lahlahyoga`, on the corporate Play account only.
- `upload-keystore.jks` and `keystore.properties` are git-ignored and exist only on this Mac: back them up.
- Do not edit `assets/*.json` or the icons here: they come from the iOS repo (`scripts/motion/`, `scripts/icon/`).
- `Motion.kt` / `FigureRenderer.kt` mirror the Swift files: change both.
- Read the animation time only inside draw code, so a frame repaints without recomposing.

## Test and release
- `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`, then `./gradlew :app:testDebugUnitTest :app:bundleRelease`.
- Use the emulator `LahLah_Yoga`. Intent extras open a screen: `--ei tab 1`, `--es pose tree`, `--es flow sun_a --ei play 30`.
- Release with `python3 scripts/play_release.py --track production` (`--dry-run` first), or `/submit-apps` for both apps.
