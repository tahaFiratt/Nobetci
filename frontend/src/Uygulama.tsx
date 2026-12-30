import { useEffect, useState, type FormEvent } from "react";
import { al, ApiHatasi, gonder, type Kisi } from "./api";
import { OlayPanosu } from "./OlayPanosu";
import { Baglantilar, Mudahaleler, Rapor } from "./Sayfalar";

const SEKMELER = ["Olaylar", "Müdahaleler", "Haftalık rapor", "Bağlantılar"] as const;

export function Logo() {
  return (
    <span className="logo">
      <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2 4 7v6c0 4.500 3.300 7.700 8 9 4.700-1.300 8-4.500 8-9V7z" /><circle cx="12" cy="12" r="3" /></svg>
      Nöbetçi
    </span>
  );
}

/** Açık/koyu tema düğmesi. Seçim bu tarayıcıda hatırlanır. */
function TemaDugmesi() {
  const [acik, setAcik] = useState(() => { try { return localStorage.getItem("tema") === "acik"; } catch { return false; } });
  useEffect(() => {
    document.documentElement.dataset.tema = acik ? "acik" : "koyu";
    try { localStorage.setItem("tema", acik ? "acik" : "koyu"); } catch { /* tarayıcı izin vermiyorsa yalnızca bu sayfada geçerli */ }
  }, [acik]);
  return <button className="sade" onClick={() => setAcik(!acik)}>{acik ? "Koyu tema" : "Açık tema"}</button>;
}

export function Uygulama() {
  const [kisi, setKisi] = useState<Kisi | null>();
  const [sekme, setSekme] = useState<(typeof SEKMELER)[number]>("Olaylar");

  useEffect(() => { al<Partial<Kisi>>("/ben").then(k => setKisi(k.ad ? (k as Kisi) : null)).catch(() => setKisi(null)); }, []);

  if (kisi === undefined) return null;
  if (!kisi) return <Giris girildi={k => { setKisi(k); setSekme(k.bt ? "Olaylar" : "Haftalık rapor"); }} />;
  return (
    <>
      <header className="ust">
        <Logo />
        <nav aria-label="Sayfalar">
          {SEKMELER.map(s => <button key={s} aria-current={s === sekme ? "page" : undefined} onClick={() => setSekme(s)}>{s}</button>)}
        </nav>
        <span className="kim">{kisi.firma} · {kisi.ad}</span>
        <TemaDugmesi />
        <button className="sade" onClick={() => gonder("/cikis").finally(() => setKisi(null))}>Çıkış</button>
      </header>
      <main>
        {sekme === "Olaylar" && <OlayPanosu bt={kisi.bt} oturumBitti={() => setKisi(null)} />}
        {sekme === "Müdahaleler" && <Mudahaleler />}
        {sekme === "Haftalık rapor" && <Rapor />}
        {sekme === "Bağlantılar" && <Baglantilar />}
      </main>
    </>
  );
}

function Giris({ girildi }: { girildi: (k: Kisi) => void }) {
  const [kodGerekli, setKodGerekli] = useState(false);
  const [hata, setHata] = useState("");

  async function gir(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(e.currentTarget));
    setHata("");
    try {
      await gonder<Kisi>("/giris", f);
      girildi(await al<Kisi>("/ben")); // girişten sonra yeni güvenlik çerezi de alınır
    } catch (x) {
      if (x instanceof ApiHatasi && x.govde.kodGerekli) setKodGerekli(true);
      else setHata((x as Error).message);
    }
  }
  return (
    <div className="giris">
      <form onSubmit={gir}>
        <Logo />
        <p>Gece biri sisteminize girmeye çalışırsa fark eder, ne olduğunu Türkçe yazar.</p>
        <label>Kullanıcı adı<input name="kullanici" autoComplete="username" required autoFocus /></label>
        <label>Parola<input name="parola" type="password" autoComplete="current-password" required /></label>
        {kodGerekli && <label>Doğrulama kodu<input name="kod" inputMode="numeric" autoComplete="one-time-code" maxLength={6} required autoFocus /></label>}
        {hata && <p className="hata" role="alert">{hata}</p>}
        <button className="ana">Giriş yap</button>
      </form>
    </div>
  );
}
