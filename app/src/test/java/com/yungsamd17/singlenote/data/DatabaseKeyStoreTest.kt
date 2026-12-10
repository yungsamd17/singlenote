package com.yungsamd17.singlenote.data

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseKeyStoreTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Reversible stand-in for the Keystore: the test never needs real crypto. */
    private class ReversingWrapper : PassphraseWrapper {
        override fun wrap(passphrase: ByteArray): ByteArray = passphrase.reversedArray()

        override fun unwrap(wrapped: ByteArray): ByteArray = wrapped.reversedArray()
    }

    private class FailingWrapper : PassphraseWrapper {
        override fun wrap(passphrase: ByteArray): ByteArray = passphrase

        override fun unwrap(wrapped: ByteArray): ByteArray = error("key is gone")
    }

    private fun preferences() =
        context.getSharedPreferences("key_test", Context.MODE_PRIVATE).also {
            it.edit().clear().commit()
        }

    @Test
    fun createsOneKeyInRawFormatAndReusesIt() {
        val store = DatabaseKeyStore(preferences(), ReversingWrapper())
        val first = store.getOrCreateKey()
        val second = store.getOrCreateKey()

        assertTrue(first.raw)
        assertArrayEquals(first.sqlCipherKey(), second.sqlCipherKey())
        // Raw format is x' + 64 hex chars + ': no KDF on any connection.
        val key = String(first.sqlCipherKey(), Charsets.US_ASCII)
        assertTrue(key.startsWith("x'"))
        assertTrue(key.endsWith("'"))
        assertEquals(67, key.length)
    }

    @Test
    fun aSecondStoreReadsThePersistedKey() {
        val preferences = preferences()
        val first = DatabaseKeyStore(preferences, ReversingWrapper()).getOrCreateKey()
        val second = DatabaseKeyStore(preferences, ReversingWrapper()).getOrCreateKey()

        assertArrayEquals(first.sqlCipherKey(), second.sqlCipherKey())
        assertNotNull(preferences.all.values.firstOrNull())
    }

    @Test
    fun reportsAnUnwrapFailureInsteadOfReturningAUsableKey() {
        val preferences = preferences()
        DatabaseKeyStore(preferences, ReversingWrapper()).getOrCreateKey()

        assertThrows(DatabaseKeyUnavailableException::class.java) {
            DatabaseKeyStore(preferences, FailingWrapper()).getOrCreateKey()
        }
    }

    @Test
    fun anInstallWithoutTheFormatMarkerKeepsTheLegacyKey() {
        val preferences = preferences()
        val wrapper = ReversingWrapper()
        val bytes = ByteArray(32) { it.toByte() }
        // What the first preview builds stored: a wrapped key, no format flag.
        preferences
            .edit()
            .putString(
                DatabaseKeyStore.KEY_WRAPPED_PASSPHRASE,
                Base64.encodeToString(wrapper.wrap(bytes), Base64.NO_WRAP),
            )
            .commit()

        val key = DatabaseKeyStore(preferences, wrapper).getOrCreateKey()

        assertFalse(key.raw)
        assertArrayEquals(bytes, key.sqlCipherKey())
    }
}
