package online.draran.billing

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import online.draran.billing.core.data.BackupManager
import online.draran.billing.core.data.BusinessRepository
import online.draran.billing.core.database.BillingDatabase
import online.draran.billing.core.datastore.UserPreferencesRepository
import online.draran.billing.core.model.BusinessType
import online.draran.billing.core.model.ThemeMode
import online.draran.billing.core.model.UserPreferences
import javax.inject.Inject

sealed interface MainUiState {
    data object Loading : MainUiState
    data class Ready(val preferences: UserPreferences, val onboarded: Boolean, val businessType: BusinessType = BusinessType.RETAIL) : MainUiState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    businessRepository: BusinessRepository,
    backupManager: BackupManager,
    private val cloudBackupManager: online.draran.billing.core.data.CloudBackupManager,
    private val database: BillingDatabase,
    allocator: online.draran.billing.core.data.Allocator,
) : ViewModel() {

    val uiState: StateFlow<MainUiState> = combine(preferencesRepository.preferences, businessRepository.business) { prefs, business ->
        MainUiState.Ready(prefs, business.onboarded, business.type)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState.Loading)

    /**
     * App lock state. Null until the saved setting is read (the splash stays up until then,
     * so no data shows before the lock). Kept here so turning the phone does not lock again.
     */
    var unlocked by mutableStateOf<Boolean?>(null)
        private set

    /** When the app last went to the background (elapsed realtime), or 0. */
    var backgroundAt = 0L

    /** True after the first account-scoped cloud restore/upload attempt has completed. */
    var cloudReady by mutableStateOf(false)
        private set
    var cloudSyncFailed by mutableStateOf(false)
        private set

    fun resetCloudBackup() {
        cloudReady = false
        cloudSyncFailed = false
    }

    fun prepareCloudBackup() {
        if (cloudReady || cloudSyncFailed) return
        viewModelScope.launch {
            val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            val ok = runCatching { cloudBackupManager.sync() }.getOrDefault(false)
            // If this same account was already restored/verified on this install, a temporary
            // network outage must not lock the owner out of their local data. New devices and
            // account switches still wait for the remote archive to be verified first.
            val safeOffline = uid != null && cloudBackupManager.hasVerifiedOwner(uid)
            cloudReady = ok || safeOffline
            cloudSyncFailed = !cloudReady
        }
    }

    fun retryCloudBackup() {
        cloudSyncFailed = false
        cloudReady = false
        prepareCloudBackup()
    }

    fun unlock() {
        unlocked = true
    }

    /** Called when the app comes back to the screen: lock again after [LOCK_AFTER_MS] away. */
    fun onReturn(now: Long, appLock: Boolean) {
        if (appLock && backgroundAt > 0 && now - backgroundAt >= LOCK_AFTER_MS) unlocked = false
        backgroundAt = 0
    }

    init {
        viewModelScope.launch {
            unlocked = !preferencesRepository.preferences.first().appLock
        }
        // Credit and debit notes made before they could be set against bills are brought in once; safe to repeat
        viewModelScope.launch { runCatching { allocator.reallocateAll() } }
        // Back up shortly after any business-data transaction, not only on the hourly timer.
        // This watches every Room table so invoice, customer, item, payment, stock and profile
        // changes all use the same complete account-scoped snapshot.
        viewModelScope.launch {
            database.invalidationTracker.createFlow(
                "business",
                "party",
                "item",
                "item_fts",
                "invoice",
                "invoice_line",
                "payment",
                "allocation",
                "note_allocation",
                "expense",
                "stock_adjustment",
                "doc_counter",
                "capital_entry",
                "cash_setup",
                "cash_move",
            ).conflate().collect {
                delay(CLOUD_BACKUP_DEBOUNCE_MS)
                val signedIn = runCatching { FirebaseAuth.getInstance().currentUser != null }.getOrDefault(false)
                if (cloudReady && signedIn && businessRepository.get().onboarded) {
                    // A failed upload leaves the local Room database untouched; the hourly pass retries it.
                    runCatching { cloudBackupManager.sync() }
                }
            }
        }
        // Daily safety copy in app storage. Checked every hour too, because a shop may keep
        // the app open all day and never restart it; the check is cheap when not due.
        viewModelScope.launch {
            while (true) {
                if (businessRepository.get().onboarded) {
                    runCatching { backupManager.autoBackupIfDue() }
                    runCatching { cloudBackupManager.sync() }
                }
                delay(BACKUP_CHECK_MS)
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }
}

private const val BACKUP_CHECK_MS = 60 * 60 * 1000L
private const val CLOUD_BACKUP_DEBOUNCE_MS = 1_500L
const val LOCK_AFTER_MS = 60 * 1000L
