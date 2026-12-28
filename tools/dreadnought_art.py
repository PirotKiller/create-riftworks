"""Build only the Dreadnought assets with python -B tools/dreadnought_art.py."""
from math import cos, sin, radians
from clockwork_art import Model, ROOT, SIDES, Z, png
from sky_art import paint as sky_paint

SHIP = 'dreadnought'
ENGINE = 'dreadnought_engine'
SPECS = {
    SHIP: (256,80,72,['broadside','bomb','launch','crippled']),
    ENGINE: (64,19.2,19.2,[])
}
# Entity origins are at the bottom of each engine, not the propeller axle.
MOUNTS = [(side*44.8,9.6,end*25.6) for side in (-1,1) for end in (-1,1)]

RAMPS = {k:v.split() for k,v in {
    'tar':'21181b 302024 3b2a1e 5a4030 78513a 956843',
    'deck':'362124 5a3426 835134 a06e45 bf9057 e0b678',
    'gunmetal':'13171e 22272e 313639 3f423d 606760 88948c',
    'armor':'1e222a 30333b 454853 565f66 798282 a4aaa0',
    'gold':'51331c 8a6414 af7922 d6a536 f5c556 ffe699',
    'sky':'112d47 17547d 229ccc 61ebff b3f6ff f2ffff',
    'lamp':'582512 a54d21 ee8637 ffc572 ffe598 fff8c5',
    'linen':'6a5143 967556 b59c74 d6c49d e8e2cf fff7de',
    'navy':'112033 163550 215573 317c96 55a8b7 add3d0',
    'tack':'53371f 73502c 906b44 a88a5a d2b47d f3dba1'
}.items()}


def paint(mat,x,y,w,h):
    rim=min(x,y,w-x-1,h-y-1)
    n=(x*17+y*7+x*y*19+w*5+h*11)%53
    if mat in ('sky','lamp','core'):
        color='lamp' if mat=='lamp' else 'sky'
        dx,dy=(x+.5)/w-.5,(y+.5)/h-.5
        shade=3+int(dy>.19)+int(dx+dy<-.5)
        if mat=='core':
            radius=dx*dx+dy*dy
            shade=5 if radius<.046 else 3 if radius<.137 else 2 if radius<.22 else 0
        if mat=='sky' and w>=6 and (x+y)%9==2:
            shade=4
        return RAMPS[color][shade],shade>=2
    if mat in ('tar','deck','keel'):
        along,across=(y,x) if mat=='deck' else (x,y)
        seam=across%4
        join=(along+7*(across//4))%17
        v=1 if not seam else 4 if seam==1 else 3
        if seam and (join==0 or (join in (1,15) and seam==2)):
            v=0 if not join else 5
        if n<7 and seam>1:
            v=2
        return RAMPS['deck' if mat=='deck' else 'tar'][v],False
    if mat in ('cloth','darn','shade','stripe','crest','sailcloth'):
        color='linen'
        v=(3 if mat=='shade' else 4)+(n<4)-(n>47)
        if rim==0:
            v=2 if (x+y)%3 else 3
        if mat=='darn' and w>=6 and h>=6:
            # Offset sewn patch and an irregular run of missing stitches.
            u=x-w//4
            j=y-h//3
            if 0<=u<=w//2 and 0<=j<=h//2:
                v=3 if n>8 else 2
                if u in (0,w//2) or j in (0,h//2):
                    v=1 if (u+j)%2==0 else 5
        if mat=='stripe' and h//2-2<=y<=h//2+2:
            color,v='navy',3 if y!=h//2 else 4
        if mat=='crest':
            # Winged compass painted on the gasbag. Symmetric on both sides.
            a=abs(x-15)
            d=abs(y-11)
            if 3<=a<=14 and (2<=y<=4 or 6<=y<=8 and a<=12 or 10<=y<=12 and a<=9):
                color,v='navy',2 if y%4==0 else 3
            if a*2+d<=13:
                color,v='linen',4
            if a*2+d<=10:
                color,v='navy',2 if a*2+d>7 else 3
            if a+d<=3:
                color,v='gold',4 if a+d<3 else 1
            if d==0 and a==0:
                color,v='navy',0
        if mat=='sailcloth':
            color,v='navy',2+(n%3==0)
            if abs(2*y-h+1)+abs(2*x-w+1)<=min(w,h)//2:
                color,v='linen',4
        return RAMPS[color][max(0,min(v,5))],False
    if mat in ('gunmetal','armor','gold','navy','tack','slats','rivets','black'):
        color={'slats':'gunmetal','rivets':'gold','black':'gunmetal'}.get(mat,mat)
        v=3+(n<=3)-(n>=47)
        if rim==0:
            v=4 if x==0 or y==0 else 1
            if w==1 or h==1:
                v=3
        if mat=='tack':
            v=(2,4,3,3)[(x+y)%4]
        if mat=='black':
            v=0 if rim else 1
        elif mat=='slats':
            v=(0,1,4)[y%3] if rim else 2
        elif mat in ('armor','rivets','gunmetal') and min(w,h)>=4:
            if (x in (1,w-2) and (y in (1,h-2) or y%6==1)) or (y in (1,h-2) and x%6==1):
                color,v=('gunmetal',2) if mat=='rivets' else ('gold',4) if mat=='armor' else ('armor',4)
            elif n==22 and rim>1:
                v=1
        return RAMPS[color][v],False
    return sky_paint(mat,x,y,w,h)


class ShipModel(Model):
    def __init__(self,name):
        self.name=name
        self.n,self.width,self.height,self.extra=SPECS[name]
        self.bones,self.clips,self.tiles={},{},{}
        self.bone('root',None,Z)

    def atlas(self):
        n=self.n
        # Tile reuse keeps the armor, planks and rope at a consistent pixel density.
        for cap in (32,24,16,12,8,6):
            def span(x):
                return min(cap,x if x<=4 else 6 if x<=6 else 8 if x<=8 else 12 if x<=12 else 16 if x<=16 else 24 if x<=24 else 32)
            groups={}
            for (mat,w,h),face in self.tiles.items():
                if mat=='crest':
                    w,h=31,23
                elif mat=='core':
                    w=h=10
                else:
                    w,h=span(w),span(h)
                groups.setdefault((mat,w,h),[]).append(face)
            heights=[0]*n
            layout={}
            for key in sorted(groups,key=lambda k:(-k[2],-k[1])):
                _,w,h=key
                v,u=min((max(heights[i:i+w]),i) for i in range(n-w+1))
                if v+h>n:
                    break
                heights[u:u+w]=[v+h]*w
                layout[key]=u,v
            else:
                break
        else:
            raise ValueError(self.name+' texture overflow')
        tex=[[None]*n for _ in range(n)]
        glow=[[None]*n for _ in range(n)]
        for (mat,w,h),(u,v) in layout.items():
            for face in groups[mat,w,h]:
                face.update(uv=[u,v],uv_size=[w,h])
            for y in range(h):
                for x in range(w):
                    color,lit=paint(mat,x,y,w,h)
                    tex[v+y][u+x]=color
                    if lit:
                        glow[v+y][u+x]=color
        for suffix,rows in [('',tex),('_glowmask',glow)]:
            png(ROOT/'textures/entity'/(self.name+suffix+'.png'),rows)


def hull(m):
    b=m.box
    m.bone('hull','root',(0,14,0))
    # Frames narrow at both ends. Each tier steps inward toward the armored keel.
    sections=[(-49,8,11,16),(-41,8,20,14),(-32,10,31,12),(-23,8,36,11),
              (0,38,40,11),(23,8,36,11),(32,10,32,12),(40,6,26,13)]
    for i,(z,length,width,floor) in enumerate(sections):
        b('hull','tar',(0,(22+floor)/2,z),(width,22-floor,length),up='deck')
        b('hull','deck',(0,22.3,z),(width+.38,.8,length))
        b('hull','gunmetal',(0,floor-1.42,z),(width-3,3.1,length),down='keel')
        b('hull','tar',(0,floor-4.24,z),(max(5,width-10),2.66,length),down='keel')
        b('hull','rivets',(0,floor+.13,z),(width+.62,1.42,length))
        b('hull','gold',(0,21.61,z),(width+1.14,1.34,length))
        for s,side in SIDES:
            if i!=4:
                b('hull','armor' if i<4 else 'gunmetal',(s*width/2,(21+floor)/2,z),
                  (1.18,20.23-floor,length-.34))
            b('hull','oak',(s*(width/2-.74),23.79,z),(1.04,2.61,1.12))
            b('hull','tack',(s*(width/2-.74),24.96,z),(.51,.52,length))
    b('hull','armor',(0,5.03,0),(23.52,2.54,57.32),down='keel')
    b('hull','gunmetal',(0,3.53,0),(18,2.16,47.91))
    # Reinforced ram and a blue running light set in the bow.
    b('hull','armor',(0,18.07,-53.23),(10.48,9,2.91))
    b('hull','gold',(0,17.02,-54.45),(2.78,13.84,2.12))
    b('hull','gunmetal',(0,10.52,-46.48),(6.38,4.76,14.9))
    b('hull','rivets',(0,22.61,-51.46),(12.85,1.74,7.71))
    for s,side in SIDES:
        b('hull','black',(s*3.24,19.24,-54.72),(3.19,3.43,.76))
        b('hull','sky',(s*3.24,19.24,-55.2),(2.02,1.82,.49))
        m.rod('hull','gold',(s*4.3,14.5,-53.8),(s*4.3,9.53,-46.54),1.47)
        b('hull','navy',(s*8.4,18,-45.53),(3.06,4.82,1.34))
        b('hull','rivets',(s*9.31,5.13,0),(2.05,2.3,53.83))
        for z in (-30,30):
            b('hull','armor',(s*12.17,8.36,z),(3.2,3.24,8.68))
            b('hull','gold',(s*12.17,6.74,z),(3.35,1.01,8.91))
        for z in (-17,-5.5,5.5,17):
            b('hull','armor',(s*20.08,16,z),(1.44,9.6,2.17))
            b('hull','rivets',(s*20.18,20.51,z),(1.65,1.92,2.88))
            m.rod('hull','gunmetal',(s*19.82,11.31,z),(s*11.4,4.71,z),1.76)
    # The engine bottom overlaps the last few units of each bare cradle.
    for x,y,z in MOUNTS:
        s=1 if x>0 else -1
        tag=('port' if s<0 else 'starboard')+('_bow' if z<0 else '_stern')
        mount=m.bone('mount_'+tag,'hull',(s*17,y,z))
        b(mount,'oak',(s*27.4,y-.82,z),(23.48,2.68,5.02))
        b(mount,'gunmetal',(s*27.4,y-2.02,z),(23.61,1.06,5.41))
        b(mount,'rivets',(s*37.41,y-.15,z),(4.87,1.08,6.44))
        b(mount,'armor',(s*19.15,12.8,z),(4.05,9.35,6.43))
        b(mount,'gunmetal',(s*38.18,y+1.44,z),(1.33,4.12,4.62))
        for dz in (-1.78,1.78):
            m.rod(mount,'gold',(s*19,16.69,z+dz),(s*34.08,y+.46,z+dz),1.41)
            m.rod(mount,'tack',(s*18.06,21.82,z+dz),(s*30.21,y+.46,z+dz),.64)
        b(mount,'armor',(s*31.85,y-.86,z),(2.76,3.88,5.69))


def gunnery(m):
    b=m.box
    for s,side in SIDES:
        battery=m.bone('battery_'+side,'hull',(s*20,16,0))
        for i,z in enumerate([-11,0,11]):
            b('hull','rivets',(s*20.3,16.13,z),(1.22,8.24,8.92))
            b('hull','black',(s*21,16.05,z),(.47,7.14,7.63))
            b('hull','lamp',(s*21.31,13.16,z),(.31,.82,6.32))
            for d in (-1,1):
                b('hull','lamp',(s*21.34,15.34,z+d*2.96),(.27,3.8,.47))
            # Armored eyebrows pivot out from just above the barrels.
            lid=m.bone('port_'+side+str(i),'hull',(s*21.37,20.11,z))
            b(lid,'armor',(s*21.91,18.93,z),(1.35,2.65,7.62))
            b(lid,'gold',(s*22.58,18.08,z),(.57,.72,7.92))
            b(battery,'gunmetal',(s*21.33,15.61,z),(8.82,3.46,3.54))
            b(battery,'gold',(s*24.22,15.61,z),(1.29,3.81,3.89))
            b(battery,'armor',(s*26.11,15.61,z),(2.07,3.96,4.04))
            b(battery,'black',(s*27.21,15.61,z),(.36,2.63,2.63))
    # The belly doors hinge downward, with an inset dark bay behind them.
    b('hull','black',(0,2.29,0),(15.31,.83,21.31))
    b('hull','slate',(0,22.98,9),(16.74,.66,16.54),up='black')
    for s,side in SIDES:
        b('hull','gunmetal',(s*7.8,2.51,0),(1.48,3.31,22))
        b('hull','armor',(s*8.3,23.73,9),(1.81,2.41,18.61))
        door=m.bone('bomb_'+side,'hull',(s*7.52,1.21,0))
        b(door,'armor',(s*3.86,1.06,0),(7.43,1.56,21.1))
        b(door,'gold',(s*.77,.54,0),(1.32,1.08,21.3))
        for z in (-7.25,7.25):
            b(door,'gunmetal',(s*4.22,.51,z),(6.67,.94,2.1))
        lid=m.bone('hangar_'+side,'hull',(s*7.83,24,9))
        b(lid,'deck',(s*3.9,24.03,9),(7.69,1.03,16.82))
        b(lid,'gold',(s*.59,24.25,9),(.93,1.39,16.81))
        b(lid,'navy',(s*3.85,24.47,9),(6.12,.58,4.17))



def topsides(m):
    b=m.box
    b('hull','gunmetal',(0,23.26,-27),(12,1.85,10))
    cab=m.bone('head','hull',(0,24,-27))
    b(cab,'tar',(0,26.91,-27),(14,6.52,10.95))
    b(cab,'rivets',(0,25.12,-27),(14.58,1.57,11.73))
    b(cab,'navy',(0,28.82,-27),(15,5.42,12))
    b(cab,'gunmetal',(0,31.53,-27),(17.82,1.48,14.53))
    b(cab,'rivets',(0,32.32,-27),(16.94,.89,13.57))
    b(cab,'armor',(0,33,-27),(11.62,.84,9.63))
    for s,side in SIDES:
        for x in (-4.8,0,4.8):
            b(cab,'sky',(x,28.68,-27+s*6.05),(3.93,3.03,.4))
        for dz in (-2.52,2.52):
            b(cab,'sky',(s*7.53,28.68,-27+dz),(.49,3.01,4.11))
        for dz in (-5.67,5.67):
            b(cab,'gold',(s*7.21,28.62,-27+dz),(1.04,4.59,1.01))
    b('hull','rivets',(0,16,43.45),(9.34,14,3))
    b('hull','gunmetal',(0,15.74,45.62),(3.01,24.23,3.27))
    rud=m.bone('rudder','hull',(0,16,45.62))
    b(rud,'sailcloth',(0,16.35,50.7),(2.03,22.11,9.39))
    b(rud,'gold',(0,16.35,55.06),(2.52,22.33,1.39))
    for s,side in SIDES:
        b(rud,'armor',(0,16.35+s*10.62,50.36),(2.84,2.02,10.45))
        for i in range(3):
            x=s*(10.25+7*i)
            z=43+2.51*i
            b('hull','sailcloth',(x,19.56,z),(7.03,1.34,13-2*i))
            b('hull','rivets',(x,19.56,z-6.3+i),(7.05,1.74,1.63))
        m.rod('hull','gold',(s*9,12.11,41),(s*22,19.59,47),1.15)
        b('hull','navy',(s*27.61,21,48),(1.23,5.64,9.36))


def envelope(m):
    b=m.box
    bag=m.bone('gasbag','hull',(0,53,0))
    # Broad middle panels and stepped shoulders, tapered at both ends.
    for z,length,w,h,mat in [(-47,6,17,15,'shade'),(-41,6,29,23,'stripe'),
                               (-34,8,38,29,'cloth'),(-23,14,44,33,'darn'),
                               (0,32,47,36,'crest'),(23,14,44,33,'stripe'),
                               (34,8,38,29,'darn'),(41,6,28,23,'cloth'),
                               (47,6,16,15,'shade')]:
        b(bag,'cloth',(0,53,z),(w,h*.56,length),east=mat,west=mat)
        for d in (-1,1):
            shade='shade' if d<0 else 'cloth'
            b(bag,shade,(0,53+d*h*.35,z),(w*.86,h*.14,length))
            b(bag,'darn' if z in (-23,23) else shade,(0,53+d*h*.46,z),(w*.58,h*.08,length))
    for d in (-1,1):
        b(bag,'rivets',(0,53,d*50.42),(14.46,12.31,1.32))
        b(bag,'navy',(0,53,d*51.21),(10.61,8.7,.78))
        b(bag,'gold',(0,53,d*51.81),(5.74,5.74,.97),(0,0,45))
        b(bag,'gunmetal',(0,53,d*52.32),(3,3,.41),(0,0,45))
        for r,w,h in [(15.28,47,36),(29.31,44,33),(37.39,38,29)]:
            z=d*r
            b(bag,'rivets',(0,53,z),(w+1.06,h*.56+.73,1.74))
            for k in (-1,1):
                b(bag,'gold',(0,53+k*h*.35,z),(w*.86+1.05,h*.14+.97,1.71))
                b(bag,'rivets',(0,53+k*h*.46,z),(w*.58+.96,h*.08+1.02,1.69))
                for s,side in SIDES:
                    m.rod(bag,'gold',(s*(w/2+.02),53+k*h*.27,z),
                          (s*w*.28,53+k*h*.50,z),1.36)
        for s,side in SIDES:
            # Pairs of crossed stays run from cleats to eyelets on the hoop.
            for x,r,zdeck,deckx,y in [(23.6,15.28,16,19.14,44),(19.42,37.39,35,14.72,46)]:
                b(bag,'gunmetal',(s*x,y,d*r),(2.66,3.82,3.22))
                b(bag,'gold',(s*x,y,d*r),(3.08,1.69,1.85))
                b('hull','rivets',(s*deckx,24,d*zdeck),(2.29,3.73,2.32))
                for target in (zdeck,35 if zdeck==16 else 16):
                    tx=19.14 if target==16 else 14.72
                    m.rod('hull','tack',(s*x,y,d*r),(s*tx,24,d*target),.89)
            m.rod('hull','tack',(s*23.6,44,d*15.28),(s*19.74,24,-d*15.2),.79)
            # Free pendants on the outer corners swing independently of the taut stays.
            z=d*34
            b('hull','oak',(s*17.4,22.92,z),(7.89,1.27,1.48))
            lamp=m.bone('lantern_'+side+str(d+1),'hull',(s*21,23,z))
            b(lamp,'tack',(s*21,19.89,z),(.81,6.68,.8))
            b(lamp,'gunmetal',(s*21,16.48,z),(3.84,1.67,3.91))
            b(lamp,'lamp',(s*21,14.33,z),(2.72,3.1,2.78))
            b(lamp,'gold',(s*21,12.68,z),(3.44,1.05,3.57))


def ship_motion(m):
    for name,t in [('idle',3),('walk',2)]:
        m.clip(name,t)
        cruise=name=='walk'
        pitch=1.35 if cruise else 0
        m.track('hull','rotation',*((t*i/8,(pitch+.21*sin(i*.785398),0,.66*cos(i*.785398))) for i in range(9)))
        m.move('hull',(0,Z),(t*.25,(0,.44,0)),(t*.5,Z),(t*.75,(0,-.44,0)),(t,Z))
        m.turn('rudder',1,(0,0),(t*.25,17 if cruise else 4),(t*.75,-17 if cruise else -4),(t,0))
        m.track('gasbag','scale',(0,(1,1,1)),(t/2,(1.012,1.022,1.004)),(t,(1,1,1)))
        for s,side in SIDES:
            for d in (-1,1):
                a=9+d*2+s
                m.turn('lantern_'+side+str(d+1),0,(0,0),(t*.24,a),(t*.73,-a),(t,0))
    m.clip('attack',.6)
    m.track('hull','rotation',(0,Z),(.11,(-2,0,1)),(.22,(3,0,-1.35)),(.44,(-1,0,0)),(.6,Z))
    m.move('hull',(0,Z),(.12,(0,.25,1)),(.23,(0,-.38,-2.65)),(.6,Z))
    m.clip('broadside',.6)
    for s,side in SIDES:
        for i in range(3):
            m.turn('port_'+side+str(i),2,(0,0),(.13+i*.025,-s*107),(.28,-s*94),(.6,-s*94))
        m.move('battery_'+side,(0,Z),(.13,Z),(.38,(s*5.2,0,0)),(.55,(s*5.2,0,0)),(.6,(-s*1.14,0,0)))
    m.clip('bomb',.6)
    for s,side in SIDES:
        m.turn('bomb_'+side,2,(0,0),(.096,-s*99),(.16,-s*86),(.39,-s*86),(.56,s*2),(.6,0))
    m.clip('launch',1)
    for s,side in SIDES:
        m.turn('hangar_'+side,2,(0,0),(.24,s*101),(.32,s*93),(.72,s*93),(.96,-s*2),(1,0))
    m.clip('crippled',1.5)
    m.track('hull','rotation',(0,Z),(.12,(-5,2,-7)),(.4,(9,-4,24)),(.72,(4,0,16)),
            (1.12,(-3,0,-5)),(1.35,(1,0,2)),(1.5,Z))
    m.move('hull',(0,Z),(.12,(0,1,1)),(.45,(3,-6,-2)),(.85,(-1,-4,0)),(1.28,(0,.6,0)),(1.5,Z))
    m.turn('gasbag',2,(0,0),(.32,-2.2),(.66,1.6),(1.07,-1),(1.5,0))
    m.turn('rudder',1,(0,0),(.25,28),(.55,-30),(1,12),(1.5,0))


def engine():
    m=ShipModel(ENGINE)
    b=m.box
    body=m.bone('head','root',(0,9.5,0))
    b(body,'armor',(0,9.16,.6),(14.82,12.72,14.48))
    b(body,'gunmetal',(0,9.18,.51),(11.72,15.48,13.84))
    b(body,'rivets',(0,1.39,.51),(13,2.34,8.28))
    b(body,'core',(0,.24,.21),(6.22,.48,5.8))
    for z in (-5.55,6.53):
        b(body,'rivets',(0,9.18,z),(15.63,13.52,2.59))
        b(body,'gold',(0,9.16,z),(12.06,15.89,2.56))
    b(body,'gunmetal',(0,9.5,-6.86),(10.35,10.41,1.87))
    b(body,'gold',(0,9.5,-7.83),(6.37,6.48,1.21))
    b(body,'slats',(0,9.22,8.12),(10.35,10.23,1.42))
    b(body,'gold',(0,9.22,8.91),(6.79,6.83,.9),(0,0,45))
    b(body,'core',(0,9.22,9.35),(5.33,5.39,.39))
    for s,side in SIDES:
        b(body,'gunmetal',(s*7.41,9.27,.42),(1.43,11.47,10.29))
        b(body,'rivets',(s*8.14,9.27,.42),(1.42,8.42,8.43),(45,0,0))
        b(body,'navy',(s*8.67,9.27,.42),(.88,7.79,7.79))
        b(body,'core',(s*9.14,9.27,.42),(.75,7.12,7.12))
        b(body,'gunmetal',(s*4.16,16.23,3.44),(3.52,4.81,3.39))
        b(body,'armor',(s*4.16,17.93,4.81),(3.48,2.49,5.42))
        b(body,'gold',(s*4.16,17.85,7.62),(3.81,2.61,1.28),south='black')
        b(body,'black',(s*4.16,17.83,8.32),(2.83,1.82,.39))
    # Three broad swept paddles on a common shaft with brass tips.
    rotor=m.bone('propeller',body,(0,9.5,-9))
    for a in (0,120,240):
        def blade(mat,offset,r,z,w,h,d):
            u,v=sin(radians(a)),cos(radians(a))
            b(rotor,mat,(u*r+v*offset,9.5+v*r-u*offset,z),(w,h,d),(0,0,a))
        blade('armor',0,4.21,-9,2.36,6.34,1.12)
        blade('steel',.49,7.13,-9.1,3.11,4.93,1.08)
        blade('gold',.49,9.93,-9.17,3.23,1.29,1.09)
    b(rotor,'rivets',(0,9.5,-9.55),(4.55,4.55,2.28))
    b(rotor,'navy',(0,9.5,-10.79),(3.47,3.47,.61))
    b(rotor,'sky',(0,9.5,-11.18),(2.41,2.41,.46))
    for name,speed in [('idle',720),('walk',1080)]:
        m.clip(name,1)
        m.turn(rotor,2,*[(i/12,speed*i/12) for i in range(13)])
        m.move(body,*[(i/16,(0,.17*sin(i*1.570796),.07*(i%2))) for i in range(17)])
    m.clip('attack',.4)
    m.turn(rotor,2,(0,0),(.09,67),(.16,53),(.28,95),(.4,201))
    m.move(body,(0,Z),(.08,(0,-.68,.82)),(.15,(0,.38,-.33)),(.24,(0,-.41,.58)),(.4,Z))
    m.turn(body,0,(0,0),(.09,6),(.18,-4),(.32,2),(.4,0))
    m.save()


def dock():
    palette=dict(zip('.#iIswWtbgGhBCL', [None,'20171b','30333b','505852','899089','3b2a1e',
                 '5a4030','96623e','855019','b78123','d6a536','ffe18a','196085','61ebff','defaff']))
    def icon(path,rows):
        assert len(rows)==16 and all(len(row)==16 for row in rows)
        png(ROOT/'textures'/path,[[palette[c] for c in row] for row in rows])
    icon('item/dreadnought_wheel.png',[
        '.......hG.......',
        '.......Gb.......',
        '..hG..tGGt..hG..',
        '..GbwttWWttwbG..',
        '...wGt.Ww.tGw...',
        '...tWW.Ww.wWt...',
        '..tW..hGGg..Wt..',
        'hGGWWtGLCgtWWGGh',
        'GbgwwWgCCbWwwgbG',
        '..Ww..bggb..wW..',
        '...WWt.Ww.WWW...',
        '...wGW.Ww.WGw...',
        '..hGwtWWWWtwGh..',
        '..Gb..WggW..bG..',
        '.......hG.......',
        '.......Gb.......'])
    icon('block/dreadnought_seal.png',[
        '################',
        '#hGGGGGGGGGGGGh#',
        '#GiwWtWwWtwWwiG#',
        '#GwwWw####wWWwb#',
        '#Gsss#ssss#sssG#',
        '#GIGI#I##I#IGIG#',
        '#biii#IwwI#iiib#',
        '#Gw#hhhhhhhG#wG#',
        '#Gw#Gg#BB#gG#Wb#',
        '#bW#GgBCCBgG#wG#',
        '#Gi#Gg#CC#gG#iG#',
        '#GI#gbgBBgbg#IG#',
        '#bii#bbbbbb#iib#',
        '#GiwwWwwWtwWwiG#',
        '#hGGGGGGGGGGGGh#',
        '################'])


if __name__=='__main__':
    ship=ShipModel(SHIP)
    hull(ship)
    gunnery(ship)
    topsides(ship)
    envelope(ship)
    ship_motion(ship)
    ship.save()
    engine()
    dock()
