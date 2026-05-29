package com.flokin.employeeapp.network

import android.content.Context
import com.flokin.employeeapp.util.SecureStorage
import okhttp3.Interceptor
import okhttp3.Response

/**
 * ============================================================
 * FILE: network/AuthInterceptor.kt
 * FUNGSI: OkHttp Interceptor untuk menyisipkan header autentikasi
 *         secara otomatis ke SETIAP request yang dikirim ke server.
 *
 * Tanpa interceptor ini, developer harus menambahkan header
 * X-API-KEY dan Authorization secara manual di setiap fungsi
 * di ApiService — ini rawan lupa dan tidak DRY (Don't Repeat Yourself).
 *
 * Dengan interceptor, cukup definisikan sekali di sini dan
 * semua request otomatis memiliki header yang benar.
 *
 * Interceptor juga berfungsi sebagai "penjaga":
 * - Jika server membalas 401, hapus token lokal otomatis
 *   sehingga user diarahkan kembali ke halaman Login
 * ============================================================
 */
class AuthInterceptor(private val context: Context) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {

        // Langkah 1: Ambil request asli sebelum dimodifikasi
        val originalRequest = chain.request()

        // Langkah 2: Buat builder untuk memodifikasi request
        val requestBuilder = originalRequest.newBuilder()

        // ── LAYER 1: Sisipkan X-API-KEY ─────────────────────────
        // Diambil dari SecureStorage (tersimpan terenkripsi)
        // Wajib ada di SETIAP request, termasuk login
        val apiKey = SecureStorage.getApiKey(context)
        requestBuilder.addHeader("X-API-KEY", apiKey)

        // ── LAYER 2: Sisipkan Bearer Token (jika sudah login) ───
        // Token kosong ("") artinya belum login → tidak disisipkan
        // Token ada → disisipkan di header Authorization
        val token = SecureStorage.getToken(context)
        if (token.isNotEmpty()) {
            requestBuilder.addHeader("Authorization", "Bearer $token")
        }

        // ── LAYER 3: Pastikan Content-Type selalu JSON ───────────
        // Diperlukan agar server (PHP) bisa membaca body request
        // dengan benar menggunakan file_get_contents('php://input')
        requestBuilder.addHeader("Content-Type", "application/json")

        // Langkah 3: Bangun request yang sudah dimodifikasi
        val modifiedRequest = requestBuilder.build()

        // Langkah 4: Eksekusi request dan dapatkan response
        val response = chain.proceed(modifiedRequest)

        // ── HANDLE 401 UNAUTHORIZED ──────────────────────────────
        // Jika server merespons dengan 401, berarti:
        //   - Token sudah expired di server, atau
        //   - Token tidak valid (mungkin sudah logout dari device lain)
        // Solusi: hapus semua data lokal agar NavGraph
        //         mengarahkan user kembali ke halaman Login
        if (response.code == 401) {
            SecureStorage.clearAll(context)
            // Catatan: Navigasi ke Login dilakukan oleh NavGraph
            // yang mengamati perubahan state isLoggedIn()
        }

        return response
    }
}
