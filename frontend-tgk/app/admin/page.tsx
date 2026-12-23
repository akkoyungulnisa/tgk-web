import type { Metadata } from "next";
import YonetimPaneli from "./YonetimPaneli";

export const metadata: Metadata = {
  title: "Yönetim Paneli - TGK",
};

export default function AdminSayfasi() {
  return <YonetimPaneli />;
}
