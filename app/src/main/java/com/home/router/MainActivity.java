package com.home.router;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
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
import org.json.JSONTokener;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class MainActivity extends Activity {
    private static final String HOST = "192.168.100.1";
    private static final String HOME = "http://" + HOST + "/";
    private static final String START = "file:///android_asset/start.html";
    private static final String OFFLINE = "file:///android_asset/offline.html";
    private WebView web;

    // اسم الزر ثم معرّفات عناصر القائمة في صفحة الراوتر بالترتيب
    private static final String[][] SHORTCUTS = {
            {"الرئيسية", "MainPage"},
            {"واي فاي 2.4", "addconfig", "wlanconfig", "wlan2basic"},
            {"واي فاي 5", "addconfig", "wlanconfig", "wlan5basic"},
            {"حظر جهاز", "addconfig", "securityconfig", "wlanmacfilter"},
            {"رقابة أبوية", "addconfig", "securityconfig", "parentalctrl"},
            {"إدارة الجهاز", "addconfig", "maintaininfo", "fireware"},
            {"معلومات", "Systeminfo", "deviceinfo"},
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
        for (int i = 0; i < SHORTCUTS.length; i++) {
            final String[] shortcut = SHORTCUTS[i];
            TextView button = new TextView(this);
            button.setText(shortcut[0]);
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
        setContentView(screen);
        web.loadUrl(START);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "الرئيسية");
        menu.add(0, 2, 1, "تحديث");
        menu.add(0, 3, 2, "معلومات الصفحة");
        menu.add(0, 4, 3, "إعدادات الواي فاي");
        menu.add(0, 6, 4, "نسخ هيكل الصفحة");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) web.loadUrl(HOME);
        else if (item.getItemId() == 2) web.reload();
        else if (item.getItemId() == 4) open(new Intent(Settings.ACTION_WIFI_SETTINGS));
        else if (item.getItemId() == 6) copyStructure();
        else new AlertDialog.Builder(this)
                .setMessage(web.getUrl() + "\n" + web.getTitle())
                .setPositiveButton("تم", null)
                .show();
        return true;
    }

    private void openPage(String[] shortcut) {
        String url = web.getUrl();
        if (url == null || !HOST.equals(Uri.parse(url).getHost())) {
            web.loadUrl(HOME);
            Toast.makeText(this, "سجل الدخول ثم اضغط الزر مرة أخرى", Toast.LENGTH_LONG).show();
            return;
        }
        JSONArray ids = new JSONArray();
        for (int i = 1; i < shortcut.length; i++) ids.put(shortcut[i]);
        String js = readAsset("nav.js");
        if (js == null) return;
        web.evaluateJavascript(js.trim() + "(" + ids + ")", result -> {
            if (!"true".equals(result))
                Toast.makeText(this, "سجل الدخول إلى الراوتر أولا", Toast.LENGTH_LONG).show();
        });
    }

    private String readAsset(String name) {
        try (InputStream in = getAssets().open(name)) {
            return new Scanner(in, StandardCharsets.UTF_8.name()).useDelimiter("\\A").next();
        } catch (Exception e) {
            return null;
        }
    }

    private void copyStructure() {
        String url = web.getUrl();
        if (url == null || !HOST.equals(Uri.parse(url).getHost())) {
            Toast.makeText(this, "افتح صفحة الراوتر أولا", Toast.LENGTH_LONG).show();
            return;
        }
        try (InputStream in = getAssets().open("inspect.js")) {
            String js = new Scanner(in, StandardCharsets.UTF_8.name()).useDelimiter("\\A").next();
            web.evaluateJavascript(js, result -> {
                try {
                    String text = String.valueOf(new JSONTokener(result).nextValue());
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(ClipData.newPlainText("router", text));
                    Toast.makeText(this, "تم النسخ. الصقه في المحادثة", Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(this, "تعذر النسخ", Toast.LENGTH_LONG).show();
                }
            });
        } catch (Exception e) {
            Toast.makeText(this, "تعذر النسخ", Toast.LENGTH_LONG).show();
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
        String url = web.getUrl();
        if (web.canGoBack() && (url == null || !url.startsWith("file:"))) web.goBack();
        else super.onBackPressed();
    }
}
