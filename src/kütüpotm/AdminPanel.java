package kütüpotm;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.text.SimpleDateFormat;

public class AdminPanel extends JFrame {
    // Kullanıcı Paneli ile Birebir Aynı Dark Mode Paleti
    private static final Color BG_DARK = new Color(19, 15, 38);        // #130F26
    private static final Color SIDEBAR_BG = new Color(24, 18, 46);
    private static final Color CARD_BG = new Color(30, 24, 56);        // #1E1838
    private static final Color CARD_BORDER = new Color(68, 52, 112);
    private static final Color ACCENT_PINK = new Color(192, 72, 168);  // #C048A8
    private static final Color ACCENT_PURPLE = new Color(157, 59, 224);// #9D3BE0
    private static final Color TEXT_WHITE = new Color(245, 245, 247);
    private static final Color TEXT_MUTED = new Color(165, 158, 190);

    private final String adminUsername;
    private final String adminFullName;
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(contentLayout);
    private JButton[] sidebarBtns;

    // Dashboard bileşenleri
    private JLabel kpiTotalBooks, kpiTotalUsers, kpiActiveLoans, kpiOverdueLoans;
    private DefaultTableModel recentLoansModel, topBooksModel, topUsersModel;
    private DefaultTableModel donationsModel;
    private JLabel donPendingLbl, donApprovedLbl, donRejectedLbl;

    // Diğer modül tabloları
    private DefaultTableModel booksModel, copiesModel, opsLoansModel, resModel, usersModel, reviewsModel, annModel, auditModel;
    private JTextField sMaxDays, sMaxBooks, sDailyPenalty;

    public AdminPanel(String adminUsername, String adminFullName) {
        this.adminUsername = adminUsername;
        this.adminFullName = adminFullName;

        setTitle("THAT'S THE BOOK, TAKE A LOOK • Yönetici Paneli");
        setSize(1360, 820);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_DARK);

        add(createTopBar(), BorderLayout.NORTH);
        add(createSidebar(), BorderLayout.WEST);

        contentArea.setBackground(BG_DARK);
        contentArea.add(createDashboardView(), "DASHBOARD");
        contentArea.add(createInventoryView(), "INVENTORY");
        contentArea.add(createOperationsView(), "OPERATIONS");
        contentArea.add(createReservationsView(), "RESERVATIONS");
        contentArea.add(createUsersView(), "USERS");
        contentArea.add(createReviewsView(), "REVIEWS");
        contentArea.add(createDonationsView(), "DONATIONS");
        contentArea.add(createSettingsAndLogsView(), "SETTINGS");
        contentArea.add(new StudyAreaPanel(0, true), "STUDY");

        add(contentArea, BorderLayout.CENTER);
        refreshAll();
        setVisible(true);
    }

    // ÜST BAR (HEADER) - Kullanıcı Paneli ile Aynı Stil
    private JPanel createTopBar() {
        JPanel top = new JPanel(new BorderLayout(16, 0));
        top.setBackground(new Color(22, 16, 44));
        top.setPreferredSize(new Dimension(0, 64));
        top.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER),
            new EmptyBorder(0, 24, 0, 24)
        ));

        JLabel title = new JLabel("<html><font color='#F5F5F7' size='5'><b>Kütüphane Otomasyonu</b></font> <font color='#C048A8' size='4'>• Yönetici Paneli</font></html>");
        top.add(title, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        right.setOpaque(false);

        String initials = adminFullName.length() >= 2 ? adminFullName.substring(0, 2).toUpperCase() : "AD";
        JLabel avatar = new JLabel(initials, SwingConstants.CENTER);
        avatar.setOpaque(true);
        avatar.setBackground(ACCENT_PURPLE);
        avatar.setForeground(TEXT_WHITE);
        avatar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        avatar.setPreferredSize(new Dimension(36, 36));

        JLabel adminLbl = new JLabel("<html><font color='#F5F5F7'><b>" + adminFullName + "</b></font><br><font size='2' color='#A59EBE'>Sistem Yöneticisi</font></html>");

        right.add(avatar);
        right.add(adminLbl);
        top.add(right, BorderLayout.EAST);
        return top;
    }

    // SOL MENÜ (SIDEBAR) - Logo + Aynı Menü Tasarımı
    private JPanel createSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setPreferredSize(new Dimension(245, 0));
        side.setBackground(SIDEBAR_BG);
        side.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, CARD_BORDER));

        JPanel logoBox = new JPanel(new BorderLayout());
        logoBox.setBackground(new Color(32, 22, 58));
        logoBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER),
            new EmptyBorder(16, 14, 16, 14)
        ));
        JLabel logo = new JLabel("<html><div style='text-align:center;'><font color='#C048A8' size='3'><b>THAT'S THE BOOK,</b></font><br><font color='#F5F5F7' size='3'><b>TAKE A LOOK</b></font></div></html>", SwingConstants.CENTER);
        logoBox.add(logo, BorderLayout.CENTER);
        side.add(logoBox, BorderLayout.NORTH);

        JPanel menuList = new JPanel();
        menuList.setLayout(new BoxLayout(menuList, BoxLayout.Y_AXIS));
        menuList.setBackground(SIDEBAR_BG);
        menuList.setBorder(new EmptyBorder(16, 12, 16, 12));

        String[] names = {
                "Genel Bakış (Dashboard)",
                "Kitap & Kopya Yönetimi",
                "Ödünç, İade & Ceza",
                "Rezervasyon Kuyruğu",
                "Üye & Yetki Yönetimi",
                "Yorum Yönetimi",
                "Kitap Bağışları",
                "Çalışma Alanı",
                "Duyuru, Ayarlar & Log"
            };
            String[] keys = {
                "DASHBOARD", "INVENTORY", "OPERATIONS", "RESERVATIONS",
                "USERS", "REVIEWS", "DONATIONS", "STUDY", "SETTINGS"
            };
            sidebarBtns = new JButton[names.length];

        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            JButton btn = createSidebarBtn(names[i], i == 0);
            btn.setIcon(createNavIcon(keys[i]));
            btn.setIconTextGap(10);
            btn.addActionListener(e -> {
                contentLayout.show(contentArea, keys[idx]);
                styleSidebarActive(idx);
                refreshAll();
            });
            sidebarBtns[i] = btn;
            menuList.add(btn);
            menuList.add(Box.createVerticalStrut(6));
        }

        JButton logoutBtn = createSidebarBtn("Çıkış Yap", false);
        logoutBtn.setForeground(new Color(251, 113, 133));
        logoutBtn.addActionListener(e -> {
            dispose();
            new LibraryApp();
        });

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(SIDEBAR_BG);
        bottom.setBorder(new EmptyBorder(10, 12, 18, 12));
        bottom.add(logoutBtn, BorderLayout.CENTER);

        side.add(menuList, BorderLayout.CENTER);
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

 // =========================================================================
    // 1. GENEL BAKIŞ (DASHBOARD) - MODERN TASARIM
    // =========================================================================
    private JPanel createDashboardView() {
        JPanel p = new JPanel(new BorderLayout(14, 16));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));

        // 1. ÜST ALAN: BAŞLIK + 4 MODERN KPI KARTI
        JPanel topWrap = new JPanel(new BorderLayout(0, 14));
        topWrap.setOpaque(false);
        topWrap.add(createSectionHeader("Genel Bakış (Dashboard)", "Kütüphane istatistikleri ve anlık sistem özeti"), BorderLayout.NORTH);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.setPreferredSize(new Dimension(0, 105));

        kpiTotalBooks = new JLabel("0");
        kpiTotalUsers = new JLabel("0");
        kpiActiveLoans = new JLabel("0");
        kpiOverdueLoans = new JLabel("0");

        kpiGrid.add(createDonationKpiCard("Toplam Kitap", kpiTotalBooks, "Katalogdaki kayıtlı kitap", ACCENT_PURPLE));
        kpiGrid.add(createDonationKpiCard("Kayıtlı Üye", kpiTotalUsers, "Aktif sistem kullanıcıları", new Color(96, 165, 250)));
        kpiGrid.add(createDonationKpiCard("Aktif Ödünç", kpiActiveLoans, "Üyelerde bulunan kitaplar", new Color(74, 222, 128)));
        kpiGrid.add(createDonationKpiCard("Geciken İade", kpiOverdueLoans, "Teslim tarihi geçenler", new Color(248, 113, 113)));

        topWrap.add(kpiGrid, BorderLayout.CENTER);

        // 2. ORTA & ALT ALAN: MODERN TABLOLAR
        JPanel centerWrap = new JPanel(new GridLayout(2, 1, 0, 16));
        centerWrap.setOpaque(false);

        // Üst Tablo: Son Ödünç İşlemleri
        JPanel recentCard = createRoundedPanel(new BorderLayout(0, 10));
        recentCard.add(createSectionHeader("Son Ödünç İşlemleri", "Sistemde gerçekleştirilen en güncel ödünç kayıtları"), BorderLayout.NORTH);

        recentLoansModel = new DefaultTableModel(new String[]{"Üye", "Kitap", "Ödünç Tarihi", "Son Teslim", "Durum"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable recentTable = createModernTable(recentLoansModel, 4); // 4. sütun: Durum rozeti
        recentTable.setRowHeight(36);
        JScrollPane recentSp = new JScrollPane(recentTable);
        recentSp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        recentSp.getViewport().setBackground(CARD_BG);
        recentCard.add(recentSp, BorderLayout.CENTER);

        // Alt İkili: Popüler Kitaplar & En Aktif Üyeler
        JPanel bottomGrid = new JPanel(new GridLayout(1, 2, 16, 0));
        bottomGrid.setOpaque(false);

        JPanel topBooksCard = createRoundedPanel(new BorderLayout(0, 10));
        topBooksCard.add(createSectionHeader("En Popüler Kitaplar", "En çok ödünç alınan eserler"), BorderLayout.NORTH);
        topBooksModel = new DefaultTableModel(new String[]{"Kitap Adı", "Yazar", "Ödünç Sayısı"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable topBooksTable = createModernTable(topBooksModel, -1);
        topBooksTable.setRowHeight(34);
        JScrollPane booksSp = new JScrollPane(topBooksTable);
        booksSp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        booksSp.getViewport().setBackground(CARD_BG);
        topBooksCard.add(booksSp, BorderLayout.CENTER);

        JPanel topUsersCard = createRoundedPanel(new BorderLayout(0, 10));
        topUsersCard.add(createSectionHeader("En Aktif Okuyucular", "En fazla kitap ödünç alan üyeler"), BorderLayout.NORTH);
        topUsersModel = new DefaultTableModel(new String[]{"Üye Adı", "Kullanıcı Adı", "Toplam Ödünç"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable topUsersTable = createModernTable(topUsersModel, -1);
        topUsersTable.setRowHeight(34);
        JScrollPane usersSp = new JScrollPane(topUsersTable);
        usersSp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        usersSp.getViewport().setBackground(CARD_BG);
        topUsersCard.add(usersSp, BorderLayout.CENTER);

        bottomGrid.add(topBooksCard);
        bottomGrid.add(topUsersCard);

        centerWrap.add(recentCard);
        centerWrap.add(bottomGrid);

        p.add(topWrap, BorderLayout.NORTH);
        p.add(centerWrap, BorderLayout.CENTER);
        return p;
    }

 // =========================================================================
    // 2. KİTAP & KOPYA YÖNETİMİ (MODERN TASARIM)
    // =========================================================================
    private JPanel createInventoryView() {
        JPanel p = new JPanel(new BorderLayout(14, 16));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));

        // 1. ÜST KART: YENİ KİTAP EKLE (2x4 DÜZEN)
        JPanel addCard = createRoundedPanel(new BorderLayout(0, 14));
        addCard.add(createSectionHeader("Yeni Kitap Ekle", "Kütüphaneye yeni kitap kaydı ve detaylarını ekleyin"), BorderLayout.NORTH);

        JTextField fTitle = styledField("");
        JTextField fAuthor = styledField("");
        JComboBox<String> fCat = new JComboBox<>(new String[]{"Dünya Klasikleri", "Roman", "Bilim Kurgu", "Felsefe", "Tarih", "Edebiyat", "Psikoloji", "Genel"});
        fCat.setBackground(new Color(24, 19, 46));
        fCat.setForeground(TEXT_WHITE);
        fCat.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JTextField fShelf = styledField("A-Blok / Raf-1");
        JTextField fIsbn = styledField("");
        JTextField fYear = styledField("2024");
        JTextField fPages = styledField("200");
        JTextField fStock = styledField("3");
        JButton addBookBtn = createPrimaryBtn("+  Kitap Ekle");

        JPanel formGrid = new JPanel(new GridLayout(2, 4, 12, 10));
        formGrid.setOpaque(false);
        formGrid.add(wrapInput("Kitap Adı", fTitle));
        formGrid.add(wrapInput("Yazar", fAuthor));
        formGrid.add(wrapInput("Kategori", fCat));
        formGrid.add(wrapInput("Raf Konumu", fShelf));
        formGrid.add(wrapInput("ISBN", fIsbn));
        formGrid.add(wrapInput("Yayın Yılı", fYear));
        formGrid.add(wrapInput("Sayfa Sayısı", fPages));

        // Son hücrede Stok + Kitap Ekle butonu yan yana
        JPanel stockAndBtn = new JPanel(new BorderLayout(8, 0));
        stockAndBtn.setOpaque(false);
        stockAndBtn.add(fStock, BorderLayout.CENTER);
        stockAndBtn.add(addBookBtn, BorderLayout.EAST);
        formGrid.add(wrapInput("Stok", stockAndBtn));

        addCard.add(formGrid, BorderLayout.CENTER);

        addBookBtn.addActionListener(e -> {
            String t = fTitle.getText().trim(), a = fAuthor.getText().trim();
            if (t.isEmpty() || a.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Kitap adı ve yazar zorunludur.");
                return;
            }
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO books (title, author, category, isbn, page_count, publish_year, shelf_code, stock, popularity) VALUES (?,?,?,?,?,?,?,?,1)")) {
                ps.setString(1, t);
                ps.setString(2, a);
                ps.setString(3, String.valueOf(fCat.getSelectedItem()));
                ps.setString(4, fIsbn.getText().trim().isEmpty() ? "-" : fIsbn.getText().trim());
                ps.setInt(5, Integer.parseInt(fPages.getText().trim()));
                ps.setInt(6, Integer.parseInt(fYear.getText().trim()));
                ps.setString(7, fShelf.getText().trim());
                ps.setInt(8, Integer.parseInt(fStock.getText().trim()));
                ps.executeUpdate();
                logAction("KITAP_EKLE", "Yeni kitap eklendi: " + t);
                JOptionPane.showMessageDialog(this, "Kitap başarıyla eklendi!");
                fTitle.setText(""); fAuthor.setText(""); fIsbn.setText("");
                refreshAll();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Hata: Sayısal alanları kontrol edin.\n" + ex.getMessage());
            }
        });

        // 2. ALT ALAN: SOLDA KATALOG, SAĞDA KOPYA YÖNETİMİ
        JPanel bottomGrid = new JPanel(new GridLayout(1, 2, 16, 0));
        bottomGrid.setOpaque(false);

        // SOL KART: Katalog Envanteri
        JPanel booksCard = createRoundedPanel(new BorderLayout(0, 10));
        JPanel booksTop = new JPanel(new BorderLayout(0, 8));
        booksTop.setOpaque(false);
        booksTop.add(createSectionHeader("Katalog Envanteri", "Tüm kitaplarda arayın veya kopya eklemek için tıklayın"), BorderLayout.NORTH);

        JPanel searchRow = new JPanel(new BorderLayout(8, 0));
        searchRow.setOpaque(false);
        JTextField catalogSearchField = styledField("");
        catalogSearchField.setToolTipText("Kitap adı, yazar, ISBN veya ID yazın...");
        JButton catalogSearchBtn = createPrimaryBtn("Ara");
        catalogSearchBtn.setPreferredSize(new Dimension(80, 34));

        Runnable doSearch = () -> searchCatalogBooks(catalogSearchField.getText().trim());
        catalogSearchBtn.addActionListener(e -> doSearch.run());
        catalogSearchField.addActionListener(e -> doSearch.run()); // Enter'a basınca da arar

        searchRow.add(catalogSearchField, BorderLayout.CENTER);
        searchRow.add(catalogSearchBtn, BorderLayout.EAST);
        booksTop.add(searchRow, BorderLayout.SOUTH);

        booksCard.add(booksTop, BorderLayout.NORTH);

        booksModel = new DefaultTableModel(new String[]{"ID", "Kitap", "Yazar", "ISBN", "Raf", "Stok"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable booksTable = createModernTable(booksModel, -1);
        booksTable.getColumnModel().getColumn(0).setMaxWidth(65);
        booksTable.getColumnModel().getColumn(5).setMaxWidth(55);

        JScrollPane booksSp = new JScrollPane(booksTable);
        booksSp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        booksSp.getViewport().setBackground(CARD_BG);
        booksCard.add(booksSp, BorderLayout.CENTER);
        JButton delBookBtn = new JButton("Seçili Kitabı Sil");
        delBookBtn.setBackground(new Color(220, 38, 38));
        delBookBtn.setForeground(Color.WHITE);
        delBookBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        delBookBtn.setFocusPainted(false);
        delBookBtn.setBorder(new EmptyBorder(8, 16, 8, 16));
        delBookBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        delBookBtn.addActionListener(e -> {
            int row = booksTable.getSelectedRow(); // Tablo değişken adın farklıysa düzelt
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Lütfen silmek istediğiniz kitabı tablodan seçin.");
                return;
            }

            int bookId = Integer.parseInt(booksTable.getValueAt(row, 0).toString());
            String bookTitle = booksTable.getValueAt(row, 1).toString();

            int ok = JOptionPane.showConfirmDialog(this,
                "\"" + bookTitle + "\" (ID: " + bookId + ") kitabını silmek istediğinize emin misiniz?",
                "Kitap Sil", JOptionPane.YES_NO_OPTION);
            if (ok != JOptionPane.YES_OPTION) return;

            try (Connection c = DBConnection.getConnection()) {
                // Bağlı kayıtlar varsa Foreign Key hatası vermemesi için önce onları temizler
                String[] childQueries = {
                    "DELETE FROM book_copies WHERE book_id = ?",
                    "DELETE FROM reservations WHERE book_id = ?",
                    "DELETE FROM reviews WHERE book_id = ?",
                    "DELETE FROM loans WHERE book_id = ?"
                };
                for (String q : childQueries) {
                    try (PreparedStatement ps = c.prepareStatement(q)) {
                        ps.setInt(1, bookId);
                        ps.executeUpdate();
                    } catch (SQLException ignored) {}
                }

                try (PreparedStatement ps = c.prepareStatement("DELETE FROM books WHERE book_id = ?")) {
                    ps.setInt(1, bookId);
                    ps.executeUpdate();
                }

                logAction("KİTAP SİL", "Kitap silindi: " + bookTitle + " (ID: " + bookId + ")");
                JOptionPane.showMessageDialog(this, "Kitap başarıyla silindi!");
                refreshAll();
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Silme hatası: " + ex.getMessage());
            }
        });

        JPanel bookFoot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bookFoot.setOpaque(false);
        bookFoot.add(delBookBtn);
        booksCard.add(bookFoot, BorderLayout.SOUTH);

        // SAĞ KART: Kopya Yönetimi
        JPanel copiesCard = createRoundedPanel(new BorderLayout(0, 12));
        JPanel copyTop = new JPanel(new BorderLayout(0, 10));
        copyTop.setOpaque(false);
        copyTop.add(createSectionHeader("Kopya Yönetimi", "Fiziksel kopya barkodlarını ve durumlarını yönetin"), BorderLayout.NORTH);

        JTextField cBookId = styledField("");
        JTextField cBarcode = styledField("BRK-1001");
        JComboBox<String> cStatus = new JComboBox<>(new String[]{"Müsait", "Ödünçte", "Bakımda"});
        cStatus.setBackground(new Color(24, 19, 46));
        cStatus.setForeground(TEXT_WHITE);
        cStatus.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JButton addCopyBtn = createPrimaryBtn("+  Kopya Ekle");

        JPanel copyForm = new JPanel(new GridLayout(1, 4, 8, 0));
        copyForm.setOpaque(false);
        copyForm.add(wrapInput("Kitap ID", cBookId));
        copyForm.add(wrapInput("Barkod", cBarcode));
        copyForm.add(wrapInput("Durum", cStatus));
        copyForm.add(wrapInput(" ", addCopyBtn));
        copyTop.add(copyForm, BorderLayout.CENTER);
        copiesCard.add(copyTop, BorderLayout.NORTH);

        copiesModel = new DefaultTableModel(new String[]{"Kopya ID", "Kitap ID", "Barkod", "Durum"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable copiesTable = createModernTable(copiesModel, 3); // 3. sütun: Renkli durum rozeti
        JScrollPane copiesSp = new JScrollPane(copiesTable);
        copiesSp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        copiesSp.getViewport().setBackground(CARD_BG);
        copiesCard.add(copiesSp, BorderLayout.CENTER);

        // Katalogdan kitap seçince sağdaki Kitap ID otomatik dolsun
        booksTable.getSelectionModel().addListSelectionListener(e -> {
            int row = booksTable.getSelectedRow();
            if (row >= 0) cBookId.setText(String.valueOf(booksModel.getValueAt(row, 0)));
        });

        addCopyBtn.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO book_copies (book_id, barcode, status) VALUES (?,?,?)")) {
                ps.setInt(1, Integer.parseInt(cBookId.getText().trim()));
                ps.setString(2, cBarcode.getText().trim());
                ps.setString(3, String.valueOf(cStatus.getSelectedItem()));
                ps.executeUpdate();
                logAction("KOPYA_EKLE", "Kitap #" + cBookId.getText().trim() + " için kopya eklendi.");
                JOptionPane.showMessageDialog(this, "Kopya eklendi!");
                refreshAll();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Geçerli Kitap ID ve benzersiz barkod girin.");
            }
        });

        bottomGrid.add(booksCard);
        bottomGrid.add(copiesCard);

        p.add(addCard, BorderLayout.NORTH);
        p.add(bottomGrid, BorderLayout.CENTER);
        return p;
    }

    // 3. ÖDÜNÇ, İADE VE CEZA YÖNETİMİ
    private JPanel createOperationsView() {
    	JPanel p = new JPanel(new BorderLayout(14, 16));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));
    	// ÜST ALAN: 2 YAN YANA MODERN KART
        JPanel topGrid = new JPanel(new GridLayout(1, 2, 16, 0));
        topGrid.setOpaque(false);

        JTextField uIdField = styledField("");
        JTextField bIdField = styledField("");
        JTextField loanIdField = styledField("");

        JButton giveBtn = createPrimaryBtn("Kural Kontrollü Ödünç Ver");
        JButton retBtn = createPrimaryBtn("İade Al & Ceza Hesapla");
        JButton forgiveBtn = createSecondaryBtn("Üye Cezasını Sıfırla");

        // SOL KART: Yeni Ödünç İşlemi
        JPanel loanCard = createRoundedPanel(new BorderLayout(0, 12));
        loanCard.add(createSectionHeader("Yeni Ödünç İşlemi", "Kullanıcıya kitap ödünç verme formu"), BorderLayout.NORTH);

        JPanel loanInputs = new JPanel(new GridLayout(1, 2, 12, 0));
        loanInputs.setOpaque(false);
        loanInputs.add(wrapInput("Üye ID", uIdField));
        loanInputs.add(wrapInput("Kitap ID", bIdField));
        loanCard.add(loanInputs, BorderLayout.CENTER);
        loanCard.add(giveBtn, BorderLayout.SOUTH);

        // SAĞ KART: İade & Ceza İşlemleri
        JPanel returnCard = createRoundedPanel(new BorderLayout(0, 12));
        returnCard.add(createSectionHeader("İade & Ceza İşlemleri", "Kitap iade alma ve üye cezalarını yönetme"), BorderLayout.NORTH);
        returnCard.add(wrapInput("İade Loan ID", loanIdField), BorderLayout.CENTER);

        JPanel retBtns = new JPanel(new GridLayout(1, 2, 10, 0));
        retBtns.setOpaque(false);
        retBtns.add(retBtn);
        retBtns.add(forgiveBtn);
        returnCard.add(retBtns, BorderLayout.SOUTH);

        topGrid.add(loanCard);
        topGrid.add(returnCard);

        giveBtn.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection()) {
                int uid = Integer.parseInt(uIdField.getText().trim());
                int bid = Integer.parseInt(bIdField.getText().trim());
                int maxBooks = getSettingInt(c, "max_books_per_user", 3);
                int maxDays = getSettingInt(c, "max_loan_days", 15);

                PreparedStatement pu = c.prepareStatement("SELECT status, unpaid_penalty FROM users WHERE user_id=?");
                pu.setInt(1, uid); ResultSet rsu = pu.executeQuery();
                if (!rsu.next()) { JOptionPane.showMessageDialog(this, "Üye bulunamadı!"); return; }
                if (!"ACTIVE".equals(rsu.getString("status"))) { JOptionPane.showMessageDialog(this, "Üye hesabı askıya alınmış!"); return; }
                if (rsu.getInt("unpaid_penalty") > 0) { JOptionPane.showMessageDialog(this, "Üyenin ödenmemiş " + rsu.getInt("unpaid_penalty") + " TL cezası var!"); return; }

                PreparedStatement pl = c.prepareStatement("SELECT COUNT(*), SUM(CASE WHEN due_date < CURDATE() THEN 1 ELSE 0 END) FROM loans WHERE user_id=? AND return_date IS NULL");
                pl.setInt(1, uid); ResultSet rsl = pl.executeQuery();
                if (rsl.next()) {
                    if (rsl.getInt(1) >= maxBooks) { JOptionPane.showMessageDialog(this, "Üye maksimum kitap limitine (" + maxBooks + ") ulaşmış!"); return; }
                    if (rsl.getInt(2) > 0) { JOptionPane.showMessageDialog(this, "Üyenin teslim tarihi geçmiş kitabı var!"); return; }
                }

                PreparedStatement pr = c.prepareStatement("SELECT user_id FROM reservations WHERE book_id=? AND status='WAITING' ORDER BY created_at ASC LIMIT 1");
                pr.setInt(1, bid); ResultSet rsr = pr.executeQuery();
                if (rsr.next() && rsr.getInt("user_id") != uid) {
                    JOptionPane.showMessageDialog(this, "Bu kitap #" + rsr.getInt("user_id") + " numaralı üye için rezerve edilmiş!");
                    return;
                }

                PreparedStatement ins = c.prepareStatement("INSERT INTO loans (user_id, book_id, borrow_date, due_date) VALUES (?,?,?,?)");
                ins.setInt(1, uid); ins.setInt(2, bid);
                ins.setDate(3, Date.valueOf(LocalDate.now()));
                ins.setDate(4, Date.valueOf(LocalDate.now().plusDays(maxDays)));
                ins.executeUpdate();
                c.prepareStatement("UPDATE books SET stock = GREATEST(stock - 1, 0), popularity = popularity + 1 WHERE book_id = " + bid).executeUpdate();

                logAction("ODUNC_VER", "Üye #" + uid + " -> Kitap #" + bid);
                JOptionPane.showMessageDialog(this, "Kitap " + maxDays + " günlüğüne ödünç verildi.");
                refreshAll();
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage()); }
        });

        retBtn.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection()) {
                int lid = Integer.parseInt(loanIdField.getText().trim());
                PreparedStatement ps = c.prepareStatement("SELECT user_id, book_id, due_date FROM loans WHERE loan_id=? AND return_date IS NULL");
                ps.setInt(1, lid); ResultSet rs = ps.executeQuery();
                if (!rs.next()) { JOptionPane.showMessageDialog(this, "Aktif ödünç kaydı bulunamadı."); return; }

                int uid = rs.getInt("user_id");
                int bid = rs.getInt("book_id");
                LocalDate due = rs.getDate("due_date").toLocalDate();
                long lateDays = Math.max(0, ChronoUnit.DAYS.between(due, LocalDate.now()));
                int dailyPenalty = getSettingInt(c, "daily_penalty", 5);
                long penalty = lateDays * dailyPenalty;

                PreparedStatement upd = c.prepareStatement("UPDATE loans SET return_date=? WHERE loan_id=?");
                upd.setDate(1, Date.valueOf(LocalDate.now())); upd.setInt(2, lid); upd.executeUpdate();
                c.prepareStatement("UPDATE books SET stock = stock + 1 WHERE book_id = " + bid).executeUpdate();
                if (penalty > 0) c.prepareStatement("UPDATE users SET unpaid_penalty = unpaid_penalty + " + penalty + " WHERE user_id = " + uid).executeUpdate();

                String resAlert = "";
                PreparedStatement pr = c.prepareStatement("SELECT user_id FROM reservations WHERE book_id=? AND status='WAITING' ORDER BY created_at ASC LIMIT 1");
                pr.setInt(1, bid); ResultSet rsr = pr.executeQuery();
                if (rsr.next()) resAlert = "\n\nDİKKAT: Bu kitap #" + rsr.getInt("user_id") + " numaralı üye için REZERVE edilmiştir, rafa kaldırmayın!";

                logAction("IADE_AL", "Loan #" + lid + " iade alındı. Ceza: " + penalty + " TL");
                JOptionPane.showMessageDialog(this, "İade alındı. Gecikme cezası: " + penalty + " TL" + resAlert);
                refreshAll();
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Hata: " + ex.getMessage()); }
        });

        forgiveBtn.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection()) {
                int uid = Integer.parseInt(uIdField.getText().trim());
                c.prepareStatement("UPDATE users SET unpaid_penalty = 0 WHERE user_id = " + uid).executeUpdate();
                logAction("CEZA_SIFIRLA", "Üye #" + uid + " cezası sıfırlandı.");
                JOptionPane.showMessageDialog(this, "Üyenin ceza bakiyesi sıfırlandı.");
                refreshAll();
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Geçerli Üye ID girin."); }
        });

        p.add(topGrid, BorderLayout.NORTH);
        opsLoansModel = new DefaultTableModel(new String[]{"Loan ID", "Üye ID", "Üye", "Kitap ID", "Kitap", "Son Teslim", "Durum"}, 0);
        JPanel tableCard = createRoundedPanel(new BorderLayout(0, 10));
        tableCard.add(createSectionHeader("Aktif Ödünç Kayıtları", "Şu an üyelerde bulunan kitaplar"), BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(createModernTable(opsLoansModel, 6));
        sp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        sp.getViewport().setBackground(CARD_BG);
        tableCard.add(sp, BorderLayout.CENTER);
        p.add(tableCard, BorderLayout.CENTER);
        return p;
    }

    // 4. REZERVASYON KUYRUĞU
 // =========================================================================
    // 4. REZERVASYON KUYRUĞU (MODERN TASARIM)
    // =========================================================================
    private JPanel createReservationsView() {
        JPanel p = new JPanel(new BorderLayout(14, 16));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));

        // 1. ÜST ALAN: BAŞLIK + 2 ÖZET KARTI
        JPanel topWrap = new JPanel(new BorderLayout(0, 14));
        topWrap.setOpaque(false);
        topWrap.add(createSectionHeader("Rezervasyon Kuyruğu", "Bekleyen kitap rezervasyon taleplerini inceleyin ve takip edin"), BorderLayout.NORTH);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 2, 16, 0));
        kpiGrid.setOpaque(false);

        JLabel resCountLbl = new JLabel("0");
        JLabel queueStatusLbl = new JLabel("Normal");
        kpiGrid.add(createDonationKpiCard("Bekleyen Rezervasyon", resCountLbl, "Onay bekleyen rezervasyon talebi", new Color(251, 191, 36)));
        kpiGrid.add(createDonationKpiCard("Aktif Kuyruk Durumu", queueStatusLbl, "Sistem yoğunluğu olağan", new Color(74, 222, 128)));
        topWrap.add(kpiGrid, BorderLayout.CENTER);

        // 2. ALT ALAN: MODERN TABLO KARTI
        JPanel tableCard = createRoundedPanel(new BorderLayout(0, 10));
        tableCard.add(createSectionHeader("Bekleyen Rezervasyon Kuyruğu", "Sıradaki rezervasyon talepleri"), BorderLayout.NORTH);

        resModel = new DefaultTableModel(new String[]{"Rez ID", "Kitap ID", "Kitap", "Üye ID", "Üye", "Tarih", "Durum"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        // Tablo her güncellendiğinde üstteki sayaç otomatik güncellensin
        resModel.addTableModelListener(e -> {
            int count = resModel.getRowCount();
            resCountLbl.setText(String.valueOf(count));
            if (count >= 10) {
                queueStatusLbl.setText("Yoğun");
                queueStatusLbl.setForeground(new Color(248, 113, 113));
            } else {
                queueStatusLbl.setText("Normal");
                queueStatusLbl.setForeground(new Color(74, 222, 128));
            }
        });

        JTable resTable = createModernTable(resModel, 6); // 6. sütun: Durum rozeti
        resTable.getColumnModel().getColumn(0).setMaxWidth(75);
        resTable.getColumnModel().getColumn(1).setMaxWidth(80);
        resTable.getColumnModel().getColumn(3).setMaxWidth(75);

        JScrollPane sp = new JScrollPane(resTable);
        sp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        sp.getViewport().setBackground(CARD_BG);
        tableCard.add(sp, BorderLayout.CENTER);

        p.add(topWrap, BorderLayout.NORTH);
        p.add(tableCard, BorderLayout.CENTER);
        return p;
    }

 // =========================================================================
    // 5. ÜYE & YETKİ YÖNETİMİ (MODERN TASARIM)
    // =========================================================================
    private JPanel createUsersView() {
        JPanel p = new JPanel(new BorderLayout(14, 16));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));

        // 1. ÜST ALAN: 2 YAN YANA MODERN KART
        JPanel topGrid = new JPanel(new GridLayout(1, 2, 16, 0));
        topGrid.setOpaque(false);

        // SOL KART: Üye Durum Kontrolü
        JPanel statusCard = createRoundedPanel(new BorderLayout(0, 12));
        statusCard.add(createSectionHeader("Üye Durum Kontrolü", "Üye ID ile hesap durumunu hızlıca askıya alın veya aktif edin"), BorderLayout.NORTH);

        JTextField uIdField = styledField("");
        JButton toggleBtn = createSecondaryBtn("Askıya Al / Aktif Et");

        statusCard.add(wrapInput("Üye ID (Tablodan seçebilirsiniz)", uIdField), BorderLayout.CENTER);
        statusCard.add(toggleBtn, BorderLayout.SOUTH);

        // SAĞ KART: Yeni Yönetici Ekle
        JPanel adminCard = createRoundedPanel(new BorderLayout(0, 12));
        adminCard.add(createSectionHeader("Yeni Yönetici Ekle", "Sisteme yeni bir yönetici/admin hesabı tanımlayın"), BorderLayout.NORTH);

        JTextField fName = styledField("");
        JTextField fUser = styledField("");
        JPasswordField fPass = new JPasswordField();
        fPass.setBackground(new Color(24, 19, 46));
        fPass.setForeground(TEXT_WHITE);
        fPass.setCaretColor(TEXT_WHITE);
        fPass.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        fPass.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(CARD_BORDER, 1), new EmptyBorder(6, 10, 6, 10)
        ));
        JButton addAdminBtn = createPrimaryBtn("+  Yeni Admin Ekle");

        JPanel adminInputs = new JPanel(new GridLayout(1, 3, 10, 0));
        adminInputs.setOpaque(false);
        adminInputs.add(wrapInput("Ad Soyad", fName));
        adminInputs.add(wrapInput("Kullanıcı Adı", fUser));
        adminInputs.add(wrapInput("Şifre", fPass));
        adminCard.add(adminInputs, BorderLayout.CENTER);
        adminCard.add(addAdminBtn, BorderLayout.SOUTH);

        topGrid.add(statusCard);
        topGrid.add(adminCard);

        // BUTON İŞLEVLERİ
        toggleBtn.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection()) {
                int uid = Integer.parseInt(uIdField.getText().trim());
                PreparedStatement ps = c.prepareStatement(
                    "UPDATE users SET status = IF(status='ACTIVE', 'SUSPENDED', 'ACTIVE') WHERE user_id=?"
                );
                ps.setInt(1, uid);
                if (ps.executeUpdate() > 0) {
                    logAction("UYE_DURUM", "Üye #" + uid + " hesap durumu değiştirildi.");
                    JOptionPane.showMessageDialog(this, "Üye durumu güncellendi!");
                    refreshAll();
                } else {
                    JOptionPane.showMessageDialog(this, "Üye bulunamadı.");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Geçerli bir Üye ID girin.");
            }
        });

        addAdminBtn.addActionListener(e -> {
            String n = fName.getText().trim(), u = fUser.getText().trim(), pw = new String(fPass.getPassword()).trim();
            if (n.isEmpty() || u.isEmpty() || pw.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Tüm alanları doldurun.");
                return;
            }
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO users (full_name, username, password, role, status) VALUES (?,?,?,'ADMIN','ACTIVE')")) {
                ps.setString(1, n); ps.setString(2, u); ps.setString(3, pw);
                ps.executeUpdate();
                logAction("ADMIN_EKLE", "Yeni yönetici eklendi: " + u);
                JOptionPane.showMessageDialog(this, "Yeni yönetici eklendi!");
                fName.setText(""); fUser.setText(""); fPass.setText("");
                refreshAll();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Hata: Kullanıcı adı zaten kullanımda olabilir.\n" + ex.getMessage());
            }
        });

        // 2. ALT ALAN: MODERN ÜYE TABLOSU
        JPanel tableCard = createRoundedPanel(new BorderLayout(0, 10));
        tableCard.add(createSectionHeader("Kayıtlı Üyeler ve Yöneticiler", "İşlem yapmak için bir üyeye tıklayın"), BorderLayout.NORTH);

        usersModel = new DefaultTableModel(new String[]{"ID", "Ad Soyad", "Kullanıcı Adı", "Rol", "Durum", "Ceza (TL)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable usersTable = createModernTable(usersModel, 4); // 4. sütun: ACTIVE / SUSPENDED rozeti
        usersTable.getColumnModel().getColumn(0).setMaxWidth(65);

        // Satıra tıklayınca Üye ID otomatik dolsun
        usersTable.getSelectionModel().addListSelectionListener(e -> {
            int row = usersTable.getSelectedRow();
            if (row >= 0) uIdField.setText(String.valueOf(usersModel.getValueAt(row, 0)));
        });

        JScrollPane sp = new JScrollPane(usersTable);
        sp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        sp.getViewport().setBackground(CARD_BG);
        tableCard.add(sp, BorderLayout.CENTER);

        p.add(topGrid, BorderLayout.NORTH);
        p.add(tableCard, BorderLayout.CENTER);
        return p;
    }

 // =========================================================================
    // 6. YORUM YÖNETİMİ (MODERN TASARIM)
    // =========================================================================
    private JPanel createReviewsView() {
        JPanel p = new JPanel(new BorderLayout(14, 16));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));

        // 1. ÜST ALAN: BAŞLIK + TOPLAM YORUM KARTI + HIZLI SİLME BARI
        JPanel topWrap = new JPanel(new BorderLayout(0, 14));
        topWrap.setOpaque(false);

        JPanel headerRow = new JPanel(new BorderLayout(16, 0));
        headerRow.setOpaque(false);
        headerRow.add(createSectionHeader("Yorum Yönetimi", "Kullanıcı yorumlarını inceleyin ve yönetin"), BorderLayout.CENTER);

        JLabel totalRevLbl = new JLabel("0");
        JPanel kpiCard = createDonationKpiCard("Toplam Yorum", totalRevLbl, "Sistemdeki aktif yorumlar", ACCENT_PURPLE);
        kpiCard.setPreferredSize(new Dimension(220, 105));
        headerRow.add(kpiCard, BorderLayout.EAST);
        topWrap.add(headerRow, BorderLayout.NORTH);

        // Hızlı Yorum Sil Kartı
        JPanel actionCard = createRoundedPanel(new BorderLayout(12, 0));
        actionCard.add(createSectionHeader("Hızlı Yorum Sil", "Silmek istediğiniz yorumu tablodan seçin veya ID girin"), BorderLayout.WEST);

        JPanel delBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        delBox.setOpaque(false);
        JTextField revIdField = styledField("");
        revIdField.setPreferredSize(new Dimension(120, 34));

        JButton delBtn = createPrimaryBtn("Yorumu Kalıcı Sil");
        delBtn.setBackground(new Color(220, 38, 38)); // Kırmızı tehlike butonu

        delBox.add(lbl("Yorum ID:"));
        delBox.add(revIdField);
        delBox.add(delBtn);
        actionCard.add(delBox, BorderLayout.EAST);
        topWrap.add(actionCard, BorderLayout.CENTER);

        // 2. ALT ALAN: MODERN YORUM TABLOSU
        JPanel tableCard = createRoundedPanel(new BorderLayout(0, 10));
        tableCard.add(createSectionHeader("Tüm Kullanıcı Yorumları", "ID seçmek için satıra tıklayın"), BorderLayout.NORTH);

        reviewsModel = new DefaultTableModel(new String[]{"Yorum ID", "Kullanıcı", "Kitap", "Yorum İçeriği", "Tarih"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        reviewsModel.addTableModelListener(e -> totalRevLbl.setText(String.valueOf(reviewsModel.getRowCount())));

        JTable revTable = createModernTable(reviewsModel, -1);
        revTable.getColumnModel().getColumn(0).setMaxWidth(85);
        revTable.getColumnModel().getColumn(4).setPreferredWidth(140);

        // Satıra tıklayınca Yorum ID otomatik dolsun
        revTable.getSelectionModel().addListSelectionListener(e -> {
            int row = revTable.getSelectedRow();
            if (row >= 0) revIdField.setText(String.valueOf(reviewsModel.getValueAt(row, 0)));
        });

        delBtn.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection()) {
                int rid = Integer.parseInt(revIdField.getText().trim());
                PreparedStatement ps = c.prepareStatement("DELETE FROM reviews WHERE review_id=?");
                ps.setInt(1, rid);
                if (ps.executeUpdate() > 0) {
                    logAction("YORUM_SIL", "#" + rid + " numaralı kullanıcı yorumu silindi.");
                    JOptionPane.showMessageDialog(this, "Yorum kalıcı olarak silindi.");
                    revIdField.setText("");
                    refreshAll();
                } else {
                    JOptionPane.showMessageDialog(this, "Bu ID ile yorum bulunamadı.");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Geçerli bir Yorum ID girin.");
            }
        });

        JScrollPane sp = new JScrollPane(revTable);
        sp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        sp.getViewport().setBackground(CARD_BG);
        tableCard.add(sp, BorderLayout.CENTER);

        p.add(topWrap, BorderLayout.NORTH);
        p.add(tableCard, BorderLayout.CENTER);
        return p;
    }

 // =========================================================================
    // 7. DUYURU, AYARLAR & LOG (MODERN TASARIM)
    // =========================================================================
    private JPanel createSettingsAndLogsView() {
        JPanel p = new JPanel(new BorderLayout(14, 16));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));

        // 1. ÜST ALAN: SOLDA DUYURU YÖNETİMİ, SAĞDA SİSTEM KURALLARI
        JPanel topGrid = new JPanel(new GridLayout(1, 2, 16, 0));
        topGrid.setOpaque(false);
        topGrid.setPreferredSize(new Dimension(0, 340));

        // SOL KART: Duyuru Yönetimi
        JPanel annCard = createRoundedPanel(new BorderLayout(0, 12));
        JPanel annTop = new JPanel(new BorderLayout(0, 10));
        annTop.setOpaque(false);
        annTop.add(createSectionHeader("Duyuru Yönetimi", "Yeni duyuru yayınla ve geçmiş duyuruları yönet"), BorderLayout.NORTH);

        JComboBox<String> annCat = new JComboBox<>(new String[]{"Genel", "Etkinlikler", "Sistem", "Bakım"});
        annCat.setBackground(new Color(24, 19, 46));
        annCat.setForeground(TEXT_WHITE);
        annCat.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JTextField annTitle = styledField("");
        JTextField annContent = styledField("");
        JButton pubBtn = createPrimaryBtn("+  Yayınla");

        JPanel annForm = new JPanel(new GridLayout(2, 1, 0, 8));
        annForm.setOpaque(false);

        JPanel row1 = new JPanel(new BorderLayout(10, 0));
        row1.setOpaque(false);
        JPanel catWrap = wrapInput("Kategori", annCat);
        catWrap.setPreferredSize(new Dimension(130, 52));
        row1.add(catWrap, BorderLayout.WEST);
        row1.add(wrapInput("Başlık", annTitle), BorderLayout.CENTER);

        JPanel row2 = new JPanel(new BorderLayout(10, 0));
        row2.setOpaque(false);
        row2.add(wrapInput("Duyuru İçeriği", annContent), BorderLayout.CENTER);
        row2.add(wrapInput(" ", pubBtn), BorderLayout.EAST);

        annForm.add(row1);
        annForm.add(row2);
        annTop.add(annForm, BorderLayout.CENTER);
        annCard.add(annTop, BorderLayout.NORTH);

        annModel = new DefaultTableModel(new String[]{"Kategori", "Başlık", "İçerik", "Tarih"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable annTable = createModernTable(annModel, 0); // 0. sütun: Kategori rozeti
        annTable.setRowHeight(34);
        JScrollPane annSp = new JScrollPane(annTable);
        annSp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        annSp.getViewport().setBackground(CARD_BG);
        annCard.add(annSp, BorderLayout.CENTER);

        pubBtn.addActionListener(e -> {
            String t = annTitle.getText().trim(), ct = annContent.getText().trim();
            if (t.isEmpty() || ct.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Başlık ve içerik boş bırakılamaz.");
                return;
            }
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO announcements (category, title, content) VALUES (?,?,?)")) {
                String catStr = String.valueOf(annCat.getSelectedItem());
                ps.setString(1, catStr); ps.setString(2, t); ps.setString(3, ct);
                ps.executeUpdate();
                logAction("DUYURU", "Yeni duyuru (" + catStr + "): " + t);
                JOptionPane.showMessageDialog(this, "Duyuru yayınlandı!");
                annTitle.setText(""); annContent.setText("");
                refreshAll();
            } catch (Exception ex) { ex.printStackTrace(); }
        });
        JButton delAnnBtn = new JButton("Seçili Duyuruyu Sil");
        delAnnBtn.setBackground(new Color(220, 38, 38));
        delAnnBtn.setForeground(Color.WHITE);
        delAnnBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        delAnnBtn.setFocusPainted(false);
        delAnnBtn.setBorder(new EmptyBorder(8, 16, 8, 16));
        delAnnBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        delAnnBtn.addActionListener(e -> {
            int row = annTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Lütfen silmek istediğiniz duyuruyu tablodan seçin.");
                return;
            }
            String title = String.valueOf(annModel.getValueAt(row, 1));
            String content = String.valueOf(annModel.getValueAt(row, 2));
            int ok = JOptionPane.showConfirmDialog(this,
                "\"" + title + "\" başlıklı duyuruyu silmek istediğinize emin misiniz?",
                "Duyuru Sil", JOptionPane.YES_NO_OPTION);
            if (ok != JOptionPane.YES_OPTION) return;

            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM announcements WHERE title=? AND content=? LIMIT 1")) {
                ps.setString(1, title);
                ps.setString(2, content);
                ps.executeUpdate();
                logAction("DUYURU SİL", "Duyuru silindi: " + title);
                JOptionPane.showMessageDialog(this, "Duyuru silindi!");
                refreshAll();
            } catch (Exception ex) { ex.printStackTrace(); }
        });

        JPanel annFoot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        annFoot.setOpaque(false);
        annFoot.add(delAnnBtn);
        annCard.add(annFoot, BorderLayout.SOUTH);

        // SAĞ KART: Sistem Kuralları & Parametreler
        JPanel setCard = createRoundedPanel(new BorderLayout(0, 14));
        setCard.add(createSectionHeader("Sistem Kuralları & Parametreler", "Kural limitlerini ve gecikme cezalarını düzenleyin"), BorderLayout.NORTH);

        sMaxDays = styledField("14");
        sMaxBooks = styledField("3");
        sDailyPenalty = styledField("5");

        JPanel setFields = new JPanel(new GridLayout(3, 1, 0, 12));
        setFields.setOpaque(false);
        setFields.add(wrapInput("Maksimum Ödünç Süresi (Gün)", sMaxDays));
        setFields.add(wrapInput("Aynı Anda Maksimum Kitap", sMaxBooks));
        setFields.add(wrapInput("Günlük Gecikme Cezası (TL)", sDailyPenalty));
        setCard.add(setFields, BorderLayout.CENTER);

        JButton saveSetBtn = createPrimaryBtn("Parametreleri Kaydet");
        saveSetBtn.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                     "UPDATE system_settings SET max_loan_days=?, max_active_loans=?, daily_penalty=? WHERE id=1")) {
                ps.setInt(1, Integer.parseInt(sMaxDays.getText().trim()));
                ps.setInt(2, Integer.parseInt(sMaxBooks.getText().trim()));
                ps.setDouble(3, Double.parseDouble(sDailyPenalty.getText().trim()));
                ps.executeUpdate();
                logAction("AYAR_GUNCELLE", "Sistem parametreleri güncellendi.");
                JOptionPane.showMessageDialog(this, "Sistem parametreleri kaydedildi!");
                refreshAll();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Lütfen geçerli sayısal değerler girin.");
            }
        });
        setCard.add(saveSetBtn, BorderLayout.SOUTH);

        topGrid.add(annCard);
        topGrid.add(setCard);

        // 2. ALT ALAN: İŞLEM GEÇMİŞİ (AUDIT LOG)
        JPanel logCard = createRoundedPanel(new BorderLayout(0, 10));
        logCard.add(createSectionHeader("İşlem Geçmişi (Audit Log)", "Sistem üzerinde gerçekleştirilen son 50 yönetici işlemi"), BorderLayout.NORTH);

        auditModel = new DefaultTableModel(new String[]{"Tarih", "Yönetici", "İşlem", "Detay"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable auditTable = createModernTable(auditModel, 2); // 2. sütun: İşlem rozeti
        auditTable.getColumnModel().getColumn(0).setPreferredWidth(150);
        auditTable.getColumnModel().getColumn(1).setPreferredWidth(100);
        auditTable.getColumnModel().getColumn(2).setPreferredWidth(140);

        JScrollPane logSp = new JScrollPane(auditTable);
        logSp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        logSp.getViewport().setBackground(CARD_BG);
        logCard.add(logSp, BorderLayout.CENTER);

        p.add(topGrid, BorderLayout.NORTH);
        p.add(logCard, BorderLayout.CENTER);
        return p;
    }

    // VERİ YENİLEME
    private void refreshAll() {
        try (Connection c = DBConnection.getConnection()) {
            kpiTotalBooks.setText(String.valueOf(queryInt(c, "SELECT COUNT(*) FROM books")));
            kpiTotalUsers.setText(String.valueOf(queryInt(c, "SELECT COUNT(*) FROM users WHERE role='USER'")));
            kpiActiveLoans.setText(String.valueOf(queryInt(c, "SELECT COUNT(*) FROM loans WHERE return_date IS NULL")));
            kpiOverdueLoans.setText(String.valueOf(queryInt(c, "SELECT COUNT(*) FROM loans WHERE return_date IS NULL AND due_date < CURDATE()")));

            recentLoansModel.setRowCount(0);
            ResultSet rs = c.createStatement().executeQuery("SELECT b.title, u.full_name, l.borrow_date, l.due_date, l.return_date FROM loans l JOIN books b ON l.book_id=b.book_id JOIN users u ON l.user_id=u.user_id ORDER BY l.loan_id DESC LIMIT 12");
            while (rs.next()) {
                String status = rs.getDate("return_date") != null ? "Teslim Edildi" : (rs.getDate("due_date").toLocalDate().isBefore(LocalDate.now()) ? "Gecikti" : "Ödünçte");
                recentLoansModel.addRow(new Object[]{rs.getString(1), rs.getString(2), rs.getDate(3), rs.getDate(4), status});
            }

            topBooksModel.setRowCount(0);
            rs = c.createStatement().executeQuery("SELECT title, author, popularity FROM books ORDER BY popularity DESC LIMIT 5");
            while (rs.next()) topBooksModel.addRow(new Object[]{rs.getString(1), rs.getString(2), rs.getInt(3)});

            topUsersModel.setRowCount(0);
            rs = c.createStatement().executeQuery("SELECT u.full_name, u.username, COUNT(l.loan_id) cnt FROM users u LEFT JOIN loans l ON u.user_id=l.user_id GROUP BY u.user_id ORDER BY cnt DESC LIMIT 5");
            while (rs.next()) topUsersModel.addRow(new Object[]{rs.getString(1), rs.getString(2), rs.getInt(3)});

            booksModel.setRowCount(0);
            rs = c.createStatement().executeQuery("SELECT book_id, title, author, isbn, shelf_code, stock FROM books ORDER BY book_id DESC LIMIT 100");
            while (rs.next()) booksModel.addRow(new Object[]{rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getInt(6)});

            copiesModel.setRowCount(0);
            rs = c.createStatement().executeQuery("SELECT copy_id, book_id, barcode, status FROM book_copies ORDER BY copy_id DESC LIMIT 100");
            while (rs.next()) copiesModel.addRow(new Object[]{rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4)});

            opsLoansModel.setRowCount(0);
            rs = c.createStatement().executeQuery("SELECT l.loan_id, u.user_id, u.full_name, b.book_id, b.title, l.due_date FROM loans l JOIN users u ON l.user_id=u.user_id JOIN books b ON l.book_id=b.book_id WHERE l.return_date IS NULL ORDER BY l.due_date ASC");
            while (rs.next()) {
                String st = rs.getDate(6).toLocalDate().isBefore(LocalDate.now()) ? "GECİKTİ" : "Aktif";
                opsLoansModel.addRow(new Object[]{rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getInt(4), rs.getString(5), rs.getDate(6), st});
            }

            resModel.setRowCount(0);
            rs = c.createStatement().executeQuery("SELECT r.res_id, b.book_id, b.title, u.user_id, u.full_name, r.created_at, r.status FROM reservations r JOIN books b ON r.book_id=b.book_id JOIN users u ON r.user_id=u.user_id ORDER BY r.created_at ASC");
            while (rs.next()) resModel.addRow(new Object[]{rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getInt(4), rs.getString(5), rs.getTimestamp(6), rs.getString(7)});

            usersModel.setRowCount(0);
            rs = c.createStatement().executeQuery("SELECT user_id, full_name, username, role, status, unpaid_penalty FROM users ORDER BY user_id DESC");
            while (rs.next()) usersModel.addRow(new Object[]{rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getInt(6)});

            reviewsModel.setRowCount(0);
            rs = c.createStatement().executeQuery("SELECT r.review_id, u.username, b.title, r.comment, r.created_at FROM reviews r JOIN users u ON r.user_id=u.user_id JOIN books b ON r.book_id=b.book_id ORDER BY r.created_at DESC LIMIT 100");
            while (rs.next()) reviewsModel.addRow(new Object[]{rs.getInt(1), "@" + rs.getString(2), rs.getString(3), rs.getString(4), rs.getTimestamp(5)});

            annModel.setRowCount(0);
            rs = c.createStatement().executeQuery("SELECT category, title, content, created_at FROM announcements ORDER BY ann_id DESC");
            while (rs.next()) annModel.addRow(new Object[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getTimestamp(4)});

            sMaxDays.setText(String.valueOf(getSettingInt(c, "max_loan_days", 15)));
            sMaxBooks.setText(String.valueOf(getSettingInt(c, "max_books_per_user", 3)));
            sDailyPenalty.setText(String.valueOf(getSettingInt(c, "daily_penalty", 5)));

            auditModel.setRowCount(0);
            rs = c.createStatement().executeQuery("SELECT created_at, admin_username, action_type, details FROM audit_logs ORDER BY log_id DESC LIMIT 50");
            while (rs.next()) auditModel.addRow(new Object[]{rs.getTimestamp(1), rs.getString(2), rs.getString(3), rs.getString(4)});
            loadDonations(c);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void logAction(String type, String details) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO audit_logs (admin_username, action_type, details) VALUES (?,?,?)")) {
            ps.setString(1, adminUsername); ps.setString(2, type); ps.setString(3, details);
            ps.executeUpdate();
        } catch (Exception ignored) {}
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

    // YARDIMCI UI METOTLARI (Kullanıcı Paneli ile Birebir Uyumlu)
    private JPanel createRoundedPanel(LayoutManager lm) {
        JPanel p = new JPanel(lm) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.setColor(CARD_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(16, 18, 16, 18));
        return p;
    }

    private JPanel createKpiCard(String title, JLabel valLabel, String subtitle, Color accent) {
        JPanel card = createRoundedPanel(new BorderLayout(0, 6));
        JLabel t = new JLabel(title); t.setForeground(TEXT_MUTED); t.setFont(new Font("Segoe UI", Font.BOLD, 13));
        valLabel.setForeground(TEXT_WHITE); valLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        JLabel sub = new JLabel(subtitle); sub.setForeground(accent); sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        card.add(t, BorderLayout.NORTH); card.add(valLabel, BorderLayout.CENTER); card.add(sub, BorderLayout.SOUTH);
        return card;
    }

    private JPanel wrapTable(String title, DefaultTableModel model) {
        JPanel box = createRoundedPanel(new BorderLayout(0, 10));
        JLabel t = new JLabel(title);
        t.setForeground(TEXT_WHITE);
        t.setFont(new Font("Segoe UI", Font.BOLD, 15));
        box.add(t, BorderLayout.NORTH);
        box.add(createStyledTableScroll(model), BorderLayout.CENTER);
        return box;
    }

    private JScrollPane createStyledTableScroll(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setBackground(new Color(24, 19, 46));
        table.setForeground(TEXT_WHITE);
        table.setSelectionBackground(new Color(62, 32, 98));
        table.setSelectionForeground(TEXT_WHITE);
        table.setRowHeight(30);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(48, 36, 82));
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setIntercellSpacing(new Dimension(8, 0));

        JTableHeader header = table.getTableHeader();
        header.setBackground(SIDEBAR_BG);
        header.setForeground(ACCENT_PINK);
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER));
        header.setPreferredSize(new Dimension(0, 34));

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer();
        cellRenderer.setBackground(new Color(24, 19, 46));
        cellRenderer.setForeground(TEXT_WHITE);
        cellRenderer.setBorder(new EmptyBorder(0, 8, 0, 8));
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }

        JScrollPane sp = new JScrollPane(table);
        sp.getViewport().setBackground(new Color(24, 19, 46));
        sp.setBorder(new LineBorder(new Color(48, 36, 82), 1));
        return sp;
    }

    private JButton createSidebarBtn(String text, boolean active) {
        JButton b = new JButton(text);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setFocusPainted(false); b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        styleSidebarBtn(b, active);
        return b;
    }

    private void styleSidebarActive(int idx) {
        for (int j = 0; j < sidebarBtns.length; j++) styleSidebarBtn(sidebarBtns[j], j == idx);
    }

    private void styleSidebarBtn(JButton b, boolean active) {
        if (active) {
            b.setBackground(new Color(62, 32, 98));
            b.setForeground(TEXT_WHITE);
            b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 3, 0, 0, ACCENT_PINK), new EmptyBorder(8, 12, 8, 12)));
        } else {
            b.setBackground(SIDEBAR_BG);
            b.setForeground(TEXT_MUTED);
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
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false); b.setFocusPainted(false); b.setBorderPainted(false);
        b.setForeground(TEXT_WHITE); b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBorder(new EmptyBorder(8, 16, 8, 16)); b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JButton createSecondaryBtn(String text) {
        JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(42, 32, 72));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(CARD_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setForeground(TEXT_WHITE);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        return b;
    }

    private JTextField styledField(String val) {
        JTextField tf = new JTextField(val);
        tf.setBackground(BG_DARK); tf.setForeground(TEXT_WHITE); tf.setCaretColor(ACCENT_PINK);
        tf.setBorder(BorderFactory.createCompoundBorder(new LineBorder(CARD_BORDER), new EmptyBorder(6, 10, 6, 10)));
        return tf;
    }

    private JLabel lbl(String s) { JLabel l = new JLabel(s); l.setForeground(TEXT_MUTED); return l; }
 // =========================================================================
    // KİTAP BAĞIŞ TALEPLERİ YÖNETİMİ (ÖZET KARTLARI + KAPAK + REDDETME NOTU)
    // =========================================================================
    private JPanel createDonationsView() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(BG_DARK);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));

        // 1. ÜST ÖZET KARTLARI (Bekleyen / Onaylanan / Reddedilen)
        JPanel kpiRow = new JPanel(new GridLayout(1, 3, 16, 0));
        kpiRow.setOpaque(false);
        donPendingLbl = new JLabel("0");
        donApprovedLbl = new JLabel("0");
        donRejectedLbl = new JLabel("0");
        kpiRow.add(createDonationKpiCard("Bekleyen Talepler", donPendingLbl, "Onay bekleyen bağış talebi", new Color(251, 191, 36)));
        kpiRow.add(createDonationKpiCard("Onaylanan Bağışlar", donApprovedLbl, "Kataloğa eklenen kitap", new Color(74, 222, 128)));
        kpiRow.add(createDonationKpiCard("Reddedilenler", donRejectedLbl, "Toplam reddedilen talep", new Color(248, 113, 113)));

        // 2. TABLO KARTI
        JPanel tableCard = createRoundedPanel(new BorderLayout(0, 10));
        JLabel head = new JLabel("Kullanıcı Kitap Bağış Talepleri (Detay için satıra tıklayın)");
        head.setFont(new Font("Segoe UI", Font.BOLD, 16));
        head.setForeground(TEXT_WHITE);
        tableCard.add(head, BorderLayout.NORTH);

        donationsModel = new DefaultTableModel(
            new String[]{"ID", "Bağışçı", "Kullanıcı Adı", "Kitap Adı", "Yazar", "Kategori", "ISBN", "Sayfa", "Yıl", "Durum", "Tarih", "Kapak", "Not"}, 0
        ) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JTable table = new JTable(donationsModel);
        table.setBackground(CARD_BG);
        table.setForeground(TEXT_WHITE);
        table.setRowHeight(40);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(48, 38, 82));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(new Color(74, 48, 128));
        table.setSelectionForeground(TEXT_WHITE);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setFocusable(false);

        // Başlık (Header) tasarımı — beyaz çerçevesiz, koyu ve hizalı
        JTableHeader th = table.getTableHeader();
        th.setBackground(new Color(22, 17, 42));
        th.setForeground(new Color(165, 158, 190));
        th.setFont(new Font("Segoe UI", Font.BOLD, 12));
        th.setPreferredSize(new Dimension(0, 36));
        th.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(56, 44, 96)));
        th.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                l.setBackground(new Color(22, 17, 42));
                l.setForeground(new Color(175, 168, 200));
                l.setFont(new Font("Segoe UI", Font.BOLD, 12));
                l.setBorder(new EmptyBorder(0, 14, 0, 14));
                l.setHorizontalAlignment(SwingConstants.LEFT);
                return l;
            }
        });

        // Hücre içi boşluk (Padding) + "Durum" sütunu için renkli rozet
        DefaultTableCellRenderer modernCell = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean isSel, boolean foc, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, isSel, foc, r, c);
                l.setBorder(new EmptyBorder(0, 14, 0, 14));
                l.setBackground(isSel ? new Color(74, 48, 128) : (r % 2 == 0 ? CARD_BG : new Color(26, 21, 50)));
                l.setForeground(TEXT_WHITE);
                l.setFont(new Font("Segoe UI", Font.PLAIN, 13));

                if (c == 9 && v != null) { // Durum sütunu
                    String st = v.toString();
                    String dotColor = "Onaylandı".equals(st) ? "#4ADE80" : ("Reddedildi".equals(st) ? "#F87171" : "#FBBF24");
                    String bgHex = "Onaylandı".equals(st) ? "#164134" : ("Reddedildi".equals(st) ? "#451A23" : "#423016");
                    l.setText("<html><span style='background-color:" + bgHex + "; color:" + dotColor + "; padding:3px 8px;'><b>● " + st + "</b></span></html>");
                }
                return l;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(modernCell);
        }

        // Detay sütunlarını gizle, ID sütununu daralt
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        int[] hiddenCols = {2, 6, 7, 8, 11, 12};
        for (int col : hiddenCols) {
            table.getColumnModel().getColumn(col).setMinWidth(0);
            table.getColumnModel().getColumn(col).setMaxWidth(0);
        }

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(new LineBorder(new Color(48, 38, 82), 1));
        sp.getViewport().setBackground(CARD_BG);
        tableCard.add(sp, BorderLayout.CENTER);

        // 3. ALT DETAY & ONAY/RED KARTI
        JPanel detailCard = createRoundedPanel(new BorderLayout(18, 10));

        JLabel coverPreview = new JLabel("Görsel Yok", SwingConstants.CENTER);
        coverPreview.setPreferredSize(new Dimension(84, 116));
        coverPreview.setForeground(TEXT_MUTED);
        coverPreview.setOpaque(true);
        coverPreview.setBackground(new Color(24, 19, 46));
        coverPreview.setBorder(new LineBorder(CARD_BORDER, 1));
        detailCard.add(coverPreview, BorderLayout.WEST);

        JPanel rightDetail = new JPanel(new BorderLayout(0, 10));
        rightDetail.setOpaque(false);

        JLabel detailLbl = new JLabel("<html><font color='#A59EBE'>İncelemek, onaylamak veya reddetmek için yukarıdan bir bağış talebi seçin.</font></html>");
        rightDetail.add(detailLbl, BorderLayout.CENTER);

        JPanel actionBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        actionBox.setOpaque(false);
        JTextField shelfField = styledField("BAĞIŞ-1");
        shelfField.setPreferredSize(new Dimension(95, 32));
        JTextField adminNoteField = styledField("");
        adminNoteField.setPreferredSize(new Dimension(240, 32));
        JButton approveBtn = createPrimaryBtn("Onayla ve Kütüphaneye Ekle");
        JButton rejectBtn = createSecondaryBtn("Reddet");

        actionBox.add(lbl("Raf Kodu:"));
        actionBox.add(shelfField);
        actionBox.add(lbl("Yönetici / Red Notu:"));
        actionBox.add(adminNoteField);
        actionBox.add(approveBtn);
        actionBox.add(rejectBtn);
        rightDetail.add(actionBox, BorderLayout.SOUTH);

        detailCard.add(rightDetail, BorderLayout.CENTER);

        // Satır seçilince detay + kapak önizleme güncelle
        table.getSelectionModel().addListSelectionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) return;
            detailLbl.setText(
                "<html>" +
                "<font size='4' color='#F5F5F7'><b>" + donationsModel.getValueAt(row, 3) + "</b></font> " +
                "<font color='#C048A8'>— " + donationsModel.getValueAt(row, 4) + "</font><br>" +
                "<font color='#D1CBE0'><b>Bağışçı:</b> " + donationsModel.getValueAt(row, 1) + " (@" + donationsModel.getValueAt(row, 2) + ")  •  " +
                "<b>Kategori:</b> " + donationsModel.getValueAt(row, 5) + "  •  <b>ISBN:</b> " + donationsModel.getValueAt(row, 6) + "  •  " +
                "<b>Sayfa:</b> " + donationsModel.getValueAt(row, 7) + "  •  <b>Yıl:</b> " + donationsModel.getValueAt(row, 8) + "</font><br>" +
                "<font color='#FBBF24'><b>Bağışçı Notu:</b> " + donationsModel.getValueAt(row, 12) + "</font>" +
                "</html>"
            );
            loadMiniCover(String.valueOf(donationsModel.getValueAt(row, 11)), coverPreview);
        });

        // ONAYLA
        approveBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(this, "Lütfen bir bağış talebi seçin."); return; }
            if (!"Beklemede".equals(donationsModel.getValueAt(row, 9))) {
                JOptionPane.showMessageDialog(this, "Bu talep zaten işleme alınmış."); return;
            }
            int donId = (int) donationsModel.getValueAt(row, 0);
            try (Connection c = DBConnection.getConnection()) {
                PreparedStatement ins = c.prepareStatement(
                    "INSERT INTO books (title, author, category, isbn, page_count, publish_year, shelf_code, stock, cover_url, popularity) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, 1, ?, 1)"
                );
                ins.setString(1, String.valueOf(donationsModel.getValueAt(row, 3)));
                ins.setString(2, String.valueOf(donationsModel.getValueAt(row, 4)));
                ins.setString(3, String.valueOf(donationsModel.getValueAt(row, 5)));
                ins.setString(4, String.valueOf(donationsModel.getValueAt(row, 6)));
                ins.setInt(5, Integer.parseInt(String.valueOf(donationsModel.getValueAt(row, 7))));
                ins.setInt(6, Integer.parseInt(String.valueOf(donationsModel.getValueAt(row, 8))));
                ins.setString(7, shelfField.getText().trim().isEmpty() ? "BAĞIŞ-1" : shelfField.getText().trim());
                ins.setString(8, String.valueOf(donationsModel.getValueAt(row, 11)));
                ins.executeUpdate();

                PreparedStatement upd = c.prepareStatement("UPDATE book_donations SET status='Onaylandı', admin_note=? WHERE donation_id=?");
                upd.setString(1, adminNoteField.getText().trim());
                upd.setInt(2, donId);
                upd.executeUpdate();

                JOptionPane.showMessageDialog(this, "Bağış onaylandı ve kütüphane kataloğuna eklendi!");
                adminNoteField.setText("");
                loadDonations(c);
            } catch (Exception ex) { ex.printStackTrace(); }
        });

        // REDDET
        rejectBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(this, "Lütfen bir bağış talebi seçin."); return; }
            if (!"Beklemede".equals(donationsModel.getValueAt(row, 9))) {
                JOptionPane.showMessageDialog(this, "Bu talep zaten işleme alınmış."); return;
            }
            int donId = (int) donationsModel.getValueAt(row, 0);
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement upd = c.prepareStatement("UPDATE book_donations SET status='Reddedildi', admin_note=? WHERE donation_id=?")) {
                upd.setString(1, adminNoteField.getText().trim());
                upd.setInt(2, donId);
                upd.executeUpdate();
                JOptionPane.showMessageDialog(this, "Bağış talebi reddedildi.");
                adminNoteField.setText("");
                loadDonations(c);
            } catch (Exception ex) { ex.printStackTrace(); }
        });

        p.add(kpiRow, BorderLayout.NORTH);
        p.add(tableCard, BorderLayout.CENTER);
        p.add(detailCard, BorderLayout.SOUTH);
        return p;
    }

    private JPanel createDonationKpiCard(String title, JLabel valLbl, String sub, Color accent) {
        JPanel card = createRoundedPanel(new BorderLayout(0, 4));
        JLabel t = new JLabel(title);
        t.setForeground(TEXT_MUTED);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        valLbl.setForeground(accent);
        valLbl.setFont(new Font("Segoe UI", Font.BOLD, 24));

        JLabel s = new JLabel(sub);
        s.setForeground(new Color(130, 122, 160));
        s.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        card.add(t, BorderLayout.NORTH);
        card.add(valLbl, BorderLayout.CENTER);
        card.add(s, BorderLayout.SOUTH);
        return card;
    }

    private void loadMiniCover(String urlStr, JLabel target) {
        target.setIcon(null);
        if (urlStr == null || !urlStr.trim().startsWith("http")) {
            target.setText("Görsel Yok");
            return;
        }
        target.setText("...");
        new Thread(() -> {
            try {
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) java.net.URI.create(urlStr.trim().replace("http://", "https://")).toURL().openConnection();
                conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(4000);
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(conn.getInputStream());
                conn.disconnect();
                if (img != null && img.getWidth() >= 10) {
                    ImageIcon icon = new ImageIcon(img.getScaledInstance(82, 114, Image.SCALE_SMOOTH));
                    SwingUtilities.invokeLater(() -> { target.setText(""); target.setIcon(icon); });
                } else {
                    SwingUtilities.invokeLater(() -> target.setText("Görsel Yok"));
                }
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> target.setText("Görsel Yok"));
            }
        }).start();
    }

    private void loadDonations(Connection c) throws SQLException {
        if (donationsModel == null) return;
        donationsModel.setRowCount(0);
        int pending = 0, approved = 0, rejected = 0;

        PreparedStatement ps = c.prepareStatement(
            "SELECT d.*, u.full_name, u.username FROM book_donations d " +
            "JOIN users u ON d.user_id = u.user_id ORDER BY d.donation_id DESC"
        );
        ResultSet rs = ps.executeQuery();
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm");
        while (rs.next()) {
            String st = rs.getString("status");
            if ("Beklemede".equals(st)) pending++;
            else if ("Onaylandı".equals(st)) approved++;
            else if ("Reddedildi".equals(st)) rejected++;

            donationsModel.addRow(new Object[]{
                rs.getInt("donation_id"),
                rs.getString("full_name"),
                rs.getString("username"),
                rs.getString("title"),
                rs.getString("author"),
                rs.getString("category"),
                rs.getString("isbn"),
                rs.getInt("page_count"),
                rs.getInt("publish_year"),
                st,
                sdf.format(rs.getTimestamp("created_at")),
                rs.getString("cover_url") != null ? rs.getString("cover_url") : "",
                rs.getString("donor_note") != null && !rs.getString("donor_note").isEmpty() ? rs.getString("donor_note") : "-"
            });
        }
        if (donPendingLbl != null) donPendingLbl.setText(String.valueOf(pending));
        if (donApprovedLbl != null) donApprovedLbl.setText(String.valueOf(approved));
        if (donRejectedLbl != null) donRejectedLbl.setText(String.valueOf(rejected));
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
 // =========================================================================
    // MODERN UI YARDIMCILARI (TÜM SEKMELER İÇİN ORTAK)
    // =========================================================================
    private JPanel createSectionHeader(String title, String subtitle) {
        JPanel wrapper = new JPanel(new BorderLayout(12, 0));
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(56, 44, 96)),
            new EmptyBorder(0, 0, 10, 0)
        ));

        // Sol tarafa dikey mor-pembe vurgu çubuğu
        JPanel accentBar = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, ACCENT_PINK, 0, getHeight(), ACCENT_PURPLE));
                g2.fillRoundRect(0, 2, 4, getHeight() - 4, 4, 4);
                g2.dispose();
            }
        };
        accentBar.setOpaque(false);
        accentBar.setPreferredSize(new Dimension(5, 0));

        JPanel textBox = new JPanel(new GridLayout(2, 1, 0, 2));
        textBox.setOpaque(false);

        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 18));
        t.setForeground(TEXT_WHITE);

        JLabel s = new JLabel(subtitle);
        s.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        s.setForeground(new Color(165, 158, 190));

        textBox.add(t);
        textBox.add(s);

        wrapper.add(accentBar, BorderLayout.WEST);
        wrapper.add(textBox, BorderLayout.CENTER);
        return wrapper;
    }
    private JPanel wrapInput(String label, JComponent field) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        l.setForeground(new Color(195, 188, 220));
        p.add(l, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private JTable createModernTable(DefaultTableModel model, int badgeCol) {
        JTable table = new JTable(model);
        table.setBackground(CARD_BG);
        table.setForeground(TEXT_WHITE);
        table.setRowHeight(40);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(46, 36, 78));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(new Color(74, 48, 128));
        table.setSelectionForeground(TEXT_WHITE);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setFocusable(false);

        JTableHeader th = table.getTableHeader();
        th.setBackground(new Color(22, 17, 42));
        th.setPreferredSize(new Dimension(0, 36));
        th.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(56, 44, 96)));
        th.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                l.setBackground(new Color(22, 17, 42));
                l.setForeground(new Color(175, 168, 200));
                l.setFont(new Font("Segoe UI", Font.BOLD, 12));
                l.setBorder(new EmptyBorder(0, 14, 0, 14));
                l.setHorizontalAlignment(SwingConstants.LEFT);
                return l;
            }
        });

        DefaultTableCellRenderer cell = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean isSel, boolean foc, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, isSel, foc, r, c);
                l.setBorder(new EmptyBorder(0, 14, 0, 14));
                l.setBackground(isSel ? new Color(74, 48, 128) : (r % 2 == 0 ? CARD_BG : new Color(26, 21, 50)));
                l.setForeground(TEXT_WHITE);
                l.setFont(new Font("Segoe UI", Font.PLAIN, 13));

                if (c == badgeCol && v != null) {
                    String s = v.toString().trim();
                    String fg = "#C084FC", bg = "#3B2466";
                    if (s.equalsIgnoreCase("Aktif") || s.equalsIgnoreCase("ACTIVE") || s.equalsIgnoreCase("Müsait") || s.equalsIgnoreCase("Onaylandı")) {
                        fg = "#4ADE80"; bg = "#164134";
                    } else if (s.contains("Bekl") || s.equalsIgnoreCase("Ödünçte")) {
                        fg = "#FBBF24"; bg = "#423016";
                    } else if (s.contains("Red") || s.contains("Sil") || s.contains("SIL") || s.equalsIgnoreCase("SUSPENDED") || s.contains("İptal")) {
                        fg = "#F87171"; bg = "#451A23";
                    } else if (s.equalsIgnoreCase("DUYURU") || s.equalsIgnoreCase("Bakımda") || s.equalsIgnoreCase("Etkinlikler")) {
                        fg = "#60A5FA"; bg = "#1E3A5F";
                    }
                    l.setText("<html><span style='background-color:" + bg + "; color:" + fg + "; padding:3px 9px;'><b>● " + s + "</b></span></html>");
                }
                return l;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cell);
        }
        return table;
    }
    private void searchCatalogBooks(String q) {
        booksModel.setRowCount(0);
        boolean empty = (q == null || q.isEmpty());
        String sql = empty
            ? "SELECT book_id, title, author, isbn, shelf_code, stock FROM books ORDER BY book_id DESC LIMIT 100"
            : "SELECT book_id, title, author, isbn, shelf_code, stock FROM books " +
              "WHERE title LIKE ? OR author LIKE ? OR isbn LIKE ? OR CAST(book_id AS CHAR) LIKE ? " +
              "ORDER BY book_id DESC LIMIT 100";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (!empty) {
                String like = "%" + q + "%";
                ps.setString(1, like);
                ps.setString(2, like);
                ps.setString(3, like);
                ps.setString(4, like);
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                booksModel.addRow(new Object[]{
                    rs.getInt(1), rs.getString(2), rs.getString(3),
                    rs.getString(4), rs.getString(5), rs.getInt(6)
                });
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}