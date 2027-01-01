package com.techdose.router;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.webkit.HttpAuthHandler;
import android.webkit.SslErrorHandler;
import android.net.http.SslError;
import android.webkit.WebChromeClient;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Router admin page. No JavaScript bridge here on purpose. */
public class RouterActivity extends Activity {
    private WebView web;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setBuiltInZoomControls(true);
        web.getSettings().setDisplayZoomControls(false);
        web.getSettings().setUseWideViewPort(true);
        web.setWebChromeClient(new WebChromeClient()); // confirm() dialogs, e.g. before reboot
        web.setWebViewClient(new WebViewClient() {
            @Override public void onReceivedHttpAuthRequest(WebView v, HttpAuthHandler h, String host, String realm) {
                login(h);
            }
            @Override public void onReceivedSslError(WebView v, SslErrorHandler h, SslError e) {
                // Routers use self-signed certificates: let the user decide.
                new AlertDialog.Builder(RouterActivity.this)
                    .setMessage("شهادة الراوتر غير موثوقة. تكمل؟\nUntrusted router certificate. Continue?")
                    .setPositiveButton("OK", (d, w) -> h.proceed())
                    .setNegativeButton(android.R.string.cancel, (d, w) -> h.cancel())
                    .setOnCancelListener(d -> h.cancel())
                    .show();
            }
        });
        setContentView(web);
        String address = getIntent().getStringExtra("ip");
        web.loadUrl(address.contains("://") ? address : "http://" + address);
    }

    private void login(HttpAuthHandler h) {
        EditText user = new EditText(this), pass = new EditText(this);
        user.setHint("Username");
        pass.setHint("Password");
        pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(user);
        box.addView(pass);
        new AlertDialog.Builder(this).setView(box)
            .setPositiveButton("OK", (d, w) -> h.proceed(user.getText().toString(), pass.getText().toString()))
            .setNegativeButton(android.R.string.cancel, (d, w) -> h.cancel())
            .setOnCancelListener(d -> h.cancel())
            .show();
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
