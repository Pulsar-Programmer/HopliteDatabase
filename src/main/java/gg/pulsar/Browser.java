package gg.pulsar;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Stream;
import static gg.pulsar.Database.entries;

final class Browser extends Screen {
    private static final int GOLD=0xffffcc73, TEXT=0xffedf4ff, MUTED=0xffadc4d8, MINT=0xff80e8c3;
    private static boolean grid=true, custom;
    private final List<Button> cards=new ArrayList<>();
    private List<String> results=List.of();
    private List<FormattedCharSequence> notes=List.of();
    private int x,y,page,pages,section,linePage;
    private String selected, query="";
    private boolean archive;

    Browser() { super(Component.literal("Hoplite Database")); }
    public boolean isPauseScreen() { return false; }
    public void onClose() {
        if (selected==null) super.onClose();
        else { selected=null; rebuildWidgets(); }
    }

    private Button button(String title,int dx,int dy,int w,int h,Button.OnPress action) {
        return addRenderableWidget(Button.builder(Component.literal(title),action).bounds(x+dx,y+dy,w,h).build());
    }

    protected void init() {
        x=(width-316)/2;
        y=(height-232)/2;
        cards.clear();
        if (selected!=null) details(entries.get(selected));
        else catalogue();
    }

    private void switchTab(boolean crafts) {
        custom=crafts;
        page=0;
        query="";
        rebuildWidgets();
    }

    private void catalogue() {
        button("Legendaries",6,5,101,18,b -> switchTab(false)).active=custom;
        button("Custom Crafts",109,5,105,18,b -> switchTab(true)).active=!custom;
        button("List",220,5,43,18,b -> {grid=false; page=0; rebuildWidgets();}).active=grid;
        button("Grid",265,5,45,18,b -> {grid=true; page=0; rebuildWidgets();}).active=!grid;
        var search=addRenderableWidget(new EditBox(font,x+7,y+29,302,17,Component.literal("Search")));
        search.setHint(Component.literal("Search names, abilities or ingredients"));
        search.setValue(query);
        search.setResponder(s -> {query=s; page=0; filter();});
        setInitialFocus(search);
        for (int i=0;i<(grid?12:7);i++) {
            int index=i;
            var card=button("",6+(grid?i%4*76:0),52+(grid?i/4*50:i*21),grid?75:304,grid?48:20,b -> {
                selected=results.get(page*cards.size()+index);
                section=linePage=0;
                archive=!entries.get(selected).live;
                rebuildWidgets();
            });
            cards.add(card);
        }
        button("<",6,207,32,19,b -> {page=Math.floorMod(page-1,pages); filter();});
        button(">",278,207,32,19,b -> {page=(page+1)%pages; filter();});
        filter();
    }

    private void filter() {
        String term=Database.clean(query);
        results=entries.entrySet().stream().filter(pair -> {
            var e=pair.getValue();
            if (e.custom!=custom) return false;
            if (Database.clean(pair.getKey()+" "+e.guide+" "+e.info).contains(term)) return true;
            return Stream.concat(e.grid.stream(),e.archive.stream()).anyMatch(s ->
                !s.isEmpty() && Database.clean(s.getHoverName().getString()).contains(term));
        }).map(Map.Entry::getKey).toList();
        pages=Math.max(1,(results.size()+cards.size()-1)/cards.size());
        page=Math.min(page,pages-1);
        for (int i=0;i<cards.size();i++) cards.get(i).visible=page*cards.size()+i<results.size();
    }

    private void details(Database.Entry e) {
        button("< Back",6,5,53,19,b -> onClose());
        String[] tabs={"Overview","Recipe","Server lore"};
        for(int i=0;i<3;i++) {
            int tab=i;
            button(tabs[i],6+i*102,31,100,19,b -> {section=tab; linePage=0; rebuildWidgets();}).active=i!=section;
        }
        List<Component> body = new ArrayList<>();
        if (section==0) {
            if (!e.info.isEmpty()) body.add(Component.literal(e.info));
            if (!e.guide.isEmpty()) body.add(Component.literal(e.guide));
            if (e.guide.isEmpty()) body.add(Component.literal("Captured on Hoplite. Open Server lore for the full item tooltip."));
            if (e.limit>0) body.add(Component.literal("Archived craft limit: "+e.limit).withColor(GOLD));
        } else if (section==2) {
            if (e.icon.isEmpty()) body.add(Component.literal("Open this recipe on Hoplite. Hover over the result and press Shift + H to save the item, its model data and tooltip here."));
            else body.addAll(getTooltipFromItem(minecraft,e.icon));
        } else if (e.live && !e.archive.isEmpty()) {
            button(archive?"Show saved menu":"Show archive",190,54,119,17,b -> {archive=!archive; rebuildWidgets();});
        }
        notes=body.stream().flatMap(c -> font.split(c,292).stream()).toList();
        if (notes.size()>10) {
            button("<",6,181,30,17,b -> {linePage--; rebuildWidgets();}).active=linePage>0;
            button(">",280,181,30,17,b -> {linePage++; rebuildWidgets();}).active=(linePage+1)*10<notes.size();
        }
        String base="https://www.youtube.com/results?search_query=";
        String name=URLEncoder.encode("Minecraft Hoplite "+selected,StandardCharsets.UTF_8);
        button("Find rush guides",6,207,148,19,ConfirmLinkScreen.confirmLink(this,base+name+"+rush+guide",false));
        button(e.video.isEmpty()?"Find gameplay":"Watch gameplay",158,207,152,19,
            ConfirmLinkScreen.confirmLink(this,e.video.isEmpty()?base+name+"+showcase":"https://www.youtube.com/watch?v="+e.video,false));
    }

    private void drawCatalogue(GuiGraphics g,int mx,int my) {
        if(results.isEmpty()) g.drawCenteredString(font,"No matches in this tab",x+158,y+122,MUTED);
        for(int i=0;i<cards.size();i++) {
            Button card=cards.get(i);
            if (!card.visible) continue;
            String name=results.get(page*cards.size()+i);
            var e=entries.get(name);
            int left=card.getX(),top=card.getY();
            g.renderItem(e.display(),left+(grid?29:4),top+(grid?4:2));
            if(grid) {
                var lines=font.split(Component.literal(name),71);
                for(int j=0;j<Math.min(2,lines.size());j++)
                    g.drawCenteredString(font,lines.get(j),left+37,top+23+10*j,TEXT);
                if (card.isHovered()) g.setTooltipForNextFrame(Component.literal(name),mx,my);
            } else {
                g.drawString(font,font.plainSubstrByWidth(name,200),left+25,top+6,TEXT);
                String badge=e.live?"Saved":e.archive.isEmpty()?"Guide":"Archive";
                g.drawString(font,badge,left+295-font.width(badge),top+6,e.live?MINT:GOLD);
            }
        }
        g.drawCenteredString(font,results.size()+" items    /    Page "+(page+1)+" of "+pages,x+158,y+213,MUTED);
    }

    private void drawRecipe(GuiGraphics g,Database.Entry e,int mx,int my) {
        var slots=archive?e.archive:e.grid;
        if (slots.isEmpty()) {
            g.drawWordWrap(font,Component.literal("No grid on file. Open the recipe on Hoplite and press Shift + H over its result to save the menu. Check Overview for known ingredients."),x+12,y+82,289,TEXT);
            return;
        }
        g.drawString(font,archive?"Archived grid":"Saved server menu",x+9,y+59,archive?GOLD:MINT);
        int cols=archive?3:9, step=archive?25:19;
        for(int i=0;i<slots.size();i++) {
            int sx=x+158-cols*step/2+i%cols*step, sy=y+76+i/cols*step;
            var stack=slots.get(i);
            boolean over=mx>=sx && mx<sx+step && my>=sy && my<sy+step;
            g.fill(sx,sy,sx+step-1,sy+step-1,over?0xff496279:0xff293c50);
            if (stack.isEmpty()) continue;
            int d=(step-16)/2;
            g.renderItem(stack,sx+d,sy+d);
            g.renderItemDecorations(font,stack,sx+d,sy+d);
            if (over) g.setTooltipForNextFrame(font,stack,mx,my);
        }
        if (archive) {
            g.drawCenteredString(font,"Hover for ingredients",x+158,y+160,TEXT);
            g.drawCenteredString(font,"Historical recipe. Check live requirements.",x+158,y+177,GOLD);
        }
    }

    public void render(GuiGraphics g,int mx,int my,float delta) {
        g.fill(x,y,x+316,y+232,0xff111c2a);
        g.fill(x,y,x+316,y+2,custom?MINT:GOLD);
        super.render(g,mx,my,delta);
        if (selected==null) {drawCatalogue(g,mx,my); return;}
        var e=entries.get(selected);
        g.renderItem(e.display(),x+66,y+6);
        g.drawString(font,font.plainSubstrByWidth(selected,218),x+87,y+10,custom?MINT:GOLD);
        if (section==1) drawRecipe(g,e,mx,my);
        else {
            g.drawString(font,section==2?"Saved tooltip":custom?"Custom craft":"Legendary",x+10,y+59,MINT);
            for(int i=0;i<10 && linePage*10+i<notes.size();i++)
                g.drawString(font,notes.get(linePage*10+i),x+11,y+73+10*i,TEXT);
            if (notes.size()>10) g.drawCenteredString(font,"Page "+(linePage+1)+" / "+((notes.size()+9)/10),x+158,y+186,MUTED);
            else if(section==0) g.drawString(font,e.icon.isEmpty()?"Reference icon  /  No server item saved":"Server item saved  /  Hover icon for lore",x+10,y+186,MUTED);
        }
        if (!e.icon.isEmpty() && mx>=x+66 && mx<x+82 && my>=y+6 && my<y+22)
            g.setTooltipForNextFrame(font,e.icon,mx,my);
    }
}
