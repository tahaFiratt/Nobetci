import { useCallback, useEffect, useRef, useState } from "react";
import { al, ApiHatasi, gonder, gunSaat, ONEM, saat, type Akis, type Detay, type Mudahale, type Olay, type Pano } from "./api";

const SENARYOLAR = [
  ["gece-girisi", "Gece yurt dışından giriş"],
  ["parola-denemesi", "Parola denemesi"],
  ["supheli-giris", "Şüpheli giriş"],
  ["normal-giris", "Normal giriş"],
];

export function OlayPanosu({ bt, oturumBitti }: { bt: boolean; oturumBitti: () => void }) {
  const [pano, setPano] = useState<Pano>();
  const [secili, setSecili] = useState<number>();
  const [detay, setDetay] = useState<Detay>();
  const [mesgul, setMesgul] = useState(false);
  const [hata, setHata] = useState("");
  const seciliRef = useRef<number>(undefined);
  seciliRef.current = secili;

  const yenile = useCallback(async () => {
    try {
      const p = await al<Pano>("/pano");
      setPano(p);
      // Seçim yoksa en önemli açık olay kendiliğinden açılır.
      const id = p.olaylar.some(o => o.id === seciliRef.current) ? seciliRef.current : p.olaylar[0]?.id;
      if (id !== seciliRef.current) setSecili(id);
      const d = id ? await al<Detay>("/olaylar/" + id) : undefined;
      if (seciliRef.current === id || seciliRef.current === undefined) setDetay(d);
      setHata("");
    } catch (x) {
      if (x instanceof ApiHatasi && x.kod === 401) oturumBitti();
      else setHata("Sunucuya ulaşılamıyor. Bağlantı gelince pano kendiliğinden yenilenir.");
    }
  }, [oturumBitti]);

  useEffect(() => { yenile(); const t = setInterval(yenile, 2000); return () => clearInterval(t); }, [yenile, secili]);

  async function calistir(yol: string) {
    setMesgul(true);
    const onceki = Math.max(0, ...(pano?.olaylar.map(o => o.id) ?? []));
    try {
      await gonder(yol);
      const p = await al<Pano>("/pano");
      const yeni = p.olaylar.find(o => o.id > onceki);
      if (yeni) { seciliRef.current = yeni.id; setSecili(yeni.id); }
      await yenile();
    } catch (x) { setHata((x as Error).message); }
    setMesgul(false);
  }

  if (!pano) return hata ? <p className="hata">{hata}</p> : <p className="soluk">Yükleniyor…</p>;
  const { ozet, olaylar, akis } = pano;
  return (
    <div className="pano">
      {hata && <p className="hata" role="alert">{hata}</p>}
      {bt && (
        <section className="demo" aria-label="Demo senaryoları">
          <div className="demo-ust">
            <strong>Saldırıyı başlat</strong>
            {SENARYOLAR.map(([k, ad]) => <button key={k} disabled={mesgul} onClick={() => calistir("/demo/" + k)}>{ad}</button>)}
            <button className="sade" disabled={mesgul} onClick={() => calistir("/demo/sifirla")}>Demoyu sıfırla</button>
          </div>
          <CanliAkis akis={akis} />
        </section>
      )}
      <section className="ozet" aria-label="Özet">
        <Kutu ad="Açık kritik olay" deger={String(ozet.acikKritik)} alarm={ozet.acikKritik > 0} />
        <Kutu ad="Bu hafta engellenen IP" deger={String(ozet.engellenenIp)} />
        <Kutu ad="Güncelleme eksik" deger={ozet.guncellemeEksik + " bilgisayar"} />
      </section>
      <div className="iki">
        <div className="sol">
          <section className="panel">
            <h2>Olaylar</h2>
            <ul className="olaylar">
              {olaylar.map(o => (
                <li key={o.id}>
                  <button className={"olay o-" + o.onem} aria-pressed={o.id === secili} onClick={() => setSecili(o.id)}>
                    <span className="olay-ust"><b>{o.acik ? ONEM[o.onem] : "Kapalı"}</b><time>{saat(o.sonZaman)}</time></span>
                    <span className="olay-ad">{o.baslik}</span>
                    <span className="soluk">{altSatir(o)}</span>
                  </button>
                </li>
              ))}
            </ul>
          </section>
          {detay && (
            <section className="panel">
              <h2>Zaman çizelgesi</h2>
              <ol className="cizelge">
                {detay.zaman.map(z => <li key={z.id}><time>{saat(z.zaman)}</time><span>{z.metin}</span></li>)}
              </ol>
            </section>
          )}
        </div>
        {detay && <OlayDetayi key={detay.olay.id} d={detay} bt={bt} mesgul={mesgul} calistir={calistir} />}
      </div>
    </div>
  );
}

const altSatir = (o: Olay) => !o.acik ? o.kapanisNedeni
  : o.guncelleme ? "Acil değil, bu hafta kapatın"
  : [o.uyariSayisi > 1 && o.uyariSayisi + " uyarı birleştirildi", "puan " + o.puan].filter(Boolean).join(" · ");

function Kutu({ ad, deger, alarm }: { ad: string; deger: string; alarm?: boolean }) {
  return <div className={alarm ? "kutu alarm" : "kutu"}><span>{ad}</span><strong>{deger}</strong></div>;
}

/** Kaydın Topla → Anla → Uyar ve müdahale et yolculuğu. */
function CanliAkis({ akis }: { akis: Akis[] }) {
  if (!akis.length) return <p className="soluk akis-bos">Bir senaryo seçin. Örnek kayıtlar gerçek kayıtlarla aynı yoldan geçer; hiçbir bilgisayara saldırılmaz.</p>;
  const ilk = akis[0].no;
  const serit = (ad: string, alt: string, asamalar: string[]) => (
    <div className="serit">
      <h3>{ad}<small>{alt}</small></h3>
      <ul>{akis.filter(a => asamalar.includes(a.asama)).map(a =>
        <li key={a.no} style={{ animationDelay: Math.min(a.no - ilk, 12) * 0.28 + "s" }}>{a.metin}</li>)}</ul>
    </div>
  );
  return <div className="akis" key={ilk}>{serit("Topla", "Gelen kayıtlar", ["Topla"])}{serit("Anla", "Yapay zekâ ve kuralların incelemesi", ["Anla"])}{serit("Uyar ve müdahale et", "Alınan önlemler ve bildirimler", ["Uyar", "Müdahale"])}</div>;
}

function OlayDetayi({ d, bt, mesgul, calistir }: { d: Detay; bt: boolean; mesgul: boolean; calistir: (yol: string) => void }) {
  const o = d.olay;
  const [sekme, setSekme] = useState<"mesaj" | "kayit" | "maske">("mesaj");
  const engel = d.mudahaleler.find(m => m.eylem === "IP_ENGELLE" && m.etkin);
  const kilit = d.mudahaleler.find(m => m.eylem === "HESAP_KILITLE" && m.etkin);
  const yap = (e: string) => calistir(`/olaylar/${o.id}/${e}`);

  return (
    <section className={"panel detay o-" + o.onem}>
      <header>
        <h2>Olay detayı: {o.guncelleme ? "Güncellemeler" : o.sunucu}</h2>
        {o.ornekVeri && <span className="etiket">Örnek veri</span>}
      </header>
      <h3>Ne oldu?</h3><p>{o.neOldu}</p>
      <h3>Ne kadar ciddi?</h3><p className="ciddi">{o.neKadarCiddi}</p>
      <h3>Ne yapmalı?</h3><p>{o.neYapmali}</p>

      {(engel || kilit) && (
        <ul className="onlemler">
          {engel && <Onlem m={engel} metin={`IP engellendi: ${engel.hedef}`} geri="Engeli kaldır" bt={bt && o.acik} mesgul={mesgul} yap={() => yap("engeli-kaldir")} />}
          {kilit && <Onlem m={kilit} metin={`Hesap kilitlendi: ${kilit.hedef}`} geri="Kilidi aç" bt={bt && o.acik} mesgul={mesgul} yap={() => yap("kilidi-ac")} />}
        </ul>
      )}
      {bt && o.acik && (
        <div className="eylemler">
          {o.girisBasarili && !kilit && <button className="ana" disabled={mesgul} onClick={() => yap("kilitle")}>Hesabı kilitle</button>}
          {o.kaynakIp && !engel && <button className={o.girisBasarili ? "" : "ana"} disabled={mesgul} onClick={() => yap("engelle")}>IP'yi engelle</button>}
          {o.girisBasarili && <button disabled={mesgul} onClick={() => yap("benim")}>Bu giriş benim</button>}
          <button className="sade" disabled={mesgul} onClick={() => yap("kapat")}>Olayı kapat</button>
        </div>
      )}
      {!o.acik && <p className="soluk">Bu olay kapandı: {o.kapanisNedeni}.</p>}

      {o.anomaliPuani !== null && (
        <div className="neden">
          <h3>Yapay zekâ neden işaretledi? <span>{o.anomaliPuani}/100</span></h3>
          <div className="cubuk"><i style={{ width: o.anomaliPuani + "%" }} /></div>
          <ul>{o.anomaliGerekcesi?.split("\n").map(g => <li key={g}>{g}</li>)}</ul>
        </div>
      )}
      {!o.guncelleme && (
        <div className="kanit">
          <div className="sekmeler" role="tablist">
            {([["mesaj", "Telefon mesajı"], ["kayit", "Kaynak kayıtlar"], ["maske", "Maskelenmiş metin"]] as const).map(([k, ad]) =>
              <button key={k} role="tab" aria-selected={sekme === k} onClick={() => setSekme(k)}>{ad}</button>)}
          </div>
          {sekme === "mesaj" && (
            <div className="telefon">
              <pre>{d.mesaj}</pre>
              {d.dugmeler.length > 0 && <div>{d.dugmeler.map(b => <span key={b.text}>{b.text}</span>)}</div>}
            </div>
          )}
          {sekme === "kayit" && d.uyarilar.map(u =>
            <details key={u.id}><summary>{u.kuralAciklama} <span className="soluk">kural {u.kuralNo}, seviye {u.kuralSeviye}</span></summary><pre>{u.hamKayit}</pre></details>)}
          {sekme === "maske" && <><p className="soluk">Dil modeline yalnızca bu metin gider. Açıklamayı yazan: {o.aciklamaKaynagi}.</p><pre>{o.maskeliMetin}</pre></>}
        </div>
      )}
    </section>
  );
}

function Onlem({ m, metin, geri, bt, mesgul, yap }: { m: Mudahale; metin: string; geri: string; bt: boolean; mesgul: boolean; yap: () => void }) {
  const kalan = m.bitis ? Math.max(1, Math.ceil((+new Date(m.bitis) - Date.now()) / 60000)) + " dakika kaldı" : "süresiz";
  return (
    <li>
      <span><b>{metin}</b><small>{m.kararVeren} · {gunSaat(m.zaman)}{m.eylem === "IP_ENGELLE" && " · " + kalan}{m.simulasyon && " · simülasyon"}</small></span>
      {bt && <button className="sade" disabled={mesgul} onClick={yap}>{geri}</button>}
    </li>
  );
}
