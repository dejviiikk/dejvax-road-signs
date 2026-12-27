"""Generate original sign textures, thin silhouette models and survival data.

Requires Pillow (pip install Pillow). No downloaded sign artwork is used.
Run from the repository root. Committed assets are enough to build the mod.
"""
from pathlib import Path
import json
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
MOD = 'dejvaxroadsigns'
ASSETS = RES / 'assets' / MOD
DATA = RES / 'data' / MOD
RED, BLUE, WHITE, BLACK = '#ce202b', '#0756ab', '#faf9f2', '#18222c'
SIGNS = {
    'stop': ('Stůj, dej přednost v jízdě!', 'Stop', 'octagon'),
    'give_way': ('Dej přednost v jízdě!', 'Give way', 'inverted'),
    'priority_road': ('Hlavní pozemní komunikace', 'Priority road', 'diamond'),
    'no_entry': ('Zákaz vjezdu', 'No entry', 'circle'),
    'no_vehicles': ('Zákaz vjezdu všech vozidel', 'No vehicles', 'circle'),
    'speed_30': ('Nejvyšší dovolená rychlost 30', 'Speed limit 30', 'circle'),
    'speed_50': ('Nejvyšší dovolená rychlost 50', 'Speed limit 50', 'circle'),
    'speed_70': ('Nejvyšší dovolená rychlost 70', 'Speed limit 70', 'circle'),
    'speed_90': ('Nejvyšší dovolená rychlost 90', 'Speed limit 90', 'circle'),
    'no_parking': ('Zákaz stání', 'No parking', 'circle'),
    'no_stopping': ('Zákaz zastavení', 'No stopping', 'circle'),
    'mandatory_straight': ('Přikázaný směr jízdy přímo', 'Ahead only', 'circle'),
    'mandatory_right': ('Přikázaný směr jízdy vpravo', 'Turn right', 'circle'),
    'parking': ('Parkoviště', 'Parking', 'square'),
    'pedestrian_crossing': ('Přechod pro chodce', 'Pedestrian crossing', 'square'),
    'warning': ('Jiné nebezpečí', 'Other danger', 'triangle'),
    'blank_sign': ('Prázdná tabule značky', 'Blank sign board', 'square'),
}

def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')

def font(size):
    candidates = ['C:/Windows/Fonts/arialbd.ttf', '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf']
    for candidate in candidates:
        if Path(candidate).exists():
            return ImageFont.truetype(candidate, size)
    raise RuntimeError('Install Arial Bold or DejaVu Sans Bold to regenerate textures.')

def text(draw, value, size, color, y=64):
    draw.text((64, y), value, fill=color, font=font(size), anchor='mm')

def polygon(shape, inset=0):
    points = {
        'triangle': [(64, 1), (127, 125), (1, 125)],
        'inverted': [(1, 3), (127, 3), (64, 126)],
        'diamond': [(64, 1), (127, 64), (64, 127), (1, 64)],
        'octagon': [(38, 1), (90, 1), (127, 38), (127, 90), (90, 127), (38, 127), (1, 90), (1, 38)],
    }[shape]
    scale = (64-inset)/64
    return [(64+(x-64)*scale, 64+(y-64)*scale) for x,y in points]

def make_texture(name, shape):
    im = Image.new('RGBA', (128,128))
    d = ImageDraw.Draw(im)
    if shape == 'circle':
        d.ellipse((1,1,127,127), fill=RED if not name.startswith('mandatory') else WHITE)
        d.ellipse((13,13,115,115), fill=BLUE if name in ('no_parking','no_stopping') or name.startswith('mandatory') else WHITE)
    elif shape == 'square':
        d.rectangle((1,1,127,127), fill=WHITE)
        d.rectangle((6,6,122,122), fill=BLUE if name != 'blank_sign' else '#c2c9cb')
    else:
        d.polygon(polygon(shape), fill=WHITE if shape in ('diamond','octagon') else RED)
        d.polygon(polygon(shape,7 if shape=='octagon' else 17), fill=RED if shape=='octagon' else ('#f2cd28' if shape=='diamond' else WHITE))
        if shape == 'diamond':
            d.line(polygon(shape,15)+[polygon(shape,15)[0]], fill=BLACK, width=3)
    if name == 'stop': text(d, 'STOP', 38, WHITE, 66)
    elif name.startswith('speed_'): text(d, name.split('_')[1], 68, BLACK, 68)
    elif name == 'no_entry':
        d.ellipse((1,1,127,127), fill=RED)
        d.rectangle((22,53,106,75), fill=WHITE)
    elif name in ('no_parking','no_stopping'):
        d.line((27,27,101,101), fill=RED, width=12)
        if name == 'no_stopping': d.line((27,101,101,27), fill=RED, width=12)
    elif name.startswith('mandatory'):
        arrow = [(55,101),(73,101),(73,55),(93,55),(64,22),(35,55),(55,55)]
        if name.endswith('right'): arrow = [(128-y,x) for x,y in arrow]
        d.polygon(arrow, fill=WHITE)
    elif name == 'parking': text(d,'P',96,WHITE,69)
    elif name == 'warning': text(d,'!',72,BLACK,85)
    elif name == 'pedestrian_crossing':
        d.polygon([(64,15),(114,111),(14,111)], fill=WHITE)
        for x in range(32,101,13): d.polygon([(x,98),(x+8,98),(x+1,106),(x-7,106)],fill=BLACK)
        d.ellipse((60,44,72,56),fill=BLACK)
        d.line([(64,57),(60,74),(49,91)],fill=BLACK,width=7)
        d.line([(60,73),(76,92)],fill=BLACK,width=7)
        d.line([(64,62),(48,71)],fill=BLACK,width=6)
        d.line([(64,62),(77,73)],fill=BLACK,width=6)
    (ASSETS/'textures/block').mkdir(parents=True,exist_ok=True)
    im.save(ASSETS/f'textures/block/{name}.png')
    return im

def element(start, end, front=None, uv=None):
    faces = {side:{'texture':'#metal'} for side in ['north','south','east','west','up','down']}
    if front: faces['north'] = {'texture':'#front','uv':uv}
    return {'from':start,'to':end,'faces':faces}

DISPLAY = {
    'gui': {'rotation':[0,180,0],'translation':[0,0,0],'scale':[0.85,0.85,0.85]},
    'ground': {'rotation':[0,0,0],'translation':[0,3,0],'scale':[0.5,0.5,0.5]},
    'fixed': {'rotation':[0,180,0],'translation':[0,0,0],'scale':[0.8,0.8,0.8]},
    'thirdperson_righthand': {'rotation':[75,45,0],'translation':[0,2.5,0],'scale':[0.375,0.375,0.375]},
    'firstperson_righthand': {'rotation':[0,135,0],'translation':[0,0,0],'scale':[0.6,0.6,0.6]},
}

def main():
    textures=ASSETS/'textures/block'
    textures.mkdir(parents=True,exist_ok=True)
    metal=Image.new('RGB',(16,16),'#9da8b0')
    d=ImageDraw.Draw(metal)
    for x in range(0,16,4): d.line((x,0,x,15), fill='#b9c3c9')
    metal.save(textures/'metal.png')
    for name, (_,_,shape) in SIGNS.items():
        im=make_texture(name,shape)
        # Each opaque pair of texture rows becomes a thin physical board strip.
        # This gives real silhouettes without client render hooks or alpha sorting.
        elements=[element([7,0,7],[9,8,9])]
        for row in range(0,128,2):
            occupied=[x for x in range(128) if im.getpixel((x,row+1))[3]]
            if not occupied: continue
            left,right=min(occupied),max(occupied)+1
            elements.append(element([2+left*12/128,14-(row+2)*12/128,7],
                [2+right*12/128,14-row*12/128,8], True,
                [left/8,row/8,right/8,(row+2)/8]))
        write_json(ASSETS/f'models/block/{name}.json',{'textures':{'front':f'{MOD}:block/{name}',
            'metal':f'{MOD}:block/metal','particle':f'{MOD}:block/metal'},'elements':elements,'display':DISPLAY})
        write_json(ASSETS/f'blockstates/{name}.json',{'variants':{
            f'facing={face}':{'model':f'{MOD}:block/{name}','y':angle}
            for face,angle in [('north',0),('east',90),('south',180),('west',270)]}})
        if name != 'blank_sign':
            write_json(DATA/f'recipe/{name}.json',{'type':'minecraft:stonecutting',
                'ingredient':f'{MOD}:blank_sign','result':{'id':f'{MOD}:{name}','count':1}})
    write_json(ASSETS/'models/block/sign_post.json',{'textures':{'metal':f'{MOD}:block/metal',
        'particle':f'{MOD}:block/metal'},'elements':[element([7,0,7],[9,16,9])],
        'display':{'gui':{'rotation':[20,30,0],'scale':[0.85,0.85,0.85]}}})
    write_json(ASSETS/'blockstates/sign_post.json',{'variants':{'':{'model':f'{MOD}:block/sign_post'}}})
    names=[*SIGNS,'sign_post']
    for name in names:
        write_json(ASSETS/f'items/{name}.json',{'model':{'type':'minecraft:model','model':f'{MOD}:block/{name}'}})
        write_json(DATA/f'loot_table/blocks/{name}.json',{'type':'minecraft:block','pools':[
            {'rolls':1,'entries':[{'type':'minecraft:item','name':f'{MOD}:{name}'}],
             'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
    write_json(DATA/'recipe/blank_sign.json',{'type':'minecraft:crafting_shaped','pattern':['PPP','III'],
        'key':{'P':'minecraft:paper','I':'minecraft:iron_ingot'},'result':{'id':f'{MOD}:blank_sign','count':4}})
    write_json(DATA/'recipe/sign_post.json',{'type':'minecraft:crafting_shaped','pattern':['I','I','I'],
        'key':{'I':'minecraft:iron_ingot'},'result':{'id':f'{MOD}:sign_post','count':8}})
    write_json(RES/'data/minecraft/tags/block/mineable/pickaxe.json',{'replace':False,'values':[f'{MOD}:{n}' for n in names]})
    for locale, index in [('cs_cz',0),('en_us',1)]:
        lang={f'block.{MOD}.{name}':value[index] for name,value in SIGNS.items()}
        lang[f'block.{MOD}.sign_post']='Sloupek dopravní značky' if index==0 else 'Road sign post'
        lang[f'itemGroup.{MOD}']='Dejvax – Dopravní značky' if index==0 else 'Dejvax – Road Signs'
        write_json(ASSETS/f'lang/{locale}.json',lang)
    print(f'Generated {len(SIGNS)} signs, post, recipes, loot and translations.')

if __name__ == '__main__': main()
