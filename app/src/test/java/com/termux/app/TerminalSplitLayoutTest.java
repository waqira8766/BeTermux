package com.termux.app;

import android.content.Context;
import android.os.Looper;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;

import com.termux.view.TerminalView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "mdpi")
public class TerminalSplitLayoutTest {
    @Test
    public void resizeKeepsTerminalViewsAcrossWindowWidths() {
        Context context = RuntimeEnvironment.getApplication();
        TerminalSplitLayout layout = new TerminalSplitLayout(context, null);
        TerminalView first = new TerminalView(context, null);
        TerminalView second = new TerminalView(context, null);
        layout.addView(first);
        float[] saved = {0f};
        layout.open(second, 0.6f, fraction -> saved[0] = fraction);

        layoutWindow(layout, 800, 640);
        assertEquals(LinearLayout.HORIZONTAL, layout.getOrientation());
        assertTrue(first.getWidth() > second.getWidth());
        assertTrue(layout.getChildAt(1).performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null));
        assertEquals(0.55f, saved[0], 0.001f);

        layoutWindow(layout, 390, 640);
        assertEquals(LinearLayout.VERTICAL, layout.getOrientation());
        assertTrue(first.getHeight() > second.getHeight());
        assertSame(first, layout.companionOf(second));
        assertSame(second, layout.companionOf(first));

        layout.close(second);
        layoutWindow(layout, 390, 640);
        assertEquals(1, layout.getChildCount());
        assertSame(second, layout.getChildAt(0));
        assertEquals(640, second.getHeight());
        assertNull(layout.companionOf(second));
    }

    private static void layoutWindow(View view, int width, int height) {
        int widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY);
        view.measure(widthSpec, heightSpec);
        view.layout(0, 0, width, height);
        shadowOf(Looper.getMainLooper()).idle();
        view.measure(widthSpec, heightSpec);
        view.layout(0, 0, width, height);
    }
}
