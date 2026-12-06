package edu.kean.fitnessapp.ui.plan;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

import java.util.Calendar;

import edu.kean.fitnessapp.R;

/** Decorative December artwork drawn outside the controls' touch targets. */
public final class MyPlanChristmasView extends View {
    private static final int PENNANTS = 0;
    private static final int TITLE_STAR = 1;
    private static final int AVATAR_STAGE = 2;
    private static final int CARD_GAP = 3;
    private static final int PAGE_EDGES = 4;

    private static final int SAGE = Color.rgb(127, 157, 122);
    private static final int PINE = Color.rgb(56, 97, 65);
    private static final int IVORY = Color.rgb(247, 237, 210);
    private static final int GOLD = Color.rgb(202, 169, 109);
    private static final int BERRY = Color.rgb(155, 84, 89);
    private static final int SHADOW = Color.argb(30, 56, 97, 65);
    private static final int[] FLAG_COLORS = {SAGE, PINE, IVORY, BERRY, SAGE, PINE};

    private final int decoration;
    private final float density;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final Rect visibleArea = new Rect();
    private final RectF destination = new RectF();
    private final ViewTreeObserver.OnScrollChangedListener scrollListener = this::syncAnimation;
    private final OnLayoutChangeListener pageLayoutListener =
            (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> layoutPageEdges();
    private final RadialGradient baubleGradient;

    @Nullable private Bitmap tree;
    @Nullable private ValueAnimator motion;
    @Nullable private ViewGroup pageContent;
    @Nullable private MyPlanChristmasView pageEdges;
    private boolean seasonal;
    private boolean motionEnabled;
    private float phase;

    public MyPlanChristmasView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, readDecoration(context, attrs));
    }

    private static int readDecoration(Context context, @Nullable AttributeSet attrs) {
        TypedArray attributes = context.obtainStyledAttributes(attrs, R.styleable.MyPlanChristmasView);
        try {
            return attributes.getInt(R.styleable.MyPlanChristmasView_christmasDecoration, PENNANTS);
        } finally {
            attributes.recycle();
        }
    }

    private MyPlanChristmasView(Context context, @Nullable AttributeSet attrs, int decoration) {
        super(context, attrs);
        this.decoration = decoration;
        density = getResources().getDisplayMetrics().density;
        baubleGradient = new RadialGradient(-dp(2), -dp(3), dp(11),
                Color.rgb(222, 176, 172), BERRY, Shader.TileMode.CLAMP);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);
        setFocusable(false);
        updateSeason();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateSeason();
        if (hasAnimatedMotif()) {
            getViewTreeObserver().addOnScrollChangedListener(scrollListener);
        }
        updateMotionPreference();
        post(this::syncPageEdges);
        post(this::syncAnimation);
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnimation();
        if (hasAnimatedMotif() && getViewTreeObserver().isAlive()) {
            getViewTreeObserver().removeOnScrollChangedListener(scrollListener);
        }
        removePageEdges();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (!isAttachedToWindow()) return;
        if (visibility == VISIBLE) {
            updateSeason();
            syncPageEdges();
            updateMotionPreference();
            post(this::syncAnimation);
        } else {
            stopAnimation();
        }
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        syncAnimation();
    }

    private void updateSeason() {
        seasonal = Calendar.getInstance().get(Calendar.MONTH) == Calendar.DECEMBER;
        setVisibility(seasonal ? VISIBLE : decoration == CARD_GAP ? INVISIBLE : GONE);
        if (seasonal && decoration != TITLE_STAR && decoration != CARD_GAP && tree == null) {
            tree = BitmapFactory.decodeResource(getResources(), R.drawable.my_plan_christmas_tree);
        }
    }

    private void syncPageEdges() {
        if (decoration != PENNANTS || !isAttachedToWindow()) return;
        if (!seasonal) {
            removePageEdges();
            return;
        }
        if (pageEdges != null) return;
        View content = getRootView().findViewById(R.id.fragment_container);
        if (content == null) content = getRootView().findViewById(android.R.id.content);
        if (!(content instanceof ViewGroup)) return;
        pageContent = (ViewGroup) content;
        pageEdges = new MyPlanChristmasView(getContext(), null, PAGE_EDGES);
        // Android overlays are visual only. The page underneath owns every touch and focus event.
        pageContent.getOverlay().add(pageEdges);
        pageContent.addOnLayoutChangeListener(pageLayoutListener);
        layoutPageEdges();
    }

    private void layoutPageEdges() {
        if (pageContent == null || pageEdges == null) return;
        int width = pageContent.getWidth();
        int height = pageContent.getHeight();
        pageEdges.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
        pageEdges.layout(0, 0, width, height);
    }

    private void removePageEdges() {
        if (pageContent == null || pageEdges == null) return;
        pageContent.removeOnLayoutChangeListener(pageLayoutListener);
        pageContent.getOverlay().remove(pageEdges);
        pageEdges = null;
        pageContent = null;
    }

    private boolean hasAnimatedMotif() {
        return decoration != PENNANTS && decoration != PAGE_EDGES;
    }

    private void updateMotionPreference() {
        motionEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? ValueAnimator.areAnimatorsEnabled()
                : Settings.Global.getFloat(getContext().getContentResolver(),
                        Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f;
    }

    private void syncAnimation() {
        boolean shouldAnimate = seasonal && hasAnimatedMotif() && motionEnabled
                && isAttachedToWindow() && isShown() && getWindowVisibility() == VISIBLE
                && getLocalVisibleRect(visibleArea);
        if (shouldAnimate && motion == null) {
            motion = ValueAnimator.ofFloat(0f, (float) (2 * Math.PI));
            motion.setDuration(5200);
            motion.setInterpolator(new LinearInterpolator());
            motion.setRepeatCount(ValueAnimator.INFINITE);
            motion.addUpdateListener(animator -> {
                phase = (float) animator.getAnimatedValue();
                invalidate();
            });
            motion.start();
        } else if (!shouldAnimate) {
            stopAnimation();
        }
    }

    private void stopAnimation() {
        if (motion != null) {
            motion.cancel();
            motion = null;
            phase = 0f;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!seasonal) return;
        float floatOffset = dp(2.4f) * (float) Math.sin(phase);
        switch (decoration) {
            case PENNANTS:
                drawPennants(canvas);
                drawHeaderOrnaments(canvas);
                break;
            case TITLE_STAR:
                drawTitleStar(canvas, floatOffset);
                break;
            case AVATAR_STAGE:
                drawAvatarStage(canvas, floatOffset);
                break;
            case CARD_GAP:
                drawBauble(canvas, floatOffset);
                break;
            case PAGE_EDGES:
                drawPageEdges(canvas);
                break;
            default:
                break;
        }
    }

    private void drawPennants(Canvas canvas) {
        float span = Math.min(dp(230), getWidth() * .73f);
        float left = (getWidth() - span) / 2f;
        float top = dp(3);
        float sag = dp(7);
        float flagWidth = span / FLAG_COLORS.length;
        for (int i = 0; i < FLAG_COLORS.length; i++) {
            float start = (i + .10f) / FLAG_COLORS.length;
            float end = (i + .91f) / FLAG_COLORS.length;
            float middle = (start + end) * .5f;
            float x1 = left + span * start;
            float y1 = stringHeight(start, top, sag);
            float x2 = left + span * end;
            float y2 = stringHeight(end, top, sag);
            float tipX = left + span * middle;
            float tipY = stringHeight(middle, top, sag) + Math.min(dp(14), flagWidth * .54f);
            path.rewind();
            path.moveTo(x1, y1);
            path.lineTo(x2, y2);
            path.lineTo(tipX, tipY);
            path.close();
            paint.setColor(SHADOW);
            canvas.save();
            canvas.translate(dp(.6f), dp(1.1f));
            canvas.drawPath(path, paint);
            canvas.restore();
            paint.setColor(FLAG_COLORS[i]);
            canvas.drawPath(path, paint);
            float motifY = stringHeight(middle, top, sag) + dp(4.9f);
            if (i == 1) drawSnowflake(canvas, tipX, motifY, dp(2.9f), dp(.65f), IVORY);
            if (i == 3) drawStar(canvas, tipX, motifY, dp(3.5f), 5, IVORY);
        }
        path.rewind();
        path.moveTo(left, top);
        path.quadTo(left + span / 2f, top + 2f * sag, left + span, top);
        paint.setColor(GOLD);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(.85f));
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(SAGE);
        canvas.drawCircle(left, top, dp(1.7f), paint);
        canvas.drawCircle(left + span, top, dp(1.7f), paint);
    }

    private static float stringHeight(float t, float top, float sag) {
        return top + 4f * sag * t * (1f - t);
    }

    private void drawHeaderOrnaments(Canvas canvas) {
        float treeX = getLayoutDirection() == LAYOUT_DIRECTION_RTL
                ? getWidth() - dp(15) : dp(15);
        drawTree(canvas, treeX, getHeight() - dp(2), dp(19));
        drawBauble(canvas, 0f);
    }

    private void drawPageEdges(Canvas canvas) {
        float left = dp(9);
        float right = getWidth() - left;
        float top = dp(100);
        float span = getHeight() - top - dp(58);
        if (span < dp(40)) return;
        // Ornaments stay within the outer 16dp, outside the app's 20dp content gutters.
        drawTree(canvas, left, top + span * .17f, dp(13));
        drawSnowflake(canvas, right, top + span * .39f, dp(5), dp(.8f), SAGE);
        drawSnowflake(canvas, left, top + span * .65f, dp(4.25f), dp(.72f), GOLD);
        drawTree(canvas, right, top + span * .84f, dp(12));
    }

    private void drawTitleStar(Canvas canvas, float offset) {
        float x = getWidth() / 2f;
        float y = getHeight() / 2f + offset;
        drawStar(canvas, x, y + dp(1), dp(8), 4, SHADOW);
        drawStar(canvas, x, y, dp(7), 4, GOLD);
        drawStar(canvas, x, y - dp(.25f), dp(5.4f), 4, IVORY);
    }

    private void drawAvatarStage(Canvas canvas, float offset) {
        float width = getWidth();
        float height = getHeight();
        float treeWidth = Math.min(dp(46), width * .17f);
        drawTree(canvas, width * .135f, height * .79f, treeWidth);
        drawTree(canvas, width * .855f, height * .70f, treeWidth * .9f);
        drawTree(canvas, width * .915f, height * .87f, treeWidth * .68f);

        float x = width * .103f;
        float y = height * .19f - offset;
        drawSnowflake(canvas, x, y + dp(.85f), dp(8), dp(1.25f), SHADOW);
        drawSnowflake(canvas, x, y, dp(8), dp(1.12f), Color.rgb(241, 224, 190));
    }

    private void drawTree(Canvas canvas, float x, float bottom, float width) {
        if (tree == null) return;
        float height = width * tree.getHeight() / tree.getWidth();
        destination.set(x - width / 2f, bottom - height, x + width / 2f, bottom);
        paint.setColor(Color.WHITE);
        canvas.drawBitmap(tree, null, destination, paint);
    }

    private void drawBauble(Canvas canvas, float offset) {
        float x = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? dp(12) : getWidth() - dp(12);
        float y = getHeight() / 2f + offset * .6f + dp(2);
        canvas.save();
        canvas.translate(x, y);
        paint.setColor(SHADOW);
        canvas.drawCircle(dp(1), dp(1.4f), dp(6.1f), paint);
        paint.setColor(Color.WHITE);
        paint.setShader(baubleGradient);
        canvas.drawCircle(0f, 0f, dp(5.7f), paint);
        paint.setShader(null);
        paint.setColor(GOLD);
        canvas.drawRoundRect(-dp(1.75f), -dp(7), dp(1.75f), -dp(5.1f),
                dp(.75f), dp(.75f), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(.65f));
        canvas.drawCircle(0f, -dp(7.7f), dp(1.15f), paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.restore();
    }

    private void drawStar(Canvas canvas, float x, float y, float radius, int tips, int color) {
        path.rewind();
        for (int i = 0; i < tips * 2; i++) {
            double angle = Math.PI * i / tips - Math.PI / 2;
            float length = i % 2 == 0 ? radius : radius * .40f;
            float pointX = x + length * (float) Math.cos(angle);
            float pointY = y + length * (float) Math.sin(angle);
            if (i == 0) path.moveTo(pointX, pointY);
            else path.lineTo(pointX, pointY);
        }
        path.close();
        paint.setColor(color);
        canvas.drawPath(path, paint);
    }

    private void drawSnowflake(Canvas canvas, float x, float y, float radius, float stroke, int color) {
        paint.setColor(color);
        paint.setStrokeWidth(stroke);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.save();
        canvas.translate(x, y);
        for (int i = 0; i < 6; i++) {
            canvas.drawLine(0f, 0f, 0f, -radius, paint);
            canvas.drawLine(0f, -radius * .58f, radius * .27f, -radius * .82f, paint);
            canvas.drawLine(0f, -radius * .58f, -radius * .27f, -radius * .82f, paint);
            canvas.rotate(60f);
        }
        canvas.restore();
    }

    private float dp(float value) {
        return density * value;
    }
}
