package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import java.util.ArrayList;

/** User-driven file sharing through Android's secure system chooser. */
public class FileTransferPage {
    private final Activity activity;
    private final int bg = Color.rgb(7,11,19), panel = Color.rgb(17,25,39);
    private final int white = Color.rgb(241,246,253), muted = Color.rgb(151,166,187);
    private static final int PICK_FILES = 7101;

    public FileTransferPage(Activity activity) { this.activity = activity; }

    public void show() {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(22), dp(20), dp(22));
        page.setBackgroundColor(bg);

        TextView title = label("نقل الملفات", 23, white, true);
        page.addView(title);
        TextView intro = label("إرسال واستقبال الصور والفيديوهات والمستندات والملفات بموافقتك.", 14, muted, false);
        intro.setPadding(0, dp(10), 0, dp(18));
        page.addView(intro);

        addCard(page, "إرسال ملفات", "اختار ملف أو أكثر، ثم اختر Bluetooth أو Wi-Fi Direct أو أي وسيلة مشاركة متاحة على هاتفك.", "اختيار الملفات", () -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.setType("*/*");
            pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            activity.startActivityForResult(pick, PICK_FILES);
        });

        addCard(page, "استقبال ملفات", "استقبل ملفًا من قائمة المشاركة في الجهاز الآخر باختيار «العالمي». سيطلب التطبيق منك تحديد مكان الحفظ قبل نسخ الملف.", "طريقة الاستقبال", () -> new AlertDialog.Builder(activity)
                .setTitle("استقبال ملف")
                .setMessage("من الجهاز المرسل افتح الملف واضغط مشاركة، ثم اختر «العالمي». بعد وصول الملف ستحدد مكان حفظه بنفسك. ويمكنك استخدام Bluetooth أو Wi-Fi Direct من إعدادات الجهازين.")
                .setPositiveButton("إعدادات Bluetooth", (d,w) -> {
                    try { activity.startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)); }
                    catch (Exception e) { Toast.makeText(activity, "الإعداد غير متاح", Toast.LENGTH_SHORT).show(); }
                }).setNegativeButton("إغلاق", null).show());

        TextView note = label("ملاحظة: طرق النقل المتاحة تعتمد على الجهاز وإصدار Android. لا يبدأ أي استقبال أو إرسال في الخلفية، ولا يتم فتح الملفات المستلمة تلقائيًا.", 12, muted, false);
        note.setPadding(dp(4), dp(16), dp(4), 0);
        page.addView(note);

        new AlertDialog.Builder(activity).setTitle("فخرى العالمى • نقل الملفات")
                .setView(page).setNegativeButton("إغلاق", null).show();
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != PICK_FILES || resultCode != Activity.RESULT_OK || data == null) return;
        ArrayList<Uri> uris = new ArrayList<>();
        if (data.getClipData() != null) {
            for (int i=0; i<data.getClipData().getItemCount(); i++) uris.add(data.getClipData().getItemAt(i).getUri());
        } else if (data.getData() != null) uris.add(data.getData());
        if (uris.isEmpty()) return;
        Intent send = new Intent(uris.size() == 1 ? Intent.ACTION_SEND : Intent.ACTION_SEND_MULTIPLE);
        send.setType("*/*");
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (uris.size() == 1) send.putExtra(Intent.EXTRA_STREAM, uris.get(0));
        else send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        send.setClipData(data.getClipData());
        if (send.getClipData() == null && uris.size() == 1) {
            android.content.ClipData clip = android.content.ClipData.newUri(activity.getContentResolver(), "ملف", uris.get(0));
            send.setClipData(clip);
        }
        activity.startActivity(Intent.createChooser(send, "إرسال الملفات عبر Bluetooth أو Wi-Fi أو تطبيق آخر"));
    }

    private void addCard(LinearLayout parent, String title, String body, String action, Runnable click) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(panel); shape.setCornerRadius(dp(18));
        card.setBackground(shape);
        TextView h = label(title, 17, white, true); card.addView(h);
        TextView desc = label(body, 13, muted, false);
        desc.setPadding(0, dp(8), 0, dp(13)); card.addView(desc);
        TextView button = label(action + "  ›", 14, Color.rgb(0,210,190), true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(10), dp(10), dp(10), dp(10));
        button.setBackground(round(Color.rgb(25,48,62)));
        button.setOnClickListener(v -> click.run()); card.addView(button);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(12);
        parent.addView(card,p);
    }
    private TextView label(String s,int size,int color,boolean bold) {
        TextView v=new TextView(activity); v.setText(s); v.setTextSize(size); v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL)); return v;
    }
    private GradientDrawable round(int color) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(12)); return d; }
    private int dp(int n) { return Math.round(n*activity.getResources().getDisplayMetrics().density); }
}
