"""Build the Skyworks art. Run python -B tools/sky_art.py from the project root."""
from math import ceil, cos, pi, radians, sin
from clockwork_art import Model, ROOT, SIDES, Z, png

SPECS = {
    'kite_ray': (64,25.6,8,[]),
    'propeller_drone': (64,9.6,8,[]),
    'sky_salvager': (64,9.6,31.2,['hook']),
}

# Five steps for each material, from the contact shadow to the sunlit edge.
RAMPS = {k:v.split() for k,v in {
    'canvas':'997356 c8ad7b e3cea1 f4e6c4 fff8df fffff4',
    'silk':'79909a abc4c6 d1ded5 e8e9d8 fff8e7 fffef4',
    'oak':'47202a 693525 985831 c1844a e0a961 f7cf8a',
    'ash':'502c24 734525 a46937 d5a467 f2c88c ffe6b1',
    'brass':'502d22 905522 b87b25 e1a839 f7cb58 ffe897',
    'rope':'633921 916439 b3874c dfb678 f1d194 fff3c4',
    'hide':'321d29 4b2925 6b3e2d 915433 b67543 db9857',
    'boots':'221a27 32242b 453033 61423a 795549 af7950',
    'blue':'18283d 21415d 276582 3989a4 69b7c7 abdfdf',
    'slate':'141721 1c2430 2b3949 3e5367 688391 9cb0b4',
    'steel':'192635 364957 576b75 859ba7 b5c9ce f0faf7',
    'lens':'063456 087baf 10c6ed 61ebff b7faff f7ffff'
}.items()}


def paint(mat,x,y,w,h):
    base={'patch':'hide','planks':'oak','sail':'canvas','cuff':'canvas',
          'rib':'brass','fold':'silk','stripe':'canvas','buckle':'hide'}.get(mat,mat)
    grain=(17*x+37*y+9*x*y+13*w+7*h)%43
    if mat=='lens':
        dx=(x+.5)/w-.5
        dy=(y+.5)/h-.5
        r=dx*dx+dy*dy
        shade=1 if r>.21 else 2 if r>.145 else 3 if dy<.18 else 4
        if -.32<dx<-.05 and -.33<dy<-.08:
            shade=5
        if min(w,h)>=8:
            if r>.235:
                return RAMPS['slate'][1],False
            if r<.035 and shade!=5:
                shade=0
        return RAMPS['lens'][shade],shade>=2
    edge=min(x,w-1-x,y,h-1-y)
    highlight=(x==0 and w>1) or (y==0 and h>1)
    value=3+(grain<4)-(grain>39)
    if base in ('canvas','silk'):
        value=4-(grain%8<3)
        if y==h-1 and h>3:
            value=2
        if mat=='sail':
            # Reinforced trailing hem, with a blue band visible on both faces.
            if y==h-2:
                base,value='blue',3
            elif y==h-3:
                base,value='blue',4
            elif x==0:
                value=2+y%2
            elif y==1:
                value=5 if x%2==0 else 2
        if mat=='stripe' and h>=4 and y in (1,2):
            base,value='blue',4-y
        if mat=='cuff' and y>h*.68:
            base,value='hide',2 if y==h-1 else 4
        if mat=='fold' and w>=3:
            value=(2,4,5,3)[x%4]
    else:
        if not edge:
            value=4 if highlight else 2
            if min(w,h)>2 and (x==w-1 or y==h-1):
                value=1
        if base in ('oak','ash') and edge:
            value=2+((x if h>w else y)%2)+(grain<7)
        if base=='rope':
            value=(1,3,4,3)[(x+y)%4]
        if mat=='planks' and x%3==2:
            value=1
        if mat=='patch' and edge and x+y//2 < w*.63 and y>=h//2:
            value=5 if x==1 and y%2==0 else 3
            base='oak'
        if mat=='rib':
            value=4 if y==0 else 2 if y==h-1 else 3
        if mat in ('patch','buckle','rib') and min(w,h)>=4 and x in (1,w-2) and y in (1,h-2):
            base,value=('hide',1) if mat=='rib' else ('brass',4)
    return RAMPS[base][value],False


class Airframe(Model):
    def __init__(self,name):
        self.name=name
        self.n,self.width,self.height,self.extra=SPECS[name]
        self.bones,self.clips,self.tiles={},{},{}
        self.bone('root',None,Z)

    def atlas(self):
        # Reuse the same cut for matching faces. Give small lenses extra resolution.
        n=self.n
        for density in (2,1.75,1.5,1.25,1,.875,.75):
            def size(k):
                p=ceil(k*density)
                return p if p<=4 else 6 if p<=6 else 8 if p<=8 else 12 if p<=12 else 16
            tiles={}
            for (mat,w,h),face in self.tiles.items():
                if mat=='lens':
                    w=h=10 if self.name=='propeller_drone' else 6
                else:
                    w,h=size(w),size(h)
                tiles.setdefault((mat,w,h),[]).append(face)
            heights=[0]*n
            layout={}
            for key in sorted(tiles,key=lambda k:(-k[2],-k[1])):
                _,w,h=key
                v,u=min((max(heights[i:i+w]),i) for i in range(n-w+1))
                if v+h>n:
                    break
                heights[u:u+w]=[v+h]*w
                layout[key]=u,v
            else:
                break
        else:
            raise ValueError('Atlas full: '+self.name)
        tex=[[None]*n for _ in range(n)]
        glow=[[None]*n for _ in range(n)]
        for (mat,w,h),(u,v) in layout.items():
            for face in tiles[mat,w,h]:
                face.update(uv=[u,v],uv_size=[w,h])
            for y in range(h):
                for x in range(w):
                    color,lit=paint(mat,x,y,w,h)
                    tex[v+y][u+x]=color
                    if lit:
                        glow[v+y][u+x]=color
        for suffix,rows in [('',tex),('_glowmask',glow)]:
            png(ROOT/'textures/entity'/(self.name+suffix+'.png'),rows)

    def wave(self,bone,axis,amplitude,delay=0,offset=0):
        end=self.current['animation_length']
        self.turn(bone,axis,*[(end*i/16,offset+amplitude*sin(2*pi*(i/16-delay))) for i in range(17)])


def ray():
    m=Airframe('kite_ray')
    b=m.box
    m.bone('keel','root',(0,3.43,-2.6))
    b('keel','oak',(0,3,-2.52),(4.46,2.31,12.42))
    b('keel','canvas',(0,3.8,-3.55),(6.11,1.83,10.26))
    b('keel','ash',(0,4.8,-2.68),(2.32,.89,12.87))
    b('keel','blue',(0,1.88,-3.87),(3.5,1.16,7.71))
    b('keel','brass',(0,1.04,-4.74),(1.28,2.08,4.13))
    b('keel','oak',(0,6.07,-3.44),(.65,2.6,.76))
    b('keel','brass',(0,7.45,-3.44),(.94,.7,1.05))
    for z in (-6.78,-.21,2.57):
        b('keel','rib',(0,3.53,z),(3.34,3.91,.89))
    m.bone('head','keel',(0,3.57,-7.59))
    b('head','ash',(0,3.43,-8.95),(7.19,2.85,3.54))
    b('head','blue',(0,3.72,-10.39),(6.86,2.04,1.21))
    b('head','silk',(0,4.94,-9.05),(6.69,.69,3.93))
    b('head','brass',(0,4.42,-10.36),(1.12,1.98,1.78))
    for s,side in SIDES:
        # Lens pods and paired, forward-curving manta horns.
        b('head','rib',(s*2.38,3.66,-10.41),(2.73,2.47,1.72))
        b('head','slate',(s*2.38,3.66,-11.27),(2.27,2.09,.62))
        b('head','blue',(s*2.38,3.66,-11.66),(1.81,1.64,.51),north='lens')
        b('head','oak',(s*3.91,3.13,-9.68),(1.16,1.47,2.72))
        m.rod('head','ash',(s*3.88,3.03,-10.31),(s*4.81,2.61,-12.13),.87)
        b('head','brass',(s*4.78,2.59,-12.06),(1.07,.93,1.15))
        # Chords of the swept, tapering sail. Each group hinges at a full batten.
        stations=[(2.56,-8.8,3.91),(4.7,-8.34,3.36),(6.84,-7.71,2.52),
                  (8.98,-6.83,1.94),(11.12,-5.76,1.66),(13.26,-4.47,1.56),
                  (15.4,-3.05,1.81),(17.54,-1.49,2.14),(19.68,.47,2.73)]
        parent='keel'
        for start,end,section in [(0,3,'inner'),(3,6,'outer'),(6,8,'tip')]:
            x0,front,back=stations[start]
            panel=m.bone(section+'_'+side,parent,(x0*s,3.97,front))
            parent=panel
            for i in range(start,end):
                x,z1,z2=stations[i]
                nx,nz1,nz2=stations[i+1]
                fore=(z1+nz1)/2
                aft=(z2+nz2)/2
                b(panel,'sail',((x+nx)*.5*s,3.96,(fore+aft)/2),(nx-x,.43,aft-fore))
                m.rod(panel,'ash',(x*s,4.02,z1),(nx*s,4.02,nz1),.61)
                m.rod(panel,'rope',(x*s,3.95,z2),(nx*s,3.95,nz2),.27)
                if i%2==0 or i==start:
                    b(panel,'oak',(s*x,4.02,(z1+z2)/2),(.28,.61,z2-z1))
                    b(panel,'brass',(s*x,4.1,z1),(.78,.83,.93))
                if i in (2,5,7):
                    b(panel,'blue',(s*(nx-.39),3.98,(fore+aft)/2),(.47,.49,aft-fore))
            if start==0:
                # Short stays fasten to the wing root so the cords follow the inner spar.
                m.rod('keel','rope',(0,7.26,-3.44),(2.56*s,4.08,-8.76),.19)
                m.rod('keel','rope',(0,7.26,-3.44),(2.56*s,4.08,3.84),.19)
                m.rod(panel,'rope',(2.56*s,4.21,-8.73),(8.93*s,4.21,1.91),.16)
                m.rod(panel,'rope',(2.56*s,4.21,3.84),(8.93*s,4.21,-6.74),.16)
            if start==3:
                # A blue pennant on both sides of the sail.
                b(panel,'blue',(11.82*s,3.96,-2.36),(2.28,.52,2.28),(0,45,0))
                b(panel,'silk',(11.82*s,3.96,-2.36),(1.24,.57,1.24),(0,45,0))
                for i in (-1,1):
                    b(panel,'blue',((11.82+i*1.97)*s,3.96,-2.36),(.61,.49,.61),(0,45,0))
        b('tip_'+side,'brass',(s*19.58,3.96,1.6),(.73,.83,2.73))
    m.bone('tail','keel',(0,3.32,2.58))
    b('tail','oak',(0,3.31,5.13),(1.24,1.28,5.79))
    b('tail','brass',(0,3.31,7.55),(1.53,1.58,1.17))
    m.bone('rudder','tail',(0,3.32,7.61))
    b('rudder','ash',(0,3.31,10.09),(.85,.85,5.27))
    b('rudder','stripe',(0,4.81,10.96),(.46,3.19,3.13))
    b('rudder','canvas',(0,5.9,11.81),(.44,2.36,1.54))
    m.rod('rudder','oak',(0,3.48,8.54),(0,7.14,11.92),.46)
    b('rudder','blue',(0,3.34,10.41),(4.89,.29,1.3))
    for clip,duration,power in [('idle',2,.4),('walk',1,1)]:
        m.clip(clip,duration)
        m.pulse('keel',(0,.54,-.21))
        m.wave('keel',0,2.1*power,0,5 if clip=='walk' else 0)
        m.wave('tail',0,9*power,.25)
        m.wave('rudder',1,16*power,.44)
        for s,side in SIDES:
            for section,angle,phase in [('inner',10,0),('outer',17,.17),('tip',24,.31)]:
                m.wave(section+'_'+side,2,s*angle*power,phase)
    m.clip('attack',.5)
    m.move('keel',(0,Z),(.11,(0,.92,.69)),(.2,(0,-.71,-1.11)),(.31,(0,.1,-.46)),(.5,Z))
    m.turn('keel',0,(0,0),(.1,-8),(.2,12),(.5,0))
    for s,side in SIDES:
        for section,up,down,delay in [('inner',24,20,0),('outer',30,35,.015),('tip',32,29,.03)]:
            m.turn(section+'_'+side,2,(0,0),(.09+delay,-s*up),(.19+delay,s*down),(.34,-s*9),(.5,0))
    m.save()


def drone():
    m=Airframe('propeller_drone')
    b=m.box
    m.bone('lantern','root',(0,4.03,0))
    b('lantern','canvas',(0,4.12,0),(4.53,2.63,2.99))
    b('lantern','canvas',(0,4.12,0),(3.05,2.61,4.55))
    b('lantern','oak',(0,4.12,0),(3.85,2.65,3.83))
    for y in (2.74,5.5):
        b('lantern','rib',(0,y,0),(4.66,.54,3.09))
        b('lantern','brass',(0,y,0),(3.07,.52,4.66))
        b('lantern','brass',(0,y,0),(4.01,.5,4.01))
    for y in (2.28,5.97):
        b('lantern','planks',(0,y,0),(3.39,.6,3.32))
    b('lantern','blue',(0,6.32,0),(2.62,.46,2.62))
    b('lantern','brass',(0,6.72,0),(1.54,.58,1.55))
    b('lantern','blue',(0,7.07,0),(.87,.39,.87))
    m.bone('sting','lantern',(0,2.47,0))
    b('sting','slate',(0,1.98,0),(1.58,.94,1.69))
    b('sting','brass',(0,1.29,0),(.94,.95,.92))
    b('sting','steel',(0,.52,0),(.44,1.04,.41))
    m.bone('head','lantern',(0,4.11,-1.83))
    b('head','brass',(0,4.11,-2.2),(3.92,2.66,1.04))
    b('head','brass',(0,4.11,-2.19),(2.66,3.93,1.05))
    b('head','rib',(0,4.11,-2.27),(3.44,3.42,1.02))
    b('head','slate',(0,4.11,-2.69),(3.08,3.08,.72))
    b('head','slate',(0,4.11,-3.11),(2.69,2.69,.58),north='lens')
    for s,side in SIDES:
        for j in (1,-1):
            b('lantern','oak',(s*2.27,4.13,j*1.19),(.36,2.6,.35))
            b('lantern','brass',(s*2.39,4.12,j*1.19),(.22,.41,.46))
        b('lantern','ash',(s*1.24,4.11,2.31),(.39,2.68,.34))
        b('lantern','blue',(s*2.32,4.11,0),(.22,1.14,1.14),(45,0,0))
        m.rod('lantern','ash',(1.91*s,4.62,0),(3.07*s,5.82,0),.68)
        b('lantern','blue',(s*3.02,5.98,0),(1.32,1.39,1.35))
        b('lantern','brass',(s*3.02,6.54,0),(1.47,.55,1.49))
        b('lantern','steel',(s*3.02,7.05,0),(.46,.98,.47))
        rotor=m.bone('rotor_'+side,'lantern',(s*3.02,7.45,0))
        b(rotor,'brass',(s*3.02,7.55,0),(.78,.83,.76))
        for j in (-1,1):
            b(rotor,'silk',(s*3.02+j*.96,7.54,0),(1.24,.22,.68),(j*s*18,0,0))
            b(rotor,'blue',(s*3.02+j*1.55,7.54,0),(.28,.25,.68),(j*s*18,0,0))
    for clip,duration,turns in [('idle',2,3),('walk',1,4)]:
        m.clip(clip,duration)
        m.pulse('lantern',(0,.35 if clip=='idle' else .18,0))
        m.wave('lantern',0,3,0,0 if clip=='idle' else 17)
        m.wave('sting',0,9,.18)
        for s,side in SIDES:
            m.turn('rotor_'+side,1,*[(duration*i/(turns*6),i*s*60) for i in range(turns*6+1)])
    m.clip('attack',.5)
    m.turn('lantern',0,(0,0),(.09,14),(.2,-26),(.32,-13),(.5,0))
    m.turn('sting',0,(0,0),(.1,-10),(.2,-41),(.32,-16),(.5,0))
    m.move('lantern',(0,Z),(.09,(0,.36,.37)),(.2,(0,-.91,-1.3)),(.5,Z))
    m.save()


def salvager():
    m=Airframe('sky_salvager')
    b=m.box
    m.bone('hips','root',(0,12,0))
    m.bone('coat','hips',(0,13,0))
    b('hips','slate',(0,12.12,.12),(4.62,2.56,3.33))
    b('coat','patch',(0,17.14,0),(4.72,8.64,3.38))
    b('coat','canvas',(0,19.65,0),(5.02,4.15,3.64))
    b('coat','hide',(0,16.36,-1.78),(2.31,3.9,.49))
    b('coat','blue',(0,19.51,-1.87),(1.32,3.63,.54))
    for s,_ in SIDES:
        b('coat','boots',(s*1.72,18.57,-1.9),(.68,6.38,.48),(0,0,-s*5))
        b('coat','brass',(s*1.66,18.64,-2.18),(.89,.9,.32))
    m.rod('coat','hide',(-2.25,15.57,-2.19),(2.24,19.11,-2.19),.64)
    b('coat','brass',(.66,17.85,-2.52),(.87,.82,.22),(0,0,-36))
    b('hips','boots',(0,13.28,0),(5.18,1.43,3.93))
    b('hips','brass',(-.36,13.24,-2.09),(1.42,1.16,.55))
    b('hips','boots',(-.36,13.24,-2.39),(.66,.49,.15))
    b('hips','buckle',(-1.82,12.85,-1.87),(1.52,2.14,1.47))
    b('hips','oak',(-1.82,13.52,-2.6),(1.67,.79,.31))
    b('hips','brass',(-1.82,13.05,-2.81),(.45,.54,.31))
    # Two winds of line on the belt, a binding and a dangling end.
    m.bone('coil','hips',(1.76,14.15,-2.24))
    for radius,z in [(1.16,-2.47),(.72,-2.62)]:
        for j in range(8):
            a=j*pi/4
            b('coil','rope',(1.7+radius*cos(a),12.73+radius*sin(a),z),
              (.41,radius*.91,.45),(0,0,-45*j))
    b('coil','hide',(1.7,13.86,-2.64),(.67,1.1,.66))
    m.rod('coil','rope',(2.42,12.07,-2.43),(2.2,10.56,-2.26),.33)
    b('coil','brass',(2.16,10.42,-2.26),(.46,.47,.46))
    # Brass hinge and two tapering stacks of folded sailcloth.
    b('coat','oak',(0,18.87,2.26),(4.06,8.5,1.14))
    b('coat','brass',(0,21.94,3.05),(1.4,1.72,1.21))
    for s,side in SIDES:
        pack=m.bone('glider_'+side,'coat',(s*.94,21.86,2.93))
        for j in range(3):
            x=s*(1.05+j*.78)
            y=17.47+j*.94
            z=3.16-j*.24
            angle=s*(4+j*5)
            b(pack,'fold',(x,y,z),(1.31,11.14-j*1.12,1.63),(0,0,angle))
            b(pack,'blue',(x+s*(.35+j*.31),22.37+j*.33,z),
              (1.31,.74,1.72),(0,0,angle))
        m.rod(pack,'ash',(s*1.59,13.56,3.52),(s*3.64,23.57,3.52),.48)
        m.rod(pack,'rope',(s*.87,13.11,4.1),(s*2.07,21.51,4.1),.31)
        b(pack,'hide',(s*1.77,17.49,3.22),(3.04,1.08,2.25))
        b(pack,'brass',(s*1.73,17.49,4.43),(.89,.91,.35))
        b(pack,'brass',(s*3.64,23.57,3.53),(.66,.74,.76))
    # Aviator hood and mask. The scarf streams from the collar, separate from the gaze.
    b('coat','blue',(0,22,0),(5.53,1.54,4.23))
    b('coat','silk',(0,21.39,-1.1),(4.84,.61,2.27))
    m.bone('scarf','coat',(-2.02,22,1.02))
    b('scarf','blue',(-2.41,22.39,2.78),(1.62,.56,3.38),(-14,0,0))
    b('scarf','silk',(-2.41,22.71,4.08),(1.67,.62,.51))
    m.bone('head','coat',(0,22.69,-.25))
    b('head','boots',(0,25.97,-.24),(5.97,6.52,5.69))
    b('head','patch',(0,28.41,-.22),(6.54,3.75,6.08))
    b('head','hide',(0,30.27,-.16),(4.93,1.12,5.21))
    b('head','ash',(0,30.53,-.31),(.86,.92,5.18))
    b('head','blue',(0,26.81,-.2),(6.77,1.22,6.26))
    b('head','oak',(0,28.34,-3.21),(6.59,.65,1.61))
    b('head','slate',(0,24.25,-3.08),(3.16,2.03,1.23))
    b('head','brass',(0,26.77,-3.43),(1.13,.68,1.01))
    for j in (-1,0,1):
        b('head','steel',(j*.62,24.23,-3.78),(.32,1.17,.37))
    for s,side in SIDES:
        b('head','hide',(s*3.11,25.14,-.28),(1.06,3.48,2.63))
        b('head','brass',(s*3.64,25.64,-.22),(.52,1.89,1.87))
        b('head','rib',(s*1.61,26.74,-3.41),(2.94,2.75,1.12))
        b('head','slate',(s*1.61,26.74,-4.01),(2.48,2.28,.57))
        b('head','blue',(s*1.61,26.74,-4.47),(1.97,1.76,.54),north='lens')
        x=1.26*s
        thigh=m.bone(side+'_thigh','hips',(x,12.18,0))
        shin=m.bone(side+'_shin',thigh,(x,6.76,0))
        b(thigh,'slate',(x,9.45,.06),(2.21,5.41,2.82))
        b(thigh,'hide',(x,8.41,0),(2.32,.82,3.11))
        b(shin,'patch' if s<0 else 'canvas',(x,6.62,-.33),(2.19,1.96,2.57))
        b(shin,'boots',(x,3.86,0),(2.16,3.95,2.81))
        b(shin,'hide',(x,5.17,0),(2.33,1.2,3.22))
        b(shin,'brass',(x,5.14,-1.71),(.81,.67,.36))
        b(shin,'hide',(x,1.4,-.47),(2.34,2.12,3.94))
        b(shin,'boots',(x,.42,-.48),(2.41,.84,4.02))
        b(shin,'oak',(x,1.42,-2.11),(2.37,.99,.91))
        x=s*3.51
        arm=m.bone(side+'_arm','coat',(x,20.65,0))
        lower=m.bone(side+'_forearm',arm,(x,16.03,0))
        b(arm,'cuff',(x,18.65,0),(2.01,5.4,2.94))
        b(arm,'patch' if s<0 else 'blue',(x,20.93,0),(2.29,1.87,3.59))
        b(arm,'brass',(x,20.94,-1.88),(.92,.82,.31))
        b(lower,'hide',(x,14.06,0),(1.74,4.32,2.14))
        b(lower,'brass',(x,12.71,0),(1.96,.76,2.41))
        b(lower,'boots',(x,11.33,-.39),(1.96,2.06,2.65))
        b(lower,'oak',(x,11.23,-1.51),(1.74,.98,.67))
    # A telescoping line is scaled about its socket. The hook itself never scales.
    b('right_forearm','slate',(3.53,14.08,-1.64),(2.34,4.73,1.82))
    b('right_forearm','oak',(3.54,14.1,-2.62),(1.33,3.53,.61))
    for y in (12.21,15.92):
        b('right_forearm','rib',(3.53,y,-1.9),(2.45,.93,2.63))
    m.bone('reel','right_forearm',(3.51,14.09,-2.99))
    b('reel','rope',(3.51,14.09,-2.99),(1.95,1.96,.91))
    b('reel','brass',(3.51,14.09,-3.54),(.99,.99,.31))
    b('reel','steel',(3.51,14.09,-3.76),(.38,.81,.23))
    m.bone('line','right_forearm',(3.5,11.84,-2.35))
    b('line','rope',(3.5,11.34,-2.35),(.23,1,.23))
    m.bone('grapple','right_forearm',(3.5,10.84,-2.35))
    b('grapple','steel',(3.5,9.73,-2.35),(.51,2.63,.52))
    b('grapple','brass',(3.5,10.53,-2.35),(.88,.78,.84))
    for s,_ in SIDES:
        m.rod('grapple','steel',(3.5,8.54,-2.35),(3.5+s*.97,9.1,-2.35),.41)
        m.rod('grapple','steel',(3.5+s*.97,9.07,-2.35),(3.5+s*.98,10.21,-2.35),.37)
        b('grapple','steel',(3.5+s*.8,10.13,-2.35),(.57,.53,.42),(0,0,-s*22))
        m.rod('grapple','steel',(3.5,8.54,-2.35),(3.5,9.12,-2.35+s*.98),.41)
        m.rod('grapple','steel',(3.5,9.07,-2.35+s*.98),(3.5,10.18,-2.35+s*.98),.36)
        b('grapple','steel',(3.5,10.13,-2.35+s*.8),(.42,.53,.57),(s*22,0,0))
    m.clip('idle',2)
    m.pulse('coat',(0,.18,-.09))
    m.wave('scarf',0,9)
    m.wave('left_forearm',0,5,0,-5)
    m.wave('right_forearm',0,4,.15,-9)
    for s,side in SIDES:
        m.wave('glider_'+side,2,s*2.6,.16)
    m.clip('walk',1)
    m.gait('coat',1,6)
    m.wave('scarf',0,14)
    m.wave('coil',2,9)
    for s,side in SIDES:
        m.gait(side+'_arm',0,-s*18)
        m.gait(side+'_thigh',0,s*23)
        m.wave(side+'_forearm',0,9,.1,-16)
        m.turn(side+'_shin',0,(0,0),(.25,29 if s>0 else 0),(.5,0),(.75,29 if s<0 else 0),(1,0))
        m.wave('glider_'+side,2,s*4,.26)
    m.clip('attack',.5)
    m.turn('coat',1,(0,0),(.12,14),(.2,-25),(.5,0))
    m.turn('left_arm',0,(0,0),(.1,-44),(.2,-82),(.32,-66),(.5,0))
    m.turn('left_forearm',0,(0,0),(.1,-88),(.2,-9),(.33,-18),(.5,0))
    m.clip('hook',.5)
    # The shoulder drives the cast. Counter-rotate the elbow to keep the launcher level.
    m.turn('right_arm',0,(0,0),(.1,-68),(.17,-90),(.35,-87),(.43,-67),(.5,-17))
    m.turn('right_forearm',0,(0,0),(.1,-29),(.17,0),(.35,-3),(.43,-23),(.5,-73))
    m.turn('left_arm',0,(0,0),(.2,32),(.37,24),(.5,-58))
    m.move('coat',(0,Z),(.17,(0,-.36,-.76)),(.37,(0,-.35,-.64)),(.5,(0,-.87,1.65)))
    m.turn('reel',2,(0,0),(.16,0),(.24,220),(.34,540),(.39,540),(.5,0))
    payout=[(0,0),(.16,0),(.24,8),(.34,22),(.39,22),(.46,15),(.5,5)]
    m.track('line','scale',*[(t,(1,1+length,1)) for t,length in payout])
    m.move('grapple',*[(t,(0,-length,0)) for t,length in payout])
    m.save()


def cloth():
    palette=dict(zip('#duswWbortg',(
        '334658 5c8a9e 8ec9d8 b8ecf1 e9f7ef fffff9 69432b b57c42 e7b96c ffe4a1 61ebff').split()))
    rows=[
        '..........w.....',
        '.........sWs....',
        '.......##.w##...',
        '.....##ww##wu#..',
        '...##wWWwwWgsd#.',
        '..#wbbrwwgwWws#.',
        '.#uwsrtbwwgsus#.',
        '.#sWwwbtrbrsud#.',
        '.#uswWbrtbowd#..',
        '.#dswuowbrbud#..',
        '.#wwws#dusob#...',
        '.#sduWw###d#....',
        '..#uwswwsu#.....',
        '...##duud#......',
        '.....####.......',
        '................']
    assert all(len(row)==16 for row in rows)
    png(ROOT/'textures/item/aether_cloth.png',
        [[None if ch=='.' else palette[ch] for ch in row] for row in rows])


if __name__=='__main__':
    ray()
    drone()
    salvager()
    cloth()
