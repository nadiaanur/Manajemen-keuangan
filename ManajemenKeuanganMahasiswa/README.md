# Manajemen Keuangan Mahasiswa

Aplikasi desktop Java Swing untuk membantu mahasiswa mencatat uang saku, pemasukan, pengeluaran, anggaran kategori, serta membuat laporan keuangan. Data disimpan secara lokal menggunakan SQLite.

## Fitur utama

- Login dan registrasi akun mahasiswa.
- Dashboard saldo, ringkasan pemasukan/pengeluaran mingguan, dan perbandingan kategori.
- CRUD transaksi pemasukan dan pengeluaran.
- Pencarian transaksi langsung berdasarkan keterangan, kategori, tanggal, atau nominal.
- Pengaturan uang saku dan batas anggaran kategori.
- Void/pembatalan transaksi dengan pengembalian sisa anggaran.
- Riwayat transaksi, filter periode dan jenis transaksi.
- Ekspor laporan CSV dan PDF.
- Pengelolaan profil dan perubahan kata sandi.

## Struktur kode

```text
src/manajemenkeuangan/
├── Main.java
├── config/   KoneksiDB.java
├── dao/      PenggunaDAO.java, BudgetDAO.java, TransactionDAO.java
├── model/    Pengguna.java, Budget.java, Transaction.java
├── service/  AuthService.java, KeuanganService.java, LaporanService.java,
│             PdfLaporanWriter.java
├── util/     PasswordUtil.java
└── view/     FormLogin.java, RegisterFrame.java, FormKasir.java, Theme.java
```

- **View** mengelola form Swing dan interaksi pengguna.
- **Service** menerapkan aturan bisnis, validasi, dan transaksi atomik.
- **DAO** menjalankan SQL untuk akses data.
- **Model** merepresentasikan data pengguna, anggaran, dan transaksi.
- **Config** mengatur koneksi, skema, migrasi, foreign key, commit, dan rollback.
- **Util** menyediakan hashing kata sandi.

## Skema SQLite

Database: `data/keuangan.db` (SQLite `user_version = 5`).

```sql
CREATE TABLE users (
  id_user INTEGER PRIMARY KEY AUTOINCREMENT,
  username TEXT NOT NULL UNIQUE COLLATE NOCASE,
  password TEXT NOT NULL,
  nama_lengkap TEXT NOT NULL,
  peran TEXT NOT NULL CHECK (peran IN ('admin','mahasiswa')),
  uang_saku REAL NOT NULL DEFAULT 0
);

CREATE TABLE budgets (
  id_budget INTEGER PRIMARY KEY AUTOINCREMENT,
  id_user INTEGER NOT NULL REFERENCES users(id_user) ON DELETE CASCADE,
  kategori TEXT NOT NULL,
  batas_anggaran REAL NOT NULL DEFAULT 0,
  sisa_anggaran REAL NOT NULL DEFAULT 0,
  id_trx_awal INTEGER NOT NULL DEFAULT 0,
  UNIQUE (id_user, kategori)
);

CREATE TABLE transactions (
  id_trx INTEGER PRIMARY KEY AUTOINCREMENT,
  id_user INTEGER NOT NULL REFERENCES users(id_user) ON DELETE CASCADE,
  id_budget INTEGER NOT NULL REFERENCES budgets(id_budget),
  jenis TEXT NOT NULL CHECK (jenis IN ('Pemasukan','Pengeluaran')),
  keterangan TEXT NOT NULL,
  nominal REAL NOT NULL CHECK (nominal > 0),
  tanggal TEXT NOT NULL
);
```

Relasi: `users` 1..n `budgets`; `users` 1..n `transactions`; `budgets` 1..n `transactions`. `KoneksiDB` mengaktifkan `PRAGMA foreign_keys = ON` pada setiap koneksi. Operasi yang mengubah transaksi dan sisa anggaran dijalankan dalam satu transaksi database sehingga kegagalan menyebabkan rollback.

## Class diagram

Lihat `docs/CLASS_DIAGRAM.md` untuk diagram Mermaid yang dapat dirender di editor Markdown yang mendukung Mermaid.

## Lingkungan dan library

- JDK 11 atau lebih baru.
- Apache NetBeans dengan dukungan proyek Java Ant.
- SQLite JDBC `lib/sqlite-jdbc-3.46.1.3.jar`.
- iText 2.1.7 `lib/itext-2.1.7.jar` untuk ekspor PDF (API `com.lowagie`).

Semua library yang diperlukan disertakan di folder `lib/` dan direferensikan menggunakan path relatif. Tidak diperlukan path JAR dari komputer pengembang.

## Menjalankan dari NetBeans

1. Ekstrak ZIP proyek.
2. NetBeans → **File → Open Project**, pilih folder `ManajemenKeuanganMahasiswa`.
3. Periksa **Project Properties → Libraries**; pastikan kedua JAR dari folder `lib/` terdaftar pada classpath.
4. Pastikan `Main Class` adalah `manajemenkeuangan.Main`.
5. Klik **Clean and Build**, kemudian **Run**.

Database memakai relative path `data/keuangan.db`. Jalankan proyek dengan working directory folder proyek agar file database yang digunakan adalah folder `data` milik proyek.

## Menjalankan hasil rilis

Setelah `Clean and Build`, folder `dist/` berisi:

```text
dist/
├── ManajemenKeuanganMahasiswa.jar
├── lib/
│   ├── sqlite-jdbc-3.46.1.3.jar
│   └── itext-2.1.7.jar
└── data/
    └── keuangan.db
```

Buka terminal pada folder `dist/`, lalu jalankan:

```bash
java -jar ManajemenKeuanganMahasiswa.jar
```

Jangan memisahkan file JAR dari folder `lib/` dan `data/`.

## Data dan keamanan

- Password disimpan sebagai hash PBKDF2, bukan teks biasa.
- Database yang sudah ada tidak dihapus saat aplikasi dijalankan.
- Saat migrasi skema, aplikasi membuat `data/keuangan_backup.db` sebelum perubahan apabila belum tersedia.
- Simpan salinan cadangan database secara berkala. Jangan menghapus `keuangan_backup.db` sebelum data hasil migrasi diverifikasi.
- File database pada ZIP adalah data kerja yang disertakan bersama proyek. Ganti atau kosongkan data demonstrasi hanya setelah membuat backup dan memastikan tidak ada data penting.

## Batasan dokumentasi

Screenshot panduan pengguna harus diambil langsung dari aplikasi yang berjalan pada komputer pengguna agar sesuai dengan implementasi nyata. Daftar screenshot yang perlu dilampirkan ada di `docs/USER_MANUAL.md`; tidak ada gambar antarmuka simulasi yang diklaim sebagai screenshot aplikasi.

## Pembaruan fitur (revisi 28 Desember 2026)

- Laporan dapat dipilih berdasarkan periode harian, mingguan, bulanan, dan tahunan. Ringkasan dan grafik mengambil agregasi transaksi dari SQLite.
- Form pemasukan/pengeluaran dan filter riwayat menyediakan tombol kalender untuk memilih tanggal.
- Ekspor riwayat disederhanakan menjadi dua tombol (CSV/PDF); jenis transaksi dipilih melalui filter jenis sehingga tidak perlu tombol ekspor terpisah untuk setiap jenis.
- Anggaran mingguan disimpan per pengguna dan dihitung berdasarkan minggu Senin–Minggu. Aplikasi menampilkan peringatan ketika penggunaan mencapai 80% dan ketika melewati batas.
- Target tabungan menyimpan nama, nilai target, dan jumlah terkumpul, serta menampilkan progress bar.
- Peringatan konsumtif ditampilkan ketika kategori Konsumtif mencapai minimal 50% dari total pengeluaran minggu berjalan.
- Tombol Tema Gelap/Tema Terang tersedia di dashboard.

### Cara masuk

Username, email, atau nomor HP dengan password, serta akun Google (lihat `docs/LOGIN_GOOGLE.md`). Tabel `users` mendapat kolom `email`, `no_hp`, dan `google_sub`; database lama dicadangkan ke `data/keuangan_backup_sebelum_login.db`. Kode OTP SMS/email belum tersedia.

### Catatan verifikasi

Proyek berhasil melalui `ant clean jar` dengan JDK yang tersedia pada lingkungan build. Uji antarmuka manual, bukti screenshot, dan pengujian login eksternal harus dilakukan setelah konfigurasi di komputer pengembang.

## Grafik dan tampilan laporan

Menu **Laporan Keuangan** menampilkan dua visualisasi yang diperbarui dari ringkasan transaksi SQLite sesuai periode yang dipilih:

- **Diagram lingkaran (Pie Chart):** membandingkan pengeluaran kategori konsumtif dan nonkonsumtif.
- **Diagram batang (Bar Chart):** membandingkan total pemasukan dan pengeluaran pada periode laporan.

Tampilan laporan menggunakan kartu grafik, tipografi Segoe UI, warna kontras, dan ringkasan laporan di bagian bawah. Grafik diperbarui ketika periode laporan diganti atau tombol Perbarui Laporan ditekan.

## Pembaruan tampilan

- Menu sidebar berikon menggantikan tab, dengan halaman masuk dan daftar baru.
- Dashboard: kartu saldo, indikator batas mingguan, grafik belanja, target tabungan, dan transaksi terbaru. Angka dashboard selalu untuk minggu berjalan.
- Form transaksi dan kalender baru, tabel dengan label kategori berwarna, serta mode gelap.
- Huruf Plus Jakarta Sans (lisensi SIL OFL, lihat `src/manajemenkeuangan/view/fonts/OFL.txt`).
