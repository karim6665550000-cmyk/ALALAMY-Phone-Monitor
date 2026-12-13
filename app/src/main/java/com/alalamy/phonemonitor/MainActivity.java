package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;

public class MainActivity extends Activity {
    private LinearLayout content;
    private int navy = Color.rgb(13, 27, 50);
    private int blue = Color.rgb(27, 105, 210);
    private int ink = Color.rgb(30, 42, 58);
    private int muted = Color.rgb(105, 119, 138);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
        buildScreen();
        refresh();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(22), dp(20), dp(28));
        page.setBackgroundColor(Color.rgb(244, 247, 251));
        scroll.addView(page);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(22), dp(20), dp(22));
        header.setBackground(round(navy, 22));
        TextView brand = text("العالمي", 30, Color.WHITE, true);
        brand.setGravity(Gravity.RIGHT);
        TextView subtitle = text("مراقبة حالة الهاتف", 14, Color.rgb(198, 215, 238), false);
        subtitle.setGravity(Gravity.RIGHT);
        header.addView(brand);
        header.addView(subtitle);
        page.addView(header, matchWrap());

        TextView section = text("نظرة عامة على الجهاز", 19, ink, true);
        section.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams sp = matchWrap();
        sp.topMargin = dp(24); sp.bottomMargin = dp(12);
        page.addView(section, sp);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        page.addView(content, matchWrap());

        Button refresh = new Button(this);
        refresh.setText("تحديث البيانات");
        refresh.setTextColor(Color.WHITE);
        refresh.setAllCaps(false);
        refresh.setBackground(round(blue, 14));
        refresh.setOnClickListener(v -> refresh());
        LinearLayout.LayoutParams bp = matchWrap();
        bp.topMargin = dp(18);
        page.addView(refresh, bp);

        Button usage = new Button(this);
        usage.setText("إعدادات الوصول إلى استخدام التطبيقات");
        usage.setAllCaps(false);
        usage.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        LinearLayout.LayoutParams up = matchWrap();
        up.topMargin = dp(8);
        page.addView(usage, up);

        TextView foot = text("العالمي • إصدار 1.0.0", 12, muted, false);
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = matchWrap();
        fp.topMargin = dp(20);
        page.addView(foot, fp);
        setContentView(scroll);
    }

    private void refresh() {
        if (content == null) return;
        content.removeAllViews();
        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery == null ? 100 : battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int percent = (level >= 0 && scale > 0) ? Math.round(level * 100f / scale) : -1;
        String batteryText = percent >= 0 ? percent + "%" : "غير متاح";

        ActivityManager am = (ActivityManager)getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        String ram = String.format(Locale.getDefault(), "%.1f / %.1f GB مستخدم",
                (mi.totalMem - mi.availMem) / 1073741824.0, mi.totalMem / 1073741824.0);

        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        long total = fs.getTotalBytes(), free = fs.getAvailableBytes();
        String storage = String.format(Locale.getDefault(), "%.1f GB متاح من %.1f GB",
                free / 1073741824.0, total / 1073741824.0);

        ConnectivityManager cm = (ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo ni = cm == null ? null : cm.getActiveNetworkInfo();
        String network = ni != null && ni.isConnected() ? "متصل بالإنترنت" : "غير متصل";

        addCard("البطارية", batteryText, "مستوى الشحن الحالي");
        addCard("الذاكرة العشوائية RAM", ram, mi.lowMemory ? "الذاكرة المتاحة منخفضة" : "حالة الذاكرة طبيعية");
        addCard("مساحة التخزين", storage, "المساحة المتاحة على الجهاز");
        addCard("الاتصال", network, "حالة اتصال الشبكة");
        addCard("الجهاز", Build.MANUFACTURER + " " + Build.MODEL, "Android " + Build.VERSION.RELEASE + " • API " + Build.VERSION.SDK_INT);
    }

    private void addCard(String title, String value, String detail) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(round(Color.WHITE, 18));
        TextView t = text(title, 14, muted, true); t.setGravity(Gravity.RIGHT);
        TextView v = text(value, 18, ink, true); v.setGravity(Gravity.RIGHT);
        TextView d = text(detail, 12, muted, false); d.setGravity(Gravity.RIGHT);
        card.addView(t); card.addView(v);
        LinearLayout.LayoutParams dpv = matchWrap(); dpv.topMargin = dp(5);
        card.addView(d, dpv);
        LinearLayout.LayoutParams cp = matchWrap(); cp.bottomMargin = dp(11);
        content.addView(card, cp);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value); v.setTextSize(size); v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return v;
    }
    private android.graphics.drawable.GradientDrawable round(int color, int radius) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }
}
