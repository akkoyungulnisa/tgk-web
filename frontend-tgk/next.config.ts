import type { NextConfig } from "next";

// Spring Boot backend'in adresi. /api ve /uploads istekleri buraya aktarılır;
// böylece tarayıcı açısından her şey aynı kökenden gelir (çerezler ve CSRF sorunsuz çalışır).
const BACKEND_URL = (process.env.BACKEND_URL || "http://localhost:8080").replace(/\/$/, "");

const nextConfig: NextConfig = {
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
