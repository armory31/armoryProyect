package com.ruben.spotitube.ui.screens

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.ruben.spotitube.ArmoryColors
import com.ruben.spotitube.R
import kotlinx.coroutines.launch

fun validarLogin(context: android.content.Context, email: String, pass: String, nombre: String = "ok"): Boolean {
    if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
        Toast.makeText(context, "Email no válido", Toast.LENGTH_SHORT).show()
        return false
    }
    if (pass.length < 6) {
        Toast.makeText(context, "Firebase exige al menos 6 caracteres", Toast.LENGTH_SHORT).show()
        return false
    }
    if (nombre.isEmpty()) {
        Toast.makeText(context, "Introduce tu nombre", Toast.LENGTH_SHORT).show()
        return false
    }
    return true
}

@Composable
fun LoginScreen(
    auth: FirebaseAuth,
    onLoginSuccess: (String, FirebaseUser) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var isRegisterMode by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    var showVerificationDialog by remember { mutableStateOf(false) }
    var showNotVerifiedDialog by remember { mutableStateOf(false) }
    var showResetPasswordDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    if (showResetPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showResetPasswordDialog = false },
            title = { Text(stringResource(R.string.reset_password_dialog_title)) },
            text = { Text(stringResource(R.string.reset_password_dialog_message)) },
            confirmButton = {
                TextButton(onClick = { showResetPasswordDialog = false }) {
                    Text(stringResource(R.string.ok_button))
                }
            }
        )
    }

    if (showVerificationDialog) {
        AlertDialog(
            onDismissRequest = { showVerificationDialog = false },
            title = { Text("✅ ¡Correo enviado!") },
            text = { Text("Hemos enviado un enlace de confirmación a:\n$email\n\nSi no lo recibes en unos minutos, revisa tu carpeta de CORREO NO DESEADO o SPAM.") },
            confirmButton = {
                TextButton(onClick = {
                    showVerificationDialog = false
                    isRegisterMode = false
                    password = ""
                }) {
                    Text("Vale, lo miraré")
                }
            }
        )
    }

    if (showNotVerifiedDialog) {
        AlertDialog(
            onDismissRequest = { showNotVerifiedDialog = false },
            title = { Text("✉️ Cuenta no verificada") },
            text = { Text("Para entrar en ARMORY primero debes confirmar tu correo.\n\nBusca el mensaje que te enviamos al registrarte (mira en SPAM si no lo ves).") },
            confirmButton = {
                TextButton(onClick = {
                    showNotVerifiedDialog = false
                    auth.signOut()
                }) {
                    Text("Entendido")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .verticalScroll(scrollState)
            .padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        Box(
            modifier = Modifier
                .width(48.dp)
                .height(2.dp)
                .background(ArmoryColors.Gold1)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "ARMORY",
            color = ArmoryColors.Gold1,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp
        )

        Spacer(modifier = Modifier.height(48.dp))

        if (isRegisterMode) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tu nombre", color = ArmoryColors.TextMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ArmoryColors.Gold1,
                    unfocusedBorderColor = ArmoryColors.SurfaceBorder,
                    focusedTextColor = ArmoryColors.TextPrimary,
                    unfocusedTextColor = ArmoryColors.TextPrimary
                ),
                shape = RoundedCornerShape(8.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("tu@email.com", color = ArmoryColors.TextMuted) },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ArmoryColors.Gold1,
                unfocusedBorderColor = ArmoryColors.SurfaceBorder,
                focusedTextColor = ArmoryColors.TextPrimary,
                unfocusedTextColor = ArmoryColors.TextPrimary
            ),
            shape = RoundedCornerShape(8.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña", color = ArmoryColors.TextMuted) },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(image, contentDescription = null, tint = ArmoryColors.Gold1)
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ArmoryColors.Gold1,
                unfocusedBorderColor = ArmoryColors.SurfaceBorder,
                focusedTextColor = ArmoryColors.TextPrimary,
                unfocusedTextColor = ArmoryColors.TextPrimary
            ),
            shape = RoundedCornerShape(8.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true
        )

        if (!isRegisterMode) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.forgot_password),
                color = Color(0xFF6B6B6B),
                fontSize = 13.sp,
                modifier = Modifier.clickable {
                    val cleanEmail = email.trim()
                    if (cleanEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                        Toast.makeText(context, R.string.invalid_email_warning, Toast.LENGTH_SHORT).show()
                    } else {
                        auth.sendPasswordResetEmail(cleanEmail)
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    showResetPasswordDialog = true
                                } else {
                                    Toast.makeText(context, task.exception?.message ?: "Error", Toast.LENGTH_SHORT).show()
                                }
                            }
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        if (isLoading) {
            CircularProgressIndicator(color = ArmoryColors.Gold1)
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            Button(
                onClick = {
                    if (isRegisterMode) {
                        if (validarLogin(context, email, password, name)) {
                            isLoading = true
                            auth.createUserWithEmailAndPassword(email, password)
                                .addOnCompleteListener { task ->
                                    if (task.isSuccessful) {
                                        val user = auth.currentUser
                                        val profileUpdates = UserProfileChangeRequest.Builder()
                                            .setDisplayName(name)
                                            .build()
                                        user?.updateProfile(profileUpdates)?.addOnCompleteListener {
                                            user.sendEmailVerification().addOnCompleteListener { verifyTask ->
                                                isLoading = false
                                                if (verifyTask.isSuccessful) {
                                                    showVerificationDialog = true
                                                }
                                            }
                                        }
                                    } else {
                                        isLoading = false
                                        Toast.makeText(context, "Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                                    }
                                }
                        }
                    } else {
                        if (validarLogin(context, email, password)) {
                            isLoading = true
                            auth.signInWithEmailAndPassword(email, password)
                                .addOnCompleteListener { task ->
                                    if (task.isSuccessful) {
                                        val user = auth.currentUser
                                        user?.reload()?.addOnCompleteListener {
                                            if (user.isEmailVerified) {
                                                onLoginSuccess(email, user)
                                            } else {
                                                isLoading = false
                                                showNotVerifiedDialog = true
                                            }
                                        }
                                    } else {
                                        isLoading = false
                                        Toast.makeText(context, "Error: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRegisterMode) ArmoryColors.SurfaceElevated else ArmoryColors.Gold1,
                    contentColor = if (isRegisterMode) ArmoryColors.Gold1 else ArmoryColors.AbsoluteBlack
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (isRegisterMode) "CREAR CUENTA" else "ENTRAR",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = ArmoryColors.SurfaceBorder)
                Text(
                    text = "  ${stringResource(R.string.divider_or)}  ",
                    color = ArmoryColors.TextMuted,
                    fontSize = 13.sp
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = ArmoryColors.SurfaceBorder)
            }

            Spacer(modifier = Modifier.height(12.dp))

            val webClientId = stringResource(R.string.default_web_client_id)
            val googleLoginError = stringResource(R.string.google_login_error)
            val invalidGoogleCred = stringResource(R.string.invalid_google_credential)

            OutlinedButton(
                onClick = {
                    isLoading = true
                    val credentialManager = androidx.credentials.CredentialManager.create(context)
                    val googleIdOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(webClientId)
                        .build()

                    val request = androidx.credentials.GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()

                    coroutineScope.launch {
                        try {
                            val result = credentialManager.getCredential(request = request, context = context)
                            val credential = result.credential
                            if (credential is androidx.credentials.CustomCredential &&
                                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                            ) {
                                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                val idToken = googleIdTokenCredential.idToken
                                val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                                auth.signInWithCredential(authCredential).addOnCompleteListener { task ->
                                    if (task.isSuccessful) {
                                        val user = auth.currentUser
                                        if (user != null) {
                                            onLoginSuccess(user.email ?: "", user)
                                        } else {
                                            isLoading = false
                                        }
                                    } else {
                                        isLoading = false
                                        Toast.makeText(context, task.exception?.message ?: googleLoginError, Toast.LENGTH_LONG).show()
                                    }
                                }
                            } else {
                                isLoading = false
                                Toast.makeText(context, invalidGoogleCred, Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: androidx.credentials.exceptions.GetCredentialCancellationException) {
                            isLoading = false
                        } catch (e: Exception) {
                            isLoading = false
                            Toast.makeText(context, e.message ?: googleLoginError, Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ArmoryColors.TextPrimary),
                border = androidx.compose.foundation.BorderStroke(1.dp, ArmoryColors.SurfaceBorder)
            ) {
                Text(stringResource(R.string.continue_with_google), fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = if (isRegisterMode) "¿Ya tienes cuenta? Inicia sesión" else "¿No tienes cuenta? Regístrate",
            color = Color(0xFF6B6B6B),
            fontSize = 13.sp,
            modifier = Modifier.clickable { isRegisterMode = !isRegisterMode }
        )
    }
}
