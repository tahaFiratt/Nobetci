package com.nobetci.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Denetim kaydı: hangi eylemi, kim, ne zaman, hangi yoldan onayladı? Satırlar silinmez. */
@Entity
public class Mudahale {
    public enum Eylem { IP_ENGELLE, IP_ENGELI_KALDIR, HESAP_KILITLE, HESAP_AC }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public Long olayId;
    @Enumerated(EnumType.STRING) public Eylem eylem;
    public String hedef;
    public String sunucu;
    public String kararVeren;
    public String yol;
    public Instant zaman;
    /** Geçici engellerde bitiş anı; süresizse null. */
    public Instant bitis;
    /** Hâlâ yürürlükte mi? Kaldırılınca ya da süresi dolunca false olur. */
    public boolean etkin;
    public boolean simulasyon;
}
