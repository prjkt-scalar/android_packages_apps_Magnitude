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

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BlendMode;
import android.graphics.BlendModeColorFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.text.format.DateUtils;
import android.util.AttributeSet;
import android.view.View;

import com.android.internal.graphics.ColorUtils;
import com.android.settings.R;

import org.scalar.settings.widget.WallpaperImage;

import java.util.Date;
import java.util.List;

/** Draws the phone with the options of Magnitude: its home screen, shade and lock screen. */
public class PreviewView extends View {

    record AppIcon(String label, Drawable drawable) {}

    record Track(String title, String artist, Bitmap cover) {}

    // A phone is drawn in the units of its own screen
    static final float PHONE_WIDTH = 360f;
    static final float PHONE_HEIGHT = 800f;
    static final int HOME_APPS = 12;
    static final int DRAWER_APPS = 15;

    private static final float PHONE_RADIUS = 48f;
    private static final float MAX_SCREEN_SHARE = 0.33f;
    // Shares of the preview height
    private static final float PHONE_TOP = 0.095f;
    private static final float PHONE_SIZE = 0.54f;
    private static final float SINGLE_PHONE_SIZE = 0.68f;
    private static final float PHONE_GAP = 0.09f;

    private static final float ICON_MASK_SIZE = 100f;
    private static final float MARGIN = 18f;
    private static final float CONTENT_WIDTH = PHONE_WIDTH - 2 * MARGIN;
    private static final float CONTENT_TOP = 62f;
    private static final float CARD_RADIUS = 24f;
    private static final float GAP = 10f;

    private static final int TOGGLE_COLUMNS = 4;
    private static final float TILE_HEIGHT = 64f;
    private static final float TOGGLE_HEIGHT = 58f;
    private static final float TOGGLE_ROW_HEIGHT = 94f;
    private static final float SLIDER_HEIGHT = 48f;
    private static final float NOTIFICATION_HEIGHT = 76f;

    private static final float MEDIA_HEIGHT = 92f;

    private static final int DOT_COUNT = 48;

    private static final int MEDIA_QUICK_SETTINGS = 1;
    private static final int MEDIA_NOTIFICATIONS = 2;

    private static final int COVER_OFF = 0;
    private static final int COVER_BLURRED = 2;
    private static final int COVER_DOTS = 3;

    private static final int SURFACE = 0x2EFFFFFF;
    private static final int SCRIM = 0x780A0E18;
    private static final int DRAWER_SCRIM = 0x460A0E18;
    private static final int TEXT_SHADOW = 0x99000000;
    private static final int COVER_SCRIM = 0x66000000;

    private static final int[] TOGGLES = {
            com.android.internal.R.drawable.ic_qs_flashlight,
            com.android.internal.R.drawable.ic_qs_auto_rotate,
            com.android.internal.R.drawable.ic_qs_night_display_on,
            com.android.internal.R.drawable.ic_qs_dnd,
            com.android.internal.R.drawable.ic_qs_airplane,
            com.android.internal.R.drawable.ic_qs_battery_saver,
            R.drawable.ic_wifi_tethering,
            R.drawable.ic_settings_location_filled,
    };
    private static final int[] TOGGLE_LABELS = {
            R.string.power_flashlight,
            R.string.accelerometer_title,
            R.string.night_display_title,
            R.string.zen_mode_settings_title,
            R.string.airplane_mode,
            R.string.battery_saver,
            R.string.wifi_hotspot_checkbox_text,
            R.string.location_settings_title,
    };
    private static final List<Integer> ACTIVE_TOGGLES = List.of(1, 7);
    // Which app of the home screen, and how many minutes ago
    private static final int[] NOTIFICATIONS = {5, 3, 0, 4};
    private static final int[] NOTIFICATION_AGES = {2, 14, 38, 55};

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint mLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPhoneClip = new Path();
    private final Path mCardClip = new Path();
    private final Path mIconPath = new Path();
    private final Matrix mIconMatrix = new Matrix();
    private final Rect mIconBounds = new Rect();
    private final RectF mRect = new RectF();
    private final RenderNode mBlur = new RenderNode("preview");
    private final Drawable[] mToggles = new Drawable[TOGGLES.length];
    private final Drawable mWifi;
    private final Drawable mBluetooth;
    private final Drawable mBrightness;
    private final int mMinHeight;
    private final int mMaxHeight;
    private final int mAccent;
    private final int mMediaColor;
    private final int mMediaButtonColor;
    private final int mEdgeColor;
    private final int mIconBackground;
    private final int mIconForeground;

    private String mContent;
    private WallpaperImage mWallpaper;
    private List<AppIcon> mIcons = List.of();
    private List<AppIcon> mDrawerIcons = List.of();
    private Track mTrack;
    private Bitmap mDots;
    private Path mIconShape;
    private boolean mThemedIcons;
    private boolean mSplit;
    private int mMediaPanel;
    private int mCover;
    // Pixels of the view for one unit of the phone being drawn
    private float mUnit;

    public PreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
        final Resources res = getResources();
        final boolean isDark = res.getConfiguration().isNightModeActive();
        mMinHeight = res.getDimensionPixelSize(R.dimen.magnitude_preview_min_height);
        mMaxHeight = res.getDimensionPixelSize(R.dimen.magnitude_preview_max_height);
        mAccent = context.getColor(android.R.color.system_accent1_500);
        mMediaColor = context.getColor(android.R.color.system_accent1_900);
        mMediaButtonColor = context.getColor(android.R.color.system_accent1_100);
        mEdgeColor = context.getColor(isDark
                ? android.R.color.system_neutral2_700 : android.R.color.system_neutral2_200);
        mIconBackground = context.getColor(isDark
                ? android.R.color.system_accent2_800 : android.R.color.system_accent1_100);
        mIconForeground = context.getColor(isDark
                ? android.R.color.system_accent1_200 : android.R.color.system_accent1_700);
        for (int i = 0; i < TOGGLES.length; i++) {
            mToggles[i] = loadGlyph(TOGGLES[i]);
        }
        mWifi = loadGlyph(com.android.internal.R.drawable.ic_wifi_signal_4);
        mBluetooth = loadGlyph(com.android.internal.R.drawable.ic_qs_bluetooth);
        mBrightness = loadGlyph(R.drawable.ic_settings_display);
        mLinePaint.setStyle(Paint.Style.STROKE);
        mTextPaint.setTypeface(Typeface.create(Typeface.DEFAULT, 500, false));
        mPhoneClip.addRoundRect(0f, 0f, PHONE_WIDTH, PHONE_HEIGHT, PHONE_RADIUS, PHONE_RADIUS,
                Path.Direction.CW);
    }

    private Drawable loadGlyph(int res) {
        final Drawable glyph = getContext().getDrawable(res).mutate();
        glyph.setTint(Color.WHITE);
        return glyph;
    }

    void setWallpaper(WallpaperImage wallpaper) {
        mWallpaper = wallpaper;
    }

    void setTrack(Track track) {
        if (mTrack != track) {
            mTrack = track;
            mDots = Bitmap.createScaledBitmap(track.cover(), DOT_COUNT, DOT_COUNT, true);
        }
    }

    void setIcons(List<AppIcon> icons, List<AppIcon> drawerIcons, Path shape, boolean themed) {
        mIcons = icons;
        mDrawerIcons = drawerIcons;
        mIconShape = shape;
        mThemedIcons = themed;
    }

    void setPanels(boolean split, int mediaPanel) {
        mSplit = split;
        mMediaPanel = mediaPanel;
    }

    void setCover(int cover) {
        mCover = cover;
    }

    /** Shows what the options of a tab change. */
    void show(String tab) {
        mContent = tab;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        final int height = Math.round(
                getResources().getDisplayMetrics().heightPixels * MAX_SCREEN_SHARE);
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec),
                Math.max(mMinHeight, Math.min(mMaxHeight, height)));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mContent == null) {
            return;
        }
        switch (mContent) {
            case "magnitude_look_icons" ->
                    drawPhones(canvas, this::drawHomeScreen, this::drawDrawer);
            case "magnitude_look_panel" -> {
                if (mSplit) {
                    drawPhones(canvas, this::drawNotificationPanel, this::drawQuickSettingsPanel);
                } else {
                    drawPhones(canvas, this::drawSinglePanel);
                }
            }
            case "magnitude_look_lock_screen" -> drawPhones(canvas, this::drawLockScreen);
            default -> drawPhones(canvas, this::drawHomeScreen, this::drawQuickSettingsPanel);
        }
    }

    private interface Screen {
        void draw(Canvas canvas);
    }

    /** Draws phones side by side that rise from the bottom of the view. */
    private void drawPhones(Canvas canvas, Screen... screens) {
        final float gap = getHeight() * PHONE_GAP;
        final float width = Math.min((getWidth() - (screens.length + 1) * gap) / screens.length,
                getHeight() * (screens.length == 1 ? SINGLE_PHONE_SIZE : PHONE_SIZE));
        float left = (getWidth() - width * screens.length - gap * (screens.length - 1)) / 2f;
        mUnit = width / PHONE_WIDTH;
        for (Screen screen : screens) {
            canvas.save();
            canvas.translate(left, getHeight() * PHONE_TOP);
            canvas.scale(mUnit, mUnit);
            canvas.save();
            canvas.clipPath(mPhoneClip);
            screen.draw(canvas);
            canvas.restore();
            mLinePaint.setColor(mEdgeColor);
            mLinePaint.setStrokeWidth(8f);
            canvas.drawPath(mPhoneClip, mLinePaint);
            canvas.restore();
            left += width + gap;
        }
    }

    private void drawStatusBar(Canvas canvas) {
        drawText(canvas, DateFormat.getTimeFormat(getContext()).format(new Date()), 24f, 34f, 14f,
                120f, Paint.Align.LEFT);
        drawGlyph(canvas, mWifi, PHONE_WIDTH - 34f, 29f, 17f);
    }

    private void drawWallpaper(Canvas canvas) {
        if (mWallpaper == null) {
            canvas.drawColor(Color.BLACK);
            return;
        }
        mPaint.setColor(Color.WHITE);
        mRect.set(0f, 0f, PHONE_WIDTH, PHONE_HEIGHT);
        canvas.drawBitmap(mWallpaper.bitmap(), null, mRect, mPaint);
    }

    private void drawHomeScreen(Canvas canvas) {
        final float pitch = 82f;
        final float size = 62f;
        drawWallpaper(canvas);
        // Keeps labels readable on bright wallpapers, like the launcher does.
        mTextPaint.setShadowLayer(4f, 0f, 1f, TEXT_SHADOW);
        drawStatusBar(canvas);
        drawText(canvas, getDate(), 28f, 112f, 28f, PHONE_WIDTH - 56f, Paint.Align.LEFT);
        for (int i = 0; i < Math.min(HOME_APPS, mIcons.size()); i++) {
            drawApp(canvas, mIcons.get(i), 26f + i % 4 * pitch, 170f + i / 4 * 118f, size, pitch,
                    13f);
        }
        mTextPaint.clearShadowLayer();
    }

    private void drawDrawer(Canvas canvas) {
        final int columns = 5;
        final float pitch = 64f;
        final float size = 52f;
        drawBlurredWallpaper(canvas, DRAWER_SCRIM);
        drawStatusBar(canvas);
        drawCard(canvas, 14f, CONTENT_TOP, PHONE_WIDTH - 28f, 142f, CARD_RADIUS, SURFACE);
        drawText(canvas, getContext().getString(R.string.magnitude_preview_most_used), 30f, 90f,
                14f, PHONE_WIDTH - 60f, Paint.Align.LEFT);
        for (int i = 0; i < Math.min(columns, mIcons.size()); i++) {
            drawApp(canvas, mIcons.get(i), 26f + i * pitch, 106f, size, pitch, 11.5f);
        }
        for (int i = 0; i < mDrawerIcons.size(); i++) {
            drawApp(canvas, mDrawerIcons.get(i), 26f + i % columns * pitch,
                    232f + i / columns * 102f, size, pitch, 11.5f);
        }
    }

    private void drawApp(Canvas canvas, AppIcon app, float left, float top, float size,
            float pitch, float textSize) {
        canvas.save();
        canvas.translate(left, top);
        drawIcon(canvas, app.drawable(), size);
        canvas.restore();
        drawText(canvas, app.label(), left + size / 2f, top + size + 21f, textSize, pitch - 5f,
                Paint.Align.CENTER);
    }

    private void drawIcon(Canvas canvas, Drawable drawable, float iconSize) {
        // Bounds are whole pixels, so draw larger than the layout to keep them sharp.
        final float scale = mUnit;
        final int size = Math.round(iconSize * scale);
        canvas.scale(1f / scale, 1f / scale);
        mIconBounds.set(0, 0, size, size);
        if (!(drawable instanceof AdaptiveIconDrawable icon)) {
            drawable.setBounds(mIconBounds);
            drawable.draw(canvas);
            return;
        }
        mIconMatrix.setScale(size / ICON_MASK_SIZE, size / ICON_MASK_SIZE);
        final Path shape = mIconShape;
        if (shape != null) {
            shape.transform(mIconMatrix, mIconPath);
        } else {
            mIconPath.rewind();
            mIconPath.addOval(0f, 0f, size, size, Path.Direction.CW);
        }
        canvas.clipPath(mIconPath);
        final int inset = Math.round(size * AdaptiveIconDrawable.getExtraInsetFraction());
        mIconBounds.inset(-inset, -inset);
        final Drawable monochrome = mThemedIcons ? icon.getMonochrome() : null;
        if (monochrome != null) {
            canvas.drawColor(mIconBackground);
            monochrome.setColorFilter(
                    new BlendModeColorFilter(mIconForeground, BlendMode.SRC_IN));
            drawLayer(canvas, monochrome);
        } else {
            drawLayer(canvas, icon.getBackground());
            drawLayer(canvas, icon.getForeground());
        }
    }

    private void drawLayer(Canvas canvas, Drawable layer) {
        if (layer != null) {
            layer.setBounds(mIconBounds);
            layer.draw(canvas);
        }
    }

    private void drawGlyph(Canvas canvas, Drawable glyph, float centerX, float centerY,
            float glyphSize) {
        final float scale = mUnit;
        final int size = Math.round(glyphSize * scale);
        canvas.save();
        canvas.translate(centerX - glyphSize / 2f, centerY - glyphSize / 2f);
        canvas.scale(1f / scale, 1f / scale);
        glyph.setBounds(0, 0, size, size);
        glyph.draw(canvas);
        canvas.restore();
    }

    private void drawNotificationPanel(Canvas canvas) {
        drawBlurredWallpaper(canvas, SCRIM);
        drawStatusBar(canvas);
        float top = CONTENT_TOP;
        if (mMediaPanel != MEDIA_QUICK_SETTINGS) {
            drawMedia(canvas, MARGIN, top, CONTENT_WIDTH);
            top += MEDIA_HEIGHT + GAP;
        }
        drawNotifications(canvas, top);
    }

    private void drawQuickSettingsPanel(Canvas canvas) {
        drawBlurredWallpaper(canvas, SCRIM);
        drawStatusBar(canvas);
        final float top = drawTiles(canvas, mToggles.length);
        drawSlider(canvas, MARGIN, top, CONTENT_WIDTH, mBrightness, 0.62f);
        if (mMediaPanel != MEDIA_NOTIFICATIONS) {
            drawMedia(canvas, MARGIN, top + SLIDER_HEIGHT + 16f, CONTENT_WIDTH);
        }
    }

    private void drawSinglePanel(Canvas canvas) {
        drawBlurredWallpaper(canvas, SCRIM);
        drawStatusBar(canvas);
        final float top = drawTiles(canvas, TOGGLE_COLUMNS);
        drawMedia(canvas, MARGIN, top, CONTENT_WIDTH);
        drawNotifications(canvas, top + MEDIA_HEIGHT + GAP);
    }

    private void drawNotifications(Canvas canvas, float top) {
        float y = top;
        for (int i = 0; i < NOTIFICATIONS.length; i++) {
            if (NOTIFICATIONS[i] >= mIcons.size()) {
                continue;
            }
            final AppIcon app = mIcons.get(NOTIFICATIONS[i]);
            final CharSequence age = DateUtils.getRelativeTimeSpanString(
                    -NOTIFICATION_AGES[i] * DateUtils.MINUTE_IN_MILLIS, 0L,
                    DateUtils.MINUTE_IN_MILLIS);
            drawCard(canvas, MARGIN, y, CONTENT_WIDTH, NOTIFICATION_HEIGHT, CARD_RADIUS, SURFACE);
            canvas.save();
            canvas.translate(MARGIN + 16f, y + 18f);
            drawIcon(canvas, app.drawable(), 40f);
            canvas.restore();
            drawText(canvas, app.label(), MARGIN + 70f, y + 34f, 15.5f, CONTENT_WIDTH - 86f,
                    Paint.Align.LEFT);
            drawText(canvas, age.toString(), MARGIN + 70f, y + 55f, 14f, CONTENT_WIDTH - 86f,
                    Paint.Align.LEFT);
            y += NOTIFICATION_HEIGHT + GAP;
        }
    }

    /** Returns where the next row starts. */
    private float drawTiles(Canvas canvas, int toggles) {
        final float tileWidth = (CONTENT_WIDTH - GAP) / 2f;
        drawTile(canvas, MARGIN, tileWidth, mWifi, R.string.wifi_settings, true);
        drawTile(canvas, MARGIN + tileWidth + GAP, tileWidth, mBluetooth,
                R.string.bluetooth_settings_title, false);
        final float top = CONTENT_TOP + TILE_HEIGHT + 18f;
        final float gap = 12f;
        final float width = (CONTENT_WIDTH - (TOGGLE_COLUMNS - 1) * gap) / TOGGLE_COLUMNS;
        for (int i = 0; i < toggles; i++) {
            final float x = MARGIN + i % TOGGLE_COLUMNS * (width + gap);
            final float y = top + i / TOGGLE_COLUMNS * TOGGLE_ROW_HEIGHT;
            drawCard(canvas, x, y, width, TOGGLE_HEIGHT, CARD_RADIUS,
                    ACTIVE_TOGGLES.contains(i) ? mAccent : SURFACE);
            drawGlyph(canvas, mToggles[i], x + width / 2f, y + TOGGLE_HEIGHT / 2f, 24f);
            drawText(canvas, getContext().getString(TOGGLE_LABELS[i]), x + width / 2f,
                    y + TOGGLE_HEIGHT + 19f, 12.5f, width + gap - 4f, Paint.Align.CENTER);
        }
        return top + toggles / TOGGLE_COLUMNS * TOGGLE_ROW_HEIGHT + 8f;
    }

    private void drawTile(Canvas canvas, float left, float width, Drawable icon, int label,
            boolean active) {
        final float centerY = CONTENT_TOP + TILE_HEIGHT / 2f;
        drawCard(canvas, left, CONTENT_TOP, width, TILE_HEIGHT, CARD_RADIUS,
                active ? mAccent : SURFACE);
        drawGlyph(canvas, icon, left + 30f, centerY, 22f);
        drawText(canvas, getContext().getString(label), left + 52f, centerY + 5f, 14.5f,
                width - 62f, Paint.Align.LEFT);
    }

    private void drawSlider(Canvas canvas, float left, float top, float width, Drawable icon,
            float level) {
        canvas.save();
        clipCard(canvas, left, top, width, SLIDER_HEIGHT, SLIDER_HEIGHT / 2f);
        canvas.drawColor(SURFACE);
        mPaint.setColor(mAccent);
        canvas.drawRect(left, top, left + width * level, top + SLIDER_HEIGHT, mPaint);
        drawGlyph(canvas, icon, left + 28f, top + SLIDER_HEIGHT / 2f, 22f);
        canvas.restore();
    }

    private void drawMedia(Canvas canvas, float left, float top, float width) {
        if (mTrack == null) {
            return;
        }
        final float x = left + width - 58f;
        final float y = top + MEDIA_HEIGHT / 2f;
        canvas.save();
        clipCard(canvas, left, top, width, MEDIA_HEIGHT, 26f);
        canvas.translate(left, top);
        drawCropped(canvas, mTrack.cover(), width, MEDIA_HEIGHT);
        canvas.drawColor(ColorUtils.setAlphaComponent(mMediaColor, 0xB3));
        canvas.restore();

        drawCard(canvas, x - 30f, y - 20f, 60f, 40f, 14f, mMediaButtonColor);
        drawCard(canvas, x - 7.5f, y - 9f, 5f, 18f, 1f, mMediaColor);
        drawCard(canvas, x + 2.5f, y - 9f, 5f, 18f, 1f, mMediaColor);

        final float textWidth = width - 130f;
        final boolean hasArtist = !TextUtils.isEmpty(mTrack.artist());
        drawText(canvas, mTrack.title(), left + 22f, y + (hasArtist ? -1f : 6f), 17f, textWidth,
                Paint.Align.LEFT);
        if (hasArtist) {
            drawText(canvas, mTrack.artist(), left + 22f, y + 21f, 14f, textWidth,
                    Paint.Align.LEFT);
        }
    }

    private void drawLockScreen(Canvas canvas) {
        if (mCover == COVER_OFF || mTrack == null) {
            drawWallpaper(canvas);
        } else {
            drawCover(canvas);
        }
        mTextPaint.setShadowLayer(4f, 0f, 1f, TEXT_SHADOW);
        drawStatusBar(canvas);
        drawText(canvas, getDate(), PHONE_WIDTH / 2f, 128f, 19f, PHONE_WIDTH - 40f,
                Paint.Align.CENTER);
        drawText(canvas, DateFormat.getTimeFormat(getContext()).format(new Date()),
                PHONE_WIDTH / 2f, 220f, 88f, PHONE_WIDTH - 24f, Paint.Align.CENTER);
        mTextPaint.clearShadowLayer();
        drawMedia(canvas, 22f, 318f, PHONE_WIDTH - 44f);
    }

    private String getDate() {
        return DateFormat.format(DateFormat.getBestDateTimePattern(
                getResources().getConfiguration().getLocales().get(0), "EEEdMMM"),
                new Date()).toString();
    }

    private void drawCover(Canvas canvas) {
        switch (mCover) {
            case COVER_DOTS -> drawDots(canvas);
            case COVER_BLURRED -> drawBlurred(canvas, mTrack.cover());
            default -> drawCropped(canvas, mTrack.cover(), PHONE_WIDTH, PHONE_HEIGHT);
        }
        canvas.drawColor(COVER_SCRIM);
    }

    private void drawBlurredWallpaper(Canvas canvas, int scrim) {
        if (mWallpaper == null) {
            canvas.drawColor(Color.BLACK);
            return;
        }
        drawBlurred(canvas, mWallpaper.bitmap());
        canvas.drawColor(scrim);
    }

    private void drawBlurred(Canvas canvas, Bitmap bitmap) {
        final int width = Math.max(1, Math.round(PHONE_WIDTH * mUnit));
        final int height = Math.max(1, Math.round(PHONE_HEIGHT * mUnit));
        final float radius = width / 10f;
        mBlur.setPosition(0, 0, width, height);
        mBlur.setRenderEffect(
                RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP));
        drawCropped(mBlur.beginRecording(), bitmap, width, height);
        mBlur.endRecording();
        canvas.save();
        canvas.scale(PHONE_WIDTH / width, PHONE_HEIGHT / height);
        canvas.drawRenderNode(mBlur);
        canvas.restore();
    }

    private void drawCropped(Canvas canvas, Bitmap bitmap, float width, float height) {
        final float scale = Math.max(width / bitmap.getWidth(), height / bitmap.getHeight());
        final float left = (width - bitmap.getWidth() * scale) / 2f;
        final float top = (height - bitmap.getHeight() * scale) / 2f;
        mPaint.setColor(Color.WHITE);
        mRect.set(left, top, width - left, height - top);
        canvas.drawBitmap(bitmap, null, mRect, mPaint);
    }

    private void drawDots(Canvas canvas) {
        canvas.drawColor(Color.BLACK);
        final float pitch = PHONE_HEIGHT / DOT_COUNT;
        final int first = (int) ((PHONE_HEIGHT - PHONE_WIDTH) / 2f / pitch);
        for (int row = 0; row < DOT_COUNT; row++) {
            for (int column = first; column < DOT_COUNT - first; column++) {
                final int color = mDots.getPixel(column, row);
                final float level = Math.max(Color.red(color),
                        Math.max(Color.green(color), Color.blue(color))) / 255f;
                mPaint.setColor(color);
                canvas.drawCircle((column + 0.5f) * pitch - (PHONE_HEIGHT - PHONE_WIDTH) / 2f,
                        (row + 0.5f) * pitch, (0.1f + 0.34f * level) * pitch, mPaint);
            }
        }
    }

    private void clipCard(Canvas canvas, float left, float top, float width, float height,
            float radius) {
        mCardClip.rewind();
        mCardClip.addRoundRect(left, top, left + width, top + height, radius, radius,
                Path.Direction.CW);
        canvas.clipPath(mCardClip);
    }

    private void drawCard(Canvas canvas, float left, float top, float width, float height,
            float radius, int color) {
        mPaint.setColor(color);
        canvas.drawRoundRect(left, top, left + width, top + height, radius, radius, mPaint);
    }

    private void drawText(Canvas canvas, String text, float x, float baseline, float size,
            float maxWidth, Paint.Align align) {
        mTextPaint.setColor(Color.WHITE);
        mTextPaint.setTextSize(size);
        mTextPaint.setTextAlign(align);
        final CharSequence shown =
                TextUtils.ellipsize(text, mTextPaint, maxWidth, TextUtils.TruncateAt.END);
        canvas.drawText(shown, 0, shown.length(), x, baseline, mTextPaint);
    }
}
