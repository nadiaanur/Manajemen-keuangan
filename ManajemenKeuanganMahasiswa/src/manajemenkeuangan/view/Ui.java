package manajemenkeuangan.view;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableModel;

/** Komponen tampilan bersama: tombol, kartu, kolom isian, tabel, ikon. */
final class Ui {
    private Ui() { }

    static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    static JLabel text(String s, Font font, Color color) {
        JLabel l = new JLabel(s);
        l.setFont(font);
        l.setForeground(color);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    static JPanel clear(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    static JPanel column() {
        JPanel p = clear(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    static JPanel row(int gap, Component... items) {
        JPanel p = clear(new FlowLayout(FlowLayout.LEFT, 0, 0));
        for (int i = 0; i < items.length; i++) {
            if (i > 0) p.add(Box.createHorizontalStrut(gap));
            p.add(items[i]);
        }
        return p;
    }

    static Component gap(int h) {
        JComponent c = (JComponent) Box.createRigidArea(new Dimension(0, h));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    /** Label di atas kolom isian. */
    static JPanel labeled(String label, JComponent field) {
        JPanel p = clear(new BorderLayout(0, 6));
        p.add(text(label, Theme.semi(12.5f), Theme.INK), BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    // ---------------------------------------------------------------- kartu

    static class Card extends JPanel {
        private final Color fill;
        Card(LayoutManager layout) { this(layout, Theme.SURFACE, 20); }
        Card(LayoutManager layout, Color fill, int padding) {
            super(layout);
            this.fill = fill;
            setOpaque(false);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setBorder(BorderFactory.createEmptyBorder(padding, padding + 2, padding, padding + 2));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.setColor(Theme.LINE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.dispose();
        }
    }

    // ---------------------------------------------------------------- tombol

    enum Kind { PRIMARY, OUTLINE, DANGER, LINK, ON_PINE, ON_PINE_OUTLINE }

    static JButton button(String text, Kind kind) {
        return button(text, kind, null);
    }

    static JButton button(String text, Kind kind, Icon icon) {
        JButton b = new JButton(text, icon);
        b.setUI(new BasicButtonUI() {
            @Override protected void paintText(Graphics g, JComponent c, Rectangle r, String t) {
                if (c.isEnabled()) { super.paintText(g, c, r, t); return; }
                g.setColor(Theme.MUTED);
                g.drawString(t, r.x, r.y + g.getFontMetrics().getAscent());
            }
            @Override public void paint(Graphics g, JComponent c) {
                ButtonModel m = ((AbstractButton) c).getModel();
                Graphics2D g2 = smooth(g);
                int w = c.getWidth(), h = c.getHeight();
                boolean hover = m.isRollover() && c.isEnabled();
                Color fill = null, line = null;
                switch (kind) {
                    case PRIMARY: fill = hover ? Theme.PRIMARY.darker() : Theme.PRIMARY; break;
                    case OUTLINE: fill = hover ? Theme.PRIMARY_SOFT : Theme.SURFACE; line = Theme.LINE; break;
                    case DANGER: fill = hover ? Theme.EXPENSE_SOFT : Theme.SURFACE; line = Theme.LINE; break;
                    case ON_PINE: fill = hover ? Color.WHITE : Theme.MINT; break;
                    case ON_PINE_OUTLINE:
                        fill = new Color(255, 255, 255, hover ? 45 : 18);
                        line = new Color(255, 255, 255, 70);
                        break;
                    default: break;
                }
                if (!c.isEnabled() && kind == Kind.PRIMARY) fill = Theme.LINE;
                if (fill != null) { g2.setColor(fill); g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12); }
                if (line != null) { g2.setColor(line); g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12); }
                if (c.isFocusOwner()) {
                    g2.setColor(kind == Kind.PRIMARY ? Theme.MINT : Theme.PRIMARY);
                    g2.setStroke(new BasicStroke(1.6f));
                    g2.drawRoundRect(2, 2, w - 5, h - 5, 9, 9);
                }
                g2.dispose();
                super.paint(g, c);
            }
        });
        Color fg = kind == Kind.PRIMARY ? Color.WHITE
                : kind == Kind.DANGER ? Theme.EXPENSE
                : kind == Kind.ON_PINE ? Theme.PINE
                : kind == Kind.ON_PINE_OUTLINE ? Theme.ON_PINE
                : kind == Kind.LINK ? Theme.PRIMARY : Theme.INK;
        b.setForeground(fg);
        b.setFont(Theme.semi(13));
        b.setIconTextGap(8);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setRolloverEnabled(true);
        b.setBorder(BorderFactory.createEmptyBorder(10, kind == Kind.LINK ? 4 : 16, 10, kind == Kind.LINK ? 4 : 16));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    // ---------------------------------------------------------------- kolom isian

    private static final class FieldBorder extends AbstractBorder {
        @Override public Insets getBorderInsets(Component c) { return new Insets(10, 13, 10, 13); }
        @Override public Insets getBorderInsets(Component c, Insets i) { i.set(10, 13, 10, 13); return i; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = smooth(g);
            boolean focus = c.isFocusOwner();
            // tutup sudut kotak di luar garis lengkung dengan warna latar di belakangnya
            Color behind = SwingUtilities.getAncestorOfClass(Card.class, c) != null
                    || SwingUtilities.getWindowAncestor(c) instanceof JDialog
                    || SwingUtilities.getWindowAncestor(c) instanceof FormLogin
                    || SwingUtilities.getWindowAncestor(c) instanceof RegisterFrame ? Theme.SURFACE : Theme.PAGE;
            Area corners = new Area(new Rectangle(x, y, w, h));
            corners.subtract(new Area(new RoundRectangle2D.Float(x + 1, y + 1, w - 2, h - 2, 12, 12)));
            g2.setColor(behind);
            g2.fill(corners);
            g2.setColor(focus ? Theme.PRIMARY : Theme.LINE);
            g2.setStroke(new BasicStroke(focus ? 1.8f : 1f));
            g2.drawRoundRect(x + 1, y + 1, w - 3, h - 3, 12, 12);
            g2.dispose();
        }
    }

    static <T extends JTextField> T style(T field) {
        field.setFont(Theme.regular(13.5f));
        field.setForeground(Theme.INK);
        field.setBackground(Theme.SURFACE);
        field.setCaretColor(Theme.PRIMARY);
        field.setBorder(new FieldBorder());
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { field.repaint(); }
            @Override public void focusLost(FocusEvent e) { field.repaint(); }
        });
        return field;
    }

    static JTextField field(String value, int columns) {
        return style(new JTextField(value, columns));
    }

    static <T> JComboBox<T> style(JComboBox<T> box) {
        box.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = button("", Kind.LINK, new LineIcon("down", 14, Theme.MUTED));
                b.setBorder(BorderFactory.createEmptyBorder());
                b.setFocusable(false);
                return b;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle r, boolean focus) { }
        });
        box.setFont(Theme.regular(13.5f));
        box.setForeground(Theme.INK);
        box.setBackground(Theme.SURFACE);
        box.setOpaque(true);
        box.setBorder(BorderFactory.createCompoundBorder(new FieldBorder(),
                BorderFactory.createEmptyBorder(-4, -6, -4, -6)));
        box.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object v, int i,
                                                                    boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, v, i, sel, focus);
                setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
                setBackground(sel && i >= 0 ? Theme.PRIMARY_SOFT : Theme.SURFACE);
                setForeground(Theme.INK);
                return this;
            }
        });
        return box;
    }

    // ---------------------------------------------------------------- gulir

    static JScrollPane scroll(Component view) {
        JScrollPane s = new JScrollPane(view);
        s.setBorder(BorderFactory.createEmptyBorder());
        s.setOpaque(false);
        s.getViewport().setOpaque(false);
        s.getVerticalScrollBar().setUnitIncrement(18);
        for (JScrollBar bar : new JScrollBar[]{s.getVerticalScrollBar(), s.getHorizontalScrollBar()}) {
            bar.setUI(new BasicScrollBarUI() {
                private JButton none() {
                    JButton b = new JButton();
                    b.setPreferredSize(new Dimension(0, 0));
                    return b;
                }
                @Override protected JButton createDecreaseButton(int o) { return none(); }
                @Override protected JButton createIncreaseButton(int o) { return none(); }
                @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
                @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                    Graphics2D g2 = smooth(g);
                    g2.setColor(Theme.LINE.darker());
                    if (Theme.dark) g2.setColor(Theme.LINE.brighter());
                    g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
                    g2.dispose();
                }
            });
            bar.setOpaque(false);
            bar.setPreferredSize(new Dimension(10, 10));
        }
        return s;
    }

    /** Halaman yang melebar mengikuti jendela dan bisa digulir bila jendela terlalu pendek. */
    static class Page extends JPanel implements Scrollable {
        Page(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(4, 28, 24, 28));
        }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }

    // ---------------------------------------------------------------- tabel

    /** Tabel dengan pesan ketika belum ada data. */
    static class Table extends JTable {
        String empty = "Belum ada transaksi";
        Table(TableModel m) {
            super(m);
            setRowHeight(42);
            setShowGrid(false);
            setShowHorizontalLines(true);
            setGridColor(Theme.LINE);
            setIntercellSpacing(new Dimension(0, 1));
            setBackground(Theme.SURFACE);
            setForeground(Theme.INK);
            setFont(Theme.regular(13));
            setSelectionBackground(Theme.PRIMARY_SOFT);
            setSelectionForeground(Theme.INK);
            setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            setFillsViewportHeight(true);
            setAutoCreateRowSorter(true);
            getTableHeader().setReorderingAllowed(false);
            getTableHeader().setPreferredSize(new Dimension(10, 38));
            getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
                @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s,
                                                                         boolean f, int r, int c) {
                    super.getTableCellRendererComponent(t, v, false, false, r, c);
                    setFont(Theme.semi(12));
                    setForeground(Theme.MUTED);
                    setBackground(Theme.SOFT);
                    setHorizontalAlignment("Nominal".equals(v) ? RIGHT : LEFT);
                    setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                    return this;
                }
            });
            for (int i = 0; i < getColumnCount(); i++) {
                String name = getColumnName(i);
                getColumnModel().getColumn(i).setCellRenderer(new Cell(name));
                getColumnModel().getColumn(i).setPreferredWidth("Keterangan".equals(name) ? 320 : 150);
            }
        }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getRowCount() == 0) {
                Graphics2D g2 = smooth(g);
                g2.setFont(Theme.medium(13.5f));
                g2.setColor(Theme.MUTED);
                g2.drawString(empty, (getWidth() - g2.getFontMetrics().stringWidth(empty)) / 2, 64);
                g2.dispose();
            }
        }
    }

    private static final class Cell extends DefaultTableCellRenderer {
        private final String column;
        private Color chip, chipText;
        Cell(String column) { this.column = column; }
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                                 boolean focus, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, false, r, c);
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
            setBackground(sel ? Theme.PRIMARY_SOFT : Theme.SURFACE);
            setForeground(Theme.INK);
            setFont(Theme.regular(13));
            setHorizontalAlignment(LEFT);
            chip = null;
            if (v instanceof java.time.LocalDate) {
                setText(((java.time.LocalDate) v).format(java.time.format.DateTimeFormatter
                        .ofPattern("d MMM yyyy", new java.util.Locale("id", "ID"))));
            } else if (v instanceof Double) {
                setText(Theme.rupiah((Double) v));
                setHorizontalAlignment(RIGHT);
                setFont(Theme.semi(13));
                int type = -1;
                for (int i = 0; i < t.getModel().getColumnCount(); i++) {
                    if ("Jenis".equals(t.getModel().getColumnName(i))) type = i;
                }
                if (type >= 0) {
                    boolean in = "Pemasukan".equals(t.getModel().getValueAt(t.convertRowIndexToModel(r), type));
                    setForeground(in ? Theme.INCOME : Theme.EXPENSE);
                }
            } else if ("Kategori".equals(column) || "Jenis".equals(column)) {
                String s = String.valueOf(v);
                boolean red = "Pengeluaran".equals(s), amber = "Konsumtif".equals(s);
                chip = red ? Theme.EXPENSE_SOFT : amber ? Theme.AMBER_SOFT : Theme.INCOME_SOFT;
                chipText = red ? Theme.EXPENSE : amber ? Theme.AMBER : Theme.INCOME;
                setFont(Theme.semi(12));
                setForeground(chipText);
            }
            return this;
        }
        @Override protected void paintComponent(Graphics g) {
            if (chip == null) { super.paintComponent(g); return; }
            Graphics2D g2 = smooth(g);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(chip);
            g2.fillRoundRect(12, (getHeight() - 24) / 2, fm.stringWidth(getText()) + 20, 24, 24, 24);
            g2.setColor(chipText);
            g2.drawString(getText(), 22, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    // ---------------------------------------------------------------- batang progres

    static class Meter extends JComponent {
        private double ratio;
        private Color track, fill;
        Meter(double ratio, Color fill, Color track) {
            this.fill = fill;
            this.track = track;
            set(ratio);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(120, 10));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
            setMinimumSize(new Dimension(20, 10));
        }
        void set(double r) { ratio = Double.isNaN(r) ? 0 : Math.max(0, Math.min(1, r)); repaint(); }
        void color(Color c) { fill = c; repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(track);
            g2.fillRoundRect(0, 0, getWidth(), 10, 10, 10);
            if (ratio > 0) {
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, (int) Math.max(10, getWidth() * ratio), 10, 10, 10);
            }
            g2.dispose();
        }
    }

    // ---------------------------------------------------------------- ikon garis

    static final class LineIcon implements Icon {
        private final String name;
        private final int size;
        private final Color color;
        LineIcon(String name, int size, Color color) { this.name = name; this.size = size; this.color = color; }
        public int getIconWidth() { return size; }
        public int getIconHeight() { return size; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = smooth(g);
            g2.translate(x, y);
            g2.scale(size / 20.0, size / 20.0);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D p = new Path2D.Double();
            switch (name) {
                case "home":
                    for (int[] a : new int[][]{{3, 3}, {12, 3}, {3, 12}, {12, 12}}) g2.drawRoundRect(a[0], a[1], 5, 5, 2, 2);
                    break;
                case "in":
                    line(p, 10, 3, 10, 13); line(p, 5.5, 8.5, 10, 13); line(p, 14.5, 8.5, 10, 13); line(p, 4, 17, 16, 17);
                    break;
                case "out":
                    line(p, 10, 3, 10, 13); line(p, 5.5, 7.5, 10, 3); line(p, 14.5, 7.5, 10, 3); line(p, 4, 17, 16, 17);
                    break;
                case "budget":
                    g2.drawRoundRect(3, 5, 14, 12, 4, 4); line(p, 4, 5, 13, 3); line(p, 13, 11, 14, 11);
                    break;
                case "report":
                    line(p, 4, 17, 16, 17); line(p, 6, 14, 6, 10); line(p, 10, 14, 10, 4); line(p, 14, 14, 14, 8);
                    break;
                case "history":
                    g2.drawOval(3, 3, 14, 14); line(p, 10, 6, 10, 10); line(p, 10, 10, 13, 12);
                    break;
                case "user":
                    g2.drawOval(7, 3, 6, 6); g2.drawArc(4, 11, 12, 12, 0, 180);
                    break;
                case "theme":
                    g2.drawOval(4, 4, 12, 12); g2.fillArc(4, 4, 12, 12, 90, -180);
                    break;
                case "logout":
                    line(p, 9, 3, 4, 3); line(p, 4, 3, 4, 17); line(p, 4, 17, 9, 17);
                    line(p, 8, 10, 17, 10); line(p, 14, 7, 17, 10); line(p, 14, 13, 17, 10);
                    break;
                case "plus":
                    line(p, 10, 4, 10, 16); line(p, 4, 10, 16, 10);
                    break;
                case "edit":
                    line(p, 4, 16, 5, 12); line(p, 5, 12, 14, 3); line(p, 14, 3, 17, 6); line(p, 17, 6, 8, 15); line(p, 8, 15, 4, 16);
                    break;
                case "trash":
                    line(p, 4, 6, 16, 6); line(p, 8, 3, 12, 3); line(p, 6, 6, 7, 17); line(p, 7, 17, 13, 17); line(p, 13, 17, 14, 6);
                    break;
                case "calendar":
                    g2.drawRoundRect(3, 4, 14, 13, 3, 3); line(p, 3, 8, 17, 8); line(p, 7, 2, 7, 5); line(p, 13, 2, 13, 5);
                    break;
                case "left": line(p, 12, 5, 7, 10); line(p, 7, 10, 12, 15); break;
                case "right": line(p, 8, 5, 13, 10); line(p, 13, 10, 8, 15); break;
                case "down": line(p, 5, 8, 10, 13); line(p, 10, 13, 15, 8); break;
                default: break;
            }
            g2.draw(p);
            g2.dispose();
        }
        private static void line(Path2D p, double x1, double y1, double x2, double y2) {
            p.moveTo(x1, y1);
            p.lineTo(x2, y2);
        }
    }
}
