package com.senembi.whatstalk.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate

/**
 * Progresso do usuário, salvo só no aparelho (SharedPreferences "progress").
 *
 * Por lição: quantas vezes concluiu, melhor aproveitamento (0..100) e a última frase da conversa
 * (mostrada na lista como "última mensagem"). Geral: sequência de dias praticando.
 */
class Progress private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("progress", Context.MODE_PRIVATE)

    /** Muda a cada gravação: a tela observa para recompor a lista. */
    var version by mutableIntStateOf(0)
        private set

    fun timesDone(lessonId: String): Int = prefs.getInt("done.$lessonId", 0)
    fun best(lessonId: String): Int = prefs.getInt("best.$lessonId", -1)
    fun lastLine(lessonId: String): String? = prefs.getString("last.$lessonId", null)
    fun completedCount(ids: List<String>): Int = ids.count { timesDone(it) > 0 }

    /** Dias seguidos com pelo menos uma lição concluída (0 se a sequência quebrou). */
    val streak: Int
        get() {
            val last = prefs.getString("streak.day", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return 0
            val today = LocalDate.now()
            return if (last == today || last == today.minusDays(1)) prefs.getInt("streak.count", 0) else 0
        }

    fun saveLastLine(lessonId: String, text: String) {
        prefs.edit().putString("last.$lessonId", text).apply()
        version++
    }

    /** Lição concluída com [score] (0..100). */
    fun complete(lessonId: String, score: Int) {
        val today = LocalDate.now()
        val last = prefs.getString("streak.day", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val count = when (last) {
            today -> prefs.getInt("streak.count", 1)
            today.minusDays(1) -> prefs.getInt("streak.count", 0) + 1
            else -> 1
        }
        prefs.edit()
            .putInt("done.$lessonId", timesDone(lessonId) + 1)
            .putInt("best.$lessonId", maxOf(best(lessonId), score))
            .putString("streak.day", today.toString())
            .putInt("streak.count", count)
            .apply()
        version++
    }

    fun reset() {
        prefs.edit().clear().apply()
        version++
    }

    companion object {
        @Volatile private var instance: Progress? = null
        fun get(context: Context): Progress = instance ?: synchronized(this) {
            instance ?: Progress(context).also { instance = it }
        }
    }
}
