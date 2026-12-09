package com.betermux.theme;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.AttributeSet;
import android.widget.ImageView;

public final class TerminalWallpaperView extends ImageView {
    private final Matrix framing = new Matrix();
    private TerminalAppearance.Wallpaper appearance;

    public TerminalWallpaperView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setScaleType(ScaleType.MATRIX);
    }

    public void applyAppearance(TerminalAppearance.Wallpaper next) {
        if (next.equals(appearance)) {
            frame();
            return;
        }
        boolean blurChanged = appearance == null || appearance.getBlur() != next.getBlur();
        appearance = next;
        setAlpha(appearance.getOpacity());
        if (Build.VERSION.SDK_INT >= 31 && blurChanged) {
            float blur = appearance.getBlur() * getResources().getDisplayMetrics().density;
            setRenderEffect(blur > 0 ? RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP) : null);
        }
        frame();
    }

    @Override
    public void setImageDrawable(Drawable drawable) {
        super.setImageDrawable(drawable);
        frame();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        frame();
    }

    private void frame() {
        Drawable image = getDrawable();
        if (framing == null || appearance == null || image == null || getWidth() <= 0 || getHeight() <= 0) return;
        int width = image.getIntrinsicWidth();
        int height = image.getIntrinsicHeight();
        if (width <= 0 || height <= 0) return;
        float scale = Math.max(getWidth() / (float) width, getHeight() / (float) height) * appearance.getZoom();
        framing.setScale(scale, scale);
        framing.postTranslate((getWidth() - width * scale) * appearance.getX(),
            (getHeight() - height * scale) * appearance.getY());
        setImageMatrix(framing);
    }
}
