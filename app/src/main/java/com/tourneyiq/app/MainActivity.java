package com.tourneyiq.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.ValueCallback;
import android.widget.Toast;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final String ORIGIN = "https://appassets.androidplatform.net";
    private static final int FILE_PICKER = 101;
    private static final int FILE_EXPORT = 102;
    private WebView webView;
    private ValueCallback<Uri[]> fileSelectionCallback;
    private String pendingExport;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        webView = new WebView(this);
        webView.setBackgroundColor(0xff05060a);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true); // Persistent localStorage and IndexedDB
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true); // Android document picker
        settings.setDatabaseEnabled(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        webView.addJavascriptInterface(new NativeBridge(), "TourneyIQAndroid");
        webView.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("https".equals(uri.getScheme()) && "appassets.androidplatform.net".equals(uri.getHost())
                        && "/assets/app.html".equals(uri.getPath())) {
                    try {
                        InputStream in = getAssets().open("app.html");
                        return new WebResourceResponse("text/html", "UTF-8", in);
                    } catch (Exception ignored) { }
                }
                return super.shouldInterceptRequest(view, request);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !ORIGIN.equals(request.getUrl().getScheme() + "://" + request.getUrl().getAuthority());
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (!url.startsWith(ORIGIN + "/assets/app.html")) return;
                // Keep app.html byte-for-byte unchanged. Bridge its existing JSON export to
                // Android's file saver, since WebView cannot download blob: URLs directly.
                view.evaluateJavascript("(function(){if(window.__tiqAndroidSaveHook)return;window.__tiqAndroidSaveHook=true;var click0=HTMLAnchorElement.prototype.click;HTMLAnchorElement.prototype.click=function(){if(this.href&&this.href.startsWith('blob:')){fetch(this.href).then(function(r){return r.text()}).then(function(t){TourneyIQAndroid.saveJson(t)}).catch(function(){TourneyIQAndroid.exportError()});return;}return click0.apply(this,arguments)}})()", null);
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb,
                    FileChooserParams params) {
                if (fileSelectionCallback != null) fileSelectionCallback.onReceiveValue(null);
                fileSelectionCallback = cb;
                try {
                    Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    pick.addCategory(Intent.CATEGORY_OPENABLE);
                    pick.setType("application/json");
                    pick.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain", "application/octet-stream"});
                    startActivityForResult(pick, FILE_PICKER);
                    return true;
                } catch (Exception ex) {
                    fileSelectionCallback = null;
                    return false;
                }
            }
        });
        webView.loadUrl(ORIGIN + "/assets/app.html");
    }

    private class NativeBridge {
        @JavascriptInterface public void saveJson(String json) {
            runOnUiThread(() -> {
                if (json == null || json.isEmpty()) return;
                pendingExport = json;
                try {
                    Intent save = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    save.addCategory(Intent.CATEGORY_OPENABLE);
                    save.setType("application/json");
                    save.putExtra(Intent.EXTRA_TITLE, "tourneyiq.json");
                    startActivityForResult(save, FILE_EXPORT);
                } catch (Exception ex) { pendingExport = null; toast("Unable to open Save As"); }
            });
        }
        @JavascriptInterface public void exportError() {
            runOnUiThread(() -> toast("Couldn't prepare export"));
        }
    }
    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == FILE_PICKER) {
            if (fileSelectionCallback != null) {
                Uri[] resultUris = result == RESULT_OK && data != null && data.getData() != null
                        ? new Uri[]{data.getData()} : null;
                fileSelectionCallback.onReceiveValue(resultUris);
                fileSelectionCallback = null;
            }
        } else if (request == FILE_EXPORT) {
            if (result == RESULT_OK && data != null && data.getData() != null && pendingExport != null) {
                try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                    if (out == null) throw new IllegalStateException("No output stream");
                    out.write(pendingExport.getBytes(StandardCharsets.UTF_8));
                    toast("Backup saved");
                } catch (Exception ex) { toast("Could not save backup"); }
            }
            pendingExport = null;
        }
    }
    @Override public void onBackPressed() {
        if (webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (webView != null) webView.destroy();
        super.onDestroy();
    }
}
