# NutriScan LTS

NutriScan LTS adalah aplikasi Android untuk menganalisis makanan menggunakan AI langsung dari kamera atau gambar yang dipilih pengguna. Aplikasi ini dirancang agar ringan, berjalan di Android lama, dan mendukung beberapa provider AI dengan sistem API Key yang dapat diganti langsung dari aplikasi.

Versi **LTS (Long Term Support)** merupakan versi yang lebih stabil dan menjadi pengembangan utama dari NutriScan.

---

## Fitur

- Scan makanan menggunakan kamera.
- Upload gambar dari galeri.
- Analisis nutrisi menggunakan AI.
- Riwayat hasil scan tersimpan secara lokal (SQLite).
- Mendukung beberapa API Key untuk setiap provider.
- Otomatis mencoba API Key berikutnya jika API sebelumnya gagal atau sudah limit.
- Hasil scan dapat dibuka kembali dari halaman riwayat.

---

## Provider AI

NutriScan LTS mendukung **3 provider AI**.

| Provider | Status |
|----------|--------|
| Gemini | Direkomendasikan |
| Groq | Didukung |
| OpenAI | Didukung |

### Kenapa Gemini direkomendasikan?

Gemini menjadi provider utama yang direkomendasikan karena:

- API Key relatif lebih stabil.
- Jawaban lebih konsisten untuk analisis makanan dan nutrisi.
- Mendukung input gambar (Vision).
- Mudah digunakan tanpa batasan yang terlalu ketat.

### OpenAI

- Mendukung analisis gambar.
- Membutuhkan API Key dari OpenAI.
- Sebagian besar model Vision menggunakan API berbayar.

### Groq

- Mendukung model Vision tertentu.
- Memiliki batas penggunaan (rate limit) yang lebih ketat dibanding Gemini.
- Cocok sebagai provider cadangan.

> **DeepSeek sudah dihapus** dari NutriScan LTS karena saat ini belum menyediakan dukungan Vision yang digunakan aplikasi ini.

---

## Kamera

Versi LTS membawa peningkatan besar pada kamera.

### Fitur baru

- Flash (senter) dapat diaktifkan atau dimatikan langsung dari kamera.
- Mode fokus agar objek makanan lebih mudah ditangkap dengan jelas.
- Menggunakan resolusi kamera tertinggi yang tersedia di perangkat.
- Preview kamera tetap dioptimalkan agar hasil foto lebih tajam.

Perubahan ini meningkatkan kualitas analisis AI karena gambar yang dikirim memiliki detail lebih tinggi dibanding versi sebelumnya.

---

## Cara menggunakan

1. Buka aplikasi.
2. Pilih provider AI (disarankan Gemini).
3. Masukkan API Key.
4. Ambil foto makanan atau pilih gambar dari galeri.
5. Tekan **Scan**.
6. AI akan mengembalikan informasi nutrisi makanan.

---

## Penyimpanan Data

Semua data disimpan secara lokal menggunakan SQLite.

Data yang disimpan meliputi:

- Riwayat scan.
- Informasi nutrisi hasil AI.
- API Key untuk setiap provider.

Tidak diperlukan server tambahan untuk menyimpan riwayat.

---

## Teknologi yang digunakan

- Java 7
- Android SDK
- CameraX
- SQLite
- HTML, CSS, dan JavaScript (WebView Interface)
- Gemini API
- Groq API
- OpenAI API

---

## Persyaratan

- Android 6.0 (Marshmallow) atau lebih baru.
- Koneksi internet untuk proses analisis AI.
- API Key dari salah satu provider yang didukung.

---

## Catatan

NutriScan LTS merupakan proyek pribadi yang dikembangkan sebagai aplikasi analisis nutrisi berbasis AI dengan fokus pada kompatibilitas Android lama, penggunaan yang ringan, dan dukungan beberapa provider AI tanpa bergantung pada satu layanan saja.
