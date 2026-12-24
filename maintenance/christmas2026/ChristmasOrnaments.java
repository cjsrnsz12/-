package kr.abyss.helper;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Decorative strip only: no input listeners, timers, network or game overlays. */
public final class ChristmasOrnaments extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    public ChristmasOrnaments(Context c) {
        super(c);setTag("nyacro.christmas.ornaments");
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    private void color(int c) { p.setColor(c);p.setStyle(Paint.Style.FILL); }
    private void line(Canvas c,float x,float y,float xx,float yy,int color,float width) {
        color(color);p.setStrokeWidth(width);c.drawLine(x,y,xx,yy,p);
    }
    private void triangle(Canvas c,float x,float y,float half,int green) {
        Path path=new Path();path.moveTo(x,y);path.lineTo(x-half,y+20);path.lineTo(x+half,y+20);path.close();color(green);c.drawPath(path,p);
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);float density=getResources().getDisplayMetrics().density;
        int saved=canvas.save();canvas.scale(density,density);float w=getWidth()/density;
        Path wire=new Path();wire.moveTo(4,3);wire.quadTo(w/2,17,w-4,3);p.setColor(0xffd5b679);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.2f);canvas.drawPath(wire,p);
        for(int i=0;i<14;i++) {
            float x=10+i*(w-20)/13,y=5+(i%3)*2;
            line(canvas,x,y,x,y+5,0xffd5b679,1);
            color(new int[]{0xffdf6475,0xff74bc90,0xfff2d480}[i%3]);canvas.drawOval(x-2,y+3,x+2,y+10,p);
        }
        for(float x:new float[]{w*.25f,w*.75f}) {
            line(canvas,x,14,x,26,0xffd9bd84,1);color(0xffc3455b);canvas.drawCircle(x,32,7,p);
            color(0xffffdd93);canvas.drawCircle(x-2,30,1.5f,p);
        }
        float center=w/2;
        for(int side:new int[]{-1,1}) {
            Path bow=new Path();bow.moveTo(center,43);bow.cubicTo(center+side*36,14,center+side*44,58,center,43);
            color(0xffc4485c);canvas.drawPath(bow,p);
            Path tail=new Path();tail.moveTo(center,45);tail.lineTo(center+side*19,70);tail.lineTo(center+side*21,61);tail.lineTo(center+side*30,64);tail.lineTo(center+side*12,42);tail.close();color(0xffa9324b);canvas.drawPath(tail,p);
        }
        color(0xffe7c77e);canvas.drawOval(center-5,37,center+5,49,p);
        float tx=35;color(0xffb9824e);canvas.drawRect(tx-3,63,tx+3,76,p);
        triangle(canvas,tx,28,11,0xff3b9863);triangle(canvas,tx,39,15,0xff308256);triangle(canvas,tx,49,20,0xff267149);
        Path star=new Path();for(int i=0;i<10;i++){double angle=-Math.PI/2+i*Math.PI/5;float r=i%2==0?7:3;float x=tx+(float)Math.cos(angle)*r,y=25+(float)Math.sin(angle)*r;if(i==0)star.moveTo(x,y);else star.lineTo(x,y);}star.close();color(0xffffd98b);canvas.drawPath(star,p);
        for(int i=0;i<3;i++) {
            float x=w-85+i*23,y=74;float height=20+i%2*5;
            color(new int[]{0xffce5269,0xff2e875e,0xffc5944f}[i]);canvas.drawRoundRect(x,y-height,x+19,y,2,2,p);
            line(canvas,x+9.5f,y-height,x+9.5f,y,0xffffe7b4,2);
            line(canvas,x,y-height+7,x+19,y-height+7,0xffffe7b4,2);
            color(0xffffd89b);canvas.drawOval(x+3,y-height-4,x+10,y-height+1,p);canvas.drawOval(x+9,y-height-4,x+16,y-height+1,p);
        }
        canvas.restoreToCount(saved);
    }
}
