package com.example.fittracker.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class CalorieCalculatorTest {

    @Test
    public void middleIntensity_usesCoefficient1_2() {
        // 10 ккал/мин * 30 мин * (0.6 + 0.2 * 3) = 360
        assertEquals(360, CalorieCalculator.calc(10.0, 30, 3));
    }

    @Test
    public void lowestAndHighestIntensity() {
        assertEquals(240, CalorieCalculator.calc(10.0, 30, 1));
        assertEquals(480, CalorieCalculator.calc(10.0, 30, 5));
    }

    @Test
    public void zeroDuration_givesZero() {
        assertEquals(0, CalorieCalculator.calc(10.0, 0, 3));
    }

    @Test
    public void hashIsStableAndDependsOnLogin() {
        assertEquals(Hasher.hash("anna", "user123"), Hasher.hash("anna", "user123"));
        assertEquals(64, Hasher.hash("anna", "user123").length());
        org.junit.Assert.assertNotEquals(Hasher.hash("anna", "user123"), Hasher.hash("ivan", "user123"));
    }
}
