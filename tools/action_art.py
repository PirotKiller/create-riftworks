"""Render the six CurseForge action loops. Run python -B tools/action_art.py.
Needs FFmpeg on PATH and the project's cached Create dependency for the shaft.
Only reads source assets. The art generators' export functions are never run.
"""
import sys
sys.dont_write_bytecode = True
import json
import math
import struct
import subprocess
import zipfile
from functools import lru_cache
from pathlib import Path
from clockwork_art import ROOT, Z, png
from rust_art import rotate

OUT = ROOT.parents[4] / 'docs/curseforge/img/action'
BG = b'\x0d\x0d\x0d'
ONE = (1, 1, 1)
AXES = ((1,0,0), (0,1,0), (0,0,1))
FF = ['ffmpeg', '-hide_banner', '-loglevel', 'error']


def read_png(data):
    w, h = struct.unpack('>II', data[16:24])
    raw = subprocess.check_output(FF + ['-i','pipe:0','-f','rawvideo','-pix_fmt','rgba','-'],
                                  input=data)
    assert len(raw) == w*h*4
    return [list(struct.iter_unpack('4B',raw[i:i+w*4])) for i in range(0,len(raw),w*4)]


def texture(name):
    return read_png((ROOT / 'textures' / (name+'.png')).read_bytes())


def tile(image, uv, glow=None):
    x,y = uv['uv']
    w,h = uv['uv_size']
    assert w>0 and h>0 and y+h<=len(image) and x+w<=len(image[0])
    return tuple(tuple((*image[j][i][:3], bool(glow and glow[j][i][3]))
                       for i in range(x,x+w)) for j in range(y,y+h))


@lru_cache(8192)
def lit(tex, level):
    return [[bytes(min(255,round(c*(1.12 if glow else level/32))) for c in (r,g,b))
             for r,g,b,glow in row] for row in tex]


# Bedrock coordinates, with the camera on the north (-Z) side.
def add(a,b):
    return a[0]+b[0], a[1]+b[1], a[2]+b[2]


def sub(a,b):
    return a[0]-b[0], a[1]-b[1], a[2]-b[2]


def mul(a,f):
    return a[0]*f, a[1]*f, a[2]*f


def vec(mat,point):
    a,b,c,_ = mat
    x,y,z = point
    return (x*a[0]+y*b[0]+z*c[0], x*a[1]+y*b[1]+z*c[1], x*a[2]+y*b[2]+z*c[2])


def apply(mat,point):
    return add(mat[3],vec(mat,point))


def matrix(parent,pivot,angles,shift=Z,scale=ONE):
    # Use the same Euler conventions as the Rust Wastes model generator.
    if angles == Z and scale == ONE:
        return parent if shift == Z else (*parent[:3],apply(parent,shift))
    basis = [mul(vec(parent,rotate(a,Z,angles)),s) for a,s in zip(AXES,scale)]
    result = (*basis,Z)
    return (*basis, sub(apply(parent,add(pivot,shift)), vec(result,pivot)))


def camera(yaw,elev):
    a,b = map(math.radians,(yaw,elev))
    c,s,t,h = math.cos(a),math.sin(a),math.cos(b),math.sin(b)
    return (c,-s*h,-s*t),(0,-t,h),(-s,-c*h,-c*t),Z


# Indices of the top left, top right and lower left corners in a cuboid.
FACES = {'north':(2,3,0), 'east':(3,7,1), 'south':(7,6,5),
         'west':(6,2,4), 'up':(6,7,2), 'down':(0,1,4)}


def box(origin,size,maps,cube=None):
    pts = [tuple(origin[k]+size[k]*((i>>k)&1) for k in range(3)) for i in range(8)]
    if cube and 'rotation' in cube:
        pts = [rotate(p,cube['pivot'],cube['rotation']) for p in pts]
    return pts, [(FACES[key],value) for key,value in maps.items()]


@lru_cache(None)
def model(name):
    geo = json.loads((ROOT/f'geo/entity/{name}.geo.json').read_text())['minecraft:geometry'][0]
    image = texture('entity/'+name)
    mask = texture('entity/'+name+'_glowmask')
    bones = []
    for b in geo['bones']:
        boxes = []
        for cube in b.get('cubes',[]):
            maps = {k:tile(image,v,mask) for k,v in cube['uv'].items()}
            boxes.append(box(cube['origin'],cube['size'],maps,cube))
        bones.append((b['name'],b.get('parent'),b['pivot'],boxes))
    anim = json.loads((ROOT/f'animations/entity/{name}.animation.json').read_text())['animations']
    for clip in anim.values():
        for bone in clip['bones'].values():
            for channel,keys in bone.items():
                bone[channel] = sorted((float(t),tuple(v)) for t,v in keys.items())
    return bones,anim


def blend(a,b,f):
    return add(a,mul(sub(b,a),f))


def sample(keys,t):
    t0,v = keys[0]
    if t <= t0:
        return v
    for t1,w in keys[1:]:
        if t <= t1:
            return blend(v,w,(t-t0)/(t1-t0))
        v,t0 = w,t1
    return v


def pose(name,view,phase,base,event):
    # Loop locomotion underneath the triggered action, as in MachineMob.
    bones,anim = model(name)
    brain = anim[base]
    duration = brain['animation_length']
    time = (phase*round(2/duration)%1)*duration
    values = {(b,k):sample(keys,time) for b,tracks in brain['bones'].items()
              for k,keys in tracks.items()}
    if event:
        act,start,window = event
        clip = anim[act]
        dt = (phase-start)%1
        fade = .055
        if dt < window+fade or dt > 1-fade:
            if dt > 1-fade:
                dt -= 1
            t = min(1,max(0,dt/window))*clip['animation_length']
            weight = min(1,1+dt/fade,1+(window-dt)/fade)
            tracks_by_bone = clip['bones']
            if name == 'dreadnought' and act == 'attack':
                # The hull recoil and the battery hatches use disjoint bones.
                tracks_by_bone = {**tracks_by_bone,**anim['broadside']['bones']}
            for b,tracks in tracks_by_bone.items():
                for k,keys in tracks.items():
                    baseval = values.get((b,k),ONE if k=='scale' else Z)
                    values[b,k] = blend(baseval,sample(keys,t),weight)
    mats = {None:view}
    for bone,parent,pivot,boxes in bones:
        mat = matrix(mats[parent],pivot,values.get((bone,'rotation'),Z),
                     values.get((bone,'position'),Z),values.get((bone,'scale'),ONE))
        mats[bone] = mat
        if boxes:
            yield mat,boxes


class Canvas:
    def __init__(self,w,h):
        self.w,self.h = w,h
        self.rgb = [BG]*(w*h)
        self.z = [-math.inf]*(w*h)

    def face(self,p,q,r,tex):
        # Inverse affine UVs per pixel and a depth buffer for intersecting limbs.
        ax,ay,az = sub(q,p)
        bx,by,bz = sub(r,p)
        det = ax*by-ay*bx
        if det <= .00001:
            return
        nx,ny = ay*bz-az*by,az*bx-ax*bz
        norm = math.sqrt(nx*nx+ny*ny+det*det)
        light = (.15*nx-.64*ny+.74*det)/norm
        colors = lit(tex,round(32*(.64+.48*max(0,light))))
        x,y,z = p
        left = math.ceil(x+min(0,ax)+min(0,bx)-.5)
        right = math.ceil(x+max(0,ax)+max(0,bx)-.5)
        top = math.ceil(y+min(0,ay)+min(0,by)-.5)
        bottom = math.ceil(y+max(0,ay)+max(0,by)-.5)
        tw,th = len(tex[0]),len(tex)
        ux,uy,vx,vy = by/det,-bx/det,-ay/det,ax/det
        pixels,depth,w = self.rgb,self.z,self.w
        for j in range(max(0,top),min(self.h,bottom)):
            u0,v0 = (j+.5-y)*uy,(j+.5-y)*vy
            lo,hi = left,right
            for start,step in ((u0,ux),(v0,vx)):
                if abs(step) > 1.e-8:
                    a = x-.5-start/step
                    b = a+1/step
                    lo = max(lo,math.ceil(min(a,b)-1e-7))
                    hi = min(hi,math.floor(max(a,b)+1e-7)+1)
                elif not -1e-7<=start<=1.0000001:
                    hi = lo
            offset = j*w
            for i in range(max(lo,0),min(hi,w)):
                u = u0+(i+.5-x)*ux
                v = v0+(i+.5-x)*vx
                d = z+u*az+v*bz
                idx = offset+i
                if d>=depth[idx]:
                    pixels[idx] = colors[min(th-1,int(v*th))][min(tw-1,int(u*tw))]
                    depth[idx] = d

    def draw(self,parts,scale,origin):
        for mat,boxes in parts:
            screen = (*[mul(c,scale) for c in mat[:3]],add(origin,mul(mat[3],scale)))
            for pts,faces in boxes:
                verts = [apply(screen,v) for v in pts]
                for (a,b,c),tex in faces:
                    self.face(verts[a],verts[b],verts[c],tex)

    def frame(self):
        return b''.join(self.rgb)


def bounds(parts):
    points = [apply(m,v) for m,boxes in parts for pts,_ in boxes for v in pts]
    x,y,_ = zip(*points)
    return min(x),min(y),max(x),max(y)


def framing(samples,rect):
    l,t,r,b = rect
    x0,y0,x1,y1 = zip(*(bounds(parts) for parts in samples))
    width,height = max(x1)-min(x0),max(y1)-min(y0)
    s = min((r-l)/width,(b-t)/height)
    return s,((r+l-s*(min(x0)+max(x1)))/2,(b+t-s*(min(y0)+max(y1)))/2,0)


def actor(name,rect,yaw,tilt=17,base='idle',event=None,offset=0,travel=(0,0)):
    # Only move the whole actor across the stage. Articulated poses come from JSON.
    view = camera(yaw,tilt)
    def parts(phase):
        yield from pose(name,view,phase,base,event)
        if name=='dreadnought':
            # Independent entity mounts (in blocks) from Dreadnought.engineMount.
            for x in (-2.8,2.8):
                for z in (-1.6,1.6):
                    mount = matrix(view,Z,Z,(16*x,9.6,16*z))
                    yield from pose('dreadnought_engine',mount,phase,'idle',None)

    frames = [list(parts((i/36+offset)%1)) for i in range(36)]
    scale,origin = framing(frames,rect)
    def draw(canvas,i,layer):
        a = math.tau*(i/36+offset)
        shift = (travel[0]*math.sin(a),travel[1]*math.cos(a),layer*2048)
        canvas.draw(frames[i],scale,add(origin,shift))
    return draw


def clockwork():
    yield actor('rogue_automaton',(272,14,546,354),36,15,'walk',('attack',.14,.38))
    yield actor('gear_spider',(18,76,290,356),30,26,'walk',('attack',.53,.32),.07,(9,5))
    yield actor('spring_hound',(554,33,810,356),-42,18,'walk',('leap',.5,.37),.23,(11,6))


def steam():
    yield actor('boiler_golem',(286,15,546,355),23,17,'idle',('vent',.18,.55))
    yield actor('scald_eel',(24,32,284,338),58,23,'walk',None,.15,(11,15))
    yield actor('valve_imp',(568,60,803,344),-32,18,'walk',None,.32,(13,4))


def sky():
    yield actor('kite_ray',(18,23,373,259),28,24,'idle',None,.22,(9,10))
    yield actor('sky_salvager',(402,16,797,354),-47,16,'idle',('hook',.19,.42))
    for rect,yaw,offset in [((397,32,510,138),-30,.11),((268,206,419,355),26,.39),
                            ((69,227,175,339),37,.69)]:
        yield actor('propeller_drone',rect,yaw,19,'walk',('attack',.42,.28),offset,(23,16))


def rust():
    yield actor('scrap_golem',(261,17,558,355),34,16,'idle',('attack',.09,.38))
    yield actor('magnet_crow',(567,37,796,310),-32,20,'walk',('attack',.33,.32),.12,(22,-37))
    for rect,yaw,offset in [((80,48,209,144),30,.0),((20,166,131,256),35,.3),
                            ((162,156,268,252),-25,.65),((85,241,232,355),24,.48)]:
        yield actor('rust_mite',rect,yaw,25,'walk',('attack',.29,.34),offset,(12,6))


def bosses():
    yield actor('dreadnought',(260,21,536,205),-37,15,'idle',('attack',.45,.35),0,(5,9))
    yield actor('governor',(11,44,258,448),-28,15,'idle',('attack',.06,.33))
    yield actor('overpressure',(266,208,552,448),-31,16,'idle',('attack',.24,.37))
    yield actor('scrap_colossus',(541,88,821,448),20,15,'idle',('attack',.57,.41))


def shaft():
    # Resolve the pinned dependency locally. Do not export its assets.
    props = dict(line.strip().split('=',1) for line in (ROOT.parents[4]/'gradle.properties')
                 .read_text().splitlines() if '=' in line and not line.startswith('#'))
    folder = (Path.home()/'.gradle/caches/modules-2/files-2.1/com.simibubi.create'/
              ('create-'+props['minecraft_version'])/props['create_version'])
    with zipfile.ZipFile(next(folder.glob('*/*-slim.jar'))) as jar:
        src = json.loads(jar.read('assets/create/models/block/shaft.json'))
        skins = {k:read_png(jar.read('assets/create/textures/'+v.split(':')[1]+'.png'))
                 for k,v in src['textures'].items() if k!='particle'}
    el = src['elements'][0]
    uvmap = {}
    for key,face in el['faces'].items():
        x,y,r,b = map(int,face['uv'])
        uvmap[key] = tile(skins[face['texture'][1:]],{'uv':(x,y),'uv_size':(r-x,b-y)})
    return box(sub(el['from'],(8,0,8)),sub(el['to'],el['from']),uvmap)


def portal():
    view = camera(-32,18)
    blockdir = ROOT/'models/block'
    frame = json.loads((blockdir/'rift_frame.json').read_text())['textures']
    drive = json.loads((blockdir/'rift_drive.json').read_text())['textures']
    uv = {'uv':(0,0),'uv_size':(16,16)}
    def block(name):
        return tile(texture(name.split(':')[1]),uv)
    brass = dict.fromkeys(FACES,block(frame['all']))
    machine = {key:block(drive[key]) for key in FACES}
    border = []
    for x in range(4):
        for y in range(5):
            if x in (0,3) or y in (0,4):
                border.append(box((16*x,16*y,0),(16,)*3,machine if (x,y)==(1,0) else brass))
    axle = shaft()
    film = texture('block/rift_portal_clockwork')
    meta = json.loads((ROOT/'textures/block/rift_portal_clockwork.png.mcmeta').read_text())['animation']
    assert len(film)==512 and meta['frametime']==2 and meta['interpolate']
    def parts(i):
        yield view,border
        # One 3.2 s texture cycle. Four complete turns at 75 RPM.
        for z in (0,-16):
            yield matrix(view,Z,(90,0,i*36),(24,8,z)),[axle]
        pos = i*32/40
        idx = int(pos)
        f = pos-idx
        def color(x,y):
            a = film[16*idx+y][x]
            b = film[16*((idx+1)%32)+y][x]
            return (*[round(q+(r-q)*f) for q,r in zip(a[:3],b[:3])],True)
        tex = tuple(tuple(color(x,y) for x in range(16)) for y in range(16))
        yield view,[box((16*x,16*y,6),(16,16,4),{'north':tex}) for x in (1,2) for y in (1,2,3)]
    frames = [list(parts(i)) for i in range(40)]
    scale,origin = framing(frames,(14,12,422,448))
    for parts_i in frames:
        canvas = Canvas(436,460)
        canvas.draw(parts_i,scale,origin)
        yield canvas.frame()


def action(scene):
    actors = list(scene())
    for i in range(36):
        canvas = Canvas(832,460 if scene==bosses else 368)
        for layer,draw in enumerate(actors):
            draw(canvas,i,layer)
        yield canvas.frame()


SCENES = (clockwork,steam,sky,rust,bosses,portal)


def render(scene):
    is_portal = scene==portal
    size,rate = ('436x460','25/2') if is_portal else ('832x460' if scene==bosses else '832x368','18')
    frames = portal() if is_portal else action(scene)
    raw = b''.join(frames)
    for count in (256,192,128,96):
        # One palette per loop avoids flicker and preserves hard texel edges.
        graph = (f'split[a][b];[a]palettegen=max_colors={count}:reserve_transparent=1[p];'
                 '[b][p]paletteuse=dither=none')
        gif = subprocess.check_output(FF + ['-f','rawvideo','-pix_fmt','rgb24','-s',size,
                '-r',rate,'-i','pipe:0','-filter_complex',graph,'-loop','0','-f','gif','-'],input=raw)
        if len(gif)<3_000_000:
            file = OUT/(scene.__name__+'-action.gif')
            file.write_bytes(gif)
            print(file.name,size,len(gif),'bytes',flush=True)
            return
    raise ValueError('GIF too large')


def sheet():
    # Take the stills from the encoded loops so the sheet shows actual GIF colors.
    rows = [['0d0d0d']*832 for _ in range(3*230)]
    for n,(scene,index) in enumerate(zip(SCENES,[11,15,17,9,15,6])):
        path = OUT/(scene.__name__+'-action.gif')
        if not path.exists():
            return
        w,h = (218,230) if scene==portal else (416,230 if scene==bosses else 184)
        data = subprocess.check_output(FF+['-i',str(path),'-vf',
            f'select=eq(n\\,{index}),scale={w}:{h}:flags=neighbor',
            '-frames:v','1','-f','rawvideo','-pix_fmt','rgb24','-'])
        assert len(data)==w*h*3
        x = n%2*416+(416-w)//2
        for y in range(h):
            rows[n//2*230+(230-h)//2+y][x:x+w] = [
                data[k:k+3].hex() for k in range(3*w*y,3*w*(y+1),3)]
    png(OUT/'preview.png',rows)


if __name__=='__main__':
    OUT.mkdir(exist_ok=True,parents=True)
    for scene in SCENES:
        if not sys.argv[1:] or scene.__name__ in sys.argv[1:]:
            render(scene)
    sheet()
