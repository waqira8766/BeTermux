package com.termux.app;

import android.net.Uri;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class LocalPreviewDockTest {
    @Test
    public void onlyAcceptsPageNavigationToTheSelectedLocalServer() {
        assertTrue(LocalPreviewDock.allowsPage(Uri.parse("http://127.0.0.1:5173/docs"), 5173));
        assertFalse(LocalPreviewDock.allowsPage(Uri.parse("http://127.0.0.1:5174"), 5173));
        assertFalse(LocalPreviewDock.allowsPage(Uri.parse("file:///sdcard/project"), 5173));
        assertFalse(LocalPreviewDock.allowsPage(Uri.parse("http://127.0.0.1:5173@example.com"), 5173));
        assertFalse(LocalPreviewDock.allowsPage(Uri.parse("http://name@127.0.0.1:5173"), 5173));
    }
}
