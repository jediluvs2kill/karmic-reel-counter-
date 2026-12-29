package com.reelscounter;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.MotionEvent;
import android.widget.TextView;
import java.util.Locale;

final class Glass extends Drawable {
    static final int mint=0xff82f8df, lilac=0xffbaaaff, sky=0xff77caff, peach=0xffffb5a0;
    static final int[] colors={peach,sky,lilac,mint};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private final int kind;
    Glass(Context c,int kind){this.kind=kind;d=c.getResources().getDisplayMetrics().density;}
    void glow(Canvas c,float x,float y,float r,int col){
        p.setShader(new RadialGradient(x,y,r,col,col&0xffffff,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r,p);
    }
    public void draw(Canvas c){
        Rect b=getBounds();float w=b.width(),h=b.height();if(w<2||h<2)return;
        c.save();c.translate(b.left,b.top);p.setStyle(Paint.Style.FILL);
        if(kind==0){
            c.drawColor(0xff080e20);
            glow(c,w*.02f,h*.13f,w*.94f,0x80318caa);
            glow(c,w*.98f,h*.39f,w*.99f,0x845e42ac);
            glow(c,w*.25f,h*.94f,w*.78f,0x50216586);
        }else{
            float r=kind==3?18*d:26*d;
            RectF box=new RectF(d/2,d/2,w-d/2,h-d/2);
            p.setShader(new LinearGradient(0,0,w,h,kind==2?0x404de6db:0x23d5f6ff,kind==2?0x364b3986:0x111b2856,Shader.TileMode.CLAMP));
            c.drawRoundRect(box,r,r,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d);
            p.setShader(new LinearGradient(0,0,w,h,new int[]{0x85ffffff,0x17ffffff,0x42c6bdff},null,Shader.TileMode.CLAMP));
            c.drawRoundRect(box,r,r,p);
        }
        c.restore();
    }
    public void setAlpha(int alpha){p.setAlpha(alpha);}
    public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}

    static class Dial extends View {
        final Patterns s;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Dial(Context c,Patterns s){
            super(c);this.s=s;
            setContentDescription("Watched "+Patterns.pct(s.watched,s.visits)+" of visits");
        }
        protected void onDraw(Canvas c){
            float w=Math.min(getWidth(),getHeight()),x=getWidth()/2f,y=getHeight()/2f,r=w*.405f;
            RectF oval=new RectF(x-r,y-r,x+r,y+r);
            p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w*.071f);
            p.setStrokeCap(Paint.Cap.ROUND);p.setColor(0x29ffffff);c.drawArc(oval,130,280,false,p);
            if(s.watched>0){
                SweepGradient g=new SweepGradient(x,y,new int[]{lilac,sky,mint,mint},null);
                Matrix m=new Matrix();m.setRotate(130,x,y);g.setLocalMatrix(m);p.setShader(g);
                c.drawArc(oval,130,280f*s.watched/s.visits,false,p);p.setShader(null);
            }
            p.setStrokeWidth(w*.01f);p.setColor(0x88ffffff);
            for(int i=0;i<=28;i++){
                double a=Math.toRadians(130+10*i);
                float u=(float)Math.cos(a),v=(float)Math.sin(a);
                c.drawLine(x+r*.79f*u,y+r*.79f*v,x+r*.84f*u,y+r*.84f*v,p);
            }
            p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(w*.189f);p.setColor(Color.WHITE);
            c.drawText(Patterns.pct(s.watched,s.visits),x,y+w*.04f,p);
            p.setTextSize(w*.083f);p.setColor(mint);c.drawText("WATCHED",x,y+w*.18f,p);
        }
    }
    static class Plot extends View {
        final long[] values;
        final TextView tip;
        final Patterns s;
        int selected;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Plot(Context c,Patterns s,boolean hourly,TextView tip){
            super(c);this.s=s;this.tip=tip;values=hourly?s.hours:s.daily;
            selected=hourly?s.peak():29;
            setFocusable(true);setClickable(true);report();
        }
        void report(){
            String title=values.length==24?String.format(Locale.US,"%02d:00 – %02d:59",selected,selected):s.today.minusDays(29-selected).toString();
            String result=title+"    ·    "+MainActivity.duration(values[selected]);
            tip.setText(result);setContentDescription(result+". Tap to inspect, swipe left or right with arrow keys.");
        }
        public boolean onKeyDown(int key,android.view.KeyEvent e){
            if(key==21||key==22){selected=Math.max(0,Math.min(values.length-1,selected+(key==21?-1:1)));report();invalidate();return true;}
            return super.onKeyDown(key,e);
        }
        public boolean onTouchEvent(MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_UP){
                selected=Math.min(values.length-1,Math.max(0,(int)(values.length*e.getX()/Math.max(1,getWidth()))));
                report();invalidate();performClick();
            }
            return true;
        }
        public boolean performClick(){super.performClick();return true;}
        protected void onDraw(Canvas c){
            float step=(float)getWidth()/values.length,h=getHeight();
            long max=1;for(long v:values)max=Math.max(v,max);
            p.setShader(null);p.setColor(0x26ffffff);
            for(int i=1;i<=3;i++)c.drawLine(0,h*i/4,getWidth(),h*i/4,p);
            LinearGradient g=new LinearGradient(0,0,0,h,sky,0x858578e7,Shader.TileMode.CLAMP);
            for(int i=0;i<values.length;i++){
                boolean pick=i==selected;
                p.setShader(pick?null:g);p.setColor(mint);
                float top=h-Math.max(3,(h-5)*values[i]/max);
                c.drawRoundRect((i+.15f)*step,top,(i+.85f)*step,h,step*.35f,step*.35f,p);
            }
        }
    }
}
