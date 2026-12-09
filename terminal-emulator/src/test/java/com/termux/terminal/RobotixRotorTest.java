package com.termux.terminal;

public class RobotixRotorTest extends TerminalTestCase {
    private static final String IDLE = "\033]777;robotix-idle\033\\";
    private static final String BUSY = "\033]777;robotix-busy\033\\";
    private static final String ROTOR = "\033]777;robotix-rotor;7;4;22;7\033\\";

    public void testIdleAndInputPreserveAnchoredFrame() {
        withTerminalSized(40, 14);
        for (int i = 0; i < 9; i++) enterString("frame\r\n");
        enterString(ROTOR + IDLE);
        TerminalEmulator.RobotixRotor rotor = mTerminal.getRobotixRotor();
        assertNotNull(rotor);
        assertEquals(2L, rotor.row);
        assertEquals(4, rotor.column);
        assertTrue(mTerminal.isRobotixPromptIdle());
        mTerminal.pauseRobotixRotor();
        assertFalse(mTerminal.isRobotixPromptIdle());
        assertSame(rotor, mTerminal.getRobotixRotor());
        enterString(IDLE);
        assertTrue(mTerminal.isRobotixPromptIdle());
        enterString(BUSY);
        assertFalse(mTerminal.isRobotixPromptIdle());
        enterString("\033[?1049h" + IDLE);
        assertNull(mTerminal.getRobotixRotor());
        assertFalse(mTerminal.isRobotixPromptIdle());
        enterString("\033[?1049l");
        assertSame(rotor, mTerminal.getRobotixRotor());
        enterString("\033[3;5H\033[K");
        assertNull(mTerminal.getRobotixRotor());
    }

    public void testInvalidMarkersAndColumnReflow() {
        withTerminalSized(40, 14);
        for (int i = 0; i < 9; i++) enterString("frame\r\n");
        enterString("\033]777;robotix-rotor;7;2147483647;22;7\007");
        assertNull(mTerminal.getRobotixRotor());
        enterString(ROTOR);
        assertNotNull(mTerminal.getRobotixRotor());
        mTerminal.resize(39, 14, INITIAL_CELL_WIDTH_PIXELS, INITIAL_CELL_HEIGHT_PIXELS);
        assertNull(mTerminal.getRobotixRotor());
    }
}
