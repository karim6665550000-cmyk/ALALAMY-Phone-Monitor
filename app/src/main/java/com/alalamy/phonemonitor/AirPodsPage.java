package com.alalamy.phonemonitor;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class AirPodsPage {
    private final Activity activity;
    private AlertDialog dialog;
    private LinearLayout results;
    private TextView status;
    private BluetoothLeScanner scanner;
    private ScanCallback callback;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, String> found = new LinkedHashMap<>();
    private static final int REQUEST_SCAN = 8301;
    private final int white = Color.rgb(241,246,253);
    private final int muted = Color.rgb(151,166,187);
    private final int accent = Color.rgb(0,205,190);

    public AirPodsPage(Activity activity) { this.activity = activity; }

    public void show() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(16));
        root.setBackgroundColor(Color.rgb(7,11,19));
        TextView intro = text("قرّب السماعة من الهاتف وافتح علبتها أو أخرجها من العلبة، ثم ابدأ البحث. قد لا تعلن بعض السماعات عن اسمها أثناء الفحص.", 13, muted);
        root.addView(intro);
        status = text("جاهز للبحث عن سماعات Bluetooth القريبة", 14, accent);
        LinearLayout.LayoutParams sp = wrap(); sp.topMargin=dp(14); root.addView(status,sp);
        ScrollView scroll = new ScrollView(activity);
        results = new LinearLayout(activity); results.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1,0,1); rp.topMargin=dp(12);
        scroll.addView(results); root.addView(scroll,rp);
        dialog = new AlertDialog.Builder(activity).setTitle("التعرّف على AirPods")
                .setView(root)
                .setPositiveButton("بدء البحث", null)
                .setNeutralButton("إيقاف", (d,w)->stopScan())
                .setNegativeButton("إغلاق", (d,w)->stopScan()).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> beginScan()));
        dialog.setOnDismissListener(d -> stopScan());
        dialog.show();
    }

    private void beginScan() {
        if (!hasPermissions()) {
            if (Build.VERSION.SDK_INT >= 31) {
                activity.requestPermissions(new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT}, REQUEST_SCAN);
            } else {
                activity.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_SCAN);
            }
            status.setText("اسمح بصلاحية البحث عن الأجهزة القريبة لبدء الفحص");
            return;
        }
        BluetoothManager manager = (BluetoothManager) activity.getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
        if (adapter == null || !adapter.isEnabled()) {
            status.setText("فعّل Bluetooth من إعدادات الهاتف ثم أعد البحث");
            return;
        }
        stopScan();
        found.clear(); results.removeAllViews();
        scanner = adapter.getBluetoothLeScanner();
        if (scanner == null) { status.setText("الفحص القريب غير مدعوم على هذا الجهاز"); return; }
        callback = new ScanCallback() {
            @Override public void onScanResult(int callbackType, ScanResult result) {
                BluetoothDevice device = result.getDevice();
                String name = null;
                try { name = device.getName(); } catch (SecurityException ignored) {}
                if (name == null || name.trim().isEmpty()) name = result.getScanRecord() == null ? null : result.getScanRecord().getDeviceName();
                if (name == null || name.trim().isEmpty()) return;
                String address = "جهاز قريب";
                try { address = device.getAddress(); } catch (SecurityException ignored) {}
                String key = address;
                String model = identify(name);
                String detail = "الاسم: " + name + "\nالتصنيف: " + model + "\nقوة الإشارة: " + result.getRssi() + " dBm\nالمعرّف: " + mask(address);
                if (!found.containsKey(key)) {
                    found.put(key, detail);
                    addResult(detail);
                }
                status.setText("تم العثور على " + found.size() + " جهاز/سماعة • البحث مستمر...");
            }
            @Override public void onScanFailed(int errorCode) {
                status.setText("تعذر بدء البحث (رمز " + errorCode + "). جرّب تفعيل Bluetooth.");
            }
        };
        try {
            scanner.startScan(callback);
            status.setText("جاري البحث لمدة 12 ثانية...");
            handler.postDelayed(() -> {
                stopScan();
                status.setText(found.isEmpty() ? "لم تظهر سماعة معلنة عن اسمها. قرّبها وافتح العلبة ثم أعد البحث." : "انتهى البحث • الأجهزة الظاهرة: " + found.size());
            },12000);
        } catch (SecurityException e) {
            status.setText("صلاحية Bluetooth غير متاحة. امنح الصلاحية ثم أعد المحاولة.");
        } catch (Exception e) {
            status.setText("تعذر تشغيل البحث على هذا الجهاز.");
        }
    }

    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode != REQUEST_SCAN) return;
        boolean ok = grantResults.length > 0;
        for (int result : grantResults) ok &= result == PackageManager.PERMISSION_GRANTED;
        if (ok) beginScan();
        else if (status != null) status.setText("لم تُمنح صلاحية البحث؛ لن يتم فحص الأجهزة القريبة.");
    }

    private boolean hasPermissions() {
        if (Build.VERSION.SDK_INT >= 31)
            return activity.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                    && activity.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        return activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private String identify(String name) {
        String n = name.toLowerCase(Locale.ROOT).replace(" ", "");
        if (n.contains("airpodsmax")) return "Apple AirPods Max (حسب الاسم المعلن)";
        if (n.contains("airpodspro")) return "Apple AirPods Pro (حسب الاسم المعلن)";
        if (n.contains("airpods4")) return "Apple AirPods 4 (حسب الاسم المعلن)";
        if (n.contains("airpods3")) return "Apple AirPods 3 (حسب الاسم المعلن)";
        if (n.contains("airpods2")) return "Apple AirPods 2 (حسب الاسم المعلن)";
        if (n.contains("airpods")) return "Apple AirPods • الجيل غير محدد";
        if (n.contains("beats")) return "سماعة Beats";
        return "سماعة Bluetooth • لا يمكن تأكيد أنها AirPods من الاسم وحده";
    }

    private String mask(String address) {
        if (address == null || address.length() < 5) return "غير متاح";
        return "••:••:••:" + address.substring(address.length()-5);
    }

    private void addResult(String detail) {
        TextView item = text(detail, 13, white);
        item.setPadding(dp(14),dp(12),dp(14),dp(12));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(Color.rgb(17,25,39)); bg.setCornerRadius(dp(14));
        item.setBackground(bg);
        LinearLayout.LayoutParams p=wrap(); p.bottomMargin=dp(8); results.addView(item,p);
    }

    private TextView text(String value,int size,int color) {
        TextView t=new TextView(activity); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.RIGHT); t.setLineSpacing(dp(3),1f); return t;
    }
    private int dp(int v){return Math.round(v*activity.getResources().getDisplayMetrics().density);}
    private LinearLayout.LayoutParams wrap(){return new LinearLayout.LayoutParams(-1,-2);}
    private void stopScan() {
        handler.removeCallbacksAndMessages(null);
        if(scanner!=null && callback!=null) try { scanner.stopScan(callback); } catch(Exception ignored) {}
        callback=null; scanner=null;
    }
}
