package com.example.data

import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

enum class MathBlitzMode(val label: String) {
    ARITHMETIC("Rapid Mental Math"),
    POWERS("Squares & Roots"),
    FERMI("Fermi Order Bounds")
}

data class MathChallenge(
    val prompt: String,
    val correctAnswer: Int,
    val options: List<Int>,
    val hint: String
)

data class LogicChallenge(
    val id: String,
    val category: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class RelativityTelemetry(
    val beta: Double,
    val lorentzGamma: Double,
    val travelerMinutesPerEarthHour: Double,
    val lengthContractionPercent: Double,
    val regimeLabel: String
)

data class RocketDeltaVResult(
    val deltaVMetersPerSec: Double,
    val deltaVKmPerSec: Double,
    val massRatio: Double,
    val missionClass: String
)

data class UniversalConstant(
    val id: String,
    val symbol: String,
    val name: String,
    val valueText: String,
    val domain: String,
    val intuition: String
)

data class CrossDomainSynthesis(
    val domainA: String,
    val domainB: String,
    val challengePrompt: String,
    val bridgeHint: String
)

object PolymathEngine {

    fun generateMathChallenge(mode: MathBlitzMode, rng: Random = Random.Default): MathChallenge {
        return when (mode) {
            MathBlitzMode.ARITHMETIC -> {
                val a = rng.nextInt(12, 48)
                val b = rng.nextInt(7, 29)
                val op = rng.nextInt(3)
                val (prompt, ans, hint) = when (op) {
                    0 -> Triple("$a + $b × 2 = ?", a + b * 2, "Multiply $b × 2 = ${b * 2} first, then add $a.")
                    1 -> Triple("$a × $b = ?", a * b, "Split $b into tens + ones: $a×${(b / 10) * 10} + $a×${b % 10}.")
                    else -> {
                        val mult = rng.nextInt(6, 18)
                        val div = rng.nextInt(3, 14)
                        val prod = mult * div
                        Triple("$prod ÷ $div + 15 = ?", mult + 15, "$prod ÷ $div = $mult, plus 15.")
                    }
                }
                MathChallenge(prompt, ans, buildOptions(ans, rng), hint)
            }

            MathBlitzMode.POWERS -> {
                val base = rng.nextInt(11, 26)
                val type = rng.nextInt(2)
                if (type == 0) {
                    val ans = base * base
                    MathChallenge(
                        prompt = "${base}² = ?",
                        correctAnswer = ans,
                        options = buildOptions(ans, rng, spread = 24),
                        hint = "Use (a+b)²: (${base - base % 10} + ${base % 10})²."
                    )
                } else {
                    val sq = base * base
                    MathChallenge(
                        prompt = "√$sq + 10 = ?",
                        correctAnswer = base + 10,
                        options = buildOptions(base + 10, rng, spread = 6),
                        hint = "Notice ${base}² ends with ${(base * base) % 10}."
                    )
                }
            }

            MathBlitzMode.FERMI -> {
                val scenarios = listOf(
                    Triple("Seconds in 1 full day (nearest K)?", 86, "24 × 3600 = 86,400s ≈ 86K."),
                    Triple("Hours in 1 leap year?", 8784, "366 × 24 = 8,784 hours."),
                    Triple("Heartbeats in 1 hour at 70 bpm?", 4200, "70 × 60 = 4,200 beats."),
                    Triple("Meters light travels in 1 microsecond?", 300, "3×10^8 m/s × 10^-6 s = 300 meters."),
                    Triple("Minutes in 1 full week?", 10080, "7 × 24 × 60 = 10,080 minutes.")
                )
                val pick = scenarios[rng.nextInt(scenarios.size)]
                MathChallenge(
                    prompt = pick.first,
                    correctAnswer = pick.second,
                    options = buildOptions(pick.second, rng, spread = maxOf(12, pick.second / 5)),
                    hint = pick.third
                )
            }
        }
    }

    private fun buildOptions(correct: Int, rng: Random, spread: Int = 14): List<Int> {
        val set = linkedSetOf(correct)
        while (set.size < 4) {
            val delta = rng.nextInt(-spread, spread + 1).takeIf { it != 0 } ?: 4
            val candidate = (correct + delta).coerceAtLeast(1)
            set.add(candidate)
        }
        return set.shuffled(rng)
    }

    fun logicChallengesLibrary(): List<LogicChallenge> = listOf(
        LogicChallenge(
            id = "log_1",
            category = "First Principles",
            question = "An electric battery pack costs $600/kWh. First-principles atom math shows lithium, nickel, and carbon inside cost $82/kWh. What is the real breakthrough conclusion?",
            options = listOf(
                "Battery packs can never drop below $500/kWh",
                "The gap is manufacturing & assembly engineering, not raw physics",
                "Lithium is more expensive than gold per kilogram"
            ),
            correctIndex = 1,
            explanation = "If raw constituent atoms cost ~$82/kWh, physics permits dramatic cost reduction via smarter factory design."
        ),
        LogicChallenge(
            id = "log_2",
            category = "Bayesian Reasoning",
            question = "A rare bug occurs in 1% of sensor modules. A diagnostic test catches 99% of real bugs, with a 5% false-alarm rate. If a module tests positive, is it more likely broken or healthy?",
            options = listOf(
                "99% certain it is broken",
                "Still more likely healthy (~17% broken) due to low 1% base rate",
                "Exactly 50/50"
            ),
            correctIndex = 1,
            explanation = "Out of 1,000 sensors: ~10 are truly broken (10 true positives), while ~50 healthy ones trigger false alarms (10/60 ≈ 16.7%)."
        ),
        LogicChallenge(
            id = "log_3",
            category = "Survivorship Bias",
            question = "Returned planes had heavy bullet holes on wings and tail, almost none on the engine cockpit. Where should engineers add armor?",
            options = listOf(
                "The wings where most bullet holes appear",
                "The engine & cockpit, because planes hit there never made it back",
                "Remove armor everywhere for speed"
            ),
            correctIndex = 1,
            explanation = "Abraham Wald's classic insight: we only observed survivors. Missing hits on engines meant hits there were fatal."
        ),
        LogicChallenge(
            id = "log_4",
            category = "Relativity Intuition",
            question = "Two twin astronauts synchronize watches. Twin A orbits at 0.87c (gamma ≈ 2.0) for 10 Earth years while Twin B stays on Earth. When A returns, who aged less?",
            options = listOf(
                "Twin A who accelerated and traveled at 0.87c (~5 years aged)",
                "Twin B on Earth",
                "Both aged identically"
            ),
            correctIndex = 0,
            explanation = "Proper time along an accelerated round-trip worldline is shorter; at gamma=2, Twin A experiences half the elapsed time."
        ),
        LogicChallenge(
            id = "log_5",
            category = "Musk 5-Step Algorithm",
            question = "Before automating a tedious robotics calibration step, what MUST you try first?",
            options = listOf(
                "Write complex automation scripts immediately",
                "Question whether the requirement exists and delete unnecessary steps first",
                "Buy faster motors"
            ),
            correctIndex = 1,
            explanation = "The most common engineering error is optimizing or automating something that shouldn't exist at all."
        ),
        LogicChallenge(
            id = "log_6",
            category = "Compounding Systems",
            question = "If you improve core skill clarity by +1% every study cycle vs decaying -1%, roughly how big is the ratio after 100 compounding cycles?",
            options = listOf(
                "About 2x better",
                "About 7.4x better (2.70 vs 0.366)",
                "Exactly 100x better"
            ),
            correctIndex = 1,
            explanation = "1.01^100 ≈ 2.705 while 0.99^100 ≈ 0.366 — compounding creates a ~7.4x divergence from tiny daily habits."
        )
    )

    fun computeRelativityTelemetry(betaInput: Double): RelativityTelemetry {
        val beta = betaInput.coerceIn(0.0, 0.995)
        val gamma = 1.0 / sqrt((1.0 - beta * beta).coerceAtLeast(1e-6))
        val dilatedMins = 60.0 / gamma
        val contraction = (1.0 - (1.0 / gamma)) * 100.0
        val regime = when {
            beta < 0.15 -> "Newtonian Everyday Regime"
            beta < 0.60 -> "High-Energy Relativistic Regime"
            beta < 0.90 -> "Deep Time-Dilation Horizon"
            else -> "Near-Light Photon Frontier"
        }
        return RelativityTelemetry(beta, gamma, dilatedMins, contraction, regime)
    }

    fun computeRocketDeltaV(ispSeconds: Double, wetMassKg: Double, dryMassKg: Double): RocketDeltaVResult {
        val g0 = 9.80665
        val safeDry = dryMassKg.coerceAtLeast(1.0)
        val safeWet = wetMassKg.coerceAtLeast(safeDry + 0.1)
        val ratio = safeWet / safeDry
        val dv = ispSeconds.coerceIn(50.0, 5000.0) * g0 * ln(ratio)
        val dvKm = dv / 1000.0
        val mission = when {
            dvKm >= 11.2 -> "Interplanetary / Escape Trajectory"
            dvKm >= 9.3 -> "Low Earth Orbit (LEO) Capable"
            dvKm >= 3.5 -> "Upper Stage / Lunar Transfer Burn"
            else -> "Suborbital / Micro-Hopper Prototype"
        }
        return RocketDeltaVResult(dv, dvKm, ratio, mission)
    }

    fun universalConstantsLibrary(): List<UniversalConstant> = listOf(
        UniversalConstant("uc_c", "c", "Speed of Light in Vacuum", "299,792,458 m/s", "Relativity", "Universal cosmic speed limit binding space and time together (E = mc²)."),
        UniversalConstant("uc_h", "h", "Planck Constant", "6.626 × 10⁻³⁴ J·s", "Quantum", "Smallest discrete packet relating photon energy to frequency (E = hf)."),
        UniversalConstant("uc_g", "G", "Gravitational Constant", "6.674 × 10⁻¹¹ N·m²/kg²", "Astrophysics", "Sets the strength of orbital gravity from falling apples to galaxies."),
        UniversalConstant("uc_kb", "k_B", "Boltzmann Constant", "1.3806 × 10⁻²³ J/K", "Thermodynamics", "Bridges single-molecule kinetic jiggles with macroscopic temperature & entropy."),
        UniversalConstant("uc_phi", "φ", "Golden Ratio", "1.6180339887...", "Mathematics", "Self-similar proportion appearing in Fibonacci spirals, phyllotaxis, and architecture."),
        UniversalConstant("uc_e", "e", "Euler's Constant", "2.7182818284...", "Calculus & Growth", "Natural base of continuous compounding—when rate of growth equals current size."),
        UniversalConstant("uc_alpha", "α", "Fine-Structure Constant", "≈ 1 / 137.036", "Quantum Electrodynamics", "Dimensionless measure of how strongly electrons couple to photons of light."),
        UniversalConstant("uc_g0", "g₀", "Standard Earth Gravity", "9.80665 m/s²", "Rocketry & Mechanics", "Reference surface acceleration used in Tsiolkovsky rocket Δv calculations.")
    )

    fun spinCrossDomainSynthesis(rng: Random = Random.Default): CrossDomainSynthesis {
        val pairs = listOf(
            CrossDomainSynthesis("Quantum Physics", "UI & Product Design", "How could 'uncertainty & progressive collapse' make study flashcards less stressful?", "Show gentle confidence ranges until the user flips the card—just like wave collapse on observation."),
            CrossDomainSynthesis("Rocket Propellant Ratios", "Daily Time Management", "If every unused task acts like dead dry-mass reducing Δv, what should you jettison today?", "Drop 2 low-impact chores before starting your 90-min deep focus burn."),
            CrossDomainSynthesis("Biological Evolution", "Robotics Sensors", "How would you design an ultrasonic rover that adapts its own filter parameters?", "Run 3 test passes, keep whichever filter cuts jitter most, and mutate slightly."),
            CrossDomainSynthesis("Musical Counterpoint", "Software Architecture", "What separates clean asynchronous Coroutines/Flows from noisy tangled callbacks?", "Independent rhythm lines harmonizing through predictable StateFlow chords."),
            CrossDomainSynthesis("Stoic Philosophy", "10-Year Startups", "How do you hold 10-year moonshot ambition without daily anxiety?", "Attach 100% intensity to today's 90m controllable sprint; detach ego from short-term noise.")
        )
        return pairs[rng.nextInt(pairs.size)]
    }

    fun computeCompoundingCurve(
        initialBase: Double,
        monthlyContribution: Double,
        annualRatePercent: Double,
        years: Int = 10
    ): List<Pair<Int, Double>> {
        val r = (annualRatePercent / 100.0).coerceIn(0.0, 1.0)
        val monthlyR = r / 12.0
        val points = mutableListOf(0 to initialBase)
        var current = initialBase
        for (yr in 1..years) {
            repeat(12) {
                current = current * (1.0 + monthlyR) + monthlyContribution
            }
            points.add(yr to current)
        }
        return points
    }
}
