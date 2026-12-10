package com.training.trackplanner.data

import java.util.Locale

/**
 * Searches literal characters, not edit distance or character permutations.
 * Whitespace is ignored for a contiguous match; otherwise all whitespace-
 * delimited terms must occur somewhere in the candidate, in any order.
 */
enum class ExerciseSearchMode { NAME, EXACT, ALL }

object ExerciseSearchMatcher {
    /** Rank only names, not metadata. Exact ignores whitespace/case, not extra words. */
    fun nameRank(names: Collection<String>, query: String): Int {
        val q = compact(query)
        if (q.isEmpty()) return 0
        val normalized = names.map(::compact)
        return when {
            normalized.any { it == q } -> 0
            normalized.any { it.startsWith(q) } -> 1
            names.any { matches(it, query) } -> 2
            else -> 3
        }
    }

    fun matchesMode(names: Collection<String>, query: String, mode: ExerciseSearchMode,
        metadataMatches: () -> Boolean): Boolean {
        if (compact(query).isEmpty()) return true
        val rank = nameRank(names, query)
        return when (mode) {
            ExerciseSearchMode.NAME -> rank < 3
            ExerciseSearchMode.EXACT -> rank == 0
            ExerciseSearchMode.ALL -> rank < 3 || metadataMatches()
        }
    }

    private fun compact(value: String): String =
        value.lowercase(Locale.ROOT).filterNot(Char::isWhitespace)

    fun matches(candidate: String, query: String): Boolean {
        val normalized = compact(query)
        if (normalized.isEmpty()) return true
        val target = compact(candidate)
        if (target.contains(normalized)) return true
        val terms = query.trim().split(Regex("\\s+")).map(::compact).filter(String::isNotEmpty)
        return terms.isNotEmpty() && terms.all(target::contains)
    }

    /** AND across terms and OR across approved searchable fields. */
    fun matchesAny(candidates: Collection<String>, query: String): Boolean {
        if (compact(query).isEmpty()) return true
        val terms = query.trim().split(Regex("\\s+")).map(::compact).filter(String::isNotEmpty)
        val targets = candidates.map(::compact)
        return targets.any { it.contains(compact(query)) } ||
            terms.isNotEmpty() && terms.all { term -> targets.any { it.contains(term) } }
    }
}
