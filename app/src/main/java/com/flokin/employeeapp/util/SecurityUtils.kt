package com.flokin.employeeapp.util

import java.io.File

/**
 * ============================================================
 * FILE: util/SecurityUtils.kt
 * FUNGSI: Utility untuk mendeteksi kondisi keamanan perangkat
 *
 * Root Detection adalah teknik pemindaian proaktif untuk
 * mendeteksi apakah sistem operasi Android telah dimodifikasi
 * atau memiliki hak akses root (Superuser).
 *
 * Perangkat yang di-root memiliki risiko keamanan tinggi:
 *  - Sandbox antar-aplikasi tidak berlaku
 *  - Penyerang bisa membaca data internal aplikasi
 *  - Kunci enkripsi di Android Keystore bisa dilewati
 *  - Debugger bisa disuntikkan ke proses aplikasi
 *
 * Metode deteksi yang digunakan:
 *  1. Pemeriksaan file biner su di direktori sistem
 *  2. Pemeriksaan paket aplikasi manajemen root (Superuser.apk)
 *  3. Eksekusi perintah shell "which su"
 * ============================================================
 */
object SecurityUtils {

    /**
     * Daftar path yang mengindikasikan device telah di-root.
     *
     * File-file ini adalah binary "su" (superuser) yang
     * dipasang oleh aplikasi root seperti Magisk atau SuperSU.
     * Keberadaan salah satu file ini = indikasi kuat device di-root.
     */
    private val ROOT_INDICATORS = listOf(
        // Paket aplikasi manajemen hak akses root
        "/system/app/Superuser.apk",
        "/system/app/SuperSU.apk",

        // Binary su di berbagai lokasi standar sistem
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/data/local/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su"
    )

    /**
     * Mendeteksi apakah perangkat Android sudah di-root.
     *
     * Menggunakan dua metode deteksi secara berurutan:
     *  1. Cek keberadaan file binary su → cepat dan ringan
     *  2. Eksekusi "which su" via shell → lebih mendalam
     *
     * @return true jika perangkat terdeteksi di-root, false jika aman
     */
    fun isDeviceRooted(): Boolean {

        // ── Metode 1: Cek keberadaan file indikator root ─────────
        // Iterasi semua path yang dikenal sebagai indikator root
        for (path in ROOT_INDICATORS) {
            if (File(path).exists()) {
                // File ditemukan → perangkat di-root
                return true
            }
        }

        // ── Metode 2: Eksekusi perintah shell "which su" ─────────
        // Perintah "which su" mencari binary su di PATH sistem.
        // Exit code 0 = su ditemukan = perangkat di-root.
        // Exit code non-0 = su tidak ditemukan = aman.
        return try {
            val process  = Runtime.getRuntime()
                .exec(arrayOf("/system/xbin/which", "su"))
            val exitCode = process.waitFor()

            // Exit code 0 berarti perintah berhasil (su ditemukan)
            exitCode == 0
        } catch (e: Exception) {
            // Jika eksekusi gagal (perintah tidak ada), anggap tidak di-root
            false
        }
    }
}
