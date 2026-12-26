package android.net;public class Uri {final String text;Uri(String s){text=s;}public static Uri parse(String s){return new Uri(s);}public String toString(){return text;}}
