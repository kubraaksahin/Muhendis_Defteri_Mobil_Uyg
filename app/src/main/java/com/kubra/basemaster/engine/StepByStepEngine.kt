package com.kubra.basemaster.engine

import com.kubra.basemaster.model.ConversionStep
import kotlin.math.abs

object StepByStepEngine {

    fun generateDivisionSteps(
        decimalValue: Long,
        targetBase: Int
    ): List<ConversionStep> {
        require(targetBase in listOf(2, 8, 16)) { "Target base must be 2, 8, or 16" }

        if (decimalValue == 0L) {
            return listOf(
                ConversionStep(
                    stepNumber = 1,
                    dividend = 0L,
                    divisor = targetBase,
                    quotient = 0L,
                    remainder = 0L,
                    remainderDigit = "0"
                )
            )
        }

        val steps = mutableListOf<ConversionStep>()
        var current = abs(decimalValue)
        var stepIndex = 1

        while (current > 0L) {
            val quotient = current / targetBase
            val remainder = current % targetBase
            val digit = java.lang.Long.toString(remainder, targetBase).uppercase()

            steps.add(
                ConversionStep(
                    stepNumber = stepIndex,
                    dividend = current,
                    divisor = targetBase,
                    quotient = quotient,
                    remainder = remainder,
                    remainderDigit = digit
                )
            )

            current = quotient
            stepIndex++
        }

        return steps
    }

    fun reconstructFromRemainders(
        steps: List<ConversionStep>,
        isNegative: Boolean = false
    ): String {
        if (steps.isEmpty()) return "0"
        val digits = steps.reversed().joinToString(separator = "") { it.remainderDigit }
        return if (isNegative && digits != "0") "-$digits" else digits
    }
}