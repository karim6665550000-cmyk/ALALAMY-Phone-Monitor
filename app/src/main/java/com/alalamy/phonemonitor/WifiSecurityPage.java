package com.alalamy.phonemonitor;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

import java.net.InetAddress;
import java.util.List;

/**
 * Read-only Wi-Fi diagnostics for the currently connected network.
 * The local test checks only the default gateway; it never scans other hosts.
 */
final class WifiSecurityPage extends Page {
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private int testGeneration = 0;
    private boolean visible;

    private TextView connectionValue;
    private TextView signalValue;
    private TextView linkValue;
    private TextView internetValue;
    private TextView ssidValue;
    private TextView securityValue;
    private TextView gatewayValue;
    private TextView gatewayTestValue;

    WifiSecurityPage(MainActivity activity) {
        super(activity);
        build();
    }

    private void build() {
        root.removeAllViews();
        root.addView(ui.title("ALALAMY Wi-Fi Security Pro"));
        TextView intro = ui.label(
                "فحص دفاعي لاتصال Wi-Fi الحالي. الاختبار المحلي يقتصر على بوابة الراوتر الافتراضية ولا يفحص أجهزة أخرى.",
                13, Ui.MUTED, false);
        intro.setLineSpacing(ui.dp(4), 1.0f);
        root.addView(intro, ui.spaced(0, 14));

        connectionValue = ui.card(root, "حالة الاتصال", "جارٍ الفحص...", "حالة اتصال الهاتف بشبكة Wi-Fi.");
        ssidValue = ui.card(root, "اسم الشبكة", "غير متاح", "قد يخفي Android الاسم حسب إصدار النظام والصلاحيات.");
        signalValue = ui.card(root, "قوة الإشارة", "غير متاحة", "قراءة قوة الإشارة التي يوفرها نظام Android.");
        linkValue = ui.card(root, "سرعة الرابط", "غير متاحة", "سرعة الربط النظرية المعلنة من نقطة الوصول، وليست اختبار سرعة الإنترنت.");
        internetValue = ui.card(root, "الوصول للإنترنت", "جارٍ الفحص...", "مؤشر التحقق من اتصال الشبكة بالإنترنت من Android.");
        securityValue = ui.card(root, "تشفير الشبكة", "يحتاج مراجعة إعدادات الراوتر",
                "لا يعرض Android نوع التشفير بصورة موثوقة على جميع الأجهزة. تحقق من لوحة الراوتر واستخدم WPA3 أو WPA2-AES، وتجنب WEP وWPA القديم.");
        gatewayValue = ui.card(root, "بوابة الراوتر", "غير متاحة", "عنوان البوابة الافتراضية الذي يعلنه اتصال الهاتف الحالي.");
        gatewayTestValue = ui.card(root, "اختبار الوصول للراوتر", "لم يبدأ الاختبار",
                "اختبار اتصال محدود بالبوابة الافتراضية فقط. لا يتم فحص أو تعداد الأجهزة المتصلة.");

        root.addView(ui.button("تحديث معلومات الشبكة", this::refresh));
        root.addView(ui.button("اختبار الوصول للراوتر", Ui.BLUE, this::testGateway));
        root.addView(ui.button("مشاركة التقرير الأمني", Ui.CARD, this::shareReport));
        root.addView(ui.button("فتح إعدادات Wi-Fi", Ui.CARD, this::openWifiSettings));
        root.addView(ui.button("إرشادات حماية الراوتر", Ui.CARD, this::showSecurityGuidance));

        TextView privacy = ui.label(
                "الخصوصية: لا يتم تخمين كلمات المرور أو فحص أجهزة أخرى أو إرسال بيانات الشبكة إلى خادم. الاختبار محلي ومحدود بالبوابة الافتراضية.",
                11, Ui.MUTED, false);
        privacy.setLineSpacing(ui.dp(3), 1.0f);
        root.addView(privacy, ui.spaced(12, 4));
    }

    @Override void show() {
        visible = true;
        refresh();
    }

    @Override void hide() {
        visible = false;
        testGeneration++;
    }

    private WifiInfo currentWifiInfo(NetworkCapabilities caps) {
        try {
            if (Build.VERSION.SDK_INT >= 31 && caps != null) {
                Object transportInfo = caps.getTransportInfo();
                if (transportInfo instanceof WifiInfo) return (WifiInfo) transportInfo;
            }
            WifiManager wifi = (WifiManager) activity.getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            return wifi == null ? null : wifi.getConnectionInfo();
        } catch (SecurityException | RuntimeException e) {
            return null;
        }
    }

    private Network activeWifiNetwork(ConnectivityManager cm) {
        if (cm == null) return null;
        Network active = cm.getActiveNetwork();
        NetworkCapabilities caps = active == null ? null : cm.getNetworkCapabilities(active);
        return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? active : null;
    }

    private void refresh() {
        if (connectionValue == null) return;
        ConnectivityManager cm = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network network = activeWifiNetwork(cm);
        if (network == null) {
            connectionValue.setText("لا يوجد اتصال Wi-Fi نشط");
            ssidValue.setText("غير متاح");
            signalValue.setText("غير متاحة");
            linkValue.setText("غير متاحة");
            internetValue.setText("لا يوجد اتصال Wi-Fi نشط");
            gatewayValue.setText("غير متاحة");
            securityValue.setText("لا توجد شبكة Wi-Fi حالية لفحصها");
            return;
        }

        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        WifiInfo info = currentWifiInfo(caps);
        connectionValue.setText("متصل بشبكة Wi-Fi");
        if (info == null) {
            ssidValue.setText("يحجبه النظام أو الصلاحيات");
            signalValue.setText("غير متاحة");
            linkValue.setText("غير متاحة");
        } else {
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

        if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
            internetValue.setText("متصل بالإنترنت");
        } else if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            internetValue.setText("الشبكة تعلن دعم الإنترنت، لكن الوصول غير مؤكد");
        } else {
            internetValue.setText("الشبكة لا تعلن توفر الإنترنت");
        }

        LinkProperties properties = cm.getLinkProperties(network);
        String gateway = findDefaultGateway(properties);
        gatewayValue.setText(gateway == null ? "غير معلنة من النظام" : gateway);
        gatewayTestValue.setText("اضغط «اختبار الوصول للراوتر» لبدء الاختبار المحدود");
    }

    private String findDefaultGateway(LinkProperties properties) {
        if (properties == null) return null;
        List<RouteInfo> routes = properties.getRoutes();
        for (RouteInfo route : routes) {
            if (route != null && route.isDefaultRoute() && route.getGateway() != null) {
                return route.getGateway().getHostAddress();
            }
        }
        return null;
    }

    private void testGateway() {
        ConnectivityManager cm = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network network = activeWifiNetwork(cm);
        if (network == null || cm == null) {
            gatewayTestValue.setText("اتصل بشبكة Wi-Fi أولًا");
            return;
        }
        LinkProperties properties = cm.getLinkProperties(network);
        String address = findDefaultGateway(properties);
        if (address == null) {
            gatewayTestValue.setText("تعذر تحديد بوابة الراوتر من النظام");
            return;
        }

        final int generation = ++testGeneration;
        gatewayTestValue.setText("جارٍ اختبار بوابة الراوتر...");
        Thread worker = new Thread(() -> {
            boolean reachable = false;
            String result;
            try {
                InetAddress gateway = InetAddress.getByName(address);
                reachable = gateway.isReachable(1200);
                result = reachable
                        ? "بوابة الراوتر استجابت لاختبار الوصول"
                        : "لم يصل رد خلال المهلة؛ قد يمنع الراوتر رسائل الاختبار";
            } catch (Exception e) {
                result = "تعذر إكمال اختبار البوابة";
            }
            final String finalResult = result;
            mainHandler.post(() -> {
                if (visible && generation == testGeneration) {
                    gatewayTestValue.setText(finalResult);
                }
            });
        }, "AlAlamy-Wifi-Gateway-Test");
        worker.setDaemon(true);
        worker.start();
    }

    private void shareReport() {
        String report = "ALALAMY Wi-Fi Security Pro\n"
                + "حالة الاتصال: " + connectionValue.getText() + "\n"
                + "اسم الشبكة: " + ssidValue.getText() + "\n"
                + "قوة الإشارة: " + signalValue.getText() + "\n"
                + "سرعة الرابط: " + linkValue.getText() + "\n"
                + "الوصول للإنترنت: " + internetValue.getText() + "\n"
                + "حالة التشفير: " + securityValue.getText() + "\n"
                + "بوابة الراوتر: " + gatewayValue.getText() + "\n"
                + "اختبار البوابة: " + gatewayTestValue.getText() + "\n\n"
                + "ملاحظة: هذا تقرير تشخيصي محدود، وليس تدقيقًا أمنيًا شاملًا.";
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "تقرير أمان Wi-Fi - العالمي");
        send.putExtra(Intent.EXTRA_TEXT, report);
        try {
            activity.startActivity(Intent.createChooser(send, "مشاركة تقرير الشبكة"));
        } catch (RuntimeException e) {
            gatewayTestValue.setText("تعذرت مشاركة التقرير على هذا الجهاز");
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
                        + "• تجنب WEP وWPA القديم.\n"
                        + "• اختر كلمة مرور طويلة وفريدة للواي فاي.\n"
                        + "• عطّل WPS إذا لم تكن تحتاجه.\n"
                        + "• حدّث البرنامج الثابت للراوتر.\n"
                        + "• غيّر كلمة مرور إدارة الراوتر الافتراضية.\n"
                        + "• راجع قائمة الأجهزة من لوحة تحكم الراوتر.")
                .setPositiveButton("حسنًا", null)
                .show();
    }
}
