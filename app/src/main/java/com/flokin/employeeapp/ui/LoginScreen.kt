package com.flokin.employeeapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flokin.employeeapp.ui.theme.EmployeeAppTheme
import com.flokin.employeeapp.util.Result
import com.flokin.employeeapp.viewmodel.AuthViewModel
import java.util.regex.Pattern

/**
 * Screen Login: tempat user memasukkan email dan password
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    authViewModel: AuthViewModel = viewModel(),
    onLoginSuccess: () -> Unit
) {
    // ── State input form ────────────────────────────────────────
    var email         by remember { mutableStateOf("") }
    var password      by remember { mutableStateOf("") }
    var showPassword  by remember { mutableStateOf(false) }

    // ── State error validasi lokal ──────────────────────────────
    var emailError    by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    // ── Ambil state login dari ViewModel ───────────────────────
    val loginState by authViewModel.loginState.collectAsState()

    // ── Snackbar untuk pesan error dari server ─────────────────
    val snackbarHostState = remember { SnackbarHostState() }
    val context           = LocalContext.current

    // ── Efek: handle perubahan state login ─────────────────────
    LaunchedEffect(loginState) {
        when (val state = loginState) {
            is Result.Success -> {
                // Login sukses → panggil callback untuk navigasi
                onLoginSuccess()
            }
            is Result.Error -> {
                // Login gagal → tampilkan pesan error di Snackbar
                snackbarHostState.showSnackbar(state.message)
                authViewModel.resetLoginState()
            }
            else -> { /* Loading atau null, tidak perlu aksi */ }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 32.dp),
            verticalArrangement   = Arrangement.Center,
            horizontalAlignment   = Alignment.CenterHorizontally
        ) {
            // ── Judul Aplikasi ──────────────────────────────────
            Text(
                text  = "Employee App",
                style = MaterialTheme.typography.headlineLarge
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text  = "Silakan login untuk melanjutkan",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(48.dp))

            // ── Field Input Email ───────────────────────────────
            OutlinedTextField(
                value         = email,
                onValueChange = {
                    email = it
                    // Validasi real-time: cek format email
                    emailError = if (it.isNotBlank() && !Patterns.EMAIL_ADDRESS.pattern().toRegex().matches(it))
                        "Format email tidak valid" else null
                },
                label            = { Text("Email") },
                isError          = emailError != null,
                supportingText   = {
                    if (emailError != null) {
                        Text(emailError!!, color = MaterialTheme.colorScheme.error)
                    }
                },
                keyboardOptions  = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine       = true,
                modifier         = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // ── Field Input Password ────────────────────────────
            OutlinedTextField(
                value         = password,
                onValueChange = {
                    password = it
                    // Validasi real-time: password minimal 6 karakter
                    passwordError = if (it.isNotBlank() && it.length < 6)
                        "Password minimal 6 karakter" else null
                },
                label               = { Text("Password") },
                isError             = passwordError != null,
                supportingText      = {
                    if (passwordError != null) {
                        Text(passwordError!!, color = MaterialTheme.colorScheme.error)
                    }
                },
                visualTransformation = if (showPassword)
                    VisualTransformation.None
                else
                    PasswordVisualTransformation(),
                trailingIcon = {
                    TextButton(onClick = { showPassword = !showPassword }) {
                        Text(if (showPassword) "Sembunyikan" else "Tampilkan")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine      = true,
                modifier        = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ── Tombol Login ────────────────────────────────────
            val isLoading    = loginState is Result.Loading
            val isFormValid  = emailError == null && passwordError == null &&
                    email.isNotBlank() && password.isNotBlank()

            Button(
                onClick = {
                    authViewModel.login(email.trim(), password)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = !isLoading && isFormValid
            ) {
                if (isLoading) {
                    // Tampilkan progress indicator saat loading
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color    = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Masuk")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Info Demo (membantu saat praktikum) ────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors   = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "Info Demo", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text  = "Email: admin@company.id\nPassword: password",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

// ── Preview ─────────────────────────────────────────────────────
@Preview(showBackground = true, showSystemUi = true)
@Composable
fun LoginScreenPreview() {
    EmployeeAppTheme {
        LoginScreen(onLoginSuccess = {})
    }
}

// ── Patterns untuk validasi email ───────────────────────────────
private object Patterns {
    val EMAIL_ADDRESS: Pattern =
        Pattern.compile(
            "[a-zA-Z0-9\\+\\.\\_\\%\\-\\+]{1,256}" +
                    "\\@" +
                    "[a-zA-Z0-9][a-zA-Z0-9\\-]{0,64}" +
                    "(" + "\\." + "[a-zA-Z0-9][a-zA-Z0-9\\-]{0,25}" + ")+"
        )
}