<div align="center">

# CheerScroll

**Jadikan telefon anda papan tanda LED yang bercahaya.**
Untuk konsert, perlawanan, jemputan lapangan terbang, lamaran dan hari jadi.

[English](README.md) · [简体中文](README.zh-CN.md) · **Bahasa Melayu**

![Papan tanda CheerScroll](docs/banner.jpg)

</div>

## Cara guna

1. **Taip** mesej anda.
2. **Ketik rupa** yang anda suka.
3. Tekan **Papar** dan angkat telefon anda.

Ketik papan tanda untuk menyuntingnya semula. Di tempat sesak, tekan butang **kunci**: hanya tekan lama boleh membukanya.

![Penyunting: tab Mula, Gaya dan Kesan](docs/editor.png)

## 66 rupa sedia ada

Semua rupa boleh dipakai dengan mesej anda sendiri. Tak pasti? Tekan **Kejutkan saya**.

![Contoh rupa](docs/looks.jpg)

## Ciri-ciri

| | |
|---|---|
| **Teks** | 6 fon serta fail `.ttf` / `.otf` anda sendiri, semua bahasa, emoji, berbilang baris, teks bertindan, satu perkataan diserlahkan |
| **Isian** | Pejal, kecerunan, pelangi, huruf, tiub neon, gula-gula, emas, krom, ais, hologram, api |
| **Kemasan** | Sinar, garis luar, 3D, beralun, titik LED, kilauan, kitar warna, bernafas, cermin |
| **Latar** | Pejal, kecerunan, bintang, aurora, sinaran, jalur, titik, grid retro, denyut, pelangi, disko |
| **Kesan** | Hujan emoji, emoji naik, konfeti, kilauan, hati, kelopak, buih, salji, bunga api |
| **Gerakan** | Pegun, menatal ke empat arah, atau melantun |
| **Persembahan** | Kira detik dengan konfeti, ikut rentak, goncang untuk konfeti, dua mesej bergilir, muzik latar |
| **Berkumpulan** | Bahagikan satu mesej kepada hingga 6 telefon sebaris |
| **Disimpan** | Leret pada skrin penuh untuk bertukar, atau biar bertukar sendiri |
| **Berkongsi** | Hantar gambar, atau kod yang membuka papan tanda yang sama di telefon rakan |

Penyunting sentiasa menunjukkan pratonton langsung, dan **Buat asal** boleh berundur hingga 50 langkah.

**Peribadi:** tiada akaun, tiada iklan, tiada penjejakan, dan aplikasi tidak pernah meminta akses internet.
**Selesa di mata:** kelipan ialah denyut perlahan, bukan strob, dan dimatikan secara lalai.

## Bina sendiri

Anda perlukan **JDK 17 atau lebih baharu** dan **Android SDK**. Aplikasi ini berjalan pada **Android 7.0 (API 24)** ke atas.

```bash
./gradlew :app:installDebug        # bina dan pasang pada telefon yang disambung
./gradlew :app:testDebugUnitTest   # jalankan ujian unit
```

Di Windows, guna `gradlew.bat`. Anda juga boleh membuka folder ini dalam Android Studio dan tekan **Run**.

<details>
<summary><b>Untuk pembangun</b></summary>

<br>

Kotlin 2.5, Jetpack Compose dan Material 3, satu aktiviti, tanpa pustaka pihak ketiga.

| Di mana | Apa |
|---|---|
| `SignConfig.kt` | Semua yang menerangkan papan tanda, dalam satu kelas data |
| `Presets.kt` | Rupa terbina dalam. Tambah satu `Preset` di sini dan ia muncul dalam galeri |
| `SignRenderer.kt` | Melukis teks sekali ke dalam peta bit: isian, sinar, garis luar, 3D, LED |
| `SignBackground.kt`, `ParticleField.kt` | Latar dan kesan |
| `SignDisplay.kt` | Menggerakkan teks siap pada setiap bingkai, tanpa gubah semula |
| `CheerScrollApp.kt` | Pratonton, skrin penuh, kunci dan kira detik |
| `StartTab.kt`, `EditorTabs.kt` | Penyunting |

</details>

## Idea akan datang

Simpan sebagai GIF · widget skrin utama · bentuk neon lukisan

---

<div align="center">

Dibuat oleh **DKLY** · [www.dkly.net](https://www.dkly.net)

[Dasar privasi](app/src/main/res/raw-ms/privacy.md) · [Terma penggunaan](app/src/main/res/raw-ms/terms.md) · [Penafian](app/src/main/res/raw-ms/disclaimer.md)

<sub>Ikon daripada [Material Symbols](https://fonts.google.com/icons), Apache License 2.0</sub>

</div>
