package com.example.trifhop.data.network

import com.example.trifhop.BuildConfig

/**
 * Konfigurasi alamat backend Laravel.
 *
 * Semua nilai dibaca dari [BuildConfig], sehingga mode koneksi dan URL backend
 * TIDAK boleh diubah dengan mengedit file Kotlin ini. Ubah hanya lewat script
 * di root proyek:
 * - `tunnel.ps1`         : mengatur mode TUNNEL, `TUNNEL_URL`, `LAN_IP`, dan `API_MODE`.
 * - `update-server-ip.ps1`: mengatur mode LAN dan `LAN_IP` agar sama dengan IP laptop.
 *
 * Mode yang didukung (dibaca dari `BuildConfig.API_MODE`, tidak peka huruf besar/kecil;
 * nilai kosong atau tidak dikenal otomatis memakai LAN):
 * - [Mode.LAN]      : HP via Wi-Fi memakai IP laptop ([BuildConfig.LAN_IP]) pada port 8000.
 *                     HP dan laptop harus berada di Wi-Fi yang sama. Jika IP kosong,
 *                     dipakai 127.0.0.1 agar aplikasi tetap bisa dibangun dan dijalankan.
 * - [Mode.USB]      : HP asli lewat kabel USB + `adb reverse` ke 127.0.0.1:8000.
 *                     Gradle menjalankan `adb reverse tcp:8000 tcp:8000` otomatis setiap build
 *                     (lihat task "adbReverse" di app/build.gradle.kts).
 * - [Mode.EMULATOR] : Android Emulator memakai 10.0.2.2:8000 (localhost laptop).
 * - [Mode.TUNNEL]   : URL publik ngrok ([BuildConfig.TUNNEL_URL]) yang sudah HTTPS.
 *                     Mode ini MENGABAIKAN IP LAN sepenuhnya; alamat diambil dari
 *                     `TUNNEL_URL` (ditambah skema `https://` bila belum ada).
 *                     Jika `TUNNEL_URL` kosong, dipakai alamat LAN agar aplikasi
 *                     tetap bisa dibangun dan dijalankan.
 *
 * Catatan: seluruh properti diinisialisasi langsung (bukan `by lazy`) karena
 * `RetrofitClient` membaca [API_BASE_URL] saat object tersebut dibuat.
 */
object ApiConfig {

    enum class Mode { USB, EMULATOR, LAN, TUNNEL }

    /** Mode koneksi aktif, ditampilkan di layar Info Koneksi untuk troubleshooting. */
    val MODE: Mode = when (BuildConfig.API_MODE.trim().uppercase()) {
        "USB" -> Mode.USB
        "EMULATOR" -> Mode.EMULATOR
        "TUNNEL" -> Mode.TUNNEL
        "LAN" -> Mode.LAN
        else -> Mode.LAN
    }

    private const val USB_HOST = "127.0.0.1"
    private const val EMULATOR_HOST = "10.0.2.2"
    private const val PORT = 8000

    /** Alamat LAN tanpa skema dan tanpa garis miring di akhir. */
    private val lanHost: String = BuildConfig.LAN_IP
        .trim()
        .ifBlank { USB_HOST }
        .trimEnd('/')

    /**
     * URL ngrok yang sudah dinormalisasi: selalu memakai skema http/https
     * dan tanpa garis miring di akhir. Kosong bila `TUNNEL_URL` belum diisi.
     */
    private val tunnelUrl: String = BuildConfig.TUNNEL_URL
        .trim()
        .trimEnd('/')
        .let { url ->
            when {
                url.isEmpty() -> ""
                url.startsWith("http://", ignoreCase = true) -> "http://" + url.substring(7)
                url.startsWith("https://", ignoreCase = true) -> "https://" + url.substring(8)
                else -> "https://$url"
            }
        }

    /** Alamat lengkap tanpa garis miring di akhir. */
    private val baseUrlWithoutTrailingSlash: String = when (MODE) {
        Mode.USB -> "http://$USB_HOST:$PORT"
        Mode.EMULATOR -> "http://$EMULATOR_HOST:$PORT"
        Mode.LAN -> "http://$lanHost:$PORT"
        // TUNNEL tidak memakai IP LAN; fallback ke LAN hanya bila URL ngrok kosong.
        Mode.TUNNEL -> tunnelUrl.ifEmpty { "http://$lanHost:$PORT" }
    }

    /** Contoh Mode.USB: http://127.0.0.1:8000/ atau Mode.TUNNEL: https://abc.ngrok-free.app/ */
    val BASE_URL: String = baseUrlWithoutTrailingSlash.trimEnd('/') + "/"

    /** Contoh Mode.USB: http://127.0.0.1:8000/api/ */
    val API_BASE_URL: String = BASE_URL + "api/"

    /** Dipakai helper Product.getFullImageUrl() untuk URL gambar. */
    fun getBaseUrl(): String = BASE_URL
}
