import type { Metadata } from "next";
import { BildirimSaglayici } from "@/components/Bildirimler";
import "./globals.css";

export const metadata: Metadata = {
  title: "Teknoloji ve Gelişim Kulübü",
  description: "Niğde Ömer Halisdemir Üniversitesi Teknoloji ve Gelişim Kulübü",
  icons: { icon: { url: "/logo.jpg", type: "image/jpeg" } },
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="tr">
      <body>
        <BildirimSaglayici>{children}</BildirimSaglayici>
      </body>
    </html>
  );
}
