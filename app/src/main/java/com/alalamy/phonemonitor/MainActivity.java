package com.alalamy.phonemonitor;

import android.app.Activity;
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
    private int current;

    private final String[] names = {"الجهاز", "الشبكة", "الاستهلاك", "التنظيف"};
    private final String[] symbols = {"⌂", "⌁", "▥", "✦"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(8, 18, 35));
        getWindow().setNavigationBarColor(Color.rgb(8, 18, 35));
        getWindow().getDecorView().setSystemUiVisibility(0);
        ui = new Ui(this);
        pages = new Page[] {
                new StatusPage(this), new NetworkPage(this),
                new UsagePage(this), new CleanerPage(this) };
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

        LinearLayout hero = ui.column();
        hero.setPadding(ui.dp(22), ui.dp(17), ui.dp(22), ui.dp(23));
        hero.setBackground(gradient(Color.rgb(8, 18, 35), Color.rgb(22, 64, 112), 0));

        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout brandStack = ui.column();
        TextView brand = makeText("العالمي", 27, WHITE, true);
        TextView subBrand = makeText("ALALAMY  /  PHONE MONITOR", 9,
                Color.rgb(164, 197, 231), true);
        brandStack.addView(brand);
        brandStack.addView(subBrand);
        brandRow.addView(brandStack, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView logo = makeText("A", 23, WHITE, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(gradient(Color.rgb(70, 169, 255), Color.rgb(33, 103, 208), 18));
        brandRow.addView(logo, new LinearLayout.LayoutParams(ui.dp(54), ui.dp(54)));
        hero.addView(brandRow);

        LinearLayout statusPill = new LinearLayout(this);
        statusPill.setGravity(Gravity.CENTER_VERTICAL);
        statusPill.setOrientation(LinearLayout.HORIZONTAL);
        statusPill.setPadding(ui.dp(11), ui.dp(6), ui.dp(11), ui.dp(6));
        statusPill.setBackground(gradient(Color.rgb(34, 75, 112), Color.rgb(29, 63, 99), 30));
        TextView dot = makeText("●", 9, Color.rgb(91, 224, 166), true);
        dot.setGravity(Gravity.CENTER);
        statusPill.addView(dot);
        TextView statusLabel = makeText("مركز متابعة الهاتف", 11,
                Color.rgb(220, 235, 250), true);
        LinearLayout.LayoutParams statusTextParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        statusTextParams.setMargins(ui.dp(7), 0, 0, 0);
        statusPill.addView(statusLabel, statusTextParams);
        LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pillParams.topMargin = ui.dp(20);
        hero.addView(statusPill, pillParams);

        TextView headline = makeText("كل حالة جهازك…", 21, WHITE, true);
        headline.setPadding(0, ui.dp(13), 0, 0);
        hero.addView(headline);
        TextView description = makeText("معلومات واضحة وأدوات ذكية لمتابعة أداء هاتفك يومياً",
                12, Color.rgb(190, 211, 237), false);
        description.setPadding(0, ui.dp(3), 0, 0);
        hero.addView(description);
        screen.addView(hero);

        LinearLayout navWrap = new LinearLayout(this);
        navWrap.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
        navWrap.setBackgroundColor(WHITE);
        navWrap.setElevation(ui.dp(4));
        navWrap.setGravity(Gravity.CENTER);
        tabs = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            TextView tab = makeText(symbols[i] + "\n" + names[i], 11, Ui.MUTED, true);
            tab.setGravity(Gravity.CENTER);
            tab.setLineSpacing(ui.dp(2), 1.0f);
            tab.setPadding(ui.dp(2), ui.dp(7), ui.dp(2), ui.dp(7));
            tab.setBackground(ui.rounded(Color.rgb(244, 247, 251), 15));
            tab.setOnClickListener(v -> open(index));
            tabs[i] = tab;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            p.setMargins(ui.dp(3), 0, ui.dp(3), 0);
            navWrap.addView(tab, p);
        }
        screen.addView(navWrap);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(Ui.PAGE);
        screen.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        TextView footer = makeText("مصمم بعناية لهاتفك  •  ALALAMY", 10,
                Color.rgb(142, 155, 174), true);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, ui.dp(10), 0, ui.dp(12));
        footer.setBackgroundColor(Ui.PAGE);
        screen.addView(footer);

        for (Page page : pages) {
            page.root.setPadding(ui.dp(17), ui.dp(17), ui.dp(17), ui.dp(28));
            page.root.setClipToPadding(false);
        }
        setContentView(screen);
        attach();
    }

    private void open(int index) {
        if (index < 0 || index >= pages.length || index == current) return;
        pages[current].hide();
        current = index;
        attach();
        scroll.scrollTo(0, 0);
    }

    private void attach() {
        if (tabs == null || scroll == null || pages == null) return;
        for (int i = 0; i < tabs.length; i++) {
            boolean selected = i == current;
            tabs[i].setTextColor(selected ? WHITE : Ui.MUTED);
            tabs[i].setBackground(ui.rounded(selected ? Ui.BLUE : Color.rgb(244, 247, 251), 15));
            tabs[i].setElevation(selected ? ui.dp(3) : 0);
        }
        scroll.removeAllViews();
        scroll.addView(pages[current].root);
        pages[current].show();
    }

    @Override protected void onResume() {
        super.onResume();
        if (pages != null) attach();
    }

    @Override protected void onPause() {
        if (pages != null) pages[current].hide();
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("tab", current);
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == REQUEST_STORAGE && pages != null) pages[current].show();
    }
}
