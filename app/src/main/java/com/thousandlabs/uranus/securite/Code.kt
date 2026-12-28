package com.thousandlabs.uranus.securite

import com.thousandlabs.uranus.donnees.Reglages
import java.security.MessageDigest
import java.security.SecureRandom

/** Code de verrouillage : seule une empreinte salée est enregistrée, jamais le code lui-même. */
object Code {
    private fun empreinte(sel: String, code: String): String {
        var h = (sel + code).toByteArray()
        repeat(20_000) { h = MessageDigest.getInstance("SHA-256").digest(h + sel.toByteArray()) }
        return h.joinToString("") { "%02x".format(it) }
    }

    fun definir(r: Reglages, code: String) {
        val sel = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        r.codeVerrou = sel + ":" + empreinte(sel, code)
    }

    fun verifier(r: Reglages, code: String): Boolean {
        val parts = r.codeVerrou.split(":")
        if (parts.size != 2) return false
        val attendu = parts[1]
        val calcule = empreinte(parts[0], code)
        return MessageDigest.isEqual(attendu.toByteArray(), calcule.toByteArray())
    }
}
