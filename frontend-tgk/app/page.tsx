import AnaBaslik from "@/components/AnaBaslik";
import IletisimFormu from "@/components/IletisimFormu";
import { EkipListesi, EtkinlikListesi, Galeri, IsBirligiListesi } from "@/components/Listeler";
import { INSTAGRAM, UYELIK_FORMU } from "@/lib/sabitler";

export default function AnaSayfa() {
  return (
    <>
      <AnaBaslik />

      <main>
        <section id="hakkimizda">
          <div className="hakkimizda-kutu">
            <h2>Hakkımızda</h2>
            <p className="hakkimizda-ozet">
              Niğde Ömer Halisdemir Üniversitesi bünyesinde faaliyet gösteren{" "}
              <strong>Teknoloji ve Gelişim Kulübü</strong>; öğrencileri güncel teknolojilerle buluşturan, disiplinler
              arası proje üretimini teşvik eden ve akademik gelişimi uygulamalı çalışmalarla destekleyen bir öğrenci
              topluluğudur.
            </p>
            <div className="odak-grid">
              <div className="odak-kart">
                <h3>Yarışma &amp; Proje Takımları</h3>
                <p>
                  Ulusal ve uluslararası teknoloji yarışmalarına hazırlanan proje ekiplerine teknik ve organizasyonel
                  destek sağlıyoruz.
                </p>
              </div>
              <div className="odak-kart">
                <h3>Atölye &amp; Makale Çalışmaları</h3>
                <p>
                  Düzenli teknik atölyeler, makale inceleme oturumları ve yabancı dil pratikleriyle sürekli öğrenme
                  kültürü oluşturuyoruz.
                </p>
              </div>
              <div className="odak-kart">
                <h3>Kariyer &amp; Sektör Buluşmaları</h3>
                <p>
                  Sektör profesyonelleriyle söyleşiler, kariyer günleri ve topluluk etkinlikleriyle mezuniyet sonrası
                  hayata köprü kuruyoruz.
                </p>
              </div>
            </div>

            <div className="danisman-satir">
              <div className="danisman-bilgi">
                <span>Akademik Danışman:</span> Dr. Öğrt. Üyesi Ahmet Can DENİZ
              </div>
              <div className="cta-grup">
                <a href={UYELIK_FORMU} target="_blank" rel="noopener noreferrer" className="btn-uye">
                  Kulübe Üye Ol
                </a>
                <a href={INSTAGRAM} target="_blank" rel="noopener noreferrer" className="btn-insta">
                  @teknolojivegelisimkulubu
                </a>
              </div>
            </div>
          </div>
        </section>

        <section id="etkinlikler">
          <h2>Yaklaşan Etkinlikler ve Duyurular</h2>
          <EtkinlikListesi />
        </section>

        <section id="ekip">
          <h2>Yönetim Kurulu &amp; Ekibimiz</h2>
          <EkipListesi />
        </section>

        <section id="is-birlikleri">
          <h2>İş Birliklerimiz</h2>
          <IsBirligiListesi />
        </section>

        <section id="galeri">
          <h2>Etkinlik Galerisi</h2>
          <Galeri />
        </section>

        <section id="iletisim">
          <h2>İletişim &amp; İş Birliği Talebi</h2>
          <IletisimFormu />
        </section>
      </main>

      <footer>
        <div className="footer-links">
          <a href={INSTAGRAM} target="_blank" rel="noopener noreferrer">
            Instagram: @teknolojivegelisimkulubu
          </a>
          <a href={UYELIK_FORMU} target="_blank" rel="noopener noreferrer">
            Üyelik Başvuru Formu
          </a>
        </div>
        <p>Teknoloji ve Gelişim Kulübü • Niğde Ömer Halisdemir Üniversitesi</p>
      </footer>
    </>
  );
}
