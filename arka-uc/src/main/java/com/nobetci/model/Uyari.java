package com.nobetci.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Wazuh'tan gelen tek bir uyarı. Ham kaydı da saklanır: her karar dayandığı kaydı gösterebilsin. */
@Entity
public class Uyari {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(unique = true) public String disKimlik;
    public Instant zaman;
    public String ajanNo;
    public String sunucu;
    public String kullanici;
    public String kaynakIp;
    public String ulke;
    public boolean yurtDisi;
    @Enumerated(EnumType.STRING) public Tur tur;
    public String kuralNo;
    public int kuralSeviye;
    @Column(length = 500) public String kuralAciklama;
    public int adet = 1;
    public Integer anomaliPuani;
    @Column(length = 8000) public String hamKayit;
    public Long olayId;
}
