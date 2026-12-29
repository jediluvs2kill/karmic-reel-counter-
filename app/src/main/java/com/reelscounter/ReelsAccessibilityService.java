package com.reelscounter;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.TextView;
import java.util.*;

public class ReelsAccessibilityService extends AccessibilityService {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private History history;
    private WindowManager windows;
    private TextView badge;
    private long remindUntil;
    private final ScanPolicy policy=new ScanPolicy();
    private static ReelsAccessibilityService live;
    static boolean bound(){return live!=null;}
    static long eventAt, reelAt, savedAt;
    static String lastResult="Waiting for Instagram";
    static String overlayIssue="";
    static void retryNow(){
        if(live!=null){live.stopTracking();live.schedule(0);}
    }
    private final Session session=new Session((start,ms,fresh)->{
        history.add(System.currentTimeMillis()-(SystemClock.elapsedRealtime()-start),ms,fresh);
        savedAt=System.currentTimeMillis();
    });
    private final SharedPreferences.OnSharedPreferenceChangeListener changes=(p,k)->{
        if(!p.getBoolean("enabled",false))stopTracking();else schedule(0);
    };
    private final BroadcastReceiver display=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            if(Intent.ACTION_SCREEN_OFF.equals(i.getAction()))stopTracking();
            else schedule(150);
        }
    };
    protected void onServiceConnected(){
        super.onServiceConnected();
        if(history==null){
            history=new History(this);
            windows=getSystemService(WindowManager.class);
            prefs=getSharedPreferences("settings",0);
            prefs.registerOnSharedPreferenceChangeListener(changes);
            IntentFilter filter=new IntentFilter(Intent.ACTION_USER_PRESENT);
            filter.addAction(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_SCREEN_ON);
            registerReceiver(display,filter);
        }
        live=this;
        lastResult="Waiting for Instagram";
        schedule(0);
    }
    private void schedule(int delay){
        if(live!=this||!prefs.getBoolean("enabled",false))return;
        long now=SystemClock.uptimeMillis();
        if(!policy.earlier(now,delay))return;
        handler.removeCallbacks(scan);
        handler.postAtTime(scan,now+delay);
    }
    public void onAccessibilityEvent(AccessibilityEvent e){
        if(live!=this||!prefs.getBoolean("enabled",false)||e==null||
            !"com.instagram.android".contentEquals(String.valueOf(e.getPackageName())))return;
        eventAt=System.currentTimeMillis();eventUptime=SystemClock.uptimeMillis();
        schedule(e.getEventType()==AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED?160:55);
    }
    private void stopTracking(){
        handler.removeCallbacks(scan);policy.reset();missing=0;
        session.end(SystemClock.elapsedRealtime());
        hide();remindUntil=0;
    }
    public void onInterrupt(){stopTracking();schedule(300);}
    public boolean onUnbind(Intent i){
        if(live==this)live=null;
        stopTracking();return super.onUnbind(i);
    }
    public void onDestroy(){
        if(live==this)live=null;
        stopTracking();
        if(prefs!=null){unregisterReceiver(display);prefs.unregisterOnSharedPreferenceChangeListener(changes);}
        if(history!=null)history.close();
        super.onDestroy();
    }
    private int missing;
    private long eventUptime=-10000;
    private void unavailable(String reason,boolean withinInstagram){
        lastResult=reason;hide();
        if(++missing>=3){session.end(SystemClock.elapsedRealtime());remindUntil=0;}
        if(withinInstagram||missing<10)schedule(policy.retry());
    }
    private final Runnable scan=new Runnable(){
        public void run(){
            policy.dispatched();
            if(live!=ReelsAccessibilityService.this||!prefs.getBoolean("enabled",false)||
               !getSystemService(PowerManager.class).isInteractive()||
               getSystemService(KeyguardManager.class).isKeyguardLocked()){stopTracking();return;}
            String id;
            try{
                AccessibilityNodeInfo root=getRootInActiveWindow();
                if(root==null){unavailable("Screen unavailable",false);return;}
                try{
                    if(!"com.instagram.android".contentEquals(String.valueOf(root.getPackageName()))){
                        stopTracking();
                        if(SystemClock.uptimeMillis()-eventUptime<1500)schedule(300);
                        return;
                    }
                    Frame f=new Frame();f.visit(root,0);
                    id=f.key();
                    if(id==null){
                        unavailable(f.blocked?"Input or comments visible":f.viewer?"Reel labels unavailable":"Reels viewer not recognized",true);
                        return;
                    }
                }finally{root.recycle();}
            }catch(IllegalStateException|SecurityException ex){unavailable("Screen access interrupted",false);return;}
            missing=0;policy.detected();
            long now=SystemClock.elapsedRealtime();
            session.sample(id,now);
            if(session.running()){reelAt=System.currentTimeMillis();lastResult="Reel detected";}
            if(session.due(now,prefs.getInt("limit",0))){
                session.reminded=true;remindUntil=now+9000;
            }
            if(now<remindUntil)show("Time for a break");
            else if(session.running()&&prefs.getBoolean("bubble",true))show("▶  "+session.count());
            else hide();
            schedule(session.running()?375:125);
        }
    };
    // Require viewer-specific evidence, not just video playback or a tab label.
    static class Frame {
        int budget=280;
        boolean viewer,selected,like,comment,share,blocked;
        String author="",caption="",audio="";
        void visit(AccessibilityNodeInfo n,int depth){
            if(depth>22||--budget<0||!n.isVisibleToUser())return;
            String id=String.valueOf(n.getViewIdResourceName()).toLowerCase(Locale.ROOT);
            String label=String.valueOf(n.getContentDescription()==null?"":n.getContentDescription()).trim();
            String value=n.getText()==null?label:n.getText().toString().trim();
            String low=label.toLowerCase(Locale.ROOT);
            if(id.contains("clips_viewer")||id.contains("reels_viewer")||id.contains("clips_video_container"))viewer=true;
            if(n.isSelected()&&(low.equals("reels")||id.contains("clips_tab")))selected=true;
            if(id.contains("comment_composer")||id.contains("comments_recycler")||n.isEditable())blocked=true;
            if(low.equals("like")||low.equals("unlike")||id.contains("like_button"))like=true;
            if(low.startsWith("comment")||id.contains("comment_button"))comment=true;
            if(low.startsWith("share")||low.equals("send")||id.contains("share_button"))share=true;
            if(!value.isEmpty()){
                if(author.isEmpty()&&(id.contains("username")||id.contains("user_name")||id.contains("author_name")))author=value;
                if(caption.isEmpty()&&(id.contains("caption")||id.contains("media_description")))caption=value;
                if(audio.isEmpty()&&(id.contains("audio_title")||id.contains("music_attribution")))audio=value;
                if(author.isEmpty()&&low.startsWith("reel by "))author=label.substring(8).split("[,\\n]")[0];
                if(audio.isEmpty()&&low.contains("original audio"))audio=label;
            }
            for(int i=0;i<n.getChildCount()&&budget>0;i++){
                AccessibilityNodeInfo child=n.getChild(i);
                if(child!=null){try{visit(child,depth+1);}finally{child.recycle();}}
            }
        }
        String key(){
            if(blocked||!(viewer||(selected&&like&&comment&&share)))return null;
            if(author.isEmpty()&&caption.isEmpty())return null;
            String detail=caption.isEmpty()?audio:caption;
            return author+"|"+detail.substring(0,Math.min(48,detail.length()));
        }
    }
    private void hide(){
        TextView old=badge;badge=null;
        if(old!=null)try{windows.removeViewImmediate(old);}catch(IllegalArgumentException ignored){}
    }
    private void show(String text){
        if(badge!=null&&!badge.isAttachedToWindow())hide();
        if(badge==null){
            TextView b=new TextView(this);
            b.setTextColor(0xff97ffeb);b.setTextSize(16);b.setPadding(28,16,28,16);
            GradientDrawable bg=new GradientDrawable();bg.setColors(new int[]{0xef163946,0xef211e45});bg.setStroke(2,0x809effee);bg.setCornerRadius(80);b.setBackground(bg);
            WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
            p.gravity=Gravity.TOP|Gravity.LEFT;p.x=30;p.y=180;
            b.setOnTouchListener(new View.OnTouchListener(){
                float x,y;
                public boolean onTouch(View v,MotionEvent e){
                    if(e.getAction()==0){x=e.getRawX()-p.x;y=e.getRawY()-p.y;}
                    if(e.getAction()==2){p.x=Math.max(0,(int)(e.getRawX()-x));p.y=Math.max(0,(int)(e.getRawY()-y));try{windows.updateViewLayout(v,p);}catch(IllegalArgumentException ex){hide();}}
                    return true;
                }
            });
            try{windows.addView(b,p);badge=b;overlayIssue="";}catch(WindowManager.BadTokenException|WindowManager.InvalidDisplayException|SecurityException ex){overlayIssue="Counter display unavailable";return;}
        }
        if(!text.contentEquals(badge.getText()))badge.setText(text);
    }
}
