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
    private final Session session=new Session((start,ms,fresh)->
        history.add(System.currentTimeMillis()-(SystemClock.elapsedRealtime()-start),ms,fresh));
    private final SharedPreferences.OnSharedPreferenceChangeListener changes=(p,k)->{
        if(!p.getBoolean("enabled",false))stopTracking();
        else schedule(0);
    };
    protected void onServiceConnected(){
        history=new History(this);
        windows=getSystemService(WindowManager.class);
        prefs=getSharedPreferences("settings",0);
        prefs.registerOnSharedPreferenceChangeListener(changes);
        schedule(0);
    }
    private void schedule(int delay){handler.removeMessages(42);Message m=Message.obtain(handler,scan);m.what=42;handler.sendMessageDelayed(m,delay);}
    public void onAccessibilityEvent(AccessibilityEvent e){
        if(prefs!=null && prefs.getBoolean("enabled",false) && !handler.hasMessages(42))schedule(35);
        else if(prefs!=null && e.getEventType()==AccessibilityEvent.TYPE_VIEW_SCROLLED)schedule(25);
    }
    private void stopTracking(){
        handler.removeMessages(42);
        session.end(SystemClock.elapsedRealtime());
        hide(); remindUntil=0;
    }
    public void onInterrupt(){stopTracking();}
    public void onDestroy(){
        stopTracking();
        if(prefs!=null)prefs.unregisterOnSharedPreferenceChangeListener(changes);
        if(history!=null)history.close();
        super.onDestroy();
    }
    private final Runnable scan=new Runnable(){
        public void run(){
            if(!prefs.getBoolean("enabled",false)||!getSystemService(PowerManager.class).isInteractive()
                    ||getSystemService(KeyguardManager.class).isKeyguardLocked()){stopTracking();return;}
            AccessibilityNodeInfo root=getRootInActiveWindow();
            if(root==null||!"com.instagram.android".contentEquals(String.valueOf(root.getPackageName()))){
                if(root!=null)root.recycle();
                stopTracking();return;
            }
            Frame f=new Frame();
            try{f.visit(root,0);}finally{root.recycle();}
            long now=SystemClock.elapsedRealtime();
            String id=f.key();
            session.sample(id,now);
            if(id==null){hide();remindUntil=0;return;}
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
        if(badge!=null){windows.removeViewImmediate(badge);badge=null;}
    }
    private void show(String text){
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
                    if(e.getAction()==2){p.x=Math.max(0,(int)(e.getRawX()-x));p.y=Math.max(0,(int)(e.getRawY()-y));windows.updateViewLayout(v,p);}
                    return true;
                }
            });
            try{windows.addView(b,p);badge=b;}catch(WindowManager.BadTokenException ex){return;}
        }
        if(!text.contentEquals(badge.getText()))badge.setText(text);
    }
}
