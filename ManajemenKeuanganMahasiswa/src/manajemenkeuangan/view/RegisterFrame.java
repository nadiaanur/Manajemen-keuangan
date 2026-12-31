package manajemenkeuangan.view;


import javax.swing.*;
import java.awt.*;

public class RegisterFrame extends JFrame {

    private final JTextField nameField = new JTextField();
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JTextField emailField = new JTextField();
    private final JTextField phoneField = new JTextField();

    public RegisterFrame() {
        Theme.applyTheme();

        setTitle("Daftar Akun - Manajemen Keuangan Mahasiswa");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        Rectangle layar = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(960, Math.min(760, layar.height));
        setMinimumSize(new Dimension(820, 540));
        setLocationRelativeTo(null);

        Ui.style(nameField);
        Ui.style(usernameField);
        Ui.style(passwordField);
        Ui.style(emailField);
        Ui.style(phoneField);
        JButton createButton = Ui.button("Buat akun", Ui.Kind.PRIMARY);
        JButton backButton = Ui.button("Masuk di sini", Ui.Kind.LINK);

        JPanel form = Ui.column();
        form.add(Ui.text("Buat akun baru", Theme.heavy(27), Theme.INK));
        form.add(Ui.gap(6));
        form.add(Ui.text("Email dan nomor HP boleh dikosongkan.", Theme.regular(13), Theme.MUTED));
        form.add(Ui.gap(24));
        form.add(Ui.labeled("Nama lengkap", nameField));
        form.add(Ui.gap(14));
        form.add(Ui.labeled("Username", usernameField));
        form.add(Ui.gap(14));
        form.add(Ui.labeled("Email (opsional)", emailField));
        form.add(Ui.gap(14));
        form.add(Ui.labeled("Nomor HP (opsional)", phoneField));
        form.add(Ui.gap(14));
        form.add(Ui.labeled("Password (minimal 4 karakter)", passwordField));
        form.add(Ui.gap(22));
        createButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        createButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        createButton.setPreferredSize(new Dimension(280, 46));
        form.add(createButton);
        form.add(Ui.gap(14));
        form.add(Ui.row(4, Ui.text("Sudah punya akun?", Theme.regular(13), Theme.MUTED), backButton));

        setContentPane(AuthLayout.create("Mulai dari sekarang",
                "Akunmu tersimpan di komputer ini.", form));

        createButton.addActionListener(e -> createAccount());
        passwordField.addActionListener(e -> createAccount());

        backButton.addActionListener(e -> {
            new FormLogin().setVisible(true);
            dispose();
        });
    }

    private void createAccount() {
        String name = nameField.getText().trim();
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (name.isEmpty() || username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Semua kolom harus diisi.",
                    "Data belum lengkap",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (password.length() < 4) {
            JOptionPane.showMessageDialog(
                    this,
                    "Password minimal 4 karakter.",
                    "Password terlalu pendek",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            new manajemenkeuangan.service.AuthService().register(name, username, password,
                    emailField.getText(), phoneField.getText());
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Registrasi gagal", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, "Akun berhasil dibuat. Silakan login.");
        new FormLogin().setVisible(true);
        dispose();
    }
}
