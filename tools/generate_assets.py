"""Generate catalogue Java, original artwork, models, recipes and translations.

Run with Python + Pillow. The generated runtime files are committed, so Gradle
and end users do not need Python. Stable IDs are the save-compatibility contract.
"""
from collections import Counter
from copy import deepcopy
from pathlib import Path
import json
from PIL import Image, ImageDraw
from sign_art import make_texture

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
MOD='dejvaxroadsigns'
ASSETS=RES/'assets'/MOD
DATA=RES/'data'/MOD
CATALOG=json.loads((ROOT/'tools/sign_catalog.json').read_text(encoding='utf-8'))
POSTS={'sign_post':('steel','Ocelový sloupek','Steel post'),
       'galvanized_post':('galvanized','Pozinkovaný sloupek','Galvanized post'),
       'dark_post':('dark','Tmavý hranatý sloupek','Dark square post'),
       'concrete_post':('concrete','Betonový sloupek','Concrete post')}
DIMENSIONS={'circle':(12,12),'triangle':(14,12),'inverted':(14,12),
            'diamond':(12,12),'octagon':(12,12),'square':(12,12),'wide':(16,9),'tall':(10,14)}
DISPLAY={
    'gui':{'rotation':[0,180,0],'scale':[0.85,0.85,0.85]},
    'ground':{'translation':[0,3,0],'scale':[0.5,0.5,0.5]},
    'fixed':{'rotation':[0,180,0],'scale':[0.8,0.8,0.8]},
    'thirdperson_righthand':{'rotation':[75,225,0],'translation':[0,2.5,0],'scale':[0.375,0.375,0.375]},
    'firstperson_righthand':{'rotation':[0,135,0],'scale':[0.6,0.6,0.6]}}

def write_json(path,value):
    path.parent.mkdir(parents=True,exist_ok=True)
    # Keep generated geometry compact; catalogue and generator are the editable sources.
    compact='models' in path.parts
    path.write_text(json.dumps(value,ensure_ascii=False,indent=None if compact else 2,
        separators=(',',':') if compact else None)+'\n',encoding='utf-8')

def element(start,end,uv=None):
    faces={side:{'texture':'#metal'} for side in ['north','south','east','west','up','down']}
    if uv is not None: faces['north']={'texture':'#front','uv':uv}
    return {'from':start,'to':end,'faces':faces}

def post_elements(style,stub=False):
    top=8 if stub else 16
    if style=='concrete': return [element([6,0,6],[10,top,10])]
    if style=='dark': return [element([7,0,7],[9,top,9])]
    # Octagonal cross section: recognizably round posts, no intersecting coplanar faces.
    return [element([7.25,0,7],[8.75,top,9]),element([7,0,7.25],[7.25,top,8.75]),element([8.75,0,7.25],[9,top,8.75])]

def model(elements,texture='metal',front=None,display=None):
    textures={'metal':f'{MOD}:block/{texture}','particle':f'{MOD}:block/{texture}'}
    if front: textures['front']=f'{MOD}:block/{front}'
    return {'textures':textures,'elements':elements,'display':display or DISPLAY}

def make_board(name,shape,im):
    width,height=DIMENSIONS[shape]
    # A rear clamp keeps the panel in front of every post, even a square concrete
    # post viewed at 45 degrees. Coplanar panel/post faces would flicker in game.
    elements=[element([7,7,5.5],[9,9,8])]
    # One opaque run per 4 source pixels. Texture is 256px; shape is real geometry.
    for row in range(0,256,4):
        occupied=[x for x in range(256) if im.getpixel((x,row+2))[3]>128]
        if not occupied: continue
        left,right=min(occupied),max(occupied)+1
        elements.append(element([8-width/2+left*width/256,8+height/2-(row+4)*height/256,5],
            [8-width/2+right*width/256,8+height/2-row*height/256,5.5],
            [left/16,row/16,right/16,(row+4)/16]))
    # Element Y rotations support +/-22.5 and +/-45; the fourth offset uses -22.5 + a cardinal quarter turn.
    for angle,suffix in [(0,''),(22.5,'_a1'),(45,'_a2'),(-22.5,'_a3')]:
        rotated=deepcopy(elements)
        if angle:
            for part in rotated: part['rotation']={'origin':[8,8,8],'axis':'y','angle':-angle}
        write_json(ASSETS/f'models/block/{name}{suffix}.json',model(rotated,front=name))
    write_json(ASSETS/f'models/block/{name}_item.json',model(elements+post_elements('steel',True),front=name))
    parts=[]
    for facing,yaw in [('north',0),('east',90),('south',180),('west',270)]:
        for angle in range(4):
            suffix='' if angle==0 else f'_a{angle}'
            parts.append({'when':{'facing':facing,'angle':str(angle)},'apply':{
                'model':f'{MOD}:block/{name}{suffix}','y':(yaw+(90 if angle==3 else 0))%360}})
    parts.append({'when':{'mount':'none'},'apply':{'model':f'{MOD}:block/sign_stem'}})
    for post,(style,*_) in POSTS.items():
        parts.append({'when':{'mount':style},'apply':{'model':f'{MOD}:block/{post}'}})
    write_json(ASSETS/f'blockstates/{name}.json',{'multipart':parts})
    write_json(ASSETS/f'items/{name}.json',{'model':{'type':'minecraft:model','model':f'{MOD}:block/{name}_item'}})

def loot(name,board=False):
    pools=[{'rolls':1,'entries':[{'type':'minecraft:item','name':f'{MOD}:{name}'}],
            'condition':{'type':'minecraft:survives_explosion'}}]
    if board:
        for post,(style,*_) in POSTS.items():
            pools.append({'rolls':1,'entries':[{'type':'minecraft:item','name':f'{MOD}:{post}'}],
                'condition':{'type':'minecraft:all_of','terms':[{'type':'minecraft:survives_explosion'},
                {'type':'minecraft:match_block','blocks':f'{MOD}:{name}','state':{'mount':style}}]}})
    write_json(DATA/f'loot_table/blocks/{name}.json',{'type':'minecraft:block','pools':pools})

def main():
    assert 60<=len(CATALOG)<=80
    assert len({row[0] for row in CATALOG})==len(CATALOG)
    textures=ASSETS/'textures/block'; textures.mkdir(parents=True,exist_ok=True)
    for name,color in [('metal','#a7b2b9'),('galvanized','#c6cfd1'),('dark','#343e48'),('concrete','#b1ada3')]:
        im=Image.new('RGB',(32,32),color); d=ImageDraw.Draw(im)
        for y in range(32):
            for x in range(32):
                if name=='concrete' and (x*17+y*31)%13<2: d.point((x,y),fill='#99998f')
                elif name=='galvanized' and (x*7+y*11)%17<3: d.point((x,y),fill='#e0e5e4')
                elif name=='metal' and x%8==0: d.line((x,0,x,31),fill='#c1cbd0')
        im.save(textures/f'{name}.png')
    entries=[]
    rows=[*CATALOG,['blank_sign','equipment','square','Prázdná tabule značky','Blank sign board','empty']]
    for name,category,shape,cs,en,symbol in rows:
        im=make_texture(name,category,shape,symbol); im.save(textures/f'{name}.png')
        make_board(name,shape,im); loot(name,True)
        if name!='blank_sign':
            width,height=DIMENSIONS[shape]
            entries.append(f'        new Entry("{name}", "{category}", {width}, {height})')
            write_json(DATA/f'recipe/{name}.json',{'type':'minecraft:stonecutting','ingredient':f'{MOD}:blank_sign',
                'result':{'id':f'{MOD}:{name}','count':1}})
    java='''package cz.dejvax.roadsigns;

import java.util.List;

/** Generated by tools/generate_assets.py from tools/sign_catalog.json. Keep IDs stable. */
public final class SignCatalog {
    public record Entry(String id, String category, double width, double height) {}
    public static final List<Entry> ENTRIES = List.of(
'''+',\n'.join(entries)+');\n    private SignCatalog() {}\n}\n'
    (ROOT/'src/main/java/cz/dejvax/roadsigns/SignCatalog.java').write_text(java,encoding='utf-8')
    write_json(ASSETS/'models/block/sign_stem.json',model(post_elements('steel',True)))
    for post,(style,*_) in POSTS.items():
        texture={'steel':'metal','galvanized':'galvanized','dark':'dark','concrete':'concrete'}[style]
        write_json(ASSETS/f'models/block/{post}.json',model(post_elements(style),texture=texture,
            display={'gui':{'rotation':[20,30,0],'scale':[0.85,0.85,0.85]}}))
        write_json(ASSETS/f'blockstates/{post}.json',{'variants':{'':{'model':f'{MOD}:block/{post}'}}})
        write_json(ASSETS/f'items/{post}.json',{'model':{'type':'minecraft:model','model':f'{MOD}:block/{post}'}})
        loot(post)
        ingredients={'sign_post':'minecraft:iron_ingot','galvanized_post':'minecraft:iron_ingot',
                     'dark_post':'minecraft:black_dye','concrete_post':'minecraft:light_gray_concrete'}
        if post in ('sign_post','concrete_post'):
            recipe={'type':'minecraft:crafting_shaped','pattern':['I','I','I'],'key':{'I':ingredients[post]},
                    'result':{'id':f'{MOD}:{post}','count':8 if post=='sign_post' else 6}}
        else:
            recipe={'type':'minecraft:crafting_shapeless','ingredients':[
                f'{MOD}:sign_post','minecraft:iron_nugget' if post=='galvanized_post' else 'minecraft:black_dye'],
                'result':{'id':f'{MOD}:{post}','count':1}}
        write_json(DATA/f'recipe/{post}.json',recipe)
    # Editable boards are block entities: only supports are static; the renderer draws all custom content.
    parts=[{'when':{'mount':'none'},'apply':{'model':f'{MOD}:block/sign_stem'}}]
    for post,(style,*_) in POSTS.items():
        parts.append({'when':{'mount':style},'apply':{'model':f'{MOD}:block/{post}'}})
    write_json(ASSETS/'blockstates/custom_sign.json',{'multipart':parts})
    write_json(ASSETS/'items/custom_sign.json',{'model':{'type':'minecraft:model','model':f'{MOD}:block/town_begin_item'}})
    write_json(DATA/'recipe/custom_sign.json',{'type':'minecraft:crafting_shapeless',
        'ingredients':[f'{MOD}:blank_sign','minecraft:ink_sac'],'result':{'id':f'{MOD}:custom_sign','count':1}})
    loot('custom_sign',True)
    custom_loot=json.loads((DATA/'loot_table/blocks/custom_sign.json').read_text(encoding='utf-8'))
    custom_loot['pools'][0]['entries'][0]['modifier']={'type':'minecraft:copy_components',
        'source':'block_entity','include':[f'{MOD}:sign_design']}
    write_json(DATA/'loot_table/blocks/custom_sign.json',custom_loot)
    Image.new('RGBA',(16,16),'white').save(textures/'editor_white.png')
    write_json(DATA/'recipe/blank_sign.json',{'type':'minecraft:crafting_shaped','pattern':['PPP','III'],
        'key':{'P':'minecraft:paper','I':'minecraft:iron_ingot'},'result':{'id':f'{MOD}:blank_sign','count':4}})
    write_json(DATA/'recipe/sign_wrench.json',{'type':'minecraft:crafting_shaped','pattern':[' I ',' II','S  '],
        'key':{'I':'minecraft:iron_ingot','S':'minecraft:stick'},'result':{'id':f'{MOD}:sign_wrench','count':1}})
    wrench=Image.new('RGBA',(32,32)); d=ImageDraw.Draw(wrench)
    d.line([(7,26),(24,9)],fill='#aebec8',width=5); d.ellipse((17,1,30,14),fill='#c6d4da')
    d.polygon([(21,0),(27,0),(24,8),(21,7)],fill=(0,0,0,0)); d.ellipse((4,24,9,29),fill='#44535f')
    (ASSETS/'textures/item').mkdir(parents=True,exist_ok=True); wrench.save(ASSETS/'textures/item/sign_wrench.png')
    write_json(ASSETS/'models/item/sign_wrench.json',{'parent':'minecraft:item/handheld','textures':{'layer0':f'{MOD}:item/sign_wrench'}})
    write_json(ASSETS/'items/sign_wrench.json',{'model':{'type':'minecraft:model','model':f'{MOD}:item/sign_wrench'}})
    names=[row[0] for row in rows]+list(POSTS)+['custom_sign']
    write_json(RES/'data/minecraft/tags/block/mineable/pickaxe.json',{'replace':False,'values':[f'{MOD}:{n}' for n in names]})
    category_names={'regulatory':('Zákazy a přednost','Restrictions and priority'),'warning':('Výstražné značky','Warning signs'),
        'mandatory':('Příkazové značky','Mandatory signs'),'information':('Informativní značky','Information signs'),
        'equipment':('Sloupky a montáž','Posts and mounting')}
    for locale,index in [('cs_cz',0),('en_us',1)]:
        lang={f'block.{MOD}.{name}':(cs,en)[index] for name,_,_,cs,en,_ in rows}
        lang.update({f'block.{MOD}.{post}':values[index+1] for post,values in POSTS.items()})
        lang.update({f'itemGroup.{MOD}.{cat}':'Dejvax – '+values[index] for cat,values in category_names.items()})
        lang[f'itemGroup.{MOD}']=('Dejvax – Dopravní značky','Dejvax – Road Signs')[index]
        lang[f'item.{MOD}.sign_wrench']=('Montážní klíč','Sign mounting wrench')[index]
        lang[f'message.{MOD}.need_post']=('Pro pokračování sloupku potřebuješ: %s','To continue this post you need: %s')[index]
        lang[f'block.{MOD}.custom_sign']=('Vlastní dopravní tabule','Custom road sign')[index]
        editor={
            'title':('Editor vlastní značky','Custom Sign Editor'),
            'content':('Obsah','Text'),'appearance':('Vzhled','Style'),'preview':('Náhled','Preview'),
            'destination':('Cíl / vlastní text','Destination / custom text'),'road':('Silnice','Road'),
            'rows':('Cíl / text · číslo silnice · více šipek','Destination / text · road number · arrows'),
            'supplement':('Doplňková tabulka','Supplementary plate'),
            'save':('Uložit','Save'),'saving':('Ukládání…','Saving…'),'cancel':('Zrušit','Cancel'),
            'reload':('Načíst změny','Reload changes'),
            'style':('Vzhled: %s','Style: %s'),'style_white':('Bílá / obec','White / town'),
            'style_blue':('Modrá / směrová','Blue / directions'),'style_green':('Zelená / dálnice','Green / motorway'),
            'style_yellow':('Žlutá / objížďka','Yellow / diversion'),
            'font':('Písmo: %s px (%s–%s)','Font: %s px (%s–%s)'),
            'width':('Šířka: %s / 16 bloku (%s–%s)','Width: %s / 16 block (%s–%s)'),
            'height':('Výška: %s / 16 bloku (%s–%s)','Height: %s / 16 block (%s–%s)'),
            'template':('Použít šablonu: %s','Apply template: %s'),
            'template_0':('Olomouc / Prostějov / Brno','Olomouc / Prostějov / Brno'),
            'template_1':('Obec DEJVAX','Town DEJVAX'),'template_2':('Místní cíle','Local destinations'),
            'template_3':('Doplňková tabulka','Supplementary plate'),
            'conflict':('Tabuli změnil jiný hráč. Nejdřív načti změny.','Another player changed this sign. Reload changes first.'),
            'denied':('Uložení zamítnuto. Znovu otevři tabuli v dosahu.','Save denied. Reopen this sign within reach.'),
            'timeout':('Server nepotvrdil uložení. Ověř tabuli po zavření.','No save confirmation. Check the sign after closing.')}
        lang.update({f'editor.{MOD}.{key}':values[index] for key,values in editor.items()})
        write_json(ASSETS/f'lang/{locale}.json',lang)
    print(f'Generated {len(CATALOG)} signs + blank board, {len(POSTS)} posts, 16 rotations, mounting loot and categories.')
    print(dict(Counter(row[1] for row in CATALOG)))

if __name__=='__main__': main()
