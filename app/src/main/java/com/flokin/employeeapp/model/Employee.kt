package com.flokin.employeeapp.model

import com.google.gson.annotations.SerializedName

/**
 * Data class untuk merepresentasikan data karyawan
 * Setiap properti sesuai dengan kolom di tabel employees di MySQL
 *
 * @SerializedName digunakan ketika nama field Kotlin berbeda
 * dengan nama key JSON dari server (snake_case vs camelCase)
 */
data class Employee(

    // ID unik karyawan (auto increment dari database)
    val id: Int = 0,

    // Nama lengkap karyawan
    val name: String = "",

    // Email karyawan (harus unik di database)
    val email: String = "",

    // Nomor telepon karyawan (opsional)
    val phone: String = "",

    // Jabatan/posisi karyawan
    val position: String = "",

    // Nama departemen (opsional)
    val department: String = "",

    // Gaji karyawan (dalam Rupiah, tipe Double untuk desimal)
    val salary: Double = 0.0,

    // Tanggal bergabung (format: YYYY-MM-DD)
    // @SerializedName karena JSON pakai "join_date" tapi Kotlin pakai camelCase
    @SerializedName("join_date")
    val joinDate: String = "",

    // Status aktif: 1 = aktif, 0 = nonaktif (soft deleted)
    @SerializedName("is_active")
    val isActive: Int = 1,

    // Timestamp kapan record dibuat (otomatis dari database)
    @SerializedName("created_at")
    val createdAt: String = ""
)
