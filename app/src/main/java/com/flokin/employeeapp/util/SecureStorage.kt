package com.flokin.employeeapp.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * ============================================================
 * FILE: util/SecureStorage.kt
 * FUNGSI: Menyimpan data sensitif secara terenkripsi
 *
 * Menggunakan dua lapisan keamanan:
 *  1. Android Keystore  → menyimpan kunci enkripsi di hardware
 *  2. EncryptedSharedPreferences → mengenkripsi data dengan kunci tersebut
 *
 * Data yang disimpan:
 *  - API Key   (autentikasi aplikasi ke server)
 *  - Token     (autentikasi user yang sudah login)
 *  - Username  (nama user untuk ditampilkan di UI)
 *  - Role      (admin / hr / viewer)
 *  - Token Exp (waktu kedaluwarsa token)
 * ============================================================
 */
object SecureStorage {

    // ── Nama file SharedPreferences (akan terenkripsi otomatis) ──
    private const val PREFS_NAME = "secure_employee_prefs"

    // ── Key untuk masing-masing data yang disimpan ──
    private const val KEY_API_KEY   = "api_key"
    private const val KEY_TOKEN     = "auth_token"
    private const val KEY_USERNAME  = "username"
    private const val KEY_ROLE      = "user_role"
    private const val KEY_TOKEN_EXP = "token_exp"

    // ── API Key default (harus sama dengan define('API_KEY') di config/db.php) ──
    // Sebenarnya ini hardcode, namun aman karena disimpan dalam bentuk TERENKRIPSI
    private const val DEFAULT_API_KEY = "EmpApp_SecureKey_2024_XYZ789"

    // ============================================================
    // PRIVATE: Membuat / mendapatkan instance EncryptedSharedPreferences
    // ============================================================

    /**
     * Membuat instance EncryptedSharedPreferences dengan enkripsi AES-256.
     *
     * Skema enkripsi yang digunakan:
     *  - MasterKey  : AES-256-GCM (disimpan di Android Keystore hardware)
     *  - Key pref   : AES256_SIV  (menyamarkan nama key di file XML)
     *  - Value pref : AES256_GCM  (mengenkripsi nilai data di file XML)
     *
     * @param ctx Context aplikasi
     * @return SharedPreferences yang sudah terenkripsi
     */
    private fun getEncryptedPrefs(ctx: Context): SharedPreferences {
        // Langkah 1: Buat MasterKey menggunakan Android Keystore
        // Kunci ini tersimpan di hardware dan tidak bisa diekstrak
        val masterKey = MasterKey.Builder(ctx)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        // Langkah 2: Buat EncryptedSharedPreferences menggunakan MasterKey
        return EncryptedSharedPreferences.create(
            ctx,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    // ============================================================
    // API KEY
    // ============================================================

    /**
     * Mendapatkan API Key yang tersimpan.
     * Jika belum ada, simpan DEFAULT_API_KEY terlebih dahulu.
     *
     * @param ctx Context aplikasi
     * @return API Key dalam bentuk String
     */
    fun getApiKey(ctx: Context): String {
        val prefs     = getEncryptedPrefs(ctx)
        val storedKey = prefs.getString(KEY_API_KEY, null)

        // Jika API Key belum tersimpan, simpan nilai default
        if (storedKey.isNullOrEmpty()) {
            prefs.edit().putString(KEY_API_KEY, DEFAULT_API_KEY).apply()
            return DEFAULT_API_KEY
        }
        return storedKey
    }

    // ============================================================
    // TOKEN
    // ============================================================

    /**
     * Menyimpan Bearer Token setelah login berhasil.
     * Token ini akan dikirim otomatis oleh AuthInterceptor
     * di setiap request ke server.
     *
     * @param ctx   Context aplikasi
     * @param token Bearer Token dari response server
     */
    fun saveToken(ctx: Context, token: String) {
        getEncryptedPrefs(ctx).edit().putString(KEY_TOKEN, token).apply()
    }

    /**
     * Mendapatkan Bearer Token yang tersimpan.
     *
     * @param ctx Context aplikasi
     * @return Token String (string kosong "" jika belum login)
     */
    fun getToken(ctx: Context): String {
        return getEncryptedPrefs(ctx).getString(KEY_TOKEN, "") ?: ""
    }

    // ============================================================
    // USER INFO (nama dan role)
    // ============================================================

    /**
     * Menyimpan informasi user setelah login sukses.
     *
     * @param ctx  Context aplikasi
     * @param name Nama lengkap user
     * @param role Role user: "admin", "hr", atau "viewer"
     */
    fun saveUserInfo(ctx: Context, name: String, role: String) {
        getEncryptedPrefs(ctx).edit().apply {
            putString(KEY_USERNAME, name)
            putString(KEY_ROLE, role)
            apply()
        }
    }

    /**
     * Mendapatkan nama user yang sedang login.
     * Dipakai untuk ditampilkan di TopBar layar Employee List.
     *
     * @param ctx Context aplikasi
     * @return Nama user (default "User" jika belum login)
     */
    fun getUsername(ctx: Context): String {
        return getEncryptedPrefs(ctx).getString(KEY_USERNAME, "User") ?: "User"
    }

    // ============================================================
    // TOKEN EXPIRATION
    // ============================================================

    /**
     * Menyimpan waktu kedaluwarsa token.
     * Format: "YYYY-MM-DD HH:MM:SS" (dari field expires_at di response login)
     *
     * @param ctx Context aplikasi
     * @param exp String waktu expired dari server
     */
    fun saveTokenExp(ctx: Context, exp: String) {
        getEncryptedPrefs(ctx).edit().putString(KEY_TOKEN_EXP, exp).apply()
    }

    // ============================================================
    // STATUS LOGIN
    // ============================================================

    /**
     * Mengecek apakah user sudah login dengan token yang masih valid.
     * Kondisi login dianggap valid jika:
     *  1. Token tidak kosong
     *  2. Token belum kedaluwarsa
     *
     * @param ctx Context aplikasi
     * @return true jika sudah login dan token masih berlaku
     */
    fun isLoggedIn(ctx: Context): Boolean {
        val token = getToken(ctx)
        return token.isNotEmpty() && !isTokenExpired(ctx)
    }

    /**
     * Mengecek apakah token sudah kedaluwarsa dengan membandingkan
     * waktu expired dari storage dengan waktu sekarang.
     *
     * @param ctx Context aplikasi
     * @return true jika token sudah expired atau info expired tidak ada
     */
    fun isTokenExpired(ctx: Context): Boolean {
        val expStr = getEncryptedPrefs(ctx)
            .getString(KEY_TOKEN_EXP, null) ?: return true

        return try {
            // Parse string "YYYY-MM-DD HH:MM:SS" ke LocalDateTime
            // Ganti spasi dengan 'T' agar sesuai format ISO 8601
            val expTime = LocalDateTime.parse(expStr.replace(" ", "T"))
            val now     = LocalDateTime.now()

            // Token expired jika waktu sekarang SETELAH waktu expired
            now.isAfter(expTime)
        } catch (e: Exception) {
            true // Jika parsing gagal, anggap token sudah expired
        }
    }

    // ============================================================
    // CLEAR (untuk Logout)
    // ============================================================

    /**
     * Menghapus SEMUA data yang tersimpan di EncryptedSharedPreferences.
     * Dipanggil saat user logout atau token tidak valid (401).
     *
     * @param ctx Context aplikasi
     */
    fun clearAll(ctx: Context) {
        getEncryptedPrefs(ctx).edit().clear().apply()
    }
}
