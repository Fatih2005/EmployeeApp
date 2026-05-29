package com.flokin.employeeapp.model

/**
 * Data class untuk body request login.
 *
 * Dikirim sebagai JSON ke endpoint api/login.php:
 * {
 *   "email": "admin@company.id",
 *   "password": "password"
 * }
 *
 * Retrofit akan otomatis mengkonversi object ini
 * menjadi JSON menggunakan Gson (karena ada @Body di ApiService)
 */
data class LoginRequest(

    // Email user yang harus terdaftar di tabel users
    val email: String,

    // Password plaintext yang akan diverifikasi
    // dengan password_verify() + bcrypt di sisi server
    val password: String
)
