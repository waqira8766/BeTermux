package com.termux.app.terminal.io;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import androidx.annotation.Nullable;

import com.termux.R;
import com.termux.app.TermuxActivity;
import com.termux.shared.termux.extrakeys.ExtraKeysView;
import com.termux.terminal.TerminalSession;

public class TerminalToolbarViewPager {

    @Nullable
    public static View inputTarget(@Nullable ViewPager pager, @Nullable View terminal, boolean terminalVisible) {
        if (!terminalVisible) return null;
        if (isTextPageActive(pager)) return pager.findViewById(R.id.terminal_toolbar_text_input);
        return terminal;
    }

    public static boolean isTextPageActive(@Nullable ViewPager pager) {
        return pager != null && pager.getVisibility() == View.VISIBLE && pager.getCurrentItem() == 1;
    }

    public static void updateInputFocus(@Nullable ViewPager pager, @Nullable View terminal,
                                        @Nullable View companion, boolean terminalVisible) {
        boolean allowTerminalFocus = terminalVisible && !isTextPageActive(pager);
        setPaneFocusable(terminal, allowTerminalFocus);
        setPaneFocusable(companion, allowTerminalFocus);
        View target = inputTarget(pager, terminal, terminalVisible);
        if (target != null && !target.hasFocus()) target.requestFocus();
    }

    private static void setPaneFocusable(@Nullable View pane, boolean focusable) {
        if (pane == null || pane.isFocusable() == focusable) return;
        if (focusable) pane.setFocusableInTouchMode(true);
        else pane.setFocusable(false);
    }

    public static class PageAdapter extends PagerAdapter {

        final TermuxActivity mActivity;
        String mSavedTextInput;

        public PageAdapter(TermuxActivity activity, String savedTextInput) {
            this.mActivity = activity;
            this.mSavedTextInput = savedTextInput;
        }

        @Override
        public int getCount() {
            return 2;
        }

        @Override
        public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
            return view == object;
        }

        @NonNull
        @Override
        public Object instantiateItem(@NonNull ViewGroup collection, int position) {
            LayoutInflater inflater = LayoutInflater.from(mActivity);
            View layout;
            if (position == 0) {
                layout = inflater.inflate(R.layout.view_terminal_toolbar_extra_keys, collection, false);
                ExtraKeysView extraKeysView = layout.findViewById(R.id.terminal_toolbar_extra_keys);
                extraKeysView.setExtraKeysViewClient(mActivity.getTermuxTerminalExtraKeys());
                extraKeysView.setButtonTextAllCaps(mActivity.getProperties().shouldExtraKeysTextBeAllCaps());
                mActivity.setExtraKeysView(extraKeysView);
                extraKeysView.reload(mActivity.getTermuxTerminalExtraKeys().getExtraKeysInfo(),
                    mActivity.getTerminalToolbarDefaultHeight());

                View attachFilesButton = layout.findViewById(R.id.btn_extra_keys_upload_image);
                if (attachFilesButton != null) {
                    attachFilesButton.setOnClickListener(v -> mActivity.showAttachments());
                }

                // apply extra keys fix if enabled in prefs
                if (mActivity.getProperties().isUsingFullScreen() && mActivity.getProperties().isUsingFullScreenWorkAround()) {
                    FullScreenWorkAround.apply(mActivity);
                }

            } else {
                layout = inflater.inflate(R.layout.view_terminal_toolbar_text_input, collection, false);
                final EditText editText = layout.findViewById(R.id.terminal_toolbar_text_input);

                if (mSavedTextInput != null) {
                    editText.setText(mSavedTextInput);
                    mSavedTextInput = null;
                }

                editText.setOnEditorActionListener((v, actionId, event) -> {
                    TerminalSession session = mActivity.getCurrentSession();
                    if (session != null) {
                        if (session.isRunning()) {
                            String textToSend = editText.getText().toString();
                            if (textToSend.length() == 0) textToSend = "\r";
                            session.write(textToSend);
                        } else {
                            mActivity.getTermuxTerminalSessionClient().removeFinishedSession(session);
                        }
                        editText.setText("");
                    }
                    return true;
                });
            }
            collection.addView(layout);
            if (position == 1 && isTextPageActive((ViewPager) collection)) {
                mActivity.updateTerminalInputFocus();
            }
            return layout;
        }

        @Override
        public void destroyItem(@NonNull ViewGroup collection, int position, @NonNull Object view) {
            collection.removeView((View) view);
        }

    }



    public static class OnPageChangeListener extends ViewPager.SimpleOnPageChangeListener {

        final TermuxActivity mActivity;

        public OnPageChangeListener(TermuxActivity activity) {
            this.mActivity = activity;
        }

        @Override
        public void onPageSelected(int position) {
            mActivity.updateTerminalInputFocus();
        }

    }

}
