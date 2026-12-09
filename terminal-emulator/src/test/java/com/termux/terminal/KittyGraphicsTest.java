package com.termux.terminal;

public class KittyGraphicsTest extends TerminalTestCase {

    public void testChunkedPlacementScrollEraseAndPosition() {
        withTerminalSized(40, 10);
        enterString("abc\033_Ga=T,f=100,i=42,c=10,r=3,m=1,q=2;AAEC\033\\");
        assertTrue(mTerminal.getInlineImages().isEmpty());
        enterString("\033_Gm=0;AwQF\033\\");
        TerminalEmulator.InlineImage image = mTerminal.getInlineImages().iterator().next();
        assertEquals("AAECAwQF", image.base64);
        assertEquals(3, image.column);
        assertEquals(10, image.columns);
        assertEquals(3, image.lines);
        assertEquals(3, mTerminal.getCursorRow());

        enterString("\r\n\033_Ga=T,f=100,i=43,c=8,r=2,q=2;AAEC\033\\");
        assertEquals(2, mTerminal.getInlineImages().size());
        for (int i = 0; i < 10; i++) enterString("\r\n");
        assertEquals(0L, image.row);
        assertTrue(mTerminal.getTotalTranscriptRows() > 0);
        mTerminal.resize(40, 11, INITIAL_CELL_WIDTH_PIXELS, INITIAL_CELL_HEIGHT_PIXELS);
        assertEquals(2, mTerminal.getInlineImages().size());
        enterString("\033_Ga=d,d=i,i=42\033\\");
        assertEquals(1, mTerminal.getInlineImages().size());
        mTerminal.resize(30, 11, INITIAL_CELL_WIDTH_PIXELS, INITIAL_CELL_HEIGHT_PIXELS);
        assertTrue(mTerminal.getInlineImages().isEmpty());
    }

    public void testTransmitPlaceAndFreeById() {
        withTerminalSized(40, 10);
        enterString("\033_Ga=t,f=100,i=12,q=2,m=1;AAEC\033\\");
        enterString("\033_Gm=0;AwQF\033\\");
        assertTrue(mTerminal.getInlineImages().isEmpty());
        enterString("\033_Ga=p,i=12,r=2,c=5,q=2\033\\");
        TerminalEmulator.InlineImage image = mTerminal.getInlineImages().iterator().next();
        assertEquals("AAECAwQF", image.base64);
        assertEquals(5, image.columns);
        enterString("\033_Ga=d,d=i,i=12\033\\");
        assertTrue(mTerminal.getInlineImages().isEmpty());
        enterString("\033_Ga=p,i=12,r=2,q=2;\033\\");
        assertEquals(1, mTerminal.getInlineImages().size());
        enterString("\033_Ga=d,d=I,i=12\033\\");
        enterString("\033_Ga=p,i=12,r=2,q=2\033\\");
        assertTrue(mTerminal.getInlineImages().isEmpty());
    }

    public void testDiscardsUnsupportedAndOversizedSequences() {
        withTerminalSized(30, 8);
        enterString("\033_Ga=T,f=100,t=f,q=2;L2V0Yy9wYXNzd2Q=\033\\");
        assertTrue(mTerminal.getInlineImages().isEmpty());
        StringBuilder oversized = new StringBuilder("\033_Ga=T,f=100,q=2;");
        for (int i = 0; i < 9000; i++) oversized.append('A');
        enterString(oversized.append("\033\\ok").toString());
        assertTrue(mTerminal.getInlineImages().isEmpty());
        assertEquals("ok", mTerminal.getSelectedText(0, 0, 1, 0));
    }
}
