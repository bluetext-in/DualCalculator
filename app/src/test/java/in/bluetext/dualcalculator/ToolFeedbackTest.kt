package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.calc.FeedbackMessage
import `in`.bluetext.dualcalculator.calc.Mood
import `in`.bluetext.dualcalculator.calc.ToolFeedback
import `in`.bluetext.dualcalculator.calc.ToolMath
import `in`.bluetext.dualcalculator.calc.ToolOutput
import `in`.bluetext.dualcalculator.ui.ToolKind
import org.junit.Assert.assertEquals
import org.junit.Test

class ToolFeedbackTest {

    private fun dummyOut(insertValue: String, emoji: String = "🧾") =
        ToolOutput("hero", "detail", emoji, emptyList(), insertValue, "expr")

    @Test fun bmi_boundaries() {
        assertEquals(Mood.WARNING, ToolFeedback.feedbackFor(ToolKind.BMI, dummyOut("18.49"), emptyList()).mood)
        assertEquals("🔵", ToolFeedback.feedbackFor(ToolKind.BMI, dummyOut("18.49"), emptyList()).emoji)

        assertEquals(Mood.POSITIVE, ToolFeedback.feedbackFor(ToolKind.BMI, dummyOut("18.5"), emptyList()).mood)
        assertEquals("🟢", ToolFeedback.feedbackFor(ToolKind.BMI, dummyOut("18.5"), emptyList()).emoji)

        assertEquals(Mood.WARNING, ToolFeedback.feedbackFor(ToolKind.BMI, dummyOut("25.0"), emptyList()).mood)
        assertEquals("🟠", ToolFeedback.feedbackFor(ToolKind.BMI, dummyOut("25.0"), emptyList()).emoji)

        assertEquals(Mood.WARNING, ToolFeedback.feedbackFor(ToolKind.BMI, dummyOut("30.0"), emptyList()).mood)
        assertEquals("🔴", ToolFeedback.feedbackFor(ToolKind.BMI, dummyOut("30.0"), emptyList()).emoji)
    }

    @Test fun bmr_tdee_neutral() {
        val fb = ToolFeedback.feedbackFor(ToolKind.BMR_TDEE, ToolMath.bmrTdee(70.0, 172.0, 28.0), listOf(70.0, 172.0, 28.0))
        assertEquals("🔥", fb.emoji)
        assertEquals(Mood.NEUTRAL, fb.mood)
    }

    @Test fun emi_and_mortgage_interest_share_boundaries() {
        // < 30% interest share
        val low = ToolFeedback.feedbackFor(ToolKind.EMI, dummyOut("1000"), listOf(10000.0, 5.0, 12.0))
        assertEquals("😊", low.emoji)
        assertEquals(Mood.POSITIVE, low.mood)

        // exactly 30% interest share: P=7000, total=10000 -> (3000/10000)=30%
        val exact30 = ToolFeedback.feedbackFor(ToolKind.EMI, dummyOut("1000"), listOf(7000.0, 10.0, 10.0))
        assertEquals("😐", exact30.emoji)
        assertEquals(Mood.NEUTRAL, exact30.mood)

        // exactly 60% interest share: P=4000, total=10000 -> (6000/10000)=60%
        val exact60 = ToolFeedback.feedbackFor(ToolKind.EMI, dummyOut("1000"), listOf(4000.0, 20.0, 10.0))
        assertEquals("😐", exact60.emoji)
        assertEquals(Mood.NEUTRAL, exact60.mood)

        // > 60% interest share: loan = 3000, total = 12000 (1y * 12 * 1000) -> 75%
        val high = ToolFeedback.feedbackFor(ToolKind.MORTGAGE, dummyOut("1000"), listOf(4000.0, 1000.0, 20.0, 1.0))
        assertEquals("😬", high.emoji)
        assertEquals(Mood.WARNING, high.mood)
    }

    @Test fun interest_sip_inflation() {
        assertEquals(Mood.POSITIVE, ToolFeedback.feedbackFor(ToolKind.INTEREST, dummyOut("1000"), emptyList()).mood)
        assertEquals("📈", ToolFeedback.feedbackFor(ToolKind.SIP, dummyOut("1000"), emptyList()).emoji)
        assertEquals("🎈", ToolFeedback.feedbackFor(ToolKind.INFLATION, dummyOut("1000"), emptyList()).emoji)
        assertEquals(Mood.NEUTRAL, ToolFeedback.feedbackFor(ToolKind.INFLATION, dummyOut("1000"), emptyList()).mood)
    }

    @Test fun discount_boundaries() {
        assertEquals("🏷️", ToolFeedback.feedbackFor(ToolKind.DISCOUNT, dummyOut("1000"), listOf(1000.0, 0.0)).emoji)
        assertEquals("🙂", ToolFeedback.feedbackFor(ToolKind.DISCOUNT, dummyOut("850"), listOf(1000.0, 15.0)).emoji)
        assertEquals("🎉", ToolFeedback.feedbackFor(ToolKind.DISCOUNT, dummyOut("700"), listOf(1000.0, 30.0)).emoji)
    }

    @Test fun profitMargin_and_roi() {
        assertEquals("💰", ToolFeedback.feedbackFor(ToolKind.PROFIT_MARGIN, dummyOut("150"), emptyList()).emoji)
        assertEquals(Mood.POSITIVE, ToolFeedback.feedbackFor(ToolKind.ROI, dummyOut("35"), emptyList()).mood)
        assertEquals(Mood.WARNING, ToolFeedback.feedbackFor(ToolKind.PROFIT_MARGIN, dummyOut("-50"), emptyList()).mood)
        assertEquals("😐", ToolFeedback.feedbackFor(ToolKind.ROI, dummyOut("0"), emptyList()).emoji)
    }

    @Test fun creditCard_rules() {
        assertEquals(Mood.ERROR, ToolFeedback.feedbackFor(ToolKind.CREDIT_CARD, dummyOut(""), emptyList()).mood)
        assertEquals(Mood.WARNING, ToolFeedback.feedbackFor(ToolKind.CREDIT_CARD, dummyOut("37"), emptyList()).mood)
        assertEquals(Mood.NEUTRAL, ToolFeedback.feedbackFor(ToolKind.CREDIT_CARD, dummyOut("24"), emptyList()).mood)
    }

    @Test fun date_and_quadratic_rules() {
        assertEquals(Mood.ERROR, ToolFeedback.feedbackFor(ToolKind.DATE_AGE, dummyOut(""), emptyList()).mood)
        assertEquals("📅", ToolFeedback.feedbackFor(ToolKind.DATE_AGE, dummyOut("14"), emptyList()).emoji)

        val aZero = ToolFeedback.feedbackFor(ToolKind.QUADRATIC, dummyOut(""), listOf(0.0, -5.0, 6.0))
        assertEquals(Mood.WARNING, aZero.mood)
        assertEquals(FeedbackMessage.QUAD_NOT_QUADRATIC, aZero.messageKey)

        val noReal = ToolFeedback.feedbackFor(ToolKind.QUADRATIC, dummyOut(""), listOf(1.0, 2.0, 5.0))
        assertEquals(Mood.WARNING, noReal.mood)
        assertEquals(FeedbackMessage.QUAD_NO_REAL, noReal.messageKey)

        assertEquals(Mood.POSITIVE, ToolFeedback.feedbackFor(ToolKind.QUADRATIC, dummyOut("3"), listOf(1.0, -5.0, 6.0)).mood)
    }

    @Test fun emptyInsertValue_neverCrashesAndReturnsError() {
        val fb = ToolFeedback.feedbackFor(ToolKind.GST, dummyOut(""), emptyList())
        assertEquals(Mood.ERROR, fb.mood)
        assertEquals(FeedbackMessage.INVALID_INPUT, fb.messageKey)
    }
}
