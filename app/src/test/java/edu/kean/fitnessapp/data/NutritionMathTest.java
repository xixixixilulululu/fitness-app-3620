package edu.kean.fitnessapp.data;

import org.junit.Test;
import static org.junit.Assert.*;

public class NutritionMathTest {
    @Test public void totalsAccumulateAcrossMeals() {
        NutritionMath.Totals t = new NutritionMath.Totals();
        t.add(300, 20, 35.5, 8);
        t.add(150, 10, 12.5, 4);
        assertEquals(450, t.calories);
        assertEquals(30, t.protein, 0.0001);
        assertEquals(48, t.carbs, 0.0001);
        assertEquals(12, t.fat, 0.0001);
    }
    @Test(expected = IllegalArgumentException.class)
    public void totalsRejectNegativeMacros() {
        new NutritionMath.Totals().add(100, -1, 0, 0);
    }
    @Test public void progressCapsAt100AndUnconfiguredTargetAtZero() {
        assertEquals(0, NutritionMath.progress(150, 0));
        assertEquals(50, NutritionMath.progress(100, 200));
        assertEquals(100, NutritionMath.progress(250, 200));
    }
}
