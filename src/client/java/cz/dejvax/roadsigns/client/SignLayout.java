package cz.dejvax.roadsigns.client;

import cz.dejvax.roadsigns.editor.SignDesign;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;

/** Shared world/editor layout. All text is literal and scaled to stay inside its row. */
public final class SignLayout {
    public record Rect(float x,float y,float width,float height,int color) {}
    public record Label(String text,float x,float y,float scale,int color) {}
    public record Arrow(float x,float y,float size,int direction,int color) {}
    public final List<Rect> rectangles=new ArrayList<>();
    public final List<Label> labels=new ArrayList<>();
    public final List<Arrow> arrows=new ArrayList<>();
    public final float width,height;
    public SignLayout(SignDesign data,Font font) {
        width=data.width()*8; height=data.height()*8;
        int bg=data.background(),fg=data.foreground();
        rectangles.add(new Rect(-width/2,-height/2,width,height,fg));
        rectangles.add(new Rect(-width/2+3,-height/2+3,width-6,height-6,bg));
        var populated=data.rows().stream().filter(row->!row.text().isEmpty()||!row.road().isEmpty()||row.arrows()!=0).toList();
        int count=Math.max(1,populated.size());
        float rowHeight=(height-14)/count;
        for(int i=0;i<populated.size();i++) {
            var row=populated.get(i);
            float y=-height/2+7+rowHeight*(i+.5f);
            float left=-width/2+10;
            if(!row.road().isEmpty()) {
                float badge=Math.min(width*.22f,Math.min(54,Math.max(28,font.width(row.road())+10)));
                rectangles.add(new Rect(left,y-8,badge,16,fg));
                rectangles.add(new Rect(left+1,y-7,badge-2,14,bg));
                float scale=Math.min(1,(badge-6)/Math.max(1,font.width(row.road())));
                labels.add(new Label(row.road(),left+(badge-font.width(row.road())*scale)/2,y-4*scale,scale,fg));
                left+=badge+4;
            }
            int arrowCount=Integer.bitCount(row.arrows());
            float arrowSize=Math.min(15,Math.min(rowHeight*.6f,width*.36f/Math.max(1,arrowCount*1.25f)));
            float arrowWidth=arrowCount*(arrowSize+2);
            float available=width/2-10-arrowWidth-left;
            float scale=Math.min(data.fontSize()/9f,Math.min(rowHeight/12,available/Math.max(1,font.width(row.text()))));
            labels.add(new Label(row.text(),left,y-4*scale,Math.max(.001f,scale),fg));
            int index=0;
            for(int bit=0;bit<6;bit++) if((row.arrows()&(1<<bit))!=0) {
                arrows.add(new Arrow(width/2-10-arrowWidth+(arrowSize+2)*index+arrowSize/2,y,arrowSize,bit,fg)); index++;
            }
            if(i+1<populated.size()) rectangles.add(new Rect(-width/2+8,y+rowHeight/2,width-16,1,fg));
        }
        if(!data.supplement().isEmpty()) {
            float y=height/2+6;
            rectangles.add(new Rect(-width/2,y,width,26,0xff171b20));
            rectangles.add(new Rect(-width/2+2,y+2,width-4,22,0xfffffefa));
            float scale=Math.min(data.fontSize()/9f,(width-16)/Math.max(1,font.width(data.supplement())));
            labels.add(new Label(data.supplement(),-font.width(data.supplement())*scale/2,y+13-4*scale,scale,0xff171b20));
        }
    }
    /** Arrow polygons in local GUI coordinates; used for actual geometric arrows in both views. */
    public static float[][] polygon(Arrow arrow) {
        float[][] base={{-.12f,.5f},{.12f,.5f},{.12f,-.1f},{.38f,-.1f},{0,-.5f},{-.38f,-.1f},{-.12f,-.1f}};
        double radians=Math.toRadians(switch(arrow.direction) {case 0->-90;case 2->90;case 3->-45;case 4->45;case 5->180;default->0;});
        float[][] out=new float[base.length][2];
        for(int i=0;i<base.length;i++) {
            out[i][0]=arrow.x+arrow.size*(float)(base[i][0]*Math.cos(radians)-base[i][1]*Math.sin(radians));
            out[i][1]=arrow.y+arrow.size*(float)(base[i][0]*Math.sin(radians)+base[i][1]*Math.cos(radians));
        }
        return out;
    }
}
