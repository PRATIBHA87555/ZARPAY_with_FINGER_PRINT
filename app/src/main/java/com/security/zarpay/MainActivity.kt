package com.security.zarpay

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.security.zarpay.ui.components.BottomNavBar
import com.security.zarpay.ui.screen.HistoryScreen
import com.security.zarpay.ui.screen.HomeScreen
import com.security.zarpay.ui.screen.LoginScreen
import com.security.zarpay.ui.screen.PayScreen
import com.security.zarpay.ui.screen.ProfileScreen
import com.security.zarpay.ui.screen.SignupScreen
import com.security.zarpay.ui.theme.ZarPayTheme
import com.security.zarpay.ui.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ZarPayTheme {
                // Fingerprint check hone tak lock screen dikhega, uske baad hi app khulega
                var isAuthenticated by remember { mutableStateOf(false) }

                if (isAuthenticated) {
                    ZarPayApp()
                } else {
                    FingerprintLockScreen(
                        activity = this,
                        onAuthSuccess = { isAuthenticated = true }
                    )
                }
            }
        }
    }

    @Composable
    fun ZarPayApp() {
        val navController = rememberNavController()
        val currentBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = currentBackStackEntry?.destination?.route ?: "home"

        val authViewModel: AuthViewModel = viewModel()
        val startDestination = if (authViewModel.getCurrentUserId() != null) "home" else "login"

        // Bottom bar sirf in screens pe dikhana hai
        val showBottomBar = currentRoute !in listOf("login", "signup")
        Scaffold(
            bottomBar = {
                BottomNavBar(
                    selectedRoute = currentRoute,
                    onNavigate = { title ->
                        val route = title.trim().lowercase()
                        navController.navigate(route) {
                            launchSingleTop = true
                            restoreState = true
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(route = "login") {
                    LoginScreen(
                        onLoginSuccess = {
                            navController.navigate("home") {
                                popUpTo("login") { inclusive = true }
                            }
                        },
                        onNavigateToSignup = { navController.navigate("signup") }
                    )
                }
                composable(route = "signup") {
                    SignupScreen(
                        onSignupSuccess = {
                            navController.navigate("home") {
                                popUpTo("signup") { inclusive = true }
                            }
                        },
                        onNavigateToLogin = { navController.navigate("login") }
                    )
                }
                composable(route = "home") {
                    HomeScreen(onNavigate = { route -> navController.navigate(route) })
                }
                composable(route = "pay") {
                    PayScreen(
                        onContactSelected = { },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(route = "history") {
                    HistoryScreen(onBack = { navController.popBackStack() })
                }
                composable(route = "profile") {
                    ProfileScreen(
                        userName = "Fariyal Fatima",
                        onLogout = {
                            FirebaseAuth.getInstance().signOut()
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FingerprintLockScreen(
    activity: ComponentActivity,
    onAuthSuccess: () -> Unit
) {
    var statusMessage by remember { mutableStateOf("Unlock ZarPay to continue") }

    fun launchBiometricPrompt() {
        val biometricManager = BiometricManager.from(activity)
        val canAuthenticate = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )

        if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) {
            // Device me fingerprint set up nahi hai ya hardware nahi hai
            // Is case me user ko aage jaane do (ya yahan chaho to error dikha ke ruk sakte ho)
            statusMessage = "Fingerprint not set up on this device"
            onAuthSuccess()
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    super.onAuthenticationSucceeded(result)
                    onAuthSuccess()
                }

                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence
                ) {
                    super.onAuthenticationError(errorCode, errString)
                    statusMessage = "Authentication error: $errString"
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    statusMessage = "Fingerprint not recognized, try again"
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("ZarPay")
            .setSubtitle("Verify your fingerprint to continue")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    // Screen khulte hi automatically prompt trigger ho jaye
    remember {
        launchBiometricPrompt()
        true
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.Fingerprint,
            contentDescription = "Fingerprint",
            modifier = Modifier.size(80.dp)
        )
        Text(
            text = statusMessage,
            modifier = Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.bodyLarge
        )
        Button(
            onClick = { launchBiometricPrompt() },
            modifier = Modifier.padding(top = 24.dp)
        ) {
            Text("Try Again")
        }
    }
}