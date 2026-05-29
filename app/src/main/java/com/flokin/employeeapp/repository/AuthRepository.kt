package com.flokin.employeeapp.repository

import android.content.Context
import com.flokin.employeeapp.model.LoginRequest
import com.flokin.employeeapp.network.RetrofitClient
import com.flokin.employeeapp.util.Result
import com.flokin.employeeapp.util.SecureStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

/**
 * ============================================================
 * FILE: repository/AuthRepository.kt
 * FUNGSI: Repository untuk operasi autentikasi (login & logout)
 *
 * Repository adalah jembatan antara ViewModel dan sumber data (API).
 * ViewModel tidak perlu tahu detail implementasi network —
 * cukup panggil fungsi di sini dan terima Result<T>.
 *
 * Tanggung jawab AuthRepository:
 *  1. Memanggil API login / logout
 *  2. Menyimpan token ke SecureStorage setelah login sukses
 *  3. Membersihkan token dari SecureStorage saat logout
 *  4. Menangani semua jenis error (network, HTTP, unexpected)
 *  5. Mengembalikan Result<T> yang siap dikonsumsi ViewModel
 * ============================================================
 */
class AuthRepository(private val context: Context) {

    /**
     * Melakukan proses login ke server.
     *
     * Alur:
     *  1. Panggil API login dengan email & password
     *  2. Jika sukses → simpan token, nama, role, dan expiry ke SecureStorage
     *  3. Reset instance Retrofit agar interceptor pakai token baru
     *  4. Kembalikan Result.Success berisi nama user (untuk greeting di UI)
     *  5. Jika gagal → kembalikan Result.Error dengan pesan yang sesuai
     *
     * Semua operasi network dijalankan di Dispatchers.IO
     * agar tidak memblokir Main Thread (UI Thread).
     *
     * @param email    Email user
     * @param password Password user (plaintext, akan diverifikasi bcrypt di server)
     * @return Result<String> — Success berisi nama user, Error berisi pesan error
     */
    suspend fun login(email: String, password: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                // 1. Panggil API login
                val apiService = RetrofitClient.getInstance(context)
                val response   = apiService.login(LoginRequest(email, password))

                // 2. Cek apakah response sukses dan data tidak null
                if (response.success && response.data != null) {

                    // 3. Simpan semua data ke EncryptedSharedPreferences
                    SecureStorage.saveToken(context, response.data.token)
                    SecureStorage.saveUserInfo(context, response.data.name, response.data.role)
                    SecureStorage.saveTokenExp(context, response.data.expiresAt)

                    // 4. Reset instance Retrofit agar AuthInterceptor
                    //    mengambil token baru dari SecureStorage
                    RetrofitClient.resetInstance()

                    // 5. Kembalikan nama user sebagai data sukses
                    Result.Success(response.data.name)

                } else {
                    // Login gagal dari sisi server (password salah, dll)
                    Result.Error(response.message.ifEmpty { "Login gagal" })
                }

            } catch (e: IOException) {
                // Error koneksi: tidak ada internet, server mati, timeout
                Result.Error("Tidak ada koneksi internet. Periksa koneksi Anda.")

            } catch (e: HttpException) {
                // Error HTTP: server mengembalikan kode error (4xx, 5xx)
                val errorMessage = when (e.code()) {
                    401  -> "Email atau password salah"
                    404  -> "Endpoint API tidak ditemukan"
                    500  -> "Terjadi kesalahan pada server"
                    else -> "Server error: ${e.code()}"
                }
                Result.Error(errorMessage, e.code())

            } catch (e: Exception) {
                // Error tak terduga (parsing JSON gagal, dll)
                Result.Error(e.message ?: "Terjadi kesalahan tak terduga")
            }
        }

    /**
     * Melakukan proses logout dari aplikasi.
     *
     * Alur:
     *  1. Coba panggil API logout untuk invalidate token di server
     *     (jika gagal karena network, tetap lanjutkan logout lokal)
     *  2. Hapus semua data dari SecureStorage (token, nama, role, expiry)
     *  3. Reset instance Retrofit agar tidak ada token lama tersisa
     *  4. Kembalikan Result.Success
     *
     * @return Result<Unit> — selalu Success kecuali ada error tak terduga
     */
    suspend fun logout(): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                // 1. Panggil API logout (abaikan error, tetap hapus lokal)
                val apiService = RetrofitClient.getInstance(context)
                try {
                    apiService.logout()
                } catch (_: Exception) {
                    // Abaikan error network saat logout
                    // Prioritas utama: bersihkan data lokal
                }

                // 2. Hapus semua data dari SecureStorage
                SecureStorage.clearAll(context)

                // 3. Reset instance Retrofit
                RetrofitClient.resetInstance()

                // 4. Kembalikan sukses
                Result.Success(Unit)

            } catch (e: Exception) {
                Result.Error(e.message ?: "Logout gagal")
            }
        }
}
