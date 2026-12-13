package com.alalamy.phonemonitor;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.TrafficStats;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.widget.TextView;
import java.net.Inet4Address;

/** حالة الشبكة وسرعة النقل الحالية، وتتحدث كل ثانية أثناء عرض الصفحة. */
class NetworkPage extends Page {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView state, down, up, link, address;
    private long lastRx = -1, lastTx = -1, lastTime;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            update();
            handler.postDelayed(this, 1000);
        }
    };

    NetworkPage(MainActivity activity) { super(activity); }

    @Override void show() {
        hide();
        root.removeAllViews();
        root.addView(ui.title("حالة الشبكة الآن"));
        state = ui.card(root, "الاتصال", "جارٍ الفحص...", "نوع الشبكة وحالة الوصول إلى الإنترنت");
        down = ui.card(root, "سرعة التنزيل الحالية", "--", "معدل نقل البيانات الحالي وليس أقصى سرعة للباقة");
        up = ui.card(root, "سرعة الرفع الحالية", "--", "معدل نقل البيانات الصادرة");
        link = ui.card(root, "قوة وسرعة الرابط", "--", "تقدير معلومات الاتصال من نظام Android");
        address = ui.card(root, "عنوان الهاتف المحلي", "--", "عنوان IPv4 على الشبكة الحالية");
        root.addView(ui.button("إعدادات Wi-Fi", () -> {
            try {
                activity.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
            } catch (Exception ignored) { }
        }));
        lastRx = TrafficStats.getTotalRxBytes();
        lastTx = TrafficStats.getTotalTxBytes();
        lastTime = SystemClock.elapsedRealtime();
        update();
        handler.postDelayed(tick, 1000);
    }

    @Override void hide() {
        handler.removeCallbacks(tick);
    }

    private void update() {
        if (activity == null || activity.isFinishing() || state == null) return;
        try {
            long rx = TrafficStats.getTotalRxBytes();
            long tx = TrafficStats.getTotalTxBytes();
            long now = SystemClock.elapsedRealtime();
            long elapsed = now - lastTime;
            if (elapsed > 200 && rx >= 0 && tx >= 0 && lastRx >= 0 && lastTx >= 0) {
                down.setText(Ui.size(Math.max(0, rx - lastRx) * 1000 / elapsed) + "/s");
                up.setText(Ui.size(Math.max(0, tx - lastTx) * 1000 / elapsed) + "/s");
            } else {
                down.setText("جارٍ القياس...");
                up.setText("جارٍ القياس...");
            }
            lastRx = rx;
            lastTx = tx;
            lastTime = now;

            ConnectivityManager cm = (ConnectivityManager)
                    activity.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) {
                showUnavailable();
                return;
            }
            Network network = cm.getActiveNetwork();
            NetworkCapabilities caps = network == null ? null : cm.getNetworkCapabilities(network);
            if (caps == null) {
                state.setText("غير متصل");
                link.setText("لا توجد شبكة نشطة");
                address.setText("غير متاح");
                return;
            }

            boolean wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
            String type = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ? "VPN"
                    : wifi ? "Wi-Fi"
                    : caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "بيانات الهاتف"
                    : caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ? "Ethernet" : "شبكة أخرى";
            boolean validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
            state.setText(type + (validated ? " • الإنترنت متاح" : " • لم يتم تأكيد الإنترنت"));

            String details = "سرعة التنزيل المقدرة: "
                    + Math.max(0, caps.getLinkDownstreamBandwidthKbps()) / 1000 + " Mbps";
            if (wifi) {
                WifiManager manager = (WifiManager) activity.getApplicationContext()
                        .getSystemService(Context.WIFI_SERVICE);
                WifiInfo info = manager == null ? null : manager.getConnectionInfo();
                if (info != null && info.getRssi() > -127) {
                    int bars = WifiManager.calculateSignalLevel(info.getRssi(), 5);
                    details = "قوة الإشارة: " + bars + " من 4 (" + info.getRssi()
                            + " dBm)\nسرعة الرابط: " + Math.max(0, info.getLinkSpeed()) + " Mbps";
                } else {
                    details = "تفاصيل إشارة Wi-Fi غير متاحة على هذا الهاتف";
                }
            }
            link.setText(details);

            String ip = "غير متاح";
            LinkProperties properties = cm.getLinkProperties(network);
            if (properties != null) {
                for (LinkAddress item : properties.getLinkAddresses()) {
                    if (item.getAddress() instanceof Inet4Address) {
                        ip = item.getAddress().getHostAddress();
                        break;
                    }
                }
            }
            address.setText(ip);
        } catch (SecurityException e) {
            showUnavailable();
        } catch (RuntimeException e) {
            showUnavailable();
        }
    }

    private void showUnavailable() {
        if (state != null) state.setText("تعذر قراءة حالة الشبكة");
        if (link != null) link.setText("راجع أذونات الاتصال وإعدادات الهاتف");
        if (address != null) address.setText("غير متاح");
    }
}
