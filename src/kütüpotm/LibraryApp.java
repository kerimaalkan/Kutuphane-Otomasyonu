package kütüpotm;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.net.URI;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LibraryApp extends JFrame {
    // Koyu Tema Renk Paleti
    private static final Color BG_DARK = new Color(15, 13, 19);
    private static final Color PANEL_BG = new Color(22, 19, 28);
    private static final Color CARD_BG = new Color(30, 26, 38);
    private static final Color CARD_HOVER = new Color(45, 36, 56);
    private static final Color BUBBLE_BG = new Color(40, 32, 54);
    private static final Color ACCENT_PINK = new Color(244, 114, 182);
    private static final Color TEXT_WHITE = new Color(245, 245, 247);
    private static final Color TEXT_MUTED = new Color(160, 155, 175);

    private int currentUserId = -1;
    private String currentUsername = "";
    private String currentFullName = "";
    private boolean isAdmin = false;

    private int selectedBookId = -1;
    private int selectedBookStock = 0;

    // Sayfalama Değişkenleri
    private int currentPage = 1;
    private int totalPages = 1;
    private static final int PAGE_SIZE = 40;
    private JLabel pageInfoLabel;
    private JButton prevPageBtn, nextPageBtn;
    private JScrollPane catalogScrollPane;

    private JPanel cardsGridPanel;
    private JPanel loansCardsPanel, readCardsPanel;
    private JPanel commentsListPanel;
    private JComboBox<String> categoryBox, sortBox;
    private JTextField searchField, commentInput;
    private JLabel coverLabel, detailLabel, penaltyLabel;
    private JButton borrowBtn;

    private final ExecutorService imageLoader = Executors.newFixedThreadPool(8);

    public LibraryApp() {
        setupDarkThemeDefaults();
        showLoginScreen();
    }

    private void setupDarkThemeDefaults() {
        UIManager.put("TabbedPane.background", PANEL_BG);
        UIManager.put("TabbedPane.foreground", TEXT_WHITE);
        UIManager.put("TabbedPane.selected", CARD_BG);
        UIManager.put("TabbedPane.contentAreaColor", BG_DARK);
        UIManager.put("OptionPane.background", PANEL_BG);
        UIManager.put("Panel.background", BG_DARK);
        UIManager.put("OptionPane.messageForeground", TEXT_WHITE);
    }

    private JButton createStyledButton(String text, boolean isPrimary) {
        JButton btn = new JButton(text);
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        if (isPrimary) {
            btn.setBackground(ACCENT_PINK);
            btn.setForeground(BG_DARK);
            btn.setBorder(new EmptyBorder(8, 16, 8, 16));
        } else {
            btn.setBackground(CARD_BG);
            btn.setForeground(TEXT_WHITE);
            btn.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(60, 52, 75), 1),
                new EmptyBorder(7, 14, 7, 14)
            ));
        }
        return btn;
    }

    private void styleInput(JComponent comp) {
        comp.setBackground(CARD_BG);
        comp.setForeground(TEXT_WHITE);
        comp.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        if (comp instanceof JTextField) {
            ((JTextField) comp).setCaretColor(ACCENT_PINK);
            comp.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(60, 52, 75), 1),
                new EmptyBorder(5, 8, 5, 8)
            ));
        }
    }

    // 1. ARKA PLAN GÖRSELLİ GİRİŞ & ÜYE OL EKRANI (Admin: admin / 13956)
    private void showLoginScreen() {
        JFrame loginFrame = new JFrame("Kütüphane Otomasyon Sistemi - Giriş");
        loginFrame.setSize(1280, 740);
        loginFrame.setDefaultCloseOperation(EXIT_ON_CLOSE);
        loginFrame.setLocationRelativeTo(null);

        Image bgImgTemp = null;
        try {
            bgImgTemp = ImageIO.read(new File("giris_bg.jpg"));
        } catch (Exception e) {
            System.out.println("giris_bg.jpg bulunamadı, düz koyu arka plan kullanılıyor.");
        }
        final Image bgImage = bgImgTemp;

        JPanel bgPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (bgImage != null) {
                    g.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);
                } else {
                    g.setColor(BG_DARK);
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };

        // --- ÜST BAR (Sadece Başlık + Duyurular) ---
        JPanel navbar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(14, 10, 22, 215));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        navbar.setOpaque(false);
        navbar.setPreferredSize(new Dimension(0, 58));
        navbar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(120, 65, 165, 130)),
            new EmptyBorder(0, 32, 0, 32)
        ));

        JLabel brandLbl = new JLabel("Kütüphane Otomasyon Sistemi");
        brandLbl.setFont(new Font("Segoe UI", Font.BOLD, 20));
        brandLbl.setForeground(TEXT_WHITE);
        navbar.add(brandLbl, BorderLayout.WEST);

        JButton duyuruBtn = new JButton("Duyurular");
        duyuruBtn.setFocusPainted(false);
        duyuruBtn.setContentAreaFilled(false);
        duyuruBtn.setBorder(new EmptyBorder(8, 16, 8, 16));
        duyuruBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        duyuruBtn.setForeground(new Color(216, 180, 254));
        duyuruBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        duyuruBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { duyuruBtn.setForeground(ACCENT_PINK); }
            public void mouseExited(MouseEvent e) { duyuruBtn.setForeground(new Color(216, 180, 254)); }
        });
        duyuruBtn.addActionListener(e -> new AnnouncementsDialog(loginFrame));
        navbar.add(duyuruBtn, BorderLayout.EAST);
        navbar.add(duyuruBtn, BorderLayout.EAST);
        bgPanel.add(navbar, BorderLayout.NORTH);

        // --- SAĞ TARAFA HİZALI CAM EFEKTLİ GİRİŞ / ÜYE OL KARTI ---
        JPanel rightWrapper = new JPanel(new GridBagLayout());
        rightWrapper.setOpaque(false);
        rightWrapper.setBorder(new EmptyBorder(0, 0, 0, 75));

        JPanel authCard = new JPanel(new BorderLayout(0, 16)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(22, 16, 34, 232));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 26, 26);
                g2.setColor(new Color(147, 51, 234, 160));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 26, 26);
                g2.dispose();
            }
        };
        authCard.setOpaque(false);
        authCard.setPreferredSize(new Dimension(410, 480));
        authCard.setBorder(new EmptyBorder(26, 30, 26, 30));

        // 2'li Sekme Anahtarı (GİRİŞ YAP | ÜYE OL)
        JPanel toggleBar = new JPanel(new GridLayout(1, 2, 6, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(16, 12, 24));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.setColor(new Color(65, 50, 90));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
            }
        };
        toggleBar.setOpaque(false);
        toggleBar.setPreferredSize(new Dimension(0, 44));
        toggleBar.setBorder(new EmptyBorder(4, 4, 4, 4));

        JButton tabLoginBtn = createAuthToggleBtn("GİRİŞ YAP", true);
        JButton tabRegBtn = createAuthToggleBtn("ÜYE OL", false);
        toggleBar.add(tabLoginBtn);
        toggleBar.add(tabRegBtn);

        JPanel cardHeader = new JPanel();
        cardHeader.setLayout(new BoxLayout(cardHeader, BoxLayout.Y_AXIS));
        cardHeader.setOpaque(false);
        cardHeader.add(toggleBar);
        cardHeader.add(Box.createVerticalStrut(20));

        JLabel welcomeLbl = new JLabel("Kütüphaneye Hoş Geldiniz", SwingConstants.CENTER);
        welcomeLbl.setFont(new Font("Segoe UI", Font.BOLD, 21));
        welcomeLbl.setForeground(TEXT_WHITE);
        welcomeLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel welcomeSub = new JLabel("Sisteme erişmek için bilgilerinizi girin", SwingConstants.CENTER);
        welcomeSub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        welcomeSub.setForeground(TEXT_MUTED);
        welcomeSub.setAlignmentX(Component.CENTER_ALIGNMENT);

        cardHeader.add(welcomeLbl);
        cardHeader.add(Box.createVerticalStrut(4));
        cardHeader.add(welcomeSub);
        authCard.add(cardHeader, BorderLayout.NORTH);

        CardLayout formCards = new CardLayout();
        JPanel formContainer = new JPanel(formCards);
        formContainer.setOpaque(false);

        // FORM 1: GİRİŞ YAP
        JPanel loginForm = new JPanel();
        loginForm.setLayout(new BoxLayout(loginForm, BoxLayout.Y_AXIS));
        loginForm.setOpaque(false);

        JLabel lUser = createAuthFieldLabel("Kullanıcı Adı");
        JTextField loginUserField = createAuthTextField();

        JLabel lPass = createAuthFieldLabel("Şifre");
        JPasswordField loginPassField = createAuthPasswordField();
        JPanel loginPassWrap = wrapPasswordWithEye(loginPassField);

        JButton doLoginBtn = createRoundedPrimaryBtn("Giriş Yap");

        JLabel goRegLink = new JLabel("<html><font color='#A09BAF'>Henüz bir hesabınız yok mu? </font><font color='#F472B6'><u><b>Üye Ol</b></u></font></html>", SwingConstants.CENTER);
        goRegLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        goRegLink.setAlignmentX(Component.CENTER_ALIGNMENT);

        loginForm.add(Box.createVerticalStrut(10));
        loginForm.add(lUser);
        loginForm.add(Box.createVerticalStrut(6));
        loginForm.add(loginUserField);
        loginForm.add(Box.createVerticalStrut(16));
        loginForm.add(lPass);
        loginForm.add(Box.createVerticalStrut(6));
        loginForm.add(loginPassWrap);
        loginForm.add(Box.createVerticalStrut(28));
        loginForm.add(doLoginBtn);
        loginForm.add(Box.createVerticalStrut(20));
        loginForm.add(goRegLink);

        // FORM 2: ÜYE OL
        JPanel regForm = new JPanel();
        regForm.setLayout(new BoxLayout(regForm, BoxLayout.Y_AXIS));
        regForm.setOpaque(false);

        JLabel rName = createAuthFieldLabel("Ad Soyad");
        JTextField regNameField = createAuthTextField();

        JLabel rUser = createAuthFieldLabel("Kullanıcı Adı");
        JTextField regUserField = createAuthTextField();

        JLabel rPass = createAuthFieldLabel("Şifre");
        JPasswordField regPassField = createAuthPasswordField();
        JPanel regPassWrap = wrapPasswordWithEye(regPassField);

        JButton doRegBtn = createRoundedPrimaryBtn("Kayıt Ol");

        JLabel goLoginLink = new JLabel("<html><font color='#A09BAF'>Zaten bir hesabınız var mı? </font><font color='#F472B6'><u><b>Giriş Yap</b></u></font></html>", SwingConstants.CENTER);
        goLoginLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        goLoginLink.setAlignmentX(Component.CENTER_ALIGNMENT);

        regForm.add(rName);
        regForm.add(Box.createVerticalStrut(5));
        regForm.add(regNameField);
        regForm.add(Box.createVerticalStrut(11));
        regForm.add(rUser);
        regForm.add(Box.createVerticalStrut(5));
        regForm.add(regUserField);
        regForm.add(Box.createVerticalStrut(11));
        regForm.add(rPass);
        regForm.add(Box.createVerticalStrut(5));
        regForm.add(regPassWrap);
        regForm.add(Box.createVerticalStrut(18));
        regForm.add(doRegBtn);
        regForm.add(Box.createVerticalStrut(14));
        regForm.add(goLoginLink);

        formContainer.add(loginForm, "LOGIN");
        formContainer.add(regForm, "REGISTER");
        authCard.add(formContainer, BorderLayout.CENTER);

        rightWrapper.add(authCard);
        bgPanel.add(rightWrapper, BorderLayout.EAST);

        // Sekme Geçişleri
        Runnable switchToLogin = () -> {
            formCards.show(formContainer, "LOGIN");
            styleAuthToggleBtn(tabLoginBtn, true);
            styleAuthToggleBtn(tabRegBtn, false);
            welcomeLbl.setText("Kütüphaneye Hoş Geldiniz");
            welcomeSub.setText("Sisteme erişmek için bilgilerinizi girin");
        };
        Runnable switchToReg = () -> {
            formCards.show(formContainer, "REGISTER");
            styleAuthToggleBtn(tabLoginBtn, false);
            styleAuthToggleBtn(tabRegBtn, true);
            welcomeLbl.setText("Yeni Hesap Oluştur");
            welcomeSub.setText("Üye olmak için bilgilerinizi doldurun");
        };

        tabLoginBtn.addActionListener(e -> switchToLogin.run());
        tabRegBtn.addActionListener(e -> switchToReg.run());
        goRegLink.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { switchToReg.run(); } });
        goLoginLink.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { switchToLogin.run(); } });

        // Giriş İşlemi
        Runnable performLogin = () -> {
            String u = loginUserField.getText().trim();
            String p = new String(loginPassField.getPassword()).trim();

            if (u.equals("admin") && p.equals("13956")) {
                loginFrame.dispose();
                new AdminPanel("admin", "Yönetici (Admin)");
                return;
            }

            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT * FROM users WHERE username=? AND password=?")) {
                ps.setString(1, u); ps.setString(2, p);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    if ("SUSPENDED".equals(rs.getString("status"))) {
                        JOptionPane.showMessageDialog(loginFrame, "Hesabınız yönetici tarafından askıya alınmıştır.");
                        return;
                    }
                    String role = rs.getString("role");
                    loginFrame.dispose();
                    if ("ADMIN".equalsIgnoreCase(role)) {
                        new AdminPanel(rs.getString("username"), rs.getString("full_name"));
                    } else {
                    	if ("ADMIN".equalsIgnoreCase(role)) {
                            new AdminPanel(rs.getString("username"), rs.getString("full_name"));
                        } else {
                            new UserPanel(rs.getInt("user_id"), rs.getString("username"), rs.getString("full_name"));
                        }
                    }
                } else {
                    JOptionPane.showMessageDialog(loginFrame, "Hatalı kullanıcı adı veya şifre!");
                }
            } catch (Exception ex) { ex.printStackTrace(); }
            };

        doLoginBtn.addActionListener(e -> performLogin.run());
        loginPassField.addActionListener(e -> performLogin.run());

        // Kayıt İşlemi
        doRegBtn.addActionListener(e -> {
            String n = regNameField.getText().trim();
            String u = regUserField.getText().trim();
            String p = new String(regPassField.getPassword()).trim();

            if (n.isEmpty() || u.isEmpty() || p.isEmpty()) {
                JOptionPane.showMessageDialog(loginFrame, "Lütfen tüm alanları doldurun.");
                return;
            }
            if (u.equalsIgnoreCase("admin")) {
                JOptionPane.showMessageDialog(loginFrame, "'admin' kullanıcı adı alınamaz.");
                return;
            }
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO users (username, password, full_name) VALUES (?, ?, ?)")) {
                ps.setString(1, u); ps.setString(2, p); ps.setString(3, n);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(loginFrame, "Üyelik oluşturuldu! Şimdi giriş yapabilirsiniz.");
                switchToLogin.run();
                loginUserField.setText(u);
                loginPassField.setText("");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(loginFrame, "Bu kullanıcı adı zaten alınmış.");
            }
        });

        loginFrame.setContentPane(bgPanel);
        loginFrame.setVisible(true);
    }

    // --- GİRİŞ EKRANI YARDIMCI BİLEŞENLERİ ---
    private JButton createAuthToggleBtn(String text, boolean active) {
        JButton btn = new JButton(text);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        styleAuthToggleBtn(btn, active);
        return btn;
    }

    private void styleAuthToggleBtn(JButton btn, boolean active) {
        if (active) {
            btn.setBackground(ACCENT_PINK);
            btn.setForeground(BG_DARK);
            btn.setOpaque(true);
        } else {
            btn.setBackground(new Color(26, 20, 38));
            btn.setForeground(TEXT_MUTED);
            btn.setOpaque(true);
        }
    }

    private JLabel createAuthFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(new Color(220, 212, 235));
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        lbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        return lbl;
    }

    private JTextField createAuthTextField() {
        JTextField tf = new JTextField();
        tf.setBackground(new Color(34, 27, 48));
        tf.setForeground(TEXT_WHITE);
        tf.setCaretColor(ACCENT_PINK);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tf.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(85, 65, 118), 1),
            new EmptyBorder(8, 12, 8, 12)
        ));
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        tf.setAlignmentX(Component.CENTER_ALIGNMENT);
        return tf;
    }

    private JPasswordField createAuthPasswordField() {
        JPasswordField pf = new JPasswordField();
        pf.setBackground(new Color(34, 27, 48));
        pf.setForeground(TEXT_WHITE);
        pf.setCaretColor(ACCENT_PINK);
        pf.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        pf.setBorder(new EmptyBorder(8, 12, 8, 6));
        return pf;
    }

    private JPanel wrapPasswordWithEye(JPasswordField pf) {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(new Color(34, 27, 48));
        wrap.setBorder(new LineBorder(new Color(85, 65, 118), 1));
        wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        wrap.setAlignmentX(Component.CENTER_ALIGNMENT);

        char defaultEcho = pf.getEchoChar();
        JButton eyeBtn = new JButton("Göster");
        eyeBtn.setFocusPainted(false);
        eyeBtn.setBorderPainted(false);
        eyeBtn.setContentAreaFilled(false);
        eyeBtn.setForeground(TEXT_MUTED);
        eyeBtn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        eyeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        eyeBtn.addActionListener(e -> {
            if (pf.getEchoChar() == 0) {
                pf.setEchoChar(defaultEcho);
                eyeBtn.setText("Göster");
            } else {
                pf.setEchoChar((char) 0);
                eyeBtn.setText("Gizle");
            }
        });

        wrap.add(pf, BorderLayout.CENTER);
        wrap.add(eyeBtn, BorderLayout.EAST);
        return wrap;
    }

    private JButton createRoundedPrimaryBtn(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, ACCENT_PINK, getWidth(), 0, new Color(168, 85, 247));
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setForeground(BG_DARK);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setPreferredSize(new Dimension(350, 44));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        return btn;
    }

    // 2. ANA PENCERE (3 EŞİT PARÇALI, KALIN, MOR-SİYAH ALT BAR)
    private void initMainUI() {
        setTitle("Kütüphane Otomasyonu - " + currentFullName);
        setSize(1280, 780);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_DARK);

        CardLayout cardLayout = new CardLayout();
        JPanel contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(BG_DARK);

        contentPanel.add(createCatalogPanel(), "KESFET");
        contentPanel.add(createProfilePanel(), "PROFIL");
        contentPanel.add(createInventoryOrDonatePanel(), "UCUNCU");

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(225, 0));
        sidebar.setBackground(new Color(22, 15, 34));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(75, 45, 110)),
            new EmptyBorder(20, 12, 20, 12)
        ));

        JButton btnKesfet = createNavButton("Keşfet (Kitaplar)", true);
        JButton btnProfil = createNavButton("Profilim & Cezalar", false);
        JButton btnUcuncu = createNavButton("Kitap Ödünç Ver", false);
        JButton btnCikis = createNavButton("Çıkış Yap", false);
        btnCikis.setForeground(new Color(251, 113, 133));

        JButton[] navButtons = {btnKesfet, btnProfil, btnUcuncu};
        for (JButton b : new JButton[]{btnKesfet, btnProfil, btnUcuncu, btnCikis}) {
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        }

        btnKesfet.addActionListener(e -> { cardLayout.show(contentPanel, "KESFET"); updateNavSelection(navButtons, btnKesfet); refreshAllData(); });
        btnProfil.addActionListener(e -> { cardLayout.show(contentPanel, "PROFIL"); updateNavSelection(navButtons, btnProfil); refreshAllData(); });
        btnUcuncu.addActionListener(e -> { cardLayout.show(contentPanel, "UCUNCU"); updateNavSelection(navButtons, btnUcuncu); refreshAllData(); });
        btnCikis.addActionListener(e -> { dispose(); new LibraryApp(); });

        sidebar.add(btnKesfet); sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(btnProfil); sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(btnUcuncu); sidebar.add(Box.createVerticalGlue());
        sidebar.add(btnCikis);

        add(sidebar, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        refreshAllData();
        setVisible(true);
    }

    private JButton createNavButton(String text, boolean isActive) {
        JButton btn = new JButton(text);
        btn.setFocusPainted(false);
        btn.setBorderPainted(true);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        applyNavStyle(btn, isActive);
        return btn;
    }

    private void updateNavSelection(JButton[] all, JButton active) {
        for (JButton b : all) applyNavStyle(b, b == active);
    }

    private void applyNavStyle(JButton btn, boolean isActive) {
        if (isActive) {
            btn.setBackground(new Color(55, 30, 82));
            btn.setForeground(ACCENT_PINK);
            btn.setBorder(BorderFactory.createMatteBorder(3, 0, 0, 0, ACCENT_PINK));
        } else {
            btn.setBackground(new Color(18, 14, 24));
            btn.setForeground(TEXT_MUTED);
            btn.setBorder(BorderFactory.createEmptyBorder(3, 0, 0, 0));
        }
    }

    // KEŞFET / KİTAP KARTLARI + BALONCUKLU YORUM PANELİ
    private JPanel createCatalogPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(BG_DARK);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        top.setBackground(PANEL_BG);
        top.setBorder(new LineBorder(new Color(40, 35, 52), 1));

        searchField = new JTextField(18); styleInput(searchField);
        categoryBox = new JComboBox<>(new String[]{"Tümü", "Türk Edebiyatı", "Dünya Klasikleri", "Bilim Kurgu", "Fantastik", "Tarih", "Felsefe", "Psikoloji"});
        styleInput(categoryBox);
        sortBox = new JComboBox<>(new String[]{"Popülerliğe Göre", "A'dan Z'ye", "Z'den A'ya", "Numaraya Göre (ID)"});
        styleInput(sortBox);
        JButton filterBtn = createStyledButton("Filtrele / Ara", true);

        JLabel lblAra = new JLabel("Ara:"); lblAra.setForeground(TEXT_MUTED);
        JLabel lblKat = new JLabel("Kategori:"); lblKat.setForeground(TEXT_MUTED);
        JLabel lblSir = new JLabel("Sırala:"); lblSir.setForeground(TEXT_MUTED);

        top.add(lblAra); top.add(searchField);
        top.add(lblKat); top.add(categoryBox);
        top.add(lblSir); top.add(sortBox);
        top.add(filterBtn);
        panel.add(top, BorderLayout.NORTH);

        JPanel centerContainer = new JPanel(new BorderLayout(0, 8));
        centerContainer.setBackground(BG_DARK);

        cardsGridPanel = new JPanel(new GridLayout(0, 4, 16, 16));
        cardsGridPanel.setBackground(BG_DARK);
        cardsGridPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel gridWrapper = new JPanel(new BorderLayout());
        gridWrapper.setBackground(BG_DARK);
        gridWrapper.add(cardsGridPanel, BorderLayout.NORTH);

        catalogScrollPane = new JScrollPane(gridWrapper);
        catalogScrollPane.setBorder(null);
        catalogScrollPane.getVerticalScrollBar().setUnitIncrement(20);
        catalogScrollPane.getViewport().setBackground(BG_DARK);
        centerContainer.add(catalogScrollPane, BorderLayout.CENTER);

        JPanel paginationBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 6));
        paginationBar.setBackground(PANEL_BG);
        paginationBar.setBorder(new LineBorder(new Color(40, 35, 52), 1));

        prevPageBtn = createStyledButton("< Önceki Sayfa", false);
        pageInfoLabel = new JLabel("Sayfa 1 / 1");
        pageInfoLabel.setForeground(TEXT_WHITE);
        pageInfoLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        nextPageBtn = createStyledButton("Sonraki Sayfa >", false);

        paginationBar.add(prevPageBtn);
        paginationBar.add(pageInfoLabel);
        paginationBar.add(nextPageBtn);
        centerContainer.add(paginationBar, BorderLayout.SOUTH);

        panel.add(centerContainer, BorderLayout.CENTER);

        // Sağ Panel: Detay (Kategori + Sayfa Sayısı dahil) ve Baloncuklu Yorumlar
        JPanel right = new JPanel(new BorderLayout(10, 10));
        right.setPreferredSize(new Dimension(345, 0));
        right.setBackground(PANEL_BG);
        right.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(40, 35, 52), 1),
            new EmptyBorder(12, 12, 12, 12)
        ));

        JPanel infoBox = new JPanel(new BorderLayout(8, 8));
        infoBox.setBackground(PANEL_BG);
        coverLabel = new JLabel("Detay için bir kitaba tıklayın", SwingConstants.CENTER);
        coverLabel.setForeground(TEXT_MUTED);
        coverLabel.setPreferredSize(new Dimension(140, 195));

        detailLabel = new JLabel("<html><font color='#A09BAF'>Kategori, sayfa sayısı ve raf konumu burada görünür.</font></html>");
        detailLabel.setForeground(TEXT_WHITE);

        borrowBtn = createStyledButton("Ödünç Al (14 Gün)", true);
        borrowBtn.setEnabled(false);

        infoBox.add(coverLabel, BorderLayout.NORTH);
        infoBox.add(detailLabel, BorderLayout.CENTER);
        infoBox.add(borrowBtn, BorderLayout.SOUTH);
        right.add(infoBox, BorderLayout.NORTH);

        commentsListPanel = new JPanel();
        commentsListPanel.setLayout(new BoxLayout(commentsListPanel, BoxLayout.Y_AXIS));
        commentsListPanel.setBackground(BG_DARK);
        commentsListPanel.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel commentsWrapper = new JPanel(new BorderLayout());
        commentsWrapper.setBackground(BG_DARK);
        commentsWrapper.add(commentsListPanel, BorderLayout.NORTH);

        JScrollPane commentScroll = new JScrollPane(commentsWrapper);
        commentScroll.setBorder(new LineBorder(new Color(50, 44, 65), 1));
        commentScroll.getViewport().setBackground(BG_DARK);
        commentScroll.getVerticalScrollBar().setUnitIncrement(14);
        right.add(commentScroll, BorderLayout.CENTER);

        JPanel commentAdd = new JPanel(new BorderLayout(6, 0));
        commentAdd.setBackground(PANEL_BG);
        commentInput = new JTextField(); styleInput(commentInput);
        JButton sendCommentBtn = createStyledButton("Gönder", false);
        commentAdd.add(commentInput, BorderLayout.CENTER);
        commentAdd.add(sendCommentBtn, BorderLayout.EAST);
        right.add(commentAdd, BorderLayout.SOUTH);

        panel.add(right, BorderLayout.EAST);

        filterBtn.addActionListener(e -> { currentPage = 1; loadCatalogCards(); });
        prevPageBtn.addActionListener(e -> { if (currentPage > 1) { currentPage--; loadCatalogCards(); } });
        nextPageBtn.addActionListener(e -> { if (currentPage < totalPages) { currentPage++; loadCatalogCards(); } });
        borrowBtn.addActionListener(e -> borrowSelectedBook());
        sendCommentBtn.addActionListener(e -> addComment());

        return panel;
    }

    // PROFİLİM PANELİ: ORTADAN İKİYE AYRILI (SOL: ÖDÜNÇ ALDIKLARIM | SAĞ: OKUDUKLARIM)
    private JPanel createProfilePanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(BG_DARK);
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JPanel header = new JPanel(new GridLayout(1, 2, 15, 0));
        header.setBackground(PANEL_BG);
        header.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(45, 38, 60), 1),
            new EmptyBorder(15, 20, 15, 20)
        ));

        JLabel userInfo = new JLabel("<html><font size='5' color='#F5F5F7'><b>" + currentFullName + "</b></font><br><font color='#A09BAF'>@" + currentUsername + "</font></html>");
        penaltyLabel = new JLabel("Toplam Gecikme Cezası: 0 TL", SwingConstants.RIGHT);
        penaltyLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        penaltyLabel.setForeground(ACCENT_PINK);

        header.add(userInfo);
        header.add(penaltyLabel);
        panel.add(header, BorderLayout.NORTH);

        JPanel splitPanel = new JPanel(new GridLayout(1, 2, 16, 0));
        splitPanel.setBackground(BG_DARK);

        // SOL YARI: ÖDÜNÇ ALDIKLARIM
        JPanel leftBox = new JPanel(new BorderLayout(0, 10));
        leftBox.setBackground(PANEL_BG);
        leftBox.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(55, 42, 75), 1),
            new EmptyBorder(12, 12, 12, 12)
        ));
        JLabel leftTitle = new JLabel("Ödünç Aldıklarım (Şu An Bende Olanlar)");
        leftTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        leftTitle.setForeground(ACCENT_PINK);
        leftBox.add(leftTitle, BorderLayout.NORTH);

        loansCardsPanel = new JPanel();
        loansCardsPanel.setLayout(new BoxLayout(loansCardsPanel, BoxLayout.Y_AXIS));
        loansCardsPanel.setBackground(BG_DARK);
        loansCardsPanel.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel loansWrapper = new JPanel(new BorderLayout());
        loansWrapper.setBackground(BG_DARK);
        loansWrapper.add(loansCardsPanel, BorderLayout.NORTH);

        JScrollPane loansScroll = new JScrollPane(loansWrapper);
        loansScroll.setBorder(null);
        loansScroll.getViewport().setBackground(BG_DARK);
        loansScroll.getVerticalScrollBar().setUnitIncrement(18);
        leftBox.add(loansScroll, BorderLayout.CENTER);

        // SAĞ YARI: OKUDUKLARIM
        JPanel rightBox = new JPanel(new BorderLayout(0, 10));
        rightBox.setBackground(PANEL_BG);
        rightBox.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(55, 42, 75), 1),
            new EmptyBorder(12, 12, 12, 12)
        ));
        JLabel rightTitle = new JLabel("Okuduklarım (İade Ettiklerim)");
        rightTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        rightTitle.setForeground(TEXT_WHITE);
        rightBox.add(rightTitle, BorderLayout.NORTH);

        readCardsPanel = new JPanel();
        readCardsPanel.setLayout(new BoxLayout(readCardsPanel, BoxLayout.Y_AXIS));
        readCardsPanel.setBackground(BG_DARK);
        readCardsPanel.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel readWrapper = new JPanel(new BorderLayout());
        readWrapper.setBackground(BG_DARK);
        readWrapper.add(readCardsPanel, BorderLayout.NORTH);

        JScrollPane readScroll = new JScrollPane(readWrapper);
        readScroll.setBorder(null);
        readScroll.getViewport().setBackground(BG_DARK);
        readScroll.getVerticalScrollBar().setUnitIncrement(18);
        rightBox.add(readScroll, BorderLayout.CENTER);

        splitPanel.add(leftBox);
        splitPanel.add(rightBox);
        panel.add(splitPanel, BorderLayout.CENTER);

        return panel;
    }

    // 3. SEKME: Admin -> Envanter Yönetimi (Ekle + Stok Azalt + Komple Sil) | Kullanıcı -> Kitap Ödünç Ver
    private JPanel createInventoryOrDonatePanel() {
        int rows = isAdmin ? 10 : 8;
        JPanel panel = new JPanel(new GridLayout(rows, 2, 12, 12));
        panel.setBackground(BG_DARK);
        panel.setBorder(new EmptyBorder(25, 100, 25, 100));

        JTextField tTitle = new JTextField(), tAuthor = new JTextField(), tCat = new JTextField("Türk Edebiyatı");
        JTextField tPages = new JTextField("250"), tShelf = new JTextField("T-Blok / Raf-1"), tStock = new JTextField("1"), tCover = new JTextField();
        styleInput(tTitle); styleInput(tAuthor); styleInput(tCat); styleInput(tPages);
        styleInput(tShelf); styleInput(tStock); styleInput(tCover);

        String btnText = isAdmin ? "Kütüphaneye Fiziksel Kitap Ekle" : "Kitabı Kütüphaneye Ödünç Ver (Ekle)";
        JButton addBtn = createStyledButton(btnText, true);

        String[] labels = {"Kitap Adı:", "Yazar:", "Kategori:", "Sayfa Sayısı:", "Raf Konumu:", "Stok Adedi:", "Kapak Görseli URL:"};
        JTextField[] fields = {tTitle, tAuthor, tCat, tPages, tShelf, tStock, tCover};
        for (int i = 0; i < labels.length; i++) {
            JLabel lbl = new JLabel(labels[i]); lbl.setForeground(TEXT_WHITE);
            panel.add(lbl); panel.add(fields[i]);
        }
        panel.add(new JLabel("")); panel.add(addBtn);

        addBtn.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO books (title, author, category, page_count, shelf_code, stock, cover_url, popularity) VALUES (?,?,?,?,?,?,?,500)")) {
                ps.setString(1, tTitle.getText().trim());
                ps.setString(2, tAuthor.getText().trim());
                ps.setString(3, tCat.getText().trim());
                ps.setInt(4, Integer.parseInt(tPages.getText().trim()));
                ps.setString(5, tShelf.getText().trim());
                ps.setInt(6, Integer.parseInt(tStock.getText().trim()));
                ps.setString(7, tCover.getText().trim());
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, isAdmin ? "Kitap envantere eklendi!" : "Kitabınız kütüphaneye eklendi, teşekkürler!");
                tTitle.setText(""); tAuthor.setText(""); tCover.setText("");
                loadCatalogCards();
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage()); }
        });

        if (isAdmin) {
            JTextField tRemoveId = new JTextField();
            styleInput(tRemoveId);
            JButton removeBtn = createStyledButton("Stoğu 1 Azalt", false);
            JButton deleteBtn = createStyledButton("Kitabı Komple Sil", true);
            deleteBtn.setBackground(new Color(220, 38, 38));
            deleteBtn.setForeground(Color.WHITE);

            JLabel lblDel = new JLabel("İşlem Yapılacak Kitap No (ID):"); lblDel.setForeground(TEXT_MUTED);
            panel.add(lblDel); panel.add(tRemoveId);
            panel.add(removeBtn); panel.add(deleteBtn);

            removeBtn.addActionListener(e -> {
                try (Connection c = DBConnection.getConnection();
                     PreparedStatement ps = c.prepareStatement("UPDATE books SET stock = GREATEST(stock - 1, 0) WHERE book_id = ?")) {
                    ps.setInt(1, Integer.parseInt(tRemoveId.getText().trim()));
                    int updated = ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, updated > 0 ? "Stok 1 azaltıldı." : "Bu ID ile kitap bulunamadı.");
                    loadCatalogCards();
                } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Geçerli bir Kitap ID girin."); }
            });

            deleteBtn.addActionListener(e -> {
                try {
                    int id = Integer.parseInt(tRemoveId.getText().trim());
                    int onay = JOptionPane.showConfirmDialog(this, "#" + id + " numaralı kitabı kalıcı olarak silmek istediğine emin misin?", "Silme Onayı", JOptionPane.YES_NO_OPTION);
                    if (onay != JOptionPane.YES_OPTION) return;

                    try (Connection c = DBConnection.getConnection();
                         PreparedStatement ps = c.prepareStatement("DELETE FROM books WHERE book_id = ?")) {
                        ps.setInt(1, id);
                        int deleted = ps.executeUpdate();
                        JOptionPane.showMessageDialog(this, deleted > 0 ? "Kitap tamamen silindi!" : "Bu ID ile kitap bulunamadı.");
                        tRemoveId.setText("");
                        loadCatalogCards();
                    }
                } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Geçerli bir Kitap ID girin."); }
            });
        }

        return panel;
    }

    // VERİTABANI VE KART YÜKLEME
    private void refreshAllData() {
        loadCatalogCards();
        loadLoansAndPenalty();
        loadReadBooks();
    }

    private void loadCatalogCards() {
        cardsGridPanel.removeAll();
        String cat = (String) categoryBox.getSelectedItem();
        String sort = (String) sortBox.getSelectedItem();
        String search = searchField.getText().trim();

        String whereClause = "WHERE (title LIKE ? OR author LIKE ?) " + (cat.equals("Tümü") ? "" : "AND category = ? ");
        String orderBy;
        if (sort.equals("Popülerliğe Göre")) orderBy = "popularity DESC, book_id ASC";
        else if (sort.equals("A'dan Z'ye")) orderBy = "title ASC";
        else if (sort.equals("Z'den A'ya")) orderBy = "title DESC";
        else orderBy = "book_id ASC";

        try (Connection c = DBConnection.getConnection()) {
            String countSql = "SELECT COUNT(*) FROM books " + whereClause;
            try (PreparedStatement countPs = c.prepareStatement(countSql)) {
                countPs.setString(1, "%" + search + "%");
                countPs.setString(2, "%" + search + "%");
                if (!cat.equals("Tümü")) countPs.setString(3, cat);
                ResultSet crs = countPs.executeQuery();
                if (crs.next()) {
                    int totalBooks = crs.getInt(1);
                    totalPages = Math.max(1, (int) Math.ceil((double) totalBooks / PAGE_SIZE));
                    if (currentPage > totalPages) currentPage = totalPages;
                    pageInfoLabel.setText("Sayfa " + currentPage + " / " + totalPages + "  (Toplam " + totalBooks + " kitap)");
                }
            }

            prevPageBtn.setEnabled(currentPage > 1);
            nextPageBtn.setEnabled(currentPage < totalPages);

            int offset = (currentPage - 1) * PAGE_SIZE;
            String sql = "SELECT * FROM books " + whereClause + "ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                int idx = 1;
                ps.setString(idx++, "%" + search + "%");
                ps.setString(idx++, "%" + search + "%");
                if (!cat.equals("Tümü")) ps.setString(idx++, cat);
                ps.setInt(idx++, PAGE_SIZE);
                ps.setInt(idx, offset);

                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    cardsGridPanel.add(createBookCard(
                        rs.getInt("book_id"), rs.getString("title"), rs.getString("author"),
                        rs.getString("category"), rs.getInt("page_count"),
                        rs.getString("shelf_code"), rs.getInt("stock"), rs.getString("cover_url")
                    ));
                }
            }
        } catch (Exception e) { e.printStackTrace(); }

        cardsGridPanel.revalidate();
        cardsGridPanel.repaint();
        SwingUtilities.invokeLater(() -> catalogScrollPane.getVerticalScrollBar().setValue(0));
    }

    private JPanel createBookCard(int id, String title, String author, String category, int pageCount, String shelf, int stock, String coverUrl) {
        JPanel card = new JPanel(new BorderLayout(6, 6));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(45, 38, 60), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));
        card.setPreferredSize(new Dimension(170, 275));

        JLabel imgLbl = new JLabel("Kapak...", SwingConstants.CENTER);
        imgLbl.setForeground(TEXT_MUTED);
        imgLbl.setPreferredSize(new Dimension(140, 195));
        card.add(imgLbl, BorderLayout.CENTER);

        String shortTitle = title.length() > 22 ? title.substring(0, 20) + "..." : title;
        String shortAuthor = author.length() > 22 ? author.substring(0, 20) + "..." : author;
        JLabel textLbl = new JLabel("<html><font color='#F5F5F7'><b>" + shortTitle + "</b></font><br><font size='2' color='#A09BAF'>" + shortAuthor + " • #" + id + "</font></html>");
        card.add(textLbl, BorderLayout.SOUTH);

        loadImageAsync(coverUrl, imgLbl, 135, 190);

        card.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { card.setBackground(CARD_HOVER); }
            public void mouseExited(MouseEvent e) { card.setBackground(CARD_BG); }
            public void mouseClicked(MouseEvent e) {
                selectedBookId = id;
                selectedBookStock = stock;
                borrowBtn.setEnabled(true);
                borrowBtn.setText(stock > 0 ? "Ödünç Al (Stok: " + stock + ")" : "Stokta Yok - Rezerve Et");
                detailLabel.setText(
                    "<html>" +
                    "<font size='4' color='#F472B6'><b>" + title + "</b></font><br>" +
                    "<font color='#F5F5F7'><b>" + author + "</b></font><br>" +
                    "<font color='#D8B4FE'>Kategori: " + category + "  •  " + pageCount + " Sayfa</font><br>" +
                    "<font color='#A09BAF'>No: #" + id + " | Konum: " + shelf + "</font>" +
                    "</html>"
                );
                loadImageAsync(coverUrl, coverLabel, 135, 190);
                loadComments(id);
            }
        });

        return card;
    }

    private void loadImageAsync(String urlStr, JLabel target, int w, int h) {
        target.setIcon(null);
        target.setText("Yükleniyor...");
        if (urlStr == null || urlStr.isEmpty()) { target.setText("Görsel Yok"); return; }
        imageLoader.submit(() -> {
            try {
                Image img = ImageIO.read(URI.create(urlStr).toURL()).getScaledInstance(w, h, Image.SCALE_SMOOTH);
                SwingUtilities.invokeLater(() -> { target.setText(""); target.setIcon(new ImageIcon(img)); });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> target.setText("Görsel Yok"));
            }
        });
    }

    private void borrowSelectedBook() {
        if (selectedBookId == -1) return;
        if (isAdmin) {
            JOptionPane.showMessageDialog(this, "Admin hesabı kitap ödünç alamaz, normal üye hesabı ile giriş yapın.");
            return;
        }
        // Stokta yoksa rezervasyon kuyruğuna ekle
        if (selectedBookStock <= 0) {
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO reservations (book_id, user_id) VALUES (?, ?)")) {
                ps.setInt(1, selectedBookId);
                ps.setInt(2, currentUserId);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Kitap sizin için rezerve edildi! İade edildiğinde sıraya alındınız.");
            } catch (Exception ex) { ex.printStackTrace(); }
            return;
        }

        try (Connection c = DBConnection.getConnection()) {
            PreparedStatement ps1 = c.prepareStatement("INSERT INTO loans (user_id, book_id, borrow_date, due_date) VALUES (?, ?, ?, ?)");
            ps1.setInt(1, currentUserId); ps1.setInt(2, selectedBookId);
            ps1.setDate(3, Date.valueOf(LocalDate.now()));
            ps1.setDate(4, Date.valueOf(LocalDate.now().plusDays(14)));
            ps1.executeUpdate();

            PreparedStatement ps2 = c.prepareStatement("UPDATE books SET stock = stock - 1, popularity = popularity + 1 WHERE book_id = ?");
            ps2.setInt(1, selectedBookId); ps2.executeUpdate();

            JOptionPane.showMessageDialog(this, "Kitap 14 günlüğüne ödünç alındı!");
            refreshAllData();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadLoansAndPenalty() {
        loansCardsPanel.removeAll();
        if (isAdmin) {
            penaltyLabel.setText("Yönetici Hesabı");
            loansCardsPanel.revalidate(); loansCardsPanel.repaint();
            return;
        }
        long totalPenalty = 0;
        boolean hasAny = false;
        String sql = "SELECT l.loan_id, b.book_id, b.title, b.author, b.category, b.page_count, b.cover_url, l.borrow_date, l.due_date " +
                     "FROM loans l JOIN books b ON l.book_id = b.book_id " +
                     "WHERE l.user_id = ? AND l.return_date IS NULL ORDER BY l.due_date ASC";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, currentUserId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                hasAny = true;
                int loanId = rs.getInt("loan_id");
                int bookId = rs.getInt("book_id");
                String title = rs.getString("title");
                String author = rs.getString("author");
                String coverUrl = rs.getString("cover_url");
                LocalDate borrow = rs.getDate("borrow_date").toLocalDate();
                LocalDate due = rs.getDate("due_date").toLocalDate();

                long lateDays = ChronoUnit.DAYS.between(due, LocalDate.now());
                if (lateDays < 0) lateDays = 0;
                long penalty = lateDays * 50;
                totalPenalty += penalty;

                loansCardsPanel.add(createLoanCard(loanId, bookId, title, author, coverUrl, borrow, due, lateDays, penalty));
                loansCardsPanel.add(Box.createVerticalStrut(10));
            }
            if (!hasAny) {
                JLabel empty = new JLabel("Şu an ödünç aldığınız bir kitap yok.");
                empty.setForeground(TEXT_MUTED);
                loansCardsPanel.add(empty);
            }
            penaltyLabel.setText("Toplam Gecikme Cezası: " + totalPenalty + " TL");
        } catch (Exception e) { e.printStackTrace(); }

        loansCardsPanel.revalidate();
        loansCardsPanel.repaint();
    }

    private JPanel createLoanCard(int loanId, int bookId, String title, String author, String coverUrl, LocalDate borrow, LocalDate due, long lateDays, long penalty) {
        JPanel card = new JPanel(new BorderLayout(12, 0));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(55, 45, 75), 1),
            new EmptyBorder(10, 10, 10, 10)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));

        JLabel imgLbl = new JLabel("...", SwingConstants.CENTER);
        imgLbl.setPreferredSize(new Dimension(75, 105));
        imgLbl.setForeground(TEXT_MUTED);
        loadImageAsync(coverUrl, imgLbl, 72, 102);
        card.add(imgLbl, BorderLayout.WEST);

        String cezaText = penalty > 0
            ? "<font color='#FB7185'><b>Gecikme: " + lateDays + " gün (" + penalty + " TL Ceza)</b></font>"
            : "<font color='#4ADE80'>Zamanında (Ceza Yok)</font>";

        JLabel info = new JLabel(
            "<html>" +
            "<font size='4' color='#F5F5F7'><b>" + title + "</b></font><br>" +
            "<font color='#A09BAF'>" + author + "</font><br><br>" +
            "<font size='2' color='#D8B4FE'>Alış: " + borrow + "  |  Son Teslim: <b>" + due + "</b></font><br>" +
            "<font size='2'>" + cezaText + "</font>" +
            "</html>"
        );
        card.add(info, BorderLayout.CENTER);

        JButton returnBtn = createStyledButton("İade Et", true);
        returnBtn.addActionListener(e -> returnBook(loanId, bookId));
        JPanel btnWrap = new JPanel(new GridBagLayout());
        btnWrap.setBackground(CARD_BG);
        btnWrap.add(returnBtn);
        card.add(btnWrap, BorderLayout.EAST);

        return card;
    }

    private void returnBook(int loanId, int bookId) {
        try (Connection c = DBConnection.getConnection()) {
            PreparedStatement ps1 = c.prepareStatement("UPDATE loans SET return_date = ? WHERE loan_id = ?");
            ps1.setDate(1, Date.valueOf(LocalDate.now())); ps1.setInt(2, loanId); ps1.executeUpdate();

            PreparedStatement ps2 = c.prepareStatement("UPDATE books SET stock = stock + 1 WHERE book_id = ?");
            ps2.setInt(1, bookId); ps2.executeUpdate();

            JOptionPane.showMessageDialog(this, "Kitap iade edildi ve Okuduklarım listesine taşındı!");
            refreshAllData();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadReadBooks() {
        readCardsPanel.removeAll();
        if (isAdmin) {
            readCardsPanel.revalidate(); readCardsPanel.repaint();
            return;
        }
        boolean hasAny = false;
        String sql = "SELECT b.book_id, b.title, b.author, b.category, b.page_count, b.cover_url, l.return_date " +
                     "FROM loans l JOIN books b ON l.book_id = b.book_id " +
                     "WHERE l.user_id = ? AND l.return_date IS NOT NULL ORDER BY l.return_date DESC";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, currentUserId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                hasAny = true;
                readCardsPanel.add(createReadCard(
                    rs.getString("title"), rs.getString("author"),
                    rs.getString("category"), rs.getInt("page_count"),
                    rs.getString("cover_url"), rs.getDate("return_date").toLocalDate()
                ));
                readCardsPanel.add(Box.createVerticalStrut(10));
            }
            if (!hasAny) {
                JLabel empty = new JLabel("Henüz bitirip iade ettiğiniz bir kitap yok.");
                empty.setForeground(TEXT_MUTED);
                readCardsPanel.add(empty);
            }
        } catch (Exception e) { e.printStackTrace(); }

        readCardsPanel.revalidate();
        readCardsPanel.repaint();
    }

    private JPanel createReadCard(String title, String author, String category, int pages, String coverUrl, LocalDate returnDate) {
        JPanel card = new JPanel(new BorderLayout(12, 0));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(50, 42, 68), 1),
            new EmptyBorder(10, 10, 10, 10)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        JLabel imgLbl = new JLabel("...", SwingConstants.CENTER);
        imgLbl.setPreferredSize(new Dimension(70, 98));
        imgLbl.setForeground(TEXT_MUTED);
        loadImageAsync(coverUrl, imgLbl, 68, 95);
        card.add(imgLbl, BorderLayout.WEST);

        JLabel info = new JLabel(
            "<html>" +
            "<font size='4' color='#F5F5F7'><b>" + title + "</b></font><br>" +
            "<font color='#A09BAF'>" + author + "</font><br><br>" +
            "<font size='2' color='#D8B4FE'>" + category + " • " + pages + " Sayfa</font><br>" +
            "<font size='2' color='#4ADE80'>Bitirme / İade Tarihi: " + returnDate + "</font>" +
            "</html>"
        );
        card.add(info, BorderLayout.CENTER);
        return card;
    }

    private void loadComments(int bookId) {
        commentsListPanel.removeAll();
        boolean hasAny = false;
        String sql = "SELECT u.username, r.comment FROM reviews r JOIN users u ON r.user_id = u.user_id WHERE r.book_id = ? ORDER BY r.created_at DESC";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                hasAny = true;
                commentsListPanel.add(createCommentBubble(rs.getString("username"), rs.getString("comment")));
                commentsListPanel.add(Box.createVerticalStrut(8));
            }
            if (!hasAny) {
                JLabel empty = new JLabel("Henüz yorum yok. İlk yorumu sen yaz!");
                empty.setForeground(TEXT_MUTED);
                commentsListPanel.add(empty);
            }
        } catch (Exception e) { e.printStackTrace(); }

        commentsListPanel.revalidate();
        commentsListPanel.repaint();
    }

    private JPanel createCommentBubble(String username, String commentText) {
        JPanel bubble = new JPanel(new BorderLayout(0, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BUBBLE_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(new Color(75, 58, 105));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        bubble.setOpaque(false);
        bubble.setBorder(new EmptyBorder(8, 12, 8, 12));
        bubble.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel userLbl = new JLabel("@" + username);
        userLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        userLbl.setForeground(ACCENT_PINK);

        String safeText = commentText.replace("<", "&lt;").replace(">", "&gt;");
        JLabel msgLbl = new JLabel("<html><body style='width: 225px; color: #F5F5F7;'>" + safeText + "</body></html>");
        msgLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        bubble.add(userLbl, BorderLayout.NORTH);
        bubble.add(msgLbl, BorderLayout.CENTER);
        return bubble;
    }

    private void addComment() {
        if (selectedBookId == -1 || commentInput.getText().trim().isEmpty()) return;
        if (isAdmin) {
            JOptionPane.showMessageDialog(this, "Yorum yapmak için üye hesabı ile giriş yapın.");
            return;
        }
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO reviews (book_id, user_id, comment) VALUES (?, ?, ?)")) {
            ps.setInt(1, selectedBookId); ps.setInt(2, currentUserId); ps.setString(3, commentInput.getText().trim());
            ps.executeUpdate();
            commentInput.setText("");
            loadComments(selectedBookId);
        } catch (Exception e) { e.printStackTrace(); }
    }
}