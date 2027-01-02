package android.graphics;
public final class Color {
    public static void colorToHSV(int argb,float[] hsv){
        float[] hsb=java.awt.Color.RGBtoHSB(argb>>16&255,argb>>8&255,argb&255,null);
        hsv[0]=hsb[0]*360;hsv[1]=hsb[1];hsv[2]=hsb[2];
    }
}
