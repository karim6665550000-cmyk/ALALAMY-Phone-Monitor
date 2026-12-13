package com.alalamy.phonemonitor;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

class Ui {
    static final int NAVY = Color.rgb(13, 27, 50);
    static final int BLUE = Color.rgb(27, 105, 210);
    static final int RED = Color.rgb(190, 52, 52);
    static final int INK = Color.rgb(30, 42, 58);
    static final int MUTED = Color.rgb(105, 119, 138);
    static final int PAGE = Color.rgb(244, 247, 251);

    private final Context context;

    Ui(Context context) { this.context = context; }

    static String size(long bytes) {
        if (bytes < 1024) return Math.max(0, bytes) + " B";
        if (bytes < 1048576) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        if (bytes < 1073741824) return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
        return String.format(Locale.US, "%.2f GB", bytes / 1073741824.0);
    }

    int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    LinearLayout column() {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    TextView label(String value, int size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        view.setGravity(Gravity.RIGHT);
        return view;
    }

    TextView title(String value) {
        TextView view = label(value, 19, INK, true);
        view.setLayoutParams(spaced(8, 12));
        return view;
    }

    GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    LinearLayout.LayoutParams spaced(int top, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(top);
        params.bottomMargin = dp(bottom);
        return params;
    }

    Button button(String text, Runnable action) {
        return button(text, BLUE, action);
    }

    Button button(String text, int color, Runnable action) {
        Button button = new Button(context);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setBackground(rounded(color, 14));
        button.setOnClickListener(v -> action.run());
        button.setLayoutParams(spaced(8, 4));
        return button;
    }

    /** يضيف بطاقة ويعيد نص القيمة حتى يمكن تحديثه لاحقاً. */
    TextView card(LinearLayout parent, String title, String value, String detail) {
        LinearLayout card = column();
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(rounded(Color.WHITE, 18));
        card.addView(label(title, 14, MUTED, true));
        TextView valueView = label(value, 18, INK, true);
        card.addView(valueView, spaced(4, 0));
        card.addView(label(detail, 12, MUTED, false), spaced(5, 0));
        parent.addView(card, spaced(0, 11));
        return valueView;
    }
}
