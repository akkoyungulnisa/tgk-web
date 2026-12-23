# frontend-tgk

Teknoloji ve Gelişim Kulübü sitesinin Next.js ön yüzü. `src/main/resources/static` altındaki
HTML/CSS tasarımı (ana sayfa, yönetici girişi, yönetim paneli) React bileşenlerine taşındı;
veriler Spring Boot backend'den gelir.

## Sayfalar

| Yol            | Eski sayfa          |
| -------------- | ------------------- |
| `/`            | `index.html`        |
| `/admin-giris` | `admin-giris.html`  |
| `/admin`       | `admin.html`        |

Eski `.html` yolları yeni sayfalara yönlendirilir (Spring Security giriş/çıkış sonrası bu yollara gönderir).

## Çalıştırma

Önce backend'i başlatın (varsayılan `http://localhost:8080`), sonra:

```bash
npm install
npm run dev        # http://localhost:3000
```

`/api/*` ve `/uploads/*` istekleri `next.config.ts` içindeki rewrite ile backend'e aktarılır;
tarayıcı açısından her şey aynı kökenden geldiği için oturum ve CSRF çerezleri olduğu gibi çalışır.

### Ortam değişkenleri

| Değişken      | Varsayılan              | Açıklama            |
| ------------- | ----------------------- | ------------------- |
| `BACKEND_URL` | `http://localhost:8080` | Spring Boot adresi  |

Backend tarafında ön yüzün kökeni CORS izin listesinde olmalı
(`CORS_ALLOWED_ORIGINS`, varsayılanda `http://localhost:3000` ve site alan adları var).
Ön yüz başka bir adreste yayınlanacaksa bu değişkene eklenmeli; yoksa yazma istekleri 403 alır.

## Yapı

- `app/globals.css` — orijinal `style.css`
- `app/page.tsx`, `app/admin-giris/`, `app/admin/` — sayfalar
- `components/Listeler.tsx` — etkinlik, ekip, iş birliği, galeri (lightbox) ve mesaj listeleri
- `components/CsrfFormu.tsx` — giriş/çıkış için CSRF alanlı klasik form
- `lib/api.ts` — API istekleri, hata mesajları, CSRF ve güvenli URL yardımcıları

## Sağlık kontrolü

| Adres                         | Ne kontrol eder                                   |
| ----------------------------- | ------------------------------------------------- |
| `GET /health`                 | Ön yüz + backend (`/actuator/health`); backend DOWN ise **503** |
| `GET /health?yalnizca=on`     | Yalnızca ön yüz (Docker HEALTHCHECK bunu kullanır) |
| Backend: `GET /actuator/health` | Veritabanı ve disk; `{"status":"UP"}` döner     |

## Dağıtım

### Backend — Render (Docker)

Repo kökündeki `render.yaml` (Blueprint) ve `Dockerfile` kullanılır: Render Dashboard > New > Blueprint.
Blueprint aşağıdaki ayarları kendisi yapar; `ADMIN_PASSWORD` ve `CORS_ALLOWED_ORIGINS` kurulumda sorulur.

- **Health Check Path:** `/actuator/health`
- **Ortam değişkenleri:**
  - `ADMIN_PASSWORD` — en az 12 karakter (zorunlu)
  - `CORS_ALLOWED_ORIGINS` — Vercel adresi dahil, virgülle: `https://<proje>.vercel.app,https://teknolojivegelisimkulubu.com,https://www.teknolojivegelisimkulubu.com`
  - `PORT` — Render kendisi verir, ayarlamayın
- **Kalıcı veri:** H2 veritabanı ve yüklenen görseller diskte tutulur. Render'da kalıcı disk yoksa
  her yeniden dağıtımda **silinir**. Disk eklenirse (ör. `/var/data`):
  `APP_DATA_DIR=/var/data/db`, `APP_UPLOAD_DIR=/var/data/uploads`.

### Ön yüz — Vercel

- **Root Directory:** `frontend-tgk`
- **Ortam değişkeni:** `BACKEND_URL=https://<backend>.onrender.com` — rewrite'lar derleme anında
  sabitlendiği için değiştirince yeniden dağıtım gerekir.

### Ön yüz — Docker (isteğe bağlı)

```bash
docker build --build-arg BACKEND_URL=https://<backend>.onrender.com -t tgk-frontend .
docker run -p 3000:3000 -e BACKEND_URL=https://<backend>.onrender.com tgk-frontend
```
