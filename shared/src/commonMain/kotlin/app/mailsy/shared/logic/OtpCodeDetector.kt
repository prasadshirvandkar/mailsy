package app.mailsy.shared.logic

import app.mailsy.shared.model.VerificationCode

/**
 * Extracts one-time verification codes from email subjects and bodies while
 * rejecting years, prices, phone numbers, order numbers, card endings, and URLs.
 */
object OtpCodeDetector {

    private val urlRegex = Regex("""https?://\S+|www\.\S+""", RegexOption.IGNORE_CASE)
    private val emailRegex = Regex("""[\w.+-]+@[\w-]+\.[\w.-]+""")
    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val priceRegex = Regex("""[$€£¥]\s?\d[\d,]*(?:\.\d{1,2})?""")
    private val phoneRegex = Regex("""(?:\+?\d{1,3}[\s.-]?)?\(?\d{3}\)?[\s.-]\d{3}[\s.-]\d{4}""")
    private val cardEndingRegex = Regex("""(?:card|ending\s+in|last\s+4|digits|xxxx|\*{4})\s*[:#-]?\s*\d{4}\b""", RegexOption.IGNORE_CASE)
    private val orderNumberRegex = Regex("""(?:order|invoice|receipt|ticket|tracking|case|ref|reference|confirmation)\s*(?:#|no\.?|number|id)?\s*[:#-]?\s*[A-Z0-9-]{4,16}\b""", RegexOption.IGNORE_CASE)
    private val addressZipRegex = Regex("""\b[A-Z]{2}\s+\d{5}(?:-\d{4})?\b""")

    private val keywordRegex = Regex(
        """\b(code|verification|verify|otp|passcode|pin|one[- ]time|security\s+code|login\s+code|sign[- ]?in\s+code|auth(?:entication)?\s+code|confirmation\s+code|2fa|mfa)\b""",
        RegexOption.IGNORE_CASE,
    )

    // Matches 4-8 digits (optionally split by one space or hyphen, e.g. "482 910" or "482-910")
    // OR 6-8 uppercase alphanumeric tokens containing at least one digit (e.g. "A7K9M2" or "AB3-9XY")
    private val candidateRegex = Regex(
        """(?<![A-Za-z0-9])(\d{3,4}[ -]\d{3,4}|\d{4,8}|[A-Z0-9]{3,4}-[A-Z0-9]{3,4}|[A-Z0-9]{6,8})(?![A-Za-z0-9])"""
    )

    private val yearRegex = Regex("""^(19|20)\d{2}$""")

    fun detect(subject: String, body: String): VerificationCode? {
        // Check subject first, then cleaned body
        findInText(subject)?.let { return it }

        val cleanedBody = cleanText(body)
        if (keywordRegex.containsMatchIn(subject)) {
            // If subject strongly indicates a code, also check standalone prominent codes in body
            findInText(cleanedBody, subjectHasKeyword = true)?.let { return it }
        }
        return findInText(cleanedBody, subjectHasKeyword = false)
    }

    private fun cleanText(raw: String): String {
        return raw
            .replace(htmlTagRegex, " ")
            .replace("&nbsp;", " ")
            .replace(urlRegex, " ")
            .replace(emailRegex, " ")
            .replace(phoneRegex, " ")
            .replace(priceRegex, " ")
            .replace(cardEndingRegex, " ")
            .replace(orderNumberRegex, " ")
            .replace(addressZipRegex, " ")
    }

    private fun findInText(text: String, subjectHasKeyword: Boolean = false): VerificationCode? {
        if (text.isBlank()) return null

        val keywordRanges = keywordRegex.findAll(text).map { it.range }.toList()
        if (keywordRanges.isEmpty() && !subjectHasKeyword) return null

        val candidates = candidateRegex.findAll(text).toList()
        var bestCandidate: Pair<Int, String>? = null // (distance, rawToken)

        for (match in candidates) {
            val token = match.value
            val normalized = token.replace(" ", "").replace("-", "")

            if (!isValidCodeShape(normalized, token)) continue

            // Reject standalone 4-digit years like 2024, 2025, 2026 unless preceded immediately by "code:"
            if (yearRegex.matches(normalized)) {
                val prefixWindow = text.substring(maxOf(0, match.range.first - 20), match.range.first)
                if (!Regex("""(?:code|pin|otp|passcode)\s*(?:is|:)\s*$""", RegexOption.IGNORE_CASE).containsMatchIn(prefixWindow)) {
                    continue
                }
            }

            // Compute distance to nearest keyword
            val minDistance = if (keywordRanges.isNotEmpty()) {
                keywordRanges.minOf { kw ->
                    when {
                        match.range.first >= kw.last -> match.range.first - kw.last
                        kw.first >= match.range.last -> kw.first - match.range.last
                        else -> 0
                    }
                }
            } else {
                // Subject had keyword; accept prominent code within first 240 chars of body
                if (match.range.first <= 240) 80 else Int.MAX_VALUE
            }

            if (minDistance <= 120) {
                // Prefer closer candidates; prefer pure digits slightly over alphanumeric at equal distance
                val penalty = if (normalized.all { it.isDigit() }) 0 else 15
                val score = minDistance + penalty
                if (bestCandidate == null || score < bestCandidate.first) {
                    bestCandidate = score to token
                }
            }
        }

        return bestCandidate?.second?.let { VerificationCode.fromRaw(it) }
    }

    private fun isValidCodeShape(normalized: String, original: String): Boolean {
        if (normalized.all { it.isDigit() }) {
            return normalized.length in 4..8
        }
        // Alphanumeric: must be 6-8 chars, all uppercase + digits, at least one digit AND at least one letter
        if (normalized.length !in 6..8) return false
        val hasDigit = normalized.any { it.isDigit() }
        val hasUpper = normalized.any { it in 'A'..'Z' }
        val allValid = normalized.all { it.isDigit() || it in 'A'..'Z' }
        // Avoid ordinary English all-caps words without digits
        return hasDigit && hasUpper && allValid && !original.contains(" ")
    }
}
