package com.noctolisium.noctoastral.tree.client;

import com.noctolisium.noctoastral.tree.ChristmasTreeConfig;
import com.noctolisium.noctoastral.tree.ChristmasTreeConfig.*;
import com.noctolisium.noctoastral.tree.ChristmasTreeNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

/** Interactive editor. Only the explicit save button sends a packet. */
public final class ChristmasTreeScreen extends Screen {
    private static final String[] TAB = {"Гирлянда", "Мишура", "Игрушки", "Верхушка", "Снег и подставка"};
    private static final String[] ICON = {"garland", "tinsel", "ornament", "star", "snow"};
    private static final String[] LAMPS = {"Без гирлянды", "Спираль", "Водопад", "Звёздочки", "Кристаллы"};
    private static final String[] PALETTE = {"Тёплое золото", "Разноцветная", "Ледяная", "Сияние", "Карамель", "Свой цвет"};
    private static final String[] MOTION = {"Постоянный", "Дыхание", "Бегущие огни", "Мерцание"};
    private static final String[] TRIM = {"Без мишуры", "Пышная спираль", "Тонкие ленты", "Снежные бусы"};
    private static final String[] THREAD = {"Серебро", "Золото", "Багрянец", "Бирюза", "Фиолетовый", "Иней"};
    private static final String[] TOYS = {"Без игрушек", "Шары", "Кристаллы", "Звёзды Элаи", "Шишки и бубенцы", "Ассорти"};
    private static final String[] GLASS = {"Алый и золото", "Синий и серебро", "Пастель", "Радуга", "Золото", "Лёд"};
    private static final String[] DENSITY = {"Редко", "Обычно", "Густо"};
    private static final String[] TOP = {"Без верхушки", "Золотая звезда", "Голубой гигант", "Ангел искры", "Бант"};
    private static final String[] SNOW = {"Без снега", "Иней", "Сугробы"};
    private static final String[] BASE = {"Крестовина", "Кашпо", "Подарки"};
    private static final int PAPER=0xFFFFF3D1, GOLD=0xFFFFCE74, SUB=0xFFA8C6D9;
    private static final int[][] SAMPLES = {
        {0xFFB4CBE8},{0xFFFFC454},{0xFFEC465B},{0xFF49DBDE},{0xFFC085FC},{0xFFF2FFFF},
        {0xFFFA4353,0xFFFFC450},{0xFF4898FE,0xFFCDDEED},{0xFFFCA7CE,0xFF85E9C0,0xFFC397FF},
        {0xFFFA5353,0xFFFFCB60,0xFF69D8B1,0xFF689DFB},{0xFFFFCF57},{0xFF8FE5FF}
    };

    private final BlockPos pos;
    private final ChristmasTreeConfig initial;
    private final Map<String, Identifier> textures = new HashMap<>();
    private final Random rng = new Random();
    private ChristmasTreeConfig cfg;
    private int tab, view, x, y, w, h, left, right, span, rowY, step;
    private boolean night = true;
    private EditBox hex;
    private Tile save;

    public ChristmasTreeScreen(BlockPos pos, ChristmasTreeConfig initialConfig) {
        super(Component.literal("Мастерская ёлки"));
        this.pos = pos;
        this.cfg = this.initial = initialConfig == null ? ChristmasTreeConfig.classicPreset() : initialConfig;
    }

    private Identifier tex(String name) {
        return textures.computeIfAbsent(name, s -> TreeLook.id("textures/gui/tree/" + s + ".png"));
    }
    private void sprite(GuiGraphicsExtractor g, String id, int x, int y, int w, int h) {
        g.blit(GuiPipeline.TEXTURED, tex(id), x, y, 0f, 0f, w, h, w, h);
    }
    private static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int edge) {
        g.fill(x+2, y, x+w-2, y+h, edge);
        g.fill(x, y+2, x+w, y+h-2, edge);
        g.fill(x+1, y+1, x+w-1, y+h-1, fill);
    }
    private void label(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        g.text(font, Component.literal(s), x, y, color, false);
    }
    private void center(GuiGraphicsExtractor g, String s, int x, int y, int length, int color) {
        if (font.width(s)>length) {
            while (s.length()>1 && font.width(s + "..")>length) s=s.substring(0,s.length()-1);
            s += "..";
        }
        label(g,s,x-font.width(s)/2,y-4,color);
    }

    private final class Tile extends Button.Plain {
        private final String label, icon;
        private final int style;
        Tile(int bx, int by, int bw, int bh, String spoken, String label, String icon, int style, Runnable action) {
            super(bx,by,bw,bh,Component.literal(spoken),b -> action.run(),Button.DEFAULT_NARRATION);
            this.label=label;
            this.icon=icon;
            this.style=style;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g) {
            int bx=getX(), by=getY(), bw=getWidth(), bh=getHeight();
            boolean hot=active && (isHovered() || isFocused());
            int bg=style==2 ? 0xFF266D61 : style==1 ? 0xFF514134 : style==3 ? 0xFF101D32 : 0xFF233952;
            int edge=style==2 ? 0xFF6ACDB4 : style==1 ? GOLD : 0xFF415C76;
            box(g,bx,by,bw,bh,hot ? (style==2 ? 0xFF328673 : 0xFF385878) : bg,hot ? PAPER : edge);
            g.fill(bx+3,by+2,bx+bw-3,by+3,0x15FFFFFF);
            if (icon!=null && icon.startsWith("color_")) {
                int color=SAMPLES[icon.charAt(6)-'0'][0];
                g.fill(bx+4,by+4,bx+bw-4,by+bh-4,color);
                g.fill(bx+5,by+5,bx+bw-5,by+6,0x55FFFFFF);
                return;
            }
            int size=Math.min(Math.min(bw-3,24),bh-3);
            int extra=icon!=null && !label.isEmpty() && font.width(label)+size+7<=bw ? size+3 : 0;
            if (icon!=null && (label.isEmpty() || extra!=0)) {
                sprite(g,icon,bx+(bw-size-(extra>0 ? font.width(label)+3 : 0))/2,by+(bh-size)/2,size,size);
            }
            if (!label.isEmpty()) center(g,label,bx+(bw+extra)/2,by+bh/2,bw-extra-5,
                    !active ? 0xFF7E92A3 : style==1 ? GOLD : hot ? 0xFFFFFFFF : PAPER);
        }
    }

    private Tile button(int x, int y, int w, int h, String text, String icon, int kind, Runnable action) {
        return addRenderableWidget(new Tile(x,y,w,h,text,text,icon,kind,action));
    }
    private void set(ChristmasTreeConfig next) {
        cfg=next;
        rebuildWidgets();
    }
    private void applyHex() {
        if (hex==null) return;
        String s=hex.getValue();
        if (s.matches("[0-9a-fA-F]{6}")) {
            int value=Integer.parseInt(s,16);
            if (cfg.customGarlandHex()!=value) cfg=withHex(value);
        }
    }
    private boolean valid() {
        return hex==null || hex.getValue().matches("[0-9a-fA-F]{6}");
    }
    private <E extends Enum<E>> void row(int i, String title, E v, String[] choices, Consumer<E> update) {
        int n=v.ordinal(), yy=rowY+i*step+11, bh=Math.min(21,step-13);
        E[] options=v.getDeclaringClass().getEnumConstants();
        Runnable back=() -> { applyHex(); update.accept(options[Math.floorMod(n-1,options.length)]); rebuildWidgets(); };
        Runnable next=() -> { applyHex(); update.accept(options[(n+1)%options.length]); rebuildWidgets(); };
        addRenderableWidget(new Tile(right,yy,19,bh,"Назад, "+title,"<",null,0,back));
        int end=right+span-19;
        addRenderableWidget(new Tile(end,yy,19,bh,"Далее, "+title,">",null,0,next));
        if (v == GarlandPalette.CUSTOM) {
            hex=addRenderableWidget(new EditBox(font,right+32,yy+1,span-64,bh-2,Component.literal("Цвет RGB")));
            hex.setMaxLength(6);
            hex.setValue(String.format("%06X",cfg.customGarlandHex()&0xFFFFFF));
        } else {
            addRenderableWidget(new Tile(right+21,yy,span-42,bh,title+", "+choices[n],choices[n],null,3,next));
        }
    }

    @Override protected void init() {
        hex=null;
        w=Math.min(476,width-8);
        h=Math.min(282,height-8);
        x=(width-w)/2;
        y=(height-h)/2;
        left=w*37/100;
        right=x+left+18;
        span=x+w-10-right;
        step=(h-108)/3;
        rowY=y+74;
        boolean slim=w<399;
        int ty=y+30, fy=y+h-28, cy=fy-25;
        button(x+w-86,y+6,53,17,"Вернуть",null,0,() -> set(initial));
        button(x+w-29,y+6,19,17,"X",null,0,this::onClose);
        for (int i=0;i<5;i++) {
            int index=i, start=right+span*i/5;
            addRenderableWidget(new Tile(start,ty,right+span*(i+1)/5-start-2,23,TAB[i],"",ICON[i],tab==i ? 1:0,
                    () -> { applyHex(); tab=index; rebuildWidgets(); }));
        }
        int px=x+10;
        button(px,cy,20,18,"<",null,0,() -> view=(view+7)%8);
        button(px+left-20,cy,20,18,">",null,0,() -> view=(view+1)%8);
        button(px+22,cy,left-44,18,night ? "Ночь" : "День",night ? "moon":"sun",0,
                () -> {applyHex();night=!night;rebuildWidgets();});
        switch (tab) {
            case 0 -> {
                row(0,"Рисунок",cfg.garlandType(),LAMPS,v -> cfg=withGarlandType(v));
                row(1,"Палитра",cfg.garlandPalette(),PALETTE,v -> cfg=withGarlandPalette(v));
                row(2,"Свечение",cfg.garlandAnim(),MOTION,v -> cfg=withGarlandAnim(v));
            }
            case 1 -> {
                row(0,"Плетение",cfg.tinselType(),TRIM,v -> cfg=withTinselType(v));
                row(1,"Цвет",cfg.tinselColor(),THREAD,v -> cfg=withTinselColor(v));
            }
            case 2 -> {
                row(0,"Форма",cfg.ornamentStyle(),TOYS,v -> cfg=withOrnamentStyle(v));
                row(1,"Палитра",cfg.ornamentPalette(),GLASS,v -> cfg=withOrnamentPalette(v));
                row(2,"Количество",cfg.ornamentDensity(),DENSITY,v -> cfg=withOrnamentDensity(v));
            }
            case 3 -> {
                row(0,"Украшение",cfg.topperType(),TOP,v -> cfg=withTopper(v));
                for (int i=0;i<TOP.length;i++) {
                    int idx=i, start=right+span*i/5;
                    addRenderableWidget(new Tile(start,rowY+step+5,right+span*(i+1)/5-start-2,Math.min(38,step),
                        TOP[i],i==0?"—":"",i==0?null:"peak_"+i,cfg.topperType().ordinal()==i?1:0,
                        () -> set(withTopper(TopperType.values()[idx]))));
                }
            }
            case 4 -> {
                row(0,"Снег на ветках",cfg.snowLevel(),SNOW,v -> cfg=withSnow(v));
                row(1,"Подставка",cfg.baseStyle(),BASE,v -> cfg=withBase(v));
            }
        }
        if (tab==1 || tab==4) {
            boolean yarn=tab==1;
            int count=yarn?6:3;
            for (int j=0;j<count;j++) {
                int idx=j, start=right+span*j/count;
                boolean selected=yarn?cfg.tinselColor().ordinal()==j:cfg.baseStyle().ordinal()==j;
                addRenderableWidget(new Tile(start,rowY+step*2,right+span*(j+1)/count-start-3,Math.min(31,step-1),
                        yarn?THREAD[j]:BASE[j],"",(yarn?"color_":"stand_")+j,selected?1:0,
                        () -> set(yarn?withTinselColor(TinselColor.values()[idx]):withBase(BaseStyle.values()[idx]))));
            }
        }
        int saveW=slim ? 70:91;
        int presetW=(w-20-saveW-27)/3;
        for (int i=0;i<3;i++) {
            var preset=switch (i) {
                case 0 -> ChristmasTreeConfig.classicPreset();
                case 1 -> ChristmasTreeConfig.iceElayaPreset();
                default -> ChristmasTreeConfig.auroraPreset();
            };
            String s=switch (i) {case 0 -> "Классика"; case 1 -> "Ледяная"; default -> "Сияние";};
            button(px+i*presetW,fy,presetW-3,20,s,null,cfg.equals(preset)?1:0,() -> set(preset));
        }
        addRenderableWidget(new Tile(px+3*presetW,fy,22,20,"Случайная ёлка","","dice",0,
                () -> set(ChristmasTreeConfig.random(rng))));
        save=button(x+w-10-saveW,fy,saveW,20,"Сохранить",null,2,() -> {
            if (!valid()) return;
            applyHex();
            ClientPlayNetworking.send(new ChristmasTreeNetworking.UpdateChristmasTreeC2S(pos,cfg));
            onClose();
        });
    }

    /** Eight baked views per strip. The strip proportions keep the UV range exactly 1/8 at any GUI scale. */
    private void layer(GuiGraphicsExtractor g, String part, int px, int py, int pw, int ph, int tint) {
        g.blit(GuiPipeline.TEXTURED,tex(part),px,py,(float)(view*pw),0f,pw,ph,pw*8,ph,tint);
    }
    private void preview(GuiGraphicsExtractor g) {
        int px=x+10, py=y+30, ph=h-87;
        box(g,px-1,py-1,left+2,ph+2,0xFF20344F,0xFF57728A);
        sprite(g,night?"night":"day",px,py,left,ph);
        int height=Math.min(ph*96/100,left*16/9);
        int width=height*9/16;
        px+=(left-width)/2;
        py+=ph*94/100-height*94/100;
        int light=night?0xFFDAE4FF:0xFFFFFFFF;
        layer(g,"fir",px,py,width,height,light);
        layer(g,"base_"+cfg.baseStyle().ordinal(),px,py,width,height,light);
        if (cfg.snowLevel()!=SnowLevel.NONE)
            layer(g,"snow_"+cfg.snowLevel().ordinal(),px,py,width,height,light);
        if (cfg.tinselType()!=TinselType.NONE)
            layer(g,"trim_"+cfg.tinselType().ordinal()+"_"+cfg.tinselColor().ordinal(),px,py,width,height,light);
        if (cfg.ornamentStyle()!=OrnamentStyle.NONE)
            layer(g,"toy_"+cfg.ornamentStyle().ordinal()+"_"+cfg.ornamentPalette().ordinal()+"_"+cfg.ornamentDensity().ordinal(),
                    px,py,width,height,light);
        if (cfg.garlandType()!=GarlandType.NONE) {
            int type=cfg.garlandType().ordinal();
            layer(g,type==2?"line_2":"line_1",px,py,width,height,light);
            double time=TreeLook.seconds();
            for (int j=0;j<4;j++) {
                float v=TreeLook.pulse(cfg.garlandAnim(),j,time);
                int alpha=Math.max(36,Math.min(255,Math.round(v*v*255)));
                layer(g,"lamp_"+type+"_"+j,px,py,width,height,(alpha<<24)|TreeLook.bulb(cfg,j));
            }
        }
        if (cfg.topperType()!=TopperType.NONE)
            layer(g,"top_"+cfg.topperType().ordinal(),px,py,width,height,0xFFFFFFFF);
    }

    private void swatches(GuiGraphicsExtractor g, int[] colors, int yy) {
        for (int j=0;j<colors.length;j++) {
            int bx=right+span-(colors.length-j)*10;
            g.fill(bx,yy,bx+8,yy+7,0xFF000000|colors[j]);
            g.fill(bx+1,yy+1,bx+4,yy+2,0x95FFFFFF);
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        applyHex();
        save.active=valid();
        g.fill(0,0,width,height,0xA3050B18);
        box(g,x+2,y+3,w,h,0xB0030814,0x80000000);
        box(g,x,y,w,h,0xFF101D32,0xFFAA7442);
        box(g,x+2,y+2,w-4,h-4,0xFF15253D,0xFF37506A);
        for (int u : new int[]{x+4,x+w-7}) for (int v : new int[]{y+4,y+h-7}) {
            g.fill(u,v,u+3,v+3,0xFFE2A957);
            g.fill(u,v,u+2,v+1,0xFFFFF1BA);
        }
        sprite(g,"holm",x+10,y+6,17,17);
        label(g,"Мастерская ёлки",x+31,y+10,PAPER);
        g.fill(x+10,y+25,x+w-10,y+26,0xFF415976);
        g.fill(x+10,y+h-32,x+w-10,y+h-31,0xFF415976);
        preview(g);
        label(g,TAB[tab],right,y+59,GOLD);
        int i=0;
        for (String s : switch (tab) {
            case 0 -> new String[]{"Рисунок",hex!=null?"Свой цвет · RGB":"Палитра","Свечение"};
            case 1 -> new String[]{"Плетение","Цвет"};
            case 2 -> new String[]{"Форма","Палитра","Количество"};
            case 3 -> new String[]{"Украшение"};
            default -> new String[]{"Снег на ветках","Подставка"};
        }) {
            label(g,s,right+1,rowY+i*step,SUB);
            i++;
        }
        if (tab==0) {
            if (valid()) swatches(g,new int[]{TreeLook.bulb(cfg,0),TreeLook.bulb(cfg,1),
                    TreeLook.bulb(cfg,2),TreeLook.bulb(cfg,3)},rowY+step);
            else label(g,"RRGGBB",right+span-40,rowY+step,0xFFFF8B76);
        }
        if (tab==1) swatches(g,SAMPLES[cfg.tinselColor().ordinal()],rowY+step);
        if (tab==2) swatches(g,SAMPLES[6+cfg.ornamentPalette().ordinal()],rowY+step);
        super.extractRenderState(g);
    }

    @Override public boolean isPauseScreen() { return false; }
    private ChristmasTreeConfig withHex(int value) {
        return new ChristmasTreeConfig(cfg.garlandType(),cfg.garlandPalette(),cfg.garlandAnim(),cfg.tinselType(),
            cfg.tinselColor(),cfg.ornamentStyle(),cfg.ornamentPalette(),cfg.ornamentDensity(),
            cfg.topperType(),cfg.snowLevel(),cfg.baseStyle(),value);
    }
    private ChristmasTreeConfig withGarlandType(GarlandType v) {
        return new ChristmasTreeConfig(
                v, cfg.garlandPalette(), cfg.garlandAnim(),
                cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(),
                cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(),
                cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex());
    }

    private ChristmasTreeConfig withGarlandPalette(GarlandPalette v) {
        return new ChristmasTreeConfig(
                cfg.garlandType(), v, cfg.garlandAnim(),
                cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(),
                cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(),
                cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex());
    }

    private ChristmasTreeConfig withGarlandAnim(GarlandAnim v) {
        return new ChristmasTreeConfig(
                cfg.garlandType(), cfg.garlandPalette(), v,
                cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(),
                cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(),
                cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex());
    }

    private ChristmasTreeConfig withTinselType(TinselType v) {
        return new ChristmasTreeConfig(
                cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(),
                v, cfg.tinselColor(), cfg.ornamentStyle(),
                cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(),
                cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex());
    }

    private ChristmasTreeConfig withTinselColor(TinselColor v) {
        return new ChristmasTreeConfig(
                cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(),
                cfg.tinselType(), v, cfg.ornamentStyle(),
                cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(),
                cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex());
    }

    private ChristmasTreeConfig withOrnamentStyle(OrnamentStyle v) {
        return new ChristmasTreeConfig(
                cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(),
                cfg.tinselType(), cfg.tinselColor(), v,
                cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(),
                cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex());
    }

    private ChristmasTreeConfig withOrnamentPalette(OrnamentPalette v) {
        return new ChristmasTreeConfig(
                cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(),
                cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(),
                v, cfg.ornamentDensity(), cfg.topperType(),
                cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex());
    }

    private ChristmasTreeConfig withOrnamentDensity(OrnamentDensity v) {
        return new ChristmasTreeConfig(
                cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(),
                cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(),
                cfg.ornamentPalette(), v, cfg.topperType(),
                cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex());
    }

    private ChristmasTreeConfig withTopper(TopperType v) {
        return new ChristmasTreeConfig(
                cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(),
                cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(),
                cfg.ornamentPalette(), cfg.ornamentDensity(), v,
                cfg.snowLevel(), cfg.baseStyle(), cfg.customGarlandHex());
    }

    private ChristmasTreeConfig withSnow(SnowLevel v) {
        return new ChristmasTreeConfig(
                cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(),
                cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(),
                cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(),
                v, cfg.baseStyle(), cfg.customGarlandHex());
    }

    private ChristmasTreeConfig withBase(BaseStyle v) {
        return new ChristmasTreeConfig(
                cfg.garlandType(), cfg.garlandPalette(), cfg.garlandAnim(),
                cfg.tinselType(), cfg.tinselColor(), cfg.ornamentStyle(),
                cfg.ornamentPalette(), cfg.ornamentDensity(), cfg.topperType(),
                cfg.snowLevel(), v, cfg.customGarlandHex());
    }

}
