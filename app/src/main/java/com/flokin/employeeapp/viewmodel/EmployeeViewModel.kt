package com.flokin.employeeapp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.flokin.employeeapp.model.Employee
import com.flokin.employeeapp.repository.EmployeeRepository
import com.flokin.employeeapp.util.Result
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ============================================================
 * FILE: viewmodel/EmployeeViewModel.kt
 * FUNGSI: Mengelola state semua operasi CRUD karyawan
 *
 * State yang dikelola:
 *  - employeesState  → daftar karyawan (Loading/Success/Error)
 *  - detailState     → detail satu karyawan
 *  - operationState  → hasil Create/Update/Delete
 *  - lastActionName  → nama karyawan untuk pesan Snackbar
 *
 * Fitur khusus:
 *  - searchWithDebounce() → menunda pencarian 500ms setelah
 *    user berhenti mengetik (hemat API call)
 * ============================================================
 */
class EmployeeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = EmployeeRepository(getApplication())

    // ── STATE: Daftar karyawan (default Loading) ──────────────
    private val _employeesState =
        MutableStateFlow<Result<List<Employee>>>(Result.Loading)
    val employeesState: StateFlow<Result<List<Employee>>> =
        _employeesState.asStateFlow()

    // ── STATE: Detail satu karyawan (null = belum ada operasi) ─
    private val _detailState =
        MutableStateFlow<Result<Employee>?>(null)
    val detailState: StateFlow<Result<Employee>?> =
        _detailState.asStateFlow()

    // ── STATE: Hasil operasi Create/Update/Delete ─────────────
    private val _operationState =
        MutableStateFlow<Result<Unit>?>(null)
    val operationState: StateFlow<Result<Unit>?> =
        _operationState.asStateFlow()

    // ── Job debounce untuk pencarian ──────────────────────────
    // Disimpan agar bisa dibatalkan jika user mengetik lagi
    private var searchJob: Job? = null

    // ── Nama karyawan terakhir untuk pesan Snackbar ───────────
    private val _lastActionName = MutableStateFlow("")
    val lastActionName: StateFlow<String> = _lastActionName.asStateFlow()

    // ── Inisialisasi: ambil semua karyawan saat ViewModel dibuat
    init {
        getAllEmployees()
    }

    // ============================================================
    // READ: Ambil semua karyawan
    // ============================================================

    /**
     * Mengambil semua karyawan dari server dengan filter opsional.
     *
     * @param search     Keyword pencarian (default: tampilkan semua)
     * @param department Filter departemen (default: semua departemen)
     */
    fun getAllEmployees(search: String = "", department: String = "") {
        viewModelScope.launch {
            _employeesState.value = Result.Loading
            val result = repository.getAllEmployees(search, department)
            _employeesState.value = result
        }
    }

    // ============================================================
    // SEARCH dengan DEBOUNCE
    // ============================================================

    /**
     * Pencarian karyawan dengan debounce 500ms.
     *
     * Debounce mencegah request API dikirim setiap kali user
     * mengetik satu huruf. Request hanya dikirim setelah user
     * berhenti mengetik selama 500ms.
     *
     * Contoh: user mengetik "budi santoso"
     *   - Tanpa debounce : 12 request API (1 per karakter)
     *   - Dengan debounce: 1 request API (setelah selesai mengetik)
     *
     * @param query Keyword pencarian yang diketik user
     */
    fun searchWithDebounce(query: String) {
        // Batalkan job pencarian sebelumnya jika masih berjalan
        searchJob?.cancel()

        // Mulai job pencarian baru dengan delay 500ms
        searchJob = viewModelScope.launch {
            delay(500L) // Tunggu 500ms setelah user berhenti mengetik
            getAllEmployees(query)
        }
    }

    // ============================================================
    // READ: Ambil detail satu karyawan
    // ============================================================

    /**
     * Mengambil detail satu karyawan berdasarkan ID.
     * Dipanggil saat user membuka DetailScreen atau AddEditScreen (mode edit).
     *
     * @param id ID karyawan yang akan ditampilkan
     */
    fun getEmployeeById(id: Int) {
        viewModelScope.launch {
            _detailState.value = Result.Loading
            val result = repository.getEmployeeById(id)
            _detailState.value = result
        }
    }

    // ============================================================
    // CREATE: Tambah karyawan baru
    // ============================================================

    /**
     * Menambahkan karyawan baru ke database.
     * Setelah berhasil, refresh daftar karyawan otomatis.
     *
     * @param employee  Data karyawan baru
     * @param onSuccess Callback dipanggil saat berhasil (untuk navigasi kembali)
     */
    fun createEmployee(employee: Employee, onSuccess: () -> Unit) {
        viewModelScope.launch {
            // Simpan nama untuk pesan Snackbar
            _lastActionName.value = employee.name

            _operationState.value = Result.Loading

            // Simpan hasil sementara dari repository
            val result = repository.createEmployee(employee)

            // Konversi Result<Map<String,Int>> → Result<Unit>
            val transformedResult: Result<Unit> = when (result) {
                is Result.Success -> Result.Success(Unit)
                is Result.Error   -> Result.Error(result.message)
                is Result.Loading -> Result.Loading
            }

            if (transformedResult is Result.Success) {
                // Refresh daftar karyawan setelah create berhasil
                getAllEmployees()
                onSuccess()
            }

            _operationState.value = transformedResult
        }
    }

    // ============================================================
    // UPDATE: Perbarui data karyawan
    // ============================================================

    /**
     * Mengupdate data karyawan yang sudah ada.
     * Setelah berhasil, refresh daftar karyawan otomatis.
     *
     * @param id        ID karyawan yang akan diupdate
     * @param employee  Data karyawan yang baru
     * @param onSuccess Callback dipanggil saat berhasil (untuk navigasi kembali)
     */
    fun updateEmployee(id: Int, employee: Employee, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _lastActionName.value = employee.name

            _operationState.value = Result.Loading
            val result = repository.updateEmployee(id, employee)

            if (result is Result.Success) {
                // Refresh daftar karyawan setelah update berhasil
                getAllEmployees()
                onSuccess()
            }

            _operationState.value = result
        }
    }

    // ============================================================
    // DELETE: Hapus karyawan
    // ============================================================

    /**
     * Menghapus karyawan dari sistem (soft delete).
     * Setelah berhasil, refresh daftar karyawan otomatis.
     *
     * @param id ID karyawan yang akan dihapus
     */
    fun deleteEmployee(id: Int) {
        viewModelScope.launch {
            _operationState.value = Result.Loading
            val result = repository.deleteEmployee(id)

            if (result is Result.Success) {
                // Refresh daftar karyawan setelah delete berhasil
                getAllEmployees()
            }

            _operationState.value = result
        }
    }

    // ============================================================
    // RESET STATE
    // ============================================================

    /**
     * Reset state operasi (Create/Update/Delete) ke null.
     * Dipanggil setelah Snackbar ditampilkan agar tidak muncul lagi.
     */
    fun resetOperationState() {
        _operationState.value = null
    }

    /**
     * Reset state detail ke null.
     * Dipanggil saat keluar dari DetailScreen atau AddEditScreen.
     */
    fun resetDetailState() {
        _detailState.value = null
    }
}
