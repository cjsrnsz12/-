package kr.abyss.helper;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.widget.LinearLayout;

/** Card-wide forest/berry palette and ornaments inside the padding area. */
public final class ChristmasCard extends GradientDrawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    public ChristmasCard(MainActivity a){
        super(Orientation.TL_BR,a.ui.light?new int[]{0xfffffaf0,0xffeee7ce}:new int[]{0xff204b37,0xff103025});
        density=a.getResources().getDisplayMetrics().density;
        setCornerRadius(a.ui.radius*density);setStroke(Math.max(1,(int)density),a.ui.light?0xffbc9660:0xffba9c62);
    }
    @Override public void draw(Canvas c){
        super.draw(c);Rect r=getBounds();int saved=c.save();c.translate(r.left,r.top);c.scale(density,density);
        float w=r.width()/density,h=r.height()/density;
        paint.setColor(0xffb64b61);paint.setStrokeWidth(2);
        c.drawLine(12,h-5,w-12,h-5,paint);
        for(float x:new float[]{14,w-14}){paint.setColor(0xffebcc80);c.drawCircle(x,h-5,1.7f,paint);}
        float x=w-24,y=8;
        paint.setColor(0xffc55468);
        for(int side:new int[]{-1,1}){
            Path bow=new Path();bow.moveTo(x,y);bow.lineTo(x+side*10,y-5);bow.lineTo(x+side*13,y+1);bow.lineTo(x+side*9,y+5);bow.close();c.drawPath(bow,paint);
        }
        paint.setColor(0xfff5d68d);c.drawOval(x-2.5f,y-3,x+2.5f,y+3,paint);
        c.restoreToCount(saved);
    }
    public static void decorate(MainActivity a,LinearLayout card){
        if(ChristmasClock.active())card.setBackground(new ChristmasCard(a));
    }
}
