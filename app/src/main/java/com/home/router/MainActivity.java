package com.home.router;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

public class MainActivity extends Activity {
    private static final String HOST = "192.168.100.1";
    private static final String HOME = "http://" + HOST + "/";
    private static final String START = "file:///android_asset/start.html";
    private static final String OFFLINE = "file:///android_asset/offline.html";
    private WebView web;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        // يعرض رسائل التأكيد التي تظهرها صفحة الراوتر
        final ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int progress) {
                bar.setProgress(progress);
                bar.setVisibility(progress < 100 ? View.VISIBLE : View.GONE);
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                // لا يخرج التطبيق عن صفحة الراوتر
                return !HOST.equals(r.getUrl().getHost());
            }

            @Override
            public void onReceivedSslError(WebView v, SslErrorHandler handler, SslError error) {
                // شهادة الراوتر غالبا ذاتية التوقيع: نسأل المستخدم، ولعنوان الراوتر فقط
                if (!HOST.equals(Uri.parse(error.getUrl()).getHost())) {
                    handler.cancel();
                    return;
                }
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage("شهادة أمان الراوتر غير موثوقة. تأكد أنك على شبكة منزلك. هل تريد المتابعة؟")
                        .setPositiveButton("متابعة", (d, w) -> handler.proceed())
                        .setNegativeButton("إلغاء", (d, w) -> handler.cancel())
                        .setOnCancelListener(d -> handler.cancel())
                        .show();
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) v.loadUrl(OFFLINE);
            }
        });
        FrameLayout root = new FrameLayout(this);
        root.addView(web);
        root.addView(bar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(root);
        web.loadUrl(START);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "الرئيسية");
        menu.add(0, 2, 1, "تحديث");
        menu.add(0, 3, 2, "معلومات الصفحة");
        menu.add(0, 4, 3, "إعدادات الواي فاي");
        menu.add(0, 5, 4, "فتح في المتصفح");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) web.loadUrl(HOME);
        else if (item.getItemId() == 2) web.reload();
        else if (item.getItemId() == 4) open(new Intent(Settings.ACTION_WIFI_SETTINGS));
        else if (item.getItemId() == 5) open(new Intent(Intent.ACTION_VIEW, Uri.parse(HOME)));
        else new AlertDialog.Builder(this)
                .setMessage(web.getUrl() + "\n" + web.getTitle())
                .setPositiveButton("تم", null)
                .show();
        return true;
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException ignored) {
            // لا يوجد تطبيق يستطيع فتح هذا الطلب
        }
    }

    @Override
    public void onBackPressed() {
        String url = web.getUrl();
        if (web.canGoBack() && (url == null || !url.startsWith("file:"))) web.goBack();
        else super.onBackPressed();
    }
}
