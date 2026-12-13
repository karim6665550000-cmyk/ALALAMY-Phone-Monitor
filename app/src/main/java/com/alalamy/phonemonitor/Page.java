package com.alalamy.phonemonitor;

import android.widget.LinearLayout;

abstract class Page {
    final MainActivity activity;
    final Ui ui;
    final LinearLayout root;

    Page(MainActivity activity) {
        this.activity = activity;
        this.ui = activity.ui;
        this.root = ui.column();
    }

    /** يُستدعى عند فتح الصفحة أو الرجوع إلى التطبيق. */
    abstract void show();

    /** يُستدعى عند مغادرة الصفحة. */
    void hide() { }
}
