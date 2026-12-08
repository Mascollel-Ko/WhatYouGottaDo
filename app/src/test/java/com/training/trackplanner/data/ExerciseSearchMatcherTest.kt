package com.training.trackplanner.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSearchMatcherTest {
    @Test fun nameExactAndIntegratedSearchAreDistinct() {
        val legPress = listOf("레그 프레스")
        val squat = listOf("바벨 스쿼트", "Barbell Squat")
        assertFalse(ExerciseSearchMatcher.matchesMode(legPress, "스쿼트", ExerciseSearchMode.NAME) { true })
        assertTrue(ExerciseSearchMatcher.matchesMode(legPress, "스쿼트", ExerciseSearchMode.ALL) { true })
        assertTrue(ExerciseSearchMatcher.matchesMode(squat, "스쿼트", ExerciseSearchMode.NAME) { false })
        assertFalse(ExerciseSearchMatcher.matchesMode(squat, "스쿼트", ExerciseSearchMode.EXACT) { true })
        assertTrue(ExerciseSearchMatcher.matchesMode(squat, "BARBELL SQUAT", ExerciseSearchMode.EXACT) { false })
        assertTrue(ExerciseSearchMatcher.matchesMode(squat, "바벨스쿼트", ExerciseSearchMode.EXACT) { false })
        assertTrue(ExerciseSearchMatcher.matchesMode(squat, "", ExerciseSearchMode.EXACT) { false })
        assertTrue(ExerciseSearchMatcher.nameRank(listOf("스쿼트"), "스쿼트") <
            ExerciseSearchMatcher.nameRank(listOf("스쿼트 점프"), "스쿼트"))
        assertTrue(ExerciseSearchMatcher.nameRank(listOf("스쿼트 점프"), "스쿼트") <
            ExerciseSearchMatcher.nameRank(squat, "스쿼트"))
        assertTrue(ExerciseSearchMatcher.nameRank(squat, "스쿼트") <
            ExerciseSearchMatcher.nameRank(legPress, "스쿼트"))
    }

    @Test fun whitespaceAndWordOrderAreFlexibleWithoutCharacterPermutations() {
        assertTrue(ExerciseSearchMatcher.matches("데드 버그", "데드버그"))
        assertTrue(ExerciseSearchMatcher.matches("데드버그", "데드 버그"))
        assertTrue(ExerciseSearchMatcher.matches("원암 덤벨 로우", "로우 원암"))
        assertTrue(ExerciseSearchMatcher.matches("원암 덤벨 로우", "덤벨 원암"))
        assertFalse(ExerciseSearchMatcher.matches("데드버그", "드데그버"))
        assertFalse(ExerciseSearchMatcher.matches("원암 덤벨 로우", "로암 원우"))
    }

    @Test fun differentMetadataFieldsCanSatisfyDifferentTerms() {
        assertTrue(ExerciseSearchMatcher.matchesAny(listOf("원암 로우", "수평 당기기", "덤벨"), "덤벨 로우"))
        assertFalse(ExerciseSearchMatcher.matchesAny(listOf("스쿼트", "수직 당기기"), "덤벨 로우"))
    }
}
