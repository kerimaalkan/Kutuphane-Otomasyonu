package kütüpotm;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class StudyAreaPanel extends JPanel {

    // Mevcut Koyu-Mor Tema Renkleri
    private static final Color BG_DARK = new Color(19, 15, 38);
    private static final Color CARD_BG = new Color(30, 24, 58);
    private static final Color CARD_BORDER = new Color(58, 46, 98);
    private static final Color ACCENT_PURPLE = new Color(147, 51, 234);
    private static final Color ACCENT_PINK = new Color(217, 70, 239);
    private static final Color TEXT_WHITE = new Color(245, 245, 247);
    private static final Color TEXT_MUTED = new Color(165, 158, 190);

    // Masa Durum Renkleri
    private static final Color COL_AVAIL = new Color(34, 197, 94);     // Yeşil (Boş)
    private static final Color COL_BOOKED = new Color(239, 68, 68);    // Kırmızı (Dolu)
    private static final Color COL_SELECTED = new Color(250, 204, 21); // Sarı (Seçili)
    private static final Color COL_MINE = new Color(59, 130, 246);     // Mavi (Benim)

    private final int currentUserId;
    private final boolean isAdmin;

    private JComboBox<String> floorCombo, dateCombo, slotCombo;
    private JLabel statAvailLbl, statBookedLbl, statSelLbl, statMineLbl;
    private JLabel detailTitleLbl, detailSubLbl, detailSpecsLbl, detailOwnerLbl, footerInfoLbl;
    private JTextField adminUserIdField;
    private JButton confirmBtn, cancelBtn;
    private final RoundedToggleBtn[] slotBtns = new RoundedToggleBtn[4];
    private final String[] TIME_SLOTS = {"09:00 - 11:00", "11:00 - 13:00", "13:00 - 16:00", "16:00 - 18:00"};

    private final Map<Integer, DeskButton> deskButtons = new HashMap<>();
    private final Map<Integer, ReservationInfo> currentReservations = new HashMap<>();
    private int selectedDesk = -1;

    private static class ReservationInfo {
        int resId, userId;
        String userName;
        ReservationInfo(int r, int u, String n) { resId = r; userId = u; userName = n; }
    }

    public StudyAreaPanel(int currentUserId, boolean isAdmin) {
        this.currentUserId = currentUserId;
        this.isAdmin = isAdmin;

        setLayout(new BorderLayout(16, 16));
        setBackground(BG_DARK);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(createTopFilterBar(), BorderLayout.NORTH);

        JPanel centerSplit = new JPanel(new BorderLayout(16, 0));
        centerSplit.setOpaque(false);
        centerSplit.add(createFloorPlanCard(), BorderLayout.CENTER);
        centerSplit.add(createDetailCard(), BorderLayout.EAST);
        add(centerSplit, BorderLayout.CENTER);

        loadReservations();
    }

    // =========================================================================
    // 1. ÜST FİLTRE VE MODERN ROZET BARI
    // =========================================================================
    private JPanel createTopFilterBar() {
        JPanel card = createRoundedPanel(new BorderLayout(0, 14));

        JPanel filters = new JPanel(new GridLayout(1, 3, 14, 0));
        filters.setOpaque(false);

        floorCombo = styledCombo(new String[]{"1. Kat (Sessiz Çalışma Alanı & Orta Oda)", "2. Kat (Grup & Bilgisayar Alanı)"});

        String[] dates = new String[7];
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        LocalDate today = LocalDate.now();
        for (int i = 0; i < 7; i++) {
            LocalDate d = today.plusDays(i);
            dates[i] = (i == 0 ? "Bugün (" : (i == 1 ? "Yarın (" : "")) + d.format(fmt) + (i <= 1 ? ")" : "");
        }
        dateCombo = styledCombo(dates);
        slotCombo = styledCombo(TIME_SLOTS);
        slotCombo.setSelectedIndex(2);

        floorCombo.addActionListener(e -> {
            clearSelection();
            loadReservations();
        });
        dateCombo.addActionListener(e -> loadReservations());
        slotCombo.addActionListener(e -> {
            syncSlotButtons();
            loadReservations();
        });

        filters.add(wrapLabel("Kat Seçimi", floorCombo));
        filters.add(wrapLabel("Tarih", dateCombo));
        filters.add(wrapLabel("Saat Aralığı", slotCombo));

        // Modern Koyu Hap (Pill) Rozetler
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        legend.setOpaque(false);
        statAvailLbl = createLegendPill("Müsait (0)", COL_AVAIL, new Color(20, 56, 42));
        statBookedLbl = createLegendPill("Dolu / Rezerve (0)", COL_BOOKED, new Color(64, 24, 34));
        statSelLbl = createLegendPill("Seçili (Yok)", COL_SELECTED, new Color(66, 54, 20));
        statMineLbl = createLegendPill(isAdmin ? "Yönetici Yetkisi Aktif" : "Benim Rezervasyonum (0)", COL_MINE, new Color(24, 42, 74));

        legend.add(statAvailLbl);
        legend.add(statBookedLbl);
        legend.add(statSelLbl);
        legend.add(statMineLbl);

        card.add(filters, BorderLayout.NORTH);
        card.add(legend, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createFloorPlanCard() {
        JPanel card = createRoundedPanel(new BorderLayout(0, 12));
        card.add(createSectionHeader("Kat Planı ve Masa Yerleşimi", "Seçmek için masaya, seçimi kaldırmak için boş alana veya aynı masaya tıklayın"), BorderLayout.NORTH);

        final Map<Integer, Rectangle> baseBounds = new HashMap<>();

        JPanel floorCanvas = new JPanel(null) {
            private final double BASE_W = 705.0;
            private final double BASE_H = 472.0;

            private double getScale() {
                if (getWidth() <= 0 || getHeight() <= 0) return 1.0;
                return Math.min(getWidth() / BASE_W, getHeight() / BASE_H);
            }

            @Override
            public void doLayout() {
                double scale = getScale();
                int offsetX = (int) ((getWidth() - BASE_W * scale) / 2.0);
                int offsetY = (int) ((getHeight() - BASE_H * scale) / 2.0);
                int fontSize = Math.max(10, (int) Math.round(11.5 * scale));

                for (Map.Entry<Integer, DeskButton> entry : deskButtons.entrySet()) {
                    Rectangle r = baseBounds.get(entry.getKey());
                    if (r == null) continue;
                    DeskButton btn = entry.getValue();
                    btn.setBounds(
                        offsetX + (int) Math.round(r.x * scale),
                        offsetY + (int) Math.round(r.y * scale),
                        (int) Math.round(r.width * scale),
                        (int) Math.round(r.height * scale)
                    );
                    btn.setFont(new Font("Segoe UI", Font.BOLD, fontSize));
                }
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                double scale = getScale();
                int offsetX = (int) ((getWidth() - BASE_W * scale) / 2.0);
                int offsetY = (int) ((getHeight() - BASE_H * scale) / 2.0);
                g2.translate(offsetX, offsetY);
                g2.scale(scale, scale);

                // 1. Zemin (Koyu Mimari Döşeme)
                g2.setColor(new Color(24, 22, 42));
                g2.fillRoundRect(14, 14, 676, 438, 12, 12);

                // İnce zemin ızgarası
                g2.setColor(new Color(255, 255, 255, 7));
                for (int gx = 34; gx < 680; gx += 28) g2.drawLine(gx, 16, gx, 450);
                for (int gy = 34; gy < 450; gy += 28) g2.drawLine(16, gy, 688, gy);

                // 2. Üst Pencereler ve İçeri Sızan Işık Hüzmeleri
                for (int wx = 44; wx <= 560; wx += 92) {
                    GradientPaint lightRay = new GradientPaint(wx, 18, new Color(147, 197, 253, 38), wx, 90, new Color(147, 197, 253, 0));
                    g2.setPaint(lightRay);
                    g2.fillRect(wx - 4, 18, 76, 72);
                    g2.setColor(new Color(147, 197, 253, 180));
                    g2.fillRect(wx, 11, 68, 6);
                }

                // 3. Kalın Mimari Dış Duvarlar
                g2.setColor(new Color(74, 68, 108));
                g2.setStroke(new BasicStroke(6f));
                g2.drawRoundRect(14, 14, 676, 438, 10, 10);
                g2.setColor(new Color(115, 108, 155));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(11, 11, 682, 444, 12, 12);

                // 4. Sol ve Sağ Kitaplıklar
                drawBookshelf(g2, 20, 50, 16, 136);
                drawBookshelf(g2, 20, 245, 16, 145);
                drawBookshelf(g2, 668, 50, 16, 136);
                drawBookshelf(g2, 668, 245, 16, 145);

                // 5. ORTA ÇALIŞMA ODASI
                g2.setColor(new Color(34, 31, 58));
                g2.fillRoundRect(284, 22, 168, 186, 8, 8);
                g2.setColor(new Color(88, 82, 126));
                g2.setStroke(new BasicStroke(4f));
                g2.drawRoundRect(284, 22, 168, 186, 8, 8);
                g2.setColor(new Color(24, 22, 42));
                g2.fillRect(344, 204, 48, 8);
                g2.setColor(new Color(148, 163, 184));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawLine(344, 208, 392, 208);

                g2.setColor(new Color(185, 180, 215));
                g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                g2.drawString("ORTA ODA (GRUP)", 318, 44);

                // 6. BİLGİSAYAR & KABİN ALANI
                g2.setColor(new Color(30, 27, 52));
                g2.fillRoundRect(468, 222, 188, 202, 10, 10);
                g2.setColor(new Color(74, 68, 108));
                g2.setStroke(new BasicStroke(3f));
                g2.drawRoundRect(468, 222, 188, 202, 10, 10);
                g2.setColor(new Color(175, 170, 205));
                g2.drawString("BİLGİSAYAR & KABİN ALANI", 492, 242);

                // Sol Alan Etiketi
                g2.setColor(new Color(165, 160, 195));
                g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                g2.drawString("SESSİZ ÇALIŞMA ALANI", 64, 174);

                // 7. Sandalyeler
                int[][] singleChairs = {
                    {81, 95}, {161, 95}, {81, 147}, {161, 147},
                    {81, 235}, {161, 235}, {81, 287}, {161, 287},
                    {81, 375}, {161, 375}, {81, 427}, {161, 427},
                    {317, 307}, {399, 307},
                    {510, 114}, {600, 114}
                };
                for (int[] c : singleChairs) drawChair(g2, c[0], c[1], 20, 8);

                for (int my : new int[]{72, 134}) {
                    drawChair(g2, 330, my - 10, 22, 7); drawChair(g2, 378, my - 10, 22, 7);
                    drawChair(g2, 330, my + 51, 22, 7); drawChair(g2, 378, my + 51, 22, 7);
                    drawChair(g2, 297, my + 14, 7, 20); drawChair(g2, 430, my + 14, 7, 20);
                }

                for (int my : new int[]{262, 338}) {
                    drawChair(g2, 508, my - 10, 22, 7); drawChair(g2, 551, my - 10, 22, 7); drawChair(g2, 594, my - 10, 22, 7);
                    drawChair(g2, 508, my + 59, 22, 7); drawChair(g2, 551, my + 59, 22, 7); drawChair(g2, 594, my + 59, 22, 7);
                }

                // 8. Saksı Bitkileri
                drawPlant(g2, 252, 44);
                drawPlant(g2, 256, 188);
                drawPlant(g2, 240, 422);
                drawPlant(g2, 432, 422);

                // 9. Çift Kanatlı Mimari Giriş Kapısı
                g2.setColor(new Color(24, 22, 42));
                g2.fillRect(306, 446, 92, 12);
                g2.setColor(new Color(148, 163, 184, 150));
                g2.setStroke(new BasicStroke(1.8f));
                g2.drawLine(306, 452, 306, 408);
                g2.drawLine(398, 452, 398, 408);
                g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{4, 3}, 0));
                g2.drawArc(262, 408, 88, 88, 0, 90);
                g2.drawArc(354, 408, 88, 88, 90, 90);

                g2.setColor(new Color(195, 190, 220));
                g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                g2.drawString("GİRİŞ KAPISI", 318, 465);

                g2.dispose();
            }

            private void drawBookshelf(Graphics2D g2, int x, int y, int w, int h) {
                g2.setColor(new Color(52, 46, 82));
                g2.fillRoundRect(x, y, w, h, 4, 4);
                g2.setColor(new Color(90, 82, 130));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(x, y, w, h, 4, 4);
                for (int sy = y + 16; sy < y + h - 8; sy += 16) g2.drawLine(x + 2, sy, x + w - 2, sy);
            }

            private void drawChair(Graphics2D g2, int x, int y, int w, int h) {
                g2.setColor(new Color(72, 76, 104));
                g2.fillRoundRect(x, y, w, h, 5, 5);
                g2.setColor(new Color(110, 115, 148));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(x, y, w, h, 5, 5);
            }

            private void drawPlant(Graphics2D g2, int cx, int cy) {
                g2.setColor(new Color(40, 36, 62));
                g2.fillOval(cx - 12, cy - 12, 24, 24);
                g2.setColor(new Color(34, 139, 94));
                for (int a = 0; a < 360; a += 45) {
                    double rad = Math.toRadians(a);
                    int lx = cx + (int) (Math.cos(rad) * 9);
                    int ly = cy + (int) (Math.sin(rad) * 9);
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.drawLine(cx, cy, lx, ly);
                }
                g2.setColor(new Color(74, 222, 128));
                g2.fillOval(cx - 3, cy - 3, 6, 6);
            }
        };
        floorCanvas.setOpaque(false);

        floorCanvas.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { clearSelection(); }
        });

        int[][] leftCoords = {
            {55, 50}, {135, 50}, {55, 102}, {135, 102},
            {55, 190}, {135, 190}, {55, 242}, {135, 242},
            {55, 330}, {135, 330}, {55, 382}, {135, 382}
        };
        for (int i = 0; i < leftCoords.length; i++) {
            addDesk(floorCanvas, baseBounds, i + 1, leftCoords[i][0], leftCoords[i][1], 72, 42);
        }
        addDesk(floorCanvas, baseBounds, 13, 308, 72, 118, 48);
        addDesk(floorCanvas, baseBounds, 14, 308, 134, 118, 48);
        addDesk(floorCanvas, baseBounds, 15, 290, 260, 74, 44);
        addDesk(floorCanvas, baseBounds, 16, 372, 260, 74, 44);
        addDesk(floorCanvas, baseBounds, 17, 480, 65, 80, 46);
        addDesk(floorCanvas, baseBounds, 18, 570, 65, 80, 46);
        addDesk(floorCanvas, baseBounds, 19, 488, 262, 148, 56);
        addDesk(floorCanvas, baseBounds, 20, 488, 338, 148, 56);

        card.add(floorCanvas, BorderLayout.CENTER);
        return card;
    }

    private void addDesk(JPanel canvas, Map<Integer, Rectangle> baseBounds, int deskNo, int x, int y, int w, int h) {
        DeskButton btn = new DeskButton(deskNo);
        baseBounds.put(deskNo, new Rectangle(x, y, w, h));
        btn.addActionListener(e -> {
            if (selectedDesk == deskNo) clearSelection();
            else selectDesk(deskNo);
        });
        deskButtons.put(deskNo, btn);
        canvas.add(btn);
    }

    // =========================================================================
    // 3. SAĞ PANEL: MODERN & KOMPAKT MASA DETAYLARI
    // =========================================================================
    private JPanel createDetailCard() {
        JPanel card = createRoundedPanel(new BorderLayout(0, 14));
        card.setPreferredSize(new Dimension(325, 0));

        // Üst: Vurgu Çizgili Başlık + Özellikler Kutusu
        JPanel topBox = new JPanel();
        topBox.setLayout(new BoxLayout(topBox, BoxLayout.Y_AXIS));
        topBox.setOpaque(false);

        detailTitleLbl = new JLabel("Masa Seçin");
        detailTitleLbl.setFont(new Font("Segoe UI", Font.BOLD, 19));
        detailTitleLbl.setForeground(TEXT_WHITE);
        detailTitleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        detailSubLbl = new JLabel("Soldaki plandan bir masaya tıklayın");
        detailSubLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        detailSubLbl.setForeground(new Color(192, 132, 252));
        detailSubLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Özellikleri şık bir alt kutuda göster
        JPanel specBox = new JPanel(new BorderLayout(0, 8));
        specBox.setBackground(new Color(23, 18, 46));
        specBox.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(52, 42, 88), 1),
            new EmptyBorder(12, 14, 12, 14)
        ));
        specBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        specBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 145));

        detailSpecsLbl = new JLabel("<html><font color='#A59EBE'>Masa özellikleri burada görünecektir.</font></html>");
        detailSpecsLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        detailOwnerLbl = new JLabel("Durum: Seçim bekleniyor");
        detailOwnerLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        detailOwnerLbl.setForeground(TEXT_MUTED);

        specBox.add(detailSpecsLbl, BorderLayout.CENTER);
        specBox.add(detailOwnerLbl, BorderLayout.SOUTH);

        topBox.add(detailTitleLbl);
        topBox.add(Box.createVerticalStrut(3));
        topBox.add(detailSubLbl);
        topBox.add(Box.createVerticalStrut(14));
        topBox.add(specBox);
        topBox.add(Box.createVerticalStrut(18));

        // Kompakt Saat Slotları (Artık ekranı kaplayan dev kareler değil!)
        JLabel slotTitle = new JLabel("Masa Slotu Seçin:");
        slotTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        slotTitle.setForeground(TEXT_WHITE);
        slotTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        topBox.add(slotTitle);
        topBox.add(Box.createVerticalStrut(8));

        JPanel slotGrid = new JPanel(new GridLayout(2, 2, 10, 10));
        slotGrid.setOpaque(false);
        slotGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        slotGrid.setPreferredSize(new Dimension(285, 92));
        slotGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            RoundedToggleBtn b = new RoundedToggleBtn(TIME_SLOTS[i]);
            b.addActionListener(e -> {
                slotCombo.setSelectedIndex(idx);
                syncSlotButtons();
                loadReservations();
            });
            slotBtns[i] = b;
            slotGrid.add(b);
        }
        syncSlotButtons();
        topBox.add(slotGrid);

        // Alt: Yönetici Üye ID + Modern Yuvarlak Butonlar
        JPanel bottomBox = new JPanel();
        bottomBox.setLayout(new BoxLayout(bottomBox, BoxLayout.Y_AXIS));
        bottomBox.setOpaque(false);

        if (isAdmin) {
            adminUserIdField = new JTextField();
            adminUserIdField.setBackground(new Color(24, 19, 46));
            adminUserIdField.setForeground(TEXT_WHITE);
            adminUserIdField.setCaretColor(TEXT_WHITE);
            adminUserIdField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            adminUserIdField.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(CARD_BORDER, 1), new EmptyBorder(6, 10, 6, 10)
            ));
            JPanel admWrap = wrapLabel("Rezerve Edilecek Üye ID (Admin)", adminUserIdField);
            admWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
            admWrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
            bottomBox.add(admWrap);
            bottomBox.add(Box.createVerticalStrut(10));
        }

        confirmBtn = createActionBtn("Rezervasyonu Onayla", ACCENT_PURPLE, ACCENT_PINK);
        confirmBtn.setEnabled(false);
        confirmBtn.addActionListener(e -> handleConfirm());

        cancelBtn = createActionBtn("Rezervasyonu İptal Et", new Color(220, 38, 38), new Color(185, 28, 28));
        cancelBtn.setVisible(false);
        cancelBtn.addActionListener(e -> handleCancel());

        footerInfoLbl = new JLabel("Maksimum rezervasyon süresi 3 saattir.");
        footerInfoLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        footerInfoLbl.setForeground(TEXT_MUTED);
        footerInfoLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        bottomBox.add(confirmBtn);
        bottomBox.add(Box.createVerticalStrut(8));
        bottomBox.add(cancelBtn);
        bottomBox.add(Box.createVerticalStrut(10));
        bottomBox.add(footerInfoLbl);

        card.add(topBox, BorderLayout.NORTH);
        card.add(bottomBox, BorderLayout.SOUTH);
        return card;
    }

    // =========================================================================
    // 4. VERİTABANI VE MASA SEÇİM MANTIĞI (KAT BAZLI)
    // =========================================================================
    private int getSelectedFloor() {
        return floorCombo.getSelectedIndex() + 1;
    }

    private String getSelectedDateStr() {
        String raw = String.valueOf(dateCombo.getSelectedItem());
        if (raw.contains("(")) return raw.substring(raw.indexOf("(") + 1, raw.indexOf(")"));
        return raw;
    }

    public void loadReservations() {
        currentReservations.clear();
        int floor = getSelectedFloor();
        String dateStr = getSelectedDateStr();
        String slotStr = String.valueOf(slotCombo.getSelectedItem());

        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT r.res_id, r.desk_no, r.user_id, u.full_name, u.username " +
                 "FROM study_reservations r JOIN users u ON r.user_id = u.user_id " +
                 "WHERE r.floor=? AND r.res_date=? AND r.time_slot=? AND r.status='ACTIVE'")) {
            ps.setInt(1, floor);
            ps.setString(2, dateStr);
            ps.setString(3, slotStr);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                currentReservations.put(
                    rs.getInt("desk_no"),
                    new ReservationInfo(rs.getInt("res_id"), rs.getInt("user_id"), rs.getString("full_name") + " (@" + rs.getString("username") + ")")
                );
            }
        } catch (Exception ex) { ex.printStackTrace(); }

        updateDeskColors();
        if (selectedDesk != -1) selectDesk(selectedDesk);
    }

    private void clearSelection() {
        selectedDesk = -1;
        detailTitleLbl.setText("Masa Seçin");
        detailSubLbl.setText("Soldaki plandan bir masaya tıklayın");
        detailSpecsLbl.setText("<html><font color='#A59EBE'>Masa özellikleri burada görünecektir.</font></html>");
        detailOwnerLbl.setForeground(TEXT_MUTED);
        detailOwnerLbl.setText("Durum: Seçim bekleniyor");
        confirmBtn.setEnabled(false);
        cancelBtn.setVisible(false);
        footerInfoLbl.setText("Maksimum rezervasyon süresi 3 saattir.");
        updateDeskColors();
    }

    private void updateDeskColors() {
        int avail = 0, booked = 0, mine = 0;
        for (Map.Entry<Integer, DeskButton> entry : deskButtons.entrySet()) {
            int no = entry.getKey();
            DeskButton btn = entry.getValue();
            ReservationInfo info = currentReservations.get(no);

            if (no == selectedDesk) {
                btn.setStatusColor(COL_SELECTED, Color.BLACK);
            } else if (info != null) {
                if (!isAdmin && info.userId == currentUserId) {
                    btn.setStatusColor(COL_MINE, TEXT_WHITE);
                    mine++;
                } else {
                    btn.setStatusColor(COL_BOOKED, TEXT_WHITE);
                }
                booked++;
            } else {
                btn.setStatusColor(COL_AVAIL, new Color(15, 25, 20));
                avail++;
            }
        }
        statAvailLbl.setText("● Müsait (" + avail + ")");
        statBookedLbl.setText("● Dolu / Rezerve (" + booked + ")");
        statSelLbl.setText("● Seçili (" + (selectedDesk == -1 ? "Yok" : "Masa " + selectedDesk) + ")");
        if (!isAdmin) statMineLbl.setText("● Benim Rezervasyonum (" + mine + ")");
    }

    private void selectDesk(int deskNo) {
        this.selectedDesk = deskNo;
        updateDeskColors();

        String areaType, specs;
        if (deskNo == 13 || deskNo == 14) {
            areaType = getSelectedFloor() + ". Kat • Orta Oda - 4 Kişilik Grup Masası";
            specs = "• 4x Priz (220V) & USB<br>• Yüksek Hızlı Wi-Fi<br>• Beyaz Yazı Tahtası<br>• Ses Yalıtımlı Camlı Oda";
        } else if (deskNo == 19 || deskNo == 20) {
            areaType = getSelectedFloor() + ". Kat • Bilgisayar & Kabin Alanı";
            specs = "• Priz (220V)<br>• 27\" Harici Monitör (HDMI)<br>• Yüksek Hızlı Wi-Fi<br>• Ergonomik Koltuk";
        } else if (deskNo == 17 || deskNo == 18 || deskNo <= 4) {
            areaType = getSelectedFloor() + ". Kat • Tek Kişilik - Cam Kenarı";
            specs = "• Priz (220V)<br>• Yüksek Hızlı Wi-Fi<br>• Sessiz Alan<br>• Doğal Gün Işığı";
        } else {
            areaType = getSelectedFloor() + ". Kat • Tek Kişilik - Sessiz Alan";
            specs = "• Priz (220V)<br>• Yüksek Hızlı Wi-Fi<br>• Sessiz Çalışma Bölgesi<br>• Ergonomik Koltuk";
        }

        detailTitleLbl.setText("Masa " + deskNo + " Detayları");
        detailSubLbl.setText(areaType);
        detailSpecsLbl.setText("<html><font color='#D1CBE0'>" + specs + "</font></html>");

        ReservationInfo info = currentReservations.get(deskNo);
        if (info != null) {
            detailOwnerLbl.setForeground(info.userId == currentUserId ? COL_MINE : COL_BOOKED);
            detailOwnerLbl.setText("Durum: DOLU — " + info.userName);
            confirmBtn.setEnabled(false);
            cancelBtn.setVisible(isAdmin || info.userId == currentUserId);
        } else {
            detailOwnerLbl.setForeground(COL_AVAIL);
            detailOwnerLbl.setText("Durum: MÜSAİT (Rezerve Edilebilir)");
            confirmBtn.setEnabled(true);
            cancelBtn.setVisible(false);
        }

        footerInfoLbl.setText(getSelectedDateStr() + " • " + slotCombo.getSelectedItem() + " | " + getSelectedFloor() + ". Kat, Masa " + deskNo);
    }

    private void handleConfirm() {
        if (selectedDesk == -1) return;
        int targetUserId = currentUserId;
        if (isAdmin) {
            try {
                targetUserId = Integer.parseInt(adminUserIdField.getText().trim());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Lütfen rezervasyon yapılacak geçerli bir Üye ID girin.");
                return;
            }
        }

        int bookedDesk = selectedDesk;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO study_reservations (floor, desk_no, user_id, res_date, time_slot, status) VALUES (?,?,?,?,?,'ACTIVE')")) {
            ps.setInt(1, getSelectedFloor());
            ps.setInt(2, bookedDesk);
            ps.setInt(3, targetUserId);
            ps.setString(4, getSelectedDateStr());
            ps.setString(5, String.valueOf(slotCombo.getSelectedItem()));
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, getSelectedFloor() + ". Kat Masa " + bookedDesk + " başarıyla rezerve edildi!");
            clearSelection(); // Onaydan sonra sarı kalksın, mavi/kırmızı görünsün
            loadReservations();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Rezervasyon hatası (Üye ID geçersiz olabilir):\n" + ex.getMessage());
        }
    }

    private void handleCancel() {
        ReservationInfo info = currentReservations.get(selectedDesk);
        if (info == null) return;
        int cancelledDesk = selectedDesk;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE study_reservations SET status='CANCELLED' WHERE res_id=?")) {
            ps.setInt(1, info.resId);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, getSelectedFloor() + ". Kat Masa " + cancelledDesk + " rezervasyonu iptal edildi.");
            clearSelection();
            loadReservations();
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    private void syncSlotButtons() {
        int sel = slotCombo.getSelectedIndex();
        for (int i = 0; i < 4; i++) {
            if (slotBtns[i] != null) slotBtns[i].setSelectedState(i == sel);
        }
    }

    // =========================================================================
    // MODERN UI YARDIMCILARI
    // =========================================================================
    private JPanel createSectionHeader(String title, String subtitle) {
        JPanel wrapper = new JPanel(new BorderLayout(10, 0));
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(56, 44, 96)),
            new EmptyBorder(0, 0, 8, 0)
        ));
        JPanel bar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, ACCENT_PINK, 0, getHeight(), ACCENT_PURPLE));
                g2.fillRoundRect(0, 2, 4, getHeight() - 4, 4, 4);
                g2.dispose();
            }
        };
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(5, 0));

        JPanel txt = new JPanel(new GridLayout(2, 1, 0, 2));
        txt.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 16));
        t.setForeground(TEXT_WHITE);
        JLabel s = new JLabel(subtitle);
        s.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        s.setForeground(TEXT_MUTED);
        txt.add(t); txt.add(s);

        wrapper.add(bar, BorderLayout.WEST);
        wrapper.add(txt, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createRoundedPanel(LayoutManager lm) {
        JPanel p = new JPanel(lm) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_BG);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.setColor(CARD_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(16, 18, 16, 18));
        return p;
    }

    private JComboBox<String> styledCombo(String[] items) {
        JComboBox<String> cb = new JComboBox<>(items);
        cb.setBackground(new Color(24, 19, 46));
        cb.setForeground(TEXT_WHITE);
        cb.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cb.setFocusable(false);
        cb.setBorder(new LineBorder(CARD_BORDER, 1));
        cb.setPreferredSize(new Dimension(0, 34));
        cb.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                l.setBackground(isSelected ? ACCENT_PURPLE : new Color(24, 19, 46));
                l.setForeground(TEXT_WHITE);
                l.setBorder(new EmptyBorder(6, 10, 6, 10));
                return l;
            }
        });
        return cb;
    }

    private JPanel wrapLabel(String title, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        JLabel l = new JLabel(title);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        l.setForeground(new Color(195, 188, 220));
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private JLabel createLegendPill(String text, Color fg, Color bg) {
        JLabel l = new JLabel("● " + text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setOpaque(false);
        l.setForeground(fg);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setBorder(new EmptyBorder(4, 10, 4, 10));
        return l;
    }

    private JButton createActionBtn(String text, Color c1, Color c2) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (!isEnabled()) g2.setColor(new Color(65, 58, 95));
                else g2.setPaint(new GradientPaint(0, 0, c1, getWidth(), 0, c2));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(TEXT_WHITE);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        b.setPreferredSize(new Dimension(280, 40));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        return b;
    }

    private static class RoundedToggleBtn extends JButton {
        private boolean selectedState = false;
        RoundedToggleBtn(String text) {
            super(text);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        void setSelectedState(boolean sel) {
            this.selectedState = sel;
            setForeground(sel ? TEXT_WHITE : TEXT_MUTED);
            repaint();
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(selectedState ? ACCENT_PURPLE : new Color(24, 19, 46));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.setColor(selectedState ? new Color(216, 180, 254) : CARD_BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class DeskButton extends JButton {
        private Color accent = COL_AVAIL;
        DeskButton(int no) {
            super("Masa " + no);
            setMargin(new Insets(0, 0, 0, 0));
            setFont(new Font("Segoe UI", Font.BOLD, 11));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        void setStatusColor(Color bg, Color fg) {
            this.accent = bg;
            setForeground(TEXT_WHITE);
            repaint();
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Seçiliyse (sarı) dışa hafif parlama halkası
            if (accent.equals(COL_SELECTED)) {
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 65));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            }

            // Yarı saydam koyu cam dolgu
            g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 85));
            g2.fillRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 10, 10);

            // Parlak neon çerçeve
            g2.setColor(accent);
            g2.setStroke(new BasicStroke(accent.equals(COL_SELECTED) ? 2.2f : 1.5f));
            g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 10, 10);

            g2.dispose();
            super.paintComponent(g);
        }
    }
}