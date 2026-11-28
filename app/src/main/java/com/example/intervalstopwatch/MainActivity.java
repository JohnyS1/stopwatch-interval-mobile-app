package com.example.intervalstopwatch;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** The whole app: one WebView showing the bundled page. Stores nothing, uses no network. */
public class MainActivity extends Activity {
    private static final String HOME = "file:///android_asset/index.html";
    private static final int PICK_SOUND = 1;

    private WebView web;
    private ValueCallback<Uri[]> pendingPick;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Keep the screen on while the app is open, so the timer keeps running.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);                 // the stopwatch itself needs this
        s.setDomStorageEnabled(false);                // no localStorage: nothing is remembered
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);    // no cache written to disk
        s.setAllowFileAccess(false);                  // page cannot read phone files (bundled assets still load)
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setGeolocationEnabled(false);
        s.setMediaPlaybackRequiresUserGesture(false); // allow the beep to play

        // No addJavascriptInterface(): the page has no way to call into the app.
        // Remote debugging is never switched on.

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true; // block every navigation; the app only ever shows its own page
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            // Lets the "Choose mp3" button open Android's own file picker.
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (pendingPick != null) pendingPick.onReceiveValue(null);
                pendingPick = callback;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("audio/*");
                try {
                    startActivityForResult(i, PICK_SOUND);
                } catch (Exception e) {
                    pendingPick = null;
                    callback.onReceiveValue(null);
                }
                return true;
            }
        });

        setContentView(web);
        web.loadUrl(HOME);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == PICK_SOUND && pendingPick != null) {
            Uri picked = (resultCode == RESULT_OK && data != null) ? data.getData() : null;
            pendingPick.onReceiveValue(picked != null ? new Uri[]{picked} : null);
            pendingPick = null;
        }
    }

    @Override
    protected void onDestroy() {
        web.clearCache(true);
        web.clearHistory();
        web.destroy();
        super.onDestroy();
    }
}
