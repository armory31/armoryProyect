package com.ruben.spotitube

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.datastore.preferences.core.edit
import com.ruben.spotitube.constants.InitialRestorePendingKey
import com.ruben.spotitube.utils.dataStore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.ruben.spotitube.sync.ArmoryAuthManager
import com.ruben.spotitube.sync.SyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ruben.spotitube.utils.SessionManager
import com.ruben.spotitube.utils.isInternetAvailable
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@AndroidEntryPoint
class LoginActivity : ComponentActivity() {

    private lateinit var session: SessionManager

    @Inject
    lateinit var armoryAuthManager: ArmoryAuthManager

    @Inject
    lateinit var syncManager: SyncManager

    @Inject
    lateinit var restoreCoordinator: com.ruben.spotitube.sync.RestoreCoordinator

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        session = SessionManager(this)

        // PASO 4: ARRANQUE FLASH. Prioridad absoluta al salto si ya hay sesión local.
        if (session.isLoggedIn()) {
            goToMain()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        lifecycleScope.launch {
            val auth = armoryAuthManager.getFirebaseAuth()
            
            setContent {
                ArmoryTheme {
                    var showBetaDialog by remember { mutableStateOf(false) }
                    var showRestoringDialog by remember { mutableStateOf(false) }
                    
                    if (showRestoringDialog) {
                        AlertDialog(
                            onDismissRequest = { },
                            title = { Text("📦 Recuperando tu biblioteca") },
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    CircularProgressIndicator(color = ArmoryColors.Gold1)
                                    Text("Descargando tus favoritos desde la nube...")
                                }
                            },
                            confirmButton = { },
                            properties = DialogProperties(
                                dismissOnBackPress = false,
                                dismissOnClickOutside = false
                            )
                        )
                    }

                    if (showBetaDialog) {
                        var secondsRemaining by remember { mutableIntStateOf(5) }
                        LaunchedEffect(Unit) {
                            while (secondsRemaining > 0) {
                                delay(1000.milliseconds)
                                secondsRemaining--
                            }
                        }

                        AlertDialog(
                            onDismissRequest = { },
                            title = {
                                Text(
                                    text = "💛 Colabora con ARMORY",
                                    fontWeight = FontWeight.Bold,
                                    color = ArmoryColors.Gold1
                                )
                            },
                            text = {
                                Text(
                                    text = "Si disfrutas de la app gratis y sin anuncios, ahora puedes colaborar con el proyecto directamente desde nuestra página web oficial. Cualquier aportación ayuda a mantener ARMORY activo y en constante mejora.",
                                    color = ArmoryColors.TextPrimary
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        try {
                                            val intent = Intent(
                                                Intent.ACTION_VIEW,
                                                "https://${BuildConfig.SHARE_HOST}".toUri()
                                            )
                                            startActivity(intent)
                                        } catch (_: Exception) { }
                                        showBetaDialog = false
                                        goToMain()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ArmoryColors.Gold2,
                                        contentColor = ArmoryColors.AbsoluteBlack
                                    )
                                ) {
                                    Text(
                                        text = "Ir ahora",
                                        fontWeight = FontWeight.Bold,
                                        color = ArmoryColors.AbsoluteBlack
                                    )
                                }
                            },
                            dismissButton = {
                                Button(
                                    onClick = {
                                        showBetaDialog = false
                                        goToMain()
                                    },
                                    enabled = secondsRemaining == 0,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ArmoryColors.Silver4,
                                        contentColor = ArmoryColors.Gold1,
                                        disabledContainerColor = ArmoryColors.Silver4.copy(alpha = 0.5f),
                                        disabledContentColor = ArmoryColors.Gold1.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Text(
                                        text = if (secondsRemaining > 0) "Ahora no (${secondsRemaining}s)" else "Ahora no",
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (secondsRemaining == 0) ArmoryColors.Gold1 else ArmoryColors.Gold1.copy(alpha = 0.4f)
                                    )
                                }
                            },
                            properties = DialogProperties(
                                dismissOnBackPress = false,
                                dismissOnClickOutside = false
                            )
                        )
                    }

                    com.ruben.spotitube.ui.screens.LoginScreen(
                        auth = auth,
                        onLoginSuccess = { email, user ->
                            lifecycleScope.launch {
                                dataStore.edit { it[InitialRestorePendingKey] = true }
                                armoryAuthManager.saveAccountInfo(email, user.uid)
                                session.saveSession(email, user.displayName ?: "Usuario", user.uid)

                                showRestoringDialog = true
                                if (isInternetAvailable(this@LoginActivity)) {
                                    restoreCoordinator.executeRestore(isInitialLogin = true, isManual = false).join()
                                } else {
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(this@LoginActivity, "Sin internet. La sincronización se hará al conectar.", Toast.LENGTH_LONG).show()
                                    }
                                }

                                showRestoringDialog = false
                                delay(500.milliseconds)
                                showBetaDialog = true
                            }
                        }
                    )
                }
            }
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
