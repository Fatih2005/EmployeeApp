package com.flokin.employeeapp.util

/**
 * ============================================================
 * FILE: util/Result.kt
 * FUNGSI: Sealed class untuk merepresentasikan hasil operasi
 *         asynchronous (network request, database, dll)
 *
 * Digunakan di ViewModel untuk mengirim state ke UI layer.
 *
 * Keuntungan sealed class dibanding boolean flag biasa:
 *  1. Type-safe  → compiler memastikan semua case ditangani
 *  2. Ekspresif  → setiap state membawa data yang relevan
 *  3. Bersih     → tidak perlu kombinasi isLoading + isError + data
 *
 * Contoh penggunaan di ViewModel:
 *   _state.value = Result.Loading
 *   _state.value = Result.Success(listOf(...))
 *   _state.value = Result.Error("Gagal memuat data")
 *
 * Contoh penggunaan di UI (Compose):
 *   when (val state = uiState) {
 *       is Result.Loading -> CircularProgressIndicator()
 *       is Result.Success -> EmployeeList(state.data)
 *       is Result.Error   -> ErrorView(state.message)
 *   }
 * ============================================================
 *
 * @param T Tipe data yang dibawa saat sukses
 */
sealed class Result<out T> {

    /**
     * State LOADING: operasi sedang berjalan di background.
     *
     * Menggunakan `object` (bukan data class) karena tidak
     * membawa data apapun — hanya sinyal bahwa sedang loading.
     *
     * UI: tampilkan CircularProgressIndicator, nonaktifkan tombol.
     */
    object Loading : Result<Nothing>()

    /**
     * State SUCCESS: operasi berhasil dan data tersedia.
     *
     * @param data Hasil operasi yang siap ditampilkan ke UI.
     *             Tipe T otomatis disesuaikan, contoh:
     *             - Result.Success(employees) → T = List<Employee>
     *             - Result.Success(employee)  → T = Employee
     *             - Result.Success(Unit)      → T = Unit (tidak ada data)
     */
    data class Success<T>(val data: T) : Result<T>()

    /**
     * State ERROR: operasi gagal dengan pesan error.
     *
     * Menggunakan `out Nothing` agar bisa digunakan di semua
     * StateFlow bertipe apapun tanpa casting.
     *
     * @param message Pesan error yang ditampilkan ke user via Snackbar.
     * @param code    HTTP status code (opsional) untuk handling khusus:
     *                401 → redirect ke Login
     *                404 → tampilkan "Data tidak ditemukan"
     *                409 → tampilkan "Email sudah terdaftar"
     */
    data class Error(val message: String, val code: Int = -1) : Result<Nothing>()
}
