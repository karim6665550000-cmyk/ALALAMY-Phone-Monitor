package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.Editable;
import android.text.TextWatcher;
import java.util.Locale;
import java.util.ArrayList;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import android.net.Uri;
import android.provider.OpenableColumns;

public class MainActivity extends Activity {
    private Uri pendingIncomingFile;
    private final ArrayList<Uri> pendingIncomingFiles = new ArrayList<>();
    private int incomingFileIndex = 0;
    private String pendingIncomingName = "received_file";
    private FileTransferPage fileTransferPage;
    private AirPodsPage airPodsPage;
    private FileManagerPage fileManagerPage;
    private TextView batterySnapshotValue;
    private static final int SAVE_INCOMING_FILE = 7102;
    private final int bg = Color.rgb(7, 11, 19);
    private final int panel = Color.rgb(17, 25, 39);
    private final int panel2 = Color.rgb(22, 34, 52);
    private final int accent = Color.rgb(0, 190, 170);
    private final int blue = Color.rgb(54, 132, 245);
    private final int white = Color.rgb(241, 246, 253);
    private final int muted = Color.rgb(151, 166, 187);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(true);
        }
        buildScreen();
        handleIncomingShare(getIntent());
    }

    @Override protected void onResume() {
        super.onResume();
        if (batterySnapshotValue != null) batterySnapshotValue.setText(batteryPercent());
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (fileTransferPage != null) fileTransferPage.onActivityResult(requestCode, resultCode, data);
        if (fileManagerPage != null) fileManagerPage.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SAVE_INCOMING_FILE) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                copyIncomingFile(data.getData());
            } else {
                pendingIncomingFile = null;
                incomingFileIndex++;
                promptNextIncomingSave();
            }
        }
    }

    private void handleIncomingShare(Intent incoming) {
        if (incoming == null) return;
        String action = incoming.getAction();
        if (!Intent.ACTION_SEND.equals(action) && !Intent.ACTION_SEND_MULTIPLE.equals(action)) return;
        pendingIncomingFiles.clear();
        incomingFileIndex = 0;
        if (incoming.getClipData() != null) {
            for (int i = 0; i < incoming.getClipData().getItemCount(); i++) {
                Uri uri = incoming.getClipData().getItemAt(i).getUri();
                if (uri != null && !pendingIncomingFiles.contains(uri)) pendingIncomingFiles.add(uri);
            }
        }
        if (pendingIncomingFiles.isEmpty()) {
            if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
                ArrayList<Uri> streams = incoming.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                if (streams != null) for (Uri uri : streams)
                    if (uri != null && !pendingIncomingFiles.contains(uri)) pendingIncomingFiles.add(uri);
            } else {
                Uri source = incoming.getParcelableExtra(Intent.EXTRA_STREAM);
                if (source != null) pendingIncomingFiles.add(source);
            }
        }
        if (pendingIncomingFiles.isEmpty()) {
            Toast.makeText(this, "لم يتم العثور على ملفات للمشاركة", Toast.LENGTH_LONG).show();
            return;
        }
        promptNextIncomingSave();
    }

    private void promptNextIncomingSave() {
        if (incomingFileIndex >= pendingIncomingFiles.size()) {
            pendingIncomingFiles.clear();
            incomingFileIndex = 0;
            Toast.makeText(this, "انتهى حفظ الملفات المشتركة", Toast.LENGTH_LONG).show();
            return;
        }
        pendingIncomingFile = pendingIncomingFiles.get(incomingFileIndex);
        pendingIncomingName = "received_file_" + (incomingFileIndex + 1);
        try (android.database.Cursor cursor = getContentResolver().query(pendingIncomingFile, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0 && cursor.getString(index) != null) pendingIncomingName = cursor.getString(index);
            }
        } catch (Exception ignored) { }
        Intent save = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        save.addCategory(Intent.CATEGORY_OPENABLE);
        String mime = getContentResolver().getType(pendingIncomingFile);
        save.setType(mime == null ? "application/octet-stream" : mime);
        save.putExtra(Intent.EXTRA_TITLE, pendingIncomingName);
        startActivityForResult(save, SAVE_INCOMING_FILE);
    }

    private void copyIncomingFile(Uri destination) {
        if (pendingIncomingFile == null) return;
        final Uri source = pendingIncomingFile;
        final String displayName = pendingIncomingName;
        new Thread(() -> {
            String error = null;
            try (InputStream in = getContentResolver().openInputStream(source);
                 OutputStream out = getContentResolver().openOutputStream(destination, "w")) {
                if (in == null || out == null) throw new IOException("تعذر فتح الملف");
                byte[] buffer = new byte[262144];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                out.flush();
            } catch (Exception e) {
                error = e.getMessage() == null ? "خطأ غير معروف" : e.getMessage();
            }
            final String resultError = error;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (resultError == null)
                    Toast.makeText(this, "تم حفظ: " + displayName, Toast.LENGTH_SHORT).show();
                else
                    Toast.makeText(this, "تعذر حفظ الملف: " + resultError, Toast.LENGTH_LONG).show();
                pendingIncomingFile = null;
                incomingFileIndex++;
                promptNextIncomingSave();
            });
        }, "alalamy-incoming-copy").start();
    }
    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (airPodsPage != null) airPodsPage.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (fileTransferPage != null) fileTransferPage.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }

    @Override public void onBackPressed() {
        new AlertDialog.Builder(this)
                .setTitle("تأكيد الخروج")
                .setMessage("هل تريد الخروج من تطبيق العالمي؟")
                .setPositiveButton("خروج", (dialog, which) -> finish())
                .setNegativeButton("إلغاء", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }


    private void openFileTransfer() {
        fileTransferPage = new FileTransferPage(this);
        fileTransferPage.show();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(bg);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        page.setPadding(dp(16), dp(18), dp(16), dp(28));
        page.setBackgroundColor(bg);
        scroll.addView(page);

        // Brand header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = label("فخرى العالمى", 23, white, true);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView version = label("PHONE CARE  •  1.13.0", 9, accent, true);
        version.setPadding(dp(10), dp(7), dp(10), dp(7));
        version.setBackground(rounded(panel2, 20));
        header.addView(version);
        page.addView(header, matchWrap());

        TextView welcome = label("كل أدوات العناية بهاتفك في مكان واحد", 12, muted, false);
        LinearLayout.LayoutParams welcomeP = matchWrap();
        welcomeP.topMargin = dp(5);
        welcomeP.bottomMargin = dp(16);
        page.addView(welcome, welcomeP);

        // Main action hero
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));
        GradientDrawable heroBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(10, 100, 190), Color.rgb(8, 45, 83), Color.rgb(13, 28, 47)});
        heroBg.setCornerRadius(dp(24));
        heroBg.setStroke(dp(1), Color.rgb(38, 113, 168));
        hero.setBackground(heroBg);

        TextView overline = label("SMART PHONE CENTER", 10, Color.rgb(151, 222, 255), true);
        hero.addView(overline, matchWrap());
        TextView heroTitle = label("خلّي أداء هاتفك\nدايمًا تحت السيطرة", 23, Color.WHITE, true);
        LinearLayout.LayoutParams titleP = matchWrap();
        titleP.topMargin = dp(9);
        hero.addView(heroTitle, titleP);
        TextView heroDesc = label("فحص سريع وتنظيف آمن ومتابعة دقيقة لمكونات الجهاز.", 12,
                Color.rgb(215, 232, 249), false);
        LinearLayout.LayoutParams descP = matchWrap();
        descP.topMargin = dp(7);
        hero.addView(heroDesc, descP);

        Button scan = new Button(this);
        scan.setText("ابدأ فحص التخزين  ›");
        scan.setTextSize(13);
        scan.setTextColor(Color.WHITE);
        scan.setAllCaps(false);
        scan.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        scan.setBackground(new RippleDrawable(ColorStateList.valueOf(Color.argb(45,255,255,255)),
                rounded(Color.rgb(0, 167, 166), 14), null));
        scan.setOnClickListener(v -> DiagnosticLaunch.show(MainActivity.this,
                "فحص التخزين", () -> new CleanerPage(MainActivity.this).show()));
        LinearLayout.LayoutParams scanP = new LinearLayout.LayoutParams(-1, dp(48));
        scanP.topMargin = dp(16);
        hero.addView(scan, scanP);
        LinearLayout.LayoutParams heroP = matchWrap();
        heroP.bottomMargin = dp(14);
        page.addView(hero, heroP);

        // At-a-glance device snapshot
        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.setGravity(Gravity.CENTER_VERTICAL);
        stats.addView(snapshotCard("BATTERY", batteryPercent(), "مستوى البطارية", accent),
                new LinearLayout.LayoutParams(0, dp(88), 1));
        View statGap = new View(this);
        stats.addView(statGap, new LinearLayout.LayoutParams(dp(9), 1));
        stats.addView(snapshotCard("DEVICE", shortModel(), "الجهاز الحالي", blue),
                new LinearLayout.LayoutParams(0, dp(88), 1));
        LinearLayout.LayoutParams statsP = matchWrap();
        statsP.bottomMargin = dp(22);
        page.addView(stats, statsP);

        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.HORIZONTAL);
        section.setGravity(Gravity.CENTER_VERTICAL);
        TextView toolsTitle = label("مركز الأدوات", 19, white, true);
        section.addView(toolsTitle, new LinearLayout.LayoutParams(0, -2, 1));
        TextView count = label("13 أداة", 10, muted, true);
        section.addView(count);
        LinearLayout.LayoutParams sectionP = matchWrap();
        sectionP.bottomMargin = dp(12);
        page.addView(section, sectionP);

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(13);
        search.setTextColor(white);
        search.setHintTextColor(muted);
        search.setHint("ابحث عن أداة…");
        search.setPadding(dp(16), 0, dp(16), 0);
        search.setCompoundDrawablePadding(dp(10));
        search.setBackground(rounded(panel2, 15));
        LinearLayout.LayoutParams searchP = new LinearLayout.LayoutParams(-1, dp(50));
        searchP.bottomMargin = dp(12);
        page.addView(search, searchP);

        LinearLayout toolContainer = new LinearLayout(this);
        toolContainer.setOrientation(LinearLayout.VERTICAL);
        page.addView(toolContainer, matchWrap());
        addToolGrid(toolContainer);
        TextView emptyResults = label("مفيش أدوات مطابقة للبحث. جرّب كلمة تانية.", 12, muted, false);
        emptyResults.setGravity(Gravity.CENTER);
        emptyResults.setPadding(dp(16), dp(18), dp(16), dp(18));
        emptyResults.setBackground(rounded(panel, 15));
        emptyResults.setVisibility(View.GONE);
        LinearLayout.LayoutParams emptyP = matchWrap();
        emptyP.bottomMargin = dp(10);
        page.addView(emptyResults, emptyP);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterToolRows(toolContainer, s == null ? "" : s.toString().trim().toLowerCase(Locale.ROOT), emptyResults);
            }
            @Override public void afterTextChanged(Editable e) {}
        });

        TextView footer = label("ALALAMY PHONE CARE  •  صُنع بعناية", 10, muted, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = matchWrap();
        fp.topMargin = dp(18);
        page.addView(footer, fp);
        setContentView(scroll);
    }

    private void filterToolRows(LinearLayout container, String query, TextView emptyResults) {
        boolean anyVisible = false;
        for (int i = 0; i < container.getChildCount(); i++) {
            View rowView = container.getChildAt(i);
            if (!(rowView instanceof LinearLayout)) continue;
            LinearLayout row = (LinearLayout) rowView;
            if (row.getChildCount() == 0) continue;

            boolean rowHasMatch = false;
            for (int k = 0; k < row.getChildCount(); k++) {
                View child = row.getChildAt(k);
                if (child.getContentDescription() == null) continue;
                String searchable = child.getContentDescription().toString().toLowerCase(Locale.ROOT);
                boolean matches = query.isEmpty() || searchable.contains(query);
                child.setVisibility(matches ? View.VISIBLE : View.GONE);
                if (matches) rowHasMatch = true;
            }
            // Single wide cards carry their description on the row itself.
            if (row.getContentDescription() != null) {
                String searchable = row.getContentDescription().toString().toLowerCase(Locale.ROOT);
                rowHasMatch = query.isEmpty() || searchable.contains(query);
            } else {
                int visibleCards = 0;
                for (int k = 0; k < row.getChildCount(); k++) {
                    View child = row.getChildAt(k);
                    if (child.getVisibility() == View.VISIBLE && child.getContentDescription() != null)
                        visibleCards++;
                }
                for (int k = 0; k < row.getChildCount(); k++) {
                    View child = row.getChildAt(k);
                    if (child.getContentDescription() == null) {
                        child.setVisibility(visibleCards == 2 ? View.VISIBLE : View.GONE);
                        continue;
                    }
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) child.getLayoutParams();
                    if (visibleCards == 1 && child.getVisibility() == View.VISIBLE) {
                        lp.width = -1;
                        lp.weight = 0;
                    } else {
                        lp.width = 0;
                        lp.weight = 1;
                    }
                    child.setLayoutParams(lp);
                }
            }
            row.setVisibility(rowHasMatch ? View.VISIBLE : View.GONE);
            if (rowHasMatch) anyVisible = true;
        }
        emptyResults.setVisibility(anyVisible ? View.GONE : View.VISIBLE);
    }

    private View snapshotCard(String eyebrow, String value, String caption, int tint) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(13), dp(10), dp(13), dp(10));
        card.setBackground(rounded(panel, 17));
        card.setElevation(dp(1));
        TextView top = label(eyebrow, 9, tint, true);
        card.addView(top, matchWrap());
        TextView main = label(value, 17, white, true);
        if ("BATTERY".equals(eyebrow)) batterySnapshotValue = main;
        LinearLayout.LayoutParams mainP = matchWrap();
        mainP.topMargin = dp(3);
        card.addView(main, mainP);
        TextView sub = label(caption, 10, muted, false);
        card.addView(sub, matchWrap());
        return card;
    }

    private String batteryPercent() {
        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery == null) return "--";
        int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        return level >= 0 && scale > 0 ? Math.round(level * 100f / scale) + "%" : "--";
    }

    private String shortModel() {
        String model = Build.MODEL == null ? "هاتفك" : Build.MODEL;
        return model.length() > 15 ? model.substring(0, 14) + "…" : model;
    }

    private void addToolGrid(LinearLayout page) {
        addToolRow(page,
                "clean", "منظف الهاتف", "تنظيف آمن للتخزين", Color.rgb(0, 145, 235),
                () -> new CleanerPage(this).show(),
                "battery", "توفير البطارية", "إعدادات الطاقة", Color.rgb(245, 105, 45),
                () -> openSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS, Settings.ACTION_SETTINGS));
        addToolRow(page,
                "files", "إدارة الملفات", "استعراض ملفات الجهاز", Color.rgb(0, 170, 125),
                () -> { fileManagerPage = new FileManagerPage(this); fileManagerPage.show(); },
                "apps", "إدارة التطبيقات", "التطبيقات والمساحة", Color.rgb(0, 185, 145),
                () -> new AppManagerPage(this).show());
        addToolRow(page,
                "tests", "اختبارات الهاتف", "الشاشة واللمس والكاميرا", Color.rgb(90, 105, 225),
                () -> new TestsPage(this).show(),
                "wifi", "مراقبة Wi-Fi", "الشبكة والأجهزة عبر الراوتر", Color.rgb(0, 150, 225),
                () -> new WifiMonitorPage(this).show());
        addToolRow(page,
                "ram", "مراقبة الذاكرة", "قراءة استهلاك RAM", Color.rgb(0, 175, 150),
                () -> new RamMonitorPage(this).show(),
                "report", "تقرير الهاتف", "مشاركة حالة الجهاز", Color.rgb(245, 155, 0),
                this::shareReport);
        addSingleToolRow(page, "files", "نقل الملفات", "إرسال واستقبال عبر Bluetooth وWi-Fi",
                Color.rgb(0, 190, 210), () -> openFileTransfer());
        addSingleToolRow(page, "guard", "الحارس الذكي", "فحص الأمان والخصوصية",
                Color.rgb(0, 220, 220), () -> new GuardPage(this).show());
        addSingleToolRow(page, "airpods", "السماعات والأجهزة الصوتية", "كل الشركات • البطارية • التحكم بالوسائط",
                Color.rgb(105, 190, 255), () -> { airPodsPage = new AirPodsPage(this); airPodsPage.show(); });
        addSingleToolRow(page, "phone", "حالة الهاتف", "تفاصيل الجهاز والبطارية",
                Color.rgb(0, 190, 170), this::showDeviceStatus);
        addSingleToolRow(page, "battery", "تشخيص البطارية", "الحرارة والجهد والتيار وحالة الشحن",
                Color.rgb(245, 125, 45), () -> new BatteryDiagnosticsPage(this).show());
    }

    private void addToolRow(LinearLayout page,
                            String icon1, String title1, String detail1, int color1, Runnable action1,
                            String icon2, String title2, String detail2, int color2, Runnable action2) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(toolCard(icon1, title1, detail1, color1, action1),
                new LinearLayout.LayoutParams(0, dp(132), 1));
        View gap = new View(this);
        row.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
        row.addView(toolCard(icon2, title2, detail2, color2, action2),
                new LinearLayout.LayoutParams(0, dp(132), 1));
        LinearLayout.LayoutParams params = matchWrap();
        params.bottomMargin = dp(10);
        page.addView(row, params);
    }

    private void addSingleToolRow(LinearLayout page, String symbol, String title,
                                  String detail, int color, Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Color.argb(38, 255, 255, 255)),
                rounded(panel, 18), null));
        card.setElevation(dp(2));
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription(title + ". " + detail);
        card.setOnClickListener(v -> DiagnosticLaunch.show(MainActivity.this, title, action));

        LinearLayout iconTile = new LinearLayout(this);
        iconTile.setGravity(Gravity.CENTER);
        GradientDrawable iconSurface = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{blend(color, 0.24f), Color.rgb(20, 31, 48)});
        iconSurface.setCornerRadius(dp(17));
        iconSurface.setStroke(dp(1), blend(color, 0.62f));
        iconTile.setBackground(iconSurface);
        PremiumIconView icon = new PremiumIconView(this, symbol, color);
        icon.setContentDescription("أيقونة " + title);
        iconTile.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));
        card.addView(iconTile, new LinearLayout.LayoutParams(dp(62), dp(58)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = label(title, 15, white, true);
        name.setGravity(Gravity.RIGHT);
        texts.addView(name, matchWrap());
        TextView hint = label(detail, 11, muted, false);
        hint.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams hp = matchWrap();
        hp.topMargin = dp(4);
        texts.addView(hint, hp);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, -2, 1);
        textParams.setMargins(dp(12), 0, dp(12), 0);
        card.addView(texts, textParams);

        TextView arrow = label("‹", 28, color, true);
        arrow.setGravity(Gravity.CENTER);
        card.addView(arrow, new LinearLayout.LayoutParams(dp(24), dp(40)));

        LinearLayout.LayoutParams params = matchWrap();
        params.bottomMargin = dp(10);
        page.addView(card, params);
    }

    private View toolCard(String symbol, String title, String detail, int color, Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(8), dp(12), dp(8), dp(10));
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(Color.argb(38, 255, 255, 255)), rounded(panel, 18), null));
        card.setElevation(dp(2));
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription(title + ". " + detail);
        card.setOnClickListener(v -> DiagnosticLaunch.show(MainActivity.this, title, action));

        LinearLayout iconTile = new LinearLayout(this);
        iconTile.setGravity(Gravity.CENTER);
        GradientDrawable iconSurface = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{blend(color, 0.24f), Color.rgb(20, 31, 48)});
        iconSurface.setCornerRadius(dp(17));
        iconSurface.setStroke(dp(1), blend(color, 0.62f));
        iconTile.setBackground(iconSurface);
        iconTile.setElevation(dp(3));
        PremiumIconView icon = new PremiumIconView(this, symbol, color);
        icon.setContentDescription("أيقونة " + title);
        iconTile.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(62), dp(58));
        card.addView(iconTile, iconParams);

        TextView name = label(title, 14, white, true);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        LinearLayout.LayoutParams nameParams = matchWrap();
        nameParams.topMargin = dp(7);
        card.addView(name, nameParams);

        TextView hint = label(detail, 10, muted, false);
        hint.setGravity(Gravity.CENTER);
        hint.setMaxLines(2);
        LinearLayout.LayoutParams hintParams = matchWrap();
        hintParams.topMargin = dp(3);
        card.addView(hint, hintParams);
        return card;
    }

    private void showDeviceStatus() {
        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery == null ? 100 : battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        String charge = level >= 0 && scale > 0 ? Math.round(level * 100f / scale) + "%" : "غير متاح";
        int temp = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        String temperature = temp >= 0 ? String.format(Locale.getDefault(), "%.1f °م", temp / 10.0) : "غير متاح";

        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        if (manager != null) manager.getMemoryInfo(memory);
        String ramUsage = manager != null ? String.format(Locale.getDefault(), "%.1f / %.1f GB مستخدم",
                (memory.totalMem - memory.availMem) / 1073741824.0,
                memory.totalMem / 1073741824.0) : "غير متاح";

        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        String storageUsage = String.format(Locale.getDefault(), "%.1f GB مستخدم • %.1f GB متاح",
                (fs.getTotalBytes() - fs.getAvailableBytes()) / 1073741824.0,
                fs.getAvailableBytes() / 1073741824.0);

        String model = Build.MODEL == null ? "" : Build.MODEL.toUpperCase(Locale.ROOT);
        String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.toLowerCase(Locale.ROOT);
        boolean isVivoV60 = manufacturer.contains("vivo")
                && (model.contains("V60") || model.equals("V2511"));

        StringBuilder details = new StringBuilder();
        details.append("معلومات الجهاز\n")
                .append("اسم الجهاز: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n");
        if (isVivoV60) {
            details.append("المعالج: Snapdragon® 7 Gen 4 • ثماني النواة • حتى 2.8 جيجاهرتز\n")
                    .append("مساحة التخزين الأصلية: 512 GB\n")
                    .append("ذاكرة الوصول العشوائي: 12 GB + 12 GB ممتدة\n")
                    .append("سعة البطارية الاسمية: 6500 mAh\n");
        } else {
            details.append("المعالج/المنصة: ").append(Build.HARDWARE == null ? "غير متاح" : Build.HARDWARE).append("\n")
                    .append("إجمالي RAM الذي يتيحه النظام: ")
                    .append(String.format(Locale.getDefault(), "%.1f GB", memory.totalMem / 1073741824.0)).append("\n")
                    .append("إجمالي مساحة قسم البيانات: ")
                    .append(String.format(Locale.getDefault(), "%.1f GB", fs.getTotalBytes() / 1073741824.0)).append("\n");
        }
        details.append("\nالحالة الحالية\n")
                .append("البطارية: ").append(charge).append(" • ").append(batteryState(battery)).append("\n")
                .append("حرارة البطارية: ").append(temperature).append("\n")
                .append("استخدام RAM: ").append(ramUsage).append("\n")
                .append("التخزين المستخدم والمتاح: ").append(storageUsage).append("\n")
                .append("الشبكة: ").append(networkState()).append("\n")
                .append("إصدار Android: ").append(Build.VERSION.RELEASE);

        new AlertDialog.Builder(this)
                .setTitle("حالة الهاتف")
                .setMessage(details.toString())
                .setPositiveButton("تحديث", (dialog, which) -> showDeviceStatus())
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void addAction(LinearLayout page, String title, String detail, String action,
                           int color, Runnable click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(13), dp(14), dp(13));
        row.setBackground(rounded(panel, 17));

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        TextView name = label(title, 15, white, true);
        name.setGravity(Gravity.RIGHT);
        TextView description = label(detail, 11, muted, false);
        description.setGravity(Gravity.RIGHT);
        text.addView(name);
        LinearLayout.LayoutParams desc = matchWrap();
        desc.topMargin = dp(4);
        text.addView(description, desc);
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1));

        TextView button = label(action, 12, color, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(12), dp(8), dp(12), dp(8));
        button.setBackground(rounded(panel2, 12));
        row.addView(button, new LinearLayout.LayoutParams(-2, -2));
        row.setOnClickListener(v -> click.run());
        button.setOnClickListener(v -> click.run());
        LinearLayout.LayoutParams p = matchWrap();
        p.bottomMargin = dp(9);
        page.addView(row, p);
    }

    private TextView sectionTitle(String text) {
        TextView title = label(text, 18, white, true);
        title.setGravity(Gravity.RIGHT);
        return title;
    }

    private void addTop(LinearLayout parent, View view) {
        LinearLayout.LayoutParams p = matchWrap();
        p.topMargin = dp(22);
        p.bottomMargin = dp(12);
        parent.addView(view, p);
    }

    private void openSettings(String primary, String fallback) {
        try {
            startActivity(new Intent(primary));
        } catch (Exception first) {
            try {
                startActivity(new Intent(fallback));
            } catch (Exception second) {
                Toast.makeText(this, "الإعداد غير متاح على هذا الجهاز", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void shareReport() {
        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery == null ? 100 : battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        String charge = level >= 0 && scale > 0 ? Math.round(level * 100f / scale) + "%" : "غير متاح";
        int temp = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        String temperature = temp >= 0 ? String.format(Locale.getDefault(), "%.1f °م", temp / 10.0) : "غير متاح";
        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        if (manager != null) manager.getMemoryInfo(memory);
        String ram = manager != null ? String.format(Locale.getDefault(), "%.1f GB مستخدم من %.1f GB",
                (memory.totalMem - memory.availMem) / 1073741824.0, memory.totalMem / 1073741824.0) : "غير متاح";
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        String storage = String.format(Locale.getDefault(), "%.1f GB مستخدم / %.1f GB إجمالي",
                (fs.getTotalBytes() - fs.getAvailableBytes()) / 1073741824.0, fs.getTotalBytes() / 1073741824.0);
        String report = "تقرير حالة الهاتف - العالمي\n"
                + "الجهاز: " + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                + "Android: " + Build.VERSION.RELEASE + "\n"
                + "البطارية: " + charge + " (" + batteryState(battery) + ")\n"
                + "حرارة البطارية: " + temperature + "\n"
                + "الذاكرة RAM: " + ram + "\n"
                + "التخزين: " + storage + "\n"
                + "الشبكة: " + networkState() + "\n\n"
                + "ملاحظة: التقرير قراءات لحظية ولا يمثل فحصًا لصحة البطارية أو ضمانًا لأداء الجهاز.\n"
                + "فخرى العالمى";
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "تقرير حالة الهاتف - العالمي");
        send.putExtra(Intent.EXTRA_TEXT, report);
        startActivity(Intent.createChooser(send, "مشاركة تقرير الهاتف"));
    }

    private String batteryState(Intent battery) {
        if (battery == null) return "حالة الشحن غير متاحة";
        int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        if (status == BatteryManager.BATTERY_STATUS_CHARGING) return "قيد الشحن";
        if (status == BatteryManager.BATTERY_STATUS_FULL) return "مشحونة بالكامل";
        if (status == BatteryManager.BATTERY_STATUS_DISCHARGING) return "تعمل على البطارية";
        if (status == BatteryManager.BATTERY_STATUS_NOT_CHARGING) return "موصولة لكن لا تشحن";
        return "حالة الشحن غير معروفة";
    }

    private String networkState() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return "غير متاح";
        Network network = cm.getActiveNetwork();
        if (network == null) return "غير متصل";
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            return "شبكة بدون إنترنت";
        if (Build.VERSION.SDK_INT >= 23 && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
            return "الشبكة متصلة والإنترنت غير مؤكد";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return "Wi-Fi";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return "بيانات الهاتف";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return "Ethernet";
        return "متصل";
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int blend(int color, float amount) {
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        return Color.rgb((int)(r * amount), (int)(g * amount), (int)(b * amount));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }
}
