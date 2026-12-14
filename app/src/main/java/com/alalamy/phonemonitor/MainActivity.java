package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    static final int REQUEST_STORAGE = 1;
    private static final int WHITE = Color.WHITE;
    Ui ui;
    private Page[] pages;
    private TextView[] tabs;
    private HorizontalScrollView navScroll;
    private ScrollView scroll;
    private LinearLayout dashboard;
    private TextView ramSummary;
    private int current;

    private final String[] names = {"الرئيسية", "الجهاز", "الشبكة", "الاستهلاك", "التنظيف", "التشخيص", "الاختبارات", "سماعات", "أمان Wi-Fi"};
    private final String[] iconTypes = {"home", "device", "network", "usage", "cleaner", "diagnostics", "tests", "earbuds", "wifi-security"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        getWindow().getDecorView().setSystemUiVisibility(0);
        ui = new Ui(this);
        pages = new Page[] {
                new StatusPage(this), new NetworkPage(this),
                new UsagePage(this), new CleanerPage(this), new DiagnosticsPage(this), new TestsPage(this), new BluetoothPage(this), new WifiSecurityPage(this) };
        if (state != null) current = Math.max(0, Math.min(8, state.getInt("tab", 0)));
        buildScreen();
    }

    private GradientDrawable gradient(int start, int end, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{start, end});
        d.setCornerRadius(ui.dp(radius));
        return d;
    }

    private TextView makeText(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        v.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        return v;
    }

    private void buildScreen() {
        LinearLayout screen = ui.column();
        screen.setBackgroundColor(Ui.PAGE);
        screen.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(ui.dp(20), ui.dp(13), ui.dp(20), ui.dp(13));
        header.setBackground(gradient(Color.rgb(5, 12, 32), Color.rgb(13, 29, 58), 0));
        LinearLayout brand = ui.column();
        TextView brandName = makeText("فخرى العالمى", 23, Ui.INK, true);
        TextView brandSub = makeText("ALALAMY  •  PHONE MONITOR", 10, Ui.BLUE, true);
        brand.addView(brandName);
        brand.addView(brandSub);
        header.addView(brand, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView mark = makeText("A", 22, WHITE, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(gradient(Color.rgb(0, 229, 255), Color.rgb(111, 74, 255), 16));
        header.addView(mark, new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)));
        screen.addView(header);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(Ui.PAGE);
        screen.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        navScroll = new HorizontalScrollView(this);
        navScroll.setHorizontalScrollBarEnabled(false);
        navScroll.setFillViewport(false);
        navScroll.setBackgroundColor(Color.BLACK);
        navScroll.setElevation(ui.dp(7));
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(ui.dp(7), ui.dp(7), ui.dp(7), ui.dp(7));
        nav.setGravity(Gravity.CENTER_VERTICAL);
        tabs = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            TextView tab = makeText(names[i], 11, Ui.MUTED, true);
            FeatureIconDrawable tabIcon = new FeatureIconDrawable(iconTypes[i], Ui.BLUE);
            tabIcon.setBounds(0, 0, ui.dp(23), ui.dp(23));
            tab.setCompoundDrawables(null, tabIcon, null, null);
            tab.setCompoundDrawablePadding(ui.dp(3));
            tab.setGravity(Gravity.CENTER);
            tab.setLineSpacing(ui.dp(2), 1.0f);
            tab.setPadding(ui.dp(5), ui.dp(7), ui.dp(5), ui.dp(7));
            tab.setMinHeight(ui.dp(54));
            tab.setContentDescription("فتح قسم " + names[i]);
            tab.setFocusable(true);
            tab.setOnClickListener(v -> open(index));
            tabs[i] = tab;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ui.dp(76),
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            p.setMargins(ui.dp(3), 0, ui.dp(3), 0);
            nav.addView(tab, p);
        }
        navScroll.addView(nav);
        screen.addView(navScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        for (Page page : pages) {
            page.root.setPadding(ui.dp(17), ui.dp(17), ui.dp(17), ui.dp(28));
            page.root.setClipToPadding(false);
            page.root.setBackgroundColor(Ui.PAGE);
            page.root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        }
        dashboard = createDashboard();
        setContentView(screen);
        attach();
    }

    private LinearLayout createDashboard() {
        LinearLayout root = ui.column();
        root.setPadding(ui.dp(17), ui.dp(14), ui.dp(17), ui.dp(24));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Ui.PAGE);

        TextView greeting = makeText("مرحباً بك في فخرى العالمى", 20, Ui.INK, true);
        root.addView(greeting);
        TextView sub = makeText("مراقبة ذكية لحالة هاتفك في مكان واحد", 12, Ui.MUTED, false);
        sub.setPadding(0, ui.dp(3), 0, ui.dp(12));
        root.addView(sub);

        ramSummary = makeText("RAM\nجارٍ قراءة الذاكرة...", 14, Ui.INK, true);
        ramSummary.setGravity(Gravity.CENTER);
        GradientDrawable ring = gradient(Color.rgb(13, 25, 48), Color.rgb(20, 17, 48), 1000);
        ring.setStroke(ui.dp(7), Color.rgb(0, 229, 255));
        ramSummary.setBackground(ring);
        ramSummary.setElevation(ui.dp(5));
        ramSummary.setOnClickListener(v -> open(4));
        ramSummary.setFocusable(true);
        ramSummary.setContentDescription("ملخص ذاكرة RAM. اضغط لفتح مركز التنظيف.");
        LinearLayout.LayoutParams circleParams = new LinearLayout.LayoutParams(ui.dp(204), ui.dp(204));
        circleParams.gravity = Gravity.CENTER_HORIZONTAL;
        circleParams.topMargin = ui.dp(12);
        circleParams.bottomMargin = ui.dp(20);
        root.addView(ramSummary, circleParams);

        addSection(root, "أدوات الهاتف");
        LinearLayout row = null;
        String[][] items = {
                {"حالة الجهاز", "البطارية والحرارة والتخزين", "device", "#087FCE", "1"},
                {"مركز التنظيف", "تحليل التخزين والملفات المؤقتة", "cleaner", "#F07819", "4"},
                {"معلومات الهاتف", "الشركة والطراز وإصدار Android", "mobile", "#2867D9", "1"},
                {"مساحة التخزين", "المساحة المستخدمة والمتاحة", "storage", "#E6A000", "1"},
                {"استهلاك بيانات الهاتف", "متابعة استهلاك الباقة", "usage", "#00A86B", "3"},
                {"استهلاك Wi-Fi", "متابعة بيانات الشبكة اللاسلكية", "wifi", "#7951D5", "3"},
                {"سرعة الشبكة", "سرعة الرفع والتنزيل الحالية", "speed", "#A64B12", "2"},
                {"حالة البطارية", "مستوى الشحن ودرجة الحرارة", "battery", "#008C83", "1"},
                {"تشخيص الهاتف", "مواصفات تفصيلية وتقرير قابل للمشاركة", "diagnostics", "#00A6A6", "5"},
                {"اختبارات المكونات", "الشاشة واللمس والمستشعرات والكاميرات", "tests", "#5B63D8", "6"},
                {"سماعات AirPods", "التعرّف على السماعات المقترنة", "earbuds", "#7656D6", "7"},
                {"أمان Wi-Fi", "فحص الاتصال وإرشادات حماية الراوتر", "wifi-security", "#168FE5", "8"}
        };
        for (int i = 0; i < items.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.TOP);
                root.addView(row);
            }
            final int target = Integer.parseInt(items[i][4]);
            LinearLayout tile = makeTile(items[i][0], items[i][1], items[i][2],
                    Color.parseColor(items[i][3]), () -> open(target));
            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(0,
                    ui.dp(158), 1);
            tileParams.setMargins(ui.dp(5), ui.dp(5), ui.dp(5), ui.dp(7));
            row.addView(tile, tileParams);
        }
        TextView footer = makeText("فخرى العالمى  •  ALALAMY PHONE MONITOR", 10, Ui.MUTED, true);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, ui.dp(14), 0, 0);
        root.addView(footer);
        return root;
    }

    private void addSection(LinearLayout root, String text) {
        TextView section = makeText(text, 16, Ui.INK, true);
        section.setPadding(ui.dp(3), ui.dp(7), ui.dp(3), ui.dp(5));
        root.addView(section);
    }

    private LinearLayout makeTile(String title, String detail, String symbol, int color, Runnable action) {
        LinearLayout tile = ui.column();
        tile.setPadding(ui.dp(13), ui.dp(12), ui.dp(13), ui.dp(12));
        GradientDrawable bg = ui.rounded(Ui.CARD, 17);
        bg.setStroke(ui.dp(1), Color.rgb(31, 78, 119));
        tile.setBackground(bg);
        tile.setElevation(ui.dp(3));
        tile.setGravity(Gravity.RIGHT);

        TextView icon = makeText("", 23, WHITE, true);
        icon.setGravity(Gravity.CENTER);
        FeatureIconDrawable featureIcon = new FeatureIconDrawable(symbol, WHITE);
        featureIcon.setBounds(0, 0, ui.dp(28), ui.dp(28));
        icon.setCompoundDrawables(null, featureIcon, null, null);
        icon.setBackground(gradient(color, Color.rgb(0, 229, 255), 100));
        tile.addView(icon, new LinearLayout.LayoutParams(ui.dp(44), ui.dp(44)));

        TextView heading = makeText(title, 14, Ui.INK, true);
        heading.setPadding(0, ui.dp(9), 0, ui.dp(2));
        tile.addView(heading);
        TextView description = makeText(detail, 10, Ui.MUTED, false);
        description.setMaxLines(2);
        tile.addView(description);
        tile.setOnClickListener(v -> action.run());
        return tile;
    }

    private void open(int index) {
        if (index < 0 || index >= names.length || index == current) return;
        if (current > 0) pages[current - 1].hide();
        current = index;
        attach();
        scroll.scrollTo(0, 0);
    }

    private void attach() {
        if (tabs == null || scroll == null || pages == null) return;
        for (int i = 0; i < tabs.length; i++) {
            boolean selected = i == current;
            tabs[i].setTextColor(selected ? Ui.BLUE : Ui.MUTED);
            tabs[i].setBackground(ui.rounded(selected ? Color.rgb(13, 66, 83) : Color.rgb(24, 29, 42), 13));
            tabs[i].setSelected(selected);
        }
        scroll.removeAllViews();
        if (navScroll != null && current > 0) {
            final int selectedIndex = current;
            navScroll.post(() -> {
                if (selectedIndex < tabs.length) {
                    int left = tabs[selectedIndex].getLeft();
                    int right = tabs[selectedIndex].getRight();
                    int visibleLeft = navScroll.getScrollX();
                    int visibleRight = visibleLeft + navScroll.getWidth();
                    if (left < visibleLeft) navScroll.smoothScrollTo(left, 0);
                    else if (right > visibleRight) navScroll.smoothScrollTo(right - navScroll.getWidth(), 0);
                }
            });
        }
        if (current == 0) {
            scroll.addView(dashboard);
        } else {
            scroll.addView(pages[current - 1].root);
            pages[current - 1].show();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (pages != null) attach();
        updateRamSummary();
    }

    private void updateRamSummary() {
        if (ramSummary == null) return;
        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        if (manager == null) {
            ramSummary.setText("RAM\\nتعذرت قراءة الذاكرة");
            ramSummary.setContentDescription("تعذرت قراءة معلومات الذاكرة");
            return;
        }
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        manager.getMemoryInfo(info);
        long total = info.totalMem;
        long available = info.availMem;
        long used = Math.max(0L, total - available);
        int percent = total > 0 ? (int) Math.min(100, (used * 100L) / total) : 0;
        ramSummary.setText("RAM\\n" + percent + "% مستخدم\\n"
                + Ui.size(used) + " مستخدم\\n" + Ui.size(available) + " متاح");
        ramSummary.setContentDescription("استخدام الذاكرة " + percent + " بالمئة. "
                + Ui.size(used) + " مستخدم و" + Ui.size(available) + " متاح");
    }

    @Override protected void onPause() {
        if (pages != null && current > 0) pages[current - 1].hide();
        super.onPause();
    }

    @Override public void onBackPressed() {
        new AlertDialog.Builder(this)
                .setTitle("ALALAMY SYSTEM")
                .setMessage("هل أنت متأكد أنك تريد الخروج من تطبيق العالمي؟")
                .setPositiveButton("نعم، خروج", (dialog, which) -> finish())
                .setNegativeButton("لا، متابعة", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }

    @Override protected void onDestroy() {
        if (pages != null && current > 0) pages[current - 1].hide();
        super.onDestroy();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("tab", current);
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == REQUEST_STORAGE && pages != null && current > 0) pages[current - 1].show();
        if (code == 200 && pages != null && current == 7) {
            if (results != null && results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                pages[6].show();
            } else {
                ((BluetoothPage) pages[6]).showPermissionDenied();
            }
        }
    }
}
