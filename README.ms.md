<div align="center">

# ✨ CheerScroll ✨

### Telefon anda ialah papan tanda. Angkatkannya. 🔥

[English](README.md) · [简体中文](README.zh-CN.md) · **Bahasa Melayu**

*Jadikan mana-mana telefon atau tablet sepanduk LED bercahaya — untuk konsert, stadium,
pintu ketibaan lapangan terbang, lamaran, hari jadi, 春节, atau sekadar suka-suka.*

Aplikasi oleh **DKLY** — [www.dkly.net](https://www.dkly.net)

</div>

---

<div align="center">

| Matriks LED | Serlah nama | Sepanduk menegak |
|:---:|:---:|:---:|
| ![LED](docs/screenshot-led.png) | ![Serlah](docs/screenshot-highlight.png) | ![Menegak](docs/screenshot-vertical.png) |
| LED pelangi + kitar warna | "Kai Hui" menyerlah & berhenti | Potret + 🧧 hujan sampul |

| Emblem 3D | Krom | Api + ekor |
|:---:|:---:|:---:|
| ![3D](docs/screenshot-3d.png) | ![Krom](docs/screenshot-chrome.png) | ![Api](docs/screenshot-fire.png) |

| Teks gelembung beragam | Hujan sampul merah |
|:---:|:---:|
| ![Beragam](docs/screenshot-fancy.png) | ![Seronok](docs/screenshot-fun.png) |

![Penatal neon](docs/screenshot-sign.png)

</div>

---

## 💡 Apa yang ia buat

Taip mesej anda, pilih rupa, dan **angkat telefon anda**. Ketik sekali untuk menyembunyikan
kawalan — kini ia papan tanda bercahaya yang tulen. Ketik **🔒 Kunci** semasa persembahan
supaya orang ramai yang berasak tidak boleh merosakkannya (tekan lama untuk buka kunci).

## 🎨 Sesuaikan ikut citarasa

**Teks & fon**
- Teks besar dimuatkan automatik, **6 keluarga fon** + **pustaka fon** — import seberapa banyak
  fail `.ttf`/`.otf` fon paparan yang anda mahu (Super Woobly, JellyPie, fon berus…) dan tukar
  dengan satu ketik.
- Tebal, HURUF BESAR, jarak huruf, penjajaran, berbilang baris.
- **Serlahkan perkataan** — beri nama atau frasa **warna + sinar tambahan** tersendiri, dan
  buat ia **berhenti di tengah** semasa menatal. (Ya: *"Happy Birthday, **Kai Hui**!"* 🎂)
- Teks **menegak / bertindan** untuk lencana nama potret, serta **pelekat emoji di sudut**.
- Tulis dalam **apa-apa bahasa** — Bahasa Melayu, English, 中文, العربية… dan masukkan
  **apa-apa emoji** terus dari papan kekunci anda.

**Rupa**
- Isian: **Pejal / Kecerunan** (menegak/mendatar/pepenjuru) **/ Pelangi / Krom / Api**, **sinar**
  neon, **garis luar** (pejal atau bertitik).
- **Emblem 3D**, garis dasar **beralun**, dan gaya **Unicode beragam** (Ⓑⓤⓑⓑⓛⓔ, Ｗｉｄｅ).
- **Mod matriks titik LED** 🟢, **kitar warna**, **cermin**, dan **denyut bernafas** tanpa sentuh.
- Latar belakang: pejal, kecerunan, atau beranimasi **Pelangi / Disko / Denyut**.

**Gerakan**
- **Pegun**, **Tatal** (←/→/**↑/↓**, dengan kelajuan), atau **Lantun**, serta **denyar** lembut.
- Orientasi **Landskap, Potret, atau Auto** — sepanduk lebar *atau* papan tanda menegak.

**Zarah** 🎉
- **Hujan emoji** (campur beberapa emoji!), belon **naik**, **konfeti**, **salji**, dan **bunga
  api** — laras jumlah + kelajuan, letak **di depan / di belakang / kedua-dua**, tambah **ekor
  komet** bercahaya, dan alirkan ke **apa-apa arah**: bawah, atas, sisi, **letup keluar**,
  **kumpul ke dalam**, **campur**, atau **🌀 pusar**.
- 🧧 hujan sampul merah, ✨ kilauan, ❤️ jantung… apa sahaja yang anda taip.

**Orang ramai & persembahan** 🏟️
- **Sepanduk Kumpulan** — taip satu slogan, set setiap telefon kepada "panel X daripada N", dan
  rakan-rakan dalam satu barisan mengeja keseluruhannya merentasi skrin mereka.
- **Ketik-Ikut-Rentak** — ketik papan tanda mengikut muzik dan ia berdenyut pada BPM.
- **Panggil & Sahut** — dua mesej bertukar automatik ("ARE YOU READY?" ↔ "LET'S GO!").
- **Dek Senarai Lagu** — leret kiri/kanan pada papan tanda untuk menukar templat tersimpan secara langsung.
- **Sapuan kilau** — satu jalur cahaya berkilat meluncur merentasi teks.
- **Muzik latar** — ulang trek audio anda sendiri di belakang papan tanda (jeda bersama apl).

**Simpan & kongsi**
- **Templat** satu ketik (Stadium, Neon Night, Pride, LED Board, Birthday, 红包雨, Disco, Super
  Star, Vertical, Chrome, On Fire, Galaxy…), simpan gaya sendiri, dan **eksport/import kod kongsi**
  untuk bertukar dengan rakan.

**Dibina untuk kehidupan sebenar**
- Skrin sentiasa hidup, skrin penuh imersif, **tingkatkan kecerahan**, **Kunci Persembahan**.
- Denyar selamat untuk fotosensitiviti (denyutan lembut, jauh di bawah 3 Hz, dimatikan secara lalai).
- **100% luar talian** — tiada rangkaian, tiada akaun, tiada analitik. Papan tanda anda disimpan setempat.

## 🌍 Bahasa

Antara muka dalam **English · 简体中文 · Bahasa Melayu**, boleh ditukar dalam aplikasi.

## 📦 Keperluan

- Android **7.0 (API 24)** atau lebih baharu.
- Android Studio (terkini) dengan **JDK 17+** dan **Android SDK** (compileSdk 37).

## 🛠 Bina & jalankan

```bash
./gradlew :app:assembleDebug     # bina APK debug
./gradlew :app:installDebug      # pasang pada peranti / emulator yang disambung
```
Pada Windows gunakan `gradlew.bat`. Atau **File ▸ Open** dalam Android Studio dan tekan **Run**.

## ⚙️ Di sebalik tabir

100% **Kotlin + Jetpack Compose + Material 3**, satu activity, **tiada kebergantungan pihak
ketiga**. Teks bergaya **dibakar sekali** ke dalam `Bitmap` perisian (supaya sinar neon dan
penukaran titik LED berfungsi walaupun pada API 24–27) dan dilukis setiap bingkai oleh satu
gelung `withFrameNanos` bebas kadar bingkai yang keadaan animasinya dibaca hanya dalam fasa
lukisan — penatalan lancar tanpa gubahan semula setiap bingkai.

## 🗺 Peta jalan

Coretan vektor neon · pemisah marquee · simpan ke GIF · warna per-huruf · widget.

---

<div align="center">

Dibuat dengan ⚡ oleh **DKLY** · [www.dkly.net](https://www.dkly.net)

</div>
