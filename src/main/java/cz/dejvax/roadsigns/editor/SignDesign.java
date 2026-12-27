package cz.dejvax.roadsigns.editor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/** Versioned, bounded, literal-only content shared by disk, network and rendering. */
public record SignDesign(List<Row> rows, String supplement, int style, int fontSize, int width, int height) {
    public static final int TEXT_LIMIT=64, ROAD_LIMIT=12, MIN_FONT=6, MAX_FONT=16;
    public static final int MIN_WIDTH=12, MAX_WIDTH=40, MIN_HEIGHT=8, MAX_HEIGHT=24;
    public static final int LEFT=1, STRAIGHT=2, RIGHT=4, UP_LEFT=8, UP_RIGHT=16, DOWN=32;
    public static final List<String> STYLE_IDS=List.of("white","blue","green","yellow");
    public static final Codec<SignDesign> CODEC=RecordCodecBuilder.create(instance->instance.group(
            Row.CODEC.listOf(3,3).fieldOf("rows").forGetter(SignDesign::rows),
            literalCodec(TEXT_LIMIT).fieldOf("supplement").forGetter(SignDesign::supplement),
            Codec.intRange(0,3).fieldOf("style").forGetter(SignDesign::style),
            Codec.intRange(MIN_FONT,MAX_FONT).fieldOf("font_size").forGetter(SignDesign::fontSize),
            Codec.intRange(MIN_WIDTH,MAX_WIDTH).fieldOf("width").forGetter(SignDesign::width),
            Codec.intRange(MIN_HEIGHT,MAX_HEIGHT).fieldOf("height").forGetter(SignDesign::height)
    ).apply(instance,SignDesign::new));

    public SignDesign {
        rows=List.copyOf(rows);
        if (rows.size()!=3 || !validText(supplement,TEXT_LIMIT) || style<0 || style>3
                || fontSize<MIN_FONT || fontSize>MAX_FONT || width<MIN_WIDTH || width>MAX_WIDTH
                || height<MIN_HEIGHT || height>MAX_HEIGHT) throw new IllegalArgumentException("Invalid sign design");
    }
    public record Row(String text,String road,int arrows) {
        public static final Codec<Row> CODEC=RecordCodecBuilder.create(instance->instance.group(
                literalCodec(TEXT_LIMIT).fieldOf("text").forGetter(Row::text),
                literalCodec(ROAD_LIMIT).fieldOf("road").forGetter(Row::road),
                Codec.intRange(0,63).fieldOf("arrows").forGetter(Row::arrows)
        ).apply(instance,Row::new));
        public Row {
            if (!validText(text,TEXT_LIMIT) || !validText(road,ROAD_LIMIT) || arrows<0 || arrows>63) {
                throw new IllegalArgumentException("Invalid sign row");
            }
        }
    }
    public static boolean validText(String text,int limit) {
        return text!=null && text.length()<=limit && text.codePoints().noneMatch(c->Character.isISOControl(c)
                || c==0x00a7 || c==0x2028 || c==0x2029 || (c>=0x202a && c<=0x202e)
                || (c>=0x2066 && c<=0x2069) || (c>=0xd800 && c<=0xdfff));
    }
    private static Codec<String> literalCodec(int limit) {
        return Codec.string(0,limit).validate(value->validText(value,limit)
                ? com.mojang.serialization.DataResult.success(value)
                : com.mojang.serialization.DataResult.error(()->"Invalid literal sign text"));
    }
    public static SignDesign blank() {
        return new SignDesign(List.of(new Row("","",0),new Row("","",0),new Row("","",0)),"",0,9,28,16);
    }
    public static SignDesign template(int index) {
        return switch(index) {
            case 1 -> new SignDesign(List.of(new Row("DEJVAX","",0),new Row("","",0),new Row("","",0)),"",0,14,24,10);
            case 2 -> new SignDesign(List.of(new Row("Centrum","II/449",STRAIGHT),new Row("Nádraží","",LEFT),new Row("Parkoviště","",RIGHT)),"",1,10,32,18);
            case 3 -> new SignDesign(List.of(new Row("Průjezd zakázán","",0),new Row("","",0),new Row("","",0)),"MIMO DOPRAVNÍ OBSLUHY",0,9,28,10);
            default -> new SignDesign(List.of(new Row("Olomouc 18 km","46",STRAIGHT),
                    new Row("Prostějov 9 km","150",LEFT),new Row("Brno 48 km","D1",RIGHT)),"",2,10,36,20);
        };
    }
    public int background() { return switch(style) {case 1->0xff0755aa; case 2->0xff087c43; case 3->0xffffd331; default->0xfffffefa;}; }
    public int foreground() { return style==1 || style==2 ? 0xfffffefa : 0xff171b20; }
}
