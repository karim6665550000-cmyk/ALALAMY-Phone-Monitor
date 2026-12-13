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

/** حالة الشبكة وسرعة النقل الحالية، وتتحدث كل ثانية. */
class NetworkPage extends Page {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView state, down, up, link, address;
    private long lastRx, lastTx, lastTime;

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
        state = ui.card(root, "الاتصال", "...", "نوع الشبكة وهل الإنترنت يعمل");
        down = ui.card(root, "سرعة التنزيل الحالية", "...", "ما يستهلكه الهاتف الآن، وليست أقصى سرعة للباقة");
        up = ui.card(root, "سرعة الرفع الحالية", "...", "تتحدث كل ثانية");
        link = ui.card(root, "قوة وسرعة الرابط", "...", "الإشارة وسرعة الاتصال كما يقدرها النظام");
        address = ui.card(root, "عنوان الهاتف على الشبكة", "...", "عنوان IPv4 المحلي");
        root.addView(ui.button("إعدادات الواي فاي", () -> {
            try {
                activity.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
            } catch (Exception ignored) { }
        }));
        lastRx = TrafficStats.getTotalRxBytes();
        lastTx = TrafficStats.getTotalTxBytes();
        lastTime = SystemClock.elapsedRealtime();
        handler.post(tick);
    }

    @Override void hide() {
        handler.removeCallbacks(tick);
    }

    private void update() {
        long rx = TrafficStats.getTotalRxBytes();
        long tx = TrafficStats.getTotalTxBytes();
        long now = SystemClock.elapsedRealtime();
        long elapsed = now - lastTime;
        if (elapsed > 200) {
            down.setText(Ui.size((rx - lastRx) * 1000 / elapsed) + "/s");
            up.setText(Ui.size((tx - lastTx) * 1000 / elapsed) + "/s");
            lastRx = rx;
            lastTx = tx;
            lastTime = now;
        }

        ConnectivityManager cm = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network network = cm.getActiveNetwork();
        NetworkCapabilities caps = network == null ? null : cm.getNetworkCapabilities(network);
        if (caps == null) {
            state.setText("غير متصل");
            link.setText("غير متاح");
            address.setText("غير متاح");
            return;
        }
        boolean wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        String type = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ? "VPN"
                : wifi ? "Wi-Fi"
                : caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "بيانات الهاتف" : "شبكة أخرى";
        boolean works = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        state.setText(type + (works ? " • الإنترنت يعمل" : " • لا يوجد إنترنت فعلي"));

        String details = "الحد المقدر للتنزيل: " + caps.getLinkDownstreamBandwidthKbps() / 1000 + " Mbps";
        if (wifi) {
            WifiManager manager = (WifiManager) activity.getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            WifiInfo info = manager == null ? null : manager.getConnectionInfo();
            if (info != null) {
                int bars = WifiManager.calculateSignalLevel(info.getRssi(), 5);
                details = "الإشارة " + bars + " من 4 (" + info.getRssi() + " dBm)\nسرعة الرابط "
                        + info.getLinkSpeed() + " Mbps";
            }
        }
        link.setText(details);

        String ip = "غير متاح";
        LinkProperties properties = cm.getLinkProperties(network);
        if (properties != null) {
            for (LinkAddress item : properties.getLinkAddresses()) {
                if (item.getAddress() instanceof Inet4Address) ip = item.getAddress().getHostAddress();
            }
        }
        address.setText(ip);
    }
}
