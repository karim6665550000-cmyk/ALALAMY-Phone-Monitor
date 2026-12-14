package com.alalamy.phonemonitor;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** شاشة ترحيب قصيرة تعرض هوية التطبيق قبل فتح لوحة التحكم. */
public final class SplashActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean opened;
    private final Runnable openDashboard = this::launchDashboard;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(5, 10, 18));
        getWindow().setNavigationBarColor(Color.rgb(5, 10, 18));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(28), dp(32), dp(28), dp(32));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(7, 18, 34), Color.rgb(9, 31, 53), Color.rgb(4, 10, 19)});
        root.setBackground(background);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setContentDescription("أيقونة تطبيق العالمي");
        logo.setElevation(dp(12));
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(172), dp(172));
        root.addView(logo, logoParams);

        TextView brand = new TextView(this);
        brand.setText("فخرى العالمى");
        brand.setTextColor(Color.WHITE);
        brand.setTextSize(29);
        brand.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        brand.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        brandParams.topMargin = dp(24);
        root.addView(brand, brandParams);

        TextView title = new TextView(this);
        title.setText("ALALAMY NEXT GENERATION");
        title.setTextColor(Color.rgb(0, 215, 205));
        title.setTextSize(13);
        title.setLetterSpacing(0.12f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(8);
        root.addView(title, titleParams);

        View line = new View(this);
        GradientDrawable lineBg = new GradientDrawable();
        lineBg.setColor(Color.rgb(0, 190, 170));
        lineBg.setCornerRadius(dp(3));
        line.setBackground(lineBg);
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(dp(66), dp(3));
        lineParams.topMargin = dp(24);
        root.addView(line, lineParams);

        TextView tagline = new TextView(this);
        tagline.setText("منظومة ذكية متكاملة لهاتفك");
        tagline.setTextColor(Color.rgb(173, 192, 214));
        tagline.setTextSize(14);
        tagline.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams taglineParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        taglineParams.topMargin = dp(18);
        root.addView(tagline, taglineParams);

        TextView hint = new TextView(this);
        hint.setText("اضغط للمتابعة");
        hint.setTextColor(Color.rgb(117, 143, 171));
        hint.setTextSize(11);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hintParams.topMargin = dp(42);
        root.addView(hint, hintParams);

        root.setOnClickListener(v -> launchDashboard());
        setContentView(root);
        handler.postDelayed(openDashboard, 1900);
    }

    private void launchDashboard() {
        if (opened || isFinishing()) return;
        opened = true;
        handler.removeCallbacks(openDashboard);
        startActivity(new Intent(this, MainActivity.class));
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(openDashboard);
        super.onDestroy();
    }
}
