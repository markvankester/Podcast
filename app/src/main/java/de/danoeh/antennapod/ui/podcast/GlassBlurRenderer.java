package de.danoeh.antennapod.ui.podcast;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RecordingCanvas;
import android.graphics.RenderNode;
import android.util.Log;
import android.view.View;
import android.view.ViewParent;
import androidx.annotation.RequiresApi;
import com.google.android.material.color.MaterialColors;
import de.danoeh.antennapod.R;
import java.util.HashMap;
import java.util.Map;

@RequiresApi(31)
final class GlassBlurRenderer {
    private static final String TAG = "GlassBlurRenderer";
    private static final float BLUR_DP = 20f;
    private static final long SAME_FRAME_NANOS = 4_000_000L;
    static final float CONTENT_SCALE = 0.25f;
    private static final Map<View, SharedContent> SHARED = new HashMap<>();

    private final View glass;
    private final View content;
    private final SharedContent shared;
    private final RenderNode node = new RenderNode("podcast_glass");
    private final int[] glassLocation = new int[2];
    private final int[] contentLocation = new int[2];
    private final int padding;
    private boolean recorded = false;
    private boolean failed = false;
    private long recordedVersion = -1;
    private int recordedDx = Integer.MIN_VALUE, recordedDy = Integer.MIN_VALUE, recordedW = -1, recordedH = -1;

    GlassBlurRenderer(View glass, View content) {
        this.glass = glass;
        this.content = content;
        float blur = PodcastMetrics.dp(glass.getContext(), BLUR_DP);
        padding = Math.round(blur * 2);
        int backgroundColor = MaterialColors.getColor(glass, R.attr.podcast_background, Color.WHITE);
        SharedContent existing = SHARED.get(content);
        if (existing == null) {
            existing = new SharedContent(content, backgroundColor);
            SHARED.put(content, existing);
        }
        shared = existing;
        shared.users++;
        node.setRenderEffect(GlassEffects.blurSaturation(glass.getContext(), blur * CONTENT_SCALE));
    }

    void forceRecord() {
        shared.recorded = false;
    }

    void release() {
        node.discardDisplayList();
        recorded = false;
        shared.users--;
        if (shared.users <= 0) {
            shared.node.discardDisplayList();
            if (shared.previous != null) shared.previous.discardDisplayList();
            SHARED.remove(content);
        }
    }

    private boolean isVisibleOnScreen(boolean ignoreAlpha) {
        if (!glass.isShown()) {
            return false;
        }
        View view = glass;
        while (true) {
            if (!ignoreAlpha && view.getAlpha() <= 0f) {
                return false;
            }
            ViewParent parent = view.getParent();
            if (!(parent instanceof View)) {
                return true;
            }
            view = (View) parent;
        }
    }

    void record() {
        record(true);
    }

    private void record(boolean redrawIfFirst) {
        if (failed || SharedContent.recordingNow) {
            return;
        }
        int width = glass.getWidth();
        int height = glass.getHeight();
        if (width == 0 || height == 0 || !isVisibleOnScreen(!recorded) || !content.isAttachedToWindow()) {
            recorded = false;
            return;
        }
        try {
            if (!shared.record()) {
                recorded = false;
                return;
            }
            glass.getLocationOnScreen(glassLocation);
            content.getLocationOnScreen(contentLocation);
            int dx = contentLocation[0] - glassLocation[0];
            int dy = contentLocation[1] - glassLocation[1];
            if (recorded && recordedVersion == shared.version && dx == recordedDx && dy == recordedDy
                    && width == recordedW && height == recordedH && node.hasDisplayList()) {
                return;
            }
            int nodeWidth = (int) Math.ceil((width + 2 * padding) * CONTENT_SCALE);
            int nodeHeight = (int) Math.ceil((height + 2 * padding) * CONTENT_SCALE);
            node.setPosition(0, 0, nodeWidth, nodeHeight);
            RecordingCanvas canvas = node.beginRecording(nodeWidth, nodeHeight);
            try {
                canvas.translate((dx + padding) * CONTENT_SCALE, (dy + padding) * CONTENT_SCALE);
                canvas.drawRenderNode(shared.node);
            } finally {
                node.endRecording();
            }
            recordedVersion = shared.version;
            recordedDx = dx;
            recordedDy = dy;
            recordedW = width;
            recordedH = height;
            if (!recorded && redrawIfFirst) {
                glass.invalidate();
            }
            recorded = true;
        } catch (RuntimeException e) {
            Log.e(TAG, "Disabling glass blur", e);
            failed = true;
            recorded = false;
        }
    }

    boolean draw(Canvas canvas) {
        if (failed || !canvas.isHardwareAccelerated()) {
            return false;
        }
        if (!recorded && !SharedContent.recordingNow) {
            record(false);
        }
        if (!recorded) {
            return false;
        }
        canvas.translate(-padding, -padding);
        canvas.scale(1f / CONTENT_SCALE, 1f / CONTENT_SCALE);
        canvas.drawRenderNode(node);
        return true;
    }

    private static final class SharedContent {
        final View content;
        RenderNode node = new RenderNode("podcast_glass_content");
        RenderNode previous = null;
        final int backgroundColor;
        int users = 0;
        long lastRecordEnd = 0;
        boolean recorded = false;
        long version = 0;
        private int recordedWidth = -1, recordedHeight = -1, recordedScrollX, recordedScrollY;
        static boolean recordingNow;

        SharedContent(View content, int backgroundColor) {
            this.content = content;
            this.backgroundColor = backgroundColor;
        }

        boolean record() {
            long now = System.nanoTime();
            if (recorded && now - lastRecordEnd < SAME_FRAME_NANOS && node.hasDisplayList()) {
                return true;
            }
            int width = content.getWidth();
            int height = content.getHeight();
            if (width == 0 || height == 0) {
                return false;
            }
            if (recorded && node.hasDisplayList() && !content.isDirty()
                    && width == recordedWidth && height == recordedHeight
                    && content.getScrollX() == recordedScrollX && content.getScrollY() == recordedScrollY) {
                return true;
            }
            previous = node;
            node = new RenderNode("podcast_glass_content");
            int layerWidth = Math.max(1, (int) Math.ceil(width * CONTENT_SCALE));
            int layerHeight = Math.max(1, (int) Math.ceil(height * CONTENT_SCALE));
            node.setPosition(0, 0, layerWidth, layerHeight);
            node.setUseCompositingLayer(true, null);
            RecordingCanvas canvas = node.beginRecording(layerWidth, layerHeight);
            recordingNow = true;
            try {
                canvas.scale(CONTENT_SCALE, CONTENT_SCALE);
                canvas.save();
                canvas.translate(-content.getScrollX(), -content.getScrollY());
                canvas.drawColor(backgroundColor);
                content.draw(canvas);
                canvas.restore();
            } finally {
                recordingNow = false;
                node.endRecording();
            }
            version++;
            recordedWidth = width;
            recordedHeight = height;
            recordedScrollX = content.getScrollX();
            recordedScrollY = content.getScrollY();
            recorded = true;
            lastRecordEnd = System.nanoTime();
            return true;
        }
    }
}
