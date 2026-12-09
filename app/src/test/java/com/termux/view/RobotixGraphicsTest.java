package com.termux.view;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.util.Base64;


import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RobotixGraphicsTest {
    @Test public void bundledFontRendersPromptAndCapacityGlyphs() {
        android.graphics.Paint paint = new android.graphics.Paint();
        paint.setTypeface(TerminalView.bundledTypeface(org.robolectric.RuntimeEnvironment.getApplication()));
        for (String glyph : new String[]{"", "", "", "", "", "", "❯", "█", "░"}) {
            assertTrue(glyph, paint.hasGlyph(glyph));
        }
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
