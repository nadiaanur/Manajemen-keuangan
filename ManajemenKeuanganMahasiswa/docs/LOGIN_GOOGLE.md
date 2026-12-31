# Mengaktifkan "Lanjutkan dengan Google"

Login email dan nomor HP (dengan password) langsung bisa dipakai. Google perlu satu kali pengaturan.

1. Buka https://console.cloud.google.com dan buat proyek baru.
2. Buka **Google Auth Platform**, isi nama aplikasi dan email dukungan, pilih audiens **External**.
3. Selama status masih "Testing", tambahkan alamat Gmail yang akan dipakai di **Test users**.
4. Di menu **Clients**, pilih **Create client**, jenis **Desktop app**.
5. Salin Client ID dan Client secret.
6. Di folder `data/`, salin `google.properties.contoh` menjadi `google.properties`, lalu isi:

       client_id=....apps.googleusercontent.com
       client_secret=....

   Untuk menjalankan JAR dari `dist/`, letakkan file yang sama di `dist/data/`.
7. Jalankan aplikasi, klik **Lanjutkan dengan Google**. Perlu koneksi internet.

Jangan mengunggah `google.properties` ke GitHub atau membagikannya.

## Perilaku akun

- Pengguna Google baru otomatis dibuatkan akun.
- Bila emailnya sudah dipakai akun lokal, masuk dengan password dulu, lalu pilih **Hubungkan akun Google** di Profil.

## Belum tersedia

Kode OTP lewat SMS atau email memerlukan penyedia layanan berbayar atau server pengirim, jadi belum dibuat.
