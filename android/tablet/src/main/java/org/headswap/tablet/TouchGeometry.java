package org.headswap.tablet;

final class TouchGeometry {
    private TouchGeometry() {}
    static int pixel(float position,int viewExtent,int videoExtent){
        if(viewExtent<=1 || videoExtent<=1)return 0;
        int pixel=Math.round(position*(videoExtent-1)/(viewExtent-1));
        return Math.max(0,Math.min(videoExtent-1,pixel));
    }
}
