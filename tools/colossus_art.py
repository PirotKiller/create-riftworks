"""Generate the seven Scrap Colossus assets. Run python -B tools/colossus_art.py."""
from math import cos, sin, radians, pi
from clockwork_art import SIDES, ROOT, Z, png
from rust_art import Relic, pixel, rotate, corners

NAME='scrap_colossus'
SPECS={NAME:(256,48,80,['rebuild','throw','magnetize','summon'])}
ONE=(1,1,1)
TINY=(.001,)*3
PLATES=[]


def paint(mat,x,y,w,h):
    edge=min(x,y,w-1-x,h-1-y)
    n=(19*x+53*y+41*x*y+w*h)%71
    if mat=='copper':
        return ('6c3022' if y==h-1 else 'ffc076' if y==0 else
                '8d3922' if x==0 else 'df7136' if n>12 else 'b4522c'),False
    if mat=='flux':
        return ('ff612d' if n>16 else 'ffac48'),True
    if mat=='hot':
        r=((x+.5)/w-.5)**2+((y+.5)/h-.5)**2
        return ('fff2ad' if r<.06 else 'ffb047' if r<.14 else 'ff672c' if r<.19 else '491d21'),r<.19
    if mat=='gauge':
        dx,dy=x-5.5,y-5.5
        r=dx*dx+dy*dy
        if r>25:
            return '39262a' if r>33 else '76665b',False
        if abs(dx+dy)<1 and dx>=-1:
            return '972d24',False
        if r<2 or r>17 and (x+y)%3==0:
            return '28232a',False
        return 'dbc08d' if n>8 else 'b68a62',False
    if mat=='freight':
        if edge>0 and x%4 in (0,1) and n>5:
            return ('5b3027' if x%4==0 else 'dc7940'),False
        mat='rust'
    return pixel(mat,x,y,w,h)


class Factory(Relic):
    def __init__(self):
        self.name=NAME
        self.n,self.width,self.height,self.extra=SPECS[NAME]
        self.bones,self.clips,self.tiles={},{},{}
        self.bone('root',None,Z)

    def atlas(self):
        # Reuse face cuts and preserve the one-pixel rim lights on the windings.
        n=self.n
        groups={}
        def span(k):
            return next(s for s in (1,2,3,4,5,6,8,10,12,16,20,24,32,40) if s>=k)
        for (mat,w,h),face in self.tiles.items():
            if mat in ('eye','hot','gauge'):
                w=h=12
            elif mat=='copper':
                w,h=8,4
            elif mat in ('void','spark','flux'):
                w=h=4
            else:
                w,h=span(w),span(h)
            groups.setdefault((mat,w,h),[]).append(face)
        heights=[0]*n
        tex=[[None]*n for _ in range(n)]
        glow=[[None]*n for _ in range(n)]
        for key in sorted(groups,key=lambda k:(-k[2],-k[1],k[0])):
            mat,w,h=key
            v,u=min((max(heights[i:i+w]),i) for i in range(n-w+1))
            assert v+h<=n, key
            heights[u:u+w]=[v+h]*w
            for face in groups[key]:
                face.update(uv=[u,v],uv_size=[w,h])
            for y in range(h):
                for x in range(w):
                    color,lit=paint(mat,x,y,w,h)
                    tex[v+y][u+x]=color
                    if lit:
                        glow[v+y][u+x]=color
        for suffix,img in [('',tex),('_glowmask',glow)]:
            png(ROOT/'textures/entity'/(NAME+suffix+'.png'),img)

    def plate(self,name,parent,mat,pos,size,roll):
        # Rotations around each plate's own centre let the rivets travel with it.
        plate=self.bone(name,parent,pos)
        PLATES.append(plate)
        self.box(plate,mat,pos,size,(0,0,roll))
        x,y,z=pos
        w,h,d=size
        for s in (-1,1):
            stud=rotate((x+s*(w/2-1),y+s*(h/2-1),z-d/2),pos,(0,0,roll))
            self.box(plate,'steel' if mat!='steel' else 'oxide',stud,(1.33,1.33,.85),(0,0,roll))
        return plate


def chassis(m):
    b=m.box
    torso=m.bone('furnace','root',(0,30,1))
    b(torso,'oxide',(0,32.12,1),(21,10,15))
    b(torso,'steel',(0,30.86,1),(23.42,3.78,16.51))
    b(torso,'coal',(0,46.92,.41),(24.64,24.71,17.69))
    b(torso,'freight',(0,50.43,1.3),(28.13,24.4,13.38))
    b(torso,'oxide',(0,54.24,1.15),(21.43,21.85,21.34))
    b(torso,'steel',(0,63.34,1.14),(28.6,4.37,18.84))
    b(torso,'band',(0,38.47,1.14),(27.01,2.23,18.93))
    b(torso,'vent',(0,52.03,12.06),(15.7,17.16,2.43))
    b(torso,'chipped',(0,40.29,11.74),(16.21,5.22,3.67))
    # A seized drive gear on the back of the furnace.
    b(torso,'oxide',(0,51.9,13.57),(10,10,2.16),(0,0,45))
    b(torso,'rust',(0,51.9,13.61),(10.55,10.55,2.27))
    for i in range(8):
        b(torso,'chipped',(6.55*sin(i*pi/4),51.9+6.55*cos(i*pi/4),13.8),
          (3.1,2.98,2.23),(0,0,i*45))
    b(torso,'steel',(0,51.9,15.11),(6.2,6.2,1.6))
    b(torso,'vent',(0,51.9,16.09),(3.89,3.89,1.04))
    for s,side in SIDES:
        x=s*6.78
        leg=m.bone('tower_'+side,'root',(x,29.58,1))
        b(leg,'coal',(x,2,-1.78),(12.25,4,16.31))
        b(leg,'oxide',(x,5,-1.43),(11.67,4.05,15.22))
        b(leg,'rust' if s<0 else 'steel',(x,5.94,-6.51),(11.93,3.22,6.88))
        for i in (-1,0,1):
            b(leg,'steel' if i!=s else 'patina',(x+3.75*i,3.18,-9.64),(3.23,4.47,2.19))
        b(leg,'band',(x,8.17,.4),(10.67,3.11,10.38))
        b(leg,'oxide',(x,22.49,.61),(8.32,13.95,8.35))
        b(leg,'steel',(x,18.09,.65),(10.36,5.33,10.11))
        b(leg,'patina' if s<0 else 'chipped',(x,23.18,.64),(9.37,3.08,9.84))
        for d in (-1,1):
            b(leg,'rust',(x+d*3.8,13.07,.41),(1.86,10.83,8.69))
            b(leg,'steel',(x+d*3.81,13.24,-3.86),(2.5,10.95,1.27))
            m.rod(leg,'oxide',(x+d*3.84,9.43,-4.57),(x-d*3.84,16.36,-4.57),1.37)
        b(leg,'silver',(x+s*4.21,24.28,1.27),(1.94,9.78,2.32))
        b(leg,'band',(x+s*4.21,26.42,1.27),(2.63,4.71,3.28))
        b(leg,'coal',(x,18.3,-4.75),(8.53,6.67,2.96))
        m.plate('knee_'+side,leg,'chipped' if s<0 else 'flaked',(x,18.47,-6.57),(8.37,6.15,1.98),s*9)
        # The twin broken stacks behind the cab have different heights.
        h=12 if s<0 else 7
        b(torso,'oxide',(s*8.44,63+h/2,7.67),(5.46,h,5.89))
        b(torso,'chipped',(s*8.44,63+h,7.67),(6.25,2.88,6.46),up='void')
        b(torso,'steel',(s*8.44,66,7.67),(6.19,2.11,6.31))
        b(torso,'patina',(s*10.41,51.31,10.83),(3.69,23.42,4.04))
        for y in (43,57):
            b(torso,'rust',(s*10.41,y,10.83),(4.34,2.19,4.63))
        b(torso,'steel',(s*12.59,50.34,-7.61),(4.24,22.71,5.34))
        for y in (46,50,54,58):
            b(torso,'flux',(s*12.35,y,-10.44),(3.64,1.24,.65))
        m.plate('rib_'+side,torso,'rust' if s<0 else 'patina',(s*12.18,41.79,-10.86),(6.75,7.29,2.31),-s*16)
        m.plate('hip_'+side,torso,'steel' if s<0 else 'chipped',(s*10.31,31.88,-8.02),(6.71,7.54,2.7),s*12)
        wire=m.bone('wire_'+side,torso,(s*12.42,47.08,-10.09))
        m.cable(wire,'red' if s<0 else 'patina',[(s*12.42,47.08,-10.09),(s*14.43,44,-12.37),
            (s*14.62,36.33,-13.13),(s*12.72,33.49,-12.43),(s*9.27,35.18,-9.14)],.94)
        m.cable(wire,'coal',[(s*12,46,-9.77),(s*13.44,38.2,-13.66),(s*10.41,36,-12.34),
            (s*9.81,36.71,-9.52)],.79)


def cab(m):
    b=m.box
    neck=m.bone('neck','furnace',(0,64,-5))
    b(neck,'band',(0,65,-6.23),(9.14,5.7,8.34))
    head=m.bone('head',neck,(0,66.68,-7.52))
    b(head,'oxide',(0,70.45,-8.01),(14.63,9.78,10.47),north='coal')
    b(head,'vent',(0,66.94,-13.41),(10.55,3.41,2.48))
    b(head,'steel',(0,71.1,-13.44),(7.01,7.01,2.7),(0,0,45))
    b(head,'void',(0,71.18,-14.67),(7.44,7.34,1.69))
    b(head,'eye',(0,71.18,-15.68),(6.96,6.82,.98))
    b(head,'chipped',(0,75.34,-8.22),(15.03,2.4,11.51),(0,0,4))
    for s,side in SIDES:
        b(head,'rust',(s*3.96,74.48,-15.05),(8.53,1.81,3.63),(0,0,-s*11))
        b(head,'steel',(s*6.31,70.45,-13.92),(4.57,4.79,2.88),(0,0,s*8),north='gauge')
        b(head,'patina' if s<0 else 'rust',(s*7.51,70.86,-8.52),(2.44,6.48,6.7))
        b(head,'band',(s*8.61,70.86,-8.52),(1.58,4.48,4.48),(45,0,0))
    b(head,'steel',(-3.76,77,-7.52),(4.1,3.37,4.21))
    b(head,'oxide',(-3.76,78.84,-7.52),(3.64,1.41,3.81),up='void')
    m.cable(head,'red',[(3.23,75.51,-10.53),(5.3,78,-8.11),(6.82,77.11,-6.84),(6.66,74,-6.21)],.64)


def coil(m):
    b=m.box
    hub=m.bone('core','furnace',(0,52.38,-11.54))
    b(hub,'steel',(0,52.38,-10.01),(18.2,18.2,3.78),(0,0,45))
    b(hub,'oxide',(0,52.38,-11.87),(20.47,20.47,3.43))
    b(hub,'void',(0,52.38,-13.44),(17.62,17.62,2.11))
    # Concentric octagonal turns are lapped at the corners.
    for i in range(8):
        a=radians(i*45)
        for j,r in enumerate((9.36,7.57,5.81)):
            b(hub,'copper',(r*sin(a),52.38+r*cos(a),-14.34-j*.53-(i%2)*.09),
              (r*.83+.74,1.56,2.11),(0,0,i*45))
        if i%2:
            b(hub,'patina' if i==3 else 'steel',(9.58*sin(a),52.38+9.58*cos(a),-15.45),
              (2.77,5.92,1.78),(0,0,i*45))
            b(hub,'oxide',(9.58*sin(a),52.38+9.58*cos(a),-16.57),(1.35,1.39,.93))
    b(hub,'coal',(0,52.38,-15.28),(8.13,8.13,3.54),(0,0,45))
    b(hub,'steel',(0,52.38,-16.61),(8.28,8.28,2.42))
    heart=m.bone('field',hub,(0,52.38,-18.1))
    b(heart,'hot',(0,52.38,-18.05),(7.32,7.32,.97))
    for i in range(4):
        a=radians(i*90+19)
        x,y=7*sin(a),52.38+7*cos(a)
        bolt=m.bone('arc'+str(i),hub,(x,y,-17.92))
        pts=[(x+u*cos(a)+v*sin(a),y-u*sin(a)+v*cos(a),-17.92)
             for u,v in [(-1,-2),(1,.23),(-.65,.11),(1.2,2.63)]]
        m.cable(bolt,'spark',pts,.56)


def arms(m):
    b=m.box
    for s,side in SIDES:
        x=s*19.43
        shell=m.bone('container_'+side,'furnace',(s*15.4,60,0))
        roll=-s*8
        mat='freight' if s<0 else 'patina'
        b(shell,mat,(x,61.39,.03),(12.48,13.65,18.84),(0,0,roll))
        for d in (-1,1):
            b(shell,'oxide',(x+s*d*.84,61.4+d*6.32,.03),(13.77,2.17,19.45),(0,0,roll))
            b(shell,'steel',(x+s*d*4.81,61.37,-9.48),(1.21,12.96,1.21),(0,0,roll))
            b(shell,'rust',(x+s*6.18,61.52,d*7.65),(1.51,13.42,1.66),(0,0,roll))
        for dz in (-5,-2,1,4):
            b(shell,'rust' if s<0 else 'oxide',(x+s*6.31,61.34,dz),(1.31,9.68,1.16),(0,0,roll))
        guard=m.plate('guard_'+side,'furnace','flaked' if s<0 else 'rust',
                      (x,61.32,-10.72),(10.38,9.2,2.26),s*12)
        b(guard,'stripe' if s<0 else 'vent',(x,61.32,-11.96),(8.28,4.16,.62),(0,0,s*12))
        shard=m.bone('scrap_'+side,'furnace',(x,67,2.3))
        b(shard,'steel',(x,69.6,2.3),(6.72,5.94,3.43),(0,0,s*23))
        b(shard,'patina' if s<0 else 'chipped',(x,71.13,1.91),(7.62,2.09,4.14),(0,0,s*23))
        name='hammer_arm' if s<0 else 'magnet_arm'
        arm=m.bone(name,'furnace',(x,58.58,0))
        b(arm,'coal',(x,51.36,0),(8.19,15.49,9.65))
        b(arm,'chipped',(x,48.45,0),(9.06,9.27,10.04))
        b(arm,'band',(x,45.63,0),(9.63,2.13,10.86))
        b(arm,'steel',(x,44.32,-4.31),(6.6,6.6,3.71),(0,0,45))
        b(arm,'oxide',(x,44.32,-6.35),(4.3,4.3,1.72))
        m.cable(arm,'red',[(x+s*3.1,54,1.2),(x+s*5.55,52,2.45),(x+s*5.79,46.4,3.47),
                           (x+s*3.7,44.85,1.21)],.96)
    # Alternating chain links pass through one another, then into the lifting eye.
    chain=m.bone('chain','hammer_arm',(-19.43,43,0))
    for i in range(4):
        y=40.21-4.38*i
        for d in (-1,1):
            b(chain,'steel',(-19.43+d*1.76*(i%2==0),y,d*1.76*(i%2)),(1.39,5.42,1.39))
            b(chain,'oxide',(-19.43,y+2.44*d,0),(1.43 if i%2 else 4.81,1.4,4.81 if i%2 else 1.43))
    ball=m.bone('wrecking_ball',chain,(-19.43,25.41,0))
    b(ball,'steel',(-19.43,24.03,0),(5.88,4.41,5.77))
    for h,w in ((9.33,13.26),(13.86,11.41),(16.08,7.65)):
        b(ball,'oxide',(-19.43,16.18,0),(w,h,w*.73))
        b(ball,'rust',(-19.43,16.18,0),(w*.73,h-.08,w*1.04))
    b(ball,'steel',(-19.43,16.18,0),(13.58,3.53,10.29))
    b(ball,'steel',(-19.43,16.18,0),(10.41,3.47,14.17))
    for i in range(4):
        a=i*pi/2
        x=-19.43+6.17*sin(a)
        z=-6.82*cos(a)
        b(ball,'oxide',(x,16.18,z),(3.41,12.31,1.64),(0,-90*i,0))
        if i!=1:
            b(ball,'coal',(x,16.18,z),(4.28,4.28,3.12),(0,-90*i,0))
            b(ball,'steel',(x,16.18,z),(2.65,2.65,4.13),(0,-90*i,0))
    # A salvaged lifting magnet with articulated pole shoes and a loose copper load.
    ram=m.bone('ram','magnet_arm',(19.43,44,0))
    b(ram,'silver',(19.43,39.78,0),(6.23,9.54,6.26))
    b(ram,'patina',(19.43,35.43,0),(8.73,8.74,8.73))
    b(ram,'stripe',(19.43,36.78,0),(9.17,3.94,9.14))
    disc=m.bone('magnet_plate',ram,(19.43,31.52,0))
    b(disc,'oxide',(19.43,31.76,0),(11.86,4.24,12.13))
    b(disc,'red',(19.43,28.42,0),(13.83,4.93,13.83))
    b(disc,'steel',(19.43,26.1,0),(14.34,1.77,14.34))
    b(disc,'coal',(19.43,25.07,0),(11.88,1.53,11.88))
    for s,side in SIDES:
        pole=m.bone('pole_'+side,disc,(19.43+5.41*s,28,0))
        b(pole,'red',(19.43+5.41*s,25,0),(3.04,6.82,9.71))
        b(pole,'silver',(19.43+5.41*s,21.59,0),(3.37,2.11,10.15))
    b(disc,'rust',(19.43,23.94,0),(6.84,1.76,8.02))
    b(disc,'red',(19.43,27.89,-7.13),(6.72,2.33,.97))
    chunk=m.bone('load','furnace',(11.74,30.91,-13.12))
    b(chunk,'patina',(11.74,30.91,-13.12),(7.32,6.42,7.73),(0,0,6))
    b(chunk,'chipped',(11.74,28.63,-12.78),(7.73,2.72,8.23),(0,0,-8))
    b(chunk,'steel',(11.74,30.96,-17.34),(6.03,1.25,1.19),(0,0,25))


def hatch(m):
    b=m.box
    b('furnace','void',(0,34.77,-9.21),(13.76,10.21,1.69))
    for s,side in SIDES:
        lid=m.bone('hatch_'+side,'furnace',(s*6.64,34.77,-10.53))
        b(lid,'rust',(s*3.35,34.77,-10.67),(6.41,9.73,1.43))
        b(lid,'stripe',(s*3.35,34.59,-11.67),(6.32,3.57,.93))
        b(lid,'steel',(s*6.33,34.77,-11.25),(1.5,10.43,2.35))
        b(lid,'oxide',(s*.64,34.77,-11.71),(.95,9.95,1.27))
    # Fleeting beetle silhouettes emerging from the chute. The game owns the actual mobs.
    for i in range(3):
        p=(0,34.71,-4.8)
        bug=m.bone('mite'+str(i),'furnace',p)
        b(bug,'chipped',p,(5.61,3.04,5.58))
        b(bug,'rust',(0,36.55,-4.8),(4.53,1.51,4.5))
        b(bug,'coal',(0,34.35,-7.79),(3.96,2.61,1.9))
        for d in (-1,1):
            b(bug,'red',(d,34.6,-8.87),(1.03,.94,.51))
            for z in (-6.61,-4.81,-3.01):
                m.rod(bug,'steel',(d*2,34.47,z),(d*4.04,32.76,z),.69)


def power(m,frames):
    m.track('field','scale',*((t,(v,v,1)) for t,v in frames))
    m.track('core','scale',*((t,(1+.09*(v-1),)*3) for t,v in frames))
    end=frames[-1][0]
    for i in range(4):
        flashes=[]
        for j,(t,v) in enumerate(frames):
            size=.38 if j in (0,len(frames)-1) and v==1 else (.16 if (i+j)%3==1 else v*.98)
            flashes.append((t,(size,)*3))
        m.track('arc'+str(i),'scale',*flashes)
        m.turn('arc'+str(i),2,(0,0),(end*.31,33),(end*.67,-21),(end,0))


def locomotion(m):
    m.clip('idle',3)
    m.move('furnace',(0,Z),(.64,(0,.28,-.21)),(1.48,(0,1.15,-.73)),(1.88,(0,1.04,-.54)),(2.56,(0,.14,0)),(3,Z))
    m.turn('furnace',0,(0,0),(1.42,-1.84),(2.48,.31),(3,0))
    m.turn('neck',2,(0,0),(.73,-4),(.85,2),(1.12,-2),(2.45,2),(3,0))
    m.turn('chain',0,(0,-5),(1.43,6),(3,-5))
    m.turn('magnet_plate',2,(0,0),(1.26,7),(3,0))
    power(m,[(0,1),(.43,.88),(.73,1.15),(.93,.96),(1.21,1.11),(1.4,1),(2.32,.87),(2.65,1.13),(3,1)])
    for i,plate in enumerate(PLATES):
        t=.23+i*.28
        m.turn(plate,2,(0,0),(t,0),(t+.08,4),(t+.16,-3),(t+.27,0),(3,0))
    for s,side in SIDES:
        t=1.48+s*.61
        m.move('scrap_'+side,(0,Z),(t,Z),(t+.09,(s*.89,2.34,0)),(t+.22,(0,-.25,0)),
               (t+.31,(s*.3,.86,0)),(t+.4,Z),(3,Z))
        m.turn('wire_'+side,2,(0,0),(.9,7*s),(2.3,-5*s),(3,0))
    m.clip('walk',1.6)
    for s,side in SIDES:
        leg='tower_'+side
        pivot=m.bones[leg]['pivot']
        feet=list(corners(m,leg))
        steps=[]
        for i in range(33):
            a=i*pi/16
            rot=(17*s*cos(a),0,0)
            y=-min(rotate(p,pivot,rot)[1] for p in feet)
            steps.append((i*.05,rot,(0,y+.04+4.17*max(0,s*sin(a))**1.45,0)))
        m.track(leg,'rotation',*[(t,r) for t,r,v in steps])
        m.move(leg,*[(t,v) for t,r,v in steps])
        m.turn('wire_'+side,2,(0,0),(.35,10*s),(.71,-6*s),(1.11,8*s),(1.6,0))
        m.turn('magnet_arm' if s>0 else 'hammer_arm',0,(0,-13*s),(.8,13*s),(1.6,-13*s))
    m.move('furnace',(0,(0,-1,0)),(.12,(.76,.28,0)),(.44,(1.44,1.2,0)),(.8,(0,-1,0)),
           (.92,(-.76,.28,0)),(1.24,(-1.44,1.2,0)),(1.6,(0,-1,0)))
    m.track('furnace','rotation',(0,(4,5,0)),(.4,(2,0,3)),(.8,(4,-5,0)),(1.2,(2,0,-3)),(1.6,(4,5,0)))
    m.turn('chain',0,(0,2),(.22,12),(1.02,-12),(1.6,2))
    m.turn('neck',0,(0,4),(.18,-3),(.8,4),(.98,-3),(1.6,4))


def smash(m):
    m.clip('attack',.7)
    # The chain swings through after the shoulder. Solve the impact pose at ground level.
    impact={'chain':(12,0,0),'hammer_arm':(-38,0,0),'furnace':(11,0,0)}
    def down(p):
        for bone,r in impact.items():
            p=rotate(p,m.bones[bone]['pivot'],r)
        return p[1]
    drop=-min(map(down,corners(m,'wrecking_ball')))
    m.move('furnace',(0,Z),(.12,(0,2,2)),(.22,(0,1,-2)),(.3,(0,drop,-9)),
           (.36,(0,drop+1.22,-8.4)),(.49,(0,-2,-4)),(.7,Z))
    m.turn('furnace',0,(0,0),(.12,-8),(.3,11),(.4,9),(.7,0))
    m.turn('hammer_arm',0,(0,0),(.13,-106),(.2,-95),(.3,-38),(.4,-39),(.7,0))
    m.turn('chain',0,(0,0),(.14,48),(.22,-7),(.3,12),(.38,5),(.54,-19),(.7,0))
    m.turn('magnet_arm',0,(0,0),(.16,14),(.3,35),(.7,0))
    m.turn('neck',0,(0,0),(.12,-4),(.3,13),(.46,-3),(.7,0))
    for s,side in SIDES:
        m.turn('container_'+side,2,(0,0),(.28,0),(.34,9*s),(.42,-5*s),(.7,0))


def rebuild(m):
    m.clip('rebuild',1)
    m.move('furnace',(0,Z),(.18,(0,-2,0)),(.46,(0,1.2,1)),(.84,(0,-1.1,0)),(1,Z))
    power(m,[(0,1),(.12,1.22),(.25,1.65),(.36,1.32),(.52,1.72),(.7,1.4),(.81,1.62),(.93,.92),(1,1)])
    for i,name in enumerate(PLATES+['scrap_left','scrap_right']):
        x,y,z=m.bones[name]['pivot']
        s=-1 if x<0 else 1
        hit=.56+i*.037
        m.move(name,(0,(s*20,9-y,-9)),(.19,(s*19,13-y,-13)),
               (hit-.15,(s*11,4,-14)),(hit,(0,0,.58)),(hit+.048,(0,0,-.47)),(hit+.096,Z),(1,Z))
        m.track(name,'rotation',(0,(38,s*65,53)),(.18,(22,s*77,41)),(hit-.15,(-18,-21*s,-24)),
                (hit,Z),(hit+.05,(0,0,s*4)),(1,Z))
        m.track(name,'scale',(0,TINY),(.16,ONE),(1,ONE))
    for s,side in SIDES:
        m.turn('hammer_arm' if s<0 else 'magnet_arm',2,(0,0),(.34,-19*s),(.73,-16*s),(1,0))


def hurl(m):
    m.clip('throw',.75)
    # Pull the copper panel clear of the hip, pin it under the lifting magnet,
    # then hand it over to the projectile at the end of the 15-tick windup.
    poses=[(0,Z),(.09,(-12,19,0)),(.18,(-24,27,0)),(.26,(-26,18,0)),
           (.36,(-46,-6,0)),(.47,(-90,-12,0)),(.59,(-130,-4,0)),
           (.65,(-127,6,0)),(.71,(-104,22,0)),(.75,(-96,29,0))]
    m.track('magnet_arm','rotation',*poses)
    pivot=m.bones['magnet_arm']['pivot']
    start=m.bones['load']['pivot']
    offsets=[(0,Z),(.09,Z)]
    for t,r in poses[2:]:
        p=rotate((19.43,20.57-(5 if t==.75 else 0),0),pivot,r)
        offsets.append((t,tuple(a-b for a,b in zip(p,start))))
    m.move('load',*offsets)
    m.track('load','rotation',(0,Z),(.09,Z),*poses[2:])
    m.track('load','scale',(0,ONE),(.743,ONE),(.75,TINY))
    m.turn('hammer_arm',0,(0,0),(.42,-26),(.75,24))
    m.turn('neck',0,(0,0),(.26,13),(.52,-8),(.75,4))
    m.move('furnace',(0,Z),(.18,(0,-1.62,0)),(.56,(0,1.51,2.14)),(.75,(0,-.72,-1.4)))
    power(m,[(0,1),(.18,1.3),(.31,1.12),(.55,1.28),(.69,1.47),(.75,1)])


def magnetize(m):
    m.clip('magnetize',1)
    m.move('furnace',(0,Z),(.2,(0,-2.7,1.21)),(.57,(0,-1.43,1)),(.87,(0,-2.1,1.8)),(1,(0,-1.8,-1.88)))
    m.track('magnet_arm','rotation',(0,Z),(.25,(-32,-10,0)),(.59,(-96,-4,0)),
            (.84,(-101,3,0)),(1,(-91,9,0)))
    m.turn('hammer_arm',2,(0,0),(.28,14),(1,9))
    m.turn('chain',2,(0,0),(.37,-19),(.88,-9),(1,-5))
    m.move('ram',(0,Z),(.66,(0,1.9,0)),(.91,(0,1.42,0)),(1,(0,-3,0)))
    m.turn('neck',0,(0,0),(.62,-8),(1,11))
    for s,side in SIDES:
        m.turn('pole_'+side,2,(0,0),(.59,-s*23),(.93,-s*14),(1,s*4))
        m.turn('tower_'+side,1,(0,0),(.32,-s*17),(1,-s*17))
        m.move('tower_'+side,(0,Z),(.37,(s*2,0,s*1.81)),(1,(s*2,0,s*1.81)))
        m.move('scrap_'+side,(0,Z),(.6,(s*2,3,0)),(.91,(-s,6,-1)),(1,Z))
    power(m,[(0,1),(.18,1.18),(.4,1.54),(.49,1.27),(.64,1.71),(.73,1.57),(.88,1.84),(.96,1.64),(1,2.04)])


def summon(m):
    m.clip('summon',1)
    m.turn('furnace',0,(0,0),(.16,-6),(.27,-2),(.39,-5),(.52,-1),(.69,-4),(1,0))
    m.turn('neck',0,(0,0),(.22,18),(.56,13),(1,0))
    for s,side in SIDES:
        m.turn('hatch_'+side,1,(0,0),(.09,-s*99),(.17,-s*89),(.72,-s*89),(.94,s*3),(1,0))
    for i in range(3):
        t=.07+.139*i
        bug='mite'+str(i)
        s=i-1
        m.move(bug,(0,Z),(t,Z),(t+.09,(0,0,-10)),(t+.2,(7*s,-7,-19)),
               (t+.32,(14*s,-27,-25)),(t+.37,(16*s,-30,-26)),(t+.41,Z),(1,Z))
        m.track(bug,'scale',(0,TINY),(t,TINY),(t+.06,ONE),(t+.27,ONE),(t+.36,TINY),(1,TINY))
        m.track(bug,'rotation',(0,Z),(t,Z),(t+.14,(18,-s*9,s*11)),(t+.34,(62,-s*26,s*71)),(1,Z))


def scrapyard():
    pal=dict(zip('.#dwroOtvisSGgVaeFHL',[None,'21191e','3c2625','59342b','8a4a2a',
        'b0603a','d27c46','ffb467','29252b','454047','777272','b5a893','58a08a','3c6f66',
        '244646','8b291f','cf4025','ff6a3a','ffb044','fff2ac']))
    def icon(name,rows):
        assert len(rows)==16 and all(len(row)==16 for row in rows)
        png(ROOT/'textures'/(name+'.png'),[[pal[c] for c in row] for row in rows])
    icon('block/scrap_heap',[
        'rwsiwdvrrwVgrwor',
        'wSiirooo#vGgviSw',
        'siivr##w#Ggv#iis',
        'iv##vOO#Ggv#orwi',
        'w#Oo#Oo#Oo#Srrrw',
        'dvroOtoOow#iwwrd',
        'v##oO##wr#Vvvv#v',
        'rOOOr#siOrO#GgVr',
        'rowoo#iwoor#vGgr',
        'w##roOooow#svVGw',
        'V#Oo#rr#Oo#iviSV',
        'g#rw#rw#rw#otoog',
        'rooov##virrOwrrr',
        'wrrwwisSorwrrSiw',
        'orSivvirrwoowivo',
        'rwsiwdvrrwVgrwor'])
    icon('block/colossus_seal',[
        '################',
        '#SrorrrerrrrroS#',
        '#riiwrrFrwwiisr#',
        '#oiSwddFddwSiro#',
        '#rwwvissssivwwr#',
        '#rwdvSsvvsSvdwr#',
        '#rd#vSsvvsSv#dr#',
        '#eFFvOovvoOvFFe#',
        '#rddvOovvoOvddr#',
        '#owwvOovvoOvwwo#',
        '#riivOOrroOviir#',
        '#riSwvOOOovwSir#',
        '#rwwrdvvvvdrwwr#',
        '#oworwrFrwworwo#',
        '#SrorrrerrrrroS#',
        '################'])
    icon('item/colossus_core',[
        '.......L.....H..',
        '..H..#####..L...',
        '...F#SsiiS#..H..',
        '...#ssFFiss#....',
        '..#viiHHFivv#...',
        '..#tOtOOOoow#.F.',
        'H.#rrdFFHrrr#H..',
        '.L#tOtOOOoow#...',
        'H.#rrdHHFrrr#.L.',
        '..#tOgGOOoow#H..',
        '..#rggdFHrrr#...',
        '..#viiFHFivv#...',
        '...#ssFFiss#.F..',
        '..H.#Ssiis#...L.',
        '.L...#####...H..',
        '......F.........'])


if __name__=='__main__':
    boss=Factory()
    chassis(boss)
    cab(boss)
    coil(boss)
    arms(boss)
    hatch(boss)
    locomotion(boss)
    smash(boss)
    rebuild(boss)
    hurl(boss)
    magnetize(boss)
    summon(boss)
    boss.save()
    scrapyard()
