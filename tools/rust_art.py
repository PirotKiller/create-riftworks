"""Generate only the Rust Wastes models, animations, textures and salvage icon.
Run python -B tools/rust_art.py from the project root.
"""
from itertools import product
from math import ceil, sin, cos, radians, pi
from clockwork_art import ROOT, Model, SIDES, Z, png

SPECS = {
    'rust_mite': (64,9.6,6.4,[]),
    'scrap_golem': (128,22.4,41.6,['reassemble']),
    'magnet_crow': (64,11.2,9.6,['snatch'])
}

# The iron under the missing paint is shared by all three machines.
RAMP = {k:v.split() for k,v in {
    'rust':'301d21 542d26 8a4a2a b0603a d47a43 eea360',
    'oxide':'21181c 3d2525 60362a 6e4532 955437 b7744d',
    'patina':'13272c 1c4949 3c6f66 2c7a71 58a08a 9ec4a4',
    'steel':'252023 393438 595557 797674 a49d8e d8c6a5',
    'coal':'120f17 231c23 322932 403538 564343 786057',
    'red':'3c141b 701e22 962923 bd372b e25033 ff8655',
    'ivory':'4f3327 896547 a08259 b99e74 e2ca98 f7dfb1',
    'silver':'282732 494951 7b8283 adb2aa d5d3bf ffeaca',
    'eye':'361720 76201c bb3922 ff6a3a ff9254 ffe6a4'
}.items()}


def pixel(mat,x,y,w,h):
    edge=min(x,y,w-x-1,h-y-1)
    grain=(x*37+y*71+x*y*13+19*w+23*h)%101
    pit=(x*9+(y//2)*27+y*3+w*5+x*y*2)%41
    if mat=='eye':
        r=((x+.5)/w-.5)**2+((y+.5)/h-.5)**2
        i=0 if r>.222 else 1 if r>.172 else 2 if r>.126 else 3
        if r<.045:
            i=4 if x<w/2 else 3
        return RAMP['eye'][i],i>=2
    if mat=='spark':
        return RAMP['eye'][5 if grain<57 else 4],True
    if mat=='void':
        return RAMP['coal'][0],False
    if mat=='vent':
        return RAMP['coal'][2 if not edge else 0 if y%3 else 4],False
    metal={'chipped':'rust','flaked':'ivory','blade':'coal','band':'oxide',
           'stripe':'coal','mesh':'steel'}.get(mat,mat)
    v=3+(grain<13)-(grain>80)
    if mat=='blade':
        v=2+int(x<w*.34)+int(y==1)
        if y>h*.65 and pit<18:
            metal='oxide'
    elif mat=='mesh':
        metal,v='oxide' if grain<36 else 'steel',2 if (x+y)%2 else 4
    elif mat=='stripe':
        if (x+y//2)%5<3:
            metal,v='ivory',4
    elif mat=='band':
        v=2 if y%3 else 4
    if mat in ('flaked','chipped','patina','blade','rust','steel','oxide','stripe','red'):
        if pit<6 or (mat in ('flaked','chipped') and (pit<13 or grain<10)):
            metal,v=('oxide',1+grain%3) if mat in ('rust','chipped','oxide') else ('rust',2+grain%2)
        if mat=='chipped' and x+y//3<w*.32 and grain>25:
            metal,v='patina',2+grain%3
    if not edge:
        v=4 if y==0 or x==0 else 1
        if min(w,h)<=2:
            v=3+(grain<15)
        if mat=='silver':
            v=5 if not y else 3
        if mat=='red' and min(w,h)<3:
            v=3
    if min(w,h)>=5 and mat in ('rust','chipped','steel','flaked','patina','oxide','band'):
        if x in (1,w-2):
            if y in (1,h-2):
                metal,v='silver',3
            elif y in (2,h-3):
                metal,v='coal',1
    return RAMP[metal][v],False


class Relic(Model):
    def __init__(self,name):
        self.name=name
        self.n,self.width,self.height,self.extra=SPECS[name]
        self.bones,self.clips,self.tiles={},{},{}
        self.bone('root',None,Z)

    def atlas(self):
        # Pack shared face swatches by height, keeping small eyes crisp.
        n=self.n
        for density in (3,2.5,2,1.75,1.5,1.25,1,.875,.75):
            def span(k):
                return next(s for s in (1,2,3,4,5,6,8,10,12,16,20,24,32,48,64) if s>=ceil(k*density))
            groups={}
            for (mat,w,h),face in self.tiles.items():
                size=(8,8) if mat=='eye' else (span(w),span(h))
                groups.setdefault((mat,*size),[]).append(face)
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
            raise ValueError('Out of texture space for '+self.name)
        tex=[[None]*n for _ in range(n)]
        glow=[[None]*n for _ in range(n)]
        for (mat,w,h),(u,v) in layout.items():
            for face in groups[mat,w,h]:
                face.update(uv=[u,v],uv_size=[w,h])
            for y in range(h):
                for x in range(w):
                    color,lit=pixel(mat,x,y,w,h)
                    tex[v+y][u+x]=color
                    if lit:
                        glow[v+y][u+x]=color
        for suffix,img in [('',tex),('_glowmask',glow)]:
            png(ROOT/'textures/entity'/(self.name+suffix+'.png'),img)

    def cable(self,bone,mat,points,d):
        for a,b in zip(points,points[1:]):
            self.rod(bone,mat,a,b,d)


def mite():
    m=Relic('rust_mite')
    b=m.box
    body=m.bone('thorax','root',(0,2.19,.21))
    b(body,'coal',(0,2.18,.38),(4.62,1.94,5.44))
    b(body,'band',(0,2.46,.93),(5.55,.73,5.83))
    b(body,'vent',(0,3.39,1.23),(4.68,1.54,5.48))
    b(body,'oxide',(0,4.15,1.29),(1.07,3.19,5.13))
    b(body,'steel',(0,4.5,-1.46),(3.32,1.48,.78))
    head=m.bone('head',body,(0,2.65,-1.9))
    b(head,'oxide',(0,2.68,-2.52),(4.36,2.43,2.11))
    b(head,'coal',(0,2.71,-3.49),(4.05,1.67,.62))
    b(head,'rust',(0,3.83,-2.6),(4.37,.73,2.43))
    b(head,'chipped',(0,4.32,-2.37),(3.27,.44,1.64))
    for s,side in SIDES:
        wing=m.bone('shell_'+side,body,(s*.19,4.96,.76))
        b(wing,'chipped' if s<0 else 'rust',(s*1.54,3.95,1.18),(2.93,2.36,6.02))
        b(wing,'rust' if s<0 else 'chipped',(s*1.35,5.05,1.04),(2.48,1.32,5.32))
        b(wing,'rust',(s*.96,5.86,1.09),(1.71,.83,3.82))
        b(wing,'patina' if s>0 else 'oxide',(s*2.96,3.78,.13),(.34,1.39,1.53),(12,0,0))
        for z in (-1.18,2.87):
            b(wing,'steel',(s*2.53,4.98,z),(.61,.57,.56))
        b(head,'steel',(s*1.17,2.78,-3.77),(1.52,1.48,.42))
        b(head,'eye',(s*1.17,2.78,-4.02),(1.27,1.25,.25))
        b(head,'oxide',(s*1.22,3.48,-3.94),(1.85,.41,.67),(0,0,-s*13))
        jaw=m.bone('mandible_'+side,head,(s*1.44,1.84,-3.25))
        b(jaw,'steel',(s*1.39,1.49,-3.95),(.69,.87,1.47))
        b(jaw,'oxide',(s*.99,1.37,-4.34),(1.31,.73,.74))
        b(jaw,'silver',(s*.48,1.54,-4.37),(.52,.78,.78),(0,0,18*s))
        for i,d in enumerate((-1,0,1)):
            hip=(s*2.05,2.07,.41+1.67*d)
            knee=(s*(4.29-.25*abs(d)),2.54,.45+d*2.65)
            foot=(s*(4.36-.25*abs(d)),.32,.4+d*3.54)
            leg=m.bone('leg_'+side+str(i),body,hip)
            shin=m.bone('shin_'+side+str(i),leg,knee)
            m.rod(leg,'steel',hip,knee,.45)
            b(leg,'patina' if i==1 else 'rust',knee,(.77,.71,.75))
            m.rod(shin,'oxide',knee,foot,.48)
            b(shin,'coal',foot,(.69,.64,.86))
    m.clip('idle',2)
    m.pulse(body,(0,.11,0))
    m.clip('walk',1)
    m.move(body,*[(i/16,(0,.1+.065*(i%2),0)) for i in range(17)])
    for s,side in SIDES:
        for i in range(3):
            # Alternating tripods, including a shorter recovery phase at the knee.
            phase=s*(-1)**i
            leg='leg_'+side+str(i)
            m.track(leg,'rotation',*((k/16,(0,s*phase*17*cos(pi*k/4),
                     -s*12*max(0,phase*sin(pi*k/4)))) for k in range(17)))
            m.turn('shin_'+side+str(i),0,*[(k/16,phase*7*sin(pi*k/4)) for k in range(17)])
    m.clip('attack',.5)
    m.move(body,(0,Z),(.09,(0,.61,.32)),(.2,(0,.28,-1.54)),(.3,(0,.32,-.62)),(.36,(0,.25,-.36)),(.5,Z))
    m.turn(body,0,(0,0),(.09,-8),(.2,4),(.36,-3),(.5,0))
    for s,side in SIDES:
        jaw='mandible_'+side
        wing='shell_'+side
        m.current=m.clips['idle']
        m.turn(jaw,1,(0,0),(.46,-s*9),(.56,s*5),(.74,-s*11),(.86,s*5),(1,0),(2,0))
        m.turn(wing,2,(0,0),(.98,0),(1.17,-s*6),(1.32,0),(2,0))
        m.current=m.clips['walk']
        m.turn(jaw,1,*[(i/8,(-1)**i*s*9) for i in range(9)])
        m.current=m.clips['attack']
        m.turn(jaw,1,(0,0),(.11,-s*47),(.2,s*9),(.27,-s*15),(.33,s*8),(.5,0))
        m.turn(wing,2,(0,0),(.13,-s*18),(.27,-s*8),(.5,0))
    m.save()


def golem():
    m=Relic('scrap_golem')
    b=m.box
    # Each assembly has its own pivot on the root so that it can detach.
    for s,side in SIDES:
        x=s*3.62
        leg=m.bone('leg_'+side,'root',(x,14.52,.46))
        b(leg,'coal',(x,11.68,.46),(3.67,6.31,4.25))
        b(leg,'steel' if s<0 else 'patina',(x,10.34,.38),(4.66,2.74,5.03))
        b(leg,'rust',(x,10.37,-2.16),(3.58,2.35,1.14),(0,0,s*8))
        b(leg,'oxide' if s<0 else 'steel',(x,6.36,.22),(4.42,6.48,5.21))
        b(leg,'chipped' if s<0 else 'flaked',(x,6.65,-2.27),(4.24,4.61,1.12),(0,0,s*5))
        b(leg,'band',(x,4.27,.22),(4.83,1.41,5.42))
        b(leg,'coal',(x,1.08,-.75),(6.32,2.16,8.18))
        b(leg,'rust' if s<0 else 'steel',(x,2.45,-.86),(5.86,2.03,7.39))
        b(leg,'oxide',(x,1.91,-4.47),(6.01,2.29,1.61))
        for dx in (-1.4,1.4):
            b(leg,'steel',(x+dx,1.86,-5.24),(1.18,1.58,.69))
        m.rod(leg,'silver',(x+s*1.88,4.53,1),(x+s*2.51,10.53,1),.74)
    belt=m.bone('hip_frame','root',(0,15,0))
    b(belt,'oxide',(0,15.55,.36),(12.77,4.28,7.44))
    b(belt,'band',(0,15.51,.36),(13.45,1.82,7.85))
    b(belt,'stripe',(0,15.44,-3.76),(7.83,2.41,1.1))
    b(belt,'steel',(0,18.5,.44),(5.45,3.7,5.95))
    # A battered oil drum carried in an open frame of salvaged I-beams.
    drum=m.bone('barrel','root',(0,19.5,.73))
    b(drum,'rust',(0,24.77,.73),(11.15,13.34,7.56))
    b(drum,'chipped',(0,24.74,.73),(8.33,13.21,10.47))
    for y in (19,25.3,30.74):
        b(drum,'steel',(0,y,.73),(11.71,1.14,7.91))
        b(drum,'oxide',(0,y,.73),(8.95,1.23,10.96))
    b(drum,'vent',(0,24.38,6.42),(6.48,8.11,1.04))
    b(drum,'patina',(2.99,24.33,6.81),(1.83,12.42,1.97))
    for s,side in SIDES:
        beam=m.bone('girder_'+side,'root',(s*4.6,23.6,1.7))
        b(beam,'oxide',(s*5.25,24.96,.34),(1.32,15.89,6.6))
        for z in (-3,3.66):
            b(beam,'rust' if s>0 else 'steel',(s*5.11,25,z),(2.24,16.17,1.03))
        b(beam,'steel',(s*4.61,31.96,.47),(4.67,2.13,8.43))
    def plate(name,mat,center,size,roll,stud='steel'):
        part=m.bone(name,'root',center)
        b(part,mat,center,size,(0,0,roll))
        x,y,z=center
        w,h,d=size
        for s in (-1,1):
            dx,dy=s*(w/2-.75),s*(h/2-.73)
            a=radians(roll)
            b(part,stud,(x+dx*cos(a)+dy*sin(a),y+dy*cos(a)-dx*sin(a),z-d/2),(.77,.79,.54))
    plate('boiler_door','patina',(-1.92,26.73,-5.19),(7.9,7.63,1.38),-11)
    plate('breastplate','flaked',(3.24,27.41,-5.98),(5.22,5.35,1.24),14,'oxide')
    plate('belly_guard','rust',(-2.8,20.78,-5.17),(6.38,3.96,1.1),8)
    plate('shin_guard','patina',(4.4,16.22,-4.84),(3.88,4.63,.96),-17)
    b('boiler_door','vent',(-1.97,26.79,-6.03),(4.91,4.26,.54),(0,0,-11))
    b('breastplate','stripe',(3.32,27.19,-6.66),(4.06,1.8,.52),(0,0,14))
    wires=m.bone('wiring','root',(3,24,-4.95))
    m.cable(wires,'red',[(1.12,24.67,-5.24),(1.54,20.51,-6.22),(3.1,18.86,-6.09),
                        (5.68,20,-5.16),(5.49,24.47,-3.19)],.51)
    m.cable(wires,'coal',[(2.36,24.51,-5.04),(2.59,21.45,-6.7),(4.31,20.54,-6.31),
                         (5.92,22.61,-3.28)],.67)
    neck=m.bone('gearbox','root',(0,32.55,-1.34))
    b(neck,'band',(0,32.78,-1.32),(4.72,3.66,4.66))
    head=m.bone('head',neck,(0,33.63,-1.65))
    b(head,'oxide',(0,36.72,-1.63),(8.28,6.31,6.97),north='coal')
    b(head,'chipped',(0,39.78,-1.69),(8.82,1.64,7.66),(0,0,-4))
    b(head,'steel',(-1.37,40.79,-1.04),(3.82,1.29,3.66))
    b(head,'band',(0,34.33,-4.98),(7.95,1.8,1.92))
    b(head,'steel',(-.51,36.83,-5.33),(4.62,4.62,1.82),(0,0,45))
    b(head,'coal',(-.51,36.83,-6.19),(4.38,4.38,1.1))
    b(head,'eye',(-.51,36.83,-6.86),(3.93,3.93,.54))
    b(head,'rust',(-.43,39.3,-6.48),(6.96,1.02,2.44),(0,0,-9))
    b(head,'patina',(3.26,36.87,-5.24),(1.54,4.12,1.39))
    b(head,'vent',(-4.11,36.63,-1.69),(1.29,4.81,4.64))
    b(head,'steel',(4.25,36.98,-1.72),(1.38,3.42,3.52))
    b(head,'rust',(4.97,36.98,-1.72),(.86,2.21,2.13))
    # Short lifting chain terminating in an open, turned-in hook.
    arm=m.bone('crane','root',(-7.72,30.75,.24))
    b(arm,'rust',(-8.24,27.33,.24),(4.02,9,4.15))
    b(arm,'vent',(-8.26,27.34,-1.79),(2.66,4.22,.48))
    b(arm,'steel',(-8.24,23.64,.14),(4.34,2.76,4.66))
    b(arm,'oxide',(-8.23,23.64,-2.28),(2.48,2.49,1.17),(0,0,45))
    hook=m.bone('hook',arm,(-8.24,23,.02))
    for i in range(3):
        y=21.54-2.38*i
        for d in (-1,1):
            b(hook,'steel',(-8.24+d*(i!=1),y,.02+d*(i==1)),(.73,2.99,.74))
            b(hook,'oxide',(-8.24,y+d*1.38,.02),(.81 if i==1 else 2.64,.69,2.68 if i==1 else .82))
    b(hook,'stripe',(-8.21,14.74,.08),(4.63,2.93,3.27))
    b(hook,'steel',(-8.21,12.81,.08),(1.63,1.77,1.79))
    m.cable(hook,'rust',[(-8.21,12.26,0),(-9.87,10.9,-.64),(-9.78,8.59,-.96),
                        (-8.53,7.29,-2.24),(-6.91,8.1,-3.43),(-6.46,9.84,-3.72)],1.42)
    b(hook,'silver',(-6.5,10.04,-3.72),(1.14,1.64,1.14),(0,0,-12))
    plate('crane_shield','rust',(-8.08,31.2,-2.48),(5.23,5.38,1.32),-8)
    b('crane_shield','chipped',(-8.21,33.98,.06),(5.51,1.73,7.65),(0,0,-8))
    pipe=m.bone('pipe','root',(8.17,30.65,.24))
    b(pipe,'patina',(8.21,25.38,.27),(3.86,12.51,4.02))
    for y in (29.16,22.35):
        b(pipe,'rust',(8.21,y,.25),(4.76,1.69,4.97))
    b(pipe,'steel',(8.21,19.92,.23),(4.83,4,4.88))
    elbow=m.bone('elbow',pipe,(8.21,20.33,.25))
    b(elbow,'oxide',(8.21,16.04,-.87),(4.58,9.6,4.47),(-14,0,0))
    b(elbow,'patina',(8.21,12.92,-2.16),(4.96,5.01,5.15))
    b(elbow,'rust',(8.21,12.92,-5.32),(4.53,4.58,3.94))
    b(elbow,'steel',(8.21,12.92,-7.19),(5.69,5.73,1.79))
    b(elbow,'oxide',(8.21,12.92,-8.06),(4.59,4.61,.83))
    b(elbow,'void',(8.21,12.92,-8.54),(3.29,3.24,.44))
    plate('pipe_shield','steel',(8.29,30.96,-2.44),(4.98,6.83,1.43),5)
    b('pipe_shield','patina',(8.12,33.86,.23),(5.36,2.17,7.07),(0,0,5))
    golem_motion(m)
    m.save()


def rotate(point,pivot,angles):
    x,y,z=(v-p for v,p in zip(point,pivot))
    a,b,c=map(radians,(-angles[0],angles[1],-angles[2]))
    y,z=y*cos(a)-z*sin(a),z*cos(a)+y*sin(a)
    x,z=x*cos(b)+z*sin(b),z*cos(b)-x*sin(b)
    x,y=x*cos(c)-y*sin(c),y*cos(c)+x*sin(c)
    return tuple(v+p for v,p in zip((x,y,z),pivot))


def corners(m,part):
    for cube in m.bones[part].get('cubes',[]):
        for bits in product(range(2),repeat=3):
            v=[o+b*w for o,b,w in zip(cube['origin'],bits,cube['size'])]
            yield rotate(v,cube['pivot'],cube['rotation']) if 'rotation' in cube else v
    for key,bone in m.bones.items():
        if bone.get('parent')==part:
            yield from corners(m,key)


def scatter(m):
    # Final horizontal offsets, tumble angles and delayed pickup times.
    debris={
        'leg_left':      (-3,  2,( 12,-23, 68),.71),
        'leg_right':     ( 4,  4,(-14, 16,-65),.72),
        'hip_frame':     ( 0,  1,( -9, 22,  6),.79),
        'barrel':        ( 0,  4,( 14, -7, 10),.84),
        'girder_left':   (-5,  8,( 74, 11, 14),.88),
        'girder_right':  ( 7,  4,(-83, 14,-17),.87),
        'boiler_door':   (-6, -5,( 80, 14,-23),1.01),
        'breastplate':   ( 8, -6,(-76, 30, 14),1.06),
        'belly_guard':   (-2,-10,( 71, -6,-18),1.02),
        'shin_guard':    ( 3, -3,(-70, 14, 35),.92),
        'wiring':        (-1, -4,( 34, 21,-30),.96),
        'gearbox':       ( 1,-10,(-15, 23, 37),1.08),
        'crane':         (-9, -1,( 22,-18, 73),.91),
        'crane_shield':  (-9, -7,( 69, 16, 28),1.05),
        'pipe':          ( 9,  5,(-22, 20,-79),.94),
        'pipe_shield':   (11, -6,(-81, -8, 28),1.03)
    }
    assert set(debris)=={k for k,b in m.bones.items() if b.get('parent')=='root'}
    for i,(part,(dx,dz,tilt,pickup)) in enumerate(debris.items()):
        pivot=m.bones[part]['pivot']
        points=list(corners(m,part))
        impact=.41+.032*(i%5)
        # The corner nearest the ground changes as the part rolls.
        def floor(rot):
            return -min(rotate(p,pivot,rot)[1] for p in points)
        landing=floor(tilt)
        def mul(v,k):
            return tuple(x*k for x in v)
        poses=[(0,Z,Z)]
        for t,f,angle,lift in [(.09,.12,.06,1.4),(.23,.49,.42,1.19),
                               (impact-.065,.8,.78,.78),
                               (impact,.91,.91,0),(impact+.065,.97,1.04,.9),
                               (impact+.13,1,1,0),(pickup,1,1,0),
                               (pickup+.09,.91,.85,1.51),(pickup+.22,.42,.34,1.68),
                               (pickup+.31,0,-.045,.53),(pickup+.37,0,0,0)]:
            rot=mul(tilt,angle)
            progress=f*f if t<impact else f
            y=max(floor(rot),landing*progress)+lift
            if impact<=t<=pickup:
                y=floor(rot)+lift
            poses.append((t,(dx*f,y,dz*f),rot))
        poses.append((1.5,Z,Z))
        m.move(part,*[(t,pos) for t,pos,rot in poses])
        m.track(part,'rotation',*[(t,rot) for t,pos,rot in poses])


def golem_motion(m):
    chest=['barrel','girder_left','girder_right','boiler_door','breastplate','belly_guard',
           'wiring','crane_shield','pipe_shield','gearbox','crane','pipe']
    m.clip('idle',2)
    for name in chest:
        m.pulse(name,(.11,.39,.09))
    m.turn('gearbox',2,(0,0),(.62,-4),(.78,2),(.89,-3),(2,0))
    m.turn('hook',0,(0,-4),(.9,6),(2,-4))
    m.turn('elbow',0,(0,0),(1.1,-6),(2,0))
    m.turn('wiring',2,(0,-4),(1,6),(2,-4))
    m.clip('walk',1)
    for name in chest+['hip_frame','shin_guard']:
        m.move(name,*[(i/8,(.58*sin(i*pi/4),.54*(i%2),0)) for i in range(9)])
    for s,side in SIDES:
        leg='leg_'+side
        # Keep the supporting sole on the ground as the ankle rocks.
        pivot=m.bones[leg]['pivot']
        sole=list(corners(m,leg))
        steps=[]
        for i in range(17):
            a=i*pi/8
            rot=(16*s*cos(a),0,0)
            lift=.02+1.9*max(0,s*sin(a))-min(rotate(p,pivot,rot)[1] for p in sole)
            steps.append((i/16,rot,(0,lift,0)))
        m.track(leg,'rotation',*[(t,r) for t,r,p in steps])
        m.move(leg,*[(t,p) for t,r,p in steps])
        m.turn('pipe' if s>0 else 'crane',0,(0,-12*s),(.5,12*s),(1,-12*s))
    m.turn('hook',0,(0,4),(.15,9),(.65,-9),(1,4))
    m.turn('elbow',0,(0,-7),(.5,5),(1,-7))
    m.turn('gearbox',2,(0,0),(.25,4),(.75,-4),(1,0))
    m.clip('attack',.5)
    for part in chest:
        m.move(part,(0,Z),(.08,(.38,.33,.76)),(.2,(-.45,-.93,-2.18)),(.5,Z))
    m.track('crane','rotation',(0,Z),(.07,(22,0,9)),(.2,(-82,18,5)),(.27,(-66,8,6)),(.5,Z))
    m.turn('hook',0,(0,0),(.12,24),(.2,-21),(.32,-29),(.5,0))
    m.turn('pipe',0,(0,0),(.11,-19),(.2,23),(.5,0))
    m.turn('gearbox',0,(0,0),(.09,-7),(.2,14),(.5,0))
    m.clip('reassemble',1.5)
    for sub in ('hook','elbow'):
        m.turn(sub,0,(0,0),(1.5,0))
    scatter(m)


def crow():
    m=Relic('magnet_crow')
    b=m.box
    body=m.bone('breast','root',(0,3.87,.33))
    b(body,'coal',(0,3.48,.72),(3.87,3.37,5.32),(-8,0,0))
    b(body,'oxide',(0,3.81,.11),(3.44,3.74,4.63))
    b(body,'blade',(0,3.26,-1.96),(2.84,2.64,1.21),(-14,0,0))
    b(body,'patina',(0,2.95,-2.53),(1.25,1.25,.56),(0,0,45))
    b(body,'band',(0,5.31,.94),(3.99,1.32,4.44))
    tail=m.bone('tail',body,(0,3.88,2.43))
    for i in range(-2,3):
        b(tail,'blade' if i!=1 else 'oxide',(i*.71,3.85+.12*abs(i),3.81),
          (.79,.57,3.33-abs(i)*.51),(-9,i*9,0))
    neck=m.bone('neck',body,(0,5.02,-1.18))
    head=m.bone('head',neck,(0,5.41,-1.28))
    b(head,'coal',(0,6.34,-1.72),(3.96,3.18,3.29))
    b(head,'blade',(0,7.67,-1.64),(3.37,1.28,2.92))
    b(head,'rust',(0,8.31,-1.31),(2.33,.56,1.97))
    # Rearward swept split crest with a broken copper vane.
    b(head,'blade',(-.42,8.36,.02),(.77,.66,2.65),(-31,0,0))
    b(head,'patina',(.43,8.13,-.16),(.71,.57,2.12),(-23,0,0))
    beak=m.bone('magnet',head,(0,5.79,-3))
    b(beak,'red',(0,5.59,-3.56),(2.74,1.07,.98))
    b(beak,'oxide',(0,5.61,-3.23),(1.82,1.47,.73))
    for s,side in SIDES:
        b(head,'chipped' if s<0 else 'oxide',(s*1.95,6.37,-1.54),(.5,2.26,2.51))
        b(head,'steel',(s*2.18,6.22,-1.28),(.39,1.08,1.08),(45,0,0))
        b(head,'coal',(s*1.28,6.79,-3.21),(1.62,1.54,.82))
        b(head,'eye',(s*1.36,6.81,-3.69),(1.18,1.23,.4))
        b(head,'rust',(s*1.26,7.47,-3.43),(1.95,.42,1.19),(0,0,-s*15))
        b(beak,'red',(s*1.16,5.33,-4.26),(.91,1.01,1.62),(19,0,0))
        b(beak,'silver',(s*1.16,4.96,-5.07),(.95,1.08,.69),(19,0,0))
        # Spark shards stay inside the red pole until the snatch.
        flash=m.bone('arc_'+side,beak,(s*1.16,5.34,-4.25))
        b(flash,'spark',(s*1.16,5.34,-4.25),(.12,.53,.13),(0,0,s*27))
        b(flash,'spark',(s*1.16,5.34,-4.25),(.47,.12,.12),(0,0,s*27))
        foot=m.bone('claw_'+side,body,(s*.94,2.6,.69))
        m.rod(foot,'steel',(s*.94,2.6,.69),(s*1.27,.61,.97),.46)
        b(foot,'rust',(s*1.26,.79,.89),(.81,.75,.89))
        for finger in (-1,1):
            b(foot,'oxide',(s*1.26+finger*.34,.5,.28),(.45,.39,1.61))
            b(foot,'silver',(s*1.26+finger*.34,.32,-.47),(.41,.64,.49))
        # Raised in the bind pose. The outer flight feathers trail the wrist on downstrokes.
        upper=m.bone('wing_'+side,body,(s*1.71,4.75,.14))
        outer=m.bone('primaries_'+side,upper,(s*3.46,5.92,.68))
        b(upper,'oxide',(s*2.64,5.21,.79),(2.63,1.08,3.91),(0,0,-s*31))
        b(upper,'chipped',(s*2.71,5.5,-.66),(2.61,1.15,1.17),(0,0,-s*31))
        b(upper,'steel',(s*3.54,5.87,-1.12),(1.01,1.01,.61),(0,0,45))
        for i in range(4):
            b(upper,'blade',(s*(2.36+i*.31),4.67+i*.23,2.32+i*.13),
              (.55,.61,2.24+i*.17),(8,s*4,-s*23))
        b(outer,'patina' if s<0 else 'rust',(s*3.84,6.51,.86),
          (1.04,2.17,3.71),(0,0,s*22))
        for i in range(5):
            length=3.49-i*.27
            b(outer,'blade' if i!=3 else 'oxide',(s*(4.37-i*.12),7.37-i*.17,-.28+i*.85),
              (.78,length,.78),(-11-i*5,0,s*(23+i*2)))
        b(outer,'rust',(s*4.19,7,-.87),(.52,2.65,.53),(-11,0,s*23))
    crow_motion(m)
    m.save()


def crow_motion(m):
    for name,t,beats in [('idle',2,4),('walk',1,3)]:
        m.clip(name,t)
        fast=name=='walk'
        samples=beats*8
        def cycle(part,kind,func):
            m.track(part,kind,*[(t*i/samples,func(2*pi*i/8)) for i in range(samples+1)])
        cycle('breast','position',lambda a:(0,.81-.42*cos(a-.68),.13*sin(a)))
        cycle('breast','rotation',lambda a:((16 if fast else 2)+3*sin(a),0,0))
        cycle('neck','rotation',lambda a:((-12 if fast else 0)-2*sin(a),0,0))
        cycle('tail','rotation',lambda a:(9*cos(a-.52),0,0))
        for s,side in SIDES:
            cycle('wing_'+side,'rotation',lambda a:(0,0,s*(29-(49 if fast else 39)*cos(a))))
            cycle('primaries_'+side,'rotation',lambda a:(0,0,s*(30-37*cos(a-.82))))
            cycle('claw_'+side,'rotation',lambda a:((56 if fast else 19)+6*sin(a),0,0))
    m.clip('attack',.5)
    m.move('breast',(0,Z),(.08,(0,.91,.34)),(.2,(0,-.38,-2.05)),(.32,(0,.33,-1)),(.5,Z))
    m.turn('neck',0,(0,0),(.08,-13),(.2,27),(.5,0))
    m.turn('tail',0,(0,0),(.2,21),(.5,0))
    for s,side in SIDES:
        m.turn('wing_'+side,2,(0,0),(.1,-s*21),(.2,s*58),(.36,s*43),(.5,0))
        m.turn('claw_'+side,0,(0,0),(.2,-43),(.5,0))
    m.clip('snatch',.5)
    m.move('breast',(0,Z),(.12,(0,0,-1.11)),(.23,(0,.91,1.48)),(.34,(0,1.2,.93)),(.5,Z))
    m.turn('neck',0,(0,0),(.12,18),(.22,-26),(.31,-13),(.5,0))
    m.turn('magnet',0,(0,0),(.1,-8),(.17,14),(.24,-12),(.5,0))
    for s,side in SIDES:
        m.turn('wing_'+side,2,(0,0),(.12,s*53),(.27,-s*19),(.42,s*33),(.5,0))
        arc='arc_'+side
        m.move(arc,(0,Z),(.045,Z),(.09,(s*.36,-.44,-1.48)),(.19,(s*.9,-.23,-1.97)),
               (.23,(s*1.34,.32,-2.1)),(.28,Z),(.5,Z))
        m.track(arc,'scale',(0,(1,1,1)),(.045,(.01,)*3),(.1,(2.66,)*3),
                (.138,(.4,)*3),(.174,(3.11,)*3),(.23,(.01,)*3),(.29,(1,)*3),(.5,(1,)*3))
        m.turn(arc,2,(0,0),(.23,101*s),(.5,0))


def salvage():
    # Twisted pipe behind a split pinion with two loose fasteners.
    colors=dict(zip('.#dwrRotvgGisS',[None,'201820','3a2425','61352b','8a4a2a','b0603a',
        'd47a43','f0ad60','214641','2c7a71','68ac8a','48434a','87847b','d7c8a7']))
    sprite=[
        '..........####..',
        '.........#GGgs#.',
        '........#Ggv#i#.',
        '....###.#gv#.##.',
        '.##.#to#Gg#..#S#',
        '#to#RooR#go##si#',
        '.#oRtRRooRw##i#.',
        '..#oR###Ro#Gg#..',
        '##Rg#dw#rR##v#..',
        '#toR#dd#Roto#...',
        '#wrgo###rrw#.##.',
        '..#goRrRw#..#Si#',
        '.#GgrwoRgo#.#is#',
        '.#vr#dRw#r##si#.',
        '..##.#rw#.#si#..',
        '......##...##...']
    assert all(len(row)==16 for row in sprite)
    png(ROOT/'textures/item/scrap_salvage.png',[[colors[c] for c in row] for row in sprite])


if __name__=='__main__':
    mite()
    golem()
    crow()
    salvage()
