package com.alalamy.phonemonitor;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;

public class MainActivity extends Activity {
    static final int REQUEST_STORAGE = 1;

    Ui ui;
    private Page[] pages;
    private Button[] tabs;
    private ScrollView scroll;
    private int current;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Ui.NAVY);
        getWindow().setNavigationBarColor(Ui.NAVY);
        ui = new Ui(this);
        pages = new Page[] {
                new StatusPage(this), new NetworkPage(this),
                new UsagePage(this), new CleanerPage(this) };
        if (state != null) current = state.getInt("tab", 0);
        buildScreen();
    }

    private void buildScreen() {
        LinearLayout screen = ui.column();
        screen.setBackgroundColor(Ui.NAVY);
        screen.setFitsSystemWindows(true);

        LinearLayout header = ui.column();
        header.setPadding(ui.dp(20), ui.dp(14), ui.dp(20), ui.dp(10));
        header.addView(ui.label("العالمي", 26, Color.WHITE, true));
        header.addView(ui.label("مركز مراقبة وتنظيف الهاتف", 13, Color.rgb(198, 215, 238), false));
        screen.addView(header);

        LinearLayout bar = new LinearLayout(this);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bar.setPadding(ui.dp(8), 0, ui.dp(8), ui.dp(8));
        String[] names = {"الجهاز", "الشبكة", "الاستهلاك", "التنظيف"};
        tabs = new Button[names.length];
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            tabs[i] = ui.button(names[i], () -> open(index));
            tabs[i].setTextSize(12);
            tabs[i].setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ui.dp(44), 1);
            params.setMargins(ui.dp(3), 0, ui.dp(3), 0);
            bar.addView(tabs[i], params);
        }
        screen.addView(bar);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Ui.PAGE);
        screen.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        for (Page page : pages) page.root.setPadding(ui.dp(20), ui.dp(10), ui.dp(20), ui.dp(28));
        setContentView(screen);
    }

    private void open(int index) {
        pages[current].hide();
        current = index;
        attach();
        scroll.scrollTo(0, 0);
    }

    private void attach() {
        for (int i = 0; i < tabs.length; i++)
            tabs[i].setBackground(ui.rounded(i == current ? Ui.BLUE : Color.rgb(36, 54, 84), 12));
        scroll.removeAllViews();
        scroll.addView(pages[current].root);
        pages[current].show();
    }

    @Override protected void onResume() {
        super.onResume();
        attach();
    }

    @Override protected void onPause() {
        pages[current].hide();
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("tab", current);
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == REQUEST_STORAGE) pages[current].show();
    }
}
