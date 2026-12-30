"""Nöbetçi anomali servisi.

Her kullanıcı + sunucu çifti için ayrı bir Isolation Forest eğitir. Model "saldırı"
örneği görmez; yalnızca o hesabın alışılmış oturumlarını öğrenir ve yeni bir oturumun
bunlardan ne kadar uzak olduğunu 0-100 arası puanlar.
"""
import csv
import math
from pathlib import Path

import numpy as np
from fastapi import FastAPI
from pydantic import BaseModel
from sklearn.ensemble import IsolationForest

VERI = Path(__file__).with_name("oturumlar.csv")
ANOMALI_ESIGI = 60


class Oturum(BaseModel):
    kullanici: str
    sunucu: str
    saat: float          # 3.2 = 03:12
    gun: int             # 0 = pazartesi ... 6 = pazar
    yurt_disi: bool = False
    basarisiz: int = 0   # girişten önceki başarısız deneme sayısı
    yeni_ip: bool = False


def ozellikler(saat, gun, yurt_disi, basarisiz, yeni_ip):
    # Saat daireseldir (23:59 ile 00:01 yakındır), bu yüzden sinüs/kosinüs kullanılır.
    aci = 2 * math.pi * saat / 24
    return [math.sin(aci), math.cos(aci), float(gun >= 5), float(yurt_disi),
            math.log1p(basarisiz), float(yeni_ip)]


class HesapModeli:
    def __init__(self, satirlar):
        x = np.array([ozellikler(*s) for s in satirlar])
        self.orman = IsolationForest(n_estimators=200, contamination=0.03, random_state=42).fit(x)
        # Puanı yorumlanabilir yapmak için eğitim verisindeki dağılıma göre ölçeklenir.
        ham = -self.orman.score_samples(x)
        self.tipik = float(np.median(ham))
        self.sinir = float(np.quantile(ham, 0.97))
        saatler = np.array([s[0] for s in satirlar])
        self.ilk, self.son = np.quantile(saatler, [0.02, 0.98])
        self.adet = len(satirlar)

    def puanla(self, o: Oturum):
        ham = -float(self.orman.score_samples(
            [ozellikler(o.saat, o.gun, o.yurt_disi, o.basarisiz, o.yeni_ip)])[0])
        # tipik oturum -> 0, sınırdaki oturum -> 60, daha uzağı -> 100'e yaklaşır
        puan = ANOMALI_ESIGI * (ham - self.tipik) / (self.sinir - self.tipik)
        return int(round(min(100, max(0, puan))))

    def gerekceler(self, o: Oturum):
        g = []
        if not (self.ilk - 0.5 <= o.saat <= self.son + 0.5):
            g.append(f"Bu hesap genelde {saat_yaz(self.ilk)}-{saat_yaz(self.son)} arasında "
                     f"kullanılıyor, bu giriş {saat_yaz(o.saat)} saatinde yapıldı.")
        if o.yurt_disi:
            g.append("Giriş yurt dışındaki bir adresten geldi.")
        if o.basarisiz >= 10:
            g.append(f"Girişten hemen önce {o.basarisiz} başarısız parola denemesi var.")
        if o.yeni_ip:
            g.append("Bu IP adresi bu hesap için daha önce görülmedi.")
        return g


def saat_yaz(saat):
    dakika = int(round(saat * 60)) % 1440
    return f"{dakika // 60:02d}.{dakika % 60:02d}"


def egit():
    gruplar = {}
    with VERI.open(encoding="utf-8") as f:
        for s in csv.DictReader(f):
            gruplar.setdefault((s["kullanici"], s["sunucu"]), []).append(
                (float(s["saat"]), int(s["gun"]), int(s["yurt_disi"]), int(s["basarisiz"]), int(s["yeni_ip"])))
    modeller = {k: HesapModeli(v) for k, v in gruplar.items()}
    # Hiç tanınmayan bir hesap için tüm kayıtlarla eğitilmiş genel model.
    genel = HesapModeli([s for v in gruplar.values() for s in v])
    return modeller, genel


MODELLER, GENEL = egit()
app = FastAPI(title="Nöbetçi anomali servisi")


@app.get("/durum")
def durum():
    return {"hazir": True, "model": "Isolation Forest", "hesap": len(MODELLER), "kayit": GENEL.adet}


@app.post("/puanla")
def puanla(o: Oturum):
    model = MODELLER.get((o.kullanici, o.sunucu))
    kullanilan = model or GENEL
    puan = kullanilan.puanla(o)
    anomali = puan >= ANOMALI_ESIGI
    return {"puan": puan, "anomali": anomali, "taninan_hesap": model is not None,
            "gerekceler": kullanilan.gerekceler(o) if anomali else []}
