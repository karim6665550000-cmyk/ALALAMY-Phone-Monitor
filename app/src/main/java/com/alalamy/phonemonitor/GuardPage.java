package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Transparent device-settings and privacy checks; not a malware scanner. */
final class GuardPage {
    private final Activity a;
    private final int bg=Color.rgb(5,15,29), panel=Color.rgb(15,31,49),
            panel2=Color.rgb(20,42,62), cyan=Color.rgb(0,220,220),
            blue=Color.rgb(0,145,255), purple=Color.rgb(105,76,245),
            white=Color.rgb(238,247,255), muted=Color.rgb(151,177,197);
    private AlertDialog dialog;

    GuardPage(Activity activity){a=activity;}

    void show(){ showWelcome(); }

    private void showWelcome(){
        LinearLayout root=base();
        TextView brand=text("ALALAMY GUARD",12,cyan,true); brand.setGravity(Gravity.CENTER);
        root.addView(brand,match());
        PremiumIconView shield=new PremiumIconView(a,"guard",cyan);
        GradientDrawable halo=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(0,75,105),Color.rgb(22,26,74)});
        halo.setShape(GradientDrawable.OVAL); halo.setStroke(dp(2),cyan);
        LinearLayout emblem=new LinearLayout(a); emblem.setGravity(Gravity.CENTER); emblem.setBackground(halo);
        emblem.addView(shield,new LinearLayout.LayoutParams(dp(116),dp(116)));
        LinearLayout.LayoutParams ep=match(); ep.topMargin=dp(24); ep.gravity=Gravity.CENTER;
        root.addView(emblem,ep);
        TextView title=text("حماية ذكية لحياتك الرقمية",25,white,true); title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp=match();tp.topMargin=dp(24);root.addView(title,tp);
        TextView sub=text("افحص إعدادات الأمان والخصوصية واتصال الشبكة، واعرف ما يحتاج إلى تحسين.",14,muted,false);
        sub.setGravity(Gravity.CENTER);LinearLayout.LayoutParams sp=match();sp.topMargin=dp(10);root.addView(sub,sp);
        Button start=button("ابدأ الفحص الذكي");LinearLayout.LayoutParams bp=match();bp.topMargin=dp(28);root.addView(start,bp);
        start.setOnClickListener(v->showDashboard());
        showDialog(root,"الحارس الذكي");
    }

    private void showDashboard(){
        Snapshot s=scan();
        LinearLayout root=base();
        TextView brand=text("فخرى العالمى  •  ALALAMY GUARD",13,cyan,true);root.addView(brand,match());
        LinearLayout score=card();
        TextView scoreTitle=text("مؤشر إعدادات الأمان",14,muted,true);score.addView(scoreTitle,match());
        TextView number=text(s.score+"\\n/100",30,white,true);number.setGravity(Gravity.CENTER);
        GradientDrawable ring=new GradientDrawable();ring.setShape(GradientDrawable.OVAL);
        ring.setColor(Color.rgb(10,29,48));ring.setStroke(dp(6),cyan);number.setBackground(ring);
        LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(dp(132),dp(132));np.gravity=Gravity.CENTER;np.topMargin=dp(12);score.addView(number,np);
        TextView status=text(s.score>=85?"إعداداتك في حالة جيدة":s.score>=65?"هناك إعدادات تستحق المراجعة":"توجد إعدادات تحتاج إلى اهتمام",13,cyan,true);status.setGravity(Gravity.CENTER);score.addView(status,match());
        score.addView(text("النتيجة مبنية على الفحوصات المتاحة لهذا الجهاز فقط، وليست كشفاً عن الفيروسات.",11,muted,false),match());
        LinearLayout.LayoutParams cp=match();cp.topMargin=dp(14);root.addView(score,cp);
        TextView quick=text("إجراءات سريعة",18,white,true);LinearLayout.LayoutParams qp=match();qp.topMargin=dp(18);root.addView(quick,qp);
        addAction(root,"افحص هاتفي الآن","تحليل إعدادات القفل والتطوير والاتصال",this::showReport);
        addAction(root,"مراجعة الخصوصية","افتح لوحة خصوصية Android وأذونات التطبيقات",this::openPrivacy);
        addAction(root,"أمان Wi-Fi","تفاصيل الشبكة والاتصال بالراوتر",()->new WifiMonitorPage((MainActivity)a).show());
        addAction(root,"إدارة التطبيقات","راجع التطبيقات وأذوناتها من إعدادات النظام",()->openSettings(Settings.ACTION_APPLICATION_SETTINGS));
        addAction(root,"إعدادات حماية الجهاز","قفل الشاشة وخيارات الأمان المتاحة",()->openSettings(Settings.ACTION_SECURITY_SETTINGS));
        TextView note=text("لا نجمع بياناتك ولا نفحص أجهزة أخرى. بعض المعلومات يحجبها Android حسب إصدار النظام والشركة المصنّعة.",11,muted,false);
        LinearLayout.LayoutParams nt=match();nt.topMargin=dp(12);root.addView(note,nt);
        showDialog(root,"لوحة الحارس الذكي");
    }

    private void showReport(){
        Snapshot s=scan();LinearLayout root=base();
        TextView heading=text("نتيجة الفحص",22,white,true);heading.setGravity(Gravity.CENTER);root.addView(heading,match());
        TextView score=text(s.score+"\\n/100",30,cyan,true);score.setGravity(Gravity.CENTER);
        GradientDrawable ring=new GradientDrawable();ring.setShape(GradientDrawable.OVAL);ring.setColor(panel);ring.setStroke(dp(6),cyan);score.setBackground(ring);
        LinearLayout.LayoutParams sc=new LinearLayout.LayoutParams(dp(132),dp(132));sc.gravity=Gravity.CENTER;sc.topMargin=dp(10);root.addView(score,sc);
        for(String item:s.items)addResult(root,item);
        TextView footer=text("هذا فحص لإعدادات الجهاز الظاهرة للتطبيق، وليس شهادة خلو من البرمجيات الضارة.",11,muted,false);
        LinearLayout.LayoutParams fp=match();fp.topMargin=dp(12);root.addView(footer,fp);
        Button privacy=button("مراجعة لوحة الخصوصية");LinearLayout.LayoutParams pp=match();pp.topMargin=dp(12);root.addView(privacy,pp);privacy.setOnClickListener(v->openPrivacy());
        showDialog(root,"تقرير الحماية");
    }

    private Snapshot scan(){
        Snapshot r=new Snapshot();int score=100;
        KeyguardManager km=(KeyguardManager)a.getSystemService(Context.KEYGUARD_SERVICE);
        boolean locked=km!=null&&km.isDeviceSecure();
        r.items.add((locked?"✓":"! ")+"قفل الشاشة: "+(locked?"وسيلة قفل آمنة مفعّلة":"لا توجد وسيلة قفل آمنة مؤكدة"));
        if(!locked)score-=25;
        boolean dev=setting(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED)==1;
        boolean adb=setting(Settings.Global.ADB_ENABLED)==1;
        r.items.add((dev?"! ":"✓ ")+"خيارات المطوّر: "+(dev?"مفعّلة":"غير مفعّلة"));
        if(dev)score-=8;
        r.items.add((adb?"! ":"✓ ")+"تصحيح USB: "+(adb?"مفعّل":"غير مفعّل"));
        if(adb)score-=12;
        ConnectivityManager cm=(ConnectivityManager)a.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network n=cm==null?null:cm.getActiveNetwork();
        NetworkCapabilities caps=cm==null||n==null?null:cm.getNetworkCapabilities(n);
        boolean validated=caps!=null&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        r.items.add((validated?"✓ ":"! ")+"اتصال الإنترنت: "+(validated?"متاح":"غير متحقق حالياً"));
        Intent battery=a.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int temp=battery==null?-1:battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1);
        String t=temp>=0?String.format(Locale.getDefault(),"%.1f °م",temp/10f):"غير متاح";
        r.items.add("• حرارة البطارية: "+t+" (قراءة لحظية فقط)");
        r.score=Math.max(0,Math.min(100,score));return r;
    }
    private int setting(String key){try{return Settings.Global.getInt(a.getContentResolver(),key,0);}catch(Exception e){return 0;}}
    private void openPrivacy(){openSettings(Settings.ACTION_PRIVACY_SETTINGS);}
    private void openSettings(String action){
        try{a.startActivity(new Intent(action));}
        catch(Exception e){try{a.startActivity(new Intent(Settings.ACTION_SETTINGS));}catch(Exception ignored){}}
    }

    private void addAction(LinearLayout root,String title,String detail,Runnable action){
        LinearLayout row=card();row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        TextView icon=text("✦",23,cyan,true);icon.setGravity(Gravity.CENTER);row.addView(icon,new LinearLayout.LayoutParams(dp(44),dp(44)));
        LinearLayout labels=new LinearLayout(a);labels.setOrientation(LinearLayout.VERTICAL);
        TextView name=text(title,14,white,true);labels.addView(name,match());
        TextView hint=text(detail,10,muted,false);LinearLayout.LayoutParams hp=match();hp.topMargin=dp(3);labels.addView(hint,hp);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(10),0,dp(8),0);row.addView(labels,lp);
        TextView arrow=text("›",25,cyan,true);row.addView(arrow);
        LinearLayout.LayoutParams rp=match();rp.topMargin=dp(8);root.addView(row,rp);row.setOnClickListener(v->action.run());
    }
    private void addResult(LinearLayout root,String value){
        LinearLayout row=card();TextView t=text(value,13,white,false);row.addView(t,match());
        LinearLayout.LayoutParams p=match();p.topMargin=dp(8);root.addView(row,p);
    }
    private LinearLayout base(){
        ScrollView scroll=new ScrollView(a);scroll.setFillViewport(true);scroll.setBackgroundColor(bg);
        LinearLayout root=new LinearLayout(a);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(22),dp(18),dp(24));root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(root);root.setTag(scroll);return root;
    }
    private LinearLayout card(){
        LinearLayout v=new LinearLayout(a);v.setOrientation(LinearLayout.VERTICAL);v.setPadding(dp(15),dp(14),dp(15),dp(14));
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{panel2,panel});d.setCornerRadius(dp(17));d.setStroke(dp(1),Color.rgb(35,72,95));v.setBackground(d);return v;
    }
    private Button button(String value){Button b=new Button(a);b.setText(value);b.setAllCaps(false);b.setTextColor(Color.WHITE);GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{cyan,blue,purple});d.setCornerRadius(dp(28));b.setBackground(d);return b;}
    private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(a);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return t;}
    private void showDialog(LinearLayout root,String title){
        View content=(View)root.getTag();dialog=new AlertDialog.Builder(a).setTitle(title).setView(content).setNegativeButton("إغلاق",null).create();dialog.show();
        if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);dialog.getWindow().setLayout((int)(a.getResources().getDisplayMetrics().widthPixels*.94),-2);}
    }
    private LinearLayout.LayoutParams match(){return new LinearLayout.LayoutParams(-1,-2);}
    private int dp(int v){return Math.round(v*a.getResources().getDisplayMetrics().density);}
    private static final class Snapshot{int score;List<String> items=new ArrayList<>();}
}
