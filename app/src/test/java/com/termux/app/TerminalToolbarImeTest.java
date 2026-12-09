package com.termux.app;

import android.app.Activity;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.termux.R;
import com.termux.app.terminal.io.TerminalToolbarViewPager;
import com.termux.shared.termux.terminal.TermuxTerminalSessionClientBase;
import com.termux.terminal.TerminalEmulator;
import com.termux.terminal.TerminalSession;
import com.termux.view.TerminalView;
import com.termux.view.TerminalViewClient;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class TerminalToolbarImeTest {

    @Test
    public void textEditorKeepsFocusAndComposingTextAcrossOutputAndFocusRestoration() {
        try (var controller = Robolectric.buildActivity(Activity.class).setup()) {
            Activity activity = controller.get();
            LinearLayout root = new LinearLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            TerminalView terminal = new TerminalView(activity, null);
            TerminalView companion = new TerminalView(activity, null);
            ViewPager pager = new ViewPager(activity);
            root.addView(terminal);
            root.addView(companion);
            root.addView(pager);
            activity.setContentView(root);
            EditText editor = (EditText) LayoutInflater.from(activity)
                .inflate(R.layout.view_terminal_toolbar_text_input, pager, false);
            pager.setAdapter(new PagerAdapter() {
                @Override public int getCount() { return 2; }
                @Override public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
                    return view == object;
                }
                @NonNull @Override public Object instantiateItem(@NonNull ViewGroup host, int position) {
                    View page = position == 1 ? editor : new View(activity);
                    host.addView(page);
                    return page;
                }
            });
            pager.measure(View.MeasureSpec.makeMeasureSpec(480, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(48, View.MeasureSpec.EXACTLY));
            pager.layout(0, 0, 480, 48);

            terminal.setTerminalViewClient((TerminalViewClient) Proxy.newProxyInstance(
                TerminalViewClient.class.getClassLoader(), new Class<?>[]{TerminalViewClient.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "isTerminalViewSelected":
                        case "canCreateTerminalInputConnection":
                            return TerminalToolbarViewPager.inputTarget(pager, terminal, true) == terminal;
                        default:
                            if (method.getReturnType() == boolean.class) return false;
                            return null;
                    }
                }));

            TerminalToolbarViewPager.updateInputFocus(pager, terminal, companion, true);
            assertTrue(terminal.hasFocus());

            pager.setCurrentItem(1, false);
            TerminalToolbarViewPager.updateInputFocus(pager, terminal, companion, true);
            assertSame(editor, TerminalToolbarViewPager.inputTarget(pager, terminal, true));
            assertTrue(editor.hasFocus());
            assertFalse(terminal.requestFocus());
            assertFalse(companion.requestFocus());
            assertFalse(terminal.onCheckIsTextEditor());
            assertNull(terminal.onCreateInputConnection(new EditorInfo()));

            EditorInfo textInfo = new EditorInfo();
            InputConnection connection = editor.onCreateInputConnection(textInfo);
            assertNotNull(connection);
            assertEquals(InputType.TYPE_CLASS_TEXT, textInfo.inputType & InputType.TYPE_MASK_CLASS);
            assertEquals(InputType.TYPE_TEXT_FLAG_AUTO_CORRECT, textInfo.inputType & InputType.TYPE_TEXT_FLAG_AUTO_CORRECT);
            assertEquals(0, textInfo.inputType & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            assertEquals(EditorInfo.IME_ACTION_SEND, textInfo.imeOptions & EditorInfo.IME_MASK_ACTION);
            assertTrue(connection.setComposingText("draft", 1));

            TermuxTerminalSessionClientBase client = new TermuxTerminalSessionClientBase();
            TerminalSession session = new TerminalSession("/bin/sh", "/", new String[0], new String[0], 200, client);
            terminal.mEmulator = new TerminalEmulator(session, 40, 10, 12, 24, 200, client);
            for (String chunk : new String[]{"streamed ", "terminal ", "output\r\n"}) {
                byte[] bytes = chunk.getBytes(StandardCharsets.UTF_8);
                terminal.mEmulator.append(bytes, bytes.length);
                terminal.onScreenUpdated();
                TerminalToolbarViewPager.updateInputFocus(pager, terminal, companion, true);
            }
            assertTrue(editor.hasFocus());
            assertEquals("draft", editor.getText().toString());
            assertTrue(connection.commitText("draft 🙂", 1));
            assertEquals("draft 🙂", editor.getText().toString());

            pager.setCurrentItem(0, false);
            TerminalToolbarViewPager.updateInputFocus(pager, terminal, companion, true);
            assertTrue(terminal.hasFocus());
            assertTrue(terminal.onCheckIsTextEditor());
            EditorInfo rawInfo = new EditorInfo();
            assertNotNull(terminal.onCreateInputConnection(rawInfo));
            assertEquals(InputType.TYPE_NULL, rawInfo.inputType);

            pager.setCurrentItem(1, false);
            pager.setVisibility(View.GONE);
            TerminalToolbarViewPager.updateInputFocus(pager, terminal, companion, true);
            assertTrue(terminal.hasFocus());
            assertSame(terminal, TerminalToolbarViewPager.inputTarget(pager, terminal, true));
            assertNull(TerminalToolbarViewPager.inputTarget(pager, terminal, false));
        }
    }
}
