package manajemenkeuangan.view;

import manajemenkeuangan.dao.BudgetDAO;
import manajemenkeuangan.dao.TransactionDAO;
import manajemenkeuangan.model.Budget;
import manajemenkeuangan.model.Pengguna;
import manajemenkeuangan.model.Transaction;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.*;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.List;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import manajemenkeuangan.service.KeuanganService;
import manajemenkeuangan.service.LaporanService;
import manajemenkeuangan.service.AuthService;

public class FormKasir extends JFrame {
    private Pengguna user;
    private final KeuanganService keuanganService = new KeuanganService();
    private final AuthService authService = new AuthService();
    // Baris yang sedang tampil di tabel (hasil pencarian), urutannya sama dengan baris tabel
    private List<Transaction> incomeRows = new ArrayList<>();
    private List<Transaction> expenseRows = new ArrayList<>();
    private final JTextField incomeSearch = new JTextField(22);
    private final JTextField expenseSearch = new JTextField(22);
    private final JLabel incomeCount = new JLabel();
    private final JLabel expenseCount = new JLabel();
    private final JLabel incomeSummary = new JLabel();
    private final JLabel expenseSummary = new JLabel();
    // Tab Riwayat & Ekspor (filter periode, CSV, PDF)
    private final LaporanService laporanService = new LaporanService();
    private final JTextField txtTglMulai = new JTextField(10);
    private final JTextField txtTglAkhir = new JTextField(10);
    private final JComboBox<String> cmbJenis = new JComboBox<>(new String[]{"Semua", "Pemasukan", "Pengeluaran"});
    private final DefaultTableModel riwayatModel = model(new String[]{
            "Tanggal", "Jenis", "Kategori", "Keterangan", "Nominal"});
    private final Ui.Table riwayatTable = new Ui.Table(riwayatModel);
    private final JLabel riwayatSummary = new JLabel();
    private LocalDate filterMulai;   // null = semua periode
    private LocalDate filterAkhir;
    private final DefaultTableModel incomeModel = model(new String[]{"Tanggal", "Kategori", "Keterangan", "Nominal"});
    private final DefaultTableModel expenseModel = model(new String[]{"Tanggal", "Kategori", "Keterangan", "Nominal"});
    private final Ui.Table incomeTable = new Ui.Table(incomeModel);
    private final Ui.Table expenseTable = new Ui.Table(expenseModel);
    private final JComboBox<String> reportPeriod = new JComboBox<>(new String[]{"Harian", "Mingguan", "Bulanan", "Tahunan"});
    private final Charts.Donut pieChartPanel = new Charts.Donut();
    private final Charts.Bars barChartPanel = new Charts.Bars();
    private final JLabel reportRange = new JLabel();
    private final JLabel repIncome = new JLabel();
    private final JLabel repExpense = new JLabel();
    private final JLabel repNet = new JLabel();
    private final JLabel repBalance = new JLabel();

    // Dashboard (selalu minggu berjalan)
    private final JLabel balanceValue = new JLabel();
    private final JLabel incomeValue = new JLabel();
    private final JLabel expenseValue = new JLabel();
    private final JLabel weekInfo = new JLabel();
    private final Ui.Meter weekMeter = new Ui.Meter(0, Theme.MINT, new Color(255, 255, 255, 45));
    private final Charts.Donut weekDonut = new Charts.Donut();
    private final JLabel goalTitle = new JLabel();
    private final JLabel goalPercent = new JLabel();
    private final JLabel goalDetail = new JLabel();
    private final Ui.Meter goalMeter = new Ui.Meter(0, Theme.PRIMARY, Theme.LINE);
    private final JPanel recentList = Ui.column();
    private final JPanel budgetList = Ui.column();

    private final CardLayout pages = new CardLayout();
    private final JPanel content = new JPanel(pages);
    private final JLabel pageTitle = new JLabel();
    private final JLabel pageHint = new JLabel();
    private final List<NavButton> nav = new ArrayList<>();
    private int currentPage;

    private static final String[][] MENU = {
        {"home", "Dashboard", "Ringkasan keuanganmu minggu ini"},
        {"in", "Pemasukan", "Uang yang masuk: kiriman, beasiswa, dan lainnya"},
        {"out", "Pengeluaran", "Uang yang keluar, konsumtif dan nonkonsumtif"},
        {"budget", "Anggaran", "Atur batas belanja dan target tabungan"},
        {"report", "Laporan", "Lihat pola keuanganmu per periode"},
        {"history", "Riwayat & ekspor", "Saring transaksi lalu simpan sebagai CSV atau PDF"},
        {"user", "Profil", "Ubah data akun, kontak, dan cara masuk"},
    };

    public FormKasir(Pengguna user) {
        this(user, 0);
    }

    private FormKasir(Pengguna user, int page) {
        this.user = user;
        Theme.applyTheme();
        setTitle("Manajemen Keuangan Mahasiswa - " + user.getName());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1240, screen.width), Math.min(800, screen.height));
        setMinimumSize(new Dimension(Math.min(1040, screen.width), Math.min(660, screen.height)));
        setLocationRelativeTo(null);

        content.setBackground(Theme.PAGE);
        content.add(Ui.scroll(createDashboardTab()), "0");
        content.add(createIncomeTab(), "1");
        content.add(createExpenseTab(), "2");
        content.add(Ui.scroll(createBudgetTab()), "3");
        content.add(Ui.scroll(createReportTab()), "4");
        content.add(createRiwayatTab(), "5");
        content.add(Ui.scroll(createProfileTab()), "6");

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(Theme.PAGE);
        header.setBorder(BorderFactory.createEmptyBorder(22, 28, 14, 28));
        pageTitle.setFont(Theme.heavy(24));
        pageTitle.setForeground(Theme.INK);
        pageHint.setFont(Theme.regular(13));
        pageHint.setForeground(Theme.MUTED);
        header.add(pageTitle);
        header.add(Ui.gap(2));
        header.add(pageHint);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.PAGE);
        main.add(header, BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(createSidebar(), BorderLayout.WEST);
        add(main, BorderLayout.CENTER);
        refreshAll();
        showPage(page);
    }

    private JPanel createSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(Theme.PINE);
        side.setPreferredSize(new Dimension(224, 0));
        side.setBorder(BorderFactory.createEmptyBorder(24, 14, 18, 14));

        JPanel brand = Ui.column();
        brand.setBorder(BorderFactory.createEmptyBorder(0, 10, 22, 0));
        brand.add(Ui.text("Keuangan", Theme.heavy(20), Theme.ON_PINE));
        brand.add(Ui.text("Mahasiswa", Theme.medium(14), Theme.MINT));

        JPanel menu = Ui.column();
        for (int i = 0; i < MENU.length; i++) {
            final int index = i;
            NavButton b = new NavButton(MENU[i][1], MENU[i][0]);
            b.addActionListener(e -> showPage(index));
            nav.add(b);
            menu.add(b);
            menu.add(Ui.gap(4));
        }
        JPanel upper = Ui.column();
        upper.add(brand);
        upper.add(menu);

        JPanel lower = Ui.column();
        lower.add(Ui.text(user.getName(), Theme.bold(13.5f), Theme.ON_PINE));
        lower.add(Ui.text(user.getPeran(), Theme.regular(12), Theme.ON_PINE_MUTED));
        lower.add(Ui.gap(12));
        NavButton theme = new NavButton(Theme.dark ? "Tema terang" : "Tema gelap", "theme");
        theme.addActionListener(e -> toggleTheme());
        NavButton logout = new NavButton("Keluar", "logout");
        logout.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this, "Yakin ingin keluar?",
                    "Konfirmasi", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                new FormLogin().setVisible(true);
                dispose();
            }
        });
        lower.add(theme);
        lower.add(logout);

        side.add(upper, BorderLayout.NORTH);
        side.add(lower, BorderLayout.SOUTH);
        return side;
    }

    private void toggleTheme() {
        Theme.dark = !Theme.dark;
        Theme.applyTheme(); // sebelum komponen baru dibuat
        FormKasir next = new FormKasir(user, currentPage);
        next.setBounds(getBounds());
        next.setExtendedState(getExtendedState());
        next.setVisible(true);
        dispose();
    }

    private void showPage(int index) {
        currentPage = index;
        pages.show(content, String.valueOf(index));
        pageTitle.setText(index == 0 ? "Halo, " + user.getName() : MENU[index][1]);
        pageHint.setText(MENU[index][2]);
        for (int i = 0; i < nav.size(); i++) nav.get(i).setSelected(i == index);
    }

    /** Tombol menu pada sidebar. */
    private static final class NavButton extends JButton {
        NavButton(String text, String icon) {
            super(text, new Ui.LineIcon(icon, 18, Theme.ON_PINE_MUTED));
            setSelectedIcon(new Ui.LineIcon(icon, 18, Theme.PINE));
            setFont(Theme.semi(13));
            setForeground(Theme.ON_PINE);
            setHorizontalAlignment(LEFT);
            setIconTextGap(12);
            setBorder(BorderFactory.createEmptyBorder(11, 12, 11, 12));
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.smooth(g);
            if (isSelected()) {
                g2.setColor(Theme.MINT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            } else if (getModel().isRollover() || isFocusOwner()) {
                g2.setColor(new Color(255, 255, 255, 28));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            }
            g2.dispose();
            setForeground(isSelected() ? Theme.PINE : Theme.ON_PINE);
            super.paintComponent(g);
        }
    }

    private static DefaultTableModel model(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private JPanel createDashboardTab() {
        Ui.Page page = new Ui.Page(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;

        // kartu saldo
        Hero hero = new Hero();
        hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        balanceValue.setFont(Theme.heavy(40));
        balanceValue.setForeground(Theme.ON_PINE);
        balanceValue.setAlignmentX(Component.LEFT_ALIGNMENT);
        weekInfo.setFont(Theme.medium(12.5f));
        weekInfo.setForeground(Theme.ON_PINE_MUTED);
        weekInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton addIn = Ui.button("Catat pemasukan", Ui.Kind.ON_PINE, new Ui.LineIcon("plus", 14, Theme.PINE));
        JButton addOut = Ui.button("Catat pengeluaran", Ui.Kind.ON_PINE_OUTLINE,
                new Ui.LineIcon("plus", 14, Theme.ON_PINE));
        addIn.addActionListener(e -> formTransaksi("Pemasukan", null));
        addOut.addActionListener(e -> formTransaksi("Pengeluaran", null));
        hero.add(Ui.text("Saldo saat ini", Theme.medium(13.5f), Theme.ON_PINE_MUTED));
        hero.add(balanceValue);
        hero.add(Ui.gap(14));
        hero.add(weekMeter);
        hero.add(Ui.gap(8));
        hero.add(weekInfo);
        hero.add(Box.createVerticalGlue());
        hero.add(Ui.gap(18));
        hero.add(Ui.row(10, addIn, addOut));

        c.gridx = 0; c.gridy = 0; c.gridwidth = 2; c.gridheight = 2; c.weightx = 0.66;
        c.insets = new Insets(0, 0, 16, 16);
        page.add(hero, c);

        c.gridx = 2; c.gridwidth = 1; c.gridheight = 1; c.weightx = 0.34;
        c.insets = new Insets(0, 0, 16, 0);
        page.add(statCard("Pemasukan minggu ini", "in", incomeValue, Theme.INCOME, Theme.INCOME_SOFT), c);
        c.gridy = 1;
        page.add(statCard("Pengeluaran minggu ini", "out", expenseValue, Theme.EXPENSE, Theme.EXPENSE_SOFT), c);

        // baris kedua
        JPanel lower = Ui.clear(new GridLayout(1, 2, 16, 0));
        lower.add(chartCard("Belanja minggu ini", "Konsumtif dan nonkonsumtif", weekDonut));

        Ui.Card goal = new Ui.Card(new BorderLayout());
        JPanel g = Ui.column();
        goalTitle.setFont(Theme.bold(15));
        goalTitle.setForeground(Theme.INK);
        goalPercent.setFont(Theme.heavy(40));
        goalPercent.setForeground(Theme.PRIMARY);
        goalDetail.setFont(Theme.regular(12.5f));
        goalDetail.setForeground(Theme.MUTED);
        JButton manage = Ui.button("Atur target", Ui.Kind.OUTLINE);
        manage.addActionListener(e -> showPage(3));
        g.add(goalTitle);
        g.add(Ui.text("Target tabungan", Theme.regular(12), Theme.MUTED));
        g.add(Ui.gap(24));
        g.add(goalPercent);
        g.add(Ui.gap(8));
        g.add(goalMeter);
        g.add(Ui.gap(10));
        g.add(goalDetail);
        goal.add(g, BorderLayout.NORTH);
        goal.add(Ui.row(0, manage), BorderLayout.SOUTH);
        lower.add(goal);

        c.gridx = 0; c.gridy = 2; c.gridwidth = 3; c.weightx = 1;
        c.insets = new Insets(0, 0, 16, 0);
        page.add(lower, c);

        Ui.Card recent = new Ui.Card(new BorderLayout(0, 8));
        JPanel head = Ui.clear(new BorderLayout());
        head.add(Ui.text("Transaksi terbaru", Theme.bold(15), Theme.INK), BorderLayout.WEST);
        JButton all = Ui.button("Lihat semua", Ui.Kind.LINK);
        all.addActionListener(e -> showPage(5));
        head.add(all, BorderLayout.EAST);
        recent.add(head, BorderLayout.NORTH);
        recent.add(recentList, BorderLayout.CENTER);
        c.gridy = 3; c.weighty = 1; c.anchor = GridBagConstraints.NORTH;
        c.insets = new Insets(0, 0, 0, 0);
        page.add(recent, c);
        return page;
    }

    /** Kartu saldo berlatar gradasi dengan garis lengkung seperti motif kartu debit. */
    private static final class Hero extends JPanel {
        Hero() { setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.smooth(g);
            Shape card = new java.awt.geom.RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 24, 24);
            g2.setPaint(new GradientPaint(0, 0, Theme.PINE, getWidth(), getHeight(), Theme.PINE_LIGHT));
            g2.fill(card);
            g2.clip(card);
            g2.setColor(new Color(255, 255, 255, 18));
            g2.setStroke(new BasicStroke(1.4f));
            for (int r = 60; r <= 270; r += 30) g2.drawOval(getWidth() - r - 10, -r, r * 2, r * 2);
            g2.dispose();
        }
    }

    private JPanel statCard(String title, String icon, JLabel value, Color color, Color soft) {
        Ui.Card card = new Ui.Card(new BorderLayout(14, 0));
        JLabel badge = new JLabel(new Ui.LineIcon(icon, 22, color), SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.smooth(g);
                g2.setColor(soft);
                g2.fillOval(0, (getHeight() - 46) / 2, 46, 46);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setPreferredSize(new Dimension(46, 46));
        JPanel words = Ui.column();
        value.setFont(Theme.heavy(21));
        value.setForeground(Theme.INK);
        words.add(Box.createVerticalGlue());
        words.add(Ui.text(title, Theme.regular(12.5f), Theme.MUTED));
        words.add(Ui.gap(2));
        words.add(value);
        words.add(Box.createVerticalGlue());
        card.add(badge, BorderLayout.WEST);
        card.add(words, BorderLayout.CENTER);
        return card;
    }

    private JPanel createIncomeTab() {
        return createTransactionTab("Pemasukan", incomeTable, incomeSearch, incomeCount, incomeSummary);
    }

    private JPanel createExpenseTab() {
        return createTransactionTab("Pengeluaran", expenseTable, expenseSearch, expenseCount, expenseSummary);
    }

    private JPanel createTransactionTab(String type, Ui.Table table, JTextField search,
                                        JLabel count, JLabel summary) {
        JButton add = Ui.button("Tambah " + type.toLowerCase(), Ui.Kind.PRIMARY,
                new Ui.LineIcon("plus", 14, Color.WHITE));
        JButton edit = Ui.button("Ubah", Ui.Kind.OUTLINE, new Ui.LineIcon("edit", 14, Theme.INK));
        JButton voidBtn = Ui.button("Hapus", Ui.Kind.DANGER, new Ui.LineIcon("trash", 14, Theme.EXPENSE));
        voidBtn.setToolTipText("Batalkan transaksi terpilih dan kembalikan sisa anggaran");
        edit.setEnabled(false);
        voidBtn.setEnabled(false);
        table.getSelectionModel().addListSelectionListener(e -> {
            boolean any = table.getSelectedRow() >= 0;
            edit.setEnabled(any);
            voidBtn.setEnabled(any);
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && table.rowAtPoint(e.getPoint()) >= 0) edit.doClick(0);
            }
        });

        JPanel bar = Ui.clear(new BorderLayout(12, 0));
        bar.add(searchBar(search, type), BorderLayout.WEST);
        bar.add(Ui.row(8, edit, voidBtn, add), BorderLayout.EAST);

        add.addActionListener(e -> formTransaksi(type, null));
        edit.addActionListener(e -> {
            Transaction t = terpilih(type);
            if (t != null) formTransaksi(type, t);
        });
        voidBtn.addActionListener(e -> voidSelected(type));
        return tablePage(bar, table, summary, count);
    }

    /** Halaman berisi alat di atas, tabel di dalam kartu, dan total di bawahnya. */
    private JPanel tablePage(JComponent tools, Ui.Table table, JLabel summary, JLabel count) {
        JPanel p = Ui.clear(new BorderLayout(0, 14));
        p.setBorder(BorderFactory.createEmptyBorder(4, 28, 22, 28));
        Ui.Card card = new Ui.Card(new BorderLayout(), Theme.SURFACE, 6);
        JScrollPane scroll = Ui.scroll(table);
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(Theme.SURFACE);
        card.add(scroll);
        JPanel foot = Ui.clear(new BorderLayout());
        summary.setFont(Theme.semi(13));
        summary.setForeground(Theme.INK);
        foot.add(summary, BorderLayout.WEST);
        if (count != null) {
            count.setFont(Theme.regular(12.5f));
            count.setForeground(Theme.MUTED);
            foot.add(count, BorderLayout.EAST);
        }
        p.add(tools, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);
        p.add(foot, BorderLayout.SOUTH);
        return p;
    }

    private JPanel createBudgetTab() {
        Ui.Page page = new Ui.Page(new GridBagLayout());
        Map<String, Budget> anggaran = keuanganService.anggaran(user.getId());
        JTextField saku = Ui.field(angka(keuanganService.uangSaku(user.getId())), 18);
        Map<String, JTextField> fields = new LinkedHashMap<>();
        JPanel budgetForm = Ui.column();
        budgetForm.add(Ui.text("Uang saku dan batas belanja", Theme.bold(15), Theme.INK));
        budgetForm.add(Ui.gap(16));
        budgetForm.add(Ui.labeled("Uang saku (Rp)", saku));
        for (Budget b : anggaran.values()) {
            JTextField f = Ui.field(angka(b.getBatas()), 18);
            fields.put(b.getKategori(), f);
            budgetForm.add(Ui.gap(12));
            budgetForm.add(Ui.labeled("Batas anggaran " + b.getKategori().toLowerCase() + " (Rp)", f));
        }
        JTextField weeklyLimit = Ui.field(angka(keuanganService.batasMingguan(user.getId())), 18);
        budgetForm.add(Ui.gap(12));
        budgetForm.add(Ui.labeled("Batas pengeluaran mingguan (Rp)", weeklyLimit));
        budgetForm.add(Ui.gap(8));
        budgetForm.add(Ui.text("Menyimpan akan memulai periode anggaran baru.", Theme.regular(12), Theme.MUTED));
        budgetForm.add(Ui.gap(14));
        JButton save = Ui.button("Simpan anggaran", Ui.Kind.PRIMARY);
        budgetForm.add(Ui.row(0, save));

        double[] goal = keuanganService.targetTabungan(user.getId());
        JTextField goalName = Ui.field(keuanganService.namaTargetTabungan(user.getId()), 18);
        JTextField goalTarget = Ui.field(angka(goal[0]), 18);
        JTextField goalSaved = Ui.field(angka(goal[1]), 18);
        JPanel goalForm = Ui.column();
        goalForm.add(Ui.text("Target tabungan", Theme.bold(15), Theme.INK));
        goalForm.add(Ui.gap(16));
        goalForm.add(Ui.labeled("Nama target", goalName));
        goalForm.add(Ui.gap(12));
        goalForm.add(Ui.labeled("Nominal target (Rp)", goalTarget));
        goalForm.add(Ui.gap(12));
        goalForm.add(Ui.labeled("Sudah terkumpul (Rp)", goalSaved));
        goalForm.add(Ui.gap(14));
        JButton saveGoal = Ui.button("Simpan target", Ui.Kind.PRIMARY);
        goalForm.add(Ui.row(0, saveGoal));

        saveGoal.addActionListener(e -> {
            try {
                keuanganService.simpanTargetTabungan(user.getId(), goalName.getText(), nilai(goalTarget), nilai(goalSaved));
                refreshAll();
                JOptionPane.showMessageDialog(this, "Target tabungan berhasil disimpan.");
            } catch (RuntimeException ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Target tabungan", JOptionPane.WARNING_MESSAGE); }
        });
        save.addActionListener(e -> {
            try {
                Map<String, Double> batas = new LinkedHashMap<>();
                fields.forEach((k, f) -> batas.put(k, nilai(f)));
                keuanganService.simpanAnggaran(user.getId(), nilai(saku), batas);
                keuanganService.simpanBatasMingguan(user.getId(), nilai(weeklyLimit));
                refreshAll();
                JOptionPane.showMessageDialog(this, "Anggaran disimpan.");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Masukkan angka yang valid.");
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });

        Ui.Card left = new Ui.Card(new BorderLayout());
        left.add(budgetForm, BorderLayout.NORTH);
        Ui.Card remaining = new Ui.Card(new BorderLayout());
        remaining.add(budgetList, BorderLayout.NORTH);
        Ui.Card goalCard = new Ui.Card(new BorderLayout());
        goalCard.add(goalForm, BorderLayout.NORTH);

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.anchor = GridBagConstraints.NORTH;
        c.weightx = 1;
        c.gridx = 0; c.gridy = 0; c.gridheight = 2; c.insets = new Insets(0, 0, 0, 16);
        page.add(left, c);
        c.gridx = 1; c.gridheight = 1; c.insets = new Insets(0, 0, 16, 0);
        page.add(remaining, c);
        c.gridy = 1; c.insets = new Insets(0, 0, 0, 0);
        page.add(goalCard, c);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; c.weighty = 1;
        page.add(Ui.clear(null), c);
        return page;
    }

    private String angka(double v) {
        return v == 0 ? "" : String.format(Locale.ROOT, "%.0f", v);
    }

    private double nilai(JTextField f) {
        return f.getText().trim().isEmpty() ? 0 : parseMoney(f.getText());
    }

    private void updateBudgetLabel() {
        budgetList.removeAll();
        budgetList.add(Ui.text("Sisa anggaran", Theme.bold(15), Theme.INK));
        for (Budget b : keuanganService.anggaran(user.getId()).values()) {
            boolean set = b.getBatas() > 0;
            double ratio = set ? b.getSisa() / b.getBatas() : 0;
            budgetList.add(Ui.gap(16));
            budgetList.add(Ui.text(b.getKategori(), Theme.semi(13), Theme.INK));
            budgetList.add(Ui.gap(6));
            budgetList.add(new Ui.Meter(ratio, ratio <= 0.2 ? Theme.EXPENSE : Theme.PRIMARY, Theme.LINE));
            budgetList.add(Ui.gap(5));
            budgetList.add(Ui.text(set ? "Tersisa " + Theme.rupiah(b.getSisa()) + " dari " + Theme.rupiah(b.getBatas())
                    : "Belum diatur", Theme.regular(12), Theme.MUTED));
        }
        budgetList.revalidate();
        budgetList.repaint();
    }

    private JPanel createReportTab() {
        Ui.Page page = new Ui.Page(new BorderLayout(0, 16));
        JButton refresh = Ui.button("Perbarui", Ui.Kind.OUTLINE);
        Ui.style(reportPeriod);
        reportPeriod.setSelectedItem("Mingguan");
        reportRange.setFont(Theme.regular(13));
        reportRange.setForeground(Theme.MUTED);
        page.add(Ui.row(10, reportPeriod, refresh, reportRange), BorderLayout.NORTH);

        JPanel charts = Ui.clear(new GridLayout(1, 2, 16, 0));
        charts.add(chartCard("Komposisi pengeluaran", "Berdasarkan kategori", pieChartPanel));
        charts.add(chartCard("Pemasukan dan pengeluaran", "Periode terpilih", barChartPanel));
        page.add(charts, BorderLayout.CENTER);

        JPanel sum = Ui.clear(new GridLayout(1, 4, 16, 0));
        sum.add(figure("Pemasukan", repIncome, Theme.INCOME));
        sum.add(figure("Pengeluaran", repExpense, Theme.EXPENSE));
        sum.add(figure("Selisih periode", repNet, Theme.INK));
        sum.add(figure("Saldo saat ini", repBalance, Theme.PRIMARY));
        page.add(sum, BorderLayout.SOUTH);
        refresh.addActionListener(e -> updateReport());
        reportPeriod.addActionListener(e -> updateReport());
        return page;
    }

    private JPanel figure(String title, JLabel value, Color color) {
        Ui.Card card = new Ui.Card(new BorderLayout(0, 4), Theme.SURFACE, 14);
        card.add(Ui.text(title, Theme.regular(12.5f), Theme.MUTED), BorderLayout.NORTH);
        value.setFont(Theme.heavy(19));
        value.setForeground(color);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel createProfileTab() {
        Ui.Page page = new Ui.Page(new FlowLayout(FlowLayout.LEFT, 0, 0));
        JTextField name = Ui.field(user.getName(), 26);
        JTextField username = Ui.field(user.getUsername(), 26);
        JPasswordField oldPassword = Ui.style(new JPasswordField(26));
        JPasswordField newPassword = Ui.style(new JPasswordField(26));
        JButton save = Ui.button("Simpan profil", Ui.Kind.PRIMARY);
        JPanel form = Ui.column();
        JTextField email = Ui.field(user.getEmail() == null ? "" : user.getEmail(), 26);
        JTextField phone = Ui.field(user.getNoHp() == null ? "" : "0" + user.getNoHp().substring(2), 26);
        oldPassword.setEnabled(user.punyaPassword());
        String[] labels = {"Nama", "Username", "Email", "Nomor HP",
                user.punyaPassword() ? "Password saat ini" : "Password saat ini (belum ada, akun Google)",
                user.punyaPassword() ? "Password baru (opsional)" : "Buat password (opsional)"};
        JComponent[] fields = {name, username, email, phone, oldPassword, newPassword};
        for (int i=0; i<labels.length; i++) {
            form.add(Ui.labeled(labels[i], fields[i]));
            form.add(Ui.gap(14));
        }
        JButton google = Ui.button(user.getGoogleSub() == null ? "Hubungkan akun Google"
                : "Akun Google terhubung", Ui.Kind.OUTLINE);
        google.setEnabled(user.getGoogleSub() == null);
        google.addActionListener(e -> GoogleLogin.jalankan(this, profil -> {
            authService.hubungkanGoogle(user, profil);
            email.setText(user.getEmail() == null ? "" : user.getEmail());
            google.setText("Akun Google terhubung");
            google.setEnabled(false);
        }));
        form.add(Ui.row(8, save, google));
        Ui.Card card = new Ui.Card(new BorderLayout(), Theme.SURFACE, 24);
        card.add(form);
        card.setPreferredSize(new Dimension(440, card.getPreferredSize().height));
        page.add(card);
        save.addActionListener(e -> {
            String enteredOld = new String(oldPassword.getPassword());
            String newName = name.getText().trim();
            String newUser = username.getText().trim();
            String newPass = new String(newPassword.getPassword());
            boolean saved;
            try {
                saved = authService.updateProfile(user, enteredOld, newName, newUser, newPass,
                        email.getText(), phone.getText());
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
                return;
            }
            if (saved) {
                JOptionPane.showMessageDialog(this, "Profil berhasil diperbarui.");
                FormKasir next = new FormKasir(user, currentPage);
                next.setBounds(getBounds());
                next.setVisible(true);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Username mungkin sudah digunakan atau data gagal disimpan.");
            }
        });
        return page;
    }

    /** lama == null berarti tambah transaksi baru. */
    private void formTransaksi(String type, Transaction lama) {
        JTextField date = Ui.field(lama == null ? LocalDate.now().toString() : lama.getDate().toString(), 14);
        JComboBox<String> category = Ui.style(new JComboBox<>("Pemasukan".equals(type)
                ? BudgetDAO.KATEGORI_PEMASUKAN : BudgetDAO.KATEGORI_PENGELUARAN));
        JTextField desc = Ui.field(lama == null ? "" : lama.getDescription(), 24);
        JTextField amount = Ui.field(lama == null ? "" : angka(lama.getAmount()), 14);
        if (lama != null) category.setSelectedItem(lama.getCategory());

        String judul = (lama == null ? "Tambah " : "Ubah ") + type.toLowerCase();
        JDialog dialog = new JDialog(this, judul, true);
        JLabel error = Ui.text(" ", Theme.medium(12), Theme.EXPENSE);
        JButton cancel = Ui.button("Batal", Ui.Kind.OUTLINE);
        JButton ok = Ui.button("Simpan", Ui.Kind.PRIMARY);

        JPanel dateRow = Ui.clear(new BorderLayout(8, 0));
        dateRow.add(date, BorderLayout.CENTER);
        dateRow.add(calendarButton(date), BorderLayout.EAST);

        JPanel form = Ui.column();
        form.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));
        form.add(Ui.text(judul, Theme.heavy(19), Theme.INK));
        form.add(Ui.gap(16));
        form.add(Ui.labeled("Nominal (Rp)", amount));
        form.add(Ui.gap(12));
        form.add(Ui.labeled("Keterangan", desc));
        form.add(Ui.gap(12));
        form.add(Ui.labeled("Kategori", category));
        form.add(Ui.gap(12));
        form.add(Ui.labeled("Tanggal", dateRow));
        form.add(Ui.gap(8));
        form.add(error);
        form.add(Ui.gap(8));
        JPanel actions = Ui.clear(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(cancel);
        actions.add(ok);
        form.add(actions);

        cancel.addActionListener(e -> dialog.dispose());
        ok.addActionListener(e -> {
            try {
                LocalDate d = LocalDate.parse(date.getText().trim());
                double a = parseMoney(amount.getText());
                String kategori = (String) category.getSelectedItem();
                if (lama == null) keuanganService.catatTransaksi(user.getId(), d, type, kategori, desc.getText(), a);
                else keuanganService.ubahTransaksi(user.getId(), lama.getId(), d, kategori, desc.getText(), a);
                dialog.dispose();
                refreshAll();
                cekPeringatanPengeluaran();
            } catch (IllegalStateException ex) {
                error.setText("<html><body width=260>" + ex.getMessage() + "</body></html>");
                dialog.pack();
            } catch (RuntimeException ex) {
                error.setText("Periksa tanggal (YYYY-MM-DD), keterangan, dan nominal.");
                dialog.pack();
            }
        });
        dialog.getContentPane().setBackground(Theme.SURFACE);
        dialog.setContentPane(form);
        form.setOpaque(true);
        form.setBackground(Theme.SURFACE);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JButton calendarButton(JTextField field) {
        JButton calendar = Ui.button("", Ui.Kind.OUTLINE, new Ui.LineIcon("calendar", 16, Theme.INK));
        calendar.setToolTipText("Pilih tanggal dari kalender");
        calendar.addActionListener(e -> {
            LocalDate current;
            try { current = LocalDate.parse(field.getText().trim()); } catch (RuntimeException ex) { current = LocalDate.now(); }
            LocalDate selected = DatePickerDialog.pilih(this, current);
            if (selected != null) field.setText(selected.toString());
        });
        return calendar;
    }

    private void cekPeringatanPengeluaran() {
        LocalDate today = LocalDate.now();
        LocalDate start = today.with(DayOfWeek.MONDAY);
        double spent = keuanganService.ringkasan(user.getId(), start, today).pengeluaran;
        double limit = keuanganService.batasMingguan(user.getId());
        if (limit > 0 && spent >= limit) {
            JOptionPane.showMessageDialog(this, "Pengeluaran minggu ini sudah melewati batas anggaran: " + Theme.rupiah(spent)
                    + " dari " + Theme.rupiah(limit) + ".", "Peringatan Anggaran", JOptionPane.WARNING_MESSAGE);
        } else if (limit > 0 && spent >= limit * 0.8) {
            JOptionPane.showMessageDialog(this, "Pengeluaran minggu ini sudah mencapai "
                    + String.format(Locale.ROOT, "%.0f", spent * 100 / limit) + "% dari batas mingguan.",
                    "Pengingat Anggaran", JOptionPane.INFORMATION_MESSAGE);
        }
        double totalOut = keuanganService.ringkasan(user.getId(), start, today).pengeluaran;
        double consumptive = keuanganService.totalPengeluaran(user.getId(), "Konsumtif", start, today);
        if (totalOut > 0 && consumptive / totalOut >= 0.5) {
            JOptionPane.showMessageDialog(this, "Pengeluaran konsumtif sudah mencapai "
                    + String.format(Locale.ROOT, "%.0f", consumptive * 100 / totalOut)
                    + "% dari total pengeluaran minggu ini.", "Peringatan Konsumtif", JOptionPane.WARNING_MESSAGE);
        }
    }

    private Transaction terpilih(String type) {
        boolean income = "Pemasukan".equals(type);
        JTable table = income ? incomeTable : expenseTable;
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi " + type.toLowerCase() + " terlebih dahulu.");
            return null;
        }
        return rowAt(income ? incomeRows : expenseRows, table.convertRowIndexToModel(row));
    }

    private Transaction rowAt(List<Transaction> rows, int index) {
        return index >= 0 && index < rows.size() ? rows.get(index) : null;
    }

    /** Baris pencarian: ketikan langsung memfilter tabel (query LIKE via Service -> DAO). */
    private JPanel searchBar(JTextField field, String type) {
        Ui.style(field);
        field.setToolTipText("Cari berdasarkan keterangan, kategori, tanggal, atau nominal");
        JButton clear = Ui.button("Reset", Ui.Kind.LINK);
        clear.addActionListener(e -> field.setText(""));
        // jeda singkat agar tidak query di setiap ketikan beruntun
        javax.swing.Timer debounce = new javax.swing.Timer(200, e -> reloadTable(type));
        debounce.setRepeats(false);
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { debounce.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { debounce.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { debounce.restart(); }
        });
        return Ui.row(8, Ui.text("Cari", Theme.semi(13), Theme.MUTED), field, clear);
    }

    private JPanel createRiwayatTab() {
        Ui.style(txtTglMulai);
        Ui.style(txtTglAkhir);
        Ui.style(cmbJenis);
        JButton btnFilter = Ui.button("Terapkan", Ui.Kind.PRIMARY);
        JButton btnSemua = Ui.button("Reset", Ui.Kind.LINK);
        JButton btnCsv = Ui.button("Ekspor CSV", Ui.Kind.OUTLINE);
        JButton btnPdf = Ui.button("Ekspor PDF", Ui.Kind.OUTLINE);

        JPanel barFilter = Ui.row(8,
                Ui.text("Dari", Theme.semi(13), Theme.MUTED), txtTglMulai, calendarButton(txtTglMulai),
                Ui.text("sampai", Theme.semi(13), Theme.MUTED), txtTglAkhir, calendarButton(txtTglAkhir),
                btnFilter, btnSemua);
        JPanel barEkspor = Ui.clear(new BorderLayout());
        barEkspor.add(Ui.row(8, Ui.text("Jenis", Theme.semi(13), Theme.MUTED), cmbJenis), BorderLayout.WEST);
        barEkspor.add(Ui.row(8, btnCsv, btnPdf), BorderLayout.EAST);
        JPanel north = Ui.clear(new GridLayout(2, 1, 0, 10));
        north.add(barFilter);
        north.add(barEkspor);

        btnFilter.addActionListener(e -> terapkanFilter());
        btnSemua.addActionListener(e -> {
            txtTglMulai.setText("");
            txtTglAkhir.setText("");
            filterMulai = null;
            filterAkhir = null;
            if (cmbJenis.getSelectedIndex() != 0) {
                cmbJenis.setSelectedIndex(0);
            } else {
                reloadRiwayat();
            }
        });
        cmbJenis.addActionListener(e -> reloadRiwayat());
        btnCsv.addActionListener(e -> ekspor(true, jenisTerpilih()));
        btnPdf.addActionListener(e -> ekspor(false, jenisTerpilih()));
        return tablePage(north, riwayatTable, riwayatSummary, null);
    }

    private void terapkanFilter() {
        try {
            LocalDate[] periode = laporanService.validasiPeriode(txtTglMulai.getText(), txtTglAkhir.getText());
            filterMulai = periode[0];
            filterAkhir = periode[1];
            reloadRiwayat();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Periode tidak valid", JOptionPane.WARNING_MESSAGE);
        }
    }

    private String jenisTerpilih() {
        Object sel = cmbJenis.getSelectedItem();
        if ("Pemasukan".equals(sel) || "Pengeluaran".equals(sel)) return (String) sel;
        return null;
    }

    /** Memuat riwayat sesuai periode terapan + jenis + ringkasan COUNT/SUM dari SQL. */
    private void reloadRiwayat() {
        String jenis = jenisTerpilih();
        LaporanService.Laporan lap = laporanService.getLaporan(user.getId(), filterMulai, filterAkhir, jenis);
        riwayatModel.setRowCount(0);
        for (Transaction t : lap.baris) {
            riwayatModel.addRow(new Object[]{t.getDate(), t.getType(), t.getCategory(),
                    t.getDescription(), t.getAmount()});
        }
        if ("Pemasukan".equals(jenis)) {
            riwayatSummary.setText("Transaksi Pemasukan: " + lap.ringkasan.jumlah
                    + "   |   Total Pemasukan: " + Theme.rupiah(lap.ringkasan.pemasukan));
        } else if ("Pengeluaran".equals(jenis)) {
            riwayatSummary.setText("Transaksi Pengeluaran: " + lap.ringkasan.jumlah
                    + "   |   Total Pengeluaran: " + Theme.rupiah(lap.ringkasan.pengeluaran));
        } else {
            riwayatSummary.setText("Transaksi: " + lap.ringkasan.jumlah
                    + "   |   Pemasukan: " + Theme.rupiah(lap.ringkasan.pemasukan)
                    + "   |   Pengeluaran: " + Theme.rupiah(lap.ringkasan.pengeluaran)
                    + "   |   Selisih: " + Theme.rupiah(lap.ringkasan.getSelisih()));
        }
    }

    private void ekspor(boolean csv, String jenis) {
        String ext = csv ? "csv" : "pdf";
        String prefix = "Pemasukan".equals(jenis) ? "laporan_pemasukan_"
                : "Pengeluaran".equals(jenis) ? "laporan_pengeluaran_"
                : "laporan_keuangan_";
        String labelJenis = jenis == null ? "keuangan" : jenis.toLowerCase();
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle((csv ? "Simpan laporan CSV " : "Simpan laporan PDF ") + labelJenis);
        fc.setSelectedFile(new java.io.File(prefix + LocalDate.now() + "." + ext));
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(ext.toUpperCase() + " (*." + ext + ")", ext));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        java.io.File file = fc.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith("." + ext)) file = new java.io.File(file.getPath() + "." + ext);
        if (file.exists() && JOptionPane.showConfirmDialog(this, "File sudah ada. Timpa?", "Konfirmasi",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            int n = csv ? laporanService.eksporLaporanCsv(user.getId(), filterMulai, filterAkhir, jenis, file)
                        : laporanService.eksporLaporanPdf(user.getId(), user.getUsername(), filterMulai, filterAkhir, jenis, file);
            JOptionPane.showMessageDialog(this, n + " transaksi " + (jenis == null ? "" : jenis.toLowerCase() + " ")
                    + "diekspor ke:\n" + file.getAbsolutePath());
        } catch (LinkageError ex) {
            JOptionPane.showMessageDialog(this, "Library PDF tidak ditemukan.\nPastikan itext-2.1.7.jar tersedia di folder lib "
                    + "(Libraries), lalu Clean and Build.", "Ekspor PDF gagal", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ekspor gagal: " + ex.getMessage(), "Ekspor gagal", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Tombol Void: batalkan transaksi terpilih + kembalikan saldo (commit/rollback di Service). */
    private void voidSelected(String type) {
        Transaction t = terpilih(type);
        if (t == null) return;
        if (JOptionPane.showConfirmDialog(this, "Batalkan dan hapus transaksi \"" + t.getDescription() + "\" ("
                + Theme.rupiah(t.getAmount()) + ")?", "Konfirmasi", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        try {
            keuanganService.batalkanTransaksi(user.getId(), t.getId());
            refreshAll();
            cekPeringatanPengeluaran();
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Pembatalan gagal", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** Memuat ulang satu tabel sesuai isi kolom pencarian. */
    private void reloadTable(String type) {
        boolean income = "Pemasukan".equals(type);
        JTextField field = income ? incomeSearch : expenseSearch;
        List<Transaction> rows = keuanganService.cari(user.getId(), type, field.getText());
        DefaultTableModel m = income ? incomeModel : expenseModel;
        m.setRowCount(0);
        for (Transaction t : rows) {
            m.addRow(new Object[]{t.getDate(), t.getCategory(), t.getDescription(), t.getAmount()});
        }
        TransactionDAO.Ringkasan r = keuanganService.ringkasanCari(user.getId(), type, field.getText());
        (income ? incomeSummary : expenseSummary).setText("Total " + type.toLowerCase() + ": " + Theme.rupiah(income ? r.pemasukan : r.pengeluaran));
        if (income) incomeRows = rows; else expenseRows = rows;
        (income ? incomeCount : expenseCount).setText(rows.size() + " data"
                + (field.getText().trim().isEmpty() ? " transaksi" : " ditemukan"));
    }

    /** Mengubah nominal format Indonesia (contoh 25.000 atau 25.000,50) menjadi angka. */
    private double parseMoney(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new NumberFormatException("Nominal wajib diisi.");
        }
        String normalized = value.trim().replace("Rp", "").replace(" ", "")
                .replace(".", "").replace(",", ".");
        return Double.parseDouble(normalized);
    }

    private void refreshAll() {
        reloadTable("Pemasukan");
        reloadTable("Pengeluaran");
        updateBudgetLabel();
        updateReport();
        updateDashboard();
        reloadRiwayat();
    }

    private void updateReport() {
        long id = user.getId();
        LocalDate today = LocalDate.now();
        LocalDate awal;
        LocalDate akhir;
        String periode = (String) reportPeriod.getSelectedItem();
        if ("Harian".equals(periode)) { awal = today; akhir = today; }
        else if ("Tahunan".equals(periode)) { awal = LocalDate.of(today.getYear(), 1, 1); akhir = LocalDate.of(today.getYear(), 12, 31); }
        else if ("Bulanan".equals(periode)) { YearMonth m = YearMonth.from(today); awal = m.atDay(1); akhir = m.atEndOfMonth(); }
        else { awal = today.with(DayOfWeek.MONDAY); akhir = awal.plusDays(6); }
        TransactionDAO.Ringkasan ringkas = keuanganService.ringkasan(id, awal, akhir);
        double saldo = keuanganService.ringkasan(id, null, null).getSelisih();
        double kons = keuanganService.totalPengeluaran(id, "Konsumtif", awal, akhir);
        double non = keuanganService.totalPengeluaran(id, "Nonkonsumtif", awal, akhir);
        reportRange.setText(awal.equals(akhir) ? tanggal(awal) : tanggal(awal) + " sampai " + tanggal(akhir));
        repIncome.setText(Theme.rupiah(ringkas.pemasukan));
        repExpense.setText(Theme.rupiah(ringkas.pengeluaran));
        repNet.setText(Theme.rupiah(ringkas.getSelisih()));
        repBalance.setText(Theme.rupiah(saldo));
        pieChartPanel.setValues(kons, non);
        barChartPanel.setValues(ringkas.pemasukan, ringkas.pengeluaran);
    }

    private static String tanggal(LocalDate d) {
        return d.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", new Locale("id", "ID")));
    }

    private void updateDashboard() {
        long id = user.getId();
        LocalDate awal = LocalDate.now().with(DayOfWeek.MONDAY);
        LocalDate akhir = awal.plusDays(6);
        TransactionDAO.Ringkasan minggu = keuanganService.ringkasan(id, awal, akhir);
        balanceValue.setText(Theme.rupiah(keuanganService.ringkasan(id, null, null).getSelisih()));
        incomeValue.setText(Theme.rupiah(minggu.pemasukan));
        expenseValue.setText(Theme.rupiah(minggu.pengeluaran));
        weekDonut.setValues(keuanganService.totalPengeluaran(id, "Konsumtif", awal, akhir),
                keuanganService.totalPengeluaran(id, "Nonkonsumtif", awal, akhir));

        double limit = keuanganService.batasMingguan(id);
        double used = limit > 0 ? minggu.pengeluaran / limit : 0;
        weekMeter.set(used);
        weekMeter.color(used >= 1 ? new Color(0xFF8791) : used >= 0.8 ? new Color(0xF2B454) : Theme.MINT);
        weekInfo.setText(limit <= 0 ? "Batas mingguan belum diatur. Atur di menu Anggaran."
                : used >= 1 ? "Batas mingguan terlewati: " + Theme.rupiah(minggu.pengeluaran) + " dari " + Theme.rupiah(limit)
                : "Terpakai " + Theme.rupiah(minggu.pengeluaran) + " dari batas mingguan " + Theme.rupiah(limit));

        double[] goal = keuanganService.targetTabungan(id);
        double pct = goal[0] > 0 ? Math.min(1, goal[1] / goal[0]) : 0;
        goalTitle.setText(keuanganService.namaTargetTabungan(id));
        goalPercent.setText((int) (pct * 100) + "%");
        goalMeter.set(pct);
        goalDetail.setText(goal[0] > 0 ? Theme.rupiah(goal[1]) + " dari " + Theme.rupiah(goal[0]) : "Belum ada target.");

        recentList.removeAll();
        List<Transaction> semua = laporanService.getLaporan(id, null, null, null).baris;
        List<Transaction> urut = new ArrayList<>(semua);
        urut.sort(Comparator.comparing(Transaction::getDate).thenComparing(Transaction::getId).reversed());
        if (urut.isEmpty()) {
            recentList.add(Ui.text("Belum ada transaksi. Mulai dari tombol Catat pemasukan di atas.",
                    Theme.regular(13), Theme.MUTED));
        }
        for (Transaction t : urut.subList(0, Math.min(5, urut.size()))) {
            boolean in = "Pemasukan".equals(t.getType());
            JPanel row = Ui.clear(new BorderLayout(12, 0));
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                    BorderFactory.createEmptyBorder(9, 0, 9, 0)));
            row.add(new JLabel(new Ui.LineIcon(in ? "in" : "out", 18, in ? Theme.INCOME : Theme.EXPENSE)),
                    BorderLayout.WEST);
            JPanel words = Ui.column();
            words.add(Ui.text(t.getDescription(), Theme.semi(13), Theme.INK));
            words.add(Ui.text(t.getCategory() + ", " + tanggal(t.getDate()), Theme.regular(12), Theme.MUTED));
            row.add(words, BorderLayout.CENTER);
            row.add(Ui.text((in ? "+ " : "- ") + Theme.rupiah(t.getAmount()), Theme.bold(13.5f),
                    in ? Theme.INCOME : Theme.EXPENSE), BorderLayout.EAST);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            recentList.add(row);
        }
        recentList.revalidate();
        recentList.repaint();
    }

    private JPanel chartCard(String title, String subtitle, JComponent chart) {
        Ui.Card card = new Ui.Card(new BorderLayout(8, 12));
        JPanel heading = Ui.column();
        heading.add(Ui.text(title, Theme.bold(15), Theme.INK));
        heading.add(Ui.text(subtitle, Theme.regular(12), Theme.MUTED));
        card.add(heading, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

}
