package com.alalamy.phonemonitor;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    static final int REQUEST_STORAGE = 1;

    Ui ui;
    private Page[] pages;
    private Button[] tabs;
    private ScrollView scroll;
    private int current;

    private final String[] names = {"الجهاز", "الشبكة", "الاستهلاك", "التنظيف"};
    private final String[] symbols = {"◉", "⌁", "▤", "✦"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(9, 20, 39));
        getWindow().setNavigationBarColor(Color.rgb(9, 20, 39));
        getWindow().getDecorView().setSystemUiVisibility(0);
        ui = new Ui(this);
        pages = new Page[] {
                new StatusPage(this), new NetworkPage(this),
                new UsagePage(this), new CleanerPage(this) };
        if (state != null) current = state.getInt("tab", 0);
        buildScreen();
    }

    private GradientDrawable gradient(int top, int bottom, int radius) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{top, bottom});
        drawable.setCornerRadius(ui.dp(radius));
        return drawable;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        v.setGravity(Gravity.RIGHT);
        return v;
    }

    private void buildScreen() {
        LinearLayout screen = ui.column();
        screen.setBackgroundColor(Ui.PAGE);
        screen.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout top = ui.column();
        top.setPadding(ui.dp(20), ui.dp(17), ui.dp(20), ui.dp(19));
        top.setBackground(gradient(Color.rgb(9, 20, 39), Color.rgb(20, 49, 87), 0));
        top.setElevation(ui.dp(5));

        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout brandText = ui.column();
        TextView brand = text("العالمي", 25, Color.WHITE, true);
        TextView tagline = text("مراقبة ذكية لصحة هاتفك", 12, Color.rgb(190, 211, 237), false);
        brandText.addView(brand);
        brandText.addView(tagline);
        brandRow.addView(brandText, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView mark = new TextView(this);
        mark.setText("A");
        mark.setTextColor(Color.WHITE);
        mark.setTextSize(22);
        mark.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        mark.setGravity(Gravity.CENTER);
        GradientDrawable markBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(52, 151, 255), Color.rgb(30, 91, 190)});
        markBg.setCornerRadius(ui.dp(17));
        mark.setBackground(markBg);
        brandRow.addView(mark, new LinearLayout.LayoutParams(ui.dp(52), ui.dp(52)));
        top.addView(brandRow);

        TextView welcome = text("كل تفاصيل هاتفك في مكان واحد", 17, Color.WHITE, true);
        welcome.setGravity(Gravity.RIGHT);
        welcome.setPadding(0, ui.dp(19), 0, ui.dp(4));
        top.addView(welcome);
        TextView subtitle = text("تابع الأداء والاتصال والمساحة بسهولة", 12,
                Color.rgb(190, 211, 237), false);
        top.addView(subtitle);
        screen.addView(top);

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        nav.setBackgroundColor(Color.WHITE);
        tabs = new Button[names.length];
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            tabs[i] = new Button(this);
            tabs[i].setText(symbols[i] + "  " + names[i]);
            tabs[i].setTextSize(12);
            tabs[i].setTextColor(Ui.INK);
            tabs[i].setAllCaps(false);
            tabs[i].setMinHeight(0);
            tabs[i].setMinimumHeight(0);
            tabs[i].setPadding(ui.dp(3), 0, ui.dp(3), 0);
            tabs[i].setStateListAnimator(null);
            tabs[i].setOnClickListener(v -> open(index));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ui.dp(43), 1);
            params.setMargins(ui.dp(3), 0, ui.dp(3), 0);
            nav.addView(tabs[i], params);
        }
        screen.addView(nav);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(Ui.PAGE);
        screen.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        TextView footer = text("ALALAMY  •  SMART DEVICE CARE", 10,
                Color.rgb(135, 148, 166), true);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, ui.dp(9), 0, ui.dp(10));
        footer.setBackgroundColor(Ui.PAGE);
        screen.addView(footer);

        for (Page page : pages) {
            page.root.setPadding(ui.dp(18), ui.dp(15), ui.dp(18), ui.dp(26));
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
            tabs[i].setTextColor(selected ? Color.WHITE : Ui.MUTED);
            tabs[i].setBackground(ui.rounded(
                    selected ? Ui.BLUE : Color.rgb(242, 245, 250), 13));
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
