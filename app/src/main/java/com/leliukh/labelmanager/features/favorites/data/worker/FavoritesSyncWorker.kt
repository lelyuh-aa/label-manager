package com.leliukh.labelmanager.features.favorites.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesSyncScheduler
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "favorites-sync"
private const val BACKOFF_SECONDS = 30L

/**
 * Sends favorite changes that could not be sent when they were made. Runs once a network is
 * available and retries with exponential backoff until every change has reached the server.
 * Refused changes are undone and reported by the repository, so they need no retry.
 *
 * @param context the application context
 * @param params parameters of this run
 * @param sessionRepository whether someone is signed in
 * @param favoritesInteractor sends the changes
 */
@HiltWorker
class FavoritesSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val sessionRepository: SessionRepository,
    private val favoritesInteractor: FavoritesInteractor,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (sessionRepository.current() == null) return Result.success()
        return if (favoritesInteractor.syncPending().isComplete) Result.success() else Result.retry()
    }
}

/**
 * [FavoritesSyncScheduler] on WorkManager: one unique job, appended after a running one so a
 * change made during a run is not missed.
 *
 * @param context any context
 */
class WorkManagerFavoritesSyncScheduler(private val context: Context) : FavoritesSyncScheduler {

    override fun schedule() {
        val request = OneTimeWorkRequestBuilder<FavoritesSyncWorker>()
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
