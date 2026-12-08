package com.example.data.repository

import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

enum class AssistantMode(val label: String, val starterHint: String) {
    EXPLAIN("Explain Topic", "Explain backpropagation in simple terms"),
    SUMMARIZE("Summarize Chapter", "Summarize key points of Thermodynamics"),
    IMPORTANT_QS("Important Questions", "List top 5 exam questions for Calculus"),
    REVISION_NOTES("Revision Notes", "Create crisp revision notes for Organic Chemistry"),
    MCQ_QUIZ("MCQs & Quiz", "Generate 4 practice MCQs on Cell Biology"),
    STRATEGY("Study Strategy", "How should I balance 2 weak subjects before finals?")
}

data class StudyPlanRequest(
    val institutionLevel: String,
    val subjectsAndChapters: String,
    val examDateMillis: Long,
    val availableHoursPerDay: Float,
    val weakSubjects: String,
    val strongSubjects: String,
    val studyGoal: String
)

data class GeneratedSessionBlock(
    val dayOfWeek: Int,
    val title: String,
    val subject: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val isBreak: Boolean
)

data class GeneratedStudyPlan(
    val planTitle: String,
    val dailyAllocationText: String,
    val weeklyScheduleText: String,
    val chapterRevisionText: String,
    val examStrategyText: String,
    val breakPlanText: String,
    val suggestedTimetableBlocks: List<GeneratedSessionBlock>,
    val isSamplePreview: Boolean = true
)

data class AiAssistantReply(
    val content: String,
    val isSamplePreview: Boolean = true
)

/**
 * Single AI repository abstraction. Currently backed by [PlaceholderAiStudyRepository]
 * because Firebase setup was declined; can be swapped to Firebase AI Logic when enabled.
 */
interface AiStudyRepository {
    suspend fun generateStudyPlan(request: StudyPlanRequest): Result<GeneratedStudyPlan>
    suspend fun askStudyAssistant(
        prompt: String,
        mode: AssistantMode,
        contextSummary: String
    ): Result<AiAssistantReply>
}

class PlaceholderAiStudyRepository : AiStudyRepository {

    override suspend fun generateStudyPlan(request: StudyPlanRequest): Result<GeneratedStudyPlan> {
        delay(650)
        val subjects = request.subjectsAndChapters
            .split(",", "\n", ";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf("Core Subject 1", "Core Subject 2") }

        val weakList = request.weakSubjects
            .split(",", ";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val strongList = request.strongSubjects
            .split(",", ";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val totalMinutes = (request.availableHoursPerDay * 60f).roundToInt().coerceIn(60, 720)
        val daysLeft = max(
            1L,
            (request.examDateMillis - System.currentTimeMillis()) / (24 * 60 * 60 * 1000L)
        )
        val formattedDate = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            .format(Date(request.examDateMillis))

        // Weight weak subjects higher for allocation
        val weights = subjects.map { subj ->
            val isWeak = weakList.any { subj.contains(it, ignoreCase = true) || it.contains(subj, ignoreCase = true) }
            val isStrong = strongList.any { subj.contains(it, ignoreCase = true) || it.contains(subj, ignoreCase = true) }
            when {
                isWeak -> 1.5f
                isStrong -> 0.8f
                else -> 1.0f
            }
        }
        val weightSum = weights.sum().coerceAtLeast(1f)
        val allocationLines = subjects.mapIndexed { idx, subj ->
            val mins = ((weights[idx] / weightSum) * totalMinutes).roundToInt().coerceAtLeast(25)
            val tag = when {
                weights[idx] > 1.2f -> "Priority Focus"
                weights[idx] < 0.9f -> "Maintenance Review"
                else -> "Balanced Practice"
            }
            "• $subj: ${mins}m/day ($tag)"
        }.joinToString("\n")

        val weeklyLines = buildString {
            val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            dayNames.forEachIndexed { dayIndex, dayName ->
                val primary = subjects[dayIndex % subjects.size]
                val secondary = subjects[(dayIndex + 1) % subjects.size]
                if (dayIndex == 6) {
                    appendLine("$dayName: Full Mock Review + Weak-Area Flashcards (${request.availableHoursPerDay}h)")
                } else {
                    appendLine("$dayName: Deep Work on $primary + Active Recall on $secondary")
                }
            }
        }.trim()

        val chapterRevision = buildString {
            appendLine("• Spaced Repetition Cycle: Day 1 (Learn) -> Day 3 (Recall) -> Day 7 (Timed Quiz)")
            subjects.forEachIndexed { idx, subj ->
                appendLine("• Phase ${idx + 1} — $subj: Concept map -> 15 practice problems -> Error log")
            }
        }.trim()

        val examStrategy = buildString {
            appendLine("Target: ${request.institutionLevel} • Exam on $formattedDate (~$daysLeft days left)")
            appendLine("Goal: ${request.studyGoal.ifBlank { "Build mastery & exam speed" }}")
            appendLine("• Spend 60% of focus blocks on active problem solving rather than passive re-reading.")
            if (weakList.isNotEmpty()) {
                appendLine("• Tackle ${weakList.joinToString(", ")} in your first high-energy block of the day.")
            }
            if (strongList.isNotEmpty()) {
                appendLine("• Keep ${strongList.joinToString(", ")} sharp with 20-minute timed drills.")
            }
        }.trim()

        val breakPlan =
            "50m Deep Focus -> 10m Screen-Free Break (or 25/5 Pomodoro cycles). Take a 20m recharge break after every 2 study blocks."

        // Build concrete timetable blocks for Monday..Friday so user can apply directly to Calendar
        val blocks = mutableListOf<GeneratedSessionBlock>()
        for (day in 1..5) {
            var cursor = 16 * 60 // Start at 4:00 PM
            val dayPrimary = subjects[(day - 1) % subjects.size]
            val daySecondary = subjects[day % subjects.size]
            val firstBlock = (totalMinutes * 0.45f).roundToInt().coerceIn(30, 120)
            val secondBlock = (totalMinutes * 0.35f).roundToInt().coerceIn(30, 120)

            blocks += GeneratedSessionBlock(
                dayOfWeek = day,
                title = "Deep Focus: $dayPrimary",
                subject = dayPrimary.substringBefore(":").take(24),
                startMinutes = cursor,
                endMinutes = cursor + firstBlock,
                isBreak = false
            )
            cursor += firstBlock

            blocks += GeneratedSessionBlock(
                dayOfWeek = day,
                title = "Recharge Break",
                subject = "Break",
                startMinutes = cursor,
                endMinutes = cursor + 15,
                isBreak = true
            )
            cursor += 15

            blocks += GeneratedSessionBlock(
                dayOfWeek = day,
                title = "Revision & Drills: $daySecondary",
                subject = daySecondary.substringBefore(":").take(24),
                startMinutes = cursor,
                endMinutes = (cursor + secondBlock).coerceAtMost(23 * 60),
                isBreak = false
            )
        }

        return Result.success(
            GeneratedStudyPlan(
                planTitle = "[Sample Plan] ${request.institutionLevel} — ${subjects.first().take(24)}",
                dailyAllocationText = allocationLines,
                weeklyScheduleText = weeklyLines,
                chapterRevisionText = chapterRevision,
                examStrategyText = examStrategy,
                breakPlanText = breakPlan,
                suggestedTimetableBlocks = blocks,
                isSamplePreview = true
            )
        )
    }

    override suspend fun askStudyAssistant(
        prompt: String,
        mode: AssistantMode,
        contextSummary: String
    ): Result<AiAssistantReply> {
        delay(500)
        val topic = prompt.trim().ifBlank { "your topic" }
        val response = when (mode) {
            AssistantMode.EXPLAIN -> """
                [Sample AI Preview — Connect Firebase AI Logic for live Gemini explanations]

                Topic Breakdown: "$topic"

                1. Core Intuition
                Think of this concept as a step-by-step cause-and-effect pipeline: identify the inputs, the transformation rule, and the final output state.

                2. Key Principles to Remember
                • Definition: State the primary rule in one clear sentence before memorizing formulas.
                • Mechanism: Trace one concrete worked example from start to finish.
                • Common Pitfall: Watch out for edge cases and unit conversions during exams.

                3. Quick Check
                Try explaining this idea aloud in 30 seconds without looking at your notes!
            """.trimIndent()

            AssistantMode.SUMMARIZE -> """
                [Sample AI Preview — Connect Firebase AI Logic for live Gemini summaries]

                Chapter Summary for "$topic"

                • Big Picture: Focuses on the foundational principles and how sub-topics connect.
                • 3 High-Yield Takeaways:
                  1. Master the core definitions and diagrams first.
                  2. Compare contrasting mechanisms in a quick 2-column table.
                  3. Practice 5 past-paper questions to lock in application speed.
                • Context noted: $contextSummary
            """.trimIndent()

            AssistantMode.IMPORTANT_QS -> """
                [Sample AI Preview — Connect Firebase AI Logic for live Gemini question generation]

                High-Yield Questions on "$topic"

                1. Define the core principle behind $topic and give one real-world example. (2 marks)
                2. Compare and contrast the two primary approaches or stages in $topic. (5 marks)
                3. Solve a step-by-step numerical or scenario problem applying $topic. (5 marks)
                4. What happens when a key boundary condition or assumption is changed? (3 marks)
                5. Design a quick summary diagram labeling all major components. (5 marks)
            """.trimIndent()

            AssistantMode.REVISION_NOTES -> """
                [Sample AI Preview — Connect Firebase AI Logic for live Gemini revision notes]

                Rapid Revision Sheet — $topic

                • Formula / Rule Anchor: Write the main relationship at the top of your page.
                • Keywords to Include in Answers: Structure, mechanism, constraint, outcome.
                • 5-Minute Drill: Cover your notes -> write 4 bullet points from memory -> verify gaps.
            """.trimIndent()

            AssistantMode.MCQ_QUIZ -> """
                [Sample AI Preview — Connect Firebase AI Logic for live Gemini quizzes]

                Practice Quiz — $topic

                Q1. Which approach yields the highest long-term retention when studying $topic?
                A) Re-reading highlighted text
                B) Active recall & spaced repetition
                C) Copying notes verbatim
                D) Cramming the night before
                Answer: B — Active recall strengthens retrieval pathways.

                Q2. What is the best follow-up after missing a practice problem on $topic?
                A) Skip it and move on
                B) Log the mistake and re-solve after 48 hours
                C) Memorize only the final number
                D) Study twice as long passively
                Answer: B — Spaced error-log review fixes root gaps.
            """.trimIndent()

            AssistantMode.STRATEGY -> """
                [Sample AI Preview — Connect Firebase AI Logic for live Gemini coaching]

                Personalized Study Strategy for "$topic"

                • 50/30/20 Rule: Spend 50% of time on weak subjects, 30% on core practice, 20% on fast revision of strong areas.
                • Daily Cadence: Use two 25-minute Pomodoro blocks before switching topics.
                • Your Context: $contextSummary
            """.trimIndent()
        }

        return Result.success(AiAssistantReply(content = response, isSamplePreview = true))
    }
}
