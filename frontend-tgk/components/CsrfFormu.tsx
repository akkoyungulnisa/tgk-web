"use client";

import { useRef } from "react";
import { csrfHazirla } from "@/lib/api";

// Spring Security'nin klasik form uçlarına (giriş/çıkış) gönderilen POST formu.
// Gönderimden hemen önce CSRF çerezi hazırlanır ve gizli _csrf alanına yazılır.
export default function CsrfFormu({
  action,
  style,
  children,
}: {
  action: string;
  style?: React.CSSProperties;
  children: React.ReactNode;
}) {
  const csrfRef = useRef<HTMLInputElement>(null);

  async function gonder(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = e.currentTarget;
    if (csrfRef.current) csrfRef.current.value = await csrfHazirla();
    form.submit();
  }

  return (
    <form action={action} method="POST" style={style} onSubmit={gonder}>
      <input ref={csrfRef} type="hidden" name="_csrf" defaultValue="" />
      {children}
    </form>
  );
}
