package com.example.trifhop.data.network

/** Info singkat koneksi backend untuk halaman bantuan/troubleshooting. */
object ConnectionInfo {

    /** Label mode koneksi yang mudah dibaca pengguna. */
    val modeLabel: String = when (ApiConfig.MODE) {
        ApiConfig.Mode.TUNNEL -> "Tunnel (ngrok)"
        ApiConfig.Mode.LAN -> "LAN / Wi-Fi"
        ApiConfig.Mode.USB -> "USB (adb reverse)"
        ApiConfig.Mode.EMULATOR -> "Emulator"
    }

    /** Alamat backend yang sedang dipakai, mis. http://192.168.1.10:8000/ */
    val baseUrl: String = ApiConfig.BASE_URL

    /** True jika aplikasi memakai URL publik ngrok. */
    val isTunnel: Boolean = ApiConfig.MODE == ApiConfig.Mode.TUNNEL

    /** True jika aplikasi memakai IP LAN lewat Wi-Fi. */
    val isLan: Boolean = ApiConfig.MODE == ApiConfig.Mode.LAN

    /** Baris-baris siap tampil di layar Info Koneksi. */
    val troubleshootingLines: List<String> = when (ApiConfig.MODE) {
        ApiConfig.Mode.TUNNEL -> listOf(
            "Alamat backend: $baseUrl",
            "Pastikan ngrok masih berjalan di laptop.",
            "URL ngrok berubah setiap restart: jalankan tunnel.ps1 lagi lalu build ulang APK.",
            "Buka ${baseUrl}api/categories di browser HP untuk mengecek koneksi.",
            "Jika muncul halaman peringatan ngrok, tekan Visit Site sekali.",
            "Pastikan server Laravel tetap berjalan di laptop (php artisan serve)."
        )

        ApiConfig.Mode.LAN -> listOf(
            "Alamat backend: $baseUrl",
            "HP dan laptop harus terhubung ke Wi-Fi yang sama.",
            "Jika IP laptop berubah, jalankan update-server-ip.ps1 lalu build ulang.",
            "Buka ${baseUrl}api/categories di browser HP untuk mengecek koneksi.",
            "Pastikan server Laravel berjalan dengan --host=0.0.0.0.",
            "Matikan firewall yang memblokir port 8000 bila perlu."
        )

        ApiConfig.Mode.USB -> listOf(
            "Alamat backend: $baseUrl",
            "Pastikan kabel USB tersambung dan USB debugging aktif.",
            "Gradle menjalankan adb reverse tcp:8000 tcp:8000 otomatis.",
            "Jika koneksi gagal, jalankan ulang adb reverse tcp:8000 tcp:8000.",
            "Pastikan server Laravel berjalan di laptop pada port 8000.",
            "Buka ${baseUrl}api/categories di browser HP untuk mengecek koneksi."
        )

        ApiConfig.Mode.EMULATOR -> listOf(
            "Alamat backend: $baseUrl",
            "Gunakan 10.0.2.2 untuk mengakses localhost laptop.",
            "Pastikan server Laravel berjalan di laptop pada port 8000.",
            "Jangan memakai 127.0.0.1 di emulator karena itu emulator itu sendiri.",
            "Buka ${baseUrl}api/categories di browser emulator untuk mengecek koneksi."
        )
    }
}
