"""Rebuild only the Overpressure art: python -B tools/overpressure_art.py"""
from math import atan2, cos, degrees, hypot, pi, radians, sin
from clockwork_art import Model, ROOT, SIDES, Z, png
from steam_art import ART, texel

NAME = 'overpressure'
SPECS = {NAME: (128, 48, 54, ['jet', 'blast', 'bleed', 'strain'])}
TEXTURES = ROOT / 'textures'

# Materials for the manometer: blued enamel, oxidised bezels, glass, graduations.
DIAL = dict(zip(' .:-=+aABCXWgRr!*',
    ('12151c 1d2630 263743 394d56 5e8185 92bdb9 4f281e 9d4b30 e08948 '
     'ffbc76 9ea898 ffeac1 37a595 941e1f f94725 ff933f ffe297').split()))


def manometer():
    face = []
    for y in range(-16,17):
        row = []
        for x in range(-16,17):
            r = hypot(x,y)
            angle = degrees(atan2(x,-y))
            char = '.' if y >= 0 else ':'
            if r>16.4:
                char = ' ' if abs(x)+abs(y)<27 else '-'
            elif r>15.3:
                char = 'B' if x+y<0 else 'a'
            elif r>14.4:
                char = 'A' if x+y<0 else 'B'
            elif r>13.55:
                char = '!' if (abs(angle)+6)%45>12 else 'a'
            elif r>12.5:
                char = ' '
            elif abs(angle)<122 and r>=10.8:
                char = 'r' if angle>50 else 'g' if angle<-34 else 'X'
            tick = round(angle/15)
            if 8.45+(abs(tick)%2)*1.52<r<12.4 and abs(tick)<=8 and abs(angle-15*tick)<3.1:
                char = 'R' if angle>50 else 'W'
            if 9<r<12 and y>7 and abs(x)<6:
                char = '-' if abs(x)%2 else '='
            if (x+6)**2+(y+6)**2<6 and r<9:
                char='-'
            row.append(char)
        face.append(row)
    # A star fracture through the bezel, with two branches and bright broken edges.
    for x,y in [(4,7),(5,8),(6,8),(7,9),(7,10),(8,11),(9,12),(10,13),(11,13),
                (7,11),(6,12),(5,12),(5,13),(4,14),(5,14),(6,15),(7,16),(7,17),
                (21,28),(22,27),(23,26),(24,26),(25,25),(26,24),(27,24),(28,23)]:
        face[y][x]=' '
        if (x+y)%3:
            face[y-1][x]='+'
    return face


FACE = manometer()
SHEETS = {
    'glass': FACE,
    'needle': ['!*!','!*!','!*!','!*!','!*!','!*!','!*!','!!!'],
    'molten': ['r!!!rrr!rrrrr!rrr','!!!rrr!!r!!r!!!rr','rr!!!r!!!!!!!r!!r',
               'r!!!*!**!!!*!!!rr','!!*!!****!**!*!!!','!*!!***!******!!!',
               '!****!******!*!!!','!!*!!!!*!!!!*!!rr','rrr!!rr!!rrrrrrrr'],
    'leak': ['ar!!!rraa','rr**!!!rr','aarrrrraa'],
    'port': ['..:==:..','.:++++:.',':+WWWW+:','=+W**W+=','=+W**W+=',':+WWWW+:','.:++++:.','..:==:..']
}


class Vessel(Model):
    def __init__(self):
        self.name = NAME
        self.n, self.width, self.height, self.extra = SPECS[NAME]
        self.bones, self.clips, self.tiles = {}, {}, {}
        self.bone('root',None,Z)

    def atlas(self):
        # Group repeated faces into cuts of the same material. Reserve full resolution
        # for the cracked gauge and the incandescent parts, independent of cut size.
        sheets = {**ART, **SHEETS}
        def span(v):
            return v if v<=4 else 6 if v<=6 else 8 if v<=8 else 12 if v<=12 else 16

        tiles = {}
        for (mat,w,h),face in self.tiles.items():
            if mat in sheets:
                w,h = len(sheets[mat][0]),len(sheets[mat])
            else:
                w,h = span(w),span(h)
            tiles.setdefault((mat,w,h),[]).append(face)
        n=self.n
        heights=[0]*n
        base=[[None]*n for _ in range(n)]
        mask=[[None]*n for _ in range(n)]
        for (mat,w,h),faces in sorted(tiles.items(),key=lambda p:(p[0][2],p[0][1]),reverse=True):
            v,u=min((max(heights[i:i+w]),i) for i in range(n-w+1))
            assert v+h<=n, (mat,w,h,v)
            heights[u:u+w]=[v+h]*w
            for face in faces:
                face.update(uv=[u,v],uv_size=[w,h])
            for y in range(h):
                for x in range(w):
                    if mat in SHEETS:
                        ch=SHEETS[mat][y][x]
                        color=DIAL[ch]
                        lit=ch in '!*' or (mat=='port' and ch in 'W+')
                    else:
                        color,lit=texel(mat,x,y,w,h)
                    base[v+y][u+x]=color
                    if lit:
                        mask[v+y][u+x]=color
        for end,rows in [('',base),('_glowmask',mask)]:
            png(TEXTURES/'entity'/(NAME+end+'.png'),rows)


def shell(m):
    b=m.box
    m.bone('vessel','root',(0,12,0))
    m.bone('barrel','vessel',(0,24,0))

    # Nested chords approximate a round shell without diagonal texture stretch.
    chords=[(32,11),(29,19),(24,24),(19,29),(11,32)]
    for i,(w,d) in enumerate(chords):
        b('barrel','tank',(0,23.6,0),(w,23.9-.06*i,d))
        b('barrel','iron',(0,35.65,0),(w*.9,3.2-.06*i,d*.9))
        b('barrel','flange',(0,37.37,0),(w*.66,2.7-.05*i,d*.66))
        b('barrel','steel',(0,11.28,0),(w*.85,2.82-.07*i,d*.85))
        for y in (13,23,34):
            b('barrel','seam',(0,y,0),(w+1.18,2.28-.045*i,d+1.18))
            b('barrel','iron',(0,y,0),(w+1.45,1.43-.04*i,d+1.45))
    # Exposed round-head rivets along the hoops, including the back.
    for s,_ in SIDES:
        for y in (13,23,34):
            for x,z in [(0,16.82),(4,16.82),(-4,16.82),(7.9,15.25),(-7.9,15.25),
                        (11.04,12.67),(-11.04,12.67)]:
                b('barrel','copper',(x,y,z*s),(.92,.94,.7))
            for z in (-3.8,0,3.8):
                b('barrel','copper',(16.81*s,y,z),(.69,1.03,1.06))
    # Low fire door with uneven cast teeth and a bed of coals.
    b('barrel','soot',(0,17.52,-15.86),(15.4,8.84,3.05))
    b('barrel','copper',(0,17.52,-17.35),(14.06,7.81,1.02))
    b('barrel','iron',(0,17.52,-17.9),(12.96,6.78,.93),north='molten')
    for i in range(-3,4):
        top=2.7+.71*abs(i)+.32*(i%2)
        bottom=1.2+.48*abs(i)
        b('barrel','iron',(i*1.89,21.02-top/2,-18.61),(.78,top,.97))
        b('barrel','steel',(i*1.89,14+bottom/2,-18.63),(.95,bottom,1))
    for y in (14.14,20.94):
        b('barrel','seam',(0,y,-18.56),(14.49,1.06,1.59))
    b('barrel','iron',(0,12.14,-16.28),(8.52,2.67,2.19),north='vent')
    # Buckling patches and torn welds, staggered to give the barrel an asymmetric history.
    for s,side in SIDES:
        b('barrel','pipe',(s*12.4,24,-12.45),(2.42,20.62,2.49))
        for y in (15,23,32.5):
            b('barrel','flange',(s*12.4,y,-12.45),(3.16,2.02,3.3))
        b('barrel','iron',(s*9.63,18,-14.69),(3.62,7.33,2.04),north='leak')
        for y in (13,23,34):
            b('barrel','steel',(s*10.33,y,-14.18),(2.8,2.48,3.04))
            b('barrel','copper',(s*10.33,y,-15.76),(1.24,1.23,.72))
        patch=m.bone('plate_'+side,'barrel',(s*11.43,18,-15.87))
        b(patch,'flange' if s<0 else 'seam',(s*9.86,18,-15.99),
          (3.25,6.39,.78),(0,0,6*s))
        b('barrel','copper',(s*9.57,28.9,-14.52),(3.51,6.68,1.3),north='vent')
        b('barrel','scale',(s*13,18.4,9.81),(5.01,6.39,2.37),(0,18*s,0))
        b('barrel','iron',(s*8,28.4,14.96),(4.01,7.49,1.29),south='leak')
        hatch=m.bone('backplate_'+side,'barrel',(s*10,28.4,15.85))
        b(hatch,'flange' if s>0 else 'tank',(s*8,28.5,15.85),(4.14,7.14,1.17))
        b('barrel','pipe',(s*4.07,24.89,17.06),(2.2,22.18,2.4))
        for y in (14.93,23.01,33.76):
            b('barrel','iron',(s*4.07,y,17.05),(2.86,2.14,3.21))
        b('barrel','copper',(s*4.07,36.22,14.06),(2.21,2.39,8.34))
    b('barrel','steel',(0,24.17,16.63),(6.9,13.04,1.16),south='vent')
    b('barrel','copper',(0,29,17.48),(5,5,1.45),south='dial')


def gauge(m):
    b=m.box
    m.bone('head','barrel',(0,29.93,-15.98))
    # The moving dial has a copper bezel, four dogs and a separate coaxial pointer.
    for w,h,d in [(18.9,11.35,4.22),(11.33,18.88,4.18),(16.7,16.7,4.41)]:
        b('head','iron',(0,29.93,-16.57),(w,h,d))
    for w,h,d in [(17.9,10.5,1.08),(10.5,17.9,1.12),(15.34,15.34,1.2)]:
        b('head','copper',(0,29.93,-18.94),(w,h,d))
    b('head','soot',(0,29.93,-19.6),(14.9,14.9,.86),north='glass')
    for s,_ in SIDES:
        for dy in (-1,1):
            b('head','steel',(s*7.11,29.93+dy*7.11,-19.62),(2.39,2.39,1.34))
            b('head','copper',(s*7.11,29.93+dy*7.11,-20.38),(1.12,1.12,.69))
        b('head','oxide',(s*8.89,29.93,-18),(1.9,4.82,3.62))
    m.bone('needle','head',(0,29.93,-20.27))
    b('needle','needle',(0,32.07,-20.28),(.83,6.35,.42))
    b('needle','needle',(0,35.55,-20.26),(.49,1.19,.39))
    b('needle','iron',(0,29.93,-20.56),(2.53,2.51,.54))
    b('needle','copper',(0,29.93,-20.97),(1.81,1.82,.54))
    b('needle','hotspot',(0,29.93,-21.32),(.84,.84,.29))


def valves(m):
    b=m.box
    # A central muzzle high on the shell, above the gauge. The halves slide apart.
    b('barrel','iron',(0,39,-3.86),(8.87,6.39,8.28))
    b('barrel','pipe',(0,42.16,-4.02),(5.53,7.24,5.58))
    m.bone('nozzle','barrel',(0,43.26,-4.65))
    b('nozzle','oxide',(0,43.26,-9.12),(6.31,6.37,11.37))
    for z in (-5.84,-11.81,-14.56):
        b('nozzle','seam',(0,43.26,z),(7.61,7.62,1.18))
    b('nozzle','copper',(0,43.26,-15.51),(6.84,6.84,1.12))
    b('nozzle','soot',(0,43.26,-16.14),(5.87,5.87,.54),north='port')
    for s,side in SIDES:
        gate=m.bone('gate_'+side,'nozzle',(s*1.53,43.26,-16.66))
        b(gate,'iron',(s*1.53,43.26,-16.66),(3,6.12,.81),north='hazard')
        b(gate,'copper',(s*.52,43.26,-17.19),(.81,6.3,.61))
        # Rear poppet valves and short shoulder vents use different release mechanisms.
        x=s*8.3
        z=8.5
        top=49.44 if s>0 else 46.79
        b('barrel','flange',(x,36.31,z),(7.72,4.98,7.56))
        b('barrel','pipe',(x,(top+36)/2,z),(4.89,top-36,4.89))
        for y in (39.72,top-1):
            b('barrel','seam',(x,y,z),(6.4,2,6.4))
        b('barrel','soot',(x,top,z),(5.41,.42,5.41),up='port')
        cap=m.bone('poppet_'+side,'barrel',(x,top,z))
        b(cap,'thread',(x,top-2.29,z),(1.72,6,1.72))
        b(cap,'oxide',(x,top+.72,z),(6.67,1.11,6.67))
        b(cap,'iron',(x,top+1.39,z),(5.25,.61,5.25))
        b(cap,'red',(x,top+1.92,z),(3.45,.95,3.45))
        b(cap,'steel',(x,top+2.57,z),(1.92,.56,1.92))
        x=14.08*s
        b('barrel','pipe',(x,36.22,-1.93),(4.78,8.49,4.79))
        b('barrel','flange',(x,38.17,-1.93),(5.27,1.71,5.34))
        b('barrel','iron',(x,40.68,-1.93),(5.88,1.89,5.97),up='port')
        lid=m.bone('relief_'+side,'barrel',(x,42.02,1.12))
        b(lid,'seam',(x,42.12,-1.93),(6.06,.91,6.18))
        b(lid,'copper',(x,42.88,-1.93),(3.55,.84,3.61))
        b('barrel','pipe',(x,32.45,6.18),(3.84,8.47,3.85))
        b('barrel','oxide',(x,36.55,6.18),(4.61,1.61,4.55),up='soot')
        b('barrel','seam',(x,29.41,10.03),(4.01,4.06,8.26),south='vent')


def limbs(m):
    b=m.box
    for s,side in SIDES:
        for fore in (True,False):
            tag=('front_' if fore else 'rear_')+side
            x,z=s*9,(-9 if fore else 9)
            leg=m.bone(tag,'root',(x,12,z))
            boot=m.bone('foot_'+tag,leg,(x,5,z))
            b(leg,'iron',(x,10,z),(7.65,8.04,7.45))
            b(leg,'copper',(x,8.12,z),(8.05,2.97,7.82))
            b(boot,'tank',(x,5.41,z),(8.5,4.11,8.75))
            b(boot,'flange',(x,5.92,z-4.38),(6.36,4.21,1.69))
            b(boot,'copper',(x,5.94,z-5.33),(3.04,2.42,.92))
            b(boot,'steel',(x,2.79,z-.52),(9.16,2.79,10.6))
            b(boot,'tread',(x,.98,z-.52),(9.66,1.96,11.07))
            for j in (-1,0,1):
                b(boot,'iron',(x+j*2.81,2.26,z-5.83),(2.61,2.31,2.28))
        x=s*19.73
        arm=m.bone('arm_'+side,'vessel',(x,30,-3.73))
        b(arm,'iron',(s*17.26,30,-3.73),(9.84,6.55,6.87))
        b(arm,'flange',(x,30,-3.73),(7.77,7.95,8.06))
        b(arm,'iron',(x,30,-8.19),(6.73,6.82,1.93))
        b(arm,'copper',(x,30,-9.27),(4.65,4.71,1.38))
        b(arm,'thread',(x,30,-10.24),(2.85,2.83,1.05))
        for dx in (-2.57,2.57):
            for dy in (-2.58,2.58):
                b(arm,'steel',(x+dx,30+dy,-9.3),(.94,.94,.64))
        b(arm,'steel',(x+s*3.85,30,-3.73),(.61,4.63,4.66),
          **{('west' if s<0 else 'east'):'vent'})
        b(arm,'pipe',(x,23.46,-3.89),(5.62,7.8,5.69))
        b(arm,'iron',(x,24.88,-3.89),(6.35,1.71,6.37))
        b(arm,'seam',(x,21.94,-4.3),(7.42,3,7.48))
        b(arm,'steel',(x,17.77,-5.02),(4.97,9.16,4.84))
        hand=m.bone('clamp_'+side,arm,(x,21.04,-5.28))
        b(hand,'tank',(x,17.91,-6.24),(7.3,6.37,9.93))
        b(hand,'thread',(x,18.16,-11.58),(4.65,4.42,1.53))
        b(hand,'copper',(x,14.68,-6.24),(7.97,2.55,10.81),north='hazard')
        # Serrated fixed and moving jaws. Both tips sit 5.5 units above ground.
        for k in (-1,1):
            a=s*k
            part=hand if k==1 else m.bone('jaw_'+side,hand,(x+a*2.43,14,-6))
            b(part,'steel',(x+a*2.77,10.51,-6.66),(2.44,7,7.82))
            b(part,'iron',(x+a*2.23,7.1,-7.12),(3.49,3.2,8.49))
            b(part,'copper',(x+a*2.27,7.33,-11.46),(2.67,1.86,1))
            for y in (9.38,11.03):
                b(part,'iron',(x+a*1.41,y,-7.19),(1.2,.81,7.24))


def motion(m):
    m.clip('idle',2)
    m.move('vessel',(0,Z),(.6,(0,1.14,0)),(.93,(0,.88,0)),(1.28,(0,1.08,0)),(1.88,(0,-.13,0)),(2,Z))
    m.track('barrel','scale',(0,(1,1,1)),(.7,(1.021,1.014,1.021)),(1.4,(1.012,1,1.012)),(2,(1,1,1)))
    m.turn('needle',2,*[(i/20,10*sin(pi*i/20)+(-1)**i*2.8*sin(pi*i/40)) for i in range(41)])
    for s,side in SIDES:
        t=.42 if s<0 else 1.21
        m.move('poppet_'+side,(0,Z),(t,Z),(t+.07,(0,.81,0)),(t+.17,Z),(t+.24,(0,.42,0)),(t+.34,Z),(2,Z))
        m.turn('relief_'+side,0,(0,0),(t,0),(t+.07,-9),(t+.19,0),(2,0))
        m.turn('jaw_'+side,2,(0,0),(1,7*s),(2,0))

    m.clip('walk',1.2)
    m.turn('vessel',2,(0,-3.6),(.3,0),(.6,3.6),(.9,0),(1.2,-3.6))
    m.move('vessel',(0,(0,-.52,0)),(.32,(.68,.77,0)),(.59,(0,-.52,0)),(.9,(-.68,.77,0)),(1.2,(0,-.52,0)))
    m.turn('needle',2,(0,0),(.16,-16),(.43,12),(.6,0),(.76,-16),(1.03,12),(1.2,0))
    for s,side in SIDES:
        m.turn('arm_'+side,0,(0,11*s),(.3,0),(.6,-11*s),(.9,0),(1.2,11*s))
        for fore in (True,False):
            tag=('front_' if fore else 'rear_')+side
            p=s if fore else -s
            steps=[(i/10,p*13*cos(i*pi/6),max(0,p*sin(i*pi/6))) for i in range(13)]
            m.turn(tag,0,*[(t,angle) for t,angle,h in steps])
            m.turn('foot_'+tag,0,*[(t,-angle) for t,angle,h in steps])
            # Compensate for the 7-unit hip-to-ankle arc on the planted pair.
            m.move(tag,*[(t,(0,1.76*h-7*(1-cos(radians(angle))),0)) for t,angle,h in steps])

    m.clip('attack',.6)
    m.turn('arm_right',0,(0,0),(.11,-103),(.16,-111),(.22,-46),(.25,0),(.31,0),(.49,-15),(.6,0))
    m.move('vessel',(0,Z),(.15,(0,1.2,1)),(.25,(0,-1.7,-2)),(.34,(0,-1.36,-1.2)),(.6,Z))
    m.move('clamp_right',(0,Z),(.16,(0,1.13,0)),(.25,(0,-3.8,-4)),(.31,(0,-3.8,-4)),(.6,Z))
    m.turn('jaw_right',2,(0,0),(.15,19),(.25,0),(.6,0))
    m.turn('arm_left',0,(0,0),(.25,20),(.6,0))
    m.turn('needle',2,(0,0),(.18,27),(.25,-46),(.34,24),(.6,0))

    m.clip('jet',.75)
    m.move('vessel',(0,Z),(.27,(0,-1.9,1)),(.55,(0,-1.51,1)),(.75,(0,-1.06,.5)))
    m.turn('nozzle',0,(0,0),(.23,-16),(.5,1),(.75,0))
    m.move('nozzle',(0,Z),(.4,(0,0,-2)),(.75,(0,0,-3.6)))
    m.turn('needle',2,(0,0),(.65,52),(.75,61))
    for s,side in SIDES:
        m.turn('arm_'+side,2,(0,0),(.25,-s*15),(.75,-s*18))
        m.move('gate_'+side,(0,Z),(.53,Z),(.66,(s*.58,0,0)),(.75,(s*3.25,0,0)))

    m.clip('blast',2)
    # The final 40th tick returns all transforms to rest as the server emits the blast.
    times=range(41)
    def rise(i):
        return (i/39)**1.6 if i<40 else 0
    m.track('barrel','scale',*[(i/20,(1+.125*rise(i),1+.097*rise(i),1+.125*rise(i))) for i in times])
    m.move('vessel',*[(i/20,((-.74 if i%2 else .74)*rise(i),1.12*rise(i),0)) for i in times])
    m.turn('needle',2,*[(i/20,min(1,i/31)*(77+(-1)**i*6*rise(i)) if i<40 else 0) for i in times])
    for s,side in SIDES:
        m.turn('arm_'+side,2,*[(i/20,-s*21*rise(i)) for i in times])
        m.move('poppet_'+side,*[(i/20,(0,(2.65+s*(-1)**i*.64)*rise(i),0)) for i in times])
        m.turn('relief_'+side,0,*[(i/20,(-34+9*s*(-1)**i)*rise(i)) for i in times])
        m.move('gate_'+side,*[(i/20,(s*(1+.43*(-1)**i)*rise(i),0,0)) for i in times])
        m.turn('backplate_'+side,1,(0,0),(1,7*s),(1.95,36*s),(2,0))

    m.clip('bleed',.6)
    m.move('vessel',(0,Z),(.07,(0,.8,0)),(.32,(0,-2.73,0)),(.48,(0,-1.99,0)),(.6,Z))
    m.turn('vessel',0,(0,0),(.29,7),(.42,6),(.6,0))
    m.turn('needle',2,(0,0),(.07,14),(.25,-93),(.44,-70),(.6,0))
    for s,side in SIDES:
        m.move('poppet_'+side,(0,Z),(.09,(0,4.09,0)),(.37,(0,3.78,0)),(.56,Z),(.6,Z))
        m.turn('relief_'+side,0,(0,0),(.1,-113),(.42,-85),(.6,0))
        m.turn('backplate_'+side,1,(0,0),(.11,93*s),(.36,81*s),(.6,0))
        m.turn('arm_'+side,0,(0,0),(.25,-12),(.6,0))

    m.clip('strain',1.5)
    m.move('vessel',(0,Z),(.24,(0,-2,0)),(.34,(0,1.05,0)),(.68,(0,-1,0)),(.84,(0,1.46,0)),(1.5,Z))
    m.turn('vessel',2,*[(i/20,4.2*sin(pi*i/30)*sin(2*pi*i/4)) for i in range(31)])
    m.turn('needle',2,(0,0),(.28,-41),(.37,68),(.63,19),(.87,84),(1.18,31),(1.5,0))
    for s,side in SIDES:
        m.turn('arm_'+side,2,(0,0),(.3,-s*5),(.82,-s*32),(1.15,-s*12),(1.5,0))
        for key in ('plate_', 'backplate_'):
            sign=s if key=='backplate_' else -s
            m.turn(key+side,1,(0,0),(.25,0),(.38,sign*37),(.59,sign*9),(.86,sign*51),(1.11,sign*24),(1.5,0))


def boss():
    m=Vessel()
    shell(m)
    gauge(m)
    valves(m)
    limbs(m)
    motion(m)
    m.save()


# One palette for the five inventory and Boiler Hall sprites. The two valve states
# use the same flange, with an asymmetric spinner so the quarter turn reads clearly.
PALETTE = {
    '.':None, '#':'16181e', 'x':'23262a', 'i':'2a2c29', 'I':'3f423d',
    's':'575e60', 'S':'859090', 'a':'293d43','g':'2c7a71','G':'63a28e',
    'b':'5d2f24','c':'904228','C':'b87333','t':'e0663a','T':'f79552','h':'ffbf76',
    'R':'701921','r':'b72426','v':'e03b2d','V':'ff6750','p':'ffb066',
    'f':'ff7827','o':'ffad42','y':'ffe088','w':'fff6cf','W':'ffffff',
    'e':'e3e8ea','d':'abc8c8','l':'789595'
}


def sprite(folder,name,rows):
    assert len(rows)==16 and all(len(row)==16 for row in rows),name
    png(TEXTURES/folder/(name+'.png'),[[PALETTE[c] for c in line] for line in rows])


def icons():
    sprite('item','overpressure_core',[
        '......####......',
        '....##SssI##....',
        '...#TChCCctb#...',
        '..#sIb#iii#Is#..',
        '.#CI#tofTtf#Ic#.',
        '.#T#fywwcoof#C#.',
        '#SI#owWofwyo#sI#',
        '#sCtwWwcoyWftCi#',
        '#ICtyoyrofwwtbi#',
        '#iI#oofwywyo#Ix#',
        '.#C#ftocyyoT#b#.',
        '.#bI#ffctft#Ib#.',
        '..#IIb#iix#ix#..',
        '...#CTCCbccb#...',
        '....##iIxi##....',
        '......####......'])
    # A solid outer joint lets six lock plates meet without doubled highlights.
    sprite('block','overpressure_seal',[
        'iiiiiiiiiiiiiiii',
        'iSsIIixssxiIIsSi',
        'ishb#cTCCtc#bhsi',
        'iIb#tTsxxICc#bIi',
        'iI#tSIxttxsIc#Ii',
        'iicTIx#CC#xICcii',
        'ixtsx#sTTs#xItxi',
        'isCIbCThhTCbCIsi',
        'isCibCThCTCbcisi',
        'ixcIx#sCCs#xIcxi',
        'iibCIx#CC#xIcbii',
        'iI#cIIxttxiIc#Ii',
        'iIb#ccIxxIcb#bIi',
        'ishb#bcCCcb#bhsi',
        'iSsIIixssxiIIsSi',
        'iiiiiiiiiiiiiiii'])
    sprite('block','pressure_valve_side',[
        'xiiiiiiiiiiiiiix',
        'IssSSsssssssSsII',
        'sIhIxIIIIIIxChIi',
        'ii##ibbbbbbi##ii',
        'bcCTtCcCCtCgGgcb',
        'bCtThb#xx#bcggcb',
        'bCTtc#yyRyR#gtcb',
        'bCTt#ywyyixR#tcb',
        'bCTC#wywiiyy#tcb',
        'bCTC#yyixyyy#cbb',
        'bCTtc#ooyyo#cgbb',
        'bgGgtt#bb##cggcb',
        'ii##ibbbbbbi##ii',
        'sIhIxIIIIIIxChIi',
        'IissssssssssssIi',
        'xiiiiiiiiiiiiiix'])
    flange=[
        'xiiiiiiiiiiiiiix',
        'iSsICCTTCCccIssi',
        'ishCccbbbbcccChi',
        'iICcix####xiicIi',
        'iCcIxssIIIsixcCi',
        'iCciIsggggsIxbCi',
        'iTbxIigaagIIxbCi',
        'iTbxIgaaaagIxbci',
        'iCbxIgaaaagIxbci',
        'iCbxIigaagIIxbci',
        'iCciIsggggsIxbci',
        'iccIxssIIIsixcci',
        'iICcix####xiicIi',
        'ishCccbbbbcccChi',
        'iSsICCTTCCccIssi',
        'xiiiiiiiiiiiiiix']
    wheel=[
        '................',
        '......VVVv......',
        '....VVvvvvrv....',
        '...Vvr.RvR.Vhv..',
        '..Vv...rvR..hhr.',
        '..Vr...rvR..Rvr.',
        '.Vv...RrrR...vr.',
        '.VvvvvrSSrvvvvr.',
        '.vrrrrrSIrrrrrR.',
        '.vr...RrrR...rR.',
        '..vr...rvR..vr..',
        '..rv...rvR..rR..',
        '...rv..rvR.vR...',
        '....rvvvvrrR....',
        '......rrrr......',
        '................']
    assert all(len(row)==16 for row in flange+wheel)
    for vented in (False,True):
        out=[list(line) for line in flange]
        dull={'V':'c','v':'b','r':'R','R':'x','h':'s','S':'I','I':'i'}
        for y,line in enumerate(wheel):
            for x,c in enumerate(line):
                if c=='.':
                    continue
                if vented:
                    out[x][15-y]=dull[c]
                else:
                    out[y][x]=c
        if vented:
            for x,y in ((2,10),(10,6),(11,14)):
                for dx,dy,c in ((0,0,'l'),(0,-1,'d'),(1,-2,'e'),(1,-3,'d'),(0,-4,'l')):
                    out[y+dy][x+dx]=c
        sprite('block','pressure_valve_top'+('_vented' if vented else ''),out)


if __name__=='__main__':
    boss()
    icons()
