# Class Diagram (ringkasan teks)

```mermaid
classDiagram
  class FormKasir
  class DatePickerDialog
  class KeuanganService
  class LaporanService
  class TransactionDAO
  class BudgetDAO
  class KoneksiDB
  class Transaction
  class Budget
  class Pengguna
  FormKasir --> KeuanganService
  FormKasir --> LaporanService
  FormKasir --> DatePickerDialog
  KeuanganService --> TransactionDAO
  KeuanganService --> BudgetDAO
  KeuanganService --> KoneksiDB
  LaporanService --> KeuanganService
  TransactionDAO --> Transaction
  BudgetDAO --> Budget
```

## Tabel SQLite
- `users`: akun lokal pengguna dan uang saku.
- `budgets`: batas anggaran kategori dan sisa anggaran.
- `transactions`: pemasukan/pengeluaran beserta tanggal dan nominal.
- `weekly_budgets`: batas pengeluaran mingguan per pengguna.
- `savings_goals`: nama target, nominal target, dan jumlah terkumpul per pengguna.
