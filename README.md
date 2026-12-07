<div align="center">

# 🔒 Mat Screen Lock

**Double tap the status bar → real Android screen lock → display off.**
Non-root. No ads. No internet. No analytics.

![Android](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203%20Expressive-4285F4?logo=jetpackcompose&logoColor=white)
![Root](https://img.shields.io/badge/Root-not%20required-success)

`com.rahmatsobrian.screenlock`

</div>

---

## ✨ Fitur

- 👆👆 **Double tap status bar untuk mengunci layar**: memakai `performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)`, kunci layar asli Android (setara tombol Power), bukan overlay hitam atau lock screen palsu.
- 🎚️ **Interval 150–600 ms** (default 300 ms) dan **sensitivitas** jarak antar ketukan.
- 🛡️ Anti trigger ganda (debounce) + reset gesture otomatis setelah timeout.
- 🔔 Notifikasi tetap bisa dibuka: swipe turun dari status bar diteruskan ke Notification Shade / Quick Settings.
- 🧠 Otomatis nonaktif saat device terkunci, layar mati, shade/Quick Settings terbuka, atau status bar disembunyikan (fullscreen) bila sistem melaporkannya.
- 🔄 Cek ulang setelah reboot/update + notifikasi jika Accessibility Service mati.
- 🎨 UI Material 3 Expressive, Dynamic Color, Light/Dark mode.
- 🪶 Ringan: tanpa foreground service, tanpa wakelock, tanpa polling, tanpa database.
- 🔋 Tombol pintas ke pengaturan Battery Optimization dan konfirmasi Auto Start.

## ⚙️ Cara kerja (penjelasan teknis jujur)

Aplikasi biasa **tidak bisa** membaca sentuhan yang masuk ke SystemUI (status bar), dan `AccessibilityEvent` tidak memberi event "tap" pada status bar. Karena itu aplikasi ini memakai cara yang benar-benar tersedia tanpa root:

1. `AccessibilityService` menambahkan jendela **`TYPE_ACCESSIBILITY_OVERLAY`** transparan setinggi status bar di bagian atas layar.
2. Jendela tipis ini menerima sentuhan di area status bar dan mendeteksi **double tap**.
3. Saat double tap terdeteksi → `performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)` → layar benar-benar terkunci oleh sistem.
4. Karena strip ini menerima sentuhan lebih dulu, **swipe turun** diteruskan lewat `GLOBAL_ACTION_NOTIFICATIONS` (atau `GLOBAL_ACTION_QUICK_SETTINGS` bila swipe dari 1/3 kanan atau memakai dua jari).

### Keterbatasan yang perlu kamu tahu

| Hal | Penjelasan |
|---|---|
| Animasi tarik shade | Shade dibuka lewat global action (langsung terbuka), bukan mengikuti jari seperti gesture asli. |
| Deteksi shade terbuka | Berupa heuristik (jendela sistem yang tinggi dan lebar; nav bar samping di landscape diabaikan). Bisa berbeda per ROM; kalau salah deteksi, double tap hanya nonaktif sementara. |
| Fullscreen/immersive | Strip otomatis tidak menerima sentuhan saat status bar tersembunyi (fullscreen), jadi ketukan di tepi atas aplikasi tidak memicu lock. Dipakai dua sinyal (insets + jendela probe). Sinyal baru dipercaya setelah pernah melihat status bar tampil sekali (otomatis, saat kamu membuka layar normal). Saat status bar muncul sementara karena digeser, double tap tetap bisa mengunci. Landscape dengan status bar tetap tampil tetap berfungsi normal. Perilaku bisa berbeda per ROM. |
| `canRetrieveWindowContent` | Dibutuhkan agar daftar jendela (untuk deteksi shade) bisa dibaca. Aplikasi **tidak membaca, menyimpan, atau mengirim** isi layar. |
| Auto Start | Android tidak mengizinkan app mengaktifkan AccessibilityService sendiri. Pengguna harus mengaktifkannya manual; setelah itu sistem yang memulihkannya saat reboot. |
| Android 13+ | APK di luar Play Store butuh **Allow restricted settings** (App info → ⋮) sebelum Accessibility bisa dinyalakan. |
| Target SDK | Dikompilasi dengan SDK 36 (Android 16). Android 17/18 berjalan lewat mode kompatibilitas; naikkan `compileSdk`/`targetSdk` bila SDK barunya sudah stabil di AGP yang kamu pakai. |

> ⚠️ **Status pengujian:** source code ini ditulis tanpa bisa membangun/menjalankan di perangkat nyata. Perilaku double tap, swipe shade, dan fullscreen **belum diuji**. Lakukan checklist pengujian di bawah sebelum mengandalkannya.

## 🚀 Instalasi & aktivasi

1. Install APK (dari Telegram / GitHub Actions artifact).
2. Android 13+: buka **App info → ⋮ → Allow restricted settings**.
3. Buka **Mat Screen Lock → Enable Accessibility** → pilih *Mat Screen Lock* → nyalakan.
4. Tekan **Test Lock Screen** untuk memastikan layar benar-benar terkunci.
5. Double tap status bar. 🎉
6. Di aplikasi, atur Battery Optimization ke tanpa batasan dan aktifkan Auto Start di pengaturan ROM kamu.

## 🏗️ Build lewat GitHub Actions (release only)

Workflow: [`.github/workflows/build-release.yml`](.github/workflows/build-release.yml)

- Build **release** saja: `isMinifyEnabled = true` (R8) + `isShrinkResources = true`.
- Setelah selesai, APK langsung dikirim ke **Telegram** dan juga disimpan sebagai artifact (14 hari).
- Jalan otomatis saat push ke `main`/`master`, atau manual lewat **Actions → Run workflow**.

### Secret yang wajib

Repo → **Settings → Secrets and variables → Actions → New repository secret**

| Secret | Isi |
|---|---|
| `TG_BOT_TOKEN` | Token bot dari [@BotFather](https://t.me/BotFather) |
| `TG_CHAT_ID` | ID chat/channel/grup tujuan (bot harus sudah di-start / jadi admin channel) |

### Signing

APK ditandatangani dengan `app/release-key.jks` (alias, password keystore, dan password key: `rahmatsobrian`), sudah di-hardcode di `app/build.gradle.kts`. Aman hanya karena repo ini **private**; jangan dijadikan public tanpa mengganti keystore.

## 🛠️ Build lokal

Butuh JDK 17, Android SDK 36, dan Gradle 8.14+ (project ini tidak menyertakan Gradle wrapper; jalankan `gradle wrapper` sekali bila ingin `./gradlew`).

```bash
gradle :app:assembleRelease
# hasil: app/build/outputs/apk/release/
```

Hasilnya otomatis ditandatangani dengan `app/release-key.jks`.

## 🗂️ Struktur project

```
.
├── .github/workflows/build-release.yml
├── app/
│   ├── build.gradle.kts
│   ├── release-key.jks
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/rahmatsobrian/screenlock/
│       │   ├── MainActivity.kt
│       │   ├── AccessibilityService.kt   # LockAccessibilityService
│       │   ├── StatusBarTouchView.kt     # deteksi double tap / swipe
│       │   ├── BootReceiver.kt           # boot + notifikasi pengingat
│       │   ├── SettingsRepository.kt     # SharedPreferences
│       │   ├── SystemStatus.kt
│       │   ├── DashboardScreen.kt
│       │   └── Theme.kt
│       └── res/ (xml/accessibility_service_config.xml, ikon, tema)
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## 🔐 Permission

| Permission | Alasan |
|---|---|
| `BIND_ACCESSIBILITY_SERVICE` | Deklarasi service (hanya sistem yang boleh bind) |
| `RECEIVE_BOOT_COMPLETED` | Cek status service setelah reboot |
| `POST_NOTIFICATIONS` | Pengingat jika Accessibility mati |

Tanpa root, tanpa Device Admin, tanpa internet.

## ✅ Checklist pengujian

- [ ] Android 10, 11, 12, 13, 14, 15, 16 (dan 17/18 bila tersedia)
- [ ] Perangkat non-root, beberapa ROM (HyperOS, ColorOS, One UI, AOSP)
- [ ] Launcher pihak ketiga
- [ ] Double tap di Home dan di dalam aplikasi lain
- [ ] Swipe turun membuka notifikasi / Quick Settings, shade terbuka bisa disentuh normal
- [ ] Fullscreen (video/game) tidak terblokir sentuhannya di tepi atas
- [ ] Landscape dan rotasi layar
- [ ] Setelah reboot, app di background, dan setelah dihapus dari Recents
- [ ] Layar benar-benar mati + keyguard aktif setelah double tap

---

<div align="center">Dibuat oleh <b>Rahmat Sobrian</b></div>
