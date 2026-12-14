package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class AppManagerPage {
    private final Activity a;
    private LinearLayout list;
    private TextView count;
    private final List<AppEntry> apps=new ArrayList<>();
    public AppManagerPage(Activity activity){a=activity;}
    public void show(){
        LinearLayout root=new LinearLayout(a);root.setOrientation(1);root.setPadding(dp(16),dp(14),dp(16),dp(16));root.setBackgroundColor(Color.rgb(7,11,19));
        TextView intro=text("إدارة التطبيقات المثبتة: البحث، عرض معلومات التطبيق، وفتحه. لا يتيح Android للتطبيقات العادية إيقاف أو حذف تطبيقات أخرى بصمت.",12,0xffaab8ca);root.addView(intro,match());
        EditText search=new EditText(a);search.setSingleLine(true);search.setHint("ابحث باسم التطبيق");search.setTextColor(Color.WHITE);search.setHintTextColor(0xff8293a8);search.setBackground(panel());LinearLayout.LayoutParams ep=match();ep.topMargin=dp(10);root.addView(search,ep);
        count=text("جارٍ تحميل التطبيقات...",12,0xff00cdbf);LinearLayout.LayoutParams cp=match();cp.topMargin=dp(8);root.addView(count,cp);
        ScrollView sc=new ScrollView(a);list=new LinearLayout(a);list.setOrientation(1);sc.addView(list);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,0,1);lp.topMargin=dp(10);root.addView(sc,lp);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("إدارة التطبيقات").setView(root).setNegativeButton("إغلاق",null).create();dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setLayout((int)(a.getResources().getDisplayMetrics().widthPixels*.94),-1);
        load();search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){render(s.toString());}public void afterTextChanged(android.text.Editable e){}});
    }
    private void load(){
        apps.clear();PackageManager pm=a.getPackageManager();Intent query=new Intent(Intent.ACTION_MAIN,null);query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found=pm.queryIntentActivities(query,0);
        for(ResolveInfo r:found){String pkg=r.activityInfo.packageName;String name=r.loadLabel(pm).toString();if(pkg.equals(a.getPackageName()))continue;apps.add(new AppEntry(name,pkg));}
        Collections.sort(apps,Comparator.comparing(x->x.name.toLowerCase(Locale.ROOT)));render("");
    }
    private void render(String filter){
        list.removeAllViews();int shown=0;String q=filter.toLowerCase(Locale.ROOT);
        for(AppEntry app:apps){if(!app.name.toLowerCase(Locale.ROOT).contains(q)&&!app.pkg.toLowerCase(Locale.ROOT).contains(q))continue;shown++;
            LinearLayout row=new LinearLayout(a);row.setOrientation(1);row.setPadding(dp(12),dp(10),dp(12),dp(10));row.setBackground(panel());
            TextView name=text(app.name,14,Color.WHITE);name.setTypeface(null,1);row.addView(name,match());
            TextView pkg=text(app.pkg,10,0xff9aaabe);LinearLayout.LayoutParams pp=match();pp.topMargin=dp(3);row.addView(pkg,pp);
            LinearLayout actions=new LinearLayout(a);actions.setGravity(Gravity.RIGHT);TextView open=action("فتح");TextView info=action("معلومات");actions.addView(open);actions.addView(info);LinearLayout.LayoutParams ap=match();ap.topMargin=dp(6);row.addView(actions,ap);
            open.setOnClickListener(v->{Intent i=a.getPackageManager().getLaunchIntentForPackage(app.pkg);if(i!=null)try{a.startActivity(i);}catch(Exception e){Toast.makeText(a,"تعذر فتح التطبيق",Toast.LENGTH_SHORT).show();}else Toast.makeText(a,"لا يوجد نشاط تشغيل متاح",Toast.LENGTH_SHORT).show();});
            info.setOnClickListener(v->{try{Intent i=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+app.pkg));a.startActivity(i);}catch(Exception e){Toast.makeText(a,"معلومات التطبيق غير متاحة",Toast.LENGTH_SHORT).show();}});
            LinearLayout.LayoutParams rp=match();rp.bottomMargin=dp(7);list.addView(row,rp);
        }
        count.setText("التطبيقات الظاهرة: "+shown+" من "+apps.size());
        if(shown==0){TextView empty=text("لا توجد نتائج مطابقة.",12,0xff9aaabe);list.addView(empty,match());}
    }
    private TextView action(String s){TextView t=text(s,11,0xff00cdbf);t.setPadding(dp(12),dp(7),dp(12),dp(7));return t;}
    private TextView text(String s,int z,int c){TextView t=new TextView(a);t.setText(s);t.setTextSize(z);t.setTextColor(c);t.setGravity(Gravity.RIGHT);return t;}
    private android.graphics.drawable.GradientDrawable panel(){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(Color.rgb(17,25,39));d.setCornerRadius(dp(14));d.setStroke(dp(1),0xff29445c);return d;}
    private LinearLayout.LayoutParams match(){return new LinearLayout.LayoutParams(-1,-2);}
    private int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    private static final class AppEntry{final String name,pkg;AppEntry(String n,String p){name=n;pkg=p;}}
}