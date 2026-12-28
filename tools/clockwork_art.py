"""Build the Clockwork Realm art. Run with Python 3, standard library only."""
from pathlib import Path
from math import ceil, cos, sin, radians, hypot, atan2, degrees
import json
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/create_riftworks'
SPECS = {
    'gear_spider': (64, 16, 9.6, []),
    'rogue_automaton': (64, 11.2, 32, ['repair']),
    'spring_hound': (64, 14.4, 13.6, ['leap']),
    'governor': (128, 38.4, 64, ['slam', 'summon', 'overspeed'])
}


def png(path, rows):
    def chunk(name, data):
        return struct.pack('>I', len(data)) + name + data + struct.pack('>I', zlib.crc32(name + data))
    w, h = len(rows[0]), len(rows)
    raw = b''.join(b'\0' + b''.join(bytes.fromhex(p + 'ff') if p else bytes(4) for p in row) for row in rows)
    assert len(raw) == h * (1 + 4 * w)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
                     + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


# Five metals, enamel, recessed interiors and luminous glass.
RAMP = {k: v.split() for k, v in {
    'brass': '493016 8a6414 ae7921 d6a536 f3c65a ffe8a0',
    'copper': '4b2220 823b26 b04e2b e0663a f78a49 ffc17a',
    'iron': '17191e 26272a 323330 3f423d 626658 8b9080',
    'stone': '303435 494e48 6c716b 8b8e86 abb0a4 d8d7c0',
    'blue': '15212d 27374c 34536a 4e7892 87b2be c1e8eb',
    'patina': '102425 16433f 205c55 2c7a71 52a393 8bd5bd',
    'coal': '120f17 15141c 1d1d24 24252a 302d30 524348',
    'amber': 'e15b0a ff821b ffa41f ffce43 ffe980 fffff2',
    'teal': '088c91 1ddabb 3af9d0 69ffdc aaffee eeffff',
    'fire': 'bb2406 f54209 ff6514 ff8c1f ffc43d fff7a3',
    'dial': 'bd722b e39537 ffba50 ffdc80 ffeb9a fff9e4'
}.items()}
GLOW = {'fire', 'teal', 'amber', 'dial'}


def pixel(mat, x, y, w, h):
    # Light from top left. Dark rolled lips, peened rivets and scratches.
    base = {'vent': 'iron', 'patch': 'stone', 'boiler': 'brass',
            'rib': 'iron', 'band': 'brass', 'grill': 'iron'}.get(mat, mat)
    grain = (x * 43 + y * 13 + x * y * 7 + w * 3 + h) % 37
    rim = min(x, w-1-x, y, h-1-y)
    v = 3 + (grain < 4) - (grain > 31)
    if mat == 'dial':
        if rim == 0:
            return RAMP['brass'][2 if y>=4 else 4]
        if (x,y) in [(3,4),(4,3),(5,2),(3,5)]:
            return RAMP['iron'][0]
        if (x,y) in [(1,2),(3,1),(5,1)]:
            return RAMP['copper'][2]
        return RAMP['dial'][4]
    if base in GLOW:
        v = 3 if y == 0 else 2
        if w*h > 2 and x == w//3 and y == h//3:
            v = 5
        return RAMP[base][v]
    if rim == 0 and max(w,h) > 1:
        v = 4 if (x == 0 and w > 1 or y == 0 and h > 1) else 2
        if w > 2 and h > 2 and (x == w-1 or y == h-1):
            v = 1
    if mat == 'rib' and y % 3 == 1:
        v = 0
    if mat in ('grill', 'vent') and rim >= 1:
        v = (0, 1, 4)[(x if mat == 'grill' else y) % 3]
    if mat in ('patch', 'boiler', 'band') and rim:
        if mat == 'patch' and x + y//2 < w//2 and y > h//3:
            base, v = 'patina', 2 + grain % 3
        if mat == 'boiler' and (x < 3 or x >= w-3) and grain < 9:
            base, v = 'patina', 2 + grain % 3
        if mat == 'band' and y in (1, h-2):
            v = 1
        if grain == 30 and rim > 1:
            v = 1
    if min(w,h) >= 5 and x in (1,w-2) and y in (1,h-2):
        base, v = ('iron', 2) if base != 'iron' else ('brass', 3)
    if min(w,h) >= 7 and x in (1,w-2) and y in (2,h-3):
        v = 5
    return RAMP[base][v]


def write(path, obj):
    path.parent.mkdir(exist_ok=True, parents=True)
    path.write_text(json.dumps(obj, indent=2) + '\n', encoding='utf8')


def clean(seq):
    return [round(n, 4) for n in seq]


class Model:
    def __init__(self, name):
        self.name = name
        self.n, self.width, self.height, self.extra = SPECS[name]
        self.bones, self.clips, self.tiles = {}, {}, {}
        self.bone('root', None, (0,0,0))

    def bone(self, name, parent, pivot):
        assert name not in self.bones and (not parent or parent in self.bones)
        b = self.bones[name] = dict(name=name, pivot=clean(pivot))
        if parent:
            b['parent'] = parent
        return name

    def box(self, bone, material, center, size, rot=None, **faces):
        # Individual face UVs reuse sheet metal swatches, never lens pixels.
        x,y,z = size
        uv = {}
        for side,w,h in [('north',x,y),('south',x,y),('west',z,y),('east',z,y),('up',x,z),('down',x,z)]:
            mat = faces.get(side, material)
            key = (mat,7,7) if mat=='dial' else (mat, max(1,ceil(w)), max(1,ceil(h)))
            uv[side] = self.tiles.setdefault(key, {})
        cube = dict(origin=clean([a-b/2 for a,b in zip(center,size)]), size=clean(size), uv=uv)
        if rot:
            cube.update(pivot=clean(center), rotation=clean(rot))
        self.bones[bone].setdefault('cubes',[]).append(cube)

    def rod(self, bone, mat, a, b, thickness):
        # Bedrock Z rotation is clockwise when viewed in model coordinates.
        dx,dy,dz = [q-p for p,q in zip(a,b)]
        rot = (-degrees(atan2(dz,hypot(dx,dy))),0,degrees(atan2(dx,dy)))
        self.box(bone,mat,[(p+q)/2 for p,q in zip(a,b)],(thickness,hypot(dx,dy,dz),thickness),rot)

    def cog(self, bone, pos, r, depth, teeth=8, flat=False, mat='brass', hub='blue'):
        x,y,z = pos
        def add(u,v,offset,w,h,d,m,angle=0):
            if flat:
                self.box(bone,m,(x+u,y+offset,z+v),(w,d,h),(0,-angle,0) if angle else None)
            else:
                self.box(bone,m,(x+u,y+v,z-offset),(w,h,d),(0,0,-angle) if angle else None)
        add(0,0,0,1.5*r,1.04*r,depth,mat)
        add(0,0,0,1.04*r,1.5*r,depth*.98,mat)
        for i in range(teeth):
            angle = i*360/teeth
            u,v = cos(radians(angle)), sin(radians(angle))
            add(.83*r*u,.83*r*v,0,.34*r,3.2*r/teeth,depth*.9,mat,angle)
        add(0,0,depth*.51,r*.9,r*.9,depth*.26,'iron')
        add(0,0,depth*.65,r*.55,r*.55,depth*.28,hub)
        add(0,0,depth*.8,r*.23,r*.23,depth*.23,'brass')

    def clip(self, name, length):
        self.current = self.clips[name] = dict(loop=name in ('idle','walk'),animation_length=length,bones={})

    def track(self,bone,channel,*frames):
        assert bone in self.bones
        t = self.current['bones'].setdefault(bone,{})
        assert channel not in t and frames[0][0] == 0 and frames[-1][0] == self.current['animation_length']
        t[channel] = {str(round(time,4)):clean(value) for time,value in frames}

    def turn(self, bone, axis, *frames):
        self.track(bone,'rotation',*((t, [v if i==axis else 0 for i in range(3)]) for t,v in frames))

    def move(self, bone, *frames):
        self.track(bone,'position',*frames)

    def pulse(self, bone, delta):
        end = self.current['animation_length']
        self.move(bone,(0,Z),(end/2,delta),(end,Z))

    def spin(self,bone,axis,angle=360):
        end = self.current['animation_length']
        self.turn(bone,axis,*[(end*i/4,angle*i/4) for i in range(5)])

    def gait(self,bone,axis,v):
        self.turn(bone,axis,(0,v),(.25,0),(.5,-v),(.75,0),(1,v))

    def atlas(self):
        n = self.n
        tex = [[None]*n for _ in range(n)]
        glow = [[None]*n for _ in range(n)]
        heights = [0]*n
        for mat,w,h in sorted(self.tiles, key=lambda k:(-k[2],-k[1],k[0])):
            y,x = min((max(heights[i:i+w]),i) for i in range(n-w+1))
            assert y+h <= n, (self.name, mat, w, h, y)
            heights[x:x+w] = [y+h]*w
            self.tiles[mat,w,h].update(uv=[x,y],uv_size=[w,h])
            for j in range(h):
                for i in range(w):
                    tex[y+j][x+i] = pixel(mat,i,j,w,h)
                    if mat in GLOW and (mat != 'dial' or tex[y+j][x+i] in RAMP['dial']):
                        glow[y+j][x+i] = tex[y+j][x+i]
        for suffix,rows in [('',tex),('_glowmask',glow)]:
            png(ROOT / 'textures/entity' / (self.name+suffix+'.png'),rows)

    def save(self):
        self.atlas()
        assert 'head' in self.bones and list(self.clips) == ['idle','walk','attack'] + self.extra
        desc = dict(identifier='geometry.'+self.name,texture_width=self.n,texture_height=self.n,
                    visible_bounds_width=ceil(self.width/16)+1,visible_bounds_height=ceil(self.height/16)+1,
                    visible_bounds_offset=[0,self.height/32,0])
        geo = {'format_version':'1.12.0','minecraft:geometry':[dict(description=desc,bones=list(self.bones.values()))]}
        write(ROOT / 'geo/entity' / (self.name+'.geo.json'),geo)
        write(ROOT / 'animations/entity' / (self.name+'.animation.json'),dict(format_version='1.8.0',animations=self.clips))


Z = (0,0,0)
SIDES = [(-1,'left'),(1,'right')]


def spider():
    m = Model('gear_spider')
    b = m.box
    m.bone('carriage','root',(0,3,0))
    b('carriage','iron',(0,3.5,.4),(6,2,5))
    b('carriage','copper',(0,3.2,.6),(4.8,2.2,6))
    m.bone('crown','carriage',(0,5,.65))
    m.cog('crown',(0,5,.65),5,1.65,12,True)
    m.bone('ratchet','carriage',(0,6.6,.65))
    b('ratchet','copper',(0,6.6,.65),(2.4,.6,1.6))
    b('ratchet','brass',(0,7.15,.65),(1.1,.7,1.1))
    m.bone('head','carriage',(0,3.8,-3.2))
    b('head','iron',(0,3.9,-4.65),(4.8,2.7,2.9))
    b('head','brass',(0,4.12,-4.65),(3.65,3.55,2.75))
    b('head','band',(0,5.4,-5.85),(3.9,.55,1))
    for s,side in SIDES:
        b('head','copper',(s*2.22,4,-4.88),(1,1.95,1.75))
        b('head','coal',(s*.91,4.05,-6.13),(1.8,1.75,.6))
        b('head','amber',(s*.91,4.05,-6.5),(1.24,1.23,.38))
        b('head','amber',(s*1.99,4.2,-6.19),(.57,.65,.45))
        fang = m.bone('fang_'+side,'head',(s*1.3,3,-5.6))
        b(fang,'brass',(s*1.25,2.72,-6.1),(.73,1,1.4))
        b(fang,'iron',(s*1.05,2.06,-6.58),(.55,1.13,.55),(0,0,16*s))
        for i,(z,kz,tz) in enumerate([(-1.7,-4,-6.25),(-.55,-1.15,-2.1),(.95,1.9,2.8),(2.4,4.95,6.96)]):
            outer = i in (0,3)
            hip = (s*2.5,3.4,z)
            knee = (s*(5.28 if outer else 5.94),5.15 if outer else 5.65,kz)
            foot = (s*(6.3 if outer else 7.21),.54,tz)
            leg = m.bone('leg_'+side+str(i),'carriage',hip)
            shin = m.bone('tarsus_'+side+str(i),leg,knee)
            m.rod(leg,'iron',hip,knee,.79)
            b(shin,'copper',knee,(1.24,1.24,1.24))
            b(shin,'brass',(knee[0]+s*.62,knee[1],kz),(.25,.67,.67))
            m.rod(shin,'iron',knee,foot,.67)
            b(shin,'coal',foot,(.84,1.08,.93))
    m.clip('idle',2)
    m.pulse('carriage',(0,.22,0))
    m.turn('crown',1,(0,0),(.39,0),(.5,45),(.88,45),(1,90),(1.4,90),(1.5,135),(1.9,135),(2,180))
    m.turn('ratchet',1,(0,0),(.5,-90),(1,-180),(1.5,-270),(2,-360))
    for s,side in SIDES:
        m.turn('fang_'+side,2,(0,0),(.4,0),(.5,20*s),(.6,0),(1.7,0),(1.8,14*s),(2,0))
    m.clip('walk',1)
    m.spin('crown',1,180)
    m.spin('ratchet',1,-360)
    m.pulse('carriage',(0,.23,0))
    for s,side in SIDES:
        for i in range(4):
            phase = s*(-1)**i
            m.track('leg_'+side+str(i),'rotation',*[(j/8,(0,12*phase*s*cos(j*1.570796),
                    -s*16*max(0,phase*sin(j*1.570796)))) for j in range(9)])
            m.turn('tarsus_'+side+str(i),2,*[(j/8, s*19*max(0,phase*sin(j*1.570796))) for j in range(9)])
    m.clip('attack',.5)
    m.move('carriage',(0,Z),(.1,(0,-.6,.45)),(.2,(0,.8,-1.15)),(.31,(0,.4,-.6)),(.5,Z))
    for s,side in SIDES:
        m.turn('fang_'+side,2,(0,0),(.12,-38*s),(.2,22*s),(.28,15*s),(.5,0))
        m.turn('leg_'+side+'0',2,(0,0),(.11,-33*s),(.2,-6*s),(.5,0))
    m.save()


def automaton():
    m = Model('rogue_automaton')
    b = m.box
    m.bone('waist','root',(0,11,0))
    b('waist','iron',(0,12,0),(6,3.2,4))
    b('waist','band',(0,13.5,0),(6.3,1,4.3))
    b('waist','rib',(0,15,0),(3.65,3,3.5))
    m.bone('chassis','waist',(0,15,0))
    b('chassis','patch',(0,20.5,0),(6,9.5,4.6),south='vent')
    b('chassis','brass',(0,16.4,0),(6.55,1.1,5))
    b('chassis','stone',(0,24.7,-.44),(6.6,1.9,5.3))
    b('chassis','iron',(0,20.2,-2.36),(5,6,.52),north='coal')
    b('chassis','patina',(-1.5,22.95,-2.8),(2.45,.9,.6))
    for s,side in SIDES:
        b('chassis','brass',(s*2.67,20.2,-2.43),(.55,7,.62))
        b('chassis','copper',(s*1.1,21,2.5),(1.55,7,1.65))
        b('chassis','iron',(s*1.1,24.5,2.5),(1.72,1.55,1.8),up='vent')
        b('chassis','blue',(s*1.98,15.07,.15),(.83,2.2,1.4))
        thigh = m.bone(side+'_hip','waist',(1.62*s,11.48,0))
        shin = m.bone(side+'_knee',thigh,(1.62*s,6.5,0))
        b(thigh,'iron',(1.62*s,9.24,0),(2.1,4.76,2.6))
        b(thigh,'brass',(1.62*s,8.92,0),(2.34,.9,2.8))
        b(shin,'blue',(1.62*s,6.45,0),(2.36,2.2,2.4))
        b(shin,'brass',(1.62*s,6.44,-1.34),(1.6,1.55,.8))
        b(shin,'patch' if s<0 else 'stone',(1.62*s,4.04,0),(2.6,3.5,2.92))
        b(shin,'patina' if s<0 else 'copper',(1.62*s,3,0),(2.75,.8,3))
        b(shin,'iron',(1.62*s,1.18,-.56),(2.92,2.36,4.38))
        b(shin,'stone',(1.62*s,1.4,-2),(2.94,1.21,1.75))
    for name,x,y,r,metal in [('drive',-.76,19.35,1.52,'brass'),('pinion',.94,21.54,1.23,'copper')]:
        m.bone(name,'chassis',(x,y,-2.94))
        m.cog(name,(x,y,-2.94),r,.64,8,mat=metal)
    b('chassis','iron',(0,26,-1.06),(3.4,1.6,3.3))
    m.bone('head','chassis',(0,26.3,-1))
    b('head','iron',(0,28.25,-1.8),(4.6,4.55,4.12),south='vent')
    b('head','patch',(0,30,-1.8),(5.2,1.97,4.88))
    b('head','brass',(0,29.25,-3.94),(5.5,.62,1.16))
    b('head','coal',(0,28.38,-3.96),(4.5,1.2,.58))
    b('head','teal',(0,28.4,-4.29),(3.9,.58,.24))
    b('head','stone',(0,27.12,-3.84),(3.45,1.2,.87),north='grill')
    b('head','copper',(-2.46,28.65,-1.84),(.8,2.52,2.35))
    b('head','patina',(1.06,30.47,-3.85),(1.4,1.24,.94))
    m.bone('hammer','chassis',(-4.22,24,0))
    b('hammer','patch',(-4.2,23.8,0),(2.64,3.45,4.75))
    b('hammer','brass',(-4.2,22.25,0),(2.72,1,4.9))
    b('hammer','iron',(-4.24,19.84,0),(1.8,4.7,2.34))
    m.bone('maul','hammer',(-4.23,18.4,0))
    b('maul','copper',(-4.18,18,-.13),(2.34,2.65,2.71))
    b('maul','iron',(-4.14,14,-.64),(2.9,6.15,4.75),north='vent')
    for y in (11.65,16.25):
        b('maul','brass',(-4.13,y,-.64),(2.94,.9,5))
    for z in (-2.32,-.95,.42,1.75):
        b('maul','stone',(-4.17,10.52,z),(2.68,1.46,1.13))
    m.bone('tool_arm','chassis',(4,24,0))
    b('tool_arm','patina',(4.04,24,0),(2.25,2.89,3.3))
    b('tool_arm','copper',(4.05,20.9,0),(1.23,5.32,1.35))
    b('tool_arm','brass',(4.05,18.5,0),(2.09,2.09,2.46))
    m.bone('wrench','tool_arm',(4.05,18.55,0))
    b('wrench','blue',(4.05,16.44,0),(1,4.52,1.1))
    b('wrench','brass',(4.05,14.67,0),(1.92,1.57,1.65))
    for s,_ in SIDES:
        b('wrench','iron',(4.05+.68*s,13.39,0),(.57,1.5,1.35))
        b('wrench','copper',(4.05+.55*s,12.62,0),(.8,.51,1.33))
    m.clip('idle',2)
    m.pulse('chassis',(0,.32,-.21))
    m.turn('drive',2,(0,0),(.3,0),(.5,45),(.8,45),(1,90),(1.3,90),(1.5,135),(1.8,135),(2,180))
    m.spin('pinion',2,-180)
    m.turn('wrench',0,(0,0),(1,-10),(2,0))
    m.clip('walk',1)
    m.spin('drive',2,360)
    m.spin('pinion',2,-360)
    m.gait('chassis',1,5)
    for s,side in SIDES:
        m.gait(side+'_hip',0,21*s)
        m.turn(side+'_knee',0,(0,0),(.25,24 if s>0 else 0),(.5,0),(.75,24 if s<0 else 0),(1,0))
    m.gait('hammer',0,14)
    m.gait('tool_arm',0,-23)
    m.clip('attack',.5)
    m.turn('chassis',1,(0,0),(.11,14),(.2,-25),(.5,0))
    m.turn('hammer',0,(0,0),(.1,-134),(.2,-66),(.29,-48),(.5,0))
    m.turn('maul',0,(0,0),(.1,-35),(.2,-8),(.5,0))
    m.clip('repair',1)
    m.turn('tool_arm',0,(0,0),(.2,-40),(.8,-40),(1,0))
    # Swing the wrench medially in the shoulder's inclined coordinate frame.
    m.track('wrench','rotation',(0,Z),(.22,(0,0,81)),(.35,(0,0,92)),(.46,(0,0,78)),
            (.58,(0,0,91)),(.69,(0,0,80)),(.8,(0,0,88)),(1,Z))
    m.turn('drive',2,(0,0),(.25,0),(.35,45),(.46,45),(.58,90),(.69,90),(.8,135),(1,180))
    m.save()


def hound():
    m = Model('spring_hound')
    b = m.box
    m.bone('back','root',(0,6.7,1))
    b('back','iron',(0,7.05,.43),(3.66,3.15,8.54),east='vent',west='vent')
    b('back','brass',(0,7.6,-1.99),(4.13,3.85,4.3))
    b('back','patina',(0,8.66,-1.64),(4.34,2,3.96))
    b('back','blue',(0,7.58,3.35),(3.95,3.4,3.28))
    b('back','band',(0,9.03,3.42),(4.05,1.1,3.33))
    for z in (.53,1.39):
        b('back','copper',(0,7.22,z),(3.94,3.55,.45))
    m.bone('bellows','back',(0,9,.4))
    b('bellows','rib',(0,9.1,.62),(2.35,1.29,3.61))
    b('bellows','brass',(0,9.7,.6),(1,.5,3.83))
    b('back','copper',(0,9.11,-2.67),(3.23,3,2.53),(-24,0,0))
    m.bone('head','back',(0,9.46,-3.22))
    b('head','iron',(0,10.13,-4.36),(4,3.12,3.22))
    b('head','brass',(0,11.33,-4.26),(4.4,1.18,3.46))
    b('head','patina',(0,11.85,-4.35),(2.1,.42,3.39))
    b('head','brass',(0,9.55,-5.96),(2.86,1.16,2.26))
    b('head','coal',(0,9.8,-6.83),(1.96,.9,.72))
    m.bone('jaw','head',(0,8.9,-4.52))
    b('jaw','brass',(0,8.38,-5.71),(2.77,.65,2.69))
    for s,side in SIDES:
        b('head','copper',(s*1.65,12.02,-3.4),(1.07,2.66,1.04),(16,0,12*s))
        b('head','iron',(s*1.65,12.13,-3.96),(.62,1.69,.47),(16,0,12*s))
        b('head','amber',(s*1.44,10.54,-5.97),(1.12,.65,.46),(0,0,s*13))
        b('head','amber',(s*2,10.5,-5.49),(.28,.52,.9))
        b('head','copper',(s*2.05,9.54,-4.24),(.56,1.69,1.81))
        b('jaw','stone',(s*1.14,8.96,-6.64),(.38,.84,.42))
        for fore in (True,False):
            z = -2.37 if fore else 3.26
            x = s*2.46
            knee_z = z + (.52 if fore else -.85)
            label = ('front_' if fore else 'rear_') + side
            leg = m.bone(label,'back',(x,7.52,z))
            spring = m.bone('spring_'+label,leg,(x,5.9,knee_z))
            paw = m.bone('paw_'+label,spring,(x,3.15,knee_z))
            b(leg,'brass' if fore else 'patina',(x,7.42,z),(1.66,3.05,2.48))
            b(leg,'iron',(x+s*.84,7.6,z),(.5,1.9,1.95))
            b(leg,'copper',(x+s*1.1,7.6,z),(.26,.94,1))
            m.rod(leg,'iron',(x,7.32,z),(x,5.7,knee_z),1.16)
            b(spring,'blue',(x,4.5,knee_z),(.85,3.23,.88))
            for y in (3.14,5.96):
                b(spring,'iron',(x,y,knee_z),(1.92,.46,1.86))
            # A continuous square helix around the exposed blue piston.
            for turn in range(3):
                y = 3.31 + turn*.83
                b(spring,'copper',(x,y+.1,knee_z-.76),(1.78,.36,.38),(0,0,-11))
                b(spring,'copper',(x+.73,y+.31,knee_z),(.38,.36,1.7),(12,0,0))
                b(spring,'copper',(x,y+.52,knee_z+.76),(1.78,.36,.38),(0,0,11))
                b(spring,'copper',(x-.73,y+.73,knee_z),(.38,.36,1.7),(-12,0,0))
            m.rod(paw,'iron',(x,3.24,knee_z),(x,1.06,z),.99)
            b(paw,'iron',(x,.68,z-.38),(1.92,1.36,2.45))
            for offset in [-.46,.46]:
                b(paw,'brass',(x+offset,.5,z-1.48),(.77,1,.84))
    m.bone('tail','back',(0,8.18,4.54))
    m.rod('tail','copper',(0,8.17,4.44),(0,11.49,6.23),.62)
    b('tail','iron',(0,11.76,6.12),(1.2,2.38,2))
    b('tail','brass',(0,11.76,6.12),(1.4,2,2.09),east='dial',west='dial')
    m.clip('idle',2)
    m.pulse('bellows',(0,.32,0))
    m.turn('tail',1,(0,-12),(.45,15),(.8,-10),(1.35,16),(1.7,-5),(2,-12))
    m.turn('jaw',0,(0,0),(.55,10),(1,2),(1.5,8),(2,0))
    m.clip('walk',1)
    m.gait('tail',1,15)
    m.pulse('bellows',(0,.38,0))
    for s,side in SIDES:
        for fore in (True,False):
            leg = ('front_' if fore else 'rear_') + side
            p = s if fore else -s
            m.gait(leg,0,19*p)
            m.gait('paw_'+leg,0,-17*p)
            m.track('spring_'+leg,'scale',(0,(1,1,1)),(.25,(1,.68 if p>0 else 1,1)),
                    (.5,(1,1,1)),(.75,(1,.68 if p<0 else 1,1)),(1,(1,1,1)))
    m.clip('attack',.5)
    m.turn('jaw',0,(0,0),(.12,42),(.2,-4),(.35,4),(.5,0))
    m.move('back',(0,Z),(.1,(0,.16,.58)),(.2,(0,0,-1.14)),(.5,Z))
    m.clip('leap',.6)
    m.move('back',(0,Z),(.15,(0,-1.42,.5)),(.25,(0,.8,-.65)),(.42,(0,.54,-.7)),(.6,Z))
    m.turn('jaw',0,(0,0),(.15,5),(.29,36),(.47,30),(.6,0))
    for s,side in SIDES:
        for fore in (True,False):
            leg = ('front_' if fore else 'rear_') + side
            m.turn(leg,0,(0,0),(.15,0),(.28,-54 if fore else 49),(.47,-32 if fore else 30),(.6,0))
            m.track('spring_'+leg,'scale',(0,(1,1,1)),(.15,(1,.76,1)),(.25,(1,1.12,1)),(.6,(1,1,1)))
    m.save()


def governor():
    m = Model('governor')
    b = m.box
    m.bone('pelvis','root',(0,16,0))
    b('pelvis','iron',(0,17,0),(16,6,10),south='vent')
    b('pelvis','band',(0,18,0),(17,3,11))
    b('pelvis','blue',(0,20.5,0),(12,3.5,9))
    m.bone('boiler','pelvis',(0,20,0))
    b('boiler','iron',(0,31,.8),(20,21,13),south='vent')
    b('boiler','boiler',(0,39,0),(21,6,15))
    b('boiler','brass',(0,22.7,0),(20.8,4,14))
    b('boiler','patina',(0,24.58,0),(21,1.2,14.5))
    b('boiler','coal',(0,30.5,-6),(17,11.65,2))
    b('boiler','grill',(0,30.5,-7.1),(14,9,1))
    b('boiler','iron',(0,39.2,-7.48),(7,4.1,1.4))
    for i in range(-2,3):
        b('boiler','fire',(i*1.17,39.2,-8.25),(.58,2.7-abs(i)*.49,.45))
    m.bone('escapement','boiler',(0,30.4,-7.74))
    m.cog('escapement',(0,30.4,-7.74),4.8,1,12,mat='copper',hub='fire')
    m.bone('spindle','boiler',(0,42,0))
    b('spindle','blue',(0,51,0),(3.8,19,3.8))
    for y in (42.4,45,51.4,58.8):
        b('spindle','band',(0,y,0),(5.4,1.32,5.4))
    m.bone('head','boiler',(0,46.1,-1.45))
    b('head','iron',(0,47.92,-2.14),(8,7,7.5))
    b('head','boiler',(0,50.68,-2.35),(9.4,2.13,8.9))
    b('head','brass',(0,49.9,-6.85),(10,1.05,2))
    b('head','coal',(0,47.26,-6.18),(7.21,4.15,1.29))
    b('head','fire',(0,47.2,-6.87),(6.32,3.34,.53))
    for x in (-2,-1,0,1,2):
        b('head','iron',(x*1.16,46.48,-7.21),(.56,2.22,.56))
    for s,side in SIDES:
        b('head','copper',(s*3.72,47.44,-6.07),(1.24,4.84,2.7))
        b('head','brass',(s*4.12,47.98,-2.42),(1.24,3.4,3.88))
        b('head','brass',(s*1.81,49.25,-7.39),(4,.7,.57),(0,0,s*12))
    m.bone('rotor','boiler',(0,59,0))
    m.cog('rotor',(0,60,0),4.85,1.8,10,True)
    b('rotor','brass',(0,62.15,0),(2.8,1.48,2.8))
    for s,side in SIDES:
        # The lift link, outer strut and weight revolve as one assembly.
        link = m.bone('link_'+side,'rotor',(s*1.65,59.3,0))
        m.rod(link,'brass',(s*1.6,59.3,0),(s*12.92,53.76,0),1.55)
        m.rod(link,'iron',(s*2.3,55.3,0),(s*12.83,53.1,0),1.12)
        b(link,'copper',(s*3.16,58.45,0),(2.7,2.7,2.7))
        ball = m.bone('weight_'+side,link,(s*13.15,53.66,0))
        for w,d,h in [(9.6,6.8,6.2),(6.8,9.6,6.16),(6,6,9.6),(8.4,8.4,7.35)]:
            b(ball,'iron',(s*13.15,53.66,0),(w,h,d))
        b(ball,'band',(s*13.15,53.66,0),(9.89,2.3,7.45))
        b(ball,'band',(s*13.15,53.66,0),(7.45,2.2,9.89))
        b(ball,'copper',(s*13.15,53.66,-4.8),(3,3,1))
        b(ball,'fire',(s*13.15,53.66,-5.32),(1.68,1.68,.4))
        b(ball,'boiler',(s*13.15,58.44,0),(4.7,1.44,4.7))
        b(ball,'copper',(s*13.15,48.91,0),(3.52,1.27,3.52))
        b('boiler','copper',(s*6.45,34.2,7.5),(3.7,18,3.62))
        b('boiler','iron',(s*6.45,43.01,7.5),(4.45,3,4.42),up='vent')
        b('boiler','boiler',(s*9,30,-6.55),(3,11.63,3.5))
        b('boiler','patina',(s*6.9,39.12,-7.5),(4.69,3.4,1.3))
        b('boiler','brass',(s*6.9,39.12,-8.38),(2.45,2.45,.89),north='dial')
        b('boiler','copper',(s*5.94,21.44,-6.8),(4,2.7,2.81))
        door = m.bone('shutter_'+side,'boiler',(s*7.5,30.54,-9.48))
        b(door,'boiler',(s*3.86,30.54,-9.48),(7.56,11.29,1.71))
        b(door,'iron',(s*3.86,30.54,-10.43),(5.5,8,.6),north='vent')
        b(door,'patina',(s*3.86,30.54,-10.8),(6.66,2.35,.66))
        b(door,'brass',(s*.74,30.54,-10.59),(1.27,10.7,1.39))
        b(door,'copper',(s*1.55,30.54,-11.14),(2.22,3.66,.77))
        # Hatchlings sit behind the sliding shutters, then uncoil at the spawn cue.
        hatch = m.bone('brood_'+side,'boiler',(s*3.65,30,-8.98))
        m.cog(hatch,(s*3.65,30,-8.98),2.3,1.03,8,True)
        b(hatch,'iron',(s*3.65,29.79,-10.83),(2.35,1.7,1.4))
        for sign,_ in SIDES:
            b(hatch,'amber',(s*3.65+sign*.54,29.82,-11.58),(.64,.63,.52))
            for i in range(4):
                m.rod(hatch,'iron',(s*3.65+sign*1.17,30,-10.38+i*.95),
                      (s*3.65+sign*3.29,28.84,-10.89+i*1.31),.47)
        # Recess the mechanism so nothing pokes through the closed panels at rest.
        m.bones[hatch]['pivot'][2] += 4
        for cube in m.bones[hatch]['cubes']:
            cube['origin'][2] += 4
            if 'pivot' in cube:
                cube['pivot'][2] += 4
        thigh = m.bone(side+'_hip','root',(s*5.6,16,0))
        shin = m.bone(side+'_knee',thigh,(s*5.6,9,0))
        b(thigh,'iron',(s*5.6,13,0),(6,7.5,7))
        b(thigh,'copper',(s*5.6,12.4,0),(6.65,2.14,7.8))
        b(shin,'boiler',(s*5.6,7.44,0),(7.45,8,8.5))
        b(shin,'iron',(s*5.6,9.74,-4.4),(6.08,5.37,2.46))
        b(shin,'patina',(s*5.6,9.74,-5.8),(3.68,3.31,1.13))
        b(shin,'brass',(s*5.6,9.74,-6.58),(1.76,1.74,1))
        b(shin,'iron',(s*5.6,2,-1.28),(8.7,4,12.48))
        b(shin,'copper',(s*5.6,3.3,-1.28),(8.83,1.18,12.62))
        for j in (-1,0,1):
            b(shin,'stone',(s*5.6+j*2.64,1.8,-7.22),(2.36,2.73,2.83))
        arm = m.bone(side+'_arm','boiler',(s*14.15,38,.1))
        b(arm,'iron',(s*13.7,38,.1),(8.5,8.4,9.11))
        b(arm,'boiler',(s*14,40.2,.1),(9.54,6.48,10.84))
        b(arm,'patina',(s*14,37.4,.1),(9.64,1.56,11))
        b(arm,'band',(s*14,42.8,.1),(8.12,3.2,8.82))
        b(arm,'iron',(s*14,40.3,-5.64),(5.64,4.75,1.31))
        b(arm,'copper',(s*14,40.3,-6.34),(3.52,3.34,.99))
        b(arm,'brass',(s*14,40.3,-7),(1.86,1.86,.73))
        b(arm,'blue',(s*14,30,.1),(5.52,11,6.51))
        b(arm,'copper',(s*14,31,.1),(6.19,3.33,7.38))
        b(arm,'iron',(s*14,24,.1),(4.66,12,5))
        piston = m.bone('piston_'+side,arm,(s*14,29,0))
        b(piston,'brass',(s*14,29,-3.18),(2.33,8,1.64))
        hand = m.bone(side+'_hand',arm,(s*14,26,0))
        b(hand,'iron',(s*14,21.5,-.64),(8.43,9.62,9.8),north='grill')
        for y in (18.52,25.06):
            b(hand,'band',(s*14,y,-.64),(9,2.24,10.48))
        b(hand,'boiler',(s*14,15.5,-.64),(8.75,5.64,9.87))
        for j in (-1,0,1):
            b(hand,'iron',(s*14+j*2.85,13,-2.8),(2.64,6,6.81))
            b(hand,'copper',(s*14+j*2.85,13,-6.24),(2.45,3.5,.94))
        b(hand,'patina',(s*10.14,15.66,-.13),(2.67,5.66,4.83))
    governor_actions(m)
    m.save()


def governor_actions(m):
    m.clip('idle',2)
    m.spin('rotor',1)
    m.spin('escapement',2,-180)
    m.pulse('boiler',(0,.48,0))
    for s,side in SIDES:
        m.pulse('piston_'+side,(0,s*1.15,0))
        m.turn('link_'+side,2,(0,0),(1,-s*4),(2,0))
    m.clip('walk',1)
    m.spin('rotor',1)
    m.spin('escapement',2,-360)
    m.gait('boiler',1,4)
    for s,side in SIDES:
        m.gait(side+'_hip',0,s*16)
        m.gait(side+'_arm',0,-s*12)
        m.turn(side+'_knee',0,(0,0),(.25,18 if s>0 else 0),(.5,0),(.75,18 if s<0 else 0),(1,0))
        m.pulse('piston_'+side,(0,-1.7,0))
    m.clip('attack',.5)
    m.turn('boiler',1,(0,0),(.12,-19),(.2,24),(.32,18),(.5,0))
    m.turn('right_arm',0,(0,0),(.1,-32),(.2,-86),(.31,-79),(.5,0))
    m.move('right_hand',(0,Z),(.12,(0,2,0)),(.2,(0,-4,0)),(.34,Z),(.5,Z))
    m.clip('slam',.9)
    m.move('boiler',(0,Z),(.35,(0,.75,0)),(.68,(0,.75,0)),(.8,(0,-1,0)),(.9,(0,-4,0)))
    for s,side in SIDES:
        m.turn(side+'_arm',0,(0,0),(.23,-54),(.56,-128),(.68,-132),(.79,-91),(.86,-38),(.9,0))
        # The fingers start at y=10. Four units of body drop plus six of hydraulic stroke.
        m.move(side+'_hand',(0,Z),(.54,(0,2,0)),(.72,Z),(.86,(0,-2,0)),(.9,(0,-6,0)))
        m.move('piston_'+side,(0,Z),(.72,Z),(.9,(0,-4,0)))
    m.clip('summon',1.25)
    m.turn('escapement',2,(0,0),(.35,45),(.78,225),(1,410),(1.25,720))
    for s,side in SIDES:
        m.move('shutter_'+side,(0,Z),(.16,(0,0,-1)),(.49,(s*7.47,0,-1)),(1.25,(s*7.47,0,-1)))
        m.turn(side+'_arm',2,(0,0),(.36,-s*18),(1.25,-s*14))
        brood = 'brood_'+side
        m.move(brood,(0,Z),(.32,Z),(.65,(0,0,-6)),(1,(0,.5,-9)),(1.25,(s*2,-1,-13)))
        m.turn(brood,1,(0,0),(.4,0),(.75,s*180),(1.1,s*360),(1.25,s*360))
        m.track(brood,'scale',(0,(.1,.1,.1)),(.3,(.1,.1,.1)),(.6,(.65,.65,.65)),(1.25,(1,1,1)))
    m.clip('overspeed',1.5)
    m.turn('rotor',1,(0,0),(.25,30),(.5,120),(.75,300),(1,600),(1.25,1020),(1.5,1620))
    m.move('boiler',*[(i/20,(((-1)**i)*min(i,30-i)*.054, .46*(i%2),0)) for i in range(31)])
    for s,side in SIDES:
        m.turn('link_'+side,2,(0,0),(.4,0),(1.24,-17*s),(1.5,-14*s))
        m.turn(side+'_arm',2,(0,0),(.4,-s*6),(1.2,-s*19),(1.5,0))


def icons():
    ink = {k:v for k,v in zip('#bgtwCrcsoaHBX',
              '271f23 80521d d6a536 f6c951 fff0a2 923420 e0663a ff9226 ffdb58 39506a 739db0 c2e1dc 3f423d 1c2a38'.split())}
    sprites = {
        'precision_gear': [
            '......####......',
            '..##..#wt#..##..',
            '.#wt##gtgg##tg#.',
            '.#tgtwtwwggtgb#.',
            '..#gtb####gbg#..',
            '..#tb#HHaa#bg#..',
            '##gt#HaXXao#gg##',
            '#wtw#HX##Xo#gtg#',
            '#tgg#aX##Xo#gbb#',
            '##bg#aaXXoo#gb##',
            '..#gg#aooo#bg#..',
            '..#tgg####ggb#..',
            '.#gtgggggbbggb#.',
            '.#gb##bggb##bb#.',
            '..##..#gb#..##..',
            '......####......'],
        'mainspring_key': [
            '.........####...',
            '........#wttg#..',
            '.......#wt##gb#.',
            '.......#tg#.bg#.',
            '........#gg#gb#.',
            '.......##twtb##.',
            '......#gtgttgtg#',
            '.....#wgg#gg#bg#',
            '....#wtb##tb##g#',
            '.###wtb#.#gggb#.',
            '#wtgtb#...####..',
            '#tgtgb#.........',
            '.#gb#gb#........',
            '#tg#.#b#........',
            '#gb#..#.........',
            '.##.............'],
        'governor_flywheel': [
            '.....######.....',
            '...##ccsscc##...',
            '..#cssrrrrssc#..',
            '.#csX##gg##Xsc#.',
            '.#sXgt.gb.bgXc#.',
            '#cr#.tgXXgb.#rc#',
            '#sr#..#tt#..#rc#',
            '#srggXtsggXggrc#',
            '#crbbXggbbXbbrc#',
            '#cr#..#bb#..#rc#',
            '#cr#.gbXXgb.#rc#',
            '.#cXgb.gb.gbXc#.',
            '.#rcX##gb##Xcr#.',
            '..#rccrrrrccr#..',
            '...##rrccrr##...',
            '.....######.....']
    }
    for name,rows in sprites.items():
        assert len(rows)==16 and all(len(row)==16 for row in rows), name
        png(ROOT / 'textures/item' / (name+'.png'),[[ink.get(p) for p in row] for row in rows])


if __name__ == '__main__':
    spider()
    automaton()
    hound()
    governor()
    icons()
