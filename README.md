<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="112" height="112" alt="Movin' Logo" />
</p>

<h1 align="center">Movin'</h1>

<p align="center">
  Aplikasi <b>Exercise & Workout Progress Tracker</b> Android native yang ringan (~485 KB termasuk font & SFX lokal), cepat, dan berjalan <b>100% offline</b> tanpa izin internet maupun iklan.
</p>

<p align="center">
  <a href="https://github.com/manggaw/Movin/raw/main/Movin.apk"><b>⬇️ Download Movin.apk (v1.1)</b></a>
</p>

---

## Fitur Utama

- **Dashboard Harian & Indikator Mingguan**
  - Sapaan acak otomatis (120 variasi Pagi, Siang, Sore, Malam) setiap kali aplikasi dibuka serta hari & tanggal aktif di *top bar*.
  - Ceklis latihan cepat 1-ketuk sesuai jadwal hari ini dengan efek suara bel *"ting!"*, atau ketuk kartu latihan untuk mencatat angka aktual (*set, repetisi, beban kg, durasi menit, jarak km*, serta catatan latihan).
  - Indikator hari aktif mingguan (`Sen` – `Min`) yang dapat diklik untuk langsung membuka riwayat *read-only* hari tersebut.
- **Kartu Streak Interaktif**
  - Menghitung *streak* hari latihan beruntun secara otomatis beserta rekor *streak* terbaik.
  - Dilengkapi ilustrasi maskot kucing mengangkat *barbell* yang merespons ketukan dengan animasi *flexing* otot, kedipan mata, efek kobaran api, serta efek suara lokal.
- **Progres Latihan & Riwayat Latihan Terpisah**
  - **Progres Latihan**: diagram garis (*line chart*) aktivitas 7 hari terakhir, pengaturan target mingguan (`1–7` hari/minggu), deteksi **Rekor Baru (PR)** otomatis, dan indikator tren performa.
  - **Riwayat Latihan**: ringkasan *read-only* yang dikelompokkan berdasarkan hari untuk melihat olahraga yang dilakukan dan yang terlewat.
- **Kelola Jadwal Mingguan & Urutkan Program Olahraga**
  - Pengelompokan kontainer jadwal mingguan per hari (**Hari Senin** – **Hari Minggu** & **Setiap Hari**) yang dapat dibuka/tutup agar daftar tetap rapi.
  - Form ringkas berbasis *Dropdown* untuk **Hari**, **Sesi Latihan**, **Kategori** (`Kekuatan`, `Kardio`, `Core`, `Fleksibilitas`), **Tipe Pengukuran** (**Set & Rep** / **Durasi**), dan **Posisi Urutan**.
  - Pengaturan urutan prioritas latihan secara *drag-and-drop* (`⋮⋮`) maupun tombol naik/turun.
- **Profil Pengguna & Backup Lokal (`.json`)**
  - Kustomisasi nama panggilan dan foto profil bundar (*auto-crop* lokal tanpa izin akses penyimpanan).
  - Ekspor & impor seluruh data latihan, riwayat sesi, target mingguan, dan foto profil ke file `.json` lokal di perangkat.

---

## Spesifikasi Teknis

| Komponen | Detail |
| :--- | :--- |
| **Package ID** | `id.movin.app` |
| **Versi** | `1.1` (`versionCode 2`) |
| **Minimum Android** | Android 8.0 Oreo (`API 26`) |
| **Target SDK** | Android 14 (`API 34`) |
| **Bahasa & UI** | Pure Java + Native Android Views & Custom `Canvas` (Zero WebView / Zero External Dependencies) |
| **Izin Aplikasi** | `0` (*Zero Permissions*) |

### Palet Warna

| Warna | Hex | Penggunaan |
| :--- | :--- | :--- |
| Smoky Obsidian | `#0D0A0B` | Latar utama & teks kontras di atas aksen |
| Charcoal Slate | `#454955` | Border, permukaan kartu sekunder & elemen netral |
| Soft Magnolia | `#F3EFF5` | Teks utama & highlight |
| Athletic Lime | `#72B01D` | Aksen utama, tombol aksi, grafik garis & indikator aktif |
| Forest Turf | `#3F7D20` | Aksen sekunder & gradasi kartu |

---

## Struktur Proyek

```text
movin/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/id/movin/app/
│       │   ├── MainActivity.java
│       │   ├── data/WorkoutRepository.java
│       │   ├── model/
│       │   │   ├── ExerciseItem.java
│       │   │   └── WorkoutLog.java
│       │   ├── ui/
│       │   │   ├── AnimatedGradientBgView.java
│       │   │   ├── AvatarView.java
│       │   │   ├── BurningCatStreakView.java
│       │   │   ├── DragReorderListView.java
│       │   │   ├── DropdownField.java
│       │   │   ├── ExerciseCardView.java
│       │   │   ├── IconView.java
│       │   │   ├── SidebarDrawerLayout.java
│       │   │   ├── Theme.java
│       │   │   └── WeeklyChartView.java
│       │   └── util/
│       │       ├── JsonMini.java
│       │       └── WorkoutLogic.java
│       └── res/
├── scripts/
│   ├── build_apk.py
│   ├── fetch_fonts.py
│   ├── generate_android_icons.py
│   ├── generate_sfx.py
│   ├── TestSuite.java
│   └── verify_apk.py
├── Movin.apk
└── settings.gradle
```

---

## Cara Build & Verifikasi Mandiri

Pastikan **Python 3.8+** dan **JDK (Java)** sudah terpasang di sistem, serta Android SDK (`build-tools` & `platforms;android-34`) tersedia di `.sdk-cache/`:

```bash
# 1. Regenerasi ikon aplikasi (opsional)
python scripts/generate_android_icons.py

# 2. Build & sign Movin.apk (v1 + v2 + v3 signature)
python scripts/build_apk.py

# 3. Jalankan unit test JVM & verifikasi integritas APK
python scripts/verify_apk.py
```
