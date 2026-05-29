package com.flokin.employeeapp.network

import android.content.Context
import android.content.pm.ApplicationInfo
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * ============================================================
 * FILE: network/RetrofitClient.kt
 * FUNGSI: Singleton untuk membuat dan mengelola instance Retrofit
 *
 * Menggunakan pola Singleton dengan Double-Checked Locking:
 *   - Hanya ada SATU instance ApiService sepanjang app berjalan
 *   - Thread-safe menggunakan @Volatile + synchronized
 *   - Instance direset saat logout agar interceptor
 *     menggunakan token yang fresh setelah login ulang
 *
 * ⚡ PENTING: Sesuaikan BASE_URL dengan environment kamu:
 *   - Emulator Android : http://10.0.2.2/employee_api/
 *   - Perangkat fisik  : http://<IP_KOMPUTER>/employee_api/
 *     (cek IP dengan: CMD → ipconfig → IPv4 Address)
 * ============================================================
 */
object RetrofitClient {

    // ============================================================
    // BASE URL — SESUAIKAN DENGAN ENVIRONMENT DEVELOPMENT KAMU!
    // ============================================================
    // Untuk emulator bawaan Android Studio (AVD):
    //   private const val BASE_URL = "http://10.0.2.2/employee_api/"
    //
    // Untuk LDPlayer / emulator lain yang pakai localhost:
    //   private const val BASE_URL = "http://10.0.2.2/employee_api/"
    //
    // Untuk perangkat fisik (HP): ganti IP sesuai komputer kamu
    //   Contoh: private const val BASE_URL = "http://192.168.1.100/employee_api/"
    private const val BASE_URL = "http://192.168.1.7/employee_api/"

    // @Volatile memastikan perubahan nilai instance
    // langsung terlihat oleh semua thread (mencegah cache CPU)
    @Volatile
    private var instance: ApiService? = null

    /**
     * Mendapatkan instance ApiService yang sudah siap pakai.
     * Menggunakan Double-Checked Locking untuk thread safety.
     *
     * @param context Context aplikasi (dibutuhkan oleh AuthInterceptor
     *                untuk mengakses SecureStorage)
     * @return ApiService yang sudah dikonfigurasi
     */
    fun getInstance(context: Context): ApiService {
        // Cek pertama (tanpa lock) — jika sudah ada instance, langsung return
        return instance ?: synchronized(this) {
            // Cek kedua (dengan lock) — cegah double creation oleh 2 thread
            instance ?: createApiService(context).also { instance = it }
        }
    }

    /**
     * Mereset instance Retrofit.
     * Dipanggil saat:
     *   1. User logout → instance lama memiliki token lama di interceptor
     *   2. Token berubah → instance baru akan mengambil token baru
     *      dari SecureStorage melalui AuthInterceptor
     */
    fun resetInstance() {
        instance = null
    }

    /**
     * Membuat instance ApiService baru dengan konfigurasi lengkap.
     * Fungsi ini hanya dipanggil sekali (atau saat reset).
     *
     * @param context Context aplikasi
     * @return ApiService yang sudah dikonfigurasi
     */
    private fun createApiService(context: Context): ApiService {

        // ── LOGGING INTERCEPTOR ──────────────────────────────────
        // Mencatat semua request dan response di Logcat
        // Berguna untuk debugging saat development
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            // Deteksi apakah aplikasi sedang dalam mode debug
            val isDebug = (context.applicationInfo.flags
                    and ApplicationInfo.FLAG_DEBUGGABLE) != 0

            level = if (isDebug) {
                // Debug: log header + body request dan response
                HttpLoggingInterceptor.Level.BODY
            } else {
                // Production: tidak log apapun (menjaga privasi data)
                HttpLoggingInterceptor.Level.NONE
            }
        }

        // ── OKHTTP CLIENT ────────────────────────────────────────
        // Layer transport HTTP yang mendasari Retrofit
        val okHttpClient = OkHttpClient.Builder()
            // AuthInterceptor: sisipkan X-API-KEY + Bearer Token otomatis
            .addInterceptor(AuthInterceptor(context))
            // LoggingInterceptor: catat request/response di Logcat
            .addInterceptor(loggingInterceptor)
            // Timeout koneksi: batas waktu untuk membuat koneksi ke server
            .connectTimeout(30, TimeUnit.SECONDS)
            // Timeout baca: batas waktu menunggu data dari server
            .readTimeout(30, TimeUnit.SECONDS)
            // Timeout tulis: batas waktu mengirim data ke server
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        // ── RETROFIT BUILDER ─────────────────────────────────────
        val retrofit = Retrofit.Builder()
            // Base URL: semua endpoint di ApiService relatif terhadap ini
            .baseUrl(BASE_URL)
            // OkHttp client yang sudah dikonfigurasi dengan interceptor
            .client(okHttpClient)
            // Gson converter: otomatis parse JSON ↔ Kotlin data class
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        // Buat implementasi ApiService dari interface
        return retrofit.create(ApiService::class.java)
    }
}
