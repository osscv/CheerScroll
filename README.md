<div align="center">

# ✨ CheerScroll ✨

### Your phone is the sign. Hold it up. 🔥

**English** · [简体中文](README.zh-CN.md) · [Bahasa Melayu](README.ms.md)

*Turn any phone or tablet into a glowing LED banner — for concerts, stadiums,
airport pickups, proposals, birthdays, 春节, or just for the fun of it.*

An app by **DKLY** — [www.dkly.net](https://www.dkly.net)

</div>

---

<div align="center">

| LED dot-matrix | Highlight a name | Vertical banner |
|:---:|:---:|:---:|
| ![LED](docs/screenshot-led.png) | ![Highlight](docs/screenshot-highlight.png) | ![Vertical](docs/screenshot-vertical.png) |
| Rainbow LED + color cycle | "Kai Hui" pops + lingers | Portrait + 🧧 rain |

| 3D emblem | Chrome | Fire + trails |
|:---:|:---:|:---:|
| ![3D](docs/screenshot-3d.png) | ![Chrome](docs/screenshot-chrome.png) | ![Fire](docs/screenshot-fire.png) |

| Fancy bubble text | Red‑packet rain |
|:---:|:---:|
| ![Fancy](docs/screenshot-fancy.png) | ![Fun](docs/screenshot-fun.png) |

![Neon scroller](docs/screenshot-sign.png)

</div>

---

## 💡 What it does

Type your message, pick a look, and **hold your phone up**. Tap once to hide the
controls — now it's a pure, glowing sign. Tap **🔒 Lock** at showtime so a jostling
crowd can't wreck it (long‑press to unlock).

## 🎨 Make it yours

**Text & type**
- Big auto‑sized text, **6 font families** + a **font library** — import as many `.ttf`/`.otf`
  display fonts as you like (Super Woobly, JellyPie, a brush script…) and switch with a tap.
- Bold, ALL CAPS, letter spacing, alignment, multi‑line.
- **Highlight a word** — give a name or phrase its own **color + extra glow**, and make it
  **linger at center** as it scrolls. (Yes: *"Happy Birthday, **Kai Hui**!"* 🎂)
- **Vertical / stacked** text for portrait name‑badges, plus **corner emoji stickers**.
- Write in **any language** — English, 中文, العربية… and drop in **any emoji** from your
  keyboard.

**Look**
- Fill: **Solid / Gradient** (V/H/diagonal) **/ Rainbow / Chrome / Fire**, neon **glow**,
  **outline** (solid or dotted).
- **3D emblem** extrude, **wavy** baseline, and **fancy Unicode** styles (Ⓑⓤⓑⓑⓛⓔ, Ｗｉｄｅ).
- **LED dot‑matrix mode** 🟢, **color‑cycle**, **mirror**, and a hands‑off **breathing pulse**.
- Background: solid, gradient, or animated **Rainbow / Disco / Pulse**.

**Motion**
- **Static**, **Scroll** (←/→/**↑/↓**, with speed), or **Bounce**, plus a gentle **flash**.
- **Landscape, Portrait, or Auto** orientation — wide fan banner *or* tall vertical sign.

**Particles** 🎉
- **Emoji rain** (mix several emojis!), **rising** balloons, **confetti**, **snow**, and
  **fireworks** — tune amount + speed, place them **in front of / behind / both**, add
  glowing **comet trails**, and flow them **any direction**: down, up, sideways, **explode
  out**, **implode in**, **mixed**, or **🌀 swirl**.
- 🧧 red‑packet rain, ✨ sparkles, ❤️ hearts… whatever you type.

**Crowd & showtime** 🏟️
- **Group Banner Split** — type one slogan, set each phone to "panel X of N", and friends in a
  row spell the whole thing across their screens.
- **Tap‑the‑Beat** — tap the sign in time with the music and it pumps on the BPM.
- **Call‑and‑Response** — two messages auto‑swap ("ARE YOU READY?" ↔ "LET'S GO!").
- **Setlist Deck** — swipe left/right on the sign to flip through your saved templates live.
- **Sheen sweep** — a glossy light streak glides across the text.
- **Background music** — loop your own audio track behind the sign (pauses with the app).

**Save & share**
- One‑tap **templates** (Stadium, Neon Night, Pride, LED Board, Birthday, 红包雨, Disco,
  Super Star, Vertical, Chrome, On Fire, Galaxy…), save your own, and **export/import a share
  code** to swap with friends.

**Built for real life**
- Keep‑screen‑on, immersive full‑screen, **brightness boost**, **Showtime Lock**.
- Photosensitivity‑safe flashing (soft pulse, capped well under 3 Hz, off by default).
- **100% offline** — no network, no accounts, no analytics. Your sign is saved locally.

## 🌍 Languages

UI in **English · 简体中文 · Bahasa Melayu**, switchable in‑app.

## 📦 Requirements

- Android **7.0 (API 24)** or newer.
- Android Studio (latest) with **JDK 17+** and the **Android SDK** (compileSdk 37).

## 🛠 Build & run

```bash
./gradlew :app:assembleDebug     # build the debug APK
./gradlew :app:installDebug      # install on a connected device / emulator
```
On Windows use `gradlew.bat`. Or just **File ▸ Open** in Android Studio and press **Run**.

## ⚙️ Under the hood

100% **Kotlin + Jetpack Compose + Material 3**, single activity, **no third‑party deps**.
The styled text is **baked once** into a software `Bitmap` (so neon glow + the LED dot
conversion work even on API 24–27) and blitted every frame from a single, frame‑rate‑
independent `withFrameNanos` loop whose animation state is read only in the draw phase —
buttery scrolling with no per‑frame recomposition.

## 🗺 Roadmap

Neon vector doodles · marquee separators · save‑to‑GIF · per‑letter colour · widgets.

---

<div align="center">

Made with ⚡ by **DKLY** · [www.dkly.net](https://www.dkly.net)

</div>
