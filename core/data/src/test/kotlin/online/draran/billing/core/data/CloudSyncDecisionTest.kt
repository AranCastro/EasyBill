package online.draran.billing.core.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CloudSyncDecisionTest {

    @Test
    fun accountSwitchAlwaysRestoresTheSelectedAccountBeforeConsideringLocalTimestamps() {
        assertEquals(
            CloudSyncAction.RESTORE_ACCOUNT,
            cloudSyncAction(
                accountChanged = true,
                localIsNewer = true,
                onboarded = true,
                remoteIsNewer = false,
            ),
        )
    }

    @Test
    fun sameAccountUploadsNewerLocalDatabase() {
        assertEquals(
            CloudSyncAction.UPLOAD_LOCAL,
            cloudSyncAction(
                accountChanged = false,
                localIsNewer = true,
                onboarded = true,
                remoteIsNewer = false,
            ),
        )
    }

    @Test
    fun newOrOlderLocalDatabaseRestoresNewerRemoteArchive() {
        assertEquals(
            CloudSyncAction.RESTORE_REMOTE,
            cloudSyncAction(
                accountChanged = false,
                localIsNewer = false,
                onboarded = true,
                remoteIsNewer = true,
            ),
        )
    }

    @Test
    fun matchingAccountRefreshesTheDailyRestorePoint() {
        assertEquals(
            CloudSyncAction.REFRESH_DAILY,
            cloudSyncAction(
                accountChanged = false,
                localIsNewer = false,
                onboarded = true,
                remoteIsNewer = false,
            ),
        )
    }
}
