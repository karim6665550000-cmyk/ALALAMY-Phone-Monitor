package com.alalamy.phonemonitor;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

class Ui {
    static final int NAVY = Color.rgb(0, 0, 0);
    static final int BLUE = Color.rgb(0, 195, 160);
    static final int RED = Color.rgb(214, 75, 75);
    static final int INK = Color.rgb(245, 247, 250);
    static final int MUTED = Color.rgb(166, 170, 178);
    static final int PAGE = Color.rgb(0, 0, 0);
    static final int CARD = Color.rgb(31, 31, 33);
    static final int LINE = Color.rgb(59, 59, 62);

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
        button.setBackground(rounded(color, 24));
        button.setOnClickListener(v -> action.run());
        button.setLayoutParams(spaced(8, 4));
        return button;
    }

    /** بطاقة داكنة بحدود هادئة ولمسة تركواز. */
    TextView card(LinearLayout parent, String title, String value, String detail) {
        LinearLayout card = column();
        card.setPadding(dp(18), dp(17), dp(18), dp(17));
        GradientDrawable surface = rounded(CARD, 20);
        surface.setStroke(dp(1), Color.rgb(43, 43, 46));
        card.setBackground(surface);
        card.setElevation(dp(1));
        card.setClipToOutline(true);

        LinearLayout headingRow = new LinearLayout(context);
        headingRow.setGravity(Gravity.CENTER_VERTICAL);
        headingRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView marker = label("●", 8, BLUE, true);
        marker.setGravity(Gravity.CENTER);
        marker.setBackground(rounded(Color.rgb(15, 69, 61), 20));
        marker.setPadding(dp(8), dp(7), dp(8), dp(7));
        headingRow.addView(marker);
        TextView heading = label(title, 13, MUTED, true);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        headingParams.setMargins(dp(9), 0, 0, 0);
        headingRow.addView(heading, headingParams);
        card.addView(headingRow);

        TextView valueView = label(value, 19, INK, true);
        valueView.setLineSpacing(dp(2), 1.0f);
        card.addView(valueView, spaced(10, 0));

        View divider = new View(context);
        divider.setBackgroundColor(LINE);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        dividerParams.topMargin = dp(11);
        dividerParams.bottomMargin = dp(9);
        card.addView(divider, dividerParams);

        TextView description = label(detail, 12, MUTED, false);
        description.setLineSpacing(dp(3), 1.0f);
        card.addView(description);
        parent.addView(card, spaced(0, 13));
        return valueView;
    }
}
