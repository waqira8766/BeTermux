package com.termux.app;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TerminalAttachmentsTest {
    @Test
    public void quotesEachPathAsOneShellArgumentWithoutSubmittingIt() {
        assertEquals("'/tmp/My pictures/it'\\''s here.png' '/tmp/資料.pdf' ",
            TerminalAttachments.pathsForPaste(Arrays.asList(
                new File("/tmp/My pictures/it's here.png"), new File("/tmp/資料.pdf"))));
    }

    @Test
    public void neutralizesSeparatorsAndTerminalControlCharactersInProviderNames() {
        assertEquals("a_b_c__資料.pdf", TerminalAttachments.safeName("a/b\\c\r\u001b資料.pdf", "file"));
        assertEquals("file", TerminalAttachments.safeName("..", "file"));
        assertEquals("file", TerminalAttachments.safeName(null, "file"));
        String longName = new String(new char[240]).replace("\0", "界");
        assertTrue(TerminalAttachments.safeName(longName, "file").getBytes(StandardCharsets.UTF_8).length <= 232);
    }
}
