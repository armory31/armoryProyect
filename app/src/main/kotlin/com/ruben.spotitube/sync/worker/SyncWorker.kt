package com.ruben.spotitube.sync.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ruben.spotitube.constants.InitialRestorePendingKey
import com.ruben.spotitube.sync.SyncManager
import com.ruben.spotitube.utils.dataStore
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import timber.log.Timber

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val syncManager: SyncManager
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        Timber.d("SyncWorker: Starting background sync...")
        return try {
            val isRestorePending = applicationContext.dataStore.data.first()[InitialRestorePendingKey] ?: false
            if (isRestorePending) {
                Timber.w("SyncWorker: Skipping background sync because initial restore is pending")
                return Result.success()
            }
            syncManager.syncLibrary()
            Timber.d("SyncWorker: Background sync completed successfully")
            Result.success()
        } catch (e: CancellationException) {
            Timber.d("SyncWorker: Background sync cancelled")
            throw e
        } catch (e: Exception) {
            Timber.e(e, "SyncWorker: Background sync failed")
            Result.failure()
        }
    }
}
