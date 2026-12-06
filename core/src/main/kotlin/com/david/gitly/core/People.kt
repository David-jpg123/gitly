package com.david.gitly.core

import java.time.Instant
import kotlin.math.exp
import kotlin.math.roundToInt

/** Lo que sabemos de otra persona para compararla contigo (todo público en GitHub). */
data class PersonData(
    val login: String,
    val avatarUrl: String,
    /** sus estrellas más recientes */
    val starred: List<GhRepo>,
    /** a quién sigue (logins en minúsculas) */
    val following: Set<String>,
    val followsMe: Boolean,
    val iFollow: Boolean,
)

/** Una persona recomendada en Descubrir, con el porqué. */
data class PersonMatch(
    val login: String,
    val avatarUrl: String,
    val score: Double,
    /** 0–99, para enseñar */
    val percent: Int,
    /** rasgos de gusto que compartís (topics/lenguajes) */
    val sharedTaste: List<String>,
    val commonStars: Int,
    /** algunos repos con estrella de los dos, para enseñar */
    val commonStarExamples: List<String>,
    val commonFollowing: Int,
    val followsMe: Boolean,
    val iFollow: Boolean,
)

/**
 * Ordena personas por compatibilidad: parecido de gustos (perfil de sus estrellas contra el tuyo),
 * estrellas en común y gente a la que seguís los dos.
 */
object PeopleRanker {
    fun rank(
        me: Profile,
        myStars: Set<String>,
        myFollowing: Set<String>,
        people: List<PersonData>,
        now: Instant = Instant.now(),
    ): List<PersonMatch> = people.map { p ->
        val theirs = Profile.build(p.starred.map { Signal(it, 1.0, now) }, now)
        val sim = if (me.isEmpty || theirs.isEmpty) 0.0 else Features.cosine(me.positive, theirs.positive).coerceAtLeast(0.0)
        val shared = me.positive.entries
            .filter { it.key.startsWith("t:") || it.key.startsWith("l:") }
            .mapNotNull { (k, v) -> theirs.positive[k]?.let { k to v * it } }
            .sortedByDescending { it.second }
            .map { Features.label(it.first) }
            .distinct().take(3)
        val common = p.starred.filter { it.fullName.lowercase() in myStars }
        val commonFollow = p.following.count { it in myFollowing }
        val score = 0.6 * sim +
            0.25 * (1 - exp(-0.3 * common.size)) +
            0.15 * (1 - exp(-0.35 * commonFollow)) +
            (if (p.followsMe) 0.05 else 0.0)
        PersonMatch(
            login = p.login,
            avatarUrl = p.avatarUrl,
            score = score,
            percent = percent(score),
            sharedTaste = shared,
            commonStars = common.size,
            commonStarExamples = common.take(3).map { it.fullName },
            commonFollowing = commonFollow,
            followsMe = p.followsMe,
            iFollow = p.iFollow,
        )
    }.sortedByDescending { it.score }

    /** Escala la puntuación (≈0–1, normalmente 0,1–0,6) a un porcentaje legible y monótono. */
    fun percent(score: Double): Int = (100 * (1 - exp(-2.5 * score))).roundToInt().coerceIn(0, 99)
}
