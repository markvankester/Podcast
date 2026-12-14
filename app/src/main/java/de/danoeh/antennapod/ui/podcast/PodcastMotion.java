package de.danoeh.antennapod.ui.podcast;

import android.animation.ValueAnimator;
import android.os.Build;

public final class PodcastMotion {
    private PodcastMotion() {
    }

    public static boolean animatorsEnabled() {
        return Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled();
    }
}
