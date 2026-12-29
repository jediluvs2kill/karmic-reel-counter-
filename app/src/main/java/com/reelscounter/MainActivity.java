package com.reelscounter;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    final int lime=0xffbcfa78, ink=0xff10151a, muted=0xffacb8c2, panel=0xff202930;
    SharedPreferences prefs;
    History db;
    ScrollView scroll;
    LinearLayout body;
    int days=1;
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int c,int r){
        GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("settings",0);db=new History(this);
        scroll=new ScrollView(this);scroll.setBackgroundColor(ink);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
        });
        body=column();body.setPadding(dp(18),dp(16),dp(18),dp(30));
        scroll.addView(body);setContentView(scroll);
        if(b!=null)days=b.getInt("days",1);
    }
    protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("days",days);}
    protected void onDestroy(){db.close();super.onDestroy();}
    protected void onResume(){super.onResume();render();scroll.postDelayed(refresh,650);}
    final Runnable refresh=()->render();
    protected void onPause(){scroll.removeCallbacks(refresh);super.onPause();}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout card(){
        LinearLayout l=column();l.setBackground(bg(panel,20));int p=dp(16);l.setPadding(p,p,p,p);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.topMargin=dp(12);
        body.addView(l,params);return l;
    }
    TextView label(LinearLayout parent,String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setPadding(0,dp(4),0,dp(4));parent.addView(t);return t;
    }
    LinearLayout row(LinearLayout parent){
        LinearLayout l=new LinearLayout(this);parent.addView(l);return l;
    }
    void button(LinearLayout l,String s,boolean bright,Runnable action){
        Button v=new Button(this);v.setAllCaps(false);v.setText(s);v.setTextSize(14);
        v.setTextColor(bright?ink:Color.WHITE);v.setBackground(bg(bright?lime:0xff35424b,14));
        v.setOnClickListener(x->action.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(l.getOrientation()==0?0:-1,-2,l.getOrientation()==0?1:0);
        p.setMargins(dp(2),dp(7),dp(2),0);l.addView(v,p);
    }
    void toggle(LinearLayout l,String title,String key,boolean fallback){
        Switch v=new Switch(this);v.setText(title);v.setTextSize(16);v.setMinHeight(dp(50));
        v.setChecked(prefs.getBoolean(key,fallback));v.setOnCheckedChangeListener((a,b)->{
            prefs.edit().putBoolean(key,b).apply();render();
        });l.addView(v);
    }
    String duration(long ms){
        long s=ms/1000;
        if(s<60)return s+"s";
        if(s<3600)return s/60+"m "+s%60+"s";
        return s/3600+"h "+s/60%60+"m";
    }
    boolean connected(){
        for(AccessibilityServiceInfo info:getSystemService(AccessibilityManager.class).getEnabledAccessibilityServiceList(-1))
            if(getPackageName().equals(info.getResolveInfo().serviceInfo.packageName))return true;
        return false;
    }
    void render(){
        body.removeAllViews();
        History.Stats s=db.read(days);
        boolean ready=connected(),enabled=prefs.getBoolean("enabled",false);
        label(body,"K A R M I C    /    I N S T A G R A M",12,lime);
        label(body,"Reel Counter",32,Color.WHITE).setTypeface(Typeface.DEFAULT_BOLD);
        label(body,!enabled?"Tracking paused":ready?"Tracking enabled  •  On device":"Accessibility permission needed",14,muted);
        LinearLayout tabs=row(body);
        for(int d:new int[]{1,7,30})button(tabs,d==1?"Today":d+" days",days==d,()->{days=d;render();});
        LinearLayout hero=card();
        label(hero,"REELS   /   SESSION UNIQUE",12,muted);
        label(hero,""+s.unique,52,lime).setTypeface(Typeface.DEFAULT_BOLD);
        label(hero,duration(s.total)+" on screen   ·   "+(s.visits==0?"—":String.format(Locale.US,"%.1fs",s.total/1000.0/s.visits))+" average",17,Color.WHITE);
        label(hero,s.watched+" watched    /    "+(s.visits-s.watched)+" skipped    /    "+(s.visits-s.unique)+" repeats",14,muted);
        label(hero,"Watched = at least 3s on screen. Times include repeat visits.",13,muted);
        LinearLayout controls=card();
        toggle(controls,"Track Instagram Reels","enabled",false);
        if(!ready)button(controls,"Set up accessibility",true,()->new AlertDialog.Builder(this)
            .setTitle("Allow Reel detection?")
            .setMessage("While tracking is on, Karmic reads visible Instagram labels to distinguish Reels. It stores timestamps, duration and repeat status locally. No screen text is saved or sent. Android grants broad accessibility access. You can disable it in Settings anytime.")
            .setNegativeButton("Cancel",null).setPositiveButton("Open settings",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).show());
        else button(controls,"Open Instagram",true,()->{
            Intent i=getPackageManager().getLaunchIntentForPackage("com.instagram.android");
            if(i!=null)startActivity(i);else Toast.makeText(this,"Instagram not found",Toast.LENGTH_SHORT).show();
        });
        toggle(controls,"Floating session count","bubble",true);
        label(controls,"Break reminder  ·  minutes per session",14,muted);
        LinearLayout opts=row(controls);
        for(int n:new int[]{0,5,10,20})button(opts,n==0?"Off":""+n,n==prefs.getInt("limit",0),()->{
            prefs.edit().putInt("limit",n).apply();render();
        });
        LinearLayout patterns=card();
        label(patterns,"Scrolling patterns",21,Color.WHITE);
        label(patterns,s.visits==0?"No visits in this period":Math.round(100.0*(s.visits-s.watched)/s.visits)+"% quick skips  ·  "+s.visits+" visits",16,lime);
        label(patterns,"Visits by local hour  ·  brighter is busier",13,muted);
        int max=1,peak=0;
        for(int i=0;i<24;i++){max=Math.max(max,s.hours[i]);if(s.hours[i]>s.hours[peak])peak=i;}
        for(int j=0;j<4;j++){
            LinearLayout line=row(patterns);
            for(int k=0;k<6;k++){
                int h=j*6+k,a=s.hours[h];float ratio=(float)a/max;
                TextView t=label(line,String.format(Locale.US,"%02d",h),13,ratio>.45?ink:Color.WHITE);
                t.setGravity(Gravity.CENTER);t.setBackground(bg(Color.rgb(47+(int)(141*ratio),59+(int)(191*ratio),66+(int)(54*ratio)),7));
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(34),1);p.setMargins(3,3,3,3);t.setLayoutParams(p);
                t.setContentDescription(h+" hours, "+a+" visits");
                t.setOnClickListener(v->Toast.makeText(this,h+":00  ·  "+a+" visits",Toast.LENGTH_SHORT).show());
            }
        }
        if(s.visits>0)label(patterns,"Peak hour  ·  "+peak+":00  /  "+s.hours[peak]+" visits",14,muted);
        label(patterns,"Daily Reels  ·  last 30 days",15,Color.WHITE);
        LinearLayout chart=row(patterns);chart.setGravity(Gravity.BOTTOM);chart.setMinimumHeight(dp(66));
        int high=1;for(int v:s.daily)high=Math.max(high,v);
        for(int v:s.daily){
            View bar=new View(this);bar.setBackground(bg(v>0?lime:muted,2));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(2+60*v/high),1);p.setMargins(2,0,2,0);chart.addView(bar,p);
        }
        label(patterns,"29 days ago                                    Today",12,muted);
        label(patterns,"Lifetime on screen  ·  "+duration(s.lifetime),17,lime);
        label(body,"Estimates start when tracking is enabled. Instagram layout changes may affect counts. No attention or dopamine measurements.",13,muted);
        button(body,"Erase local history",false,()->new AlertDialog.Builder(this).setTitle("Erase history and pause tracking?")
            .setNegativeButton("Cancel",null).setPositiveButton("Erase",(d,w)->{
                prefs.edit().putBoolean("enabled",false).apply();
                db.getWritableDatabase().delete("visits",null,null);render();
            }).show());
    }
}
