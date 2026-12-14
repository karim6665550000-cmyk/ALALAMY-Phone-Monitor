package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public final class FileManagerPage {
    private static final int PICK_FOLDER=7411, PICK_FILE=7412;
    private final Activity a;
    private Uri folder;
    private final List<String> pathStack = new ArrayList<>();
    private LinearLayout listing;
    private TextView status;
    private AlertDialog dialog;
    public FileManagerPage(Activity activity){a=activity;}
    public void show(){
        LinearLayout root=new LinearLayout(a);root.setOrientation(1);root.setPadding(dp(16),dp(14),dp(16),dp(16));root.setBackgroundColor(Color.rgb(7,11,19));
        TextView intro=text("إدارة الملفات من داخل العالمي. اختر مجلدًا لاستعراض محتوياته أو افتح ملفًا لعرض تفاصيله.",13,0xffaab8ca);root.addView(intro,match());
        status=text("لم يتم اختيار مجلد بعد",12,0xff00cdbf);LinearLayout.LayoutParams sp=match();sp.topMargin=dp(10);root.addView(status,sp);
        Button folderBtn=button("اختيار مجلد واستعراض محتوياته");root.addView(folderBtn,buttonParams());folderBtn.setOnClickListener(v->pickFolder());
        Button fileBtn=button("اختيار ملف وعرض تفاصيله");root.addView(fileBtn,buttonParams());fileBtn.setOnClickListener(v->pickFile());
        Button back=button("رجوع للمجلد السابق");root.addView(back,buttonParams());back.setOnClickListener(v->{if(pathStack.size()>1){pathStack.remove(pathStack.size()-1);loadFolder();}});
        Button refresh=button("تحديث قائمة الملفات");root.addView(refresh,buttonParams());refresh.setOnClickListener(v->loadFolder());
        ScrollView sc=new ScrollView(a);listing=new LinearLayout(a);listing.setOrientation(1);sc.addView(listing);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,0,1);lp.topMargin=dp(12);root.addView(sc,lp);
        dialog=new AlertDialog.Builder(a).setTitle("إدارة الملفات").setView(root).setNegativeButton("إغلاق",null).create();dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().setLayout((int)(a.getResources().getDisplayMetrics().widthPixels*.94),-1);
    }
    private void pickFolder(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);try{a.startActivityForResult(i,PICK_FOLDER);}catch(Exception e){status.setText("اختيار المجلد غير متاح على هذا الجهاز");}}
    private void pickFile(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{a.startActivityForResult(i,PICK_FILE);}catch(Exception e){status.setText("متعذر فتح مستعرض الملفات");}}
    public void onActivityResult(int request,int result,Intent data){
        if(result!=Activity.RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        if(request==PICK_FOLDER){folder=uri;pathStack.clear();try{pathStack.add(DocumentsContract.getTreeDocumentId(uri));a.getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);}catch(Exception ignored){}loadFolder();}
        else if(request==PICK_FILE)showFile(uri);
    }
    private void loadFolder(){
        if(folder==null){status.setText("اختار مجلدًا أولًا");return;}
        listing.removeAllViews();status.setText("جارٍ قراءة محتويات المجلد...");
        try{
            String currentDocumentId = pathStack.isEmpty()
                    ? DocumentsContract.getTreeDocumentId(folder)
                    : pathStack.get(pathStack.size() - 1);
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(folder,currentDocumentId);
            String[] projection={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_SIZE};
            int count=0;
            try(Cursor c=a.getContentResolver().query(children,projection,null,null,DocumentsContract.Document.COLUMN_DISPLAY_NAME+" ASC")){
                if(c!=null)while(c.moveToNext()){
                    String id=c.getString(0),name=c.getString(1),mime=c.getString(2);long size=c.isNull(3)?-1:c.getLong(3);
                    Uri item=DocumentsContract.buildDocumentUriUsingTree(folder,id);addItem(name,mime,size,item,id);count++;
                }
            }
            status.setText("عدد العناصر المعروضة: "+count+" • اضغط على ملف لعرضه");
            if(count==0)addText("المجلد فارغ أو لا يسمح مزود الملفات بعرض محتوياته.");
        }catch(Exception e){status.setText("تعذر استعراض هذا المجلد. جرّب اختيار مجلد آخر.");}
    }
    private void addItem(String name,String mime,long size,Uri uri,String documentId){
        TextView row=text((mime!=null&&mime.startsWith("vnd.android.document/directory")?"📁  ":"📄  ")+name+"\n"+(size>=0?format(size):"الحجم غير متاح"),13,0xfff1f6fd);
        row.setPadding(dp(12),dp(12),dp(12),dp(12));row.setBackground(panel());LinearLayout.LayoutParams p=match();p.bottomMargin=dp(7);listing.addView(row,p);
        row.setOnClickListener(v->{if(mime!=null&&mime.startsWith("vnd.android.document/directory")){pathStack.add(documentId);loadFolder();}else showFile(uri);});
    }
    private void showFile(Uri uri){
        String name="ملف",type=a.getContentResolver().getType(uri),size="غير متاح";
        try(Cursor c=a.getContentResolver().query(uri,null,null,null,null)){if(c!=null&&c.moveToFirst()){int n=c.getColumnIndex(OpenableColumns.DISPLAY_NAME),s=c.getColumnIndex(OpenableColumns.SIZE);if(n>=0)name=c.getString(n);if(s>=0&&!c.isNull(s))size=format(c.getLong(s));}}
        final String fileName=name,fileSize=size,fileType=type==null?"غير معروف":type;
        new AlertDialog.Builder(a).setTitle("تفاصيل الملف").setMessage("الاسم: "+fileName+"\nالحجم: "+fileSize+"\nالنوع: "+fileType).setPositiveButton("فتح الملف",(d,w)->open(uri,fileType)).setNeutralButton("مشاركة",(d,w)->share(uri,fileType)).setNegativeButton("إغلاق",null).show();
    }
    private void open(Uri uri,String type){try{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(uri,type);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);a.startActivity(i);}catch(Exception e){Toast.makeText(a,"لا يوجد تطبيق يدعم فتح هذا الملف",Toast.LENGTH_SHORT).show();}}
    private void share(Uri uri,String type){Intent i=new Intent(Intent.ACTION_SEND);i.setType(type);i.putExtra(Intent.EXTRA_STREAM,uri);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{a.startActivity(Intent.createChooser(i,"مشاركة الملف"));}catch(Exception e){Toast.makeText(a,"تعذرت مشاركة الملف",Toast.LENGTH_SHORT).show();}}
    private void addText(String s){TextView t=text(s,12,0xff9aaabe);listing.addView(t,match());}
    private Button button(String s){Button b=new Button(a);b.setText(s);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setBackground(panel());return b;}
    private LinearLayout.LayoutParams buttonParams(){LinearLayout.LayoutParams p=match();p.topMargin=dp(8);return p;}
    private TextView text(String s,int z,int c){TextView t=new TextView(a);t.setText(s);t.setTextSize(z);t.setTextColor(c);t.setGravity(Gravity.RIGHT);return t;}
    private android.graphics.drawable.GradientDrawable panel(){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(Color.rgb(17,25,39));d.setCornerRadius(dp(14));d.setStroke(dp(1),0xff29445c);return d;}
    private LinearLayout.LayoutParams match(){return new LinearLayout.LayoutParams(-1,-2);}
    private int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    private String format(long n){if(n>=1073741824L)return String.format(java.util.Locale.getDefault(),"%.2f GB",n/1073741824d);if(n>=1048576L)return String.format(java.util.Locale.getDefault(),"%.1f MB",n/1048576d);if(n>=1024L)return String.format(java.util.Locale.getDefault(),"%.1f KB",n/1024d);return n+" B";}
}