import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import CsrfFormu from "@/components/CsrfFormu";
import GirisHatasi from "./GirisHatasi";

export const metadata: Metadata = {
  title: "Admin Girişi - TGK",
};

export default function AdminGiris() {
  return (
    <main style={{ maxWidth: 420, marginTop: "5rem" }}>
      <h2 style={{ textAlign: "center" }}>Yönetici Girişi</h2>
      <Suspense fallback={null}>
        <GirisHatasi />
      </Suspense>
      <CsrfFormu action="/api/auth/login">
        <input type="text" name="username" placeholder="Kullanıcı Adı" autoComplete="username" required />
        <input type="password" name="password" placeholder="Şifre" autoComplete="current-password" required />
        <button type="submit">Giriş Yap</button>
      </CsrfFormu>
      <p style={{ textAlign: "center" }}>
        <Link href="/" style={{ color: "#38bdf8", textDecoration: "none" }}>
          ← Ana Sayfaya Dön
        </Link>
      </p>
    </main>
  );
}
