"use client";

import { useSearchParams } from "next/navigation";

// Spring Security hatalı girişte ?hata=true ile geri yönlendirir
export default function GirisHatasi() {
  const params = useSearchParams();
  if (params.get("hata") !== "true") return null;
  return <p style={{ color: "#f87171", textAlign: "center" }}>Kullanıcı adı veya şifre hatalı.</p>;
}
