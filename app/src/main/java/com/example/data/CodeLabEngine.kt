package com.example.data

import kotlin.math.ln
import kotlin.math.roundToLong
import kotlin.random.Random

enum class CalmSoundscapeMode(
    val label: String,
    val subtitle: String,
    val baseSpeed: Float,
    val baseIntensity: Float
) {
    RAIN_LOFI("Lo-Fi Rain Synth", "Soft 72 BPM rain cadence + warm Rhodes wave", 0.8f, 0.68f),
    GAMMA_40HZ("40Hz Deep Code", "Crisp neural gamma flow resonance for architecture", 1.35f, 0.85f),
    OCEAN_BROWN("Brown Noise Surf", "Low-pass calm tide masking external noise", 0.55f, 0.55f),
    NIGHT_TERMINAL("Midnight IDE Hum", "Minimalist quiet focus pulse with steady rhythm", 0.95f, 0.48f)
}

enum class SortAlgorithm(
    val label: String,
    val timeComplexity: String,
    val spaceComplexity: String,
    val summary: String
) {
    BUBBLE("Bubble Sort", "O(n²)", "O(1)", "Adjacent swaps float the largest crystal upward each pass."),
    INSERTION("Insertion Sort", "O(n²) / O(n) nearly sorted", "O(1)", "Builds a calm sorted prefix one element at a time."),
    SELECTION("Selection Sort", "O(n²)", "O(1)", "Scans the remaining tail to lock the exact minimum into place.")
}

data class SortStep(
    val bars: List<Int>,
    val activePair: Set<Int> = emptySet(),
    val sortedIndices: Set<Int> = emptySet(),
    val comparisons: Int = 0,
    val swaps: Int = 0,
    val note: String = "Ready — tap Play or Step"
)

data class BigORow(
    val label: String,
    val complexity: String,
    val operations: Long,
    val barFraction: Float
)

data class CodingPatternChallenge(
    val id: String,
    val category: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class StarterCodeTemplate(
    val title: String,
    val language: String,
    val complexity: String,
    val code: String,
    val notes: String
)

object CodeLabEngine {

    fun generateRandomBars(count: Int = 10): List<Int> {
        val clamped = count.coerceIn(5, 16)
        return List(clamped) { Random.nextInt(15, 99) }
    }

    fun buildSortSteps(initial: List<Int>, algorithm: SortAlgorithm): List<SortStep> {
        val arr = initial.toMutableList()
        val n = arr.size
        val steps = mutableListOf<SortStep>()
        var comps = 0
        var swaps = 0
        val sorted = mutableSetOf<Int>()

        steps += SortStep(arr.toList(), emptySet(), emptySet(), 0, 0, "${algorithm.label}: ${n} elements queued")

        when (algorithm) {
            SortAlgorithm.BUBBLE -> {
                for (i in 0 until n) {
                    var swapped = false
                    for (j in 0 until n - i - 1) {
                        comps += 1
                        steps += SortStep(arr.toList(), setOf(j, j + 1), sorted.toSet(), comps, swaps, "Compare [${arr[j]}] vs [${arr[j + 1]}]")
                        if (arr[j] > arr[j + 1]) {
                            val tmp = arr[j]
                            arr[j] = arr[j + 1]
                            arr[j + 1] = tmp
                            swaps += 1
                            swapped = true
                            steps += SortStep(arr.toList(), setOf(j, j + 1), sorted.toSet(), comps, swaps, "Swap -> ${arr[j]} before ${arr[j + 1]}")
                        }
                    }
                    sorted += (n - 1 - i)
                    if (!swapped) {
                        for (k in 0 until n) sorted += k
                        break
                    }
                }
            }
            SortAlgorithm.INSERTION -> {
                if (n > 0) sorted += 0
                for (i in 1 until n) {
                    val key = arr[i]
                    var j = i - 1
                    steps += SortStep(arr.toList(), setOf(i), sorted.toSet(), comps, swaps, "Insert key [$key] into sorted prefix")
                    while (j >= 0 && arr[j] > key) {
                        comps += 1
                        arr[j + 1] = arr[j]
                        swaps += 1
                        steps += SortStep(arr.toList(), setOf(j, j + 1), sorted.toSet(), comps, swaps, "Shift ${arr[j]} right")
                        j -= 1
                    }
                    if (j >= 0) comps += 1
                    arr[j + 1] = key
                    sorted += i
                    steps += SortStep(arr.toList(), setOf(j + 1), sorted.toSet(), comps, swaps, "Locked [$key] at index ${j + 1}")
                }
            }
            SortAlgorithm.SELECTION -> {
                for (i in 0 until n - 1) {
                    var minIdx = i
                    for (j in i + 1 until n) {
                        comps += 1
                        steps += SortStep(arr.toList(), setOf(minIdx, j), sorted.toSet(), comps, swaps, "Scan min [${arr[minIdx]}] vs [${arr[j]}]")
                        if (arr[j] < arr[minIdx]) {
                            minIdx = j
                        }
                    }
                    if (minIdx != i) {
                        val tmp = arr[i]
                        arr[i] = arr[minIdx]
                        arr[minIdx] = tmp
                        swaps += 1
                    }
                    sorted += i
                    steps += SortStep(arr.toList(), setOf(i), sorted.toSet(), comps, swaps, "Placed min [${arr[i]}] at index $i")
                }
                if (n > 0) sorted += (n - 1)
            }
        }
        steps += SortStep(arr.toList(), emptySet(), (0 until n).toSet(), comps, swaps, "Sorted cleanly in $comps comparisons & $swaps writes!")
        return steps
    }

    fun computeBigORows(n: Int): List<BigORow> {
        val safeN = n.coerceIn(4, 10000).toDouble()
        val logN = (ln(safeN) / ln(2.0)).coerceAtLeast(1.0)
        val nLogN = safeN * logN
        val nSq = safeN * safeN
        val maxLog = ln(nSq + 1.0).coerceAtLeast(1.0)

        fun row(label: String, comp: String, ops: Double): BigORow {
            val frac = (ln(ops + 1.0) / maxLog).toFloat().coerceIn(0.06f, 1f)
            return BigORow(label, comp, ops.roundToLong().coerceAtLeast(1L), frac)
        }

        return listOf(
            row("Hash / Array Lookup", "O(1)", 1.0),
            row("Binary Search", "O(log n)", logN),
            row("Single Linear Pass", "O(n)", safeN),
            row("Merge / TimSort", "O(n log n)", nLogN),
            row("Nested Pair Loop", "O(n²)", nSq)
        )
    }

    fun codingPatternLibrary(): List<CodingPatternChallenge> = listOf(
        CodingPatternChallenge(
            id = "cp_1",
            category = "Sliding Window",
            question = "You need the longest contiguous subarray with sum <= K using positive integers. Which pattern gives O(n) time & O(1) space?",
            options = listOf(
                "Nested loops checking every subarray O(n²)",
                "Two-pointer dynamic Sliding Window expanding right & shrinking left",
                "Sorting the array first in O(n log n)"
            ),
            correctIndex = 1,
            explanation = "With positive numbers, expanding the right pointer only increases sum and shrinking left only decreases it—guaranteeing each element moves at most twice: O(n)."
        ),
        CodingPatternChallenge(
            id = "cp_2",
            category = "Binary Search on Answer",
            question = "You must find the minimum shipping capacity to deliver all packages within D days. Capacity feasibility is monotonic. Best approach?",
            options = listOf(
                "Binary search on the capacity range [maxWeight..totalWeight]",
                "Backtracking over all day splits",
                "Bubble sort the weights descending"
            ),
            correctIndex = 0,
            explanation = "Whenever 'canX(mid)' flips cleanly from false to true once, Binary Search on the answer space solves it in O(n log(sum))."
        ),
        CodingPatternChallenge(
            id = "cp_3",
            category = "Monotonic Stack",
            question = "Finding the 'Next Greater Temperature' for every day in a single linear pass cleanly uses:",
            options = listOf(
                "A min-heap rebuilt per day",
                "A decreasing Monotonic Stack storing unresolved indices",
                "Breadth-First Search from the hottest day"
            ),
            correctIndex = 1,
            explanation = "Each index enters and pops from the monotonic stack once, resolving warmer future days in O(n) amortized time."
        ),
        CodingPatternChallenge(
            id = "cp_4",
            category = "Kotlin Coroutines",
            question = "In a ViewModel coroutine, why should you NEVER blindly catch Throwable/Exception without rethrowing CancellationException?",
            options = listOf(
                "It triggers extra garbage collection",
                "Swallowing CancellationException breaks structured concurrency & leaks scopes",
                "Kotlin refuses to compile Flow collectors"
            ),
            correctIndex = 1,
            explanation = "Structured concurrency cancels child jobs via CancellationException. Always rethrow it so screen exits and sign-outs terminate cleanly."
        ),
        CodingPatternChallenge(
            id = "cp_5",
            category = "Graphs & BFS",
            question = "Which traversal guarantees the shortest path (fewest hops) in an unweighted grid or social graph?",
            options = listOf(
                "Depth-First Search (DFS)",
                "Breadth-First Search (BFS) with a FIFO Queue",
                "Topological Sort"
            ),
            correctIndex = 1,
            explanation = "BFS explores level by level in non-decreasing distance from the source, so the first visit to a node is always shortest."
        ),
        CodingPatternChallenge(
            id = "cp_6",
            category = "Clean Architecture",
            question = "Why keep heavy business rules (like Feynman audit or sorting engine) in pure Kotlin objects instead of inside Composable UI functions?",
            options = listOf(
                "Pure functions are deterministic, fast to unit test, and avoid recomposition lag",
                "Composables cannot execute math operations",
                "Android requires all loops to live in data classes"
            ),
            correctIndex = 0,
            explanation = "Decoupled pure domain logic compiles fast, survives configuration changes, and achieves instant JVM unit-test verification."
        ),
        CodingPatternChallenge(
            id = "cp_7",
            category = "Dynamic Programming",
            question = "When converting exponential recursion (like Climbing Stairs / Coin Change) to O(n) space O(1), what two things do you identify?",
            options = listOf(
                "Base cases + state transition depending only on the last 1–2 subproblems",
                "Hash map collision rate + heap height",
                "Bitmask parity + quickselect pivot"
            ),
            correctIndex = 0,
            explanation = "Once a recurrence only reads dp[i-1] and dp[i-2], two rolling variables replace the entire array!"
        ),
        CodingPatternChallenge(
            id = "cp_8",
            category = "Union-Find (DSU)",
            question = "To dynamically track connected components as edges stream in, which optimization shrinks Disjoint Set Union to near O(1) amortized?",
            options = listOf(
                "Path Compression + Union by Rank/Size",
                "Adjacency Matrix squaring",
                "In-order binary tree flattening"
            ),
            correctIndex = 0,
            explanation = "Path Compression flattens parent chains during find(), keeping tree depth virtually constant across millions of unions."
        )
    )

    fun starterCodeTemplates(): List<StarterCodeTemplate> = listOf(
        StarterCodeTemplate(
            title = "Binary Search (Zero-Bug Template)",
            language = "Kotlin",
            complexity = "O(log n)",
            code = """
fun binarySearch(nums: IntArray, target: Int): Int {
    var lo = 0
    var hi = nums.lastIndex
    while (lo <= hi) {
        val mid = lo + (hi - lo) / 2
        when {
            nums[mid] == target -> return mid
            nums[mid] < target -> lo = mid + 1
            else -> hi = mid - 1
        }
    }
    return -1
}
            """.trimIndent(),
            notes = "Uses lo + (hi - lo) / 2 to prevent integer overflow."
        ),
        StarterCodeTemplate(
            title = "Sliding Window Max Subarray",
            language = "Python",
            complexity = "O(n)",
            code = """
def longest_within_budget(nums: list[int], k: int) -> int:
    left = curr = best = 0
    for right, val in enumerate(nums):
        curr += val
        while curr > k and left <= right:
            curr -= nums[left]
            left += 1
        best = max(best, right - left + 1)
    return best
            """.trimIndent(),
            notes = "Expand right greedily, shrink left calmly until invariant holds."
        ),
        StarterCodeTemplate(
            title = "Coroutine Retry with Exponential Backoff",
            language = "Kotlin",
            complexity = "O(retries)",
            code = """
suspend fun <T> withBackoff(times: Int = 3, block: suspend () -> T): T {
    var delayMs = 250L
    repeat(times - 1) {
        try { return block() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) {
            delay(delayMs)
            delayMs *= 2
        }
    }
    return block()
}
            """.trimIndent(),
            notes = "Respects CancellationException for clean lifecycle teardown."
        ),
        StarterCodeTemplate(
            title = "Debounced Search Flow Hook",
            language = "TypeScript",
            complexity = "O(1) per emit",
            code = """
export function debounce<T extends (...args: any[]) => void>(
  fn: T,
  waitMs = 250
) {
  let timer: ReturnType<typeof setTimeout> | undefined;
  return (...args: Parameters<T>) => {
    clearTimeout(timer);
    timer = setTimeout(() => fn(...args), waitMs);
  };
}
            """.trimIndent(),
            notes = "Keeps search inputs smooth without flooding backend queries."
        )
    )
}
