# 🔥 BaraBox X Butcher & Grill Pack

**Your BBQ, Anywhere in One Box.**

**BaraBox X Butcher & Grill Pack** adalah aplikasi Android untuk merencanakan, menyusun, dan memesan kebutuhan BBQ *outdoor* maupun *indoor* di area **Batu & Malang** dalam satu aplikasi. Pengguna dapat mencari rekomendasi spot BBQ, menyewa peralatan grill, memilih paket siap pakai, merakit paket sendiri lewat *Custom Builder*, menjadwalkan pengiriman & penjemputan, serta memantau pesanan dengan sistem pembayaran dua tahap (**50% DP + 50% Pelunasan saat kurir tiba**).

---

## ✨ Fitur Utama

### 1. Autentikasi & Profil Pengguna
- **Login & Register** terhubung langsung ke **Supabase Auth**.
- Halaman **Lengkapi Data Diri** wajib bagi pengguna baru sebelum masuk ke Dashboard.
- **Edit Profil**: ubah foto profil (validasi format & ukuran maks. 2 MB), nama, nomor telepon, email terverifikasi, dan password.
- **My Account**: akses langsung ke *My Addresses*, *My Orders*, *Payment History*, *Saved BBQ Spots*, dan *Favorite BBQ Packages*.
- **Settings & Support**: *Notification Settings*, *Privacy & Security*, *Help Center*, *FAQ*, *Contact Us*, *Privacy Policy*, *Terms & Conditions*, serta *Logout* yang membersihkan sesi & data lokal.

### 2. Home Dashboard & Panduan Navigasi
- Sapaan personal menggunakan nama pengguna yang sedang login.
- **Spotlight Navigation Guide**: panduan interaktif 5 langkah per fitur (*Home, Spots & Gear, Builder, Orders, Profile*) dengan tombol **Skip** & **Next**.
- **Carousel Paket BBQ Beranimasi**: berganti otomatis menampilkan paket unggulan beserta harga & kapasitas orang.
- **Notifikasi Real-Time berbasis Event**: hanya muncul saat ada aktivitas nyata (pesanan dibuat, pembayaran terverifikasi, barang dikirim, kurir tiba, selesai, atau dibatalkan).

### 3. Spots & Gear (Rekomendasi Tempat & Sewa Alat)
- **BBQ Spots**: pencarian nama tempat, filter area (*All Areas, Batu, Malang*), filter tipe (*Outdoor / Indoor & Villa*), peta interaktif (`osmdroid`) dengan marker lokasi, tombol buka **Google Maps**, informasi biaya masuk/parkir, dan bookmark favorit.
- **BBQ Gear**: katalog penyewaan peralatan BBQ (*Grill, Chairs, Tables, Mats, Lighting, Utensils, Additional*) lengkap dengan stok tersedia, harga sewa, dan kontrol jumlah (`-` / `+`).

### 4. Ready-Made BBQ Packages & Custom Builder
- **Ready-Made Packages**: paket BBQ siap pakai dengan detail kapasitas, daftar alat & makanan yang termasuk, serta ketersediaan berbasis stok nyata. Alat yang sudah termasuk dalam paket tidak akan ditagih dua kali (*no double-charging*).
- **Custom Builder**: susun sendiri kombinasi peralatan rental, makanan (*Butcher Pack*, sosis, bakso, briket), dan minuman dengan kalkulasi subtotal & estimasi total otomatis.

### 5. Kalender Sewa, Pengiriman & Penjemputan
- Pemilihan tanggal mulai sewa melalui kalender interaktif (tanggal lampau & tanggal tidak tersedia dinonaktifkan).
- Perhitungan tanggal pengembalian otomatis berbasis hari kalender: `Return Date = Start Date + (Duration - 1)`.
- Slot waktu **Delivery** dan **Pickup** terpisah yang diambil dari tabel `public.time_slots` di Supabase (dengan validasi jeda minimal 2 jam untuk sewa 1 hari).

### 6. Manajemen Alamat & Peta
- Tambah, edit, hapus, dan atur alamat utama (*default*) milik pengguna yang tersimpan di `public.user_addresses`.
- Dilengkapi pemilih titik koordinat peta interaktif (`osmdroid`) & dukungan izin lokasi perangkat (tidak memalsukan koordinat).

### 7. Pembayaran Dua Tahap (50% DP + 50% Pelunasan)
- Perhitungan otomatis **DP 50%** (sebelum persiapan) dan **Sisa 50%** (saat kurir tiba di lokasi).
- Mendukung pilihan metode pembayaran **QRIS**, **E-Wallet**, dan **Virtual Account**.
- Mencegah duplikasi transaksi `PENDING` saat pengguna mengganti metode pembayaran.
- **Handover Lock**: tombol pelunasan sisa 50% baru terbuka setelah status pesanan mencapai `DRIVER_ARRIVED` / `AWAITING_FINAL_PAYMENT`, dan serah terima alat hanya terbuka setelah status `FULLY_PAID` terverifikasi.

### 8. Manajemen Pesanan, Tracking & Inspeksi Pengembalian
- Tab **Active Orders** dan **Order History** (*Completed / Cancelled*).
- Siklus status lengkap **17 tahap** mulai dari `Pending DP` hingga `Completed` dengan sinkronisasi *polling* otomatis setiap 10 detik dari Supabase.
- Dukungan pembatalan pesanan (selama status `Pending DP` / `DP Paid`), **Reorder**, dan pemberian ulasan bintang setelah pesanan selesai.
- Pencatatan pengembalian & inspeksi alat (layak pakai, rusak, hilang) yang hanya mengembalikan stok layak pakai ke inventaris.

---

## 🛠️ Teknologi yang Digunakan

### Aplikasi Android (Frontend Mobile)
- **Kotlin** `2.2.10` & **Jetpack Compose (Material 3)**
- Arsitektur **MVVM** (`ViewModel`, `Repository`, `StateFlow`, `Kotlin Coroutines`)
- **Navigation Compose** untuk navigasi antar layar
- **Coil** `2.7.0` untuk pemuatan gambar
- **osmdroid** `6.1.20` untuk peta interaktif OpenStreetMap
- **JUnit 4** untuk *unit* dan *integration testing*
- **Gradle Kotlin DSL** (`AGP 9.5.3`, `Gradle 9.6.0`, `minSdk 24`, `compileSdk 37`)

### Backend & Database
- **Supabase Cloud (Aktif di Aplikasi Android)**
  - **PostgreSQL** dengan **Row-Level Security (RLS)** aktif di seluruh tabel pengguna
  - **Supabase Auth** untuk autentikasi akun & token JWT
  - **PostgREST Data API** untuk akses langsung via HTTPS
  - Database trigger otomatis (`sync_order_on_payment_paid`) untuk menyinkronkan status pesanan saat pembayaran berubah menjadi `PAID`
- **Laravel REST API (`backend/`) — Arsip / Referensi Server**
  - **PHP 8.3** & **Laravel** (migrasi, Eloquent model, controller, policy, Sanctum auth, event broadcasting, dan validasi webhook Midtrans SHA-512)

---

## 📂 Struktur Proyek

```text
BaraboxApp/
├── app/
│   └── src/
│       ├── main/java/com/barabox/app/
│       │   ├── core/          # Tema, warna, tipografi, komponen reusable, utilitas
│       │   ├── data/
│       │   │   ├── local/     # Data katalog mock lokal
│       │   │   ├── model/     # Model data (Spot, Gear, Package, Order, Payment, Profile, dll.)
│       │   │   ├── remote/    # API client terintegrasi Supabase HTTPS
│       │   │   └── repository/# BaraboxRepository (state & logika data)
│       │   ├── features/      # Screen per fitur (auth, home, spots, equipment, packages,
│       │   │                  # builder, address, checkout, orders, profile)
│       │   ├── navigation/    # BaraboxRoutes & BaraboxNavHost (termasuk Spotlight Guide)
│       │   └── viewmodel/     # BaraboxAppViewModel
│       └── test/              # Unit test & End-to-End integration test (JUnit 4)
├── backend/                   # Modul arsip backend Laravel (controller, model, migration, routes)
├── BaraBox_Promo_TV_1080p.mp4 # Video promosi aplikasi ukuran TV (Full HD 1920x1080)
├── build.gradle.kts
├── settings.gradle.kts
└── gradle/
```

---

## 🗄️ Skema Tabel Supabase (`public`)

| Tabel | Fungsi |
| :--- | :--- |
| `profiles` | Data profil pengguna (nama, email, nomor telepon, avatar, preferensi notifikasi & keamanan) |
| `user_addresses` | Alamat pengiriman/penjemputan & koordinat peta milik masing-masing pengguna |
| `time_slots` | Daftar slot waktu *Delivery* dan *Pickup* yang aktif |
| `slot_reservations` | Catatan reservasi kapasitas slot berdasarkan tanggal |
| `orders` | Pesanan aktif & riwayat pesanan, jadwal sewa, daftar item, status 17 tahap, dan ulasan |
| `payment_transactions` | Transaksi pembayaran 2 tahap (`DP` & `REMAINING`) beserta referensi & nomor struk |
| `user_favorites` | Daftar spot BBQ dan paket favorit pengguna |

---

## 🚀 Cara Menjalankan Proyek

### Prasyarat
- **Android Studio** terbaru dengan JDK 17+ / JBR bawaan Android Studio
- Perangkat Android (min. **Android 7.0 / API 24**) atau Emulator Android dengan koneksi internet aktif

### Langkah Menjalankan di Android Studio
1. **Clone repository**:
   ```bash
   git clone https://github.com/KrisnaBagus/BaraboxApp.git
   cd BaraboxApp
   ```
2. Buka folder proyek di **Android Studio**.
3. Tunggu proses **Gradle Sync** selesai.
4. Pilih perangkat/emulator, lalu klik tombol **Run (▶)**.

> **Catatan Folder Windows**: Jika membuka proyek di Windows, pastikan nama folder tidak mengandung karakter `&` agar skrip `gradlew.bat` dapat berjalan normal.

### Menjalankan Unit Test & Build
```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

> **Catatan Signing Rilis**: File `keystore.properties` dan `*.jks` sengaja tidak diunggah ke repository demi keamanan (tercantum di `.gitignore`). Untuk membuat *signed release APK*, siapkan keystore milik sendiri dan tambahkan `keystore.properties` di root proyek.

---

## 🎬 Video Promosi
Tersedia video promosi aplikasi dalam resolusi **Full HD TV (1920×1080, 16:9)** dengan sulih suara Bahasa Indonesia pada file:
- [`BaraBox_Promo_TV_1080p.mp4`](./BaraBox_Promo_TV_1080p.mp4)

---

## 📌 Status Versi
- **Versi Aplikasi**: `1.0.11` (`versionCode = 12`)
- **Backend Aktif**: Supabase Cloud (PostgreSQL + Auth + RLS)
- **Pengujian**: 41/41 *unit & integration test* lulus

---

## ⚠️ Catatan Pengembangan Lanjutan
- Integrasi *payment gateway* **Midtrans** produksi (verifikasi otomatis `PENDING` → `PAID` via Supabase Edge Function & webhook SHA-512).
- Modul portal khusus **Partner & Admin** (`PARTNER_DASHBOARD`, `ADMIN_DASHBOARD`) untuk pembaruan status pesanan dan inspeksi alat dari perangkat staf.
- Pelacakan GPS driver secara langsung dari aplikasi kurir resmi.

---

Dibuat oleh **KrisnaBagus** — *BaraBox X Butcher & Grill Pack*
