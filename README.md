<div align="center">

# CheerScroll

**Turn your phone into a glowing LED sign.**
For concerts, matches, airport pickups, proposals and birthdays.

**English** · [简体中文](README.zh-CN.md) · [Bahasa Melayu](README.ms.md)

![A CheerScroll sign](docs/banner.jpg)

</div>

## How it works

1. **Type** your words.
2. **Tap a look** you like.
3. Press **Show** and hold up your phone.

Tap the sign to edit it again. In a crowd, press the **lock** instead: only a long press unlocks it.

![The editor: Start, Style and Effects tabs](docs/editor.png)

## 66 ready-made looks

Every look works with your own words. Can't decide? Press **Surprise me**.

![A sample of the looks](docs/looks.jpg)

## Features

| | |
|---|---|
| **Text** | 6 fonts plus your own `.ttf` / `.otf` files, any language, emoji, several lines, stacked text, one highlighted word |
| **Fills** | Solid, gradient, rainbow, letters, neon tube, candy, gold, chrome, ice, hologram, fire |
| **Finish** | Glow, outline, 3D, wavy, LED dots, shine, color cycle, breathing, mirrored |
| **Backgrounds** | Solid, gradient, stars, aurora, sunburst, stripes, dots, retro grid, pulse, rainbow, disco |
| **Effects** | Emoji rain, rising emoji, confetti, sparkles, hearts, petals, bubbles, snow, fireworks |
| **Motion** | Still, scrolling in four directions, or bouncing |
| **Showtime** | Countdown with a confetti reveal, tap to the beat, shake for confetti, two messages in turn, background music |
| **Groups** | Split one message across up to 6 phones standing in a row |
| **Saved signs** | Swipe between them on the full screen, or let them change by themselves |
| **Sharing** | Send a picture, or a code that opens the same sign on a friend's phone |

The editor always shows a live preview, and **Undo** takes back up to 50 steps.

**Private:** no account, no ads, no tracking, and the app never asks for internet access.
**Gentle on the eyes:** the flash is a slow pulse, never a strobe, and is off until you turn it on.

## Build it

You need **JDK 17 or newer** and the **Android SDK**. The app runs on **Android 7.0 (API 24)** and up.

```bash
./gradlew :app:installDebug        # build and install on a connected phone
./gradlew :app:testDebugUnitTest   # run the unit tests
```

On Windows, use `gradlew.bat`. You can also open the folder in Android Studio and press **Run**.

<details>
<summary><b>For developers</b></summary>

<br>

Kotlin 2.5, Jetpack Compose and Material 3, in a single activity with no third-party libraries.

| Where | What |
|---|---|
| `SignConfig.kt` | Everything that describes a sign, in one data class |
| `Presets.kt` | The built-in looks. Add a `Preset` here and it appears in the gallery |
| `SignRenderer.kt` | Draws the text once into a bitmap: fill, glow, outline, 3D, LED |
| `SignBackground.kt`, `ParticleField.kt` | Backgrounds and effects |
| `SignDisplay.kt` | Moves the finished text each frame, without recomposing |
| `CheerScrollApp.kt` | Preview, full screen, lock and countdown |
| `StartTab.kt`, `EditorTabs.kt` | The editor |

</details>

## Ideas for later

Save as GIF · home screen widget · drawn neon shapes

---

<div align="center">

Made by **DKLY** · [www.dkly.net](https://www.dkly.net)

[Privacy policy](app/src/main/res/raw/privacy.md) · [Terms of use](app/src/main/res/raw/terms.md) · [Disclaimer](app/src/main/res/raw/disclaimer.md)

<sub>Icons from [Material Symbols](https://fonts.google.com/icons), Apache License 2.0</sub>

</div>
