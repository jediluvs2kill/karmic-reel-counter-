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
    static String signals="No Instagram screen scanned";
    private final Runnable endTest=()->{hide();schedule(0);};
    static String testBubble(){
        ReelsAccessibilityService svc=live;
        if(svc==null)return "Reconnect Glass in Android Accessibility first";
        svc.stopTracking();
        svc.show("TEST   123");
        svc.handler.postDelayed(svc.endTest,5000);
        return overlayIssue.isEmpty()?"Look for TEST 123 near the upper left":overlayIssue;
    }
    public void onConfigurationChanged(android.content.res.Configuration config){
        super.onConfigurationChanged(config);
        hide();schedule(150);
    }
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
        capture(e);
        schedule(e.getEventType()==AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED?160:55);
    }
    private void stopTracking(){
        forgetSource();handler.removeCallbacks(endTest);handler.removeCallbacks(scan);policy.reset();missing=0;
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
    private int instagramWindow=-1;
    private long sourceAt=-10000;
    private AccessibilityNodeInfo recent;
    static String route="Awaiting Instagram";
    private void forgetSource(){
        if(recent!=null){recent.recycle();recent=null;}
    }
    private void capture(AccessibilityEvent event){
        int w=event.getWindowId();
        if(w!=instagramWindow){forgetSource();instagramWindow=w;}
        if(missing==0||SystemClock.uptimeMillis()-sourceAt<120)return;
        sourceAt=SystemClock.uptimeMillis();
        forgetSource();
        try{
            AccessibilityNodeInfo node=event.getSource();
            for(int i=0;node!=null&&i<32;i++){
                if(!isInstagram(node)||node.getWindowId()!=w){node.recycle();return;}
                AccessibilityNodeInfo parent=node.getParent();
                if(parent==null)break;
                node.recycle();node=parent;
            }
            if(node!=null&&isInstagram(node)&&node.getWindowId()==w)recent=node;
            else if(node!=null)node.recycle();
        }catch(IllegalStateException|SecurityException ignored){forgetSource();}
    }
    private static boolean isInstagram(AccessibilityNodeInfo node){
        return "com.instagram.android".contentEquals(String.valueOf(node.getPackageName()));
    }
    private AccessibilityNodeInfo lookup(){
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root!=null){
            forgetSource();
            if(isInstagram(root))route="Active screen";
            return root;
        }
        boolean other=false;
        List<AccessibilityWindowInfo> windowsList=getWindows();
        try{
            for(AccessibilityWindowInfo w:windowsList){
                if(w.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION||!(w.isActive()||w.isFocused()))continue;
                if(w.getId()!=instagramWindow){other=true;continue;}
                AccessibilityNodeInfo n=w.getRoot();
                if(n==null)continue;
                if(isInstagram(n)){forgetSource();route="Instagram window";return n;}
                n.recycle();other=true;
            }
        }finally{for(AccessibilityWindowInfo w:windowsList)w.recycle();}
        if(recent!=null&&!other&&SystemClock.uptimeMillis()-sourceAt<450){
            AccessibilityNodeInfo n=recent;recent=null;route="Instagram event";return n;
        }
        forgetSource();route="No accessible Instagram screen";return null;
    }
    private int missing;
    private long eventUptime=-10000;
    private void unavailable(String reason,boolean withinInstagram){
        lastResult=reason;if(!withinInstagram||!prefs.getBoolean("bubble",true)||reason.startsWith("Editing"))hide();
        if(++missing>=3){session.end(SystemClock.elapsedRealtime());remindUntil=0;}
        if(withinInstagram||missing<10||SystemClock.uptimeMillis()-eventUptime<30000)schedule(policy.retry());
    }
    private final Runnable scan=new Runnable(){
        public void run(){
            policy.dispatched();
            if(live!=ReelsAccessibilityService.this||!prefs.getBoolean("enabled",false)||
               !getSystemService(PowerManager.class).isInteractive()||
               getSystemService(KeyguardManager.class).isKeyguardLocked()){stopTracking();return;}
            String id;
            try{
                AccessibilityNodeInfo root=lookup();
                if(root==null){unavailable("Screen unavailable",false);return;}
                try{
                    if(!"com.instagram.android".contentEquals(String.valueOf(root.getPackageName()))){
                        stopTracking();
                        if(SystemClock.uptimeMillis()-eventUptime<1500)schedule(300);
                        return;
                    }
                    if(missing>0&&!"Instagram event".equals(route))root.refresh();
                    Frame f=new Frame();f.visit(root,0);
                    signals="Nodes "+(500-f.budget)+" · viewer "+(f.viewerFound()?"yes":"no")+" · author "+(!f.author.isEmpty()?"yes":"no")+" · caption "+(!f.caption.isEmpty()?"yes":"no");
                    id=f.key();
                    if(id==null){
                        unavailable(f.diagnosis(),true);
                        if(prefs.getBoolean("bubble",true)&&!f.blocked)
                            show("Ⅱ  "+session.count()+"  ·  Waiting");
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
            else if(prefs.getBoolean("bubble",true))show((session.running()?"▶  ":"…  ")+session.count());
            else hide();
            schedule(session.running()?375:125);
        }
    };
    // Require viewer-specific evidence, not just video playback or a tab label.
    static class Frame extends ReelSignals {
        int budget=500;
        void visit(AccessibilityNodeInfo n,int depth){
            if(depth>30||--budget<0)return;
            if(n.isVisibleToUser()&&!n.isPassword()){
            String id=String.valueOf(n.getViewIdResourceName()).toLowerCase(Locale.ROOT);
            String label=String.valueOf(n.getContentDescription()==null?"":n.getContentDescription()).trim();
            String value=n.isEditable()||n.getText()==null?label:n.getText().toString().trim();
            String low=label.toLowerCase(Locale.ROOT);
            if(id.contains("clips_viewer")||id.contains("reels_viewer")||id.contains("clips_video_container")||id.contains("clips_view_pager")||id.contains("reels_view_pager"))viewer=true;
            if(n.isSelected()&&(low.equals("reels")||low.startsWith("reels,")||value.equalsIgnoreCase("Reels")||id.contains("clips_tab")))selected=true;
            if(block(id,n.isEditable(),n.isFocused()))blocked=true;
            if(low.startsWith("reel by ")||low.startsWith("reel from "))byline=true;
            if(!n.isEditable()&&!n.isPassword()){
            if(low.equals("like")||low.startsWith("like,")||low.startsWith("unlike")||id.contains("like_button"))like=true;
            if(low.startsWith("comment")||id.contains("comment_button"))comment=true;
            if(low.startsWith("share")||low.equals("send")||id.contains("share_button"))share=true;
            if(!value.isEmpty()){
                if(author.isEmpty()&&(id.contains("username")||id.contains("user_name")||id.contains("author_name")))author=value;
                if(caption.isEmpty()&&(id.contains("caption")||id.contains("media_description")))caption=value;
                if(audio.isEmpty()&&(id.contains("audio_title")||id.contains("music_attribution")))audio=value;
                if(author.isEmpty()&&(low.startsWith("reel by ")||low.startsWith("reel from ")))author=label.substring(low.startsWith("reel by ")?8:10).split("[,\\n]")[0];
                if(audio.isEmpty()&&low.contains("original audio"))audio=label;
            }
            }
            }
            for(int i=0;i<n.getChildCount()&&budget>0;i++){
                AccessibilityNodeInfo child=n.getChild(i);
                if(child!=null){try{visit(child,depth+1);}finally{child.recycle();}}
            }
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
            b.setText(text);b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextColor(0xff97ffeb);b.setTextSize(19);b.setPadding(28,16,28,16);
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
            try{windows.addView(b,p);badge=b;overlayIssue="";}catch(WindowManager.BadTokenException|WindowManager.InvalidDisplayException|SecurityException ex){overlayIssue="Overlay error · "+ex.getClass().getSimpleName();return;}
        }
        if(!text.contentEquals(badge.getText()))badge.setText(text);
    }
}
