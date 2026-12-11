// Synthetic sources for scripts/test/r8-guard-test.sh, not the app's: the workers the guard reads,
// and classes it must not ask the mapping for.
package al.ahgitdevelopment.municion.data.sync

class UploadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params)

internal class PurgeWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params)

// Not instantiated by WorkManager: abstract, or not a *Worker.
abstract class BaseWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params)

class WorkerScheduler
