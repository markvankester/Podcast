package de.danoeh.antennapod.ui.screen.playback.audio;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ActionProvider;
import androidx.core.internal.view.SupportMenuItem;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.fragment.app.Fragment;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
import androidx.media3.session.MediaController;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.request.RequestOptions;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomsheet.BottomSheetBehavior;

import de.danoeh.antennapod.model.feed.Feed;
import de.danoeh.antennapod.playback.service.PlaybackController;
import de.danoeh.antennapod.playback.service.PlaybackServiceInterface;
import de.danoeh.antennapod.playback.service.PlaybackServiceStarter;
import de.danoeh.antennapod.storage.database.DBReader;
import de.danoeh.antennapod.storage.database.DBWriter;
import de.danoeh.antennapod.storage.preferences.PlaybackPreferences;
import de.danoeh.antennapod.ui.appstartintent.MainActivityStarter;
import de.danoeh.antennapod.ui.appstartintent.OnlineFeedviewActivityStarter;
import de.danoeh.antennapod.ui.chapters.ChapterUtils;
import de.danoeh.antennapod.ui.episodes.PlaybackSpeedUtils;
import de.danoeh.antennapod.ui.episodes.TimeSpeedConverter;
import de.danoeh.antennapod.ui.podcast.PodcastHaptics;
import de.danoeh.antennapod.ui.podcast.PodcastPopupMenu;
import de.danoeh.antennapod.ui.screen.playback.MediaPlayerErrorDialog;
import de.danoeh.antennapod.ui.podcast.PodcastMetrics;
import de.danoeh.antennapod.ui.podcast.player.PlayerContentLayout;
import de.danoeh.antennapod.ui.podcast.player.PlayerCoverView;
import de.danoeh.antennapod.ui.podcast.player.PlayerGlassLayout;
import de.danoeh.antennapod.ui.podcast.player.PlayerPalette;
import de.danoeh.antennapod.ui.podcast.player.PlayerPanel;
import de.danoeh.antennapod.ui.podcast.player.PlayerSeekBar;
import de.danoeh.antennapod.ui.screen.playback.SleepTimerDialog;
import de.danoeh.antennapod.ui.screen.episode.ItemPagerFragment;
import de.danoeh.antennapod.ui.screen.playback.TranscriptDialogFragment;
import de.danoeh.antennapod.ui.screen.playback.VariableSpeedDialog;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import de.danoeh.antennapod.R;
import de.danoeh.antennapod.activity.MainActivity;
import de.danoeh.antennapod.model.playback.MediaType;
import de.danoeh.antennapod.ui.appstartintent.VideoPlayerActivityStarter;
import de.danoeh.antennapod.ui.common.Converter;
import de.danoeh.antennapod.ui.screen.feed.preferences.SkipPreferenceDialog;
import de.danoeh.antennapod.event.FeedItemEvent;
import de.danoeh.antennapod.event.PlayerErrorEvent;
import de.danoeh.antennapod.event.PlayerStatusEvent;
import de.danoeh.antennapod.event.QueueEvent;
import de.danoeh.antennapod.event.playback.BufferUpdateEvent;
import de.danoeh.antennapod.event.playback.PlaybackPositionEvent;
import de.danoeh.antennapod.event.playback.PlaybackServiceEvent;
import de.danoeh.antennapod.event.playback.SleepTimerUpdatedEvent;
import de.danoeh.antennapod.ui.episodeslist.FeedItemMenuHandler;
import de.danoeh.antennapod.ui.episodes.ImageResourceUtils;
import de.danoeh.antennapod.model.feed.Chapter;
import de.danoeh.antennapod.model.feed.FeedItem;
import de.danoeh.antennapod.model.feed.FeedMedia;
import de.danoeh.antennapod.playback.cast.CastEnabledActivity;
import de.danoeh.antennapod.storage.preferences.UserPreferences;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * Shows the audio player.
 */
public class AudioPlayerFragment extends Fragment implements
        SeekBar.OnSeekBarChangeListener, MaterialToolbar.OnMenuItemClickListener {
    public static final String TAG = "AudioPlayerFragment";
    public static final int POS_COVER = 0;
    public static final int POS_DESCRIPTION = 1;
    private static final int COLOR_ANIMATION_MS = 600;

    private View root;
    private View background;
    private PlayerCoverView coverView;
    private ImageView coverBlurView;
    private PlayerGlassLayout sheet;
    private View sheetContent;
    private View topBar;
    private PlayerContentLayout contentLayout;
    private TextView txtvShow;
    private TextView txtvTitle;
    private ImageButton butFavorite;
    private View chapterLine;
    private TextView txtvChapterNumber;
    private TextView txtvChapterName;
    private TextView txtvSleepValue;
    private View sleepChip;
    private PopupWindow playerMenu;
    private TextView txtvPosition;
    private TextView txtvLength;
    private PlayerSeekBar sbPosition;
    private ImageButton butRev;
    private TextView txtvRev;
    private ImageButton butPlay;
    private ImageButton butFF;
    private TextView txtvFF;
    private ImageButton butSkip;
    private MaterialToolbar toolbar;
    private ProgressBar progressIndicator;
    private CardView cardViewSeek;
    private TextView txtvSeek;
    private FrameLayout castHost;
    private PlayerPanel panel;
    private OnBackPressedCallback panelBackCallback;

    private FeedMedia currentMedia;
    private Disposable disposable;
    private boolean showTimeLeft;
    private boolean seekedToChapterStart = false;
    private int currentChapterIndex = -1;
    private boolean isPlaying = false;
    private boolean coverScaleInitialised = false;
    private SpringAnimation coverScaleX;
    private SpringAnimation coverScaleY;
    private boolean sleepTimerActive = false;
    private boolean castAttached = false;
    private long coverMediaId = -1;
    private int displayedColor = PlayerPalette.FALLBACK_COLOR;
    private ValueAnimator colorAnimator;
    private CustomTarget<Bitmap> coverTarget;
    private boolean systemBarsExpanded = false;
    private boolean savedLightStatusBars = false;
    private boolean savedLightNavigationBars = false;
    private int statusInset = 0;
    private int navigationInset = 0;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        root = inflater.inflate(R.layout.audioplayer_fragment, container, false);
        root.setOnTouchListener((v, event) -> true); // Avoid clicks going through player to fragments below
        toolbar = root.findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(this);
        toolbar.inflateMenu(R.menu.mediaplayer);

        ExternalPlayerFragment externalPlayerFragment = new ExternalPlayerFragment();
        getChildFragmentManager().beginTransaction()
                .replace(R.id.playerFragment, externalPlayerFragment, ExternalPlayerFragment.TAG)
                .commit();

        background = root.findViewById(R.id.podcast_player_background);
        coverView = root.findViewById(R.id.podcast_player_cover);
        coverScaleInitialised = false;
        coverScaleX = null;
        coverScaleY = null;
        coverBlurView = root.findViewById(R.id.podcast_player_cover_blur);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            coverBlurView.setRenderEffect(RenderEffect.createBlurEffect(70, 70, Shader.TileMode.CLAMP));
            coverBlurView.setOutlineProvider(ViewOutlineProvider.BOUNDS);
            coverBlurView.setClipToOutline(true);
        }
        sheet = root.findViewById(R.id.podcast_player_sheet);
        sheetContent = root.findViewById(R.id.podcast_player_sheet_content);
        topBar = root.findViewById(R.id.podcast_player_topbar);
        contentLayout = root.findViewById(R.id.playerContent);
        txtvShow = root.findViewById(R.id.podcast_player_show);
        txtvTitle = root.findViewById(R.id.podcast_player_title);
        butFavorite = root.findViewById(R.id.podcast_player_favorite);
        chapterLine = root.findViewById(R.id.podcast_player_chapter_line);
        txtvChapterNumber = root.findViewById(R.id.podcast_player_chapter_number);
        txtvChapterName = root.findViewById(R.id.podcast_player_chapter_name);
        txtvSleepValue = root.findViewById(R.id.podcast_player_sleep_value);
        sleepChip = root.findViewById(R.id.podcast_player_sleep);
        castHost = root.findViewById(R.id.podcast_player_cast_host);
        sbPosition = root.findViewById(R.id.sbPosition);
        txtvPosition = root.findViewById(R.id.txtvPosition);
        txtvLength = root.findViewById(R.id.txtvLength);
        butRev = root.findViewById(R.id.butRev);
        txtvRev = root.findViewById(R.id.txtvRev);
        butPlay = root.findViewById(R.id.butPlay);
        butFF = root.findViewById(R.id.butFF);
        txtvFF = root.findViewById(R.id.txtvFF);
        butSkip = root.findViewById(R.id.butSkip);
        progressIndicator = root.findViewById(R.id.progLoading);
        cardViewSeek = root.findViewById(R.id.cardViewSeek);
        txtvSeek = root.findViewById(R.id.txtvSeek);

        root.findViewById(R.id.podcast_player_more).setOnClickListener(this::showMoreMenu);
        butFavorite.setOnClickListener(v -> toggleFavorite());

        panel = new PlayerPanel(this, root, new PlayerPanel.Callbacks() {
            @Override
            public void onTogglePlayback() {
                togglePlayback();
            }

            @Override
            public void onPlayItem(FeedItem item) {
                if (item.getMedia() != null) {
                    new PlaybackServiceStarter(getContext(), item.getMedia()).start();
                }
            }

            @Override
            public void onSeekToChapter(Chapter chapter) {
                PlaybackController.bindToMedia3Service(getContext(), controller -> {
                    if (!controller.isPlaying()) {
                        controller.play();
                    }
                    controller.seekTo(chapter.getStart());
                });
            }

            @Override
            public void onTimecodeSelected(int time) {
                PlaybackController.bindToMedia3Service(getContext(), controller -> controller.seekTo(time));
            }

            @Override
            public void onOpenStateChanged(boolean open) {
                onPanelOpenChanged(open);
            }
        });
        panelBackCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                panel.close(true);
            }
        };
        contentLayout.bind(new PlayerContentLayout.SwipeHost() {
            @Override
            public boolean canSwipeUp() {
                MainActivity activity = mainActivity();
                return activity != null && currentMedia != null
                        && activity.getBottomSheet().getState() == BottomSheetBehavior.STATE_EXPANDED;
            }

            @Override
            public void onSwipeUpStarted() {
                panel.onSwipeStarted();
            }
        }, panel.getLayer(), sbPosition);
        root.findViewById(R.id.podcast_player_open_queue).setOnClickListener(v -> {
            PodcastHaptics.tap(v);
            panel.open(PlayerPanel.TAB_QUEUE);
        });
        root.findViewById(R.id.podcast_player_open_chapters).setOnClickListener(v -> {
            PodcastHaptics.tap(v);
            panel.open(PlayerPanel.TAB_CHAPTERS);
        });
        root.findViewById(R.id.podcast_player_open_notes).setOnClickListener(v -> {
            PodcastHaptics.tap(v);
            panel.open(PlayerPanel.TAB_NOTES);
        });
        sleepChip.setOnClickListener(v -> {
            PodcastHaptics.tap(v);
            new SleepTimerDialog().show(getChildFragmentManager(), "SleepTimerDialog");
        });

        setupLengthTextView();
        setupControlButtons();
        sbPosition.setOnSeekBarChangeListener(this);
        setPlayingState(false);
        showSleepTimer(false, 0);

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            applyInsets();
            return insets;
        });
        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b - t != ob - ot) {
                updateSheetTop();
            }
        });
        root.post(this::applyInsets);
        return root;
    }

    private void applyInsets() {
        if (root == null) {
            return;
        }
        WindowInsetsCompat rootInsets = ViewCompat.getRootWindowInsets(root);
        if (rootInsets == null) {
            return;
        }
        Insets bars = rootInsets.getInsets(WindowInsetsCompat.Type.systemBars());
        statusInset = bars.top;
        navigationInset = bars.bottom;
        topBar.setPadding(topBar.getPaddingLeft(), PodcastMetrics.dp(getContext(), 14) + statusInset,
                topBar.getPaddingRight(), 0);
        sheetContent.setPadding(sheetContent.getPaddingLeft(), sheetContent.getPaddingTop(),
                sheetContent.getPaddingRight(), PodcastMetrics.dp(getContext(), 20) + navigationInset);
        panel.getLayer().setTopInset(statusInset);
        panel.setBottomInset(navigationInset);
        updateSheetTop();
    }

    private void updateSheetTop() {
        if (root == null) {
            return;
        }
        int height = root.getHeight();
        if (height <= 0) {
            return;
        }
        sheetContent.measure(View.MeasureSpec.makeMeasureSpec(root.getWidth(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int needed = sheetContent.getMeasuredHeight();
        int top = Math.max(statusInset + PodcastMetrics.dp(getContext(), 72), height - needed);
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) sheet.getLayoutParams();
        if (params.topMargin != top) {
            params.topMargin = top;
            sheet.setLayoutParams(params);
        }
        int freeTop = statusInset + PodcastMetrics.dp(getContext(), 62);
        int free = top - freeTop;
        int size = Math.max(0, Math.min(root.getWidth() - 2 * PodcastMetrics.dp(getContext(), 24),
                free - 2 * PodcastMetrics.dp(getContext(), 16)));
        ViewGroup.MarginLayoutParams coverParams = (ViewGroup.MarginLayoutParams) coverView.getLayoutParams();
        int coverTop = freeTop + (free - size) / 2;
        if (coverParams.width != size || coverParams.height != size || coverParams.topMargin != coverTop) {
            coverParams.width = size;
            coverParams.height = size;
            coverParams.topMargin = coverTop;
            coverView.setLayoutParams(coverParams);
        }
    }

    @Nullable
    private MainActivity mainActivity() {
        return getActivity() instanceof MainActivity ? (MainActivity) getActivity() : null;
    }

    private void collapseSheet() {
        MainActivity activity = mainActivity();
        if (activity != null) {
            activity.getBottomSheet().setState(BottomSheetBehavior.STATE_COLLAPSED);
        }
    }

    private void onPanelOpenChanged(boolean open) {
        MainActivity activity = mainActivity();
        if (activity == null || getView() == null) {
            return;
        }
        activity.getBottomSheet().setDragBlocked(open);
        panelBackCallback.setEnabled(open);
        if (open) {
            panelBackCallback.remove();
            requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), panelBackCallback);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (coverScaleX != null) {
            coverScaleX.cancel();
            coverScaleY.cancel();
            coverScaleX = null;
            coverScaleY = null;
        }
        if (playerMenu != null) {
            playerMenu.dismiss();
            playerMenu = null;
        }
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).getBottomSheet().setDragBlocked(false);
        }
        if (colorAnimator != null) {
            colorAnimator.cancel();
        }
        if (coverTarget != null) {
            Glide.with(this).clear(coverTarget);
            coverTarget = null;
        }
        if (cardViewSeek != null) {
            cardViewSeek.animate().cancel();
        }
        panelBackCallback.remove();
        panel.onDestroyView();
    }

    private void setChapterDividers() {
        if (currentMedia == null) {
            return;
        }

        float[] dividerPos = null;

        if (currentMedia.getChapters() != null && !currentMedia.getChapters().isEmpty()) {
            List<Chapter> chapters = currentMedia.getChapters();
            int duration = currentMedia.getDuration();
            if (duration > 0) {
                dividerPos = new float[chapters.size()];
                for (int i = 0; i < chapters.size(); i++) {
                    dividerPos[i] = chapters.get(i).getStart() / (float) duration;
                }
            }
        }

        sbPosition.setDividerPos(dividerPos);
    }

    private void togglePlayback() {
        PodcastHaptics.toggle(butPlay, !isPlaying);
        if (PlaybackServiceInterface.isPlaying
                && PlaybackPreferences.getCurrentPlayerStatus() == PlaybackPreferences.PLAYER_STATUS_PLAYING) {
            PlaybackController.bindToMedia3Service(getContext(), MediaController::pause);
        } else if (currentMedia != null) {
            new PlaybackServiceStarter(getContext(), currentMedia).start();
        }
    }

    private void seekToPreviousChapterOrStart() {
        final FeedMedia media = currentMedia;
        PlaybackController.bindToMedia3Service(getContext(), controller -> {
            long position = controller.getCurrentPosition();
            List<Chapter> chapters = media != null ? media.getChapters() : null;
            if (chapters != null && !chapters.isEmpty()) {
                int index = Chapter.getAfterPosition(chapters, (int) position);
                if (index >= 0) {
                    long start = chapters.get(index).getStart();
                    if (position - start > 3000) {
                        controller.seekTo(start);
                    } else if (index > 0) {
                        controller.seekTo(chapters.get(index - 1).getStart());
                    } else {
                        controller.seekTo(0);
                    }
                    return;
                }
            }
            controller.seekTo(0);
        });
    }

    private void setupControlButtons() {
        root.findViewById(R.id.butPrev).setOnClickListener(v -> {
            PodcastHaptics.tap(v);
            seekToPreviousChapterOrStart();
        });
        butRev.setOnClickListener(v -> {
            PodcastHaptics.tap(v);
            final FeedMedia media = currentMedia;
            PlaybackController.bindToMedia3Service(getContext(), controller -> {
                if (controller.getCurrentMediaItem() != null) {
                    controller.seekBack();
                } else if (media != null) {
                    seekWithoutPlaybackService(media,
                            Math.max(0, media.getPosition() - UserPreferences.getRewindSecs() * 1000));
                }
            });
        });
        butRev.setOnLongClickListener(v -> {
            SkipPreferenceDialog.showSkipPreference(getContext(),
                    SkipPreferenceDialog.SkipDirection.SKIP_REWIND, txtvRev);
            return true;
        });
        butPlay.setOnClickListener(v -> togglePlayback());
        butFF.setOnClickListener(v -> {
            PodcastHaptics.tap(v);
            final FeedMedia media = currentMedia;
            PlaybackController.bindToMedia3Service(getContext(), controller -> {
                if (controller.getCurrentMediaItem() != null) {
                    controller.seekForward();
                } else if (media != null) {
                    seekWithoutPlaybackService(media, Math.min(media.getDuration(),
                            media.getPosition() + UserPreferences.getFastForwardSecs() * 1000));
                }
            });
        });
        butFF.setOnLongClickListener(v -> {
            SkipPreferenceDialog.showSkipPreference(getContext(),
                    SkipPreferenceDialog.SkipDirection.SKIP_FORWARD, txtvFF);
            return false;
        });
        butSkip.setOnClickListener(v -> {
            PodcastHaptics.tap(v);
            PlaybackController.bindToMedia3Service(getContext(), MediaController::seekToNextMediaItem);
        });
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onItemsUpdate(FeedItemEvent event) {
        if (currentMedia == null) {
            return;
        }
        if (FeedItemEvent.indexOfItemWithId(event.items, currentMedia.getItemId()) != -1) {
            AudioPlayerFragment.this.loadMediaInfo();
        }
        if (event.items.isEmpty()) {
            // The unread update event is sometimes abused to trigger UI updates
            updatePosition(new PlaybackPositionEvent(currentMedia.getPosition(),
                    currentMedia.getDuration()));
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onQueueChanged(QueueEvent event) {
        panel.reloadQueue();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onPlaybackServiceChanged(PlaybackServiceEvent event) {
        if (event.action == PlaybackServiceEvent.Action.SERVICE_SHUT_DOWN) {
            collapseSheet();
        }
    }

    private void setupLengthTextView() {
        showTimeLeft = UserPreferences.shouldShowRemainingTime();
        txtvLength.setOnClickListener(v -> {
            if (currentMedia == null) {
                return;
            }
            showTimeLeft = !showTimeLeft;
            UserPreferences.setShowRemainTimeSetting(showTimeLeft);
            updatePosition(new PlaybackPositionEvent(currentMedia.getPosition(),
                    currentMedia.getDuration()));
        });
    }

    private void loadMediaInfo() {
        if (disposable != null) {
            disposable.dispose();
        }
        disposable = Maybe.<FeedMedia>create(emitter -> {
            FeedMedia media = DBReader.getFeedMedia(PlaybackPreferences.getCurrentlyPlayingFeedMediaId());
            if (media != null) {
                media.setChapters(ChapterUtils.getCachedChapters(media));
                emitter.onSuccess(media);
            } else {
                emitter.onComplete();
            }
        })
        .subscribeOn(Schedulers.computation())
        .observeOn(AndroidSchedulers.mainThread())
        .subscribe(media -> {
            currentMedia = media;
            updateUi();
            if (media.getChapters() == null) {
                loadChapters(media);
            }
        }, error -> Log.e(TAG, Log.getStackTraceString(error)));
    }

    private void loadChapters(FeedMedia media) {
        disposable = Completable.fromAction(() -> ChapterUtils.loadChapters(media, getContext(), false))
                .subscribeOn(Schedulers.computation())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(this::updateUi, error -> Log.e(TAG, Log.getStackTraceString(error)));
    }

    private void updateUi() {
        if (currentMedia == null) {
            return;
        }
        txtvShow.setText(currentMedia.getFeedTitle());
        txtvTitle.setText(currentMedia.getEpisodeTitle());
        txtvTitle.post(this::updateSheetTop);
        updatePosition(new PlaybackPositionEvent(currentMedia.getPosition(), currentMedia.getDuration()));
        setChapterDividers();
        setupOptionsMenu();
        boolean playing = PlaybackServiceInterface.isPlaying
                && PlaybackPreferences.getCurrentPlayerStatus() == PlaybackPreferences.PLAYER_STATUS_PLAYING;
        setPlayingState(playing);
        boolean favorite = currentMedia.getItem() != null && currentMedia.getItem().isTagged(FeedItem.TAG_FAVORITE);
        butFavorite.setImageResource(favorite ? R.drawable.podcast_player_star_filled : R.drawable.podcast_player_star);
        butFavorite.setContentDescription(getString(favorite
                ? R.string.remove_from_favorite_label : R.string.add_to_favorite_label));
        panel.bindMedia(currentMedia);
        if (coverMediaId != currentMedia.getId()) {
            coverMediaId = currentMedia.getId();
            loadCover(currentMedia);
        }
    }

    private void setPlayingState(boolean playing) {
        isPlaying = playing;
        butPlay.setImageResource(playing ? R.drawable.podcast_player_pause : R.drawable.podcast_player_play);
        butPlay.setContentDescription(getString(playing ? R.string.pause_label : R.string.play_label));
        int padding = PodcastMetrics.dp(getContext(), 24);
        butPlay.setPadding(playing ? padding : padding + PodcastMetrics.dp(getContext(), 2), padding, padding, padding);
        butPlay.setImageTintList(ColorStateList.valueOf(displayedColor));
        panel.setPlaying(playing);
        updateCoverScale(playing);
    }

    private void updateCoverScale(boolean playing) {
        float target = playing ? 1f : 0.85f;
        if (!coverScaleInitialised || !ValueAnimator.areAnimatorsEnabled()) {
            coverScaleInitialised = currentMedia != null;
            if (coverScaleX != null) {
                coverScaleX.cancel();
                coverScaleY.cancel();
            }
            coverView.setScaleX(target);
            coverView.setScaleY(target);
            return;
        }
        if (coverScaleX == null) {
            coverScaleX = newCoverSpring(DynamicAnimation.SCALE_X);
            coverScaleY = newCoverSpring(DynamicAnimation.SCALE_Y);
        }
        coverScaleX.animateToFinalPosition(target);
        coverScaleY.animateToFinalPosition(target);
    }

    private SpringAnimation newCoverSpring(DynamicAnimation.ViewProperty property) {
        SpringAnimation spring = new SpringAnimation(coverView, property);
        spring.setSpring(new SpringForce(1f).setStiffness(300f).setDampingRatio(0.72f));
        return spring;
    }

    private void loadCover(FeedMedia media) {
        if (coverTarget != null) {
            Glide.with(this).clear(coverTarget);
        }
        final long mediaId = media.getId();
        final int thumbnailSize = PodcastMetrics.dp(getContext(), 52);
        coverTarget = new CustomTarget<Bitmap>(900, 900) {
            private boolean thumbnailShown = false;

            @Override
            public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                if (getView() == null) {
                    return;
                }
                Bitmap copy = resource.copy(Bitmap.Config.ARGB_8888, false);
                if (copy == null) {
                    onLoadFailed(null);
                    return;
                }
                coverView.setImageBitmap(copy);
                if (!thumbnailShown && Math.max(copy.getWidth(), copy.getHeight()) <= thumbnailSize) {
                    thumbnailShown = true;
                    return;
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    coverBlurView.setImageBitmap(copy);
                } else {
                    coverBlurView.setImageBitmap(Bitmap.createScaledBitmap(copy, 24,
                            Math.max(1, 24 * copy.getHeight() / copy.getWidth()), true));
                }
                sheet.setBlurBitmap(copy);
                panel.setBlurBitmap(copy);
                PlayerPalette.extract(copy, color -> {
                    if (getView() != null && isAdded() && coverMediaId == mediaId) {
                        animateColor(color);
                    }
                });
            }

            @Override
            public void onLoadFailed(@Nullable Drawable errorDrawable) {
                if (getView() == null) {
                    return;
                }
                coverView.setImageDrawable(null);
                coverBlurView.setImageDrawable(null);
                sheet.setBlurBitmap(null);
                panel.setBlurBitmap(null);
                animateColor(PlayerPalette.FALLBACK_COLOR);
            }

            @Override
            public void onLoadCleared(@Nullable Drawable placeholder) {
            }
        };
        Glide.with(this)
                .asBitmap()
                .disallowHardwareConfig()
                .load(media.getImageLocation())
                .thumbnail(listThumbnail(media.getImageLocation()))
                .error(Glide.with(this).asBitmap().load(ImageResourceUtils.getFallbackImageLocation(media)))
                .into(coverTarget);
    }

    private RequestBuilder<Bitmap> listThumbnail(String url) {
        int size = PodcastMetrics.dp(getContext(), 52);
        return Glide.with(this)
                .asBitmap()
                .disallowHardwareConfig()
                .load(url)
                .apply(new RequestOptions().fitCenter().override(size, size).onlyRetrieveFromCache(true));
    }

    private void animateColor(@ColorInt int target) {
        if (colorAnimator != null) {
            colorAnimator.cancel();
        }
        if (root == null) {
            return;
        }
        colorAnimator = ValueAnimator.ofObject(new ArgbEvaluator(), displayedColor, target);
        colorAnimator.setDuration(COLOR_ANIMATION_MS);
        colorAnimator.addUpdateListener(animator -> applyColor((int) animator.getAnimatedValue()));
        colorAnimator.start();
    }

    private void applyColor(@ColorInt int color) {
        displayedColor = color;
        background.setBackgroundColor(color);
        sheet.setBaseColor(color);
        panel.setColor(color);
        butPlay.setImageTintList(ColorStateList.valueOf(color));
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onPlayerStatusEvent(PlayerStatusEvent event) {
        loadMediaInfo();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    @SuppressWarnings("unused")
    public void sleepTimerUpdate(SleepTimerUpdatedEvent event) {
        boolean timerActive = !event.isCancelled() && !event.isOver();
        showSleepTimer(timerActive, event.getDisplayTimeLeft());
        if (event.isCancelled() || event.wasJustEnabled() || event.isOver()) {
            AudioPlayerFragment.this.loadMediaInfo();
        }
    }

    private void showSleepTimer(boolean active, long displayTimeLeft) {
        sleepTimerActive = active;
        sleepChip.setVisibility(active ? View.VISIBLE : View.GONE);
        if (active) {
            txtvSleepValue.setText(Converter.getDurationStringLong((int) displayTimeLeft));
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        loadMediaInfo();
        EventBus.getDefault().register(this);
        txtvRev.setText(NumberFormat.getInstance().format(UserPreferences.getRewindSecs()));
        txtvFF.setText(NumberFormat.getInstance().format(UserPreferences.getFastForwardSecs()));
        panel.reloadQueue();
    }

    @Override
    public void onStop() {
        super.onStop();
        progressIndicator.setVisibility(View.GONE);
        EventBus.getDefault().unregister(this);
        if (disposable != null) {
            disposable.dispose();
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    @SuppressWarnings("unused")
    public void bufferUpdate(BufferUpdateEvent event) {
        if (event.hasStarted()) {
            progressIndicator.setVisibility(View.VISIBLE);
        } else if (event.hasEnded()) {
            progressIndicator.setVisibility(View.GONE);
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void updatePosition(PlaybackPositionEvent event) {
        if (txtvPosition == null || txtvLength == null || sbPosition == null) {
            return;
        }

        float playbackSpeed = currentMedia != null ? PlaybackSpeedUtils.getCurrentPlaybackSpeed(currentMedia) : 1.0f;
        TimeSpeedConverter converter = new TimeSpeedConverter(playbackSpeed);
        int convertedPosition = converter.convert(event.getPosition());
        int convertedDuration = converter.convert(event.getDuration());
        int remainingTime = converter.convert(Math.max(event.getDuration() - event.getPosition(), 0));
        if (currentMedia != null) {
            currentChapterIndex = Chapter.getAfterPosition(currentMedia.getChapters(), event.getPosition());
        }
        Log.d(TAG, "currentPosition " + Converter.getDurationStringLong(convertedPosition));
        if (convertedPosition == FeedMedia.INVALID_TIME || convertedDuration == FeedMedia.INVALID_TIME) {
            Log.w(TAG, "Could not react to position observer update because of invalid time");
            return;
        }
        String elapsed = Converter.getDurationStringLong(convertedPosition);
        if (!elapsed.contentEquals(txtvPosition.getText())) {
            txtvPosition.setText(elapsed);
            txtvPosition.setContentDescription(getString(R.string.position,
                    Converter.getDurationStringLocalized(getContext(), convertedPosition)));
        }
        sbPosition.setTimes(convertedPosition, convertedDuration);
        showTimeLeft = UserPreferences.shouldShowRemainingTime();
        if (showTimeLeft) {
            txtvLength.setContentDescription(getString(R.string.remaining_time,
                    Converter.getDurationStringLocalized(getContext(), remainingTime)));
            String remainingText = ((remainingTime > 0) ? "−" : "")
                    + Converter.getDurationStringLong(remainingTime);
            if (!remainingText.contentEquals(txtvLength.getText())) {
                txtvLength.setText(remainingText);
            }
        } else {
            txtvLength.setContentDescription(getString(R.string.chapter_duration,
                    Converter.getDurationStringLocalized(getContext(), convertedDuration)));
            String durationText = Converter.getDurationStringLong(convertedDuration);
            if (!durationText.contentEquals(txtvLength.getText())) {
                txtvLength.setText(durationText);
            }
        }

        if (!sbPosition.isPressed()) {
            float progress = ((float) event.getPosition()) / event.getDuration();
            sbPosition.setProgress((int) (progress * sbPosition.getMax()));
        }
        updateChapterLine(elapsed);
    }

    private void updateChapterLine(String elapsed) {
        List<Chapter> chapters = currentMedia != null ? currentMedia.getChapters() : null;
        String chapterName = null;
        if (chapters != null && !chapters.isEmpty() && currentChapterIndex >= 0
                && currentChapterIndex < chapters.size()) {
            setChapterLineVisibility(View.VISIBLE);
            chapterName = chapters.get(currentChapterIndex).getTitle();
            txtvChapterNumber.setText(getString(R.string.podcast_player_chapter_number, currentChapterIndex + 1));
            txtvChapterName.setText(chapterName);
        } else {
            setChapterLineVisibility(View.GONE);
        }
        panel.updateProgress(elapsed, chapterName, currentChapterIndex);
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void mediaPlayerError(PlayerErrorEvent event) {
        MediaPlayerErrorDialog.show(getActivity(), event);
    }

    @Override
    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        if (currentMedia == null || txtvLength == null) {
            return;
        }

        if (fromUser) {
            float prog = progress / ((float) seekBar.getMax());
            float playbackSpeed = PlaybackSpeedUtils.getCurrentPlaybackSpeed(currentMedia);
            TimeSpeedConverter converter = new TimeSpeedConverter(playbackSpeed);
            int duration = currentMedia.getDuration();
            int position = converter.convert((int) (prog * duration));
            int newChapterIndex = Chapter.getAfterPosition(currentMedia.getChapters(), position);
            if (newChapterIndex > -1) {
                if (!sbPosition.isPressed() && currentChapterIndex != newChapterIndex) {
                    currentChapterIndex = newChapterIndex;
                    position = (int) currentMedia.getChapters().get(currentChapterIndex).getStart();
                    seekedToChapterStart = true;
                    final int positionFinal = position;
                    PlaybackController.bindToMedia3Service(getContext(), controller ->
                            controller.seekTo(positionFinal));
                    sbPosition.highlightCurrentChapter();
                }
                txtvSeek.setText(currentMedia.getChapters().get(newChapterIndex).getTitle()
                                + "\n" + Converter.getDurationStringLong(position));
            } else {
                txtvSeek.setText(Converter.getDurationStringLong(position));
            }
        }
    }

    @Override
    public void onStartTrackingTouch(SeekBar seekBar) {
        PodcastHaptics.gestureStart(seekBar);
        // interrupt position Observer, restart later
        cardViewSeek.setScaleX(.8f);
        cardViewSeek.setScaleY(.8f);
        cardViewSeek.animate()
                .setInterpolator(new FastOutSlowInInterpolator())
                .alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(200)
                .start();
    }

    @Override
    public void onStopTrackingTouch(SeekBar seekBar) {
        PodcastHaptics.gestureEnd(seekBar);
        if (seekedToChapterStart) {
            seekedToChapterStart = false;
        } else if (currentMedia != null) {
            final float prog = seekBar.getProgress() / ((float) seekBar.getMax());
            final FeedMedia media = currentMedia;
            PlaybackController.bindToMedia3Service(getContext(), controller -> {
                if (controller.getCurrentMediaItem() != null) {
                    controller.seekTo((long) (controller.getDuration() * prog));
                } else {
                    seekWithoutPlaybackService(media, (int) (media.getDuration() * prog));
                }
            });
        }
        cardViewSeek.setScaleX(1f);
        cardViewSeek.setScaleY(1f);
        cardViewSeek.animate()
                .setInterpolator(new FastOutSlowInInterpolator())
                .alpha(0f).scaleX(.8f).scaleY(.8f)
                .setDuration(200)
                .start();
    }

    private void seekWithoutPlaybackService(FeedMedia media, int position) {
        media.setPosition(position);
        DBWriter.setFeedMediaPlaybackInformation(media);
        EventBus.getDefault().post(new PlaybackPositionEvent(media.getPosition(), media.getDuration()));
    }

    public void setupOptionsMenu() {
        if (currentMedia == null || currentMedia.getItem() == null) {
            return;
        }
        toolbar.getMenu().findItem(R.id.open_feed_item).setVisible(true);
        FeedItemMenuHandler.onPrepareMenu(toolbar.getMenu(),
                Collections.singletonList(currentMedia.getItem()));
        ((CastEnabledActivity) getActivity()).requestCastButton(toolbar.getMenu());
        attachCastButton();
    }

    private void attachCastButton() {
        if (castAttached) {
            return;
        }
        Menu menu = toolbar.getMenu();
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            if (item instanceof SupportMenuItem) {
                ActionProvider provider = ((SupportMenuItem) item).getSupportActionProvider();
                if (provider != null) {
                    View button = provider.onCreateActionView();
                    if (button != null) {
                        Paint tint = new Paint();
                        tint.setColorFilter(new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN));
                        button.setLayerType(View.LAYER_TYPE_HARDWARE, tint);
                        castHost.removeAllViews();
                        castHost.addView(button, new FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                                Gravity.CENTER));
                        castHost.setVisibility(View.VISIBLE);
                        castAttached = true;
                    }
                    return;
                }
            }
        }
    }

    private void showMoreMenu(View anchor) {
        if (currentMedia == null || currentMedia.getItem() == null) {
            return;
        }
        PodcastHaptics.tap(anchor);
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.inflate(R.menu.mediaplayer);
        Menu menu = popup.getMenu();
        FeedItemMenuHandler.onPrepareMenu(menu, Collections.singletonList(currentMedia.getItem()));

        DecimalFormat format = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));
        String speed = format.format(PlaybackSpeedUtils.getCurrentPlaybackSpeed(currentMedia)) + "×";
        CharSequence sleep = sleepTimerActive ? txtvSleepValue.getText()
                : getString(R.string.podcast_player_sleep_off);
        List<PodcastPopupMenu.Entry> entries = new ArrayList<>();
        entries.add(menuEntry(R.id.playback_speed, R.drawable.podcast_menu_speed, R.string.playback_speed,
                speed, true));
        entries.add(menuEntry(R.id.set_sleeptimer_item, R.drawable.podcast_player_moon, R.string.sleep_timer_label,
                sleep, false));
        entries.add(menuEntry(R.id.open_feed_item, R.drawable.podcast_menu_podcast, R.string.open_podcast,
                null, true));
        entries.add(menuEntry(R.id.podcast_player_episode_details, R.drawable.podcast_menu_details,
                R.string.podcast_player_episode_details, null, false));
        if (menu.findItem(R.id.share_item).isVisible()) {
            entries.add(menuEntry(R.id.share_item, R.drawable.podcast_menu_share, R.string.share_label,
                    null, false));
        }
        boolean groupStart = true;
        if (menu.findItem(R.id.transcript_item).isVisible()) {
            entries.add(menuEntry(R.id.transcript_item, R.drawable.podcast_player_notes, R.string.show_transcript,
                    null, groupStart));
            groupStart = false;
        }
        if (menu.findItem(R.id.visit_website_item).isVisible()) {
            entries.add(menuEntry(R.id.visit_website_item, R.drawable.podcast_menu_website,
                    R.string.visit_website_label, null, groupStart));
            groupStart = false;
        }
        if (menu.findItem(R.id.open_social_interact_url).isVisible()) {
            entries.add(menuEntry(R.id.open_social_interact_url, R.drawable.podcast_menu_comments,
                    R.string.visit_social_interact_label, null, groupStart));
        }
        playerMenu = PodcastPopupMenu.show(anchor,
                PodcastPopupMenu.Colors.forPlayer(requireContext(), displayedColor), entries,
                this::performMenuAction);
    }

    private PodcastPopupMenu.Entry menuEntry(int id, @DrawableRes int icon, @StringRes int label,
                                             @Nullable CharSequence value, boolean startsGroup) {
        return new PodcastPopupMenu.Entry(id, AppCompatResources.getDrawable(requireContext(), icon),
                getString(label), value, startsGroup);
    }

    private void setChapterLineVisibility(int visibility) {
        if (chapterLine.getVisibility() != visibility) {
            chapterLine.setVisibility(visibility);
            chapterLine.post(this::updateSheetTop);
        }
    }

    private void toggleFavorite() {
        if (currentMedia == null || currentMedia.getItem() == null) {
            return;
        }
        FeedItem item = currentMedia.getItem();
        boolean favorite = item.isTagged(FeedItem.TAG_FAVORITE);
        PodcastHaptics.toggle(butFavorite, !favorite);
        FeedItemMenuHandler.onMenuItemClicked(this,
                favorite ? R.id.remove_from_favorites_item : R.id.add_to_favorites_item, item);
    }

    @Override
    public boolean onMenuItemClick(MenuItem item) {
        return performMenuAction(item.getItemId());
    }

    private boolean performMenuAction(int itemId) {
        if (currentMedia == null) {
            return false;
        }

        final @Nullable FeedItem feedItem = currentMedia.getItem();
        if (feedItem != null && FeedItemMenuHandler.onMenuItemClicked(this, itemId, feedItem)) {
            return true;
        }

        if (itemId == R.id.disable_sleeptimer_item || itemId == R.id.set_sleeptimer_item) {
            new SleepTimerDialog().show(getChildFragmentManager(), "SleepTimerDialog");
            return true;
        } else if (itemId == R.id.playback_speed) {
            new VariableSpeedDialog().show(getChildFragmentManager(), null);
            return true;
        } else if (itemId == R.id.transcript_item) {
            new TranscriptDialogFragment().show(
                    getActivity().getSupportFragmentManager(), TranscriptDialogFragment.TAG);
            return true;
        } else if (itemId == R.id.open_feed_item) {
            if (feedItem != null) {
                openFeed(feedItem.getFeed());
            }
            return true;
        } else if (itemId == R.id.podcast_player_episode_details) {
            MainActivity activity = mainActivity();
            if (feedItem != null && activity != null) {
                activity.loadChildFragment(ItemPagerFragment.newInstance(feedItem.getId()));
                collapseSheet();
            }
            return true;
        }
        return false;
    }

    private void openFeed(Feed feed) {
        if (feed == null) {
            return;
        }
        if (feed.getState() == Feed.STATE_NOT_SUBSCRIBED) {
            startActivity(new OnlineFeedviewActivityStarter(getContext(), feed.getDownloadUrl()).getIntent());
        } else {
            new MainActivityStarter(getContext()).withOpenFeed(feed.getId()).withClearTop().start();
        }
    }

    public void updateVideoPlayer() {
        Fragment cover = getChildFragmentManager().findFragmentByTag("f" + POS_COVER);
        if (cover instanceof CoverFragment) {
            ((CoverFragment) cover).updateVideoPlayer();
        }
        if (currentMedia != null && currentMedia.getMediaType() == MediaType.VIDEO
                && getActivity() instanceof MainActivity
                && ((MainActivity) getActivity()).getBottomSheet().getState() == BottomSheetBehavior.STATE_EXPANDED) {
            ((MainActivity) getActivity()).getBottomSheet().setState(BottomSheetBehavior.STATE_COLLAPSED);
            startActivity(new VideoPlayerActivityStarter(requireContext()).getIntent());
        }
    }

    public void fadePlayerToToolbar(float slideOffset) {
        float playerFadeProgress = Math.max(0.0f, Math.min(0.2f, slideOffset - 0.2f)) / 0.2f;
        View player = getView().findViewById(R.id.playerFragment);
        player.setAlpha(1 - playerFadeProgress);
        player.setVisibility(playerFadeProgress > 0.99f ? View.INVISIBLE : View.VISIBLE);
        if (slideOffset < 0.02f && panel.isOpen()) {
            panel.closeImmediately();
        }
        updateSystemBars(slideOffset > 0.5f);
    }

    private void updateSystemBars(boolean expanded) {
        if (expanded == systemBarsExpanded || getActivity() == null) {
            return;
        }
        systemBarsExpanded = expanded;
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                getActivity().getWindow(), getActivity().getWindow().getDecorView());
        if (expanded) {
            savedLightStatusBars = controller.isAppearanceLightStatusBars();
            savedLightNavigationBars = controller.isAppearanceLightNavigationBars();
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(false);
        } else {
            controller.setAppearanceLightStatusBars(savedLightStatusBars);
            controller.setAppearanceLightNavigationBars(savedLightNavigationBars);
        }
    }

    public void scrollToPage(int page, boolean smoothScroll) {
        if (panel == null) {
            return;
        }
        if (page == POS_DESCRIPTION) {
            panel.open(PlayerPanel.TAB_NOTES);
        } else if (panel.isOpen()) {
            panel.close(smoothScroll);
        }
    }

    public void scrollToPage(int page) {
        scrollToPage(page, false);
    }
}
