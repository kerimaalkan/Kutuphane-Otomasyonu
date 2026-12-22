package kütüpotm;

import java.awt.Color;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class main {
    public static void main(String[] args) {
    	// TÜM POP-UP (JOptionPane) PENCERELERİNİ KOYU-MOR TEMAYA UYARLA
        Color bgCard = new Color(30, 24, 58);
        Color textWhite = new Color(245, 245, 247);
        Color accentPurple = new Color(147, 51, 234);
        Color borderPurple = new Color(88, 68, 145);

        UIManager.put("OptionPane.background", bgCard);
        UIManager.put("Panel.background", bgCard);
        UIManager.put("OptionPane.messageForeground", textWhite);
        UIManager.put("OptionPane.messageFont", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("OptionPane.buttonFont", new Font("Segoe UI", Font.BOLD, 13));

        // Gri "OK" butonunu mor, modern butona çevir
        UIManager.put("Button.background", accentPurple);
        UIManager.put("Button.foreground", textWhite);
        UIManager.put("Button.select", new Color(126, 34, 206));
        UIManager.put("Button.focus", new Color(0, 0, 0, 0));
        UIManager.put("Button.border", BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(borderPurple, 1),
            BorderFactory.createEmptyBorder(7, 22, 7, 22)
        ));

        // İngilizce buton yazılarını Türkçeleştir
        UIManager.put("OptionPane.okButtonText", "Tamam");
        UIManager.put("OptionPane.yesButtonText", "Evet");
        UIManager.put("OptionPane.noButtonText", "Hayır");
        UIManager.put("OptionPane.cancelButtonText", "İptal");
        SwingUtilities.invokeLater(() -> new LibraryApp());
    }
}