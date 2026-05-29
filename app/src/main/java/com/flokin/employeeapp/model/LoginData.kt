package com.flokin.employeeapp.model

import com.google.gson.annotations.SerializedName

/**
 * Data class untuk isi field "data" di response login yang sukses.
 *
 * Server mengembalikan JSON seperti ini setelah login berhasil:
 * {
 *   "success": true,
 *   "message": "Login berhasil",
 *   "data": {
 *     "token": "a3f2b1c4d5...",
 *     "name": "Administrator",
 *     "role": "admin",
 *     "expires_at": "2026-05-26 12:00:00"
 *   }
 * }
 *
 * Class ini dipasangkan dengan ApiResponse:
 * ApiResponse<LoginData>
 */
data class LoginData(

    // Bearer token yang akan disimpan di EncryptedSharedPreferences
    // dan dikirim di setiap request berikutnya via header Authorization
    val token: String,

    // Nama user yang login (ditampilkan di TopBar)
    val name: String,

    // Role user untuk otorisasi fitur: "admin", "hr", atau "viewer"
    val role: String,

    // Waktu kedaluwarsa token (format: "YYYY-MM-DD HH:MM:SS")
    // Dipakai oleh SecureStorage.isTokenExpired() untuk cek validitas token
    @SerializedName("expires_at")
    val expiresAt: String
)
