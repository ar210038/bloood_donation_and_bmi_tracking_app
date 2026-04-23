package com.example.bloood.data

import kotlin.math.roundToInt

/**
 * Pure BMI calculation logic.
 * No Android dependencies — easy to unit test.
 */
object BmiCalculator {

    data class BmiResult(
        val bmi: Float,
        val category: Category,
        val advice: String
    )

    enum class Category(val label: String) {
        SEVERELY_UNDERWEIGHT("Severely Underweight"),
        UNDERWEIGHT("Underweight"),
        NORMAL("Normal"),
        OVERWEIGHT("Overweight"),
        OBESE_I("Obese — Class I"),
        OBESE_II("Obese — Class II"),
        OBESE_III("Obese — Class III");

        /** Whether this person is likely eligible to donate based on BMI alone */
        val eligibleToDonate: Boolean
            get() = this == NORMAL || this == OVERWEIGHT

        /** Material color token name to use in the UI */
        val colorToken: String
            get() = when (this) {
                SEVERELY_UNDERWEIGHT, UNDERWEIGHT -> "colorBmiUnderweight"
                NORMAL                            -> "colorBmiNormal"
                OVERWEIGHT                        -> "colorBmiOverweight"
                OBESE_I, OBESE_II, OBESE_III      -> "colorBmiObese"
            }
    }

    /**
     * @param heightCm height in centimetres (e.g. 170)
     * @param weightKg weight in kilograms   (e.g. 65)
     */
    fun calculate(heightCm: Float, weightKg: Float): BmiResult {
        require(heightCm > 0) { "Height must be positive" }
        require(weightKg > 0) { "Weight must be positive" }

        val heightM = heightCm / 100f
        val bmi = weightKg / (heightM * heightM)
        val rounded = (bmi * 10).roundToInt() / 10f

        val category = when {
            bmi < 16.0  -> Category.SEVERELY_UNDERWEIGHT
            bmi < 18.5  -> Category.UNDERWEIGHT
            bmi < 25.0  -> Category.NORMAL
            bmi < 30.0  -> Category.OVERWEIGHT
            bmi < 35.0  -> Category.OBESE_I
            bmi < 40.0  -> Category.OBESE_II
            else        -> Category.OBESE_III
        }

        val advice = buildAdvice(category)
        return BmiResult(bmi = rounded, category = category, advice = advice)
    }

    private fun buildAdvice(category: Category): String = when (category) {
        Category.SEVERELY_UNDERWEIGHT ->
            "Your BMI indicates severe underweight. Please consult a doctor. Blood donation is not recommended at this time."
        Category.UNDERWEIGHT ->
            "You are slightly underweight. Focus on a nutritious diet. Donation eligibility depends on your doctor's advice."
        Category.NORMAL ->
            "Great! Your BMI is in the healthy range. You may be eligible to donate blood — check other criteria too."
        Category.OVERWEIGHT ->
            "You are slightly above the healthy range. You may still be eligible to donate. Maintaining an active lifestyle is recommended."
        Category.OBESE_I ->
            "Your BMI indicates obesity (Class I). Consult a doctor before donating. Focus on gradual lifestyle changes."
        Category.OBESE_II ->
            "Your BMI indicates obesity (Class II). Blood donation is not recommended. Please seek medical advice."
        Category.OBESE_III ->
            "Your BMI indicates severe obesity. Please consult a healthcare professional urgently. Do not donate at this time."
    }

    /** Ideal weight range in kg for a given height */
    fun idealWeightRange(heightCm: Float): Pair<Float, Float> {
        val heightM = heightCm / 100f
        val low  = (18.5f * heightM * heightM * 10).roundToInt() / 10f
        val high = (24.9f * heightM * heightM * 10).roundToInt() / 10f
        return Pair(low, high)
    }
}