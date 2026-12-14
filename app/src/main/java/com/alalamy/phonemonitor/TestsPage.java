package com.alalamy.phonemonitor;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import java.util.List;
import android.content.Intent;
import android.provider.MediaStore;

/** اختبارات يدوية آمنة لمكونات الهاتف باستخدام واجهات Android العامة. */
final class TestsPage {
    private final MainActivity activity;

    TestsPage(MainActivity activity) {
        this.activity = activity;
    }

    void show() {
        String sensorSummary = sensorCount() + " مستشعر";
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        content.setPadding(pad, pad, pad, pad);
        addButton(content, "اختبار ألوان الشاشة", this::showColorTest);
        addButton(content, "اختبار مناطق اللمس", this::showTouchTest);
        addButton(content, "عرض المستشعرات • " + sensorSummary, this::showSensors);
        addButton(content, "فتح الكاميرا للاختبار", this::openCamera);
        new AlertDialog.Builder(activity).setTitle("أدوات اختبار مكونات الهاتف")
                .setView(content).setNegativeButton("رجوع", null).show();
    }

    private void addButton(LinearLayout parent, String title, Runnable action) {
        android.widget.Button button = new android.widget.Button(activity);
        button.setText(title);
        button.setAllCaps(false);
        button.setTextColor(Color.rgb(241, 246, 253));
        button.setTextSize(14);
        button.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.rgb(22, 34, 52));
        shape.setCornerRadius(dp(14));
        shape.setStroke(dp(1), Color.rgb(42, 62, 86));
        button.setBackground(shape);
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(8);
        parent.addView(button, params);
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private int sensorCount() {
        SensorManager manager = (SensorManager) activity.getSystemService(Context.SENSOR_SERVICE);
        return manager == null ? 0 : manager.getSensorList(Sensor.TYPE_ALL).size();
    }

    private void openCamera() {
        try {
            activity.startActivity(new Intent(MediaStore.ACTION_IMAGE_CAPTURE));
        } catch (Exception ignored) {
            showMessage("تطبيق الكاميرا غير متاح على هذا الجهاز.");
        }
    }

    private void showColorTest() {
        final int[] colors = {Color.WHITE, Color.BLACK, Color.RED, Color.GREEN, Color.BLUE, Color.GRAY};
        final String[] names = {"أبيض", "أسود", "أحمر", "أخضر", "أزرق", "رمادي"};
        final int[] index = {0};
        final View colorView = new View(activity);
        colorView.setBackgroundColor(colors[0]);
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("اختبار الشاشة • " + names[0])
                .setView(colorView).setPositiveButton("التالي", null)
                .setNegativeButton("إنهاء", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    if (index[0] >= colors.length - 1) {
                        dialog.dismiss();
                        return;
                    }
                    index[0]++;
                    colorView.setBackgroundColor(colors[index[0]]);
                    dialog.setTitle("اختبار الشاشة • " + names[index[0]]);
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setText(
                            index[0] == colors.length - 1 ? "إنهاء الاختبار" : "التالي");
                }));
        dialog.show();
    }

    private void showTouchTest() {
        TouchGrid grid = new TouchGrid(activity);
        new AlertDialog.Builder(activity).setTitle("اختبار استجابة اللمس")
                .setView(grid).setPositiveButton("إعادة", (d, w) -> showTouchTest())
                .setNegativeButton("إنهاء", null).show();
    }

    private void showSensors() {
        SensorManager manager = (SensorManager) activity.getSystemService(Context.SENSOR_SERVICE);
        if (manager == null) {
            showMessage("قائمة المستشعرات غير متاحة.");
            return;
        }
        List<Sensor> sensors = manager.getSensorList(Sensor.TYPE_ALL);
        StringBuilder result = new StringBuilder();
        for (Sensor sensor : sensors) {
            result.append("• ").append(sensor.getName()).append('\n')
                    .append("  ").append(sensor.getVendor())
                    .append(" — النطاق: ").append(sensor.getMaximumRange()).append("\n\n");
        }
        if (result.length() == 0) result.append("لم يعلن النظام عن مستشعرات.");
        showMessage(result.toString());
    }

    private void showMessage(String message) {
        new AlertDialog.Builder(activity).setTitle("نتيجة الفحص").setMessage(message)
                .setPositiveButton("إغلاق", null).show();
    }

    private static final class TouchGrid extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean[][] touched = new boolean[4][6];
        private int count;

        TouchGrid(Context context) {
            super(context);
            setMinimumHeight(dp(context, 420));
            setBackgroundColor(Color.rgb(5, 10, 22));
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cellWidth = getWidth() / 4f;
            float footerHeight = dp(getContext(), 36);
            float gridHeight = Math.max(1f, getHeight() - footerHeight);
            float cellHeight = gridHeight / 6f;
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(22);
            for (int y = 0; y < 6; y++) {
                for (int x = 0; x < 4; x++) {
                    paint.setColor(touched[x][y] ? Color.rgb(0, 180, 150) : Color.rgb(30, 58, 86));
                    canvas.drawRoundRect(x * cellWidth + 5, y * cellHeight + 5,
                            (x + 1) * cellWidth - 5, (y + 1) * cellHeight - 5, 12, 12, paint);
                    paint.setColor(Color.WHITE);
                    canvas.drawText(touched[x][y] ? "✓" : "المس",
                            x * cellWidth + cellWidth / 2, y * cellHeight + cellHeight / 2 + 8, paint);
                }
            }
            paint.setTextSize(14);
            paint.setColor(Color.WHITE);
            paint.setColor(Color.rgb(5, 10, 22));
            canvas.drawRect(0, gridHeight, getWidth(), getHeight(), paint);
            paint.setColor(Color.WHITE);
            paint.setTextSize(14);
            canvas.drawText("تم اختبار " + count + " من 24 منطقة",
                    getWidth() / 2f, gridHeight + footerHeight * 0.68f, paint);
        }

        private static int dp(Context context, int value) {
            return Math.round(value * context.getResources().getDisplayMetrics().density);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_MOVE) {
                int x = Math.min(3, Math.max(0, (int) (event.getX() * 4 / Math.max(1, getWidth()))));
                float footerHeight = dp(getContext(), 36);
                float gridHeight = Math.max(1f, getHeight() - footerHeight);
                if (event.getY() >= gridHeight) return true;
                int y = Math.min(5, Math.max(0, (int) (event.getY() * 6 / gridHeight)));
                if (!touched[x][y]) {
                    touched[x][y] = true;
                    count++;
                    invalidate();
                }
                return true;
            }
            return true;
        }
    }
}
