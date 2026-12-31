package manajemenkeuangan.model;

import java.time.LocalDate;

/** Satu baris tabel "transactions"; kategori berasal dari INNER JOIN ke "budgets". */
public class Transaction {
    private final long idTrx;
    private final long idBudget;
    private final LocalDate date;
    private final String type;
    private final String category;
    private final String description;
    private final double amount;

    public Transaction(long idTrx, long idBudget, LocalDate date, String type, String category,
                       String description, double amount) {
        this.idTrx = idTrx;
        this.idBudget = idBudget;
        this.date = date;
        this.type = type;
        this.category = category;
        this.description = description;
        this.amount = amount;
    }

    public long getId() { return idTrx; }
    public long getIdBudget() { return idBudget; }
    public LocalDate getDate() { return date; }
    public String getType() { return type; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public double getAmount() { return amount; }
}
