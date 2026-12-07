package edu.kean.fitnessapp.ui.plan;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.model.PlanExercise;
import edu.kean.fitnessapp.model.PlanSelection;

/** A small, locally rendered 3D model for choosing the part of the body to train. */
public final class WorkoutAvatarView extends View {
    public interface OnFocusSelectedListener {
        void onFocusSelected(String focus);
    }

    public enum AvatarStyle { MALE, FEMALE }

    private static final int NO_FOCUS = 0;
    private static final int UPPER_BODY = 1;
    private static final int CORE = 2;
    private static final int LOWER_BODY = 3;
    private static final int ARM = 4;
    private static final int ARM_BICEPS = 5;
    private static final int ARM_TRICEPS = 6;
    private static final int ARM_FOREARM = 7;
    private static final int LEG = 8;
    private static final int LEG_QUADRICEPS = 9;
    private static final int LEG_HAMSTRINGS = 10;
    private static final int LEG_CALVES = 11;
    // The renderer splits these bands into separate front and back muscle regions.
    private static final int UPPER_ARM = 12;
    private static final int THIGH = 13;
    private static final int SHIRT = 0;
    private static final int JOGGERS = 1;
    private static final int SKIN = 2;
    private static final int HAIR = 3;
    private static final int FACE_DETAIL = 4;
    private static final int LIP = 5;
    private static final int TRIM = 6;
    private static final int SHOE = 7;
    private static final int SOLE = 8;
    private static final int FEMALE_SHIRT_COLOR = 0xfff0b7c3;

    private static final float DEFAULT_ROTATION = -18f;
    private static final int MAX_TRAINING_LEVEL = 4;
    private static final float MODEL_HEIGHT = 2.73f;
    private static final float MAX_RENDER_EDGE = 640f;
    private static final float CAMERA_SIN = 0.13917f;
    private static final float CAMERA_COS = 0.99027f;
    private static final float REFERENCE_CHEST_CM = 96f;
    private static final float REFERENCE_THIGH_CM = 54f;
    private static final float CHEST_BAND_BOTTOM = 1.55f;
    private static final float CHEST_BAND_PEAK = 1.94f;
    private static final float CHEST_BAND_TOP = 2.17f;

    private final List<Part> model = new ArrayList<>();
    private final Paint stagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF stageBounds = new RectF();
    private final int[] materialColors = new int[9];
    private final int highlightColor;
    private final int stageColor;
    private final int stageLightColor;
    private final int shadowColor;
    private final float stageRadius;
    private final int touchSlop;

    private Bitmap frame;
    private int[] framePixels;
    private float[] depths;
    private byte[] regions;
    private int frameWidth;
    private int frameHeight;
    private boolean frameDirty = true;

    private float heightScale = 1f;
    private float widthScale = 1f;
    private float chestScale = 1f;
    private float thighScale = 1f;
    private float rotationDegrees = DEFAULT_ROTATION;
    private AvatarStyle avatarStyle = AvatarStyle.MALE;
    private int trainingLevel;
    private int highlightedMuscleRegion;
    private int selectedRegion;
    private int clickedRegion;
    private OnFocusSelectedListener listener;
    private Runnable armSelectedListener;
    private Runnable legSelectedListener;

    private float touchDownX;
    private float touchDownY;
    private float rotationAtTouchDown;
    private boolean rotating;
    private boolean tapCancelled;

    public WorkoutAvatarView(Context context) {
        this(context, null);
    }

    public WorkoutAvatarView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public WorkoutAvatarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        int primary = ContextCompat.getColor(context, R.color.color_primary);
        int dark = ContextCompat.getColor(context, R.color.color_primary_dark);
        int mint = ContextCompat.getColor(context, R.color.color_mint);
        int surface = ContextCompat.getColor(context, R.color.color_surface);
        materialColors[SHIRT] = ColorUtils.blendARGB(primary, mint, 0.34f);
        materialColors[JOGGERS] = ColorUtils.blendARGB(dark, 0xff566675, 0.56f);
        materialColors[SKIN] = 0xffc98d69;
        materialColors[HAIR] = 0xff382e2c;
        materialColors[FACE_DETAIL] = 0xff342c2b;
        materialColors[LIP] = 0xff9c5c52;
        materialColors[TRIM] = ColorUtils.blendARGB(mint, surface, 0.22f);
        materialColors[SHOE] = ColorUtils.blendARGB(primary, mint, 0.21f);
        materialColors[SOLE] = 0xfff0f0e2;
        highlightColor = ColorUtils.blendARGB(mint,
                ContextCompat.getColor(context, R.color.color_reward), 0.57f);
        stageColor = ColorUtils.blendARGB(surface, mint, 0.77f);
        stageLightColor = ColorUtils.blendARGB(surface, mint, 0.24f);
        shadowColor = ColorUtils.setAlphaComponent(dark, 83);
        float density = getResources().getDisplayMetrics().density;
        stageRadius = 16f * density;
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(density);
        trackPaint.setColor(ColorUtils.setAlphaComponent(primary, 23));
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        buildModel();
    }

    /** Measurements vary the illustrative proportions, with no health or physique inference. */
    public void setMeasurements(@Nullable String heightCm, @Nullable String weightKg) {
        setMeasurements(heightCm, weightKg, null, null);
    }

    public void setMeasurements(@Nullable String heightCm, @Nullable String weightKg,
                                @Nullable String chestCm, @Nullable String thighCm) {
        float height = readMeasurement(heightCm, 170f);
        float weight = readMeasurement(weightKg, 70f);
        float nextHeightScale = clamp(1f + (height - 170f) / 250f, 0.86f, 1.11f);
        float nextWidthScale = clamp((float) Math.pow(weight / 70f, 0.40), 0.76f, 1.33f);
        float nextChestScale = circumferenceScale(chestCm, REFERENCE_CHEST_CM);
        float nextThighScale = circumferenceScale(thighCm, REFERENCE_THIGH_CM);
        boolean meshChanged = nextChestScale != chestScale || nextThighScale != thighScale;
        if (!meshChanged && nextHeightScale == heightScale && nextWidthScale == widthScale) return;

        heightScale = nextHeightScale;
        widthScale = nextWidthScale;
        chestScale = nextChestScale;
        thighScale = nextThighScale;
        if (meshChanged) buildModel();
        refreshFrame();
    }

    public void setSelectedFocus(@Nullable String focus) {
        selectedRegion = PlanSelection.FOCUS_UPPER_BODY.equals(focus) ? UPPER_BODY
                : PlanSelection.FOCUS_CORE.equals(focus) ? CORE
                : PlanSelection.FOCUS_LOWER_BODY.equals(focus) ? LOWER_BODY : NO_FOCUS;
        refreshFrame();
    }

    public void setOnFocusSelectedListener(@Nullable OnFocusSelectedListener listener) {
        this.listener = listener;
    }

    public void setAvatarStyle(AvatarStyle style) {
        if (style == null || style == avatarStyle) return;
        avatarStyle = style;
        buildModel();
        refreshFrame();
    }

    /** Training levels change clothing contours for the avatar's visual rewards. */
    public void setTrainingLevel(int level) {
        int boundedLevel = Math.max(0, Math.min(MAX_TRAINING_LEVEL, level));
        if (boundedLevel == trainingLevel) return;
        trainingLevel = boundedLevel;
        buildModel();
        refreshFrame();
    }

    public void setHighlightedMuscle(@Nullable PlanExercise.Muscle muscle) {
        int region = NO_FOCUS;
        if (muscle != null) {
            switch (muscle) {
                case BICEPS:
                    region = ARM_BICEPS;
                    break;
                case TRICEPS:
                    region = ARM_TRICEPS;
                    break;
                case FOREARM:
                    region = ARM_FOREARM;
                    break;
                case QUADRICEPS:
                    region = LEG_QUADRICEPS;
                    break;
                case HAMSTRINGS:
                    region = LEG_HAMSTRINGS;
                    break;
                case CALVES:
                    region = LEG_CALVES;
                    break;
            }
        }
        if (highlightedMuscleRegion != region) {
            highlightedMuscleRegion = region;
            refreshFrame();
        }
    }

    public void setOnArmSelectedListener(@Nullable Runnable listener) {
        armSelectedListener = listener;
    }

    public void setOnLegSelectedListener(@Nullable Runnable listener) {
        legSelectedListener = listener;
    }

    public float getRotationDegrees() {
        return rotationDegrees;
    }

    public void setRotationDegrees(float degrees) {
        if (Float.isNaN(degrees) || Float.isInfinite(degrees)) return;
        rotationDegrees = degrees % 360f;
        refreshFrame();
    }

    private void refreshFrame() {
        frameDirty = true;
        postInvalidateOnAnimation();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (width <= 0 || height <= 0) return;

        stageBounds.set(0, 0, width, height);
        stagePaint.setShader(new LinearGradient(0f, 0f, width * 0.72f, height,
                stageLightColor, stageColor, Shader.TileMode.CLAMP));
        shadowPaint.setShader(new RadialGradient(0f, 0f, 1f, shadowColor,
                ColorUtils.setAlphaComponent(shadowColor, 0), Shader.TileMode.CLAMP));

        // Bound the software renderer's backing buffer on high-density screens.
        float renderScale = Math.min(1f, MAX_RENDER_EDGE / Math.max(width, height));
        frameWidth = Math.max(1, Math.round(width * renderScale));
        frameHeight = Math.max(1, Math.round(height * renderScale));
        frame = Bitmap.createBitmap(frameWidth, frameHeight, Bitmap.Config.ARGB_8888);
        framePixels = new int[frameWidth * frameHeight];
        depths = new float[framePixels.length];
        regions = new byte[framePixels.length];
        frameDirty = true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (frame == null) return;

        canvas.drawRoundRect(stageBounds, stageRadius, stageRadius, stagePaint);
        float center = getWidth() * 0.5f;
        float ground = getHeight() * 0.899f;
        float orbit = Math.min(getWidth() * 0.28f, getHeight() * 0.40f);
        float orbitHeight = getHeight() * 0.048f;
        canvas.drawOval(center - orbit, ground - orbitHeight, center + orbit,
                ground + orbitHeight, trackPaint);
        int shadow = canvas.save();
        canvas.translate(center + getWidth() * 0.012f, ground);
        canvas.scale(orbit * 0.89f * widthScale, orbitHeight);
        canvas.drawCircle(0f, 0f, 1f, shadowPaint);
        canvas.restoreToCount(shadow);

        renderFrameIfNeeded();
        canvas.drawBitmap(frame, null, stageBounds, avatarPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchDownX = event.getX();
                touchDownY = event.getY();
                rotationAtTouchDown = rotationDegrees;
                rotating = false;
                tapCancelled = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getX() - touchDownX;
                float dy = event.getY() - touchDownY;
                if (!rotating && !tapCancelled && Math.abs(dx) > touchSlop
                        && Math.abs(dx) > Math.abs(dy) * 1.15f) {
                    rotating = true;
                    disallowParentIntercept(true);
                } else if (!rotating && Math.abs(dy) > touchSlop) {
                    tapCancelled = true;
                }
                if (rotating) {
                    setRotationDegrees(rotationAtTouchDown + dx * 270f / Math.max(1, getWidth()));
                }
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                rotating = false;
                tapCancelled = true;
                disallowParentIntercept(false);
                return true;
            case MotionEvent.ACTION_UP:
                boolean tapped = !rotating && !tapCancelled
                        && Math.abs(event.getX() - touchDownX) <= touchSlop
                        && Math.abs(event.getY() - touchDownY) <= touchSlop;
                disallowParentIntercept(false);
                if (tapped) {
                    clickedRegion = focusAt(event.getX(), event.getY());
                    if (clickedRegion != NO_FOCUS) performClick();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                rotating = false;
                tapCancelled = true;
                disallowParentIntercept(false);
                return true;
            default:
                return true;
        }
    }

    @Override
    public boolean performClick() {
        boolean handled = super.performClick();
        int region = clickedRegion;
        clickedRegion = NO_FOCUS;
        int bodyFocus = bodyFocusFor(region);
        if (listener != null && region != NO_FOCUS) {
            String focus;
            if (bodyFocus == UPPER_BODY) {
                focus = PlanSelection.FOCUS_UPPER_BODY;
            } else if (bodyFocus == CORE) {
                focus = PlanSelection.FOCUS_CORE;
            } else {
                focus = PlanSelection.FOCUS_LOWER_BODY;
            }
            listener.onFocusSelected(focus);
            handled = true;
        }
        if (region >= ARM && region <= ARM_FOREARM && armSelectedListener != null) {
            armSelectedListener.run();
            handled = true;
        }
        if (region >= LEG && region <= LEG_CALVES && legSelectedListener != null) {
            legSelectedListener.run();
            handled = true;
        }
        return handled;
    }

    private int focusAt(float x, float y) {
        if (frame == null || x < 0 || y < 0 || x >= getWidth() || y >= getHeight()) {
            return NO_FOCUS;
        }
        renderFrameIfNeeded();
        int row = (int) (y * frameHeight / getHeight());
        int column = (int) (x * frameWidth / getWidth());
        return regions[row * frameWidth + column];
    }

    private void disallowParentIntercept(boolean disallow) {
        ViewParent parent = getParent();
        if (parent != null) parent.requestDisallowInterceptTouchEvent(disallow);
    }

    private void renderFrameIfNeeded() {
        if (!frameDirty) return;
        Arrays.fill(framePixels, Color.TRANSPARENT);
        Arrays.fill(depths, Float.NEGATIVE_INFINITY);
        Arrays.fill(regions, (byte) NO_FOCUS);

        float yaw = (float) Math.toRadians(rotationDegrees);
        float cos = (float) Math.cos(yaw);
        float sin = (float) Math.sin(yaw);
        float scale = Math.min(frameHeight * 0.77f / MODEL_HEIGHT, frameWidth * 0.48f);
        float centerX = frameWidth * 0.5f;
        float floorY = frameHeight * 0.91f;
        for (Part part : model) {
            projectPart(part, cos, sin, scale, centerX, floorY);
            drawPart(part);
        }
        frame.setPixels(framePixels, 0, frameWidth, 0, 0, frameWidth, frameHeight);
        frameDirty = false;
    }

    private void projectPart(Part part, float cos, float sin, float scale,
                             float centerX, float floorY) {
        float partWidth = 1f + (widthScale - 1f) * part.widthResponse;
        Vertex[] vertices = part.vertices;
        for (Vertex vertex : vertices) {
            float x = vertex.x * partWidth;
            float y = vertex.y * heightScale;
            float z = vertex.z * partWidth;
            float rotatedX = cos * x + sin * z;
            float rotatedZ = -sin * x + cos * z;
            vertex.screenX = centerX + scale * rotatedX;
            vertex.screenY = floorY - scale * (CAMERA_COS * y - CAMERA_SIN * rotatedZ);
            vertex.depth = CAMERA_SIN * y + CAMERA_COS * rotatedZ;

            float normalX = vertex.nx / partWidth;
            float normalY = vertex.ny / heightScale;
            float normalZ = vertex.nz / partWidth;
            float litX = cos * normalX + sin * normalZ;
            float litZ = -sin * normalX + cos * normalZ;
            float litY = CAMERA_COS * normalY - CAMERA_SIN * litZ;
            litZ = CAMERA_SIN * normalY + CAMERA_COS * litZ;
            float normalLength = (float) Math.sqrt(litX * litX + litY * litY + litZ * litZ);
            float keyLight = Math.max(0f, (-0.50f * litX + 0.62f * litY + 0.60f * litZ)
                    / normalLength);
            float fillLight = Math.max(0f, (0.79f * litX + 0.29f * litY - 0.54f * litZ)
                    / normalLength);
            vertex.brightness = 0.63f + keyLight * 0.47f + fillLight * 0.16f;
        }
    }

    private void drawPart(Part part) {
        Vertex[] vertices = part.vertices;
        for (int band = 0; band < part.bandRegions.length; band++) {
            int region = part.bandRegions[band];
            int frontRegion = region;
            int backRegion = region;
            if (region == UPPER_ARM) {
                frontRegion = ARM_BICEPS;
                backRegion = ARM_TRICEPS;
            } else if (region == THIGH) {
                frontRegion = LEG_QUADRICEPS;
                backRegion = LEG_HAMSTRINGS;
            }
            int frontColor = colorFor(part.material, frontRegion);
            int backColor = frontRegion == backRegion
                    ? frontColor : colorFor(part.material, backRegion);
            int bottom = band * part.sectors;
            int top = bottom + part.sectors;
            for (int i = 0; i < part.sectors; i++) {
                int next = (i + 1) % part.sectors;
                // Angular zero is the front of the mesh, independent of the viewing angle.
                boolean front = i < part.sectors / 4 || i >= 3 * part.sectors / 4;
                int surfaceRegion = front ? frontRegion : backRegion;
                int surfaceColor = front ? frontColor : backColor;
                rasterize(vertices[bottom + i], vertices[bottom + next], vertices[top + i],
                        surfaceRegion, surfaceColor);
                rasterize(vertices[top + i], vertices[bottom + next], vertices[top + next],
                        surfaceRegion, surfaceColor);
            }
        }
    }

    private int colorFor(int material, int region) {
        int color = material == SHIRT && avatarStyle == AvatarStyle.FEMALE
                ? FEMALE_SHIRT_COLOR : materialColors[material];
        int focus = bodyFocusFor(region);
        int highlightedFocus = bodyFocusFor(highlightedMuscleRegion);
        boolean muscleInFocus = highlightedFocus != NO_FOCUS
                && (selectedRegion == NO_FOCUS || highlightedFocus == selectedRegion);
        if (muscleInFocus && region == highlightedMuscleRegion) {
            return ColorUtils.blendARGB(color, highlightColor, 0.91f);
        }
        if (!muscleInFocus && focus != NO_FOCUS && focus == selectedRegion) {
            float amount = material == SKIN || material == TRIM || material == SOLE ? 0.22f : 0.80f;
            return ColorUtils.blendARGB(color, highlightColor, amount);
        }
        return color;
    }

    private static int bodyFocusFor(int region) {
        if (region >= ARM && region <= ARM_FOREARM) return UPPER_BODY;
        if (region >= LEG && region <= LEG_CALVES) return LOWER_BODY;
        return region;
    }

    /** The closest triangle determines both the screen color and the tap target. */
    private void rasterize(Vertex a, Vertex b, Vertex c, int region, int color) {
        float bx = b.screenX - a.screenX;
        float by = b.screenY - a.screenY;
        float cx = c.screenX - a.screenX;
        float cy = c.screenY - a.screenY;
        float area = bx * cy - by * cx;
        if (area >= -0.0001f) return;

        int minX = Math.max(0, (int) Math.floor(Math.min(a.screenX, Math.min(b.screenX, c.screenX))));
        int minY = Math.max(0, (int) Math.floor(Math.min(a.screenY, Math.min(b.screenY, c.screenY))));
        int maxX = Math.min(frameWidth - 1,
                (int) Math.ceil(Math.max(a.screenX, Math.max(b.screenX, c.screenX))));
        int maxY = Math.min(frameHeight - 1,
                (int) Math.ceil(Math.max(a.screenY, Math.max(b.screenY, c.screenY))));
        float inverseArea = 1f / area;
        float bDepth = b.depth - a.depth;
        float cDepth = c.depth - a.depth;
        float bLight = b.brightness - a.brightness;
        float cLight = c.brightness - a.brightness;
        int red = Color.red(color);
        int green = Color.green(color);
        int blue = Color.blue(color);
        float stepB = cy * inverseArea;
        float stepC = -by * inverseArea;

        for (int y = minY; y <= maxY; y++) {
            float px = minX + 0.5f - a.screenX;
            float py = y + 0.5f - a.screenY;
            float u = (px * cy - py * cx) * inverseArea;
            float v = (bx * py - by * px) * inverseArea;
            int offset = y * frameWidth + minX;
            for (int x = minX; x <= maxX; x++, offset++, u += stepB, v += stepC) {
                if (u < -0.0001f || v < -0.0001f || u + v > 1.0001f) continue;
                float depth = a.depth + bDepth * u + cDepth * v;
                if (depth <= depths[offset]) continue;

                depths[offset] = depth;
                regions[offset] = (byte) region;
                float light = a.brightness + bLight * u + cLight * v;
                framePixels[offset] = Color.rgb(Math.min(255, (int) (red * light)),
                        Math.min(255, (int) (green * light)), Math.min(255, (int) (blue * light)));
            }
        }
    }

    private void buildModel() {
        model.clear();
        boolean female = avatarStyle == AvatarStyle.FEMALE;
        float definition = trainingLevel / (float) MAX_TRAINING_LEVEL;
        // Rings are (center x, height, center z, horizontal radius, depth radius).
        float[][] hips = {
                {0f, 1.13f, 0.01f, 0.03f, 0.04f},
                {0f, 1.18f, 0.00f, 0.24f, 0.18f},
                {0f, 1.27f, 0.00f, female ? 0.357f : 0.340f, 0.235f},
                {0f, 1.40f, 0.015f, female ? 0.322f : 0.320f, 0.223f},
                {0f, 1.42f, 0.015f, 0.24f, 0.18f},
        };
        addPart(hips, 36, 1f, JOGGERS, LOWER_BODY);
        float[][] shirt = {
                {0f, 1.34f, 0.008f, 0.312f, 0.219f},
                {0f, 1.36f, 0.008f, 0.340f, 0.238f},
                {0f, 1.42f, 0.015f, 0.327f, 0.231f},
                {0f, 1.55f, 0.015f, female ? 0.284f : 0.305f, 0.213f},
                {0f, 1.69f, 0.01f, female ? 0.302f : 0.330f, 0.219f},
                {0f, 1.80f, 0.01f, (female ? 0.348f : 0.375f) + 0.021f * definition,
                        0.248f + 0.013f * definition},
                {0f, 1.94f, 0f, (female ? 0.369f : 0.403f) + 0.053f * definition,
                        0.249f + 0.024f * definition},
                {0f, 2.07f, 0f, (female ? 0.347f : 0.383f) + 0.051f * definition,
                        0.215f + 0.017f * definition},
                {0f, 2.135f, 0f, 0.271f + 0.022f * definition, 0.157f},
                {0f, 2.170f, 0.005f, 0.124f, 0.113f},
                {0f, 2.178f, 0.005f, 0.107f, 0.098f},
        };
        scaleRingBand(shirt, chestScale, CHEST_BAND_BOTTOM, CHEST_BAND_PEAK, CHEST_BAND_TOP);
        model.add(new Part(shirt, 36, 1f, SHIRT, new int[]{
                CORE, CORE, CORE, CORE, UPPER_BODY,
                UPPER_BODY, UPPER_BODY, UPPER_BODY, UPPER_BODY, UPPER_BODY
        }));

        addPart(new float[][]{
                {0f, 2.153f, 0.005f, 0.136f, 0.118f},
                {0f, 2.166f, 0.005f, 0.136f, 0.120f},
                {0f, 2.179f, 0.005f, 0.121f, 0.103f}
        }, 32, 1f, TRIM, UPPER_BODY);
        float badgeHeight = 1.978f;
        float badgeScale = bandScale(badgeHeight, chestScale,
                CHEST_BAND_BOTTOM, CHEST_BAND_PEAK, CHEST_BAND_TOP);
        addEllipsoid(0.147f * badgeScale, badgeHeight, (0.220f + 0.024f * definition) * badgeScale,
                0.037f, 0.010f, 0.012f, 1f, TRIM, UPPER_BODY);
        addEllipsoid(0f, 2.168f, 0.005f, 0.111f, 0.133f, 0.100f,
                0.29f, SKIN, NO_FOCUS);
        addHead(female);

        for (int side : new int[]{-1, 1}) {
            float s = side;
            float[][] arm = {
                    {s * 0.556f, 1.326f, 0.049f, 0.052f, 0.06f},
                    {s * 0.552f, 1.421f, 0.041f, 0.060f + 0.007f * definition,
                            0.068f + 0.005f * definition},
                    {s * 0.534f, 1.56f, 0.017f, 0.076f + 0.028f * definition,
                            0.084f + 0.019f * definition},
                    {s * 0.518f, 1.648f, 0.007f, 0.080f + 0.023f * definition,
                            0.085f + 0.018f * definition},
                    {s * 0.494f, 1.744f, 0f, 0.089f + 0.012f * definition,
                            0.094f + 0.013f * definition},
            };
            addPart(arm, 28, 0.96f, SKIN, ARM_FOREARM);
            float[][] sleeve = {
                    {s * 0.500f, 1.715f, 0.002f, 0.096f + 0.013f * definition,
                            0.103f + 0.011f * definition},
                    {s * 0.492f, 1.747f, 0f, 0.101f + 0.025f * definition,
                            0.107f + 0.019f * definition},
                    {s * (0.459f + 0.008f * definition), 1.836f, 0f, 0.121f + 0.052f * definition,
                            0.122f + 0.047f * definition},
                    {s * (0.389f + 0.014f * definition), 1.952f, 0f, 0.133f + 0.062f * definition,
                            0.138f + 0.056f * definition},
                    {s * (0.368f + 0.023f * definition), 2.043f, 0f, 0.095f + 0.045f * definition,
                            0.104f + 0.040f * definition},
                    {s * (0.349f + 0.026f * definition), 2.077f, 0f, 0.006f, 0.006f},
            };
            model.add(new Part(sleeve, 28, 0.96f, SHIRT, new int[]{
                    ARM, UPPER_ARM, UPPER_ARM, UPPER_ARM, ARM
            }));
            addPart(new float[][]{
                    {s * 0.500f, 1.712f, 0.002f, 0.091f + 0.013f * definition,
                            0.098f + 0.011f * definition},
                    {s * 0.499f, 1.719f, 0.002f, 0.098f + 0.018f * definition,
                            0.105f + 0.014f * definition},
                    {s * 0.495f, 1.731f, 0.001f, 0.101f + 0.020f * definition,
                            0.107f + 0.016f * definition}
            }, 28, 0.96f, TRIM, ARM);
            addEllipsoid(s * 0.556f, 1.306f, 0.051f, 0.062f, 0.085f, 0.063f,
                    0.96f, SKIN, ARM);
            addEllipsoid(s * 0.511f, 1.319f, 0.079f, 0.028f, 0.049f, 0.031f,
                    0.96f, SKIN, ARM);

            float[][] leg = {
                    {s * 0.249f, 0.151f, 0.003f, 0.073f, 0.083f},
                    {s * 0.248f, 0.204f, 0.003f, 0.081f, 0.088f},
                    {s * 0.243f, 0.265f, -0.005f * definition, 0.084f + 0.010f * definition,
                            0.090f + 0.013f * definition},
                    {s * 0.231f, 0.435f, -0.014f - 0.019f * definition, 0.101f + 0.037f * definition,
                            0.109f + 0.043f * definition},
                    {s * 0.214f, 0.606f, 0.008f, 0.097f + 0.009f * definition,
                            0.111f + 0.010f * definition},
                    {s * (0.197f + 0.005f * definition), 0.751f, 0.016f, 0.119f + 0.023f * definition,
                            0.135f + 0.030f * definition},
                    {s * (0.174f + 0.010f * definition), 0.924f, 0.01f, 0.148f + 0.041f * definition,
                            0.165f + 0.053f * definition},
                    {s * (0.151f + 0.013f * definition), 1.088f, 0.006f, 0.162f + 0.047f * definition,
                            0.189f + 0.051f * definition},
                    {s * (0.137f + 0.008f * definition), 1.257f, 0.003f, 0.145f + 0.027f * definition,
                            0.162f + 0.030f * definition},
                    {s * 0.130f, 1.30f, 0f, 0.025f, 0.025f},
            };
            scaleRingBand(leg, thighScale, 0.606f, 1.088f, 1.30f);
            model.add(new Part(leg, 32, 1f, JOGGERS, new int[]{
                    LEG, LEG, LEG_CALVES, LEG_CALVES, THIGH, THIGH, THIGH, THIGH, THIGH
            }));
            addShoe(s);
        }
    }

    private static float circumferenceScale(@Nullable String measurementCm, float referenceCm) {
        float circumferenceCm = readMeasurement(measurementCm, referenceCm);
        return clamp((float) Math.sqrt(circumferenceCm / referenceCm), 0.75f, 1.28f);
    }

    private static void scaleRingBand(float[][] rings, float scale, float bottom,
                                      float peak, float top) {
        if (scale == 1f) return;
        // Change radii around each ring's axis so adjoining regions retain their lengths.
        for (float[] ring : rings) {
            float radiusScale = bandScale(ring[1], scale, bottom, peak, top);
            ring[3] *= radiusScale;
            ring[4] *= radiusScale;
        }
    }

    private static float bandScale(float height, float scale, float bottom, float peak, float top) {
        if (height <= bottom || height >= top) return 1f;
        float distance = height < peak ? (height - bottom) / (peak - bottom)
                : (top - height) / (top - peak);
        float blend = distance * distance * (3f - 2f * distance);
        return 1f + (scale - 1f) * blend;
    }

    private void addHead(boolean female) {
        addPart(new float[][]{
                {0f, 2.191f, 0.047f, 0.044f, 0.044f},
                {0f, 2.214f, 0.045f, 0.098f, 0.093f},
                {0f, 2.256f, 0.041f, 0.142f, 0.128f},
                {0f, 2.322f, 0.035f, 0.184f, 0.161f},
                {0f, 2.404f, 0.027f, 0.205f, 0.180f},
                {0f, 2.487f, 0.020f, 0.202f, 0.179f},
                {0f, 2.561f, 0.015f, 0.177f, 0.157f},
                {0f, 2.613f, 0.007f, 0.128f, 0.117f},
                {0f, 2.645f, 0.003f, 0.003f, 0.003f},
        }, 40, 0.24f, SKIN, NO_FOCUS);
        if (female) {
            addTiedBackHair();
        } else {
            addEllipsoid(0f, 2.473f, -0.089f, 0.209f, 0.188f, 0.14f,
                    0.24f, HAIR, NO_FOCUS);
            addEllipsoid(-0.035f, 2.585f, 0.009f, 0.209f, 0.139f, 0.194f,
                    0.24f, HAIR, NO_FOCUS);
            addEllipsoid(0.101f, 2.562f, 0.036f, 0.119f, 0.095f, 0.144f,
                    0.24f, HAIR, NO_FOCUS);
        }
        for (int side : new int[]{-1, 1}) {
            float s = side;
            addEllipsoid(s * 0.200f, 2.378f, 0.023f, 0.034f, 0.053f, 0.038f,
                    0.24f, SKIN, NO_FOCUS);
            addEllipsoid(s * 0.075f, 2.441f, 0.189f, 0.016f, 0.020f, 0.010f,
                    0.24f, FACE_DETAIL, NO_FOCUS);
            addEllipsoid(s * 0.078f, 2.480f, 0.185f, 0.027f, 0.007f, 0.009f,
                    0.24f, HAIR, NO_FOCUS);
        }
        addEllipsoid(0f, 2.393f, 0.207f, 0.026f, 0.030f, 0.031f,
                0.24f, SKIN, NO_FOCUS);
        addEllipsoid(0f, 2.336f, 0.200f, 0.031f, 0.007f, 0.009f,
                0.24f, LIP, NO_FOCUS);
    }

    private void addTiedBackHair() {
        addEllipsoid(0f, 2.466f, -0.071f, 0.219f, 0.206f, 0.169f,
                0.24f, HAIR, NO_FOCUS);
        addEllipsoid(-0.012f, 2.581f, 0.007f, 0.219f, 0.151f, 0.191f,
                0.24f, HAIR, NO_FOCUS);
        addPart(new float[][]{
                {-0.190f, 2.411f, 0.105f, 0.010f, 0.007f},
                {-0.176f, 2.468f, 0.123f, 0.043f, 0.032f},
                {-0.141f, 2.534f, 0.132f, 0.067f, 0.058f},
                {-0.080f, 2.590f, 0.126f, 0.075f, 0.060f},
                {-0.008f, 2.640f, 0.077f, 0.073f, 0.050f},
                {0.015f, 2.676f, 0.058f, 0.005f, 0.006f}
        }, 28, 0.24f, HAIR, NO_FOCUS);
        addEllipsoid(0.100f, 2.544f, -0.202f, 0.065f, 0.060f, 0.070f,
                0.24f, TRIM, NO_FOCUS);
        addPart(new float[][]{
                {0.231f, 2.106f, -0.271f, 0.007f, 0.009f},
                {0.242f, 2.168f, -0.279f, 0.048f, 0.035f},
                {0.244f, 2.255f, -0.296f, 0.077f, 0.053f},
                {0.225f, 2.355f, -0.300f, 0.092f, 0.063f},
                {0.187f, 2.448f, -0.281f, 0.093f, 0.063f},
                {0.133f, 2.523f, -0.247f, 0.074f, 0.058f},
                {0.103f, 2.562f, -0.228f, 0.032f, 0.029f},
                {0.099f, 2.570f, -0.221f, 0.005f, 0.005f}
        }, 32, 0.24f, HAIR, NO_FOCUS);
    }

    private void addShoe(float side) {
        float x = side * 0.251f;
        addPart(new float[][]{
                {x, 0.018f, 0.073f, 0.085f, 0.142f},
                {x, 0.028f, 0.074f, 0.117f, 0.180f},
                {x, 0.056f, 0.074f, 0.122f, 0.184f},
                {x, 0.078f, 0.074f, 0.111f, 0.172f},
        }, 32, 1f, SOLE, LOWER_BODY);
        addPart(new float[][]{
                {x, 0.068f, 0.074f, 0.111f, 0.170f},
                {x, 0.102f, 0.067f, 0.109f, 0.166f},
                {x, 0.132f, 0.037f, 0.093f, 0.136f},
                {x, 0.169f, 0.012f, 0.078f, 0.101f},
                {x, 0.198f, 0.008f, 0.071f, 0.083f},
        }, 32, 1f, SHOE, LOWER_BODY);
        addEllipsoid(x, 0.141f, 0.143f, 0.054f, 0.008f, 0.021f,
                1f, TRIM, LOWER_BODY);
        addEllipsoid(x, 0.162f, 0.116f, 0.046f, 0.007f, 0.021f,
                1f, TRIM, LOWER_BODY);
    }

    private void addEllipsoid(float x, float y, float z, float rx, float ry, float rz,
                              float widthResponse, int material, int region) {
        final int steps = 13;
        float[][] rings = new float[steps + 1][];
        for (int i = 0; i <= steps; i++) {
            double latitude = Math.PI * i / steps;
            float radius = (float) Math.sin(latitude);
            rings[i] = new float[]{x, y - ry * (float) Math.cos(latitude),
                    z, rx * radius, rz * radius};
        }
        addPart(rings, 24, widthResponse, material, region);
    }

    private void addPart(float[][] rings, int sectors, float widthResponse,
                         int material, int region) {
        int[] bandRegions = new int[rings.length - 1];
        Arrays.fill(bandRegions, region);
        model.add(new Part(rings, sectors, widthResponse, material, bandRegions));
    }

    private static float readMeasurement(@Nullable String value, float fallback) {
        if (value == null || value.trim().isEmpty()) return fallback;
        try {
            float parsed = Float.parseFloat(value);
            if (parsed > 0f && !Float.isInfinite(parsed)) return parsed;
        } catch (NumberFormatException ignored) {
            // An invalid or absent profile uses the neutral reference proportions.
        }
        return fallback;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }

    private static final class Part {
        final Vertex[] vertices;
        final int sectors;
        final float widthResponse;
        final int material;
        final int[] bandRegions;

        Part(float[][] rings, int sectors, float widthResponse, int material, int[] bandRegions) {
            this.sectors = sectors;
            this.widthResponse = widthResponse;
            this.material = material;
            this.bandRegions = bandRegions;
            vertices = new Vertex[rings.length * sectors];
            for (int i = 0; i < rings.length; i++) {
                float[] ring = rings[i];
                float[] previous = rings[Math.max(0, i - 1)];
                float[] next = rings[Math.min(rings.length - 1, i + 1)];
                for (int sector = 0; sector < sectors; sector++) {
                    double angle = 2 * Math.PI * sector / sectors;
                    float sin = (float) Math.sin(angle);
                    float cos = (float) Math.cos(angle);
                    float x = ring[0] + ring[3] * sin;
                    float y = ring[1];
                    float z = ring[2] + ring[4] * cos;
                    float nx = 0f;
                    float ny = i == 0 ? -1f : 1f;
                    float nz = 0f;
                    if (ring[3] > 0.00001f && ring[4] > 0.00001f) {
                        // Cross the tangents around and up the rings to get the outward normal.
                        float dx = next[0] - previous[0] + (next[3] - previous[3]) * sin;
                        float dy = next[1] - previous[1];
                        float dz = next[2] - previous[2] + (next[4] - previous[4]) * cos;
                        nx = ring[4] * sin * dy;
                        ny = -ring[4] * sin * dx - ring[3] * cos * dz;
                        nz = ring[3] * cos * dy;
                    }
                    vertices[i * sectors + sector] = new Vertex(x, y, z, nx, ny, nz);
                }
            }
        }
    }

    private static final class Vertex {
        final float x;
        final float y;
        final float z;
        final float nx;
        final float ny;
        final float nz;
        float screenX;
        float screenY;
        float depth;
        float brightness;

        Vertex(float x, float y, float z, float nx, float ny, float nz) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.nx = nx;
            this.ny = ny;
            this.nz = nz;
        }
    }
}
