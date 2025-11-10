import type { Metadata } from 'next'
import './globals.css'
import Header from '@/app/components/layout/Header'
import Footer from '@/app/components/layout/Footer'
import { AuthProvider } from '@/app/components/provider/AuthProvider'

export const metadata: Metadata = {
  title: 'Payment System',
  description: 'Payment Management System',
}

export default function RootLayout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <html lang="ko">
      <head>
        {/* 이니시스 공식 결제 SDK (PC 웹표준) */}
        <script src="https://stdpay.inicis.com/stdjs/INIStdPay.js"></script>

        {/* 토스페이먼츠 SDK v2 (표준 스크립트) */}
        <script src="https://js.tosspayments.com/v2/standard"></script>
      </head>
      <body className="flex flex-col min-h-screen">
        <AuthProvider>
          <Header />
          <main className="flex-1">
            {children}
          </main>
          <Footer />
        </AuthProvider>
      </body>
    </html>
  )
}
