package com.example.data

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.sqrt

data class FeynmanAuditResult(
    val score: Int,
    val flaggedTerms: List<String>,
    val strengths: String,
    val gapPrompt: String
)

data class FermiResult(
    val geometricMean: Double,
    val orderOfMagnitude: Int,
    val formatted: String
)

data class UltradianWindow(
    val label: String,
    val startMinutes: Int,
    val durationMinutes: Int,
    val focusType: String
)

data class MentalModelTemplate(
    val id: String,
    val name: String,
    val thinker: String,
    val summary: String,
    val promptStarter: String
)

object GeniusEngine {
    private val complexBuzzwords = setOf(
        "paradigm", "synergy", "orthogonal", "heuristic", "asymptotic",
        "stochastic", "polymorphic", "thermodynamic", "electromagnetic",
        "exponential", "derivative", "eigenvalue", "epistemology",
        "abstraction", "methodology", "infrastructure", "instantiate",
        "quantum", "relativity", "entanglement"
    )

    private val analogyMarkers = listOf(
        "imagine", "like a", "like an", "think of", "similar to", "for example", "picture", "just like"
    )

    fun analyzeFeynmanExplanation(topic: String, text: String): FeynmanAuditResult {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return FeynmanAuditResult(
                score = 0,
                flaggedTerms = emptyList(),
                strengths = "Start writing your plain-language explanation first.",
                gapPrompt = "Imagine explaining \"${topic.ifBlank { "this concept" }}\" to a curious 10-year-old."
            )
        }
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        val normalizedWords = words.map { it.lowercase().replace(Regex("[^a-z]"), "") }
        val flagged = normalizedWords.filter { it in complexBuzzwords || it.length >= 13 }.distinct().take(6)
        val hasAnalogy = analogyMarkers.any { clean.lowercase().contains(it) }
        val avgLen = words.map { it.length }.average().takeIf { !it.isNaN() } ?: 5.0

        var score = 78
        if (hasAnalogy) score += 14 else score -= 6
        if (words.size in 18..90) score += 8
        if (words.size < 12) score -= 18
        score -= flagged.size * 7
        if (avgLen > 6.5) score -= 8
        score = score.coerceIn(15, 99)

        val strengths = buildString {
            if (hasAnalogy) append("Strong analogy framing! ") else append("Clear direct sentences. ")
            append("${words.size} words (avg ${String.format(java.util.Locale.US, "%.1f", avgLen)} chars/word).")
        }

        val gap = when {
            words.size < 14 -> "Expand with 1 concrete example so someone outside the field immediately sees how it works."
            flagged.isNotEmpty() -> "Replace technical terms (${flagged.take(3).joinToString(", ")}) with everyday physical pictures."
            !hasAnalogy -> "Add an 'Imagine...' or 'Think of it like...' analogy to lock intuition in long-term memory."
            else -> "Crystal clear! Test your mastery by turning the core mechanism into a 3D Flashcard."
        }

        return FeynmanAuditResult(score, flagged, strengths, gap)
    }

    fun computeFermiEstimate(lower: Double, upper: Double): FermiResult {
        val safeLow = lower.coerceAtLeast(0.0001)
        val safeHigh = upper.coerceAtLeast(safeLow)
        val mean = sqrt(safeLow * safeHigh)
        val oom = floor(log10(mean)).toInt()
        val fmt = when {
            mean >= 1_000_000 -> String.format(java.util.Locale.US, "%.2fM", mean / 1_000_000.0)
            mean >= 1_000 -> String.format(java.util.Locale.US, "%.1fK", mean / 1_000.0)
            mean >= 10 -> String.format(java.util.Locale.US, "%.1f", mean)
            else -> String.format(java.util.Locale.US, "%.2f", mean)
        }
        return FermiResult(mean, oom, fmt)
    }

    fun computeUltradianWindows(wakeHour: Int): List<UltradianWindow> {
        val h = wakeHour.coerceIn(4, 12)
        val base = h * 60
        return listOf(
            UltradianWindow("Wave I: Peak Analytical Synthesis", (base + 90).coerceAtMost(1320), 90, "Hardest Math / Physics / System Architecture"),
            UltradianWindow("Recovery Valley I: Sunlight & Hydration", (base + 180).coerceAtMost(1350), 20, "Zero screens — let neural consolidation lock in"),
            UltradianWindow("Wave II: Builder & Creative Flow", (base + 240).coerceAtMost(1320), 90, "Coding, Robotics, Feynman Teach-Back"),
            UltradianWindow("Wave III: Review & Synthesis", (base + 480).coerceAtMost(1320), 60, "Spaced Flashcards, Mistake Audit & Tomorrow Plan")
        )
    }

    fun mentalModelsLibrary(): List<MentalModelTemplate> = listOf(
        MentalModelTemplate(
            id = "mm_einstein",
            name = "Gedankenexperiment (Thought Experiment)",
            thinker = "Albert Einstein",
            summary = "Run an extreme mental simulation—riding a light beam or falling in a sealed elevator—to reveal hidden contradictions before doing math.",
            promptStarter = "Imagine riding along inside the system at extreme speed or scale. What physical rule MUST stay true?"
        ),
        MentalModelTemplate(
            id = "mm_musk_fp",
            name = "First-Principles Stripping",
            thinker = "Elon Musk / Aristotle",
            summary = "Reject reasoning by analogy ('everyone does it this way'). Boil a challenge down to raw atoms, physics, energy, and time cost.",
            promptStarter = "What are the raw physical ingredients and minimum theoretical cost if we rebuilt this from scratch?"
        ),
        MentalModelTemplate(
            id = "mm_feynman",
            name = "The 10-Year-Old Teach-Back",
            thinker = "Richard Feynman",
            summary = "Jargon hides ignorance. Explaining a system without buzzwords exposes exact blind spots in your mental model.",
            promptStarter = "Imagine a curious 10-year-old asking why this works without using any textbook jargon..."
        ),
        MentalModelTemplate(
            id = "mm_inversion",
            name = "Inversion (Guarantee Not Failing)",
            thinker = "Carl Jacobi / Charlie Munger",
            summary = "Instead of only asking how to succeed, list the exact 3 mistakes that guarantee failure—and systematically eliminate them.",
            promptStarter = "What 3 habits or design flaws would guarantee this project fails, and how do we block each one?"
        ),
        MentalModelTemplate(
            id = "mm_second_order",
            name = "Second-Order Consequence Chain",
            thinker = "Howard Marks",
            summary = "Never stop at the immediate outcome ('And then what?'). Trace ripple effects 7 days, 6 months, and 3 years downstream.",
            promptStarter = "First-order effect is immediate relief/speed; second-order effect 3 months later is..."
        ),
        MentalModelTemplate(
            id = "mm_occam",
            name = "Occam's Deletion Razor",
            thinker = "William of Ockham / Musk 5-Step",
            summary = "The best part is no part; the best process is no process. Remove assumptions until only load-bearing truth remains.",
            promptStarter = "Which steps, dependencies, or features can be deleted right now without hurting the core result?"
        )
    )
}
