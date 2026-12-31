# Panduan Pengguna – Manajemen Keuangan Mahasiswa

## 1. Instalasi dan menjalankan aplikasi

1. Ekstrak folder proyek atau paket rilis.
2. Pastikan Java/JDK 11 atau lebih baru tersedia.
3. Untuk paket rilis, pastikan file `ManajemenKeuanganMahasiswa.jar`, folder `lib/`, dan folder `data/` berada dalam satu folder `dist/`.
4. Buka terminal di folder `dist/` dan jalankan `java -jar ManajemenKeuanganMahasiswa.jar`.
5. Untuk penggunaan melalui NetBeans, buka proyek dan tekan **Run**.

**Screenshot yang perlu ditambahkan:** jendela terminal dengan perintah dan aplikasi yang berhasil terbuka.

## 2. Login dan registrasi

- Masukkan username dan password yang sudah terdaftar, lalu pilih **Masuk**.
- Jika belum memiliki akun, pilih tautan/tombol pendaftaran, isi nama, username, dan password, lalu buat akun.
- Username harus unik. Password minimal empat karakter sesuai validasi aplikasi.

**Screenshot yang perlu ditambahkan:** form login dan form registrasi dari aplikasi berjalan.

## 3. Dashboard

Setelah login, tab Dashboard menampilkan saldo saat ini, total pemasukan mingguan, total pengeluaran mingguan, dan perbandingan pengeluaran konsumtif dengan nonkonsumtif.

**Screenshot yang perlu ditambahkan:** Dashboard setelah akun memiliki data transaksi.

## 4. Mencatat pemasukan atau pengeluaran

1. Buka tab **Pemasukan** atau **Pengeluaran**.
2. Pilih **Tambah Pemasukan** atau **Tambah Pengeluaran**.
3. Isi tanggal dengan format `YYYY-MM-DD`, kategori, keterangan, dan nominal.
4. Simpan. Data akan muncul pada tabel dan ringkasan diperbarui.
5. Pilih baris transaksi lalu gunakan **Ubah** untuk mengedit atau **Batalkan / Hapus Transaksi** untuk melakukan void.

Nominal harus berupa angka positif. Pengeluaran juga memeriksa saldo dan sisa anggaran. Jika proses gagal, perubahan database dibatalkan melalui rollback.

**Screenshot yang perlu ditambahkan:** form tambah transaksi, tabel pemasukan, tabel pengeluaran, dan dialog konfirmasi void.

## 5. Anggaran

1. Buka tab **Anggaran**.
2. Isi uang saku dan batas anggaran tiap kategori pengeluaran.
3. Pilih **Simpan Anggaran**.
4. Perhatikan informasi sisa anggaran yang ditampilkan.

Total batas anggaran tidak boleh melebihi uang saku jika uang saku diisi lebih dari nol.

**Screenshot yang perlu ditambahkan:** halaman Anggaran sebelum dan sesudah menyimpan.

## 6. Laporan dan riwayat

- Tab **Laporan Keuangan** menampilkan ringkasan periode mingguan/bulanan dan grafik.
- Tab **Riwayat & Ekspor** menampilkan riwayat transaksi.
- Isi tanggal mulai dan akhir dalam format `YYYY-MM-DD`, lalu pilih **Filter**. Kosongkan keduanya dan pilih **Semua** untuk menampilkan seluruh periode.
- Pilih jenis transaksi jika ingin membatasi riwayat menjadi pemasukan atau pengeluaran.
- Gunakan tombol CSV atau PDF yang sesuai untuk menyimpan laporan.

**Screenshot yang perlu ditambahkan:** laporan dan grafik, filter periode, serta contoh hasil ekspor CSV dan PDF.

## 7. Profil pengguna

Buka tab **Profil Pengguna**, ubah nama atau username, masukkan password saat ini, dan isi password baru jika ingin menggantinya. Pilih **Simpan Perubahan Profil**.

**Screenshot yang perlu ditambahkan:** halaman Profil Pengguna.

## 8. Pesan peringatan umum

| Pesan/kondisi | Penyebab | Tindakan |
|---|---|---|
| Format tanggal tidak valid | Tanggal bukan `YYYY-MM-DD` | Perbaiki tanggal, contoh `2026-12-28` |
| Nominal tidak valid | Kosong, bukan angka, nol, atau negatif | Masukkan nominal positif |
| Saldo tidak mencukupi | Pengeluaran membuat saldo menjadi negatif | Catat pemasukan atau koreksi nominal |
| Pengeluaran melebihi sisa anggaran | Nominal lebih besar dari sisa anggaran kategori | Sesuaikan nominal atau anggaran |
| Username sudah digunakan | Username terdaftar pada akun lain | Gunakan username berbeda |
| Library SQLite tidak ditemukan | JAR SQLite tidak ada pada classpath | Tambahkan `lib/sqlite-jdbc-3.46.1.3.jar`, lalu Clean and Build |
| Ekspor PDF gagal | Library PDF tidak tersedia pada classpath | Pastikan `lib/itext-2.1.7.jar` tersedia |

## 9. Logout

Pilih **Logout**, lalu konfirmasi untuk kembali ke halaman login.

## Melihat Grafik Keuangan

1. Buka menu **Laporan Keuangan**.
2. Pilih periode Harian, Mingguan, Bulanan, atau Tahunan.
3. Diagram lingkaran memperlihatkan perbandingan pengeluaran konsumtif dan nonkonsumtif.
4. Diagram batang memperlihatkan perbandingan total pemasukan dan pengeluaran.
5. Grafik mengikuti periode yang dipilih dan mengambil angka dari ringkasan transaksi pada database SQLite.
