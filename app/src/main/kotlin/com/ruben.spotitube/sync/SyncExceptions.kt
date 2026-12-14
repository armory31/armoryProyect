package com.ruben.spotitube.sync

enum class LogoutResult {
    SUCCESS,
    RESTORE_PENDING,
    PUSH_FAILED
}

class SessionExpiredException(
    message: String = "La sesión ha expirado. Por favor, vuelve a iniciar sesión.",
    cause: Throwable? = null
) : Exception(message, cause)

class CloudAccessException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

class NoBackupFoundException(
    message: String = "No hay copias guardadas en la nube."
) : Exception(message)

sealed interface RestoreDialogState {
    data object None : RestoreDialogState
    data object LoginPopup : RestoreDialogState
    data class DifferentAccountWarning(val previousUid: String?, val newUid: String) : RestoreDialogState
    data object LogoutConfirm : RestoreDialogState
}
