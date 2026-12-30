// Sunucuyla konuşan tek dosya. Tipler, Java tarafındaki sınıfların karşılığıdır.
export type Onem = "KRITIK" | "YUKSEK" | "ORTA" | "DUSUK";
export interface Kisi { ad: string; bt: boolean; firma: string }
export interface Olay {
  id: number; baslik: string; sunucu: string; kullanici: string | null; kaynakIp: string | null; onem: Onem; puan: number;
  acik: boolean; kapanisNedeni: string | null; sonZaman: string; uyariSayisi: number; guncelleme: boolean; girisBasarili: boolean;
  anomaliPuani: number | null; anomaliGerekcesi: string | null; neOldu: string; neKadarCiddi: string; neYapmali: string;
  aciklamaKaynagi: string; maskeliMetin: string; ornekVeri: boolean;
}
export interface Akis { no: number; asama: string; metin: string }
export interface Mudahale {
  id: number; olayId: number; eylem: "IP_ENGELLE" | "IP_ENGELI_KALDIR" | "HESAP_KILITLE" | "HESAP_AC"; hedef: string; sunucu: string;
  kararVeren: string; yol: string; zaman: string; bitis: string | null; etkin: boolean; simulasyon: boolean;
}
export interface Pano { ozet: { acikKritik: number; engellenenIp: number; guncellemeEksik: number }; olaylar: Olay[]; akis: Akis[] }
export interface Detay {
  olay: Olay; zaman: { id: number; zaman: string; metin: string }[];
  uyarilar: { id: number; kuralNo: string; kuralSeviye: number; kuralAciklama: string; hamKayit: string }[];
  mudahaleler: Mudahale[]; mesaj: string; dugmeler: { text: string; callback_data: string }[];
}
export interface Rapor {
  firma: string; donem: string; sonuc: string; incelenenKayit: number; olay: number; kritik: number; engellenenIp: number;
  olaylar: { zaman: string; baslik: string; onem: string; sonuc: string }[]; acikRiskler: string[]; karar: string; ornekVeri: boolean;
}
export interface Baglanti { ad: string; bagli: boolean; aciklama: string }

export class ApiHatasi extends Error {
  constructor(public kod: number, public govde: { hata?: string; message?: string; kodGerekli?: boolean }) {
    super(govde.hata || govde.message || "İşlem tamamlanamadı. Sunucunun çalıştığını kontrol edin.");
  }
}

async function iste<T>(yontem: string, yol: string, govde?: unknown): Promise<T> {
  const csrf = document.cookie.match(/XSRF-TOKEN=([^;]+)/)?.[1];
  const c = await fetch("/api" + yol, {
    method: yontem,
    headers: { "Content-Type": "application/json", ...(csrf ? { "X-XSRF-TOKEN": decodeURIComponent(csrf) } : {}) },
    body: govde === undefined ? undefined : JSON.stringify(govde),
  });
  const metin = await c.text();
  let veri: any = {};
  try { veri = metin ? JSON.parse(metin) : {}; } catch { /* JSON olmayan hata sayfası */ }
  if (!c.ok) throw new ApiHatasi(c.status, veri);
  return veri as T;
}
export const al = <T,>(yol: string) => iste<T>("GET", yol);
export const gonder = <T = void,>(yol: string, govde?: unknown) => iste<T>("POST", yol, govde);

const bicim = (o: Intl.DateTimeFormatOptions) => {
  const f = new Intl.DateTimeFormat("tr-TR", { timeZone: "Europe/Istanbul", ...o });
  return (z: string) => f.format(new Date(z));
};
export const saat = (z: string) => bicim({ hour: "2-digit", minute: "2-digit" })(z).replace(":", ".");
export const gunSaat = (z: string) => bicim({ day: "numeric", month: "short" })(z) + " " + saat(z);
export const ONEM: Record<Onem, string> = { KRITIK: "Kritik", YUKSEK: "Yüksek", ORTA: "Orta", DUSUK: "Düşük" };
