package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.ads.RemoveAdsManager
import al.ahgitdevelopment.municion.auth.AuthGate
import al.ahgitdevelopment.municion.domain.usecase.SyncDataUseCase
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.firebase.CurrentUserIdProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Drives data sync from the main screen and whether ads are shown ([showAds]). */
class MainViewModel(
    private val syncDataUseCase: SyncDataUseCase,
    private val currentUserId: CurrentUserIdProvider,
    private val crashReporter: CrashReporter,
    private val removeAdsManager: RemoveAdsManager,
) : ViewModel() {
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    /** Show ads unless the user has the remove-ads entitlement. The native ad pool gates itself
     * inside [al.ahgitdevelopment.municion.ads.NativeAdManager] implementations. */
    val showAds: StateFlow<Boolean> = showAdsOf(removeAdsManager.hasRemovedAds, viewModelScope)

    val userId: String? get() = currentUserId.currentUserId()

    // Kept here, not in the composition: the ViewModel outlives activity recreation (#84).
    private var lastGate: AuthGate? = null

    /** Called with each session gate the main screen sees; syncs only when a signed-in session starts. */
    fun onSessionGate(gate: AuthGate) {
        val previous = lastGate
        lastGate = gate
        if (shouldInitSync(previous, gate)) initSync()
    }

    private fun initSync() {
        if (userId != null) {
            viewModelScope.launch { removeAdsManager.initialize(userId) }
            syncFromFirebase()
        }
    }

    fun syncFromFirebase() {
        val uid = userId ?: return
        viewModelScope.launch {
            _syncState.value = SyncState.Syncing
            _syncState.value =
                try {
                    val result = syncDataUseCase.syncFromFirebaseWithAutoFix(uid).getOrThrow()
                    when {
                        result.allSuccess && !result.hasParseErrors -> SyncState.Success(result.successCount)
                        result.allSuccess -> SyncState.SuccessWithParseErrors(result.successCount, result.allParseErrors.size)
                        else -> SyncState.PartialSuccess(result.successCount)
                    }
                } catch (e: Exception) {
                    crashReporter.recordException(e)
                    SyncState.Error
                }
        }
    }

    sealed class SyncState {
        data object Idle : SyncState()

        data object Syncing : SyncState()

        data class Success(
            val count: Int,
        ) : SyncState()

        data class SuccessWithParseErrors(
            val count: Int,
            val parseErrorCount: Int,
        ) : SyncState()

        data class PartialSuccess(
            val count: Int,
        ) : SyncState()

        /** The cause goes to Crashlytics; the user is only told that the sync failed. */
        data object Error : SyncState()
    }
}

/**
 * Whether to show ads: not with the remove-ads purchase. Seeded from the purchase already known (the
 * cached one at launch), not from "show": a default of `true` drew the banner slot for a frame to
 * users who bought the purchase.
 */
fun showAdsOf(
    hasRemovedAds: StateFlow<Boolean>,
    scope: CoroutineScope,
): StateFlow<Boolean> = hasRemovedAds.map { !it }.stateIn(scope, SharingStarted.Eagerly, !hasRemovedAds.value)

/**
 * Whether going from [previous] to [current] starts a signed-in session, which syncs once: at launch
 * (no [previous]) or on signing in, also as the same user after signing out. Seeing the same gate
 * again, as when Android recreates the activity, does not.
 */
fun shouldInitSync(
    previous: AuthGate?,
    current: AuthGate,
): Boolean = current == AuthGate.SIGNED_IN && previous != AuthGate.SIGNED_IN
