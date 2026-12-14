package com.alalamy.phonemonitor;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** New-generation RTL dashboard. Each module is launched independently by MainActivity. */
final class NextGenDashboard {
    private final MainActivity a;
    private final int bg=Color.rgb(5,10,20), panel=Color.rgb(13,22,38), panel2=Color.rgb(18,31,51);
    private final int white=Color.rgb(239,246,255), muted=Color.rgb(139,158,184), cyan=Color.rgb(47,224,205);
    private final List<View> cards=new ArrayList<>();
    private LinearLayout grid;
    private TextView empty;
    NextGenDashboard(MainActivity activity){a=activity;}

    void show(){
        ScrollView scroll=new ScrollView(a); scroll.setFillViewport(true); scroll.setBackgroundColor(bg);
        LinearLayout root=new LinearLayout(a); root.setOrientation(1); root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(18),dp(22),dp(18),dp(28)); scroll.addView(root);
        LinearLayout top=new LinearLayout(a); top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout brand=new LinearLayout(a); brand.setOrientation(1);
        TextView name=text("فخرى العالمى",25,white,true); brand.addView(name);
        TextView sub=text("ALALAMY  /  NEXT GENERATION",9,cyan,true); sub.setLetterSpacing(.14f); brand.addView(sub);
        top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView build=text("N E X T",10,cyan,true); build.setPadding(dp(12),dp(9),dp(12),dp(9));
        build.setBackground(shape(panel2,18,Color.rgb(34,76,91))); top.addView(build); root.addView(top);

        LinearLayout hero=new LinearLayout(a); hero.setOrientation(1); hero.setPadding(dp(19),dp(20),dp(19),dp(20));
        GradientDrawable hg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(11,75,92),Color.rgb(16,38,67),Color.rgb(14,23,42)});
        hg.setCornerRadius(dp(24)); hg.setStroke(dp(1),Color.rgb(36,111,125)); hero.setBackground(hg);
        LinearLayout.LayoutParams hp=match(); hp.topMargin=dp(22); root.addView(hero,hp);
        TextView over=text("SMART DEVICE SUITE",10,cyan,true); hero.addView(over);
        TextView title=text("كل أدوات هاتفك.\nبتجربة جديدة تمامًا.",24,white,true); LinearLayout.LayoutParams tp=match();tp.topMargin=dp(9);hero.addView(title,tp);
        TextView desc=text("أدوات مستقلة للفحص والتنظيف والاتصال ونقل الملفات، مع توضيح حالة كل عملية.",12,Color.rgb(188,208,226),false);
        LinearLayout.LayoutParams descParams=match();descParams.topMargin=dp(8);hero.addView(desc,descParams);
        TextView status=text("●  النظام جاهز لبدء الفحص",11,cyan,true); LinearLayout.LayoutParams st=match();st.topMargin=dp(15);hero.addView(status,st);

        LinearLayout heading=new LinearLayout(a); heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView tools=text("مركز التحكم",19,white,true);heading.addView(tools,new LinearLayout.LayoutParams(0,-2,1));
        TextView count=text("10 وحدات مستقلة",10,muted,false);heading.addView(count);
        LinearLayout.LayoutParams sh=match();sh.topMargin=dp(24);sh.bottomMargin=dp(11);root.addView(heading,sh);
        EditText search=new EditText(a);search.setSingleLine(true);search.setTextColor(white);search.setHintTextColor(muted);
        search.setTextSize(13);search.setHint("ابحث عن أداة أو وظيفة");search.setPadding(dp(15),0,dp(15),0);
        search.setBackground(shape(panel2,15,Color.rgb(33,51,75)));LinearLayout.LayoutParams ep=match();ep.bottomMargin=dp(13);root.addView(search,ep);

        grid=new LinearLayout(a);grid.setOrientation(1);root.addView(grid,match());
        addGrid("clean","العناية والتنظيف","فحص الملفات المؤقتة والمساحة",Color.rgb(47,195,168));
        addGrid("device","حالة الجهاز","البطارية والتخزين ومعلومات الهاتف",Color.rgb(83,164,255));
        addGrid("transfer","نقل واستنساخ","إرسال واستقبال الملفات بين هاتفين",Color.rgb(59,205,226));
        addGrid("wifi","مراقبة الشبكة","اتصال Wi-Fi والتشخيص المحلي",Color.rgb(77,160,245));
        addGrid("bluetooth","السماعات والبلوتوث","اكتشاف الأجهزة والوظائف المدعومة",Color.rgb(165,130,255));
        addGrid("files","إدارة الملفات","استعراض الملفات والمجلدات",Color.rgb(232,177,83));
        addGrid("apps","إدارة التطبيقات","بحث ومعلومات وفتح التطبيقات",Color.rgb(235,124,153));
        addGrid("memory","الذاكرة RAM","قراءة استخدام ذاكرة النظام",Color.rgb(69,210,166));
        addGrid("tests","اختبارات الهاتف","الشاشة واللمس والمستشعرات",Color.rgb(103,156,255));
        addGrid("security","الأمان والخصوصية","مراجعة الأذونات وإعدادات الحماية",Color.rgb(66,207,194));
        empty=text("لا توجد أداة مطابقة للبحث.",12,muted,false);empty.setGravity(Gravity.CENTER);empty.setPadding(0,dp(18),0,dp(18));empty.setVisibility(View.GONE);root.addView(empty,match());
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){filter(s==null?"":s.toString());}
            public void afterTextChanged(android.text.Editable e){}
        });
        TextView foot=text("ALALAMY • BUILT FOR CLARITY & CONTROL",9,muted,true);foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp=match();fp.topMargin=dp(24);root.addView(foot,fp);
        a.setContentView(scroll);
    }
    private void addGrid(String key,String title,String detail,int tint){
        LinearLayout card=new LinearLayout(a);card.setOrientation(1);card.setGravity(Gravity.CENTER);card.setPadding(dp(10),dp(14),dp(10),dp(13));
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(Color.argb(35,255,255,255)),shape(panel,19,Color.rgb(31,48,69)),null));
        card.setClickable(true);card.setFocusable(true);card.setContentDescription((title+" "+detail).toLowerCase(Locale.ROOT));
        card.setOnClickListener(v->a.openNextGenTool(key));
        NextGenIconView icon=new NextGenIconView(a,key,tint);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(49),dp(49));card.addView(icon,ip);
        TextView n=text(title,14,white,true);n.setGravity(Gravity.CENTER);LinearLayout.LayoutParams np=match();np.topMargin=dp(10);card.addView(n,np);
        TextView d=text(detail,10,muted,false);d.setGravity(Gravity.CENTER);d.setMaxLines(2);LinearLayout.LayoutParams detailParams=match();detailParams.topMargin=dp(5);card.addView(d,detailParams);
        cards.add(card);
        if(cards.size()%2==1){LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.addView(card,new LinearLayout.LayoutParams(0,dp(154),1));View gap=new View(a);row.addView(gap,new LinearLayout.LayoutParams(dp(10),1));grid.addView(row,match());}
        else {LinearLayout row=(LinearLayout)grid.getChildAt(grid.getChildCount()-1);row.addView(card,new LinearLayout.LayoutParams(0,dp(154),1));}
    }
    private void filter(String q){String query=q.trim().toLowerCase(Locale.ROOT);int visible=0;for(View v:cards){boolean show=query.isEmpty()||v.getContentDescription().toString().contains(query);v.setVisibility(show?View.VISIBLE:View.GONE);if(show)visible++;}for(int i=0;i<grid.getChildCount();i++){View row=grid.getChildAt(i);boolean any=false;for(int j=0;j<((LinearLayout)row).getChildCount();j++)if(((LinearLayout)row).getChildAt(j).getVisibility()==View.VISIBLE)any=true;row.setVisibility(any?View.VISIBLE:View.GONE);}empty.setVisibility(visible==0?View.VISIBLE:View.GONE);}
    private TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(a);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return v;}
    private GradientDrawable shape(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);return d;}
    private int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    private LinearLayout.LayoutParams match(){return new LinearLayout.LayoutParams(-1,-2);}
}
