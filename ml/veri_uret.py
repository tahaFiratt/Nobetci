"""Örnek oturum kayıtları üretir (oturumlar.csv).

Gerçek bir firmanın verisi DEĞİLDİR. Isolation Forest'ın "normal"i öğrenebilmesi için
60 günlük, uydurma ama gerçekçi oturum açma kayıtları yazar.
"""
import csv
import random
from datetime import datetime, timedelta
from pathlib import Path

DOSYA = Path(__file__).with_name("oturumlar.csv")

# kullanıcı, sunucu, genelde başladığı saat, bitirdiği saat, hafta sonu çalışma olasılığı
PROFILLER = [
    ("muhasebe", "Muhasebe sunucusu", 8, 18, 0.03),
    ("ayse.satis", "Dosya sunucusu", 9, 18, 0.02),
    ("uretim", "ERP sunucusu", 7, 20, 0.35),
    ("murat", "Web sunucusu", 8, 21, 0.20),
]


def uret(gun_sayisi=60, tohum=42):
    r = random.Random(tohum)
    baslangic = datetime(2026, 10, 26)
    satirlar = []
    for kullanici, sunucu, ilk, son, hafta_sonu in PROFILLER:
        for g in range(gun_sayisi):
            gun = baslangic + timedelta(days=g)
            if gun.weekday() >= 5 and r.random() > hafta_sonu:
                continue
            for _ in range(r.randint(4, 8)):
                saat = min(23.9, max(0, r.triangular(ilk, son, (ilk + son) / 2)))
                satirlar.append([kullanici, sunucu, gun.date(), round(saat, 2), gun.weekday(),
                                 0, r.choices([0, 1, 2, 3], [80, 14, 4, 2])[0], int(r.random() < 0.04)])
        # Gerçek hayatta seyrek görülen, zararsız sapmalar (iş seyahati, geç mesai, unutulan parola).
        for _ in range(6):
            gun = baslangic + timedelta(days=r.randrange(gun_sayisi))
            satirlar.append([kullanici, sunucu, gun.date(), round(r.uniform(0, 24), 2), gun.weekday(),
                             int(r.random() < 0.5), r.randint(0, 12), 1])
    return satirlar


if __name__ == "__main__":
    kayitlar = uret()
    with DOSYA.open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["kullanici", "sunucu", "tarih", "saat", "gun", "yurt_disi", "basarisiz", "yeni_ip"])
        w.writerows(kayitlar)
    print(f"{len(kayitlar)} kayıt yazıldı: {DOSYA}")
