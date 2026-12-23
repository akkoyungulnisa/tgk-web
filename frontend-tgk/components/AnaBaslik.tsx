"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { UYELIK_FORMU } from "@/lib/sabitler";

const MENU = [
  { href: "#hakkimizda", ad: "Hakkımızda" },
  { href: "#etkinlikler", ad: "Etkinlikler" },
  { href: "#ekip", ad: "Ekibimiz" },
  { href: "#is-birlikleri", ad: "İş Birlikleri" },
  { href: "#galeri", ad: "Galeri" },
  { href: "#iletisim", ad: "İletişim" },
];

export default function AnaBaslik() {
  const headerRef = useRef<HTMLElement>(null);
  const toggleRef = useRef<HTMLButtonElement>(null);
  const [acik, setAcik] = useState(false);

  // Menü kapalıyken başlığın yüksekliği bölüm atlama boşluğu (--header-h) olarak kullanılır
  const yukseklikGuncelle = useCallback(() => {
    const header = headerRef.current;
    if (!header || header.classList.contains("menu-acik")) return;
    document.documentElement.style.setProperty("--header-h", header.offsetHeight + "px");
  }, []);

  useEffect(() => {
    const header = headerRef.current;
    if (!header) return;
    yukseklikGuncelle();
    const gozlemci = new ResizeObserver(yukseklikGuncelle);
    gozlemci.observe(header);

    // Geniş ekrana geçilince açık menü durumu kalmasın
    const genis = window.matchMedia("(min-width: 1180px)");
    const genisDegisti = (e: MediaQueryListEvent) => {
      if (e.matches) setAcik(false);
    };
    genis.addEventListener("change", genisDegisti);

    return () => {
      gozlemci.disconnect();
      genis.removeEventListener("change", genisDegisti);
    };
  }, [yukseklikGuncelle]);

  useEffect(() => {
    if (!acik) {
      yukseklikGuncelle();
      return;
    }
    const tus = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setAcik(false);
        toggleRef.current?.focus();
      }
    };
    document.addEventListener("keydown", tus);
    return () => document.removeEventListener("keydown", tus);
  }, [acik, yukseklikGuncelle]);

  return (
    <header ref={headerRef} className={`js-menu ${acik ? "menu-acik" : ""}`}>
      <div className="brand">
        <img src="/logo.jpg" alt="TGK Logo" className="brand-logo" />
        <div>
          <h1>Teknoloji ve Gelişim Kulübü</h1>
          <p>Niğde Ömer Halisdemir Üniversitesi</p>
        </div>
      </div>
      <button
        ref={toggleRef}
        type="button"
        className="menu-toggle"
        aria-expanded={acik}
        aria-controls="anaMenu"
        aria-label={acik ? "Menüyü kapat" : "Menüyü aç"}
        onClick={() => setAcik((a) => !a)}
      >
        <span></span>
        <span></span>
        <span></span>
      </button>
      {/* Bir bağlantıya tıklanınca menü kapanır */}
      <nav
        className="nav-links"
        id="anaMenu"
        aria-label="Ana menü"
        onClick={(e) => {
          if ((e.target as HTMLElement).closest("a")) setAcik(false);
        }}
      >
        {MENU.map((m) => (
          <a key={m.href} href={m.href}>
            {m.ad}
          </a>
        ))}
        <a href={UYELIK_FORMU} target="_blank" rel="noopener noreferrer" className="btn-uye">
          Üye Ol
        </a>
        <Link href="/admin-giris" className="nav-btn">
          Admin Girişi
        </Link>
      </nav>
    </header>
  );
}
