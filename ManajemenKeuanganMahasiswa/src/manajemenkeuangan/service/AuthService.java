package manajemenkeuangan.service;

import manajemenkeuangan.dao.BudgetDAO;
import manajemenkeuangan.config.KoneksiDB;
import manajemenkeuangan.dao.PenggunaDAO;
import manajemenkeuangan.model.Pengguna;
import manajemenkeuangan.util.Kontak;
import manajemenkeuangan.util.PasswordUtil;

/** Menangani login, registrasi, dan perubahan profil pengguna. */
public class AuthService {
    private final PenggunaDAO penggunaDAO = new PenggunaDAO();
    private final BudgetDAO budgetDAO = new BudgetDAO();

    /** Masuk dengan username, email, atau nomor HP. Mengembalikan null bila gagal. */
    public Pengguna login(String identitas, String password) {
        if (blank(identitas) || blank(password)) return null;
        String teks = identitas.trim();
        Pengguna u = KoneksiDB.inTransaction(c -> {
            Pengguna hasil = penggunaDAO.findByUsername(c, teks);
            if (hasil != null && PasswordUtil.cocok(password, hasil.getPasswordHash())) return hasil;
            if (teks.contains("@")) return penggunaDAO.findByEmail(c, teks.toLowerCase(java.util.Locale.ROOT));
            try {
                return penggunaDAO.findByNoHp(c, Kontak.nomorHp(teks));
            } catch (IllegalArgumentException bukanNomor) {
                return null;
            }
        });
        return u != null && PasswordUtil.cocok(password, u.getPasswordHash()) ? u : null;
    }

    public Pengguna register(String name, String username, String password) {
        return register(name, username, password, null, null);
    }

    /** Akun baru selalu berperan mahasiswa. Email dan nomor HP boleh kosong. */
    public Pengguna register(String name, String username, String password, String email, String noHp) {
        if (blank(name) || blank(username) || blank(password))
            throw new IllegalArgumentException("Nama, username, dan password wajib diisi.");
        if (password.length() < 4)
            throw new IllegalArgumentException("Password minimal 4 karakter.");
        Kontak.cekUsername(username);
        String surel = Kontak.email(email), hp = Kontak.nomorHp(noHp);
        String hash = PasswordUtil.hash(password);
        return KoneksiDB.inTransaction(c -> {
            if (penggunaDAO.findByUsername(c, username.trim()) != null)
                throw new IllegalStateException("Registrasi gagal. Username sudah digunakan.");
            cekKontakBebas(c, 0, surel, hp);
            long id = penggunaDAO.insert(c, name.trim(), username.trim(), hash, Pengguna.MAHASISWA);
            penggunaDAO.simpanKontak(c, id, surel, hp);
            budgetDAO.buatDefault(c, id);
            return penggunaDAO.findByUsername(c, username.trim());
        });
    }

    /**
     * Masuk dengan Google. Akun dikenali dari ID Google, bukan dari email, karena email
     * yang diketik saat daftar lokal tidak pernah diverifikasi.
     */
    public Pengguna loginGoogle(GoogleAuthService.Profil profil) {
        String surel = Kontak.email(profil.email);
        return KoneksiDB.inTransaction(c -> {
            Pengguna u = penggunaDAO.findByGoogleSub(c, profil.sub);
            if (u != null) return u;
            if (penggunaDAO.findByEmail(c, surel) != null)
                throw new IllegalStateException("Email " + surel + " sudah dipakai akun lain. Masuk dengan "
                        + "password, lalu pilih Hubungkan akun Google di menu Profil.");
            String dasar = surel.substring(0, surel.indexOf('@'));
            if (dasar.matches("\\+?[\\d\\-]{9,}")) dasar = "user" + dasar;
            String username = dasar;
            for (int i = 2; penggunaDAO.findByUsername(c, username) != null; i++) username = dasar + i;
            long id = penggunaDAO.insert(c, profil.nama, username, "google", Pengguna.MAHASISWA);
            penggunaDAO.simpanKontak(c, id, surel, null);
            penggunaDAO.simpanGoogle(c, id, profil.sub);
            budgetDAO.buatDefault(c, id);
            return penggunaDAO.findByUsername(c, username);
        });
    }

    /** Menghubungkan akun Google ke pengguna yang sedang login. */
    public void hubungkanGoogle(Pengguna current, GoogleAuthService.Profil profil) {
        String surel = Kontak.email(profil.email);
        KoneksiDB.inTransaction(c -> {
            Pengguna lain = penggunaDAO.findByGoogleSub(c, profil.sub);
            if (lain != null && lain.getId() != current.getId())
                throw new IllegalStateException("Akun Google ini sudah terhubung ke pengguna lain.");
            penggunaDAO.simpanGoogle(c, current.getId(), profil.sub);
            if (current.getEmail() == null && penggunaDAO.findByEmail(c, surel) == null) {
                penggunaDAO.simpanKontak(c, current.getId(), surel, current.getNoHp());
                current.setEmail(surel);
            }
            return null;
        });
        current.setGoogleSub(profil.sub);
    }

    public boolean updateProfile(Pengguna current, String oldPassword, String name,
                                 String newUsername, String newPassword) {
        if (current == null) throw new IllegalArgumentException("Pengguna belum login.");
        return updateProfile(current, oldPassword, name, newUsername, newPassword,
                current.getEmail(), current.getNoHp());
    }

    /** newPassword boleh kosong jika password tidak diganti. */
    public boolean updateProfile(Pengguna current, String oldPassword, String name,
                                 String newUsername, String newPassword, String email, String noHp) {
        if (current == null) throw new IllegalArgumentException("Pengguna belum login.");
        if (current.punyaPassword() && !PasswordUtil.cocok(oldPassword, current.getPasswordHash()))
            throw new IllegalArgumentException("Password saat ini tidak sesuai.");
        if (blank(name) || blank(newUsername))
            throw new IllegalArgumentException("Nama dan username tidak boleh kosong.");
        if (!newUsername.trim().equals(current.getUsername())) Kontak.cekUsername(newUsername);
        if (!newPassword.isEmpty() && (blank(newPassword) || newPassword.length() < 4))
            throw new IllegalArgumentException("Password baru minimal 4 karakter.");
        String hash = newPassword.isEmpty() ? current.getPasswordHash() : PasswordUtil.hash(newPassword);
        String surel = Kontak.email(email), hp = Kontak.nomorHp(noHp);

        boolean saved = KoneksiDB.inTransaction(c -> {
            Pengguna existing = penggunaDAO.findByUsername(c, newUsername.trim());
            if (existing != null && existing.getId() != current.getId()) return false;
            cekKontakBebas(c, current.getId(), surel, hp);
            penggunaDAO.simpanKontak(c, current.getId(), surel, hp);
            return penggunaDAO.update(c, current.getId(), name.trim(), newUsername.trim(), hash);
        });
        if (saved) {
            current.setName(name.trim());
            current.setUsername(newUsername.trim());
            current.setPasswordHash(hash);
            current.setEmail(surel);
            current.setNoHp(hp);
        }
        return saved;
    }

    private void cekKontakBebas(java.sql.Connection c, long id, String email, String noHp)
            throws java.sql.SQLException {
        Pengguna a = penggunaDAO.findByEmail(c, email), b = penggunaDAO.findByNoHp(c, noHp);
        if (a != null && a.getId() != id) throw new IllegalStateException("Email sudah digunakan.");
        if (b != null && b.getId() != id) throw new IllegalStateException("Nomor HP sudah digunakan.");
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
