"use client";

import { useRef, useState } from "react";
import { hataMetni, jsonGonder } from "@/lib/api";

export default function IletisimFormu() {
  const [gonderiliyor, setGonderiliyor] = useState(false);
  const [durum, setDurum] = useState<{ metin: string; hata: boolean } | null>(null);
  const durumRef = useRef<HTMLParagraphElement>(null);

  async function gonder(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = e.currentTarget;
    const v = new FormData(form);
    const veri = {
      adSoyad: v.get("adSoyad"),
      email: v.get("email"),
      konu: v.get("konu"),
      mesaj: v.get("mesaj"),
    };
    setGonderiliyor(true);
    try {
      await jsonGonder("/api/iletisim", veri);
      form.reset();
      setDurum({ metin: "Mesajınız iletildi! En kısa sürede dönüş yapılacaktır.", hata: false });
    } catch (hata) {
      // Ziyaretçinin yazdığı mesaj silinmez
      setDurum({ metin: `Mesajınız gönderilemedi: ${hataMetni(hata)}`, hata: true });
    } finally {
      setGonderiliyor(false);
      requestAnimationFrame(() => durumRef.current?.scrollIntoView({ block: "nearest", behavior: "smooth" }));
    }
  }

  return (
    <form onSubmit={gonder}>
      <input type="text" name="adSoyad" maxLength={255} placeholder="Adınız Soyadınız / Kurum Adı" required />
      <input type="email" name="email" maxLength={255} placeholder="E-posta Adresiniz" required />
      <select name="konu" defaultValue="İş Birliği / Sponsorluk">
        <option value="İş Birliği / Sponsorluk">İş Birliği / Sponsorluk</option>
        <option value="Etkinlik / Konuşmacı Teklifi">Etkinlik / Konuşmacı Teklifi</option>
        <option value="Genel Soru / Öneri">Genel Soru / Öneri</option>
      </select>
      <textarea name="mesaj" maxLength={2000} rows={4} placeholder="Mesajınız..." required />
      <button type="submit" disabled={gonderiliyor}>
        Mesajı Gönder
      </button>
      {durum && (
        <p ref={durumRef} className={durum.hata ? "durum-hata" : undefined} style={{ color: "#10b981", fontWeight: 600 }}>
          {durum.metin}
        </p>
      )}
    </form>
  );
}
