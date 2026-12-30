# Nöbetçi

KOBİ'ler için yapay zekâ destekli siber tehdit tespit ve müdahale platformu.
BİL 4009 dönem projesi · Muhammet Taha Fırat, Ümit Gümüş

## Çalıştırma

1. **Docker Desktop**'ı kurun ve açın.
2. Bu klasördeki **baslat.bat** dosyasına çift tıklayın. İlk seferde gerekli parçalar internetten iner.
3. Tarayıcı kendiliğinden açılır: http://localhost:8080

| Kullanıcı | Parola | Ne görür? |
|---|---|---|
| `murat` | `nobetci123` | Bilgi işlem sorumlusu: her şeyi görür, müdahaleyi onaylar |
| `ayten` | `nobetci123` | Genel müdür: yalnızca okur, girişte rapor açılır |

Kapatmak için **durdur.bat**. İlk kurulumdan sonra pano internetsiz de açılır; Telegram ve dil modeli internet ister.

## Testler

`testler.bat` dosyasına çift tıklayın. Docker içinde hem modelin hem kabul kriterlerinin testlerini çalıştırır.
Kriterler ve hangi testin hangisini denediği: [SPEC.md](SPEC.md). Ajanın kuralları: [CLAUDE.md](CLAUDE.md).

## Telegram'ı bağlama

1. Telegram'da **@BotFather** hesabını açın, `/newbot` yazın, bota bir ad ve sonu `bot` ile biten bir kullanıcı adı verin.
2. BotFather'ın verdiği anahtarı kopyalayın. Klasördeki **.env** dosyasını Not Defteri ile açıp `TELEGRAM_TOKEN=` satırının sonuna yapıştırın, kaydedin.
3. **baslat.bat**'ı yeniden çalıştırın.
4. Telegram'da kendi botunuzu açıp **Başlat**'a basın. Bot size sohbet numaranızı yazar.
5. Bu numarayı `.env` dosyasında `TELEGRAM_SOHBET=` satırına yazın, kaydedin, **baslat.bat**'ı bir kez daha çalıştırın.

## Demo akışı (yaklaşık 4 dakika)

1. `murat` ile girin. "Sakin bir gün: tek açık konu iki bilgisayarda eksik güncelleme."
2. **Normal giriş**: model düşük puan verir, olay açılmaz. "Sistem her şeye alarm vermiyor."
3. **Gece yurt dışından giriş**: üç uyarı tek kritik olay olur, IP 1 saat engellenir, telefona mesaj gelir.
4. Telefondan (ya da panodan) **Hesabı kilitle**'ye basın. Zaman çizelgesine kimin onayladığı yazılır.
5. **Yapay zekâ neden işaretledi?** bölümünü ve **Maskelenmiş metin** sekmesini gösterin.
6. **Şüpheli giriş**: hiç yanlış parola yok, kural yakalamaz; yalnızca model fark eder. IP'yi engellemek için onay beklenir.
7. **Haftalık rapor** sekmesinden PDF'i indirin.

Yeniden başlamak için **Demoyu sıfırla**.

## Neyi gerçek, neyi örnek?

| Parça | Durum |
|---|---|
| Birleştirme, puanlama, onay, denetim kaydı, pano, PDF | Gerçekten çalışır |
| Isolation Forest modeli | Gerçek model; 60 günlük uydurma oturum kaydıyla eğitildi (`ml/oturumlar.csv`) |
| Gelen saldırı kayıtları | Wazuh biçiminde örnek kayıt; hiçbir bilgisayara saldırılmaz |
| IP engelleme | Wazuh bağlanmadıkça simülasyon |
| Hesap kilitleme | Simülasyon (gerçeği sonraki sürümde: Active Directory) |
| Wazuh bağlantısı | Kodu yazıldı, sahte bir sunucuyla denendi; gerçek Wazuh ile denenmedi |

## Kod haritası

| Bileşen (dokümandaki adı) | Dosya |
|---|---|
| Topla | `arka-uc/.../islem/WazuhOkuyucu.java`, `baglanti/WazuhApi.java`, örnek kayıtlar için `islem/DemoServisi.java` |
| Anla: birleştirme ve puan | `islem/OlayServisi.java` |
| Anla: anomali modeli | `ml/uygulama.py` |
| Anla: açıklama ve maskeleme | `islem/Aciklayici.java`, `islem/Maske.java` |
| Uyar ve müdahale et | `islem/Bildirici.java`, `islem/TelegramDinleyici.java`, `islem/MudahaleServisi.java` |
| Raporla | `islem/RaporServisi.java`, `frontend/src/` |

**Önem puanı nasıl hesaplanır?** Kurallar puan verir, model en çok 30 puan ekler, toplam 100'ü geçmez.
100 ve üzeri yanlış deneme 55 (daha azı 35), denemelerin ardından başarılı giriş +30, yeni yönetici hesabı +10.
80 ve üstü kritik, 60 ve üstü yüksek, 35 ve üstü orta. 60'ın altında telefona mesaj gitmez.

## Docker olmadan (geliştirici için)

Java 17+, Maven ve Python 3.12+ gerekir. PostgreSQL yerine dosyada duran H2 kullanılır.

```
cd ml && pip install -r requirements.txt && python -m uvicorn uygulama:app --port 8000
cd arka-uc && mvn spring-boot:run -Dspring-boot.run.profiles=yerel
```
