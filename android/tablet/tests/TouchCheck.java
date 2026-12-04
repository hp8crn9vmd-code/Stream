package org.headswap.tablet;
public class TouchCheck {
    public static void main(String[] args){
        check(0,640,1280,0);check(639,640,1280,1279);
        check(359,360,720,719);check(-3,600,1280,0);
        check(300,601,1281,640);check(1500,1280,720,719);
    }
    static void check(float coordinate,int shown,int encoded,int expected){
        if(TouchGeometry.pixel(coordinate,shown,encoded)!=expected)throw new AssertionError();
    }
}
