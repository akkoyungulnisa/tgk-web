"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { api, hataMetni, jsonGonder, OturumHatasi } from "@/lib/api";
import { useBildir } from "@/components/Bildirimler";
import CsrfFormu from "@/components/CsrfFormu";
import { EkipListesi, EtkinlikListesi, Galeri, IsBirligiListesi, MesajListesi } from "@/components/Listeler";

type Durum = "kontrol" | "hazir" | "hata";

// Yönetim paneli. Sayfa Next.js'ten sunulduğu için yetki, yalnızca yöneticiye açık bir uca
// istek atılarak kontrol edilir; oturum yoksa giriş sayfasına gönderilir.
export default function YonetimPaneli() {
  const router = useRouter();
  const [durum, setDurum] = useState<Durum>("kontrol");
  const [hata, setHata] = useState("");

  useEffect(() => {
    api("/api/iletisim")
      .then(() => setDurum("hazir"))
      .catch((e) => {
        if (e instanceof OturumHatasi) {
          router.replace("/admin-giris");
        } else {
          setHata(hataMetni(e));
          setDurum("hata");
        }
      });
  }, [router]);

  if (durum === "kontrol") {
    return (
      <main>
        <p style={{ color: "#94a3b8", textAlign: "center" }}>Oturum kontrol ediliyor...</p>
      </main>
    );
  }
  if (durum === "hata") {
    return (
      <main>
        <p className="liste-hata" style={{ textAlign: "center" }}>
          Yönetim paneli açılamadı: {hata}
        </p>
        <p style={{ textAlign: "center" }}>
          <Link href="/admin-giris" style={{ color: "#38bdf8", textDecoration: "none" }}>
            Giriş sayfasına git →
          </Link>
        </p>
      </main>
    );
  }
  return <Panel />;
}

// Gönderim sırasında buton kilitlenir; başarıda form temizlenir ve liste yenilenir,
// hatada girilen bilgiler korunur ve hata gösterilir.
function AdminFormu({
  gonder,
  basariMetni,
  basarida,
  children,
}: {
  gonder: (veri: FormData) => Promise<unknown>;
  basariMetni: string;
  basarida: () => void;
  children: React.ReactNode;
}) {
  const bildir = useBildir();
  const [gonderiliyor, setGonderiliyor] = useState(false);

  async function onSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = e.currentTarget;
    const veri = new FormData(form);
    // Seçilmemiş dosya alanları gönderilmez
    for (const [ad, deger] of [...veri.entries()]) {
      if (deger instanceof File && deger.size === 0 && !deger.name) veri.delete(ad);
    }
    setGonderiliyor(true);
    try {
      await gonder(veri);
      form.reset();
      bildir(basariMetni);
      basarida();
    } catch (hata) {
      bildir(hataMetni(hata), "hata");
    } finally {
      setGonderiliyor(false);
    }
  }

  return (
    <form onSubmit={onSubmit}>
      {/* İstek sürerken alanlar ve buton kilitlenir (çift gönderim olmasın) */}
      <fieldset disabled={gonderiliyor} style={{ display: "contents" }}>
        {children}
      </fieldset>
    </form>
  );
}

function GonderButonu({ children }: { children: React.ReactNode }) {
  return <button type="submit">{children}</button>;
}

const RESIM_TURLERI = "image/jpeg,image/png,image/gif,image/webp";

function Panel() {
  const [surum, setSurum] = useState({ etkinlik: 0, ekip: 0, isBirligi: 0, galeri: 0 });
  const arttir = (anahtar: keyof typeof surum) => () => setSurum((s) => ({ ...s, [anahtar]: s[anahtar] + 1 }));

  return (
    <>
      <header className="admin-header">
        <div className="brand">
          <img src="/logo.jpg" alt="TGK Logo" className="brand-logo" />
          <div>
            <h1>TGK Yönetim Paneli</h1>
            <p>Mesajlar, Etkinlikler, Ekip, İş Birlikleri ve Galeri</p>
          </div>
        </div>
        <div style={{ display: "flex", gap: "0.75rem" }}>
          <Link href="/" className="nav-btn" style={{ background: "#334155" }}>
            Siteyi Gör
          </Link>
          <CsrfFormu
            action="/api/auth/logout"
            style={{ margin: 0, padding: 0, border: "none", background: "none" }}
          >
            <button type="submit" className="nav-btn" style={{ background: "#dc2626" }}>
              Çıkış Yap
            </button>
          </CsrfFormu>
        </div>
      </header>

      <main>
        <section>
          <h2>Gelen İletişim &amp; İş Birliği Mesajları</h2>
          <MesajListesi />
        </section>

        <section>
          <h2>Yeni Etkinlik / Duyuru Ekle</h2>
          <AdminFormu
            gonder={(v) => jsonGonder("/api/etkinlikler", Object.fromEntries(v.entries()))}
            basariMetni="Etkinlik/duyuru eklendi."
            basarida={arttir("etkinlik")}
          >
            <input type="text" name="baslik" maxLength={255} placeholder="Başlık (Örn: Makale Atölyesi #1)" required />
            <select name="tur" defaultValue="Etkinlik">
              <option value="Etkinlik">Etkinlik</option>
              <option value="Duyuru">Duyuru</option>
            </select>
            <input type="date" name="tarih" required />
            <input type="text" name="saat" maxLength={255} placeholder="Saat (Örn: 14:00 - Opsiyonel)" />
            <input
              type="text"
              name="konum"
              maxLength={255}
              placeholder="Konum / Platform (Örn: Mühendislik Fak. veya YouTube)"
            />
            <textarea name="aciklama" maxLength={1000} placeholder="Kısa Açıklama" />
            <input
              type="url"
              name="basvuruLinki"
              maxLength={255}
              placeholder="Başvuru / Yayın Linki (Opsiyonel, https://...)"
            />
            <GonderButonu>Etkinlik / Duyuru Ekle</GonderButonu>
          </AdminFormu>
          <EtkinlikListesi admin surum={surum.etkinlik} />
        </section>

        <section>
          <h2>Yönetim Kurulu / Ekip Üyesi Ekle</h2>
          <AdminFormu
            gonder={(v) => api("/api/ekip", { method: "POST", body: v })}
            basariMetni="Ekip üyesi eklendi."
            basarida={arttir("ekip")}
          >
            <input type="text" name="adSoyad" maxLength={255} placeholder="Ad Soyad" required />
            <input
              type="text"
              name="gorev"
              maxLength={255}
              placeholder="Görev (Örn: Kulüp Başkanı, Başkan Yardımcısı, Komite Lideri)"
              required
            />
            <input
              type="text"
              name="bolum"
              maxLength={255}
              placeholder="Bölüm / Sınıf (Opsiyonel, Örn: Bilgisayar Mühendisliği)"
            />
            <input
              type="url"
              name="sosyalLink"
              maxLength={255}
              placeholder="LinkedIn / GitHub Linki (Opsiyonel, https://...)"
            />
            <input type="file" name="dosya" accept={RESIM_TURLERI} />
            <GonderButonu>Üye Ekle</GonderButonu>
          </AdminFormu>
          <EkipListesi admin surum={surum.ekip} />
        </section>

        <section>
          <h2>Yeni İş Birliği Ekle</h2>
          <AdminFormu
            gonder={(v) => api("/api/is-birlikleri", { method: "POST", body: v })}
            basariMetni="İş birliği eklendi."
            basarida={arttir("isBirligi")}
          >
            <input type="text" name="kurumAdi" maxLength={255} placeholder="Kurum Adı" required />
            <input type="text" name="tur" maxLength={255} placeholder="Tür (Sponsorluk, Eğitim, Topluluk...)" />
            <textarea name="aciklama" maxLength={1000} placeholder="Açıklama" />
            <input type="file" name="dosya" accept={RESIM_TURLERI} />
            <GonderButonu>İş Birliği Ekle</GonderButonu>
          </AdminFormu>
          <IsBirligiListesi admin surum={surum.isBirligi} />
        </section>

        <section>
          <h2>Etkinlik Fotoğrafı Yükle</h2>
          <AdminFormu
            gonder={(v) => api("/api/galeri/yukle", { method: "POST", body: v })}
            basariMetni="Fotoğraf yüklendi."
            basarida={arttir("galeri")}
          >
            <input type="text" name="baslik" maxLength={255} placeholder="Fotoğraf Başlığı" required />
            <input
              type="text"
              name="kategori"
              maxLength={255}
              placeholder="Kategori (Atölye, Yarışma, Tanışma...)"
              required
            />
            <input type="date" name="tarih" required />
            <input type="file" name="dosya" accept={RESIM_TURLERI} required />
            <GonderButonu>Fotoğrafı Yükle</GonderButonu>
          </AdminFormu>
          <Galeri admin surum={surum.galeri} />
        </section>
      </main>
    </>
  );
}
