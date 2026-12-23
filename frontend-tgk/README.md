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
