require("dotenv").config();
const express = require("express");
const path = require("path");
const mongoose = require("mongoose");
const cookieParser = require("cookie-parser");
const jwt = require("jsonwebtoken");
const multer = require("multer");
const { v2: cloudinary } = require("cloudinary");

const app = express();
app.use(express.json());
app.use(express.urlencoded({ extended: true }));
app.use(cookieParser());
app.use(express.static(path.join(__dirname, "../public")));

// Cloudinary Ayari
cloudinary.config({
    cloud_name: process.env.CLOUDINARY_CLOUD_NAME,
    api_key: process.env.CLOUDINARY_API_KEY,
    api_secret: process.env.CLOUDINARY_API_SECRET
});

const upload = multer({ storage: multer.memoryStorage(), limits: { fileSize: 10 * 1024 * 1024 } });

// MongoDB Baglantisi (Serverless uyumlu cache)
let isConnected = false;
async function dbBaglan() {
    if (isConnected) return;
    await mongoose.connect(process.env.MONGODB_URI);
    isConnected = true;
}

const schemaOpt = {
    toJSON: {
        virtuals: true,
        transform: (_, ret) => {
            ret.id = ret._id.toString();
            delete ret._id;
            delete ret.__v;
        }
    }
};

const Etkinlik = mongoose.models.Etkinlik || mongoose.model("Etkinlik", new mongoose.Schema({
    baslik: String, tur: String, tarih: String, saat: String, konum: String, aciklama: String, basvuruLinki: String
}, schemaOpt));

const Ekip = mongoose.models.Ekip || mongoose.model("Ekip", new mongoose.Schema({
    adSoyad: String, gorev: String, bolum: String, sosyalLink: String, fotoUrl: String, publicId: String
}, schemaOpt));

const IsBirligi = mongoose.models.IsBirligi || mongoose.model("IsBirligi", new mongoose.Schema({
    kurumAdi: String, tur: String, aciklama: String, logoUrl: String, publicId: String
}, schemaOpt));

const Galeri = mongoose.models.Galeri || mongoose.model("Galeri", new mongoose.Schema({
    baslik: String, kategori: String, tarih: String, resimUrl: String, publicId: String
}, schemaOpt));

const Iletisim = mongoose.models.Iletisim || mongoose.model("Iletisim", new mongoose.Schema({
    adSoyad: String, email: String, konu: String, mesaj: String, gonderimTarihi: { type: Date, default: Date.now }
}, schemaOpt));

// Cloudinary'ye resim yukleme yardimcisi
function cloudinaryYukle(buffer, klasor) {
    return new Promise((resolve, reject) => {
        const stream = cloudinary.uploader.upload_stream({ folder: `tgk/${klasor}` }, (err, res) => {
            if (err) reject(err);
            else resolve(res);
        });
        stream.end(buffer);
    });
}

// Admin Yetki Kontrolu
const JWT_SECRET = process.env.JWT_SECRET || "tgk-gizli-anahtar-2026";
function adminGerekli(req, res, next) {
    const token = req.cookies.tgk_token;
    if (!token) return req.path === "/admin.html" ? res.redirect("/admin-giris.html") : res.status(401).json({ hata: "Yetkisiz" });
    try {
        jwt.verify(token, JWT_SECRET);
        next();
    } catch {
        return req.path === "/admin.html" ? res.redirect("/admin-giris.html") : res.status(401).json({ hata: "Oturum gecersiz" });
    }
}

// Giris / Cikis ve Admin Sayfasi
app.post("/api/auth/login", (req, res) => {
    const { username, password } = req.body;
    const beklenenUser = process.env.ADMIN_USERNAME || "admin";
    const beklenenPass = process.env.ADMIN_PASSWORD || "Tgk2026!GucluSifre";
    if (username === beklenenUser && password === beklenenPass) {
        const token = jwt.sign({ role: "ADMIN" }, JWT_SECRET, { expiresIn: "12h" });
        res.cookie("tgk_token", token, { httpOnly: true, sameSite: "lax", secure: process.env.NODE_ENV === "production" });
        return res.redirect("/admin.html");
    }
    res.redirect("/admin-giris.html?hata=true");
});

app.post("/api/auth/logout", (req, res) => {
    res.clearCookie("tgk_token");
    res.redirect("/index.html");
});

app.get("/admin.html", adminGerekli, (req, res) => {
    res.sendFile(path.join(__dirname, "../views/admin.html"));
});

// DB middleware (API rotalari icin)
app.use("/api", async (req, res, next) => {
    try {
        await dbBaglan();
        next();
    } catch (err) {
        res.status(500).json({ hata: "Veritabani baglanti hatasi" });
    }
});

// 1. Etkinlikler
app.get("/api/etkinlikler", async (req, res) => res.json(await Etkinlik.find().sort({ tarih: -1 })));
app.post("/api/etkinlikler", adminGerekli, async (req, res) => res.json(await Etkinlik.create(req.body)));
app.delete("/api/etkinlikler/:id", adminGerekli, async (req, res) => {
    await Etkinlik.findByIdAndDelete(req.params.id);
    res.status(204).end();
});

// 2. Ekip
app.get("/api/ekip", async (req, res) => res.json(await Ekip.find()));
app.post("/api/ekip", adminGerekli, upload.single("dosya"), async (req, res) => {
    const veri = { ...req.body };
    if (req.file) {
        const sonuc = await cloudinaryYukle(req.file.buffer, "ekip");
        veri.fotoUrl = sonuc.secure_url;
        veri.publicId = sonuc.public_id;
    }
    res.json(await Ekip.create(veri));
});
app.delete("/api/ekip/:id", adminGerekli, async (req, res) => {
    const kayit = await Ekip.findByIdAndDelete(req.params.id);
    if (kayit?.publicId) await cloudinary.uploader.destroy(kayit.publicId);
    res.status(204).end();
});

// 3. Is Birlikleri
app.get("/api/is-birlikleri", async (req, res) => res.json(await IsBirligi.find()));
app.post("/api/is-birlikleri", adminGerekli, upload.single("dosya"), async (req, res) => {
    const veri = { ...req.body };
    if (req.file) {
        const sonuc = await cloudinaryYukle(req.file.buffer, "is-birlikleri");
        veri.logoUrl = sonuc.secure_url;
        veri.publicId = sonuc.public_id;
    }
    res.json(await IsBirligi.create(veri));
});
app.delete("/api/is-birlikleri/:id", adminGerekli, async (req, res) => {
    const kayit = await IsBirligi.findByIdAndDelete(req.params.id);
    if (kayit?.publicId) await cloudinary.uploader.destroy(kayit.publicId);
    res.status(204).end();
});

// 4. Galeri
app.get("/api/galeri", async (req, res) => {
    const filtre = req.query.kategori ? { kategori: req.query.kategori } : {};
    res.json(await Galeri.find(filtre).sort({ tarih: -1 }));
});
app.post("/api/galeri/yukle", adminGerekli, upload.single("dosya"), async (req, res) => {
    if (!req.file) return res.status(400).json({ hata: "Dosya gerekli" });
    const sonuc = await cloudinaryYukle(req.file.buffer, "galeri");
    const kayit = await Galeri.create({
        baslik: req.body.baslik,
        kategori: req.body.kategori,
        tarih: req.body.tarih,
        resimUrl: sonuc.secure_url,
        publicId: sonuc.public_id
    });
    res.json(kayit);
});
app.delete("/api/galeri/:id", adminGerekli, async (req, res) => {
    const kayit = await Galeri.findByIdAndDelete(req.params.id);
    if (kayit?.publicId) await cloudinary.uploader.destroy(kayit.publicId);
    res.status(204).end();
});

// 5. Iletisim
app.get("/api/iletisim", adminGerekli, async (req, res) => res.json(await Iletisim.find().sort({ gonderimTarihi: -1 })));
app.post("/api/iletisim", async (req, res) => res.json(await Iletisim.create(req.body)));
app.delete("/api/iletisim/:id", adminGerekli, async (req, res) => {
    await Iletisim.findByIdAndDelete(req.params.id);
    res.status(204).end();
});

if (require.main === module) {
    const port = process.env.PORT || 3000;
    app.listen(port, () => console.log(`Sunucu calisiyor: http://localhost:${port}`));
}

module.exports = app;
