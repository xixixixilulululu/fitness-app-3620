package edu.kean.fitnessapp.data;

import java.util.Locale;

/** Tiny pure-Java helper used by Nutrition and its unit tests. */
public final class NutritionMath {
    private NutritionMath() { }

    public static final class Totals {
        public int calories;
        public double protein;
        public double carbs;
        public double fat;

        public void add(int kcal, double proteinGrams, double carbGrams, double fatGrams) {
            if (kcal < 0 || !valid(proteinGrams) || !valid(carbGrams) || !valid(fatGrams)) {
                throw new IllegalArgumentException("Nutrition values cannot be negative or invalid");
            }
            calories += kcal;
            protein += proteinGrams;
            carbs += carbGrams;
            fat += fatGrams;
        }
    }

    public static boolean valid(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value) && value >= 0;
    }

    public static String grams(double value) {
        return String.format(Locale.getDefault(), "%.1f", value);
    }

    public static int progress(int consumed, int target) {
        if (target <= 0) return 0;
        return Math.min(100, (int) Math.round(100.0 * consumed / target));
    }
}
