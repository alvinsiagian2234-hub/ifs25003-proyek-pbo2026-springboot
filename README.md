# DefectWise

> **Sistem Informasi Manajemen dan Pengendalian Mutu Produksi Konveksi Berbasis Web dengan Pencatatan Inspeksi, Klasifikasi Kecacatan Produk, Analisis Pola Kerusakan, serta Rekomendasi Tindakan Perbaikan Berbasis Artificial Intelligence**

<p align="center">
  <strong>Quality Inspection • Defect Analysis • Corrective Action • AI-Assisted Decisions</strong>
</p>

<p align="center">
  <em>Dokumentasi rancangan dan acuan implementasi Proyek Akhir Pemrograman Berorientasi Objek (PBO) 2026.</em>
</p>

---

## Daftar Isi

1. [Ringkasan Proyek](#1-ringkasan-proyek)
2. [Latar Belakang](#2-latar-belakang)
3. [Permasalahan yang Diselesaikan](#3-permasalahan-yang-diselesaikan)
4. [Solusi yang Ditawarkan](#4-solusi-yang-ditawarkan)
5. [Tujuan dan Manfaat](#5-tujuan-dan-manfaat)
6. [Ruang Lingkup dan Batasan](#6-ruang-lingkup-dan-batasan)
7. [Target Pengguna dan Hak Akses](#7-target-pengguna-dan-hak-akses)
8. [Alur Bisnis Utama](#8-alur-bisnis-utama)
9. [Fitur dan Kebutuhan Fungsional](#9-fitur-dan-kebutuhan-fungsional)
10. [Aturan Bisnis dan Validasi](#10-aturan-bisnis-dan-validasi)
11. [Indikator dan Perhitungan Kualitas](#11-indikator-dan-perhitungan-kualitas)
12. [Integrasi Artificial Intelligence](#12-integrasi-artificial-intelligence)
13. [Arsitektur Sistem](#13-arsitektur-sistem)
14. [Struktur Direktori](#14-struktur-direktori)
15. [Desain Domain dan Entitas](#15-desain-domain-dan-entitas)
16. [Desain Database](#16-desain-database)
17. [Rancangan Antarmuka](#17-rancangan-antarmuka)
18. [Teknologi yang Digunakan](#18-teknologi-yang-digunakan)
19. [Persyaratan Sistem](#19-persyaratan-sistem)
20. [Konfigurasi Environment](#20-konfigurasi-environment)
21. [Instalasi dan Menjalankan Aplikasi](#21-instalasi-dan-menjalankan-aplikasi)
22. [Pengelolaan File dan Gambar Bukti](#22-pengelolaan-file-dan-gambar-bukti)
23. [Strategi Testing dan JaCoCo](#23-strategi-testing-dan-jacoco)
24. [CI/CD dengan Jenkins](#24-cicd-dengan-jenkins)
25. [Analisis Kualitas dengan SonarQube dan Trivy](#25-analisis-kualitas-dengan-sonarqube-dan-trivy)
26. [Deployment ke Delcom](#26-deployment-ke-delcom)
27. [Skenario Demonstrasi](#27-skenario-demonstrasi)
28. [Rencana Pengerjaan](#28-rencana-pengerjaan)
29. [Kriteria Penerimaan](#29-kriteria-penerimaan)
30. [Keamanan dan Privasi Data](#30-keamanan-dan-privasi-data)
31. [Penanganan Kesalahan](#31-penanganan-kesalahan)
32. [Troubleshooting](#32-troubleshooting)
33. [Penggunaan AI dan Integritas Akademik](#33-penggunaan-ai-dan-integritas-akademik)
34. [Pengembangan Selanjutnya](#34-pengembangan-selanjutnya)
35. [Glosarium](#35-glosarium)
36. [Status Implementasi](#36-status-implementasi)
37. [Lisensi dan Kontribusi](#37-lisensi-dan-kontribusi)

---

## 1. Ringkasan Proyek

**DefectWise** adalah aplikasi web untuk membantu usaha konveksi mengelola proses pengendalian mutu produk secara terstruktur. Aplikasi mencatat produk dan batch produksi, menyimpan hasil inspeksi, mengelompokkan kecacatan yang ditemukan, menyimpan bukti pemeriksaan, serta memantau tindakan perbaikan.

DefectWise dilengkapi integrasi **Artificial Intelligence (AI)** untuk membantu petugas memahami deskripsi kecacatan, memperoleh saran kategori dan tingkat keparahan, membaca pola kecacatan pada riwayat inspeksi, serta mendapatkan rekomendasi tindakan perbaikan. Hasil AI merupakan **rekomendasi pendukung** dan harus ditinjau oleh petugas Quality Control (QC), bukan keputusan otomatis yang menggantikan pemeriksaan manusia.

| Informasi | Keterangan |
|---|---|
| Nama aplikasi | DefectWise |
| Domain | Pengendalian mutu produksi konveksi / garment |
| Platform | Aplikasi web |
| Pengguna utama | Administrator, petugas QC, operator produksi |
| Data utama | Produk, pesanan produksi, batch, inspeksi, temuan kecacatan, tindakan perbaikan |
| Fitur AI | Klasifikasi saran kecacatan, analisis pola, rekomendasi tindakan |
| Bahasa implementasi | Java 25 |
| Framework backend/UI | Spring Boot 4.1.2 dan Vaadin 25.3.4 |
| Database | PostgreSQL melalui JDBC |
| Database pengujian | H2 dalam mode kompatibilitas PostgreSQL |
| Arsitektur | Clean Architecture dengan Dependency Rule |

> **Status dokumen:** README ini merupakan spesifikasi rancangan dan panduan implementasi. Daftar fitur, halaman, tabel, dan alur di bawah adalah target yang perlu diwujudkan dan diverifikasi selama pengembangan. Jangan menganggap fitur telah selesai hanya karena sudah tercantum di dokumen ini.

## 2. Latar Belakang

Dalam usaha konveksi, proses produksi pakaian melibatkan beberapa tahapan, seperti pemotongan bahan, penjahitan, pemasangan komponen, finishing, dan pemeriksaan akhir. Pada setiap tahapan, produk dapat mengalami kecacatan, misalnya jahitan tidak rapi, ukuran tidak sesuai, kain berlubang, noda, warna tidak konsisten, atau aksesori yang tidak terpasang dengan benar.

Apabila hasil pemeriksaan hanya dicatat secara manual atau tersebar dalam beberapa dokumen, pengelola produksi akan kesulitan memperoleh gambaran mutu secara menyeluruh. Riwayat inspeksi juga sulit dibandingkan antarbatch, jenis produk, maupun periode produksi. Akibatnya, kecacatan yang berulang dapat terlambat dikenali dan tindakan perbaikannya tidak terdokumentasi dengan baik.

DefectWise dirancang untuk mengubah proses tersebut menjadi pencatatan digital yang terpusat. Setiap pemeriksaan dihubungkan dengan batch produksi, petugas yang melakukan pemeriksaan, jumlah produk yang diperiksa, hasil akhir pemeriksaan, kategori kecacatan, bukti foto, dan tindakan perbaikan.

AI digunakan untuk membantu meringkas informasi dan menghasilkan rekomendasi berdasarkan data yang tersedia. Keputusan penerimaan, pengerjaan ulang, atau penolakan produk tetap mengikuti prosedur QC dan persetujuan petugas yang berwenang.

## 3. Permasalahan yang Diselesaikan

DefectWise berfokus pada permasalahan berikut:

1. **Pencatatan inspeksi belum terpusat.** Data pemeriksaan dapat tersebar dan sulit ditelusuri kembali.
2. **Klasifikasi kecacatan belum konsisten.** Petugas dapat menggunakan istilah berbeda untuk jenis cacat yang sama.
3. **Riwayat kecacatan sulit dianalisis.** Pengelola kesulitan mengetahui jenis cacat yang sering muncul pada produk atau batch tertentu.
4. **Bukti pemeriksaan tidak terdokumentasi secara sistematis.** Foto dan catatan kecacatan perlu terhubung dengan inspeksi yang benar.
5. **Tindak lanjut tidak selalu terlacak.** Rekomendasi perbaikan perlu memiliki penanggung jawab, tenggat, dan status penyelesaian.
6. **Evaluasi mutu membutuhkan waktu.** Rekapitulasi manual menyulitkan pemantauan tingkat penerimaan, pengerjaan ulang, dan penolakan produk.
7. **Data belum dimanfaatkan untuk memberikan wawasan.** Riwayat inspeksi dapat digunakan untuk mengenali pola dan mendukung keputusan perbaikan.

## 4. Solusi yang Ditawarkan

DefectWise menyediakan satu alur kerja dari pencatatan produksi hingga evaluasi hasil perbaikan.

| Kebutuhan | Solusi DefectWise |
|---|---|
| Data produk dan produksi | Master produk, pesanan produksi, dan batch produksi |
| Pemeriksaan mutu | Form inspeksi dengan jumlah diperiksa dan hasil pemeriksaan |
| Dokumentasi kecacatan | Kategori cacat, deskripsi, tingkat keparahan, dan foto bukti |
| Evaluasi mutu | Dashboard, grafik, filter, dan laporan berdasarkan periode |
| Tindak lanjut | Corrective action dengan penanggung jawab dan status |
| Analisis pola | Ringkasan kecacatan berdasarkan data inspeksi |
| Dukungan AI | Saran kategori, dugaan penyebab, dan rekomendasi tindakan |

### Prinsip desain

- **Data-first:** AI hanya menganalisis data yang relevan dan tersedia di sistem.
- **Human-in-the-loop:** hasil AI harus dapat ditinjau, diterima, diubah, atau ditolak oleh petugas.
- **Traceability:** setiap inspeksi dan tindakan perbaikan dapat ditelusuri ke batch serta pengguna yang bertanggung jawab.
- **Consistency:** kategori, status, dan aturan kuantitas menggunakan nilai yang tervalidasi.
- **Testability:** business rule berada di domain/use case dan dapat diuji tanpa menjalankan UI atau layanan AI eksternal.
- **Maintainability:** kode dibagi berdasarkan layer Clean Architecture.

## 5. Tujuan dan Manfaat

### 5.1 Tujuan

1. Mengembangkan aplikasi web untuk mengelola inspeksi dan pengendalian mutu produk konveksi.
2. Menyediakan pencatatan kecacatan produk yang terstruktur dan dapat ditelusuri.
3. Menyajikan ringkasan mutu produksi berdasarkan data inspeksi.
4. Memudahkan pemantauan tindakan perbaikan sampai diverifikasi.
5. Memanfaatkan AI untuk memberikan saran klasifikasi, analisis pola, dan rekomendasi perbaikan.
6. Menerapkan Clean Architecture, JDBC, automated testing, CI/CD, analisis kualitas kode, dan deployment sesuai ketentuan proyek PBO 2026.

### 5.2 Manfaat

**Bagi administrator/pengelola:** memperoleh gambaran mutu produksi dan kemajuan tindak lanjut.

**Bagi petugas QC:** mencatat inspeksi, mendokumentasikan bukti, dan meninjau rekomendasi analisis.

**Bagi operator produksi:** mengetahui temuan yang perlu diperbaiki dan memperbarui progres tindakan yang ditugaskan.

**Bagi organisasi:** memiliki riwayat inspeksi yang lebih konsisten sebagai bahan evaluasi proses produksi.

## 6. Ruang Lingkup dan Batasan

### 6.1 Termasuk dalam ruang lingkup

- Autentikasi dan pembagian hak akses.
- Pengelolaan data produk konveksi.
- Pengelolaan pesanan produksi dan batch produksi.
- Pengelolaan kategori kecacatan.
- Pencatatan inspeksi awal, selama proses, akhir, dan pemeriksaan ulang.
- Pencatatan jumlah produk diterima, perlu rework, dan ditolak.
- Dokumentasi deskripsi serta foto bukti kecacatan.
- Dashboard dan laporan mutu.
- Pengelolaan corrective action.
- Analisis anomali/pola berbasis data yang tersedia.
- Integrasi AI melalui endpoint OpenAI-compatible.
- Testing, JaCoCo, Jenkins, SonarQube, Trivy, dan deployment Delcom.

### 6.2 Batasan versi awal

1. Aplikasi berfokus pada pengendalian mutu produk konveksi, bukan sistem ERP atau akuntansi perusahaan.
2. Data inspeksi pada tahap awal dimasukkan oleh pengguna melalui form web. Integrasi mesin produksi atau sensor otomatis bukan kebutuhan wajib.
3. Klasifikasi AI awal menggunakan deskripsi teks temuan dan daftar kategori yang telah disediakan. Analisis foto otomatis hanya dapat ditambahkan apabila model dan endpoint yang digunakan mendukung input gambar serta telah diuji.
4. AI tidak menentukan kelulusan produk secara otomatis.
5. Rekomendasi AI tidak menggantikan standar mutu, SOP, atau keputusan petugas QC.
6. Analisis pola hanya dapat dianggap bermakna apabila data historis cukup dan sebanding. Sistem harus menampilkan peringatan ketika jumlah data belum memadai.
7. Aplikasi tidak melakukan pengukuran fisik kain, ukuran, warna, atau kekuatan jahitan secara otomatis.
8. Perhitungan dashboard menggunakan data transaksi yang tersimpan; AI tidak menjadi sumber perhitungan kuantitas utama.

### 6.3 Di luar ruang lingkup awal

- Integrasi langsung ke mesin jahit atau mesin pemotong.
- Computer vision otomatis untuk semua jenis kecacatan.
- Prediksi biaya produksi dan akuntansi.
- Pengadaan bahan baku dan manajemen gudang menyeluruh.
- Integrasi dengan sistem pelanggan eksternal.
- Penentuan standar mutu industri secara otomatis.

## 7. Target Pengguna dan Hak Akses

DefectWise menggunakan tiga role utama. Setiap pemeriksaan otorisasi dilakukan di use case/service dan lapisan UI; menyembunyikan tombol saja tidak dianggap sebagai pengamanan yang cukup.

| Role | Tanggung jawab | Hak akses utama |
|---|---|---|
| `ADMIN` | Mengelola sistem dan master data | Manajemen pengguna, produk, pesanan, batch, kategori cacat, seluruh inspeksi, laporan, dan konfigurasi operasional |
| `QC_INSPECTOR` | Melakukan pemeriksaan mutu | Melihat data produksi, membuat dan mengubah inspeksi sesuai status, mencatat temuan, meminta analisis AI, dan memvalidasi hasil inspeksi |
| `PRODUCTION_OPERATOR` | Menjalankan produksi dan menindaklanjuti temuan | Melihat batch yang ditugaskan, melihat corrective action, memperbarui progres tindakan, dan mengirim catatan penyelesaian |

### 7.1 Matriks akses

| Fitur | ADMIN | QC_INSPECTOR | PRODUCTION_OPERATOR |
|---|:---:|:---:|:---:|
| Dashboard | Ya | Ya | Ya, ringkasan terbatas |
| Kelola pengguna | Ya | Tidak | Tidak |
| Kelola produk | Ya | Lihat | Lihat |
| Kelola pesanan/batch | Ya | Lihat | Lihat/ubah status yang ditugaskan |
| Kelola kategori cacat | Ya | Lihat | Lihat |
| Membuat inspeksi | Ya | Ya | Tidak |
| Mengubah inspeksi draft | Ya | Milik sendiri/diizinkan | Tidak |
| Submit/review inspeksi | Ya | Ya | Tidak |
| Meminta analisis AI | Ya | Ya | Tidak |
| Membuat corrective action | Ya | Ya | Tidak |
| Memperbarui tindakan yang ditugaskan | Ya | Ya | Ya |
| Memverifikasi tindakan | Ya | Ya | Tidak |
| Melihat laporan mutu | Ya | Ya | Ringkasan terbatas |

> Hak akses final harus diterapkan konsisten pada semua entry point. Pengguna tidak boleh mengubah role sendiri melalui form registrasi atau profile.

## 8. Alur Bisnis Utama

### 8.1 Alur dari produksi hingga tindakan perbaikan

```mermaid
flowchart TD
    A[Admin membuat data produk] --> B[Admin membuat pesanan produksi]
    B --> C[Admin/operator membuat batch]
    C --> D[Operator menjalankan produksi]
    D --> E[QC membuat inspeksi]
    E --> F[QC mencatat kuantitas hasil inspeksi]
    F --> G[QC mencatat temuan kecacatan dan bukti]
    G --> H[Validasi aturan bisnis]
    H --> I[Data inspeksi disimpan]
    I --> J[Analisis pola dan permintaan analisis AI]
    J --> K[QC meninjau saran AI]
    K --> L{Perlu tindakan perbaikan?}
    L -- Ya --> M[Corrective action dibuat dan ditugaskan]
    M --> N[Operator melakukan perbaikan]
    N --> O[QC melakukan verifikasi]
    O --> P{Tindakan efektif?}
    P -- Tidak --> M
    P -- Ya --> Q[Tindakan ditutup]
    L -- Tidak --> R[Inspeksi selesai]
    Q --> S[Dashboard dan laporan diperbarui]
    R --> S
```

### 8.2 Langkah operasional

1. Administrator mendaftarkan produk, misalnya kaos, kemeja, jaket, atau celana.
2. Administrator membuat pesanan produksi yang berisi produk dan jumlah target.
3. Pesanan dibagi menjadi satu atau lebih batch produksi.
4. Operator memperbarui progres batch sesuai pekerjaan yang dilakukan.
5. Petugas QC memilih batch dan membuat inspeksi.
6. QC memasukkan jumlah produk yang diperiksa serta jumlah diterima, rework, dan ditolak.
7. QC menambahkan temuan: kategori cacat, jumlah unit terdampak, tingkat keparahan, deskripsi, dan foto bukti.
8. Sistem memvalidasi konsistensi angka dan menyimpan inspeksi.
9. QC dapat meminta analisis AI setelah data cukup.
10. QC meninjau saran AI dan membuat corrective action jika diperlukan.
11. Operator memperbarui status tindakan yang ditugaskan.
12. QC memverifikasi hasil tindakan dan menutupnya apabila memenuhi kriteria.
13. Dashboard dan laporan memperlihatkan kondisi mutu berdasarkan data terbaru.

### 8.3 Contoh kasus

Sebuah batch memproduksi 500 kaos. QC mengambil 100 unit untuk diperiksa. Dari 100 unit tersebut, 82 diterima, 12 perlu pengerjaan ulang, dan 6 ditolak. QC menemukan jahitan terbuka pada beberapa unit serta noda pada sebagian unit lain. Setiap temuan dicatat dengan kategori, jumlah unit terdampak, deskripsi, dan foto bukti. AI kemudian membantu merangkum pola temuan dan memberi saran tindakan. QC menentukan tindakan yang disetujui dan menugaskannya kepada operator.

Angka pada contoh ini hanya ilustrasi untuk menjelaskan alur; bukan standar kelulusan atau ambang mutu universal.

## 9. Fitur dan Kebutuhan Fungsional

### 9.1 Autentikasi dan akun

- Login menggunakan username dan password.
- Logout mengakhiri sesi pengguna.
- Registrasi pengguna baru, apabila diaktifkan, selalu memberikan role awal paling rendah (`PRODUCTION_OPERATOR`).
- Role khusus hanya dapat diberikan oleh ADMIN.
- Password disimpan menggunakan BCrypt atau algoritma password hashing adaptif setara.
- Status akun nonaktif tidak boleh digunakan untuk login.
- Sesi tetap valid saat halaman di-refresh selama sesi server masih berlaku.

### 9.2 Dashboard

Dashboard menampilkan informasi ringkas sesuai role, antara lain:

- Jumlah produk aktif.
- Jumlah pesanan/batch dalam proses.
- Jumlah inspeksi pada rentang tanggal yang dipilih.
- Jumlah unit diperiksa.
- Acceptance rate, rework rate, dan rejection rate.
- Kategori kecacatan yang paling sering tercatat.
- Corrective action terbuka dan terlambat.
- Tren hasil inspeksi dari waktu ke waktu.

Dashboard harus menyediakan filter periode dan, bila relevan, filter produk/batch. Setiap angka harus berasal dari query database yang dapat ditelusuri.

### 9.3 Manajemen produk

Data produk yang dikelola:

| Field | Keterangan | Validasi utama |
|---|---|---|
| SKU | Kode unik produk | Wajib, unik |
| Nama produk | Nama/model produk | Wajib |
| Jenis produk | Kaos, kemeja, jaket, celana, dan sebagainya | Wajib atau dipilih dari daftar |
| Deskripsi | Informasi tambahan | Opsional |
| Status aktif | Menandai produk masih digunakan | Boolean |
| Created/updated | Waktu pencatatan | Otomatis |

Fitur: tambah, lihat detail, edit, aktif/nonaktif, cari, filter, dan urutkan produk.

### 9.4 Manajemen pesanan produksi

Data pesanan:

- Nomor pesanan yang unik.
- Produk yang diproduksi.
- Referensi pelanggan atau kode internal (opsional; hindari menyimpan data pribadi yang tidak diperlukan).
- Kuantitas rencana.
- Tanggal target selesai.
- Status: `DRAFT`, `PLANNED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`.
- Pembuat dan waktu pencatatan.

### 9.5 Manajemen batch produksi

Satu pesanan dapat memiliki beberapa batch. Setiap batch minimal memiliki:

- Kode batch unik.
- Relasi ke pesanan produksi.
- Kuantitas target batch.
- Kuantitas aktual yang diproduksi.
- Status: `PLANNED`, `IN_PROGRESS`, `READY_FOR_INSPECTION`, `COMPLETED`, `CANCELLED`.
- Tanggal mulai dan selesai.
- Catatan operasional.

### 9.6 Kategori kecacatan

Contoh kategori awal yang dapat disediakan sebagai seed data:

| Kode contoh | Nama kategori | Contoh deskripsi |
|---|---|---|
| `SEAM` | Jahitan | Jahitan terbuka, loncat, atau tidak rata |
| `FABRIC` | Kain/bahan | Kain berlubang, sobek, atau rusak |
| `STAIN` | Noda | Noda minyak, tinta, atau kotoran |
| `SIZE` | Ukuran | Ukuran tidak sesuai spesifikasi pesanan |
| `COLOR` | Warna | Warna tidak sesuai atau tidak konsisten |
| `ACCESSORY` | Aksesori | Kancing, resleting, label, atau komponen tidak sesuai |
| `FINISHING` | Finishing | Benang sisa, tepi tidak rapi, atau hasil setrika kurang baik |
| `OTHER` | Lainnya | Temuan yang belum memiliki kategori khusus |

Daftar di atas adalah contoh awal. Administrator dapat menambah atau menonaktifkan kategori tanpa mengubah kode program.

### 9.7 Pencatatan inspeksi

Form inspeksi mencakup:

- Batch yang diperiksa.
- Petugas QC.
- Tanggal inspeksi.
- Tipe inspeksi: `INITIAL`, `IN_PROCESS`, `FINAL`, `RE_INSPECTION`.
- Jumlah unit diperiksa.
- Jumlah diterima.
- Jumlah rework.
- Jumlah ditolak.
- Catatan umum.
- Daftar temuan kecacatan.
- Foto bukti untuk temuan, bila tersedia.
- Status inspeksi: `DRAFT`, `SUBMITTED`, `REVIEWED`.

### 9.8 Temuan kecacatan

Satu inspeksi dapat memiliki beberapa temuan. Setiap temuan memuat:

- Kategori kecacatan.
- Jumlah unit terdampak.
- Tingkat keparahan: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`.
- Deskripsi faktual.
- Foto bukti opsional.
- Waktu pencatatan.

Satu unit dapat memiliki lebih dari satu jenis kecacatan. Karena itu, penjumlahan unit terdampak pada seluruh kategori tidak selalu sama dengan jumlah unit ditolak. Dashboard harus membedakan **jumlah unit terdampak**, **jumlah temuan**, dan **jumlah unit ditolak**.

### 9.9 Analisis AI

- Pengguna memilih inspeksi atau batch yang akan dianalisis.
- Sistem mengumpulkan ringkasan data yang relevan.
- Adapter AI mengirim prompt ke endpoint OpenAI-compatible.
- Respons divalidasi terhadap format JSON yang diharapkan.
- Sistem menyimpan hasil, model, versi prompt, waktu, dan status analisis.
- QC melihat preview dan dapat menerima, mengubah, atau menolak rekomendasi.
- Analisis gagal tidak boleh merusak atau menghapus data inspeksi.

### 9.10 Corrective action

Tindakan perbaikan dapat dibuat dari inspeksi atau temuan tertentu. Data minimal:

- Judul tindakan.
- Deskripsi masalah.
- Tindakan yang direncanakan.
- Referensi inspeksi dan temuan, jika ada.
- Penanggung jawab.
- Tenggat waktu.
- Status: `OPEN`, `IN_PROGRESS`, `WAITING_VERIFICATION`, `VERIFIED`, `CLOSED`, `REJECTED`.
- Catatan pelaksanaan.
- Catatan verifikasi QC.
- Pembuat dan waktu perubahan.

### 9.11 Laporan

Laporan minimal:

- Laporan hasil inspeksi per periode.
- Rekap per produk dan batch.
- Distribusi kategori kecacatan.
- Acceptance, rework, dan rejection rate.
- Daftar corrective action berdasarkan status.
- Tren kecacatan dalam rentang waktu.

Hasil ekspor PDF/CSV dapat ditambahkan sesuai prioritas implementasi. Apabila fitur ekspor belum dibuat, jangan tampilkan tombol yang belum memiliki fungsi.

## 10. Aturan Bisnis dan Validasi

Aturan berikut merupakan bagian penting domain DefectWise dan harus ditempatkan pada domain/use case, bukan hanya pada komponen UI.

### 10.1 Validasi kuantitas inspeksi

Untuk setiap inspeksi:

- `inspected_quantity > 0`.
- `accepted_quantity >= 0`.
- `rework_quantity >= 0`.
- `rejected_quantity >= 0`.
- `accepted_quantity + rework_quantity + rejected_quantity = inspected_quantity`.
- `inspected_quantity` tidak boleh melebihi jumlah unit yang tersedia untuk diperiksa pada batch, sesuai kebijakan sampling yang diterapkan.
- Temuan hanya dapat dimasukkan pada inspeksi yang belum dikunci/final sesuai alur status.
- `affected_quantity > 0` dan tidak boleh lebih besar dari `inspected_quantity` untuk satu temuan.

> Jika bisnis menggunakan inspeksi sampling, jumlah `inspected_quantity` tidak harus sama dengan jumlah produksi batch. Aturan kuantitas yang diperiksa harus mengacu pada jumlah produksi aktual dan kebijakan sampling, bukan selalu jumlah target produksi.

### 10.2 Validasi master data

- SKU produk harus unik.
- Nomor pesanan harus unik.
- Kode batch harus unik.
- Nama kategori kecacatan harus jelas dan kode kategori unik.
- Produk nonaktif tidak dapat dipilih untuk pesanan baru, tetapi riwayat produk tetap dapat dilihat.
- Kategori nonaktif tidak dapat dipakai pada temuan baru, tetapi tetap dapat ditampilkan pada riwayat lama.

### 10.3 Validasi alur status

- Batch `COMPLETED` tidak menerima inspeksi baru kecuali ADMIN membuka kembali sesuai kebijakan.
- Inspeksi `SUBMITTED` tidak dapat diedit bebas; perubahan harus mengikuti mekanisme revisi atau hak akses yang ditetapkan.
- Inspeksi `REVIEWED` dianggap final untuk rekap, kecuali ada proses koreksi yang tercatat.
- Corrective action `CLOSED` tidak dapat diubah tanpa proses pembukaan ulang yang tercatat.
- Operator hanya dapat mengubah tindakan yang ditugaskan kepadanya.
- Verifikasi tindakan dilakukan oleh ADMIN atau QC yang berwenang, bukan oleh operator yang mengerjakan tindakan itu sendiri, jika memungkinkan.

### 10.4 Validasi file

- Hanya format gambar yang diizinkan (misalnya JPEG, PNG, atau WebP) untuk foto bukti.
- Batas ukuran file harus dikonfigurasi.
- Nama file disimpan dengan identifier acak, bukan nama file dari pengguna secara langsung.
- File tidak boleh dieksekusi sebagai program.
- Validasi ekstensi harus disertai pemeriksaan content type dan, bila memungkinkan, magic bytes.
- File path tidak boleh memungkinkan path traversal.

### 10.5 Transaksi database

Penyimpanan inspeksi dan daftar temuan harus bersifat atomik. Jika penyimpanan salah satu temuan gagal, sistem tidak boleh meninggalkan inspeksi dengan data parsial tanpa penanganan yang jelas. Gunakan transaksi JDBC dengan commit/rollback yang konsisten.

## 11. Indikator dan Perhitungan Kualitas

Dashboard menggunakan rumus deterministik dari database. Hasil AI tidak digunakan untuk menghitung angka utama.

### 11.1 Acceptance Rate

Mengukur persentase unit yang diterima dari total unit yang diperiksa.

\[
Acceptance\ Rate = \frac{Accepted\ Quantity}{Inspected\ Quantity} \times 100\%
\]

### 11.2 Rework Rate

Mengukur persentase unit yang memerlukan pengerjaan ulang.

\[
Rework\ Rate = \frac{Rework\ Quantity}{Inspected\ Quantity} \times 100\%
\]

### 11.3 Rejection Rate

Mengukur persentase unit yang ditolak.

\[
Rejection\ Rate = \frac{Rejected\ Quantity}{Inspected\ Quantity} \times 100\%
\]

### 11.4 Defect Finding Count

Jumlah temuan yang tercatat. Perhitungan ini dapat dikelompokkan berdasarkan kategori, tingkat keparahan, produk, batch, atau periode. Jumlah temuan tidak boleh ditafsirkan sebagai jumlah unit cacat unik karena satu unit dapat memiliki lebih dari satu jenis kecacatan.

### 11.5 Cakupan inspeksi batch

Apabila jumlah produksi aktual telah tersedia:

\[
Inspection\ Coverage = \frac{Inspected\ Quantity}{Produced\ Quantity} \times 100\%
\]

Cakupan dapat lebih dari 100% apabila terdapat beberapa tahap inspeksi yang memeriksa ulang unit yang sama. Oleh karena itu, metrik ini hanya boleh dihitung pada konteks inspeksi yang tidak menggandakan unit, atau harus diberi label sebagai total aktivitas pemeriksaan. Jangan menggabungkan beberapa inspeksi ulang lalu menyebutnya persentase unit unik yang diperiksa.

### 11.6 Prinsip perhitungan

- Jika denominator nol atau data tidak tersedia, tampilkan `—` atau status tidak tersedia, bukan `NaN` atau pembagian dengan nol.
- Gunakan pembulatan konsisten, misalnya dua angka desimal.
- Filter periode harus menggunakan zona waktu aplikasi yang ditentukan.
- Dashboard harus membedakan nilai per inspeksi dan agregasi beberapa inspeksi.
- Dokumentasikan apakah agregasi menggunakan jumlah unit atau rata-rata persentase per inspeksi. Untuk laporan keseluruhan, lebih tepat menghitung rasio dari total kuantitas, bukan rata-rata sederhana persentase setiap inspeksi.

## 12. Integrasi Artificial Intelligence

AI dalam DefectWise berperan sebagai pendukung analisis, bukan pengganti QC.

### 12.1 Tujuan AI

1. Membantu mengklasifikasikan deskripsi kecacatan ke kategori yang telah terdaftar.
2. Menyarankan tingkat keparahan berdasarkan deskripsi dan data inspeksi.
3. Mengidentifikasi pola kecacatan pada data historis yang sebanding.
4. Menyajikan kemungkinan faktor penyebab sebagai hipotesis yang perlu diperiksa.
5. Menyarankan langkah perbaikan yang dapat ditinjau oleh QC.
6. Membuat ringkasan hasil inspeksi dalam bahasa yang mudah dipahami.

### 12.2 Data input AI

Input AI dibatasi pada informasi relevan, misalnya:

- Kode/nama produk dan tipe produk.
- Tahap inspeksi.
- Daftar kategori kecacatan yang tersedia.
- Deskripsi temuan dari QC.
- Jumlah unit diperiksa, diterima, rework, dan ditolak.
- Riwayat temuan dengan filter produk atau kategori yang relevan.
- Tingkat keparahan yang dicatat oleh petugas, jika sudah ada.

Jangan mengirim password, token, informasi akun, atau informasi pelanggan yang tidak diperlukan ke penyedia AI.

### 12.3 Alur integrasi

```mermaid
sequenceDiagram
    actor QC as QC Inspector
    participant UI as Vaadin UI
    participant UC as AI Analysis Use Case
    participant PORT as AI Service Port
    participant AI as OpenAI-Compatible API
    participant DB as PostgreSQL

    QC->>UI: Meminta analisis inspeksi
    UI->>UC: Submit inspection ID
    UC->>DB: Ambil inspeksi dan temuan
    DB-->>UC: Data inspeksi tervalidasi
    UC->>PORT: AnalyzeInspection(input)
    PORT->>AI: HTTP request dengan prompt JSON
    AI-->>PORT: JSON response
    PORT->>UC: Parsed result / domain error
    UC->>DB: Simpan hasil dan metadata analisis
    UC-->>UI: Preview rekomendasi
    UI-->>QC: Tampilkan hasil untuk ditinjau
    QC->>UI: Terima/ubah/tolak rekomendasi
```

### 12.4 Kontrak respons AI

Adapter harus meminta respons JSON terstruktur. Contoh kontrak konseptual:

```json
{
  "summary": "Ditemukan beberapa laporan jahitan terbuka pada inspeksi ini.",
  "suggestedFindings": [
    {
      "categoryCode": "SEAM",
      "severity": "MEDIUM",
      "confidence": 0.82,
      "reason": "Deskripsi menyebut jahitan terbuka pada sambungan sisi.",
      "possibleCauses": [
        "Pengaturan tegangan benang belum sesuai",
        "Pemeriksaan hasil jahitan belum konsisten"
      ]
    }
  ],
  "recommendedActions": [
    {
      "title": "Periksa pengaturan mesin jahit",
      "description": "Periksa tegangan benang dan lakukan uji jahit sebelum melanjutkan batch.",
      "priority": "MEDIUM",
      "verificationSuggestion": "Periksa sampel hasil jahitan setelah penyetelan."
    }
  ],
  "limitations": [
    "Saran dibuat dari deskripsi dan data yang diberikan, bukan pemeriksaan fisik produk."
  ]
}
```

Contoh di atas hanya ilustrasi. Aplikasi harus memvalidasi kode kategori dan enum terhadap daftar domain yang benar. Jangan langsung menyimpan kategori baru dari respons AI.

### 12.5 Aturan pemrosesan respons AI

- Minta AI mengembalikan JSON saja, tanpa markdown fence atau teks tambahan.
- Jika provider tetap mengembalikan markdown fence, adapter boleh membersihkan fence secara terbatas sebelum parsing.
- Validasi struktur, field wajib, tipe data, enum, panjang teks, dan kode kategori.
- Buang atau tandai item yang tidak valid; jangan mengubahnya diam-diam menjadi data valid.
- `confidence` adalah estimasi dari model, bukan probabilitas terkalibrasi atau bukti statistik.
- Jika respons kosong, malformed, timeout, atau provider gagal, lempar `DomainException`/exception aplikasi yang sesuai dan tampilkan pesan aman.
- Simpan metadata: provider/endpoint identifier, model, prompt version, status, waktu, serta pengguna peminta.
- Jangan menyimpan API key dalam database atau log.
- Panggilan AI dilakukan asynchronous agar UI tetap responsif.
- Gunakan mock/stub AI pada CI; pipeline tidak memanggil API AI berbayar secara nyata.

### 12.6 Analisis anomali dan pola

Pisahkan dua tanggung jawab:

**Analisis deterministik:** menghitung tren, distribusi kategori, perubahan rejection rate, dan indikasi anomali berdasarkan aturan yang dapat dijelaskan. Contohnya, membandingkan rejection rate batch terkini dengan baseline produk yang sama apabila data historis mencukupi.

**Interpretasi AI:** merangkum temuan, menyebut kemungkinan penyebab, dan menyarankan tindakan berdasarkan ringkasan data deterministik tersebut.

Sistem tidak boleh menyatakan suatu proses pasti bermasalah hanya berdasarkan satu data kecil. Apabila riwayat tidak cukup, tampilkan bahwa analisis pola belum dapat disimpulkan.

### 12.7 Contoh system prompt

```text
Anda adalah asisten analisis pengendalian mutu produksi konveksi.
Tugas Anda adalah membantu petugas QC memahami deskripsi kecacatan,
menyarankan kategori dari daftar kategori yang diberikan, menyusun
hipotesis penyebab, dan memberikan rekomendasi tindakan yang dapat
diverifikasi.

Aturan:
1. Gunakan hanya categoryCode yang tersedia dalam input.
2. Jangan mengarang data inspeksi, jumlah unit, atau riwayat produksi.
3. Bedakan fakta yang tercatat dari kemungkinan penyebab.
4. Jangan menetapkan keputusan lulus/tolak produk secara otomatis.
5. Jangan memberikan klaim kepastian atas penyebab tanpa bukti.
6. Jika informasi kurang, jelaskan keterbatasannya.
7. Kembalikan JSON sesuai schema yang diminta dan tanpa markdown.
```

### 12.8 Human review

Setiap hasil analisis memiliki status, misalnya `GENERATED`, `APPROVED`, `REJECTED`, atau `FAILED`. Hasil AI yang `GENERATED` belum menjadi tindakan operasional. Hanya QC/ADMIN yang memiliki hak dapat menerima atau mengubah rekomendasi dan membuat corrective action.

## 13. Arsitektur Sistem

### 13.1 Clean Architecture

DefectWise mengikuti Dependency Rule:

```text
domain  <-  usecase  <-  adapter / framework
```

Panah menunjukkan arah dependensi: layer luar boleh bergantung pada kontrak layer dalam, tetapi domain tidak boleh mengimpor teknologi framework.

| Layer | Tanggung jawab | Contoh |
|---|---|---|
| `domain` | Entitas, value object, enum, exception, kontrak repository/port, aturan bisnis | `Inspection`, `DefectFinding`, `CorrectiveAction`, `IRepository` |
| `usecase` | Orkestrasi alur aplikasi dan kebijakan akses | `CreateInspectionUseCase`, `AnalyzeInspectionUseCase` |
| `adapter` | Implementasi repository JDBC, layanan AI HTTP, storage, presenter | `JdbcInspectionRepository`, `OpenAiCompatibleDefectWiseAiService` |
| `framework` | UI Vaadin, session/auth, konfigurasi framework | `InspectionView`, `AuthSession` |
| `config` | Composition root dan wiring dependency | `AppConfig` dengan `@Bean` |

### 13.2 Dependency Rule

- Domain tidak mengimpor Spring, Vaadin, JDBC, HTTP client, atau kelas vendor AI.
- Use case menggunakan interface/port yang didefinisikan pada layer dalam.
- Adapter mengimplementasikan port repository, AI service, dan file storage.
- Framework memanggil use case; framework tidak menjalankan SQL langsung.
- `AppConfig` menjadi composition root untuk merangkai implementasi dependency.
- DTO request/response provider AI tidak boleh bocor menjadi entity domain.

### 13.3 Pola repository generik

Gunakan kontrak generik jika memang dapat dipakai lintas entitas:

```java
public interface IRepository<T, ID> {
    Optional<T> findById(ID id);
    List<T> findAll();
    T save(T entity);
    boolean deleteById(ID id);
}
```

Repository spesifik dapat menambahkan operasi domain seperti `findByBatchId`, `findInspectionSummary`, atau `findOpenCorrectiveActions`. Jangan memaksakan semua query kompleks ke interface generik.

### 13.4 Komunikasi antarlayer

- UI memvalidasi input dasar untuk memberi umpan balik cepat.
- Use case tetap melakukan validasi utama agar aturan tidak dapat dilewati.
- Repository mengubah data database menjadi entity/domain object.
- AI adapter mengubah request/response provider menjadi model internal yang telah divalidasi.
- Storage adapter mengelola file tanpa membuat domain bergantung pada filesystem.

### 13.5 Diagram komponen

```mermaid
flowchart TB
    U[User / Browser] --> V[Vaadin Views]
    V --> UC[Use Cases]
    UC --> D[Domain Models and Ports]
    UC --> RP[Repository Ports]
    UC --> AP[AI Service Port]
    UC --> SP[File Storage Port]
    RP --> JDBC[JDBC Repository Adapters]
    JDBC --> PG[(PostgreSQL)]
    AP --> HTTP[AI HTTP Adapter]
    HTTP --> LLM[OpenAI-Compatible Provider]
    SP --> FS[Local/Persistent File Storage]
    C[AppConfig] -. wires dependencies .-> V
    C -. wires dependencies .-> JDBC
    C -. wires dependencies .-> HTTP
    C -. wires dependencies .-> FS
```

## 14. Struktur Direktori

Contoh struktur package yang disarankan:

```text
src/
├── main/
│   ├── java/org/delcom/{{username}}springbootdefectwise/
│   │   ├── App.java
│   │   ├── DotEnv.java
│   │   ├── config/
│   │   │   ├── AppConfig.java
│   │   │   ├── DatabaseConfig.java
│   │   │   └── VaadinConfig.java
│   │   ├── domain/
│   │   │   ├── entity/
│   │   │   ├── valueobject/
│   │   │   ├── enums/
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   └── port/
│   │   ├── usecase/
│   │   │   ├── auth/
│   │   │   ├── product/
│   │   │   ├── production/
│   │   │   ├── inspection/
│   │   │   ├── defect/
│   │   │   ├── correctiveaction/
│   │   │   ├── analytics/
│   │   │   └── ai/
│   │   ├── adapter/
│   │   │   ├── repository/
│   │   │   │   └── jdbc/
│   │   │   ├── ai/
│   │   │   ├── storage/
│   │   │   └── presenter/
│   │   └── framework/
│   │       ├── auth/
│   │       └── view/
│   │           ├── auth/
│   │           ├── dashboard/
│   │           ├── products/
│   │           ├── production/
│   │           ├── inspections/
│   │           ├── correctiveactions/
│   │           ├── analytics/
│   │           ├── reports/
│   │           ├── users/
│   │           └── components/
│   └── resources/
│       ├── application.yaml
│       ├── application-test.yaml
│       ├── schema.sql                 # jika strategi schema menggunakan resource SQL
│       └── frontend/
├── test/
│   ├── java/org/delcom/{{username}}springbootdefectwise/
│   │   ├── domain/
│   │   ├── usecase/
│   │   ├── adapter/
│   │   └── framework/
│   └── resources/
│       └── application-test.yaml
├── .env.example
├── .gitignore
├── Jenkinsfile
├── pom.xml
├── sonar-project.properties
└── README.md
```

> Ganti `{{username}}` dengan identifier package yang ditetapkan untuk akun/repository proyek. Gunakan satu format package yang konsisten dan valid untuk Java (huruf kecil, tanpa spasi atau tanda hubung).

### Aturan penempatan kode

- Entity tidak berisi komponen Vaadin atau anotasi ORM.
- SQL hanya berada pada adapter repository.
- Pemanggilan HTTP AI hanya berada pada adapter AI.
- Validasi kuantitas dan transisi status berada pada domain/use case.
- Komponen UI tidak menghitung ulang aturan bisnis secara terpisah.
- Kelas konfigurasi hanya merangkai dependency, bukan menjadi tempat semua business logic.

## 15. Desain Domain dan Entitas

| Entitas | Tanggung jawab | Relasi utama |
|---|---|---|
| `User` | Akun, password hash, role, status | Membuat pesanan, inspeksi, tindakan, dan analisis |
| `Product` | Master produk konveksi | Memiliki banyak production order |
| `ProductionOrder` | Permintaan/rencana produksi | Memiliki satu produk dan banyak batch |
| `ProductionBatch` | Unit pelaksanaan produksi per batch | Memiliki banyak inspeksi |
| `DefectCategory` | Kamus kategori kecacatan | Dipakai oleh banyak inspection finding |
| `Inspection` | Header pemeriksaan QC | Memiliki banyak findings dan AI analyses |
| `InspectionFinding` | Detail kecacatan yang ditemukan | Terhubung ke inspection dan defect category |
| `CorrectiveAction` | Tindakan perbaikan dan verifikasi | Terhubung ke inspection/finding serta user penanggung jawab |
| `AiAnalysis` | Hasil permintaan analisis AI | Terhubung ke inspection dan user peminta/reviewer |
| `ActivityLog` | Jejak aktivitas penting | Dapat merujuk user dan objek terkait |

### 15.1 Enum yang disarankan

```java
public enum UserRole {
    ADMIN,
    QC_INSPECTOR,
    PRODUCTION_OPERATOR
}

public enum InspectionType {
    INITIAL,
    IN_PROCESS,
    FINAL,
    RE_INSPECTION
}

public enum InspectionStatus {
    DRAFT,
    SUBMITTED,
    REVIEWED
}

public enum DefectSeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

public enum CorrectiveActionStatus {
    OPEN,
    IN_PROGRESS,
    WAITING_VERIFICATION,
    VERIFIED,
    CLOSED,
    REJECTED
}

public enum AiAnalysisStatus {
    GENERATED,
    APPROVED,
    REJECTED,
    FAILED
}
```

Status order dan transisi harus divalidasi di use case. Hindari mengubah status menggunakan string bebas dari input UI.

## 16. Desain Database

### 16.1 Prinsip database

- PostgreSQL sebagai database utama.
- Akses database menggunakan JDBC dan `PreparedStatement`.
- Tidak menggunakan ORM sebagai jalur utama persistensi.
- Primary key menggunakan identity.
- Foreign key menjaga integritas relasi.
- Check constraint digunakan untuk aturan kuantitas dan nilai enum yang penting.
- Index ditambahkan pada kolom filter/join yang sering digunakan.
- Pembuatan schema harus idempoten melalui `SchemaInitializer` atau mekanisme migrasi yang disepakati.
- Transaksi digunakan untuk operasi multi-tabel.
- H2 digunakan untuk test dengan `MODE=PostgreSQL`.

### 16.2 ERD konseptual

```mermaid
erDiagram
    USERS ||--o{ PRODUCTION_ORDERS : creates
    PRODUCTS ||--o{ PRODUCTION_ORDERS : ordered_as
    PRODUCTION_ORDERS ||--o{ PRODUCTION_BATCHES : split_into
    PRODUCTION_BATCHES ||--o{ INSPECTIONS : inspected_by
    USERS ||--o{ INSPECTIONS : performs
    INSPECTIONS ||--o{ INSPECTION_FINDINGS : contains
    DEFECT_CATEGORIES ||--o{ INSPECTION_FINDINGS : classifies
    INSPECTIONS ||--o{ CORRECTIVE_ACTIONS : triggers
    INSPECTION_FINDINGS ||--o{ CORRECTIVE_ACTIONS : may_trigger
    USERS ||--o{ CORRECTIVE_ACTIONS : assigned_to
    INSPECTIONS ||--o{ AI_ANALYSES : analyzed_by
    USERS ||--o{ AI_ANALYSES : requests
    USERS ||--o{ ACTIVITY_LOGS : generates
```

### 16.3 Ringkasan tabel

| Tabel | Kolom penting |
|---|---|
| `users` | `id`, `username`, `password_hash`, `full_name`, `role`, `is_active`, `photo_path`, timestamps |
| `products` | `id`, `sku`, `name`, `product_type`, `description`, `is_active`, timestamps |
| `production_orders` | `id`, `order_number`, `product_id`, `planned_quantity`, `due_date`, `status`, `created_by`, timestamps |
| `production_batches` | `id`, `batch_code`, `production_order_id`, `target_quantity`, `produced_quantity`, `status`, timestamps |
| `defect_categories` | `id`, `code`, `name`, `description`, `is_active`, timestamps |
| `inspections` | `id`, `batch_id`, `inspector_id`, `inspection_type`, `inspected_quantity`, `accepted_quantity`, `rework_quantity`, `rejected_quantity`, `status`, `notes`, `inspected_at` |
| `inspection_findings` | `id`, `inspection_id`, `defect_category_id`, `affected_quantity`, `severity`, `description`, `evidence_path`, `created_at` |
| `corrective_actions` | `id`, `inspection_id`, `finding_id`, `title`, `description`, `assigned_to`, `due_date`, `status`, verification fields, timestamps |
| `ai_analyses` | `id`, `inspection_id`, `requested_by`, `reviewed_by`, `provider`, `model`, `prompt_version`, `result_json`, `status`, timestamps |
| `activity_logs` | `id`, `user_id`, `entity_type`, `entity_id`, `action`, `details`, `created_at` |

### 16.4 SQL schema awal

SQL berikut merupakan rancangan awal yang kompatibel dengan pendekatan PostgreSQL dan perlu disesuaikan ketika implementasi dimulai. Jalankan melalui `SchemaInitializer` secara idempoten atau mekanisme migrasi database yang dipilih.

```sql
CREATE TABLE IF NOT EXISTS users (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(200) NOT NULL,
    role VARCHAR(30) NOT NULL
        CHECK (role IN ('ADMIN', 'QC_INSPECTOR', 'PRODUCTION_OPERATOR')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    photo_path VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS products (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    sku VARCHAR(80) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    product_type VARCHAR(100) NOT NULL,
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS production_orders (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    order_number VARCHAR(100) NOT NULL UNIQUE,
    product_id INTEGER NOT NULL,
    customer_reference VARCHAR(150),
    planned_quantity INTEGER NOT NULL CHECK (planned_quantity > 0),
    due_date DATE,
    status VARCHAR(30) NOT NULL
        CHECK (status IN ('DRAFT', 'PLANNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    notes TEXT,
    created_by INTEGER NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_order_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE RESTRICT,
    CONSTRAINT fk_order_creator FOREIGN KEY (created_by)
        REFERENCES users(id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS production_batches (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    batch_code VARCHAR(100) NOT NULL UNIQUE,
    production_order_id INTEGER NOT NULL,
    target_quantity INTEGER NOT NULL CHECK (target_quantity > 0),
    produced_quantity INTEGER NOT NULL DEFAULT 0 CHECK (produced_quantity >= 0),
    status VARCHAR(30) NOT NULL
        CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'READY_FOR_INSPECTION', 'COMPLETED', 'CANCELLED')),
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_batch_order FOREIGN KEY (production_order_id)
        REFERENCES production_orders(id) ON DELETE RESTRICT,
    CONSTRAINT chk_batch_produced_not_over_target
        CHECK (produced_quantity <= target_quantity)
);

CREATE TABLE IF NOT EXISTS defect_categories (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL UNIQUE,
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS inspections (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    batch_id INTEGER NOT NULL,
    inspector_id INTEGER NOT NULL,
    inspection_type VARCHAR(30) NOT NULL
        CHECK (inspection_type IN ('INITIAL', 'IN_PROCESS', 'FINAL', 'RE_INSPECTION')),
    inspection_status VARCHAR(30) NOT NULL DEFAULT 'DRAFT'
        CHECK (inspection_status IN ('DRAFT', 'SUBMITTED', 'REVIEWED')),
    inspected_quantity INTEGER NOT NULL CHECK (inspected_quantity > 0),
    accepted_quantity INTEGER NOT NULL DEFAULT 0 CHECK (accepted_quantity >= 0),
    rework_quantity INTEGER NOT NULL DEFAULT 0 CHECK (rework_quantity >= 0),
    rejected_quantity INTEGER NOT NULL DEFAULT 0 CHECK (rejected_quantity >= 0),
    notes TEXT,
    inspected_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_inspection_batch FOREIGN KEY (batch_id)
        REFERENCES production_batches(id) ON DELETE RESTRICT,
    CONSTRAINT fk_inspection_user FOREIGN KEY (inspector_id)
        REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT chk_inspection_quantity_balance CHECK (
        accepted_quantity + rework_quantity + rejected_quantity = inspected_quantity
    )
);

CREATE TABLE IF NOT EXISTS inspection_findings (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    inspection_id INTEGER NOT NULL,
    defect_category_id INTEGER NOT NULL,
    affected_quantity INTEGER NOT NULL CHECK (affected_quantity > 0),
    severity VARCHAR(20) NOT NULL
        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    description TEXT NOT NULL,
    evidence_path VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_finding_inspection FOREIGN KEY (inspection_id)
        REFERENCES inspections(id) ON DELETE CASCADE,
    CONSTRAINT fk_finding_category FOREIGN KEY (defect_category_id)
        REFERENCES defect_categories(id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS corrective_actions (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    inspection_id INTEGER NOT NULL,
    finding_id INTEGER,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    action_plan TEXT,
    assigned_to INTEGER NOT NULL,
    due_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'IN_PROGRESS', 'WAITING_VERIFICATION', 'VERIFIED', 'CLOSED', 'REJECTED')),
    completion_notes TEXT,
    verification_notes TEXT,
    created_by INTEGER NOT NULL,
    verified_by INTEGER,
    verified_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_action_inspection FOREIGN KEY (inspection_id)
        REFERENCES inspections(id) ON DELETE RESTRICT,
    CONSTRAINT fk_action_finding FOREIGN KEY (finding_id)
        REFERENCES inspection_findings(id) ON DELETE SET NULL,
    CONSTRAINT fk_action_assignee FOREIGN KEY (assigned_to)
        REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_action_creator FOREIGN KEY (created_by)
        REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_action_verifier FOREIGN KEY (verified_by)
        REFERENCES users(id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS ai_analyses (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    inspection_id INTEGER NOT NULL,
    requested_by INTEGER NOT NULL,
    reviewed_by INTEGER,
    provider VARCHAR(100) NOT NULL,
    model VARCHAR(150) NOT NULL,
    prompt_version VARCHAR(50) NOT NULL,
    result_json TEXT,
    status VARCHAR(20) NOT NULL
        CHECK (status IN ('GENERATED', 'APPROVED', 'REJECTED', 'FAILED')),
    error_code VARCHAR(80),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMP,
    CONSTRAINT fk_ai_inspection FOREIGN KEY (inspection_id)
        REFERENCES inspections(id) ON DELETE RESTRICT,
    CONSTRAINT fk_ai_requester FOREIGN KEY (requested_by)
        REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_ai_reviewer FOREIGN KEY (reviewed_by)
        REFERENCES users(id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS activity_logs (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    user_id INTEGER,
    entity_type VARCHAR(100) NOT NULL,
    entity_id INTEGER,
    action VARCHAR(100) NOT NULL,
    details TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_activity_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_orders_product ON production_orders(product_id);
CREATE INDEX IF NOT EXISTS idx_orders_status ON production_orders(status);
CREATE INDEX IF NOT EXISTS idx_batches_order ON production_batches(production_order_id);
CREATE INDEX IF NOT EXISTS idx_batches_status ON production_batches(status);
CREATE INDEX IF NOT EXISTS idx_inspections_batch_date ON inspections(batch_id, inspected_at);
CREATE INDEX IF NOT EXISTS idx_inspections_inspector ON inspections(inspector_id);
CREATE INDEX IF NOT EXISTS idx_findings_inspection ON inspection_findings(inspection_id);
CREATE INDEX IF NOT EXISTS idx_findings_category ON inspection_findings(defect_category_id);
CREATE INDEX IF NOT EXISTS idx_actions_assignee_status ON corrective_actions(assigned_to, status);
CREATE INDEX IF NOT EXISTS idx_actions_due_date ON corrective_actions(due_date);
CREATE INDEX IF NOT EXISTS idx_ai_inspection ON ai_analyses(inspection_id);
CREATE INDEX IF NOT EXISTS idx_activity_created_at ON activity_logs(created_at);
```

> **Catatan implementasi schema:** nama kolom `status` disesuaikan per tabel agar query lebih jelas. Constraint lintas tabel, misalnya memastikan jumlah inspeksi tidak melampaui produksi aktual, perlu divalidasi dalam use case/transaksi karena `CHECK` biasa tidak dapat membaca tabel lain. Sesuaikan juga dukungan DDL H2 dengan versi yang dipakai pada test; jika ada perbedaan, buat schema test yang setara secara semantik.

### 16.5 Relasi dan kebijakan penghapusan

- Produk yang telah digunakan pada pesanan tidak boleh dihapus permanen; ubah menjadi nonaktif.
- Pesanan yang memiliki batch tidak boleh dihapus permanen.
- Batch yang memiliki inspeksi tidak boleh dihapus permanen.
- Inspeksi yang sudah disubmit/review tidak boleh dihapus tanpa proses koreksi yang tercatat.
- Kategori yang sudah digunakan cukup dinonaktifkan.
- User yang sudah memiliki riwayat aktivitas sebaiknya dinonaktifkan, bukan dihapus permanen.
- Penghapusan bukti file harus mengikuti referensi database dan kebijakan retensi.

### 16.6 Seed data

Aplikasi dapat menyediakan seed awal:

- Satu akun ADMIN dari environment `ROOT_*`.
- Beberapa kategori cacat dasar.
- Produk contoh untuk demonstrasi.
- Pesanan dan batch contoh hanya pada profile demo/test.

Jangan menanam password produksi atau secret tetap di source code. Seed harus idempoten sehingga restart aplikasi tidak menggandakan data.

## 17. Rancangan Antarmuka

Antarmuka disarankan menggunakan Vaadin dengan desain yang konsisten, responsif, dan mudah dipahami.

| Halaman | Route contoh | Isi utama |
|---|---|---|
| Login | `/login` | Username, password, tombol login |
| Register | `/register` | Pendaftaran akun dengan role default terbatas, jika diaktifkan |
| Dashboard | `/` | Kartu metrik, grafik, temuan terbaru, tindakan tertunda |
| Produk | `/products` | Tabel, pencarian, filter, tambah/edit/detail |
| Pesanan produksi | `/production-orders` | Daftar pesanan dan status |
| Batch produksi | `/batches` | Daftar batch, target, aktual, status |
| Kategori cacat | `/defect-categories` | Master kategori dan status aktif |
| Inspeksi | `/inspections` | Tabel inspeksi, filter, detail |
| Form inspeksi | `/inspections/new` | Input kuantitas, temuan, bukti foto |
| Detail inspeksi | `/inspections/{id}` | Ringkasan, temuan, histori, analisis AI |
| Corrective action | `/corrective-actions` | Daftar tindakan, penugasan, progres, verifikasi |
| Analisis AI | `/ai-analyses` | Preview, status review, riwayat analisis |
| Laporan | `/reports` | Filter periode, grafik, ringkasan, ekspor jika tersedia |
| Profil | `/profile` | Nama, foto, perubahan password |
| Pengguna | `/users` | Manajemen akun dan role khusus ADMIN |

### 17.1 Prinsip UI

- Gunakan label status yang jelas dan warna konsisten.
- Tampilkan validasi dekat dengan field yang bermasalah.
- Berikan konfirmasi sebelum operasi yang berisiko.
- Gunakan empty state yang memberi arahan, bukan tabel kosong tanpa penjelasan.
- Tampilkan loading/progress saat AI sedang memproses.
- Tampilkan sumber data dan periode pada dashboard.
- Tampilkan bahwa rekomendasi AI belum disetujui sampai pengguna meninjau.
- Sediakan detail inspeksi agar angka dashboard dapat ditelusuri.
- Hindari tombol dekoratif yang belum memiliki aksi.

## 18. Teknologi yang Digunakan

Versi berikut mengikuti spesifikasi Proyek Akhir PBO 2026 yang diberikan. Periksa kembali ketersediaan artefak/dependency di lingkungan build sebelum memulai implementasi.

| Komponen | Teknologi/Versi | Kegunaan |
|---|---|---|
| Bahasa | Java 25 | Bahasa utama aplikasi |
| Backend framework | Spring Boot 4.1.2 | Bootstrap, konfigurasi, dependency injection |
| UI framework | Vaadin 25.3.4 | Antarmuka web berbasis Java |
| Database utama | PostgreSQL | Penyimpanan data permanen |
| Database testing | H2 (PostgreSQL mode) | Pengujian repository dan use case tanpa DB produksi |
| Database access | JDBC | Query dan transaksi database |
| Password hashing | BCrypt (`spring-security-crypto`) | Hash password dengan salt adaptif |
| Coverage | JaCoCo 0.8.14 | Mengukur coverage kode |
| UI testing | Karibu Testing 2.7.3 | Pengujian komponen/view Vaadin |
| AI integration | OpenAI-compatible HTTP API | Analisis deskripsi dan rekomendasi |
| CI/CD | Jenkins | Build, test, scan, package, publish, deploy |
| Code quality | SonarQube | Analisis kualitas dan Quality Gate |
| Vulnerability scan | Trivy | Pemindaian dependency/artifact sesuai pipeline |
| Deployment | Delcom | Publikasi aplikasi |

### 18.1 Mengapa menggunakan JDBC?

JDBC memberi kontrol eksplisit terhadap SQL, relasi, transaksi, dan pemetaan hasil query. Karena proyek menggunakan JDBC sebagai jalur persistensi, implementasi utama tidak menggunakan ORM sebagai pengganti repository JDBC.

### 18.2 Mengapa menggunakan H2 untuk test?

H2 dengan mode PostgreSQL memudahkan test otomatis tanpa mengakses database utama. Namun, perbedaan perilaku SQL antara H2 dan PostgreSQL tetap perlu diperhatikan. Query kritis harus diuji juga pada PostgreSQL sebelum deployment.

## 19. Persyaratan Sistem

### 19.1 Perangkat lunak

- JDK 25.
- Maven Wrapper yang tersedia di repository (`mvnw` / `mvnw.cmd`).
- PostgreSQL yang dapat diakses aplikasi.
- Git.
- Browser modern.
- API key dan endpoint OpenAI-compatible jika fitur AI eksternal diaktifkan.

### 19.2 Persyaratan layanan

- Database harus tersedia sebelum aplikasi melakukan koneksi.
- Folder penyimpanan file harus dapat ditulis oleh proses aplikasi.
- Endpoint AI dapat diakses apabila `OPENAI_ENABLED=true`.
- Pada CI, AI eksternal harus diganti mock/stub.

## 20. Konfigurasi Environment

Gunakan `.env.example` sebagai referensi. Buat file `.env` lokal dan jangan commit file tersebut.

### 20.1 Contoh `.env.example`

```dotenv
# Application
APP_PORT=8080
APP_ENV=development
APP_BASE_URL=http://localhost:8080

# PostgreSQL
DB_URL=jdbc:postgresql://localhost:5432/proyek_pbo2026_defectwise
DB_USERNAME=postgres
DB_PASSWORD=change_this_local_password
DB_DRIVER=org.postgresql.Driver

# Initial administrator (used only for idempotent seed/bootstrap)
ROOT_USERNAME=admin
ROOT_PASSWORD=change_this_to_a_strong_password
ROOT_FULL_NAME=System Administrator

# File storage
FILE_STORAGE_PATH=./uploads
MAX_UPLOAD_SIZE_MB=5

# AI integration
OPENAI_ENABLED=false
OPENAI_ENDPOINT=https://your-openai-compatible-endpoint/v1/chat/completions
OPENAI_KEY=replace_with_api_key
OPENAI_MODEL=replace_with_supported_model
OPENAI_TIMEOUT_SECONDS=30
OPENAI_MAX_RETRIES=1
AI_PROMPT_VERSION=defectwise-v1

# Session/cookie setting
COOKIE_SECURE=false
```

### 20.2 Keterangan environment

| Variable | Wajib | Penjelasan |
|---|---:|---|
| `APP_PORT` | Ya | Port aplikasi |
| `APP_ENV` | Disarankan | Profile/environment aktif |
| `APP_BASE_URL` | Disarankan | URL dasar aplikasi |
| `DB_URL` | Ya | JDBC URL PostgreSQL |
| `DB_USERNAME` | Ya | Username database |
| `DB_PASSWORD` | Ya | Password database |
| `DB_DRIVER` | Sesuai konfigurasi | Driver PostgreSQL |
| `ROOT_USERNAME` | Ya untuk bootstrap | Username administrator awal |
| `ROOT_PASSWORD` | Ya untuk bootstrap | Password administrator awal |
| `ROOT_FULL_NAME` | Opsional | Nama administrator awal |
| `FILE_STORAGE_PATH` | Ya | Lokasi penyimpanan bukti |
| `MAX_UPLOAD_SIZE_MB` | Disarankan | Batas ukuran upload |
| `OPENAI_ENABLED` | Ya | Mengaktif/nonaktifkan integrasi AI |
| `OPENAI_ENDPOINT` | Jika AI aktif | Endpoint chat-completion yang kompatibel |
| `OPENAI_KEY` | Jika AI aktif | API key rahasia |
| `OPENAI_MODEL` | Jika AI aktif | Model yang didukung provider |
| `OPENAI_TIMEOUT_SECONDS` | Disarankan | Timeout permintaan AI |
| `OPENAI_MAX_RETRIES` | Disarankan | Jumlah percobaan ulang terbatas |
| `AI_PROMPT_VERSION` | Disarankan | Versi prompt untuk audit |
| `COOKIE_SECURE` | Produksi: true | Cookie hanya melalui HTTPS bila true |

> Nilai `.env.example` bukan kredensial siap pakai. Gunakan secret yang berbeda pada lokal, CI, dan produksi. Jika integrasi AI dinonaktifkan, aplikasi tetap harus dapat dijalankan dan fitur non-AI tetap berfungsi.

### 20.3 Keamanan environment

Contoh `.gitignore`:

```gitignore
.env
.env.*
!.env.example
uploads/
target/
.idea/
.vscode/
*.log
.DS_Store
```

Jangan memasukkan `OPENAI_KEY`, `DB_PASSWORD`, password admin, token deployment, atau credential Jenkins ke Git.

## 21. Instalasi dan Menjalankan Aplikasi

Langkah berikut merupakan alur awal. Nama file konfigurasi dan script dapat disesuaikan ketika repository dibuat.

### 21.1 Clone repository

```bash
git clone <URL_REPOSITORY>
cd <NAMA_FOLDER_REPOSITORY>
```

### 21.2 Siapkan JDK dan Maven Wrapper

Pastikan Java 25 tersedia:

```bash
java -version
```

Gunakan Maven Wrapper yang ada di repository.

**Windows PowerShell:**

```powershell
.\mvnw.cmd -version
```

**Linux/macOS:**

```bash
chmod +x mvnw
./mvnw -version
```

### 21.3 Buat database PostgreSQL

Contoh menggunakan `psql`:

```sql
CREATE DATABASE proyek_pbo2026_defectwise;
```

Pastikan username, password, host, dan port sesuai dengan `DB_URL`, `DB_USERNAME`, dan `DB_PASSWORD`.

### 21.4 Siapkan environment

**Windows PowerShell:**

```powershell
Copy-Item .env.example .env
```

**Linux/macOS:**

```bash
cp .env.example .env
```

Edit `.env` sesuai lingkungan lokal. Isi `OPENAI_ENABLED=false` terlebih dahulu apabila AI belum dikonfigurasi.

### 21.5 Build dan test

**Windows:**

```powershell
.\mvnw.cmd clean verify
```

**Linux/macOS:**

```bash
./mvnw clean verify
```

Perintah `verify` menjalankan fase build/test dan pemeriksaan yang telah dikonfigurasi pada Maven. Target coverage mengikuti konfigurasi JaCoCo proyek.

### 21.6 Jalankan aplikasi

**Windows:**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux/macOS:**

```bash
./mvnw spring-boot:run
```

Buka browser dan akses:

```text
http://localhost:8080
```

Port dapat berbeda jika `APP_PORT` atau konfigurasi Spring diubah.

### 21.7 Build package production

```bash
./mvnw -B clean package -Pproduction
```

Pada Windows gunakan `mvnw.cmd`. Pastikan profile production sesuai konfigurasi Vaadin dan packaging yang digunakan.

## 22. Pengelolaan File dan Gambar Bukti

Foto bukti kecacatan adalah data pendukung inspeksi. Implementasi file storage perlu memperhatikan konsistensi database dan filesystem.

### 22.1 Alur upload

1. Pengguna memilih foto bukti.
2. Aplikasi memvalidasi ukuran, ekstensi, content type, dan format file.
3. Aplikasi membuat nama file acak.
4. File disimpan melalui port `FileStorage`.
5. Path relatif disimpan pada record `inspection_findings.evidence_path`.
6. UI menampilkan thumbnail dan menyediakan preview.

### 22.2 Ketentuan storage

- Simpan path relatif, bukan absolute path server, dalam database.
- Jangan menggunakan nama file asli sebagai path final.
- Cegah path traversal.
- Jangan mengizinkan file executable atau script.
- Folder storage harus memiliki permission minimum yang diperlukan.
- Pada produksi, pastikan file tidak hilang saat container/redeployment. Gunakan persistent volume atau layanan storage yang disediakan dan dikonfigurasi.
- Jika proses penyimpanan database gagal setelah file ditulis, lakukan kompensasi penghapusan file atau mekanisme cleanup.
- File yang direferensikan oleh data historis tidak boleh dihapus sembarangan.

### 22.3 Preview

- Thumbnail dapat dibuka dalam dialog preview.
- Preview tidak boleh mengubah file asli.
- File hanya dapat diakses oleh pengguna yang berhak melihat inspeksi terkait, kecuali memang ada kebijakan publik yang ditetapkan.

## 23. Strategi Testing dan JaCoCo

Target coverage proyek mengikuti panduan PBO 2026: **100% Instruction, Branch, Line, Method, dan Class** pada scope yang ditetapkan oleh konfigurasi penilaian. Pengecualian view/auth harus mengikuti aturan rubrik yang diberikan dan tidak digunakan untuk menyembunyikan business logic yang belum diuji.

### 23.1 Strategi per layer

| Layer | Strategi test | Contoh |
|---|---|---|
| Domain | Unit test tanpa framework | Validasi kuantitas, status, entity invariant |
| Use case | Unit test menggunakan InMemory repository/fake port | Create inspection, submit inspection, corrective action workflow |
| Repository JDBC | Integration test menggunakan H2 PostgreSQL mode | CRUD, relasi, constraint, transaksi |
| AI adapter | Mock HTTP response | JSON valid, JSON malformed, timeout, HTTP error |
| File storage | Temporary directory/fake storage | Upload valid, file invalid, cleanup |
| Vaadin view | Karibu Testing | Form validation, route, tombol, state UI |
| Security/auth | Unit/integration test | BCrypt, session, role guard, akses tidak sah |

### 23.2 Kasus pengujian wajib

**Inspection validation**

- Kuantitas diperiksa nol ditolak.
- Kuantitas negatif ditolak.
- Total accepted + rework + rejected tidak sama dengan inspected ditolak.
- Finding quantity nol/negatif ditolak.
- Finding yang menunjuk kategori nonaktif ditolak untuk inspeksi baru.
- Batch yang tidak dapat diinspeksi ditolak.

**Corrective action**

- Operator tidak dapat mengubah tindakan milik orang lain.
- Status tidak boleh melompati transisi yang dilarang.
- Tindakan yang menunggu verifikasi harus memiliki catatan penyelesaian sesuai kebijakan.
- Hanya role berwenang yang dapat memverifikasi.

**AI adapter**

- Respons JSON valid dipetakan ke model internal.
- Kode kategori tidak dikenal ditolak/dihilangkan sesuai aturan parser.
- Nilai severity di luar enum ditangani dengan aman.
- Timeout dan HTTP error menghasilkan error aplikasi yang jelas.
- API key tidak muncul dalam log.
- AI disabled tidak mengganggu fitur non-AI.

**Repository**

- Insert/update/delete sesuai FK.
- Query filter dan pagination.
- Commit/rollback pada transaksi inspeksi dan finding.
- Seed berjalan idempoten.

### 23.3 Perintah test

**Windows:**

```powershell
.\mvnw.cmd clean verify
```

**Linux/macOS:**

```bash
./mvnw clean verify
```

Laporan JaCoCo umumnya dapat ditemukan pada:

```text
target/site/jacoco/index.html
target/site/jacoco/jacoco.xml
```

### 23.4 Prinsip coverage

- Jangan menulis test hanya untuk menambah angka tanpa menguji perilaku.
- Uji cabang sukses, gagal, batas, dan data tidak valid.
- Gunakan fake/in-memory adapter agar use case tidak bergantung pada layanan eksternal.
- Hindari test yang tergantung urutan eksekusi.
- Jangan mengubah production logic hanya untuk membuat test lolos tanpa alasan domain.
- Simpan hasil test/JUnit dan JaCoCo sebagai build artifact bila dibutuhkan pipeline.

## 24. CI/CD dengan Jenkins

Jenkins digunakan untuk menjalankan pipeline otomatis ketika ada perubahan pada branch `main`.

### 24.1 Target delapan stage

| No. | Stage | Tujuan |
|---:|---|---|
| 1 | Checkout | Mengambil source code dari SCM |
| 2 | Build & Test | Menjalankan `clean verify`, JaCoCo, dan JUnit |
| 3 | Trivy | Memindai vulnerability dengan severity HIGH/CRITICAL sesuai konfigurasi |
| 4 | SonarQube Analysis | Mengirim hasil analisis source dan coverage |
| 5 | Quality Gate | Menunggu status Quality Gate SonarQube |
| 6 | Package | Menyiapkan `app.jar` dan `latest-app.zip` |
| 7 | Publish | Mengarsipkan artifact dan menyediakan `ARTIFACT_URL` |
| 8 | Deploy | Memanggil endpoint redeploy Delcom dan memantau progress |

### 24.2 Alur pipeline

```mermaid
flowchart TD
    A[Git push to main] --> B[Checkout]
    B --> C[Build and Test]
    C --> D[Trivy Scan]
    D --> E[SonarQube Analysis]
    E --> F[Quality Gate]
    F --> G[Package]
    G --> H[Publish Artifact]
    H --> I[Deploy to Delcom]
    I --> J[Poll deployment progress]
    J --> K[Pipeline result]
```

### 24.3 Persyaratan Jenkins

- Repository memiliki `Jenkinsfile` pada branch `main`.
- GitHub webhook diarahkan ke URL Jenkins yang diberikan pada panduan kelas.
- Credentials GitHub disimpan pada Jenkins Credentials, bukan di repository.
- SonarQube token disimpan sebagai Jenkins credential.
- Trivy tersedia pada agent Jenkins.
- Environment deployment Delcom disimpan sebagai credential/environment Jenkins.
- AI API tidak dipanggil pada pipeline; gunakan stub/mock.

### 24.4 Environment pipeline Delcom

Ikuti nama environment yang diberikan pada Detail Website Delcom dan panduan kelas, antara lain:

- `URL_REDEPLOY`
- `URL_PROGRESS`
- `DEPLOY_TOKEN`
- `WEBSITE_ID`
- `MAVEN_LOCAL_REPO`
- `ARTIFACT_URL`

Nama dan format nilai aktual harus disalin dari panel Delcom, bukan ditebak atau ditulis permanen dalam repository.

## 25. Analisis Kualitas dengan SonarQube dan Trivy

### 25.1 SonarQube

SonarQube digunakan untuk memeriksa maintainability, reliability, security hotspot, bug, vulnerability, duplikasi, dan coverage.

Contoh `sonar-project.properties`:

```properties
sonar.projectKey={{username}}-proyek-pbo2026-springboot-defectwise
sonar.projectName=DefectWise
sonar.sources=src/main/java
sonar.tests=src/test/java
sonar.java.binaries=target/classes
sonar.java.test.binaries=target/test-classes
sonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
sonar.junit.reportPaths=target/surefire-reports
sonar.coverage.exclusions=**/framework/view/**,**/framework/auth/**
sonar.exclusions=**/target/**,**/.vaadin/**,**/node_modules/**,**/frontend/generated/**,**/node/**
```

Sesuaikan `{{username}}`, package, dan pengecualian dengan repository aktual. Jangan mengecualikan domain/use case atau adapter bisnis untuk menghindari temuan.

### 25.2 Quality Gate

Target mengikuti ketentuan kelas:

- Tidak ada blocker/critical yang belum diselesaikan.
- Tidak ada secret hardcoded.
- Coverage sesuai persyaratan.
- Duplikasi kode dijaga rendah.
- Quality Gate harus lulus sebelum deploy.

### 25.3 Trivy

Trivy dijalankan untuk memindai vulnerability sesuai konfigurasi Jenkins, misalnya scanner vulnerability dengan severity `HIGH,CRITICAL` dan pipeline dibuat gagal apabila ditemukan temuan sesuai kebijakan.

Temuan harus ditinjau berdasarkan dependency, versi, exploitability, dan rekomendasi pembaruan. Jangan menyembunyikan seluruh direktori atau scanner tanpa alasan yang terdokumentasi.

## 26. Deployment ke Delcom

Deployment dilakukan melalui layanan Delcom sesuai mekanisme pada panduan PBO 2026.

### 26.1 Persiapan

1. Buat domain dan website pada Delcom.
2. Pilih teknologi `java-springboot` sesuai opsi yang diwajibkan panduan.
3. Siapkan koneksi PostgreSQL dan nilai `DB_*` yang diperlukan. Pilihan database pada konfigurasi website mengikuti instruksi Delcom; jangan menganggap database otomatis tersedia jika panel menyatakan `none`.
4. Isi environment website, termasuk `DB_*`, `ROOT_*`, `OPENAI_*` bila AI aktif, dan `APP_PORT`.
5. Salin nilai Detail Website yang diperlukan ke Jenkins Credentials/environment.
6. Pastikan file upload menggunakan storage persisten yang tersedia atau kebijakan penyimpanan yang sesuai.

### 26.2 Proses deployment

1. Push commit ke `main`.
2. Jenkins menjalankan delapan stage.
3. Build, test, Trivy, dan SonarQube harus selesai sesuai Quality Gate.
4. Artifact dikemas dan dipublikasikan.
5. Jenkins mengirim request redeploy Delcom.
6. Jenkins memeriksa status deployment melalui URL progress.
7. Setelah status berhasil, buka URL website dan verifikasi login, dashboard, database, upload, serta fitur utama.

### 26.3 Checklist pascadeploy

- [ ] Aplikasi dapat dibuka melalui URL Delcom.
- [ ] Login dan logout berjalan.
- [ ] Koneksi database berhasil.
- [ ] Seed ADMIN dibuat dengan aman.
- [ ] CRUD produk dan batch berjalan.
- [ ] Inspeksi dan temuan dapat disimpan.
- [ ] File bukti dapat dibuka dan tidak hilang sesuai kebijakan storage.
- [ ] Corrective action dapat ditugaskan dan diverifikasi.
- [ ] AI berjalan bila credential dan endpoint tersedia.
- [ ] Secret tidak tampil di halaman/log publik.
- [ ] Pipeline Jenkins menunjukkan hasil deploy yang benar.

## 27. Skenario Demonstrasi

Skenario berikut dapat digunakan untuk video penjelasan proyek dengan durasi maksimal mengikuti panduan kelas.

### 27.1 Skenario demo end-to-end

1. Login sebagai ADMIN.
2. Tunjukkan dashboard awal.
3. Tambahkan produk konveksi baru.
4. Buat pesanan produksi.
5. Buat batch produksi.
6. Login sebagai PRODUCTION_OPERATOR dan perbarui progres batch.
7. Login sebagai QC_INSPECTOR.
8. Buat inspeksi pada batch.
9. Masukkan jumlah diperiksa, diterima, rework, dan ditolak.
10. Tambahkan dua atau lebih temuan dengan kategori berbeda.
11. Upload foto bukti kecacatan.
12. Tunjukkan validasi ketika total kuantitas tidak sesuai.
13. Simpan dan submit inspeksi.
14. Jalankan analisis AI jika layanan tersedia.
15. Jelaskan perbedaan fakta inspeksi, hasil analisis, dan rekomendasi AI.
16. Terima atau tolak rekomendasi AI.
17. Buat corrective action dan tugaskan kepada operator.
18. Login sebagai operator dan perbarui progres tindakan.
19. Login kembali sebagai QC dan verifikasi hasil perbaikan.
20. Tampilkan dashboard/laporan yang diperbarui.
21. Tunjukkan struktur Clean Architecture dan relasi database.
22. Tunjukkan hasil `clean verify`, JaCoCo, Jenkins, SonarQube, Trivy, dan deployment.

### 27.2 Demo validasi penting

- Username duplikat.
- SKU duplikat.
- Kuantitas inspeksi nol.
- Jumlah accepted + rework + rejected tidak sama dengan inspected.
- Jumlah terdampak melebihi kuantitas diperiksa.
- Operator mencoba mengakses halaman ADMIN.
- Operator mencoba memperbarui corrective action milik pengguna lain.
- AI mengembalikan JSON tidak valid atau timeout.

### 27.3 Hal yang perlu dijelaskan

- Alasan memilih domain pengendalian mutu konveksi.
- Alur kerja aplikasi dari produksi sampai tindakan perbaikan.
- Fungsi setiap layer Clean Architecture.
- Relasi tabel database.
- Bagaimana aturan kuantitas inspeksi ditegakkan.
- Cara AI memperoleh data dan menghasilkan saran.
- Batasan AI dan peran keputusan QC.
- Cara pengujian memastikan sistem bekerja.
- Bagian yang dibantu AI selama pengembangan dan cara memverifikasinya.

## 28. Rencana Pengerjaan

Tahapan berikut dapat dijadikan urutan kerja agar pengembangan tidak melompat langsung ke UI atau AI sebelum domain inti stabil.

| Tahap | Fokus | Deliverable |
|---:|---|---|
| 1 | Analisis kebutuhan | Latar belakang, tujuan, scope, user story |
| 2 | Desain domain | Entity, enum, exception, business rules |
| 3 | Desain database | ERD, schema, constraints, index, seed |
| 4 | Fondasi proyek | Java 25, Spring Boot, Vaadin, config, package |
| 5 | Auth dan role | Login, logout, BCrypt, authorization |
| 6 | Master data | CRUD produk dan kategori cacat |
| 7 | Produksi | Pesanan dan batch produksi |
| 8 | Inspeksi | Form inspeksi, finding, validasi, file evidence |
| 9 | Corrective action | Assign, status, verifikasi, riwayat |
| 10 | Dashboard dan laporan | Query agregasi, grafik, filter |
| 11 | AI | Port, adapter HTTP, mock, preview, review |
| 12 | Quality assurance | Unit, integration, UI test, JaCoCo |
| 13 | CI/CD | Jenkinsfile, SonarQube, Trivy |
| 14 | Deployment | Delcom, environment, verifikasi online |
| 15 | Dokumentasi | README final, video, laporan, bukti pengujian |

### Urutan prioritas

**Prioritas 1 — Core system:** auth, master produk, pesanan, batch, inspeksi, temuan, dan corrective action.

**Prioritas 2 — Quality insight:** dashboard, filter, laporan, dan histori.

**Prioritas 3 — AI:** analisis deskripsi, pola, rekomendasi, preview, dan persetujuan QC.

**Prioritas 4 — Delivery:** pengujian menyeluruh, coverage, SonarQube, Trivy, Jenkins, dan Delcom.

## 29. Kriteria Penerimaan

Proyek dapat dianggap memenuhi rancangan minimum ketika:

### Fungsional

- [ ] Admin dapat mengelola pengguna dan role.
- [ ] Produk dapat dibuat, dilihat, diperbarui, dan dinonaktifkan.
- [ ] Pesanan produksi dan batch dapat dikelola.
- [ ] QC dapat membuat inspeksi dan mencatat temuan.
- [ ] Sistem memvalidasi keseimbangan kuantitas inspeksi.
- [ ] Foto bukti dapat disimpan dan ditampilkan dengan aman.
- [ ] Corrective action dapat ditugaskan dan dipantau.
- [ ] QC dapat memverifikasi tindakan.
- [ ] Dashboard menampilkan angka yang dapat ditelusuri.
- [ ] Hasil AI dapat ditinjau sebelum digunakan.

### Teknis

- [ ] Dependency Rule terjaga.
- [ ] Domain tidak bergantung pada Spring/Vaadin/JDBC/HTTP.
- [ ] PostgreSQL digunakan untuk persistensi utama.
- [ ] JDBC menggunakan `PreparedStatement`.
- [ ] Operasi multi-tabel menggunakan transaksi.
- [ ] Password di-hash menggunakan BCrypt atau mekanisme setara.
- [ ] Tidak ada secret dalam repository.
- [ ] Test menggunakan fake/mock untuk layanan eksternal.
- [ ] `clean verify` berhasil.
- [ ] JaCoCo memenuhi target coverage sesuai scope rubrik.
- [ ] Jenkins pipeline berhasil.
- [ ] SonarQube Quality Gate lulus.
- [ ] Trivy scan memenuhi kebijakan.
- [ ] Aplikasi ter-deploy dan dapat diakses.

## 30. Keamanan dan Privasi Data

### 30.1 Password dan akun

- Gunakan BCrypt (`BCryptPasswordEncoder`) atau password hash adaptif yang disetujui.
- Jangan menggunakan MD5 atau SHA-256 langsung untuk menyimpan password.
- Password tidak pernah dikembalikan ke UI setelah disimpan.
- Role tidak boleh dapat diubah sendiri oleh pengguna biasa.
- Nonaktifkan akun yang tidak lagi memiliki akses.

### 30.2 SQL dan database

- Gunakan `PreparedStatement` untuk semua nilai input.
- Jangan menyusun SQL dengan menggabungkan string input pengguna.
- Validasi sort key/filter yang dipakai untuk membentuk query dinamis menggunakan allowlist.
- Terapkan foreign key dan constraint.
- Gunakan database user dengan hak minimum yang diperlukan.

### 30.3 File upload

- Validasi format dan ukuran.
- Gunakan nama file acak.
- Batasi akses file.
- Simpan file di luar lokasi yang dapat dieksekusi sebagai aplikasi.
- Jangan menerima path file dari pengguna untuk dibuka langsung.

### 30.4 AI dan data

- API key hanya di environment/secret manager.
- Kirim data minimum yang diperlukan.
- Jangan mengirim password, token, atau data pribadi yang tidak relevan.
- Sanitasi input dan batasi ukuran prompt.
- Batasi timeout dan retry.
- Catat metadata pemanggilan tanpa mencatat secret.
- Tampilkan hasil AI sebagai saran, bukan keputusan final.

### 30.5 Session dan cookie

- Gunakan mekanisme session yang sesuai arsitektur aplikasi.
- Atur cookie `HttpOnly`, `Secure` pada HTTPS, dan `SameSite` sesuai kebutuhan.
- Logout harus mengakhiri sesi server.
- Proteksi CSRF harus diperhatikan untuk operasi state-changing sesuai konfigurasi Spring/Vaadin.
- Jangan menyimpan credential sensitif di local storage browser.

### 30.6 Logging dan audit

- Catat aktivitas penting: login/logout, perubahan master, submit/review inspeksi, perubahan corrective action, dan persetujuan AI.
- Jangan log password, API key, token, atau isi sensitif yang tidak diperlukan.
- Log harus cukup untuk menelusuri siapa melakukan apa dan kapan.

## 31. Penanganan Kesalahan

Gunakan exception domain/aplikasi yang konsisten, misalnya:

- `DomainException`
- `EntityNotFoundException`
- `ValidationException`
- `AuthorizationException`
- `AiServiceException`
- `FileStorageException`

Contoh pesan yang aman dan mudah dipahami:

| Kondisi | Pesan UI yang disarankan |
|---|---|
| Produk tidak ditemukan | Produk yang dipilih tidak ditemukan atau sudah tidak aktif. |
| Batch tidak tersedia | Batch tidak dapat diperiksa pada status saat ini. |
| Kuantitas tidak sesuai | Total diterima, rework, dan ditolak harus sama dengan jumlah diperiksa. |
| File terlalu besar | Ukuran file melebihi batas yang diizinkan. |
| Format file salah | Format file tidak didukung. Gunakan gambar yang diizinkan. |
| AI timeout | Layanan analisis sedang tidak merespons. Data inspeksi tetap tersimpan. |
| AI response invalid | Hasil analisis tidak dapat diproses. Silakan coba kembali atau lanjutkan tanpa AI. |
| Tidak berwenang | Anda tidak memiliki izin untuk melakukan tindakan ini. |

Jangan menampilkan stack trace, SQL, lokasi file server, API key, atau detail internal provider kepada pengguna.

## 32. Troubleshooting

| Gejala | Kemungkinan penyebab | Penanganan |
|---|---|---|
| `database does not exist` | Database belum dibuat atau nama salah | Buat database dan periksa `DB_URL` |
| `connection refused` | PostgreSQL mati atau host/port salah | Pastikan service PostgreSQL aktif dan konfigurasi benar |
| `password authentication failed` | Credential database salah | Periksa `DB_USERNAME` dan `DB_PASSWORD` |
| Driver PostgreSQL tidak ditemukan | Dependency JDBC belum terpasang | Periksa `pom.xml` dan build ulang |
| Port sudah digunakan | Ada proses lain pada port aplikasi | Ubah `APP_PORT` atau hentikan proses yang memakai port |
| Form tidak menyimpan data | Validasi atau transaksi gagal | Periksa pesan validasi dan log server |
| Foreign key violation | Data referensi tidak tersedia | Pastikan produk, batch, user, atau kategori sudah ada |
| File upload gagal | Permission atau batas ukuran | Periksa folder storage dan `MAX_UPLOAD_SIZE_MB` |
| Foto tidak muncul setelah deploy | Storage tidak persisten atau path salah | Periksa konfigurasi persistent storage |
| AI request gagal | Endpoint/key/model salah atau jaringan gagal | Periksa `OPENAI_*` tanpa mencetak key ke log |
| AI menghasilkan JSON invalid | Model tidak mengikuti schema | Validasi response, perbaiki prompt/parser, dan tampilkan error aman |
| Coverage tidak mencapai target | Cabang/kondisi belum diuji | Tambahkan test bermakna pada domain/use case/adapter |
| Sonar tidak membaca coverage | File `jacoco.xml` tidak ada atau path salah | Jalankan verify dan periksa `sonar.coverage.jacoco.xmlReportPaths` |
| Jenkins deploy gagal | Credential atau endpoint Delcom salah | Periksa Detail Website dan Jenkins Credentials |
| Vaadin dev server tidak tersedia pada build production | Profile build tidak sesuai | Jalankan build dengan profile production sesuai panduan |

## 33. Penggunaan AI dan Integritas Akademik

Penggunaan AI dalam proyek harus dijelaskan secara transparan pada video dan laporan.

Dokumentasikan:

1. Nama alat AI dan versi/model yang digunakan.
2. Bagian pengembangan yang dibantu AI, misalnya drafting dokumentasi, pembuatan test awal, debugging, atau penyusunan prompt.
3. Contoh prompt yang digunakan.
4. Bagian yang dirancang dan dipahami secara mandiri.
5. Cara memverifikasi hasil AI, misalnya code review, `clean verify`, test, JaCoCo, SonarQube, dan pengujian manual.
6. Batasan AI serta keputusan yang tetap dilakukan oleh manusia.

Mahasiswa harus memahami kode yang dikumpulkan dan mampu menjelaskan alur domain, repository JDBC, transaksi, keamanan, integrasi AI, dan pengujian. Jangan menyatakan kode telah diuji jika belum menjalankan pengujian yang sesuai.

## 34. Pengembangan Selanjutnya

Fitur berikut dapat dipertimbangkan setelah versi inti selesai:

- Analisis foto kecacatan menggunakan model vision yang telah diuji.
- Integrasi QR Code untuk identifikasi batch dan lembar inspeksi.
- Template standar inspeksi per jenis produk.
- Sampling plan yang dapat dikonfigurasi.
- Dashboard per lini produksi atau operator.
- Notifikasi corrective action yang mendekati tenggat.
- Ekspor laporan PDF/Excel.
- Integrasi barcode label produksi.
- Perbandingan kualitas pemasok bahan baku.
- Integrasi perangkat inspeksi atau mesin produksi.
- Analisis tren lebih lanjut setelah data historis mencukupi.

Semua pengembangan lanjutan harus menjaga prinsip bahwa keputusan mutu final tetap mengikuti SOP dan pihak yang berwenang.

## 35. Glosarium

| Istilah | Definisi |
|---|---|
| Konveksi | Kegiatan produksi pakaian atau produk tekstil |
| Quality Control (QC) | Proses pemeriksaan dan pengendalian mutu |
| Defect | Kecacatan atau ketidaksesuaian produk |
| Inspection | Proses pemeriksaan produk |
| Finding | Temuan spesifik yang dicatat saat inspeksi |
| Severity | Tingkat keparahan kecacatan |
| Batch | Kelompok produk yang diproses dalam satu unit produksi |
| Rework | Pengerjaan ulang untuk memperbaiki produk |
| Rejection | Produk yang ditolak berdasarkan hasil inspeksi |
| Corrective Action | Tindakan untuk menangani penyebab atau dampak masalah |
| Verification | Pemeriksaan untuk memastikan tindakan telah dilakukan dan efektif |
| Anomaly | Pola atau nilai yang berbeda dari kondisi pembanding yang ditentukan |
| Baseline | Data acuan untuk membandingkan kondisi terkini |
| Human-in-the-loop | Mekanisme yang melibatkan manusia untuk meninjau keputusan/hasil AI |
| JDBC | API Java untuk mengakses database relasional |
| Clean Architecture | Pendekatan arsitektur yang memisahkan domain, use case, adapter, dan framework |

## 36. Status Implementasi

Gunakan checklist ini untuk memperbarui status berdasarkan bukti implementasi nyata.

| Area | Status | Bukti yang tersedia |
|---|---|---|
| Analisis kebutuhan | `VERIFIED` | Spesifikasi kebutuhan lengkap pada README ini |
| Clean Architecture | `VERIFIED` | Struktur package `org.delcom.ifs25003springbootdefectwise` + `DependencyRuleTest` |
| Database | `VERIFIED` | `schema.sql` (10 tabel, 12 index), `SchemaInitializer`, `DataSeeder`, `JdbcRepositoriesIntegrationTest` (H2 PostgreSQL mode) |
| Authentication & RBAC | `VERIFIED` | BCrypt, `AuthSession`, `RouteAccessGuard`, `AccessGuard`, `AuthAndMasterDataUseCasesTest`, `VaadinViewsKaribuTest` |
| Product management | `VERIFIED` | `ProductUseCase`, `JdbcProductRepository` (allowlisted sort/search), `ProductListView` |
| Production order/batch | `VERIFIED` | `ProductionOrderUseCase`, `ProductionBatchUseCase`, workflow status, `ProductionOrderView`, `ProductionBatchView` |
| Inspection | `VERIFIED` | `InspectionUseCase`, transaksi atomik JDBC, validasi keseimbangan kuantitas, `InspectionListView`/`FormView`/`DetailView` |
| Defect findings | `VERIFIED` | 8 kategori seed, validasi kategori aktif, `LocalFileStorage` (magic bytes + kompensasi rollback), `EvidencePreviewDialog` |
| Corrective action | `VERIFIED` | `CorrectiveActionUseCase`, proteksi kepemilikan operator & anti-self-verification, `CorrectiveActionView` |
| Dashboard/report | `VERIFIED` | `DashboardAnalyticsUseCase`, `JdbcAnalyticsRepository`, deteksi anomali deterministik, `DashboardView`, `ReportView` + ekspor CSV |
| AI integration | `VERIFIED` | Port `AiService`, `OpenAiCompatibleAiService`, `OpenAiCompatibleAiServiceTest` (HTTP stub), validasi JSON & review UI human-in-the-loop |
| JaCoCo | `VERIFIED` | `.\mvnw.cmd clean verify` lulus 100% Instruction, Branch, Line, Method, dan Class (68 kelas) |
| Jenkins | `PARTIALLY_VERIFIED` | `Jenkinsfile` 8 stage tersedia; menunggu eksekusi di server Jenkins |
| SonarQube | `PARTIALLY_VERIFIED` | `sonar-project.properties` & `target/site/jacoco/jacoco.xml` siap; menunggu analisis server SonarQube |
| Trivy | `PARTIALLY_VERIFIED` | Stage Trivy (`HIGH,CRITICAL`) dikonfigurasi pada `Jenkinsfile`; menunggu runner Jenkins |
| Delcom deployment | `PLANNED` | Integrasi deploy & polling progress dikonfigurasi pada `Jenkinsfile`; menunggu credential & website Delcom |

> Ubah status menjadi `IN_PROGRESS`, `PARTIALLY_VERIFIED`, atau `VERIFIED` hanya setelah ada bukti yang dapat diperiksa. Hindari menandai seluruh fitur selesai berdasarkan mockup atau dokumentasi.

## 37. Lisensi dan Kontribusi

Lisensi proyek mengikuti ketentuan akademik dan kebijakan repository yang ditetapkan pemilik proyek. Jika repository dibuka untuk publik, tambahkan file `LICENSE` yang sesuai sebelum menyatakan proyek menggunakan lisensi tertentu.

### Panduan kontribusi

1. Buat branch dari `main` untuk setiap perubahan.
2. Gunakan nama branch yang menjelaskan pekerjaan, misalnya `feature/inspection-form` atau `fix/inspection-validation`.
3. Pastikan perubahan mengikuti Dependency Rule.
4. Tambahkan atau perbarui test untuk perubahan business logic.
5. Jalankan `clean verify` sebelum pull request/merge.
6. Jangan commit `.env`, credential, upload pribadi, atau hasil build.
7. Jelaskan perubahan database melalui schema/migration yang idempoten.
8. Perbarui README jika alur, environment, atau fitur berubah.

---

## Penutup

DefectWise dirancang sebagai sistem pengendalian mutu produksi konveksi yang menempatkan data inspeksi, klasifikasi kecacatan, analisis pola, dan tindakan perbaikan dalam satu alur yang saling terhubung. Integrasi AI digunakan untuk membantu petugas memperoleh wawasan dan rekomendasi, sementara keputusan mutu tetap berada pada pengguna yang berwenang.

Keberhasilan proyek tidak hanya diukur dari tampilan aplikasi, tetapi juga dari ketepatan aturan bisnis, konsistensi database, keamanan, pemisahan arsitektur, kualitas pengujian, hasil pipeline, dan kemampuan pengembang menjelaskan setiap bagian sistem.

**DefectWise — Measure Quality, Understand Defects, Improve Production.**
