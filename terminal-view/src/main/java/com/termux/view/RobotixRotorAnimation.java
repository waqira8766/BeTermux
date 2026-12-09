package com.termux.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.Region;

import com.termux.terminal.TerminalEmulator;
import com.termux.terminal.TextStyle;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The startup figure is a viewport decoration. The terminal text stays available to selection and scrollback. */
final class RobotixRotorAnimation {
    private static final int FRAME_COUNT = 16;
    private static final String SHADES = " .,:;=+#%@";
    private static final int[] COLORS = {0, 0xff52756a, 0xff698e80, 0xff7fa68f, 0xff9ac1a5,
        0xffafd4b7, 0xffc2e6c8, 0xffd4efdb, 0xffe6f9ed, 0xffe6f9ed};
    private static final char[][] GLYPH_RUNS = new char[SHADES.length()][68];
    static {
        for (int i = 1; i < SHADES.length(); i++) java.util.Arrays.fill(GLYPH_RUNS[i], SHADES.charAt(i));
    }
    private static Map<Integer, List<char[]>> atlas;

    private TerminalEmulator.RobotixRotor anchor;
    private List<char[]> glyphRows;
    private int frame;
    private int screenRow;
    private final RectF bounds = new RectF();

    private static synchronized List<char[]> load(Context context, int width, int height) {
        if (atlas == null) {
            atlas = new HashMap<>();
            try (BufferedReader input = new BufferedReader(new InputStreamReader(
                    context.getAssets().open("robotix/rotor-loop.frames"), StandardCharsets.US_ASCII))) {
                for (String line; (line = input.readLine()) != null; ) {
                    int separator = line.indexOf('|');
                    int columns = Integer.parseInt(line.substring(0, separator));
                    char[] cells = new char[columns];
                    for (int i = 0; i < columns; i++) {
                        int index = separator + 1 + i;
                        cells[i] = index < line.length() ? line.charAt(index) : ' ';
                    }
                    atlas.computeIfAbsent(columns, ignored -> new ArrayList<>()).add(cells);
                }
            } catch (IOException | IllegalArgumentException ignored) {
                atlas.clear();
            }
        }
        List<char[]> rows = atlas.get(width);
        return rows != null && rows.size() == height * FRAME_COUNT ? rows : null;
    }

    boolean prepare(Context context, TerminalEmulator emulator, TerminalRenderer renderer, int topRow) {
        TerminalEmulator.RobotixRotor next = emulator.getRobotixRotor();
        if (anchor != next) {
            anchor = next;
            frame = 0;
            glyphRows = null;
        }
        if (anchor == null || emulator.isReverseVideo()) return false;
        long row = anchor.row - emulator.getTotalTranscriptRows() - topRow;
        if (row >= emulator.mRows || row + anchor.height <= 0) return false;
        if (glyphRows == null) glyphRows = load(context, anchor.width, anchor.height);
        if (glyphRows == null) return false;
        screenRow = (int) row;
        float top = screenRow * renderer.mFontLineSpacing + renderer.mFontLineSpacingAndAscent;
        bounds.set(anchor.column * renderer.mFontWidth, top,
            (anchor.column + anchor.width) * renderer.mFontWidth, top + anchor.height * renderer.mFontLineSpacing);
        return true;
    }

    void advance() {
        frame = (frame + 1) % FRAME_COUNT;
    }

    @SuppressWarnings("deprecation")
    void excludeCells(Canvas canvas) {
        canvas.clipRect(bounds, Region.Op.DIFFERENCE);
    }

    void draw(Canvas canvas, TerminalEmulator emulator, TerminalRenderer renderer) {
        TerminalRowPainter painter = renderer.getRowPainter();
        int[] palette = emulator.mColors.mCurrentColors;
        canvas.save();
        canvas.clipRect(bounds);
        int first = Math.max(0, -screenRow);
        int last = Math.min(anchor.height, emulator.mRows - screenRow);
        for (int row = first; row < last; row++) {
            char[] cells = glyphRows.get(frame * anchor.height + row);
            float y = (screenRow + row + 1) * renderer.mFontLineSpacing + renderer.mFontLineSpacingAndAscent;
            for (int start = 0; start < cells.length; ) {
                char shade = cells[start];
                int end = start + 1;
                while (end < cells.length && cells[end] == shade) end++;
                if (shade >= '1' && shade <= '9') {
                    int level = shade - '0';
                    long style = TextStyle.encode(COLORS[level], TextStyle.COLOR_INDEX_BACKGROUND, 0);
                    painter.drawTextRun(canvas, GLYPH_RUNS[level], palette, y, anchor.column + start,
                        end - start, 0, end - start, (end - start) * renderer.mFontWidth,
                        0, emulator.getCursorStyle(), style, false);
                }
                start = end;
            }
        }
        canvas.restore();
    }
}
