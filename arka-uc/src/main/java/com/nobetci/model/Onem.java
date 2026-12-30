package com.nobetci.model;

public enum Onem {
    DUSUK("Düşük"), ORTA("Orta"), YUKSEK("Yüksek"), KRITIK("Kritik");

    public final String ad;
    Onem(String ad) { this.ad = ad; }

    public static Onem puandan(int puan) {
        return puan >= 80 ? KRITIK : puan >= 60 ? YUKSEK : puan >= 35 ? ORTA : DUSUK;
    }
}
