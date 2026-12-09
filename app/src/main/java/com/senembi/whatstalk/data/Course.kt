package com.senembi.whatstalk.data

import android.content.Context
import com.senembi.whatstalk.engine.Lesson
import com.senembi.whatstalk.engine.LessonLoader
import com.senembi.whatstalk.engine.PackManifest

/**
 * Curso embutido no app: pacote de idioma em assets/packs/<idioma>.
 * As lições são pequenas (JSON), então todas são lidas de uma vez na primeira consulta.
 */
class Course private constructor(val packDir: String, val manifest: PackManifest, val lessons: List<Lesson>) {

    fun lesson(id: String): Lesson? = lessons.firstOrNull { it.id == id }

    /** Próxima lição depois de [id], na ordem do curso. */
    fun next(id: String): Lesson? {
        val i = lessons.indexOfFirst { it.id == id }
        return if (i >= 0 && i + 1 < lessons.size) lessons[i + 1] else null
    }

    companion object {
        /** Pacote embutido. Pacotes extras (outros idiomas) podem vir depois pelo Play Asset Delivery. */
        const val DEFAULT_PACK = "packs/en"

        @Volatile private var cached: Course? = null

        fun get(context: Context): Course = cached ?: synchronized(this) {
            cached ?: load(context, DEFAULT_PACK).also { cached = it }
        }

        private fun load(context: Context, dir: String): Course {
            val assets = context.applicationContext.assets
            fun read(path: String) = assets.open(path).bufferedReader().use { it.readText() }
            val manifest = LessonLoader.parseManifest(read("$dir/pack.json"))
            val lessons = manifest.lessons.map { LessonLoader.parseLesson(read("$dir/$it")) }
            return Course(dir, manifest, lessons)
        }
    }
}
