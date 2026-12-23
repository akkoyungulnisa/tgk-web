// CSRF koruması: sunucu token'ı XSRF-TOKEN çerezinde gönderir.
// - fetch istekleri csrfBasliklari() ile X-XSRF-TOKEN başlığını ekler (app.js).
// - Klasik POST formlarına (giriş/çıkış) gönderim anında gizli _csrf alanı eklenir.
(function () {
    function csrfToken() {
        const eslesme = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]*)/);
        return eslesme ? decodeURIComponent(eslesme[1]) : "";
    }

    window.csrfBasliklari = function (ekBasliklar = {}) {
        return { ...ekBasliklar, "X-XSRF-TOKEN": csrfToken() };
    };

    document.addEventListener("submit", (e) => {
        const form = e.target;
        if (!(form instanceof HTMLFormElement) || form.method.toLowerCase() !== "post") return;
        let alan = form.querySelector('input[name="_csrf"]');
        if (!alan) {
            alan = document.createElement("input");
            alan.type = "hidden";
            alan.name = "_csrf";
            form.appendChild(alan);
        }
        alan.value = csrfToken();
    }, true);
})();
