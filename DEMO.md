# Demo senaryosu (6 dakika)

**Hikâye:** Murat, 120 kişilik bir fabrikanın tek bilgi işlem sorumlusu.

**Başlamadan önce açık olacaklar:** Docker Desktop · Nöbetçi (`murat` girişli, açık tema, **Demoyu sıfırla** yapılmış) ·
Telegram Web'de botun sohbeti · GitHub'da PR sayfası · `testler.bat` bir kez çalıştırılmış · yedek video

## Ürün, 4 dakika (anlatan: Taha)

| Süre | Ne yapılır? | Ne söylenir? | Kriter |
|---|---|---|---|
| 0.00 | Pano görünür | "Murat'ın sabahı sakin: tek açık konu iki bilgisayarda eksik güncelleme." | |
| 0.25 | **Normal giriş** | "Muhasebeci işe geldi ve girdi. Model 100 üzerinden 21 verdi, olay açılmadı." | **KK-1** |
| 1.00 | **Gece yurt dışından giriş** | "Gece 03.12'de 412 yanlış deneme, sonra içeri giriş. Üç uyarı tek olay oldu. IP kendiliğinden 1 saat engellendi." | **KK-2**, KK-3 |
| 1.45 | Telegram sekmesi | "Murat'ın telefonuna tek mesaj geldi: ne oldu, ne yapıldı, ne yapmalı." | **KK-2** |
| 2.10 | Mesajda **Hesabı kilitle** | "Hesabı makine değil Murat kilitliyor." | **KK-4** |
| 2.30 | Pano, **Müdahaleler** | "Kim, ne zaman, nereden onayladı burada: Murat, Telegram." | **KK-4** |
| 2.55 | **Şüpheli giriş**, panoda **Bu giriş benim** | "Parola ilk seferde doğru, kural yakalamaz, model yakaladı. Murat sordu, çalışan seyahatteymiş, olayı kapattı." | KK-7 |
| 3.30 | Telefondaki eski mesajda **IP'yi engelle** | "Hata yolu: olay kapandı, eski düğmeye basıldı. Sistem reddediyor: *Bu olay artık açık değil.*" | **KK-5** |

## Depo, 2 dakika (anlatan: Ümit)

| Süre | Ne gösterilir? |
|---|---|
| 4.00 | `SPEC.md`: KK-2 satırı ve yanındaki test adı |
| 4.25 | PR sayfası ve inceleme yorumu |
| 4.55 | `testler.bat` çıktısı: "GEÇTİ KK-1, KK-2, KK-4, KK-5" |
| 5.30 | `CLAUDE.md`: "Hatalardan çıkan kurallar" bölümü |

**Bir şey bozulursa:** 1 dakika içinde toparlanamazsa yedek videoya geçilir. Uygulama internetsiz de çalışır;
o durumda telefon mesajı panodaki **Telefon mesajı** sekmesinden, onay da panodaki düğmeden gösterilir.

**Örnek veri notu:** Saldırı kayıtları örnektir, engelleme ve kilitleme simülasyondur.
