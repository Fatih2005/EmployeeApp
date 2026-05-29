package com.flokin.employeeapp.model

import com.google.gson.annotations.SerializedName

/**
 * Data class GENERIC untuk membungkus response dari semua endpoint API.
 *
 * Semua endpoint PHP mengembalikan format JSON yang sama:
 * {
 *   "success": true/false,
 *   "message": "pesan dari server",
 *   "data": { ... } atau [ ... ] atau null
 * }
 *
 * Dengan menggunakan generic <T>, satu class ini bisa dipakai untuk
 * semua tipe response, misalnya:
 *   - ApiResponse<LoginData>         → response login
 *   - ApiResponse<List<Employee>>    → response daftar karyawan
 *   - ApiResponse<Employee>          → response detail karyawan
 *   - ApiResponse<Map<String, Int>>  → response create (berisi ID baru)
 *   - ApiResponse<Unit>              → response tanpa data (logout, delete)
 *
 * @param T Tipe data yang dibungkus di dalam field "data"
 */
data class ApiResponse<T>(

    // Status operasi: true = sukses, false = gagal
    @SerializedName("success")
    val success: Boolean = false,

    // Pesan dari server, misal:
    // "Login berhasil", "Email sudah terdaftar", "Token invalid"
    @SerializedName("message")
    val message: String = "",

    // Data utama response — bisa null jika operasi gagal
    // Tipe T akan disesuaikan otomatis oleh Gson saat parsing
    @SerializedName("data")
    val data: T? = null
)
