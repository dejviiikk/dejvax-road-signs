package cz.dejvax.roadsigns.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import cz.dejvax.roadsigns.RoadSignBlock;
import cz.dejvax.roadsigns.RoadSigns;
import cz.dejvax.roadsigns.editor.CustomSignBlockEntity;
import cz.dejvax.roadsigns.editor.SignDesign;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class CustomSignRenderer implements BlockEntityRenderer<CustomSignBlockEntity,CustomSignRenderer.State> {
    private final Font font;
    public static final class State extends BlockEntityRenderState { SignDesign data=SignDesign.blank(); int step; }
    public CustomSignRenderer(BlockEntityRendererProvider.Context context) { font=context.font(); }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(CustomSignBlockEntity entity,State state,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(entity,state,partial,camera,overlay);
        state.data=entity.design(); state.step=RoadSignBlock.step(entity.getBlockState());
    }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera) {
        var layout=new SignLayout(state.data,font);
        pose.pushPose(); pose.translate(.5,.5,.5); pose.rotateDegrees(Axis.YP,180-state.step*22.5f);
        pose.scale(1/128f,-1/128f,1/128f);
        collector.submitCustomGeometry(pose,RenderTypes.entityCutout(RoadSigns.id("textures/block/editor_white.png")),(matrix,vertices)->{
            // Front, reverse and rim for each actual board (main and supplementary).
            board(vertices,matrix,-layout.width/2,-layout.height/2,layout.width,layout.height,state.lightCoords);
            if(!state.data.supplement().isEmpty()) board(vertices,matrix,-layout.width/2,layout.height/2+6,layout.width,26,state.lightCoords);
            int layer=0;
            for(var rect:layout.rectangles) quad(vertices,matrix,rect.x(),rect.y(),rect.x()+rect.width(),rect.y()+rect.height(),
                    24.05f+layer++*.015f,rect.color(),state.lightCoords);
            for(var arrow:layout.arrows) {
                // Concave arrow outline: scanline strips yield exact filled arrows without fan artifacts.
                float[][] points=SignLayout.polygon(arrow);
                for(int y=(int)(arrow.y()-arrow.size());y<=arrow.y()+arrow.size();y++) {
                    var xs=new java.util.ArrayList<Float>();
                    for(int i=0,j=points.length-1;i<points.length;j=i++) {
                        if((points[i][1]>y+.5f)!=(points[j][1]>y+.5f)) xs.add(points[i][0]+(y+.5f-points[i][1])
                                *(points[j][0]-points[i][0])/(points[j][1]-points[i][1]));
                    }
                    xs.sort(Float::compare);
                    for(int i=0;i+1<xs.size();i+=2) quad(vertices,matrix,xs.get(i),y,xs.get(i+1),y+1,24.5f,arrow.color(),state.lightCoords);
                }
            }
        });
        pose.translate(0,0,24.6);
        for(var label:layout.labels) {
            pose.pushPose();pose.translate(label.x(),label.y(),0);pose.scale(label.scale(),label.scale(),1);
            collector.submitText(pose,0,0,Component.literal(label.text()).getVisualOrderText(),false,Font.DisplayMode.NORMAL,
                    state.lightCoords,label.color(),0,0);pose.popPose();
        }
        pose.popPose();
    }
    private static void board(VertexConsumer v,PoseStack.Pose p,float x,float y,float w,float h,int light) {
        face(v,p,new float[][]{{x,y,20},{x+w,y,20},{x+w,y+h,20},{x,y+h,20}},0xffa7b2b9,light);
        // Edge faces use a neutral metallic finish, front is drawn by layout rectangles.
        face(v,p,new float[][]{{x,y,20},{x,y,24},{x+w,y,24},{x+w,y,20}},0xffc6cfd1,light);
        face(v,p,new float[][]{{x,y+h,20},{x+w,y+h,20},{x+w,y+h,24},{x,y+h,24}},0xff88939c,light);
        face(v,p,new float[][]{{x,y,20},{x,y+h,20},{x,y+h,24},{x,y,24}},0xffa7b2b9,light);
        face(v,p,new float[][]{{x+w,y,20},{x+w,y,24},{x+w,y+h,24},{x+w,y+h,20}},0xffa7b2b9,light);
    }
    private static void quad(VertexConsumer v,PoseStack.Pose p,float x,float y,float x2,float y2,float z,int color,int light) {
        face(v,p,new float[][]{{x,y,z},{x,y2,z},{x2,y2,z},{x2,y,z}},color,light);
    }
    private static void face(VertexConsumer v,PoseStack.Pose p,float[][] points,int color,int light) {
        for(var point:points) v.addVertex(p,point[0],point[1],point[2]).setColor(color).setUv(.5f,.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p,0,0,1);
    }
}
