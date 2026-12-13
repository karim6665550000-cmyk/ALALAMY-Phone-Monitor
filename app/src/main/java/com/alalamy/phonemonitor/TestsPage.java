package com.alalamy.phonemonitor;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.view.MotionEvent;
import android.view.View;
import java.util.List;

/** اختبارات تفاعلية آمنة للمكونات التي يمكن فحصها من واجهات Android العامة. */
class TestsPage extends Page {
    TestsPage(MainActivity activity) { super(activity); }

    @Override void show() {
        root.removeAllViews();
        root.addView(ui.title("اختبارات مكونات الهاتف"));
        root.addView(ui.label("اختبارات يدوية لا تغيّر إعدادات الجهاز ولا ترسل بيانات للخارج.",
                12, Ui.MUTED, false), ui.spaced(0, 14));
        ui.card(root, "اختبار الشاشة", "الألوان والسطوع", "اعرض ألوانًا كاملة الشاشة لاكتشاف البقع أو اختلاف الألوان بصريًا.");
        root.addView(ui.button("بدء اختبار الشاشة والألوان", this::showColorTest));
        ui.card(root, "اختبار اللمس", "تغطية مناطق الشاشة", "المس كل مربعات الشبكة للتأكد من استجابة مناطق الشاشة.");
        root.addView(ui.button("بدء اختبار اللمس", this::showTouchTest));
        ui.card(root, "المستشعرات", sensorCount(), "عرض المستشعرات التي يعلن عنها نظام Android في جهازك.");
        root.addView(ui.button("عرض قائمة المستشعرات", this::showSensors));
        ui.card(root, "الكاميرات", cameraCount(), "عرض الكاميرات التي يكشفها النظام دون تشغيلها أو التقاط صور.");
        root.addView(ui.button("عرض معلومات الكاميرات", this::showCameras));
        root.addView(ui.label("مهم: الاختبارات البصرية لا تثبت سلامة المكوّن بشكل قطعي. اختبارات الميكروفون والسماعة والكاميرا تحتاج تشغيلًا واختبارًا فعليًا بإذن المستخدم.",
                11, Ui.MUTED, false), ui.spaced(14, 8));
    }

    private String sensorCount() {
        SensorManager sm = (SensorManager) activity.getSystemService(Context.SENSOR_SERVICE);
        return sm == null ? "غير متاح" : sm.getSensorList(Sensor.TYPE_ALL).size() + " مستشعر";
    }

    private String cameraCount() {
        try {
            CameraManager cm = (CameraManager) activity.getSystemService(Context.CAMERA_SERVICE);
            return cm == null ? "غير متاح" : cm.getCameraIdList().length + " كاميرا";
        } catch (Exception e) {
            return "غير متاح على هذا الجهاز";
        }
    }

    private void showColorTest() {
        final int[] colors = {Color.WHITE, Color.BLACK, Color.RED, Color.GREEN, Color.BLUE, Color.GRAY};
        final String[] labels = {"أبيض", "أسود", "أحمر", "أخضر", "أزرق", "رمادي"};
        final int[] index = {0};
        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("اختبار ألوان الشاشة")
                .setMessage("اضغط التالي للتبديل بين الألوان. اضغط إنهاء عند الانتهاء.")
                .setPositiveButton("التالي", null)
                .setNegativeButton("إنهاء", (d, w) -> { })
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                index[0] = (index[0] + 1) % colors.length;
                dialog.getWindow().getDecorView().setBackgroundColor(colors[index[0]]);
                dialog.setTitle("اختبار الشاشة • " + labels[index[0]]);
            });
            dialog.getWindow().getDecorView().setBackgroundColor(colors[0]);
            dialog.setTitle("اختبار الشاشة • " + labels[0]);
        });
        dialog.show();
    }

    private void showTouchTest() {
        final TouchGrid grid = new TouchGrid(activity);
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("اختبار استجابة اللمس")
                .setView(grid)
                .setPositiveButton("إعادة", (d, w) -> showTouchTest())
                .setNegativeButton("إنهاء", null)
                .create();
        dialog.show();
    }

    private void showSensors() {
        SensorManager sm = (SensorManager) activity.getSystemService(Context.SENSOR_SERVICE);
        if (sm == null) {
            new AlertDialog.Builder(activity).setMessage("قائمة المستشعرات غير متاحة.").setPositiveButton("إغلاق", null).show();
            return;
        }
        List<Sensor> sensors = sm.getSensorList(Sensor.TYPE_ALL);
        StringBuilder text = new StringBuilder();
        for (Sensor sensor : sensors) {
            text.append("• ").append(sensor.getName()).append("\n")
                    .append("  ").append(sensor.getVendor()).append(" — ")
                    .append(sensor.getMaximumRange()).append("\n\n");
        }
        if (text.length() == 0) text.append("لم يعلن النظام عن مستشعرات.");
        new AlertDialog.Builder(activity).setTitle("مستشعرات الهاتف")
                .setMessage(text.toString()).setPositiveButton("إغلاق", null).show();
    }

    private void showCameras() {
        StringBuilder text = new StringBuilder();
        try {
            CameraManager cm = (CameraManager) activity.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) throw new IllegalStateException();
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics c = cm.getCameraCharacteristics(id);
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                String side = facing == null ? "غير محدد" :
                        facing == CameraCharacteristics.LENS_FACING_FRONT ? "أمامية" :
                        facing == CameraCharacteristics.LENS_FACING_BACK ? "خلفية" : "خارجية";
                text.append("الكاميرا ").append(id).append(": ").append(side).append("\n");
            }
        } catch (Exception e) {
            text.append("تعذر قراءة معلومات الكاميرات على هذا الجهاز.");
        }
        if (text.length() == 0) text.append("لم يتم العثور على كاميرات.");
        new AlertDialog.Builder(activity).setTitle("معلومات الكاميرات")
                .setMessage(text.toString()).setPositiveButton("إغلاق", null).show();
    }

    private static class TouchGrid extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean[][] touched = new boolean[4][6];
        private int count;
        TouchGrid(Context context) { super(context); setMinimumHeight(520); setBackgroundColor(Color.rgb(5, 10, 22)); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cw = getWidth() / 4f, ch = getHeight() / 6f;
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(25);
            for (int y=0;y<6;y++) for(int x=0;x<4;x++) {
                paint.setColor(touched[x][y] ? Color.rgb(0, 180, 150) : Color.rgb(30, 58, 86));
                paint.setStyle(Paint.Style.FILL);
                canvas.drawRoundRect(x*cw+5,y*ch+5,(x+1)*cw-5,(y+1)*ch-5,12,12,paint);
                paint.setColor(Color.WHITE);
                canvas.drawText(touched[x][y] ? "✓" : "المس", x*cw+cw/2, y*ch+ch/2+8, paint);
            }
            paint.setTextSize(15);
            paint.setColor(Color.WHITE);
            canvas.drawText("تم اختبار "+count+" من 24 منطقة", getWidth()/2f, getHeight()-8, paint);
        }
        @Override public boolean onTouchEvent(MotionEvent event) {
            if(event.getAction()==MotionEvent.ACTION_DOWN || event.getAction()==MotionEvent.ACTION_MOVE) {
                int x=Math.min(3,Math.max(0,(int)(event.getX()*4/getWidth())));
                int y=Math.min(5,Math.max(0,(int)(event.getY()*6/getHeight())));
                if(!touched[x][y]) { touched[x][y]=true; count++; invalidate(); }
                return true;
            }
            return true;
        }
    }
}
