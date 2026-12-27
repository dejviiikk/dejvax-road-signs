"""Original vector-style Czech road-sign pictograms; no external artwork."""
import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

RED, BLUE, WHITE, BLACK = '#d31f2a', '#0755aa', '#fffefa', '#171b20'
SCALE = 4

class Canvas:
    def __init__(self):
        self.image = Image.new('RGBA', (512, 512))
        self.d = ImageDraw.Draw(self.image)
    def polygon(self, points, fill):
        self.d.polygon([(x*SCALE,y*SCALE) for x,y in points], fill=fill)
    def line(self, points, fill, width=3):
        self.d.line([(x*SCALE,y*SCALE) for x,y in points], fill=fill, width=round(width*SCALE), joint='curve')
    def ellipse(self, box, fill, outline=None, width=1):
        self.d.ellipse(tuple(v*SCALE for v in box), fill=fill, outline=outline, width=round(width*SCALE))
    def rect(self, box, fill, radius=0):
        self.d.rounded_rectangle(tuple(v*SCALE for v in box), radius=radius*SCALE, fill=fill)
    def text(self, value, size, fill=BLACK, x=64, y=64):
        for path in ['C:/Windows/Fonts/arialbd.ttf','/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf']:
            if Path(path).exists():
                font = ImageFont.truetype(path, round(size*SCALE)); break
        else: raise RuntimeError('Arial Bold or DejaVu Sans Bold is required.')
        self.d.text((x*SCALE,y*SCALE),value,font=font,fill=fill,anchor='mm')

def polygon(shape, inset=0):
    points = {
        'triangle': [(64,2),(126,124),(2,124)],
        'inverted': [(2,4),(126,4),(64,126)],
        'diamond': [(64,2),(126,64),(64,126),(2,64)],
        'octagon': [(38,2),(90,2),(126,38),(126,90),(90,126),(38,126),(2,90),(2,38)]
    }[shape]
    scale=(64-inset)/64
    return [(64+(x-64)*scale,64+(y-64)*scale) for x,y in points]

def person(c, color=BLACK, x=64, y=74, size=1):
    def p(a,b): return (x+a*size,y+b*size)
    c.ellipse((*p(-5,-28),*p(5,-18)), color)
    for pts,w in [([(-1,-16),(-5,0),(-17,20)],6),([(-5,0),(12,19)],6),
                  ([(-1,-13),(-17,-2)],5),([(-1,-13),(15,-1)],5)]:
        c.line([p(a,b) for a,b in pts],color,w*size)

def bicycle(c, color=BLACK, y=75, size=1):
    def p(x,z): return (64+(x-64)*size,y+(z-75)*size)
    for x in [36,91]:
        c.ellipse((*p(x-14,62),*p(x+14,90)),None,color,3*size)
    for pts in [[(36,76),(52,50),(71,76),(36,76)],[(52,50),(80,50),(91,76)],
                [(71,76),(83,40),(92,40)],[(47,43),(57,43)]]:
        c.line([p(x,z) for x,z in pts],color,3*size)

def car(c, x=64, y=69, size=1, color=BLACK, front=False):
    def p(a,b): return (x+a*size,y+b*size)
    if front:
        c.polygon([p(-18,-16),p(-12,-27),p(12,-27),p(18,-16),p(21,8),p(-21,8)],color)
        c.polygon([p(-13,-14),p(-10,-23),p(10,-23),p(13,-14)],WHITE)
        for a in [-15,15]:
            c.rect((*p(a-3,3),*p(a+3,15)),color)
            c.ellipse((*p(a-3,-5),*p(a+3,1)),WHITE)
    else:
        c.polygon([p(-25,0),p(-22,-12),p(-11,-15),p(-3,-25),p(14,-25),p(23,-13),p(28,-9),p(28,0)],color)
        c.polygon([p(-7,-15),p(0,-22),p(12,-22),p(18,-15)],WHITE)
        for a in [-14,17]: c.ellipse((*p(a-5,-3),*p(a+5,7)),color)

def arrow(c, direction='straight', color=WHITE, size=1, x=64,y=64):
    pts=[(-8,38),(8,38),(8,-8),(27,-8),(0,-39),(-27,-8),(-8,-8)]
    angle={'straight':0,'right':90,'left':-90,'keep_right':135,'keep_left':-135}.get(direction,0)
    a=math.radians(angle)
    c.polygon([(x+(px*math.cos(a)-py*math.sin(a))*size,y+(px*math.sin(a)+py*math.cos(a))*size) for px,py in pts],color)

def roundabout(c,color):
    for degrees in [0,120,240]:
        pts=[]
        for a in range(degrees+12,degrees+96,5):
            r=math.radians(a); pts.append((64+25*math.cos(r),75+25*math.sin(r)))
        c.line(pts,color,6)
        a=math.radians(degrees+96); x=64+25*math.cos(a); y=75+25*math.sin(a)
        c.polygon([(x-9*math.sin(a)-5*math.cos(a),y+9*math.cos(a)-5*math.sin(a)),
                   (x+5*math.sin(a)-9*math.cos(a),y-5*math.cos(a)-9*math.sin(a)),
                   (x+5*math.sin(a)+9*math.cos(a),y-5*math.cos(a)+9*math.sin(a))],color)

def make_texture(name,category,shape,symbol):
    c=Canvas()
    ending=name.startswith('end_')
    if shape=='circle':
        c.ellipse((2,2,126,126),WHITE if category=='mandatory' or ending else RED)
        c.ellipse((12,12,116,116), BLUE if category=='mandatory' or name in ('no_parking','no_stopping') else WHITE)
        if ending: c.ellipse((3,3,125,125),None,'#73777b',2)
    elif shape in ('square','wide','tall'):
        c.rect((2,2,126,126),WHITE,radius=3)
        c.rect((6,6,122,122),BLUE,radius=1)
        if symbol.startswith('town'):
            c.rect((3,3,125,125),BLACK,2); c.rect((6,7,122,121),WHITE,1)
        if symbol.startswith('motorway'): c.rect((6,6,122,122),'#087c43')
        if name=='blank_sign': c.rect((6,6,122,122),'#c3cbd0')
    else:
        c.polygon(polygon(shape),WHITE if shape in ('octagon','diamond') else RED)
        c.polygon(polygon(shape,7 if shape=='octagon' else 17),
                  RED if shape=='octagon' else ('#f7d22a' if shape=='diamond' else WHITE))
        if shape=='diamond': c.line(polygon(shape,14)+[polygon(shape,14)[0]],BLACK,2)
    base=c.image.copy()
    c=Canvas()
    color=WHITE if category=='mandatory' else BLACK
    cy=81 if shape=='triangle' else 65
    if symbol=='empty': pass
    elif symbol=='stop': c.text('STOP',37,WHITE,y=67)
    elif symbol.isdigit(): c.text(symbol,58 if len(symbol)==2 else 46,y=68)
    elif symbol=='3,5 t': c.text(symbol,37,y=67)
    elif symbol=='height':
        c.text('3,5 m',29,y=67); c.polygon([(56,21),(72,21),(64,34)],BLACK); c.polygon([(56,106),(72,106),(64,93)],BLACK)
    elif symbol=='no_entry':
        c.ellipse((2,2,126,126),RED); c.rect((23,53,105,75),WHITE)
    elif symbol in ('no_parking','no_stopping'):
        c.line([(25,25),(103,103)],RED,11)
        if symbol=='no_stopping': c.line([(25,103),(103,25)],RED,11)
    elif symbol in ('straight','left','right','keep_right','keep_left','one_way'):
        arrow(c,'straight' if symbol=='one_way' else symbol,color=WHITE)
    elif symbol in ('straight_left','straight_right'):
        arrow(c,'straight',size=.88); arrow(c,'left' if symbol.endswith('left') else 'right',size=.72,y=72)
    elif symbol=='roundabout': roundabout(c,color)
    elif symbol=='parking': c.text('P',96,WHITE,y=68)
    elif symbol=='warning': c.text('!',70,y=83)
    elif symbol in ('pedestrian','crossing'):
        if symbol=='crossing':
            c.polygon([(64,15),(114,111),(14,111)],WHITE)
            for x in range(31,101,13): c.polygon([(x,98),(x+8,98),(x+1,105),(x-7,105)],BLACK)
        person(c,color,x=64,y=cy+4,size=.85 if shape=='triangle' else 1)
    elif symbol=='bicycle': bicycle(c,color)
    elif symbol=='shared':
        person(c,WHITE,64,43,.62); bicycle(c,WHITE,y=90,size=.62)
    elif symbol=='children':
        person(c,BLACK,52,79,.78); person(c,BLACK,80,87,.60)
    elif symbol in ('curve_left','curve_right','double_left','double_right'):
        pts=[(70,107),(70,82),(52,72),(52,49)] if symbol.startswith('double') else [(78,107),(78,78),(49,78),(49,52)]
        if symbol.endswith('right'): pts=[(128-x,y) for x,y in pts]
        c.line(pts,BLACK,9)
        x,y=pts[-1]; c.polygon([(x-12,y+6),(x+12,y+6),(x,y-9)],BLACK)
    elif symbol=='crossroads':
        c.line([(64,48),(64,109)],BLACK,11); c.line([(38,82),(90,82)],BLACK,11)
    elif symbol=='traffic_lights':
        c.rect((54,46,74,108),BLACK,5)
        for y,fill in [(58,RED),(77,'#f3c82c'),(96,'#138b4f')]: c.ellipse((58,y-6,70,y+6),fill)
    elif symbol=='roadworks':
        c.ellipse((52,48,64,60),BLACK)
        c.line([(58,62),(68,78),(51,101)],BLACK,7)
        c.line([(68,78),(84,102)],BLACK,7); c.line([(58,67),(40,82),(71,87)],BLACK,6)
        c.line([(40,75),(85,103)],BLACK,3); c.polygon([(79,105),(108,105),(99,92)],BLACK)
    elif symbol=='barrier':
        for x in range(32,101,14): c.rect((x,68,x+5,107),BLACK)
        c.rect((29,75,102,81),BLACK); c.rect((29,94,102,100),BLACK)
    elif symbol=='train':
        c.rect((36,71,86,94),BLACK); c.rect((46,54,67,75),BLACK)
        c.rect((71,58,80,73),BLACK); c.rect((43,58,59,68),WHITE)
        c.polygon([(83,80),(96,95),(83,95)],BLACK)
        for x in [46,65,84]: c.ellipse((x-6,91,x+6,103),BLACK)
        c.ellipse((76,48,86,56),BLACK); c.ellipse((84,40,95,49),BLACK)
    elif symbol=='slippery':
        car(c,64,69,.9,front=True)
        c.line([(45,89),(38,96),(55,101),(47,110)],BLACK,3)
        c.line([(79,89),(71,96),(88,101),(80,110)],BLACK,3)
    elif symbol=='bumps':
        c.polygon([(25,107),(34,95),(43,91),(52,96),(62,107),(73,94),(82,90),(91,95),(103,107)],BLACK)
    elif symbol=='narrow':
        c.line([(37,109),(44,84),(44,51)],BLACK,7); c.line([(91,109),(84,84),(84,51)],BLACK,7)
    elif symbol=='descent':
        c.polygon([(26,106),(104,106),(26,78)],BLACK); c.text('12%',22,x=69,y=76)
    elif symbol=='deer':
        c.polygon([(38,77),(59,70),(73,75),(81,61),(87,58),(90,73),(81,84),(62,86),(44,85)],BLACK)
        for pts in [[(44,82),(37,105),(32,106)],[(55,83),(60,101),(56,106)],[(74,83),(84,100),(93,99)],
                    [(84,61),(80,49),(73,44)],[(83,55),(90,47),(92,40)],[(81,51),(81,41)]]: c.line(pts,BLACK,4)
    elif symbol in ('overtaking','end_overtaking'):
        car(c,42,73,.85,color=RED if symbol=='overtaking' else '#777b80',front=True)
        car(c,86,73,.85,color=BLACK if symbol=='overtaking' else '#777b80',front=True)
    elif symbol in ('end_all','end_50','end_priority'):
        if symbol=='end_50': c.text('50',58,'#888b8e',y=68)
    elif symbol=='truck':
        c.rect((27,49,75,79),BLACK); c.polygon([(78,57),(91,57),(104,71),(104,84),(78,84)],BLACK)
        c.polygon([(83,61),(89,61),(97,71),(83,71)],WHITE); c.rect((26,79,100,86),BLACK)
        for x in [39,66,91]: c.ellipse((x-6,80,x+6,92),BLACK)
    elif symbol=='motorcycle':
        for x in [37,90]: c.ellipse((x-13,66,x+13,92),None,BLACK,4)
        c.line([(36,79),(54,62),(74,79),(86,53),(96,53)],BLACK,5)
        c.ellipse((58,35,70,47),BLACK); c.line([(61,49),(52,61),(77,60)],BLACK,6)
    elif symbol in ('town','town_end'):
        c.text('DEJVAX',27,y=70)
    elif symbol.startswith('motorway'):
        c.polygon([(23,107),(42,21),(51,21),(39,107)],WHITE)
        c.polygon([(89,107),(77,21),(86,21),(105,107)],WHITE)
        c.rect((21,50,107,61),WHITE); c.rect((26,61,33,78),WHITE); c.rect((95,61,102,78),WHITE)
    elif symbol=='dead_end':
        c.rect((57,42,73,109),WHITE); c.rect((32,29,98,48),RED)
    elif symbol in ('bus','fuel','first_aid'):
        c.rect((20,17,108,102),WHITE,2)
        if symbol=='bus':
            c.rect((36,30,92,84),BLACK,7); c.rect((42,36,86,59),WHITE,2)
            for x in [42,80]: c.ellipse((x,69,x+7,76),WHITE); c.rect((x,80,x+7,92),BLACK)
            c.line([(49,25),(79,25)],BLACK,3)
        elif symbol=='fuel':
            c.rect((39,29,73,86),BLACK,2); c.rect((44,35,68,54),WHITE)
            c.rect((33,86,79,92),BLACK); c.line([(73,59),(86,59),(86,82),(95,82),(95,43),(87,34)],BLACK,4)
        else:
            c.rect((55,30,73,86),RED); c.rect((36,49,92,67),RED)
    elif symbol=='hospital': c.text('H',89,WHITE,y=68)
    elif symbol.startswith('residential'):
        c.polygon([(14,65),(32,40),(50,65)],WHITE); c.rect((19,65,45,103),WHITE)
        c.rect((29,80,37,103),BLUE); person(c,WHITE,69,77,.72); car(c,98,95,.47,color=WHITE)
        c.ellipse((83,94,91,102),WHITE)
    else: raise ValueError(f'No pictogram for {name}: {symbol}')
    if symbol=='roundabout': c.image=c.image.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    if shape=='triangle':
        scaled=c.image.resize((399,399),Image.Resampling.LANCZOS)
        symbols=Image.new('RGBA',(512,512)); symbols.alpha_composite(scaled,(56,74)); c.image=symbols
    c.image=Image.alpha_composite(base,c.image)
    c.d=ImageDraw.Draw(c.image)
    if symbol in ('end_all','end_50','end_overtaking','end_priority'):
        # A clipped diagonal hatch is shared by the Czech end-of-restriction family.
        mask=c.image.getchannel('A'); hatch=Canvas()
        for delta in [-12,-6,0,6,12]: hatch.line([(22+delta,108),(106+delta,20)],'#6a6d70',2)
        hatch.image.putalpha(Image.frombytes('L',(512,512),bytes(min(a,b) for a,b in zip(hatch.image.getchannel('A').tobytes(),mask.tobytes()))))
        c.image=Image.alpha_composite(c.image,hatch.image)
    if symbol in ('town_end','motorway_end','residential_end'):
        c.line([(11,115),(117,13)],WHITE,9); c.line([(11,115),(117,13)],RED,6)
    return c.image.resize((256,256),Image.Resampling.LANCZOS)
