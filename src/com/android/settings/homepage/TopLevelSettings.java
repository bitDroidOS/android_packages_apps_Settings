/*
 * Copyright (C) 2018 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.homepage;

import static com.android.settings.search.actionbar.SearchMenuController.NEED_SEARCH_ICON_IN_ACTION_BAR;
import static com.android.settingslib.search.SearchIndexable.MOBILE;

import android.app.ActivityManager;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.provider.SearchIndexableResource;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.fragment.app.Fragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;
import androidx.recyclerview.widget.RecyclerView;
import androidx.window.embedding.ActivityEmbeddingController;

import com.android.settings.R;
import com.android.settings.activityembedding.ActivityEmbeddingRulesController;
import com.android.settings.activityembedding.ActivityEmbeddingUtils;
import com.android.settings.core.RoundCornerPreferenceAdapter;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.overlay.FeatureFactory;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settings.support.SupportPreferenceController;
import com.android.settings.utils.DesktopSettingsUtils;
import com.android.settings.widget.HomepagePreference;
import com.android.settings.widget.HomepagePreferenceLayoutHelper.HomepagePreferenceLayout;
import com.android.settingslib.core.instrumentation.Instrumentable;
import com.android.settingslib.drawer.Tile;
import com.android.settingslib.search.SearchIndexable;
import com.android.settingslib.widget.SettingsThemeHelper;

import java.util.List;

@SearchIndexable(forTarget = MOBILE)
public class TopLevelSettings extends DashboardFragment implements SplitLayoutListener,
        PreferenceFragmentCompat.OnPreferenceStartFragmentCallback {

    private static final String TAG = "TopLevelSettings";
    private static final String SAVED_HIGHLIGHT_MIXIN = "highlight_mixin";
    private static final String PREF_KEY_SUPPORT = "top_level_support";

    private boolean mIsEmbeddingActivityEnabled;
    private TopLevelHighlightMixin mHighlightMixin;
    private int mPaddingHorizontal;
    private boolean mScrollNeeded = true;
    private boolean mFirstStarted = true;
    private ActivityEmbeddingController mActivityEmbeddingController;

    public TopLevelSettings() {
        final Bundle args = new Bundle();
        // Disable the search icon because this page uses a full search view in actionbar.
        args.putBoolean(NEED_SEARCH_ICON_IN_ACTION_BAR, false);
        setArguments(args);
    }

    /** Dependency injection ctor only for testing. */
    @VisibleForTesting
    public TopLevelSettings(TopLevelHighlightMixin highlightMixin) {
        this();
        mHighlightMixin = highlightMixin;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return getPreferenceLayoutResId(getContext());
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.DASHBOARD_SUMMARY;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        HighlightableMenu.fromXml(context, getPreferenceScreenResId());
        use(SupportPreferenceController.class).setActivity(getActivity());
    }

    @Override
    public int getHelpResource() {
        // Disable the help icon because this page uses a full search view in actionbar.
        return 0;
    }

    @Override
    public Fragment getCallbackFragment() {
        return this;
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (isDuplicateClick(preference)) {
            return true;
        }

        // Register SplitPairRule for SubSettings.
        ActivityEmbeddingRulesController.registerSubSettingsPairRule(getContext(),
                true /* clearTop */);

        setHighlightPreferenceKey(preference.getKey());
        return super.onPreferenceTreeClick(preference);
    }

    @Override
    public boolean onPreferenceStartFragment(PreferenceFragmentCompat caller, Preference pref) {
        new SubSettingLauncher(getActivity())
                .setDestination(pref.getFragment())
                .setArguments(pref.getExtras())
                .setSourceMetricsCategory(caller instanceof Instrumentable
                        ? ((Instrumentable) caller).getMetricsCategory()
                        : Instrumentable.METRICS_CATEGORY_UNKNOWN)
                .setTitleRes(-1)
                .setIsSecondLayerPage(true)
                .launch();
        return true;
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        mIsEmbeddingActivityEnabled =
                ActivityEmbeddingUtils.isEmbeddingActivityEnabled(getContext());
        if (!mIsEmbeddingActivityEnabled) {
            return;
        }

        if (icicle != null) {
            mHighlightMixin = icicle.getParcelable(SAVED_HIGHLIGHT_MIXIN);
            if (mHighlightMixin != null) {
                mScrollNeeded = !mHighlightMixin.isActivityEmbedded() && isActivityEmbedded();
            }
        }
        if (mHighlightMixin == null) {
            mHighlightMixin = new TopLevelHighlightMixin();
        }
    }

    /** Wrap ActivityEmbeddingController#isActivityEmbedded for testing. */
    @VisibleForTesting
    public boolean isActivityEmbedded() {
        if (mActivityEmbeddingController == null) {
            mActivityEmbeddingController = ActivityEmbeddingController.getInstance(getActivity());
        }
        return mActivityEmbeddingController.isActivityEmbedded(getActivity());
    }

    @Override
    public void onStart() {
        if (mFirstStarted) {
            mFirstStarted = false;
            FeatureFactory.getFeatureFactory().getSearchFeatureProvider().sendPreIndexIntent(
                    getContext());
        }
        super.onStart();
    }

    void setDefaultHighlightIfNeeded() {
        if (isOnlyOneActivityInTask() && !isActivityEmbedded()) {
            // Set default highlight menu key for 1-pane homepage since it will show the placeholder
            // page once changing back to 2-pane.
            Log.i(TAG, "Set default menu key");
            setHighlightMenuKey(getString(SettingsHomepageActivity.DEFAULT_HIGHLIGHT_MENU_KEY),
                    /* scrollNeeded= */ false);
        }
    }

    private boolean isOnlyOneActivityInTask() {
        final ActivityManager.RunningTaskInfo taskInfo = getSystemService(ActivityManager.class)
                .getRunningTasks(1).get(0);
        return taskInfo.numActivities == 1;
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (mHighlightMixin != null) {
            mHighlightMixin.setActivityEmbedded(isActivityEmbedded());
            outState.putParcelable(SAVED_HIGHLIGHT_MIXIN, mHighlightMixin);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        highlightPreferenceIfNeeded();
    }

    @Override
    public void onSplitLayoutChanged(boolean isRegularLayout) {
        iteratePreferences(preference -> {
            if (preference instanceof HomepagePreferenceLayout) {
                Context context = getContext();
                boolean isLargeScreen = SettingsThemeHelper.isTablet(context) ||
                        (context != null && context.getApplicationContext()
                                .getResources().getConfiguration().smallestScreenWidthDp >=
                                WindowManager.LARGE_SCREEN_SMALLEST_SCREEN_WIDTH_DP);
                boolean visible = isRegularLayout || isLargeScreen;

                ((HomepagePreferenceLayout) preference).getHelper().setIconVisible(visible);
            }
        });
    }

    @Override
    public void highlightPreferenceIfNeeded() {
        if (mHighlightMixin != null) {
            mHighlightMixin.highlightPreferenceIfNeeded();
        }
    }

    @Override
    public RecyclerView onCreateRecyclerView(LayoutInflater inflater, ViewGroup parent,
            Bundle savedInstanceState) {
        RecyclerView recyclerView = super.onCreateRecyclerView(inflater, parent,
                savedInstanceState);
        recyclerView.setVerticalScrollBarEnabled(false);
        recyclerView.setHorizontalScrollBarEnabled(false);

        recyclerView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                setPaddingHorizontal(mPaddingHorizontal);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
            }
        });
        return recyclerView;
    }

    /** Sets the horizontal padding */
    public void setPaddingHorizontal(int padding) {
        mPaddingHorizontal = padding;
        RecyclerView recyclerView = getListView();
        if (recyclerView != null) {
            int paddingBottom = 0;
            if (isRunningInFreeformWindow(recyclerView)) {
                paddingBottom = getResources().getDimensionPixelSize(
                    R.dimen.dashboard_padding_bottom);
            }
            recyclerView.setPadding(padding, 0, padding, paddingBottom);
        }
    }

    /**
     * Returns true if the view is running in a freeform window.
     */
    @VisibleForTesting
    boolean isRunningInFreeformWindow(View view) {
        WindowInsets insets = view.getRootWindowInsets();
        if (insets != null) {
            return insets.isVisible(WindowInsets.Type.captionBar());
        }
        return false;
    }

    /** Returns a {@link TopLevelHighlightMixin} that performs highlighting */
    public TopLevelHighlightMixin getHighlightMixin() {
        return mHighlightMixin;
    }

    /** Highlight a preference with specified preference key */
    public void setHighlightPreferenceKey(String prefKey) {
        // Skip Tips & support since it's full screen
        if (mHighlightMixin != null && !TextUtils.equals(prefKey, PREF_KEY_SUPPORT)) {
            mHighlightMixin.setHighlightPreferenceKey(prefKey);
        }
    }

    /** Returns whether clicking the specified preference is considered as a duplicate click. */
    public boolean isDuplicateClick(Preference pref) {
        /* Return true if
         * 1. the device supports activity embedding, and
         * 2. the target preference is highlighted, and
         * 3. the current activity is embedded */
        return mHighlightMixin != null
                && TextUtils.equals(pref.getKey(), mHighlightMixin.getHighlightPreferenceKey())
                && isActivityEmbedded();
    }

    /** Show/hide the highlight on the menu entry for the search page presence */
    public void setMenuHighlightShowed(boolean show) {
        if (mHighlightMixin != null) {
            mHighlightMixin.setMenuHighlightShowed(show);
        }
    }

    /** Highlight and scroll to a preference with specified menu key */
    public void setHighlightMenuKey(String menuKey, boolean scrollNeeded) {
        if (mHighlightMixin != null) {
            mHighlightMixin.setHighlightMenuKey(menuKey, scrollNeeded);
        }
    }

    @Override
    protected boolean shouldForceRoundedIcon() {
        return getContext().getResources()
                .getBoolean(R.bool.config_force_rounded_icon_TopLevelSettings);
    }

    @Override
    protected RecyclerView.Adapter onCreateAdapter(PreferenceScreen preferenceScreen) {
        if (mIsEmbeddingActivityEnabled && (getActivity() instanceof SettingsHomepageActivity)) {
            return mHighlightMixin.onCreateAdapter(this, preferenceScreen, mScrollNeeded);
        }

        return new RoundCornerPreferenceAdapter(preferenceScreen) {
            @Override
            public void onBindViewHolder(@androidx.annotation.NonNull
                    androidx.preference.PreferenceViewHolder holder, int position) {
                super.onBindViewHolder(holder, position);
                Preference p = getItem(position);
                float d = holder.itemView.getResources().getDisplayMetrics().density;
                if (com.android.settings.widget.HomepagePreferenceLayoutHelper.isBitTile(p)) {
                    com.android.settings.widget.HomepagePreferenceLayoutHelper.styleBitTile(holder, p);
                    // bitDroid: tiles squish under your finger and pop in the first time you open
                    // Settings
                    com.android.settings.driftvane.BitVibes.squish(holder.itemView);
                    if (mBitPopped.add(position)) {
                        com.android.settings.driftvane.BitVibes.pop(holder.itemView, position);
                    }
                    // one line each, so every tile in a row is exactly the same height
                    for (int id : new int[] {android.R.id.title, android.R.id.summary}) {
                        View tv = holder.findViewById(id);
                        if (tv instanceof android.widget.TextView) {
                            ((android.widget.TextView) tv).setSingleLine(true);
                            ((android.widget.TextView) tv).setEllipsize(android.text.TextUtils.TruncateAt.END);
                        }
                    }
                    // bitDroid: an even grid. 16dp to the screen edges (lined up with the search
                    // bar and the top card), 12dp between tiles both ways.
                    int edge = Math.round(16 * d), half = Math.round(6 * d);
                    int start = edge, end = edge;
                    RecyclerView rv = getListView();
                    if (rv != null && rv.getLayoutManager()
                            instanceof androidx.recyclerview.widget.GridLayoutManager) {
                        androidx.recyclerview.widget.GridLayoutManager.SpanSizeLookup l =
                                ((androidx.recyclerview.widget.GridLayoutManager) rv.getLayoutManager())
                                        .getSpanSizeLookup();
                        if (l.getSpanSize(position) == 1) {
                            boolean left = l.getSpanIndex(position, 2) == 0;
                            start = left ? edge : half;
                            end = left ? half : edge;
                        }
                    }
                    // set the spacing now, and again after the list has swapped this row's
                    // background (swapping a background resets a view's padding, which is what
                    // made some rows touch and others sit far apart)
                    final View item = holder.itemView;
                    final int fs = start, fe = end, fh = half;
                    item.setPaddingRelative(fs, fh, fe, fh);
                    item.post(() -> {
                        item.setBackground(null);
                        item.setPaddingRelative(fs, fh, fe, fh);
                    });
                } else if (p instanceof androidx.preference.PreferenceCategory) {
                    // the untitled section breaks between groups take no room, so every gap is the same
                    final View cat = holder.itemView;
                    Runnable flat = () -> {
                        android.view.ViewGroup.LayoutParams lp = cat.getLayoutParams();
                        if (lp != null && lp.height != 0) {
                            lp.height = 0;
                            cat.setLayoutParams(lp);
                        }
                        cat.setMinimumHeight(0);
                        cat.setPadding(0, 0, 0, 0);
                        cat.setBackground(null);
                    };
                    flat.run();
                    cat.post(flat);
                }
            }
        };
    }

    private final java.util.HashSet<Integer> mBitPopped = new java.util.HashSet<>();

    // bitDroid Bloom Settings: a two-column home page. The everyday pages are bento tiles side by
    // side; headers, Enhancements and the rest stay full width.
    @Override
    public RecyclerView.LayoutManager onCreateLayoutManager() {
        androidx.recyclerview.widget.GridLayoutManager glm =
                new androidx.recyclerview.widget.GridLayoutManager(getContext(), 2);
        glm.setSpanSizeLookup(new androidx.recyclerview.widget.GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                RecyclerView rv = getListView();
                RecyclerView.Adapter<?> a = rv == null ? null : rv.getAdapter();
                if (a instanceof androidx.preference.PreferenceGroupAdapter) {
                    Preference p = ((androidx.preference.PreferenceGroupAdapter) a).getItem(position);
                    if (com.android.settings.widget.HomepagePreferenceLayoutHelper.isBitTile(p)
                            && !com.android.settings.widget.HomepagePreferenceLayoutHelper
                                    .isWideBitTile(p)
                            && !isLoneTile(p)) {
                        return 1;
                    }
                }
                return 2;
            }
        });
        return glm;
    }

    /**
     * bitDroid: the last tile of a section with an odd number of tiles takes the whole row, so the
     * grid never has a hole next to it.
     */
    private static boolean isLoneTile(Preference p) {
        androidx.preference.PreferenceGroup g = p.getParent();
        if (g == null) return false;
        int n = 0, mine = -1;
        for (int i = 0; i < g.getPreferenceCount(); i++) {
            Preference c = g.getPreference(i);
            if (!c.isVisible()) continue;
            if (!com.android.settings.widget.HomepagePreferenceLayoutHelper.isBitTile(c)
                    || com.android.settings.widget.HomepagePreferenceLayoutHelper.isWideBitTile(c)) {
                // a full-width item restarts the pairs
                if (mine >= 0) break;
                n = 0;
                continue;
            }
            if (c == p) mine = n;
            n++;
        }
        return mine >= 0 && n % 2 == 1 && mine == n - 1;
    }

    @Override
    protected Preference createPreference(Tile tile) {
        return new HomepagePreference(getPrefContext());
    }

    void reloadHighlightMenuKey() {
        if (mHighlightMixin != null) {
            mHighlightMixin.reloadHighlightMenuKey(getArguments());
        }
    }

    private void iteratePreferences(PreferenceJob job) {
        if (job == null || getPreferenceManager() == null) {
            return;
        }
        PreferenceScreen screen = getPreferenceScreen();
        if (screen == null) {
            return;
        }

        job.init();
        iteratePreferences(screen, job);
    }

    private void iteratePreferences(PreferenceGroup group, PreferenceJob job) {
        int count = group.getPreferenceCount();
        for (int i = 0; i < count; i++) {
            Preference preference = group.getPreference(i);
            job.doForEach(preference);
            if (preference instanceof PreferenceCategory) {
                iteratePreferences((PreferenceCategory) preference, job);
            }
        }
    }

    private interface PreferenceJob {
        default void init() {
        }

        void doForEach(Preference preference);
    }

    private static int getPreferenceLayoutResId(Context context) {
        if (DesktopSettingsUtils.shouldShowTopLevelDeviceCategory(context)) {
            return R.xml.top_level_settings_expressive_desktop;
        }

        return SettingsThemeHelper.isExpressiveTheme(context)
                ? R.xml.top_level_settings_expressive
                : R.xml.top_level_settings;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider() {

                @Override
                @NonNull
                public List<SearchIndexableResource> getXmlResourcesToIndex(
                        @NonNull Context context, boolean enabled) {
                    SearchIndexableResource sir = new SearchIndexableResource(context);
                    sir.xmlResId = getPreferenceLayoutResId(context);
                    return List.of(sir);
                }

                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    // Never searchable, all entries in this page are already indexed elsewhere.
                    return false;
                }
            };
}
