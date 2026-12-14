package com.alalamy.phonemonitor;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.provider.ContactsContract;
import android.net.wifi.p2p.WifiP2pConfig;
import android.net.wifi.p2p.WifiP2pDevice;
import android.net.wifi.p2p.WifiP2pDeviceList;
import android.net.wifi.p2p.WifiP2pInfo;
import android.net.wifi.p2p.WifiP2pGroup;
import android.net.wifi.p2p.WifiP2pManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.UUID;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import java.util.HashMap;
import java.util.Map;

/** Direct, user-approved peer-to-peer file transfer over Wi-Fi Direct only. */
public class FileTransferPage {
    private static final int PICK_SEND = 7101, PICK_SAVE = 7105, ENABLE_BT = 7104;
    private static final int PORT = 8988;
    private static final String QR_PREFIX = "ALALAMY-WIFI-DIRECT:";
    private String pendingQrDeviceAddress;
    private boolean waitingForQrPeer;
    private static final UUID BT_UUID = UUID.fromString("7a4f1c20-4d7b-4e3d-9c62-5d11b8d4a921");
    private final Activity activity;
    private final Handler main = new Handler(Looper.getMainLooper());
    private Dialog dialog;
    private TextView status, devicesText, progressText;
    private LinearLayout deviceList;
    private WifiP2pManager wifiManager;
    private WifiP2pManager.Channel wifiChannel;
    private BroadcastReceiver wifiReceiver, btReceiver;
    private boolean wifiReceiverRegistered, btReceiverRegistered;
    private final ArrayList<WifiP2pDevice> wifiPeers = new ArrayList<>();
    private final ArrayList<BluetoothDevice> bluetoothPeers = new ArrayList<>();
    private BluetoothAdapter bluetooth;
    private volatile Socket activeSocket;
    private volatile BluetoothSocket activeBluetoothSocket;
    private volatile boolean closed;
    private volatile boolean manualDisconnect;
    private Thread serverThread;
    private Thread bluetoothServerThread;
    private BluetoothServerSocket listeningBluetoothServer;
    private java.net.ServerSocket listeningTcpServer;
    private File receivedTemp;
    private String receivedName;
    private volatile CountDownLatch receiveDecision;
    private volatile long lastProgressAt;
    private int pendingPermissionAction = 0;
    private String pendingSendCategory;

    public FileTransferPage(Activity activity) { this.activity = activity; }

    private LinearLayout screenRoot;
    private LinearLayout pageContent;

    public void show() {
        closed = false;
        screenRoot = new LinearLayout(activity);
        screenRoot.setOrientation(LinearLayout.VERTICAL);
        screenRoot.setPadding(dp(18), dp(18), dp(18), dp(18));
        screenRoot.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff171923, 0xff08090e, 0xff030407}));
        pageContent = new LinearLayout(activity);
        pageContent.setOrientation(LinearLayout.VERTICAL);
        pageContent.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.addView(pageContent);
        screenRoot.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        dialog = new AlertDialog.Builder(activity).setTitle("فخرى العالمى • EasyShare")
                .setView(screenRoot).setNegativeButton("إغلاق", (d,w) -> cleanup()).create();
        dialog.setOnDismissListener(d -> cleanup());
        dialog.show();
        dialog.getWindow().setLayout(-1, (int)(activity.getResources().getDisplayMetrics().heightPixels * 0.90f));
        showLanding();
        setupWifiDirect();
    }

    private void showLanding() {
        pageContent.removeAllViews();
        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setOrientation(LinearLayout.HORIZONTAL);
        TextView brand = label("ALALAMY", 27, Color.WHITE, true);
        brand.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        top.addView(brand, new LinearLayout.LayoutParams(0, dp(58), 1));
        TextView mark = label("⋮     ▣     ◉", 23, 0xffd9e0ec, true);
        mark.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        top.addView(mark, new LinearLayout.LayoutParams(-2, dp(58)));
        pageContent.addView(top);
        TextView eyebrow = label("نقل البيانات • مشاركة سريعة بين الأجهزة", 13, 0xffaeb8c9, false);
        eyebrow.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams ep = matchWrap(); ep.topMargin = dp(145);
        pageContent.addView(eyebrow, ep);
        TextView headline = label("انقل بياناتك بكفاءة بين الأجهزة.", 25, Color.WHITE, true);
        headline.setGravity(Gravity.RIGHT);
        headline.setLineSpacing(dp(5), 1f);
        LinearLayout.LayoutParams hp = matchWrap(); hp.topMargin = dp(12); hp.bottomMargin = dp(30);
        pageContent.addView(headline, hp);
        addFeatureCard("استنساخ الجهاز", "ترحيل الصور والفيديو وجهات الاتصال والملفات",
                0xff04c6d0, 0xff00aebc, "⟲", () -> showCloneOptions());
        addFeatureCard("نقل الملفات", "إرسال واستقبال الملفات بين هاتفين",
                0xff91a7ff, 0xff718be9, "‹", () -> showTransferWorkspace());
        TextView footer = label("فخرى العالمى  •  نقل مباشر بعد موافقة الطرفين", 11, 0xff78869a, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = matchWrap(); fp.topMargin = dp(24);
        pageContent.addView(footer, fp);
    }

    private void addFeatureCard(String title, String subtitle, int first, int second,
                                String symbol, Runnable action) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(22), dp(20), dp(22), dp(20));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{first, second});
        bg.setCornerRadius(dp(28));
        card.setBackground(bg);
        card.setElevation(dp(5));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> action.run());
        TextView arrow = label(symbol, 25, Color.WHITE, true);
        arrow.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        card.addView(arrow, new LinearLayout.LayoutParams(-1, dp(34)));
        TextView name = label(title, 25, Color.WHITE, true);
        name.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams np = matchWrap(); np.topMargin = dp(8);
        card.addView(name, np);
        TextView detail = label(subtitle, 13, 0xfff0f5ff, false);
        detail.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams detailParams = matchWrap(); detailParams.topMargin = dp(7);
        card.addView(detail, detailParams);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, dp(148));
        cp.bottomMargin = dp(18);
        pageContent.addView(card, cp);
    }

    private void showCloneOptions() {
        LinearLayout choices = new LinearLayout(activity);
        choices.setOrientation(LinearLayout.VERTICAL);
        choices.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        choices.setPadding(dp(20), dp(12), dp(20), dp(8));

        TextView hint = label("اختَر نوع البيانات التي تريد نقلها إلى الهاتف الآخر. يجب الاتصال بالهاتف الآخر أولاً.", 14, 0xffd8e1ee, false);
        hint.setGravity(Gravity.RIGHT);
        hint.setPadding(0, 0, 0, dp(12));
        choices.addView(hint, matchWrap());

        AlertDialog chooser = new AlertDialog.Builder(activity)
                .setTitle("استنساخ الجهاز")
                .setView(choices)
                .setNegativeButton("إلغاء", null)
                .create();

        addCloneChoice(choices, "الصور والفيديو والصوت", "media", chooser);
        addCloneChoice(choices, "جهات الاتصال", "contacts", chooser);
        addCloneChoice(choices, "المستندات والملفات", "documents", chooser);
        addCloneChoice(choices, "كل أنواع الملفات", "all", chooser);
        chooser.show();
    }

    private void addCloneChoice(LinearLayout parent, String title, String category, AlertDialog chooser) {
        TextView choice = label("›    " + title, 16, Color.WHITE, true);
        choice.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        choice.setPadding(dp(16), dp(15), dp(16), dp(15));
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xff192d40);
        background.setCornerRadius(dp(14));
        choice.setBackground(background);
        LinearLayout.LayoutParams params = matchWrap();
        params.bottomMargin = dp(9);
        parent.addView(choice, params);
        choice.setClickable(true);
        choice.setFocusable(true);
        choice.setOnClickListener(v -> {
            chooser.dismiss();
            if (activeSocket == null && activeBluetoothSocket == null) {
                showTransferWorkspace();
                setStatus("اتصل بالهاتف الآخر أولاً، ثم اختر نوع البيانات مرة أخرى");
                return;
            }
            if ("contacts".equals(category)) exportContacts();
            else chooseFiles(category);
        });
    }

    private void showTransferWorkspace() {
        pageContent.removeAllViews();
        TextView back = label("‹   الرئيسية", 15, 0xff00d6c0, true);
        back.setGravity(Gravity.RIGHT);
        back.setPadding(0, dp(8), 0, dp(14));
        back.setOnClickListener(v -> showLanding());
        pageContent.addView(back);
        addText(pageContent, "نقل الملفات", 25, Color.WHITE, true);
        addText(pageContent, "يبقى الاتصال مفتوحًا بين عمليات النقل حتى تضغط «قطع الاتصال».", 13, 0xff9aaabe, false);
        status = addText(pageContent, "الحالة: غير متصل", 14, 0xff00d6c0, true);
        progressText = addText(pageContent, "جاهز للاتصال", 12, 0xff9aaabe, false);
        addText(pageContent, "اختر طريقة النقل", 17, Color.WHITE, true);
        addFeatureCard("إرسال الملفات", "افتح قارئ QR وامسح رمز هاتف الاستقبال",
                0xff267dca, 0xff174b91, "▦", () -> startQrScanner());
        addFeatureCard("استقبال الملفات", "أنشئ رمز QR ليقوم الهاتف الآخر بمسحه",
                0xff087f78, 0xff07534f, "▣", () -> startWifiServerIfOwner());
        addText(pageContent, "أجهزة الاستقبال القريبة", 17, Color.WHITE, true);
        deviceList = new LinearLayout(activity);
        deviceList.setOrientation(LinearLayout.VERTICAL);
        pageContent.addView(deviceList);
        addText(pageContent, "إرسال البيانات", 17, Color.WHITE, true);
        addButton(pageContent, "إرسال الصور والفيديو والصوت", () -> startSendFlow("media"));
        addButton(pageContent, "إرسال جهات الاتصال", () -> startSendFlow("contacts"));
        addButton(pageContent, "إرسال المستندات والملفات", () -> startSendFlow("documents"));
        addButton(pageContent, "إرسال أي نوع من الملفات", () -> startSendFlow("all"));
        addButton(pageContent, "قطع الاتصال يدويًا", () -> disconnect());
        addText(pageContent, "النقل يتم مباشرة بين الجهازين. الملفات المستلمة لا تُفتح تلقائيًا، ويمكنك اختيار مكان حفظها.", 12, 0xff9aaabe, false);
        refreshDevices();
    }

    private void setupWifiDirect() {
        wifiManager = (WifiP2pManager) activity.getSystemService(Context.WIFI_P2P_SERVICE);
        if (wifiManager == null) { setStatus("Wi-Fi Direct غير مدعوم على هذا الهاتف"); return; }
        wifiChannel = wifiManager.initialize(activity, Looper.getMainLooper(), () -> setStatus("انقطع اتصال Wi-Fi Direct بالنظام"));
        wifiReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION.equals(action)) {
                    if (hasWifiPermission()) wifiManager.requestPeers(wifiChannel, peers -> showWifiPeers(peers));
                } else if (WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION.equals(action)) {
                    if (hasWifiPermission()) wifiManager.requestConnectionInfo(wifiChannel, info -> onWifiConnection(info));
                } else if (WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION.equals(action)) {
                    int state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1);
                    setStatus(state == WifiP2pManager.WIFI_P2P_STATE_ENABLED ? "Wi-Fi Direct جاهز" : "فعّل Wi-Fi من إعدادات الهاتف");
                }
            }
        };
        IntentFilter filter = new IntentFilter();
        filter.addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION);
        filter.addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION);
        filter.addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION);
        try {
            if (Build.VERSION.SDK_INT >= 33) activity.registerReceiver(wifiReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            else activity.registerReceiver(wifiReceiver, filter);
            wifiReceiverRegistered = true;
        } catch (Exception ignored) { }
    }

    private boolean hasWifiPermission() {
        if (Build.VERSION.SDK_INT >= 33)
            return activity.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED;
        if (Build.VERSION.SDK_INT >= 23)
            return activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        return true;
    }

    private void startSendFlow(String category) {
        if (activeSocket != null || activeBluetoothSocket != null) {
            openPendingSend(category);
            return;
        }
        pendingSendCategory = category;
        startCombinedDiscovery();
    }

    private void startCombinedDiscovery() {
        if (!hasWifiPermission()) {
            String permission = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.NEARBY_WIFI_DEVICES : Manifest.permission.ACCESS_FINE_LOCATION;
            pendingPermissionAction = 5;
            activity.requestPermissions(new String[]{permission}, 7110);
            setStatus("اسمح بصلاحية الأجهزة القريبة لبدء البحث عن الهواتف");
            return;
        }
        setStatus("جارٍ البحث عن أجهزة استقبال الملفات عبر Wi-Fi Direct…");
        startWifiDiscovery();
    }

    private void openPendingSend(String category) {
        if (category == null) return;
        pendingSendCategory = null;
        main.post(() -> {
            if ("contacts".equals(category)) exportContacts();
            else chooseFiles(category);
        });
    }

    private void startWifiDiscovery() {
        if (wifiManager == null) { setupWifiDirect(); if (wifiManager == null) return; }
        if (!hasWifiPermission()) {
            String permission = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.NEARBY_WIFI_DEVICES : Manifest.permission.ACCESS_FINE_LOCATION;
            pendingPermissionAction = 1;
            activity.requestPermissions(new String[]{permission}, 7110);
            setStatus("اسمح بصلاحية الأجهزة القريبة ثم اضغط بحث مرة أخرى");
            return;
        }
        setStatus("جارٍ البحث عن أجهزة Wi-Fi Direct…");
        wifiManager.discoverPeers(wifiChannel, new WifiP2pManager.ActionListener() {
            public void onSuccess() { setStatus("بدأ البحث عن أجهزة Wi-Fi Direct"); }
            public void onFailure(int reason) { setStatus("تعذر البحث. تحقق من تشغيل Wi-Fi والصلاحية."); }
        });
    }

    private void showWifiPeers(WifiP2pDeviceList list) {
        wifiPeers.clear();
        wifiPeers.addAll(list.getDeviceList());
        refreshDevices();
    }

    private void onWifiConnection(WifiP2pInfo info) {
        if (info == null) return;
        if (!info.groupFormed) {
            setStatus("لا يوجد اتصال Wi-Fi Direct حاليًا؛ يمكنك بدء استقبال جديد أو البحث.");
            return;
        }
        if (info.isGroupOwner) {
            setStatus("متصل عبر Wi-Fi Direct • هذا الهاتف يستقبل ويمكن إعادة الاتصال به.");
            startTcpServer();
        } else if (info.groupOwnerAddress != null) {
            setStatus("متصل عبر Wi-Fi Direct • جارٍ فتح قناة النقل");
            if (activeSocket == null || activeSocket.isClosed()) connectTcpClient(info.groupOwnerAddress.getHostAddress());
        }
    }

    private void startWifiServerIfOwner() {
        if (wifiManager == null) { setupWifiDirect(); }
        if (wifiManager == null) { setStatus("Wi-Fi Direct غير مدعوم على هذا الهاتف"); return; }
        if (!hasWifiPermission()) {
            String permission = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.NEARBY_WIFI_DEVICES : Manifest.permission.ACCESS_FINE_LOCATION;
            pendingPermissionAction = 6;
            activity.requestPermissions(new String[]{permission}, 7110);
            setStatus("اسمح بصلاحية الأجهزة القريبة لتشغيل الاستقبال");
            return;
        }
        setStatus("جارٍ فحص اتصال Wi-Fi Direct الحالي…");
        wifiManager.requestConnectionInfo(wifiChannel, info -> {
            if (info != null && info.groupFormed && info.isGroupOwner) {
                setStatus("اتصال Wi-Fi Direct موجود بالفعل؛ إعادة استخدامه للاستقبال.");
                startTcpServer();
            } else if (info != null && info.groupFormed) {
                setStatus("الهاتف متصل بمجموعة Wi-Fi Direct كجهاز مرسل؛ استخدم الهاتف الآخر للاستقبال.");
            } else {
                createReceiverGroup(0);
            }
        });
    }

    private void createReceiverGroup(int retry) {
        if (closed || wifiManager == null || wifiChannel == null) return;
        wifiManager.createGroup(wifiChannel, new WifiP2pManager.ActionListener() {
            @Override public void onSuccess() {
                setStatus("الهاتف جاهز للاستقبال عبر Wi-Fi Direct. ابحث عنه من الهاتف الآخر.");
                startTcpServer();
            }
            @Override public void onFailure(int reason) {
                wifiManager.requestConnectionInfo(wifiChannel, info -> {
                    if (info != null && info.groupFormed && info.isGroupOwner) {
                        setStatus("الهاتف جاهز للاستقبال عبر Wi-Fi Direct.");
                        startTcpServer();
                        return;
                    }
                    if (reason == 2 && retry == 0) {
                        setStatus("خدمة Wi-Fi Direct مشغولة؛ جارٍ إنهاء الاتصال السابق وإعادة المحاولة…");
                        wifiManager.removeGroup(wifiChannel, new WifiP2pManager.ActionListener() {
                            @Override public void onSuccess() {
                                main.postDelayed(() -> createReceiverGroup(1), 1200);
                            }
                            @Override public void onFailure(int removeReason) {
                                main.postDelayed(() -> createReceiverGroup(1), 1800);
                            }
                        });
                    } else if (reason == 2) {
                        setStatus("Wi-Fi Direct ما زالت مشغولة. افصل أي اتصال Wi-Fi Direct قديم من إعدادات الهاتف ثم أعد المحاولة.");
                    } else if (reason == 1) {
                        setStatus("هذا الهاتف لا يدعم Wi-Fi Direct؛ لا تتوفر وسيلة نقل بديلة داخل التطبيق.");
                    } else {
                        setStatus("تعذر تشغيل استقبال Wi-Fi Direct (رمز " + reason + "). تأكد من تشغيل Wi-Fi ثم أعد المحاولة.");
                    }
                });
            }
        });
    }

    private void startQrScanner() {
        try {
            ScanOptions options = new ScanOptions();
            options.setDesiredBarcodeFormats(ScanOptions.QR_CODE);
            options.setPrompt("وجّه الكاميرا إلى رمز الاستقبال في الهاتف الآخر");
            options.setBeepEnabled(false);
            options.setOrientationLocked(true);
            options.setCaptureActivity(com.journeyapps.barcodescanner.CaptureActivity.class);
            new com.journeyapps.barcodescanner.ScanContract() {
            };
            new com.journeyapps.barcodescanner.ScanContract();
            new com.journeyapps.barcodescanner.ScanContract();
            com.journeyapps.barcodescanner.IntentIntegrator integrator =
                    new com.journeyapps.barcodescanner.IntentIntegrator(activity);
            integrator.setDesiredBarcodeFormats(com.journeyapps.barcodescanner.IntentIntegrator.QR_CODE);
            integrator.setPrompt("وجّه الكاميرا إلى رمز الاستقبال في الهاتف الآخر");
            integrator.setBeepEnabled(false);
            integrator.setOrientationLocked(true);
            integrator.initiateScan();
        } catch (Exception e) {
            setStatus("تعذر فتح قارئ QR: " + (e.getMessage() == null ? "خطأ بالكاميرا" : e.getMessage()));
        }
    }

    private void showReceiverQrWhenReady() {
        if (wifiManager == null || wifiChannel == null) return;
        wifiManager.requestGroupInfo(wifiChannel, group -> {
            if (group == null || group.getOwner() == null || group.getOwner().deviceAddress == null
                    || group.getOwner().deviceAddress.isEmpty()) {
                setStatus("تم تجهيز الاستقبال، لكن تعذر قراءة عنوان Wi-Fi Direct لإنشاء QR. أعد تشغيل الاستقبال.");
                return;
            }
            String address = group.getOwner().deviceAddress;
            String payload = QR_PREFIX + address;
            main.post(() -> showQrDialog(payload, address));
        });
    }

    private void showQrDialog(String payload, String address) {
        try {
            Map<EncodeHintType,Object> hints = new HashMap<>();
            hints.put(EncodeHintType.MARGIN, 2);
            BitMatrix matrix = new MultiFormatWriter().encode(payload, BarcodeFormat.QR_CODE, 720, 720, hints);
            Bitmap bitmap = Bitmap.createBitmap(720, 720, Bitmap.Config.RGB_565);
            for (int x=0;x<720;x++) for (int y=0;y<720;y++)
                bitmap.setPixel(x,y,matrix.get(x,y) ? Color.BLACK : Color.WHITE);
            ImageView qr = new ImageView(activity);
            qr.setImageBitmap(bitmap);
            qr.setAdjustViewBounds(true);
            qr.setScaleType(ImageView.ScaleType.FIT_CENTER);
            LinearLayout box = new LinearLayout(activity);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            box.setPadding(dp(20),dp(16),dp(20),dp(12));
            box.addView(qr,new LinearLayout.LayoutParams(dp(280),dp(280)));
            TextView caption = label("افتح «إرسال الملفات» في الهاتف الآخر وامسح هذا الرمز.\nاترك هذه الشاشة مفتوحة حتى يكتمل الاتصال.",14,0xffd8e1ee,true);
            caption.setGravity(Gravity.CENTER);
            box.addView(caption,matchWrap());
            new AlertDialog.Builder(activity).setTitle("رمز استقبال ALALAMY")
                    .setView(box).setNegativeButton("إخفاء",null).show();
            setStatus("رمز الاستقبال جاهز للمسح • " + address);
        } catch (Exception e) {
            setStatus("تعذر إنشاء رمز QR: " + e.getMessage());
        }
    }

    private void handleScannedQr(String contents) {
        if (contents == null || !contents.startsWith(QR_PREFIX)) {
            setStatus("رمز QR غير صالح. امسح رمز استقبال ALALAMY من الهاتف الآخر.");
            return;
        }
        String address = contents.substring(QR_PREFIX.length()).trim();
        if (!address.matches("(?i)[0-9a-f]{2}(:[0-9a-f]{2}){5}")) {
            setStatus("بيانات رمز الاستقبال غير صحيحة؛ أعد المسح.");
            return;
        }
        pendingQrDeviceAddress = address;
        waitingForQrPeer = true;
        setStatus("تمت قراءة رمز الاستقبال. جارٍ البحث عن الهاتف المطابق عبر Wi-Fi Direct…");
        startWifiDiscovery();
    }

    private void startTcpServer() {
        if (serverThread != null && serverThread.isAlive()) {
            setStatus("خادم Wi-Fi Direct يعمل بالفعل وجاهز لاتصال جديد.");
            return;
        }
        serverThread = new Thread(() -> {
            try (java.net.ServerSocket server = new java.net.ServerSocket()) {
                server.setReuseAddress(true);
                server.bind(new InetSocketAddress(PORT));
                listeningTcpServer = server;
                setStatus("خادم Wi-Fi Direct جاهز؛ يمكن إعادة الاتصال وإرسال ملفات متعددة.");
                while (!closed && !server.isClosed()) {
                    Socket socket = null;
                    try {
                        socket = server.accept();
                        manualDisconnect = false;
                        configureSocket(socket);
                        activeSocket = socket;
                        openPendingSend(pendingSendCategory);
                        receiveFrom(socket.getInputStream());
                    } catch (Exception connectionError) {
                        if (!closed) setStatus("انتهى اتصال Wi-Fi Direct؛ الخادم ما زال جاهزًا لمحاولة جديدة.");
                    } finally {
                        try { if (socket != null) socket.close(); } catch (Exception ignored) { }
                        if (activeSocket == socket) activeSocket = null;
                    }
                }
            } catch (Exception e) {
                if (!closed) setStatus("تعذر تشغيل خادم Wi-Fi Direct: " + e.getMessage());
            } finally {
                listeningTcpServer = null;
                serverThread = null;
            }
        }, "alalamy-wifi-server");
        serverThread.start();
    }

    private void connectTcpClient(String host) {
        new Thread(() -> {
            Socket socket = null;
            try {
                socket = new Socket();
                socket.connect(new InetSocketAddress(host, PORT), 12000);
                configureSocket(socket);
                manualDisconnect = false;
                activeSocket = socket;
                setStatus("تم الاتصال عبر Wi-Fi Direct");
                openPendingSend(pendingSendCategory);
                receiveFrom(socket.getInputStream());
            } catch (Exception e) {
                if (!manualDisconnect) setStatus("تعذر فتح قناة Wi-Fi Direct: " + (e.getMessage() == null ? "خطأ اتصال" : e.getMessage()));
            } finally {
                try { if (socket != null) socket.close(); } catch (Exception ignored) { }
                if (activeSocket == socket) activeSocket = null;
            }
        }, "alalamy-wifi-client").start();
    }

    private void setupBluetoothReceiver() {
        bluetooth = BluetoothAdapter.getDefaultAdapter();
        if (bluetooth == null) { setStatus("Bluetooth غير مدعوم"); return; }
        btReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (BluetoothDevice.ACTION_FOUND.equals(intent.getAction())) {
                    BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                    if (device != null && !containsBt(device)) { bluetoothPeers.add(device); refreshDevices(); }
                } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(intent.getAction())) {
                    setStatus("انتهى البحث عن أجهزة Bluetooth");
                }
            }
        };
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        try {
            if (Build.VERSION.SDK_INT >= 33) activity.registerReceiver(btReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            else activity.registerReceiver(btReceiver, filter);
            btReceiverRegistered = true;
        } catch (Exception ignored) { }
    }

    private boolean hasBtScanPermission() {
        if (Build.VERSION.SDK_INT >= 31) {
            return activity.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                    && activity.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        }
        return Build.VERSION.SDK_INT < 23
                || activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasBtServerPermission() {
        return Build.VERSION.SDK_INT < 31
                || (activity.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                && activity.checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED);
    }

    private void startBluetoothDiscovery() {
        if (bluetooth == null) { setStatus("Bluetooth غير متاح"); return; }
        if (!hasBtScanPermission()) {
            if (Build.VERSION.SDK_INT >= 31) {
                pendingPermissionAction = 2;
                activity.requestPermissions(new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT}, 7111);
            } else {
                pendingPermissionAction = 2;
                activity.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 7111);
            }
            setStatus("اسمح بصلاحية Bluetooth أو الموقع المطلوبة لإصدار Android ثم اضغط البحث مرة أخرى");
            return;
        }
        if (!bluetooth.isEnabled()) {
            pendingPermissionAction = 2;
            activity.startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), ENABLE_BT);
            return;
        }
        bluetoothPeers.clear();
        try {
            bluetoothPeers.addAll(bluetooth.getBondedDevices());
            if (bluetooth.isDiscovering()) bluetooth.cancelDiscovery();
            bluetooth.startDiscovery();
            setStatus("جارٍ البحث عن أجهزة Bluetooth. اختر جهازًا من القائمة.");
            refreshDevices();
        } catch (SecurityException e) { setStatus("صلاحية Bluetooth غير متاحة"); }
    }

    private boolean containsBt(BluetoothDevice candidate) {
        for (BluetoothDevice d : bluetoothPeers) if (d.getAddress().equals(candidate.getAddress())) return true;
        return false;
    }

    private void startBluetoothServer() {
        if (bluetooth == null) { setStatus("Bluetooth غير مدعوم"); return; }
        if (!hasBtServerPermission()) {
            pendingPermissionAction = 3;
            activity.requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE}, 7111);
            setStatus("اسمح بصلاحية Bluetooth ثم اضغط استقبال مرة أخرى");
            return;
        }
        if (!bluetooth.isEnabled()) {
            pendingPermissionAction = 3;
            activity.startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), ENABLE_BT);
            return;
        }
        Intent discoverable = new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
        discoverable.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300);
        activity.startActivity(discoverable);
        if (bluetoothServerThread != null && bluetoothServerThread.isAlive()) {
            setStatus("استقبال Bluetooth يعمل بالفعل وجاهز لاتصال جديد.");
            return;
        }
        bluetoothServerThread = new Thread(() -> {
            try (BluetoothServerSocket server = bluetooth.listenUsingRfcommWithServiceRecord("ALALAMY Phone Transfer", BT_UUID)) {
                listeningBluetoothServer = server;
                setStatus("Bluetooth جاهز؛ يمكن استقبال اتصال جديد بعد كل عملية نقل.");
                while (!closed) {
                    BluetoothSocket socket = null;
                    try {
                        socket = server.accept();
                        manualDisconnect = false;
                        activeBluetoothSocket = socket;
                        setStatus("تم الاتصال عبر Bluetooth");
                        openPendingSend(pendingSendCategory);
                        receiveFrom(socket.getInputStream());
                    } catch (Exception connectionError) {
                        if (!closed) setStatus("انتهى اتصال Bluetooth؛ الاستقبال ما زال جاهزًا.");
                    } finally {
                        try { if (socket != null) socket.close(); } catch (Exception ignored) { }
                        if (activeBluetoothSocket == socket) activeBluetoothSocket = null;
                    }
                }
            } catch (Exception e) { if (!closed) setStatus("تعذر استقبال Bluetooth: " + e.getMessage()); }
            finally { listeningBluetoothServer = null; bluetoothServerThread = null; }
        }, "alalamy-bt-server");
        bluetoothServerThread.start();
    }

    private void connectBluetooth(BluetoothDevice device) {
        if (bluetooth.isDiscovering()) bluetooth.cancelDiscovery();
        new Thread(() -> {
            BluetoothSocket socket = null;
            try {
                socket = device.createRfcommSocketToServiceRecord(BT_UUID);
                socket.connect();
                manualDisconnect = false;
                activeBluetoothSocket = socket;
                setStatus("متصل عبر Bluetooth مع " + safeName(device));
                openPendingSend(pendingSendCategory);
                receiveFrom(socket.getInputStream());
            } catch (Exception e) {
                if (!manualDisconnect) setStatus("تعذر اتصال Bluetooth: " + (e.getMessage() == null ? "خطأ اتصال" : e.getMessage()));
            } finally {
                try { if (socket != null) socket.close(); } catch (Exception ignored) { }
                if (activeBluetoothSocket == socket) activeBluetoothSocket = null;
            }
        }, "alalamy-bt-client").start();
    }

    private void refreshDevices() {
        if (deviceList == null) return;
        deviceList.removeAllViews();
        for (WifiP2pDevice d : wifiPeers) {
            String name = d.deviceName == null || d.deviceName.isEmpty() ? "جهاز Wi-Fi Direct" : d.deviceName;
            addDevice(name + " • Wi-Fi Direct", () -> connectWifi(d));
        }
        if (wifiPeers.isEmpty())
            addText(deviceList, "لم يتم العثور على أجهزة استقبال بعد. اضغط «إرسال الملفات» على الهاتف المرسل، وشغّل «استقبال الملفات» على الهاتف الآخر.", 12, 0xff9aaabe, false);
    }

    private void connectWifi(WifiP2pDevice device) {
        if (!hasWifiPermission()) { startWifiDiscovery(); return; }
        WifiP2pConfig config = new WifiP2pConfig();
        config.deviceAddress = device.deviceAddress;
        setStatus("جارٍ الاتصال بـ " + device.deviceName);
        wifiManager.connect(wifiChannel, config, new WifiP2pManager.ActionListener() {
            public void onSuccess() { setStatus("طلب الاتصال أُرسل. وافق على الهاتف الآخر إذا طُلب."); }
            public void onFailure(int reason) { setStatus("فشل الاتصال. أعد البحث وحاول مرة أخرى."); }
        });
    }

    private void chooseFiles(String category) {
        if (activeSocket == null && activeBluetoothSocket == null) {
            setStatus("اتصل بهاتف آخر أولًا قبل اختيار الملفات");
            return;
        }
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.setType("*/*");
        String[] mimeTypes;
        if ("media".equals(category)) mimeTypes = new String[]{"image/*", "video/*", "audio/*"};
        else if ("documents".equals(category)) mimeTypes = new String[]{"application/pdf", "text/*", "application/msword", "application/vnd.openxmlformats-officedocument.*", "application/vnd.ms-excel", "application/vnd.ms-powerpoint"};
        else mimeTypes = new String[]{"*/*"};
        pick.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        activity.startActivityForResult(pick, PICK_SEND);
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == com.journeyapps.barcodescanner.IntentIntegrator.REQUEST_CODE) {
            com.journeyapps.barcodescanner.IntentResult scan =
                    com.journeyapps.barcodescanner.IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
            if (scan != null) {
                if (scan.getContents() != null) handleScannedQr(scan.getContents());
                else setStatus("تم إلغاء قراءة رمز QR.");
            }
            return;
        }
        if (requestCode == ENABLE_BT) {
            int resumeAction = pendingPermissionAction;
            pendingPermissionAction = 0;
            if (resultCode == Activity.RESULT_OK) {
                setStatus("Bluetooth مفعّل. جارٍ استكمال العملية…");
                if (resumeAction == 3) startBluetoothServer();
                else if (resumeAction == 2 || pendingSendCategory != null) startBluetoothDiscovery();
                else setStatus("Bluetooth مفعّل. يمكنك بدء البحث أو استقبال الملفات.");
            } else {
                setStatus("لم يتم تفعيل Bluetooth؛ لم يبدأ البحث أو الاستقبال.");
            }
            return;
        }
        if (requestCode == PICK_SAVE) {
            if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) saveReceived(data.getData());
            else { if (receivedTemp != null) receivedTemp.delete(); receivedTemp = null; if (receiveDecision != null) receiveDecision.countDown(); }
            return;
        }
        if (requestCode != PICK_SEND || resultCode != Activity.RESULT_OK || data == null) return;
        ArrayList<Uri> files = new ArrayList<>();
        if (data.getClipData() != null) for (int i=0;i<data.getClipData().getItemCount();i++) files.add(data.getClipData().getItemAt(i).getUri());
        else if (data.getData() != null) files.add(data.getData());
        if (!files.isEmpty()) sendFiles(files);
    }

    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode != 7110 && requestCode != 7111 && requestCode != 7112) return;
        boolean granted = grantResults != null && grantResults.length > 0;
        if (granted) for (int result : grantResults) granted &= result == PackageManager.PERMISSION_GRANTED;
        int action = pendingPermissionAction;
        pendingPermissionAction = 0;
        if (!granted) {
            setStatus("لم تُمنح الصلاحية المطلوبة. يمكنك السماح بها من إعدادات التطبيق ثم إعادة المحاولة.");
            return;
        }
        if (action == 1) startWifiDiscovery();
        else if (action == 2) startBluetoothDiscovery();
        else if (action == 3) startBluetoothServer();
        else if (action == 4) exportContacts();
        else if (action == 5) startCombinedDiscovery();
        else if (action == 6) startWifiServerIfOwner();
    }
    private void exportContacts() {
        if (activeSocket == null && activeBluetoothSocket == null) {
            setStatus("اتصل بالهاتف الجديد أولًا");
            return;
        }
        if (activity.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            pendingPermissionAction = 4;
            activity.requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, 7112);
            setStatus("اسمح بالوصول إلى جهات الاتصال ثم اضغط نسخ جهات الاتصال مرة أخرى");
            return;
        }
        new Thread(() -> {
            File vcf = new File(activity.getCacheDir(), "alalamy_contacts.vcf");
            try (FileOutputStream out = new FileOutputStream(vcf)) {
                android.database.Cursor names = activity.getContentResolver().query(
                        ContactsContract.Contacts.CONTENT_URI,
                        new String[]{ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME},
                        null, null, ContactsContract.Contacts.DISPLAY_NAME + " ASC");
                if (names == null) throw new java.io.IOException("تعذر قراءة جهات الاتصال");
                int total = names.getCount(), done = 0;
                while (names.moveToNext()) {
                    String id = names.getString(0);
                    String display = names.getString(1);
                    StringBuilder card = new StringBuilder("BEGIN:VCARD\nVERSION:3.0\n");
                    card.append("FN:").append(vcardEscape(display == null ? "" : display)).append("\n");
                    android.database.Cursor phones = activity.getContentResolver().query(
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                            ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=?",
                            new String[]{id}, null);
                    if (phones != null) {
                        while (phones.moveToNext()) card.append("TEL:").append(vcardEscape(phones.getString(0))).append("\n");
                        phones.close();
                    }
                    android.database.Cursor emails = activity.getContentResolver().query(
                            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                            new String[]{ContactsContract.CommonDataKinds.Email.ADDRESS},
                            ContactsContract.CommonDataKinds.Email.CONTACT_ID + "=?",
                            new String[]{id}, null);
                    if (emails != null) {
                        while (emails.moveToNext()) card.append("EMAIL:").append(vcardEscape(emails.getString(0))).append("\n");
                        emails.close();
                    }
                    card.append("END:VCARD\n");
                    out.write(card.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    done++;
                    if (done % 50 == 0) {
                        final int current = done;
                        main.post(() -> progressText.setText("تجهيز جهات الاتصال " + current + " / " + total));
                    }
                }
                names.close();
                if (done == 0) throw new java.io.IOException("لا توجد جهات اتصال لنقلها");
                final int exportedCount = done;
                main.post(() -> {
                    setStatus("تم تجهيز " + exportedCount + " جهة اتصال. جارٍ إرسالها");
                    progressText.setText("ملف جهات الاتصال جاهز");
                });
                sendLocalFile(vcf, "جهات الاتصال.vcf");
            } catch (Exception e) { setStatus("تعذر تصدير جهات الاتصال: " + e.getMessage()); }
        }, "alalamy-export-contacts").start();
    }

    private String vcardEscape(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace(";", "\\;")
                .replace(",", "\\,").replace("\n", "\\n").replace("\r", "");
    }

    private void sendLocalFile(File file, String name) {
        try {
            long size = file.length();
            OutputStream raw = activeBluetoothSocket != null && activeBluetoothSocket.isConnected()
                    ? activeBluetoothSocket.getOutputStream() : activeSocket.getOutputStream();
            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(raw, 262144));
            out.writeUTF(name); out.writeLong(size); out.flush();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new FileInputStream(file)) {
                byte[] buffer = new byte[262144]; int count; long sent = 0; long started = System.currentTimeMillis();
                while ((count = in.read(buffer)) != -1) {
                    out.write(buffer, 0, count); digest.update(buffer, 0, count); sent += count;
                    final long current = sent;
                    final double speed = current * 1000.0 / Math.max(1, System.currentTimeMillis() - started);
                    main.post(() -> progressText.setText("إرسال " + name + " • " + human(current) + " • " + human((long)speed) + "/ث"));
                }
                if (sent != size) throw new java.io.IOException("تغير حجم الملف أثناء الإرسال؛ أُوقف النقل لحماية سلامة البيانات");
                out.write(digest.digest()); out.flush();
            }
            setStatus("تم إرسال: " + name);
        } catch (Exception e) {
            disconnect();
            setStatus("تعذر إرسال جهات الاتصال: " + e.getMessage());
        }
    }

    private void sendFiles(ArrayList<Uri> files) {
        new Thread(() -> {
            try {
                setStatus("جارٍ تجهيز " + files.size() + " ملف للنقل السريع");
                for (Uri uri : files) {
                    String name = "shared_file";
                    long size = -1;
                    android.database.Cursor cursor = activity.getContentResolver().query(uri, null, null, null, null);
                    if (cursor != null) {
                        try {
                            if (cursor.moveToFirst()) {
                                int ni = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                                int si = cursor.getColumnIndex(OpenableColumns.SIZE);
                                if (ni >= 0) name = cursor.getString(ni);
                                if (si >= 0) size = cursor.getLong(si);
                            }
                        } finally { cursor.close(); }
                    }
                    if (size < 0) throw new java.io.IOException("تعذر تحديد حجم الملف: " + name);
                    final String fileName = name;
                    OutputStream raw = activeBluetoothSocket != null && activeBluetoothSocket.isConnected()
                            ? activeBluetoothSocket.getOutputStream() : activeSocket.getOutputStream();
                    if (activeSocket != null && activeSocket.isConnected()) configureSocket(activeSocket);
                    if (activeBluetoothSocket != null && activeBluetoothSocket.isConnected()) { /* RFCOMM uses buffered streams below */ }
                    DataOutputStream out = new DataOutputStream(new BufferedOutputStream(raw, 262144));
                    out.writeUTF(name); out.writeLong(size); out.flush();
                    try (InputStream in = activity.getContentResolver().openInputStream(uri)) {
                        if (in == null) throw new java.io.IOException("تعذر قراءة الملف");
                        MessageDigest digest = MessageDigest.getInstance("SHA-256");
                        byte[] buffer = new byte[262144]; int count; long sent = 0; long started = System.currentTimeMillis();
                        while ((count = in.read(buffer)) != -1) {
                            out.write(buffer, 0, count); digest.update(buffer, 0, count); sent += count;
                            long now = System.currentTimeMillis();
                            if (now - lastProgressAt > 400 || sent == size) {
                                lastProgressAt = now;
                                final long current = sent; final long total = size;
                                final double speed = current * 1000.0 / Math.max(1, now - started);
                                main.post(() -> progressText.setText("إرسال " + fileName + " • " + human(current) + " / " + human(total) + " • " + human((long)speed) + "/ث"));
                            }
                        }
                        if (sent != size) throw new java.io.IOException("حجم الملف الفعلي لا يطابق الحجم المعلن؛ أُوقف النقل");
                        out.write(digest.digest());
                        out.flush();
                    }
                    setStatus("اكتمل إرسال: " + name);
                }
            } catch (Exception e) {
                disconnect();
                setStatus("فشل الإرسال وتم قطع الاتصال لحماية بقية الملفات: " + e.getMessage());
            }
        }, "alalamy-send-files").start();
    }

    private void receiveFrom(InputStream stream) {
        try {
            DataInputStream in = new DataInputStream(new BufferedInputStream(stream, 262144));
            while (!closed) {
                String name = in.readUTF();
                long size = in.readLong();
                long available = activity.getCacheDir().getUsableSpace();
                long reserve = Math.min(50L * 1024 * 1024, available / 10);
                if (size < 0 || size > 8L * 1024 * 1024 * 1024 || size > available - reserve) {
                    throw new java.io.IOException("حجم الملف غير صالح أو لا توجد مساحة كافية للاستقبال");
                }
                receivedName = new File(name).getName();
                receivedTemp = File.createTempFile("alalamy_receive_", ".tmp", activity.getCacheDir());
                try (FileOutputStream out = new FileOutputStream(receivedTemp)) {
                    MessageDigest digest = MessageDigest.getInstance("SHA-256");
                    byte[] buffer = new byte[262144]; long remaining = size; int count; long started = System.currentTimeMillis();
                    if (size < 0) {
                        while ((count=in.read(buffer))!=-1) out.write(buffer,0,count);
                    } else {
                        while (remaining > 0 && (count=in.read(buffer,0,(int)Math.min(buffer.length,remaining)))!=-1) {
                            out.write(buffer,0,count); digest.update(buffer,0,count); remaining -= count;
                            long now = System.currentTimeMillis();
                            if (now - lastProgressAt > 400 || remaining == 0) {
                                lastProgressAt = now;
                                final long done=size-remaining; final double speed=done*1000.0/Math.max(1,now-started);
                                main.post(() -> progressText.setText("استقبال " + human(done) + " / " + human(size) + " • " + human((long)speed) + "/ث"));
                            }
                        }
                        if (remaining != 0) throw new java.io.IOException("انقطع الاتصال قبل اكتمال الملف");
                        byte[] expected = new byte[32]; in.readFully(expected);
                        if (!Arrays.equals(expected, digest.digest())) throw new java.io.IOException("فشل التحقق من سلامة الملف SHA-256");
                    }
                }
                receiveDecision = new CountDownLatch(1);
                main.post(() -> askSaveReceived());
                receiveDecision.await();
            }
        } catch (Exception e) {
            if (!closed && !manualDisconnect) setStatus("انتهى الاتصال أو أغلق الطرف الآخر القناة: " + e.getMessage());
        }
        // Do not close either transport here. A completed file is not a completed
        // session: keep the stream waiting for the next file until the user taps
        // "قطع الاتصال" or the remote device actually closes its socket.
    }

    private void askSaveReceived() {
        if (activity.isFinishing() || activity.isDestroyed() || receivedTemp == null) {
            if (receivedTemp != null) receivedTemp.delete();
            receivedTemp = null;
            if (receiveDecision != null) receiveDecision.countDown();
            return;
        }
        setStatus("وصل الملف: " + receivedName);
        new AlertDialog.Builder(activity).setTitle("حفظ الملف المستلم")
                .setMessage("تم استقبال " + receivedName + " بنجاح. اختر مكان الحفظ.")
                .setPositiveButton("اختيار مكان الحفظ", (d,w) -> {
                    Intent save = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    save.addCategory(Intent.CATEGORY_OPENABLE);
                    save.setType("*/*");
                    save.putExtra(Intent.EXTRA_TITLE, receivedName);
                    activity.startActivityForResult(save, PICK_SAVE);
                }).setNegativeButton("حذف الملف", (d,w) -> {
                    if (receivedTemp != null) receivedTemp.delete();
                    receivedTemp = null;
                    if (receiveDecision != null) receiveDecision.countDown();
                }).show();
    }

    private void saveReceived(Uri destination) {
        if (receivedTemp == null) return;
        final File source = receivedTemp;
        new Thread(() -> {
            String error = null;
            try (InputStream in = new FileInputStream(source);
                 OutputStream out = activity.getContentResolver().openOutputStream(destination, "w")) {
                if (out == null) throw new java.io.IOException("تعذر فتح مكان الحفظ");
                byte[] buffer = new byte[262144];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                out.flush();
            } catch (Exception e) {
                error = e.getMessage() == null ? "خطأ غير معروف" : e.getMessage();
            } finally {
                source.delete();
                if (receivedTemp == source) receivedTemp = null;
            }
            final String resultError = error;
            main.post(() -> setStatus(resultError == null
                    ? "تم حفظ الملف بنجاح"
                    : "تعذر حفظ الملف: " + resultError));
            if (receiveDecision != null) receiveDecision.countDown();
        }, "alalamy-save-received").start();
    }

    private void configureSocket(Socket socket) {
        try {
            socket.setTcpNoDelay(false);
            socket.setSendBufferSize(1024 * 1024);
            socket.setReceiveBufferSize(1024 * 1024);
            socket.setKeepAlive(true);
        } catch (Exception ignored) { }
    }

    private void disconnect() {
        manualDisconnect = true;
        Socket tcp = activeSocket;
        BluetoothSocket bt = activeBluetoothSocket;
        try { if (tcp != null) tcp.close(); } catch (Exception ignored) {}
        try { if (bt != null) bt.close(); } catch (Exception ignored) {}
        if (activeSocket == tcp) activeSocket = null;
        if (activeBluetoothSocket == bt) activeBluetoothSocket = null;
        // A Wi-Fi Direct group is a real radio-level peer connection too.
        // Remove it only on this explicit user action, never after each file.
        if (wifiManager != null && wifiChannel != null && hasWifiPermission()) {
            try {
                wifiManager.removeGroup(wifiChannel, new WifiP2pManager.ActionListener() {
                    @Override public void onSuccess() { setStatus("تم قطع اتصال Wi-Fi Direct يدويًا"); }
                    @Override public void onFailure(int reason) { setStatus("أُغلقت قناة النقل؛ تعذر إنهاء مجموعة Wi-Fi Direct (" + reason + ")"); }
                });
            } catch (Exception ignored) { setStatus("تم قطع الاتصال"); }
        } else {
            setStatus("تم قطع الاتصال يدويًا");
        }
    }

    private void cleanup() {
        closed=true;
        try { if (listeningBluetoothServer != null) listeningBluetoothServer.close(); } catch (Exception ignored) {}
        try { if (listeningTcpServer != null) listeningTcpServer.close(); } catch (Exception ignored) {}
        disconnect();
        try { if (bluetooth != null && bluetooth.isDiscovering() && hasBtScanPermission()) bluetooth.cancelDiscovery(); } catch (Exception ignored) {}
        try { if (wifiReceiverRegistered) activity.unregisterReceiver(wifiReceiver); } catch (Exception ignored) {}
        try { if (btReceiverRegistered) activity.unregisterReceiver(btReceiver); } catch (Exception ignored) {}
        wifiReceiverRegistered=false; btReceiverRegistered=false;
        if (receivedTemp != null) { receivedTemp.delete(); receivedTemp=null; }
        if (receiveDecision != null) receiveDecision.countDown();
    }

    private String safeName(BluetoothDevice d) {
        try { String n=d.getName(); return n==null?"جهاز Bluetooth":n; }
        catch (SecurityException e) { return "جهاز Bluetooth"; }
    }
    private String human(long bytes) {
        if(bytes<1024) return bytes+" B";
        if(bytes<1024*1024) return String.format("%.1f KB",bytes/1024.0);
        return String.format("%.1f MB",bytes/1048576.0);
    }
    private void setStatus(String text) { main.post(() -> { if(status!=null) status.setText("الحالة: "+text); }); }
    private TextView addText(LinearLayout p,String s,int size,int color,boolean bold) {
        TextView t=new TextView(activity); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setPadding(0,dp(8),0,dp(8)); p.addView(t); return t;
    }
    private void addButton(LinearLayout p,String s,Runnable action) {
        TextView b=addText(p,s,14,0xff00d6c0,true); b.setGravity(Gravity.CENTER);
        GradientDrawable d=new GradientDrawable(); d.setColor(0xff192d40); d.setCornerRadius(dp(12)); b.setBackground(d);
        b.setOnClickListener(v -> action.run());
    }
    private void addDevice(String name,Runnable action) {
        TextView item=addText(deviceList,name+"   •   اتصال",13,Color.WHITE,true);
        item.setBackgroundColor(0xff172334); item.setOnClickListener(v -> action.run());
    }
    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(activity);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(android.graphics.Typeface.DEFAULT, bold ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private int dp(int n) { return Math.round(n*activity.getResources().getDisplayMetrics().density); }
}
