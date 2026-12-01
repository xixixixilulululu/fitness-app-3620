package edu.kean.fitnessapp.ui.plan;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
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
import edu.kean.fitnessapp.model.PlanSelection;

/** A small, locally rendered 3D model for choosing the part of the body to train. */
public final class WorkoutAvatarView extends View {
    public interface OnFocusSelectedListener {
        void onFocusSelected(String focus);
    }

    private static final int NO_FOCUS = 0;
    private static final int UPPER_BODY = 1;
    private static final int CORE = 2;
    private static final int LOWER_BODY = 3;
    private static final int FABRIC = 0;
    private static final int HANDS_AND_FACE = 1;
    private static final int SOLE = 2;
    private static final int FEATURE = 3;

    private static final float DEFAULT_ROTATION = -22f;
    private static final float MODEL_HEIGHT = 2.71f;
    private static final float MAX_RENDER_EDGE = 480f;
    private static final float CAMERA_SIN = 0.13917f;
    private static final float CAMERA_COS = 0.99027f;

    private final List<Part> model = new ArrayList<>();
    private final Paint stagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF stageBounds = new RectF();
    private final int[] fabricColors = new int[4];
    private final int faceColor;
    private final int soleColor;
    private final int featureColor;
    private final int highlightColor;
    private final int stageColor;
    private final int shadowColor;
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
    private float rotationDegrees = DEFAULT_ROTATION;
    private int selectedRegion;
    private int clickedRegion;
    private OnFocusSelectedListener listener;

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
        fabricColors[UPPER_BODY] = ColorUtils.blendARGB(primary, mint, 0.46f);
        fabricColors[CORE] = ColorUtils.blendARGB(primary, mint, 0.36f);
        fabricColors[LOWER_BODY] = ColorUtils.blendARGB(primary, mint, 0.24f);
        faceColor = ColorUtils.blendARGB(primary, mint, 0.77f);
        soleColor = ColorUtils.blendARGB(primary, mint, 0.63f);
        featureColor = dark;
        highlightColor = ColorUtils.blendARGB(
                ContextCompat.getColor(context, R.color.color_reward),
                ContextCompat.getColor(context, R.color.color_coral), 0.42f);
        stageColor = ColorUtils.blendARGB(surface, mint, 0.67f);
        shadowColor = ColorUtils.setAlphaComponent(primary, 58);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        buildModel();
    }

    /** Measurements vary the illustrative proportions, with no health or physique inference. */
    public void setMeasurements(@Nullable String heightCm, @Nullable String weightKg) {
        float height = readMeasurement(heightCm, 170f);
        float weight = readMeasurement(weightKg, 70f);
        heightScale = clamp(1f + (height - 170f) / 250f, 0.86f, 1.11f);
        widthScale = clamp((float) Math.pow(weight / 70f, 0.40), 0.76f, 1.33f);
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
        stagePaint.setShader(new RadialGradient(width * 0.5f, height * 0.59f,
                height * 0.62f, stageColor, ColorUtils.setAlphaComponent(stageColor, 0),
                Shader.TileMode.CLAMP));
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

        canvas.drawRect(stageBounds, stagePaint);
        int shadow = canvas.save();
        canvas.translate(getWidth() * 0.5f, getHeight() * 0.908f);
        canvas.scale(getWidth() * 0.24f * widthScale, getHeight() * 0.047f);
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
        if (listener != null && region != NO_FOCUS) {
            String focus;
            if (region == UPPER_BODY) {
                focus = PlanSelection.FOCUS_UPPER_BODY;
            } else if (region == CORE) {
                focus = PlanSelection.FOCUS_CORE;
            } else {
                focus = PlanSelection.FOCUS_LOWER_BODY;
            }
            listener.onFocusSelected(focus);
            return true;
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
            float light = Math.max(0f, (-0.48f * litX + 0.60f * litY + 0.64f * litZ)
                    / normalLength);
            vertex.brightness = 0.57f + light * 0.49f;
        }
    }

    private void drawPart(Part part) {
        Vertex[] vertices = part.vertices;
        for (int band = 0; band < part.bandRegions.length; band++) {
            int region = part.bandRegions[band];
            int color = colorFor(part.material, region);
            int bottom = band * part.sectors;
            int top = bottom + part.sectors;
            for (int i = 0; i < part.sectors; i++) {
                int next = (i + 1) % part.sectors;
                rasterize(vertices[bottom + i], vertices[bottom + next], vertices[top + i],
                        region, color);
                rasterize(vertices[top + i], vertices[bottom + next], vertices[top + next],
                        region, color);
            }
        }
    }

    private int colorFor(int material, int region) {
        int color;
        if (material == HANDS_AND_FACE) {
            color = faceColor;
        } else if (material == SOLE) {
            color = soleColor;
        } else if (material == FEATURE) {
            color = featureColor;
        } else {
            color = fabricColors[region];
        }
        if (region != NO_FOCUS && region == selectedRegion) {
            return ColorUtils.blendARGB(color, highlightColor, material == FABRIC ? 0.91f : 0.72f);
        }
        return color;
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
        // Rings are (center x, height, center z, horizontal radius, depth radius).
        float[][] torso = {
                {0f, 1.13f, 0.01f, 0.03f, 0.04f},
                {0f, 1.18f, 0.00f, 0.24f, 0.18f},
                {0f, 1.27f, 0.00f, 0.34f, 0.235f},
                {0f, 1.40f, 0.015f, 0.33f, 0.232f},
                {0f, 1.55f, 0.015f, 0.305f, 0.213f},
                {0f, 1.69f, 0.01f, 0.33f, 0.219f},
                {0f, 1.80f, 0.01f, 0.375f, 0.248f},
                {0f, 1.94f, 0f, 0.403f, 0.249f},
                {0f, 2.07f, 0f, 0.383f, 0.215f},
                {0f, 2.145f, 0f, 0.28f, 0.164f},
                {0f, 2.185f, 0f, 0.102f, 0.094f},
                {0f, 2.19f, 0f, 0.002f, 0.002f},
        };
        model.add(new Part(torso, 28, 1f, FABRIC, new int[]{
                LOWER_BODY, LOWER_BODY, CORE, CORE, CORE, UPPER_BODY,
                UPPER_BODY, UPPER_BODY, UPPER_BODY, UPPER_BODY, UPPER_BODY
        }));

        addEllipsoid(0f, 2.17f, 0f, 0.122f, 0.15f, 0.12f, 0.18f,
                HANDS_AND_FACE, NO_FOCUS);
        addEllipsoid(0f, 2.43f, 0.016f, 0.237f, 0.274f, 0.214f, 0.18f,
                HANDS_AND_FACE, NO_FOCUS);

        for (int side : new int[]{-1, 1}) {
            float s = side;
            addEllipsoid(s * 0.082f, 2.46f, 0.219f, 0.021f, 0.027f, 0.013f,
                    0.18f, FEATURE, NO_FOCUS);

            float[][] arm = {
                    {s * 0.584f, 1.331f, 0.035f, 0.053f, 0.06f},
                    {s * 0.569f, 1.425f, 0.03f, 0.058f, 0.07f},
                    {s * 0.533f, 1.572f, 0.003f, 0.078f, 0.092f},
                    {s * 0.491f, 1.704f, 0f, 0.084f, 0.093f},
                    {s * 0.443f, 1.836f, 0f, 0.121f, 0.117f},
                    {s * 0.389f, 1.952f, 0f, 0.133f, 0.138f},
                    {s * 0.368f, 2.043f, 0f, 0.095f, 0.104f},
                    {s * 0.349f, 2.077f, 0f, 0.006f, 0.006f},
            };
            addPart(arm, 20, 0.96f, FABRIC, UPPER_BODY);
            addEllipsoid(s * 0.594f, 1.314f, 0.042f, 0.069f, 0.098f, 0.071f,
                    0.96f, HANDS_AND_FACE, UPPER_BODY);

            float[][] leg = {
                    {s * 0.249f, 0.123f, 0.003f, 0.075f, 0.083f},
                    {s * 0.243f, 0.265f, 0f, 0.084f, 0.090f},
                    {s * 0.231f, 0.435f, -0.014f, 0.101f, 0.109f},
                    {s * 0.214f, 0.606f, 0.008f, 0.097f, 0.111f},
                    {s * 0.197f, 0.751f, 0.016f, 0.119f, 0.135f},
                    {s * 0.174f, 0.924f, 0.01f, 0.148f, 0.165f},
                    {s * 0.151f, 1.088f, 0.006f, 0.162f, 0.189f},
                    {s * 0.137f, 1.257f, 0.003f, 0.145f, 0.162f},
                    {s * 0.130f, 1.30f, 0f, 0.025f, 0.025f},
            };
            addPart(leg, 22, 1f, FABRIC, LOWER_BODY);
            addEllipsoid(s * 0.255f, 0.119f, 0.074f, 0.115f, 0.108f, 0.178f,
                    1f, FABRIC, LOWER_BODY);
            addEllipsoid(s * 0.257f, 0.055f, 0.074f, 0.122f, 0.048f, 0.186f,
                    1f, SOLE, LOWER_BODY);
        }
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
