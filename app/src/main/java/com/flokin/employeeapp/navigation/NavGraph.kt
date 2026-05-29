package com.flokin.employeeapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.flokin.employeeapp.ui.*
import com.flokin.employeeapp.util.SecureStorage
import com.flokin.employeeapp.viewmodel.AuthViewModel
import com.flokin.employeeapp.viewmodel.EmployeeViewModel

/**
 * Objek yang berisi semua nama route navigasi.
 * Menggunakan konstanta agar tidak ada typo antar screen.
 */
object Routes {
    const val LOGIN           = "login"
    const val EMPLOYEE_LIST   = "employee_list"
    const val ADD_EMPLOYEE    = "add_employee"
    const val DETAIL_EMPLOYEE = "employee_detail/{empId}"
    const val EDIT_EMPLOYEE   = "employee_edit/{empId}"

    // Helper function untuk membuat route dengan parameter
    fun detailRoute(id: Int) = "employee_detail/$id"
    fun editRoute(id: Int)   = "employee_edit/$id"
}

/**
 * Graph navigasi utama aplikasi.
 * Menentukan screen mana yang ditampilkan berdasarkan state login.
 *
 * Alur navigasi:
 *   Jika sudah login → langsung ke EmployeeList
 *   Jika belum login → ke Login screen
 */
@Composable
fun AppNavGraph() {
    val context          = LocalContext.current
    val navController    = rememberNavController()

    // ViewModel dibuat di sini agar di-share antar screen
    val authViewModel:     AuthViewModel     = viewModel()
    val employeeViewModel: EmployeeViewModel = viewModel()

    // Tentukan start destination berdasarkan status login
    val isLoggedIn       = SecureStorage.isLoggedIn(context) && !SecureStorage.isTokenExpired(context)
    val startDestination = if (isLoggedIn) Routes.EMPLOYEE_LIST else Routes.LOGIN

    NavHost(
        navController    = navController,
        startDestination = startDestination
    ) {
        // ── SCREEN: Login ───────────────────────────────────────
        composable(Routes.LOGIN) {
            LoginScreen(
                authViewModel  = authViewModel,
                onLoginSuccess = {
                    // Setelah login sukses: navigasi ke list dan hapus history login
                    navController.navigate(Routes.EMPLOYEE_LIST) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        // ── SCREEN: Daftar Karyawan ─────────────────────────────
        composable(Routes.EMPLOYEE_LIST) {
            EmployeeListScreen(
                employeeViewModel = employeeViewModel,
                onAddClick        = {
                    navController.navigate(Routes.ADD_EMPLOYEE)
                },
                onDetailClick = { empId ->
                    navController.navigate(Routes.detailRoute(empId))
                },
                onLogout = {
                    authViewModel.logout {
                        // Setelah logout: navigasi ke login dan hapus semua history
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        // ── SCREEN: Tambah Karyawan ─────────────────────────────
        composable(Routes.ADD_EMPLOYEE) {
            AddEditScreen(
                employeeViewModel = employeeViewModel,
                employeeId        = null, // null = mode tambah
                onBack            = {
                    navController.popBackStack()
                }
            )
        }

        // ── SCREEN: Detail Karyawan ─────────────────────────────
        composable(
            route     = Routes.DETAIL_EMPLOYEE,
            arguments = listOf(navArgument("empId") { type = NavType.IntType })
        ) { backStackEntry ->
            val empId = backStackEntry.arguments?.getInt("empId") ?: 0
            DetailScreen(
                employeeViewModel = employeeViewModel,
                employeeId        = empId,
                onBack            = {
                    navController.popBackStack()
                },
                onEdit = {
                    navController.navigate(Routes.editRoute(empId))
                },
                onDeleted = {
                    navController.popBackStack() // Kembali ke list setelah hapus
                }
            )
        }

        // ── SCREEN: Edit Karyawan ───────────────────────────────
        composable(
            route     = Routes.EDIT_EMPLOYEE,
            arguments = listOf(navArgument("empId") { type = NavType.IntType })
        ) { backStackEntry ->
            val empId = backStackEntry.arguments?.getInt("empId") ?: 0
            AddEditScreen(
                employeeViewModel = employeeViewModel,
                employeeId        = empId, // ada nilai = mode edit
                onBack            = {
                    navController.popBackStack()
                }
            )
        }
    }
}
