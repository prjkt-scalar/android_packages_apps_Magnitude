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
import android.util.AttributeSet;
import android.view.View;

import com.android.internal.graphics.ColorUtils;
import com.android.settings.R;

import org.scalar.settings.widget.WallpaperImage;

import java.util.Date;
import java.util.List;

/** Draws the home screen, the shade or the lock screen on the wallpaper. */
public class PreviewView extends View {

    record AppIcon(String label, Drawable drawable) {}

    record Track(String title, String artist, Bitmap cover) {}

    // Everything is laid out in this size and scaled to the view.
    private static final float WIDTH = 328f;
    private static final float HEIGHT = 235f;
    static final float ASPECT_RATIO = WIDTH / HEIGHT;

    private static final float CORNER_RADIUS = 22f;
    private static final float GAP = 6f;

    private static final int ICON_COLUMNS = 4;
    private static final float ICON_SIZE = 61f;
    private static final float ICON_MASK_SIZE = 100f;

    private static final int TOGGLE_COLUMNS = 4;
    private static final float TILE_HEIGHT = 33f;
    private static final float TOGGLE_HEIGHT = 28f;
    private static final float TILE_RADIUS = 12f;
    private static final float SLIDER_HEIGHT = 24f;
    private static final float NOTIFICATION_HEIGHT = 36f;

    private static final float MEDIA_HEIGHT = 50f;

    private static final int DOT_COUNT = 48;

    private static final int MEDIA_QUICK_SETTINGS = 1;
    private static final int MEDIA_NOTIFICATIONS = 2;

    private static final int COVER_OFF = 0;
    private static final int COVER_BLURRED = 2;
    private static final int COVER_DOTS = 3;

    private static final int SURFACE = 0x2EFFFFFF;
    private static final int SCRIM = 0x780A0E18;
    private static final int TEXT_SHADOW = 0x66000000;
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
    private static final List<Integer> ACTIVE_TOGGLES = List.of(1, 7);
    private static final int[] NOTIFICATIONS = {5, 3, 0, 4};

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final TextPaint mTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path mClip = new Path();
    private final Path mCardClip = new Path();
    private final Path mIconPath = new Path();
    private final Matrix mIconMatrix = new Matrix();
    private final Rect mIconBounds = new Rect();
    private final RectF mRect = new RectF();
    private final RenderNode mBlur = new RenderNode("cover");
    private final Drawable[] mToggles = new Drawable[TOGGLES.length];
    private final Drawable mWifi;
    private final Drawable mBluetooth;
    private final Drawable mBrightness;
    private final Drawable mVolume;
    private final int mAccent;
    private final int mMediaColor;
    private final int mMediaButtonColor;
    private final int mIconBackground;
    private final int mIconForeground;

    private String mContent;
    private WallpaperImage mWallpaper;
    private List<AppIcon> mIcons = List.of();
    private Track mTrack;
    private Bitmap mDots;
    private Path mIconShape;
    private boolean mThemedIcons;
    private boolean mSplit;
    private int mMediaPanel;
    private int mCover;

    public PreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
        final boolean isDark = getResources().getConfiguration().isNightModeActive();
        mAccent = context.getColor(android.R.color.system_accent1_500);
        mMediaColor = context.getColor(android.R.color.system_accent1_900);
        mMediaButtonColor = context.getColor(android.R.color.system_accent1_100);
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
        mVolume = loadGlyph(R.drawable.ic_volume_up_filled);
        mTextPaint.setTypeface(Typeface.create(Typeface.DEFAULT, 500, false));
        mClip.addRoundRect(0f, 0f, WIDTH, HEIGHT, CORNER_RADIUS, CORNER_RADIUS,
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

    void setIcons(List<AppIcon> icons, Path shape, boolean themed) {
        mIcons = icons;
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
        final int width = MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(width, Math.round(width / ASPECT_RATIO));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mContent == null) {
            return;
        }
        canvas.scale(getWidth() / WIDTH, getWidth() / WIDTH);
        canvas.clipPath(mClip);
        drawWallpaper(canvas);
        // Keeps labels readable on bright wallpapers, like the launcher does.
        mTextPaint.setShadowLayer(3f, 0f, 1f, TEXT_SHADOW);
        switch (mContent) {
            case "magnitude_look_icons" -> drawIcons(canvas);
            case "magnitude_look_lock_screen" -> drawLockScreen(canvas);
            default -> {
                mTextPaint.clearShadowLayer();
                drawShade(canvas);
            }
        }
    }

    private void drawWallpaper(Canvas canvas) {
        if (mWallpaper == null) {
            canvas.drawColor(Color.BLACK);
            return;
        }
        mPaint.setColor(Color.WHITE);
        mRect.set(0f, 0f, WIDTH, HEIGHT);
        canvas.drawBitmap(mWallpaper.bitmap(), null, mRect, mPaint);
    }

    private void drawIcons(Canvas canvas) {
        final float columnWidth = 75f;
        final float rowHeight = 103f;
        for (int i = 0; i < mIcons.size(); i++) {
            final AppIcon icon = mIcons.get(i);
            final float left = 21f + i % ICON_COLUMNS * columnWidth;
            final float top = 24f + i / ICON_COLUMNS * rowHeight;
            canvas.save();
            canvas.translate(left, top);
            drawIcon(canvas, icon.drawable(), ICON_SIZE);
            canvas.restore();
            drawText(canvas, icon.label(), left + ICON_SIZE / 2f, top + 79f, 12f,
                    columnWidth - GAP, Paint.Align.CENTER);
        }
    }

    private void drawIcon(Canvas canvas, Drawable drawable, float iconSize) {
        // Bounds are whole pixels, so draw larger than the layout to keep them sharp.
        final float scale = getWidth() / WIDTH;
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
        final float scale = getWidth() / WIDTH;
        final int size = Math.round(glyphSize * scale);
        canvas.save();
        canvas.translate(centerX - glyphSize / 2f, centerY - glyphSize / 2f);
        canvas.scale(1f / scale, 1f / scale);
        glyph.setBounds(0, 0, size, size);
        glyph.draw(canvas);
        canvas.restore();
    }

    private void drawShade(Canvas canvas) {
        canvas.drawColor(SCRIM);
        final float margin = 10f;
        if (!mSplit) {
            final float width = WIDTH - 2 * margin;
            final float bottom = drawQuickSettings(canvas, margin, 14f, width, true);
            drawNotifications(canvas, margin, bottom + 4f, width, false);
            return;
        }
        final float width = 150f;
        final float right = WIDTH - margin - width;
        final float top = 36f;
        drawText(canvas, getContext().getString(R.string.magnitude_media_panel_notifications),
                margin + 4f, 25f, 12f, width, Paint.Align.LEFT);
        drawText(canvas, getContext().getString(R.string.magnitude_media_panel_quick_settings),
                right + 4f, 25f, 12f, width, Paint.Align.LEFT);
        drawNotifications(canvas, margin, top, width, mMediaPanel != MEDIA_QUICK_SETTINGS);
        drawQuickSettings(canvas, right, top, width, mMediaPanel != MEDIA_NOTIFICATIONS);
    }

    private void drawNotifications(Canvas canvas, float left, float top, float width,
            boolean hasMedia) {
        float y = top;
        if (hasMedia) {
            drawMedia(canvas, left, y, width);
            y += MEDIA_HEIGHT + GAP;
        }
        for (int index : NOTIFICATIONS) {
            if (index >= mIcons.size() || y >= HEIGHT) {
                continue;
            }
            final AppIcon app = mIcons.get(index);
            drawCard(canvas, left, y, width, NOTIFICATION_HEIGHT, TILE_RADIUS, SURFACE);
            canvas.save();
            canvas.translate(left + 9f, y + 7f);
            drawIcon(canvas, app.drawable(), 22f);
            canvas.restore();
            drawText(canvas, app.label(), left + 39f, y + 22f, 11.5f, width - 48f,
                    Paint.Align.LEFT);
            y += NOTIFICATION_HEIGHT + GAP;
        }
    }

    private float drawQuickSettings(Canvas canvas, float left, float top, float width,
            boolean hasMedia) {
        float y = top;
        final float tileWidth = (width - GAP) / 2f;
        drawTile(canvas, left, y, tileWidth, mWifi, R.string.wifi_settings, true);
        drawTile(canvas, left + tileWidth + GAP, y, tileWidth, mBluetooth,
                R.string.bluetooth_settings_title, false);
        y += TILE_HEIGHT + GAP;

        final float toggleWidth = (width - (TOGGLE_COLUMNS - 1) * GAP) / TOGGLE_COLUMNS;
        for (int i = 0; i < mToggles.length; i++) {
            final float x = left + i % TOGGLE_COLUMNS * (toggleWidth + GAP);
            final float rowTop = y + i / TOGGLE_COLUMNS * (TOGGLE_HEIGHT + GAP);
            drawCard(canvas, x, rowTop, toggleWidth, TOGGLE_HEIGHT, TILE_RADIUS,
                    ACTIVE_TOGGLES.contains(i) ? mAccent : SURFACE);
            drawGlyph(canvas, mToggles[i], x + toggleWidth / 2f, rowTop + TOGGLE_HEIGHT / 2f, 14f);
        }
        y += mToggles.length / TOGGLE_COLUMNS * (TOGGLE_HEIGHT + GAP);

        drawSlider(canvas, left, y, width, mBrightness, 0.62f);
        y += SLIDER_HEIGHT + GAP;
        if (hasMedia) {
            drawMedia(canvas, left, y, width);
            return y + MEDIA_HEIGHT + GAP;
        }
        drawSlider(canvas, left, y, width, mVolume, 0.4f);
        return y + SLIDER_HEIGHT + GAP;
    }

    private void drawTile(Canvas canvas, float left, float top, float width, Drawable icon,
            int label, boolean active) {
        drawCard(canvas, left, top, width, TILE_HEIGHT, TILE_RADIUS, active ? mAccent : SURFACE);
        drawGlyph(canvas, icon, left + 14f, top + TILE_HEIGHT / 2f, 13f);
        drawText(canvas, getContext().getString(label), left + 24f, top + TILE_HEIGHT / 2f + 3f,
                9f, width - 26f, Paint.Align.LEFT);
    }

    private void drawSlider(Canvas canvas, float left, float top, float width, Drawable icon,
            float level) {
        canvas.save();
        clipCard(canvas, left, top, width, SLIDER_HEIGHT, SLIDER_HEIGHT / 2f);
        canvas.drawColor(SURFACE);
        mPaint.setColor(mAccent);
        canvas.drawRect(left, top, left + width * level, top + SLIDER_HEIGHT, mPaint);
        drawGlyph(canvas, icon, left + 16f, top + SLIDER_HEIGHT / 2f, 12f);
        canvas.restore();
    }

    private void drawMedia(Canvas canvas, float left, float top, float width) {
        if (mTrack == null) {
            return;
        }
        final float x = left + width - 27f;
        final float y = top + MEDIA_HEIGHT / 2f;
        canvas.save();
        clipCard(canvas, left, top, width, MEDIA_HEIGHT, 14f);
        mPaint.setColor(Color.WHITE);
        mRect.set(left, y - width / 2f, left + width, y + width / 2f);
        canvas.drawBitmap(mTrack.cover(), null, mRect, mPaint);
        canvas.drawColor(ColorUtils.setAlphaComponent(mMediaColor, 0xB3));
        canvas.restore();

        drawCard(canvas, x - 15f, y - 10f, 30f, 20f, 7f, mMediaButtonColor);
        drawCard(canvas, x - 4f, y - 4.5f, 2.5f, 9f, 0.5f, mMediaColor);
        drawCard(canvas, x + 1.5f, y - 4.5f, 2.5f, 9f, 0.5f, mMediaColor);

        final float textWidth = width - 66f;
        final boolean hasArtist = !TextUtils.isEmpty(mTrack.artist());
        drawText(canvas, mTrack.title(), left + 12f, y + (hasArtist ? -1f : 4f), 10.5f, textWidth,
                Paint.Align.LEFT);
        if (hasArtist) {
            drawText(canvas, mTrack.artist(), left + 12f, y + 12f, 9f, textWidth,
                    Paint.Align.LEFT);
        }
    }

    private void drawLockScreen(Canvas canvas) {
        if (mCover != COVER_OFF && mTrack != null) {
            drawCover(canvas);
        }
        final Date now = new Date();
        final String date = DateFormat.format(DateFormat.getBestDateTimePattern(
                getResources().getConfiguration().getLocales().get(0), "EEEdMMM"), now).toString();
        drawText(canvas, date, WIDTH / 2f, 40f, 13f, WIDTH, Paint.Align.CENTER);
        drawText(canvas, DateFormat.getTimeFormat(getContext()).format(now), WIDTH / 2f, 100f,
                58f, WIDTH - 40f, Paint.Align.CENTER);
        drawMedia(canvas, 24f, HEIGHT - MEDIA_HEIGHT - 24f, WIDTH - 48f);
    }

    private void drawCover(Canvas canvas) {
        final float top = (HEIGHT - WIDTH) / 2f;
        canvas.save();
        canvas.translate(0f, top);
        switch (mCover) {
            case COVER_DOTS -> drawDots(canvas, -top);
            case COVER_BLURRED -> drawBlurredCover(canvas);
            default -> {
                mPaint.setColor(Color.WHITE);
                mRect.set(0f, 0f, WIDTH, WIDTH);
                canvas.drawBitmap(mTrack.cover(), null, mRect, mPaint);
            }
        }
        canvas.restore();
        canvas.drawColor(COVER_SCRIM);
    }

    private void drawBlurredCover(Canvas canvas) {
        final int size = getWidth();
        final float radius = size / 6f;
        mIconBounds.set(0, 0, size, size);
        mPaint.setColor(Color.WHITE);
        mBlur.setPosition(mIconBounds);
        mBlur.setRenderEffect(
                RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP));
        mBlur.beginRecording().drawBitmap(mTrack.cover(), null, mIconBounds, mPaint);
        mBlur.endRecording();
        canvas.scale(WIDTH / size, WIDTH / size);
        canvas.drawRenderNode(mBlur);
    }

    private void drawDots(Canvas canvas, float hidden) {
        canvas.drawColor(Color.BLACK);
        final float pitch = WIDTH / DOT_COUNT;
        final int first = (int) (hidden / pitch);
        for (int row = first; row < DOT_COUNT - first; row++) {
            for (int column = 0; column < DOT_COUNT; column++) {
                final int color = mDots.getPixel(column, row);
                final float level = Math.max(Color.red(color),
                        Math.max(Color.green(color), Color.blue(color))) / 255f;
                mPaint.setColor(color);
                canvas.drawCircle((column + 0.5f) * pitch, (row + 0.5f) * pitch,
                        (0.1f + 0.34f * level) * pitch, mPaint);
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
