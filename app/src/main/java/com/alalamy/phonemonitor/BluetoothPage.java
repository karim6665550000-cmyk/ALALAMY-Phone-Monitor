package com.alalamy.phonemonitor;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** يعرض سماعات AirPods المقترنة وحالة اتصالها عبر ملفات Bluetooth الصوتية. */
class BluetoothPage extends Page {
    private static final int REQUEST_BLUETOOTH_CONNECT = 200;
    private BluetoothAdapter adapter;
    private BluetoothProfile headsetProfile;
    private BluetoothProfile a2dpProfile;
    private boolean visible;
    private android.widget.LinearLayout results;

    private final BluetoothProfile.ServiceListener profileListener = new BluetoothProfile.ServiceListener() {
        @Override public void onServiceConnected(int profile, BluetoothProfile proxy) {
            if (profile == BluetoothProfile.HEADSET) headsetProfile = proxy;
            if (profile == BluetoothProfile.A2DP) a2dpProfile = proxy;
            if (visible) showDevices();
        }
        @Override public void onServiceDisconnected(int profile) {
            if (profile == BluetoothProfile.HEADSET) headsetProfile = null;
            if (profile == BluetoothProfile.A2DP) a2dpProfile = null;
        }
    };

    BluetoothPage(MainActivity activity) { super(activity); }

    @Override void show() {
        visible = true;
        root.removeAllViews();
        root.addView(ui.title("التعرّف على AirPods"));
        root.addView(ui.label("يعرض سماعات AirPods التي سبق إقرانها بالهاتف، ويحاول تحديد اتصالها الصوتي الحالي.", 12, Ui.MUTED, false), ui.spaced(0, 12));

        if (!activity.getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)) {
            ui.card(root, "Bluetooth", "غير مدعوم", "هذا الجهاز لا يعلن عن دعم Bluetooth.");
            return;
        }
        adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null) {
            ui.card(root, "Bluetooth", "غير متاح", "تعذر الوصول إلى محول Bluetooth.");
            return;
        }
        if (!hasConnectPermission()) {
            if (Build.VERSION.SDK_INT >= 31) {
                activity.requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, REQUEST_BLUETOOTH_CONNECT);
                ui.card(root, "إذن Bluetooth", "مطلوب", "اسم السماعة وحالة الاقتران يحتاجان إذن الأجهزة القريبة.");
            } else {
                ui.card(root, "Bluetooth", "الإذن غير متاح", "راجع إعدادات أذونات التطبيق.");
            }
            return;
        }
        if (!adapter.isEnabled()) {
            ui.card(root, "Bluetooth", "متوقف", "فعّل Bluetooth لعرض السماعات المقترنة.");
            root.addView(ui.button("فتح إعدادات Bluetooth", this::openBluetoothSettings));
            return;
        }

        root.addView(ui.button("تحديث قائمة السماعات", this::showDevices));
        root.addView(ui.button("إعدادات Bluetooth", this::openBluetoothSettings));
        results = ui.column();
        root.addView(results);
        showDevices();
        try {
            adapter.getProfileProxy(activity, profileListener, BluetoothProfile.HEADSET);
            adapter.getProfileProxy(activity, profileListener, BluetoothProfile.A2DP);
        } catch (SecurityException ignored) { }
        root.addView(ui.label("ملاحظة: يجب إقران السماعة بالهاتف أولًا. لا يحتاج التطبيق إلى تشغيل الميكروفون أو تسجيل الصوت.", 11, Ui.MUTED, false), ui.spaced(12, 8));
    }

    void showPermissionDenied() {
        visible = true;
        root.removeAllViews();
        root.addView(ui.title("التعرّف على AirPods"));
        ui.card(root, "إذن الأجهزة القريبة", "لم يتم منح الإذن",
                "لن يعيد التطبيق طلب الإذن تلقائيًا. يمكنك تفعيله من إعدادات التطبيق ثم الرجوع لهذه الصفحة.");
        root.addView(ui.button("فتح إعدادات التطبيق", () -> {
            try {
                Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                intent.setData(android.net.Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(intent);
            } catch (Exception ignored) { }
        }));
    }

    private boolean hasConnectPermission() {
        return Build.VERSION.SDK_INT < 31 || activity.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    private void showDevices() {
        if (!visible || root == null || adapter == null || !hasConnectPermission()) return;
        if (results == null) return;
        results.removeAllViews();
        try {
            if (!adapter.isEnabled()) {
                ui.card(results, "Bluetooth", "متوقف", "فعّل Bluetooth لعرض السماعات.");
                return;
            }
            Set<String> connected = new HashSet<>();
            addConnectedAddresses(connected, headsetProfile);
            addConnectedAddresses(connected, a2dpProfile);

            List<BluetoothDevice> matches = new ArrayList<>();
            for (BluetoothDevice device : adapter.getBondedDevices()) {
                String name = device.getName();
                if (name != null && name.toLowerCase(Locale.ROOT).contains("airpods")) matches.add(device);
            }
            if (matches.isEmpty()) {
                ui.card(results, "لم يتم العثور على AirPods", "لا توجد سماعة مقترنة باسم AirPods", "ضع السماعة في وضع الاقتران، ثم اربطها من إعدادات Bluetooth وأعد التحديث.");
                return;
            }
            for (BluetoothDevice device : matches) {
                String name = device.getName();
                boolean isConnected = connected.contains(device.getAddress());
                ui.card(results, name, isConnected ? "متصلة الآن" : "مقترنة • غير متصلة",
                        "Bluetooth • " + (isConnected ? "اتصال صوتي نشط" : "لم يظهر اتصال صوتي نشط"));
            }
        } catch (SecurityException e) {
            ui.card(results, "الإذن مطلوب", "تعذر قراءة الأجهزة", "اسمح بإذن الأجهزة القريبة ثم أعد فتح الصفحة.");
        } catch (RuntimeException e) {
            ui.card(results, "تعذر الفحص", "حدث خطأ أثناء قراءة Bluetooth", "جرّب تحديث القائمة أو فتح إعدادات Bluetooth.");
        }
    }

    private void addConnectedAddresses(Set<String> addresses, BluetoothProfile profile) {
        if (profile == null || !hasConnectPermission()) return;
        for (BluetoothDevice device : profile.getConnectedDevices()) {
            if (device != null) addresses.add(device.getAddress());
        }
    }

    private void openBluetoothSettings() {
        try {
            activity.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
        } catch (Exception ignored) { }
    }

    @Override void hide() {
        visible = false;
        if (adapter != null && hasConnectPermission()) {
            try {
                if (headsetProfile != null) adapter.closeProfileProxy(BluetoothProfile.HEADSET, headsetProfile);
                if (a2dpProfile != null) adapter.closeProfileProxy(BluetoothProfile.A2DP, a2dpProfile);
            } catch (SecurityException ignored) { }
        }
        headsetProfile = null;
        a2dpProfile = null;
    }
}
