const isAdmin = document.body.dataset.admin === "true";
let aktifKategori = "Tümü";

// ---------- XSS koruması ----------
// API'den gelen her metin HTML'e eklenmeden önce kaçırılır (ör. iletişim formundan gelen mesajlar).
function esc(deger) {
    return String(deger ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

// href/src için yalnızca http(s) ve site içi yollara izin verir; "javascript:" vb. engellenir.
function guvenliUrl(deger) {
    const metin = String(deger ?? "").trim();
    if (!metin) return "";
    try {
        const url = new URL(metin, window.location.origin);
        if (url.protocol === "http:" || url.protocol === "https:") return url.href;
    } catch (_) { /* geçersiz URL */ }
    return "";
}

// Sil butonlarına yalnızca sayısal id yazılır
function guvenliId(deger) {
    const id = Number(deger);
    return Number.isSafeInteger(id) ? id : 0;
}

// ---------- API istekleri ----------
// Tüm istekler buradan geçer: HTTP sonucu kontrol edilir, hata anlaşılır bir mesajla fırlatılır.
class ApiHatasi extends Error {}

async function api(url, secenekler = {}) {
    const yontem = (secenekler.method || "GET").toUpperCase();
    const ayar = { ...secenekler };
    if (yontem !== "GET") {
        ayar.headers = csrfBasliklari(secenekler.headers || {});
    }

    let yanit;
    try {
        yanit = await fetch(url, ayar);
    } catch (_) {
        throw new ApiHatasi("Sunucuya ulaşılamadı. İnternet bağlantınızı kontrol edip tekrar deneyin.");
    }

    // Oturum düşmüşse Spring Security isteği giriş sayfasına yönlendirir; fetch bunu 200 olarak görür.
    if (yanit.redirected && new URL(yanit.url).pathname === "/admin-giris.html") {
        throw new ApiHatasi("Oturumunuz sona ermiş. Sayfayı yenileyip tekrar giriş yapın.");
    }
    if (!yanit.ok) {
        throw new ApiHatasi(await hataMesaji(yanit));
    }
    if (yanit.status === 204) return null;
    const icerikTuru = yanit.headers.get("Content-Type") || "";
    return icerikTuru.includes("application/json") ? yanit.json() : yanit.text();
}

async function hataMesaji(yanit) {
    let metin = "";
    try {
        metin = (await yanit.text()).trim();
    } catch (_) { /* gövde okunamadı */ }
    // Sunucunun düz metin açıklaması varsa (ör. "Desteklenmeyen dosya...") onu göster
    if (metin && !metin.startsWith("{") && !metin.startsWith("<") && metin.length <= 1000) {
        return metin;
    }
    switch (yanit.status) {
        case 400: return "Gönderilen bilgiler geçersiz. Alanları kontrol edip tekrar deneyin.";
        case 401:
        case 403: return "Bu işlem için yetkiniz yok veya oturumunuz sona ermiş. Sayfayı yenileyip tekrar deneyin.";
        case 404: return "Kayıt bulunamadı. Sayfayı yenileyip tekrar deneyin.";
        case 413: return "Dosya çok büyük.";
        default: return `Sunucu hatası (${yanit.status}). Lütfen daha sonra tekrar deneyin.`;
    }
}

// ---------- Kullanıcı bildirimleri ----------
function bildir(mesaj, tur = "basari") {
    let kutu = document.getElementById("bildirimler");
    if (!kutu) {
        kutu = document.createElement("div");
        kutu.id = "bildirimler";
        kutu.className = "bildirimler";
        document.body.appendChild(kutu);
    }
    const bildirim = document.createElement("div");
    bildirim.className = `bildirim bildirim-${tur}`;
    bildirim.setAttribute("role", tur === "hata" ? "alert" : "status");
    bildirim.textContent = mesaj;
    bildirim.title = "Kapatmak için tıklayın";
    bildirim.addEventListener("click", () => bildirim.remove());
    kutu.appendChild(bildirim);
    setTimeout(() => bildirim.remove(), tur === "hata" ? 8000 : 4000);
}

// Liste yüklenemezse alanda hata gösterilir (metin textContent ile yazılır)
function listeHatasi(alan, hata) {
    const p = document.createElement("p");
    p.className = "liste-hata";
    p.textContent = `Liste yüklenemedi: ${hata.message}`;
    alan.replaceChildren(p);
}

async function listeGetir(alan, url) {
    try {
        const liste = await api(url);
        if (!Array.isArray(liste)) throw new ApiHatasi("Sunucudan beklenmeyen yanıt geldi.");
        return liste;
    } catch (hata) {
        listeHatasi(alan, hata);
        return null;
    }
}

async function mesajlariYukle() {
    const alan = document.getElementById("mesajListesi");
    if (!alan || !isAdmin) return;

    const liste = await listeGetir(alan, "/api/iletisim");
    if (!liste) return;

    if (liste.length === 0) {
        alan.innerHTML = "<p style='color:#94a3b8;'>Henüz gelen mesaj yok.</p>";
        return;
    }

    alan.innerHTML = liste.map(m => {
        const tarih = m.gonderimTarihi ? String(m.gonderimTarihi).replace("T", " ").slice(0, 16) : "";
        return `
            <div class="kart">
                <span class="etiket etiket-etkinlik">${esc(m.konu || "İletişim")}</span>
                <h3>${esc(m.adSoyad)}</h3>
                <div class="etkinlik-meta">${esc(m.email)} • ${esc(tarih)}</div>
                <p>${esc(m.mesaj)}</p>
                <button class="nav-btn btn-sil" onclick="mesajSil(${guvenliId(m.id)})">Mesajı Sil</button>
            </div>
        `;
    }).join("");
}

async function etkinlikleriYukle() {
    const alan = document.getElementById("etkinlikListesi");
    if (!alan) return;

    const liste = await listeGetir(alan, "/api/etkinlikler");
    if (!liste) return;

    if (liste.length === 0) {
        alan.innerHTML = "<p style='color:#94a3b8;'>Henüz yaklaşan etkinlik veya duyuru eklenmemiş.</p>";
        return;
    }

    alan.innerHTML = liste.map(e => {
        const turSinif = e.tur === "Duyuru" ? "etiket-duyuru" : "etiket-etkinlik";
        const meta = [e.tarih, e.saat, e.konum].filter(Boolean).join(" • ");
        const basvuruUrl = guvenliUrl(e.basvuruLinki);
        const linkBtn = basvuruUrl
            ? `<a href="${esc(basvuruUrl)}" target="_blank" rel="noopener noreferrer" class="btn-basvur">Detay / Başvuru</a>`
            : "";
        const silBtn = isAdmin
            ? `<button class="nav-btn btn-sil" onclick="etkinlikSil(${guvenliId(e.id)})">Sil</button>`
            : "";

        return `
            <div class="kart">
                <span class="etiket ${turSinif}">${esc(e.tur || "Etkinlik")}</span>
                <h3>${esc(e.baslik)}</h3>
                <div class="etkinlik-meta">${esc(meta)}</div>
                <p>${esc(e.aciklama)}</p>
                ${linkBtn}
                ${silBtn}
            </div>
        `;
    }).join("");
}

async function ekibiYukle() {
    const alan = document.getElementById("ekipListesi");
    if (!alan) return;

    const liste = await listeGetir(alan, "/api/ekip");
    if (!liste) return;

    if (liste.length === 0) {
        alan.innerHTML = "<p style='color:#94a3b8;'>Henüz ekip üyesi eklenmemiş.</p>";
        return;
    }

    alan.innerHTML = liste.map(u => {
        const foto = guvenliUrl(u.fotoUrl) || "/logo.jpg";
        const bolumHtml = u.bolum ? `<p class="ekip-bolum">${esc(u.bolum)}</p>` : "";
        const sosyalUrl = guvenliUrl(u.sosyalLink);
        const linkHtml = sosyalUrl
            ? `<a href="${esc(sosyalUrl)}" target="_blank" rel="noopener noreferrer" class="ekip-link">Profili Gör →</a>`
            : "";
        const silBtn = isAdmin
            ? `<button class="nav-btn btn-sil" onclick="ekipSil(${guvenliId(u.id)})">Sil</button>`
            : "";

        return `
            <div class="kart ekip-kart">
                <img src="${esc(foto)}" alt="${esc(u.adSoyad)}" class="ekip-foto">
                <small>${esc(u.gorev)}</small>
                <h3>${esc(u.adSoyad)}</h3>
                ${bolumHtml}
                ${linkHtml}
                ${silBtn}
            </div>
        `;
    }).join("");
}

async function isBirlikleriniYukle() {
    const alan = document.getElementById("isBirligiListesi");
    if (!alan) return;

    const liste = await listeGetir(alan, "/api/is-birlikleri");
    if (!liste) return;

    if (liste.length === 0) {
        alan.innerHTML = "<p style='color:#94a3b8;'>Henüz iş birliği eklenmemiş.</p>";
        return;
    }

    alan.innerHTML = liste.map(item => {
        const logo = guvenliUrl(item.logoUrl);
        return `
        <div class="kart">
            ${logo ? `<img src="${esc(logo)}" alt="${esc(item.kurumAdi)}" class="isbirligi-logo">` : ""}
            <small>${esc(item.tur || "İş Birliği")}</small>
            <h3>${esc(item.kurumAdi)}</h3>
            <p>${esc(item.aciklama)}</p>
            ${isAdmin ? `<button class="nav-btn btn-sil" onclick="isBirligiSil(${guvenliId(item.id)})">Sil</button>` : ""}
        </div>
    `;
    }).join("");
}

async function galeriyiYukle(kategori = "Tümü") {
    const alan = document.getElementById("galeriListesi");
    if (!alan) return;

    aktifKategori = kategori;
    const url = kategori === "Tümü"
        ? "/api/galeri"
        : `/api/galeri?kategori=${encodeURIComponent(kategori)}`;

    const liste = await listeGetir(alan, url);
    if (!liste) return;

    if (kategori === "Tümü") {
        filtreButonlariniOlustur(liste);
    }

    if (liste.length === 0) {
        alan.innerHTML = "<p style='color:#94a3b8;'>Bu kategoride fotoğraf bulunmuyor.</p>";
        return;
    }

    // Lightbox verisi onclick metnine değil data-* özniteliklerine yazılır; tıklama aşağıda dinlenir.
    alan.innerHTML = liste.map(foto => {
        const meta = `${foto.kategori || ""} • ${foto.tarih || ""}`;
        const resim = guvenliUrl(foto.resimUrl);
        return `
            <div class="kart">
                <img src="${esc(resim)}" alt="${esc(foto.baslik)}" class="galeri-resim"
                     data-url="${esc(resim)}" data-baslik="${esc(foto.baslik)}" data-meta="${esc(meta)}">
                <h3>${esc(foto.baslik)}</h3>
                <small>${esc(meta)}</small>
                ${isAdmin ? `<button class="nav-btn btn-sil" onclick="fotoSil(${guvenliId(foto.id)})">Sil</button>` : ""}
            </div>
        `;
    }).join("");
}

function filtreButonlariniOlustur(tumFotolar) {
    const filtreAlani = document.getElementById("galeriFiltreler");
    if (!filtreAlani) return;

    const kategoriler = ["Tümü", ...new Set(tumFotolar.map(f => f.kategori).filter(Boolean))];
    if (kategoriler.length <= 1) {
        filtreAlani.innerHTML = "";
        return;
    }

    filtreAlani.innerHTML = kategoriler.map(kat => `
        <button type="button" class="filtre-btn ${kat === aktifKategori ? "aktif" : ""}" data-kategori="${esc(kat)}">
            ${esc(kat)}
        </button>
    `).join("");
}

function kategoriSec(kategori, buton) {
    document.querySelectorAll(".filtre-btn").forEach(b => b.classList.remove("aktif"));
    buton.classList.add("aktif");
    galeriyiYukle(kategori);
}

// Galeri resmi ve filtre butonları için olay dinleyicisi (dataset değerleri tarayıcı tarafından çözülür)
document.addEventListener("click", (e) => {
    const filtre = e.target.closest(".filtre-btn[data-kategori]");
    if (filtre) {
        kategoriSec(filtre.dataset.kategori, filtre);
        return;
    }
    const resim = e.target.closest(".galeri-resim[data-url]");
    if (resim) {
        lightboxAc(resim.dataset.url, resim.dataset.baslik, resim.dataset.meta);
    }
});

function lightboxAc(url, baslik, meta) {
    const box = document.getElementById("lightbox");
    if (!box) return;
    const guvenli = guvenliUrl(url);
    if (!guvenli) return;
    document.getElementById("lightboxResim").src = guvenli;
    document.getElementById("lightboxBaslik").textContent = baslik;
    document.getElementById("lightboxMeta").textContent = meta;
    box.classList.add("acik");
}

function lightboxKapat(event) {
    const box = document.getElementById("lightbox");
    if (!box) return;
    if (!event || event.target === box || event.target.classList.contains("lightbox-kapat")) {
        box.classList.remove("acik");
    }
}

document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") lightboxKapat();
});

// ---------- Silme ----------
async function kayitSil(url, onayMetni, basariMetni, yenile) {
    if (!confirm(onayMetni)) return;
    try {
        await api(url, { method: "DELETE" });
        bildir(basariMetni);
    } catch (hata) {
        bildir(hata.message, "hata");
    }
    yenile();
}

function mesajSil(id) {
    kayitSil(`/api/iletisim/${guvenliId(id)}`, "Bu mesaj silinsin mi?", "Mesaj silindi.", mesajlariYukle);
}

function etkinlikSil(id) {
    kayitSil(`/api/etkinlikler/${guvenliId(id)}`, "Bu etkinlik/duyuru silinsin mi?", "Etkinlik/duyuru silindi.", etkinlikleriYukle);
}

function ekipSil(id) {
    kayitSil(`/api/ekip/${guvenliId(id)}`, "Bu ekip üyesi silinsin mi?", "Ekip üyesi silindi.", ekibiYukle);
}

function isBirligiSil(id) {
    kayitSil(`/api/is-birlikleri/${guvenliId(id)}`, "Bu iş birliği silinsin mi?", "İş birliği silindi.", isBirlikleriniYukle);
}

function fotoSil(id) {
    kayitSil(`/api/galeri/${guvenliId(id)}`, "Bu fotoğraf silinsin mi?", "Fotoğraf silindi.", () => galeriyiYukle("Tümü"));
}

// ---------- Form gönderimi ----------
// Başarıda form temizlenir ve liste yenilenir; hatada girilen bilgiler korunur ve hata gösterilir.
// İstek sürerken gönder butonu kilitlenir (çift gönderim olmasın).
async function formuGonder(form, istek, basariMetni, yenile) {
    const buton = form.querySelector("button[type=submit], button:not([type])");
    if (buton) buton.disabled = true;
    try {
        await istek();
        form.reset();
        bildir(basariMetni);
        if (yenile) yenile();
    } catch (hata) {
        bildir(hata.message, "hata");
    } finally {
        if (buton) buton.disabled = false;
    }
}

function jsonGonder(url, veri) {
    return api(url, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(veri)
    });
}

document.getElementById("iletisimForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const form = e.target;
    const durum = document.getElementById("iletisimDurum");
    const buton = form.querySelector("button");
    const veri = {
        adSoyad: document.getElementById("iletisimAd").value,
        email: document.getElementById("iletisimEmail").value,
        konu: document.getElementById("iletisimKonu").value,
        mesaj: document.getElementById("iletisimMesaj").value
    };
    if (buton) buton.disabled = true;
    try {
        await jsonGonder("/api/iletisim", veri);
        form.reset();
        durum.textContent = "Mesajınız iletildi! En kısa sürede dönüş yapılacaktır.";
        durum.classList.remove("durum-hata");
    } catch (hata) {
        // Ziyaretçinin yazdığı mesaj silinmez
        durum.textContent = `Mesajınız gönderilemedi: ${hata.message}`;
        durum.classList.add("durum-hata");
    } finally {
        durum.style.display = "block";
        durum.scrollIntoView({ block: "nearest", behavior: "smooth" });
        if (buton) buton.disabled = false;
    }
});

document.getElementById("etkinlikForm")?.addEventListener("submit", (e) => {
    e.preventDefault();
    const veri = {
        baslik: document.getElementById("etkinlikBaslik").value,
        tur: document.getElementById("etkinlikTur").value,
        tarih: document.getElementById("etkinlikTarih").value,
        saat: document.getElementById("etkinlikSaat").value,
        konum: document.getElementById("etkinlikKonum").value,
        aciklama: document.getElementById("etkinlikAciklama").value,
        basvuruLinki: document.getElementById("etkinlikLink").value
    };
    formuGonder(e.target, () => jsonGonder("/api/etkinlikler", veri), "Etkinlik/duyuru eklendi.", etkinlikleriYukle);
});

document.getElementById("ekipForm")?.addEventListener("submit", (e) => {
    e.preventDefault();
    const formData = new FormData();
    formData.append("adSoyad", document.getElementById("ekipAdSoyad").value);
    formData.append("gorev", document.getElementById("ekipGorev").value);
    formData.append("bolum", document.getElementById("ekipBolum").value);
    formData.append("sosyalLink", document.getElementById("ekipSosyal").value);

    const dosyaInput = document.getElementById("ekipDosya");
    if (dosyaInput.files.length > 0) {
        formData.append("dosya", dosyaInput.files[0]);
    }

    formuGonder(e.target, () => api("/api/ekip", { method: "POST", body: formData }), "Ekip üyesi eklendi.", ekibiYukle);
});

document.getElementById("isBirligiForm")?.addEventListener("submit", (e) => {
    e.preventDefault();
    const formData = new FormData();
    formData.append("kurumAdi", document.getElementById("kurumAdi").value);
    formData.append("tur", document.getElementById("tur").value);
    formData.append("aciklama", document.getElementById("aciklama").value);

    const dosyaInput = document.getElementById("isBirligiDosya");
    if (dosyaInput && dosyaInput.files.length > 0) {
        formData.append("dosya", dosyaInput.files[0]);
    }

    formuGonder(e.target, () => api("/api/is-birlikleri", { method: "POST", body: formData }), "İş birliği eklendi.", isBirlikleriniYukle);
});

document.getElementById("galeriForm")?.addEventListener("submit", (e) => {
    e.preventDefault();
    const formData = new FormData();
    formData.append("baslik", document.getElementById("baslik").value);
    formData.append("kategori", document.getElementById("kategori").value);
    formData.append("tarih", document.getElementById("tarih").value);
    formData.append("dosya", document.getElementById("dosya").files[0]);

    formuGonder(e.target, () => api("/api/galeri/yukle", { method: "POST", body: formData }), "Fotoğraf yüklendi.", () => galeriyiYukle("Tümü"));
});

// ---------- Mobil menü ve yapışkan başlık yüksekliği ----------
(function baslikAyarla() {
    const header = document.querySelector("header");
    if (!header) return;
    const toggle = header.querySelector(".menu-toggle");
    const menu = document.getElementById("anaMenu");

    // Menü kapalıyken başlığın yüksekliğini bölüm atlama boşluğu olarak kullan
    const yukseklikGuncelle = () => {
        if (header.classList.contains("menu-acik")) return;
        document.documentElement.style.setProperty("--header-h", header.offsetHeight + "px");
    };

    if (toggle && menu) {
        header.classList.add("js-menu");

        const menuyuAyarla = (acik) => {
            header.classList.toggle("menu-acik", acik);
            toggle.setAttribute("aria-expanded", String(acik));
            toggle.setAttribute("aria-label", acik ? "Menüyü kapat" : "Menüyü aç");
            if (!acik) yukseklikGuncelle();
        };

        toggle.addEventListener("click", () => menuyuAyarla(!header.classList.contains("menu-acik")));

        // Bir bağlantıya tıklanınca menüyü kapat; kapanış kaydırmadan önce olur, atlama doğru hesaplanır
        menu.addEventListener("click", (e) => {
            if (e.target.closest("a")) menuyuAyarla(false);
        });

        document.addEventListener("keydown", (e) => {
            if (e.key === "Escape" && header.classList.contains("menu-acik")) {
                menuyuAyarla(false);
                toggle.focus();
            }
        });

        // Geniş ekrana geçilince açık menü durumu kalmasın
        window.matchMedia("(min-width: 1180px)").addEventListener("change", (e) => {
            if (e.matches) menuyuAyarla(false);
        });
    }

    yukseklikGuncelle();
    if ("ResizeObserver" in window) {
        new ResizeObserver(yukseklikGuncelle).observe(header);
    } else {
        window.addEventListener("resize", yukseklikGuncelle);
    }
})();

mesajlariYukle();
etkinlikleriYukle();
ekibiYukle();
isBirlikleriniYukle();
galeriyiYukle("Tümü");

