package com.flokin.employeeapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flokin.employeeapp.model.Employee
import com.flokin.employeeapp.ui.theme.EmployeeAppTheme
import com.flokin.employeeapp.util.Result
import com.flokin.employeeapp.viewmodel.EmployeeViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Screen untuk menambah karyawan baru atau mengedit karyawan yang sudah ada.
 *
 * Mode tambah : employeeId = null
 * Mode edit   : employeeId = ID karyawan yang akan diedit
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    employeeViewModel: EmployeeViewModel = viewModel(),
    employeeId: Int?   = null,   // null = mode tambah, ada nilai = mode edit
    onBack: () -> Unit
) {
    val isEditMode = employeeId != null

    // ── State dari ViewModel ────────────────────────────────────
    val detailState     by employeeViewModel.detailState.collectAsState()
    val operationState  by employeeViewModel.operationState.collectAsState()
    val lastActionName  by employeeViewModel.lastActionName.collectAsState()

    // ── State input form ────────────────────────────────────────
    var name       by rememberSaveable { mutableStateOf("") }
    var email      by rememberSaveable { mutableStateOf("") }
    var phone      by rememberSaveable { mutableStateOf("") }
    var position   by rememberSaveable { mutableStateOf("") }
    var department by rememberSaveable { mutableStateOf("") }
    var salary     by rememberSaveable { mutableStateOf("") }
    var joinDate   by rememberSaveable { mutableStateOf("") }

    // ── State error validasi ────────────────────────────────────
    var nameError     by remember { mutableStateOf<String?>(null) }
    var emailError    by remember { mutableStateOf<String?>(null) }
    var phoneError    by remember { mutableStateOf<String?>(null) }
    var positionError by remember { mutableStateOf<String?>(null) }
    var salaryError   by remember { mutableStateOf<String?>(null) }
    var dateError     by remember { mutableStateOf<String?>(null) }

    val snackbarHostState    = remember { SnackbarHostState() }
    var isFormInitialized    by rememberSaveable { mutableStateOf(false) }

    // ── Jika mode edit: ambil data dari API ─────────────────────
    LaunchedEffect(employeeId) {
        if (isEditMode && employeeId != null) {
            employeeViewModel.getEmployeeById(employeeId)
        }
    }

    // ── Jika data detail sudah didapat, isi form ─────────────────
    LaunchedEffect(detailState) {
        // PERBAIKAN: Gunakan variabel lokal agar Smart Cast Kotlin bekerja
        val state = detailState
        if (state is Result.Success && !isFormInitialized) {
            val emp = state.data
            name       = emp.name
            email      = emp.email
            phone      = emp.phone
            position   = emp.position
            department = emp.department
            salary     = emp.salary.toLong().toString()
            joinDate   = emp.joinDate
            isFormInitialized = true
        }
    }

    // ── Handle hasil operasi simpan ─────────────────────────────
    LaunchedEffect(operationState) {
        when (val state = operationState) {
            is Result.Success -> {
                val message = if (isEditMode)
                    "Data $lastActionName berhasil diperbarui"
                else
                    "$lastActionName berhasil ditambahkan"
                snackbarHostState.showSnackbar(message)
                employeeViewModel.resetOperationState()
                onBack() // Kembali ke list setelah sukses
            }
            is Result.Error -> {
                snackbarHostState.showSnackbar(state.message)
                employeeViewModel.resetOperationState()
            }
            else -> {}
        }
    }

    // ── Fungsi validasi semua field ─────────────────────────────
    fun validateAll(): Boolean {
        nameError     = validateName(name)
        emailError    = validateEmail(email)
        phoneError    = validatePhone(phone)
        positionError = validatePosition(position)
        salaryError   = validateSalary(salary)
        dateError     = validateJoinDate(joinDate)

        return listOf(nameError, emailError, phoneError, positionError, salaryError, dateError)
            .all { it == null }
    }

    val isLoading = operationState is Result.Loading
    val hasErrors = listOf(nameError, emailError, phoneError, positionError).any { it != null }

    Scaffold(
        topBar = {
            TopAppBar(
                title           = { Text(if (isEditMode) "Edit Karyawan" else "Tambah Karyawan") },
                navigationIcon  = {
                    IconButton(onClick = {
                        employeeViewModel.resetDetailState()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor        = MaterialTheme.colorScheme.primary,
                    titleContentColor     = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->

        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // ── Field: Nama Lengkap ──────────────────────────
                ValidatedTextField(
                    value         = name,
                    onValueChange = { name = it; nameError = validateName(it) },
                    label         = "Nama Lengkap *",
                    error         = nameError
                )

                // ── Field: Email ─────────────────────────────────
                ValidatedTextField(
                    value         = email,
                    onValueChange = { email = it; emailError = validateEmail(it) },
                    label         = "Email *",
                    error         = emailError,
                    keyboardType  = KeyboardType.Email
                )

                // ── Field: Nomor HP ──────────────────────────────
                ValidatedTextField(
                    value         = phone,
                    onValueChange = { phone = it; phoneError = validatePhone(it) },
                    label         = "Nomor HP",
                    error         = phoneError,
                    keyboardType  = KeyboardType.Phone
                )

                // ── Field: Jabatan ───────────────────────────────
                ValidatedTextField(
                    value         = position,
                    onValueChange = { position = it; positionError = validatePosition(it) },
                    label         = "Jabatan *",
                    error         = positionError
                )

                // ── Field: Departemen ────────────────────────────
                ValidatedTextField(
                    value         = department,
                    onValueChange = { department = it },
                    label         = "Departemen",
                    error         = null
                )

                // ── Field: Gaji ──────────────────────────────────
                ValidatedTextField(
                    value         = salary,
                    onValueChange = { salary = it; salaryError = validateSalary(it) },
                    label         = "Gaji (Rp)",
                    error         = salaryError,
                    keyboardType  = KeyboardType.Number
                )

                // ── Field: Tanggal Bergabung ─────────────────────
                ValidatedTextField(
                    value         = joinDate,
                    onValueChange = { joinDate = it; dateError = validateJoinDate(it) },
                    label         = "Tanggal Bergabung (YYYY-MM-DD)",
                    error         = dateError
                )

                Spacer(modifier = Modifier.height(24.dp))

                // ── Tombol Simpan ────────────────────────────────
                Button(
                    onClick = {
                        if (validateAll()) {
                            val employee = Employee(
                                name       = name.trim(),
                                email      = email.trim(),
                                phone      = phone.trim(),
                                position   = position.trim(),
                                department = department.trim(),
                                salary     = salary.toDoubleOrNull() ?: 0.0,
                                joinDate   = joinDate.trim().ifEmpty {
                                    LocalDate.now().toString()
                                }
                            )
                            if (isEditMode && employeeId != null) {
                                employeeViewModel.updateEmployee(employeeId, employee) { onBack() }
                            } else {
                                employeeViewModel.createEmployee(employee) { onBack() }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    enabled  = !isLoading && !hasErrors
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color    = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(if (isEditMode) "Simpan Perubahan" else "Tambah Karyawan")
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }

            // ── Loading Overlay saat menyimpan ──────────────────
            if (isLoading) {
                Box(
                    modifier          = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f)),
                    contentAlignment  = Alignment.Center
                ) {
                    Card(
                        shape  = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier                = Modifier.padding(24.dp),
                            horizontalAlignment     = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Menyimpan data...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Composable: TextField dengan validasi ────────────────────────
@Composable
fun ValidatedTextField(
    value:         String,
    onValueChange: (String) -> Unit,
    label:         String,
    error:         String?,
    keyboardType:  KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value         = value,
        onValueChange = onValueChange,
        label         = { Text(label) },
        isError       = error != null,
        supportingText = {
            if (error != null) {
                Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine      = true,
        modifier        = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    )
}

// ── Fungsi-fungsi validasi ───────────────────────────────────────

fun validateName(value: String): String? {
    if (value.isBlank()) return "Nama tidak boleh kosong"
    if (value.trim().length < 3) return "Nama minimal 3 karakter"
    // Menggunakan Raw String (""") agar regex lebih rapi
    if (!value.matches(Regex("""^[a-zA-Z\s.'\-]+$"""))) return "Nama hanya boleh huruf, spasi, titik, apostrof"
    return null
}

fun validateEmail(value: String): String? {
    if (value.isBlank()) return "Email tidak boleh kosong"
    // Menggunakan Raw String (""")
    val emailRegex = Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")
    if (!emailRegex.matches(value)) return "Format email tidak valid (contoh: nama@domain.com)"
    return null
}

fun validatePhone(value: String): String? {
    if (value.isBlank()) return null  // Phone opsional
    val digits = value.replace(Regex("""[+\s-]"""), "")
    // Menggunakan Raw String (""")
    if (!digits.matches(Regex("""^(0|62)[0-9]+$"""))) return "Harus dimulai dengan 08 atau +62"

    // Memperbaiki perbandingan menggunakan range check (!in)
    if (digits.length !in 10..14) return "Nomor HP harus 10-14 digit"
    return null
}

fun validatePosition(value: String): String? {
    if (value.isBlank()) return "Jabatan tidak boleh kosong"
    if (value.trim().length < 2) return "Jabatan minimal 2 karakter"
    return null
}

fun validateSalary(value: String): String? {
    if (value.isBlank()) return null  // Salary opsional
    val number = value.toLongOrNull() ?: return "Gaji harus berupa angka"
    if (number < 0) return "Gaji tidak boleh negatif"
    if (number > 999_999_999) return "Melebihi batas maksimum (Rp 999.999.999)"
    return null
}

fun validateJoinDate(value: String): String? {
    if (value.isBlank()) return null  // Join date opsional
    return try {
        val date = LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE)
        if (date.isAfter(LocalDate.now())) "Tanggal bergabung tidak boleh masa depan"
        else null
    } catch (e: DateTimeParseException) {
        "Format harus YYYY-MM-DD (contoh: 2024-01-15)"
    }
}

// ── Preview ──────────────────────────────────────────────────────
@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AddEditScreenPreview() {
    EmployeeAppTheme {
        AddEditScreen(onBack = {})
    }
}
