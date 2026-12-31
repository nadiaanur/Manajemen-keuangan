# Catatan Pengujian – Revisi PBO Pertemuan 14

## Build
- `ant clean jar`: BUILD SUCCESSFUL.
- Kompilasi menggunakan source/target Java 11; lingkungan build menggunakan JDK 21.

## Pemeriksaan kode dan fitur
- Laporan harian/mingguan/bulanan/tahunan menggunakan rentang tanggal dan agregasi SQL SQLite.
- Grafik menggunakan nilai ringkasan hasil query SQLite.
- Anggaran mingguan tersimpan per pengguna; peringatan ditampilkan pada 80% dan 100% batas.
- Target tabungan tersimpan di SQLite dan progress dihitung dari target dan jumlah terkumpul.
- Peringatan konsumtif aktif pada porsi 50% atau lebih dari total pengeluaran minggu berjalan.
- Pemilihan tanggal memakai dialog kalender pada form transaksi dan filter riwayat.
- Ekspor riwayat memakai satu tombol CSV dan satu tombol PDF sesuai jenis yang dipilih.
- Tema terang/gelap dapat ditukar dari dashboard.

## Belum dapat diverifikasi / memerlukan konfigurasi eksternal
- Login Google: memerlukan OAuth Client ID/secret dan konfigurasi OAuth.
- Login nomor HP: memerlukan layanan OTP/SMS dan API key.
- Uji manual seluruh alur GUI, screenshot bukti penggunaan, serta uji `.jar` di komputer target perlu dilakukan di NetBeans pengguna.
- Pengujian JUnit 5 otomatis belum disertakan.

## Catatan ambang peringatan
- Ambang peringatan anggaran mingguan: 80% (mendekati batas) dan 100% (melewati batas).
- Ambang pengeluaran konsumtif: 50% dari total pengeluaran minggu berjalan.
