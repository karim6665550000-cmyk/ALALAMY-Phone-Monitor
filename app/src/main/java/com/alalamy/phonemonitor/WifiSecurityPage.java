package com.alalamy.phonemonitor;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Read-only Wi-Fi diagnostics. This page does not scan, attack, or attempt to
 * access networks; it reports only information exposed by Android for this device.
 */
final class WifiSecurityPage extends Page {
    private TextView connectionValue;
    private TextView signalValue;
    private TextView linkValue;
    private TextView internetValue;
    private TextView ssidValue;
    private TextView noteValue;

    WifiSecurityPage(MainActivity activity) {
        super(activity);
        build();
    }

    private void build() {
        root.removeAllViews();
        root.addView(ui.title("ALALAMY Wi-Fi Security Pro"));
        TextView intro = ui.label(
                "فحص آمن لاتصال Wi-Fi الحالي ومعلومات الإشارة، مع إرشادات لحماية الراوتر.",
                13, Ui.MUTED, false);
        intro.setLineSpacing(ui.dp(4), 1.0f);
        root.addView(intro, ui.spaced(0, 14));

        connectionValue = ui.card(root, "حالة الاتصال", "جارٍ الفحص...", "حالة اتصال الهاتف بشبكة Wi-Fi.");
        ssidValue = ui.card(root, "اسم الشبكة", "غير متاح", "قد يخفي Android اسم الشبكة إذا لم تتوفر صلاحية الموقع للنظام.");
        signalValue = ui.card(root, "قوة الإشارة", "غير متاحة", "قراءة قوة الإشارة التي يوفرها نظام Android.");
        linkValue = ui.card(root, "سرعة الرابط", "غير متاحة", "سرعة الربط النظرية المعلنة من نقطة الوصول، وليست اختبار سرعة الإنترنت.");
        internetValue = ui.card(root, "الوصول للإنترنت", "جارٍ الفحص...", "يعتمد على مؤشرات اتصال الشبكة التي يوفرها النظام.");
        noteValue = ui.card(root, "حالة التشفير", "يلزم التحقق من إعدادات الراوتر",
                "لا يتيح Android للتطبيقات العادية قراءة نوع تشفير نقطة الوصول المتصل بها بصورة موثوقة على كل الأجهزة. افتح إعدادات الراوتر وتأكد من استخدام WPA2-AES أو WPA3، وأوقف WPS إذا لم تكن بحاجة إليه.");

        root.addView(ui.button("تحديث الفحص", this::refresh));
        root.addView(ui.button("فتح إعدادات Wi-Fi", Ui.BLUE, this::openWifiSettings));
        root.addView(ui.button("إرشادات حماية الراوتر", Ui.CARD, this::showSecurityGuidance));
        TextView privacy = ui.label(
                "الخصوصية: لا يتم تخمين كلمات المرور أو فحص أجهزة الآخرين أو إرسال بيانات الشبكة إلى أي خادم.",
                11, Ui.MUTED, false);
        privacy.setLineSpacing(ui.dp(3), 1.0f);
        root.addView(privacy, ui.spaced(12, 4));
    }

    @Override void show() {
        refresh();
    }

    private void refresh() {
        if (connectionValue == null) return;
        WifiManager wifi = (WifiManager) activity.getApplicationContext()
                .getSystemService(Context.WIFI_SERVICE);
        if (wifi == null || !wifi.isWifiEnabled()) {
            connectionValue.setText("Wi-Fi مغلق");
            ssidValue.setText("غير متصل");
            signalValue.setText("غير متاحة");
            linkValue.setText("غير متاحة");
            internetValue.setText("لا يوجد اتصال Wi-Fi نشط");
            return;
        }

        WifiInfo info = wifi.getConnectionInfo();
        if (info == null || info.getNetworkId() == -1) {
            connectionValue.setText("غير متصل بشبكة Wi-Fi");
            ssidValue.setText("غير متاح");
            signalValue.setText("غير متاحة");
            linkValue.setText("غير متاحة");
        } else {
            connectionValue.setText("متصل");
            String ssid = info.getSSID();
            if (ssid == null || ssid.isEmpty() || "<unknown ssid>".equalsIgnoreCase(ssid)) {
                ssidValue.setText("يحجبه النظام");
            } else {
                ssidValue.setText(ssid.replace("\"", ""));
            }
            int rssi = info.getRssi();
            if (rssi <= -100 || rssi >= 0) {
                signalValue.setText("غير متاحة");
            } else {
                int level = WifiManager.calculateSignalLevel(rssi, 5);
                String quality = level >= 4 ? "ممتازة" : level >= 3 ? "جيدة" : level >= 2 ? "متوسطة" : "ضعيفة";
                signalValue.setText(quality + " (" + rssi + " dBm)");
            }
            int speed = info.getLinkSpeed();
            linkValue.setText(speed > 0 ? speed + " Mbps" : "غير متاحة");
        }

        ConnectivityManager cm = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network active = cm == null ? null : cm.getActiveNetwork();
        NetworkCapabilities caps = cm == null || active == null ? null : cm.getNetworkCapabilities(active);
        boolean wifiTransport = caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        if (!wifiTransport) {
            internetValue.setText("لا يوجد اتصال Wi-Fi نشط");
        } else if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
            internetValue.setText("متصل بالإنترنت");
        } else if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            internetValue.setText("الشبكة متصلة، لكن الوصول للإنترنت غير مؤكد");
        } else {
            internetValue.setText("الشبكة لا تعلن توفر الإنترنت");
        }
    }

    private void openWifiSettings() {
        try {
            activity.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
        } catch (RuntimeException e) {
            connectionValue.setText("تعذر فتح إعدادات Wi-Fi على هذا الجهاز");
        }
    }

    private void showSecurityGuidance() {
        new android.app.AlertDialog.Builder(activity)
                .setTitle("توصيات حماية الراوتر")
                .setMessage("• استخدم WPA3-Personal إن كان مدعومًا، أو WPA2-AES.\n"
                        + "• اختر كلمة مرور طويلة وفريدة للواي فاي.\n"
                        + "• عطّل WPS إذا لم تكن تحتاجه.\n"
                        + "• حدّث البرنامج الثابت للراوتر.\n"
                        + "• غيّر كلمة مرور إدارة الراوتر الافتراضية.\n"
                        + "• راجع قائمة الأجهزة من تطبيق أو لوحة تحكم الراوتر.")
                .setPositiveButton("حسنًا", null)
                .show();
    }
}
