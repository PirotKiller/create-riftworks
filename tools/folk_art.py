"""Generate the eight realm folk and their front lineup. Run python -B tools/folk_art.py.
The preview uses the same FFmpeg PNG reader and rasterizer as action_art.
"""
import sys
sys.dont_write_bytecode = True
from math import sin, cos, pi, radians, atan2, hypot, degrees
from pathlib import Path
from itertools import product
import json
import clockwork_art as art
from clockwork_art import Model, ROOT, Z, SIDES, png
from rust_art import rotate
import action_art as render

EXTRA = dict(tinker={'trade':.6,'repair':.8}, clockwork_guard={}, stoker={'throw':.5},
             diver={'grab':.6}, sky_trader={'trade':.6}, wind_monk={'gust':.7},
             scavenger={'barter':1.5}, welder={'weld':.6})
PREVIEW = Path(__file__).resolve().parents[1]/'codex-tasks/15-folk-preview.png'
ONE = (1,1,1)
DUST = (.001,)*3
# New swatches augment the Clockwork metals in memory. Only luminous solids
# go into the mask, never the bezel, goggles, cage bars or reflected light.
PAINT = {
 'hide':'301c1b 452620 653623 884b2d af6f3f e1a466',
 'belt':'211820 362124 492c2b 59322a 80513c a57650',
 'wool':'82716d a09085 b9aa97 d9ccb4 f3e8cc fff8e2',
 'ivory':'867e80 ada498 ccc5b9 ece6d9 fffbed fffffc',
 'pink':'6b354e 943e5f b65373 d06a8a f298a4 ffd1c5',
 'sky':'173550 235270 317fa4 55aaca 8cdaed d4ffff',
 'wood':'493028 775038 9f7146 bf945f e8be81 f6dfad',
 'aqua':'0f2a2c 143c40 1a5b5b 227575 53af9f a8dabb',
 'soot':'0f1018 171921 22232c 30303a 4a4c53 7c7b78',
 'lead':'1e1c24 34313a 45434a 605c60 817874 b6aea0',
 'steel':'34333a 515660 7c8285 9ca5a2 c8cebe f6f6db',
 'rust':'3b1f1e 522821 743528 99472b bf6635 ec8d44',
 'ox':'482421 622c25 86392a b1482c d75f31 f69a48',
 'sand':'564035 75563b 95734e b49160 d2b880 e7d3a0',
 'canvas':'473729 655338 806d4b a08a5c bfab7c e7d7ae',
 'red':'511e22 782427 9b3026 c7432c f56637 ffaf67',
 'chill':'147ab6 228fcb 61ebff a6f7ff cfffff ffffff',
 'deep':'18333b 135056 246964 358e87 4db7a3 61c3b4',
 'arc':'126fce 26acf1 62dafa bdfaff f0ffff ffffff',
 'glare':'e5820b ffb014 ffd448 ffe888 fff9c6 fffff4'
}
art.RAMP.update({k:s.split() for k,s in PAINT.items()})
art.GLOW.update(('deep','chill','arc','glare'))
original_pixel = art.pixel


def paint(mat,x,y,w,h):
    # Woven cloth edges, quilt seams, stained leather and chipped paint.
    cloth = mat in ('sand','canvas','wool','ivory','pink','hide','belt','wood')
    g = (x*37+y*13+x*y*19+w*7+h*11)%43
    if cloth:
        k = 3+(g<6)-(g>36)
        if min(h,w)>1:
            if x==0 or y==0: k=4
            if y==h-1 or x==w-1: k=2
        if w>=4 and h>=4:
            if mat in ('hide','canvas','sand') and (x in (0,w-1) or y==h-1):
                k=4 if (x+y)%3==0 else 1
            if mat in ('wool','ivory','pink') and h>5 and y==h-2: k=4
            if mat=='wood' and x%3==1: k=2
        return art.RAMP[mat][k]
    if mat in ('rust','ox','aqua','soot') and w*h>5 and g<7:
        return art.RAMP['patina' if mat=='rust' and g<2 else mat][1+g%4]
    return original_pixel(mat,x,y,w,h)


class Folk(Model):
    def __init__(self,name):
        w = 11.2 if name in ('clockwork_guard','diver','stoker') else 9.6
        h = 32 if name=='clockwork_guard' else 31.2
        art.SPECS[name]=(64,w,h,list(EXTRA[name]))
        super().__init__(name)
        self.bone('body','root',(0,11,0))
        self.bone('neck','body',(0,21,0))
        self.bone('head','neck',(0,22,0))
        self.hand = {}

    def atlas(self):
        art.pixel = paint
        # The skyline packer needs a little headroom for narrow vertical swatches.
        if sum(w*h for _,w,h in self.tiles)>3800:
            self.n = 128
        try:
            super().atlas()
        finally:
            art.pixel = original_pixel

    def case(self,bone,mat,pos,size,trim=.6):
        """Stepped corners with a flat north face for lenses, tanks and helmets."""
        x,y,z = pos
        w,h,d = size
        self.box(bone,mat,pos,(w-2*trim,h,d))
        self.box(bone,mat,pos,(w,h-2*trim,d-.08))
        self.box(bone,mat,pos,(w-trim,h-trim,d-2*trim))

    def eye(self,x,y,z,r,light='amber',metal='brass',bone='head'):
        for i,(f,mat) in enumerate(((1.32,'coal'),(1.15,metal),(.9,'belt'),(.77,light))):
            self.disc(bone,mat,(x,y,z-.16*i),r*f,.25)
        if light!='deep':
            self.box(bone,light,(x-r*.23,y+r*.26,z-.64),(r*.42,r*.37,.12))

    def disc(self,bone,mat,pos,r,d):
        self.box(bone,mat,pos,(2*r,r*1.26,d))
        self.box(bone,mat,pos,(r*1.26,r*2,d*.97))
        self.box(bone,mat,pos,(r*1.71,r*1.71,d*.94))

    def legs(self,mat,boot,trim,width=2.55):
        for s,side in SIDES:
            x = s*(width/2+.14)
            leg = self.bone('leg_'+side,'root',(x,11,0))
            shin = self.bone('shin_'+side,leg,(x,6,.1))
            self.box(leg,mat,(x,8.65,0),(width-.2,5.1,2.64))
            self.box(leg,'iron',(x,6,0),(width-.06,1.5,2.6))
            self.box(leg,trim,(x,6,-1.34),(width*.69,1.61,.5))
            self.box(shin,mat,(x,4.2,.07),(width-.12,3.36,2.67))
            self.box(shin,trim,(x,3,.05),(width+.04,.86,3))
            self.box(shin,boot,(x,1.43,-.4),(width+.18,2.16,4))
            self.box(shin,'coal',(x,.34,-.4),(width+.21,.68,4.04))
            self.box(shin,trim,(x,1.25,-2.32),(width-.06,1.37,.48))

    def arm(self,side,x,upper,sleeve,glove,w=2.15,reach=1.3):
        sign = 1 if side=='right' else -1
        x *= sign
        a = self.bone('arm_'+side,'body',(x,20,0))
        f = self.bone('fore_'+side,a,(x,16,0))
        h = self.bone('hand_'+side,f,(x,12.45,-reach))
        self.hand[side] = (x,12.45,-reach)
        self.box(a,upper,(x,18.4,0),(w*.8,4.2,w*.9))
        self.box(a,sleeve,(x,20,0),(w+.22,2.2,w+.58))
        self.box(a,'iron',(x,16,0),(w*.77,1.6,w*.78))
        self.box(a,'steel',(x+sign*w*.36,16,0),(.46,.86,.86))
        self.rod(f,upper,(x,16,.04),(x,12.5,-reach),w*.74)
        self.box(f,sleeve,(x,13.77,-reach*.68),(w,1.45,w+.16),(degrees(atan2(reach,3.55)),0,0))
        self.box(h,glove,(x,12.38,-reach),(w,2.14,w+.1))
        self.box(h,glove,(x-sign*w*.41,12.65,-reach-.64),(.79,1.4,1.42))
        return h

    def arms(self,x,*args,**kwargs):
        for _,side in SIDES:
            self.arm(side,x,*args,**kwargs)

    def belt(self,y,width,d,mat='belt',buckle='brass'):
        self.box('body',mat,(0,y,0),(width,1.23,d))
        self.box('body',buckle,(0,y,-d/2),(1.6,1.36,.51))
        self.box('body',mat,(0,y,-d/2-.28),(.73,.56,.17))

    def pocket(self,x,y,z,mat,w=2.1):
        self.box('body',mat,(x,y,z),(w,2.05,.65))
        self.box('body',mat,(x,y+.56,z-.27),(w+.18,.83,.44))
        self.box('body','brass',(x,y+.32,z-.56),(.46,.46,.15))


def tinker():
    m = Folk('tinker')
    b = m.box
    m.legs('patina','belt','brass')
    m.arms(4,'blue','brass','hide',2,1.73)
    b('body','patina',(0,16.25,0),(6.21,10.6,4.86),(8,0,0))
    b('body','hide',(0,13.2,-2.52),(6.12,9.16,.87))
    b('body','hide',(0,18.6,-3),(4.4,3.33,.72))
    for s,_ in SIDES:
        b('body','belt',(2.16*s,20,-2.58),(1,3.74,1.28),(16,0,9*s))
        b('body','brass',(2.07*s,19.45,-3.47),(.66,.66,.25))
        m.pocket(1.45*s,12.45,-3.02,'hide',2.42)
        b('body','steel',(1.8*s,13.98,-3.12),(.43,2.22,.46),(0,0,12*s))
        b('body','copper',(2*s,15,-3.14),(.85,1.15,.74))
    m.belt(16,6.22,6.15)
    b('body','steel',(-.87,14.16,-3.13),(.53,1.98,.61))
    for s in (-1,1):
        b('body','steel',(-.87+s*.45,15,-3.18),(.39,.78,.5))
    # Squat, forward-set kettle head and offset loupe.
    m.case('head','brass',(0,25.17,-1.36),(7.86,7.21,6.28),1.08)
    b('head','band',(0,28.85,-1.4),(5.46,1,4.82))
    b('head','copper',(0,29.65,-1.4),(3.26,.82,3))
    b('head','brass',(0,30.49,-1.4),(1.46,1,1.46))
    b('head','belt',(0,25.66,-1.4),(7.98,1.32,6.31))
    m.eye(-1.49,25.63,-4.74,1.75,'amber','steel')
    m.eye(2.02,25.49,-4.65,.93)
    b('head','steel',(-3.2,23.7,-5.08),(.54,2.6,.55),(0,0,35))
    b('head','belt',(.55,23.36,-4.55),(1.89,.42,.4))
    b('head','brass',(0,22.35,-4.13),(4.93,1.21,1.51))
    for x in (-.52,1.59):
        b('head','belt',(x,23.62,-4.55),(.45,.41,.4))
    key=m.bone('key','body',(0,18,4.32))
    b(key,'iron',(0,18,3.53),(1.39,1.42,3.2))
    for s in (-1,1):
        for dy in (-1.24,1.24):
            b(key,'brass',(s*1.97,18+dy,5),(3.7,.75,.89))
        b(key,'brass',(s*3.67,18,5),(.83,2.47,.9))
    b(key,'copper',(0,18,5),(.95,3.13,1))
    tool=m.bone('hammer','hand_right',(4,12.45,-1.73))
    b(tool,'wood',(4,12.6,-2.63),(.83,1,6.72))
    b(tool,'iron',(4,12.6,-5.48),(1.91,3.77,1.73))
    b(tool,'steel',(4,10.83,-5.48),(2.15,.73,1.95))
    b(tool,'brass',(4,12.6,-6.38),(.87,.98,.29))
    return m


def guard():
    m=Folk('clockwork_guard')
    b=m.box
    m.legs('aqua','iron','brass',2.97)
    m.arms(4.58,'iron','band','aqua',2.46,1.95)
    m.case('body','brass',(0,16.34,0),(7.41,10.92,5.24))
    b('body','aqua',(0,18.77,-2.65),(6.25,5.21,.84))
    b('body','brass',(0,17.1,-3.21),(2.36,2.36,.5),(0,0,45))
    b('body','teal',(0,17.1,-3.56),(1.08,1.08,.36),(0,0,45))
    m.belt(13.1,7.46,5.66)
    b('body','aqua',(0,10.6,-2.78),(3.6,3.8,.72))
    for s,side in SIDES:
        a='arm_'+side
        b(a,'brass',(s*4.77,20.23,0),(3.35,2.73,5.17))
        b(a,'aqua',(s*4.77,19.16,0),(3.55,.86,5.3))
        b(a,'brass',(s*4.82,21.84,0),(2.51,.76,3.98))
        b('body','brass',(s*1.57,18.81,-3.17),(3.82,.63,.62),(0,0,24*s))
        b('body','band',(s*2.84,11.04,0),(1.81,3.05,5.48),(0,0,-10*s))
    m.case('head','brass',(0,24.99,0),(7.07,6.57,6.36))
    b('head','aqua',(0,25.34,-3.18),(7.18,2.4,.48))
    b('head','coal',(0,25.3,-3.5),(6.53,1.43,.46))
    b('head','amber',(0,25.3,-3.78),(5.87,.72,.16))
    b('head','brass',(0,24.76,-3.92),(.68,3.13,.33))
    b('head','band',(0,26.96,-.39),(7.78,1.16,7.57))
    b('head','copper',(0,28.43,0),(3.07,1,5.67))
    for j in range(6):
        b('head','aqua',(0,29.85+.42*sin(j*.7),-3+j*1.21),(1.42,2.93,1.31),(-16,0,0))
    b('head','brass',(0,29.35,-3.12),(1.6,1.6,.78),(0,0,45))
    pole=m.bone('halberd','hand_right',(4.58,12.45,-1.95))
    b(pole,'wood',(5.35,14.2,-2.77),(.85,26.56,.91))
    for y in (1.36,10.89,14.17,23.11,27.73):
        b(pole,'brass',(5.35,y,-2.77),(1.31,1.01,1.38))
    b(pole,'steel',(5.35,29.02,-2.77),(1,3.42,.76))
    b(pole,'steel',(5.35,31.22,-2.77),(.48,1.25,.52))
    for i in range(-3,4):
        a=i*pi/7
        for radius,mat,w in [(1.61,'aqua',1.69),(2.73,'brass',1.32),(3.48,'steel',.82)]:
            b(pole,mat,(5.35+radius*cos(a),25.64+radius*sin(a),-2.77),
              (w,1.48 if mat!='steel' else .79,.64+radius*.09+abs(i)*.014),(0,0,-degrees(a)))
    m.disc(pole,'brass',(5.35,25.64,-3.26),1.16,.44)
    return m


def stoker():
    m=Folk('stoker')
    b=m.box
    m.legs('soot','soot','lead',2.92)
    m.arms(4.63,'soot','lead','belt',2.59,1.77)
    m.case('body','soot',(0,16.28,0),(7.14,10.69,5.91))
    for y in (11.67,18.94,21.17):
        b('body','lead',(0,y,0),(7.41,.75,6.15))
    b('body','copper',(0,15.39,-3.02),(6.72,5.88,1.16))
    b('body','coal',(0,15.39,-3.66),(6.14,5.31,.43))
    for i,h in enumerate((2.5,3.7,3,4.42,3.9,2.8)):
        x=i*.87-2.18
        b('body','fire',(x,13.1+h/2,-3.97),(.86,h,.38))
        b('body','amber',(x,13.85,-4.19),(.82,1.5,.23))
    for x in (-2.8,-1.4,0,1.4,2.8):
        b('body','soot',(x,15.38,-4.38),(.44,4.92,.56))
    m.case('head','soot',(0,24.61,-.62),(6.2,6.08,5.35))
    b('head','coal',(0,25,-3.32),(5.79,2.55,.61))
    for s,side in SIDES:
        b('head','fire',(s*1.38,25,-3.69),(2.1,.68,.42),(0,0,-17*s))
        b('head','lead',(s*1.39,25.91,-3.78),(3.05,.79,1),(0,0,-17*s))
        b('hand_'+side,'belt',(4.63*s,12.49,-1.76),(2.87,2.85,3.12))
        b('hand_'+side,'copper',(4.63*s,13.72,-1.72),(2.96,.66,3.31))
    b('head','grill',(0,23.08,-3.48),(4.7,2.18,.87))
    b('head','iron',(0,27.5,-.9),(6.85,.91,6.05))
    b('head','soot',(0,27.93,-1.1),(6.34,.36,5.95))
    b('body','soot',(-4.58,25.46,.83),(1.98,9.98,2.11))
    for y in (22.35,27.89,30.17):
        b('body','copper' if y<27 else 'lead',(-4.58,y,.83),(2.62,1.05,2.68))
    b('body','fire',(-4.58,30.71,.83),(1.68,.15,1.78))
    bucket=m.bone('bucket','body',(0,17,3))
    m.case(bucket,'iron',(0,18.06,4.14),(7.88,7.55,4.22))
    for y in (15.34,21.6):
        b(bucket,'lead',(0,y,4.14),(8.22,.99,4.64))
    for i in range(7):
        b(bucket,'soot' if i%3==0 else 'fire',((i-3)*1.08,22.03+i%2*.59,4.16),
          (1.76,1.84,2.1),(0,0,19*i))
    b('body','wood',(-3.17,10.85,-2.37),(.57,7.86,.6),(0,0,9))
    b('body','steel',(-3.71,7.02,-2.37),(2.11,2.51,.68),(0,0,9))
    b('body','lead',(-3.98,5.53,-2.37),(1.33,.78,.67))
    coal=m.bone('coal','hand_right',(4.63,12.6,-3.4))
    b(coal,'soot',(4.63,12.6,-3.65),(1.95,1.95,1.95),(0,0,26))
    b(coal,'fire',(4.63,12.6,-4.61),(1.51,.44,.32),(0,0,26))
    return m


def diver():
    m=Folk('diver')
    b=m.box
    m.legs('canvas','lead','iron',3.04)
    m.arms(4.4,'canvas','patina','lead',2.64,1.71)
    m.case('body','canvas',(0,15.66,0),(6.97,9.95,5.23))
    m.case('body','copper',(0,18.29,0),(7.82,5.54,6.06))
    m.belt(12.55,7.08,5.48,'belt','lead')
    for s,side in SIDES:
        b('body','patina',(s*2.7,16.97,-3.04),(1.1,4.05,.53))
        b('shin_'+side,'lead',(s*1.66,2.26,-.32),(3.26,3.12,4.68))
        b('leg_'+side,'patina',(s*1.7,8.44,-1.37),(1.77,2.04,.4),(0,0,12*s))
        h='hand_'+side
        m.bone('jaw_'+side,h,(s*3.98,12.53,-2.53))
        for finger in (-1,1):
            part=h if finger==1 else 'jaw_'+side
            b(part,'brass',(s*(4.4+finger*.96),11.09,-2.34),(.74,2.06,1.56))
            b(part,'lead',(s*(4.4+finger*.76),9.94,-2.58),(1.08,.58,1.31))
    b('body','brass',(0,18.23,-3.36),(2.74,2.86,.68),north='dial')
    b('body','patina',(0,20.9,0),(8.94,1.32,7.47))
    m.case('head','brass',(0,25.9,0),(9.72,9.76,8.62),1.44)
    b('head','copper',(0,30.61,0),(4.86,.89,4.86))
    for s,_ in SIDES:
        b('head','patina',(4.79*s,25.98,0),(.92,4.7,4.66))
        b('head','copper',(5.35*s,25.98,0),(.36,3.26,3.26))
    for z,r,mat in [(-4.26,4.02,'copper'),(-4.63,3.64,'brass'),(-4.95,3.09,'coal'),
                    (-5.15,2.65,'deep')]:
        m.disc('head',mat,(0,26,z),r,.46)
    for x in (-1.85,-.61,.61,1.85):
        b('head','iron',(x,26,-5.48),(.43,5.99-.59*abs(x),.46))
    b('head','patina',(0,25.86,-5.58),(6.36,.57,.51))
    for a in range(0,360,45):
        b('head','steel',(3.46*sin(radians(a)),26+3.46*cos(radians(a)),-5),(.48,.48,.48))
    pts=[(2.8,24,3.53),(4.49,20.07,5.42),(5.48,15.12,5.85),(4.64,9.32,5.37)]
    parent='body'
    for j,(p,q) in enumerate(zip(pts,pts[1:])):
        parent=m.bone('hose'+str(j),parent,p)
        m.rod(parent,'belt',p,q,1.17)
        b(parent,'copper',p,(1.56,1.03,1.57))
    b(parent,'patina',pts[-1],(1.5,1.14,1.5))
    b(parent,'coal',(4.64,8.7,5.37),(.87,.21,.87))
    return m


def trader():
    m=Folk('sky_trader')
    b=m.box
    m.legs('sky','hide','wood')
    m.arms(3.96,'wool','sky','wood',2.04,1.88)
    b('body','ivory',(0,16.35,0),(6.09,10.97,4.49))
    b('body','sky',(0,12.68,.05),(6.52,5.52,4.88))
    m.belt(14.14,6.76,5.32,'hide')
    for s,side in SIDES:
        b('body','hide',(2.06*s,18.09,-2.44),(.9,7,.88),(0,0,6*s))
        b('body','brass',(2.06*s,17.79,-2.88),(.98,1.1,.37))
        m.pocket(1.78*s,12.05,-2.55,'sand')
    b('body','pink',(0,20.91,-.1),(6.73,1.92,5.48))
    b('body','pink',(-.65,18.76,-2.88),(1.42,4.13,.68),(0,0,18))
    m.case('head','wood',(0,24.76,-.36),(6.97,6.66,5.68))
    b('head','sky',(0,25,-3.13),(6.99,1.25,.62))
    for s,_ in SIDES:
        m.eye(s*1.69,25,-3.46,1.27,'chill','brass')
        b('head','pink',(s*2.36,23.17,-3.27),(1.02,.44,.43))
        b('head','belt',(s*.8,23.02,-3.26),(.41,.46,.29))
    b('head','belt',(0,22.71,-3.25),(1.24,.39,.28))
    m.case('head','sand',(0,27.47,-.36),(12.37,.84,8.92),.34)
    b('head','wood',(0,27.95,-.36),(10.8,.58,8.46))
    m.case('head','wool',(0,29.31,-.36),(7.63,3.46,6.51))
    b('head','pink',(0,28.69,-.36),(7.81,1.04,6.62))
    b('head','brass',(-2.51,28.84,-3.82),(1.16,1.16,.55),(0,0,45))
    pack=m.bone('pack','body',(0,18.2,2.19))
    m.case(pack,'hide',(0,17.93,4.08),(8.24,12.79,4.37))
    for s,side in SIDES:
        b(pack,'belt',(s*2.38,18.04,6.3),(.8,11.6,.63))
        b(pack,'ivory',(s*5.12,18.59,4.18),(2.11,7.23,2.49))
        for y in (16.8,20.35):
            b(pack,'sky',(s*5.12,y,4.18),(2.28,.78,2.63))
        hub=(s*5.26,23.47,3.05)
        prop=m.bone('fan_'+side,pack,hub)
        b(prop,'wood',hub,(3.87,.63,.45),(0,0,34*s))
        b(prop,'brass',(hub[0],hub[1],2.72),(.93,.93,.57))
    for i in range(9):
        x=(i-4)*1.35
        b(pack,'pink' if i%2==0 else 'ivory',(x,24.95-abs(x)*.25,4.32),
          (1.35,3.47,4.01))
    lamp=m.bone('lantern',pack,(-5.24,15.21,3.53))
    b(lamp,'belt',(-5.63,14.45,3.29),(.49,2.25,.52))
    b(lamp,'amber',(-5.63,12.11,3.29),(1.56,2.49,1.65))
    for y in (10.89,13.42):
        b(lamp,'brass',(-5.63,y,3.29),(2.06,.72,2.04))
    return m


def monk():
    m=Folk('wind_monk')
    b=m.box
    m.legs('wood','hide','wool',2.22)
    m.arms(3.63,'wood','ivory','wood',1.89,1.8)
    b('body','wool',(0,16.29,0),(5.81,11.42,4.85))
    for s,side in SIDES:
        b('body','ivory',(s*1.08,18.14,-2.5+s*.09),(1.87,6.35,.72),(0,0,28*s))
        b('fore_'+side,'wool',(s*3.63,14.36,-.88),(2.57,3.54,2.82),(23,0,0))
        b('fore_'+side,'sky',(s*3.63,13.08,-1.58),(2.65,.58,2.91),(23,0,0))
        hem=m.bone('hem_'+side,'body',(s*1.55,13.09,0))
        b(hem,'ivory',(s*1.78,9.37,0),(3.37,7.59,5.89),(0,0,-4*s))
        b(hem,'wool',(s*1.99,6.02,0),(3.57,2.26,6.09))
        b(hem,'sky',(s*1.99,5.48,0),(3.61,.59,6.22))
        b(hem,'sky',(s*.57,9.47,-2.99),(.43,6.58,.36),(0,0,-4*s))
    m.belt(14.13,6.65,5.49,'sky','wood')
    b('body','sky',(0,12.3,-3.18),(1.41,3.08,.55))
    b('body','brass',(0,11.11,-3.5),(.84,.84,.31),(0,0,45))
    m.case('head','ivory',(0,25.72,0),(7.55,8.76,6.43),1)
    b('head','wool',(0,30.37,.4),(4.43,1.43,4.91))
    m.case('head','coal',(0,25.4,-3.11),(5.66,5.93,1.53))
    for s,_ in SIDES:
        b('head','chill',(s*1.4,25.71,-3.94),(1.83,.48,.28),(0,0,-13*s))
        b('head','wool',(s*2.99,25.09,-3.37),(1.19,5.93,2),(0,0,-7*s))
        b('head','ivory',(s*1.63,28.19,-3.62+.04*s),(3.8,1.54,2),(0,0,-21*s))
    b('head','sky',(0,22.47,-.35),(7.47,2.37,7.51))
    b('head','ivory',(0,22.02,-.85),(7.59,1.18,7.28))
    staff=m.bone('staff','hand_right',(3.63,12.45,-1.8))
    b(staff,'wood',(4.48,13.82,-2.64),(.83,26.36,.82))
    for y in (1,11.05,13.88,24.11,26.41):
        b(staff,'brass',(4.48,y,-2.64),(1.13,.93,1.12))
    hub=(5.14,28.2,-3.95)
    m.rod(staff,'wood',(4.48,26.4,-2.64),hub,.77)
    vane=m.bone('vane',staff,hub)
    for i in range(4):
        a=i*pi/2+.39
        b(vane,'sky' if i%2 else 'ivory',(hub[0]+1.52*cos(a),hub[1]+1.52*sin(a),hub[2]),
          (2.22,1.21,.45),(0,0,-degrees(a)-14))
    m.disc(vane,'brass',(5.14,28.2,-4.26),.78,.53)
    return m


def scavenger():
    m=Folk('scavenger')
    b=m.box
    m.legs('belt','hide','rust',2.49)
    m.arm('left',4.03,'canvas','hide','belt')
    m.arm('right',4.03,'steel','patina','brass',2.29,1.56)
    b('body','rust',(0,15.87,0),(6.27,10.66,4.91),(8,0,0))
    m.belt(12.3,6.16,5.46)
    m.pocket(-1.71,11.86,-2.71,'hide')
    b('body','canvas',(0,18.1,0),(7.2,7.54,5.82))
    b('body','sand',(0,20.03,-.28),(10.85,3.09,6.26))
    for i,length in enumerate((1.32,2.72,1.93,3.44,2.46,1.27,2.13)):
        b('body','canvas' if i%2 else 'sand',(i-3,14.41-length/2,-2.6),(1.02,length,1.1))
    b('body','hide',(-1.86,16.72,-3),(2.19,2.5,.41),(0,0,13))
    b('body','aqua',(1.81,19.47,-3.47),(2.5,1.75,.51),(0,0,-8))
    b('body','belt',(0,17.38,-3.71),(.95,10.6,.38),(0,0,-37))
    b('body','brass',(1.69,15.06,-4),(1.39,1.36,.32),(0,0,-37))
    m.case('head','hide',(0,25.57,-1.2),(8.32,9.09,7.54),1.03)
    b('head','sand',(0,29.76,-1.3),(6.19,1.63,6.71))
    b('head','canvas',(-1.24,30.58,-.86),(2.69,.87,4.17))
    b('head','canvas',(0,28.65,-4.81),(7.7,1.78,1.5),(0,0,-6))
    b('head','belt',(0,25.25,-4.77),(6.51,5.89,1.27))
    m.eye(-1.62,26.29,-5.53,1.44,'amber','rust')
    m.eye(1.82,26.07,-5.53,1.06,'glare','steel')
    b('head','iron',(0,23.61,-5.63),(2.89,2.55,1.66),north='grill')
    for s in (-1,1):
        b('head','patina',(s*1.91,23.47,-5.62),(1.14,1.63,1.24),(0,0,20*s))
    sack=m.bone('sack','body',(-2.94,21,1.6))
    m.case(sack,'hide',(-2.57,18.6,3.28),(7.62,10.74,5.58),1.32)
    b(sack,'belt',(-2.53,23.5,3.36),(5.13,1.72,4.76))
    b(sack,'sand',(-2.53,24.62,3.36),(6.62,1,4.99))
    b(sack,'wood',(-4.95,25.82,3.14),(1.03,4.74,1.12),(0,0,-19))
    m.cog(sack,(-4.24,25.11,1.95),2.36,.8,7,mat='rust',hub='iron')
    b(sack,'patina',(-1.36,25.97,3.28),(1.47,3.81,1.44),(0,0,15))
    m.cog('fore_right',(4.03,14.04,-2.25),1.31,.62,6,mat='brass',hub='patina')
    return m


def welder():
    m=Folk('welder')
    b=m.box
    m.legs('iron','belt','rust',2.25)
    m.arms(3.85,'rust','lead','hide',1.92,1.42)
    b('body','iron',(0,16.36,0),(4.68,10.77,3.54))
    for y in (16.36,18.28,20.19):
        b('body','rust',(0,y,0),(5.78,.95,4.17))
    b('body','belt',(0,13.45,-2.4),(5.39,10.48,.79))
    b('body','hide',(0,18.13,-2.38),(4.53,4.7,1.08))
    b('body','soot',(-1.15,10.25,-2.83),(2.57,2.3,.31))
    b('body','soot',(.77,9.48,-2.83),(1.81,1.33,.34))
    m.belt(13.54,5.66,5.92,'hide','steel')
    m.pocket(.85,16.61,-3.02,'belt',2.32)
    for s,side in SIDES:
        b('body','hide',(s*1.87,20,-2.36),(.83,3.28,1.24),(14,0,11*s))
        x=s*3.19
        m.case('body','red' if s>0 else 'patina',(x,17.46,3.31),(3.16,13.84,3.39))
        for y in (12.49,21.89,24.1):
            b('body','lead',(x,y,3.31),(3.28,.76,3.45))
        b('body','brass',(x,24.93,3.31),(1.31,1.62,1.25))
        b('body','red',(x,25.77,3.31),(2.47,.56,2.44))
    m.rod('body','belt',(-3.19,24.95,3.31),(3.19,24.95,3.31),.61)
    m.case('head','rust',(0,25.69,-.3),(6.48,8.12,6.18))
    b('head','soot',(0,29.86,0),(5.9,1.49,5.68))
    b('head','lead',(0,30.72,0),(4.62,.71,4.28))
    visor=m.bone('visor','head',(0,27.37,-.53))
    for s,_ in SIDES:
        b(visor,'lead',(s*3.36,27.37,-1.81),(.7,1.46,4.68))
        b(visor,'brass',(s*3.72,27.37,-.53),(.66,.83,.92))
    m.case(visor,'soot',(0,25.7,-3.75),(7.72,7.7,1.26),.55)
    b(visor,'lead',(0,26.63,-4.36),(6.36,2.6,.53))
    b(visor,'coal',(0,26.63,-4.71),(5.81,1.81,.43))
    b(visor,'glare',(0,26.63,-4.98),(5.37,.54,.22))
    for x in (-1.4,0,1.4):
        b(visor,'coal',(x,23.47,-4.54),(.55,1.46,.41))
    t=m.bone('torch','hand_right',(3.85,12.45,-1.42))
    b(t,'brass',(3.85,12.48,-2.57),(1.16,1.23,5.41))
    b(t,'red',(3.85,13.27,-3.52),(1.39,.83,.89))
    m.rod(t,'copper',(3.85,12.48,-4.62),(4.65,13.48,-5.58),.82)
    flame=m.bone('flame',t,(4.65,13.48,-5.58))
    b(flame,'arc',(4.98,13.91,-5.98),(.94,1.52,1.02),(31,0,32))
    b(flame,'arc',(5.43,14.56,-6.49),(.51,1.14,.53),(31,0,32))
    # Anchor the fuel line outside the elbow. The last span follows the nozzle.
    for p,q in [((3.19,24.95,3.31),(5.46,22.96,3.31)),
                ((5.46,22.96,3.31),(5.78,13,2.47)),((5.78,13,2.47),(5.45,9.21,1.45))]:
        m.rod('body','belt',p,q,.6)
    m.anchor=(5.45,9.21,1.45)
    m.bone('fuel_line','body',m.anchor)
    b('fuel_line','belt',(5.45,9.71,1.45),(.56,1,.56))
    return m


def rotation(m,bone,*keys):
    m.track(bone,'rotation',(0,Z),*keys,(m.current['animation_length'],Z))


def pitch(m,bone,*keys):
    m.turn(bone,0,(0,0),*keys,(m.current['animation_length'],0))


def loop(m,walking):
    name=m.name
    t=1 if walking else 2
    m.clip('walk' if walking else 'idle',t)
    heavy=name in ('diver','stoker','clockwork_guard')
    bob=.13 if name=='wind_monk' else .28 if heavy else .38
    if walking:
        m.move('body',(0,Z),(.25,(0,bob,0)),(.5,Z),(.75,(0,bob,0)),(1,Z))
        m.gait('body',1,4 if heavy else 6)
        for s,side in SIDES:
            m.gait('leg_'+side,0,s*(19 if heavy else 26))
            m.turn('shin_'+side,0,(0,0),(.25,19 if s>0 else 0),(.5,0),(.75,19 if s<0 else 0),(1,0))
            tool=side=='right' and name in ('wind_monk','clockwork_guard','welder')
            m.gait('arm_'+side,0,-s*(4 if tool else 14 if heavy else 19))
            if not tool:
                m.turn('fore_'+side,0,(0,-4),(.25,-12),(.5,-4),(.75,-1),(1,-4))
    else:
        m.pulse('body',(0,bob*.77,-.06))
        m.turn('neck',0,(0,0),(.62,2.6),(1.28,-1.6),(2,0))
        for s,side in SIDES:
            m.turn('arm_'+side,2,(0,0),(1,-s*3),(2,0))
    if name=='tinker':
        m.spin('key',2,180)
        m.turn('hammer',1,(0,-26),(t*.5,-32),(t,-26))
    if name=='sky_trader':
        for s,side in SIDES:
            m.spin('fan_'+side,2,s*360)
        m.turn('lantern',2,(0,0),(t*.25,-9),(t*.75,10),(t,0))
        m.pulse('pack',(0,-bob*.5,.16))
    if name=='stoker':
        m.turn('bucket',0,(0,0),(t*.5,-5),(t,0))
    if name=='wind_monk':
        m.spin('vane',2,360)
        for s,side in SIDES:
            m.turn('hem_'+side,0,(0,0),(t*.25,7+s*5),(t*.5,3),
                   (t*.75,7-s*5),(t,0))
    if name=='diver':
        for i in range(3):
            m.track('hose'+str(i),'rotation',*[(t*j/12,(5*sin(pi*j/6-i*.65),0,
                    (8 if walking else 4)*cos(pi*j/6-i*.7))) for j in range(13)])
    if name=='scavenger':
        m.turn('sack',2,(0,0),(t*.33,-6),(t*.8,3),(t,0))
    if name=='welder':
        m.track('flame','scale',*[(t*j/8,(1,1+.26*sin(1.5*pi*j),1)) for j in range(9)])


def attack(m):
    m.clip('attack',.5)
    if m.name in ('tinker','sky_trader'):
        m.move('body',(0,Z),(.1,(0,-.28,0)),(.2,(0,.86,1.12)),(.36,(0,0,.64)),(.5,Z))
        pitch(m,'neck',(.2,-20),(.33,9))
        for s,side in SIDES:
            rotation(m,'arm_'+side,(.2,(-43,0,-35*s)),(.34,(-23,0,-18*s)))
        return
    rotation(m,'body',(.09,(-6,-14,0)),(.2,(10,17,0)),(.32,(6,8,0)))
    m.move('body',(0,Z),(.09,(0,.32,.43)),(.2,(0,-.45,-1.39)),(.5,Z))
    pitch(m,'arm_left',(.1,-22),(.2,24))
    if m.name in ('wind_monk','clockwork_guard'):
        pitch(m,'arm_right',(.08,13),(.2,-61),(.31,-54))
        weapon='staff' if m.name=='wind_monk' else 'halberd'
        rotation(m,weapon,(.08,(9,0,-7)),(.2,(141,0,8)),(.32,(118,0,5)))
    elif m.name=='welder':
        rotation(m,'arm_right',(.09,(16,-10,0)),(.2,(-41,6,0)),(.3,(-32,10,0)))
    else:
        rotation(m,'arm_right',(.09,(-129,-13,0)),(.2,(-68,5,0)),(.32,(-49,0,0)))


def exchange(m):
    # A small gear sample is only visible while carried. It follows the palm.
    x,y,z=m.hand['left']
    part=m.bone('sample','hand_left',(x,y,z))
    m.cog(part,(x,y,z),1.35,.5,7,mat='brass' if m.name=='tinker' else 'copper',hub='patina')
    for base in ('idle','walk','attack'):
        m.current=m.clips[base]
        m.track(part,'scale',(0,DUST),(m.current['animation_length'],DUST))
    if m.name=='scavenger':
        m.clip('barter',1.5)
        rotation(m,'neck',(.27,(14,0,0)),(.68,(4,-12,7)),(.94,(0,-14,0)),(1.14,(-5,-32,0)))
        rotation(m,'arm_left',(.2,(-43,-26,0)),(.45,(-49,-25,0)),(.69,(-99,-17,0)),
                 (.85,(-99,-17,0)),(.97,(-30,0,80)),(1.09,(46,0,137)),
                 (1.19,(36,0,152)),(1.28,(46,0,130)),(1.36,(33,0,137)),(1.44,(-14,0,71)))
        m.move('arm_left',(0,Z),(.45,Z),(.69,(0,.8,-1.47)),(.85,(0,.8,-1.47)),(.98,Z),(1.5,Z))
        rotation(m,'fore_left',(.22,(-37,0,0)),(.43,(-32,0,0)),(.7,(-8,0,0)),(.87,(-8,0,0)),
                 (.99,(0,0,18)),(1.09,(0,0,76)),(1.19,(0,0,52)),(1.28,(0,0,83)),(1.38,(0,0,52)))
        # Keep the throwing hand extended at release. The action controller
        # transitions back to the base animation after the item spawns.
        m.track('arm_right','rotation',(0,Z),(.22,(-41,26,0)),(.46,(-43,25,0)),(.81,(-20,0,0)),
                (1.06,(-11,7,0)),(1.33,(12,0,0)),(1.5,(-62,14,0)))
        m.turn('fore_right',0,(0,0),(.2,-32),(.44,-38),(.8,0),(1.29,-14),(1.5,-22))
        m.turn('sack',2,(0,0),(.91,0),(1.08,-14),(1.2,8),(1.34,-9),(1.5,0))
        rotation(m,part,(.16,(26,0,0)),(.48,(70,0,190)),(.81,(104,0,243)),(.96,(96,0,258)))
        show(m,part,.14,.87)
        return
    m.clip('trade',.6)
    pitch(m,'neck',(.13,-7),(.25,19),(.41,4),(.49,9))
    pitch(m,'body',(.17,4),(.29,14 if m.name=='sky_trader' else 5),(.42,6))
    rotation(m,'arm_left',(.12,(-31,-14,0)),(.26,(-78,-18,0)),(.43,(-74,-14,0)))
    pitch(m,'fore_left',(.14,-36),(.28,-20),(.43,-15))
    pitch(m,'arm_right',(.29,17))
    pitch(m,part,(.12,36),(.25,82),(.43,75))
    show(m,part,.11,.42)
    if m.name=='tinker':
        m.clip('repair',.8)
        pitch(m,'neck',(.16,19),(.64,16))
        rotation(m,'arm_left',(.13,(-37,-26,0)),(.67,(-37,-26,0)))
        pitch(m,'fore_left',(.13,-33),(.67,-33))
        m.move('arm_left',(0,Z),(.13,(0,0,-1.66)),(.67,(0,0,-1.66)),(.8,Z))
        rotation(m,'arm_right',(.13,(-54,26,0)),(.26,(-49,24,0)),(.31,(-52,26,0)),
                 (.44,(-55,26,0)),(.56,(-49,24,0)),(.64,(-52,26,0)))
        pitch(m,'fore_right',(.13,-36),(.26,-14),(.44,-36),(.56,-14),(.65,-21))
        m.turn('hammer',1,(0,-26),(.12,0),(.65,0),(.8,-26))
        m.move('hammer',(0,Z),(.13,(-1.12,.1,1.35)),(.65,(-1.12,.1,1.35)),(.8,Z))
        show(m,part,.1,.65)


def show(m,part,start,end):
    t=m.current['animation_length']
    m.track(part,'scale',(0,DUST),(start,ONE),(end,ONE),(end+.08,DUST),(t,DUST))
    m.move(part,(0,Z),(start,(0,0,-1.65)),(end,(0,0,-1.65)),(end+.08,Z),(t,Z))


def special(m):
    if m.name in ('scavenger','sky_trader','tinker'):
        exchange(m)
    elif m.name=='stoker':
        m.clip('throw',.5)
        rotation(m,'body',(.13,(-9,-18,0)),(.25,(8,15,0)),(.38,(12,16,0)))
        rotation(m,'arm_right',(.1,(-146,-13,-12)),(.17,(-185,-8,-11)),(.25,(-96,0,0)),(.37,(-37,0,0)))
        pitch(m,'fore_right',(.14,-47),(.25,0),(.36,-12))
        pitch(m,'arm_left',(.13,-43),(.25,21))
        m.track('coal','scale',(0,ONE),(.24,ONE),(.25,DUST),(.46,DUST),(.5,ONE))
    elif m.name=='diver':
        m.clip('grab',.6)
        m.move('body',(0,Z),(.1,(0,.26,0)),(.2,(0,.08,-1.31)),(.44,(0,-1.27,-.41)),(.6,Z))
        for s,side in SIDES:
            rotation(m,'arm_'+side,(.09,(-66,-s*8,0)),(.2,(-83,s*13,0)),(.43,(-28,s*16,0)))
            m.turn('jaw_'+side,2,(0,0),(.1,32*s),(.2,-32*s),(.46,-32*s),(.6,0))
    elif m.name=='wind_monk':
        m.clip('gust',.7)
        m.move('body',(0,Z),(.26,(0,.25,.84)),(.4,(0,-.53,-1.7)),(.7,Z))
        rotation(m,'body',(.26,(-7,-21,0)),(.4,(11,16,0)),(.53,(7,13,0)))
        pitch(m,'arm_right',(.25,32),(.4,-74),(.53,-62))
        pitch(m,'staff',(.25,-52),(.4,127),(.53,112))
        pitch(m,'arm_left',(.25,-61),(.4,28))
        m.spin('vane',2,720)
        for _,side in SIDES:
            pitch(m,'hem_'+side,(.26,-9),(.4,26),(.55,11))
    elif m.name=='welder':
        m.clip('weld',.6)
        pitch(m,'visor',(.06,-18),(.13,6),(.53,6))
        rotation(m,'arm_right',(.14,(-33,-19,0)),(.32,(-36,13,0)),(.49,(-34,39,0)))
        pitch(m,'arm_left',(.24,-31),(.48,-24))
        m.track('flame','scale',(0,ONE),(.14,(1.4,1.8,1.4)),(.31,(1.3,2.2,1.3)),(.5,(1.5,1.8,1.5)),(.6,ONE))
        pitch(m,'neck',(.13,8),(.5,7))
        fuel_line(m)


def fuel_line(m):
    # Follow the rear coupling of the torch through the two arm pivots.
    for clip in m.clips.values():
        m.current=clip
        times={0,clip['animation_length']}
        tracks={}
        for bone in ('arm_right','fore_right'):
            keys=clip['bones'].get(bone,{}).get('rotation',{'0':Z})
            tracks[bone]=sorted((float(t),v) for t,v in keys.items())
            times.update(map(float,keys))
        times.update(round(j*clip['animation_length']/24,4) for j in range(25))
        angles,scales=[],[]
        for t in sorted(times):
            tip=(3.85,12.48,.07)
            for bone in ('fore_right','arm_right'):
                tip=rotate(tip,m.bones[bone]['pivot'],render.sample(tracks[bone],t))
            x,y,z=render.sub(tip,m.anchor)
            angles.append((t,(-degrees(atan2(z,hypot(x,y))),0,degrees(atan2(x,y)))))
            scales.append((t,(1,hypot(x,y,z),1)))
        m.track('fuel_line','rotation',*angles)
        m.track('fuel_line','scale',*scales)


def validate(m):
    name=m.name
    geo=json.loads((ROOT/f'geo/entity/{name}.geo.json').read_text())
    assert geo['format_version']=='1.12.0'
    item=geo['minecraft:geometry'][0]
    d=item['description']
    assert d['identifier']=='geometry.'+name and d['texture_width']==d['texture_height']==m.n
    bones={b['name']:b for b in item['bones']}
    assert 'head' in bones and len(bones)==len(item['bones'])
    assert all(b.get('parent','root') in bones for b in bones.values())
    clips=json.loads((ROOT/f'animations/entity/{name}.animation.json').read_text())['animations']
    assert set(clips)=={'idle','walk','attack',*EXTRA[name]}
    for k,c in clips.items():
        assert c['bones'].keys()<=bones.keys()
        assert c['loop']==(k in ('idle','walk'))
        assert 'rotation' not in c['bones'].get('head',{})
        assert c['animation_length']==dict(idle=2,walk=1,attack=.5,**EXTRA[name])[k]
        for tracks in c['bones'].values():
            for keys in tracks.values():
                times=list(map(float,keys))
                assert times==sorted(times) and times[0]==0 and times[-1]==c['animation_length']
    verts=[]
    for bone in bones.values():
        for c in bone.get('cubes',[]):
            for uv in c['uv'].values():
                assert all(0<=a<a+l<=m.n for a,l in zip(uv['uv'],uv['uv_size']))
            for corner in product((0,1),repeat=3):
                v=[o+a*l for o,a,l in zip(c['origin'],corner,c['size'])]
                verts.append(rotate(v,c['pivot'],c['rotation']) if 'rotation' in c else v)
    x,y,z=zip(*verts)
    print(name, len(bones),'bones',len(verts)//8,'boxes',m.n,'px', 'bounds',
          [(round(min(a),2),round(max(a),2)) for a in (x,y,z)],flush=True)
    assert abs(min(y))<.001 and max(y)<=m.height+.01
    colors=render.texture('entity/'+name)
    mask=render.texture('entity/'+name+'_glowmask')
    for sheet in (colors,mask):
        assert len(sheet)==m.n and all(len(r)==m.n for r in sheet)
    lit=0
    for row,glow in zip(colors,mask):
        for col,px in zip(row,glow):
            if px[3]:
                assert col==px and px[3]==255
                lit+=1
    assert 0<lit<m.n*m.n/5


def preview():
    w,h=8*230,514
    canvas=render.Canvas(w,h)
    canvas.rgb=[bytes.fromhex('262b32')]*(w*h)
    for i,name in enumerate(EXTRA):
        parts=list(render.pose(name,render.camera(0,5),0,'idle',None))
        x0,y0,x1,y1=render.bounds(parts)
        canvas.draw(parts,14.5,(i*230+115-(x0+x1)*7.25,488,0))
    png(PREVIEW,[[p.hex() for p in canvas.rgb[j:j+w]] for j in range(0,w*h,w)])


def main():
    for build in (tinker,guard,stoker,diver,trader,monk,scavenger,welder):
        m=build()
        loop(m,False)
        loop(m,True)
        attack(m)
        special(m)
        m.save()
        validate(m)
    preview()


if __name__=='__main__':
    main()
