package com.example.day12;

import android.animation.TypeEvaluator;
import android.graphics.Color;

/**
 * TypeEvaluator that interpolates colors through HSV space for smoother transitions.
 */
public class HsvColorEvaluator implements TypeEvaluator<Integer> {

    private final float[] startHsv = new float[3];
    private final float[] endHsv = new float[3];
    private final float[] outHsv = new float[3];

    @Override
    public Integer evaluate(float fraction, Integer startValue, Integer endValue) {
        Color.colorToHSV(startValue, startHsv);
        Color.colorToHSV(endValue, endHsv);

        outHsv[0] = startHsv[0] + (endHsv[0] - startHsv[0]) * fraction;
        outHsv[1] = startHsv[1] + (endHsv[1] - startHsv[1]) * fraction;
        outHsv[2] = startHsv[2] + (endHsv[2] - startHsv[2]) * fraction;

        return Color.HSVToColor(outHsv);
    }
}
