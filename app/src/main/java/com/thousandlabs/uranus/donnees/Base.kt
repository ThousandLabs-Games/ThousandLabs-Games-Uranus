package com.thousandlabs.uranus.donnees

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Favori(val id: Long, val url: String, val titre: String, val dossier: String, val date: Long)
data class Visite(val url: String, val titre: String, val visites: Int, val derniere: Long)
data class Suggestion(val url: String, val titre: String, val favori: Boolean)

/** Favoris et historique, stockés uniquement sur le téléphone. */
class Base(context: Context) : SQLiteOpenHelper(context, "uranus.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE favoris (id INTEGER PRIMARY KEY AUTOINCREMENT, url TEXT NOT NULL, titre TEXT NOT NULL, dossier TEXT NOT NULL DEFAULT '', date INTEGER NOT NULL)")
        db.execSQL("CREATE UNIQUE INDEX favoris_url ON favoris(url)")
        db.execSQL("CREATE TABLE historique (url TEXT PRIMARY KEY, titre TEXT NOT NULL, visites INTEGER NOT NULL, derniere INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX historique_date ON historique(derniere)")
    }

    override fun onUpgrade(db: SQLiteDatabase, ancienne: Int, nouvelle: Int) {}

    // ---------- Favoris ----------

    fun ajouterFavori(url: String, titre: String, dossier: String = "") {
        val v = ContentValues().apply {
            put("url", url); put("titre", titre.ifBlank { url }); put("dossier", dossier); put("date", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("favoris", null, v, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun retirerFavori(url: String) {
        writableDatabase.delete("favoris", "url = ?", arrayOf(url))
    }

    fun modifierFavori(id: Long, titre: String, url: String, dossier: String) {
        val v = ContentValues().apply { put("titre", titre); put("url", url); put("dossier", dossier) }
        writableDatabase.update("favoris", v, "id = ?", arrayOf(id.toString()))
    }

    fun estFavori(url: String): Boolean =
        readableDatabase.rawQuery("SELECT 1 FROM favoris WHERE url = ? LIMIT 1", arrayOf(url)).use { it.moveToFirst() }

    fun favoris(): List<Favori> =
        readableDatabase.rawQuery("SELECT id, url, titre, dossier, date FROM favoris ORDER BY dossier, date DESC", null).use { c ->
            buildList { while (c.moveToNext()) add(Favori(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4))) }
        }

    // ---------- Historique ----------

    fun noterVisite(url: String, titre: String?) {
        if (!url.startsWith("http")) return
        val db = writableDatabase
        val maj = ContentValues().apply {
            if (!titre.isNullOrBlank()) put("titre", titre)
            put("derniere", System.currentTimeMillis())
        }
        val n = db.update("historique", maj, "url = ?", arrayOf(url))
        if (n == 0) {
            db.insert("historique", null, ContentValues().apply {
                put("url", url); put("titre", titre ?: ""); put("visites", 1); put("derniere", System.currentTimeMillis())
            })
        } else {
            db.execSQL("UPDATE historique SET visites = visites + 1 WHERE url = ?", arrayOf(url))
        }
    }

    fun mettreTitre(url: String, titre: String) {
        if (titre.isBlank()) return
        writableDatabase.update("historique", ContentValues().apply { put("titre", titre) }, "url = ?", arrayOf(url))
    }

    fun historique(limite: Int = 500, filtre: String = ""): List<Visite> {
        val sql = "SELECT url, titre, visites, derniere FROM historique " +
            (if (filtre.isNotBlank()) "WHERE url LIKE ? OR titre LIKE ? " else "") +
            "ORDER BY derniere DESC LIMIT $limite"
        val args = if (filtre.isNotBlank()) arrayOf("%$filtre%", "%$filtre%") else null
        return readableDatabase.rawQuery(sql, args).use { c ->
            buildList { while (c.moveToNext()) add(Visite(c.getString(0), c.getString(1), c.getInt(2), c.getLong(3))) }
        }
    }

    fun sitesFrequents(limite: Int = 8): List<Visite> =
        readableDatabase.rawQuery(
            "SELECT url, titre, visites, derniere FROM historique ORDER BY visites DESC, derniere DESC LIMIT 60", null
        ).use { c ->
            val vus = HashSet<String>()
            buildList {
                while (c.moveToNext() && size < limite) {
                    val url = c.getString(0)
                    val hote = android.net.Uri.parse(url).host ?: continue
                    if (vus.add(hote)) add(Visite(url, c.getString(1), c.getInt(2), c.getLong(3)))
                }
            }
        }

    fun supprimerVisite(url: String) {
        writableDatabase.delete("historique", "url = ?", arrayOf(url))
    }

    fun effacerHistorique(depuis: Long = 0L) {
        writableDatabase.delete("historique", "derniere >= ?", arrayOf(depuis.toString()))
    }

    /** Favoris d'abord, puis l'historique, pour la barre d'adresse. */
    fun suggestions(texte: String, limite: Int = 6): List<Suggestion> {
        if (texte.isBlank()) return emptyList()
        val motif = "%$texte%"
        val resultat = LinkedHashMap<String, Suggestion>()
        readableDatabase.rawQuery(
            "SELECT url, titre FROM favoris WHERE url LIKE ? OR titre LIKE ? LIMIT 3", arrayOf(motif, motif)
        ).use { c -> while (c.moveToNext()) resultat[c.getString(0)] = Suggestion(c.getString(0), c.getString(1), true) }
        readableDatabase.rawQuery(
            "SELECT url, titre FROM historique WHERE url LIKE ? OR titre LIKE ? ORDER BY visites DESC, derniere DESC LIMIT 8",
            arrayOf(motif, motif)
        ).use { c ->
            while (c.moveToNext() && resultat.size < limite) {
                val u = c.getString(0)
                if (u !in resultat) resultat[u] = Suggestion(u, c.getString(1), false)
            }
        }
        return resultat.values.take(limite)
    }

    // ---------- Import / export (format des navigateurs : Brave, Chrome, Firefox) ----------

    fun exporterFavorisHtml(): String = buildString {
        append("<!DOCTYPE NETSCAPE-Bookmark-file-1>\n<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">\n")
        append("<TITLE>Bookmarks</TITLE>\n<H1>Uranus</H1>\n<DL><p>\n")
        favoris().groupBy { it.dossier }.forEach { (dossier, liste) ->
            val retrait = if (dossier.isNotEmpty()) {
                append("    <DT><H3>${echapper(dossier)}</H3>\n    <DL><p>\n"); "        "
            } else "    "
            liste.forEach {
                append("$retrait<DT><A HREF=\"${echapper(it.url)}\" ADD_DATE=\"${it.date / 1000}\">${echapper(it.titre)}</A>\n")
            }
            if (dossier.isNotEmpty()) append("    </DL><p>\n")
        }
        append("</DL><p>\n")
    }

    /** Importe un fichier de favoris HTML (export de Brave, Chrome, Firefox, Edge…). Renvoie le nombre importé. */
    fun importerFavorisHtml(html: String): Int {
        var n = 0
        val pile = ArrayDeque<String>()
        val jeton = Regex("<H3[^>]*>(.*?)</H3>|<A [^>]*HREF=\"([^\"]+)\"[^>]*>(.*?)</A>|</DL>", RegexOption.IGNORE_CASE)
        writableDatabase.beginTransaction()
        try {
            for (m in jeton.findAll(html)) {
                when {
                    m.groupValues[1].isNotEmpty() -> pile.addLast(desechapper(m.groupValues[1]))
                    m.groupValues[2].isNotEmpty() -> {
                        val url = desechapper(m.groupValues[2])
                        if (url.startsWith("http")) {
                            ajouterFavori(url, desechapper(m.groupValues[3]).ifBlank { url }, pile.lastOrNull() ?: "")
                            n++
                        }
                    }
                    else -> pile.removeLastOrNull()
                }
            }
            writableDatabase.setTransactionSuccessful()
        } finally {
            writableDatabase.endTransaction()
        }
        return n
    }

    private fun echapper(t: String) = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    private fun desechapper(t: String) = t.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&").trim()
}
