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
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

public class WifiMonitorPage {
    private final Activity activity;
    private String gatewayAddress;
    private TextView detailsView;
    private TextView statusView;
    private AlertDialog dialog;

    public WifiMonitorPage(Activity activity) {
        this.activity = activity;
    }

    public void show() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(16), dp(18), dp(14));
        root.setBackgroundColor(Color.rgb(10, 18, 30));

        TextView heading = text("مراقبة شبكة Wi-Fi", 21, Color.WHITE, true);
        root.addView(heading, match());

        statusView = text("", 14, Color.rgb(0, 220, 185), true);
        statusView.setPadding(dp(12), dp(12), dp(12), dp(12));
        statusView.setBackground(panel());
        LinearLayout.LayoutParams statusParams = match();
        statusParams.topMargin = dp(12);
        root.addView(statusView, statusParams);

        detailsView = text("", 15, Color.rgb(235, 242, 250), false);
        detailsView.setPadding(dp(14), dp(14), dp(14), dp(14));
        detailsView.setBackground(panel());
        LinearLayout.LayoutParams detailsParams = match();
        detailsParams.topMargin = dp(10);
        root.addView(detailsView, detailsParams);

        TextView deviceNote = text(
                "الأجهزة المتصلة بالشبكة\nاعرض قائمة Connected Devices أو DHCP Clients من لوحة الراوتر. لا يتيح أندرويد للتطبيق قراءة قائمة عملاء الراوتر بشكل موحد على كل الأجهزة.",
                13, Color.rgb(170, 185, 205), false);
        deviceNote.setPadding(dp(12), dp(12), dp(12), dp(12));
        deviceNote.setBackground(panel());
        LinearLayout.LayoutParams noteParams = match();
        noteParams.topMargin = dp(10);
        root.addView(deviceNote, noteParams);

        Button refresh = button("تحديث بيانات الشبكة");
        refresh.setOnClickListener(v -> updateData());
        root.addView(refresh, buttonParams());

        Button router = button("فتح لوحة الراوتر والأجهزة المتصلة");
        router.setOnClickListener(v -> openRouter());
        root.addView(router, buttonParams());

        Button copy = button("نسخ تقرير الشبكة");
        copy.setOnClickListener(v -> copyReport());
        root.addView(copy, buttonParams());

        Button settings = button("إعدادات Wi-Fi");
        settings.setOnClickListener(v -> {
            try { activity.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
            catch (Exception ignored) {
                Toast.makeText(activity, "إعدادات Wi-Fi غير متاحة", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(settings, buttonParams());

        ScrollView scroll = new ScrollView(activity);
        scroll.addView(root);
        dialog = new AlertDialog.Builder(activity)
                .setView(scroll)
                .setNegativeButton("إغلاق", null)
                .create();
        updateData();
        dialog.show();
    }

    private void updateData() {
        NetworkSnapshot snapshot = readNetwork();
        statusView.setText(snapshot.connected
                ? "● متصل بشبكة Wi-Fi"
                : "● غير متصل بشبكة Wi-Fi");
        detailsView.setText(snapshot.details);
        gatewayAddress = snapshot.gateway;
    }

    private NetworkSnapshot readNetwork() {
        NetworkSnapshot result = new NetworkSnapshot();
        ConnectivityManager cm = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network active = cm == null ? null : cm.getActiveNetwork();
        NetworkCapabilities caps = active == null || cm == null ? null : cm.getNetworkCapabilities(active);
        if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            result.details = "اتصل بشبكة Wi-Fi لعرض تفاصيل الاتصال.\n\nلن يتم فحص شبكات أو أجهزة خارج الشبكة التي تتصل بها.";
            return result;
        }
        result.connected = true;
        boolean internetValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        boolean internetAvailable = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);

        String ssid = "غير متاح بسبب قيود الخصوصية";
        String localIp = "غير متاح";
        String gateway = "غير متاح";
        String speed = "غير متاح";
        String signal = "غير متاح";
        String quality = "غير معروفة";
        String frequency = "غير متاح";

        try {
            WifiInfo info = null;
            if (Build.VERSION.SDK_INT >= 29) {
                Object transport = caps.getTransportInfo();
                if (transport instanceof WifiInfo) info = (WifiInfo) transport;
            }
            if (info == null) {
                WifiManager wm = (WifiManager) activity.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                if (wm != null) info = wm.getConnectionInfo();
            }
            if (info != null) {
                String raw = info.getSSID();
                if (!TextUtils.isEmpty(raw) && !"<unknown ssid>".equalsIgnoreCase(raw)) {
                    ssid = raw.replace("\"", "");
                }
                if (info.getLinkSpeed() > 0) speed = info.getLinkSpeed() + " Mbps";
                int rssi = info.getRssi();
                if (rssi != Integer.MIN_VALUE) {
                    signal = rssi + " dBm";
                    quality = signalQuality(rssi);
                }
                if (Build.VERSION.SDK_INT >= 21 && info.getFrequency() > 0) {
                    int mhz = info.getFrequency();
                    frequency = mhz + " MHz (" + (mhz >= 4900 && mhz <= 5900 ? "5 GHz تقريباً" :
                            mhz >= 5925 ? "6 GHz تقريباً" : "2.4 GHz تقريباً") + ")";
                }
            }
        } catch (SecurityException ignored) {
            ssid = "محجوب بإعدادات خصوصية أندرويد";
        } catch (Exception ignored) { }

        try {
            WifiManager wm = (WifiManager) activity.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            DhcpInfo dhcp = wm == null ? null : wm.getDhcpInfo();
            if (dhcp != null) {
                if (dhcp.ipAddress != 0) localIp = ipv4(dhcp.ipAddress);
                if (dhcp.gateway != 0) gateway = ipv4(dhcp.gateway);
            }
        } catch (SecurityException ignored) { }

        if ("غير متاح".equals(gateway) && cm != null && active != null) {
            try {
                LinkProperties links = cm.getLinkProperties(active);
                if (links != null) {
                    for (RouteInfo route : links.getRoutes()) {
                        if (route.isDefaultRoute() && route.getGateway() != null) {
                            gateway = route.getGateway().getHostAddress();
                            break;
                        }
                    }
                }
            } catch (Exception ignored) { }
        }

        result.gateway = "غير متاح".equals(gateway) ? null : gateway;
        result.details = "حالة الإنترنت: " + (internetValidated ? "متاح ✓" : internetAvailable ? "الشبكة متصلة لكن الإنترنت غير مؤكد" : "غير متاح")
                + "\\nاسم الشبكة: " + ssid
                + "\nعنوان الهاتف المحلي: " + localIp
                + "\nعنوان الراوتر: " + gateway
                + "\nسرعة الربط المعلنة: " + speed
                + "\nالتردد: " + frequency
                + "\nقوة الإشارة: " + signal
                + "\nتقييم الإشارة: " + quality
                + "\n\nملاحظة: سرعة الربط ليست قياساً لسرعة الإنترنت الفعلية.";
        return result;
    }

    private String signalQuality(int rssi) {
        if (rssi >= -55) return "ممتازة";
        if (rssi >= -67) return "جيدة جداً";
        if (rssi >= -75) return "متوسطة";
        if (rssi >= -85) return "ضعيفة";
        return "ضعيفة جداً";
    }

    private String ipv4(int value) {
        return String.format(Locale.US, "%d.%d.%d.%d",
                value & 0xff, (value >> 8) & 0xff,
                (value >> 16) & 0xff, (value >> 24) & 0xff);
    }

    private void openRouter() {
        if (TextUtils.isEmpty(gatewayAddress) || "0.0.0.0".equals(gatewayAddress)) {
            new AlertDialog.Builder(activity)
                    .setMessage("لم يتم العثور على عنوان الراوتر. اتصل بشبكة Wi-Fi ثم حدّث البيانات.")
                    .setPositiveButton("حسناً", null).show();
            return;
        }
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("http://" + gatewayAddress)));
        } catch (Exception e) {
            Toast.makeText(activity, "تعذر فتح لوحة الراوتر", Toast.LENGTH_SHORT).show();
        }
    }

    private void copyReport() {
        String report = statusView.getText() + "\n" + detailsView.getText();
        ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Wi-Fi report", report));
            Toast.makeText(activity, "تم نسخ تقرير الشبكة", Toast.LENGTH_SHORT).show();
        }
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.RIGHT);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private Button button(String title) {
        Button b = new Button(activity);
        b.setText(title);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackground(round(Color.rgb(0, 112, 220), 14));
        return b;
    }

    private GradientDrawable panel() {
        return round(Color.rgb(22, 34, 52), 16);
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams p = match();
        p.topMargin = dp(8);
        return p;
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private static final class NetworkSnapshot {
        boolean connected;
        String gateway;
        String details;
    }
}
