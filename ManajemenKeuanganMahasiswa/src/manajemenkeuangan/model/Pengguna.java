package manajemenkeuangan.model;

/** Data satu baris tabel "users". */
public class Pengguna {
    public static final String ADMIN = "admin";
    public static final String MAHASISWA = "mahasiswa";

    private final long id;
    private String name;
    private String username;
    private String passwordHash;
    private final String peran;
    private String email;
    private String noHp;
    private String googleSub;

    public Pengguna(long id, String name, String username, String passwordHash, String peran) {
        this.id = id;
        this.name = name;
        this.username = username;
        this.passwordHash = passwordHash;
        this.peran = peran;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getPeran() { return peran; }
    public boolean isAdmin() { return ADMIN.equals(peran); }

    public String getEmail() { return email; }
    public String getNoHp() { return noHp; }
    public String getGoogleSub() { return googleSub; }
    /** Akun yang dibuat lewat Google belum punya password sampai diatur di Profil. */
    public boolean punyaPassword() { return passwordHash != null && passwordHash.indexOf(':') >= 0; }
    public void setEmail(String email) { this.email = email; }
    public void setNoHp(String noHp) { this.noHp = noHp; }
    public void setGoogleSub(String googleSub) { this.googleSub = googleSub; }

    public void setName(String name) { this.name = name; }
    public void setUsername(String username) { this.username = username; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
}
