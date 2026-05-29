package com.flokin.employeeapp.repository

import android.content.Context
import com.flokin.employeeapp.model.ApiResponse
import com.flokin.employeeapp.model.Employee
import com.flokin.employeeapp.network.RetrofitClient
import com.flokin.employeeapp.util.Result
import com.flokin.employeeapp.util.SecureStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

/**
 * ============================================================
 * FILE: repository/EmployeeRepository.kt
 * FUNGSI: Repository untuk operasi CRUD karyawan
 *
 * Semua fungsi memiliki error handling yang konsisten
 * menggunakan helper private safeApiCall() untuk menghindari
 * duplikasi kode try-catch di setiap fungsi.
 *
 * Fungsi yang tersedia:
 *  - getAllEmployees()     → ambil daftar karyawan (+ search/filter)
 *  - getEmployeeById()    → ambil detail satu karyawan
 *  - createEmployee()     → tambah karyawan baru
 *  - updateEmployee()     → update data karyawan
 *  - deleteEmployee()     → hapus karyawan (soft delete)
 * ============================================================
 */
class EmployeeRepository(private val context: Context) {

    // ============================================================
    // PRIVATE HELPER: Generic error handler untuk semua API call
    // ============================================================

    /**
     * Higher-order function untuk membungkus setiap API call
     * dengan penanganan error yang seragam.
     *
     * Menggabungkan:
     *  - Cek token expired sebelum request
     *  - Eksekusi block API call (suspend lambda)
     *  - Cek response dari server
     *  - Penanganan IOException (network error)
     *  - Penanganan HttpException (HTTP error)
     *  - Penanganan Exception umum
     *
     * @param block Fungsi suspend yang memanggil API dan mengembalikan ApiResponse<T>
     * @return Result<T> — Success atau Error
     */
    private suspend fun <T> safeApiCall(
        block: suspend () -> ApiResponse<T>
    ): Result<T> = withContext(Dispatchers.IO) {
        try {
            // Cek apakah token masih valid sebelum melakukan request
            if (SecureStorage.isTokenExpired(context)) {
                return@withContext Result.Error(
                    "Sesi telah berakhir, silakan login ulang", 401
                )
            }

            // Eksekusi block API call
            val response = block()

            // Cek response dari server
            if (response.success && response.data != null) {
                Result.Success(response.data)
            } else {
                Result.Error(response.message.ifEmpty { "Terjadi kesalahan" })
            }

        } catch (e: IOException) {
            // Error koneksi: tidak ada internet, timeout, server tidak bisa dijangkau
            Result.Error("Tidak ada koneksi internet. Periksa koneksi Anda.")

        } catch (e: HttpException) {
            // Error HTTP dari server
            val errorMessage = when (e.code()) {
                401  -> "Sesi habis, silakan login ulang"
                404  -> "Data tidak ditemukan"
                409  -> "Email sudah terdaftar"
                else -> "HTTP Error: ${e.code()}"
            }
            Result.Error(errorMessage, e.code())

        } catch (e: Exception) {
            // Error tak terduga
            Result.Error(e.message ?: "Terjadi kesalahan")
        }
    }

    // ============================================================
    // READ: Ambil daftar karyawan
    // ============================================================

    /**
     * Mendapatkan semua karyawan dengan fitur pencarian dan filter departemen.
     *
     * @param search     Keyword pencarian (nama atau jabatan). Default: "" (semua)
     * @param department Filter departemen. Default: "" (semua departemen)
     * @return Result<List<Employee>>
     */
    suspend fun getAllEmployees(
        search:     String = "",
        department: String = ""
    ): Result<List<Employee>> = safeApiCall {
        val apiService = RetrofitClient.getInstance(context)
        apiService.getEmployees(search, department)
    }

    // ============================================================
    // READ: Ambil detail satu karyawan
    // ============================================================

    /**
     * Mendapatkan detail satu karyawan berdasarkan ID.
     *
     * @param id ID karyawan yang ingin dilihat
     * @return Result<Employee>
     */
    suspend fun getEmployeeById(id: Int): Result<Employee> = safeApiCall {
        val apiService = RetrofitClient.getInstance(context)
        apiService.getEmployee(id)
    }

    // ============================================================
    // CREATE: Tambah karyawan baru
    // ============================================================

    /**
     * Menambahkan karyawan baru ke database.
     *
     * Response dari server berisi Map {"id": <id_baru>}
     * yang dikonversi menjadi Result<Map<String, Int>>.
     *
     * @param employee Data karyawan baru (id tidak perlu diisi, akan auto-increment)
     * @return Result<Map<String, Int>> — berisi ID karyawan yang baru dibuat
     */
    suspend fun createEmployee(employee: Employee): Result<Map<String, Int>> = safeApiCall {
        val apiService = RetrofitClient.getInstance(context)
        apiService.createEmployee(employee)
    }

    // ============================================================
    // UPDATE: Perbarui data karyawan
    // ============================================================

    /**
     * Mengupdate data karyawan yang sudah ada.
     *
     * @param id       ID karyawan yang akan diupdate
     * @param employee Data karyawan baru yang menggantikan data lama
     * @return Result<Unit> — hanya indikator sukses/gagal
     */
    suspend fun updateEmployee(id: Int, employee: Employee): Result<Unit> = safeApiCall {
        val apiService = RetrofitClient.getInstance(context)
        apiService.updateEmployee(id, employee)
    }

    // ============================================================
    // DELETE: Hapus karyawan (soft delete)
    // ============================================================

    /**
     * Menghapus karyawan dari tampilan (soft delete: is_active = 0).
     * Data tidak benar-benar dihapus dari database.
     *
     * @param id ID karyawan yang akan dihapus
     * @return Result<Unit> — hanya indikator sukses/gagal
     */
    suspend fun deleteEmployee(id: Int): Result<Unit> = safeApiCall {
        val apiService = RetrofitClient.getInstance(context)
        apiService.deleteEmployee(id)
    }
}
