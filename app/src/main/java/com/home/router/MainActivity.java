package com.home.router;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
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
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class MainActivity extends Activity {
    private static final String HOST = "192.168.100.1";
    private static final String HOME = "http://" + HOST + "/";
    private static final String START = "file:///android_asset/start.html";
    private static final String OFFLINE = "file:///android_asset/offline.html";
    private WebView web;
    private WebView dashboard;
    private String[] pending;

    // مفتاح الصفحة، اسم الزر، ثم معرّفات عناصر القائمة في صفحة الراوتر
    private static final String[][] SHORTCUTS = {
            {"home", "الرئيسية"},
            {"wifi24", "واي فاي 2.4", "addconfig", "wlanconfig", "wlan2basic"},
            {"wifi5", "واي فاي 5", "addconfig", "wlanconfig", "wlan5basic"},
            {"block", "حظر جهاز", "addconfig", "securityconfig", "wlanmacfilter"},
            {"parental", "رقابة أبوية", "addconfig", "securityconfig", "parentalctrl"},
            {"manage", "إدارة الجهاز", "addconfig", "maintaininfo", "fireware"},
            {"info", "معلومات", "Systeminfo", "deviceinfo"},
            {"line", "الخط", "Systeminfo", "waninfo"},
            {"devices", "الأجهزة", "MainPage"},
            {"dns", "DNS", "addconfig", "application", "dnsconfiguration"},
            {"login", "دخول"},
    };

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
        // يمنع تداخل النص عند تكبير خط الهاتف
        s.setTextZoom(100);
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
            public void onPageFinished(WebView v, String url) {
                // بعد تسجيل الدخول نفتح الصفحة التي طلبها المستخدم
                if (pending != null && url.contains("/index.asp")) {
                    final String[] wanted = pending;
                    pending = null;
                    v.postDelayed(() -> openPage(wanted), 1500);
                }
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
        LinearLayout buttons = new LinearLayout(this);
        final int[] icons = {R.drawable.ic_home, R.drawable.ic_wifi, R.drawable.ic_wifi5, R.drawable.ic_block,
                R.drawable.ic_shield, R.drawable.ic_manage, R.drawable.ic_info};
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < icons.length; i++) {
            final String[] shortcut = SHORTCUTS[i];
            TextView button = new TextView(this);
            button.setText(shortcut[1]);
            button.setTextSize(12);
            button.setTextColor(0xFFEEF3FF);
            button.setGravity(Gravity.CENTER);
            button.setMinWidth((int) (80 * dp));
            button.setPadding((int) (8 * dp), (int) (10 * dp), (int) (8 * dp), (int) (8 * dp));
            button.setCompoundDrawablePadding((int) (4 * dp));
            button.setCompoundDrawablesWithIntrinsicBounds(0, icons[i], 0, 0);
            TypedValue ripple = new TypedValue();
            getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
            button.setBackgroundResource(ripple.resourceId);
            button.setOnClickListener(v -> openPage(shortcut));
            buttons.addView(button);
        }
        HorizontalScrollView strip = new HorizontalScrollView(this);
        strip.addView(buttons);
        strip.setBackgroundColor(0xFF0D1526);
        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.addView(root, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        screen.addView(strip);
        dashboard = new WebView(this);
        dashboard.getSettings().setTextZoom(100);
        // للملف المحلي فقط: لعرض الأرقام المقروءة من الراوتر
        dashboard.getSettings().setJavaScriptEnabled(true);
        dashboard.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String key = r.getUrl().getLastPathSegment();
                for (String[] shortcut : SHORTCUTS)
                    if (shortcut[0].equals(key)) openPage(shortcut);
                return true;
            }
        });
        dashboard.loadUrl(START);
        FrameLayout frame = new FrameLayout(this);
        frame.addView(screen);
        frame.addView(dashboard);
        setContentView(frame);
        web.loadUrl(HOME);
        dashboard.post(refreshStats);
    }

    private final Runnable refreshStats = new Runnable() {
        @Override
        public void run() {
            String url = web.getUrl();
            if (dashboard.getVisibility() == View.VISIBLE && url != null
                    && HOST.equals(Uri.parse(url).getHost())) {
                String js = readAsset("stats.js");
                if (js != null) web.evaluateJavascript(js, result -> {
                    if (result.startsWith("{")) dashboard.evaluateJavascript("setStats(" + result + ")", null);
                });
            }
            dashboard.postDelayed(this, 3000);
        }
    };

    @Override
    protected void onDestroy() {
        dashboard.removeCallbacks(refreshStats);
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "الرئيسية");
        menu.add(0, 2, 1, "تحديث");
        menu.add(0, 4, 2, "إعدادات الواي فاي");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) dashboard.setVisibility(View.VISIBLE);
        else if (item.getItemId() == 2) web.reload();
        else open(new Intent(Settings.ACTION_WIFI_SETTINGS));
        return true;
    }

    private void openPage(String[] shortcut) {
        if (shortcut[0].equals("home")) {
            dashboard.setVisibility(View.VISIBLE);
            return;
        }
        String url = web.getUrl();
        if (shortcut[0].equals("login")) {
            if (url != null && url.contains("/index.asp")) {
                // مسجل بالفعل: نعود للصفحة الرئيسية للراوتر
                dashboard.setVisibility(View.GONE);
                web.evaluateJavascript(readAsset("nav.js").trim() + "([\"MainPage\"])", null);
            } else {
                dashboard.setVisibility(View.GONE);
                web.loadUrl(HOME);
            }
            return;
        }
        dashboard.setVisibility(View.GONE);
        if (url == null || !HOST.equals(Uri.parse(url).getHost())) {
            pending = shortcut;
            web.loadUrl(HOME);
            return;
        }
        JSONArray ids = new JSONArray();
        for (int i = 2; i < shortcut.length; i++) ids.put(shortcut[i]);
        String js = readAsset("nav.js");
        if (js == null) return;
        web.evaluateJavascript(js.trim() + "(" + ids + ")", result -> {
            if (!"true".equals(result)) {
                pending = shortcut;
                Toast.makeText(this, "سجل الدخول وسنفتح الصفحة", Toast.LENGTH_LONG).show();
            }
        });
    }

    private String readAsset(String name) {
        try (InputStream in = getAssets().open(name)) {
            return new Scanner(in, StandardCharsets.UTF_8.name()).useDelimiter("\\A").next();
        } catch (Exception e) {
            return null;
        }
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
        if (dashboard.getVisibility() == View.VISIBLE) super.onBackPressed();
        else dashboard.setVisibility(View.VISIBLE);
    }
}
