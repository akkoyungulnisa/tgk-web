# Next.js ön yüzü. Canlıda Vercel kullanılıyor; bu imaj yerel/alternatif barındırma içindir.
#   docker build --build-arg BACKEND_URL=https://<backend>.onrender.com -t tgk-frontend .
#   docker run -p 3000:3000 -e BACKEND_URL=https://<backend>.onrender.com tgk-frontend

# ---------- Bağımlılıklar ----------
FROM node:24-alpine AS deps
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci

# ---------- Derleme ----------
FROM node:24-alpine AS build
WORKDIR /app
# /api ve /uploads rewrite'ları derleme anında bu adrese sabitlenir
ARG BACKEND_URL=http://localhost:8080
ENV BACKEND_URL=$BACKEND_URL \
    NEXT_TELEMETRY_DISABLED=1
COPY --from=deps /app/node_modules ./node_modules
COPY . .
RUN npm run build

# ---------- Çalıştırma ----------
FROM node:24-alpine AS run
WORKDIR /app
ARG BACKEND_URL=http://localhost:8080
ENV NODE_ENV=production \
    NEXT_TELEMETRY_DISABLED=1 \
    HOSTNAME=0.0.0.0 \
    PORT=3000 \
    BACKEND_URL=$BACKEND_URL

RUN addgroup -S tgk && adduser -S -G tgk tgk
COPY --from=build --chown=tgk:tgk /app/.next/standalone ./
COPY --from=build --chown=tgk:tgk /app/.next/static ./.next/static
COPY --from=build --chown=tgk:tgk /app/public ./public
USER tgk

EXPOSE 3000

# Yalnızca ön yüzü yoklar; backend uykudayken (Render ücretsiz plan) konteyner sağlıksız sayılmasın
HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
    CMD wget -qO- "http://127.0.0.1:${PORT}/health?yalnizca=on" >/dev/null || exit 1

CMD ["node", "server.js"]
