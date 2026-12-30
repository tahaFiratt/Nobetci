import { useEffect, useState } from "react";
import { al, gunSaat, type Baglanti, type Mudahale, type Rapor as RaporTipi } from "./api";

function useVeri<T>(yol: string) {
  const [veri, setVeri] = useState<T>();
  const [hata, setHata] = useState("");
  useEffect(() => { al<T>(yol).then(setVeri).catch(x => setHata(x.message)); }, [yol]);
  return { veri, bekle: hata ? <p className="hata">{hata}</p> : <p className="soluk">Yükleniyor…</p> };
}

const EYLEM = { IP_ENGELLE: "IP engellendi", IP_ENGELI_KALDIR: "IP engeli kaldırıldı", HESAP_KILITLE: "Hesap kilitlendi", HESAP_AC: "Hesap kilidi açıldı" };

export function Mudahaleler() {
  const { veri, bekle } = useVeri<Mudahale[]>("/mudahaleler");
  return (
    <section className="sayfa">
      <h1>Müdahale geçmişi</h1>
      <p className="soluk">Hangi önlemi kimin, ne zaman ve nereden onayladığı burada durur. Kayıtlar panodan düzenlenemez.</p>
      {!veri ? bekle : !veri.length ? <p>Henüz bir müdahale yok. Bir olayda önlem alındığında burada görünür.</p> : (
        <div className="tablo"><table>
          <thead><tr><th>Zaman</th><th>Eylem</th><th>Hedef</th><th>Sunucu</th><th>Kararı veren</th><th>Durum</th></tr></thead>
          <tbody>{veri.map(m => (
            <tr key={m.id}>
              <td>{gunSaat(m.zaman)}</td><td>{EYLEM[m.eylem]}</td><td className="mono">{m.hedef}</td><td>{m.sunucu}</td>
              <td>{m.kararVeren}<small>{m.yol}</small></td>
              <td>{m.etkin ? "Yürürlükte" : "Tamamlandı"}{m.simulasyon && <small>simülasyon</small>}</td>
            </tr>))}</tbody>
        </table></div>
      )}
    </section>
  );
}

export function Rapor() {
  const { veri: r, bekle } = useVeri<RaporTipi>("/rapor");
  if (!r) return bekle;
  return (
    <section className="sayfa rapor">
      <header><h1>Haftalık güvenlik raporu</h1><a className="dugme ana" href="/api/rapor.pdf" download>PDF indir</a></header>
      <p className="soluk">{r.firma} · {r.donem}{r.ornekVeri && " · örnek veri içerir"}</p>
      <p className="sonuc">{r.sonuc}</p>
      <dl>
        <div><dt>İncelenen kayıt</dt><dd>{r.incelenenKayit}</dd></div><div><dt>Olay</dt><dd>{r.olay}</dd></div>
        <div><dt>Kritik olay</dt><dd>{r.kritik}</dd></div><div><dt>Engellenen IP</dt><dd>{r.engellenenIp}</dd></div>
      </dl>
      <h2>Bu haftanın olayları</h2>
      {!r.olaylar.length ? <p>Kayıtlı olay yok.</p> : (
        <div className="tablo"><table>
          <thead><tr><th>Zaman</th><th>Olay</th><th>Önem</th><th>Sonuç</th></tr></thead>
          <tbody>{r.olaylar.map((o, i) => <tr key={i}><td>{gunSaat(o.zaman)}</td><td>{o.baslik}</td><td>{o.onem}</td><td>{o.sonuc}</td></tr>)}</tbody>
        </table></div>
      )}
      <h2>Açık riskler</h2>
      {r.acikRiskler.length ? <ul>{r.acikRiskler.map(x => <li key={x}>{x}</li>)}</ul> : <p>Açık risk yok.</p>}
      <h2>Sizden beklenen</h2><p>{r.karar}</p>
    </section>
  );
}

export function Baglantilar() {
  const { veri, bekle } = useVeri<Baglanti[]>("/baglantilar");
  return (
    <section className="sayfa">
      <h1>Bağlantılar</h1>
      <p className="soluk">Hangi parçanın gerçekten bağlı olduğunu gösterir. Bağlantı bilgileri .env dosyasından okunur.</p>
      {!veri ? bekle : (
        <ul className="baglantilar">{veri.map(b => (
          <li key={b.ad}><span className={b.bagli ? "durum acik" : "durum"}>{b.bagli ? "Bağlı" : "Bağlı değil"}</span><b>{b.ad}</b><span className="soluk">{b.aciklama}</span></li>))}</ul>
      )}
    </section>
  );
}
