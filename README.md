<img src="assets/icon.svg" width="64" height="64" alt="Lunokhod Launcher">

# Lunokhod Launcher

A one-handed Android launcher written in Kotlin and Jetpack Compose, pairing Niagara-style list ergonomics with Material 3 Expressive motion, variable typography, and `MaterialShapes` morphing.

## Install

<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https%3A%2F%2Fgithub.com%2Fsioodmy%2Flunokhod-launcher">
  <img src="assets/badge_obtainium.png" width="180" alt="Get it on Obtainium">
</a>

Or download the signed APK directly from [GitHub Releases](https://github.com/sioodmy/lunokhod-launcher/releases/latest).

## Features

- **Six M3 Expressive clocks** (long-press the clock to open Clock Studio):
  - **Pixel Flex** — stacked multi-axis Roboto Flex numerals with rotating `Cookie7Sided` / `Sunny` accent
  - **Morph Tiles** — 2x2 `MaterialShapes` polygon tiles driven by `androidx.graphics.shapes.Morph`
  - **Scallop Dial** — analog timepiece with rounded hands and companion date column
  - **Editorial Duo** — variable grotesque hours with Fraunces serif minutes
  - **Kinetic Wave** — nested tonal capsules over a live sinusoidal progress track
  - **Adaptive Stretch** — elastic wide/condensed Roboto Flex digits with sharp or rounded corners
- **One-handed navigation & haptics**:
  - Gaussian-wave alphabet rail (left- or right-handed) with a morphing thumb bubble and `VibrationEffect.Composition` detents
  - Elastic swipe-right popup for Android app shortcuts, widgets, folders, pin/reorder, rename, per-app icon override, and uninstall
  - Inline notification previews and Now Playing media pill (via optional Notification Listener access)
  - Swipe-up search with fuzzy/initials matching and a built-in math evaluator
- **Icons & typography**:
  - Automatic discovery of ADW, Nova, Lawnchair, Smart, Apex, and Go icon packs (`appfilter.xml`, dynamic calendars, mask/back/upon compositing)
  - Material You monochrome mode and 9 icon masks (`System`, `Squircle`, `Circle`, `Cookie`, `Clover`, `Arch`, `Puffy`, `Gem`, `Slanted`)
  - 6 bundled variable fonts (Roboto Flex, Bricolage Grotesque, Plus Jakarta Sans, Fraunces, Space Grotesk, JetBrains Mono) plus `.ttf`/`.otf` import via SAF

## Build

With Nix:

```bash
nix develop --command bash -c './gradlew testDebugUnitTest assembleDebug -Pandroid.aapt2FromMavenOverride="$ANDROID_HOME/build-tools/36.0.0/aapt2"'
```

With a standard Android SDK:

```bash
./gradlew testDebugUnitTest assembleDebug
```

For signed release builds, set `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` (or the `LUNOKHOD_KEYSTORE_*` Gradle properties) and run `./gradlew assembleRelease`.
