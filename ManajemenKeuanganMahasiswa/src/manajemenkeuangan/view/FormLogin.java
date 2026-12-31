package manajemenkeuangan.view;

import manajemenkeuangan.model.Pengguna;
import manajemenkeuangan.service.AuthService;

import javax.swing.*;
import java.awt.*;

public class FormLogin extends JFrame {

    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();

    public FormLogin() {
        Theme.applyTheme();

        setTitle("Login - Manajemen Keuangan Mahasiswa");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        Rectangle layar = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(960, Math.min(660, layar.height));
        setMinimumSize(new Dimension(820, 540));
        setLocationRelativeTo(null);

        Ui.style(usernameField);
        Ui.style(passwordField);
        JButton loginButton = Ui.button("Masuk", Ui.Kind.PRIMARY);
        JButton registerButton = Ui.button("Daftar sekarang", Ui.Kind.LINK);
        JCheckBox show = new JCheckBox("Tampilkan password");
        char echo = passwordField.getEchoChar();
        show.setOpaque(false);
        show.setForeground(Theme.MUTED);
        show.setFont(Theme.regular(12));
        show.addActionListener(e -> passwordField.setEchoChar(show.isSelected() ? (char) 0 : echo));

        JPanel form = Ui.column();
        form.add(Ui.text("Selamat datang", Theme.heavy(27), Theme.INK));
        form.add(Ui.gap(6));
        form.add(Ui.text("Masuk untuk melihat saldo dan catatanmu.", Theme.regular(13), Theme.MUTED));
        form.add(Ui.gap(28));
        form.add(Ui.labeled("Username, email, atau nomor HP", usernameField));
        form.add(Ui.gap(16));
        form.add(Ui.labeled("Password", passwordField));
        form.add(Ui.gap(8));
        show.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(show);
        form.add(Ui.gap(20));
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        loginButton.setPreferredSize(new Dimension(280, 46));
        form.add(loginButton);
        form.add(Ui.gap(10));
        JButton googleButton = Ui.button("Lanjutkan dengan Google", Ui.Kind.OUTLINE);
        googleButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        googleButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        googleButton.addActionListener(e -> GoogleLogin.jalankan(this, profil -> {
            Pengguna user = new AuthService().loginGoogle(profil);
            new FormKasir(user).setVisible(true);
            dispose();
        }));
        form.add(googleButton);
        form.add(Ui.gap(14));
        form.add(Ui.row(4, Ui.text("Belum punya akun?", Theme.regular(13), Theme.MUTED), registerButton));

        setContentPane(AuthLayout.create("Atur uang sakumu",
                "Catat pemasukan, pengeluaran, dan tabunganmu.", form));

        loginButton.addActionListener(e -> doLogin());
        passwordField.addActionListener(e -> doLogin());
        registerButton.addActionListener(e -> {
            new RegisterFrame().setVisible(true);
            dispose();
        });
    }

    private void doLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Isi username, email, atau nomor HP beserta password.",
                    "Data belum lengkap",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Pengguna user = new AuthService().login(username, password);

        if (user == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Data masuk atau password salah.",
                    "Login gagal",
                    JOptionPane.WARNING_MESSAGE);
        } else {
            new FormKasir(user).setVisible(true);
            dispose();
        }
    }
}