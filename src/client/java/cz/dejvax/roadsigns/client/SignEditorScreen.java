package cz.dejvax.roadsigns.client;

import cz.dejvax.roadsigns.editor.EditorPayloads;
import cz.dejvax.roadsigns.editor.SignDesign;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public final class SignEditorScreen extends Screen {
    private static final String[] ARROWS={"←","↑","→","↖","↗","↓"};
    private final BlockPos pos;
    private final UUID token;
    private int revision,page,template;
    private SignDesign draft,remote;
    private final List<EditBox> texts=new ArrayList<>(),roads=new ArrayList<>();
    private EditBox supplement;
    private Button saveButton;
    private String status="";
    private boolean pending,conflict;
    private int pendingTicks;
    public SignEditorScreen(EditorPayloads.Open payload) {
        super(tr("title"));pos=payload.pos();token=payload.token();revision=payload.revision();draft=payload.design();
    }
    private static Component tr(String id) { return Component.translatable("editor.dejvaxroadsigns."+id); }
    public BlockPos position() { return pos; }
    public SignDesign draft() { return readDraft(); }
    private int left() { return Math.max(10,(width-Math.min(width-20,720))/2); }
    private int formWidth() { return width>=600?340:Math.min(width-20,440); }
    private Button button(Component text,int x,int y,int w,Runnable action) {
        return addRenderableWidget(Button.builder(text,ignored->action.run()).bounds(x,y,w,18).build());
    }
    @Override protected void init() {
        texts.clear();roads.clear();supplement=null;
        int x=left(),w=formWidth();
        button(tr("content"),x,24,w/3-2,()->switchPage(0));
        button(tr("appearance"),x+w/3+1,24,w/3-2,()->switchPage(1));
        button(tr("preview"),x+2*w/3+2,24,w/3-2,()->switchPage(2));
        if(page==0) {
            for(int i=0;i<3;i++) {
                final int row=i; int y=53+i*38;
                EditBox text=new EditBox(font,x,y,w-96,18,tr("destination"));
                text.setMaxLength(SignDesign.TEXT_LIMIT); text.setValue(draft.rows().get(i).text());
                text.setHint(tr("destination"));sanitizeInput(text,SignDesign.TEXT_LIMIT);
                texts.add(addRenderableWidget(text));
                EditBox road=new EditBox(font,x+w-92,y,92,18,tr("road"));
                road.setMaxLength(SignDesign.ROAD_LIMIT);road.setValue(draft.rows().get(i).road());
                road.setHint(tr("road"));sanitizeInput(road,SignDesign.ROAD_LIMIT);
                roads.add(addRenderableWidget(road));
                for(int bit=0;bit<6;bit++) {
                    final int flag=1<<bit;
                    String label=((draft.rows().get(i).arrows()&flag)!=0?"✓ ":"")+ARROWS[bit];
                    button(Component.literal(label),x+bit*(w/6),y+19,w/6-2,()->{
                        draft=readDraft();var rows=new ArrayList<>(draft.rows());var old=rows.get(row);
                        rows.set(row,new SignDesign.Row(old.text(),old.road(),old.arrows()^flag));
                        draft=new SignDesign(rows,draft.supplement(),draft.style(),draft.fontSize(),draft.width(),draft.height());
                        rebuildWidgets();
                    });
                }
            }
            supplement=new EditBox(font,x,178,w,18,tr("supplement"));
            supplement.setMaxLength(SignDesign.TEXT_LIMIT);supplement.setValue(draft.supplement());supplement.setHint(tr("supplement"));
            sanitizeInput(supplement,SignDesign.TEXT_LIMIT);addRenderableWidget(supplement);
        } else if(page==1) {
            button(Component.translatable("editor.dejvaxroadsigns.style",tr("style_"+SignDesign.STYLE_IDS.get(draft.style()))),x,50,w,
                    ()->change((draft.style()+1)%4,draft.fontSize(),draft.width(),draft.height()));
            stepper("font",draft.fontSize(),SignDesign.MIN_FONT,SignDesign.MAX_FONT,x,76,w,
                    delta->change(draft.style(),draft.fontSize()+delta,draft.width(),draft.height()));
            stepper("width",draft.width(),SignDesign.MIN_WIDTH,SignDesign.MAX_WIDTH,x,102,w,
                    delta->change(draft.style(),draft.fontSize(),draft.width()+delta,draft.height()));
            stepper("height",draft.height(),SignDesign.MIN_HEIGHT,SignDesign.MAX_HEIGHT,x,128,w,
                    delta->change(draft.style(),draft.fontSize(),draft.width(),draft.height()+delta));
            button(Component.translatable("editor.dejvaxroadsigns.template",tr("template_"+template)),x,154,w,()->{
                draft=SignDesign.template(template);template=(template+1)%4;rebuildWidgets();
            });
        }
        int footer=height-24;
        saveButton=button(tr(pending?"saving":"save"),x,footer,w/3-2,this::save);
        saveButton.active=!pending&&!conflict;
        button(tr("reload"),x+w/3+1,footer,w/3-2,()->{
            if(remote!=null) {draft=remote;remote=null;conflict=false;status="";rebuildWidgets();}
        }).active=conflict&&remote!=null&&!pending;
        Button cancel=button(tr("cancel"),x+2*w/3+2,footer,w/3-2,this::onClose);
        if(pending) for(var child:children()) {
            if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget && widget!=cancel) widget.active=false;
        }
    }
    private void stepper(String key,int value,int min,int max,int x,int y,int w,java.util.function.IntConsumer action) {
        button(Component.literal("−"),x,y,24,()->action.accept(-1)).active=value>min&&!pending;
        button(Component.translatable("editor.dejvaxroadsigns."+key,value,min,max),x+28,y,w-56,()->{}).active=false;
        button(Component.literal("+"),x+w-24,y,24,()->action.accept(1)).active=value<max&&!pending;
    }
    private void change(int style,int size,int w,int h) {
        draft=new SignDesign(draft.rows(),draft.supplement(),style,size,w,h);rebuildWidgets();
    }
    private void sanitizeInput(EditBox box,int limit) {
        box.setResponder(value->{
            if(SignDesign.validText(value,limit)) return;
            StringBuilder clean=new StringBuilder();
            value.codePoints().forEach(cp->{String character=new String(Character.toChars(cp));
                if(SignDesign.validText(character,limit)&&clean.length()+character.length()<=limit) clean.append(character);});
            box.setValue(clean.toString());
        });
    }
    private void switchPage(int target) { draft=readDraft();page=target;rebuildWidgets(); }
    private SignDesign readDraft() {
        if(page!=0||texts.size()!=3||supplement==null) return draft;
        var rows=new ArrayList<SignDesign.Row>();
        for(int i=0;i<3;i++) rows.add(new SignDesign.Row(texts.get(i).getValue(),roads.get(i).getValue(),draft.rows().get(i).arrows()));
        return new SignDesign(rows,supplement.getValue(),draft.style(),draft.fontSize(),draft.width(),draft.height());
    }
    public void save() {
        if(pending||conflict) return;
        draft=readDraft();pending=true;pendingTicks=0;status="saving";
        ClientPlayNetworking.send(new EditorPayloads.Save(pos,token,revision,draft));rebuildWidgets();
    }
    public void acceptResult(EditorPayloads.Result result) {
        pending=false;revision=result.revision();
        if(result.status()==0) { minecraft.gui.setScreen(null);return; }
        status=result.status()==1?"conflict":"denied";
        conflict=true;remote=result.status()==1?result.design():null;
        rebuildWidgets();
    }
    @Override public void tick() {
        if(pending&&++pendingTicks>200) {pending=false;conflict=true;status="timeout";rebuildWidgets();}
    }
    @Override public void resize(int width,int height) { draft=readDraft();super.resize(width,height); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float partial) {
        graphics.fill(0,0,width,height,0xf0182230);
        graphics.centeredText(font,title,width/2,8,0xffffffff);
        int x=left(),w=formWidth();
        if(page==0) {
            graphics.text(font,tr("rows"),x,44,0xffcbd6e2,false);
            graphics.text(font,tr("supplement"),x,168,0xffcbd6e2,false);
        }
        if(page==2) drawPreview(graphics,x,46,Math.min(width-x-10,720),height-98);
        else if(width>=600) drawPreview(graphics,x+w+16,46,Math.min(width-x-w-26,340),height-98);
        else if(page==1 && height>250) drawPreview(graphics,x,180,w,height-228);
        if(!status.isEmpty()) graphics.text(font,tr(status),x,height-38,0xffffd331,false);
        super.extractRenderState(graphics,mouseX,mouseY,partial);
    }
    private void drawPreview(GuiGraphicsExtractor graphics,int x,int y,int w,int h) {
        if(w<20||h<10) return;
        graphics.fill(x,y,x+w,y+h,0xff344459);
        var data=readDraft();var layout=new SignLayout(data,font);
        float fullHeight=layout.height+(data.supplement().isEmpty()?0:32);
        float scale=Math.min((w-16)/layout.width,(h-16)/fullHeight);
        if(scale<=0) return;
        graphics.pose().pushMatrix();graphics.pose().translate(x+w/2f,y+h/2f-(fullHeight-layout.height)*scale/2);graphics.pose().scale(scale,scale);
        for(var rect:layout.rectangles) graphics.fill(Math.round(rect.x()),Math.round(rect.y()),Math.round(rect.x()+rect.width()),Math.round(rect.y()+rect.height()),rect.color());
        for(var arrow:layout.arrows) {
            var points=SignLayout.polygon(arrow);
            for(int row=(int)(arrow.y()-arrow.size());row<=arrow.y()+arrow.size();row++) {
                var xs=new ArrayList<Float>();
                for(int i=0,j=points.length-1;i<points.length;j=i++) {
                    if((points[i][1]>row+.5f)!=(points[j][1]>row+.5f)) xs.add(points[i][0]+(row+.5f-points[i][1])
                            *(points[j][0]-points[i][0])/(points[j][1]-points[i][1]));
                }
                xs.sort(Float::compare);
                for(int i=0;i+1<xs.size();i+=2) graphics.fill(Math.round(xs.get(i)),row,Math.round(xs.get(i+1)),row+1,arrow.color());
            }
        }
        for(var label:layout.labels) {
            graphics.pose().pushMatrix();graphics.pose().translate(label.x(),label.y());graphics.pose().scale(label.scale(),label.scale());
            graphics.text(font,label.text(),0,0,label.color(),false);graphics.pose().popMatrix();
        }
        graphics.pose().popMatrix();
    }
}
