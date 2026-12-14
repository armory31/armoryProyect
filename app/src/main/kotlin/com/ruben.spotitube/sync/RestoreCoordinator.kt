package com.ruben.spotitube.sync

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.ruben.spotitube.constants.InitialRestorePendingKey
import com.ruben.spotitube.utils.SessionManager
import com.ruben.spotitube.utils.dataStore
import com.ruben.spotitube.utils.isInternetAvailable
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

private data class PendingAccountData(
    val email: String,
    val name: String,
    val uid: String
)

@Singleton
class RestoreCoordinator @Inject constructor(
    private val syncManager: SyncManager,
    private val authManager: ArmoryAuthManager,
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val restoreMutex = Mutex()

    val isRestoring = MutableStateFlow(false)
    val isRestorePending: Flow<Boolean> = context.dataStore.data.map { it[InitialRestorePendingKey] ?: false }

    val dialogState = MutableStateFlow<RestoreDialogState>(RestoreDialogState.None)

    private val _toastEvents = Channel<String>(Channel.BUFFERED)
    val toastEvents: Flow<String> = _toastEvents.receiveAsFlow()

    @Volatile var previousUid: String? = null
    @Volatile var hasRetriedAfterLogin: Boolean = false

    private var pendingAccountData: PendingAccountData? = null

    fun executeRestore(isInitialLogin: Boolean = false, isManual: Boolean = false): Job = scope.launch {
        if (isInitialLogin) {
            context.dataStore.edit { it[InitialRestorePendingKey] = true }
        }

        if (isManual && !isInternetAvailable(context)) {
            _toastEvents.send("Sin conexión a internet")
            return@launch
        }

        if (!restoreMutex.tryLock()) {
            if (isInitialLogin) {
                Timber.d("RestoreCoordinator: Initial login restore waiting for ongoing restoration...")
                restoreMutex.withLock { }
            } else {
                Timber.d("RestoreCoordinator: Restauración ya en curso, ignorando petición duplicada.")
            }
            return@launch
        }

        try {
            isRestoring.value = true
            if (isManual) {
                hasRetriedAfterLogin = false
                previousUid = null
            }

            if (isInitialLogin) {
                syncManager.restoreProfile()
            }

            val library = syncManager.getUserLibrary()
            syncManager.applyLibraryToLocal(library)

            context.dataStore.edit { it[InitialRestorePendingKey] = false }
            if (!isInitialLogin) {
                _toastEvents.send("Biblioteca restaurada con éxito")
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            if (e is NoBackupFoundException) {
                context.dataStore.edit { it[InitialRestorePendingKey] = false }
                if (!isInitialLogin) {
                    _toastEvents.send(e.message ?: "No hay copias guardadas en la nube.")
                }
            } else if (e is SessionExpiredException) {
                if (isInitialLogin) {
                    context.dataStore.edit { it[InitialRestorePendingKey] = true }
                } else if (!hasRetriedAfterLogin) {
                    if (previousUid == null) {
                        previousUid = authManager.currentUserUid.first()
                    }
                    dialogState.value = RestoreDialogState.LoginPopup
                } else {
                    _toastEvents.send(e.message ?: "La sesión ha expirado.")
                }
            } else if (e is CloudAccessException) {
                _toastEvents.send(e.message ?: "Error de acceso a la nube.")
            } else {
                if (!isInitialLogin) {
                    _toastEvents.send(e.message ?: "Error al restaurar biblioteca.")
                }
            }
        } finally {
            isRestoring.value = false
            restoreMutex.unlock()
        }
    }

    fun onLoginPopupDismissed() {
        dialogState.value = RestoreDialogState.None
    }

    fun onLoginPopupAuthenticated(email: String, name: String, uid: String) {
        dialogState.value = RestoreDialogState.None
        scope.launch {
            if (previousUid == null) {
                previousUid = authManager.currentUserUid.first()
            }
            val storedPrevUid = previousUid
            if (storedPrevUid != null && uid != storedPrevUid) {
                pendingAccountData = PendingAccountData(email, name, uid)
                dialogState.value = RestoreDialogState.DifferentAccountWarning(storedPrevUid, uid)
            } else {
                authManager.saveAccountInfo(email, uid)
                SessionManager(context).saveSession(email, name, uid)
                hasRetriedAfterLogin = true
                executeRestore(isInitialLogin = false, isManual = false)
            }
        }
    }

    fun onDifferentAccountConfirmed() {
        dialogState.value = RestoreDialogState.None
        scope.launch {
            val pending = pendingAccountData
            if (pending != null) {
                authManager.saveAccountInfo(pending.email, pending.uid)
                SessionManager(context).saveSession(pending.email, pending.name, pending.uid)
                pendingAccountData = null
            }
            hasRetriedAfterLogin = true
            executeRestore(isInitialLogin = false, isManual = false)
        }
    }

    fun onDifferentAccountCancelled() {
        dialogState.value = RestoreDialogState.None
        scope.launch {
            pendingAccountData = null
            authManager.getFirebaseAuth().signOut()
            dialogState.value = RestoreDialogState.LoginPopup
        }
    }

    fun showLogoutConfirmDialog() {
        dialogState.value = RestoreDialogState.LogoutConfirm
    }

    fun dismissLogoutConfirmDialog() {
        dialogState.value = RestoreDialogState.None
    }

    fun confirmForceLogout(onSuccess: () -> Unit) {
        dialogState.value = RestoreDialogState.None
        scope.launch {
            syncManager.forceLogoutCleanup(context)
            withContext(Dispatchers.Main) {
                onSuccess()
            }
        }
    }
}
