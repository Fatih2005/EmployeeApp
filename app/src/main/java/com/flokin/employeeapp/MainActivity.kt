package com.flokin.employeeapp

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import com.flokin.employeeapp.navigation.AppNavGraph
import com.flokin.employeeapp.ui.theme.EmployeeAppTheme
import com.flokin.employeeapp.util.SecurityUtils

/**
 * ============================================================
 * FILE: MainActivity.kt
 * FUNGSI: Entry point utama aplikasi
 *
 * Fitur keamanan yang diimplementasikan di sini:
 *  1. FLAG_SECURE → mencegah screenshot dan screen recording
 *     pada semua layar aplikasi (termasuk layar gaji sensitif)
 *  2. Root Detection → mendeteksi perangkat yang di-root
 *     dan menampilkan peringatan kepada user
 * ============================================================
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ── FITUR KEAMANAN 1: FLAG_SECURE ──────────────────────
        // Mencegah screenshot dan screen recording pada semua layar.
        // Data gaji karyawan termasuk informasi sensitif yang
        // harus dilindungi dari kebocoran via screenshot.
        //
        // Efek FLAG_SECURE:
        //  - Screenshot → diblokir sistem, muncul pesan "Can't take screenshot"
        //  - Screen recording → layar terlihat hitam saat direkam
        //  - Recent Apps → layar terlihat buram/hitam di multitasking
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        enableEdgeToEdge()

        setContent {
            EmployeeAppTheme {

                // ── FITUR KEAMANAN 2: ROOT DETECTION ───────────
                // Cek apakah perangkat sudah di-root
                val isRooted        = remember { SecurityUtils.isDeviceRooted() }
                var userAcknowledged by remember { mutableStateOf(!isRooted) }

                if (!userAcknowledged) {
                    // Tampilkan peringatan jika device di-root
                    AlertDialog(
                        // onDismissRequest kosong: dialog tidak bisa ditutup
                        // dengan klik di luar — user harus memilih tombol
                        onDismissRequest = {},
                        title = { Text("⚠️ Peringatan Keamanan") },
                        text  = {
                            Text(
                                "Device ini terdeteksi telah di-root atau dimodifikasi.\n\n" +
                                        "Keamanan data sensitif (termasuk data gaji karyawan) tidak " +
                                        "dapat dijamin.\n\n" +
                                        "Sangat disarankan untuk tidak menggunakan aplikasi ini di " +
                                        "device yang di-root."
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = { userAcknowledged = true }
                            ) {
                                Text(
                                    "Lanjutkan (Risiko Sendiri)",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        dismissButton = {
                            Button(
                                onClick = { finish() } // Tutup aplikasi
                            ) {
                                Text("Keluar dari Aplikasi")
                            }
                        }
                    )
                } else {
                    // Tampilkan aplikasi utama jika device aman
                    // atau user memilih untuk tetap lanjut
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color    = MaterialTheme.colorScheme.background
                    ) {
                        AppNavGraph()
                    }
                }
            }
        }
    }
}
