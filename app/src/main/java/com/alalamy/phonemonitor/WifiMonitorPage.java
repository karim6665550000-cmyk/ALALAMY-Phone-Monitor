package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.net.DhcpInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import java.util.Locale;

public class WifiMonitorPage {
    private final Activity activity;
    private String gatewayAddress;

    public WifiMonitorPage(Activity activity) {
        this.activity = activity;
    }

    public void show() {
        String details = readNetworkDetails();
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(18), dp(20), dp(8));
        layout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(activity);
        title.setText("مراقبة شبكة Wi-Fi");
        title.setTextColor(Color.rgb(0, 105, 210));
        title.setTextSize(20);
        title.setGravity(Gravity.RIGHT);
        title.setTypeface(null, 1);
        layout.addView(title);

        TextView info = new TextView(activity);
        info.setText(details);
        info.setTextColor(Color.rgb(40, 48, 60));
        info.setTextSize(15);
        info.setGravity(Gravity.RIGHT);
        info.setLineSpacing(dp(5), 1f);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = dp(14);
        layout.addView(info, ip);

        TextView note = new TextView(activity);
        note.setText("لمعرفة أسماء كل الأجهزة المتصلة وعددها بدقة، افتح صفحة الراوتر وسجّل الدخول بصفتك مسؤول الشبكة، ثم ابحث عن Connected Devices أو Clients. أندرويد لا يسمح للتطبيق بقراءة قائمة عملاء الراوتر مباشرةً بصورة عامة.");
        note.setTextColor(Color.rgb(95, 105, 120));
        note.setTextSize(13);
        note.setGravity(Gravity.RIGHT);
        note.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = dp(14);
        layout.addView(note, np);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(layout)
                .setPositiveButton("فتح صفحة الراوتر", (d, w) -> openRouter())
                .setNeutralButton("إعدادات Wi-Fi", (d, w) -> {
                    try { activity.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
                    catch (Exception ignored) { }
                })
                .setNegativeButton("تحديث", (d, w) -> show())
                .create();
        dialog.show();
    }

    private String readNetworkDetails() {
        gatewayAddress = null;
        ConnectivityManager cm = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network active = cm == null ? null : cm.getActiveNetwork();
        NetworkCapabilities caps = active == null || cm == null ? null : cm.getNetworkCapabilities(active);
        if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return "حالة الاتصال: غير متصل بشبكة Wi-Fi\n\nاتصل بالشبكة أولاً لعرض بياناتها.";
        }

        String ssid = "غير متاح على إصدار Android الحالي";
        String localIp = "غير متاح";
        String gateway = "غير متاح";
        String speed = "غير متاح";
        String signal = "غير متاح";

        try {
            WifiManager wm = (WifiManager) activity.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                WifiInfo wi = wm.getConnectionInfo();
                if (wi != null) {
                    String raw = wi.getSSID();
                    if (!TextUtils.isEmpty(raw) && !"<unknown ssid>".equalsIgnoreCase(raw))
                        ssid = raw.replace("\"", "");
                    if (wi.getLinkSpeed() > 0) speed = wi.getLinkSpeed() + " Mbps";
                    if (wi.getRssi() != Integer.MIN_VALUE) signal = wi.getRssi() + " dBm";
                }
                DhcpInfo dhcp = wm.getDhcpInfo();
                if (dhcp != null) {
                    localIp = ipv4(dhcp.ipAddress);
                    gatewayAddress = ipv4(dhcp.gateway);
                    gateway = gatewayAddress;
                }
            }
        } catch (SecurityException ignored) {
            ssid = "يتطلب إذن الموقع أو إعدادات الخصوصية لعرض اسم الشبكة";
        } catch (Exception ignored) { }

        return "حالة الشبكة: متصل ✓\n"
                + "اسم الشبكة: " + ssid + "\n"
                + "عنوان الهاتف: " + localIp + "\n"
                + "البوابة / الراوتر: " + gateway + "\n"
                + "سرعة الربط: " + speed + "\n"
                + "قوة الإشارة: " + signal + "\n\n"
                + "هذه قراءة للشبكة المتصل بها الهاتف حالياً.";
    }

    private String ipv4(int value) {
        return String.format(Locale.US, "%d.%d.%d.%d",
                value & 0xff, (value >> 8) & 0xff,
                (value >> 16) & 0xff, (value >> 24) & 0xff);
    }

    private void openRouter() {
        if (TextUtils.isEmpty(gatewayAddress) || "0.0.0.0".equals(gatewayAddress)) {
            new AlertDialog.Builder(activity)
                    .setMessage("لم يتم العثور على عنوان الراوتر. تأكد من اتصال Wi-Fi ثم حدّث البيانات.")
                    .setPositiveButton("حسناً", null).show();
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("http://" + gatewayAddress));
            activity.startActivity(intent);
        } catch (Exception e) {
            new AlertDialog.Builder(activity).setMessage("تعذر فتح صفحة الراوتر على هذا الجهاز.")
                    .setPositiveButton("حسناً", null).show();
        }
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
