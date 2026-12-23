import type { NextConfig } from "next";

// Spring Boot backend'in adresi (Render). Rewrite'lar derleme anında sabitlenir:
// Vercel'de ortam değişkeni olarak, Docker'da --build-arg ile verilmeli. /api ve /uploads istekleri buraya aktarılır;
// böylece tarayıcı açısından her şey aynı kökenden gelir (çerezler ve CSRF sorunsuz çalışır).
const BACKEND_URL = (process.env.BACKEND_URL || "http://localhost:8080").replace(/\/$/, "");

const nextConfig: NextConfig = {
  // Docker imajı için: .next/standalone altında node_modules gerektirmeyen sunucu üretir (Vercel bunu yok sayar)
  output: "standalone",
  cacheComponents: true,
  partialPrefetching: true,

  async rewrites() {
    return [
      { source: "/api/:path*", destination: `${BACKEND_URL}/api/:path*` },
      { source: "/uploads/:path*", destination: `${BACKEND_URL}/uploads/:path*` },
    ];
  },

  // Spring Security giriş/çıkış sonrası eski statik sayfa yollarına yönlendirir
  async redirects() {
    return [
      { source: "/index.html", destination: "/", permanent: false },
      { source: "/admin.html", destination: "/admin", permanent: false },
      { source: "/admin-giris.html", destination: "/admin-giris", permanent: false },
    ];
  },
};

export default nextConfig;
