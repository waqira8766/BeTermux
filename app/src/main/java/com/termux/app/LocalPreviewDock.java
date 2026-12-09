package com.termux.app;

import android.annotation.SuppressLint;
import android.content.Context;
import android.net.Uri;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.termux.R;

/** Lightweight loopback preview; the full Dev Browser owns inspection and browsing tools. */
final class LocalPreviewDock extends LinearLayout {
    private final WebView preview;
    private final TextView status;
    private final int port;

    @SuppressLint("SetJavaScriptEnabled")
    LocalPreviewDock(Context context, int port, Runnable onOpenDevTools, Runnable onClose) {
        super(context);
        this.port = port;
        setOrientation(VERTICAL);
        LinearLayout controls = new LinearLayout(context);
        controls.setOrientation(HORIZONTAL);
        TextView title = new TextView(context);
        title.setText(":" + port);
        title.setGravity(android.view.Gravity.CENTER_VERTICAL);
        controls.addView(title, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
        addView(controls, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        status = new TextView(context);
        status.setVisibility(GONE);
        addView(status);
        preview = new WebView(context);
        addView(preview, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        preview.getSettings().setJavaScriptEnabled(true);
        preview.getSettings().setDomStorageEnabled(true);
        preview.getSettings().setAllowFileAccess(false);
        preview.getSettings().setAllowContentAccess(false);
        preview.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        preview.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !allowsPage(request.getUrl(), port);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !allowsPage(Uri.parse(url), port);
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                status.setVisibility(GONE);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, android.webkit.WebResourceError error) {
                if (request.isForMainFrame()) showUnavailable();
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                showUnavailable();
            }
        });
        addAction(controls, R.string.preview_reload, preview::reload);
        addAction(controls, R.string.preview_devtools, onOpenDevTools);
        addAction(controls, R.string.preview_close, onClose);
        preview.loadUrl("http://127.0.0.1:" + port);
    }

    private void addAction(LinearLayout row, int label, Runnable action) {
        Button button = new Button(getContext(), null, android.R.attr.borderlessButtonStyle);
        button.setText(label);
        button.setAllCaps(false);
        button.setOnClickListener(view -> action.run());
        row.addView(button);
    }

    private void showUnavailable() {
        status.setText(getContext().getString(R.string.preview_unavailable, port));
        status.setVisibility(VISIBLE);
    }

    static boolean allowsPage(Uri uri, int port) {
        return "http".equals(uri.getScheme()) && "127.0.0.1".equals(uri.getHost())
            && uri.getPort() == port && uri.getUserInfo() == null;
    }

    void setPreviewVisible(boolean visible) {
        if (visible) preview.onResume();
        else preview.onPause();
    }

    void dispose() {
        preview.stopLoading();
        removeView(preview);
        preview.destroy();
    }
}
