package com.david.gitly.core

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PeopleRankerTest {
    private var id = 0L
    private fun repo(name: String, lang: String, vararg topics: String) =
        GhRepo(++id, "o/$name", name, GhOwner("o"), "a $lang project", lang, topics.toList())

    private val now = Instant.parse("2026-12-01T00:00:00Z")
    private val kt1 = repo("compose-ui", "Kotlin", "android", "jetpack-compose")
    private val kt2 = repo("ktor-app", "Kotlin", "android", "kotlin")
    private val kt3 = repo("room-db", "Kotlin", "android", "database")
    private val rs1 = repo("tokio-x", "Rust", "async", "networking")
    private val rs2 = repo("serde-y", "Rust", "serialization")

    private val me = Profile.build(listOf(kt1, kt2, kt3).map { Signal(it, 1.0, now) }, now)
    private val myStars = setOf(kt1.fullName.lowercase(), kt2.fullName.lowercase())

    private fun person(login: String, stars: List<GhRepo>, following: Set<String> = emptySet(), followsMe: Boolean = false) =
        PersonData(login, "", stars, following, followsMe, iFollow = false)

    @Test fun similarTasteRanksFirst() {
        val ranked = PeopleRanker.rank(me, myStars, emptySet(), listOf(
            person("rustacean", listOf(rs1, rs2)),
            person("androider", listOf(kt3, repo("other", "Kotlin", "android"))),
        ), now)
        assertEquals("androider", ranked.first().login)
        assertTrue("android" in ranked.first().sharedTaste)
        assertTrue(ranked.first().percent > ranked.last().percent)
    }

    @Test fun commonStarsAndFollowingCount() {
        val ranked = PeopleRanker.rank(me, myStars, setOf("alice", "bob"), listOf(
            person("x", listOf(kt1, kt2, rs1), following = setOf("alice", "bob", "carol"), followsMe = true),
        ), now)
        val m = ranked.single()
        assertEquals(2, m.commonStars)
        assertEquals(listOf("o/compose-ui", "o/ktor-app"), m.commonStarExamples)
        assertEquals(2, m.commonFollowing)
        assertTrue(m.followsMe)
    }

    @Test fun emptyProfilesDoNotCrash() {
        val m = PeopleRanker.rank(Profile(emptyMap(), emptyMap()), emptySet(), emptySet(), listOf(person("nobody", emptyList())), now).single()
        assertEquals(0, m.percent)
        assertTrue(m.sharedTaste.isEmpty())
    }

    @Test fun percentIsBoundedAndMonotonic() {
        assertEquals(0, PeopleRanker.percent(0.0))
        assertTrue(PeopleRanker.percent(0.2) < PeopleRanker.percent(0.4))
        assertTrue(PeopleRanker.percent(5.0) <= 99)
    }
}
