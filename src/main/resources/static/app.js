const isAdmin = document.body.dataset.admin === "true";
let aktifKategori = "Tümü";

async function mesajlariYukle() {
    const alan = document.getElementById("mesajListesi");
    if (!alan || !isAdmin) return;

    const yanit = await fetch("/api/iletisim");
    const liste = await yanit.json();

    if (liste.length === 0) {
        alan.innerHTML = "<p style='color:#94a3b8;'>Henüz gelen mesaj yok.</p>";
        return;
    }

    alan.innerHTML = liste.map(m => {
        const tarih = m.gonderimTarihi ? m.gonderimTarihi.replace("T", " ").slice(0, 16) : "";
        return `
            <div class="kart">
                <span class="etiket etiket-etkinlik">${m.konu || "İletişim"}</span>
                <h3>${m.adSoyad}</h3>
                <div class="etkinlik-meta">${m.email} • ${tarih}</div>
                <p>${m.mesaj}</p>
                <button class="nav-btn btn-sil" onclick="mesajSil(${m.id})">Mesajı Sil</button>
            </div>
        `;
    }).join("");
}

async function etkinlikleriYukle() {
    const alan = document.getElementById("etkinlikListesi");
    if (!alan) return;

    const yanit = await fetch("/api/etkinlikler");
    const liste = await yanit.json();

    if (liste.length === 0) {
        alan.innerHTML = "<p style='color:#94a3b8;'>Henüz yaklaşan etkinlik veya duyuru eklenmemiş.</p>";
        return;
    }

    alan.innerHTML = liste.map(e => {
        const turSinif = e.tur === "Duyuru" ? "etiket-duyuru" : "etiket-etkinlik";
        const meta = [e.tarih, e.saat, e.konum].filter(Boolean).join(" • ");
        const linkBtn = e.basvuruLinki
            ? `<a href="${e.basvuruLinki}" target="_blank" rel="noopener noreferrer" class="btn-basvur">Detay / Başvuru</a>`
            : "";
        const silBtn = isAdmin
            ? `<button class="nav-btn btn-sil" onclick="etkinlikSil(${e.id})">Sil</button>`
            : "";

        return `
            <div class="kart">
                <span class="etiket ${turSinif}">${e.tur || "Etkinlik"}</span>
                <h3>${e.baslik}</h3>
                <div class="etkinlik-meta">${meta}</div>
                <p>${e.aciklama || ""}</p>
                ${linkBtn}
                ${silBtn}
            </div>
        `;
    }).join("");
}

async function ekibiYukle() {
    const alan = document.getElementById("ekipListesi");
    if (!alan) return;

    const yanit = await fetch("/api/ekip");
    const liste = await yanit.json();

    if (liste.length === 0) {
        alan.innerHTML = "<p style='color:#94a3b8;'>Henüz ekip üyesi eklenmemiş.</p>";
        return;
    }

    alan.innerHTML = liste.map(u => {
        const foto = u.fotoUrl || "/logo.jpg";
        const bolumHtml = u.bolum ? `<p class="ekip-bolum">${u.bolum}</p>` : "";
        const linkHtml = u.sosyalLink
            ? `<a href="${u.sosyalLink}" target="_blank" rel="noopener noreferrer" class="ekip-link">Profili Gör →</a>`
            : "";
        const silBtn = isAdmin
            ? `<button class="nav-btn btn-sil" onclick="ekipSil(${u.id})">Sil</button>`
            : "";

        return `
            <div class="kart ekip-kart">
                <img src="${foto}" alt="${u.adSoyad}" class="ekip-foto">
                <small>${u.gorev}</small>
                <h3>${u.adSoyad}</h3>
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

    const yanit = await fetch("/api/is-birlikleri");
    const liste = await yanit.json();

    if (liste.length === 0) {
        alan.innerHTML = "<p style='color:#94a3b8;'>Henüz iş birliği eklenmemiş.</p>";
        return;
    }

    alan.innerHTML = liste.map(item => `
        <div class="kart">
            ${item.logoUrl ? `<img src="${item.logoUrl}" alt="${item.kurumAdi}" class="isbirligi-logo">` : ""}
            <small>${item.tur || "İş Birliği"}</small>
            <h3>${item.kurumAdi}</h3>
            <p>${item.aciklama || ""}</p>
            ${isAdmin ? `<button class="nav-btn btn-sil" onclick="isBirligiSil(${item.id})">Sil</button>` : ""}
        </div>
    `).join("");
}

async function galeriyiYukle(kategori = "Tümü") {
    const alan = document.getElementById("galeriListesi");
    if (!alan) return;

    aktifKategori = kategori;
    const url = kategori === "Tümü"
        ? "/api/galeri"
        : `/api/galeri?kategori=${encodeURIComponent(kategori)}`;

    const yanit = await fetch(url);
    const liste = await yanit.json();

    if (kategori === "Tümü") {
        filtreButonlariniOlustur(liste);
    }

    if (liste.length === 0) {
        alan.innerHTML = "<p style='color:#94a3b8;'>Bu kategoride fotoğraf bulunmuyor.</p>";
        return;
    }

    alan.innerHTML = liste.map(foto => {
        const meta = `${foto.kategori || ""} • ${foto.tarih || ""}`;
        const guvenliBaslik = (foto.baslik || "").replace(/'/g, "\\'");
        const guvenliMeta = meta.replace(/'/g, "\\'");
        return `
            <div class="kart">
                <img src="${foto.resimUrl}" alt="${foto.baslik}" class="galeri-resim"
                     onclick="lightboxAc('${foto.resimUrl}', '${guvenliBaslik}', '${guvenliMeta}')">
                <h3>${foto.baslik}</h3>
                <small>${meta}</small>
                ${isAdmin ? `<button class="nav-btn btn-sil" onclick="fotoSil(${foto.id})">Sil</button>` : ""}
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
        <button class="filtre-btn ${kat === aktifKategori ? "aktif" : ""}"
                onclick="kategoriSec('${kat.replace(/'/g, "\\'")}', this)">
            ${kat}
        </button>
    `).join("");
}

function kategoriSec(kategori, buton) {
    document.querySelectorAll(".filtre-btn").forEach(b => b.classList.remove("aktif"));
    buton.classList.add("aktif");
    galeriyiYukle(kategori);
}

function lightboxAc(url, baslik, meta) {
    const box = document.getElementById("lightbox");
    if (!box) return;
    document.getElementById("lightboxResim").src = url;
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

async function mesajSil(id) {
    if (!confirm("Bu mesaj silinsin mi?")) return;
    await fetch(`/api/iletisim/${id}`, { method: "DELETE" });
    mesajlariYukle();
}

async function etkinlikSil(id) {
    if (!confirm("Bu etkinlik/duyuru silinsin mi?")) return;
    await fetch(`/api/etkinlikler/${id}`, { method: "DELETE" });
    etkinlikleriYukle();
}

async function ekipSil(id) {
    if (!confirm("Bu ekip üyesi silinsin mi?")) return;
    await fetch(`/api/ekip/${id}`, { method: "DELETE" });
    ekibiYukle();
}

async function isBirligiSil(id) {
    if (!confirm("Bu iş birliği silinsin mi?")) return;
    await fetch(`/api/is-birlikleri/${id}`, { method: "DELETE" });
    isBirlikleriniYukle();
}

async function fotoSil(id) {
    if (!confirm("Bu fotoğraf silinsin mi?")) return;
    await fetch(`/api/galeri/${id}`, { method: "DELETE" });
    galeriyiYukle("Tümü");
}

document.getElementById("iletisimForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const veri = {
        adSoyad: document.getElementById("iletisimAd").value,
        email: document.getElementById("iletisimEmail").value,
        konu: document.getElementById("iletisimKonu").value,
        mesaj: document.getElementById("iletisimMesaj").value
    };
    const yanit = await fetch("/api/iletisim", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(veri)
    });
    if (yanit.ok) {
        e.target.reset();
        const durum = document.getElementById("iletisimDurum");
        durum.textContent = "Mesajınız iletildi! En kısa sürede dönüş yapılacaktır.";
        durum.style.display = "block";
    }
});

document.getElementById("etkinlikForm")?.addEventListener("submit", async (e) => {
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
    await fetch("/api/etkinlikler", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(veri)
    });
    e.target.reset();
    etkinlikleriYukle();
});

document.getElementById("ekipForm")?.addEventListener("submit", async (e) => {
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

    await fetch("/api/ekip", {
        method: "POST",
        body: formData
    });
    e.target.reset();
    ekibiYukle();
});

document.getElementById("isBirligiForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const formData = new FormData();
    formData.append("kurumAdi", document.getElementById("kurumAdi").value);
    formData.append("tur", document.getElementById("tur").value);
    formData.append("aciklama", document.getElementById("aciklama").value);

    const dosyaInput = document.getElementById("isBirligiDosya");
    if (dosyaInput && dosyaInput.files.length > 0) {
        formData.append("dosya", dosyaInput.files[0]);
    }

    await fetch("/api/is-birlikleri", {
        method: "POST",
        body: formData
    });
    e.target.reset();
    isBirlikleriniYukle();
});

document.getElementById("galeriForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const formData = new FormData();
    formData.append("baslik", document.getElementById("baslik").value);
    formData.append("kategori", document.getElementById("kategori").value);
    formData.append("tarih", document.getElementById("tarih").value);
    formData.append("dosya", document.getElementById("dosya").files[0]);

    await fetch("/api/galeri/yukle", {
        method: "POST",
        body: formData
    });
    e.target.reset();
    galeriyiYukle("Tümü");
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

