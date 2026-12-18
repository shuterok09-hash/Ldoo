package com.talhanation.recruits.client.gui.worldmap.render;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
public final class WorldMapPlayerRenderer {
    private WorldMapPlayerRenderer() {}
    public static void render(GuiGraphicsExtractor graphics,Font font,Player player,double offsetX,double offsetZ,double scale,boolean usePlayerArrow) {
        if(player==null)return;
        double x=offsetX+player.getX()*scale,z=offsetZ+player.getZ()*scale;
        if(player.getVehicle() instanceof Boat){
            MapRenderUtil.fill(graphics,x-5,z-2,x+5,z+2,0xFF8A623B);
            MapRenderUtil.line(graphics,x-4,z-3,x+4,z-3,1.5,0xFFE0C08C);
        } else renderPlayerMarker(graphics,player,x,z,usePlayerArrow);
        renderNameTag(graphics,font,player,x,z,scale);
    }
    private static void renderPlayerMarker(GuiGraphicsExtractor graphics,Player player,double cx,double cy,boolean useArrow) {
        if(!useArrow){MapRenderUtil.fill(graphics,cx-4,cy-4,cx+4,cy+4,0xFF101010);MapRenderUtil.fill(graphics,cx-2,cy-2,cx+2,cy+2,0xFFFFFFFF);return;}
        double angle=Math.toRadians(-player.getYRot()),cos=Math.cos(angle),sin=Math.sin(angle);
        double[][] points={{0,7},{-5,-5},{0,-2},{5,-5},{0,7}};
        for(int i=0;i<points.length-1;i++){
            double x1=cx+points[i][0]*cos-points[i][1]*sin,y1=cy+points[i][0]*sin+points[i][1]*cos;
            double x2=cx+points[i+1][0]*cos-points[i+1][1]*sin,y2=cy+points[i+1][0]*sin+points[i+1][1]*cos;
            MapRenderUtil.line(graphics,x1+1,y1+1,x2+1,y2+1,4.0,0xD0000000);
            MapRenderUtil.line(graphics,x1,y1,x2,y2,2.5,0xFF2BEA68);
        }
    }
    private static void renderNameTag(GuiGraphicsExtractor graphics,Font font,Player player,double x,double z,double scale) {
        if(scale<=1.5)return;
        String name=player.getName().getString();int width=font.width(name);
        int left=(int)Math.round(x-width/2.0),top=(int)Math.round(z-font.lineHeight-10);
        graphics.fill(left-2,top-1,left+width+2,top+font.lineHeight,0x80000000);
        graphics.text(font,name,left,top,0xFFFFFFFF,false);
    }
}
