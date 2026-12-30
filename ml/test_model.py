"""Anomali modelinin testleri. Gerçek modelle çalışır."""
import pytest

from uygulama import MODELLER, Oturum, puanla


def test_kk1_normal_giris_olagan():
    s = puanla(Oturum(kullanici="muhasebe", sunucu="Muhasebe sunucusu", saat=9.4, gun=1))
    assert not s["anomali"]


@pytest.mark.parametrize("saat", [10, 12, 14, 16])
@pytest.mark.parametrize("hesap", list(MODELLER))
def test_kk1_mesai_icinde_yanlis_alarm_yok(hesap, saat):
    assert not puanla(Oturum(kullanici=hesap[0], sunucu=hesap[1], saat=saat, gun=2))["anomali"]


def test_kk7_gece_yurt_disi_girisi_olagan_disi():
    s = puanla(Oturum(kullanici="ayse.satis", sunucu="Dosya sunucusu", saat=23.67, gun=1, yurt_disi=True, yeni_ip=True))
    assert s["anomali"] and len(s["gerekceler"]) == 3
