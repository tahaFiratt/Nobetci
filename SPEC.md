# SPEC · Nöbetçi

KOBİ'ler için yapay zekâ destekli siber tehdit tespit ve müdahale platformu, MVP gereksinimleri.
Ekip: Muhammet Taha Fırat, Ümit Gümüş

> Kaynak: Hafta 8 iş planı dokümanı, Bölüm 3 (Tablo 3.1). Kriterler 30 Aralık 2026'da, çalışan ilk sürüm
> üzerinden numaralandırıldı ve testlere bağlandı.

## Kullanıcılar

- **Bilgi işlem sorumlusu (Murat):** olayları görür, müdahaleyi panodan ya da telefondan onaylar.
- **Genel müdür (Ayten Hanım):** olayları ve haftalık raporu görür, müdahale edemez.

## Kabul kriterleri

| No | Bileşen | Kriter |
|---|---|---|
| **KK-1** | Anla | **Verilen** bir çalışan mesai içinde, bilinen ağdan ilk denemede giriş yapar; **o zaman** olay açılmaz ve bildirim gitmez. |
| **KK-2** | Anla | **Verilen** aynı sunucuda 30 dakika içinde, IP'si çelişmeyen 3 uyarı gelir; **o zaman** tek olay oluşur ve telefona tek mesaj gider. Süre son uyarıdan sayılır; 30 dakikadan sonra gelen uyarı ayrı olay açar. |
| **KK-3** | Müdahale et | **Verilen** bir IP'den 100 ya da daha fazla başarısız deneme gelir; **o zaman** IP onay beklemeden 1 saat engellenir. |
| **KK-4** | Müdahale et | Hesap yalnızca kullanıcı onayıyla kilitlenir; kararı kimin, ne zaman ve hangi yoldan verdiği kaydedilir. |
| **KK-5** | Müdahale et | **Verilen** olay kapanmıştır; **o zaman** telefondaki eski mesajdan yapılan müdahale reddedilir ve nedeni gösterilir. |
| **KK-6** | Müdahale et | Tanımlı olmayan bir Telegram sohbetinden gelen onay reddedilir. |
| **KK-7** | Anla | **Verilen** parola ilk seferde doğru girilmiş ama giriş hesabın düzenine uymuyordur; **o zaman** model olayı işaretler, IP engeli onay bekler. |
| **KK-8** | Uyar | Puanı 60'ın altındaki olay panoda bekler, telefona mesaj gitmez. |
| **KK-9** | Anla | Dil modeline giden metinde kullanıcı adı, sunucu adı ve IP adresi bulunmaz. |
| **KK-10** | Raporla | Haftalık yönetici raporu tek sayfalık PDF olarak indirilir. |
| **KK-11** | Güvenlik | Giriş yapmayan olayları göremez; genel müdür rolü müdahale edemez. |
| **KK-12** | Dayanıklılık | Anomali modeli çalışmazsa saldırı yine kurallarla olaya dönüşür. |
| **KK-13** | Müdahale et | Yanlışlıkla kilitlenen hesap geri açılabilir; kimin, ne zaman açtığı kaydedilir. |

## İzlenebilirlik: kriter, test, demo

| No | Test | Demoda |
|---|---|---|
| KK-1 | `OlayAkisiTest.normalGiris`, `test_model.py::test_kk1_*` | **Evet** |
| KK-2 | `OlayAkisiTest.tekOlayTekMesaj`, `birlestirmeSiniri` | **Evet** |
| KK-3 | `OlayAkisiTest.otomatikEngel` | Hikâye içinde görünür |
| KK-4 | `OlayAkisiTest.telefondanKilitle` | **Evet** |
| KK-5 | `OlayAkisiTest.kapaliOlay` | Hata yolu |
| KK-6 | `OlayAkisiTest.yabanciSohbet` | |
| KK-7 | `OlayAkisiTest.modelYakalar`, `test_model.py::test_kk7_*` | Hata yolu içinde görünür |
| KK-8 | `OlayAkisiTest.esikAlti` | |
| KK-9 | `OlayAkisiTest.maskeli` | |
| KK-10 | `OlayAkisiTest.tekSayfaRapor` | |
| KK-11 | `YetkiTest` | |
| KK-12 | `OlayAkisiTest.modelKapali` | |
| KK-13 | `OlayAkisiTest.kilidiAc` | |

## Bu sürümde simülasyon olanlar

- Saldırı kayıtları Wazuh biçiminde örnek veridir; hiçbir makineye saldırılmaz.
- Hesap kilitleme ve (Wazuh bağlı değilken) IP engelleme yalnızca uygulama içinde uygulanır.
- Wazuh bağlantı kodu yazıldı, taklit bir sunucuyla denendi; gerçek Wazuh ile denenmedi.

## Bilinen sınır

Saldırgan 30 dakikadan uzun aralıklarla denerse her deneme ayrı olay açar. Bu olayları aynı IP üzerinden
birbirine bağlamak v2'ye bırakıldı (PR #1 incelemesinde Ümit Gümüş belirtti).

## Bilerek kapsam dışı (v2)

Active Directory ile gerçek hesap kilitleme · Microsoft 365 ve Google Workspace kayıtları · firewall kayıtları ·
MITRE ATT&CK eşlemesi · KVKK ve 7545 bildirim taslağı · çok müşterili panel
