package com.termux.view;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.Base64;

import com.termux.terminal.TerminalEmulator;
import com.termux.terminal.TerminalOutput;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RobotixGraphicsTest {
    @Test public void rotorFramesPaintDifferentPixelsOnTheNativeCanvas() {
        TerminalEmulator emulator = new TerminalEmulator(new TerminalOutput() {
            @Override public void write(byte[] data, int offset, int count) {}
            @Override public void titleChanged(String oldTitle, String newTitle) {}
            @Override public void onCopyTextToClipboard(String text) {}
            @Override public void onPasteTextFromClipboard() {}
            @Override public void onBell() {}
            @Override public void onColorsChanged() {}
        }, 40, 14, 8, 16, null, null);
        byte[] ansi = ("\r\n\r\n\r\n\r\n\r\n\r\n\r\n\r\n"
            + "\033]777;robotix-rotor;7;4;22;7\033\\\033]777;robotix-idle\033\\")
            .getBytes(StandardCharsets.UTF_8);
        emulator.append(ansi, ansi.length);

        RobotixRotorAnimation rotor = new RobotixRotorAnimation();
        TerminalRenderer renderer = new TerminalRenderer(14, Typeface.MONOSPACE);
        assertTrue(rotor.prepare(RuntimeEnvironment.getApplication(), emulator, renderer, 0));
        Bitmap bitmap = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        rotor.draw(canvas, emulator, renderer);
        int[] first = new int[400 * 300];
        bitmap.getPixels(first, 0, 400, 0, 0, 400, 300);
        assertTrue(Arrays.stream(first).anyMatch(pixel -> pixel != 0));
        bitmap.eraseColor(Color.TRANSPARENT);
        rotor.advance();
        rotor.draw(canvas, emulator, renderer);
        int[] next = new int[first.length];
        bitmap.getPixels(next, 0, 400, 0, 0, 400, 300);
        assertFalse(Arrays.equals(first, next));
    }

    @Test public void kittyPixelDecoderAcceptsPngJpegAndWebp() throws Exception {
        Method decode = TerminalView.class.getDeclaredMethod("decodeInlineImage", String.class);
        decode.setAccessible(true);
        Bitmap source = Bitmap.createBitmap(8, 6, Bitmap.Config.ARGB_8888);
        source.eraseColor(Color.RED);
        for (Bitmap.CompressFormat format : new Bitmap.CompressFormat[]{
            Bitmap.CompressFormat.PNG, Bitmap.CompressFormat.JPEG, Bitmap.CompressFormat.WEBP}) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            assertTrue(format.name(), source.compress(format, 100, bytes));
            String base64 = Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP);
            Bitmap decoded = (Bitmap) decode.invoke(null, base64);
            assertNotNull(format.name(), decoded);
            assertEquals(8, decoded.getWidth());
            assertEquals(6, decoded.getHeight());
            assertTrue(Color.red(decoded.getPixel(4, 3)) > 235);
        }
    }
}
