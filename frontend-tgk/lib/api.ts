// ---------- Tipler ----------
export interface Etkinlik {
  id: number;
  baslik: string;
  tur?: string;
  tarih?: string;
  saat?: string;
  konum?: string;
  aciklama?: string;
  basvuruLinki?: string;
}

export interface EkipUyesi {
  id: number;
  adSoyad: string;
  gorev: string;
  bolum?: string;
  sosyalLink?: string;
  fotoUrl?: string;
}

export interface IsBirligi {
  id: number;
  kurumAdi: string;
  tur?: string;
  aciklama?: string;
  logoUrl?: string;
}

export interface GaleriFoto {
  id: number;
  baslik: string;
  kategori?: string;
  tarih?: string;
  resimUrl?: string;
}

export interface IletisimMesaji {
  id: number;
  adSoyad: string;
  email: string;
  konu?: string;
  mesaj: string;
  gonderimTarihi?: string;
}

// ---------- Güvenlik yardımcıları ----------
// href/src için yalnızca http(s) ve site içi yollara izin verir; "javascript:" vb. engellenir.
export function guvenliUrl(deger: unknown): string {
  const metin = String(deger ?? "").trim();
  if (!metin) return "";
  try {
    const url = new URL(metin, window.location.origin);
    if (url.protocol === "http:" || url.protocol === "https:") return url.href;
  } catch {
    /* geçersiz URL */
  }
  return "";
}

export function guvenliId(deger: unknown): string {
  const metin = String(deger ?? "").trim();
  return /^[a-zA-Z0-9_-]+$/.test(metin) ? metin : "";
}

// ---------- CSRF ----------
// Sunucu token'ı XSRF-TOKEN çerezinde gönderir; değiştiren istekler X-XSRF-TOKEN başlığıyla,
// klasik formlar (giriş/çıkış) gizli _csrf alanıyla geri gönderir.
export function csrfToken(): string {
  if (typeof document === "undefined") return "";
  const eslesme = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]*)/);
  return eslesme ? decodeURIComponent(eslesme[1]) : "";
}

// Sayfa Next.js'ten geldiği için çerez ancak backend'e ilk istekte oluşur.
// Formdan önce çerez yoksa herkese açık bir uçtan alınır.
export async function csrfHazirla(): Promise<string> {
  if (!csrfToken()) {
    try {
      await fetch("/api/etkinlikler", { credentials: "same-origin" });
    } catch {
      /* gönderimde hata zaten gösterilir */
    }
  }
  return csrfToken();
}

// ---------- API istekleri ----------
// Tüm istekler buradan geçer: HTTP sonucu kontrol edilir, hata anlaşılır bir mesajla fırlatılır.
export class ApiHatasi extends Error {}

const GIRIS_YOLLARI = ["/admin-giris", "/admin-giris.html"];

export async function api<T = unknown>(url: string, secenekler: RequestInit = {}): Promise<T> {
  const yontem = (secenekler.method || "GET").toUpperCase();
  const ayar: RequestInit = { credentials: "same-origin", ...secenekler };
  if (yontem !== "GET") {
    const token = await csrfHazirla();
    ayar.headers = { ...(secenekler.headers as Record<string, string>), "X-XSRF-TOKEN": token };
  }

  let yanit: Response;
  try {
    yanit = await fetch(url, ayar);
  } catch {
    throw new ApiHatasi("Sunucuya ulaşılamadı. İnternet bağlantınızı kontrol edip tekrar deneyin.");
  }

  // Oturum düşmüşse Spring Security isteği giriş sayfasına yönlendirir; fetch bunu 200 olarak görür.
  if (yanit.redirected && GIRIS_YOLLARI.includes(new URL(yanit.url).pathname)) {
    throw new OturumHatasi("Oturumunuz sona ermiş. Lütfen tekrar giriş yapın.");
  }
  if (!yanit.ok) {
    throw new ApiHatasi(await hataMesaji(yanit));
  }
  if (yanit.status === 204) return null as T;
  const icerikTuru = yanit.headers.get("Content-Type") || "";
  return (icerikTuru.includes("application/json") ? yanit.json() : yanit.text()) as Promise<T>;
}

export class OturumHatasi extends ApiHatasi {}

async function hataMesaji(yanit: Response): Promise<string> {
  let metin = "";
  try {
    metin = (await yanit.text()).trim();
  } catch {
    /* gövde okunamadı */
  }
  // Sunucunun düz metin açıklaması varsa (ör. "Desteklenmeyen dosya...") onu göster
  if (metin && !metin.startsWith("{") && !metin.startsWith("<") && metin.length <= 1000) {
    return metin;
  }
  switch (yanit.status) {
    case 400:
      return "Gönderilen bilgiler geçersiz. Alanları kontrol edip tekrar deneyin.";
    case 401:
    case 403:
      return "Bu işlem için yetkiniz yok veya oturumunuz sona ermiş. Sayfayı yenileyip tekrar deneyin.";
    case 404:
      return "Kayıt bulunamadı. Sayfayı yenileyip tekrar deneyin.";
    case 413:
      return "Dosya çok büyük.";
    default:
      return `Sunucu hatası (${yanit.status}). Lütfen daha sonra tekrar deneyin.`;
  }
}

export function jsonGonder(url: string, veri: unknown) {
  return api(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(veri),
  });
}

export function hataMetni(hata: unknown): string {
  return hata instanceof Error ? hata.message : "Beklenmeyen bir hata oluştu.";
}
