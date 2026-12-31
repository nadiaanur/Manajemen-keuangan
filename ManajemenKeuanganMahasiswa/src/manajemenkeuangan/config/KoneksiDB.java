package manajemenkeuangan.config;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import manajemenkeuangan.dao.BudgetDAO;
import manajemenkeuangan.dao.PenggunaDAO;
import manajemenkeuangan.model.Budget;
import manajemenkeuangan.model.Pengguna;
import manajemenkeuangan.util.PasswordUtil;

/**
 * Koneksi SQLite, pembuatan skema, migrasi, dan helper transaksi database.
 * Skema: users 1-n budgets 1-n transactions, users 1-n transactions.
 */
public final class KoneksiDB {
    private static final String FILE = "data/keuangan.db";
    private static final int VERSI = 5;
    private static boolean ready = false;

    private KoneksiDB() { }

    @FunctionalInterface
    public interface Work<T> {
        T run(Connection conn) throws SQLException;
    }

    /** Satu Connection untuk seluruh pekerjaan: commit bila sukses, rollback bila gagal. */
    public static <T> T inTransaction(Work<T> work) {
        try {
            init();
            try (Connection conn = connect()) {
                conn.setAutoCommit(false);
                try {
                    T hasil = work.run(conn);
                    conn.commit();
                    return hasil;
                } catch (SQLException | RuntimeException e) {
                    conn.rollback();
                    throw e;
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Kesalahan database: " + e.getMessage(), e);
        }
    }

    private static Connection connect() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver SQLite (lib/sqlite-jdbc-*.jar) tidak ditemukan.", e);
        }
        Connection conn = DriverManager.getConnection("jdbc:sqlite:" + FILE);
        try (Statement s = conn.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
            s.execute("PRAGMA busy_timeout = 5000");
        }
        return conn;
    }

    private static synchronized void init() throws SQLException {
        if (ready) return;
        File db = new File(FILE);
        db.getParentFile().mkdirs();
        boolean sudahAda = db.length() > 0;
        try (Connection conn = connect()) {
            int versi;
            try (Statement s = conn.createStatement(); ResultSet rs = s.executeQuery("PRAGMA user_version")) {
                versi = rs.next() ? rs.getInt(1) : 0;
            }
            if (versi < VERSI) {
                if (sudahAda) cadangkan(db);
                conn.setAutoCommit(false);
                try {
                    bangunSkema(conn, versi);
                    conn.commit();
                } catch (SQLException | RuntimeException e) {
                    conn.rollback();
                    throw e;
                }
            }
        }
        tambahKolomLogin(db);
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS weekly_budgets (id_user INTEGER PRIMARY KEY REFERENCES users(id_user) ON DELETE CASCADE, batas REAL NOT NULL DEFAULT 0)");
            st.execute("CREATE TABLE IF NOT EXISTS savings_goals (id_user INTEGER PRIMARY KEY REFERENCES users(id_user) ON DELETE CASCADE, nama TEXT NOT NULL DEFAULT 'Tabungan', target REAL NOT NULL DEFAULT 0, terkumpul REAL NOT NULL DEFAULT 0)");
        }
        ready = true;
    }

    /** Kolom login email, nomor HP, dan Google. Database dicadangkan sebelum diubah. */
    private static void tambahKolomLogin(File db) throws SQLException {
        try (Connection conn = connect()) {
            if (adaKolom(conn, "users", "google_sub")) return;
            File salinan = new File(db.getParentFile(), "keuangan_backup_sebelum_login.db");
            if (!salinan.exists()) {
                try {
                    Files.copy(db.toPath(), salinan.toPath());
                } catch (IOException e) {
                    throw new SQLException("Gagal membuat cadangan database: " + e.getMessage(), e);
                }
            }
            conn.setAutoCommit(false);
            try (Statement s = conn.createStatement()) {
                for (String kolom : new String[]{"email", "no_hp", "google_sub"}) {
                    if (!adaKolom(conn, "users", kolom)) s.execute("ALTER TABLE users ADD COLUMN " + kolom + " TEXT");
                    s.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_users_" + kolom + " ON users(" + kolom + ")");
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /** Menyalin database lama sebelum dimigrasi. */
    private static void cadangkan(File db) throws SQLException {
        File salinan = new File(db.getParentFile(), "keuangan_backup.db");
        if (salinan.exists()) return;
        try {
            Files.copy(db.toPath(), salinan.toPath());
        } catch (IOException e) {
            throw new SQLException("Gagal membuat cadangan database: " + e.getMessage(), e);
        }
    }

    private static void bangunSkema(Connection conn, int versi) throws SQLException {
        // Migrasi ringan dari skema versi 4: ganti nama tabel pengguna menjadi users.
        // SQLite otomatis memperbarui referensi foreign key pada budgets dan transactions.
        if (adaTabel(conn, "pengguna") && adaKolom(conn, "pengguna", "id_user")) {
            try (Statement s = conn.createStatement()) {
                s.execute("ALTER TABLE pengguna RENAME TO users");
                if (adaKolom(conn, "users", "password_hash")) {
                    s.execute("ALTER TABLE users RENAME COLUMN password_hash TO password");
                }
                s.execute("PRAGMA user_version = " + VERSI);
            }
            return;
        }
        if (adaTabel(conn, "users") && adaKolom(conn, "users", "id_user")) {
            try (Statement s = conn.createStatement()) {
                if (adaKolom(conn, "users", "password_hash")) {
                    s.execute("ALTER TABLE users RENAME COLUMN password_hash TO password");
                }
                s.execute("PRAGMA user_version = " + VERSI);
            }
            return;
        }

        // Migrasi dari skema teks/SQLite lama ke tiga tabel relasional.
        boolean adaUsersLama = adaTabel(conn, "users");
        String tabelLama = adaUsersLama ? "users" : adaTabel(conn, "pengguna") ? "pengguna" : null;
        List<Object[]> akun = new ArrayList<>(), trx = new ArrayList<>(), saku = new ArrayList<>();
        if (tabelLama != null) {
            akun = baca(conn, "SELECT id, name, username, "
                    + (adaUsersLama ? "password, 'mahasiswa'" : "password_hash, peran") + " FROM " + tabelLama);
            if (adaTabel(conn, "transaksi") && adaTabel(conn, "dompet")) {
                trx = baca(conn, "SELECT d.user_id, t.jenis, t.kategori, t.keterangan, t.nominal, t.tanggal "
                        + "FROM transaksi t INNER JOIN dompet d ON d.id = t.dompet_id "
                        + (adaKolom(conn, "transaksi", "status") ? "WHERE t.status = 'Aktif' " : "")
                        + "ORDER BY t.tanggal, t.rowid");
            }
            if (adaTabel(conn, "budget") && adaKolom(conn, "budget", "uang_saku")) {
                saku = baca(conn, "SELECT user_id, uang_saku FROM budget");
            }
        }
        try (Statement s = conn.createStatement()) {
            for (String t : new String[]{"transaksi", "budget", "dompet", "users", "pengguna"}) {
                if (tabelLama != null) s.execute("DROP TABLE IF EXISTS " + t);
            }
            s.execute("CREATE TABLE users ("
                    + "id_user INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "username TEXT NOT NULL UNIQUE COLLATE NOCASE,"
                    + "password TEXT NOT NULL,"
                    + "nama_lengkap TEXT NOT NULL,"
                    + "peran TEXT NOT NULL CHECK (peran IN ('admin','mahasiswa')),"
                    + "uang_saku REAL NOT NULL DEFAULT 0)");
            s.execute("CREATE TABLE budgets ("
                    + "id_budget INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "id_user INTEGER NOT NULL REFERENCES users(id_user) ON DELETE CASCADE,"
                    + "kategori TEXT NOT NULL,"
                    + "batas_anggaran REAL NOT NULL DEFAULT 0,"
                    + "sisa_anggaran REAL NOT NULL DEFAULT 0,"
                    + "id_trx_awal INTEGER NOT NULL DEFAULT 0,"
                    + "UNIQUE (id_user, kategori))");
            s.execute("CREATE TABLE transactions ("
                    + "id_trx INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "id_user INTEGER NOT NULL REFERENCES users(id_user) ON DELETE CASCADE,"
                    + "id_budget INTEGER NOT NULL REFERENCES budgets(id_budget),"
                    + "jenis TEXT NOT NULL CHECK (jenis IN ('Pemasukan','Pengeluaran')) ,"
                    + "keterangan TEXT NOT NULL,"
                    + "nominal REAL NOT NULL CHECK (nominal > 0),"
                    + "tanggal TEXT NOT NULL)");
        }

        BudgetDAO budgetDAO = new BudgetDAO();
        for (Object[] a : akun) {
            String username = (String) a[2], nama = (String) a[1];
            String hash = adaUsersLama ? PasswordUtil.hash((String) a[3]) : (String) a[3];
            String peran = "admin".equals(a[4]) ? Pengguna.ADMIN : Pengguna.MAHASISWA;
            if (username.equalsIgnoreCase("kasir") && akun.stream()
                    .noneMatch(x -> "mahasiswa".equalsIgnoreCase((String) x[2]))) {
                username = nama = "mahasiswa";
                if (PasswordUtil.cocok("kasir123", hash)) hash = PasswordUtil.hash("mahasiswa123");
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO users(id_user, username, password, nama_lengkap, peran) VALUES (?,?,?,?,?)")) {
                ps.setObject(1, a[0]);
                ps.setString(2, username);
                ps.setString(3, hash);
                ps.setString(4, nama);
                ps.setString(5, peran);
                ps.executeUpdate();
            }
            budgetDAO.buatDefault(conn, ((Number) a[0]).longValue());
        }
        for (Object[] u : saku) {
            new PenggunaDAO().simpanUangSaku(conn, ((Number) u[0]).longValue(), ((Number) u[1]).doubleValue());
        }
        for (Object[] t : trx) {
            long idUser = ((Number) t[0]).longValue();
            Budget b = budgetDAO.cariAtauBuat(conn, idUser, (String) t[2]);
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO transactions"
                    + "(id_user, id_budget, jenis, keterangan, nominal, tanggal) VALUES (?,?,?,?,?,?)")) {
                ps.setLong(1, idUser);
                ps.setLong(2, b.getIdBudget());
                ps.setObject(3, t[1]);
                ps.setObject(4, t[3]);
                ps.setObject(5, t[4]);
                ps.setObject(6, t[5]);
                ps.executeUpdate();
            }
        }

        if (versi < 2) {
            akunBawaan(conn, "Administrator", "admin", "admin123", Pengguna.ADMIN);
            akunBawaan(conn, "Mahasiswa", "mahasiswa", "mahasiswa123", Pengguna.MAHASISWA);
        }
        try (Statement s = conn.createStatement()) {
            s.execute("PRAGMA user_version = " + VERSI);
        }
    }

    private static void akunBawaan(Connection conn, String nama, String username,
                                   String password, String peran) throws SQLException {
        PenggunaDAO dao = new PenggunaDAO();
        if (dao.findByUsername(conn, username) != null) return;
        long id = dao.insert(conn, nama, username, PasswordUtil.hash(password), peran);
        new BudgetDAO().buatDefault(conn, id);
    }

    private static List<Object[]> baca(Connection conn, String sql) throws SQLException {
        List<Object[]> hasil = new ArrayList<>();
        try (Statement s = conn.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            int n = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                Object[] baris = new Object[n];
                for (int i = 0; i < n; i++) baris[i] = rs.getObject(i + 1);
                hasil.add(baris);
            }
        }
        return hasil;
    }

    private static boolean adaTabel(Connection conn, String nama) throws SQLException {
        return !baca(conn, "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = '" + nama + "'").isEmpty();
    }

    private static boolean adaKolom(Connection conn, String tabel, String kolom) throws SQLException {
        for (Object[] r : baca(conn, "PRAGMA table_info(" + tabel + ")")) {
            if (kolom.equalsIgnoreCase((String) r[1])) return true;
        }
        return false;
    }
}
