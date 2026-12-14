package com.alalamy.phonemonitor;

import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.AudioManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.UUID;

public final class AirPodsPage {
    private static final int REQ = 8301;
    private static final UUID BS = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb");
    private static final UUID BL = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb");

    private final Activity a;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Map<String, TextView> rows = new LinkedHashMap<>();
    private final Map<Integer, BluetoothProfile> profiles = new HashMap<>();
    private final Set<String> connectedAddresses = new HashSet<>();
    private AlertDialog dlg;
    private LinearLayout list;
    private TextView status;
    private BluetoothGatt gatt;
    private int pendingProfiles;
    private boolean collecting;

    public AirPodsPage(Activity a) { this.a = a; }

    public void show() {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(1);
        root.setPadding(dp(16), dp(14), dp(16), dp(12));
        root.setBackgroundColor(Color.rgb(7, 11, 19));
        root.addView(t("هنا هتظهر السماعات وأجهزة البلوتوث المتصلة حاليًا فقط، ومش هنعرض الأجهزة المحفوظة أو القريبة غير المتصلة.", 13, 0xff9baabd));
        status = t("جاري التحقق من الاتصالات الحالية...", 13, 0xff00cdbf);
        root.addView(status);

        LinearLayout media = new LinearLayout(a);
        media.setGravity(Gravity.CENTER);
        addBtn(media, "السابق", KeyEvent.KEYCODE_MEDIA_PREVIOUS);
        addBtn(media, "تشغيل / إيقاف", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        addBtn(media, "التالي", KeyEvent.KEYCODE_MEDIA_NEXT);
        root.addView(media);
        root.addView(t("أوامر الوسائط تتحكم في مشغل الهاتف النشط. وظائف مثل ANC والشفافية تعتمد على دعم الشركة المصنّعة.", 11, 0xff9baabd));

        ScrollView sc = new ScrollView(a);
        list = new LinearLayout(a);
        list.setOrientation(1);
        sc.addView(list);
        root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1));

        dlg = new AlertDialog.Builder(a)
                .setTitle("السماعات والأجهزة المتصلة")
                .setView(root)
                .setPositiveButton("تحديث المتصل", null)
                .setNegativeButton("إغلاق", (d, w) -> stop())
                .create();
        dlg.setOnShowListener(v -> dlg.getButton(-1).setOnClickListener(x -> refreshConnected()));
        dlg.setOnDismissListener(v -> stop());
        dlg.show();
        refreshConnected();
    }

    private void refreshConnected() {
        if (!connectPerm()) { ask(); return; }
        BluetoothAdapter ad = adapter();
        if (ad == null || !ad.isEnabled()) {
            clearRows();
            status.setText("البلوتوث مغلق؛ فعّله لعرض الأجهزة المتصلة.");
            return;
        }
        closeProfiles();
        clearRows();
        connectedAddresses.clear();
        status.setText("جاري فحص اتصالات البلوتوث النشطة...");
        collecting = true;
        pendingProfiles = 0;
        requestProfile(ad, BluetoothProfile.A2DP);
        requestProfile(ad, BluetoothProfile.HEADSET);
        requestProfile(ad, BluetoothProfile.GATT);
        if (Build.VERSION.SDK_INT >= 33) requestProfile(ad, 22); // LE Audio
        h.postDelayed(() -> finishCollection(), 1800);
    }

    private void requestProfile(BluetoothAdapter ad, int profile) {
        pendingProfiles++;
        try {
            boolean accepted = ad.getProfileProxy(a, new BluetoothProfile.ServiceListener() {
                @Override public void onServiceConnected(int type, BluetoothProfile proxy) {
                    if (!collecting) { ad.closeProfileProxy(type, proxy); return; }
                    profiles.put(type, proxy);
                    try {
                        for (BluetoothDevice d : proxy.getConnectedDevices()) addConnected(d);
                    } catch (SecurityException ignored) { }
                    pendingProfiles--;
                    if (pendingProfiles <= 0) finishCollection();
                }
                @Override public void onServiceDisconnected(int type) {
                    BluetoothProfile old = profiles.remove(type);
                    if (old != null) try { ad.closeProfileProxy(type, old); } catch (Exception ignored) { }
                }
            }, profile);
            if (!accepted) pendingProfiles--;
        } catch (Exception e) { pendingProfiles--; }
    }

    private void addConnected(BluetoothDevice d) {
        if (d == null) return;
        try {
            String address = d.getAddress();
            if (address == null || !connectedAddresses.add(address)) return;
            String name = d.getName();
            if (name == null || name.trim().isEmpty()) name = "جهاز متصل";
            add(d, name);
        } catch (SecurityException ignored) { }
    }

    private void finishCollection() {
        if (!collecting) return;
        collecting = false;
        if (rows.isEmpty()) status.setText("لا توجد سماعات أو أجهزة بلوتوث متصلة حاليًا.");
        else status.setText("الأجهزة المتصلة الآن: " + rows.size());
    }

    private void clearRows() {
        rows.clear();
        if (list != null) list.removeAllViews();
    }

    private void add(BluetoothDevice d, String name) {
        TextView v = t("🎧 " + name + "\nالحالة: متصل الآن\nالشركة المحتملة: " + brand(name) + "\nالبطارية: اضغط لمحاولة القراءة", 13, 0xfff1f6fd);
        v.setPadding(dp(12), dp(12), dp(12), dp(12));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xff111927);
        bg.setCornerRadius(dp(13));
        v.setBackground(bg);
        rows.put(d.getAddress(), v);
        v.setOnClickListener(x -> battery(d, name));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(7);
        list.addView(v, p);
    }

    private String brand(String s) {
        String n = s.toLowerCase(Locale.ROOT);
        String[][] brands = {{"airpods","Apple"},{"beats","Beats"},{"galaxy buds","Samsung"},{"samsung","Samsung"},{"sony","Sony"},{"jbl","JBL"},{"bose","Bose"},{"soundcore","Soundcore"},{"anker","Anker"},{"huawei","Huawei"},{"freebuds","Huawei"},{"xiaomi","Xiaomi"},{"redmi","Xiaomi/Redmi"},{"oppo","OPPO"},{"enco","OPPO"},{"oneplus","OnePlus"},{"skullcandy","Skullcandy"},{"nothing","Nothing"},{"realme","realme"},{"earfun","EarFun"},{"edifier","Edifier"},{"jabra","Jabra"},{"sennheiser","Sennheiser"},{"marshall","Marshall"}};
        for (String[] x : brands) if (n.contains(x[0])) return x[1] + " (تخمين من الاسم)";
        return "غير محددة من الاسم";
    }

    private void battery(BluetoothDevice d, String name) {
        if (!connectPerm()) { ask(); return; }
        status.setText("محاولة قراءة بطارية " + name + " عبر خدمة BLE القياسية...");
        try {
            if (gatt != null) { gatt.close(); gatt = null; }
            gatt = d.connectGatt(a, false, new BluetoothGattCallback() {
                @Override public void onConnectionStateChange(BluetoothGatt g, int s, int state) {
                    if (state == BluetoothProfile.STATE_CONNECTED) g.discoverServices();
                    else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                        g.close();
                        if (gatt == g) gatt = null;
                    }
                }
                @Override public void onServicesDiscovered(BluetoothGatt g, int s) {
                    BluetoothGattService svc = g.getService(BS);
                    BluetoothGattCharacteristic c = svc == null ? null : svc.getCharacteristic(BL);
                    if (c == null) {
                        h.post(() -> status.setText("السماعة لا تعرض خدمة البطارية القياسية BLE؛ النسبة غير متاحة عبر هذا المسار."));
                        g.disconnect();
                    } else if (!g.readCharacteristic(c)) {
                        h.post(() -> status.setText("تعذر طلب مستوى البطارية"));
                        g.disconnect();
                    }
                }
                @Override public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic c, int s) {
                    if (BL.equals(c.getUuid()) && s == BluetoothGatt.GATT_SUCCESS) {
                        byte[] value = c.getValue();
                        int n = value == null || value.length == 0 ? -1 : (value[0] & 255);
                        h.post(() -> status.setText(n >= 0 && n <= 100 ? "نسبة بطارية " + name + ": " + n + "%" : "قراءة البطارية غير صالحة"));
                        g.disconnect();
                    }
                }
            }, BluetoothDevice.TRANSPORT_LE);
            h.postDelayed(() -> {
                if (gatt != null) {
                    status.setText("لم ترد السماعة بنسبة البطارية؛ قد لا تدعم القراءة القياسية.");
                    try { gatt.disconnect(); } catch (Exception ignored) { }
                }
            }, 9000);
        } catch (Exception e) {
            status.setText("تعذرت قراءة البطارية؛ قد لا تدعم السماعة اتصال BLE القياسي.");
        }
    }

    private void addBtn(LinearLayout row, String label, int code) {
        TextView b = t(label, 11, 0xffffffff);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(7), dp(9), dp(7), dp(9));
        b.setBackgroundColor(0xff183044);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(3), dp(6), dp(3), dp(6));
        row.addView(b, p);
        b.setOnClickListener(v -> {
            AudioManager m = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
            if (m != null) {
                long now = SystemClock.uptimeMillis();
                m.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0));
                m.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0));
                status.setText("أُرسل أمر الوسائط إلى مشغل الهاتف النشط");
            }
        });
    }

    private BluetoothAdapter adapter() {
        BluetoothManager m = (BluetoothManager) a.getSystemService(Context.BLUETOOTH_SERVICE);
        return m == null ? null : m.getAdapter();
    }

    private boolean connectPerm() {
        return Build.VERSION.SDK_INT < 31 || a.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    private void ask() {
        if (Build.VERSION.SDK_INT >= 31) a.requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, REQ);
        else status.setText("تعذر الوصول لاتصالات البلوتوث.");
    }

    public void onRequestPermissionsResult(int c, String[] p, int[] g) {
        if (c != REQ) return;
        boolean ok = g.length > 0;
        for (int x : g) ok &= x == PackageManager.PERMISSION_GRANTED;
        if (ok) refreshConnected();
        else if (status != null) status.setText("لم تُمنح صلاحية عرض الأجهزة المتصلة.");
    }

    private void closeProfiles() {
        BluetoothAdapter ad = adapter();
        if (ad != null) for (Map.Entry<Integer, BluetoothProfile> e : profiles.entrySet()) {
            try { ad.closeProfileProxy(e.getKey(), e.getValue()); } catch (Exception ignored) { }
        }
        profiles.clear();
    }

    private TextView t(String s, int size, int color) {
        TextView v = new TextView(a);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.RIGHT);
        v.setLineSpacing(dp(3), 1);
        return v;
    }

    private int dp(int n) { return Math.round(n * a.getResources().getDisplayMetrics().density); }

    private void stop() {
        collecting = false;
        h.removeCallbacksAndMessages(null);
        if (gatt != null) {
            try { gatt.disconnect(); } catch (Exception ignored) { }
            try { gatt.close(); } catch (Exception ignored) { }
            gatt = null;
        }
        closeProfiles();
    }
}