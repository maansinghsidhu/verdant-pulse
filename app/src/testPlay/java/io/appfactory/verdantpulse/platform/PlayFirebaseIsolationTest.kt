package io.appfactory.verdantpulse.platform

import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayFirebaseIsolationTest {
    @Test
    fun playFirebaseEnv_targetsIsolatedTenantAndNamedDatabase() {
        assertEquals("verdant-pulse-18sp9", PlayFirebaseEnv.configuredTenantId())
        assertEquals("verdant-pulse", PlayFirebaseEnv.configuredFirestoreDbId())
    }

    @Test
    fun mapFriendlyError_mapsAuthNetworkAndCredentialErrorsWithoutClassNames() {
        val recentLoginMsg =
            PlayFirebaseEnv.mapFriendlyError(
                FirebaseAuthRecentLoginRequiredException("ERROR_REQUIRES_RECENT_LOGIN", "raw recent login"),
            )
        val invalidCredsMsg =
            PlayFirebaseEnv.mapFriendlyError(
                FirebaseAuthInvalidCredentialsException("ERROR_WRONG_PASSWORD", "raw invalid creds"),
            )
        val networkMsg =
            PlayFirebaseEnv.mapFriendlyError(
                FirebaseNetworkException("raw network timeout"),
            )
        val noCredMsg =
            PlayFirebaseEnv.mapFriendlyError(
                NoCredentialException("raw no credential"),
            )

        val mapped = listOf(recentLoginMsg, invalidCredsMsg, networkMsg, noCredMsg)
        mapped.forEach { message ->
            assertTrue(message.isNotBlank())
            assertFalse("Unexpected Exception leak in: $message", message.contains("Exception"))
            assertFalse("Unexpected Firebase leak in: $message", message.contains("Firebase"))
            assertFalse("Unexpected raw leak in: $message", message.contains("raw "))
        }

        assertEquals(
            "For your security, please verify your sign-in before deleting your account.",
            recentLoginMsg,
        )
        assertEquals(
            "That email or password didn't match. Please double-check and try again.",
            invalidCredsMsg,
        )
        assertEquals(
            "You appear to be offline. Check your connection and try again.",
            networkMsg,
        )
        assertEquals(
            "No Google account is available on this device. Try email sign-in or continue offline.",
            noCredMsg,
        )
    }
}
