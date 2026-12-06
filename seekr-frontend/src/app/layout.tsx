
import type { Metadata } from "next";
import type { ReactNode } from "react";
import "./globals.css";

export const metadata: Metadata = {
  title: "Seekr — Discover Something New",
  description:
    "Seekr is an independent search engine built from scratch, featuring custom indexing and intelligent search ranking.",
  applicationName: "Seekr",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: ReactNode;
}>) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
