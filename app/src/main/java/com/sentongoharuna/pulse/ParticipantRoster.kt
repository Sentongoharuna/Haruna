package com.sentongoharuna.pulse

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.sqrt

internal data class Participant(val id: String, val name: String, val vector: FloatArray,
    val export: Boolean = false, val expires: Long = 0L) {
    fun active(now: Long) = expires == 0L || expires > now
}

/** Only the feature vector and volunteered display name are kept. No source photographs are saved. */
internal object ParticipantRoster {
    const val MODE = "PARTICIPANTS"
    const val MODEL = "sface-int8-v1"
    private const val WEEK = 7L * 24 * 60 * 60 * 1000
    private const val ALIAS = "du-participant-roster-v1"
    private var cached: List<Participant>? = null
    private fun vault(c: Context) = AtomicFile(File(c.noBackupFilesDir, "participants.v1"))
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        return gen.generateKey()
    }
    private fun seal(data: ByteArray, key: SecretKey): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        return cipher.iv + cipher.doFinal(data)
    }
    private fun open(data: ByteArray, key: SecretKey): ByteArray {
        require(data.size >= 28)
        return Cipher.getInstance("AES/GCM/NoPadding").run {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, data, 0, 12))
            doFinal(data, 12, data.size - 12)
        }
    }
    fun displayName(raw: String): String {
        val clean = raw.trim().replace(Regex("\\s+"), " ")
        require(clean.length in 1..40 && clean.none { Character.isISOControl(it) || Character.getType(it) == Character.FORMAT.toInt() }) {
            "Use a display name between 1 and 40 characters"
        }
        return clean
    }
    private fun json(p: Participant) = JSONObject().put("model", MODEL).put("id", p.id).put("name", p.name)
        .put("v", JSONArray().apply { p.vector.forEach { put(it.toDouble()) } }).put("export", p.export).put("expires", p.expires)
    private fun decode(j: JSONObject): Participant {
        require(j.getString("model") == MODEL)
        val v = j.getJSONArray("v")
        require(v.length() == 128)
        val vec = FloatArray(128) { v.getDouble(it).toFloat() }
        val norm = sqrt(vec.sumOf { it.toDouble() * it })
        require(norm.isFinite() && norm in .99..1.01)
        return Participant(UUID.fromString(j.getString("id")).toString(), displayName(j.getString("name")),
            vec, j.getBoolean("export"), j.getLong("expires"))
    }
    @Synchronized fun all(c: Context): List<Participant> {
        val file = vault(c)
        val data = cached ?: (if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) emptyList()
            else JSONArray(String(open(file.readFully(), key()), Charsets.UTF_8)).let { a -> List(a.length()) { decode(a.getJSONObject(it)) } })
            .also { cached = it }
        val current = data.filter { it.active(System.currentTimeMillis()) }
        if (current.size != data.size) save(c, current)
        return current
    }
    fun exportIds(c: Context): List<String> = runCatching { all(c).filter { it.export }.map { it.id } }
        .getOrDefault(emptyList())

    private fun save(c: Context, people: List<Participant>) {
        val bytes = seal(JSONArray().apply { people.forEach { put(json(it)) } }.toString().toByteArray(), key())
        val file = vault(c)
        val out = file.startWrite()
        try { out.write(bytes); file.finishWrite(out) } catch (t: Throwable) { file.failWrite(out); throw t }
        cached = people
    }
    @Synchronized fun add(c: Context, record: Participant) {
        val p = decode(json(record))
        val entries = all(c)
        require(entries.none { it.id == p.id }) { "This profile is already on this camera" }
        require(entries.size < 250) { "Remove an unused profile before adding another" }
        save(c, entries + p)
    }
    @Synchronized fun rename(c: Context, id: String, name: String, allowExport: Boolean? = null) {
        val valid = displayName(name)
        val people = all(c)
        require(people.any { it.id == id }) { "This participant profile is no longer available" }
        save(c, people.map { if (it.id == id) it.copy(name = valid, export = allowExport ?: it.export) else it })
    }
    @Synchronized fun remove(c: Context, id: String) = save(c, all(c).filterNot { it.id == id })
    @Synchronized fun setExport(c: Context, id: String, enabled: Boolean) =
        save(c, all(c).map { if (it.id == id) it.copy(export = enabled) else it })

    // Fail closed for close rivals, including two roster entries for the same face.
    fun match(query: FloatArray, people: List<Participant>): Pair<Participant, Float>? {
        if (query.size != 128) return null
        var best: Participant? = null
        var first = -1f
        var second = -1f
        for (p in people) {
            var score = 0f
            for (i in query.indices) score += query[i] * p.vector[i]
            if (score > first) { second = first; first = score; best = p }
            else if (score > second) second = score
        }
        return best?.takeIf { first >= .55f && first - second >= .09f }?.let { it to first.coerceAtMost(1f) }
    }

    /** The Android document and its independent 128-bit unlock code travel separately. */
    data class Card(val bytes: ByteArray, val code: String)
    fun card(p: Participant, now: Long = System.currentTimeMillis()): Card {
        require(p.expires == 0L) { "Only an originally enrolled profile can issue a card" }
        val raw = ByteArray(16).also(SecureRandom()::nextBytes)
        val payload = json(p.copy(export = false, expires = now + WEEK)).toString().toByteArray()
        return Card(seal(payload, SecretKeySpec(raw, "AES")), Base64.encodeToString(raw, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
    }
    fun readCard(bytes: ByteArray, code: String, now: Long = System.currentTimeMillis()): Participant {
        require(bytes.size in 28..16384 && code.trim().matches(Regex("[A-Za-z0-9_-]{22}")))
        val raw = Base64.decode(code.trim(), Base64.URL_SAFE or Base64.NO_WRAP)
        require(raw.size == 16)
        val p = decode(JSONObject(String(open(bytes, SecretKeySpec(raw,"AES")), Charsets.UTF_8)))
        require(p.expires > now && p.expires <= now + WEEK + 300_000) { "This card has expired or the device time is incorrect" }
        return p.copy(export = false)
    }
}
