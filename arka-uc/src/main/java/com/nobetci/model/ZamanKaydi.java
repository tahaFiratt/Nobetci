package com.nobetci.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Olayın zaman çizelgesindeki bir satır. */
@Entity
public class ZamanKaydi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public Long olayId;
    public Instant zaman;
    @Column(length = 500) public String metin;

    public ZamanKaydi() {}
    public ZamanKaydi(Long olayId, Instant zaman, String metin) {
        this.olayId = olayId; this.zaman = zaman; this.metin = metin;
    }
}
