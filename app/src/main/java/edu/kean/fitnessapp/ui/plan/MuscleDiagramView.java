package edu.kean.fitnessapp.ui.plan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.model.PlanExercise;

/** A simplified limb diagram with the named muscle highlighted. */
public final class MuscleDiagramView extends View {
    private static final float DIAGRAM_SIZE = 56f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path limb = new Path();
    private final Path shade = new Path();
    private final Path highlight = new Path();
    private final int limbColor;
    private final int shadeColor;
    private final int outlineColor;
    private final int highlightColor;
    private final int highlightEdgeColor;
    @Nullable private PlanExercise.Muscle muscle;
    private boolean backView;

    public MuscleDiagramView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        int mint = ContextCompat.getColor(context, R.color.color_mint);
        int green = ContextCompat.getColor(context, R.color.color_primary);
        int coral = ContextCompat.getColor(context, R.color.color_coral);
        limbColor = ColorUtils.blendARGB(mint, green, 0.14f);
        shadeColor = ColorUtils.blendARGB(mint, green, 0.28f);
        outlineColor = ColorUtils.blendARGB(mint, green, 0.56f);
        highlightColor = ColorUtils.blendARGB(coral, mint, 0.12f);
        highlightEdgeColor = ColorUtils.blendARGB(coral, green, 0.39f);

        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setFocusable(false);
    }

    public void setMuscle(@NonNull PlanExercise.Muscle muscle) {
        if (this.muscle == muscle) return;
        this.muscle = muscle;
        limb.reset();
        shade.reset();
        highlight.reset();
        switch (muscle) {
            case BICEPS:
            case TRICEPS:
            case FOREARM:
                buildArm(muscle);
                break;
            case QUADRICEPS:
            case HAMSTRINGS:
            case CALVES:
                buildLeg(muscle);
                break;
        }
        backView = muscle == PlanExercise.Muscle.TRICEPS
                || muscle == PlanExercise.Muscle.HAMSTRINGS
                || muscle == PlanExercise.Muscle.CALVES;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float contentWidth = getWidth() - getPaddingLeft() - getPaddingRight();
        float contentHeight = getHeight() - getPaddingTop() - getPaddingBottom();
        float scale = Math.min(contentWidth, contentHeight) / DIAGRAM_SIZE;
        if (muscle == null || scale <= 0f) return;

        int state = canvas.save();
        canvas.translate(getPaddingLeft() + (contentWidth - DIAGRAM_SIZE * scale) / 2f,
                getPaddingTop() + (contentHeight - DIAGRAM_SIZE * scale) / 2f);
        canvas.scale(scale, scale);
        if (backView) {
            canvas.translate(DIAGRAM_SIZE, 0f);
            canvas.scale(-1f, 1f);
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(limbColor);
        canvas.drawPath(limb, paint);
        int clipped = canvas.save();
        canvas.clipPath(limb);
        paint.setColor(shadeColor);
        canvas.drawPath(shade, paint);
        paint.setColor(highlightColor);
        canvas.drawPath(highlight, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f);
        paint.setColor(highlightEdgeColor);
        canvas.drawPath(highlight, paint);
        canvas.restoreToCount(clipped);
        paint.setColor(outlineColor);
        canvas.drawPath(limb, paint);
        canvas.restoreToCount(state);
    }

    private void buildArm(PlanExercise.Muscle muscle) {
        // A bent elbow leaves room to show both the upper arm and the forearm.
        limb.moveTo(17, 7);
        limb.cubicTo(9, 7, 6, 13, 9, 20);
        limb.lineTo(16, 37);
        limb.cubicTo(19, 44, 25, 46, 31, 41);
        limb.lineTo(45, 28);
        limb.cubicTo(49, 29, 53, 24, 52, 20);
        limb.cubicTo(51, 16, 46, 15, 43, 18);
        limb.lineTo(39, 23);
        limb.lineTo(28, 31);
        limb.cubicTo(23, 26, 25, 19, 26, 16);
        limb.cubicTo(27, 10, 22, 7, 17, 7);
        limb.close();

        shade.moveTo(10, 7);
        shade.cubicTo(7, 16, 14, 32, 19, 38);
        shade.cubicTo(25, 45, 33, 34, 44, 26);
        shade.lineTo(46, 29);
        shade.cubicTo(31, 49, 20, 51, 14, 42);
        shade.lineTo(5, 13);
        shade.close();

        if (muscle == PlanExercise.Muscle.BICEPS) {
            highlight.moveTo(20, 13);
            highlight.cubicTo(25, 14, 24, 20, 23, 24);
            highlight.cubicTo(23, 29, 25, 30, 24, 32);
            highlight.cubicTo(19, 34, 16, 27, 15, 22);
            highlight.cubicTo(14, 17, 16, 13, 20, 13);
        } else if (muscle == PlanExercise.Muscle.TRICEPS) {
            highlight.moveTo(13, 13);
            highlight.cubicTo(19, 12, 22, 19, 20, 24);
            highlight.cubicTo(20, 30, 23, 34, 22, 36);
            highlight.cubicTo(18, 38, 15, 32, 13, 26);
            highlight.cubicTo(11, 21, 10, 16, 13, 13);
        } else {
            highlight.moveTo(30, 31);
            highlight.cubicTo(34, 28, 39, 24, 43, 22);
            highlight.cubicTo(46, 21, 46, 24, 43, 26);
            highlight.cubicTo(38, 31, 33, 36, 30, 37);
            highlight.cubicTo(27, 37, 27, 34, 30, 31);
        }
        highlight.close();
    }

    private void buildLeg(PlanExercise.Muscle muscle) {
        limb.moveTo(28, 4);
        limb.cubicTo(20, 4, 17, 10, 20, 17);
        limb.cubicTo(22, 22, 25, 26, 24, 31);
        limb.cubicTo(24, 36, 22, 42, 21, 45);
        limb.cubicTo(20, 48, 16, 49, 12, 50);
        limb.cubicTo(9, 51, 11, 54, 14, 54);
        limb.lineTo(26, 54);
        limb.cubicTo(30, 54, 31, 52, 31, 48);
        limb.lineTo(34, 38);
        limb.cubicTo(36, 34, 35, 31, 35, 28);
        limb.cubicTo(34, 25, 36, 21, 38, 16);
        limb.cubicTo(41, 8, 35, 4, 28, 4);
        limb.close();

        shade.moveTo(30, 4);
        shade.cubicTo(38, 7, 35, 16, 31, 23);
        shade.cubicTo(29, 27, 31, 30, 31, 34);
        shade.cubicTo(32, 41, 28, 48, 26, 54);
        shade.lineTo(33, 55);
        shade.lineTo(42, 23);
        shade.lineTo(42, 5);
        shade.close();

        if (muscle == PlanExercise.Muscle.QUADRICEPS) {
            highlight.moveTo(25, 8);
            highlight.cubicTo(31, 6, 34, 11, 32, 16);
            highlight.cubicTo(31, 22, 28, 27, 26, 28);
            highlight.cubicTo(24, 26, 22, 21, 21, 16);
            highlight.cubicTo(20, 12, 22, 9, 25, 8);
        } else if (muscle == PlanExercise.Muscle.HAMSTRINGS) {
            highlight.moveTo(31, 8);
            highlight.cubicTo(37, 7, 38, 12, 36, 17);
            highlight.cubicTo(34, 21, 34, 26, 31, 28);
            highlight.cubicTo(27, 27, 27, 22, 28, 19);
            highlight.cubicTo(29, 14, 27, 9, 31, 8);
        } else {
            highlight.moveTo(31, 30);
            highlight.cubicTo(35, 30, 35, 35, 33, 39);
            highlight.cubicTo(31, 44, 30, 47, 28, 47);
            highlight.cubicTo(25, 47, 26, 43, 26, 41);
            highlight.cubicTo(26, 36, 27, 31, 31, 30);
        }
        highlight.close();
    }
}
