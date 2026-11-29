package com.example.trifhop.data.network

/**
 * Konfigurasi alamat backend Laravel.
 *
 * CUKUP UBAH [USE_EMULATOR] ATAU [LAN_IP] DI BAWAH INI.
 * - Emulator Android Studio : USE_EMULATOR = true  (otomatis pakai 10.0.2.2)
 * - HP asli / device fisik   : USE_EMULATOR = false (pakai LAN_IP)
 *
 * Cara cek IP laptop: `ipconfig` di Windows, `ifconfig` di Mac/Linux.
 * HP dan laptop harus berada di jaringan WiFi yang sama.
 */
object ApiConfig {

    /** true = Android Emulator, false = HP asli (pakai [LAN_IP]). */
    private const val USE_EMULATOR = false

    /** IP komputer yang menjalankan Laravel. Ubah bila IP laptop berubah. */
    private const val LAN_IP = "192.168.30.98"

    private const val EMULATOR_HOST = "10.0.2.2"
    private const val PORT = 8000

    private val host: String = if (USE_EMULATOR) EMULATOR_HOST else LAN_IP

    /** Contoh: http://192.168.30.215:8000/ */
    val BASE_URL: String = "http://" + host + ":" + PORT + "/"

    /** Contoh: http://192.168.30.215:8000/api/ */
    val API_BASE_URL: String = BASE_URL + "api/"

    /** Dipakai helper Product.getFullImageUrl() untuk URL gambar. */
    fun getBaseUrl(): String = BASE_URL
}
