package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    static final int REQUEST_STORAGE = 1;
    private static final int WHITE = Color.WHITE;
    Ui ui;
    private Page[] pages;
    private TextView[] tabs;
    private ScrollView scroll;
    private LinearLayout dashboard;
    private int current;

    private final String[] names = {"الرئيسية", "الجهاز", "الشبكة", "الاستهلاك", "التنظيف", "المساعد"};
    private final String[] symbols = {"⌂", "◉", "⌁", "▥", "✦", "AI"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        getWindow().getDecorView().setSystemUiVisibility(
                0);
        ui = new Ui(this);
        pages = new Page[] {
                new StatusPage(this), new NetworkPage(this),
                new UsagePage(this), new CleanerPage(this), new AIPage(this) };
        if (state != null) current = state.getInt("tab", 0);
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
        TextView brandName = makeText("العالمي", 23, Ui.INK, true);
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

        LinearLayout nav = new LinearLayout(this);
        nav.setPadding(ui.dp(6), ui.dp(7), ui.dp(6), ui.dp(7));
        nav.setBackgroundColor(Color.BLACK);
        nav.setElevation(ui.dp(7));
        nav.setGravity(Gravity.CENTER);
        tabs = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            TextView tab = makeText(symbols[i] + "\n" + names[i], 10, Ui.MUTED, true);
            tab.setGravity(Gravity.CENTER);
            tab.setLineSpacing(ui.dp(2), 1.0f);
            tab.setPadding(ui.dp(2), ui.dp(6), ui.dp(2), ui.dp(6));
            tab.setOnClickListener(v -> open(index));
            tabs[i] = tab;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            p.setMargins(ui.dp(2), 0, ui.dp(2), 0);
            nav.addView(tab, p);
        }
        screen.addView(nav);

        for (Page page : pages) {
            page.root.setPadding(ui.dp(17), ui.dp(17), ui.dp(17), ui.dp(28));
            page.root.setClipToPadding(false);
            page.root.setBackgroundColor(Ui.PAGE);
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

        TextView greeting = makeText("مرحباً بك في العالمي", 18, Ui.INK, true);
        root.addView(greeting);
        TextView sub = makeText("كل أدوات متابعة هاتفك في مكان واحد", 12, Ui.MUTED, false);
        sub.setPadding(0, ui.dp(3), 0, ui.dp(12));
        root.addView(sub);

        TextView cleanCircle = makeText("اضغط هنا لـ", 19, Ui.INK, true);
        cleanCircle.setGravity(Gravity.CENTER);
        cleanCircle.setBackground(gradient(Color.rgb(24, 24, 26), Color.rgb(34, 34, 36), 1000));
        GradientDrawable ring = gradient(Color.WHITE, Color.rgb(250, 250, 252), 1000);
        ring.setStroke(ui.dp(7), Color.rgb(0, 229, 255));
        ring = gradient(Color.rgb(13, 25, 48), Color.rgb(20, 17, 48), 1000);
        ring.setStroke(ui.dp(7), Color.rgb(0, 229, 255));
        cleanCircle.setBackground(ring);
        cleanCircle.setElevation(ui.dp(5));
        cleanCircle.setOnClickListener(v -> open(4));
        LinearLayout.LayoutParams circleParams = new LinearLayout.LayoutParams(ui.dp(210), ui.dp(210));
        circleParams.gravity = Gravity.CENTER_HORIZONTAL;
        circleParams.topMargin = ui.dp(12);
        circleParams.bottomMargin = ui.dp(20);
        root.addView(cleanCircle, circleParams);
        TextView cleanWord = makeText("تنظيف", 27, Ui.BLUE, true);
        cleanWord.setGravity(Gravity.CENTER);
        cleanWord.setOnClickListener(v -> open(4));
        root.addView(cleanWord, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(42)));

        addSection(root, "أدوات الهاتف");
        LinearLayout row = null;
        String[][] items = {
                {"فحص شامل", "افتح لمتابعة حالة الجهاز", "◉", "#087FCE", "1"},
                {"حذف المخلفات", "فحص الملفات المؤقتة", "▣", "#F07819", "4"},
                {"الملفات الكبيرة", "راجع الملفات قبل حذفها", "▰", "#2867D9", "4"},
                {"مساحة التخزين", "المستخدم والمتاح من المساحة", "▤", "#E6A000", "1"},
                {"الوقت المقضي على هاتفك", "إحصاءات الاستخدام المتاحة", "◷", "#00A86B", "3"},
                {"استخدام البيانات", "بيانات الهاتف والواي فاي", "▥", "#7951D5", "3"},
                {"سرعة الإنترنت", "اختبار الاتصال والشبكة", "◉", "#A64B12", "2"},
                {"حالة البطارية", "الشحن والحرارة والصحة", "▰", "#008C83", "1"},\n                {"ALALAMY AI", "مساعدك الذكي باللهجة المصرية", "AI", "#6B4EFF", "5"}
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
                    ui.dp(166), 1);
            tileParams.setMargins(ui.dp(5), ui.dp(5), ui.dp(5), ui.dp(7));
            row.addView(tile, tileParams);
        }
        TextView footer = makeText("ALALAMY  •  أدوات ذكية لمتابعة هاتفك", 10, Ui.MUTED, false);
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

        TextView icon = makeText(symbol, 23, WHITE, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(gradient(color, Color.rgb(0, 229, 255), 100));
        tile.addView(icon, new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)));

        TextView heading = makeText(title, 15, Ui.INK, true);
        heading.setPadding(0, ui.dp(10), 0, ui.dp(2));
        tile.addView(heading);
        TextView description = makeText(detail, 11, Ui.MUTED, false);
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
            tabs[i].setBackground(ui.rounded(selected ? Color.rgb(20, 63, 57) : Color.rgb(30, 30, 32), 13));
        }
        scroll.removeAllViews();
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
    }

    @Override protected void onPause() {
        if (pages != null && current > 0) pages[current - 1].hide();
        super.onPause();
    }


    @Override
    public void onBackPressed() {
        new AlertDialog.Builder(this)
                .setTitle("ALALAMY SYSTEM")
                .setMessage("هل أنت متأكد أنك تريد الخروج من تطبيق العالمي؟")
                .setPositiveButton("نعم، خروج", (dialog, which) -> finish())
                .setNegativeButton("لا، متابعة", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (pages != null && pages.length > 4) {
            ((AIPage) pages[4]).onSpeechResult(requestCode, resultCode, data);
        }
    }

    @Override protected void onDestroy() {
        if (pages != null && pages.length > 4) {
            ((AIPage) pages[4]).release();
        }
        super.onDestroy();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("tab", current);
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == REQUEST_STORAGE && pages != null && current > 0) pages[current - 1].show();
    }
}
