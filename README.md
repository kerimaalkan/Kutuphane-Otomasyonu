# That's The Book, Take A Look — Kütüphane Otomasyon Sistemi

Java Swing ve MySQL 8.0 kullanılarak geliştirilmiş, modern koyu-mor temalı masaüstü kütüphane otomasyon sistemidir. Geniş kitap kataloğu, ödünç/iade ve ceza takibi, çalışma alanı masa rezervasyonu, kitap bağışı, yorum/puanlama ve kapsamlı yönetici paneli içerir.

## Ekran Görüntüleri

### Kullanıcı Paneli — Genel Bakış (Dashboard)
![Kullanıcı Paneli Genel Bakış](screenshots/user-dashboard.jpg)

### Kitap Detay & Okuyucu Yorumları
![Kitap Detay ve Okuyucu Yorumları](screenshots/book-detail-reviews.png)

### Çalışma Alanı — Kat Planı & Masa Rezervasyonu
![Çalışma Alanı Masa Rezervasyonu](screenshots/study-area.png)

### Yönetici Paneli — Genel Bakış (Dashboard)
![Yönetici Paneli Genel Bakış](screenshots/admin-dashboard.png)

### Yönetici Paneli — Kitap & Kopya Yönetimi
![Yönetici Paneli Kitap ve Kopya Yönetimi](screenshots/admin-inventory.png)

### Yönetici Paneli — Kitap Bağışları
![Yönetici Paneli Kitap Bağışları](screenshots/admin-donations.png)

## Özellikler

### Giriş & Kayıt Ekranı
- Kullanıcı girişi ve yeni üye kayıt formu (tek ekranda sekme geçişli)
- Şifre göster/gizle desteği
- Giriş yapmadan önce güncel **Duyurular** penceresini görüntüleme

### Kullanıcı Paneli (`UserPanel`)
- **Panelim (Genel Bakış):** Aktif ödünç sayısı, okunan kitaplar, rezervasyonlar, yapılan yorumlar ve kişisel öneriler
- **Keşfet:** 33.000+ kitaplık katalogda kategori filtresi, sıralama, arama ve kitap detay sayfası
- **Ödünç Aldıklarım:** Aktif ödünçler, son teslim tarihi, gecikme cezası takibi, süre uzatma ve iade
- **Kitap Rezervasyonlarım:** Stokta olmayan kitaplar için rezervasyon kuyruğu takibi
- **Kitap Yorumlarım:** Yıldızlı puanlama (buçuklu puan destekli), yorum yapma ve beğeni sistemi
- **Okuma Geçmişim & Okuma Listelerim:** İade edilen kitaplar ve kişisel okuma/favori listeleri
- **Kitap Bağışla:** Kullanıcıların kütüphaneye kitap bağış talebi göndermesi
- **Çalışma Alanı:** 2 katlı (Sessiz Çalışma Alanı & Grup/Bilgisayar Alanı) tarih ve saat aralığı seçmeli masa rezervasyonu
- **Duyurular:** Kategori filtreli kütüphane duyuruları
- **Profil & Ayarlar:** Hesap bilgileri ve sürükle-bırak destekli profil fotoğrafı (avatar) güncelleme

### Yönetici Paneli (`AdminPanel`)
- **Genel Bakış (Dashboard):** Toplam kitap, kayıtlı üye, aktif ödünç ve geciken iade KPI kartları ile özet tablolar
- **Kitap & Kopya Yönetimi:** Kitap ekleme/düzenleme/silme, stok ve fiziksel kopya/barkod yönetimi
- **Ödünç, İade & Ceza:** Tüm ödünç işlemleri, iade alma ve gecikme cezası yönetimi
- **Rezervasyon Kuyruğu:** Bekleyen kitap rezervasyonlarını yönetme
- **Üye & Yetki Yönetimi:** Üye listesi, rol değiştirme ve hesap askıya alma
- **Yorum Yönetimi:** Kullanıcı yorumlarını inceleme ve moderasyon (silme)
- **Kitap Bağışları:** Gelen bağış taleplerini onaylama, reddetme ve yönetici notu ekleme
- **Çalışma Alanı:** Masa rezervasyonlarını görüntüleme ve yönetme
- **Duyuru, Ayarlar & Log:** Duyuru yayınlama/silme, sistem parametreleri (ödünç süresi, kitap limiti, günlük ceza) ve denetim kayıtları (audit logs)

## Teknolojiler
- **Dil:** Java (JavaSE-21)
- **Arayüz:** Java Swing & AWT (özel koyu-mor tema)
- **Veritabanı:** MySQL 8.0
- **Bağlantı:** JDBC (`mysql-connector-j-26.10.0.jar`)

## Proje Yapısı

```text
kütüpotm/
├── src/kütüpotm/
│   ├── main.java                 # Uygulama giriş noktası ve tema ayarları
│   ├── DBConnection.java         # MySQL bağlantı yöneticisi (db.properties okur)
│   ├── LibraryApp.java           # Giriş & kayıt ekranı
│   ├── UserPanel.java            # Kullanıcı paneli
│   ├── AdminPanel.java           # Yönetici paneli
│   ├── StudyAreaPanel.java       # 2 katlı çalışma alanı masa rezervasyon modülü
│   └── AnnouncementsDialog.java  # Giriş öncesi duyurular penceresi
├── database/
│   └── kutuphane_db.sql          # Veritabanı şeması (15 tablo) + örnek/katalog verileri
├── lib/
│   └── mysql-connector-j-26.10.0.jar
├── screenshots/                  # README ekran görüntüleri
├── db.properties.example         # Örnek veritabanı ayar dosyası
├── giris_bg.jpg                  # Giriş ekranı arka plan görseli
├── .classpath                    # Eclipse sınıf yolu ayarları
├── .project                      # Eclipse proje dosyası
└── README.md
```

## Kurulum ve Çalıştırma

### 1. Gereksinimler
- **JDK 21** veya üzeri
- **MySQL Server 8.0** (çalışır durumda olmalı)
- **Eclipse IDE** (veya uyumlu herhangi bir Java IDE)

### 2. Projeyi İndirin
```bash
git clone https://github.com/kerimaalkan/Kutuphane-Otomasyonu.git
cd kütüpotm
```

### 3. Veritabanını İçe Aktarın
Tek ve temiz kurulum dosyası olan `database/kutuphane_db.sql` dosyasını MySQL'e yükleyin.

**MySQL Workbench ile:**
1. Local instance bağlantısını açın.
2. Üst menüden **File → Run SQL Script...** seçeneğine tıklayın.
3. `database/kutuphane_db.sql` dosyasını seçip **Start** ile çalıştırın.
4. Sol taraftaki **Schemas** panelini yenilediğinizde `kutuphane_db` ve tüm tablolar görünecektir.

**Terminal / Komut Satırı ile:**
```bash
mysql -u root -p --default-character-set=utf8mb4 < database/kutuphane_db.sql
```

> Not: `kutuphane_db.sql` dosyası kişisel kullanıcı verileri içermez; yalnızca tablo şemalarını, kitap kataloğunu, örnek kopya kaydını, duyuruları ve varsayılan sistem ayarlarını oluşturur.

### 4. Veritabanı Bağlantı Ayarlarını Yapın
Proje ana klasöründeki `db.properties.example` dosyasını **`db.properties`** adıyla kopyalayın ve kendi MySQL bilgilerinizi girin:

```properties
db.url=jdbc:mysql://localhost:3306/kutuphane_db?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Europe/Istanbul
db.user=root
db.password=KENDI_MYSQL_SIFRENIZ
```

*(Alternatif olarak `DB_URL`, `DB_USER` ve `DB_PASSWORD` ortam değişkenleri de kullanılabilir. `db.properties` dosyası güvenlik nedeniyle `.gitignore` içinde yer alır ve repoya yüklenmez.)*

### 5. Eclipse'te Açın ve Çalıştırın
1. Eclipse'i açın.
2. **File → Import → General → Existing Projects into Workspace** yolunu izleyin.
3. İndirdiğiniz proje klasörünü seçip **Finish** deyin (`lib/mysql-connector-j-26.10.0.jar` `.classpath` içinde otomatik tanımlıdır).
4. `src/kütüpotm/main.java` dosyasını açın.
5. Sağ tıklayıp **Run As → Java Application** seçeneğine tıklayın.

*(Giriş ekranındaki arka plan görseli ve kapak önbelleği için uygulamanın çalışma dizini proje kök klasörü olmalıdır; Eclipse varsayılan olarak bu ayarla çalıştırır.)*

## Giriş Bilgileri

| Hesap Türü | Kullanıcı Adı | Şifre |
|---|---|---|
| Yönetici (Admin) | `admin` | `13956` |
| Normal Üye | Kayıt ekranından oluşturulur | Belirlediğiniz şifre |

---

> **Not:** Kitap kapak görselleri ilk görüntülemede internet üzerinden yüklenir ve `cover_cache/` klasörüne önbelleklenir.
>
> ## Geliştiriciler
- Kerim Alkan — [@kerimaalkan](https://github.com/kerimaalkan)
- Berre ŞAHİN — [@berresahinn](https://github.com/berresahinn)
