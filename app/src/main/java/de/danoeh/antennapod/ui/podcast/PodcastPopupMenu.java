package de.danoeh.antennapod.ui.podcast;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.util.Consumer;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.color.MaterialColors;
import de.danoeh.antennapod.R;
import java.util.ArrayList;
import java.util.List;

public final class PodcastPopupMenu {
    private static final int WIDTH_DP = 268;

    public static final class Entry {
        final int id;
        @Nullable
        final Drawable icon;
        final CharSequence label;
        @Nullable
        final CharSequence value;
        final boolean startsGroup;
        @Nullable
        Boolean checked;
        boolean opensSubmenu;
        boolean enabled = true;
        boolean destructive;

        public Entry(int id, @Nullable Drawable icon, CharSequence label,
                     @Nullable CharSequence value, boolean startsGroup) {
            this.id = id;
            this.icon = icon;
            this.label = label;
            this.value = value;
            this.startsGroup = startsGroup;
        }

        public Entry setChecked(@Nullable Boolean checked) {
            this.checked = checked;
            return this;
        }

        public Entry setOpensSubmenu(boolean opensSubmenu) {
            this.opensSubmenu = opensSubmenu;
            return this;
        }

        public Entry setEnabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Entry setDestructive(boolean destructive) {
            this.destructive = destructive;
            return this;
        }
    }

    public static final class Colors {
        @ColorInt
        final int background;
        @ColorInt
        final int border;
        @ColorInt
        final int text;
        @ColorInt
        final int secondary;
        @ColorInt
        final int divider;
        @ColorInt
        final int ripple;
        @ColorInt
        final int accent;
        @ColorInt
        int accentSoft;
        boolean themed = false;

        public Colors(@ColorInt int background, @ColorInt int border, @ColorInt int text,
                      @ColorInt int secondary, @ColorInt int divider, @ColorInt int ripple, @ColorInt int accent) {
            this.background = background;
            this.border = border;
            this.text = text;
            this.secondary = secondary;
            this.divider = divider;
            this.ripple = ripple;
            this.accent = accent;
        }

        public static Colors forPlayer(Context context, @ColorInt int baseColor) {
            Colors colors = new Colors(ColorUtils.blendARGB(baseColor, Color.BLACK, 0.45f) | 0xFF000000,
                    ContextCompat.getColor(context, R.color.podcast_white_a2E), Color.WHITE,
                    ContextCompat.getColor(context, R.color.podcast_white_aB3),
                    ContextCompat.getColor(context, R.color.podcast_white_a1F),
                    ContextCompat.getColor(context, R.color.podcast_white_a33), Color.WHITE);
            colors.accentSoft = ContextCompat.getColor(context, R.color.podcast_white_a24);
            return colors;
        }

        public static Colors fromTheme(Context context) {
            int text = MaterialColors.getColor(context, R.attr.podcast_text_primary, Color.BLACK);
            Colors colors = new Colors(MaterialColors.getColor(context, R.attr.podcast_menu_surface, Color.WHITE),
                    MaterialColors.getColor(context, R.attr.podcast_glass_border,
                            ContextCompat.getColor(context, R.color.podcast_glass_border_fallback)),
                    text,
                    MaterialColors.getColor(context, R.attr.podcast_text_secondary, Color.GRAY),
                    MaterialColors.getColor(context, R.attr.podcast_popup_divider, Color.LTGRAY),
                    ColorUtils.setAlphaComponent(text, 31),
                    MaterialColors.getColor(context, R.attr.podcast_accent, Color.RED));
            colors.themed = true;
            colors.accentSoft = MaterialColors.getColor(context, R.attr.podcast_accent_soft, Color.LTGRAY);
            return colors;
        }
    }

    private PodcastPopupMenu() {
    }

    public static PopupWindow show(View anchor, Colors colors, List<Entry> entries, Consumer<Integer> onClick) {
        Context context = anchor.getContext();
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        int padding = PodcastMetrics.dp(context, 6);
        list.setPadding(0, padding, 0, padding);
        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(list);

        boolean anyIcon = false;
        for (Entry entry : entries) {
            anyIcon |= entry.icon != null;
        }

        GlassLayout glass = createGlass(context, colors, findActivity(context));
        glass.setCornerRadius(context.getResources().getDimension(R.dimen.podcast_radius_large), false);
        glass.addView(scroll);
        FrameLayout frame = new FrameLayout(context);
        int shadow = PodcastMetrics.dp(context, 14);
        frame.setPadding(shadow, shadow, shadow, shadow);
        frame.setClipToPadding(false);
        frame.addView(glass, new FrameLayout.LayoutParams(PodcastMetrics.dp(context, WIDTH_DP),
                ViewGroup.LayoutParams.WRAP_CONTENT));

        PopupWindow popup = new PopupWindow(frame, PodcastMetrics.dp(context, WIDTH_DP) + 2 * shadow,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            if (entry.startsGroup && i > 0) {
                list.addView(createDivider(context, colors));
            }
            View row = createRow(context, colors, entry, anyIcon);
            if (entry.enabled) {
                row.setOnClickListener(v -> {
                    PodcastHaptics.tap(v);
                    popup.dismiss();
                    onClick.accept(entry.id);
                });
            } else {
                row.setAlpha(0.4f);
            }
            list.addView(row);
        }

        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setAnimationStyle(0);
        OutsideDrags outsideDrags = new OutsideDrags(popup, anchor.getRootView());
        popup.setTouchInterceptor(outsideDrags);
        View.OnAttachStateChangeListener closeWithAnchor = new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                popup.dismiss();
            }
        };
        anchor.addOnAttachStateChangeListener(closeWithAnchor);
        popup.setOnDismissListener(() -> {
            anchor.removeOnAttachStateChangeListener(closeWithAnchor);
            outsideDrags.cancelPassing();
            outsideDrags.clearDown();
        });
        Activity host = findActivity(context);
        if (!anchor.isAttachedToWindow() || (host != null && (host.isFinishing() || host.isDestroyed()))) {
            anchor.removeOnAttachStateChangeListener(closeWithAnchor);
            return popup;
        }
        popup.showAsDropDown(anchor, shadow, PodcastMetrics.dp(context, 8) - shadow, Gravity.END);

        View window = frame.getRootView();
        window.setAlpha(0f);
        window.setScaleX(0.92f);
        window.setScaleY(0.92f);
        window.setPivotY(shadow);
        window.setPivotX(PodcastMetrics.dp(context, WIDTH_DP) + shadow);
        window.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(160).start();
        return popup;
    }

    public static BottomSheetDialog showSheet(Context context, @Nullable CharSequence title, List<Entry> entries,
                                              Consumer<Integer> onClick) {
        Colors colors = Colors.fromTheme(context);
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, PodcastMetrics.dp(context, 10), 0, PodcastMetrics.dp(context, 16));
        LayoutInflater.from(context).inflate(R.layout.podcast_sheet_handle, list, true);
        if (title != null) {
            TextView header = new TextView(context);
            header.setText(title);
            header.setTextColor(colors.text);
            header.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    context.getResources().getDimension(R.dimen.podcast_text_popup_title));
            header.setTypeface(ResourcesCompat.getFont(context, R.font.manrope_extrabold));
            header.setMaxLines(2);
            header.setEllipsize(TextUtils.TruncateAt.END);
            int horizontal = PodcastMetrics.dp(context, 22);
            header.setPadding(horizontal, 0, horizontal, PodcastMetrics.dp(context, 10));
            list.addView(header);
        }
        boolean anyIcon = false;
        for (Entry entry : entries) {
            anyIcon |= entry.icon != null;
        }
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            if (entry.startsGroup && i > 0) {
                list.addView(createDivider(context, colors));
            }
            View row = createRow(context, colors, entry, anyIcon);
            int horizontal = PodcastMetrics.dp(context, 22) - rowMargin(context);
            row.setPadding(horizontal, 0, horizontal, 0);
            if (entry.enabled) {
                row.setOnClickListener(v -> {
                    PodcastHaptics.tap(v);
                    dialog.dismiss();
                    onClick.accept(entry.id);
                });
            } else {
                row.setAlpha(0.4f);
            }
            list.addView(row);
        }
        NestedScrollView scroll = new NestedScrollView(context);
        scroll.addView(list);
        dialog.setContentView(scroll);
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.show();
        applyGlass(dialog);
        return dialog;
    }

    public static void applyGlass(BottomSheetDialog dialog) {
        FrameLayout container = dialog.findViewById(R.id.design_bottom_sheet);
        Activity activity = findActivity(dialog.getContext());
        if (container == null || activity == null || container.getTag(R.id.podcast_glass_applied) != null) {
            return;
        }
        container.setTag(R.id.podcast_glass_applied, true);
        container.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
        GlassLayout glass = createGlass(dialog.getContext(), null, activity);
        glass.setCornerRadius(dialog.getContext().getResources().getDimension(R.dimen.podcast_radius_sheet), true);
        FrameLayout.LayoutParams glassParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        glassParams.bottomMargin = -container.getPaddingBottom();
        container.setClipToPadding(false);
        container.addView(glass, 0, glassParams);
        container.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (glassParams.bottomMargin != -container.getPaddingBottom()) {
                glassParams.bottomMargin = -container.getPaddingBottom();
                glass.setLayoutParams(glassParams);
            }
        });
    }

    private static GlassLayout createGlass(Context context, @Nullable Colors colors, @Nullable Activity activity) {
        GlassLayout glass = new GlassLayout(context);
        glass.setElevation(colors != null ? PodcastMetrics.dp(context, 10) : 0);
        if (activity != null) {
            glass.setBlurSnapshot(activity.getWindow());
        }
        if (colors != null && !colors.themed) {
            glass.setGlassColors(ColorUtils.setAlphaComponent(colors.background, 0xC8),
                    ColorUtils.setAlphaComponent(colors.background, 0xF2), colors.border,
                    ContextCompat.getColor(context, R.color.podcast_white_a1E));
        }
        return glass;
    }

    private static final class OutsideDrags implements View.OnTouchListener {
        private final PopupWindow popup;
        private final View screen;
        private final int slop;
        private final int[] popupLocation = new int[2];
        private final int[] screenLocation = new int[2];
        @Nullable
        private MotionEvent down;
        @Nullable
        private MotionEvent last;
        private boolean passing;

        OutsideDrags(PopupWindow popup, View screen) {
            this.popup = popup;
            this.screen = screen;
            slop = ViewConfiguration.get(screen.getContext()).getScaledTouchSlop();
        }

        @Override
        public boolean onTouch(View popupView, MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                clearDown();
                passing = false;
                boolean outside = event.getX() < 0 || event.getY() < 0
                        || event.getX() >= popupView.getWidth() || event.getY() >= popupView.getHeight();
                if (!outside) {
                    return false;
                }
                down = onScreen(popupView, event);
                return true;
            }
            if (down == null) {
                return false;
            }
            MotionEvent moved = onScreen(popupView, event);
            if (action == MotionEvent.ACTION_MOVE && !passing
                    && Math.hypot(moved.getX() - down.getX(), moved.getY() - down.getY()) > slop) {
                passing = true;
                popupView.animate().alpha(0f).setDuration(120).start();
                screen.dispatchTouchEvent(down);
            }
            if (passing) {
                screen.dispatchTouchEvent(moved);
                if (last != null) {
                    last.recycle();
                }
                last = MotionEvent.obtain(moved);
            }
            moved.recycle();
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                passing = false;
                clearDown();
                popup.dismiss();
            }
            return true;
        }

        private MotionEvent onScreen(View popupView, MotionEvent event) {
            popupView.getLocationOnScreen(popupLocation);
            screen.getLocationOnScreen(screenLocation);
            MotionEvent copy = MotionEvent.obtain(event);
            copy.offsetLocation(popupLocation[0] - screenLocation[0], popupLocation[1] - screenLocation[1]);
            return copy;
        }

        private void cancelPassing() {
            if (passing && last != null) {
                last.setAction(MotionEvent.ACTION_CANCEL);
                screen.dispatchTouchEvent(last);
            }
            passing = false;
        }

        private void clearDown() {
            if (last != null) {
                last.recycle();
                last = null;
            }
            if (down != null) {
                down.recycle();
            }
            down = null;
        }
    }

    @Nullable
    private static Activity findActivity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) {
                return (Activity) context;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    public static void showChoiceSheet(Context context, CharSequence title, String[] items, int selectedIndex,
                                       Consumer<Integer> onPick) {
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < items.length; i++) {
            entries.add(new Entry(i, null, items[i], null, false).setChecked(i == selectedIndex));
        }
        showSheet(context, title, entries, onPick);
    }

    private static View createRow(Context context, Colors colors, Entry entry, boolean iconColumn) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        final boolean selected = Boolean.TRUE.equals(entry.checked);
        int margin = rowMargin(context);
        int horizontal = PodcastMetrics.dp(context, 18) - margin;
        row.setPadding(horizontal, 0, horizontal, 0);
        row.setMinimumHeight(PodcastMetrics.dp(context, 50));
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(context.getResources().getDimension(R.dimen.podcast_radius_medium));
        shape.setColor(selected ? colors.accentSoft : Color.TRANSPARENT);
        GradientDrawable mask = new GradientDrawable();
        mask.setCornerRadius(context.getResources().getDimension(R.dimen.podcast_radius_medium));
        mask.setColor(Color.WHITE);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(colors.ripple), shape, mask));
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        rowParams.setMargins(margin, selected ? PodcastMetrics.dp(context, 2) : 0, margin,
                selected ? PodcastMetrics.dp(context, 2) : 0);
        row.setLayoutParams(rowParams);

        int errorColor = MaterialColors.getColor(context, R.attr.colorError, Color.RED);
        int iconSize = PodcastMetrics.dp(context, 20);
        if (iconColumn) {
            ImageView icon = new ImageView(context);
            if (entry.icon != null) {
                icon.setImageDrawable(entry.icon.mutate());
                icon.setImageTintList(ColorStateList.valueOf(entry.destructive ? errorColor : colors.text));
                icon.setAlpha(0.9f);
            }
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(iconSize, iconSize);
            iconParams.setMarginEnd(PodcastMetrics.dp(context, 14));
            row.addView(icon, iconParams);
        }

        TextView label = new TextView(context);
        label.setText(entry.label);
        label.setTextColor(entry.destructive ? errorColor : selected ? colors.accent : colors.text);
        label.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                context.getResources().getDimension(R.dimen.podcast_text_l));
        label.setTypeface(ResourcesCompat.getFont(context,
                selected ? R.font.manrope_extrabold : R.font.manrope_semibold));
        label.setMaxLines(2);
        int vertical = PodcastMetrics.dp(context, 12);
        label.setPadding(0, vertical, 0, vertical);
        row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (entry.value != null) {
            TextView value = new TextView(context);
            value.setText(entry.value);
            value.setTextColor(colors.secondary);
            value.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    context.getResources().getDimension(R.dimen.podcast_text_m));
            value.setTypeface(ResourcesCompat.getFont(context, R.font.manrope_bold));
            LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            valueParams.setMarginStart(PodcastMetrics.dp(context, 8));
            row.addView(value, valueParams);
        }
        int trailing = 0;
        int trailingTint = colors.secondary;
        if (entry.opensSubmenu) {
            trailing = R.drawable.podcast_ic_chevron_right;
        } else if (Boolean.TRUE.equals(entry.checked)) {
            trailing = R.drawable.podcast_ic_check;
            trailingTint = colors.accent;
        }
        if (trailing != 0) {
            ImageView end = new ImageView(context);
            end.setImageResource(trailing);
            end.setImageTintList(ColorStateList.valueOf(trailingTint));
            LinearLayout.LayoutParams endParams = new LinearLayout.LayoutParams(iconSize, iconSize);
            endParams.setMarginStart(PodcastMetrics.dp(context, 8));
            row.addView(end, endParams);
        }
        return row;
    }

    private static int rowMargin(Context context) {
        return PodcastMetrics.dp(context, 8);
    }

    private static View createDivider(Context context, Colors colors) {
        View divider = new View(context);
        divider.setBackgroundColor(colors.divider);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                PodcastMetrics.dp(context, 1));
        int margin = PodcastMetrics.dp(context, 6);
        params.setMargins(PodcastMetrics.dp(context, 18), margin, PodcastMetrics.dp(context, 18), margin);
        divider.setLayoutParams(params);
        return divider;
    }
}
