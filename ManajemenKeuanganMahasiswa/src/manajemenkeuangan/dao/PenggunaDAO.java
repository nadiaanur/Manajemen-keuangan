package manajemenkeuangan.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import manajemenkeuangan.model.Pengguna;

/** Akses tabel master "users". Semua method memakai Connection milik pemanggil. */
public class PenggunaDAO {
    public long insert(Connection c, String name, String username,
                       String passwordHash, String peran) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO users(nama_lengkap, username, password, peran) VALUES (?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, username);
            ps.setString(3, passwordHash);
            ps.setString(4, peran);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    public Pengguna findByUsername(Connection c, String username) throws SQLException {
        return cari(c, "username", username);
    }

    public Pengguna findByEmail(Connection c, String email) throws SQLException {
        return cari(c, "email", email);
    }

    public Pengguna findByNoHp(Connection c, String noHp) throws SQLException {
        return cari(c, "no_hp", noHp);
    }

    public Pengguna findByGoogleSub(Connection c, String sub) throws SQLException {
        return cari(c, "google_sub", sub);
    }

    /** kolom hanya berasal dari konstanta di kelas ini, nilai tetap memakai parameter. */
    private Pengguna cari(Connection c, String kolom, String nilai) throws SQLException {
        if (nilai == null) return null;
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM users WHERE " + kolom + " = ?")) {
            ps.setString(1, nilai);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void simpanKontak(Connection c, long id, String email, String noHp) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET email = ?, no_hp = ? WHERE id_user = ?")) {
            ps.setString(1, email);
            ps.setString(2, noHp);
            ps.setLong(3, id);
            ps.executeUpdate();
        }
    }

    public void simpanGoogle(Connection c, long id, String sub) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET google_sub = ? WHERE id_user = ?")) {
            ps.setString(1, sub);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public boolean update(Connection c, long id, String name, String username, String passwordHash) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE users SET nama_lengkap = ?, username = ?, password = ? WHERE id_user = ?")) {
            ps.setString(1, name);
            ps.setString(2, username);
            ps.setString(3, passwordHash);
            ps.setLong(4, id);
            return ps.executeUpdate() > 0;
        }
    }

    public double uangSaku(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT uang_saku FROM users WHERE id_user = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        }
    }

    public void simpanUangSaku(Connection c, long id, double uangSaku) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET uang_saku = ? WHERE id_user = ?")) {
            ps.setDouble(1, uangSaku);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private Pengguna map(ResultSet rs) throws SQLException {
        Pengguna u = new Pengguna(rs.getLong("id_user"), rs.getString("nama_lengkap"),
                rs.getString("username"), rs.getString("password"), rs.getString("peran"));
        u.setEmail(rs.getString("email"));
        u.setNoHp(rs.getString("no_hp"));
        u.setGoogleSub(rs.getString("google_sub"));
        return u;
    }
}
