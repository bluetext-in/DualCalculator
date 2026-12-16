package `in`.bluetext.dualcalculator.calc

import `in`.bluetext.dualcalculator.ui.ToolKind

enum class Mood {
    POSITIVE, NEUTRAL, WARNING, ERROR
}

enum class FeedbackMessage {
    BMI_UNDERWEIGHT,
    BMI_NORMAL,
    BMI_OVERWEIGHT,
    BMI_OBESE,
    BMR_DAILY,
    LOAN_LOW_INTEREST,
    LOAN_MODERATE_INTEREST,
    LOAN_HIGH_INTEREST,
    GROWTH_POSITIVE,
    INFLATION_INFO,
    DISCOUNT_NONE,
    DISCOUNT_NICE,
    DISCOUNT_GREAT,
    PROFIT_POSITIVE,
    PROFIT_LOSS,
    PROFIT_ZERO,
    CC_TOO_LOW,
    CC_LONG_PAYOFF,
    CC_OK,
    DATE_INVALID,
    DATE_OK,
    QUAD_NOT_QUADRATIC,
    QUAD_NO_REAL,
    QUAD_SOLVED,
    INVALID_INPUT,
    READY
}

data class Feedback(
    val emoji: String,
    val messageKey: FeedbackMessage,
    val mood: Mood
)

object ToolFeedback {

    fun feedbackFor(kind: ToolKind, out: ToolOutput, inputs: List<Double>): Feedback {
        if (out.insertValue.isBlank()) {
            return when (kind) {
                ToolKind.CREDIT_CARD -> Feedback("⚠️", FeedbackMessage.CC_TOO_LOW, Mood.ERROR)
                ToolKind.DATE_AGE -> Feedback("⚠️", FeedbackMessage.DATE_INVALID, Mood.ERROR)
                ToolKind.QUADRATIC -> {
                    val a = inputs.getOrElse(0) { 0.0 }
                    val msg = if (a == 0.0) FeedbackMessage.QUAD_NOT_QUADRATIC else FeedbackMessage.QUAD_NO_REAL
                    Feedback("⚠️", msg, Mood.WARNING)
                }
                else -> Feedback("⚠️", FeedbackMessage.INVALID_INPUT, Mood.ERROR)
            }
        }

        return when (kind) {
            ToolKind.BMI -> {
                val bmi = out.insertValue.toDoubleOrNull()
                    ?: return Feedback("⚠️", FeedbackMessage.INVALID_INPUT, Mood.ERROR)
                when {
                    bmi < 18.5 -> Feedback("🔵", FeedbackMessage.BMI_UNDERWEIGHT, Mood.WARNING)
                    bmi < 25.0 -> Feedback("🟢", FeedbackMessage.BMI_NORMAL, Mood.POSITIVE)
                    bmi < 30.0 -> Feedback("🟠", FeedbackMessage.BMI_OVERWEIGHT, Mood.WARNING)
                    else -> Feedback("🔴", FeedbackMessage.BMI_OBESE, Mood.WARNING)
                }
            }
            ToolKind.BMR_TDEE -> Feedback("🔥", FeedbackMessage.BMR_DAILY, Mood.NEUTRAL)
            ToolKind.EMI -> {
                val p = inputs.getOrElse(0) { 0.0 }
                val n = inputs.getOrElse(2) { 1.0 }.coerceAtLeast(1.0)
                val emi = out.insertValue.toDoubleOrNull() ?: 0.0
                val total = emi * n
                val interestShare = if (total > 0) ((total - p) / total) * 100.0 else 0.0
                when {
                    interestShare < 30.0 -> Feedback("😊", FeedbackMessage.LOAN_LOW_INTEREST, Mood.POSITIVE)
                    interestShare <= 60.0 -> Feedback("😐", FeedbackMessage.LOAN_MODERATE_INTEREST, Mood.NEUTRAL)
                    else -> Feedback("😬", FeedbackMessage.LOAN_HIGH_INTEREST, Mood.WARNING)
                }
            }
            ToolKind.MORTGAGE -> {
                val p = (inputs.getOrElse(0) { 0.0 } - inputs.getOrElse(1) { 0.0 }).coerceAtLeast(0.0)
                val n = (inputs.getOrElse(3) { 1.0 } * 12.0).coerceAtLeast(1.0)
                val pay = out.insertValue.toDoubleOrNull() ?: 0.0
                val total = pay * n
                val interestShare = if (total > 0) ((total - p) / total) * 100.0 else 0.0
                when {
                    interestShare < 30.0 -> Feedback("😊", FeedbackMessage.LOAN_LOW_INTEREST, Mood.POSITIVE)
                    interestShare <= 60.0 -> Feedback("😐", FeedbackMessage.LOAN_MODERATE_INTEREST, Mood.NEUTRAL)
                    else -> Feedback("😬", FeedbackMessage.LOAN_HIGH_INTEREST, Mood.WARNING)
                }
            }
            ToolKind.INTEREST, ToolKind.SIP -> Feedback("📈", FeedbackMessage.GROWTH_POSITIVE, Mood.POSITIVE)
            ToolKind.INFLATION -> Feedback("🎈", FeedbackMessage.INFLATION_INFO, Mood.NEUTRAL)
            ToolKind.DISCOUNT -> {
                val disc = inputs.getOrElse(1) { 0.0 }
                when {
                    disc <= 0.0 -> Feedback("🏷️", FeedbackMessage.DISCOUNT_NONE, Mood.NEUTRAL)
                    disc < 30.0 -> Feedback("🙂", FeedbackMessage.DISCOUNT_NICE, Mood.POSITIVE)
                    else -> Feedback("🎉", FeedbackMessage.DISCOUNT_GREAT, Mood.POSITIVE)
                }
            }
            ToolKind.PROFIT_MARGIN, ToolKind.ROI -> {
                val v = out.insertValue.toDoubleOrNull() ?: 0.0
                val posEmoji = if (kind == ToolKind.PROFIT_MARGIN) "💰" else "💹"
                when {
                    v > 0.0 -> Feedback(posEmoji, FeedbackMessage.PROFIT_POSITIVE, Mood.POSITIVE)
                    v < 0.0 -> Feedback("📉", FeedbackMessage.PROFIT_LOSS, Mood.WARNING)
                    else -> Feedback("😐", FeedbackMessage.PROFIT_ZERO, Mood.NEUTRAL)
                }
            }
            ToolKind.CREDIT_CARD -> {
                val months = out.insertValue.toDoubleOrNull() ?: 0.0
                if (months > 36.0) {
                    Feedback("😬", FeedbackMessage.CC_LONG_PAYOFF, Mood.WARNING)
                } else {
                    Feedback("💳", FeedbackMessage.CC_OK, Mood.NEUTRAL)
                }
            }
            ToolKind.DATE_AGE -> Feedback("📅", FeedbackMessage.DATE_OK, Mood.NEUTRAL)
            ToolKind.QUADRATIC -> Feedback("📐", FeedbackMessage.QUAD_SOLVED, Mood.POSITIVE)
            else -> Feedback(out.emoji, FeedbackMessage.READY, Mood.NEUTRAL)
        }
    }
}
