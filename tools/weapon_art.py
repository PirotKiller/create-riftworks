"""Build the five animated handheld weapons. Run python -B tools/weapon_art.py."""
from math import atan2, cos, sin, hypot, pi, tau
from clockwork_art import ROOT, png, write

OUT = ROOT/'textures/item'
INK = '161420'
IRON = '272634 404551 687281 b3b8b2 434c53 272835'.split()
GOLD = '78501f e6a832 ffe696 f6c655 c68a28 84501d'.split()
PIPE = '643328 c36a35 ffba70 e78d46 b87333 873d23'.split()
RUST = '52242a b0603a dc8a4c 8a4a2a 633228 44232a'.split()
PATINA = '174048 378175 7bb7a0 48a28c 2c7a71 1f5050'.split()
WOOD = '261e26 66412f 96623e 5a4030 3b2a1e 302024'.split()
RED = '6f1c29 e04c35 ff8a5d d7392c b72426 731e27'.split()


def mix(a,b,f):
    f=max(0,min(1,f))
    return bytes(round(x+(y-x)*f) for x,y in zip(bytes.fromhex(a),bytes.fromhex(b))).hex()


def wave(t,n):
    return .5-.5*cos(tau*t/n)


class Frame:
    """Ink both planes in one pass. Overpainting metal also masks the light below."""
    def __init__(self):
        self.base=[[None]*32 for _ in range(32)]
        self.glow=[[None]*32 for _ in range(32)]

    def dot(self,x,y,c,lit=False):
        x,y=round(x),round(y)
        assert 0<=x<32 and 0<=y<32,(x,y)
        self.base[y][x]=c
        self.glow[y][x]=c if lit else None

    def line(self,points,c,lit=False):
        for (x,y),(u,v) in zip(points,points[1:]):
            n=max(abs(u-x),abs(v-y),1)
            for j in range(n+1):
                self.dot(x+(u-x)*j/n,y+(v-y)*j/n,c,lit)

    def disc(self,x,y,r,c,lit=False):
        for j in range(round(y-r),round(y+r)+1):
            for i in range(round(x-r),round(x+r)+1):
                if hypot(i-x,j-y)<=r:
                    self.dot(i,j,c,lit)

    def rail(self,a,b,width,ramp,offset=0,lit=False):
        # x-y runs from the pommel to the tip, x+y-31 across the shaft.
        for y in range(32):
            for x in range(32):
                p=x+y-31-offset
                if a<=x-y<=b and abs(p)<=width:
                    self.dot(x,y,ramp[round((p+width)*(len(ramp)-1)/(2*width))],lit)

    def rim(self):
        # Outline the solid geometry only, before steam and arcs.
        solid=[(x,y) for y,row in enumerate(self.base) for x,p in enumerate(row) if p]
        for x,y in solid:
            for u,v in [(x-1,y),(x+1,y),(x,y-1),(x,y+1)]:
                if 0<=u<32 and 0<=v<32 and self.base[v][u] is None:
                    self.dot(u,v,INK)


def haft(f,end,metal,grip):
    f.rail(-26,end,3,grip)
    for u in [-25,-21,-17]:
        f.rail(u,u,3,[grip[0]])
    for u in [-26,-16]:
        f.rail(u-1,u+2,4,[INK])
        f.rail(u,u+1,4,metal)
    f.rail(-28,-28,2,metal)


def gear(f,cx,cy,r,angle):
    # Eight lobes and a cut ring. The bevel is lit from the upper left.
    for y in range(32):
        for x in range(32):
            dx,dy=x-cx,y-cy
            d=hypot(dx,dy)/r
            a=atan2(dy,dx)-angle
            tooth=(a+pi/8)%(pi/4)-pi/8
            if d>.79 and (abs(tooth)>.172 or d*cos(tooth)>1.0):
                continue
            level=dx+dy
            if d>.79:
                c='ffe8a0' if d>.91 and level<0 else 'd6a536' if level<3 else '9e671c'
            elif d>.71:
                c='f3c65a' if level<0 else '80521d'
            elif d>.55:
                c='d6a536' if level<0 else 'b57b23'
            elif abs(tooth)<.133 or d<.33:
                c='f8ca61' if level<0 else 'c18c32'
            else:
                c='35323a'
            f.dot(x,y,c)


def valve(f,cx,cy,r,angle):
    f.disc(cx,cy,r+.42,INK)
    for y in range(cy-r,cy+r+1):
        for x in range(cx-r,cx+r+1):
            dx,dy=x-cx,y-cy
            d=hypot(dx,dy)
            a=atan2(dy,dx)-angle
            if d<=r+.15 and (d>=r-1.24 or abs(sin(a*2))*d<1.58):
                c='f45134' if dx+dy<0 else 'bd2528'
                if d>=r-.48:
                    c='ff9060' if dx+dy<0 else '831b2c'
                f.dot(x,y,c)
    f.disc(cx,cy,1.47,'e04730')
    f.dot(cx,cy,'ffd598')


def governor_hammer(t):
    f=Frame()
    haft(f,7,GOLD,IRON)
    f.rail(-9,-7,4,GOLD)
    f.rail(-6,1,5,IRON)
    # The fixed striking faces flank the rotating flywheel.
    for y in range(1,31):
        for x in range(1,31):
            a=abs(x-y-9)
            b=abs(x+y-31)
            if b<=16 and a<=4 and (a+b<20):
                c='43302c' if b==13 else '85531f' if b>13 else 'ac7829'
                if b>=15 or a==4:
                    c='f3c65a' if x+y<31 else 'c58b2c'
                f.dot(x,y,c)
    gear(f,20,11,10,t*pi/32)
    heat=wave(t,8)
    for y in range(3,20):
        for x in range(12,29):
            dx,dy=x-20,y-11
            d=hypot(dx,dy)
            a=atan2(dy,dx)-t*pi/32
            if 6.3<d<7.2 and cos(8*a)<-.1:
                f.dot(x,y,mix('ed6224','ffb83f',heat),True)
            if 4.4<d<5.7 and cos(8*a)<-.8:
                f.dot(x,y,'1d1d29')
    f.disc(20,11,4,'5c351e')
    f.disc(20,11,3.6,'272731')
    f.disc(20,11,2.95,mix('d94118','ff8a3c',heat),True)
    f.disc(20,11,2.14,mix('ff8a3c','ffd27a',heat),True)
    f.dot(19,10,mix('ffd27a','fff8bb',heat),True)
    f.rim()
    return f


def steam_lance(t):
    f=Frame()
    haft(f,-4,PIPE,IRON)
    f.rail(-10,15,4,PIPE)
    f.rail(-7,11,1,PATINA,4)
    for a in (-7,7):
        f.rail(a,a+2,5,IRON)
    f.rail(10,12,4,[INK])
    f.rail(11,12,4,['ff8534','ffce81','ff7827'],lit=True)
    f.rail(14,16,4,PIPE)
    f.rail(17,19,3,IRON)
    f.rail(20,21,4,IRON)
    f.rail(22,22,2,[INK])
    # Pressure dial with a cream face, redline and oscillating needle.
    f.disc(8,14,4.36,'4f281e')
    f.disc(8,14,3.9,'dc8243')
    f.disc(8,14,3.21,'293039')
    f.disc(8,14,2.78,'ffedbd',True)
    for x,y in [(6,14),(7,12),(9,12),(10,14)]:
        f.dot(x,y,'9b6846')
    f.line([(8,14),[(7,12),(8,12),(9,12),(10,13),(9,12),(10,13),(8,12),(6,13)][t]],'bd2924')
    f.dot(8,14,'3d3233')
    valve(f,12,21,5,t*pi/16)
    f.rim()
    # The steam billows away from the nozzle, then cools and vanishes.
    puffs=[
        [],[(27,4,1)],[(27,4,1.4),(28,3,1.1)],
        [(27,4,1.4),(28,2,1.8),(30,3,1)],
        [(27,4,1.2),(27,2,1.6),(29,2,2)],
        [(26,2,1.5),(29,1,1.4),(30,3,1)],
        [(26,1,1),(30,2,1)],[(29,1,.5)]]
    for x,y,r in puffs[t]:
        f.disc(x,y,r,mix('b9dce2','598392',max(0,t-4)/3))
    if 1<=t<=5:
        f.line([(27,4),(28,3)],'f7ffff',True)
        if 3<=t<=5:
            f.disc(28,2,1,'e2f7ff',True)
    return f


def broadside_cutlass(t):
    f=Frame()
    # Sweep a narrow specular band from the guard over the curved cutting edge.
    spans=[(30,30),(29,30),(28,30),(27,30),(26,30),(25,30),(24,29),
           (23,29),(22,29),(21,28),(20,28),(19,27),(18,26),(17,25),
           (16,24),(15,23),(14,21),(13,20),(12,18),(11,16),(11,14)]
    for y,(left,right) in enumerate(spans,1):
        for x in range(left,right+1):
            w=right-left
            i=x-left
            edge=right-x
            c='e9faff' if edge==0 else 'c1d7e1' if edge==1 else '859aaf'
            if i<.54*w:
                c='636e85' if i==0 else 'a8becb' if i==1 else 'd8ebee'
            if 2<=i<=w-2 and 5<=x-y<=8:
                c='c9dbe3'
            if y<=2:
                c='edfbff'
            shine=abs((x-y)-(5*t-12))
            bright=t<9 and shine<=2
            if bright:
                c='ffffff' if shine<=1 else 'acf2ff'
            elif t<9 and shine<=4:
                c=mix(c,'e4ffff',.51)
            f.dot(x,y,c,bright)
    f.rail(-26,-7,3,WOOD)
    for u in (-23,-19,-15):
        f.rail(u,u,3,['291920'])
    # A blued steel barrel on the spine, with a recessed bore and two brass hoops.
    f.rail(-9,9,4,[INK],-3)
    f.rail(-8,8,3,IRON,-3)
    f.rail(-9,9,1,['292c3c'],-2)
    for u in (-6,4):
        f.rail(u,u+1,3,GOLD,-3)
    f.rail(7,9,4,IRON,-3)
    f.rail(10,10,4,['8496a7'],-3)
    f.rail(10,10,2,['111524'],-3)
    f.dot(17,8,'b4c6cd')
    # Brass knuckle bow and the two curled ends of the crossguard.
    f.line([(5,28),(10,28),(14,25),(16,21)],'925b1f')
    f.line([(5,27),(10,27),(13,24),(15,21)],'f3be48')
    f.line([(8,27),(11,24),(12,21)],'b8892a')
    f.line([(6,17),(8,18),(12,22),(16,22)],'8a551e')
    f.line([(6,16),(9,17),(13,21),(16,21)],'ffe490')
    f.line([(7,17),(9,18),(13,22),(15,22)],'d6a536')
    f.disc(7,16,1.45,'d6a536')
    f.dot(6,15,'fff0a9')
    f.disc(16,21,1.52,'d6a536')
    f.dot(16,20,'fff1ba')
    f.disc(11,20,2.4,'855019')
    f.disc(11,20,1.9,'f7c958')
    f.dot(11,20,'3b2a1e')
    f.disc(4,27,3.2,'8a6414')
    f.disc(4,27,2.85,'f5c556')
    f.disc(4,27,2.16,'153656')
    f.disc(4,27,1.72,mix('279bd0','61ebff',wave(t+4,12)),True)
    f.dot(4,27,'61ebff',True)
    f.dot(3,26,'f4ffff',True)
    if t in (1,2,3,9):
        f.line([(4,25),(4,28)],'adffff',True)
        f.line([(3,27),(5,27)],'f7ffff',True)
    f.rim()
    return f


def magnet_maul(t):
    f=Frame()
    haft(f,4,RUST,RUST)
    f.rail(-23,-5,1,['51262a'])
    f.rail(-12,-9,4,PATINA)
    for u in (-19,-15,-8):
        f.rail(u,u,2,['8a4a2a','d47a43','8a4a2a'])
    f.rail(-6,-4,5,IRON)
    # Folded red magnet. The silver poles face along the shaft.
    for y in range(1,31):
        for x in range(1,31):
            a=x-y
            p=x+y-31
            v=abs(p)
            if not (0<=a<=18 and v<=15 and v-a<=10):
                continue
            if a>=7 and v<6 and a-v>=3:
                continue
            edge=(v==15 or v-a==10 or a==0 or (a>6 and v==6))
            c='c0392b' if p<0 else 'ad252b'
            if p in (-14,-13,6,7):
                c='f05a3f'
            if edge:
                c='ff8460' if p<0 and a>2 else '721d29'
            if a==12:
                c='501721'
            if a>=13:
                c='b8bfbe' if v>=9 else '7d8d9d'
                if p in (-14,-13,7,8):
                    c='fff8db'
                if a==13:
                    c='576679'
            tip=a>=17
            if tip:
                c='d8f4ff' if a==18 else '73d5ff'
            f.dot(x,y,c,tip)
    # Flaked copper and dark iron binding around the yoke.
    f.rail(0,3,10,RUST)
    f.rail(1,2,4,PATINA,-4)
    f.dot(13,13,'6f1c29')
    f.dot(20,20,'6f1c29')
    for x,y in [(12,17),(14,19),(16,21),(18,23)]:
        f.dot(x,y,'dd8647')
    shake=[0,1,0,-1,0,0,1,0][t]
    for i in range(5):
        x=12+2*i
        y=11+2*i+(shake if i%2 else 0)
        f.disc(x,y,2.15,INK)
        f.disc(x,y,1.83,'626572' if i%2 else 'a6a195')
        f.dot(x,y,'302835')
        f.dot(x-1,y-1,'d4cebb')
        if i:
            f.dot(x-1,y-1,'eee0bc' if i%2 else '88858a')
            f.dot(x-2,y-1,'48444a')
    f.rim()
    # The ends of each discharge touch the two metal shoes.
    paths=[[(23,4),(23,6),(26,5),(27,8)],
           [(24,3),(26,4),(24,6),(27,7),(27,8)],
           [(23,4),(22,7),(25,6),(24,9),(27,9)],
           [(23,4),(24,6),(23,8),(26,8),(27,9)],
           [(24,3),(24,5),(26,4),(25,7),(28,7)],
           [(24,4),(26,4),(26,6),(28,6),(28,8)],
           [(23,4),(22,6),(24,7),(22,9),(26,9)],
           [(24,3),(23,5),(25,6),(25,8),(27,8)]]
    path=[(21,4),*paths[t],(27,10)]
    f.line([(x-1,y) for x,y in path],'61ebff',True)
    f.line(path,'d8f4ff',True)
    if t in (1,2,5):
        f.line([path[2],(28,4),(28,2)],'61ebff',True)
    return f


def riftbreaker(t):
    f=Frame()
    f.rail(-25,-7,3,['372344','713e87','a77ac2','5b376a','38203e'])
    for u in (-21,-17,-13):
        f.rail(u,u,3,GOLD)
    # Each realm occupies eight steps along the bevel. Moving two per frame
    # advances exactly one four-colour repeat over the full sixteen frames.
    realms=['d6a536','e3e8ea','61ebff','b0603a']
    for y in range(1,26):
        for x in range(6,31):
            u=x-y
            p=x+y-31
            v=abs(p)
            if u< -10 or v>6 or v*2+u>30:
                continue
            phase=(u-2*t+v//2+2)%32
            c=realms[phase//8]
            if phase%8==7:
                c=mix(c,realms[(phase//8+1)%4],.42)
            if v==6 or v*2+u>=29:
                f.dot(x,y,'e5dbff' if p<0 else 'bea0fc',True)
            elif v==5:
                f.dot(x,y,'645090' if p<0 else '372953')
            elif v==0 and u<1:
                f.dot(x,y,mix('b48cff','f4ecff',wave(t,16)),True)
            elif v==0:
                f.dot(x,y,'ffffff' if phase%8<=2 else 'ecdfff',True)
            elif p<0:
                f.dot(x,y,mix(c,'fffdeb',.41 if v==1 else .1),True)
            else:
                f.dot(x,y,mix(c,'301a48',.35 if v>=3 else 0),True)
    # Two raised gold quillons, with distinct wheel and gear terminals.
    f.rail(-14,-8,13,GOLD)
    f.rail(-12,-11,12,['84421b'])
    f.line([(6,15),(8,15),(11,18),(14,21),(16,23),(16,25)],'ffdf74')
    f.line([(6,15),(10,14),(13,11)],'b98729')
    f.line([(16,25),(17,21),(20,18)],'b98729')
    f.line([(6,16),(10,15),(13,12)],'ffe493')
    f.line([(15,25),(16,21),(19,18)],'ffe493')
    f.line([(8,17),(12,16),(13,15)],'513764')
    f.line([(14,22),(15,18),(16,17)],'513764')
    gear(f,5,15,4.35,0)
    f.disc(5,15,1.42,'69401f')
    f.dot(5,15,'ffe893')
    valve(f,16,26,4,0)
    # A small red horseshoe at the butt, open toward the grip.
    for y in range(24,31):
        for x in range(1,8):
            if (x==1 and y==30) or (x>2 and y<29):
                continue
            c='c0392b' if x==1 or y==29 else '872032'
            if x>=6 or y<=25:
                c='e3e8ea' if x==1 or y==29 else '8d939f'
            f.dot(x,y,c)
    f.dot(2,29,'f96647')
    v=wave(t,16)
    for y in range(16,27):
        for x in range(5,16):
            d=abs(x-10)+abs(y-21)
            if d==5:
                f.dot(x,y,'e7ad4f')
            if d==4:
                f.dot(x,y,'322146')
            if d<=3:
                c=mix('7935dc','b48cff',v) if d==3 else mix('b48cff','f4ecff',v)
                f.dot(x,y,c,True)
    f.dot(10,21,'ffffff',True)
    if v>.55:
        f.line([(10,20),(10,22)],'ffffff',True)
        f.line([(9,21),(11,21)],'ffffff',True)
    f.rim()
    return f


WEAPONS = [
    (governor_hammer,8,2),
    (steam_lance,8,3),
    (broadside_cutlass,12,2),
    (magnet_maul,8,2),
    (riftbreaker,16,2),
]


def main():
    for draw,count,ticks in WEAPONS:
        frames=[draw(t) for t in range(count)]
        meta={'animation':{'frametime':ticks,'interpolate':False}}
        for f in frames:
            assert all(g is None or g==c for row,lights in zip(f.base,f.glow)
                       for c,g in zip(row,lights))
        for layer,suffix in [('base',''),('glow','_glow')]:
            path=OUT/(draw.__name__+suffix+'.png')
            png(path,[row for f in frames for row in getattr(f,layer)])
            write(path.with_suffix('.png.mcmeta'),meta)


if __name__=='__main__':
    main()
