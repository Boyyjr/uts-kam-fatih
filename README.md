# UTS Keamanan Aplikasi Mobile - Secure Notes

## 👤 Identitas Mahasiswa
* **Nama:** Akhmad Fatih Jalaluddin Rumi
* **NIM:** 1002240031
* **Program Studi:** Teknologi Informasi
* **Mata Kuliah:** Keamanan Aplikasi Mobile (TI222)
* **Institusi:** Institut Teknologi Tangerang Selatan (ITTS)

## 📱 Deskripsi Proyek
Repositori ini berisi kode sumber (*source code*) untuk prototipe aplikasi mobile **"Secure Notes"**. Proyek ini dikembangkan sebagai pemenuhan tugas praktik Ujian Tengah Semester (UTS) mata kuliah Keamanan Aplikasi Mobile.

Aplikasi ini dirancang untuk mendemonstrasikan penyimpanan catatan secara aman dengan mengedepankan perlindungan data lokal (*Data-at-Rest*). 

**Mekanisme Keamanan Utama:**
1. **Hashing PIN:** Mengamankan PIN masuk (*login*) pengguna menggunakan algoritma *hashing* sehingga kredensial tidak pernah tersimpan dalam bentuk *plaintext*.
2. **Enkripsi Database:** Melindungi kerahasiaan (*confidentiality*) isi catatan menggunakan enkripsi kriptografi modern (seperti AES) sebelum dimasukkan ke dalam basis data SQLite. Hal ini mencegah kebocoran data apabila file `.db` diekstrak secara paksa dari perangkat.

## 🛠️ Cara Menjalankan
1. *Clone* repositori ini ke komputer lokal:
   ```bash
   git clone https://github.com/Boyyjr/uts-kam-fatih.git
   ```
2. Buka folder proyek menggunakan editor kode pilihan (VS Code / Android Studio).
3. Hubungkan perangkat fisik Android melalui kabel USB (pastikan *USB Debugging* aktif).
4. Lakukan instalasi langsung ke perangkat menggunakan Gradle:
   ```bash
   ./gradlew installDebug