package kütüpotm;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Path2D;
import java.io.File;
import java.net.URI;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.*;

public class UserPanel extends JFrame {
    private static final Color BG_DARK = new Color(19, 15, 38);        // #130F26
    private static final Color SIDEBAR_BG = new Color(24, 18, 46);
    private static final Color CARD_BG = new Color(30, 24, 56);        // #1E1838
    private static final Color CARD_BORDER = new Color(68, 52, 112);
    private static final Color ACCENT_PINK = new Color(192, 72, 168);  // #C048A8
    private static final Color ACCENT_PURPLE = new Color(157, 59, 224);// #9D3BE0
    private static final Color STAR_GOLD = new Color(251, 191, 36);
    private static final Color TEXT_WHITE = new Color(245, 245, 247);
    private static final Color TEXT_MUTED = new Color(165, 158, 190);

    private final int userId;
    private String username;
    private String fullName;
    private String avatarPath;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(cardLayout);
    private JButton[] sidebarBtns;
    private final ExecutorService imageLoader = Executors.newFixedThreadPool(12);
    private static final java.util.concurrent.ConcurrentHashMap<String, ImageIcon> memoryCache = new java.util.concurrent.ConcurrentHashMap<>();
    private static final File CACHE_DIR = new File("cover_cache");

    // Header & Dashboard Bileşenleri
    private JLabel headerAvatarLbl, headerUserLbl, bellBadgeBtn;
    private JLabel welcomeTitleLbl, welcomeSubLbl;
    private JLabel kpiLoanCount, kpiLoanSub, kpiReadCount, kpiReadSub, kpiResCount, kpiResSub, kpiRevCount, kpiRevSub;
    private JPanel activeLoansPanel, recommendationsPanel, lastReviewPanel;

    // Diğer Sekme Panelleri
    private JPanel myLoansListPanel, myResListPanel, myReviewsListPanel, myHistoryListPanel, myReadingListPanel;
    private JPanel favBooksGridPanel;
    private JPanel exploreGridPanel;
    private JComboBox<String> exploreCatBox, exploreSortBox;
    private JTextField exploreSearchField;
    private JPanel bookDetailViewPanel;
    private JPanel announcementsListPanel;
    private JPanel myDonationsListPanel;
    private String currentAnnFilter = "Tümü";
    private JButton[] annFilterBtns;
    private JLabel profileAvatarPreview;
    private JTextField headerSearchField;

    public UserPanel(int userId, String username, String fullName) {
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        loadUserAvatarPath();

        setTitle("THAT'S THE BOOK, TAKE A LOOK • Kullanıcı Paneli");
        setSize(1360, 820);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_DARK);

        add(createHeader(), BorderLayout.NORTH);
        add(createSidebar(), BorderLayout.WEST);

        contentArea.setBackground(BG_DARK);
        contentArea.add(createDashboardView(), "DASHBOARD");
        contentArea.add(createExploreView(), "EXPLORE");
        bookDetailViewPanel = new JPanel(new BorderLayout());
        bookDetailViewPanel.setBackground(BG_DARK);
        contentArea.add(bookDetailViewPanel, "BOOK_DETAIL");
        contentArea.add(createMyLoansView(), "LOANS");
        contentArea.add(createReservationsView(), "RESERVATIONS");
        contentArea.add(createMyReviewsView(), "REVIEWS");
        contentArea.add(createHistoryView(), "HISTORY");
        contentArea.add(createReadingListView(), "READING_LIST");
        contentArea.add(createDonateView(), "DONATE");
        contentArea.add(createAnnouncementsView(), "ANNOUNCEMENTS");
        contentArea.add(createProfileSettingsView(), "PROFILE");
        contentArea.add(new StudyAreaPanel(userId, false), "STUDY");

        add(contentArea, BorderLayout.CENTER);
        refreshAllData();
        setVisible(true);
    }

    private void loadUserAvatarPath() {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT avatar_path FROM users WHERE user_id=?")) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) avatarPath = rs.getString("avatar_path");
        } catch (Exception ignored) {}
    }

    // =========================================================================
    // ÜST BAR (HEADER)
    // =========================================================================
    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(new Color(22, 16, 44));
        header.setPreferredSize(new Dimension(0, 64));
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER),
            new EmptyBorder(0, 24, 0, 24)
        ));

        JLabel title = new JLabel("<html><font color='#F5F5F7' size='5'><b>Kütüphane Otomasyonu</b></font> <font color='#C048A8' size='4'>• Kullanıcı Paneli</font></html>");
        header.add(title, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 12));
        right.setOpaque(false);

        headerSearchField = new JTextField(22);
        headerSearchField.setBackground(CARD_BG);
        headerSearchField.setForeground(TEXT_WHITE);
        headerSearchField.setCaretColor(ACCENT_PINK);
        headerSearchField.setToolTipText("Kitap, yazar, kategori veya ISBN ara...");
        headerSearchField.setBorder(BorderFactory.createCompoundBorder(new LineBorder(CARD_BORDER, 1), new EmptyBorder(6, 12, 6, 12)));
        headerSearchField.addActionListener(e -> openCatalogModal(false, headerSearchField.getText().trim()));

        JButton searchBtn = createSecondaryBtn("Ara");
        searchBtn.addActionListener(e -> openCatalogModal(false, headerSearchField.getText().trim()));

        bellBadgeBtn = new JLabel("Bildirim (0)");
        bellBadgeBtn.setForeground(TEXT_WHITE);
        bellBadgeBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        bellBadgeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        bellBadgeBtn.setBorder(BorderFactory.createCompoundBorder(new LineBorder(CARD_BORDER, 1), new EmptyBorder(6, 10, 6, 10)));
        bellBadgeBtn.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { openNotificationsPopup(); } });
        updateNotifBadge();
        new javax.swing.Timer(5000, e -> updateNotifBadge()).start();

        headerAvatarLbl = new JLabel("", SwingConstants.CENTER);
        headerAvatarLbl.setOpaque(true);
        headerAvatarLbl.setBackground(ACCENT_PURPLE);
        headerAvatarLbl.setForeground(TEXT_WHITE);
        headerAvatarLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        headerAvatarLbl.setPreferredSize(new Dimension(38, 38));
        updateAvatarLabel(headerAvatarLbl, 38, 38);

        headerUserLbl = new JLabel("<html><font color='#F5F5F7'><b>" + fullName + "</b></font><br><font size='2' color='#A59EBE'>@" + username + "</font></html>");

        right.add(headerSearchField);
        right.add(searchBtn);
        right.add(bellBadgeBtn);
        right.add(headerAvatarLbl);
        right.add(headerUserLbl);

        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void updateAvatarLabel(JLabel lbl, int w, int h) {
        if (avatarPath != null && !avatarPath.isEmpty() && new File(avatarPath).exists()) {
            try {
                Image img = ImageIO.read(new File(avatarPath)).getScaledInstance(w, h, Image.SCALE_SMOOTH);
                lbl.setText("");
                lbl.setIcon(new ImageIcon(img));
                return;
            } catch (Exception ignored) {}
        }
        lbl.setIcon(null);
        String initials = fullName.length() >= 2 ? fullName.substring(0, 2).toUpperCase() : "UY";
        lbl.setText(initials);
    }
    private void saveProfilePhoto(File file) {
        String name = file.getName().toLowerCase();
        if (!name.endsWith(".jpg") && !name.endsWith(".jpeg") && !name.endsWith(".png")) {
            JOptionPane.showMessageDialog(this, "Lütfen sadece JPG veya PNG formatında bir fotoğraf bırakın.");
            return;
        }
        String path = file.getAbsolutePath();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET avatar_path=? WHERE user_id=?")) {
            ps.setString(1, path);
            ps.setInt(2, userId);
            ps.executeUpdate();
            avatarPath = path;
            updateAvatarLabel(profileAvatarPreview, 160, 160);
            updateAvatarLabel(headerAvatarLbl, 38, 38);
            JOptionPane.showMessageDialog(this, "Profil fotoğrafınız güncellendi!");
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    // =========================================================================
    // SOL KENAR ÇUBUĞU (SIDEBAR)
    // =========================================================================
    private JPanel createSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setPreferredSize(new Dimension(245, 0));
        side.setBackground(SIDEBAR_BG);
        side.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, CARD_BORDER));

        JPanel logoBox = new JPanel(new BorderLayout());
        logoBox.setBackground(new Color(32, 22, 58));
        logoBox.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER), new EmptyBorder(16, 14, 16, 14)));
        JLabel logo = new JLabel("<html><div style='text-align:center;'><font color='#C048A8' size='3'><b>THAT'S THE BOOK,</b></font><br><font color='#F5F5F7' size='3'><b>TAKE A LOOK</b></font></div></html>", SwingConstants.CENTER);
        logoBox.add(logo, BorderLayout.CENTER);
        side.add(logoBox, BorderLayout.NORTH);

        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(SIDEBAR_BG);
        menu.setBorder(new EmptyBorder(16, 12, 16, 12));

        String[] names = {
                "  Panelim (Genel Bakış)", "  Keşfet", "  Ödünç Aldıklarım", "  Kitap Rezervasyonlarım",
                "  Kitap Yorumlarım", "  Okuma Geçmişim", "  Okuma Listelerim", "  Kitap Bağışla",
                "  Çalışma Alanı", "  Duyurular", "  Profil & Ayarlar"
            };
            String[] keys = {
                "DASHBOARD", "EXPLORE", "LOANS", "RESERVATIONS",
                "REVIEWS", "HISTORY", "READING_LIST", "DONATE",
                "STUDY", "ANNOUNCEMENTS", "PROFILE"
            };
            sidebarBtns = new JButton[names.length];
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            JButton btn = createSidebarBtn(names[i], i == 0);
            btn.setIcon(createNavIcon(keys[i]));
            btn.setIconTextGap(10);
            btn.addActionListener(e -> {
                cardLayout.show(contentArea, keys[idx]);
                setSidebarActive(idx);
                refreshAllData();
            });
            sidebarBtns[i] = btn;
            menu.add(btn);
            menu.add(Box.createVerticalStrut(6));
        }

        JButton logoutBtn = createSidebarBtn("Çıkış Yap", false);
        logoutBtn.setForeground(new Color(251, 113, 133));
        logoutBtn.addActionListener(e -> { dispose(); new LibraryApp(); });

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(SIDEBAR_BG);
        bottom.setBorder(new EmptyBorder(10, 12, 18, 12));
        bottom.add(logoutBtn, BorderLayout.CENTER);

        side.add(menu, BorderLayout.CENTER);
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    // =========================================================================
    // 1. ANA PANEL (GENEL BAKIŞ)
    // =========================================================================
    private JPanel createDashboardView() {
        JPanel main = new JPanel(new BorderLayout(0, 18));
        main.setBackground(BG_DARK);
        main.setBorder(new EmptyBorder(22, 26, 22, 26));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setBackground(BG_DARK);

        JPanel greet = new JPanel();
        greet.setLayout(new BoxLayout(greet, BoxLayout.Y_AXIS));
        greet.setBackground(BG_DARK);
        String firstName = fullName.contains(" ") ? fullName.substring(0, fullName.indexOf(" ")) : fullName;
        welcomeTitleLbl = new JLabel("Hoş Geldin, " + firstName + "!");
        welcomeTitleLbl.setFont(new Font("Segoe UI", Font.BOLD, 26));
        welcomeTitleLbl.setForeground(TEXT_WHITE);
        welcomeSubLbl = new JLabel("Yükleniyor...");
        welcomeSubLbl.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        welcomeSubLbl.setForeground(TEXT_MUTED);
        greet.add(welcomeTitleLbl); greet.add(Box.createVerticalStrut(4)); greet.add(welcomeSubLbl);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        actions.setBackground(BG_DARK);
        JButton borrowModalBtn = createSecondaryBtn("Kitap Ödünç Al");
        JButton reserveModalBtn = createPrimaryBtn("+ Kitap Rezerve Et");
        borrowModalBtn.addActionListener(e -> openCatalogModal(false, ""));
        reserveModalBtn.addActionListener(e -> openCatalogModal(true, ""));
        actions.add(borrowModalBtn); actions.add(reserveModalBtn);

        topRow.add(greet, BorderLayout.WEST); topRow.add(actions, BorderLayout.EAST);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiGrid.setBackground(BG_DARK);
        kpiGrid.setPreferredSize(new Dimension(0, 118));

        kpiLoanCount = new JLabel("0 Kitap"); kpiLoanSub = new JLabel("-");
        kpiReadCount = new JLabel("0 Kitap"); kpiReadSub = new JLabel("-");
        kpiResCount = new JLabel("0 Kitap");  kpiResSub = new JLabel("-");
        kpiRevCount = new JLabel("0 Yorum");  kpiRevSub = new JLabel("-");

        kpiGrid.add(createKpiCard("Şu An Ödünçte", kpiLoanCount, kpiLoanSub, ACCENT_PINK));
        kpiGrid.add(createKpiCard("Toplam Okunan", kpiReadCount, kpiReadSub, ACCENT_PURPLE));
        kpiGrid.add(createKpiCard("Kitap Rezervasyon", kpiResCount, kpiResSub, new Color(236, 72, 153)));
        kpiGrid.add(createKpiCard("Kitap Yorumlarım", kpiRevCount, kpiRevSub, new Color(168, 85, 247)));

        JPanel northBlock = new JPanel(new BorderLayout(0, 16));
        northBlock.setBackground(BG_DARK);
        northBlock.add(topRow, BorderLayout.NORTH); northBlock.add(kpiGrid, BorderLayout.CENTER);
        main.add(northBlock, BorderLayout.NORTH);

        JPanel centerSplit = new JPanel(new BorderLayout(18, 0));
        centerSplit.setBackground(BG_DARK);

        JPanel leftCard = createRoundedPanel(new BorderLayout(0, 12));
        JLabel leftHead = new JLabel("Aktif Ödünç Aldığım Kitaplar & Yorum Yap");
        leftHead.setFont(new Font("Segoe UI", Font.BOLD, 16)); leftHead.setForeground(TEXT_WHITE);
        leftCard.add(leftHead, BorderLayout.NORTH);

        activeLoansPanel = new JPanel();
        activeLoansPanel.setLayout(new BoxLayout(activeLoansPanel, BoxLayout.Y_AXIS));
        activeLoansPanel.setOpaque(false);
        JScrollPane leftSp = new JScrollPane(activeLoansPanel);
        leftSp.setBorder(null); leftSp.setOpaque(false); leftSp.getViewport().setOpaque(false);
        leftSp.getVerticalScrollBar().setUnitIncrement(16);
        leftCard.add(leftSp, BorderLayout.CENTER);

        JButton allRevBtn = createSecondaryBtn("Tüm Yorumlarımı Gör");
        allRevBtn.addActionListener(e -> { cardLayout.show(contentArea, "REVIEWS"); setSidebarActive(3); refreshAllData(); });
        JPanel leftFoot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        leftFoot.setOpaque(false); leftFoot.add(allRevBtn);
        leftCard.add(leftFoot, BorderLayout.SOUTH);

        JPanel rightCol = new JPanel(new BorderLayout(0, 16));
        rightCol.setPreferredSize(new Dimension(370, 0));
        rightCol.setBackground(BG_DARK);

        JPanel recCard = createRoundedPanel(new BorderLayout(0, 10));
        JLabel recHead = new JLabel("Senin İçin Kitap Önerileri");
        recHead.setFont(new Font("Segoe UI", Font.BOLD, 16)); recHead.setForeground(TEXT_WHITE);
        recCard.add(recHead, BorderLayout.NORTH);

        recommendationsPanel = new JPanel(new GridLayout(1, 3, 10, 0));
        recommendationsPanel.setOpaque(false);
        recommendationsPanel.setPreferredSize(new Dimension(0, 230));
        JPanel recWrap = new JPanel(new BorderLayout());
        recWrap.setOpaque(false);
        recWrap.add(recommendationsPanel, BorderLayout.NORTH);
        recCard.add(recWrap, BorderLayout.CENTER);

        JPanel recFoot = new JPanel(new BorderLayout());
        recFoot.setOpaque(false);
        JLabel recHint = new JLabel("Hemen Rezerve Et / İncele");
        recHint.setForeground(TEXT_MUTED); recHint.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JLabel allRecLink = new JLabel("Tüm Önerileri Gör →");
        allRecLink.setForeground(ACCENT_PINK); allRecLink.setFont(new Font("Segoe UI", Font.BOLD, 12));
        allRecLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        allRecLink.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { openCatalogModal(false, ""); } });
        recFoot.add(recHint, BorderLayout.WEST); recFoot.add(allRecLink, BorderLayout.EAST);
        recCard.add(recFoot, BorderLayout.SOUTH);

        JPanel lastRevCard = createRoundedPanel(new BorderLayout(0, 8));
        lastRevCard.setPreferredSize(new Dimension(0, 175));
        JLabel lastRevHead = new JLabel("Son Kitap Yorumum");
        lastRevHead.setFont(new Font("Segoe UI", Font.BOLD, 16)); lastRevHead.setForeground(TEXT_WHITE);
        lastRevCard.add(lastRevHead, BorderLayout.NORTH);

        lastReviewPanel = new JPanel(new BorderLayout());
        lastReviewPanel.setOpaque(false);
        lastRevCard.add(lastReviewPanel, BorderLayout.CENTER);

        rightCol.add(recCard, BorderLayout.CENTER);
        rightCol.add(lastRevCard, BorderLayout.SOUTH);

        centerSplit.add(leftCard, BorderLayout.CENTER);
        centerSplit.add(rightCol, BorderLayout.EAST);
        main.add(centerSplit, BorderLayout.CENTER);
        return main;
    }

    // =========================================================================
    // DİĞER SEKMELER & GELİŞMİŞ PROFİL SAYFASI
    // =========================================================================
    private JPanel createMyLoansView() { myLoansListPanel = new JPanel(); return wrapScrollableSection("Ödünç Aldıklarım (Aktif Kitaplarım)", myLoansListPanel); }
    private JPanel createReservationsView() { myResListPanel = new JPanel(); return wrapScrollableSection("Kitap Rezervasyonlarım (Sıra Takibi)", myResListPanel); }
    private JPanel createMyReviewsView() { myReviewsListPanel = new JPanel(); return wrapScrollableSection("Kitap Yorumlarım & Değerlendirmelerim", myReviewsListPanel); }
    private JPanel createHistoryView() { myHistoryListPanel = new JPanel(); return wrapScrollableSection("Okuma Geçmişim (Tamamladığım Kitaplar)", myHistoryListPanel); }
    private JPanel createReadingListView() { myReadingListPanel = new JPanel(); return wrapScrollableSection("Okuma Listelerim (Kaydedilen Kitaplar)", myReadingListPanel); }

    private JPanel createProfileSettingsView() {
        JPanel p = new JPanel(new GridLayout(1, 2, 20, 0));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        // SOL KART: Profil Fotoğrafı + Hesap Bilgileri + Ayrı Kullanıcı Adı Değiştirme
        JPanel leftCard = createRoundedPanel(new BorderLayout(0, 18));
        JLabel lTitle = new JLabel("Profil Bilgilerim & Ayarlar");
        lTitle.setFont(new Font("Segoe UI", Font.BOLD, 18)); lTitle.setForeground(TEXT_WHITE);
        leftCard.add(lTitle, BorderLayout.NORTH);

        JPanel formBody = new JPanel();
        formBody.setLayout(new BoxLayout(formBody, BoxLayout.Y_AXIS));
        formBody.setOpaque(false);

        // Profil Fotoğrafı Seçim Alanı
     // Profil Fotoğrafı Seçim + Sürükle-Bırak Alanı
     // Profil Fotoğrafı Seçim + Sürükle-Bırak Alanı (Büyük & Ortalı)
        JPanel photoSection = new JPanel();
        photoSection.setLayout(new BoxLayout(photoSection, BoxLayout.Y_AXIS));
        photoSection.setOpaque(false);
        photoSection.setAlignmentX(Component.CENTER_ALIGNMENT);
        photoSection.setMaximumSize(new Dimension(Integer.MAX_VALUE, 245));

        profileAvatarPreview = new JLabel("", SwingConstants.CENTER);
        profileAvatarPreview.setOpaque(true);
        profileAvatarPreview.setBackground(ACCENT_PURPLE);
        profileAvatarPreview.setForeground(TEXT_WHITE);
        profileAvatarPreview.setFont(new Font("Segoe UI", Font.BOLD, 42));
        profileAvatarPreview.setPreferredSize(new Dimension(160, 160));
        profileAvatarPreview.setMinimumSize(new Dimension(160, 160));
        profileAvatarPreview.setMaximumSize(new Dimension(160, 160));
        profileAvatarPreview.setAlignmentX(Component.CENTER_ALIGNMENT);
        profileAvatarPreview.setBorder(new LineBorder(ACCENT_PINK, 2));
        profileAvatarPreview.setToolTipText("Fotoğrafı buraya sürükleyip bırakabilirsiniz");
        updateAvatarLabel(profileAvatarPreview, 160, 160);

        // Sürükle-Bırak (Drag & Drop) Dinleyicisi
        new DropTarget(profileAvatarPreview, new DropTargetAdapter() {
            @Override
            public void dragEnter(DropTargetDragEvent dtde) {
                profileAvatarPreview.setBorder(new LineBorder(STAR_GOLD, 3));
            }
            @Override
            public void dragExit(DropTargetEvent dte) {
                profileAvatarPreview.setBorder(new LineBorder(ACCENT_PINK, 2));
            }
            @Override
            @SuppressWarnings("unchecked")
            public void drop(DropTargetDropEvent dtde) {
                profileAvatarPreview.setBorder(new LineBorder(ACCENT_PINK, 2));
                try {
                    dtde.acceptDrop(DnDConstants.ACTION_COPY);
                    if (dtde.getTransferable().isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                        java.util.List<File> files = (java.util.List<File>) dtde.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                        if (!files.isEmpty()) {
                            saveProfilePhoto(files.get(0));
                        }
                    }
                } catch (Exception ex) { ex.printStackTrace(); }
            }
        });

        JButton pickPhotoBtn = createPrimaryBtn("Profil Fotoğrafı Seç");
        pickPhotoBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        pickPhotoBtn.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setFileFilter(new FileNameExtensionFilter("Görseller (JPG, PNG)", "jpg", "jpeg", "png"));
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                saveProfilePhoto(fc.getSelectedFile());
            }
        });

        JLabel dropHint = new JLabel("veya fotoğrafı yukarıdaki kutuya sürükleyip bırak");
        dropHint.setForeground(TEXT_MUTED);
        dropHint.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        dropHint.setAlignmentX(Component.CENTER_ALIGNMENT);

        photoSection.add(profileAvatarPreview);
        photoSection.add(Box.createVerticalStrut(12));
        photoSection.add(pickPhotoBtn);
        photoSection.add(Box.createVerticalStrut(6));
        photoSection.add(dropHint);

        formBody.add(photoSection);
        formBody.add(Box.createVerticalStrut(20));

        // Ayrı Kullanıcı Adı Değiştirme Kutusu
        JPanel userBox = new JPanel(new BorderLayout(8, 6));
        userBox.setOpaque(false);
        userBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        JTextField userF = styledField(username);
        JButton changeUserBtn = createSecondaryBtn("Kullanıcı Adını Değiştir");
        changeUserBtn.addActionListener(e -> {
            String newU = userF.getText().trim();
            if (newU.isEmpty() || newU.equalsIgnoreCase("admin")) {
                JOptionPane.showMessageDialog(this, "Geçerli bir kullanıcı adı girin."); return;
            }
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement("UPDATE users SET username=? WHERE user_id=?")) {
                ps.setString(1, newU); ps.setInt(2, userId); ps.executeUpdate();
                username = newU;
                headerUserLbl.setText("<html><font color='#F5F5F7'><b>" + fullName + "</b></font><br><font size='2' color='#A59EBE'>@" + username + "</font></html>");
                JOptionPane.showMessageDialog(this, "Kullanıcı adınız @" + username + " olarak güncellendi!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Bu kullanıcı adı zaten kullanımda!");
            }
        });
        userBox.add(lbl("Kullanıcı Adı (Ayrı Değiştirilebilir):"), BorderLayout.NORTH);
        userBox.add(userF, BorderLayout.CENTER);
        userBox.add(changeUserBtn, BorderLayout.EAST);
        formBody.add(userBox);
        formBody.add(Box.createVerticalStrut(14));

        // Ad Soyad & Şifre Güncelleme
        JPanel infoGrid = new JPanel(new GridLayout(3, 2, 10, 12));
        infoGrid.setOpaque(false);
        infoGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        JTextField nameF = styledField(fullName);
        JPasswordField passF = new JPasswordField();
        passF.setBackground(BG_DARK); passF.setForeground(TEXT_WHITE);
        passF.setBorder(BorderFactory.createCompoundBorder(new LineBorder(CARD_BORDER), new EmptyBorder(6, 10, 6, 10)));

        JButton saveBtn = createPrimaryBtn("Ad Soyad / Şifre Kaydet");
        saveBtn.addActionListener(e -> {
            String newName = nameF.getText().trim();
            String newPass = new String(passF.getPassword()).trim();
            if (newName.isEmpty()) return;
            try (Connection c = DBConnection.getConnection()) {
                if (newPass.isEmpty()) {
                    PreparedStatement ps = c.prepareStatement("UPDATE users SET full_name=? WHERE user_id=?");
                    ps.setString(1, newName); ps.setInt(2, userId); ps.executeUpdate();
                } else {
                    PreparedStatement ps = c.prepareStatement("UPDATE users SET full_name=?, password=? WHERE user_id=?");
                    ps.setString(1, newName); ps.setString(2, newPass); ps.setInt(3, userId); ps.executeUpdate();
                }
                fullName = newName;
                headerUserLbl.setText("<html><font color='#F5F5F7'><b>" + fullName + "</b></font><br><font size='2' color='#A59EBE'>@" + username + "</font></html>");
                JOptionPane.showMessageDialog(this, "Profil bilgileriniz kaydedildi!");
                refreshAllData();
            } catch (Exception ex) { ex.printStackTrace(); }
        });

        infoGrid.add(lbl("Ad Soyad:")); infoGrid.add(nameF);
        infoGrid.add(lbl("Yeni Şifre (Opsiyonel):")); infoGrid.add(passF);
        infoGrid.add(new JLabel("")); infoGrid.add(saveBtn);
        formBody.add(infoGrid);

        leftCard.add(formBody, BorderLayout.CENTER);

        // SAĞ KART: Favori 4 Kitabım Vitrini
        JPanel rightCard = createRoundedPanel(new BorderLayout(0, 14));
        JLabel rTitle = new JLabel("<html><font color='#F5F5F7' size='5'><b>Favori 4 Kitabım</b></font><br><font size='3' color='#A59EBE'>Değiştirmek veya eklemek için herhangi bir slota tıklayın</font></html>");
        rightCard.add(rTitle, BorderLayout.NORTH);

        favBooksGridPanel = new JPanel(new GridLayout(2, 2, 14, 14));
        favBooksGridPanel.setOpaque(false);
        rightCard.add(favBooksGridPanel, BorderLayout.CENTER);

        p.add(leftCard);
        p.add(rightCard);
        return p;
    }

    // =========================================================================
    // DİNAMİK VERİ YÜKLEME
    // =========================================================================
    private void refreshAllData() {
        try (Connection c = DBConnection.getConnection()) {
            int activeCount = 0;
            StringBuilder activeNames = new StringBuilder();
            PreparedStatement ps1 = c.prepareStatement("SELECT b.title FROM loans l JOIN books b ON l.book_id=b.book_id WHERE l.user_id=? AND l.return_date IS NULL");
            ps1.setInt(1, userId);
            ResultSet rs1 = ps1.executeQuery();
            while (rs1.next()) {
                activeCount++;
                if (activeNames.length() > 0) activeNames.append(", ");
                activeNames.append(rs1.getString(1));
            }
            kpiLoanCount.setText(activeCount + " Kitap");
            kpiLoanSub.setText(activeCount == 0 ? "Henüz aktif ödünç yok" : truncate(activeNames.toString(), 32));
            welcomeSubLbl.setText("Okuduğun kitaplara yorum yapabilir, yeni kitaplar rezerve edebilirsin. Aktif " + activeCount + " ödünç kitabın var.");

            int totalRead = queryInt(c, "SELECT COUNT(*) FROM loans WHERE user_id=" + userId + " AND return_date IS NOT NULL");
            int monthRead = queryInt(c, "SELECT COUNT(*) FROM loans WHERE user_id=" + userId + " AND return_date IS NOT NULL AND MONTH(return_date)=MONTH(CURDATE()) AND YEAR(return_date)=YEAR(CURDATE())");
            kpiReadCount.setText(totalRead + " Kitap");
            kpiReadSub.setText("Bu ay +" + monthRead + " kitap");

            int resCount = 0;
            String firstResBook = "Aktif rezervasyon yok";
            PreparedStatement ps3 = c.prepareStatement("SELECT b.title FROM reservations r JOIN books b ON r.book_id=b.book_id WHERE r.user_id=? AND r.status='WAITING' ORDER BY r.created_at ASC");
            ps3.setInt(1, userId);
            ResultSet rs3 = ps3.executeQuery();
            while (rs3.next()) {
                if (resCount == 0) firstResBook = "Sıradaki: " + truncate(rs3.getString(1), 24);
                resCount++;
            }
            kpiResCount.setText(resCount + " Kitap");
            kpiResSub.setText(firstResBook);

            PreparedStatement ps4 = c.prepareStatement("SELECT COUNT(*), COALESCE(AVG(rating), 0) FROM reviews WHERE user_id=?");
            ps4.setInt(1, userId);
            ResultSet rs4 = ps4.executeQuery();
            if (rs4.next()) {
                int rc = rs4.getInt(1);
                double avg = rs4.getDouble(2);
                kpiRevCount.setText(rc + " Yorum");
                kpiRevSub.setText(rc == 0 ? "Henüz yorum yapılmadı" : String.format(Locale.US, "Ortalama puanın: ★ %.1f", avg));
            }

            int urgentCount = queryInt(c, "SELECT COUNT(*) FROM loans WHERE user_id=" + userId + " AND return_date IS NULL AND DATEDIFF(due_date, CURDATE()) <= 3");
            bellBadgeBtn.setForeground(urgentCount > 0 ? ACCENT_PINK : TEXT_WHITE);

            loadActiveLoansCards(c);
            loadRecommendations(c);
            loadLastReview(c);
            loadReservationsList(c);
            loadMyReviewsList(c);
            loadHistoryList(c);
            loadReadingList(c);
            loadFavoriteBooks(c);
            loadAnnouncements(c);
            loadMyDonations(c);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadActiveLoansCards(Connection c) throws SQLException {
        activeLoansPanel.removeAll();
        myLoansListPanel.removeAll();
        boolean hasAny = false;

        String sql = "SELECT l.loan_id, b.book_id, b.title, b.author, b.cover_url, l.borrow_date, l.due_date, l.extended, " +
                     "(SELECT COALESCE(AVG(rating),0) FROM reviews WHERE book_id=b.book_id) AS avg_rating " +
                     "FROM loans l JOIN books b ON l.book_id=b.book_id WHERE l.user_id=? AND l.return_date IS NULL ORDER BY l.due_date ASC";
        PreparedStatement ps = c.prepareStatement(sql);
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            hasAny = true;
            int loanId = rs.getInt("loan_id"), bookId = rs.getInt("book_id");
            String title = rs.getString("title"), author = rs.getString("author"), cover = rs.getString("cover_url");
            LocalDate bDate = rs.getDate("borrow_date").toLocalDate(), dDate = rs.getDate("due_date").toLocalDate();
            boolean extended = rs.getInt("extended") == 1;
            double avg = rs.getDouble("avg_rating");

            activeLoansPanel.add(createLoanRowCard(loanId, bookId, title, author, cover, bDate, dDate, extended, avg, false));
            activeLoansPanel.add(Box.createVerticalStrut(10));
            myLoansListPanel.add(createLoanRowCard(loanId, bookId, title, author, cover, bDate, dDate, extended, avg, true));
            myLoansListPanel.add(Box.createVerticalStrut(10));
        }

        if (!hasAny) {
            activeLoansPanel.add(createEmptyLabel("Henüz ödünç aldığınız bir kitap bulunmuyor."));
            myLoansListPanel.add(createEmptyLabel("Şu an üzerinizde aktif ödünç kitap yok."));
        }
        activeLoansPanel.revalidate(); activeLoansPanel.repaint();
        myLoansListPanel.revalidate(); myLoansListPanel.repaint();
    }

    private JPanel createLoanRowCard(int loanId, int bookId, String title, String author, String coverUrl, LocalDate bDate, LocalDate dDate, boolean extended, double avgRating, boolean showReturnBtn) {
        JPanel card = new JPanel(new BorderLayout(14, 0));
        card.setBackground(new Color(24, 19, 46));
        card.setBorder(BorderFactory.createCompoundBorder(new LineBorder(CARD_BORDER, 1), new EmptyBorder(12, 14, 12, 14)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 122));

        card.add(createCoverThumb(coverUrl, 62, 90), BorderLayout.WEST);

        long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), dDate);
        String badgeColor = daysLeft < 0 ? "#FB7185" : (daysLeft <= 3 ? "#FBBF24" : "#F59E0B");
        String badgeText = daysLeft < 0 ? Math.abs(daysLeft) + " Gün Gecikti!" : daysLeft + " Gün Kaldı";

        JLabel info = new JLabel(
            "<html><font size='4' color='#F5F5F7'><b>" + title + "</b></font>  " + formatAvgBadge(avgRating) + "<br>" +
            "<font color='#A59EBE'>" + author + "</font><br>" +
            "<font size='2' color='#A59EBE'>Ödünç: " + bDate + "  •  Son İade: " + dDate + "</font><br>" +
            "<font size='2' color='" + badgeColor + "'><b>⏳ " + badgeText + "</b></font></html>"
        );
        card.add(info, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 22));
        btns.setOpaque(false);
        JButton extBtn = createSecondaryBtn(extended ? "Uzatıldı" : "Süreyi Uzat");
        extBtn.setEnabled(!extended);
        extBtn.addActionListener(e -> extendLoan(loanId, bookId));
        JButton revBtn = createPrimaryBtn("Kitaba Yorum Yap");
        revBtn.addActionListener(e -> openReviewModal(bookId, title));
        btns.add(extBtn); btns.add(revBtn);

        if (showReturnBtn) {
            JButton retBtn = createSecondaryBtn("İade Et");
            retBtn.addActionListener(e -> returnBook(loanId, bookId));
            btns.add(retBtn);
        }
        card.add(btns, BorderLayout.EAST);
        return card;
    }

    private void loadRecommendations(Connection c) throws SQLException {
        recommendationsPanel.removeAll();
        String sql = "SELECT b.book_id, b.title, b.cover_url, b.stock, " +
                     "(SELECT COALESCE(AVG(rating),0) FROM reviews WHERE book_id=b.book_id) AS avg_rating " +
                     "FROM books b WHERE b.book_id NOT IN (SELECT book_id FROM loans WHERE user_id=?) " +
                     "ORDER BY (b.category = (SELECT b2.category FROM loans l JOIN books b2 ON l.book_id=b2.book_id WHERE l.user_id=? GROUP BY b2.category ORDER BY COUNT(*) DESC LIMIT 1)) DESC, b.popularity DESC LIMIT 3";
        PreparedStatement ps = c.prepareStatement(sql);
        ps.setInt(1, userId); ps.setInt(2, userId);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            int bid = rs.getInt("book_id"), stock = rs.getInt("stock");
            String title = rs.getString("title"), cover = rs.getString("cover_url");
            double avg = rs.getDouble("avg_rating");

            JPanel slot = new JPanel(new BorderLayout(0, 4));
            slot.setOpaque(false);
            slot.setCursor(new Cursor(Cursor.HAND_CURSOR));
            slot.add(createCoverThumb(cover, 92, 130), BorderLayout.CENTER);
            JLabel t = new JLabel("<html><div style='text-align:center;'><font color='#F5F5F7'><b>" + truncate(title, 13) + "</b></font><br>" + formatAvgBadge(avg) + "</div></html>", SwingConstants.CENTER);
            slot.add(t, BorderLayout.SOUTH);
            slot.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    if (stock > 0) {
                        if (JOptionPane.showConfirmDialog(UserPanel.this, title + "\nBu kitabı ödünç almak ister misiniz?", "Kitap Önerisi", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) borrowBook(bid);
                    } else {
                        if (JOptionPane.showConfirmDialog(UserPanel.this, title + "\nStokta yok. Rezerve etmek ister misiniz?", "Rezerve Et", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) reserveBook(bid);
                    }
                }
            });
            recommendationsPanel.add(slot);
        }
        recommendationsPanel.revalidate(); recommendationsPanel.repaint();
    }

    private void loadLastReview(Connection c) throws SQLException {
        lastReviewPanel.removeAll();
        PreparedStatement ps = c.prepareStatement("SELECT b.title, r.rating, r.comment, r.created_at FROM reviews r JOIN books b ON r.book_id=b.book_id WHERE r.user_id=? ORDER BY r.created_at DESC LIMIT 1");
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        if (rs.next()) {
            double rating = rs.getDouble("rating");
            String date = new SimpleDateFormat("dd.MM.yyyy").format(rs.getTimestamp("created_at"));
            JLabel lbl = new JLabel(
                "<html><font color='#F5F5F7'><b>" + rs.getString("title") + "</b></font>  " +
                "<font color='#FBBF24'>★ " + String.format(Locale.US, "%.1f", rating) + "/5</font><br><br>" +
                "<font color='#D1CBE0'>" + truncate(rs.getString("comment"), 130) + "</font><br><br>" +
                "<font size='2' color='#A59EBE'>" + date + "</font></html>"
            );
            lastReviewPanel.add(lbl, BorderLayout.CENTER);
        } else {
            lastReviewPanel.add(createEmptyLabel("Henüz bir kitap yorumu yazmadınız."), BorderLayout.CENTER);
        }
        lastReviewPanel.revalidate(); lastReviewPanel.repaint();
    }

    // 2. İSTEK: TÜM SEKMELERDE KAPAK GÖRSELİ + ORTALAMA PUAN
    private void loadReservationsList(Connection c) throws SQLException {
        myResListPanel.removeAll();
        boolean hasAny = false;
        String sql = "SELECT r.res_id, b.title, b.author, b.cover_url, " +
                     "(SELECT COALESCE(AVG(rating),0) FROM reviews WHERE book_id=b.book_id) AS avg_rating, " +
                     "(SELECT COUNT(*) FROM reservations r2 WHERE r2.book_id=r.book_id AND r2.status='WAITING' AND r2.created_at <= r.created_at) AS queue_pos " +
                     "FROM reservations r JOIN books b ON r.book_id=b.book_id WHERE r.user_id=? AND r.status='WAITING' ORDER BY r.created_at ASC";
        PreparedStatement ps = c.prepareStatement(sql);
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            hasAny = true;
            int resId = rs.getInt("res_id"), pos = rs.getInt("queue_pos");
            JPanel row = createRoundedPanel(new BorderLayout(14, 0));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
            row.add(createCoverThumb(rs.getString("cover_url"), 56, 80), BorderLayout.WEST);

            JLabel info = new JLabel(
                "<html><font size='4' color='#F5F5F7'><b>" + rs.getString("title") + "</b></font> " + formatAvgBadge(rs.getDouble("avg_rating")) + "<br>" +
                "<font color='#A59EBE'>" + rs.getString("author") + "</font><br>" +
                "<font color='#C048A8'><b>Sıra Numaranız: #" + pos + "</b></font>  •  <font color='#A59EBE'>Tahmini Müsaitlik: ~" + (pos * 7) + " gün</font></html>"
            );
            JButton cancelBtn = createSecondaryBtn("Rezervasyonu İptal Et");
            cancelBtn.addActionListener(e -> {
                try (Connection c2 = DBConnection.getConnection()) {
                    c2.prepareStatement("UPDATE reservations SET status='CANCELLED' WHERE res_id=" + resId).executeUpdate();
                    refreshAllData();
                } catch (Exception ex) { ex.printStackTrace(); }
            });
            row.add(info, BorderLayout.CENTER); row.add(cancelBtn, BorderLayout.EAST);
            myResListPanel.add(row); myResListPanel.add(Box.createVerticalStrut(10));
        }
        if (!hasAny) myResListPanel.add(createEmptyLabel("Aktif kitap rezervasyonunuz bulunmuyor."));
        myResListPanel.revalidate(); myResListPanel.repaint();
    }

    private void loadMyReviewsList(Connection c) throws SQLException {
        myReviewsListPanel.removeAll();
        boolean hasAny = false;
        String sql = "SELECT r.review_id, b.book_id, b.title, b.cover_url, r.rating, r.comment, " +
                     "(SELECT COALESCE(AVG(rating),0) FROM reviews WHERE book_id=b.book_id) AS avg_rating " +
                     "FROM reviews r JOIN books b ON r.book_id=b.book_id WHERE r.user_id=? ORDER BY r.created_at DESC";
        PreparedStatement ps = c.prepareStatement(sql);
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            hasAny = true;
            int revId = rs.getInt("review_id"), bookId = rs.getInt("book_id");
            double rating = rs.getDouble("rating"), avg = rs.getDouble("avg_rating");
            String title = rs.getString("title"), comment = rs.getString("comment");

            JPanel row = createRoundedPanel(new BorderLayout(14, 0));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
            row.add(createCoverThumb(rs.getString("cover_url"), 56, 80), BorderLayout.WEST);

            JLabel info = new JLabel(
                "<html><font size='4' color='#F5F5F7'><b>" + title + "</b></font>  " +
                "<font color='#FBBF24'><b>Senin Puanın: ★ " + String.format(Locale.US, "%.1f", rating) + "/5</b></font>  " +
                "<font size='2' color='#A59EBE'>(Genel Ort: " + String.format(Locale.US, "%.1f", avg) + ")</font><br><br>" +
                "<font color='#D1CBE0'>" + comment + "</font></html>"
            );
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 18)); btns.setOpaque(false);
            JButton editBtn = createSecondaryBtn("Düzenle"); editBtn.addActionListener(e -> openReviewModal(bookId, title));
            JButton delBtn = createSecondaryBtn("Sil"); delBtn.setForeground(new Color(251, 113, 133));
            delBtn.addActionListener(e -> {
                try (Connection c2 = DBConnection.getConnection()) {
                    c2.prepareStatement("DELETE FROM reviews WHERE review_id=" + revId).executeUpdate();
                    refreshAllData();
                } catch (Exception ex) { ex.printStackTrace(); }
            });
            btns.add(editBtn); btns.add(delBtn);
            row.add(info, BorderLayout.CENTER); row.add(btns, BorderLayout.EAST);
            myReviewsListPanel.add(row); myReviewsListPanel.add(Box.createVerticalStrut(10));
        }
        if (!hasAny) myReviewsListPanel.add(createEmptyLabel("Henüz herhangi bir kitaba yorum yazmadınız."));
        myReviewsListPanel.revalidate(); myReviewsListPanel.repaint();
    }

    private void loadHistoryList(Connection c) throws SQLException {
        myHistoryListPanel.removeAll();
        boolean hasAny = false;
        String sql = "SELECT b.book_id, b.title, b.author, b.cover_url, l.return_date, " +
                     "(SELECT COALESCE(AVG(rating),0) FROM reviews WHERE book_id=b.book_id) AS avg_rating " +
                     "FROM loans l JOIN books b ON l.book_id=b.book_id WHERE l.user_id=? AND l.return_date IS NOT NULL ORDER BY l.return_date DESC";
        PreparedStatement ps = c.prepareStatement(sql);
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            hasAny = true;
            int bid = rs.getInt("book_id"); String title = rs.getString("title");
            JPanel row = createRoundedPanel(new BorderLayout(14, 0));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
            row.add(createCoverThumb(rs.getString("cover_url"), 56, 80), BorderLayout.WEST);

            JLabel info = new JLabel(
                "<html><font size='4' color='#F5F5F7'><b>" + title + "</b></font> " + formatAvgBadge(rs.getDouble("avg_rating")) + "<br>" +
                "<font color='#A59EBE'>" + rs.getString("author") + "</font><br>" +
                "<font size='2' color='#4ADE80'>İade Tarihi: " + rs.getDate("return_date") + "</font></html>"
            );
            JButton revBtn = createPrimaryBtn("Yorum Yap / Güncelle");
            revBtn.addActionListener(e -> openReviewModal(bid, title));
            row.add(info, BorderLayout.CENTER); row.add(revBtn, BorderLayout.EAST);
            myHistoryListPanel.add(row); myHistoryListPanel.add(Box.createVerticalStrut(10));
        }
        if (!hasAny) myHistoryListPanel.add(createEmptyLabel("Okuma geçmişiniz henüz boş."));
        myHistoryListPanel.revalidate(); myHistoryListPanel.repaint();
    }

    private void loadReadingList(Connection c) throws SQLException {
        myReadingListPanel.removeAll();
        boolean hasAny = false;
        String sql = "SELECT rl.list_id, b.book_id, b.title, b.author, b.cover_url, b.stock, " +
                     "(SELECT COALESCE(AVG(rating),0) FROM reviews WHERE book_id=b.book_id) AS avg_rating " +
                     "FROM reading_lists rl JOIN books b ON rl.book_id=b.book_id WHERE rl.user_id=? ORDER BY rl.created_at DESC";
        PreparedStatement ps = c.prepareStatement(sql);
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            hasAny = true;
            int listId = rs.getInt("list_id"), bid = rs.getInt("book_id"), stock = rs.getInt("stock");
            JPanel row = createRoundedPanel(new BorderLayout(14, 0));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
            row.add(createCoverThumb(rs.getString("cover_url"), 56, 80), BorderLayout.WEST);

            JLabel info = new JLabel(
                "<html><font size='4' color='#F5F5F7'><b>" + rs.getString("title") + "</b></font> " + formatAvgBadge(rs.getDouble("avg_rating")) + "<br>" +
                "<font color='#A59EBE'>" + rs.getString("author") + " • Stok: " + stock + "</font></html>"
            );
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 18)); btns.setOpaque(false);
            JButton actBtn = createPrimaryBtn(stock > 0 ? "Ödünç Al" : "Rezerve Et");
            actBtn.addActionListener(e -> { if (stock > 0) borrowBook(bid); else reserveBook(bid); });
            JButton remBtn = createSecondaryBtn("Listeden Çıkar");
            remBtn.addActionListener(e -> {
                try (Connection c2 = DBConnection.getConnection()) {
                    c2.prepareStatement("DELETE FROM reading_lists WHERE list_id=" + listId).executeUpdate();
                    refreshAllData();
                } catch (Exception ex) { ex.printStackTrace(); }
            });
            btns.add(actBtn); btns.add(remBtn);
            row.add(info, BorderLayout.CENTER); row.add(btns, BorderLayout.EAST);
            myReadingListPanel.add(row); myReadingListPanel.add(Box.createVerticalStrut(10));
        }
        if (!hasAny) myReadingListPanel.add(createEmptyLabel("Okuma listenizde henüz kayıtlı kitap yok. Katalogdan ekleyebilirsiniz."));
        myReadingListPanel.revalidate(); myReadingListPanel.repaint();
    }

    // FAVORİ 4 KİTAP VİTRİNİ
    private void loadFavoriteBooks(Connection c) throws SQLException {
        favBooksGridPanel.removeAll();
        String[] titles = new String[5];
        String[] covers = new String[5];

        PreparedStatement ps = c.prepareStatement(
            "SELECT uf.slot_no, b.title, b.cover_url FROM user_favorites uf JOIN books b ON uf.book_id=b.book_id WHERE uf.user_id=?"
        );
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            int s = rs.getInt("slot_no");
            if (s >= 1 && s <= 4) {
                titles[s] = rs.getString("title");
                covers[s] = rs.getString("cover_url");
            }
        }

        for (int slot = 1; slot <= 4; slot++) {
            final int slotNo = slot;
            JPanel box = new JPanel(new BorderLayout(0, 6));
            box.setBackground(new Color(24, 19, 46));
            box.setBorder(BorderFactory.createCompoundBorder(new LineBorder(CARD_BORDER, 1), new EmptyBorder(10, 10, 10, 10)));
            box.setCursor(new Cursor(Cursor.HAND_CURSOR));

            if (titles[slot] != null) {
                box.add(createCoverThumb(covers[slot], 95, 138), BorderLayout.CENTER);
                JLabel t = new JLabel(truncate(titles[slot], 18), SwingConstants.CENTER);
                t.setForeground(TEXT_WHITE); t.setFont(new Font("Segoe UI", Font.BOLD, 12));
                box.add(t, BorderLayout.SOUTH);
            } else {
                JLabel empty = new JLabel("<html><div style='text-align:center;'><font size='6' color='#C048A8'>+</font><br><font color='#A59EBE'>Favori Kitap #" + slot + "</font></div></html>", SwingConstants.CENTER);
                box.add(empty, BorderLayout.CENTER);
            }

            box.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) { openFavoritePickerModal(slotNo); }
            });
            favBooksGridPanel.add(box);
        }
        favBooksGridPanel.revalidate(); favBooksGridPanel.repaint();
    }

    private void openFavoritePickerModal(int slotNo) {
        JDialog dlg = new JDialog(this, "Favori Kitap #" + slotNo + " Seç", true);
        dlg.setSize(680, 520); dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(10, 10)); dlg.getContentPane().setBackground(BG_DARK);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10)); top.setBackground(SIDEBAR_BG);
        JTextField qField = styledField(""); qField.setPreferredSize(new Dimension(320, 32));
        JButton findBtn = createPrimaryBtn("Ara");
        top.add(lbl("Kitap Ara:")); top.add(qField); top.add(findBtn);
        dlg.add(top, BorderLayout.NORTH);

        JPanel list = new JPanel(); list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(BG_DARK); list.setBorder(new EmptyBorder(10, 14, 10, 14));
        JScrollPane sp = new JScrollPane(list); sp.setBorder(null); sp.getViewport().setBackground(BG_DARK);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        dlg.add(sp, BorderLayout.CENTER);

        Runnable doSearch = () -> {
            list.removeAll();
            String q = "%" + qField.getText().trim() + "%";
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT book_id, title, author, cover_url FROM books WHERE title LIKE ? OR author LIKE ? ORDER BY popularity DESC LIMIT 25")) {
                ps.setString(1, q); ps.setString(2, q);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    int bid = rs.getInt("book_id");
                    JPanel row = createRoundedPanel(new BorderLayout(12, 0));
                    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
                    row.add(createCoverThumb(rs.getString("cover_url"), 44, 62), BorderLayout.WEST);
                    row.add(new JLabel("<html><font color='#F5F5F7'><b>" + rs.getString("title") + "</b></font><br><font color='#A59EBE'>" + rs.getString("author") + "</font></html>"), BorderLayout.CENTER);
                    JButton pickBtn = createPrimaryBtn("Seç");
                    pickBtn.addActionListener(e -> {
                        try (Connection c2 = DBConnection.getConnection();
                             PreparedStatement up = c2.prepareStatement("REPLACE INTO user_favorites (user_id, slot_no, book_id) VALUES (?,?,?)")) {
                            up.setInt(1, userId); up.setInt(2, slotNo); up.setInt(3, bid); up.executeUpdate();
                            dlg.dispose();
                            refreshAllData();
                        } catch (Exception ex) { ex.printStackTrace(); }
                    });
                    row.add(pickBtn, BorderLayout.EAST);
                    list.add(row); list.add(Box.createVerticalStrut(8));
                }
            } catch (Exception ex) { ex.printStackTrace(); }
            list.revalidate(); list.repaint();
        };

        findBtn.addActionListener(e -> doSearch.run());
        qField.addActionListener(e -> doSearch.run());
        doSearch.run();
        dlg.setVisible(true);
    }

    // =========================================================================
    // ETKİLEŞİMLİ MODALLAR (KATALOG + YARIM YILDIZLI YORUM PENCERESİ)
    // =========================================================================
    private void openCatalogModal(boolean onlyOutOfStock, String initialQuery) {
        JDialog dlg = new JDialog(this, onlyOutOfStock ? "Kitap Rezerve Et (Stokta Olmayanlar)" : "Kitap Kataloğu & Ödünç Al", true);
        dlg.setSize(900, 640); dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(10, 10)); dlg.getContentPane().setBackground(BG_DARK);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10)); top.setBackground(SIDEBAR_BG);
        JTextField qField = styledField(initialQuery); qField.setPreferredSize(new Dimension(340, 32));
        JButton findBtn = createPrimaryBtn("Ara");
        top.add(lbl("Kitap / Yazar / Kategori:")); top.add(qField); top.add(findBtn);
        dlg.add(top, BorderLayout.NORTH);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(BG_DARK); listPanel.setBorder(new EmptyBorder(10, 14, 10, 14));
        JScrollPane sp = new JScrollPane(listPanel); sp.setBorder(null); sp.getViewport().setBackground(BG_DARK);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        dlg.add(sp, BorderLayout.CENTER);

        Runnable searchAction = () -> {
            listPanel.removeAll();
            String q = "%" + qField.getText().trim() + "%";
            String sql = "SELECT b.book_id, b.title, b.author, b.category, b.stock, b.cover_url, " +
                         "(SELECT COALESCE(AVG(rating),0) FROM reviews WHERE book_id=b.book_id) AS avg_rating " +
                         "FROM books b WHERE (b.title LIKE ? OR b.author LIKE ? OR b.category LIKE ? OR b.isbn LIKE ?) " +
                         (onlyOutOfStock ? "AND b.stock <= 0 " : "") + "ORDER BY b.popularity DESC LIMIT 40";
            try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, q); ps.setString(2, q); ps.setString(3, q); ps.setString(4, q);
                ResultSet rs = ps.executeQuery();
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    int bid = rs.getInt("book_id"), stock = rs.getInt("stock");
                    JPanel row = createRoundedPanel(new BorderLayout(12, 0));
                    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
                    row.add(createCoverThumb(rs.getString("cover_url"), 48, 68), BorderLayout.WEST);

                    JLabel info = new JLabel(
                        "<html><font color='#F5F5F7' size='4'><b>" + rs.getString("title") + "</b></font>  " + formatAvgBadge(rs.getDouble("avg_rating")) + "<br>" +
                        "<font color='#A59EBE'>" + rs.getString("author") + "</font><br>" +
                        "<font size='2' color='#C048A8'>" + rs.getString("category") + " • Stok: " + stock + "</font></html>"
                    );
                    JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 14)); btns.setOpaque(false);
                    JButton listBtn = createSecondaryBtn("+ Listem"); listBtn.addActionListener(e -> addToReadingList(bid));
                    JButton actBtn = createPrimaryBtn(stock > 0 ? "Ödünç Al" : "Rezerve Et");
                    actBtn.addActionListener(e -> { if (stock > 0) borrowBook(bid); else reserveBook(bid); dlg.dispose(); });
                    btns.add(listBtn); btns.add(actBtn);
                    row.add(info, BorderLayout.CENTER); row.add(btns, BorderLayout.EAST);
                    listPanel.add(row); listPanel.add(Box.createVerticalStrut(8));
                }
                if (!found) listPanel.add(createEmptyLabel("Aramanıza uygun kitap bulunamadı."));
            } catch (Exception ex) { ex.printStackTrace(); }
            listPanel.revalidate(); listPanel.repaint();
        };

        findBtn.addActionListener(e -> searchAction.run());
        qField.addActionListener(e -> searchAction.run());
        searchAction.run();
        dlg.setVisible(true);
    }

    // 1. İSTEK: 5 YILDIZLI & BUÇUKLU (0.5 - 5.0) YORUM PENCERESİ
    private void openReviewModal(int bookId, String bookTitle) {
        JDialog dlg = new JDialog(this, "Kitaba Yorum Yap", true);
        dlg.setSize(480, 360); dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(12, 12)); dlg.getContentPane().setBackground(CARD_BG);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(CARD_BG); body.setBorder(new EmptyBorder(18, 22, 12, 22));

        JLabel titleLbl = new JLabel(bookTitle);
        titleLbl.setForeground(ACCENT_PINK); titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 17));
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel scoreLbl = new JLabel("Puanınız: 5.0 / 5");
        scoreLbl.setForeground(STAR_GOLD); scoreLbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        scoreLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        StarRatingPanel starPanel = new StarRatingPanel(5.0, val -> scoreLbl.setText(String.format(Locale.US, "Puanınız: %.1f / 5", val)));
        starPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea commentArea = new JTextArea(5, 30);
        commentArea.setLineWrap(true); commentArea.setWrapStyleWord(true);
        commentArea.setBackground(BG_DARK); commentArea.setForeground(TEXT_WHITE); commentArea.setCaretColor(ACCENT_PINK);
        commentArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JScrollPane cSp = new JScrollPane(commentArea);
        cSp.setBorder(new LineBorder(CARD_BORDER, 1));
        cSp.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(titleLbl); body.add(Box.createVerticalStrut(10));
        body.add(starPanel); body.add(Box.createVerticalStrut(4));
        body.add(scoreLbl); body.add(Box.createVerticalStrut(12));
        body.add(cSp);

        JButton saveBtn = createPrimaryBtn("Yorumu Kaydet");
        saveBtn.addActionListener(e -> {
            String txt = commentArea.getText().trim();
            if (txt.isEmpty()) { JOptionPane.showMessageDialog(dlg, "Lütfen yorumunuzu yazın."); return; }
            double rating = starPanel.getRating();
            try (Connection c = DBConnection.getConnection()) {
                PreparedStatement check = c.prepareStatement("SELECT review_id FROM reviews WHERE user_id=? AND book_id=?");
                check.setInt(1, userId); check.setInt(2, bookId);
                ResultSet rs = check.executeQuery();
                if (rs.next()) {
                    PreparedStatement upd = c.prepareStatement("UPDATE reviews SET rating=?, comment=?, created_at=NOW() WHERE review_id=?");
                    upd.setDouble(1, rating); upd.setString(2, txt); upd.setInt(3, rs.getInt(1)); upd.executeUpdate();
                } else {
                    PreparedStatement ins = c.prepareStatement("INSERT INTO reviews (book_id, user_id, rating, comment) VALUES (?,?,?,?)");
                    ins.setInt(1, bookId); ins.setInt(2, userId); ins.setDouble(3, rating); ins.setString(4, txt); ins.executeUpdate();
                }
                dlg.dispose();
                refreshAllData();
            } catch (Exception ex) { ex.printStackTrace(); }
        });

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 12)); foot.setBackground(CARD_BG); foot.add(saveBtn);
        dlg.add(body, BorderLayout.CENTER); dlg.add(foot, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    // YARIM YILDIZ DESTEKLİ ETKİLEŞİMLİ YILDIZ BİLEŞENİ (0.5 - 5.0)
    private static class StarRatingPanel extends JPanel {
        private double rating;
        private double hoverRating = -1;
        private static final int STAR_SIZE = 34;
        private static final int GAP = 8;

        public StarRatingPanel(double initialRating, java.util.function.DoubleConsumer onChange) {
            this.rating = initialRating;
            setOpaque(false);
            setPreferredSize(new Dimension(5 * (STAR_SIZE + GAP), STAR_SIZE + 6));
            setMaximumSize(new Dimension(5 * (STAR_SIZE + GAP), STAR_SIZE + 6));
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    hoverRating = calcRating(e.getX());
                    repaint();
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseExited(MouseEvent e) { hoverRating = -1; repaint(); }
                @Override
                public void mouseClicked(MouseEvent e) {
                    rating = calcRating(e.getX());
                    onChange.accept(rating);
                    repaint();
                }
            });
        }

        public double getRating() { return rating; }

        private double calcRating(int mouseX) {
            int slot = STAR_SIZE + GAP;
            int idx = Math.max(0, Math.min(4, mouseX / slot));
            int localX = mouseX - idx * slot;
            double val = idx + (localX < STAR_SIZE / 2.0 ? 0.5 : 1.0);
            return Math.max(0.5, Math.min(5.0, val));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double display = hoverRating > 0 ? hoverRating : rating;

            for (int i = 0; i < 5; i++) {
                int x = i * (STAR_SIZE + GAP);
                Shape star = createStarShape(x + STAR_SIZE / 2.0, STAR_SIZE / 2.0 + 2, STAR_SIZE / 2.0, STAR_SIZE / 4.4);

                // Boş yıldız tabanı
                g2.setColor(new Color(65, 52, 102));
                g2.fill(star);

                // Dolu veya yarım yıldız
                if (display >= i + 1) {
                    g2.setColor(STAR_GOLD);
                    g2.fill(star);
                } else if (display >= i + 0.5) {
                    Graphics2D gHalf = (Graphics2D) g2.create();
                    gHalf.clipRect(x, 0, STAR_SIZE / 2, getHeight());
                    gHalf.setColor(STAR_GOLD);
                    gHalf.fill(star);
                    gHalf.dispose();
                }
            }
            g2.dispose();
        }

        private Shape createStarShape(double cx, double cy, double outerR, double innerR) {
            Path2D path = new Path2D.Double();
            for (int i = 0; i < 10; i++) {
                double angle = Math.toRadians(-90 + i * 36);
                double r = (i % 2 == 0) ? outerR : innerR;
                double px = cx + Math.cos(angle) * r;
                double py = cy + Math.sin(angle) * r;
                if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
            }
            path.closePath();
            return path;
        }
    }

    // =========================================================================
    // İŞ MANTIĞI & YARDIMCI METOTLAR
    // =========================================================================
    private void borrowBook(int bookId) {
        try (Connection c = DBConnection.getConnection()) {
            int maxBooks = getSettingInt(c, "max_books_per_user", 3);
            int maxDays = getSettingInt(c, "max_loan_days", 15);
            if (queryInt(c, "SELECT COUNT(*) FROM loans WHERE user_id=" + userId + " AND return_date IS NULL") >= maxBooks) {
                JOptionPane.showMessageDialog(this, "Maksimum ödünç limitinize (" + maxBooks + " kitap) ulaştınız."); return;
            }
            PreparedStatement ps = c.prepareStatement("INSERT INTO loans (user_id, book_id, borrow_date, due_date) VALUES (?,?,?,?)");
            ps.setInt(1, userId); ps.setInt(2, bookId);
            ps.setDate(3, Date.valueOf(LocalDate.now())); ps.setDate(4, Date.valueOf(LocalDate.now().plusDays(maxDays)));
            ps.executeUpdate();
            c.prepareStatement("UPDATE books SET stock = GREATEST(stock - 1, 0), popularity = popularity + 1 WHERE book_id=" + bookId).executeUpdate();
            JOptionPane.showMessageDialog(this, "Kitap " + maxDays + " günlüğüne ödünç alındı!");
            refreshAllData();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void reserveBook(int bookId) {
        try (Connection c = DBConnection.getConnection()) {
            if (queryInt(c, "SELECT COUNT(*) FROM loans WHERE user_id=" + userId + " AND book_id=" + bookId + " AND return_date IS NULL") > 0) {
                JOptionPane.showMessageDialog(this, "Bu kitap zaten şu an elinizde!"); return;
            }
            if (queryInt(c, "SELECT COUNT(*) FROM reservations WHERE user_id=" + userId + " AND book_id=" + bookId + " AND status='WAITING'") > 0) {
                JOptionPane.showMessageDialog(this, "Bu kitap için zaten aktif rezervasyonunuz var!"); return;
            }
            PreparedStatement ps = c.prepareStatement("INSERT INTO reservations (book_id, user_id) VALUES (?,?)");
            ps.setInt(1, bookId); ps.setInt(2, userId); ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Kitap sizin için rezerve edildi!");
            refreshAllData();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void extendLoan(int loanId, int bookId) {
        try (Connection c = DBConnection.getConnection()) {
            if (queryInt(c, "SELECT COUNT(*) FROM reservations WHERE book_id=" + bookId + " AND status='WAITING'") > 0) {
                JOptionPane.showMessageDialog(this, "Bu kitap başka bir üye tarafından rezerve edildiği için süresi uzatılamaz."); return;
            }
            c.prepareStatement("UPDATE loans SET due_date = DATE_ADD(due_date, INTERVAL 7 DAY), extended = 1 WHERE loan_id=" + loanId).executeUpdate();
            JOptionPane.showMessageDialog(this, "Son iade tarihiniz 7 gün uzatıldı!");
            refreshAllData();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void returnBook(int loanId, int bookId) {
        try (Connection c = DBConnection.getConnection()) {
            c.prepareStatement("UPDATE loans SET return_date = CURDATE() WHERE loan_id=" + loanId).executeUpdate();
            c.prepareStatement("UPDATE books SET stock = stock + 1 WHERE book_id=" + bookId).executeUpdate();
            JOptionPane.showMessageDialog(this, "Kitap iade edildi ve Okuma Geçmişinize eklendi!");
            refreshAllData();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void addToReadingList(int bookId) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT IGNORE INTO reading_lists (user_id, book_id) VALUES (?,?)")) {
            ps.setInt(1, userId); ps.setInt(2, bookId); ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Kitap Okuma Listenize eklendi!");
            refreshAllData();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void showNotifications() {
        StringBuilder sb = new StringBuilder();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT b.title, l.due_date FROM loans l JOIN books b ON l.book_id=b.book_id WHERE l.user_id=? AND l.return_date IS NULL AND DATEDIFF(l.due_date, CURDATE()) <= 3")) {
            ps.setInt(1, userId); ResultSet rs = ps.executeQuery();
            while (rs.next()) sb.append("• '").append(rs.getString(1)).append("' kitabının son iade tarihi yaklaşıyor: ").append(rs.getDate(2)).append("\n");
        } catch (Exception ignored) {}
        JOptionPane.showMessageDialog(this, sb.length() == 0 ? "Şu an yeni bir bildiriminiz yok." : sb.toString(), "Bildirimler", JOptionPane.INFORMATION_MESSAGE);
    }

    private JLabel createCoverThumb(String coverUrl, int w, int h) {
        JLabel img = new JLabel("...", SwingConstants.CENTER);
        img.setPreferredSize(new Dimension(w, h));
        img.setForeground(TEXT_MUTED);
        img.setBorder(new LineBorder(new Color(55, 42, 90), 1));
        loadImageAsync(coverUrl, img, w - 2, h - 2);
        return img;
    }

    private String formatAvgBadge(double avg) {
        return avg > 0
            ? "<font color='#FBBF24' size='2'><b>★ " + String.format(Locale.US, "%.1f", avg) + "</b></font>"
            : "<font color='#8E85A8' size='2'>☆ Yeni</font>";
    }

    private JPanel wrapScrollableSection(String title, JPanel listPanel) {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(BG_DARK); p.setBorder(new EmptyBorder(22, 26, 22, 26));
        JLabel h = new JLabel(title); h.setFont(new Font("Segoe UI", Font.BOLD, 22)); h.setForeground(TEXT_WHITE);
        p.add(h, BorderLayout.NORTH);
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS)); listPanel.setBackground(BG_DARK);
        JPanel wrap = new JPanel(new BorderLayout()); wrap.setBackground(BG_DARK); wrap.add(listPanel, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(wrap); sp.setBorder(null); sp.getViewport().setBackground(BG_DARK); sp.getVerticalScrollBar().setUnitIncrement(18);
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private JPanel createKpiCard(String title, JLabel val, JLabel sub, Color accent) {
        JPanel card = createRoundedPanel(new BorderLayout(0, 6));
        JLabel t = new JLabel(title); t.setForeground(TEXT_MUTED); t.setFont(new Font("Segoe UI", Font.BOLD, 13));
        val.setForeground(TEXT_WHITE); val.setFont(new Font("Segoe UI", Font.BOLD, 26));
        sub.setForeground(accent); sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        card.add(t, BorderLayout.NORTH); card.add(val, BorderLayout.CENTER); card.add(sub, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createRoundedPanel(LayoutManager lm) {
        JPanel p = new JPanel(lm) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_BG); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.setColor(CARD_BORDER); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.dispose();
            }
        };
        p.setOpaque(false); p.setBorder(new EmptyBorder(16, 18, 16, 18));
        return p;
    }

    private JButton createSidebarBtn(String text, boolean active) {
        JButton b = new JButton(text); b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42)); b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setFocusPainted(false); b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        styleSidebarBtn(b, active); return b;
    }

    private void setSidebarActive(int idx) { for (int i = 0; i < sidebarBtns.length; i++) styleSidebarBtn(sidebarBtns[i], i == idx); }

    private void styleSidebarBtn(JButton b, boolean active) {
        if (active) {
            b.setBackground(new Color(62, 32, 98)); b.setForeground(TEXT_WHITE);
            b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 3, 0, 0, ACCENT_PINK), new EmptyBorder(8, 12, 8, 12)));
        } else {
            b.setBackground(SIDEBAR_BG); b.setForeground(TEXT_MUTED);
            b.setBorder(new EmptyBorder(8, 15, 8, 12));
        }
    }

    private JButton createPrimaryBtn(String text) {
        JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, ACCENT_PINK, getWidth(), 0, ACCENT_PURPLE));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose(); super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false); b.setFocusPainted(false); b.setBorderPainted(false);
        b.setForeground(TEXT_WHITE); b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBorder(new EmptyBorder(8, 16, 8, 16)); b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JButton createSecondaryBtn(String text) {
        JButton b = new JButton(text); b.setFocusPainted(false);
        b.setBackground(new Color(42, 32, 72)); b.setForeground(TEXT_WHITE);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12)); b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(new LineBorder(CARD_BORDER, 1), new EmptyBorder(7, 14, 7, 14)));
        return b;
    }

    private JTextField styledField(String val) {
        JTextField tf = new JTextField(val);
        tf.setBackground(BG_DARK); tf.setForeground(TEXT_WHITE); tf.setCaretColor(ACCENT_PINK);
        tf.setBorder(BorderFactory.createCompoundBorder(new LineBorder(CARD_BORDER), new EmptyBorder(6, 10, 6, 10)));
        return tf;
    }

    private JLabel lbl(String s) { JLabel l = new JLabel(s); l.setForeground(TEXT_MUTED); return l; }
    private JLabel createEmptyLabel(String s) { JLabel l = new JLabel(s); l.setForeground(TEXT_MUTED); l.setFont(new Font("Segoe UI", Font.ITALIC, 13)); return l; }
    private String truncate(String s, int max) { return s == null ? "" : (s.length() > max ? s.substring(0, max - 3) + "..." : s); }

    private void loadImageAsync(String urlStr, JLabel target, int w, int h) {
        if (urlStr == null || urlStr.trim().isEmpty()) {
            target.setText("Görsel Yok");
            return;
        }

        String cleanUrl = urlStr.trim().replace("http://", "https://");
        String cacheKey = cleanUrl + "_" + w + "x" + h;
        ImageIcon cachedIcon = memoryCache.get(cacheKey);
        if (cachedIcon != null) {
            target.setText("");
            target.setIcon(cachedIcon);
            return;
        }

        imageLoader.submit(() -> {
            try {
                if (!CACHE_DIR.exists()) CACHE_DIR.mkdirs();
                File diskFile = new File(CACHE_DIR, Math.abs(cleanUrl.hashCode()) + ".png");

                java.awt.image.BufferedImage bImg = null;
                if (diskFile.exists() && diskFile.length() > 100) {
                    bImg = ImageIO.read(diskFile);
                    // Önceden inmiş 1x1 bozuk cache varsa sil
                    if (bImg == null || bImg.getWidth() < 10 || bImg.getHeight() < 10) {
                        diskFile.delete();
                        bImg = null;
                    }
                }

                if (bImg == null) {
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) URI.create(cleanUrl).toURL().openConnection();
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                    conn.setInstanceFollowRedirects(true);
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(5000);

                    if (conn.getResponseCode() == 200) {
                        try (java.io.InputStream is = conn.getInputStream()) {
                            bImg = ImageIO.read(is);
                        }
                    }
                    conn.disconnect();

                    // Gerçek bir kapak görseliyse diske kaydet (1x1 şeffaf görselleri ele)
                    if (bImg != null && bImg.getWidth() >= 10 && bImg.getHeight() >= 10) {
                        ImageIO.write(bImg, "png", diskFile);
                    } else {
                        bImg = null;
                    }
                }

                if (bImg != null) {
                    Image scaled = bImg.getScaledInstance(w, h, Image.SCALE_SMOOTH);
                    ImageIcon icon = new ImageIcon(scaled);
                    memoryCache.put(cacheKey, icon);
                    SwingUtilities.invokeLater(() -> {
                        target.setText("");
                        target.setIcon(icon);
                    });
                } else {
                    SwingUtilities.invokeLater(() -> {
                        target.setIcon(null);
                        target.setText("Görsel Yok");
                    });
                }
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    target.setIcon(null);
                    target.setText("Görsel Yok");
                });
            }
        });
    }

    private int queryInt(Connection c, String sql) throws SQLException {
        ResultSet rs = c.createStatement().executeQuery(sql);
        return rs.next() ? rs.getInt(1) : 0;
    }

    private int getSettingInt(Connection c, String key, int def) {
        try (PreparedStatement ps = c.prepareStatement("SELECT setting_value FROM system_settings WHERE setting_key=?")) {
            ps.setString(1, key); ResultSet rs = ps.executeQuery();
            if (rs.next()) return Integer.parseInt(rs.getString(1));
        } catch (Exception ignored) {}
        return def;
    }
 // =========================================================================
    // KEŞFET (TÜM KİTAPLAR + FİLTRE + SIRALAMA)
    // =========================================================================
    private JPanel createExploreView() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));

        // Üst Filtre ve Sıralama Barı
        JPanel topBar = createRoundedPanel(new BorderLayout(12, 10));
        JLabel head = new JLabel("<html><font size='5' color='#F5F5F7'><b>Keşfet • Tüm Kitaplar</b></font><br><font size='3' color='#A59EBE'>Detayları ve yorumları görmek için herhangi bir kitaba tıklayın</font></html>");

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        controls.setOpaque(false);

        exploreSearchField = styledField("");
        exploreSearchField.setPreferredSize(new Dimension(210, 34));
        exploreSearchField.setToolTipText("Kitap veya yazar ara...");

        exploreCatBox = new JComboBox<>(new String[]{"Tüm Kategoriler"});
        exploreCatBox.setBackground(BG_DARK);
        exploreCatBox.setForeground(TEXT_WHITE);
        exploreCatBox.setPreferredSize(new Dimension(165, 34));
        loadExploreCategories();

        exploreSortBox = new JComboBox<>(new String[]{
            "Popülerliğe Göre", "En Yüksek Puan", "Yeni Eklenenler", "A'dan Z'ye"
        });
        exploreSortBox.setBackground(BG_DARK);
        exploreSortBox.setForeground(TEXT_WHITE);
        exploreSortBox.setPreferredSize(new Dimension(155, 34));

        JButton filterBtn = createPrimaryBtn("Filtrele");

        controls.add(exploreSearchField);
        controls.add(exploreCatBox);
        controls.add(exploreSortBox);
        controls.add(filterBtn);

        topBar.add(head, BorderLayout.WEST);
        topBar.add(controls, BorderLayout.EAST);
        p.add(topBar, BorderLayout.NORTH);

        // Kitap Kartları Grid Alanı (Her satırda 5 kitap)
        exploreGridPanel = new JPanel(new GridLayout(0, 5, 16, 16));
        exploreGridPanel.setBackground(BG_DARK);

        JPanel gridWrapper = new JPanel(new BorderLayout());
        gridWrapper.setBackground(BG_DARK);
        gridWrapper.add(exploreGridPanel, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(gridWrapper);
        sp.setBorder(null);
        sp.getViewport().setBackground(BG_DARK);
        sp.getVerticalScrollBar().setUnitIncrement(22);
        p.add(sp, BorderLayout.CENTER);

        Runnable reload = this::loadExploreBooks;
        filterBtn.addActionListener(e -> reload.run());
        exploreSearchField.addActionListener(e -> reload.run());
        exploreCatBox.addActionListener(e -> reload.run());
        exploreSortBox.addActionListener(e -> reload.run());

        loadExploreBooks();
        return p;
    }

    private void loadExploreCategories() {
        try (Connection c = DBConnection.getConnection();
             ResultSet rs = c.createStatement().executeQuery("SELECT DISTINCT category FROM books WHERE category IS NOT NULL AND category <> '' ORDER BY category ASC")) {
            while (rs.next()) exploreCatBox.addItem(rs.getString(1));
        } catch (Exception ignored) {}
    }

    private void loadExploreBooks() {
        if (exploreGridPanel == null) return;
        exploreGridPanel.removeAll();

        String q = "%" + (exploreSearchField != null ? exploreSearchField.getText().trim() : "") + "%";
        String cat = exploreCatBox != null ? (String) exploreCatBox.getSelectedItem() : "Tüm Kategoriler";
        String sort = exploreSortBox != null ? (String) exploreSortBox.getSelectedItem() : "Popülerliğe Göre";

        String orderBy = "b.popularity DESC";
        if ("En Yüksek Puan".equals(sort)) orderBy = "avg_rating DESC, b.popularity DESC";
        else if ("Yeni Eklenenler".equals(sort)) orderBy = "b.book_id DESC";
        else if ("A'dan Z'ye".equals(sort)) orderBy = "b.title ASC";

        String sql = "SELECT b.book_id, b.title, b.author, b.category, b.stock, b.cover_url, " +
                     "(SELECT COALESCE(AVG(rating), 0) FROM reviews WHERE book_id=b.book_id) AS avg_rating " +
                     "FROM books b WHERE (b.title LIKE ? OR b.author LIKE ?) " +
                     (!"Tüm Kategoriler".equals(cat) ? "AND b.category = ? " : "") +
                     "ORDER BY " + orderBy + " LIMIT 60";

        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, q);
            ps.setString(2, q);
            if (!"Tüm Kategoriler".equals(cat)) ps.setString(3, cat);
            ResultSet rs = ps.executeQuery();

            boolean found = false;
            while (rs.next()) {
                found = true;
                int bid = rs.getInt("book_id");
                String title = rs.getString("title");
                String author = rs.getString("author");
                String cover = rs.getString("cover_url");
                int stock = rs.getInt("stock");
                double avg = rs.getDouble("avg_rating");

                JPanel card = createRoundedPanel(new BorderLayout(0, 8));
                card.setCursor(new Cursor(Cursor.HAND_CURSOR));
                card.setPreferredSize(new Dimension(185, 290));

                JLabel thumb = createCoverThumb(cover, 130, 185);
                JPanel imgWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
                imgWrap.setOpaque(false);
                imgWrap.add(thumb);

                String stockColor = stock > 0 ? "#4ADE80" : "#FB7185";
                String stockTxt = stock > 0 ? "Stokta (" + stock + ")" : "Tükendi";

                JLabel info = new JLabel(
                    "<html><div style='text-align:center;'>" +
                    "<font color='#F5F5F7' size='3'><b>" + truncate(title, 19) + "</b></font><br>" +
                    "<font color='#A59EBE' size='2'>" + truncate(author, 20) + "</font><br>" +
                    formatAvgBadge(avg) + "  •  <font size='2' color='" + stockColor + "'>" + stockTxt + "</font>" +
                    "</div></html>", SwingConstants.CENTER
                );

                card.add(imgWrap, BorderLayout.CENTER);
                card.add(info, BorderLayout.SOUTH);

                card.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        openBookDetailModal(bid);
                    }
                });

                exploreGridPanel.add(card);
            }
            if (!found) exploreGridPanel.add(createEmptyLabel("Bu kritere uygun kitap bulunamadı."));
        } catch (Exception e) { e.printStackTrace(); }

        exploreGridPanel.revalidate();
        exploreGridPanel.repaint();
    }

    // =========================================================================
    // KİTAP DETAY & TÜM YORUMLAR PENCERESİ
    // =========================================================================
 // =========================================================================
    // KİTAP DETAY & TÜM YORUMLAR (UYGULAMA İÇİ TAM SAYFA)
    // =========================================================================
    private void openBookDetailModal(int bookId) {
        bookDetailViewPanel.removeAll();

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(BG_DARK);
        root.setBorder(new EmptyBorder(22, 26, 22, 26));

        // Üst Geri Dön Barı
        JPanel navBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        navBar.setOpaque(false);
        JButton backBtn = createSecondaryBtn("← Keşfet'e Dön");
        backBtn.addActionListener(e -> {
            loadExploreBooks();
            cardLayout.show(contentArea, "EXPLORE");
        });
        navBar.add(backBtn);

        JPanel bodyWrap = new JPanel(new BorderLayout(0, 16));
        bodyWrap.setOpaque(false);

        try (Connection c = DBConnection.getConnection()) {
            PreparedStatement ps = c.prepareStatement(
                "SELECT b.*, " +
                "(SELECT COALESCE(AVG(rating), 0) FROM reviews WHERE book_id=b.book_id) AS avg_rating, " +
                "(SELECT COUNT(*) FROM reviews WHERE book_id=b.book_id) AS rev_count " +
                "FROM books b WHERE b.book_id=?"
            );
            ps.setInt(1, bookId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) return;

            String title = rs.getString("title");
            String author = rs.getString("author");
            String category = rs.getString("category");
            String isbn = rs.getString("isbn");
            String shelf = rs.getString("shelf_code");
            String cover = rs.getString("cover_url");
            int pages = rs.getInt("page_count");
            int year = rs.getInt("publish_year");
            int stock = rs.getInt("stock");
            double avg = rs.getDouble("avg_rating");
            int revCount = rs.getInt("rev_count");

            // ÜST KART: Kapak + Kitap Künyesi + Aksiyon Butonları
            JPanel topCard = createRoundedPanel(new BorderLayout(24, 0));
            topCard.add(createCoverThumb(cover, 150, 220), BorderLayout.WEST);

            JPanel details = new JPanel();
            details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
            details.setOpaque(false);

            String avgStr = revCount > 0
                ? String.format(Locale.US, "★ %.1f / 5 (%d değerlendirme)", avg, revCount)
                : "☆ Henüz değerlendirilmemiş";

            JLabel infoLbl = new JLabel(
                "<html>" +
                "<font size='6' color='#F5F5F7'><b>" + title + "</b></font><br>" +
                "<font size='4' color='#C048A8'>" + author + "</font><br><br>" +
                "<font size='4' color='#FBBF24'><b>" + avgStr + "</b></font><br><br>" +
                "<font color='#D1CBE0'><b>Kategori:</b> " + category + "  •  <b>Sayfa:</b> " + pages + "  •  <b>Yıl:</b> " + year + "</font><br>" +
                "<font color='#A59EBE'><b>ISBN:</b> " + isbn + "  •  <b>Raf:</b> " + shelf + "  •  <b>Stok:</b> " + stock + "</font>" +
                "</html>"
            );
            infoLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 14));
            btnRow.setOpaque(false);
            btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            JButton mainActBtn = createPrimaryBtn(stock > 0 ? "Ödünç Al" : "Rezerve Et");
            mainActBtn.addActionListener(e -> {
                if (stock > 0) borrowBook(bookId); else reserveBook(bookId);
                openBookDetailModal(bookId);
            });

            JButton listBtn = createSecondaryBtn("+ Okuma Listem");
            listBtn.addActionListener(e -> addToReadingList(bookId));

            JButton revBtn = createSecondaryBtn("Yorum Yap");
            revBtn.addActionListener(e -> {
                openReviewModal(bookId, title);
                openBookDetailModal(bookId);
            });

            btnRow.add(mainActBtn);
            btnRow.add(listBtn);
            btnRow.add(revBtn);

            details.add(infoLbl);
            details.add(Box.createVerticalStrut(6));
            details.add(btnRow);
            topCard.add(details, BorderLayout.CENTER);
            bodyWrap.add(topCard, BorderLayout.NORTH);

            // ALT KART: Kitaba Yapılan Tüm Kullanıcı Yorumları
            JPanel revCard = createRoundedPanel(new BorderLayout(0, 12));
            JLabel revTitle = new JLabel("Okuyucu Yorumları (" + revCount + ")");
            revTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
            revTitle.setForeground(TEXT_WHITE);
            revCard.add(revTitle, BorderLayout.NORTH);

            JPanel revList = new JPanel();
            revList.setLayout(new BoxLayout(revList, BoxLayout.Y_AXIS));
            revList.setOpaque(false);

            PreparedStatement pr = c.prepareStatement(
            	    "SELECT r.review_id, r.user_id AS author_id, u.full_name, u.username, u.avatar_path, " +
            	    "r.rating, r.comment, r.created_at, " +
            	    "(SELECT COUNT(*) FROM review_likes rl WHERE rl.review_id = r.review_id) AS like_count, " +
            	    "(SELECT COUNT(*) FROM review_likes rl WHERE rl.review_id = r.review_id AND rl.user_id = ?) AS is_liked " +
            	    "FROM reviews r JOIN users u ON r.user_id = u.user_id " +
            	    "WHERE r.book_id = ? ORDER BY r.created_at DESC"
            	);
            	pr.setInt(1, userId);
            	pr.setInt(2, bookId);
            	ResultSet rsr = pr.executeQuery();
            	boolean hasRev = false;
            	SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy");
            	while (rsr.next()) {
            	    hasRev = true;
            	    Timestamp ts = rsr.getTimestamp("created_at");
            	    String dateStr = (ts != null) ? sdf.format(ts) : "";

            	    revList.add(createReviewCard(
            	        rsr.getInt("review_id"),
            	        rsr.getInt("author_id"),
            	        rsr.getString("full_name"),
            	        rsr.getString("username"),
            	        dateStr,
            	        rsr.getDouble("rating"),
            	        rsr.getString("comment"),
            	        rsr.getString("avatar_path"),
            	        rsr.getInt("like_count"),
            	        rsr.getInt("is_liked") > 0
            	    ));
            	    revList.add(Box.createVerticalStrut(12));
            	}
            	revList.add(Box.createVerticalGlue());
            	revList.add(Box.createVerticalGlue());
            if (!hasRev) revList.add(createEmptyLabel("Bu kitap için henüz yorum yapılmamış. İlk yorumu sen yaz!"));

            JScrollPane revSp = new JScrollPane(revList);
            revSp.setBorder(null);
            revSp.setOpaque(false);
            revSp.getViewport().setOpaque(false);
            revSp.getVerticalScrollBar().setUnitIncrement(16);
            revCard.add(revSp, BorderLayout.CENTER);

            bodyWrap.add(revCard, BorderLayout.CENTER);
        } catch (Exception e) { e.printStackTrace(); }

        root.add(navBar, BorderLayout.NORTH);
        root.add(bodyWrap, BorderLayout.CENTER);

        bookDetailViewPanel.add(root, BorderLayout.CENTER);
        bookDetailViewPanel.revalidate();
        bookDetailViewPanel.repaint();
        cardLayout.show(contentArea, "BOOK_DETAIL");
    }
 // =========================================================================
    // DUYURULAR (UYGULAMA İÇİ TAM SAYFA + KATEGORİ FİLTRELİ)
    // =========================================================================
    private JPanel createAnnouncementsView() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));

        JPanel topBar = createRoundedPanel(new BorderLayout(12, 8));
        JLabel head = new JLabel("<html><font size='5' color='#F5F5F7'><b>Duyurular</b></font><br><font size='3' color='#A59EBE'>Kütüphanemizden güncel duyuru, haber ve gelişmeler</font></html>");

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        filterRow.setOpaque(false);
        String[] cats = {"Tümü", "Etkinlikler", "Çalışma Saatleri", "Genel"};
        annFilterBtns = new JButton[cats.length];

        for (int i = 0; i < cats.length; i++) {
            final int idx = i;
            final String cat = cats[i];
            JButton b = (i == 0) ? createPrimaryBtn(cat) : createSecondaryBtn(cat);
            b.addActionListener(e -> {
                currentAnnFilter = cat;
                for (int j = 0; j < annFilterBtns.length; j++) {
                    boolean active = (j == idx);
                    annFilterBtns[j].setForeground(active ? TEXT_WHITE : TEXT_MUTED);
                    annFilterBtns[j].setBackground(active ? ACCENT_PINK : new Color(42, 32, 72));
                }
                try (Connection c = DBConnection.getConnection()) {
                    loadAnnouncements(c);
                } catch (Exception ex) { ex.printStackTrace(); }
            });
            annFilterBtns[i] = b;
            filterRow.add(b);
        }

        topBar.add(head, BorderLayout.WEST);
        topBar.add(filterRow, BorderLayout.EAST);
        p.add(topBar, BorderLayout.NORTH);

        announcementsListPanel = new JPanel();
        announcementsListPanel.setLayout(new BoxLayout(announcementsListPanel, BoxLayout.Y_AXIS));
        announcementsListPanel.setBackground(BG_DARK);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(BG_DARK);
        wrap.add(announcementsListPanel, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(wrap);
        sp.setBorder(null);
        sp.getViewport().setBackground(BG_DARK);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        p.add(sp, BorderLayout.CENTER);

        return p;
    }

    private void loadAnnouncements(Connection c) throws SQLException {
        if (announcementsListPanel == null) return;
        announcementsListPanel.removeAll();
        boolean hasAny = false;

        String sql = "Tümü".equals(currentAnnFilter)
            ? "SELECT title, content, category, created_at FROM announcements ORDER BY ann_id DESC"
            : "SELECT title, content, category, created_at FROM announcements WHERE category=? ORDER BY ann_id DESC";

        PreparedStatement ps = c.prepareStatement(sql);
        if (!"Tümü".equals(currentAnnFilter)) ps.setString(1, currentAnnFilter);

        ResultSet rs = ps.executeQuery();
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm");
        while (rs.next()) {
            hasAny = true;
            String cat = rs.getString("category");
            String title = rs.getString("title");
            String content = rs.getString("content");
            String date = sdf.format(rs.getTimestamp("created_at"));

            JPanel card = createRoundedPanel(new BorderLayout(0, 8));
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));

            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            JLabel badge = new JLabel(" " + cat.toUpperCase() + " ");
            badge.setOpaque(true);
            badge.setBackground(new Color(52, 34, 88));
            badge.setForeground(ACCENT_PINK);
            badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badge.setBorder(new EmptyBorder(3, 8, 3, 8));

            JLabel dateLbl = new JLabel(date);
            dateLbl.setForeground(TEXT_MUTED);
            dateLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            top.add(badge, BorderLayout.WEST);
            top.add(dateLbl, BorderLayout.EAST);

            JLabel body = new JLabel(
                "<html><font size='4' color='#F5F5F7'><b>" + title + "</b></font><br><br>" +
                "<font color='#D1CBE0'>" + content + "</font></html>"
            );

            card.add(top, BorderLayout.NORTH);
            card.add(body, BorderLayout.CENTER);
            announcementsListPanel.add(card);
            announcementsListPanel.add(Box.createVerticalStrut(12));
        }

        if (!hasAny) announcementsListPanel.add(createEmptyLabel("Bu kategoride henüz duyuru bulunmuyor."));
        announcementsListPanel.revalidate();
        announcementsListPanel.repaint();
    }
 // =========================================================================
    // KİTAP BAĞIŞLA SEKMESİ (MODERN 2 SÜTUNLU + CANLI ÖNİZLEME + BANNER)
    // =========================================================================
    private JPanel createDonateView() {
        JPanel p = new JPanel(new BorderLayout(20, 0));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));

        // SOL: Bağış Formu
        JPanel formCard = createRoundedPanel(new BorderLayout(0, 12));
        formCard.setPreferredSize(new Dimension(470, 0));

        JPanel headerBox = new JPanel();
        headerBox.setLayout(new BoxLayout(headerBox, BoxLayout.Y_AXIS));
        headerBox.setOpaque(false);

        JLabel titleLbl = new JLabel("<html><font size='5' color='#F5F5F7'><b>Kitap Bağışla</b></font><br>" +
            "<font size='3' color='#A59EBE'>Bağışladığınız kitap yönetici onayından sonra kütüphaneye eklenir.</font></html>");
        headerBox.add(titleLbl);
        headerBox.add(Box.createVerticalStrut(10));

        // Sayfa İçi Bildirim (Toast / Banner)
        JLabel bannerLbl = new JLabel("");
        bannerLbl.setOpaque(true);
        bannerLbl.setBackground(new Color(22, 65, 52));
        bannerLbl.setForeground(new Color(74, 222, 128));
        bannerLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        bannerLbl.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(34, 197, 94), 1),
            new EmptyBorder(8, 12, 8, 12)
        ));
        bannerLbl.setVisible(false);
        headerBox.add(bannerLbl);
        formCard.add(headerBox, BorderLayout.NORTH);

        // 2 Sütunlu Form Alanı
        JPanel formBody = new JPanel();
        formBody.setLayout(new BoxLayout(formBody, BoxLayout.Y_AXIS));
        formBody.setOpaque(false);

        JTextField fTitle = createStyledField("");
        JTextField fAuthor = createStyledField("");
        JComboBox<String> fCat = new JComboBox<>(new String[]{"Roman", "Bilim Kurgu", "Felsefe", "Tarih", "Kişisel Gelişim", "Edebiyat", "Psikoloji", "Genel"});
        fCat.setBackground(new Color(24, 19, 46));
        fCat.setForeground(TEXT_WHITE);
        fCat.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JTextField fIsbn = createStyledField("");
        JTextField fPages = createStyledField("250");
        JTextField fYear = createStyledField("2024");
        JTextField fCover = createStyledField("");

        // 2x3 Grid (Kitap Adı/Yazar, Kategori/ISBN, Sayfa/Yıl)
        JPanel grid = new JPanel(new GridLayout(3, 2, 12, 10));
        grid.setOpaque(false);
        grid.add(wrapField("Kitap Adı *", fTitle));
        grid.add(wrapField("Yazar *", fAuthor));
        grid.add(wrapField("Kategori", fCat));
        grid.add(wrapField("ISBN", fIsbn));
        grid.add(wrapField("Sayfa Sayısı", fPages));
        grid.add(wrapField("Basım Yılı", fYear));
        formBody.add(grid);
        formBody.add(Box.createVerticalStrut(12));

        // Kapak URL + Canlı Önizleme Kutusu
        JPanel coverRow = new JPanel(new BorderLayout(12, 0));
        coverRow.setOpaque(false);
        coverRow.add(wrapField("Kapak Görseli URL (Opsiyonel)", fCover), BorderLayout.CENTER);

        JLabel previewLbl = new JLabel("Önizleme", SwingConstants.CENTER);
        previewLbl.setPreferredSize(new Dimension(62, 84));
        previewLbl.setForeground(TEXT_MUTED);
        previewLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        previewLbl.setOpaque(true);
        previewLbl.setBackground(new Color(24, 19, 46));
        previewLbl.setBorder(new LineBorder(CARD_BORDER, 1));
        coverRow.add(previewLbl, BorderLayout.EAST);

        // URL yazıp kutudan çıkınca veya Enter'a basınca kapağı canlı yükle
        Runnable updatePreview = () -> {
            String u = fCover.getText().trim();
            if (u.startsWith("http")) {
                loadImageAsync(u, previewLbl, 60, 82);
            } else {
                previewLbl.setIcon(null);
                previewLbl.setText("Önizleme");
            }
        };
        fCover.addActionListener(e -> updatePreview.run());
        fCover.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusLost(java.awt.event.FocusEvent e) { updatePreview.run(); }
        });

        formBody.add(coverRow);
        formBody.add(Box.createVerticalStrut(12));

        // Bağış Notu (Çok Satırlı)
        JTextArea fNote = new JTextArea(3, 20);
        fNote.setBackground(new Color(24, 19, 46));
        fNote.setForeground(TEXT_WHITE);
        fNote.setCaretColor(TEXT_WHITE);
        fNote.setLineWrap(true);
        fNote.setWrapStyleWord(true);
        fNote.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        fNote.setBorder(new EmptyBorder(6, 10, 6, 10));
        JScrollPane noteSp = new JScrollPane(fNote);
        noteSp.setBorder(new LineBorder(CARD_BORDER, 1));
        formBody.add(wrapField("Bağış Notu (Opsiyonel)", noteSp));

        JScrollPane formSp = new JScrollPane(formBody);
        formSp.setBorder(null);
        formSp.setOpaque(false);
        formSp.getViewport().setOpaque(false);
        formCard.add(formSp, BorderLayout.CENTER);

        JButton submitBtn = createPrimaryBtn("➤  Bağış Talebi Gönder");
        submitBtn.addActionListener(e -> {
            String t = fTitle.getText().trim();
            String a = fAuthor.getText().trim();
            if (t.isEmpty() || a.isEmpty()) {
                showBanner(bannerLbl, "⚠  Kitap adı ve yazar alanları zorunludur.", false);
                return;
            }
            int pages = 0, year = 2024;
            try { pages = Integer.parseInt(fPages.getText().trim()); } catch (Exception ignored) {}
            try { year = Integer.parseInt(fYear.getText().trim()); } catch (Exception ignored) {}

            if (pages < 1 || pages > 5000) {
                showBanner(bannerLbl, "⚠  Sayfa sayısı 1 ile 5000 arasında olmalıdır.", false);
                return;
            }

            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO book_donations (user_id, title, author, category, isbn, page_count, publish_year, cover_url, donor_note) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setInt(1, userId);
                ps.setString(2, t);
                ps.setString(3, a);
                ps.setString(4, String.valueOf(fCat.getSelectedItem()));
                ps.setString(5, fIsbn.getText().trim().isEmpty() ? "-" : fIsbn.getText().trim());
                ps.setInt(6, pages);
                ps.setInt(7, year);
                ps.setString(8, fCover.getText().trim());
                ps.setString(9, fNote.getText().trim());
                ps.executeUpdate();

                showBanner(bannerLbl, "✓  Bağış talebiniz yönetici onayına gönderildi. Teşekkür ederiz!", true);
                fTitle.setText(""); fAuthor.setText(""); fIsbn.setText(""); fCover.setText(""); fNote.setText("");
                previewLbl.setIcon(null); previewLbl.setText("Önizleme");
                refreshAllData();
            } catch (Exception ex) { ex.printStackTrace(); }
        });
        formCard.add(submitBtn, BorderLayout.SOUTH);

        // SAĞ: Zengin Bağış Taleplerim Kartları
        JPanel listCard = createRoundedPanel(new BorderLayout(0, 12));
        JLabel listTitle = new JLabel("Bağış Taleplerim");
        listTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        listTitle.setForeground(TEXT_WHITE);
        listCard.add(listTitle, BorderLayout.NORTH);

        myDonationsListPanel = new JPanel();
        myDonationsListPanel.setLayout(new BoxLayout(myDonationsListPanel, BoxLayout.Y_AXIS));
        myDonationsListPanel.setOpaque(false);

        JScrollPane listSp = new JScrollPane(myDonationsListPanel);
        listSp.setBorder(null);
        listSp.setOpaque(false);
        listSp.getViewport().setOpaque(false);
        listCard.add(listSp, BorderLayout.CENTER);

        p.add(formCard, BorderLayout.WEST);
        p.add(listCard, BorderLayout.CENTER);
        return p;
    }

    private JPanel wrapField(String labelText, JComponent comp) {
        JPanel box = new JPanel(new BorderLayout(0, 4));
        box.setOpaque(false);
        box.add(createFormLabel(labelText), BorderLayout.NORTH);
        box.add(comp, BorderLayout.CENTER);
        return box;
    }
    private JLabel createFormLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT_MUTED);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        return l;
    }
    private JTextField createStyledField(String text) {
        JTextField f = new JTextField(text);
        f.setBackground(new Color(24, 19, 46));
        f.setForeground(TEXT_WHITE);
        f.setCaretColor(TEXT_WHITE);
        f.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(CARD_BORDER, 1),
            new EmptyBorder(6, 10, 6, 10)
        ));
        return f;
    }

    private void showBanner(JLabel banner, String msg, boolean success) {
        banner.setText(msg);
        if (success) {
            banner.setBackground(new Color(22, 65, 52));
            banner.setForeground(new Color(74, 222, 128));
            banner.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(34, 197, 94), 1), new EmptyBorder(8, 12, 8, 12)));
        } else {
            banner.setBackground(new Color(69, 26, 35));
            banner.setForeground(new Color(248, 113, 113));
            banner.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(239, 68, 68), 1), new EmptyBorder(8, 12, 8, 12)));
        }
        banner.setVisible(true);
    }

    private void loadMyDonations(Connection c) throws SQLException {
        if (myDonationsListPanel == null) return;
        myDonationsListPanel.removeAll();
        boolean hasAny = false;

        PreparedStatement ps = c.prepareStatement(
            "SELECT title, author, category, isbn, page_count, cover_url, status, admin_note, created_at " +
            "FROM book_donations WHERE user_id=? ORDER BY donation_id DESC"
        );
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm");

        while (rs.next()) {
            hasAny = true;
            String st = rs.getString("status");
            String note = rs.getString("admin_note");
            Color badgeBg = "Onaylandı".equals(st) ? new Color(22, 65, 52) : ("Reddedildi".equals(st) ? new Color(69, 26, 35) : new Color(66, 48, 22));
            Color badgeFg = "Onaylandı".equals(st) ? new Color(74, 222, 128) : ("Reddedildi".equals(st) ? new Color(248, 113, 113) : new Color(251, 191, 36));

            JPanel item = new JPanel(new BorderLayout(12, 4));
            item.setBackground(new Color(24, 19, 46));
            item.setBorder(BorderFactory.createCompoundBorder(new LineBorder(CARD_BORDER, 1), new EmptyBorder(10, 12, 10, 14)));
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

            JLabel thumb = new JLabel("Kapak", SwingConstants.CENTER);
            thumb.setPreferredSize(new Dimension(48, 68));
            thumb.setForeground(TEXT_MUTED);
            thumb.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            thumb.setOpaque(true);
            thumb.setBackground(CARD_BG);
            thumb.setBorder(new LineBorder(CARD_BORDER, 1));
            loadImageAsync(rs.getString("cover_url"), thumb, 48, 68);

            String noteHtml = (note != null && !note.trim().isEmpty())
                ? "<br><font color='#F87171' size='2'>Yönetici Notu: " + note + "</font>" : "";

            JLabel info = new JLabel(
                "<html><font color='#F5F5F7' size='4'><b>" + rs.getString("title") + "</b></font><br>" +
                "<font color='#C048A8'>" + rs.getString("author") + "</font>  " +
                "<font color='#A59EBE' size='2'>• " + rs.getString("category") + " • " + sdf.format(rs.getTimestamp("created_at")) + "</font><br>" +
                "<font color='#8E86A8' size='2'>ISBN: " + rs.getString("isbn") + " • Sayfa: " + rs.getInt("page_count") + "</font>" +
                noteHtml + "</html>"
            );

            JLabel badge = new JLabel("● " + st);
            badge.setOpaque(true);
            badge.setBackground(badgeBg);
            badge.setForeground(badgeFg);
            badge.setFont(new Font("Segoe UI", Font.BOLD, 12));
            badge.setBorder(new EmptyBorder(4, 10, 4, 10));
            JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 14));
            badgeWrap.setOpaque(false);
            badgeWrap.add(badge);

            item.add(thumb, BorderLayout.WEST);
            item.add(info, BorderLayout.CENTER);
            item.add(badgeWrap, BorderLayout.EAST);
            myDonationsListPanel.add(item);
            myDonationsListPanel.add(Box.createVerticalStrut(10));
        }

        if (!hasAny) myDonationsListPanel.add(createEmptyLabel("Henüz bir kitap bağışı talebiniz bulunmuyor."));
        myDonationsListPanel.revalidate();
        myDonationsListPanel.repaint();
    }
    private Icon createNavIcon(String key) {
        return new Icon() {
            @Override public int getIconWidth() { return 18; }
            @Override public int getIconHeight() { return 18; }
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor("LOGOUT".equals(key) ? new Color(251, 113, 133) : new Color(185, 175, 215));
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.translate(x, y);

                switch (key) {
                    case "DASHBOARD": // 4'lü ızgara
                        g2.drawRoundRect(2, 2, 5, 5, 2, 2); g2.drawRoundRect(10, 2, 5, 5, 2, 2);
                        g2.drawRoundRect(2, 10, 5, 5, 2, 2); g2.drawRoundRect(10, 10, 5, 5, 2, 2);
                        break;
                    case "EXPLORE": // Pusula / arama
                        g2.drawOval(2, 2, 11, 11); g2.drawLine(11, 11, 16, 16);
                        break;
                    case "INVENTORY": case "LOANS": case "READING_LIST": // Kitap
                        g2.drawRoundRect(3, 2, 12, 14, 2, 2); g2.drawLine(6, 2, 6, 16);
                        break;
                    case "OPERATIONS": // Çift yönlü ok
                        g2.drawLine(3, 6, 15, 6); g2.drawLine(12, 3, 15, 6); g2.drawLine(12, 9, 15, 6);
                        g2.drawLine(15, 12, 3, 12); g2.drawLine(6, 9, 3, 12); g2.drawLine(6, 15, 3, 12);
                        break;
                    case "RESERVATIONS": case "HISTORY": // Saat
                        g2.drawOval(2, 2, 14, 14); g2.drawLine(9, 5, 9, 9); g2.drawLine(9, 9, 12, 11);
                        break;
                    case "USERS": case "PROFILE": // Kullanıcı
                        g2.drawOval(6, 2, 6, 6); g2.drawArc(3, 10, 12, 7, 0, 180);
                        break;
                    case "REVIEWS": // Yorum balonu
                        g2.drawRoundRect(2, 3, 14, 10, 4, 4); g2.drawLine(6, 13, 4, 16);
                        break;
                    case "DONATE": case "DONATIONS": // Hediye kutusu
                        g2.drawRect(3, 7, 12, 9); g2.drawRect(2, 4, 14, 3); g2.drawLine(9, 4, 9, 16);
                        break;
                    case "ANNOUNCEMENTS": // Zil / Duyuru
                        g2.drawArc(4, 3, 10, 10, 0, 180); g2.drawLine(4, 8, 3, 13); g2.drawLine(14, 8, 15, 13);
                        g2.drawLine(3, 13, 15, 13); g2.drawLine(8, 15, 10, 15);
                        break;
                    case "SETTINGS": // Ayarlar dişlisi
                        g2.drawOval(5, 5, 8, 8); g2.drawOval(2, 2, 14, 14);
                        break;
                    case "LOGOUT": // Çıkış
                        g2.drawLine(3, 3, 9, 3); g2.drawLine(3, 3, 3, 15); g2.drawLine(3, 15, 9, 15);
                        g2.drawLine(8, 9, 16, 9); g2.drawLine(13, 6, 16, 9); g2.drawLine(13, 12, 16, 9);
                        break;
                    default:
                        g2.drawOval(4, 4, 10, 10);
                }
                g2.dispose();
            }
        };
    }
    private JPanel createReviewCard(int reviewId, int authorId, String fullName, String username,
            String dateStr, double rating, String comment, String photoPath,
            int initialLikes, boolean initialLiked) {
JPanel card = new JPanel(new BorderLayout(16, 0)) {
@Override
protected void paintComponent(Graphics g) {
Graphics2D g2 = (Graphics2D) g.create();
g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
g2.setColor(new Color(26, 21, 50));
g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
g2.setColor(new Color(58, 46, 98));
g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
g2.dispose();
}
};
card.setOpaque(false);
card.setBorder(new EmptyBorder(16, 18, 16, 18));

// 1. SOL: YUVARLAK AVATAR
JPanel avatarWrap = new JPanel(new BorderLayout());
avatarWrap.setOpaque(false);
avatarWrap.add(createCircularAvatar(photoPath, fullName, 46), BorderLayout.NORTH);
card.add(avatarWrap, BorderLayout.WEST);

// 2. SAĞ: ÜST BİLGİLER + BEĞENİ BUTONU + YORUM
JPanel rightBox = new JPanel();
rightBox.setLayout(new BoxLayout(rightBox, BoxLayout.Y_AXIS));
rightBox.setOpaque(false);

JPanel topRow = new JPanel(new BorderLayout());
topRow.setOpaque(false);
topRow.setAlignmentX(Component.LEFT_ALIGNMENT);

JPanel headerLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
headerLeft.setOpaque(false);

JLabel nameLbl = new JLabel(fullName != null ? fullName : "Kullanıcı");
nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 16));
nameLbl.setForeground(new Color(245, 245, 247));

JLabel userLbl = new JLabel("@" + username + "  •  " + (dateStr != null ? dateStr : ""));
userLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
userLbl.setForeground(new Color(165, 158, 190));

JLabel ratingLbl = new JLabel("  ★ " + rating + " / 5  ") {
@Override
protected void paintComponent(Graphics g) {
Graphics2D g2 = (Graphics2D) g.create();
g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
g2.setColor(new Color(66, 54, 20));
g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
g2.dispose();
super.paintComponent(g);
}
};
ratingLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
ratingLbl.setForeground(new Color(250, 204, 21));
ratingLbl.setOpaque(false);

headerLeft.add(nameLbl);
headerLeft.add(userLbl);
headerLeft.add(ratingLbl);

// BEĞENİ BUTONU (Kalp + Sayı)
final boolean[] likedState = { initialLiked };
final int[] likeCountState = { initialLikes };

JButton likeBtn = new JButton() {
@Override
protected void paintComponent(Graphics g) {
Graphics2D g2 = (Graphics2D) g.create();
g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
g2.setColor(likedState[0] ? new Color(88, 24, 52) : new Color(36, 29, 68));
g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
g2.setColor(likedState[0] ? new Color(244, 63, 94) : new Color(76, 62, 122));
g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
g2.dispose();
super.paintComponent(g);
}
};
likeBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
likeBtn.setFocusPainted(false);
likeBtn.setContentAreaFilled(false);
likeBtn.setBorderPainted(false);
likeBtn.setBorder(new EmptyBorder(4, 12, 4, 12));
likeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

Runnable updateLikeUI = () -> {
likeBtn.setText((likedState[0] ? "♥  " : "♡  ") + likeCountState[0]);
likeBtn.setForeground(likedState[0] ? new Color(251, 113, 133) : new Color(185, 178, 210));
likeBtn.repaint();
};
updateLikeUI.run();

likeBtn.addActionListener(e -> {
try (Connection c = DBConnection.getConnection()) {
if (likedState[0]) {
// Beğeniyi geri al
try (PreparedStatement ps = c.prepareStatement("DELETE FROM review_likes WHERE review_id=? AND user_id=?")) {
ps.setInt(1, reviewId);
ps.setInt(2, userId);
ps.executeUpdate();
}
likedState[0] = false;
likeCountState[0] = Math.max(0, likeCountState[0] - 1);
} else {
// Beğeni ekle
try (PreparedStatement ps = c.prepareStatement("INSERT IGNORE INTO review_likes (review_id, user_id) VALUES (?, ?)")) {
ps.setInt(1, reviewId);
ps.setInt(2, userId);
ps.executeUpdate();
}
likedState[0] = true;
likeCountState[0]++;

// Kendi yorumu değilse yorum sahibine bildirim gönder
if (authorId != userId) {
String likerName = "Bir kullanıcı";
try (PreparedStatement pu = c.prepareStatement("SELECT full_name FROM users WHERE user_id=?")) {
    pu.setInt(1, userId);
    ResultSet rsu = pu.executeQuery();
    if (rsu.next()) likerName = rsu.getString("full_name");
}
try (PreparedStatement pn = c.prepareStatement("INSERT INTO notifications (user_id, message) VALUES (?, ?)")) {
    pn.setInt(1, authorId);
    pn.setString(2, likerName + " yaptığın bir kitap yorumunu beğendi!");
    pn.executeUpdate();
}
}
}
updateLikeUI.run();
} catch (Exception ex) {
ex.printStackTrace();
}
});

topRow.add(headerLeft, BorderLayout.WEST);
topRow.add(likeBtn, BorderLayout.EAST);

// YORUM METNİ
JLabel commentLbl = new JLabel("<html><body style='width: 650px;'>" +
(comment != null ? comment.replace("\n", "<br>") : "") + "</body></html>");
commentLbl.setFont(new Font("Segoe UI", Font.PLAIN, 15));
commentLbl.setForeground(new Color(228, 224, 240));
commentLbl.setBorder(new EmptyBorder(8, 8, 0, 0));
commentLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

rightBox.add(topRow);
rightBox.add(commentLbl);
card.add(rightBox, BorderLayout.CENTER);

card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
return card;
}

    private JComponent createCircularAvatar(String photoPath, String fullName, int size) {
        java.awt.image.BufferedImage img = null;
        if (photoPath != null && !photoPath.trim().isEmpty()) {
            try {
                java.io.File f = new java.io.File(photoPath);
                if (f.exists()) {
                    img = javax.imageio.ImageIO.read(f);
                }
            } catch (Exception ignored) {}
        }
        final java.awt.image.BufferedImage finalImg = img;
        final String initial = (fullName != null && !fullName.trim().isEmpty())
                ? fullName.trim().substring(0, 1).toUpperCase() : "?";

        JPanel avatar = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                Shape oldClip = g2.getClip();
                java.awt.geom.Ellipse2D.Double circle = new java.awt.geom.Ellipse2D.Double(1, 1, size - 2, size - 2);
                g2.clip(circle);

                if (finalImg != null) {
                    g2.drawImage(finalImg, 1, 1, size - 2, size - 2, null);
                } else {
                    g2.setPaint(new GradientPaint(0, 0, new Color(147, 51, 234), size, size, new Color(217, 70, 239)));
                    g2.fillRect(0, 0, size, size);
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, size / 2));
                    FontMetrics fm = g2.getFontMetrics();
                    int x = (size - fm.stringWidth(initial)) / 2;
                    int y = (size - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(initial, x, y);
                }

                // Orijinal kaydırma sınırını bozmadan çerçeveyi çiz
                g2.setClip(oldClip);
                g2.setColor(new Color(147, 51, 234));
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(circle);
                g2.dispose();
            }
        };
        avatar.setOpaque(false);
        avatar.setPreferredSize(new Dimension(size, size));
        avatar.setMinimumSize(new Dimension(size, size));
        avatar.setMaximumSize(new Dimension(size, size));
        return avatar;
    }
    private void updateNotifBadge() {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM notifications WHERE user_id=? AND is_read=0")) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int cnt = rs.getInt(1);
                bellBadgeBtn.setText("Bildirim (" + cnt + ")");
                bellBadgeBtn.setForeground(cnt > 0 ? new Color(250, 204, 21) : TEXT_WHITE);
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    private void openNotificationsPopup() {
        StringBuilder sb = new StringBuilder();
        try (Connection c = DBConnection.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT message, created_at, is_read FROM notifications WHERE user_id=? ORDER BY created_at DESC LIMIT 15")) {
                ps.setInt(1, userId);
                ResultSet rs = ps.executeQuery();
                SimpleDateFormat sdf = new SimpleDateFormat("dd.MM HH:mm");
                while (rs.next()) {
                    String prefix = rs.getInt("is_read") == 0 ? "● [YENİ] " : "• ";
                    sb.append(prefix).append(rs.getString("message"))
                      .append("  (").append(sdf.format(rs.getTimestamp("created_at"))).append(")\n\n");
                }
            }
            try (PreparedStatement upd = c.prepareStatement("UPDATE notifications SET is_read=1 WHERE user_id=?")) {
                upd.setInt(1, userId);
                upd.executeUpdate();
            }
        } catch (Exception ex) { ex.printStackTrace(); }

        if (sb.length() == 0) sb.append("Henüz yeni bir bildiriminiz yok.");
        JOptionPane.showMessageDialog(this, sb.toString(), "Bildirimlerim", JOptionPane.INFORMATION_MESSAGE);
        updateNotifBadge();
    }
    }