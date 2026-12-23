import { connection } from "next/server";

const BACKEND_URL = (process.env.BACKEND_URL || "http://localhost:8080").replace(/\/$/, "");
const ZAMAN_ASIMI_MS = 5000;

type Durum = "UP" | "DOWN";

// Genel sağlık kontrolü: ön yüzün ayakta olduğunu ve backend'e (Render) ulaşabildiğini doğrular.
//   GET /health            -> ön yüz + backend; backend DOWN ise 503
//   GET /health?yalnizca=on -> yalnızca ön yüz (konteyner HEALTHCHECK için; backend uykudayken de 200)
export async function GET(istek: Request) {
  await connection(); // her istekte yeniden çalışsın, önbelleğe alınmasın

  const baslangic = Date.now();
  const yalnizcaOnYuz = new URL(istek.url).searchParams.get("yalnizca") === "on";

  let backend: { status: Durum; sureMs?: number; hata?: string } | undefined;
  if (!yalnizcaOnYuz) {
    try {
      const yanit = await fetch(`${BACKEND_URL}/actuator/health`, {
        cache: "no-store",
        signal: AbortSignal.timeout(ZAMAN_ASIMI_MS),
      });
      const govde = (await yanit.json().catch(() => ({}))) as { status?: string };
      backend = {
        status: yanit.ok && govde.status === "UP" ? "UP" : "DOWN",
        sureMs: Date.now() - baslangic,
        ...(yanit.ok ? {} : { hata: `HTTP ${yanit.status}` }),
      };
    } catch (e) {
      backend = {
        status: "DOWN",
        hata: e instanceof Error && e.name === "TimeoutError" ? "Zaman aşımı" : "Backend'e ulaşılamadı",
      };
    }
  }

  const status: Durum = !backend || backend.status === "UP" ? "UP" : "DOWN";
  return Response.json(
    { status, frontend: { status: "UP" }, ...(backend ? { backend } : {}), zaman: new Date().toISOString() },
    { status: status === "UP" ? 200 : 503, headers: { "Cache-Control": "no-store" } },
  );
}
