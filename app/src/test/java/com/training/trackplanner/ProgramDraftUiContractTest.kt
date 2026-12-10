package com.training.trackplanner

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProgramDraftUiContractTest {
    @Test fun generatedEditorUsesOneLazyListAndFixedFooter() {
        val screen = File("src/main/java/com/training/trackplanner/PlanScreen.kt").readText()
        val preview = File("src/main/java/com/training/trackplanner/PlanGeneratedPreview.kt").readText()
        val legacy = File("src/main/java/com/training/trackplanner/LegacyAutoPreview.kt").readText()
        assertTrue(screen.contains("rememberProgramSkeletonPreviewContent("))
        assertTrue(screen.contains("previewContent?.invoke(this)"))
        assertTrue(screen.contains("program-editor-footer"))
        assertTrue(preview.contains("items(dayItems, key ="))
        assertTrue(preview.contains("verticalScroll(rememberScrollState()).imePadding()"))
        assertTrue(legacy.contains("verticalScroll(rememberScrollState()).imePadding()"))
    }

    @Test fun programListHasDraftResumeAndManualSaveAndThreeSecondDebouncedAutosave() {
        val screen = File("src/main/java/com/training/trackplanner/PlanScreen.kt").readText()
        assertTrue(screen.contains("임시저장한 곳에서 계속하기"))
        assertTrue(screen.contains("마지막 수정:"))
        assertTrue(screen.contains("Text(\"임시저장\")"))
        assertTrue(screen.contains("snapshotFlow { if (loadedState) currentSnapshot else null }"))
        assertTrue(screen.contains(".collectLatest { edited ->"))
        assertTrue(screen.contains("delay(ProgramDraftIdentity.AUTO_SAVE_DEBOUNCE_MILLIS)"))
        assertTrue(screen.contains("deleteProgramDraftAfterFinalSave(draftId)"))
    }
}
