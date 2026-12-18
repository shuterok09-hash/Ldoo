package com.talhanation.recruits.client.gui.worldmap.render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
public final class MapRenderUtil {
    private MapRenderUtil() {}
    public static void fill(GuiGraphicsExtractor graphics, double x1, double y1, double x2, double y2, int color) {
        int left=(int)Math.floor(Math.min(x1,x2)), right=(int)Math.ceil(Math.max(x1,x2));
        int top=(int)Math.floor(Math.min(y1,y2)), bottom=(int)Math.ceil(Math.max(y1,y2));
        if(right<=left)right=left+1; if(bottom<=top)bottom=top+1;
        graphics.fill(left,top,right,bottom,color);
    }
    public static void line(GuiGraphicsExtractor graphics,double x1,double y1,double x2,double y2,double thickness,int color) {
        double dx=x2-x1,dy=y2-y1,length=Math.hypot(dx,dy),radius=Math.max(0.5,thickness*0.5);
        if(length<0.0001){fill(graphics,x1-radius,y1-radius,x1+radius,y1+radius,color);return;}
        int steps=Math.max(1,(int)Math.ceil(length*1.5));
        for(int i=0;i<=steps;i++){double t=(double)i/steps,x=x1+dx*t,y=y1+dy*t;fill(graphics,x-radius,y-radius,x+radius,y+radius,color);}
    }
}
