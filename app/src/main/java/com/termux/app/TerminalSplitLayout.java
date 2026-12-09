package com.termux.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;

import com.termux.R;
import com.termux.view.TerminalView;
import com.termux.terminal.TerminalSession;

import java.util.function.Consumer;

/** Sizes two existing TerminalViews without recreating them on window resize. */
public final class TerminalSplitLayout extends LinearLayout {
    private final Divider divider;
    private TerminalView first;
    private TerminalView second;
    private float fraction = 0.5f;
    private Consumer<Float> onResizeFinished;

    public TerminalSplitLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        divider = new Divider(context);
    }

    void open(TerminalView companion, float savedFraction, Consumer<Float> listener) {
        if (second != null) throw new IllegalStateException("Split already open");
        first = (TerminalView) getChildAt(0);
        second = companion;
        fraction = Float.isNaN(savedFraction) || Float.isInfinite(savedFraction) ? 0.5f : clamp(savedFraction, 0.25f);
        onResizeFinished = listener;
        addView(divider);
        addView(second);
        applyWeights();
    }

    TerminalView companionOf(TerminalView focused) {
        if (second == null) return null;
        return focused == first ? second : first;
    }

    TerminalSession firstSession() {
        return first.getCurrentSession();
    }

    void close(TerminalView keep) {
        TerminalView discard = companionOf(keep);
        if (discard == null) return;
        removeView(discard);
        removeView(divider);
        keep.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        first = null;
        second = null;
        onResizeFinished = null;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int orientation = MeasureSpec.getSize(widthSpec) >= dp(600) ? HORIZONTAL : VERTICAL;
        if (getOrientation() != orientation) {
            setOrientation(orientation);
            applyWeights();
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    private void applyWeights() {
        if (second == null) return;
        boolean horizontal = getOrientation() == HORIZONTAL;
        int available = (horizontal ? getWidth() : getHeight()) - dp(24);
        float minimum = available > 0 ? Math.min(0.5f, dp(horizontal ? 160 : 64) / (float) available) : 0.25f;
        float position = clamp(fraction, minimum);
        first.setLayoutParams(paneParams(horizontal, position));
        divider.setLayoutParams(horizontal
            ? new LayoutParams(dp(24), LayoutParams.MATCH_PARENT)
            : new LayoutParams(LayoutParams.MATCH_PARENT, dp(24)));
        second.setLayoutParams(paneParams(horizontal, 1f - position));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (second != null) post(this::applyWeights);
    }

    private static LayoutParams paneParams(boolean horizontal, float weight) {
        return new LayoutParams(horizontal ? 0 : LayoutParams.MATCH_PARENT,
            horizontal ? LayoutParams.MATCH_PARENT : 0, weight);
    }

    private static float clamp(float value, float minimum) {
        return Math.max(minimum, Math.min(1f - minimum, value));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void resize(float delta) {
        fraction = clamp(fraction + delta, 0.25f);
        applyWeights();
    }

    private void saveResize() {
        if (onResizeFinished != null) onResizeFinished.accept(fraction);
    }

    private final class Divider extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float previous;

        Divider(Context context) {
            super(context);
            setContentDescription(context.getString(R.string.resize_terminal_split));
            setFocusable(true);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            paint.setColor(hasFocus() ? 0xff9abcf7 : 0xff8792a5);
            paint.setStrokeWidth(dp(2));
            if (getOrientation() == HORIZONTAL) {
                float center = getWidth() / 2f;
                canvas.drawLine(center, getHeight() / 2f - dp(18), center, getHeight() / 2f + dp(18), paint);
            } else {
                float center = getHeight() / 2f;
                canvas.drawLine(getWidth() / 2f - dp(18), center, getWidth() / 2f + dp(18), center, paint);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            boolean horizontal = getOrientation() == HORIZONTAL;
            float position = horizontal ? event.getRawX() : event.getRawY();
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    previous = position;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int span = (horizontal ? TerminalSplitLayout.this.getWidth() : TerminalSplitLayout.this.getHeight()) - dp(24);
                    if (span > 0) {
                        float direction = horizontal && getLayoutDirection() == LAYOUT_DIRECTION_RTL ? -1f : 1f;
                        resize(direction * (position - previous) / span);
                    }
                    previous = position;
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    saveResize();
                    return true;
                default:
                    return super.onTouchEvent(event);
            }
        }

        @Override
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setScrollable(true);
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
        }

        @Override
        public boolean performAccessibilityAction(int action, Bundle arguments) {
            if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
                resize(action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 0.05f : -0.05f);
                saveResize();
                return true;
            }
            return super.performAccessibilityAction(action, arguments);
        }

        @Override
        public boolean onKeyDown(int keyCode, KeyEvent event) {
            boolean horizontal = getOrientation() == HORIZONTAL;
            boolean increase = keyCode == (horizontal ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_DOWN);
            boolean decrease = keyCode == (horizontal ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_UP);
            if (!increase && !decrease) return super.onKeyDown(keyCode, event);
            float direction = horizontal && getLayoutDirection() == LAYOUT_DIRECTION_RTL ? -1f : 1f;
            resize(direction * (increase ? 0.05f : -0.05f));
            saveResize();
            return true;
        }
    }
}
