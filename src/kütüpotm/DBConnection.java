package kütüpotm;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/kutuphane_db?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Europe/Istanbul";
    private static final String DEFAULT_USER = "root";
    private static final String CONFIG_FILE = "db.properties";

    private static String url;
    private static String user;
    private static String pass;
    private static boolean loaded = false;

    private static synchronized void loadConfig() {
        if (loaded) {
            return;
        }
        Properties props = new Properties();
        File file = new File(CONFIG_FILE);
        if (file.exists()) {
            try (FileInputStream fis = new FileInputStream(file)) {
                props.load(fis);
            } catch (IOException e) {
                throw new RuntimeException("db.properties dosyası okunamadı: " + e.getMessage(), e);
            }
        }

        url = firstNonEmpty(props.getProperty("db.url"), System.getenv("DB_URL"), DEFAULT_URL);
        user = firstNonEmpty(props.getProperty("db.user"), System.getenv("DB_USER"), DEFAULT_USER);
        pass = firstNonEmpty(props.getProperty("db.password"), System.getenv("DB_PASSWORD"), "");
        loaded = true;
    }

    private static String firstNonEmpty(String... values) {
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }
        return "";
    }

    public static Connection getConnection() throws SQLException {
        loadConfig();
        return DriverManager.getConnection(url, user, pass);
    }
}
