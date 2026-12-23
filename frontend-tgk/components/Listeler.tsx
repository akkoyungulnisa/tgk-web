"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import {
  api,
  guvenliId,
  guvenliUrl,
  hataMetni,
  type EkipUyesi,
  type Etkinlik,
  type GaleriFoto,
  type IletisimMesaji,
  type IsBirligi,
} from "@/lib/api";
import { useListe } from "@/lib/useListe";
import { useBildir } from "./Bildirimler";

interface ListeProps {
  admin?: boolean;
  /** Değiştiğinde liste yeniden yüklenir (form gönderiminden sonra). */
  surum?: number;
}

function Bos({ children }: { children: React.ReactNode }) {
  return <p style={{ color: "#94a3b8" }}>{children}</p>;
}

function ListeHatasi({ mesaj }: { mesaj: string }) {
  return <p className="liste-hata">Liste yüklenemedi: {mesaj}</p>;
}

// Silme: onay al, isteği gönder, sonucu bildir, listeyi yenile
function useSil(yenile: () => void) {
  const bildir = useBildir();
  return useCallback(
    async (url: string, onayMetni: string, basariMetni: string) => {
      if (!confirm(onayMetni)) return;
      try {
        await api(url, { method: "DELETE" });
        bildir(basariMetni);
      } catch (e) {
        bildir(hataMetni(e), "hata");
      }
      yenile();
    },
    [bildir, yenile],
  );
}

function SilButonu({ onClick, children = "Sil" }: { onClick: () => void; children?: React.ReactNode }) {
  return (
    <button type="button" className="nav-btn btn-sil" onClick={onClick}>
      {children}
    </button>
  );
}

// ---------- Etkinlikler ----------
export function EtkinlikListesi({ admin = false, surum = 0 }: ListeProps) {
  const { liste, hata, yenile } = useListe<Etkinlik>("/api/etkinlikler", surum);
  const sil = useSil(yenile);

  return (
    <div className="kart-grid">
      {hata ? (
        <ListeHatasi mesaj={hata} />
      ) : liste && liste.length === 0 ? (
        <Bos>Henüz yaklaşan etkinlik veya duyuru eklenmemiş.</Bos>
      ) : (
        liste?.map((e) => {
          const meta = [e.tarih, e.saat, e.konum].filter(Boolean).join(" • ");
          const basvuruUrl = guvenliUrl(e.basvuruLinki);
          return (
            <div className="kart" key={e.id}>
              <span className={`etiket ${e.tur === "Duyuru" ? "etiket-duyuru" : "etiket-etkinlik"}`}>
                {e.tur || "Etkinlik"}
              </span>
              <h3>{e.baslik}</h3>
              <div className="etkinlik-meta">{meta}</div>
              <p>{e.aciklama}</p>
              {basvuruUrl && (
                <a href={basvuruUrl} target="_blank" rel="noopener noreferrer" className="btn-basvur">
                  Detay / Başvuru
                </a>
              )}
              {admin && (
                <SilButonu
                  onClick={() =>
                    sil(
                      `/api/etkinlikler/${guvenliId(e.id)}`,
                      "Bu etkinlik/duyuru silinsin mi?",
                      "Etkinlik/duyuru silindi.",
                    )
                  }
                />
              )}
            </div>
          );
        })
      )}
    </div>
  );
}

// ---------- Ekip ----------
export function EkipListesi({ admin = false, surum = 0 }: ListeProps) {
  const { liste, hata, yenile } = useListe<EkipUyesi>("/api/ekip", surum);
  const sil = useSil(yenile);

  return (
    <div className="kart-grid">
      {hata ? (
        <ListeHatasi mesaj={hata} />
      ) : liste && liste.length === 0 ? (
        <Bos>Henüz ekip üyesi eklenmemiş.</Bos>
      ) : (
        liste?.map((u) => {
          const foto = guvenliUrl(u.fotoUrl) || "/logo.jpg";
          const sosyalUrl = guvenliUrl(u.sosyalLink);
          return (
            <div className="kart ekip-kart" key={u.id}>
              <img src={foto} alt={u.adSoyad} className="ekip-foto" />
              <small>{u.gorev}</small>
              <h3>{u.adSoyad}</h3>
              {u.bolum && <p className="ekip-bolum">{u.bolum}</p>}
              {sosyalUrl && (
                <a href={sosyalUrl} target="_blank" rel="noopener noreferrer" className="ekip-link">
                  Profili Gör →
                </a>
              )}
              {admin && (
                <SilButonu
                  onClick={() =>
                    sil(`/api/ekip/${guvenliId(u.id)}`, "Bu ekip üyesi silinsin mi?", "Ekip üyesi silindi.")
                  }
                />
              )}
            </div>
          );
        })
      )}
    </div>
  );
}

// ---------- İş birlikleri ----------
export function IsBirligiListesi({ admin = false, surum = 0 }: ListeProps) {
  const { liste, hata, yenile } = useListe<IsBirligi>("/api/is-birlikleri", surum);
  const sil = useSil(yenile);

  return (
    <div className="kart-grid">
      {hata ? (
        <ListeHatasi mesaj={hata} />
      ) : liste && liste.length === 0 ? (
        <Bos>Henüz iş birliği eklenmemiş.</Bos>
      ) : (
        liste?.map((item) => {
          const logo = guvenliUrl(item.logoUrl);
          return (
            <div className="kart" key={item.id}>
              {logo && <img src={logo} alt={item.kurumAdi} className="isbirligi-logo" />}
              <small>{item.tur || "İş Birliği"}</small>
              <h3>{item.kurumAdi}</h3>
              <p>{item.aciklama}</p>
              {admin && (
                <SilButonu
                  onClick={() =>
                    sil(
                      `/api/is-birlikleri/${guvenliId(item.id)}`,
                      "Bu iş birliği silinsin mi?",
                      "İş birliği silindi.",
                    )
                  }
                />
              )}
            </div>
          );
        })
      )}
    </div>
  );
}

// ---------- Galeri + lightbox ----------
interface LightboxVerisi {
  url: string;
  baslik: string;
  meta: string;
}

export function Galeri({ admin = false, surum = 0 }: ListeProps) {
  const { liste, hata, yenile } = useListe<GaleriFoto>("/api/galeri", surum);
  const [aktifKategori, setAktifKategori] = useState("Tümü");
  const [lightbox, setLightbox] = useState<LightboxVerisi | null>(null);
  const sil = useSil(yenile);

  // Kategoriler tüm listeden çıkarılır; filtreleme istemci tarafında yapılır
  const kategoriler = useMemo(
    () => ["Tümü", ...new Set((liste ?? []).map((f) => f.kategori).filter((k): k is string => !!k))],
    [liste],
  );
  const kategori = kategoriler.includes(aktifKategori) ? aktifKategori : "Tümü";
  const gorunen = (liste ?? []).filter((f) => kategori === "Tümü" || f.kategori === kategori);

  useEffect(() => {
    if (!lightbox) return;
    const tus = (e: KeyboardEvent) => {
      if (e.key === "Escape") setLightbox(null);
    };
    document.addEventListener("keydown", tus);
    return () => document.removeEventListener("keydown", tus);
  }, [lightbox]);

  return (
    <>
      {kategoriler.length > 1 && (
        <div className="filtre-bar">
          {kategoriler.map((kat) => (
            <button
              type="button"
              key={kat}
              className={`filtre-btn ${kat === kategori ? "aktif" : ""}`}
              onClick={() => setAktifKategori(kat)}
            >
              {kat}
            </button>
          ))}
        </div>
      )}

      <div className="kart-grid">
        {hata ? (
          <ListeHatasi mesaj={hata} />
        ) : liste && gorunen.length === 0 ? (
          <Bos>Bu kategoride fotoğraf bulunmuyor.</Bos>
        ) : (
          gorunen.map((foto) => {
            const meta = `${foto.kategori || ""} • ${foto.tarih || ""}`;
            const resim = guvenliUrl(foto.resimUrl);
            return (
              <div className="kart" key={foto.id}>
                <img
                  src={resim}
                  alt={foto.baslik}
                  className="galeri-resim"
                  onClick={() => resim && setLightbox({ url: resim, baslik: foto.baslik, meta })}
                />
                <h3>{foto.baslik}</h3>
                <small>{meta}</small>
                {admin && (
                  <SilButonu
                    onClick={() =>
                      sil(`/api/galeri/${guvenliId(foto.id)}`, "Bu fotoğraf silinsin mi?", "Fotoğraf silindi.")
                    }
                  />
                )}
              </div>
            );
          })
        )}
      </div>

      <div
        className={`lightbox ${lightbox ? "acik" : ""}`}
        onClick={(e) => {
          if (e.target === e.currentTarget) setLightbox(null);
        }}
      >
        <button type="button" className="lightbox-kapat" aria-label="Kapat" onClick={() => setLightbox(null)}>
          &times;
        </button>
        {lightbox && (
          <>
            <img src={lightbox.url} alt={lightbox.baslik} />
            <div className="lightbox-bilgi">
              <h3>{lightbox.baslik}</h3>
              <small>{lightbox.meta}</small>
            </div>
          </>
        )}
      </div>
    </>
  );
}

// ---------- Gelen mesajlar (yalnızca yönetici) ----------
export function MesajListesi({ surum = 0 }: ListeProps) {
  const { liste, hata, yenile } = useListe<IletisimMesaji>("/api/iletisim", surum);
  const sil = useSil(yenile);

  return (
    <div className="kart-grid">
      {hata ? (
        <ListeHatasi mesaj={hata} />
      ) : liste && liste.length === 0 ? (
        <Bos>Henüz gelen mesaj yok.</Bos>
      ) : (
        liste?.map((m) => {
          const tarih = m.gonderimTarihi ? String(m.gonderimTarihi).replace("T", " ").slice(0, 16) : "";
          return (
            <div className="kart" key={m.id}>
              <span className="etiket etiket-etkinlik">{m.konu || "İletişim"}</span>
              <h3>{m.adSoyad}</h3>
              <div className="etkinlik-meta">
                {m.email} • {tarih}
              </div>
              <p>{m.mesaj}</p>
              <SilButonu
                onClick={() => sil(`/api/iletisim/${guvenliId(m.id)}`, "Bu mesaj silinsin mi?", "Mesaj silindi.")}
              >
                Mesajı Sil
              </SilButonu>
            </div>
          );
        })
      )}
    </div>
  );
}
