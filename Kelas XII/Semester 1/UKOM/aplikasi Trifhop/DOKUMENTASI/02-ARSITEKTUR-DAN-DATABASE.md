# 02 — Arsitektur dan Database

## 1. Arsitektur aplikasi

```mermaid
flowchart LR
    A["Aplikasi Android<br/>Kotlin + Compose"] -->|"JSON / Bearer token"| B["Laravel API<br/>routes/api.php"]
    W["Web Admin<br/>Blade"] -->|"Session + CSRF"| C["Laravel Web<br/>routes/web.php"]
    B --> D[("SQLite<br/>database.sqlite")]
    C --> D
    B --> E["Midtrans Sandbox<br/>pembayaran"]
    B --> F["SMTP<br/>OTP email"]
    B --> G["Storage<br/>gambar produk"]
    C --> G
```

Web admin dan API memakai codebase Laravel yang sama. Admin memakai session + middleware
`admin`, sedangkan aplikasi Android memakai Sanctum bearer token.

## 2. Alur checkout dan pesanan

```mermaid
sequenceDiagram
    actor U as Customer
    participant App as Android
    participant API as Laravel API
    participant DB as Database
    participant Pay as Midtrans
    participant Adm as Admin

    U->>App: Pilih produk, cart, checkout
    App->>API: POST /api/checkout + Bearer token
    API->>DB: Validasi stok, alamat, kupon, poin
    API->>DB: Buat transaksi + detail + reservasi stok
    API->>Pay: Buat transaksi pembayaran
    Pay-->>API: Token/redirect URL
    API-->>App: Ringkasan order + instruksi bayar
    U->>Pay: Menyelesaikan pembayaran
    Pay-->>API: Webhook status pembayaran
    Adm->>API: Ubah status packed → sent → finished
    API->>DB: Simpan status dan waktu proses
    API->>DB: Kredit wallet penjual saat selesai
    App->>API: GET /api/orders/track/{invoice}
    API-->>App: Status dan timeline pesanan
```

## 3. ERD inti

ERD berikut menampilkan relasi yang paling penting untuk alur belanja, konsinyasi, dan
pembayaran. Tabel pendukung (cache, session, token, OTP) tidak digambar agar tetap terbaca.

```mermaid
erDiagram
    USERS ||--o{ ADDRESSES : "memiliki"
    USERS ||--o{ TRANSACTIONS : "membuat"
    USERS ||--o{ PRODUCTS : "menjual"
    USERS ||--o{ CART_ITEMS : "mengisi"
    USERS ||--o{ WISHLISTS : "menyimpan"
    USERS ||--o{ PRODUCT_REVIEWS : "menulis"
    USERS ||--o{ APP_NOTIFICATIONS : "menerima"
    USERS ||--o{ POINTS_LEDGER : "memiliki"
    USERS ||--o{ COUPON_USAGES : "memakai"
    USERS ||--|| WALLETS : "memiliki"
    CATEGORIES ||--o{ PRODUCTS : "mengelompokkan"
    PRODUCTS ||--o{ PRODUCT_VARIANTS : "memiliki"
    PRODUCTS ||--o{ CART_ITEMS : "masuk cart"
    PRODUCTS ||--o{ WISHLISTS : "disimpan"
    PRODUCTS ||--o{ PRODUCT_REVIEWS : "diulas"
    PRODUCTS ||--o{ TRANSACTION_DETAILS : "dibeli"
    PRODUCT_REVIEWS ||--o{ REVIEW_IMAGES : "memiliki foto"
    TRANSACTIONS ||--o{ TRANSACTION_DETAILS : "berisi"
    TRANSACTIONS ||--o{ COUPON_USAGES : "menggunakan"
    TRANSACTIONS ||--o{ OFFERS : "memiliki penawaran"
    COUPONS ||--o{ COUPON_USAGES : "dicatat"
    WALLETS ||--o{ WALLET_TRANSACTIONS : "memiliki mutasi"
    CONVERSATIONS ||--o{ MESSAGES : "berisi"

    USERS {
        bigint id PK
        string name
        string email UK
        string password
        string role "admin / customer"
        string phone
        text address
        int points
        string referral_code
    }
    CATEGORIES {
        bigint id PK
        string name
        string slug UK
        string icon_url
        text description
        boolean is_active
    }
    PRODUCTS {
        bigint id PK
        bigint category_id FK
        bigint user_id FK "penjual"
        string name
        int price
        int stock
        int reserved_stock
        string condition
        string size
        string image_url
        string status
        string review_status
        text rejection_reason
    }
    TRANSACTIONS {
        bigint id PK
        bigint user_id FK
        string invoice_code UK
        decimal total_price
        string status
        string payment_status
        string customer_name
        string customer_phone
        text shipping_address
        datetime ordered_at
        datetime finished_at
    }
    TRANSACTION_DETAILS {
        bigint id PK
        bigint transaction_id FK
        bigint product_id FK
        decimal price_at_purchase
        int quantity
    }
    COUPONS {
        bigint id PK
        string code UK
        string type
        int value
        int minimum_purchase
        int usage_limit
        int used_count
        boolean is_active
        datetime expires_at
    }
    WALLETS {
        bigint id PK
        bigint user_id FK
        decimal balance
    }
    WALLET_TRANSACTIONS {
        bigint id PK
        bigint wallet_id FK
        string type
        decimal amount
        string description
    }
```

## 4. Tabel utama

| Tabel | Fungsi |
|---|---|
| `users` | Akun admin/customer, profil, poin, dan kode referral |
| `categories` | Kategori katalog, slug, ikon, urutan, status aktif |
| `products` | Produk, stok, harga, kondisi, gambar, penjual, dan status moderasi |
| `product_variants` | Varian produk jika tersedia |
| `transactions` | Header pesanan, invoice, pembayaran, pengiriman, status |
| `transaction_details` | Rincian produk, harga saat beli, dan jumlah |
| `coupons`, `coupon_usages` | Kupon dan pencatatan pemakaian per pengguna |
| `addresses` | Alamat pengiriman tersimpan |
| `cart_items`, `wishlists` | Keranjang dan daftar favorit |
| `product_reviews`, `review_images` | Ulasan, rating, dan foto ulasan |
| `wallets`, `wallet_transactions` | Saldo konsinyasi dan mutasi |
| `app_notifications` | Notifikasi dalam aplikasi |
| `conversations`, `messages` | Chat dan penawaran |
| `offers` | Penawaran harga dari pembeli |
| `points_ledger` | Riwayat perolehan/pemakaian poin |
| `registration_otps` | OTP registrasi sementara |
| `settings` | Identitas toko dan logo |

> Tabel `orders` dan `order_items` adalah tabel lama. Alur aktif menggunakan
> `transactions` dan `transaction_details`; tabel lama tidak dipakai oleh controller saat ini.

## 5. Aturan bisnis yang terlihat di aplikasi

1. **Moderasi produk:** produk konsinyasi memiliki `review_status` (`pending_review`,
   `approved`, `rejected`) dan alasan penolakan. Hanya produk yang disetujui tampil di katalog publik.
2. **Stok:** checkout memeriksa stok dan `reserved_stock`. Pembatalan/kegagalan order
   mengembalikan stok agar tidak hilang.
3. **Status pesanan:** `pending → packed → sent → finished`; pembatalan memakai status
   `cancelled`. Waktu `packed_at`, `sent_at`, dan `finished_at` diisi sesuai perubahan status.
4. **Pembayaran:** status pembayaran terpisah dari status logistik (`payment_status`),
   sehingga admin dapat melihat order yang belum dibayar tanpa mengubah status kirim.
5. **Kupon:** kode, tipe diskon, minimum pembelian, kuota, masa berlaku, dan pemakaian per
   pengguna dicatat pada `coupon_usages`.
6. **Wallet konsinyasi:** saldo penjual bertambah setelah pesanan selesai, dengan mutasi
   tercatat pada `wallet_transactions`.
7. **Poin:** perubahan poin dicatat pada `points_ledger` agar dapat diaudit.
8. **Laporan:** pendapatan dihitung dari pesanan `finished`; jumlah produk terjual dihitung
   dari kuantitas item pesanan selesai, bukan dari status produk.

## 6. Catatan portabilitas database

Database demo menggunakan SQLite. Query tren bulanan memakai `strftime`, yang merupakan
fungsi SQLite. Jika proyek dipindahkan ke MySQL, query Dashboard/Report perlu diganti
dengan `DATE_FORMAT` atau `EXTRACT`, lalu diuji ulang. Skema lainnya sudah menggunakan
fitur Laravel Schema Builder yang portabel.
