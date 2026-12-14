package gg.pulsar;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.*;
import static gg.pulsar.Database.entries;

final class Browser extends Screen {
    private EditBox search;
    private final List<Button> rows = new ArrayList<>();
    private List<String> results = List.of();
    private int left, top, page, pages;
    private String selected = "Midas Sword";
    private static final int GOLD = 0xffffcd72, TEXT = 0xffe5edf8, MUTED = 0xffaabbd0;

    Browser() { super(Component.literal("Hoplite Database")); }
    public boolean isPauseScreen() { return false; }

    private Button button(String label,int x,int y,int w,Button.OnPress action) {
        return addRenderableWidget(Button.builder(Component.literal(label),action).bounds(x,y,w,18).build());
    }

    protected void init() {
        left = (width-318)/2;
        top = (height-232)/2;
        rows.clear();
        search = addRenderableWidget(new EditBox(font,left+6,top+23,124,18,Component.literal("Search")));
        search.setHint(Component.literal("Name or ingredient"));
        for (int i=0;i<8;i++) {
            int row = i;
            rows.add(button("",left+5,top+46+i*20,126,b -> selected=results.get(page*8+row)));
        }
        button("<",left+5,top+208,30,b -> { page=Math.floorMod(page-1,pages); refresh(); });
        button(">",left+101,top+208,30,b -> { page=(page+1)%pages; refresh(); });
        button("×",left+295,top+3,18,b -> onClose());
        search.setResponder(s -> {page=0; refresh();});
        refresh();
        setInitialFocus(search);
    }

    private void refresh() {
        var query = search.getValue().toLowerCase(Locale.ROOT).trim();
        results = entries.keySet().stream().filter(name -> {
            var e = entries.get(name);
            return (name+" "+e.info).toLowerCase(Locale.ROOT).contains(query) ||
                e.grid.stream().anyMatch(s -> !s.isEmpty() && s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query));
        }).toList();
        pages = Math.max(1,(results.size()+7)/8);
        var visible = results.stream().skip(page*8L).limit(8).toList();
        if (!visible.contains(selected)) selected = visible.isEmpty() ? null : visible.getFirst();
        for (int i=0;i<rows.size();i++) {
            Button row = rows.get(i);
            row.visible = i<visible.size();
            if (row.visible) row.setMessage(Component.literal(font.plainSubstrByWidth(visible.get(i),120)));
        }
    }

    private void item(GuiGraphics g,ItemStack stack,int x,int y,int mx,int my) {
        g.fill(x-1,y-1,x+17,y+17,0xff304052);
        if (stack.isEmpty()) return;
        g.renderItem(stack,x,y);
        g.renderItemDecorations(font,stack,x,y);
        if (mx>=x && mx<x+16 && my>=y && my<y+16) g.setTooltipForNextFrame(font,stack,mx,my);
    }

    public void render(GuiGraphics g,int mx,int my,float delta) {
        int x=left+141, y=top;
        super.renderBackground(g,mx,my,delta);
        g.fill(left,y,left+318,y+232,0xff101720);
        g.fill(left+135,y+1,left+317,y+231,0xff192533);
        g.drawString(font,"HOPLITE  /  "+results.size(),left+7,y+9,GOLD);
        g.drawCenteredString(font,(page+1)+" / "+pages,left+68,y+213,MUTED);
        for (Button row : rows) row.active = selected==null || !row.getMessage().getString().equals(selected);
        super.render(g,mx,my,delta);
        if (selected==null) {
            g.drawString(font,"No matches",x,y+30,MUTED);
            return;
        }
        var e=entries.get(selected);
        g.drawWordWrap(font,Component.literal(selected),x,y+9,150,GOLD);
        if (!e.icon.isEmpty()) item(g,e.icon,x+1,y+32,mx,my);
        String detail = e.icon.isEmpty()? e.info : "Hover over the item for server details";
        g.drawWordWrap(font,Component.literal(detail),x+(e.icon.isEmpty()?0:23),y+31,142,TEXT);
        if (e.grid.isEmpty()) {
            g.drawString(font,"Recipe not saved",x,y+79,GOLD);
            g.drawWordWrap(font,Component.literal("Open this item's recipe on Hoplite to save the menu and model here."),x,y+98,162,TEXT);
        } else {
            g.drawString(font,e.live?"Saved server menu":"Archived recipe",x,y+64,GOLD);
            int cols=e.live?9:3;
            for (int i=0;i<e.grid.size();i++)
                item(g,e.grid.get(i),x+2+(9-cols)*9+i%cols*18,y+80+i/cols*18,mx,my);
            g.drawWordWrap(font,Component.literal(e.live?"Saved locally. Revisit the menu to refresh.":"May differ from live play. Open the server recipe to update."),x,y+195,167,MUTED);
        }
    }

    public void renderBackground(GuiGraphics g,int mx,int my,float delta) {}
}
