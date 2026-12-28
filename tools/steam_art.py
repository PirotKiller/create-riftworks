"""Generate the Steam Depths art with Python 3. Run python -B tools/steam_art.py."""
from math import ceil, cos, sin, pi
from clockwork_art import Model, ROOT, SIDES, Z, png


SPECS = {
    'boiler_golem': (64, 19.2, 35.2, ['vent']),
    'scald_eel': (64, 14.4, 8, []),
    'valve_imp': (64, 9.6, 14.4, ['steal'])
}

# Gradients run from crevice to glint. Keep steam white and fire orange off metal surfaces.
METALS = {k:v.split() for k,v in {
    'soot': '100f16 17171e 1c1c23 22232a 30323a 414550',
    'iron': '171820 22242b 30323a 3d4146 555c5c 838983',
    'steel': '171b22 28333d 394552 536171 79888b b3c2bd',
    'copper': '3a1b1c 6e3026 9e442b c96538 ee9151 ffce81',
    'oxide': '0f242b 173b40 205857 2d7b70 48a28c 8cd2af',
    'red': '350e1a 631522 9e2225 c7342b ef5340 ff9566',
    'hide': '26161b 44252a 672e24 87412b b36539 e09a54',
    'ivory': '474452 616474 88898e c2c3b7 e5e3cf fff4da'
}.items()}

# Face drawings mark only their light sources as emissive.
INK = dict(zip('#:xgCctB.RofwWbh',
    '10141b 303541 576067 85918c 65301e cc6535 f69b55 ffd28a 1f222a a31e18 f45b17 ffaa2b fff6bf e7ffff 73432f a74832'.split()))
ART = {
    'dial': [
        '..ccccc..', '.cBtttBc.', 'cBt:w:RRc', 'ctwwww:Rb', 'ctww:#wfb',
        'ctw##wwfb', 'cbww:wwfb', '.bfffffb.', '..bbbbb..'],
    'flame': [
        'RRoRRoRRR', 'RoooRooRo', 'Rofoooooo', 'offoofofo',
        'ofwfffffo', 'fwwffwwff', 'offfffRoo'],
    'lens': ['.oooo.', 'ofWWfo', 'fWWWWf', 'owwwwo', '.oooo.'],
    'ember': ['ooooo','ofwwf','offfo'],
    'vapor': ['gwwg','wWWw','wWWw','gwwg'],
    'hazard': ['xx##xx##','tC##tC##','C##tC##t','##tC##tC'],
    'zip': ['::::::::','#g#g#g#g','g#g#g#g#','::::::::'],
    'vent': ['#:::::#','#xxxxx#','#######','#xxxxx#','#######','#xxxxx#','#######'],
    'hot': ['RRoooooR','oofffffo','RRooooRR'],
    'hotspot': ['of','fo']
}


def texel(mat,x,y,w,h):
    if mat in ART:
        char = ART[mat][y][x]
        return INK[char], char in 'ofwW'
    base = {'tank':'iron', 'scale':'copper', 'flange':'oxide', 'seam':'steel',
            'pipe':'copper','thread':'iron','tread':'soot'}.get(mat,mat)
    edge = min(x,y,w-x-1,h-y-1)
    grain = (x*17+y*29+x*y*7+w*11+h*3)%41
    value = 3 + (grain<=3) - (grain>34)
    if mat in ('tank','scale','flange','seam'):
        if x==1 or y==1:
            value += 1
        if mat=='scale' and (x*2 + y + grain%4 < w or (x+y > w+h-6 and grain<27)):
            base,value = 'oxide',2+(grain%3)
        if mat=='tank' and y>h*.61 and grain<6:
            base,value = 'oxide',1+grain%2
        if mat=='tank' and w>8 and x==w//2:
            value=1
    if min(w,h)>1 and edge==0:
        value=4 if (x==0 or y==0) else 2
        if min(w,h)>3 and (x==w-1 or y==h-1):
            value=1
    if min(w,h)==1:
        value = 4 if x+y==0 else 2 if x+y==w+h-2 else 3
    if mat in ('tank','scale','flange','seam') and min(w,h)>=4:
        if x in (1,w-2) and y in (1,h-2):
            base,value = ('copper',4) if mat!='scale' else ('iron',2)
        if min(w,h)>=7 and x in (1,w-2) and y in (2,h-3):
            value=0
    if mat=='thread' and y%2:
        value=1
    if mat=='tread' and x%3==1:
        value=1
    if mat=='pipe' and w>=3:
        value = 5 if x==1 else 2 if x==w-1 else 3
    return METALS[base][min(value,5)],False


class Machine(Model):
    def __init__(self,name):
        self.name = name
        self.n,self.width,self.height,self.extra = SPECS[name]
        self.bones,self.clips,self.tiles = {},{},{}
        self.bone('root',None,Z)

    def atlas(self):
        # Share identical cuts of metal. Use spare space for denser swatches on small mobs.
        n=self.n
        for density in (2,1.75,1.5,1.25,1,.875,.75):
            def span(length):
                pixels=ceil(length*density)
                return pixels if pixels<=4 else 6 if pixels<=6 else 8

            sizes={}
            for key in self.tiles:
                mat,w,h=key
                sizes[key]=(len(ART[mat][0]),len(ART[mat])) if mat in ART else (span(w),span(h))
            heights=[0]*n
            layout={}
            for key in sorted(sizes,key=lambda k:sizes[k][::-1],reverse=True):
                mat=key[0]
                w,h=sizes[key]
                cut=mat,w,h
                if cut in layout:
                    continue
                v,u=min((max(heights[i:i+w]),i) for i in range(n-w+1))
                if v+h>n:
                    break
                heights[u:u+w]=[v+h]*w
                layout[cut]=u,v
            else:
                break
        else:
            raise ValueError('Atlas full: '+self.name)
        tex=[[None]*n for _ in range(n)]
        glow=[[None]*n for _ in range(n)]
        for (mat,w,h),(u,v) in layout.items():
            for y in range(h):
                for x in range(w):
                    rgb,lit=texel(mat,x,y,w,h)
                    tex[v+y][u+x]=rgb
                    if lit:
                        glow[v+y][u+x]=rgb
        for key,face in self.tiles.items():
            w,h=sizes[key]
            face.update(uv=layout[key[0],w,h],uv_size=[w,h])
        for suffix,rows in [('',tex),('_glowmask',glow)]:
            png(ROOT/'textures/entity'/(self.name+suffix+'.png'),rows)


def golem():
    m=Machine('boiler_golem')
    b=m.box
    m.bone('drum','root',(0,10,0))
    # Stepped pressure vessel, broad shoulder flange and a bolted ash door.
    b('drum','tank',(0,18.65,0),(11.5,16.5,7.6))
    b('drum','tank',(0,18.65,0),(9.7,16.4,10))
    b('drum','iron',(0,18.65,0),(7.9,16.3,11.13))
    for y in (11.3,20.1,26.18):
        metal='copper' if y!=20.1 else 'flange'
        b('drum',metal,(0,y,0),(11.89,1.36,8.24))
        b('drum',metal,(0,y,0),(10.2,1.33,10.48))
        b('drum',metal,(0,y,0),(8.33,1.31,11.72))
    b('drum','flange',(0,27.32,0),(8.78,1.62,8.42))
    b('drum','tank',(0,28.34,.2),(6.52,.96,6.8),up='vent')
    b('drum','soot',(0,15.83,-5.74),(8.18,7.42,1.02))
    b('drum','copper',(0,15.83,-6.28),(7.54,6.78,.68))
    b('drum','iron',(0,15.83,-6.7),(6.71,5.82,.61),north='flame')
    for x in (-2.4,-1.2,0,1.2,2.4):
        b('drum','iron',(x,15.74,-7.17),(.55,5.64,.54))
    for y in (13.36,18.34):
        b('drum','steel',(0,y,-7.17),(7.46,.77,.79))
    b('drum','iron',(0,11.01,-5.96),(5.22,1.77,.71),north='vent')
    b('drum','iron',(0,8.95,.07),(8.54,3.29,7.38))
    b('drum','steel',(0,9.14,-3.68),(4,1.55,.56),north='hazard')
    # The pilot sits under an overhanging rain hood, almost flush with the drum.
    m.bone('head','drum',(0,22.74,-5.16))
    b('head','soot',(0,22.61,-6.38),(7.18,4.58,2.68))
    b('head','steel',(0,20.67,-7.05),(4.8,1.53,1.84),north='vent')
    b('head','flange',(0,24.76,-6.87),(7.84,1.09,3.91))
    b('head','copper',(0,25.31,-6.78),(6.21,.52,3.47))
    for s,side in SIDES:
        x=1.87*s
        b('head','steel',(x,22.85,-7.86),(3.58,2.63,1.15))
        b('head','steel',(x,22.85,-7.87),(2.72,3.54,1.12))
        b('head','copper',(x,22.85,-8.43),(3.05,3.05,.74),north='dial')
        b('head','oxide',(s*3.65,22.14,-6.55),(.81,2.76,1.7))
        # Return pipes on either side of the furnace.
        b('drum','pipe',(s*4.67,16.51,-5.08),(1.17,9.46,1.32))
        for y in (12.64,17.72,20.33):
            b('drum','oxide',(s*4.67,y,-5.1),(1.54,1.13,1.71))
        b('drum','copper',(s*4.72,21.68,-4.82),(1.24,3,1.34))
        b('drum','iron',(s*4.62,23.21,-4.81),(1.51,1.24,1.62))
        b('drum','pipe',(s*4.51,19.94,5.1),(1.45,15.37,1.41))
        b('drum','oxide',(s*4.51,26.54,5.1),(1.8,1.67,1.8))
        b('drum','iron',(s*2.03,18.77,5.85),(3.8,9.4,.86),south='hot')
        hatch=m.bone('hatch_'+side,'drum',(3.95*s,18.77,6.68))
        b(hatch,'tank',(2.02*s,18.77,6.71),(3.89,9.5,.77),south='vent')
        b(hatch,'copper',(2.02*s,18.84,7.16),(3.98,1.26,.54))
        # Twin safety valves with hinged caps and a hot inner lining.
        x=6.27*s
        b('drum','seam',(x,25.63,1.33),(4.52,3.57,5.61))
        b('drum','oxide',(x,27.38,1.33),(4.27,1.38,4.31))
        b('drum','iron',(x,30.49,1.33),(3.46,6.31,3.5))
        b('drum','copper',(x,29.43,1.33),(3.73,.97,3.8))
        b('drum','seam',(x,33.1,1.33),(4.26,1.48,4.25),up='soot')
        b('drum','soot',(x,33.86,1.33),(3.11,.16,3.12),up='vapor')
        lid=m.bone('lid_'+side,'drum',(x,34.12,3.52))
        b(lid,'flange',(x,34.24,1.33),(4.49,.56,4.52))
        b(lid,'copper',(x,34.64,1.33),(2.44,.42,2.44))
        # The legs stay anchored to root while the heavy shell recoils.
        x=2.96*s
        leg=m.bone(side+'_leg','root',(x,9,0))
        foot=m.bone(side+'_boot',leg,(x,4.3,0))
        b(leg,'steel',(x,6.7,0),(4.13,5.84,4.38))
        b(leg,'copper',(x,6.7,0),(4.55,1.4,4.78))
        b(foot,'flange',(x,4.55,0),(4.89,3.04,5.7))
        b(foot,'steel',(x,4.81,-2.95),(3.65,2.8,1.09))
        b(foot,'copper',(x,4.8,-3.58),(1.99,1.54,.75))
        b(foot,'tank',(x,2.08,-.97),(5.46,2.93,7.54))
        b(foot,'tread',(x,.63,-1.12),(5.61,1.26,8.16))
        for off in (-1.25,1.25):
            b(foot,'steel',(x+off,1.97,-4.54),(2.16,1.68,1.37))
        # Screw-adjusted pipe wrenches with serrated moving jaws.
        x=7.43*s
        arm=m.bone(side+'_arm','drum',(x,23,0))
        b(arm,'tank',(x,22.33,-.22),(4.16,5.72,6.04))
        b(arm,'oxide',(x,23,-3.38),(3.62,3.55,1.36))
        b(arm,'copper',(x,23,-4.17),(2.26,2.21,.82))
        b(arm,'iron',(x,23,-4.73),(1.17,1.18,.48))
        b(arm,'steel',(x,18.1,-.32),(2.62,4.42,3.79))
        b(arm,'copper',(x,17.98,-.32),(3.16,1.25,4.12))
        clamp=m.bone(side+'_clamp',arm,(x,16.33,-.32))
        b(clamp,'tank',(x,14.6,-.74),(3.76,4.69,4.88))
        b(clamp,'oxide',(x,15.53,-.74),(3.98,1.05,5.19))
        b(clamp,'thread',(x,13.17,-3.36),(2.7,2.18,1.38))
        b(clamp,'copper',(x,11.83,-1.67),(4.09,1.46,4.49),north='hazard')
        b(clamp,'steel',(x+s*1.33,9.5,-1.4),(1.43,5.04,3.76))
        b(clamp,'iron',(x+s*1.24,7.38,-1.93),(1.6,1.83,4.37))
        b(clamp,'copper',(x+s*1.16,7.11,-4.13),(1.51,1.15,.57))
        jaw=m.bone(side+'_jaw',clamp,(x-s*1.43,11.41,-1.54))
        b(jaw,'iron',(x-s*1.45,9.75,-1.54),(1.33,4.26,3.86))
        b(jaw,'steel',(x-s*1.24,8.03,-1.74),(1.63,1.46,4.25))
        b(jaw,'copper',(x-s*1.14,8.07,-3.99),(1.36,.81,.52))
        for y in (8.96,9.81):
            b(jaw,'steel',(x-s*.68,y,-1.6),(.59,.42,3.86))
    m.clip('idle',2)
    m.pulse('drum',(0,.28,0))
    for s,side in SIDES:
        m.turn('lid_'+side,0,(0,0),(.67,0),(.75,-5),(.84,0),(1.55,0),(1.63,-3),(1.73,0),(2,0))
        m.turn(side+'_jaw',2,(0,0),(1,s*9),(2,0))
    m.clip('walk',1)
    m.gait('drum',1,4)
    m.move('drum',(0,Z),(.25,(0,-.48,0)),(.5,Z),(.75,(0,-.48,0)),(1,Z))
    for s,side in SIDES:
        m.gait(side+'_arm',0,-s*14)
        m.gait(side+'_leg',0,s*17)
        m.gait(side+'_boot',0,-s*17)
        m.move(side+'_leg',(0,Z),(.25,(0,.87 if s>0 else 0,0)),(.5,Z),(.75,(0,.87 if s<0 else 0,0)),(1,Z))
    m.clip('attack',.5)
    m.turn('drum',1,(0,0),(.1,-11),(.2,17),(.3,13),(.5,0))
    m.turn('right_arm',0,(0,0),(.09,-33),(.2,-79),(.3,-62),(.5,0))
    m.turn('right_clamp',0,(0,0),(.09,-51),(.2,-9),(.32,-4),(.5,0))
    m.turn('right_jaw',2,(0,0),(.12,32),(.2,-10),(.31,0),(.5,0))
    m.turn('left_arm',0,(0,0),(.2,19),(.5,0))
    m.clip('vent',.8)
    m.move('drum',(0,Z),(.16,(0,-1.08,.46)),(.23,(0,-.58,0)),(.58,(0,-.98,.23)),(.8,Z))
    for s,side in SIDES:
        m.turn('lid_'+side,0,(0,0),(.14,0),(.21,-107),(.29,-88),(.59,-93),(.74,0),(.8,0))
        m.turn('hatch_'+side,1,(0,0),(.15,0),(.23,104*s),(.59,96*s),(.8,0))
        m.turn(side+'_arm',2,(0,0),(.16,-s*22),(.27,-s*16),(.62,-s*19),(.8,0))
        m.turn(side+'_clamp',0,(0,0),(.17,-28),(.6,-24),(.8,0))
    m.save()


def eel():
    m=Machine('scald_eel')
    b=m.box
    m.bone('keel','root',(0,3,0))
    m.bone('head','keel',(0,3,-6.56))
    b('head','iron',(0,3.33,-7.86),(5.21,4.5,3.51))
    b('head','scale',(0,4.26,-9.19),(5.66,3.07,3.85))
    b('head','oxide',(0,5.73,-8.58),(4.38,1.02,3.96))
    b('head','copper',(0,3.56,-11.46),(4.53,1.78,2.51))
    b('head','scale',(0,4.36,-11.18),(3.12,.82,2.79))
    b('head','soot',(0,2.71,-10.79),(3.85,.44,3.3))
    m.bone('jaw','head',(0,1.47,-7.55))
    b('jaw','oxide',(0,1.01,-10.14),(4.34,1.06,4.87))
    b('jaw','copper',(0,.55,-10.39),(3.71,.63,4.08))
    b('jaw','soot',(0,1.48,-10.41),(3.82,.3,3.54))
    for s,side in SIDES:
        b('head','iron',(s*1.41,4.21,-12.23),(.7,.75,.99))
        b('head','soot',(s*2.76,4.48,-9.87),(.83,1.83,2.29))
        b('head','ember',(s*3.13,4.51,-10.22),(.52,1.03,1.64))
        b('head','copper',(s*2.71,5.29,-9.9),(1.63,.58,2.9),(-14,0,0))
        b('head','iron',(s*2.76,2,-8.14),(.79,2.28,2.12))
        b('head','copper',(s*3.21,2,-8.14),(.45,1.65,1.57))
        b('head','hotspot',(s*3.48,2,-8.14),(.19,.72,.76))
        for i in range(4):
            z=-12.14+i*.89
            b('head','ivory',(s*1.93,2.36,z),(.46,.99 if i==0 else .77,.41),(11,0,0))
            b('jaw','ivory',(s*1.79,1.75,z+.45),(.36,.81,.43),(-10,0,0))
        b('head','ivory',(s*.71,2.28,-12.22),(.49,.89,.47))
        b('jaw','ivory',(s*1.21,1.87,-12.23),(.48,.81,.4))
    # Each sleeve wraps around the previous coupling. Flex the chain at the joint centers.
    parent='keel'
    links=[]
    for i,(width,height) in enumerate([(5.53,6),(5.16,5.49),(4.41,4.87),(3.45,3.92),(2.46,2.85)]):
        start=-6.56+3.21*i
        z=start+1.55
        seg=m.bone('sleeve_'+str(i+1),parent,(0,3,start))
        parent=seg
        links.append(seg)
        b(seg,'iron',(0,3,start),(width*.82,height*.81,1.74))
        b(seg,'scale',(0,3,z),(width*.82,height,2.75))
        b(seg,'scale',(0,3,z),(width,height*.73,2.7))
        b(seg,'oxide' if i%2==0 else 'steel',(0,3,z+1.1),(width+.18,height*.78,.61))
        b(seg,'copper',(0,3,z+1.1),(width*.81,height+.02 if i else height,.63))
        b(seg,'iron',(0,3-height*.37,z),(width*.72,height*.25,2.79))
        # Folded dorsal fin with a rolled copper leading edge.
        y=3+height/2
        b(seg,'oxide',(0,y+.39,z+.64),(.54,1.51,2.6),(-18,0,0))
        b(seg,'copper',(0,y+1.06,z+1.03),(.72,.46,2.24),(-18,0,0))
        for s,side in SIDES:
            x=s*width/2
            b(seg,'soot',(x,3.04,z-.16),(.31,height*.49,2.07))
            for d in [-1,1]:
                b(seg,'hot',(x+.19*s,3.04+d*height*.104,z-.16),(.17,height*.126,1.52))
            if i==0:
                fin=m.bone('fin_'+side,seg,(x,2.17,z))
                b(fin,'scale',(x+1.28*s,2.15,z+.77),(3.21,.52,2.73),(0,-27*s,0))
                b(fin,'oxide',(x+2.72*s,2.37,z+2.44),(1.47,.46,3.37),(0,-21*s,0))
                m.rod(fin,'copper',(x+1.81*s,2.44,z+1.85),(x+3.27*s,2.44,z+1.85),.35)
    m.bone('fluke',parent,(0,3,9.49))
    b('fluke','iron',(0,3,9.57),(1.73,2.48,1.52))
    b('fluke','scale',(0,3,10.67),(.93,3.36,2.51))
    for s,_ in SIDES:
        b('fluke','oxide',(0,3+1.58*s,11.3),(.69,1.64,2.48),(s*24,0,0))
        b('fluke','copper',(0,3+2.21*s,11.38),(.86,.41,2.54),(s*24,0,0))
    for name,duration,cycles,amp in [('idle',2,1,.54),('walk',1,2,1)]:
        m.clip(name,duration)
        def wave(angle,phase):
            return [(duration*j/(12*cycles),angle*amp*sin(2*pi*(j/12-phase))) for j in range(12*cycles+1)]
        m.turn('keel',1,*wave(-7,0))
        m.pulse('keel',(0,.34 if name=='idle' else .14,0))
        for i,link in enumerate(links+['fluke']):
            m.turn(link,1,*wave(9+2.5*i,i*.184))
        for s,side in SIDES:
            m.turn('fin_'+side,2,*wave(18*s,.18))
        m.turn('jaw',0,(0,0),(duration*.46,5),(duration,0))
    m.clip('attack',.5)
    m.move('keel',(0,Z),(.09,(0,.33,1.13)),(.2,(0,.17,-1.43)),(.31,(0,.14,-.73)),(.5,Z))
    m.turn('jaw',0,(0,0),(.11,33),(.16,27),(.2,-3),(.3,1),(.5,0))
    for i,link in enumerate(links):
        s=1 if i<2 else -1
        m.turn(link,1,(0,0),(.1,s*14),(.2,-s*3),(.37,-s*8),(.5,0))
    m.save()


def imp():
    m=Machine('valve_imp')
    b=m.box
    m.bone('rig','root',(0,4.25,0))
    m.bone('vest','rig',(0,4.25,0))
    b('vest','thread',(0,5.96,0),(2,3.86,1.9))
    b('vest','iron',(0,4.44,0),(3.16,1.18,2.34))
    b('vest','flange',(0,6.72,0),(3.58,1.9,2.54))
    b('vest','copper',(0,6.62,-1.24),(1.54,1.53,.56),north='dial')
    b('vest','pipe',(0,7.96,0),(1.34,1.49,1.31))
    b('vest','hide',(0,4.9,0),(3.47,.55,2.53))
    b('vest','copper',(-.47,4.87,-1.32),(1,.68,.27))
    m.rod('vest','hide',(-1.4,7.52,1.33),(1.44,4.66,1.33),.56)
    m.bone('pouch','vest',(1.64,4.95,-.32))
    b('pouch','hide',(2.14,4.06,-.83),(1.99,2.24,1.97))
    b('pouch','soot',(2.14,5.16,-.83),(1.73,.24,1.7))
    b('pouch','copper',(2.14,3.21,-.83),(2.07,.34,2.05))
    m.bone('flap','pouch',(2.14,5.24,.19))
    b('flap','hide',(2.14,5.19,-.86),(2.13,.38,2.16))
    b('flap','hide',(2.14,4.82,-1.86),(2.08,.96,.35))
    b('flap','copper',(2.14,4.44,-2.07),(.78,.82,.23))
    b('flap','iron',(2.14,4.47,-2.2),(.36,.38,.16))
    # A pressure tank with offset brows, exposed porcelain teeth and pipe ears.
    m.bone('head','vest',(0,8.2,-.08))
    b('head','tank',(0,10,-.32),(5.75,3.49,3.76))
    b('head','tank',(0,10,-.32),(4.76,3.45,4.97))
    b('head','oxide',(0,10.92,-.32),(4.95,2.32,4.5))
    b('head','copper',(0,11.48,-.32),(5.93,.58,3.93))
    b('head','copper',(0,11.48,-.32),(4.91,.54,5.14))
    b('head','flange',(0,11.96,-.32),(3.69,.72,3.48))
    b('head','iron',(0,8.48,-.68),(4.2,1.08,3.91))
    b('head','soot',(0,9.99,-2.75),(4.9,2.21,.58))
    b('head','iron',(0,8.73,-2.77),(2.74,.87,.62),north='zip')
    b('head','copper',(0,8.24,-2.57),(2.48,.32,.71))
    b('head','copper',(0,9.59,-3.21),(.58,.58,.52),(0,0,45))
    for s,side in SIDES:
        b('head','lens',(1.24*s,10.03,-3.13),(1.52,1.27,.44),(0,0,-s*13))
        b('head','oxide',(1.37*s,10.73+.1*s,-3.2),(2.28,.47,.63),(0,0,-s*17))
        b('head','copper',(s*2.52,9.81,-2.34),(.52,1.93,1.02))
        b('head','steel',(s*2.87,10.26,-.52),(1.18,1.52,1.76))
        b('head','copper',(s*3.39,10.63,-.52),(1.26,.89,.99),(0,0,s*28))
        b('head','oxide',(s*3.98,10.98,-.52),(.51,1.23,1.26),(0,0,s*28),
          **{('east' if s>0 else 'west'):'vent'})
    # The red handwheel sits on a threaded valve stem. The spinner is off center.
    b('head','thread',(0,12.7,-.32),(1.11,1.11,1.11))
    m.bone('wheel','head',(0,13.32,-.32))
    for i in range(8):
        a=pi*i/4
        b('wheel','red',(3.12*cos(a),13.33,-.32+3.12*sin(a)),(.79,.76,2.82), (0,-45*i,0))
    for i in range(3):
        b('wheel','red',(0,13.28,-.32),(6.07,.48,.44),(0,60*i,0))
    b('wheel','red',(0,13.39,-.32),(1.77,.8,1.77))
    b('wheel','steel',(0,13.89,-.32),(1,.42,1))
    b('wheel','copper',(3.08,13.92,-.32),(.66,.79,.66))
    for s,side in SIDES:
        x=s*.98
        leg=m.bone(side+'_leg','rig',(x,4.37,0))
        shin=m.bone(side+'_shin',leg,(x,2.48,-.46))
        m.rod(leg,'steel',(x,4.4,0),(x,2.48,-.46),.68)
        b(shin,'copper',(x,2.48,-.46),(1,.88,1))
        m.rod(shin,'iron',(x,2.48,-.46),(x,.67,.22),.72)
        b(shin,'oxide',(x,1.14,.12),(1.13,.61,1.26))
        b(shin,'iron',(x,.39,-.39),(1.61,.78,2.48))
        b(shin,'copper',(x,.45,-1.52),(1.65,.66,.62))
        arm=m.bone(side+'_arm','vest',(s*2,7.03,0))
        b(arm,'seam',(s*2.16,7,0),(1.53,1.31,1.71))
        m.rod(arm,'copper',(s*2.2,7,0),(s*3.74,5.51,.01),.53)
        elbow=m.bone(side+'_elbow',arm,(s*3.74,5.51,.01))
        b(elbow,'oxide',(s*3.74,5.51,0),(1.08,1.08,1.18))
        m.rod(elbow,'steel',(s*3.74,5.51,0),(s*3.88,4.04,-1.46),.59)
        hand=m.bone(side+'_hand',elbow,(s*3.88,4.04,-1.46))
        b(hand,'copper',(s*3.88,4.04,-1.46),(1.09,.79,1.12))
        b(hand,'iron',(s*3.88,3.44,-1.88),(1.27,1.01,1.22))
        digits=m.bone(side+'_digits',hand,(s*3.88,3.18,-2.12))
        for j in (-1,0,1):
            x=s*(3.88+j*.52)
            tip=1.22+abs(j)*.32
            m.rod(digits,'copper',(x,3.22,-2.13),(x,tip,-2.81),.32)
            m.rod(digits,'ivory',(x,tip,-2.81),(x,tip-.39,-2.5),.31)
        m.rod(hand,'steel',(s*3.41,3.56,-2.12),(s*3.12,2.64,-2.91),.4)
    m.clip('idle',2)
    m.pulse('vest',(0,-.18,0))
    m.turn('vest',1,(0,0),(.45,0),(.55,-13),(.82,-13),(.96,5),(1.46,5),(1.65,0),(2,0))
    m.turn('wheel',1,(0,0),(.4,0),(.58,40),(.93,42),(1.08,-11),(1.76,-11),(2,0))
    for s,side in SIDES:
        m.turn(side+'_digits',0,(0,0),(.52,0),(.68,38),(.83,2),(.91,31),(1.14,0),(2,0))
    m.clip('walk',1)
    m.spin('wheel',1,720)
    m.turn('vest',1,*[(i/8,10*cos(i*pi/2)) for i in range(9)])
    m.turn('pouch',0,*[(i/8,19*cos(i*pi/2)) for i in range(9)])
    for s,side in SIDES:
        m.turn(side+'_arm',0,*[(i/8,-29*s*cos(i*pi/2)) for i in range(9)])
        m.turn(side+'_leg',0,*[(i/8,32*s*cos(i*pi/2)) for i in range(9)])
        m.turn(side+'_shin',0,*[(i/8,30*max(0,s*sin(i*pi/2))) for i in range(9)])
    m.clip('attack',.5)
    m.turn('vest',1,(0,0),(.09,17),(.2,-26),(.5,0))
    m.turn('left_arm',0,(0,0),(.11,-99),(.2,-54),(.3,-26),(.5,0))
    m.turn('left_digits',0,(0,0),(.12,-32),(.2,34),(.5,0))
    m.clip('steal',.5)
    m.turn('right_arm',0,(0,0),(.12,-60),(.2,-64),(.29,-24),(.33,-24),(.44,0),(.5,0))
    m.track('right_elbow','rotation',(0,Z),(.14,(0,0,22)),(.29,(-12,0,50)),
            (.33,(-12,0,50)),(.42,(0,0,10)),(.5,Z))
    m.turn('right_digits',0,(0,0),(.12,-24),(.2,72),(.29,68),(.33,82),(.41,8),(.5,0))
    m.turn('flap',0,(0,0),(.12,-95),(.31,-95),(.37,0),(.5,0))
    m.turn('rig',1,(0,0),(.2,13),(.3,0),(.37,80),(.43,236),(.5,360))
    m.spin('wheel',1,-720)
    m.save()


def crystal():
    palette=dict(zip('#pbgwWsyofrcCk',(
        '192534 345462 5791a0 98d1d4 d9f3ee fffff6 ffe2ac ffb758 ff8534 f3521d'
        ' 7d3226 df6836 ffad61 403036').split()))
    rows=[
        '........#.......',
        '.......#W#......',
        '......#WWw#.....',
        '.....#wWWwg#....',
        '....#gwWswgb#...',
        '...#ggwsyowb#...',
        '...#bwWyoogp#...',
        '...#gwsyofgp#...',
        '..#CrgwofyrcC#..',
        '..#rcCcrCCcrr#..',
        '...#prrCrkbp#...',
        '...#bgsyowbp#...',
        '....#gwsywb#....',
        '.....#gwwp#.....',
        '......#gb#......',
        '.......##.......']
    assert len(rows)==16 and all(len(row)==16 for row in rows)
    png(ROOT/'textures/item/pressure_crystal.png',
        [[palette[ch] if ch!='.' else None for ch in row] for row in rows])


if __name__=='__main__':
    golem()
    eel()
    imp()
    crystal()
