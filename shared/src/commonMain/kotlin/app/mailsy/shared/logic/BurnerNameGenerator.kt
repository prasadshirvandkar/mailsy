package app.mailsy.shared.logic

import kotlin.random.Random

/**
 * Generates readable burner local-parts in the format `adjective.noun##`
 * (e.g., `loud.heron63`, `fox.ember27`, `slow.river51`).
 */
object BurnerNameGenerator {
    private val adjectives = listOf(
        "loud", "slow", "mint", "calm", "wild", "warm", "cool", "bold",
        "keen", "soft", "swift", "crisp", "pale", "deep", "bright", "still",
    )

    private val nouns = listOf(
        "heron", "river", "lynx", "ember", "cedar", "otter", "plume", "stone",
        "finch", "delta", "cove", "marsh", "spruce", "harbor", "reed", "tide",
    )

    private val validUsernameRegex = Regex("^[a-z0-9._-]+$")

    /** Swift can't see Kotlin default arguments; this gives it `generate()`. */
    fun generate(): String = generate(Random.Default)

    fun generate(random: Random = Random.Default): String {
        val adj = adjectives[random.nextInt(adjectives.size)]
        val noun = nouns[random.nextInt(nouns.size)]
        val digits = random.nextInt(10, 100)
        return "$adj.$noun$digits"
    }

    fun isValidUsername(input: String): Boolean {
        val trimmed = input.trim()
        return trimmed.length in 3..40 && validUsernameRegex.matches(trimmed)
    }
}
