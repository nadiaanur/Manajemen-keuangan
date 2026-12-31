package manajemenkeuangan.model;

/** Satu baris tabel "budgets". batas 0 berarti anggaran belum diatur (tanpa batas). */
public class Budget {
    private final long idBudget;
    private final long idUser;
    private final String kategori;
    private final double batas;
    private final double sisa;
    private final long idTrxAwal;

    public Budget(long idBudget, long idUser, String kategori, double batas, double sisa, long idTrxAwal) {
        this.idBudget = idBudget;
        this.idUser = idUser;
        this.kategori = kategori;
        this.batas = batas;
        this.sisa = sisa;
        this.idTrxAwal = idTrxAwal;
    }

    public long getIdBudget() { return idBudget; }
    public long getIdUser() { return idUser; }
    public String getKategori() { return kategori; }
    public double getBatas() { return batas; }
    public double getSisa() { return sisa; }
    public long getIdTrxAwal() { return idTrxAwal; }
}
