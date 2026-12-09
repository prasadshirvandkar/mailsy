package app.mailsy.shared

import app.mailsy.shared.logic.OtpCodeDetector
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OtpCodeDetectorTest {

    // --- Positive samples (22 cases) ---

    @Test
    fun detectsSixDigitSpacedCode() {
        val code = OtpCodeDetector.detect("Your verification code", "Enter this code to finish signing in: 482 910. Expires in 15 minutes.")
        assertEquals("482910", code?.raw)
        assertEquals("482 910", code?.formatted)
    }

    @Test
    fun detectsSixDigitContiguousCode() {
        val code = OtpCodeDetector.detect("GitHub login", "Your one-time verification code is 739204.")
        assertEquals("739204", code?.raw)
        assertEquals("739 204", code?.formatted)
    }

    @Test
    fun detectsSixDigitHyphenatedCode() {
        val code = OtpCodeDetector.detect("Sign-in code", "Use passcode 519-842 to continue.")
        assertEquals("519842", code?.raw)
        assertEquals("519 842", code?.formatted)
    }

    @Test
    fun detectsFourDigitPin() {
        val code = OtpCodeDetector.detect("Your PIN", "Your temporary PIN is 8421.")
        assertEquals("8421", code?.raw)
    }

    @Test
    fun detectsFiveDigitCode() {
        val code = OtpCodeDetector.detect("Verification", "Your OTP code: 90412")
        assertEquals("90412", code?.raw)
    }

    @Test
    fun detectsSevenDigitCode() {
        val code = OtpCodeDetector.detect("Security code", "Enter 8392014 to verify your account.")
        assertEquals("8392014", code?.raw)
    }

    @Test
    fun detectsEightDigitCode() {
        val code = OtpCodeDetector.detect("Your 2FA code", "Your 2FA verification code is 4829 1034.")
        assertEquals("48291034", code?.raw)
        assertEquals("4829 1034", code?.formatted)
    }

    @Test
    fun detectsCodeInSubjectOnly() {
        val code = OtpCodeDetector.detect("391048 is your confirmation code", "Thanks for signing up.")
        assertEquals("391048", code?.raw)
    }

    @Test
    fun detectsAlphanumericSixCharCode() {
        val code = OtpCodeDetector.detect("Verify your email", "Your verification code is A7K9M2.")
        assertEquals("A7K9M2", code?.raw)
    }

    @Test
    fun detectsAlphanumericHyphenatedCode() {
        val code = OtpCodeDetector.detect("Login passcode", "Enter passcode AB3-9XY on the login screen.")
        assertEquals("AB39XY", code?.raw)
    }

    @Test
    fun detectsAlphanumericEightCharCode() {
        val code = OtpCodeDetector.detect("MFA verification", "Authentication code: K9M2P4Q8")
        assertEquals("K9M2P4Q8", code?.raw)
    }

    @Test
    fun detectsCodeInsideHtmlBody() {
        val html = "<div><h2>Verification code</h2><p>Use <strong>604 118</strong> to verify.</p></div>"
        val code = OtpCodeDetector.detect("Confirm login", html)
        assertEquals("604118", code?.raw)
    }

    @Test
    fun detectsCodeWhenKeywordIsInSubjectAndCodeInBody() {
        val code = OtpCodeDetector.detect("Your verification code", "Finish signing in\n\n482 910\n\nExpires in 15 minutes.")
        assertEquals("482910", code?.raw)
    }

    @Test
    fun detectsCodeIgnoringEarlierUrlWithDigits() {
        val body = "Visit https://example.com/verify/99887766 or enter verification code 120455."
        val code = OtpCodeDetector.detect("Verify account", body)
        assertEquals("120455", code?.raw)
    }

    @Test
    fun detectsCodeIgnoringPriceInSameEmail() {
        val body = "Your \$12.00 trial starts after you enter verification code 551092."
        val code = OtpCodeDetector.detect("Confirm trial", body)
        assertEquals("551092", code?.raw)
    }

    @Test
    fun detectsCodeIgnoringCardEnding() {
        val body = "Card ending in 4242. Enter security code 884210 to authorize."
        val code = OtpCodeDetector.detect("Authorize payment", body)
        assertEquals("884210", code?.raw)
    }

    @Test
    fun detectsCodeIgnoringPhoneNumber() {
        val body = "Need help? Call +1 (415) 555-0199. Your OTP is 314159."
        val code = OtpCodeDetector.detect("Login OTP", body)
        assertEquals("314159", code?.raw)
    }

    @Test
    fun detectsCodeIgnoringOrderNumber() {
        val body = "Order #984712 confirmation. Your pickup passcode is 7742."
        val code = OtpCodeDetector.detect("Order ready", body)
        assertEquals("7742", code?.raw)
    }

    @Test
    fun detectsExplicitYearLikePin() {
        val code = OtpCodeDetector.detect("Temporary PIN", "Your temporary PIN is 2026.")
        assertEquals("2026", code?.raw)
    }

    @Test
    fun detectsSlackStyleCode() {
        val code = OtpCodeDetector.detect("Slack confirmation code: 639-201", "Enter this code in your workspace.")
        assertEquals("639201", code?.raw)
    }

    @Test
    fun detectsNotionStyleCode() {
        val code = OtpCodeDetector.detect("Your temporary Notion login code", "Copy and paste this temporary login code: 849201")
        assertEquals("849201", code?.raw)
    }

    @Test
    fun detectsDiscordStyleCode() {
        val code = OtpCodeDetector.detect("Verify login location", "Your 6-digit verification code: 294817")
        assertEquals("294817", code?.raw)
    }

    // --- Negative samples (14 cases — must return null) ---

    @Test
    fun ignoresStripeReceiptWithPriceAndCardEnding() {
        val code = OtpCodeDetector.detect(
            "Your receipt from Northbeam Studio",
            "\$12.00 paid with the card ending in 4242. Receipt #884920."
        )
        assertNull(code)
    }

    @Test
    fun ignoresYearInNewsletter() {
        val code = OtpCodeDetector.detect("Welcome to 2026", "Copyright 2026 Acme Corp. All rights reserved.")
        assertNull(code)
    }

    @Test
    fun ignoresYearEvenNearVerifyWord() {
        val code = OtpCodeDetector.detect("Annual verification", "Please review your 2026 tax verification statement.")
        assertNull(code)
    }

    @Test
    fun ignoresPhoneNumberOnly() {
        val code = OtpCodeDetector.detect("Support verification", "Call us at 415-555-0192 to verify your identity.")
        assertNull(code)
    }

    @Test
    fun ignoresOrderNumberOnly() {
        val code = OtpCodeDetector.detect("Order confirmation", "Your confirmation for Order #492817 is complete.")
        assertNull(code)
    }

    @Test
    fun ignoresTrackingNumber() {
        val code = OtpCodeDetector.detect("Shipment update", "Tracking number 9400111899223344556677 has departed.")
        assertNull(code)
    }

    @Test
    fun ignoresDigitsInsideUrlOnly() {
        val code = OtpCodeDetector.detect("Verify your email", "Click https://figma.com/verify/482910 to get started.")
        assertNull(code)
    }

    @Test
    fun ignoresLinearMagicLinkEmail() {
        val code = OtpCodeDetector.detect("Your login link", "Use this link to log in. It works once. https://linear.app/auth/991827")
        assertNull(code)
    }

    @Test
    fun ignoresVercelPreviewEmail() {
        val code = OtpCodeDetector.detect("Your preview deployment is ready", "The latest commit built without errors.")
        assertNull(code)
    }

    @Test
    fun ignoresZipCodeInFooter() {
        val code = OtpCodeDetector.detect("Verify your preferences", "Sent from 548 Market St, San Francisco, CA 94104.")
        assertNull(code)
    }

    @Test
    fun ignoresPriceWithEuro() {
        val code = OtpCodeDetector.detect("Invoice confirmation", "Total charged: €1490.00 for your annual plan.")
        assertNull(code)
    }

    @Test
    fun ignoresInvoiceNumber() {
        val code = OtpCodeDetector.detect("Invoice ready", "Invoice #202612 has been paid in full.")
        assertNull(code)
    }

    @Test
    fun ignoresRandomNumbersWithoutContext() {
        val code = OtpCodeDetector.detect("Weekly digest", "There were 14209 commits across 582 repositories this week.")
        assertNull(code)
    }

    @Test
    fun ignoresEmptyEmail() {
        val code = OtpCodeDetector.detect("", "")
        assertNull(code)
    }
}
