/*
 * Copyright (C) 2026 Project Scalar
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

package org.scalar.settings.look;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.AttributeSet;
import android.util.PathParser;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settingslib.utils.ThreadUtils;
import com.android.settingslib.widget.GroupSectionDividerMixin;

import org.scalar.settings.look.PreviewView.AppIcon;
import org.scalar.settings.look.PreviewView.Track;
import org.scalar.settings.widget.TabCategory;
import org.scalar.settings.widget.WallpaperImage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Shows the phone with the current options above the tabs that change them. */
public class PreviewPreference extends Preference implements GroupSectionDividerMixin {

    public static final String KEY = "magnitude_preview";

    private static final String[] SETTINGS = {
            Settings.Secure.DUAL_SHADE,
            Settings.Secure.QS_MEDIA_PANEL,
    };
    private static final String[] APPS = {
            Intent.CATEGORY_APP_GALLERY,
            Intent.CATEGORY_APP_FILES,
            Intent.CATEGORY_APP_MUSIC,
            Intent.CATEGORY_APP_CALENDAR,
            Intent.CATEGORY_APP_CONTACTS,
            Intent.CATEGORY_APP_MESSAGING,
            Intent.CATEGORY_APP_BROWSER,
            Intent.CATEGORY_APP_CALCULATOR,
    };

    private static final int COVER_SIZE = 512;
    private static final float LOGO_SIZE = 280f;

    private final ContentObserver mObserver =
            new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange) {
                    updateView();
                }
            };

    private List<TabCategory> mTabs = List.of();
    private TabCategory mSelected;
    private PreviewView mView;
    private WallpaperImage mWallpaper;
    private List<AppIcon> mIcons = List.of();
    private List<AppIcon> mDrawerIcons = List.of();
    private Consumer<Bitmap> mWallpaperListener;
    private Track mTrack;
    private Path mIconShape;
    private boolean mThemedIcons;

    public PreviewPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.magnitude_preview);
        setSelectable(false);
    }

    public void setTabs(List<TabCategory> tabs, TabCategory selected) {
        mTabs = tabs;
        select(selected);
    }

    public TabCategory getSelectedTab() {
        return mSelected;
    }

    void setWallpaperListener(Consumer<Bitmap> listener) {
        mWallpaperListener = listener;
    }

    void setIconShape(Path shape) {
        mIconShape = shape;
        updateView();
    }

    void setThemedIcons(boolean themed) {
        mThemedIcons = themed;
        updateView();
    }

    @Override
    public void onAttached() {
        super.onAttached();
        final ContentResolver resolver = getContext().getContentResolver();
        for (String setting : SETTINGS) {
            resolver.registerContentObserver(
                    Settings.Secure.getUriFor(setting), false, mObserver);
        }
        resolver.registerContentObserver(Settings.System.getUriFor(
                Settings.System.LOCKSCREEN_MEDIA_COVER), false, mObserver);
        load();
    }

    @Override
    public void onDetached() {
        getContext().getContentResolver().unregisterContentObserver(mObserver);
        super.onDetached();
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        mView = (PreviewView) holder.findViewById(R.id.preview);
        final ViewGroup row = (ViewGroup) holder.findViewById(R.id.tabs);
        row.removeAllViews();
        final LayoutInflater inflater = LayoutInflater.from(getContext());
        for (TabCategory tab : mTabs) {
            if (row.getChildCount() > 0) {
                inflater.inflate(R.layout.magnitude_tab_gap, row);
            }
            final TextView view = (TextView) inflater.inflate(R.layout.magnitude_tab, row, false);
            view.setText(tab.getTitle());
            view.setSelected(tab == mSelected);
            view.setOnClickListener(v -> {
                for (int i = 0; i < row.getChildCount(); i++) {
                    row.getChildAt(i).setSelected(row.getChildAt(i) == v);
                }
                select(tab);
            });
            row.addView(view);
        }
        updateView();
    }

    private void select(TabCategory selected) {
        mSelected = selected;
        for (TabCategory tab : mTabs) {
            tab.setVisible(tab == selected);
        }
        updateView();
    }

    private void updateView() {
        if (mView == null || mSelected == null) {
            return;
        }
        final ContentResolver resolver = getContext().getContentResolver();
        mView.setWallpaper(mWallpaper);
        if (mTrack != null) {
            mView.setTrack(mTrack);
        }
        mView.setIcons(mIcons, mDrawerIcons, mIconShape, mThemedIcons);
        mView.setPanels(Settings.Secure.getInt(resolver, Settings.Secure.DUAL_SHADE, 1) == 1,
                Settings.Secure.getInt(resolver, Settings.Secure.QS_MEDIA_PANEL, 0));
        mView.setCover(Settings.System.getInt(
                resolver, Settings.System.LOCKSCREEN_MEDIA_COVER, 0));
        mView.show(mSelected.getKey());
    }

    private void load() {
        final Context context = getContext();
        final int height = context.getResources()
                .getDimensionPixelSize(R.dimen.magnitude_preview_wallpaper_height);
        final int width = Math.round(
                height * PreviewView.PHONE_WIDTH / PreviewView.PHONE_HEIGHT);
        ThreadUtils.postOnBackgroundThread(() -> {
            final WallpaperImage wallpaper = WallpaperImage.load(context, width, height);
            final PackageManager pm = context.getPackageManager();
            final List<ResolveInfo> apps = loadLauncherApps(pm);
            final List<AppIcon> icons = loadIcons(pm, findHomeApps(pm, apps));
            final List<AppIcon> drawerIcons = loadIcons(pm,
                    apps.subList(0, Math.min(PreviewView.DRAWER_APPS, apps.size())));
            final Track track = loadTrack(context);
            ThreadUtils.postOnMainThread(() -> {
                mWallpaper = wallpaper;
                mIcons = icons;
                mDrawerIcons = drawerIcons;
                mTrack = track;
                updateView();
                if (wallpaper != null && mWallpaperListener != null) {
                    mWallpaperListener.accept(wallpaper.bitmap());
                }
            });
        });
    }

    private static List<ResolveInfo> loadLauncherApps(PackageManager pm) {
        final List<ResolveInfo> apps = new ArrayList<>(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));
        apps.sort(new ResolveInfo.DisplayNameComparator(pm));
        return apps;
    }

    /** The usual apps first, then others until the home screen is full. */
    private static List<ResolveInfo> findHomeApps(PackageManager pm, List<ResolveInfo> others) {
        final Map<String, ResolveInfo> apps = new LinkedHashMap<>();
        for (String category : APPS) {
            final List<ResolveInfo> matches = pm.queryIntentActivities(
                    new Intent(Intent.ACTION_MAIN).addCategory(category), 0);
            if (!matches.isEmpty()) {
                apps.putIfAbsent(matches.get(0).activityInfo.packageName, matches.get(0));
            }
        }
        for (ResolveInfo app : others) {
            if (apps.size() >= PreviewView.HOME_APPS) {
                break;
            }
            apps.putIfAbsent(app.activityInfo.packageName, app);
        }
        return new ArrayList<>(apps.values());
    }

    private static List<AppIcon> loadIcons(PackageManager pm, List<ResolveInfo> apps) {
        final List<AppIcon> icons = new ArrayList<>();
        for (ResolveInfo app : apps) {
            icons.add(new AppIcon(app.loadLabel(pm).toString(), app.loadIcon(pm)));
        }
        return icons;
    }

    /** The music that is playing, or a sample when there is none. */
    private static Track loadTrack(Context context) {
        final MediaSessionManager manager = context.getSystemService(MediaSessionManager.class);
        for (MediaController controller : manager.getActiveSessions(null)) {
            final MediaMetadata metadata = controller.getMetadata();
            final String title = metadata != null
                    ? metadata.getString(MediaMetadata.METADATA_KEY_TITLE) : null;
            if (title != null) {
                final Bitmap art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
                final Bitmap cover = art != null
                        ? art : metadata.getBitmap(MediaMetadata.METADATA_KEY_ART);
                return new Track(title, metadata.getString(MediaMetadata.METADATA_KEY_ARTIST),
                        createCover(context, cover));
            }
        }
        return new Track(context.getString(R.string.magnitude_preview_track), null,
                createCover(context, null));
    }

    private static Bitmap createCover(Context context, Bitmap art) {
        final Bitmap cover =
                Bitmap.createBitmap(COVER_SIZE, COVER_SIZE, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(cover);
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        if (art != null) {
            // Hardware bitmaps cannot be drawn on a software canvas.
            final Bitmap source = art.getConfig() == Bitmap.Config.HARDWARE
                    ? art.copy(Bitmap.Config.ARGB_8888, false) : art;
            final int size = Math.min(source.getWidth(), source.getHeight());
            final int left = (source.getWidth() - size) / 2;
            final int top = (source.getHeight() - size) / 2;
            canvas.drawBitmap(source, new Rect(left, top, left + size, top + size),
                    new Rect(0, 0, COVER_SIZE, COVER_SIZE), paint);
            return cover;
        }
        canvas.drawColor(context.getColor(android.R.color.system_accent1_600));
        canvas.scale(COVER_SIZE / LOGO_SIZE, COVER_SIZE / LOGO_SIZE);
        paint.setColor(context.getColor(android.R.color.system_accent1_400));
        canvas.drawPath(PathParser.createPathFromPathData(
                context.getString(R.string.magnitude_logo_path)), paint);
        return cover;
    }
}
