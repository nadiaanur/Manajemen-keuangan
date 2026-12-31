package manajemenkeuangan.view;

import java.awt.*;
import java.time.*;
import java.time.format.TextStyle;
import java.util.Locale;
import javax.swing.*;

/** Dialog kalender untuk memilih tanggal transaksi dan filter laporan. */
public final class DatePickerDialog {
    private DatePickerDialog() { }

    public static LocalDate pilih(Component parent, LocalDate awal) {
        final Locale id = new Locale("id", "ID");
        final LocalDate[] pilihan = {awal == null ? LocalDate.now() : awal};
        final YearMonth[] bulan = {YearMonth.from(pilihan[0])};
        final boolean[] ok = {false};
        Window owner = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        Window active = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        JDialog dialog = new JDialog(active != null ? active : owner, "Pilih tanggal",
                Dialog.ModalityType.APPLICATION_MODAL);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(Theme.SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JButton prev = Ui.button("", Ui.Kind.OUTLINE, new Ui.LineIcon("left", 14, Theme.INK));
        JButton next = Ui.button("", Ui.Kind.OUTLINE, new Ui.LineIcon("right", 14, Theme.INK));
        JLabel judul = Ui.text("", Theme.bold(14), Theme.INK);
        judul.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel header = Ui.clear(new BorderLayout());
        header.add(prev, BorderLayout.WEST); header.add(judul, BorderLayout.CENTER); header.add(next, BorderLayout.EAST);

        JPanel grid = Ui.clear(new GridLayout(7, 7, 4, 4));
        Runnable[] render = new Runnable[1];
        render[0] = () -> {
            judul.setText(bulan[0].getMonth().getDisplayName(TextStyle.FULL, id) + " " + bulan[0].getYear());
            grid.removeAll();
            for (DayOfWeek d : DayOfWeek.values()) {
                JLabel l = Ui.text(d.getDisplayName(TextStyle.SHORT, id), Theme.semi(11), Theme.MUTED);
                l.setHorizontalAlignment(SwingConstants.CENTER);
                grid.add(l);
            }
            int offset = bulan[0].atDay(1).getDayOfWeek().getValue() - 1;
            for (int i = 0; i < 42; i++) {
                int day = i - offset + 1;
                if (day < 1 || day > bulan[0].lengthOfMonth()) { grid.add(new JLabel("")); continue; }
                final LocalDate d = bulan[0].atDay(day);
                JButton b = Ui.button(String.valueOf(day), d.equals(pilihan[0]) ? Ui.Kind.PRIMARY : Ui.Kind.LINK);
                b.setForeground(d.equals(pilihan[0]) ? Color.WHITE : d.equals(LocalDate.now()) ? Theme.PRIMARY : Theme.INK);
                b.setBorder(BorderFactory.createEmptyBorder(7, 2, 7, 2));
                b.addActionListener(e -> { pilihan[0] = d; render[0].run(); });
                grid.add(b);
            }
            grid.revalidate(); grid.repaint();
        };
        prev.addActionListener(e -> { bulan[0] = bulan[0].minusMonths(1); render[0].run(); });
        next.addActionListener(e -> { bulan[0] = bulan[0].plusMonths(1); render[0].run(); });
        render[0].run();

        JButton batal = Ui.button("Batal", Ui.Kind.OUTLINE);
        JButton pakai = Ui.button("Pilih", Ui.Kind.PRIMARY);
        batal.addActionListener(e -> dialog.dispose());
        pakai.addActionListener(e -> { ok[0] = true; dialog.dispose(); });
        JPanel actions = Ui.clear(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(batal); actions.add(pakai);

        root.add(header, BorderLayout.NORTH);
        root.add(grid, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(pakai);
        dialog.setSize(360, 390);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return ok[0] ? pilihan[0] : null;
    }
}
