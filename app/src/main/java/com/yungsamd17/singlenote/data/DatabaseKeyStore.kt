package com.yungsamd17.singlenote.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** The database key exists but cannot be unwrapped on this install. */
class DatabaseKeyUnavailableException(message: String, cause: Throwable? = null) :
    Exception(message, cause)

/**
 * Wraps and unwraps the database key. The real implementation keeps the
 * wrapping key in Android Keystore; tests substitute a reversible fake.
 */
interface PassphraseWrapper {
    fun wrap(passphrase: ByteArray): ByteArray

    fun unwrap(wrapped: ByteArray): ByteArray
}

/**
 * The 32 random bytes SQLCipher keys the database with, and how they are
 * handed to it.
 *
 * [raw] means the bytes are passed in SQLCipher's `x'…'` raw-key format, which
 * skips PBKDF2. The bytes are already 256 random bits, so the KDF adds no
 * entropy - only startup cost, and it runs again for every database
 * connection. [raw] = false is the legacy format of the first preview builds,
 * kept so their database still opens until it is rekeyed.
 */
class DatabaseKey(private val bytes: ByteArray, val raw: Boolean) {

    fun sqlCipherKey(): ByteArray = if (raw) sqlCipherRawKey(bytes) else bytes

    fun asRaw(): DatabaseKey = DatabaseKey(bytes, raw = true)
}

/** `x'<64 hex chars>'`, SQLCipher's raw 256-bit key format. */
internal fun sqlCipherRawKey(bytes: ByteArray): ByteArray {
    val hex = CharArray(bytes.size * 2)
    val digits = "0123456789abcdef"
    bytes.forEachIndexed { index, byte ->
        val value = byte.toInt() and 0xff
        hex[index * 2] = digits[value ushr 4]
        hex[index * 2 + 1] = digits[value and 0x0f]
    }
    return "x'${String(hex)}'".toByteArray(Charsets.US_ASCII)
}

/**
 * Owns the SQLCipher key for the note database.
 *
 * The key is random, never derived from anything the user knows. An AES-GCM
 * key in Android Keystore wraps it before it is written to disk, so the raw
 * database key never appears in app storage in the clear: a copied
 * `singlenote.db` is useless without this app's Keystore entry.
 *
 * This is encryption at rest, not an app lock. The Keystore key deliberately
 * requires no user authentication, because the widget, the quick-settings tile,
 * the pinned notification and the backup worker read the note in the
 * background; it protects the database file, not the unlocked screen.
 */
class DatabaseKeyStore(
    private val preferences: SharedPreferences,
    private val wrapper: PassphraseWrapper,
    private val random: SecureRandom = SecureRandom(),
) {

    /**
     * Returns the database key, creating and persisting it on first use. The
     * wrapped key is committed synchronously: it must be on disk before the
     * encrypted database file exists, or a crash in between would leave the
     * database undecryptable.
     */
    fun getOrCreateKey(): DatabaseKey {
        preferences.getString(KEY_WRAPPED_PASSPHRASE, null)?.let { stored ->
            val bytes =
                try {
                    wrapper.unwrap(Base64.decode(stored, Base64.NO_WRAP))
                } catch (error: Exception) {
                    throw DatabaseKeyUnavailableException(
                        "The database key could not be unwrapped",
                        error,
                    )
                }
            return DatabaseKey(bytes, raw = preferences.getBoolean(KEY_RAW_FORMAT, false))
        }
        val bytes = ByteArray(KEY_BYTES).also(random::nextBytes)
        val wrapped = Base64.encodeToString(wrapper.wrap(bytes), Base64.NO_WRAP)
        if (!preferences.edit()
                .putString(KEY_WRAPPED_PASSPHRASE, wrapped)
                // New databases always use the raw key: no KDF on any connection.
                .putBoolean(KEY_RAW_FORMAT, true)
                .commit()
        ) {
            throw DatabaseKeyUnavailableException("The database key could not be stored")
        }
        return DatabaseKey(bytes, raw = true)
    }

    /** Records that the database was moved to the raw-key format. */
    fun markRawFormat() {
        if (!preferences.edit().putBoolean(KEY_RAW_FORMAT, true).commit()) {
            throw DatabaseKeyUnavailableException("The key format could not be stored")
        }
    }

    companion object {
        private const val PREFERENCES_NAME = "singlenote_key"
        internal const val KEY_WRAPPED_PASSPHRASE = "wrapped_database_passphrase"
        internal const val KEY_RAW_FORMAT = "raw_key_format"
        private const val KEY_BYTES = 32

        @Volatile private var instance: DatabaseKeyStore? = null

        /**
         * Single app-scoped instance. The wrapped key lives in its own
         * preferences file on purpose: the settings DataStore is what a full
         * backup snapshots and restores, and a stale wrapped key must never
         * travel through a backup to another install.
         */
        fun get(context: Context): DatabaseKeyStore =
            instance
                ?: synchronized(this) {
                    instance
                        ?: DatabaseKeyStore(
                            context.applicationContext.getSharedPreferences(
                                PREFERENCES_NAME,
                                Context.MODE_PRIVATE,
                            ),
                            AndroidKeystorePassphraseWrapper(),
                        ).also { instance = it }
                }

        internal fun resetForTests() {
            synchronized(this) { instance = null }
        }
    }
}

/**
 * AES-GCM wrapper backed by a non-exportable Android Keystore key. The stored
 * value is the 12-byte GCM IV followed by the ciphertext and its tag.
 */
class AndroidKeystorePassphraseWrapper : PassphraseWrapper {

    override fun wrap(passphrase: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        return cipher.iv + cipher.doFinal(passphrase)
    }

    override fun unwrap(wrapped: ByteArray): ByteArray {
        require(wrapped.size > IV_BYTES) { "Wrapped key is too short" }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            key(),
            GCMParameterSpec(TAG_BITS, wrapped, 0, IV_BYTES),
        )
        return cipher.doFinal(wrapped, IV_BYTES, wrapped.size - IV_BYTES)
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let {
            return it.secretKey
        }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "singlenote_database_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
        const val KEY_BITS = 256
    }
}
