package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.DhcpInfo;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WifiMonitorPage {
    private final Activity activity;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private String gatewayAddress;
    private TextView detailsView;
    private TextView statusView;
    private TextView latencyView;
    private AlertDialog dialog;

    public WifiMonitorPage(Activity activity) { this.activity = activity; }

    public void show() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(16), dp(18), dp(14));
        root.setBackgroundColor(Color.rgb(10, 18, 30));

        root.addView(text("مراقبة شبكة Wi-Fi", 21, Color.WHITE, true), match());

        statusView = text("", 14, Color.rgb(0, 220, 185), true);
        statusView.setPadding(dp(12), dp(12), dp(12), dp(12));
        statusView.setBackground(panel());
        LinearLayout.LayoutParams sp = match(); sp.topMargin = dp(12);
        root.addView(statusView, sp);

        detailsView = text("", 15, Color.rgb(235, 242, 250), false);
        detailsView.setPadding(dp(14), dp(14), dp(14), dp(14));
        detailsView.setBackground(panel());
        LinearLayout.LayoutParams dp = match(); dp.topMargin = dp(10);
        root.addView(detailsView, dp);

        latencyView = text("اختبار الاستجابة: لم يتم القياس بعد", 14, Color.rgb(0, 220, 185), true);
        latencyView.setPadding(dp(12), dp(12), dp(12), dp(12));
        latencyView.setBackground(panel());
        LinearLayout.LayoutParams lp = match(); lp.topMargin = dp(10);
        root.addView(latencyView, lp);

        TextView note = text("الأجهزة المتصلة بالشبكة\nافتح قائمة Connected Devices أو DHCP Clients من لوحة الراوتر. أندرويد لا يتيح قراءة قائمة عملاء الراوتر بشكل موحد.", 13, Color.rgb(170, 185, 205), false);
        note.setPadding(dp(12), dp(12), dp(12), dp(12));
        note.setBackground(panel());
        LinearLayout.LayoutParams np = match(); np.topMargin = dp(10);
        root.addView(note, np);

        Button refresh = button("تحديث بيانات الشبكة");
        refresh.setOnClickListener(v -> updateData());
        root.addView(refresh, buttonParams());

        Button test = button("اختبار استجابة الإنترنت");
        test.setOnClickListener(v -> testLatency());
        root.addView(test, buttonParams());

        Button router = button("فتح لوحة الراوتر والأجهزة المتصلة");
        router.setOnClickListener(v -> openRouter());
        root.addView(router, buttonParams());

        Button copy = button("نسخ تقرير الشبكة");
        copy.setOnClickListener(v -> copyReport());
        root.addView(copy, buttonParams());

        Button settings = button("إعدادات Wi-Fi");
        settings.setOnClickListener(v -> {
            try { activity.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
            catch (Exception ignored) { Toast.makeText(activity, "إعدادات Wi-Fi غير متاحة", Toast.LENGTH_SHORT).show(); }
        });
        root.addView(settings, buttonParams());

        ScrollView scroll = new ScrollView(activity);
        scroll.addView(root);
        dialog = new AlertDialog.Builder(activity).setView(scroll).setNegativeButton("إغلاق", null).create();
        dialog.setOnDismissListener(d -> worker.shutdownNow());
        updateData();
        dialog.show();
    }

    private void updateData() {
        NetworkSnapshot s = readNetwork();
        statusView.setText(s.connected ? "● متصل بشبكة Wi-Fi" : "● غير متصل بشبكة Wi-Fi");
        detailsView.setText(s.details);
        gatewayAddress = s.gateway;
    }

    private NetworkSnapshot readNetwork() {
        NetworkSnapshot r = new NetworkSnapshot();
        ConnectivityManager cm = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network active = cm == null ? null : cm.getActiveNetwork();
        NetworkCapabilities caps = active == null || cm == null ? null : cm.getNetworkCapabilities(active);
        if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            r.details = "اتصل بشبكة Wi-Fi لعرض تفاصيل الاتصال.\nلن يتم فحص شبكات أو أجهزة خارج شبكتك.";
            return r;
        }
        r.connected = true;
        boolean validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        boolean internet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        String ssid = "غير متاح بسبب قيود الخصوصية", ip = "غير متاح", gateway = "غير متاح";
        String speed = "غير متاح", signal = "غير متاح", quality = "غير معروفة", band = "غير متاح";
        try {
            WifiInfo info = null;
            if (Build.VERSION.SDK_INT >= 29 && caps.getTransportInfo() instanceof WifiInfo)
                info = (WifiInfo) caps.getTransportInfo();
            if (info == null) {
                WifiManager wm = (WifiManager) activity.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                if (wm != null) info = wm.getConnectionInfo();
            }
            if (info != null) {
                String raw = info.getSSID();
                if (!TextUtils.isEmpty(raw) && !"<unknown ssid>".equalsIgnoreCase(raw)) ssid = raw.replace("\"", "");
                if (info.getLinkSpeed() > 0) speed = info.getLinkSpeed() + " Mbps";
                int dbm = info.getRssi();
                if (dbm != Integer.MIN_VALUE) { signal = dbm + " dBm"; quality = signalQuality(dbm); }
                int mhz = info.getFrequency();
                if (mhz > 0) band = mhz + " MHz (" + (mhz >= 5925 ? "6 GHz تقريباً" : mhz >= 4900 ? "5 GHz تقريباً" : "2.4 GHz تقريباً") + ")";
            }
        } catch (SecurityException ignored) { ssid = "محجوب بإعدادات خصوصية أندرويد"; }
        catch (Exception ignored) { }

        try {
            WifiManager wm = (WifiManager) activity.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            DhcpInfo dhcp = wm == null ? null : wm.getDhcpInfo();
            if (dhcp != null) {
                if (dhcp.ipAddress != 0) ip = ipv4(dhcp.ipAddress);
                if (dhcp.gateway != 0) gateway = ipv4(dhcp.gateway);
            }
        } catch (Exception ignored) { }
        if ("غير متاح".equals(gateway) && cm != null && active != null) {
            try {
                LinkProperties links = cm.getLinkProperties(active);
                if (links != null) for (RouteInfo route : links.getRoutes()) {
                    if (route.isDefaultRoute() && route.getGateway() != null) { gateway = route.getGateway().getHostAddress(); break; }
                }
            } catch (Exception ignored) { }
        }
        r.gateway = "غير متاح".equals(gateway) ? null : gateway;
        r.details = "حالة الإنترنت: " + (validated ? "متاح ✓" : internet ? "متصل لكن غير مؤكد" : "غير متاح")
                + "\nاسم الشبكة: " + ssid + "\nعنوان الهاتف المحلي: " + ip
                + "\nعنوان الراوتر: " + gateway + "\nسرعة الربط المعلنة: " + speed
                + "\nالتردد: " + band + "\nقوة الإشارة: " + signal
                + "\nتقييم الإشارة: " + quality
                + "\n\nسرعة الربط ليست قياساً لسرعة الإنترنت الفعلية.";
        return r;
    }

    private void testLatency() {
        latencyView.setText("جاري اختبار الاستجابة...");
        worker.execute(() -> {
            long start = System.nanoTime();
            String result;
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL("https://connectivitycheck.gstatic.com/generate_204").openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                connection.setUseCaches(false);
                int code = connection.getResponseCode();
                long ms = (System.nanoTime() - start) / 1_000_000L;
                result = code == 204 ? "الإنترنت متاح • زمن الاستجابة التقريبي: " + ms + " ms"
                        : "تم الاتصال، لكن نتيجة الاختبار غير متوقعة (HTTP " + code + ")";
            } catch (Exception e) {
                result = "تعذر الوصول للاختبار؛ تحقق من الإنترنت ثم أعد المحاولة.";
            } finally { if (connection != null) connection.disconnect(); }
            final String message = result;
            activity.runOnUiThread(() -> {
                if (dialog != null && dialog.isShowing()) latencyView.setText(message);
            });
        });
    }

    private String signalQuality(int rssi) {
        if (rssi >= -55) return "ممتازة";
        if (rssi >= -67) return "جيدة جداً";
        if (rssi >= -75) return "متوسطة";
        if (rssi >= -85) return "ضعيفة";
        return "ضعيفة جداً";
    }
    private String ipv4(int v) {
        return String.format(Locale.US, "%d.%d.%d.%d", v & 255, (v >> 8) & 255, (v >> 16) & 255, (v >> 24) & 255);
    }
    private void openRouter() {
        if (TextUtils.isEmpty(gatewayAddress) || "0.0.0.0".equals(gatewayAddress)) {
            new AlertDialog.Builder(activity).setMessage("لم يتم العثور على عنوان الراوتر. اتصل بشبكة Wi-Fi ثم حدّث البيانات.")
                    .setPositiveButton("حسناً", null).show(); return;
        }
        try { activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("http://" + gatewayAddress))); }
        catch (Exception e) { Toast.makeText(activity, "تعذر فتح لوحة الراوتر", Toast.LENGTH_SHORT).show(); }
    }
    private void copyReport() {
        String report = statusView.getText() + "\n" + detailsView.getText() + "\n" + latencyView.getText();
        ClipboardManager cb = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cb != null) { cb.setPrimaryClip(ClipData.newPlainText("Wi-Fi report", report)); Toast.makeText(activity, "تم نسخ تقرير الشبكة", Toast.LENGTH_SHORT).show(); }
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(activity); v.setText(value); v.setTextSize(size); v.setTextColor(color);
        v.setGravity(Gravity.RIGHT); v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL)); return v;
    }
    private Button button(String title) {
        Button b = new Button(activity); b.setText(title); b.setAllCaps(false); b.setTextColor(Color.WHITE);
        b.setBackground(round(Color.rgb(0, 112, 220), 14)); return b;
    }
    private GradientDrawable panel() { return round(Color.rgb(22, 34, 52), 16); }
    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private LinearLayout.LayoutParams match() { return new LinearLayout.LayoutParams(-1, -2); }
    private LinearLayout.LayoutParams buttonParams() { LinearLayout.LayoutParams p = match(); p.topMargin = dp(8); return p; }
    private int dp(int value) { return Math.round(value * activity.getResources().getDisplayMetrics().density); }
    private static final class NetworkSnapshot { boolean connected; String gateway; String details; }
}