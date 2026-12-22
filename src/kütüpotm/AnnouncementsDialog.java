package kütüpotm;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

public class AnnouncementsDialog extends JDialog {

    private static final Color BG_DARK = new Color(19, 15, 38);
    private static final Color CARD_BG = new Color(30, 24, 58);
    private static final Color CARD_BORDER = new Color(58, 46, 98);
    private static final Color ACCENT_PURPLE = new Color(147, 51, 234);
    private static final Color ACCENT_PINK = new Color(217, 70, 239);
    private static final Color TEXT_WHITE = new Color(245, 245, 247);
    private static final Color TEXT_MUTED = new Color(165, 158, 190);

    private static class AnnItem {
        String title, content, category, dateStr;
        AnnItem(String t, String c, String cat, String d) {
            title = t; content = c; category = cat; dateStr = d;
        }
    }

    private final List<AnnItem> allItems = new ArrayList<>();
    private JPanel listContainer;
    private String activeFilter = "Tümü";
    private final Map<String, JButton> filterBtns = new LinkedHashMap<>();

    public AnnouncementsDialog(Window owner) {
        super(owner, "Duyurular", ModalityType.APPLICATION_MODAL);
        setSize(860, 620);
        setLocationRelativeTo(owner);
        setResizable(true);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(BG_DARK);
        root.setBorder(new EmptyBorder(18, 24, 18, 24));

        // 1. ÜST BAR
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JLabel brand = new JLabel("Kütüphane Otomasyon Sistemi");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 15));
        brand.setForeground(TEXT_WHITE);

        JButton backBtn = new JButton("← Giriş Ekranına Dön");
        backBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        backBtn.setForeground(ACCENT_PINK);
        backBtn.setContentAreaFilled(false);
        backBtn.setBorderPainted(false);
        backBtn.setFocusPainted(false);
        backBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backBtn.addActionListener(e -> dispose());

        topBar.add(brand, BorderLayout.WEST);
        topBar.add(backBtn, BorderLayout.EAST);

        // 2. BAŞLIK & FİLTRE BUTONLARI
        JPanel headerBox = new JPanel();
        headerBox.setLayout(new BoxLayout(headerBox, BoxLayout.Y_AXIS));
        headerBox.setOpaque(false);

        JLabel titleLbl = new JLabel("DUYURULAR");
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titleLbl.setForeground(TEXT_WHITE);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subLbl = new JLabel("Kütüphanemizden güncel duyuru, haber ve gelişmeler.");
        subLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subLbl.setForeground(TEXT_MUTED);
        subLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        filterRow.setOpaque(false);
        String[] cats = {"Tümü", "Etkinlikler", "Çalışma Saatleri", "Genel"};
        for (String cat : cats) {
            JButton fb = createFilterButton(cat);
            filterBtns.put(cat, fb);
            filterRow.add(fb);
        }

        headerBox.add(topBar);
        headerBox.add(Box.createVerticalStrut(10));
        headerBox.add(titleLbl);
        headerBox.add(Box.createVerticalStrut(4));
        headerBox.add(subLbl);
        headerBox.add(Box.createVerticalStrut(8));
        headerBox.add(filterRow);

        root.add(headerBox, BorderLayout.NORTH);

        // 3. YATAY TAŞMAYI ENGELLEYEN LİSTE ALANI
        listContainer = new ScrollableListPanel();
        listContainer.setLayout(new BoxLayout(listContainer, BoxLayout.Y_AXIS));
        listContainer.setOpaque(false);
        listContainer.setBorder(new EmptyBorder(4, 2, 12, 8));

        JScrollPane sp = new JScrollPane(listContainer);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUnitIncrement(16);

        root.add(sp, BorderLayout.CENTER);
        setContentPane(root);

        loadAnnouncements();
        updateFilterStyles();
        renderList();
        setVisible(true);
    }

    private void loadAnnouncements() {
        allItems.clear();
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm");
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT title, content, category, created_at FROM announcements ORDER BY created_at DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("created_at");
                String d = (ts != null) ? sdf.format(ts) : "";
                String cat = rs.getString("category");
                if (cat == null || cat.trim().isEmpty()) cat = "Genel";
                allItems.add(new AnnItem(rs.getString("title"), rs.getString("content"), cat, d));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void renderList() {
        listContainer.removeAll();
        int count = 0;
        for (AnnItem item : allItems) {
            if (!activeFilter.equals("Tümü") && !item.category.equalsIgnoreCase(activeFilter)) continue;
            listContainer.add(createAnnouncementCard(item));
            listContainer.add(Box.createVerticalStrut(12));
            count++;
        }
        if (count == 0) {
            JLabel empty = new JLabel("Bu kategoride henüz duyuru bulunmuyor.");
            empty.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            empty.setForeground(TEXT_MUTED);
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            listContainer.add(Box.createVerticalStrut(40));
            listContainer.add(empty);
        }
        listContainer.add(Box.createVerticalGlue());
        listContainer.revalidate();
        listContainer.repaint();
    }

    private JPanel createAnnouncementCard(AnnItem item) {
        JPanel card = new JPanel(new BorderLayout(16, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_BG);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(CARD_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(14, 18, 14, 18));

        // Sol: Kategori + Başlık + Özet
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);

        JPanel metaRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        metaRow.setOpaque(false);
        metaRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        Color catColor = getCategoryColor(item.category);
        JLabel badge = createBadge(item.category.toUpperCase(), catColor);
        JLabel dateLbl = new JLabel("   " + item.dateStr);
        dateLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        dateLbl.setForeground(TEXT_MUTED);
        metaRow.add(badge);
        metaRow.add(dateLbl);

        JLabel titleLbl = new JLabel(item.title != null ? item.title : "Duyuru");
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLbl.setForeground(TEXT_WHITE);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        String preview = item.content != null ? item.content.replace("\n", " ") : "";
        if (preview.length() > 110) preview = preview.substring(0, 107) + "...";
        JLabel contentLbl = new JLabel(preview);
        contentLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        contentLbl.setForeground(TEXT_MUTED);
        contentLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        left.add(metaRow);
        left.add(Box.createVerticalStrut(6));
        left.add(titleLbl);
        left.add(Box.createVerticalStrut(4));
        left.add(contentLbl);

        // Sağ: Kesilmeyen "Detayları Gör" Butonu
        JButton detailBtn = new JButton("Detayları Gör →") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(44, 34, 82));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setColor(ACCENT_PURPLE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        detailBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        detailBtn.setForeground(TEXT_WHITE);
        detailBtn.setFocusPainted(false);
        detailBtn.setContentAreaFilled(false);
        detailBtn.setBorderPainted(false);
        detailBtn.setPreferredSize(new Dimension(126, 34));
        detailBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        detailBtn.addActionListener(e -> openDetailModal(item));

        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(detailBtn);

        card.add(left, BorderLayout.CENTER);
        card.add(rightWrap, BorderLayout.EAST);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105));
        return card;
    }

    // =========================================================================
    // GÖRSEL BANNERLI MODERN DUYURU DETAY PENCERESİ
    // =========================================================================
    private void openDetailModal(AnnItem item) {
        JDialog d = new JDialog(this, item.title, ModalityType.APPLICATION_MODAL);
        d.setUndecorated(true);
        d.setBackground(new Color(0, 0, 0, 0));

        Color catColor = getCategoryColor(item.category);

        JPanel root = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(26, 20, 50));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.setColor(new Color(147, 51, 234));
                g2.setStroke(new BasicStroke(1.8f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.dispose();
            }
        };
        root.setOpaque(false);
        root.setPreferredSize(new Dimension(540, 440));

        // 1. ÜST GÖRSEL BANNER (Kategoriye Özel İllüstrasyonlu Kapak)
        JPanel banner = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Gradyan Kapak
                g2.setPaint(new GradientPaint(0, 0, catColor.darker().darker(), getWidth(), getHeight(), new Color(88, 28, 135)));
                g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 2, 18, 18);
                g2.fillRect(2, getHeight() - 18, getWidth() - 4, 18);

                // Dekoratif Işık Halkaları
                g2.setColor(new Color(255, 255, 255, 22));
                g2.fillOval(getWidth() - 140, -30, 180, 180);
                g2.fillOval(getWidth() - 200, 50, 110, 110);
                g2.setColor(new Color(255, 255, 255, 14));
                g2.fillOval(-40, 40, 140, 140);

                // Sağ Tarafta Kategoriye Özel Büyük Vektör İkon
                g2.setColor(new Color(255, 255, 255, 45));
                g2.setStroke(new BasicStroke(3f));
                int ix = getWidth() - 95, iy = 42;
                if (item.category.toLowerCase().contains("saat")) {
                    // Saat ikonu
                    g2.drawOval(ix, iy, 54, 54);
                    g2.drawLine(ix + 27, iy + 27, ix + 27, iy + 13);
                    g2.drawLine(ix + 27, iy + 27, ix + 39, iy + 32);
                } else if (item.category.toLowerCase().contains("etkinlik")) {
                    // Takvim ikonu
                    g2.drawRoundRect(ix, iy + 6, 54, 46, 8, 8);
                    g2.drawLine(ix, iy + 20, ix + 54, iy + 20);
                    g2.drawLine(ix + 16, iy, ix + 16, iy + 12);
                    g2.drawLine(ix + 38, iy, ix + 38, iy + 12);
                } else {
                    // Kitap / Duyuru ikonu
                    g2.drawRoundRect(ix, iy + 4, 26, 46, 4, 4);
                    g2.drawRoundRect(ix + 26, iy + 4, 26, 46, 4, 4);
                }
                g2.dispose();
            }
        };
        banner.setOpaque(false);
        banner.setPreferredSize(new Dimension(540, 138));
        banner.setBorder(new EmptyBorder(18, 24, 16, 24));

        JPanel bannerText = new JPanel();
        bannerText.setLayout(new BoxLayout(bannerText, BoxLayout.Y_AXIS));
        bannerText.setOpaque(false);

        JLabel bBadge = createBadge(item.category.toUpperCase(), catColor);
        bBadge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel bTitle = new JLabel("<html><body style='width: 360px;'>" + item.title + "</body></html>");
        bTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        bTitle.setForeground(Color.WHITE);
        bTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel bDate = new JLabel("Yayınlanma: " + (item.dateStr.isEmpty() ? "Güncel" : item.dateStr) + "  •  Kütüphane Yönetimi");
        bDate.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        bDate.setForeground(new Color(220, 212, 245));
        bDate.setAlignmentX(Component.LEFT_ALIGNMENT);

        bannerText.add(bBadge);
        bannerText.add(Box.createVerticalStrut(8));
        bannerText.add(bTitle);
        bannerText.add(Box.createVerticalStrut(6));
        bannerText.add(bDate);

        banner.add(bannerText, BorderLayout.CENTER);
        root.add(banner, BorderLayout.NORTH);

        // 2. ORTA: OKUNAKLI İÇERİK ALANI
        JTextArea area = new JTextArea(item.content != null ? item.content : "");
        area.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        area.setForeground(new Color(232, 228, 245));
        area.setBackground(new Color(26, 20, 50));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setBorder(new EmptyBorder(18, 24, 14, 24));

        JScrollPane contentSp = new JScrollPane(area);
        contentSp.setBorder(null);
        contentSp.setOpaque(false);
        contentSp.getViewport().setOpaque(false);
        root.add(contentSp, BorderLayout.CENTER);

        // 3. ALT: MODERN KAPAT BUTONU
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 14));
        foot.setOpaque(false);

        JButton closeBtn = new JButton("Kapat") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, ACCENT_PURPLE, getWidth(), 0, ACCENT_PINK));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        closeBtn.setForeground(Color.WHITE);
        closeBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        closeBtn.setFocusPainted(false);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setBorderPainted(false);
        closeBtn.setPreferredSize(new Dimension(110, 36));
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> d.dispose());

        foot.add(closeBtn);
        root.add(foot, BorderLayout.SOUTH);

        d.setContentPane(root);
        d.pack();
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    // =========================================================================
    // YARDIMCI BİLEŞENLER
    // =========================================================================
    private JButton createFilterButton(String cat) {
        JButton b = new JButton(cat) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean active = activeFilter.equals(cat);
                if (active) g2.setPaint(new GradientPaint(0, 0, ACCENT_PURPLE, getWidth(), 0, ACCENT_PINK));
                else g2.setColor(CARD_BG);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                if (!active) {
                    g2.setColor(CARD_BORDER);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setForeground(TEXT_WHITE);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(7, 16, 7, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> {
            activeFilter = cat;
            updateFilterStyles();
            renderList();
        });
        return b;
    }

    private void updateFilterStyles() {
        for (Map.Entry<String, JButton> e : filterBtns.entrySet()) {
            e.getValue().setForeground(activeFilter.equals(e.getKey()) ? Color.WHITE : TEXT_MUTED);
            e.getValue().repaint();
        }
    }

    private Color getCategoryColor(String cat) {
        String c = cat != null ? cat.toLowerCase() : "";
        if (c.contains("etkinlik")) return new Color(217, 70, 239);
        if (c.contains("saat")) return new Color(245, 158, 11);
        return new Color(59, 130, 246);
    }

    private JLabel createBadge(String text, Color bg) {
        JLabel l = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), 60));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setOpaque(false);
        l.setForeground(bg.brighter());
        l.setFont(new Font("Segoe UI", Font.BOLD, 10));
        l.setBorder(new EmptyBorder(3, 9, 3, 9));
        return l;
    }

    // Yatay scroll'u tamamen kilitleyen ve kartları pencere genişliğine uyduran panel
    private static class ScrollableListPanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 64; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}