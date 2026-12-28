"""Generate only the 18 terrain textures. Run python -B tools/terrain_art.py.

The 4x4 contact sheet goes to build/terrain-tiles.png, outside the resource pack.
"""
from pathlib import Path
from random import Random
from math import sqrt
from clockwork_art import ROOT, png

BLOCKS = ROOT / 'textures/block'
BUILD = Path(__file__).resolve().parents[1] / 'build'
N = 16


def field(f):
    return [[f(x,y) for x in range(N)] for y in range(N)]


def copy(tile):
    return [row[:] for row in tile]


def grain(seed, layers):
    """Blend circular box filters over periodic noise, in increasing detail."""
    rng = Random(seed)
    out = field(lambda x,y: 0.)
    for w,h,weight in layers:
        noise = field(lambda x,y: rng.uniform(-1,1))
        for y,row in enumerate(out):
            for x in range(N):
                value = sum(noise[j%N][i%N] for j in range(y,y+h) for i in range(x,x+w))
                row[x] += weight * value / sqrt(w*h)
    mean = sum(map(sum,out))/(N*N)
    sigma = sqrt(sum((v-mean)**2 for row in out for v in row)/(N*N))
    return field(lambda x,y: (out[y][x]-mean)/sigma)


def surface(seed, palette, layers=((5,4,.5),(3,2,.95),(1,1,.59))):
    shades = palette.split()
    data = grain(seed,layers)
    return field(lambda x,y: shades[min(len(shades)-1,max(0,round((len(shades)-1)*.5+data[y][x])))])


def stamp(tile,x,y,pattern,palette):
    """Wrap artwork as well as noise, so details can straddle two blocks."""
    for j,row in enumerate(pattern):
        for i,ch in enumerate(row):
            if ch!='.':
                tile[(y+j)%N][(x+i)%N] = palette[ch]


def dabs(tile,color,*points):
    for x,y in points:
        tile[y%N][x%N]=color


def clockwork():
    rock = surface(319,'353734 393b38 3e403d 424440 464844 4b4c47 50514b')
    # Old inclusions in the casting, deliberately much duller than the ore.
    dabs(rock,'63553a',(14,5),(15,5),(0,6),(1,6),(2,7),(7,13),(8,12),(9,12),(10,12))
    dabs(rock,'75603a',(15,5),(1,6),(8,12))
    for x,y in [(4,2),(11,8),(2,12),(9,15)]:
        stamp(rock,x,y,['hl','ld'],dict(h='585852',l='474842',d='343633'))

    works = surface(271,'584c36 5d5038 63563c 695b40 706246')
    # Alternating warm and cool wheels in a shallow, oil-darkened relief.
    brass = dict(t='937340',r='876b3d',s='7f6338',h='9c7c44',d='635033')
    iron = dict(t='80765b',r='77705a',s='6f6954',h='88816b',d='544f41')
    cog = ['....t....','.t.hhr.t.','..hrdrr..','.hrdddrs.','trddtddrs',
           '.trdddrs.','..rrdss..','.s.rss.s.','....s....']
    pinion = ['...t...','.thhrt.','.hrdrs.','trdddrs','.trdrs.','.srrss.','...s...']
    small = ['..t..','.hrs.','trdrs','.rrs.','..s..']
    stamp(works,-3,-2,cog,brass)
    stamp(works,6,-2,pinion,iron)
    stamp(works,1,7,pinion,brass)
    stamp(works,8,5,cog,iron)
    stamp(works,4,3,small,iron)
    stamp(works,12,12,small,brass)
    stamp(works,7,12,['.t.','trt','.s.'],brass)

    plate = surface(83,'a37b2c ac812d b4872e b98d32 c09236 c8993a cf9f42',
                    ((5,3,.69),(2,1,.4),(1,1,.46)))
    # Staggered lap joints, with worn gaps instead of an outline around the tile.
    for y,x,breaks in [(3,11,(2,3,9,14)),(11,4,(0,6,7,13))]:
        for i in range(N):
            if i not in breaks:
                plate[y][i]='a77c2d' if i%3 else 'ae8133'
                if i%3==1:
                    plate[y+1][i]='c5963b'
        for j in (1,2,3,5,6,7):
            plate[(y+j)%N][x]='ab802d'
        for dx,dy in [(-2,2),(2,6)]:
            stamp(plate,x+dx,y+dy,['hs','sd'],dict(h='d2a345',s='b38936',d='946e28'))
    dabs(plate,'ce9f46',(4,6),(5,5),(6,5),(11,14),(12,13),(1,1),(15,7),(0,6))

    ore = copy(rock)
    metal = dict(d='664921',s='936522',r='b8892a',b='d6a536',h='f4cc65',l='ffe9a5')
    for x,y,patch in [
        (2,1,['.hb.','hlbr','brsd','.dd.']), (10,3,['.hh','hbr','rsd','d..']),
        (6,6,['.hbb','hbrs','.rsd','..d.']), (1,9,['hb.','brs','sd.']),
        (11,10,['..h.','.hbr','hlrs','rrsd','.d..']), (5,13,['hb','rs'])]:
        stamp(ore,x,y,patch,metal)
    return dict(foundry_stone=rock,gearwork=works,clockwork_plate=plate,brass_vein=ore)


def depths():
    rock = surface(138,'1e2020 232525 272928 2a2c2b 2e302f 333533 393a37',
                   ((3,7,.65),(2,4,.84),(1,2,.68),(1,1,.43)))
    for x,y in [(2,13),(9,6),(13,1),(6,3)]:
        stamp(rock,x,y,['sd','d.','d.','s.'],dict(d='222423',s='272927'))
    ash = surface(1048,'535755 5d615f 666967 6b6e6a 737571 797c77 80837f',
                  ((6,3,.6),(3,2,.8),(1,1,.64)))
    dabs(ash,'8a8d88',(2,3),(11,14),(9,9),(15,6),(12,1),(6,12),(5,5))
    top,side=copy(ash),copy(ash)
    # Both ends of the main split meet the side face at columns 7 and 8.
    stone = dict(d='242426',s='424340',a='858580',r='7d3b2c',o='c45330',h='e0663a')
    stamp(top,0,0,[
        '.......dd.......',
        '..s....sdd......',
        '...ds...ddsa....',
        '....ddssdro.....',
        '.....sddrod.....',
        '......drods..s..',
        '.....sdhodsddds.',
        'd...sdrohrdd..dd',
        'dd..sddohods...d',
        '.ddd..drodsa....',
        '....ddsdrds.....',
        '......sddddd....',
        '......sdd..ds...',
        '.....asd....sd..',
        '......sdd....s..',
        '.......dd.......'],stone)
    stamp(side,3,0,[
        '....dd....','....sd....','.....dd...','.....sd...','...ssdd...',
        '..ddds....','.s.dds....','...sd.....','....dd....','....sdd...',
        '.....sdd..','.....sd.ss','.....dds..','....sdd...','....dd....','....dd....'],stone)
    # The same shade progression as the existing Pressure Crystal item.
    crystal = dict(b='345462',g='98d1d4',w='d9f3ee',W='fffff6',y='ffe2ac',
                   a='ffb758',o='ff8534',r='b45333')
    ore=copy(rock)
    for x,y,patch in [
        (1,2,['.w.','gWy','bwa','bar','.r.']), (7,1,['.W','gw','ba']),
        (10,5,['..w.','.gWy','gwyw','baog','.rb.']), (4,7,['..w.','.gWy','gwa.','bo..']),
        (1,12,['.Wg','gwa','bo.']), (8,12,['w.','ya','r.']), (13,11,['.g','wa','b.'])]:
        stamp(ore,x,y,patch,crystal)
    return dict(boiler_stone=rock,ashen_basalt=ash,steam_vent_top=top,steam_vent_side=side,
                pressure_crystal_ore=ore)


def skyworks():
    rock=surface(1060,'d4d3c7 dad8cc e1ded1 e8e4d8 ece9de f1eee4 f4f1e8',
                 ((5,5,.54),(2,2,.54),(1,1,.64)))
    for x,y in [(1,2),(9,4),(12,11),(6,14),(4,8),(15,6)]:
        stamp(rock,x,y,['ds','h.'],dict(d='cecfc6',s='dbdace',h='f4f1e8'))
    soil=surface(1010,'adbfca b5c6d1 bbcdd6 c2d2da cad9e0 d2dfe4 dce6e7',
                 ((4,3,.4),(2,2,.8),(1,1,.77)))
    turf=surface(1073,'75beb6 80cec1 89d5c7 92dbca 9ce2cc a7e9d5 b0edd9',
                 ((4,3,.39),(1,2,.66),(1,1,.78)))
    for x,y in [(4,1),(1,6),(6,10),(10,5),(14,13),(11,15)]:
        stamp(turf,x,y,['.b','bs'],dict(b='89dadd',s='86d4cd'))
    fringe=copy(soil)
    lengths=[5,6,5,4,4,6,7,5,5,4,3,5,6,5,4,5]
    for x,h in enumerate(lengths):
        for y in range(h):
            fringe[y][x]=turf[y][x]
        # Pale mint blade tips ease the transition on a stacked side wall.
        fringe[0][x]=('a8ded4','b2deda','a4d9d6','acdedd')[x%4]
        fringe[h-1][x]='7cc6bb' if x%3 else '83d0c3'
        fringe[h][x]='a7bec6'
    return dict(cloudstone=rock,cloud_soil=soil,aether_turf_top=turf,aether_turf_side=fringe)


def wastes():
    rock=surface(1030,'693d2d 73412d 80462d 8a4a2a 945131 9e5936 aa6039',
                 ((3,3,.48),(3,2,.72),(1,1,.72)))
    for x,y in [(1,10),(11,3)]:
        stamp(rock,x,y,['hl','sd'],dict(h='a36746',l='85543c',s='6e4532',d='693c2b'))
    sand=surface(1032,'ae5734 b75e36 bf673b c96f40 cf7847 d67e4c db8852',
                 ((5,3,.28),(2,1,.42),(1,1,.96)))
    dabs(sand,'995837',(15,2),(5,6),(10,13),(2,11))
    flat=surface(1073,'a45b38 ad603c b36540 b76a41 bd7045 c37649 cb7b4b',
                 ((5,3,.55),(2,2,.58),(1,1,.5)))
    # Small steps in height break up horizontal beds of compacted sand.
    bands='9f5537 a85a39 b1623d b96b40 c17246 ca7849 d27f50'.split()
    grainmap=grain(394,((5,1,.81),(2,1,.48),(1,1,.58)))
    strata=[3,4,3,2,3,4,4,3,1,2,3,4,3,3,2,2]
    shifts=[0,0,0,1,1,1,1,0,0,0,-1,-1,-1,0,0,0]
    def layer(x,y):
        dy=shifts[(x+(y//5)*3)%N]
        shade=strata[(y+dy)%N]+round(grainmap[y][x]*.63)
        return bands[max(0,min(6,shade))]
    side=field(layer)
    ore=copy(rock)
    junk=dict(d='493331',w='614038',i='535351',s='78736b',l='b7aa90',h='d5c099',
              r='b66f45',c='d5894d',p='3c6f66',v='599a88',g='2c5149')
    for x,y,patch in [
        (2,2,['.lls.','hssip','iipvg','.ggd.']), (10,1,['.hs.','lsis','sidw','.wd.']),
        (8,6,['..ll.','..sl.','hhssp','siipg','.ddd.']), (1,9,['.cc.','chls','csis','.ww.']),
        (6,12,['.vl.','pvsd','gsi.']), (12,12,['ls.','.sl','..d'])]:
        stamp(ore,x,y,patch,junk)
    return dict(rustrock=rock,rust_sand=sand,rust_sandstone_top=flat,rust_sandstone_side=side,
                scrap_vein=ore)


def gallery(realms):
    # Four blocks across and down per swatch, with nearest-neighbor enlargement.
    scale=4
    step=64*scale+12
    sheet=[['22252c']*(5*step+12) for _ in range(4*step+12)]
    for row,realm in enumerate(realms):
        for col,tile in enumerate(realm.values()):
            ox,oy=12+step*col+(5-len(realm))*step//2,12+step*row
            for y in range(64):
                strip=[color for color in tile[y%N]*4 for _ in range(scale)]
                for dy in range(scale):
                    sheet[oy+y*scale+dy][ox:ox+64*scale]=strip
    png(BUILD/'terrain-tiles.png',sheet)


def main():
    realms=[clockwork(),depths(),skyworks(),wastes()]
    textures={name:tile for realm in realms for name,tile in realm.items()}
    assert len(textures)==18
    for name,tile in textures.items():
        assert len(tile)==N and all(len(row)==N for row in tile)
        assert all(len(bytes.fromhex(c))==3 for row in tile for c in row)
        png(BLOCKS/(name+'.png'),tile)
    gallery(realms)


if __name__=='__main__':
    main()
