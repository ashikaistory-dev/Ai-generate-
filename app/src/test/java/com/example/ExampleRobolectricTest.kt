package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.AssistantMode
import com.example.data.repository.PlaceholderAiStudyRepository
import com.example.data.repository.StudyPlanRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Study Flow AI", appName)
  }

  @Test
  fun `placeholder ai repository generates structured sample plan and reply`() = runTest {
    val repo = PlaceholderAiStudyRepository()
    val planResult = repo.generateStudyPlan(
      StudyPlanRequest(
        institutionLevel = "Computer Science Year 2",
        subjectsAndChapters = "Algorithms, Calculus",
        examDateMillis = System.currentTimeMillis() + 14 * 24 * 60 * 60 * 1000L,
        availableHoursPerDay = 4f,
        weakSubjects = "Calculus",
        strongSubjects = "Algorithms",
        studyGoal = "Ace midterms"
      )
    )
    assertTrue(planResult.isSuccess)
    val plan = planResult.getOrThrow()
    assertTrue(plan.isSamplePreview)
    assertTrue(plan.suggestedTimetableBlocks.isNotEmpty())

    val replyResult = repo.askStudyAssistant(
      prompt = "Explain dynamic programming",
      mode = AssistantMode.EXPLAIN,
      contextSummary = "2 pending tasks"
    )
    assertTrue(replyResult.isSuccess)
    assertTrue(replyResult.getOrThrow().isSamplePreview)
  }
}
