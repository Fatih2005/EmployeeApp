package com.flokin.employeeapp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.flokin.employeeapp.repository.AuthRepository
import com.flokin.employeeapp.util.Result
import com.flokin.employeeapp.util.SecureStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ============================================================
 * FILE: viewmodel/AuthViewModel.kt
 * FUNGSI: Mengelola state autentikasi (login & logout)
 *
 * Menggunakan AndroidViewModel (bukan ViewModel biasa) karena
 * membutuhkan Application context untuk mengakses SecureStorage.
 *
 * StateFlow digunakan agar UI (Compose) bisa mengamati
 * perubahan state secara reaktif dengan collectAsState().
 *
 * Lifecycle-aware: viewModelScope otomatis dibatalkan
 * saat ViewModel di-destroy (layar ditutup/dirotasi).
 * ============================================================
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    // Repository untuk operasi autentikasi
    private val authRepository = AuthRepository(getApplication())

    // ── STATE: Hasil operasi login ────────────────────────────
    // null  = belum ada operasi
    // Loading = sedang login
    // Success = login berhasil (berisi nama user)
    // Error   = login gagal (berisi pesan error)
    private val _loginState = MutableStateFlow<Result<String>?>(null)
    val loginState: StateFlow<Result<String>?> = _loginState.asStateFlow()

    // ============================================================
    // CEK STATUS LOGIN
    // ============================================================

    /**
     * Mengecek apakah user sudah login dengan token yang masih valid.
     * Dipanggil oleh NavGraph untuk menentukan screen awal.
     *
     * @return true jika token ada dan belum expired
     */
    fun isLoggedIn(): Boolean {
        return SecureStorage.isLoggedIn(getApplication())
    }

    // ============================================================
    // LOGIN
    // ============================================================

    /**
     * Melakukan proses login.
     * Menjalankan request di background thread (Dispatchers.IO via Repository).
     *
     * Alur state:
     *   null → Loading → Success(nama) atau Error(pesan)
     *
     * UI mengamati loginState dan bereaksi:
     *   Loading → tampilkan CircularProgressIndicator
     *   Success → navigasi ke EmployeeListScreen
     *   Error   → tampilkan Snackbar dengan pesan error
     *
     * @param email    Email user yang diinput
     * @param password Password user yang diinput
     */
    fun login(email: String, password: String) {
        viewModelScope.launch {
            // Set state ke Loading sebelum mulai proses login
            _loginState.value = Result.Loading

            // Panggil repository dan simpan hasilnya ke state
            val result = authRepository.login(email, password)
            _loginState.value = result
        }
    }

    // ============================================================
    // LOGOUT
    // ============================================================

    /**
     * Melakukan proses logout.
     *
     * @param onComplete Callback yang dipanggil setelah logout selesai.
     *                   NavGraph menggunakan ini untuk navigasi ke Login screen.
     */
    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            // Reset state login agar screen Login tampil fresh
            _loginState.value = null
            // Panggil callback untuk navigasi
            onComplete()
        }
    }

    // ============================================================
    // RESET STATE
    // ============================================================

    /**
     * Reset state login ke null.
     * Dipanggil setelah Snackbar error ditampilkan agar
     * error tidak muncul lagi saat rekomposisi.
     */
    fun resetLoginState() {
        _loginState.value = null
    }
}
