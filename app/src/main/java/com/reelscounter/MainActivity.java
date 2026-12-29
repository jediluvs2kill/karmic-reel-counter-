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
import static com.reelscounter.Glass.*;
import static com.reelscounter.Patterns.pct;

public class MainActivity extends Activity {
    final int muted=0xffcad4ec, white=Color.WHITE;
    SharedPreferences prefs;
    History db;
    ScrollView scroll;
    LinearLayout body,nav;
    int days=1,page=0;
    Patterns s;
    final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
    int request;
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int c,int r){
        GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("settings",0);db=new History(this);
        LinearLayout root=column();root.setBackground(new Glass(this,0));
        root.setOnApplyWindowInsetsListener((v,i)->{
            int side=Math.max(0,(getResources().getDisplayMetrics().widthPixels-dp(680))/2);
            v.setPadding(side+i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                side+i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
        });
        scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);
        body=column();body.setPadding(dp(17),dp(14),dp(17),dp(22));scroll.addView(body);
        root.addView(scroll,-1,0);((LinearLayout.LayoutParams)scroll.getLayoutParams()).weight=1;
        nav=row(root);nav.setPadding(dp(12),dp(7),dp(12),dp(9));nav.setBackgroundColor(0xbb080e20);
        if(b!=null){days=b.getInt("days",1);page=b.getInt("page",0);}
        setContentView(root);
    }
    protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("days",days);b.putInt("page",page);}
    protected void onDestroy(){request++;worker.execute(()->db.close());worker.shutdown();super.onDestroy();}
    protected void onResume(){super.onResume();load();scroll.postDelayed(refresh,650);}
    final Runnable refresh=()->load();
    protected void onPause(){scroll.removeCallbacks(refresh);super.onPause();}
    void load(){
        int token=++request,d=days;
        worker.execute(()->{
            Patterns result=db.read(d);
            runOnUiThread(()->{if(token==request){s=result;render();}});
        });
    }
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout card(){return card(1);}
    LinearLayout card(int kind){
        LinearLayout l=column();l.setBackground(new Glass(this,kind));int p=dp(17);l.setPadding(p,p,p,p);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.topMargin=dp(13);
        body.addView(l,params);return l;
    }
    TextView label(LinearLayout parent,String str,int size,int color){
        TextView t=new TextView(this);t.setText(str);t.setTextSize(size);t.setTextColor(color);
        if(size>=19)t.setTypeface(Typeface.create("sans-serif-medium",0));
        if(size==11){t.setLetterSpacing(.12f);t.setTypeface(Typeface.DEFAULT_BOLD);}
        t.setPadding(0,dp(3),0,dp(3));parent.addView(t);return t;
    }
    LinearLayout row(LinearLayout parent){
        LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);parent.addView(l,-1,-2);return l;
    }
    LinearLayout part(LinearLayout l){LinearLayout v=column();l.addView(v,new LinearLayout.LayoutParams(0,-2,1));return v;}
    void button(LinearLayout l,String str,boolean bright,Runnable action){
        Button v=new Button(this);v.setAllCaps(false);v.setText(str);v.setTextSize(14);
        v.setTextColor(bright?0xff09192a:white);v.setElevation(0);v.setStateListAnimator(null);
        v.setPadding(dp(3),0,dp(3),0);v.setMinHeight(dp(48));
        v.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x55ffffff),
            bright?bg(mint,16):bg(0x19ffffff,16),null));
        v.setOnClickListener(x->action.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(l.getOrientation()==0?0:-1,-2,l.getOrientation()==0?1:0);
        p.setMargins(dp(2),dp(6),dp(2),0);l.addView(v,p);
    }
    void toggle(LinearLayout l,String title,String key,boolean fallback){
        Switch v=new Switch(this);v.setText(title);v.setTextSize(16);v.setMinHeight(dp(50));
        v.setChecked(prefs.getBoolean(key,fallback));v.setOnCheckedChangeListener((a,b)->{
            prefs.edit().putBoolean(key,b).apply();render();
        });l.addView(v);
    }
    static String duration(long ms){
        long s=ms/1000;
        if(s==0&&ms>0)return "<1s";if(s<60)return s+"s";
        if(s<3600)return s/60+"m "+s%60+"s";
        return s/3600+"h "+s/60%60+"m";
    }
    boolean connected(){
        for(AccessibilityServiceInfo info:getSystemService(AccessibilityManager.class).getEnabledAccessibilityServiceList(-1))
            if(getPackageName().equals(info.getResolveInfo().serviceInfo.packageName))return true;
        return false;
    }
    void go(int index){page=index;render();scroll.scrollTo(0,0);}
    void render(){
        body.removeAllViews();nav.removeAllViews();
        String[] names={"Overview","Patterns","Settings"};
        for(int i=0;i<3;i++){int n=i;button(nav,names[i],i==page,()->go(n));}
        boolean ready=connected(),enabled=prefs.getBoolean("enabled",false);
        label(body,"KARMIC   /   GLASS      •      03",11,mint);
        label(body,new String[]{"Your Reels","Viewing patterns","Controls"}[page],30,white);
        label(body,ScanPolicy.status(enabled,ready,ReelsAccessibilityService.bound()),14,muted);
        if(page==2){controls(ready);return;}
        LinearLayout tabs=row(body);
        for(int d:new int[]{1,7,30})button(tabs,d==1?"Today":d+" days",days==d,()->{days=d;load();});
        if(page==0)overview(ready&&enabled&&ReelsAccessibilityService.bound());else patterns();
        label(body,"Based on completed visits. Screen time estimates include pauses. All data stays on this device.",13,muted);
    }
    void metric(LinearLayout line,String name,String val,int color){
        LinearLayout cell=part(line);label(cell,val,21,color);label(cell,name,13,muted);
    }
    void pair(LinearLayout l,String a,String b,String c,String d){
        LinearLayout line=row(l);line.setPadding(0,dp(6),0,0);
        metric(line,a,b,white);metric(line,c,d,mint);
    }
    String seconds(long ms){return String.format(Locale.US,"%.1fs",ms/1000.0);}
    void overview(boolean active){
        LinearLayout hero=card(2);
        LinearLayout line=row(hero),left=part(line);
        label(left,"ON SCREEN",11,mint);
        label(left,duration(s.total),31,white);
        label(left,s.unique+" unique in sessions",14,muted);
        int dial=dp(getResources().getConfiguration().screenWidthDp<360?96:122);
        line.addView(new Glass.Dial(this,s),dial,dial);
        pair(hero,"Watched ≥ 3s",""+s.watched,"Skipped < 3s",""+s.counts[0]);
        if(s.previous>0)label(hero,"Previous "+(days==1?"day":days+" days")+"  ·  "+duration(s.previous)+"  (full period)",13,muted);
        if(!active)button(hero,"Set up tracking",true,()->go(2));
        if(s.visits==0){
            LinearLayout empty=card();label(empty,"Your first session",20,white);
            label(empty,"With tracking on, watch a few Instagram Reels and come back here. Your time and patterns will appear as visits finish.",15,muted);
        }else{
            LinearLayout note=card();
            label(note,"TIME BREAKDOWN",11,lilac);
            if(s.deep>0){
                label(note,pct(s.deep,s.visits)+" of visits took "+pct(s.bins[2]+s.bins[3],s.total)+" of your time",21,white);
                label(note,"These "+s.deep+" visits lasted at least 10 seconds each.",14,muted);
            }else{
                label(note,"Every visit lasted under 10 seconds",20,white);
                label(note,pct(s.counts[0],s.visits)+" ended before three seconds.",14,muted);
            }
            button(note,"Explore patterns   →",false,()->go(1));
        }
        LinearLayout stats=card();
        label(stats,"AT A GLANCE",11,mint);
        pair(stats,"Total visits",""+s.visits,"Repeats",""+(s.visits-s.unique));
        pair(stats,"Average visit",s.visits==0?"—":seconds(s.total/s.visits),"Longest session",duration(s.longest));
        label(stats,"Lifetime in Glass   ·   "+duration(s.lifetime),14,muted);
        plot(false);
    }
    void plot(boolean hourly){
        LinearLayout l=card();
        label(l,hourly?"Time by hour":"Last 30 days",20,white);
        label(l,hourly?"Local time  ·  tap a bar":"Daily screen time  ·  tap a bar",13,muted);
        TextView tip=label(l,"",15,mint);
        l.addView(new Glass.Plot(this,s,hourly,tip),-1,dp(108));
        LinearLayout axis=row(l);
        for(String t:hourly?new String[]{"00","06","12","18","23"}:new String[]{"29d ago","Today"}){
            TextView v=label(part(axis),t,12,muted);
            v.setGravity(t.equals("00")||t.startsWith("29")?Gravity.LEFT:t.equals("23")||t.equals("Today")?Gravity.RIGHT:Gravity.CENTER);
        }
    }
    void patterns(){
        LinearLayout l=card(2);
        label(l,"SESSION INSIGHT",11,mint);
        if(s.visits==0)label(l,"No completed visits in this period",19,white);
        else if(s.afterFive>0){
            label(l,duration(s.afterFive)+" beyond five minutes",22,white);
            label(l,pct(s.afterFive,s.total)+" of your time came after the first five minutes of each session.",15,muted);
            button(l,"Adjust break reminders",false,()->go(2));
        }else{
            label(l,"Each session stayed within five minutes",20,white);
            label(l,"Your longest was "+duration(s.longest)+".",15,muted);
        }
        pair(l,"Sessions",""+s.bouts,"Average session",s.bouts==0?"—":duration(s.total/s.bouts));
        pair(l,"Active days",s.activeDays+" / "+days,"Quick returns",""+s.returns);
        label(l,"A minute away starts a new session. A quick return means coming back after 1–10 minutes.",13,muted);
        plot(true);
        LinearLayout times=card();
        label(times,"How long you stay",20,white);
        pair(times,"Median visit",s.visits==0?"—":seconds(s.percentile(50)),"90th percentile",s.visits==0?"—":seconds(s.percentile(90)));
        label(times,"Share of total time by visit length",14,muted);
        String[] ranges={"Under 3s","3 to <10s","10 to <30s","30s or more"};
        for(int i=0;i<4;i++){
            LinearLayout head=row(times);head.setPadding(0,dp(10),0,dp(2));
            label(part(head),ranges[i],14,white);
            label(head,s.counts[i]+" visits   ·   "+pct(s.bins[i],s.total),14,Glass.colors[i]);
            LinearLayout track=row(times);track.setBackground(bg(0x22ffffff,6));
            View fill=new View(this);fill.setBackground(bg(Glass.colors[i],6));
            track.setWeightSum(1f);track.addView(fill,new LinearLayout.LayoutParams(0,dp(7),(float)s.bins[i]/Math.max(1,s.total)));
        }
        LinearLayout habits=card();
        label(habits,"Scrolling rhythm",20,white);
        pair(habits,"Quick skips",pct(s.counts[0],s.visits),"Longest skip streak",""+s.maxSkips);
        pair(habits,"Visits per minute",s.total==0?"—":String.format(Locale.US,"%.1f",60000.0*s.visits/s.total),"Repeat visits",pct(s.visits-s.unique,s.visits));
        label(habits,"Late night   ·   "+duration(s.night),17,lilac);
        label(habits,"Visits starting from 11 pm to 6 am contributed "+(s.total==0?"no recorded time":pct(s.night,s.total)+" of your time")+".",14,muted);
    }
    String stamp(long t){
        return t==0?"None yet":new java.text.SimpleDateFormat("dd MMM HH:mm:ss",Locale.getDefault()).format(new Date(t));
    }
    void controls(boolean ready){
        LinearLayout health=card();
        label(health,"Tracker diagnostics  ·  3.2",19,white);
        button(health,"Test floating number for 5 seconds",true,()->{
            Toast.makeText(this,ReelsAccessibilityService.testBubble(),Toast.LENGTH_SHORT).show();
        });
        label(health,"Waiting means Glass sees Instagram but cannot identify a Reel. Only confirmed visits count.",13,muted);
        label(health,"Screen source   "+ReelsAccessibilityService.route,14,white);
        label(health,ReelsAccessibilityService.signals,13,muted);
        label(health,"Since app process started",13,muted);
        label(health,"Instagram event   "+stamp(ReelsAccessibilityService.eventAt),14,white);
        label(health,"Reel detected   "+stamp(ReelsAccessibilityService.reelAt),14,white);
        label(health,"Visit saved   "+stamp(ReelsAccessibilityService.savedAt),14,white);
        label(health,"Last scan   "+ReelsAccessibilityService.lastResult,14,mint);
        if(!ReelsAccessibilityService.overlayIssue.isEmpty())label(health,ReelsAccessibilityService.overlayIssue,14,white);
        button(health,"Refresh status",false,()->load());
        if(ready&&prefs.getBoolean("enabled",false)){
            if(ReelsAccessibilityService.bound())button(health,"Reset counter and open Instagram",true,()->{
                ReelsAccessibilityService.retryNow();
                Intent i=getPackageManager().getLaunchIntentForPackage("com.instagram.android");
                if(i!=null)startActivity(i);else Toast.makeText(this,"Instagram not found",Toast.LENGTH_SHORT).show();
            });
            else button(health,"Reconnect in Accessibility settings",true,()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
            label(health,"If no new events arrive, switch Karmic Glass off and on in Android Accessibility. Resetting the session keeps your history.",13,muted);
        }
        label(body,"Pause the original Reel Counter before using Glass. Each app keeps its own history.",14,muted);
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
        label(controls,"One reminder per continuous Reels session. The floating number counts distinct Reels in that session.",13,muted);
        LinearLayout safety=card();
        label(safety,"Private by design",20,white);
        label(safety,"No network permission. Only start times, durations and repeat flags are saved. Revoke access at any time in Android settings.",14,muted);
        button(safety,"Accessibility settings",false,()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        button(safety,"Erase Glass history",false,()->new AlertDialog.Builder(this).setTitle("Erase history and pause tracking?")
            .setNegativeButton("Cancel",null).setPositiveButton("Erase",(d,w)->{
                prefs.edit().putBoolean("enabled",false).apply();
                db.getWritableDatabase().delete("visits",null,null);load();
            }).show());
    }
}
