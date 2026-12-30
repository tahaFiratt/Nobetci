package com.nobetci.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Birbiriyle ilişkili uyarıların birleştiği tek olay. Kullanıcının panoda gördüğü şey budur. */
@Entity
public class Olay {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String baslik;
    public String ajanNo;
    public String sunucu;
    public String kullanici;
    public String kaynakIp;
    public String ulke;
    public boolean yurtDisi;
    public int puan;
    @Enumerated(EnumType.STRING) public Onem onem;
    public boolean acik = true;
    public String kapanisNedeni;
    public Instant ilkZaman;
    public Instant sonZaman;
    public int uyariSayisi;
    public int basarisizDeneme;
    public boolean girisBasarili;
    public boolean yeniYonetici;
    public boolean guncelleme;
    public Integer anomaliPuani;
    @Column(length = 1500) public String anomaliGerekcesi;
    @Column(length = 2000) public String neOldu;
    @Column(length = 1000) public String neKadarCiddi;
    @Column(length = 1000) public String neYapmali;
    /** "Hazır açıklama" ya da kullanılan dil modelinin adı. */
    public String aciklamaKaynagi;
    /** Dil modeline giden, kişisel bilgileri takma adla değiştirilmiş metin. */
    @Column(length = 4000) public String maskeliMetin;
    public boolean bildirildi;
    /** Kayıtlar demo senaryosundan geldiyse true; ekranda "örnek veri" yazar. */
    public boolean ornekVeri;
}
