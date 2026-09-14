# NutriScan LTS

NutriScan LTS adalah aplikasi Android berbasis **WebView + Java** yang digunakan untuk melakukan analisis kandungan gizi makanan menggunakan teknologi **Artificial Intelligence (AI)**. Aplikasi ini menggabungkan antarmuka web (HTML, CSS, JavaScript) dengan implementasi native Android melalui JavaScript Bridge sehingga tetap ringan, cepat, dan kompatibel dengan perangkat Android berspesifikasi rendah.

Versi **LTS (Long Term Support)** difokuskan pada stabilitas, kompatibilitas jangka panjang, dan kemudahan pemeliharaan kode.

---

## Daftar Isi

- [Tentang Proyek](#tentang-proyek)
- [Fitur Utama](#fitur-utama)
- [Arsitektur Aplikasi](#arsitektur-aplikasi)
- [Struktur Proyek](#struktur-proyek)
- [Teknologi yang Digunakan](#teknologi-yang-digunakan)
- [Cara Kerja Scan](#cara-kerja-scan)
- [Persyaratan Sistem](#persyaratan-sistem)
- [Permission Android](#permission-android)
- [Penyimpanan Data](#penyimpanan-data)
- [Build Project](#build-project)
- [Roadmap](#roadmap)
- [Status Proyek](#status-proyek)
- [Lisensi](#lisensi)

---

## Tentang Proyek

NutriScan LTS dikembangkan sebagai aplikasi pemindai makanan berbasis AI yang mampu mengenali makanan dari gambar, kemudian menghasilkan informasi nutrisi secara otomatis.

Aplikasi tidak menggunakan backend khusus. Semua komunikasi dilakukan langsung antara aplikasi Android dan provider AI yang dipilih pengguna.

Tujuan utama proyek:

- Analisis makanan dari foto.
- Mendukung banyak provider AI dalam satu aplikasi.
- Penyimpanan riwayat scan secara lokal.
- Kompatibel dengan Android lama maupun baru.
- Struktur kode sederhana dan mudah dikembangkan.

---

## Fitur Utama

### Analisis makanan menggunakan AI

Pengguna dapat:

- Mengambil foto menggunakan kamera.
- Memilih gambar dari galeri.
- Mengirim gambar ke AI untuk dianalisis.

### Multi AI Provider

Provider yang didukung:

- Google Gemini
- OpenAI
- Groq
- DeepSeek

Aplikasi memiliki sistem fallback sehingga dapat berpindah ke provider lain ketika provider utama gagal atau terkena rate limit.

### Riwayat Scan

Semua hasil scan disimpan secara lokal menggunakan SQLite.

Data yang disimpan meliputi:

- Nama makanan.
- Ringkasan analisis AI.
- Lokasi gambar.
- Waktu scan.

### Manajemen API Key

Fitur:

- Menambahkan API Key.
- Mengubah API Key.
- Menghapus API Key.
- Mengaktifkan atau menonaktifkan provider tertentu.

### Dark Mode

Tema terang dan gelap tersedia dan disimpan secara lokal.

### Optimasi Perangkat Lama

Beberapa optimasi:

- Kompresi gambar sebelum upload.
- Resize gambar otomatis.
- UI ringan berbasis WebView.
- Font Awesome disimpan secara offline.

---

## Arsitektur Aplikasi

```text
Android (Java)
│
├── MainActivity
├── WebAppInterface
├── SQLite Database
├── AI Provider Manager
└── CameraCaptureActivity
        │
        ▼
WebView
│
├── HTML
├── CSS
└── JavaScript
    ├── Scan
    ├── Explore
    ├── Result
    └── Modal
```

Komunikasi antara JavaScript dan Android dilakukan menggunakan `@JavascriptInterface`.

---

## Struktur Proyek

```text
nutriscanLts/
├── app/
│   ├── src/main/
│   │   ├── assets/
│   │   │   ├── css/
│   │   │   ├── js/
│   │   │   ├── webfonts/
│   │   │   └── index.html
│   │   ├── java/com/nutriscan/beta/
│   │   │   ├── ai/
│   │   │   ├── bridge/
│   │   │   ├── camera/
│   │   │   ├── db/
│   │   │   ├── model/
│   │   │   ├── util/
│   │   │   └── MainActivity.java
│   │   ├── res/
│   │   └── AndroidManifest.xml
│   ├── build.gradle
│   └── proguard-rules.pro
├── build.gradle
└── settings.gradle
```

### Penjelasan Folder

| Folder | Fungsi |
|--------|--------|
| `assets/css` | Stylesheet aplikasi. |
| `assets/js` | Logika frontend aplikasi. |
| `assets/webfonts` | Font Awesome offline. |
| `ai` | Implementasi provider AI. |
| `bridge` | Komunikasi Java ↔ JavaScript. |
| `camera` | Kamera native Android. |
| `db` | SQLite helper dan DAO. |
| `model` | Model data aplikasi. |
| `util` | Helper HTTP, prompt AI, dan utilitas gambar. |
| `res` | Layout, drawable, string, dan resource Android. |

---

## Teknologi yang Digunakan

| Teknologi | Keterangan |
|-----------|------------|
| Java 7 | Native Android. |
| Android WebView | Engine UI aplikasi. |
| HTML5 | Tampilan aplikasi. |
| CSS3 | Styling antarmuka. |
| JavaScript (ES5) | Logika frontend. |
| SQLite | Database lokal. |
| Font Awesome | Ikon offline. |

---

## Cara Kerja Scan

1. Pengguna memilih kamera atau galeri.
2. Gambar dikompresi dan di-resize.
3. Gambar dikonversi menjadi Base64.
4. Prompt nutrisi dibuat di sisi Java.
5. AI provider menerima gambar.
6. Respons AI diparsing menjadi format aplikasi.
7. Data disimpan ke SQLite.
8. Halaman hasil ditampilkan.

---

## Persyaratan Sistem

| Komponen | Minimum |
|----------|---------|
| Android | 5.0 (API 21) |
| Target SDK | 31 |
| Bahasa Native | Java 7 |
| Internet | Diperlukan untuk analisis AI |

---

## Permission Android

Permission yang digunakan aplikasi:

- `android.permission.INTERNET`
- `android.permission.CAMERA`
- `android.permission.READ_EXTERNAL_STORAGE`
- `android.permission.WRITE_EXTERNAL_STORAGE`

Permission digunakan hanya untuk fitur aplikasi.

---

## Penyimpanan Data

NutriScan LTS menggunakan **SQLite** sebagai penyimpanan lokal.

Database menyimpan:

- API Key provider.
- Riwayat scan makanan.
- Metadata gambar.
- Hasil analisis AI.

Tidak ada server milik aplikasi yang menyimpan data pengguna.

---

## Build Project

Clone repository.

```bash
git clone https://github.com/reyhanaarch64/nutriscan-lts.git
```

Masuk ke folder proyek.

```bash
cd nutriscan-lts
```

Build menggunakan Android Studio atau AIDE.

---

## Roadmap

Fitur yang direncanakan:

- [ ] WebView Camera API.
- [ ] Auto fallback AI provider.
- [ ] Edit dan salin API Key.
- [ ] Riwayat scan yang dapat dibuka kembali.
- [ ] Peningkatan optimasi gambar.
- [ ] Perbaikan kompatibilitas Android lama.

---

## Status Proyek

**Status:** Active Development (LTS Branch)

Fokus pengembangan:

- Stabilitas aplikasi.
- Optimasi performa.
- Kompatibilitas provider AI.
- Perbaikan bug.

---

## Lisensi

Proyek ini merupakan perangkat lunak **open-source**. Informasi lisensi akan ditambahkan pada rilis resmi.
