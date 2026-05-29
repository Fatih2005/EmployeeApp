package com.flokin.employeeapp.network

import com.flokin.employeeapp.model.ApiResponse
import com.flokin.employeeapp.model.Employee
import com.flokin.employeeapp.model.LoginData
import com.flokin.employeeapp.model.LoginRequest
import retrofit2.http.*

/**
 * ============================================================
 * FILE: network/ApiService.kt
 * FUNGSI: Interface yang mendefinisikan semua endpoint API
 *
 * Retrofit akan secara otomatis mengimplementasikan interface
 * ini menjadi HTTP client yang siap pakai.
 *
 * Setiap function suspend karena dijalankan dengan Coroutines
 * agar tidak memblokir Main Thread (UI thread).
 * ============================================================
 */
interface ApiService {

    // ============================================================
    // AUTH ENDPOINTS
    // ============================================================

    /**
     * Login user dan mendapatkan Bearer Token.
     *
     * HTTP  : POST api/login.php
     * Header: X-API-KEY (otomatis via AuthInterceptor)
     * Body  : {"email": "...", "password": "..."}
     *
     * @param request Email dan password user
     * @return ApiResponse berisi LoginData (token, name, role, expires_at)
     */
    @POST("api/login.php")
    suspend fun login(
        @Body request: LoginRequest
    ): ApiResponse<LoginData>

    /**
     * Logout user dan menghapus token di server.
     *
     * HTTP  : POST api/logout.php
     * Header: X-API-KEY + Authorization: Bearer <token> (otomatis)
     */
    @POST("api/logout.php")
    suspend fun logout(): ApiResponse<Unit>

    // ============================================================
    // EMPLOYEE ENDPOINTS (CRUD)
    // ============================================================

    /**
     * Mendapatkan daftar semua karyawan dengan fitur search dan filter.
     *
     * HTTP  : GET api/employees.php
     * Header: X-API-KEY + Authorization: Bearer <token> (otomatis)
     *
     * Contoh URL yang dihasilkan:
     *   api/employees.php                          → semua karyawan
     *   api/employees.php?search=budi              → cari nama/jabatan
     *   api/employees.php?department=Engineering   → filter departemen
     *   api/employees.php?search=dev&department=IT → keduanya
     *
     * @param search     Keyword pencarian (nama, jabatan, departemen)
     * @param department Filter berdasarkan nama departemen
     * @return ApiResponse berisi List<Employee>
     */
    @GET("api/employees.php")
    suspend fun getEmployees(
        @Query("search")     search:     String = "",
        @Query("department") department: String = ""
    ): ApiResponse<List<Employee>>

    /**
     * Menambahkan karyawan baru ke database.
     *
     * HTTP  : POST api/employees.php
     * Header: X-API-KEY + Authorization: Bearer <token> (otomatis)
     * Body  : JSON object Employee
     *
     * @param employee Data karyawan baru yang akan disimpan
     * @return ApiResponse berisi Map {"id": <id_baru>}
     */
    @POST("api/employees.php")
    suspend fun createEmployee(
        @Body employee: Employee
    ): ApiResponse<Map<String, Int>>

    /**
     * Mendapatkan detail satu karyawan berdasarkan ID.
     *
     * HTTP  : GET api/employee.php?id=<id>
     * Header: X-API-KEY + Authorization: Bearer <token> (otomatis)
     *
     * @param id ID karyawan yang ingin dilihat detailnya
     * @return ApiResponse berisi Employee (satu objek)
     */
    @GET("api/employee.php")
    suspend fun getEmployee(
        @Query("id") id: Int
    ): ApiResponse<Employee>

    /**
     * Mengupdate data karyawan yang sudah ada.
     *
     * HTTP  : PUT api/employee.php?id=<id>
     * Header: X-API-KEY + Authorization: Bearer <token> (otomatis)
     * Body  : JSON object Employee dengan data baru
     *
     * @param id       ID karyawan yang akan diupdate
     * @param employee Data karyawan yang baru
     * @return ApiResponse<Unit> — hanya sukses/gagal, tanpa data
     */
    @PUT("api/employee.php")
    suspend fun updateEmployee(
        @Query("id") id: Int,
        @Body employee: Employee
    ): ApiResponse<Unit>

    /**
     * Menghapus karyawan dari sistem (soft delete).
     * Data tidak benar-benar dihapus, hanya is_active = 0.
     *
     * HTTP  : DELETE api/employee.php?id=<id>
     * Header: X-API-KEY + Authorization: Bearer <token> (otomatis)
     *
     * @param id ID karyawan yang akan dihapus
     * @return ApiResponse<Unit> — hanya sukses/gagal, tanpa data
     */
    @DELETE("api/employee.php")
    suspend fun deleteEmployee(
        @Query("id") id: Int
    ): ApiResponse<Unit>
}
