package com.pksoftware.emotions.data

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

private const val TAG = "HistoryRepository"

class HistoryRepository(context: Context) {
    // dossier entier exclu des sauvegardes (res/xml), fichiers temporaires d'AtomicFile compris
    private val dir = File(context.filesDir, "historique")
    private val file = AtomicFile(File(dir, "historique.json"))
    private val lock = Mutex()

    suspend fun load(): List<TestRecord> = withContext(Dispatchers.IO) {
        moveOldFile()
        val bytes = try {
            file.readFully()
        } catch (e: FileNotFoundException) {
            return@withContext emptyList()
        } catch (e: IOException) {
            Log.e(TAG, "lecture de l'historique impossible", e)
            setAside()
            return@withContext emptyList()
        }

        val records = mutableListOf<TestRecord>()
        var damaged = false
        try {
            val array = JSONArray(String(bytes, Charsets.UTF_8))
            for (i in 0 until array.length()) {
                try {
                    records += TestRecord.fromJson(array.getJSONObject(i))
                } catch (e: JSONException) {
                    Log.e(TAG, "test $i illisible", e)
                    damaged = true
                }
            }
        } catch (e: JSONException) {
            Log.e(TAG, "historique illisible", e)
            damaged = true
        }
        if (damaged) {
            setAside()
            // on réécrit ce qui a pu être lu
            if (records.isNotEmpty()) {
                try {
                    write(records)
                } catch (e: IOException) {
                    Log.e(TAG, "réécriture de l'historique impossible", e)
                }
            }
        }
        records.sortedByDescending { it.dateMillis }
    }

    // verrou pris avant de changer de thread, pour que les sauvegardes restent dans l'ordre
    suspend fun save(records: List<TestRecord>) = lock.withLock {
        withContext(Dispatchers.IO) { write(records) }
    }

    private fun write(records: List<TestRecord>) {
        val out = file.startWrite()
        try {
            out.write(JSONArray(records.map { it.toJson() }).toString().toByteArray(Charsets.UTF_8))
            file.finishWrite(out)
        } catch (e: IOException) {
            file.failWrite(out)
            throw e
        }
    }

    // fichier abîmé mis de côté plutôt qu'écrasé par la prochaine sauvegarde
    private fun setAside() {
        file.baseFile.renameTo(File(dir, "illisible-${System.currentTimeMillis()}.json"))
    }

    // la 1.0 rangeait l'historique directement dans files/
    private fun moveOldFile() {
        val old = File(dir.parentFile, "historique.json")
        if (old.exists() && !file.baseFile.exists()) {
            dir.mkdirs()
            old.renameTo(file.baseFile)
        }
    }
}
