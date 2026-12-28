"""Original realm flora. Run python -B tools/plant_art.py from the project.
Uses only the standard library and the existing terrain and PNG helpers.
"""
import sys
sys.dont_write_bytecode = True
from pathlib import Path
from clockwork_art import png
from terrain_art import BLOCKS, field, grain, stamp, surface, clockwork, depths, skyworks, wastes

PREVIEW = Path(__file__).resolve().parents[1]/'codex-tasks/14-plants-preview.png'


def ink(keys, colors):
    return dict(zip(keys, colors.split(), strict=True))


def mark(tile, x, y, palette, shape):
    # The terrain generator wraps both noise and hand-placed marks at block edges.
    stamp(tile, x, y, shape.split(), palette)


def sprite(palette, *layers):
    tile = field(lambda x,y: None)
    for x,y,shape in layers:
        rows = shape.split()
        assert 0 <= x and 0 <= y and y+len(rows) <= 16
        assert x+max(map(len, rows)) <= 16, shape
        stamp(tile,x,y,rows,palette)
    return tile


def cut(bark, colors, seed):
    """Chamfered growth rings with the outer rind sampled from the real bark."""
    noise = grain(seed, ((4,3,.65),(2,2,.7),(1,1,.4)))
    ring = colors.split()
    def pixel(x,y):
        a,b = x-7.5,y-7.5
        r = max(abs(a),abs(b),.72*(abs(a)+abs(b)))
        if r >= 7.45:
            return bark[y][x]
        if r >= 6.75:
            return ring[0]
        step = (r+.18*noise[y][x]+.16*a/7)%3.2
        k = 1 if step < .81 else (4 if step < 1.64 else 3)
        if r<1: k = 1
        return ring[max(1,min(5,k+round(.43*noise[y][x])))]
    return field(pixel)


def brasswood():
    bark = surface(46,'522a20 613320 703e25 834a2a 96592e a66837 b9773f',
                   ((1,8,1),(2,5,.58),(1,2,.39)))
    p = ink('drbghlu','4d281e 75421f aa6826 d8a33c f3c765 ffe49a 93582f')
    for x,y,shape in [(1,14,'du dr d. .d .d'),(6,8,'r. du du .r'),
                      (12,5,'d. du ru .d .d'),(9,13,'u u r d'),(15,6,'r d d')]:
        mark(bark,x,y,p,shape)
    for y,offset in [(3,0),(11,4)]:
        mark(bark,offset,y,p,'hhgghhhhlhhggghh bgggbbgghgbbgggb')
        for x in (1,10):
            mark(bark,x+offset,y,p,'ld rd')
    end = cut(bark,'4d2c1b 914f1d ae6928 cf8e32 eeb34c ffd780',44)
    # A continuous strip of brass winds back into the square spindle.
    mark(end,2,2,p,'''
        ...hhhhhh... ..hggggggh.. .hgggrrrrrg. hghgrhhhhhrg
        hgggrhrrggrg rrrgrhrgrgrg ggrgrhlgrgrg ggrgrgbbrgrg
        ggrggrrrgbrg .grgbbbbbbr. ..grrrrrrrg. ...gggggg...
    ''')
    # The leaf teeth cross all four boundaries. A few folded leaves sit underneath.
    p = ink('dbmguhl','66401b 92521b b87521 d99324 eead32 f8c84a ffe391')
    leaves = field(lambda x,y: None)
    for x,y in [(3,3),(8,1),(10,8),(0,9),(7,10),(13,14),(3,14),(12,3),(4,7)]:
        mark(leaves,x,y,p,'.mgm bmb. db..')
    cog = '..hu.. .lhug. hgddgh umdbgm .gggm. ..mb..'
    small = '..h.. .lum. hgbug .ggb. ..m..'
    for x,y,shape in [(0,1,'bgm. .dmb ..db'),(4,6,'dm.. .bm. ..bm ...b'),
                      (8,12,'..bgm .bg.. dm...'),(13,4,'dmg .bm ..b'),
                      (14,12,'bguu. .bmgm ..dbb'),(8,3,'..gm .mb. db..')]:
        mark(leaves,x,y,p,shape)
    for x,y,shape in [(-2,-2,cog),(4,0,small),(10,-1,small),(-1,5,small),
                      (5,5,cog),(11,5,small),(2,10,cog),(9,11,small)]:
        mark(leaves,x,y,p,shape)
    return dict(brasswood_log=bark,brasswood_log_top=end,brasswood_leaves=leaves)


def steamcap():
    stem = surface(95,'a08169 b79a7c c9ae8b dcc39b edd6ac f5e4c2 fff1d0',
                   ((1,11,.97),(2,5,.46),(1,1,.21)))
    p = ink('rcohwd','af8461 cb8e59 e6b47b f9dfae fff0ca 926144')
    for x,y,shape in [(1,12,'rh rh .r .c .c .rh .rh .r .r r.'),
                      (5,4,'c. ch .o .o .c .r .r .c .c .o'),
                      (10,8,'r rh rh rh ch ch .o .o .o .c .c .r .r'),
                      (14,2,'r r ch ch ch c. r. r.'),
                      (7,14,'w w h h h'),(3,6,'w w h h h'),(12,9,'o o h h')]:
        mark(stem,x,y,p,shape)
    end = surface(85,'bc9675 cfae83 dfc69c ecd7ae f5e3c2 fbf0d7')
    rim = cut(stem,'c08755 bda081 c9b08a dec49f ead1b1 f1dfc0',88)
    for y in range(16):
        for x in range(16):
            if max(abs(x-7.5),abs(y-7.5),.72*(abs(x-7.5)+abs(y-7.5)))>6.4:
                end[y][x]=rim[y][x]
    for x,y,shape in [(4,3,'r h'),(8,2,'cr hw'),(3,7,'rc. dhh h..'),
                      (7,6,'rd wh'),(11,5,'r h'),(12,9,'dc hw'),
                      (5,11,'cr hw'),(9,12,'r h'),(8,9,'c')]:
        mark(end,x,y,p,shape)
    cap = surface(642,'85402d a04a2b b85930 c96935 de803f e8934b f2a762',
                  ((5,4,.78),(2,2,.66),(1,1,.41)))
    p = ink('dvgtxsrlyw','54352a 345b50 3b7a67 54a489 80bfa0 833e27 c25321 f79137 ffd561 fff3b1')
    for x,y,patch in [(14,14,'..gt. .txgg vgttv .vgg. ..v..'),(8,3,'..t. .gxt ggvg .v..'),
                      (3,10,'gtg .vg .v.'),(12,9,'g. vt'),(6,15,'tg'),(0,6,'g tv')]:
        mark(cap,x,y,p,patch)
    for x,y,spot in [(3,3,'.ss. sywr rwyl .ll.'),(10,11,'ssr syl .ll'),
                     (12,0,'sr yl'),(7,8,'sy l.'),(0,11,'sy l.'),(14,6,'rsr ywl .l.')]:
        mark(cap,x,y,p,spot)
    return dict(steamcap_stem=stem,steamcap_stem_top=end,steamcap=cap)


def willow():
    bark = surface(122,'bfb9b0 cbc5bb d4cec1 e1dace eae5d8 f3f0e4 fbf7ea',
                   ((7,2,.65),(4,1,.65),(1,1,.19)))
    p = ink('dsmhw','9f9a9e b5adb0 cbc2be eae6dc fffaf1')
    for x,y,shape in [(13,1,'mssdm. .whhhm'),(6,4,'msmm .hw.'),(0,7,'mmssm ..hw.'),
                      (10,9,'mssdsm .hhww.'),(4,13,'msdsm .wwh.'),(14,15,'mms')]:
        mark(bark,x,y,p,shape)
    end = cut(bark,'b29e92 d1ae94 e1c3a4 ebd2b1 f4debe ffeaca',133)
    leaves = field(lambda x,y: None)
    p = ink('dbmpflwtg','99556b bf7084 da849a ed9fb1 ffbdc9 ffdadb fff5ec 79b5a1 498578')
    for x,y in [(7,2),(12,3),(4,7),(11,10),(8,14),(0,9),(2,13)]:
        mark(leaves,x,y,p,'mpm. .bfm ..bp')
    flower = '..ll.. .lwfl. wlfbwl ffbpfl .pffp. ..mp..'
    bud = '.wl. wlfp lfbp .pm.'
    for x,y,patch in [(15,3,'..tgt .tgd. mg...'),(3,8,'tb.. .gm. ..bd'),
                      (8,0,'.tt gb. g..'),(11,12,'..mtg .bgg. db...'),
                      (8,7,'..lt .tg. db..'),(0,14,'fm .b .g')]:
        mark(leaves,x,y,p,patch)
    for x,y,shape in [(-2,-1,bud),(3,-2,flower),(10,0,bud),(-2,4,flower),
                      (5,4,bud),(10,5,flower),(1,10,bud),(5,9,flower),(13,12,bud)]:
        mark(leaves,x,y,p,shape)
    return dict(windwillow_log=bark,windwillow_log_top=end,windwillow_leaves=leaves)


def rustwood():
    bark = surface(162,'301f22 402527 502d28 63362a 78402c 89482c 99512d',
                   ((2,7,.85),(1,4,.68),(1,1,.37)))
    p = ink('dsrmoh','2e1d1e 4d2924 8d4126 ab502a cb652f e7833a')
    for x,y,shape in [(0,13,'..dr .sdo .sdm .dr. .d.. dr.. dhm. dom. .dr. .dr. .sd. .sd.'),
                      (5,3,'...s ..ds .dm. .do. sdh. dr.. d... .dr. .ds.'),
                      (9,11,'sd.. .dr. .sds .sd. .dm. dr.. dr.. doh. .dm. .dr.'),
                      (13,1,'..d .ds dr. dh. do. d.. .ds .dr .dr .sd .sd'),
                      (8,5,'ms. odm .sd ..d ..d .ds .d.'),
                      (3,13,'ohm rm.'),(11,8,'om r.'),(15,11,'mr')]:
        mark(bark,x,y,p,shape)
    end = cut(bark,'482321 7b3826 924127 a7532b be6432 d47b3e',391)
    for x,y,shape in [(1,3,'d.. .ds ..d'),(10,11,'..d .d. d.. d..'),(12,5,'..d dd.')]:
        mark(end,x,y,p,shape)
    leaves = field(lambda x,y: None)
    p = ink('dsrbmoht','462224 652a21 8f3421 ae4221 c65b26 d87b34 e59a49 844226')
    for x,y in [(2,2),(8,1),(13,3),(2,6),(11,8),(8,13),(13,15),(6,10)]:
        mark(leaves,x,y,p,'..tm .mbb bbr. rs..')
    for x,y,patch in [(0,2,'d.... .s... ..d.. ...s. ....d'),
                      (6,12,'..s. .sd. s..d'),(9,4,'...d ..s. .d.. d...'),
                      (1,8,'s... .s.. ..s. ...s'),(12,10,'d.. .s. ..d')]:
        mark(leaves,x,y,p,patch)
    for x,y,patch in [(-1,-1,'mmo.. rboh. .rrmo ...ss'),(5,-1,'...h ..om .mmr mbb. ss..'),
                      (10,0,'bmo.. srmh. .rboh ..sr.'),(-1,4,'..ho .omm mmbs rs..'),
                      (5,3,'mbo. .rmo .rbm ..sr ..ds'),(9,5,'...mo .moo. mbrs. rs...'),
                      (14,7,'bo.. smo. .rmo ..sr'),(3,8,'...h ..om .mms brs.'),
                      (7,9,'bmho. .rbom ..rbb ...ss'),(11,12,'...o ..mm .mbr bs..'),
                      (1,12,'boh. srmh .rrm ...s'),(6,12,'bm. rmo .sr')]:
        mark(leaves,x,y,p,patch)
    return dict(rustwood_log=bark,rustwood_log_top=end,rustwood_leaves=leaves)


def clock_plants():
    p = ink('dbrmguhlftoav','513021 79411d 9c5922 b97b26 d59b2c eebc43 fcd964 fff1a3 ffe06b c7491c ef7422 ff9c2c 4b7560')
    wheel = '..h.. .lgu. hgbgm .ugm. ..r..'
    sapling = sprite(p,
        (3,3,'.....gb ....ub. ....gb. ...ugb. ...gb.. m..gb.. .gmgb.. ..rgr.m ...ugm. ....gr. ....gb. ....gb. ...ugb.'),
        (6,0,'..hh.. .lhug. hugbgh ugbdgm .gggm. ..mr..'),
        (8,9,'..gr .gm. mr..'),
        (1,5,wheel),(10,6,wheel),(3,10,'..g. hum. .gbm ..rr'))
    grass = sprite(p,
        (0,4,'............h ...u........g ....g......g. ....m......m. .....m.....m. .....r....m.. h....r....b....u .g....m...b...g. .m....r..m...g.. ..m...b..b..m... ...m..b..b.m.... ....rrbmbrr.....'),
        (1,7,'.uhg. h..m. .ug.. .r.g. .hgm. .r.g. .hg.. ...m. ...r.'),
        (6,1,'.lhg. h..rm .hug. .r..m ..gu. .uh.. r...m .ghu. .r..m ..gu. .uh.. .r..m .hug. ..m.. ..b..'),
        (11,8,'.hhg. u..m. .ug.. r..m. .hu.. .r.g. .ug.. m....'))
    bloom = sprite(p,
        (2,8,'.....ub..... .....ub..... .....gr..... uh...gv...ug .ugm.gv..hg. ..rmugvgmr.. ....rgrb.... ....mgb.....'),
        (2,0,'.....ff..... .fa..aa..af. .oahfffaaoo. ..hflglfao.. ..afgrdgfa.. faffrddblfaa oaaagrbghoot ..oofggfao.. ..toaafaoo.. .ao.toot.oo. .tt..oo..tt.'))
    return dict(brasswood_sapling=sapling,spring_grass=grass,cogbloom=bloom)


def cave_plants():
    p = ink('dbrcohywstgflnv','472928 773629 a34622 c5632d e28a43 f5ae58 ffd568 fff5b5 234447 28655f 368577 5ba58a 90d6a1 eed4a2 a3805e')
    kettle = sprite(p,
        (1,7,'.bb......... .t.sc....... .g..b....... .fttb....... ..ss..nnv... .....wnnv... .....nnvv... ....hwnnvv.. ...vnnnvbvb.'),
        (3,3,'....hh.... ...hyo.... ....cb.... ..tgggc... .fhyoocc.. .hocccccb. ohccctgccb oocctggrrb crcccrrrrd .hyyyyyyb. ..brbrbd..'),
        (11,4,'..yww ..hyo ..hc. .oob. .cb.. cb...'),
        (1,6,'.gtg. f..tc g..sc t..bc .tsb.'))
    reeds = sprite(p,
        (2,1,'.......ho.. .......hc.. .......oc.. .......cr.. .......gt.. .......gs.. ......fgs.. ......gt... ......gs... ......gt... ......gt... ......gt... ......ts... ......ts... ......ts...'),
        (2,4,'..ho....... ..hc....... ..oc....... ..cb....... ..gt....... ..fg....... ...ft...... ...gt...... ...fg...... ....gt..... ....gt..... ....ts.....'),
        (9,5,'...ho. ...oc. ...cr. ...ft. ...gt. ...gt. ..fg.. ..gt.. .fgs.. .gt... .ts...'),
        (0,6,'......l......... ......f......... l.....g.......l. .f.....g.....fg. .fg....g..l..g.. ..g....t..f.g... ...g...g.ft.f..g ...fg..g.gtfg.g. ....fg.fgtgsfg.. ....stgtgstgt...'))
    return dict(kettle_shroom=kettle,steam_reed=reeds)


def sky_plants():
    p = ink('dbrsimhflwpqacx','786067 a37f7a c69c84 cab8a4 e3ccb0 f6e3c7 fff4dc e483a2 ffb8cb fff9f4 ffd9e0 377c83 48aa9f 74d6bb aff0cf')
    sapling = sprite(p,
        (2,3,'......mb..... .....hr...... .....ib...... ....ir....... m...ib...im.. .mr.ib..ir... ..rmib.ir.... ....mir...... .....hr...c.. .cc..ib..aq.. ..aq.ib.aq... ....qmbq..... .....ib......'),
        (6,0,'..wl. .wplp wplfp plff. .lf..'),
        (0,4,'.wl.. wpllp plflf .ff..'),
        (10,4,'..wp. .wlpw plflp .ffl.'),
        (4,2,'wl. lff .f.'),(9,9,'.wp. plfl .ff.'))
    p = ink('dstgafhmwbvl','215569 28777b 369487 4cb49f 69cfb3 8bdcc3 b5edd1 8ed7da fffdf5 72b5ce 547da7 d5f2f6')
    grass = sprite(p,
        (0,3,'..........hh. ........hf... .......fa.... ......fa..... .....ag...hm. ....ag..hf... ...gg..fg.... ...at.gg..... ..gt.gt...... ..tgtt....... .gtgt........ .tgt......... .stt.........'),
        (1,6,'...h........... ..f..........hm .fa.........mf. .a........fa... g.......fag.... g......agt..... s.....gg....... t...gtt........ tg.ttt......... stts...........'),
        (4,5,'.......h... .....hf.... ....fa..... ...fg...... ..ag.....hh .fa....hm.. .ag...fa... .g..fag.... gt.ag...hf. gtat..ag... tstttts....'),
        (6,11,'.....ffh. ...fa.... ..ag...hf .gt..ag.. stsgtt...'))
    bells = sprite(p,
        (2,1,'......ag..... ....fa.gt.... ...ag..gtag.. ..at...at.g.. ..t...ag...t. ......gs..... ....fagt..... ...ag.gs..... ..g...ts..... .g...gt...... f....gs....ff .ag..gs..fag. ..gasgt.ag... ...tgatgt.... .....gt......'),
        (1,3,'..lw. .wwl. .wwll wwwllb blbvb.'),
        (10,5,'..ll. .wwlw .wwll wwwllb blbvb.'),
        (2,9,'.wl. .wwl wwll blvb'))
    return dict(windwillow_sapling=sapling,aether_grass=grass,cloudbell=bells)


def waste_plants():
    p = ink('dbrmohytcfgsvl','302026 502928 77402c b14624 d5602b f29449 ffba62 8c251f c83522 e84a2c 465452 777365 42907c b2a180')
    sapling = sprite(p,
        (1,1,'..........m... .........b.... ....r...b..... ....b..r...... .....br....... .....rd.....b. ..r..bd...rb.. ...b..d..bd... ...d..bdbr.... r..bd.bd...... .rbbdbd....ro. .....rd..rb... .....bdrb..... ......bd...... ......rd......'),
        (8,0,'...oh ..mo. .mmt. .t...'),(2,2,'hoo. .mmc ..tt'),
        (10,5,'...ho ..omt .mt..'),(0,8,'oo. tmt .t.'),(11,10,'.mo. mmt.'))
    thistle = sprite(p,
        (1,6,'......ro...... ...h..rb...... ....m.rb....o. .....mbd...m.. .h....rd..m... ..om..rb.rm.o. ..rmr.bdbrmm.. o..rmbbdmt.... .mmrrbrdr...m. ....rbrdbbmr..'),
        (4,1,'...f.... .f.co.f. .ocfoch. oofcofoo .fccfcm. .ccctct. ..tttt.. .mtbrmr. ...br...'),
        (2,10,'..o.......o. ..rm.....mr. r..rmb..mr.. .rm..rbbr... ...mbrd..ro. .....bdrr...'))
    wire = sprite(p,
        (1,5,'.......s...... ..s....gd...g. ...gd..g..dg.. .sgd.gsddgsg.. .g..gd.db..g.. ds..s..g...ds. .gd..sg...gd.. ..g.dg.g.sg..s ...d...gd...g. ..dd...sg..dg. .sg..gd..dgd..'),
        (0,4,'......o......... .r....r......s.. ..b...bd....gb.. ..bd..d...gb.... ...rbgdsgr..g... ....d..gd....r.. .sd....sbg...b.. ..rsd.d...rsgd.. .o...sbg.dg..... ....gg.dgb...r.. ...db.gb.grgd... ..sg.dd..bg.....'),
        (1,8,'.....l.......s. .s..sg......l.. ..gsdg.....sd.. .ld..gs..l.g... ......g.sgdb.s. .......ld...g.. .....sg..dsd... ....ld...gd....'),
        (3,4,'..l .sd ..s'),(10,6,'..o .rb r..'),(4,10,'v. gs .d'),(11,11,'..l .sg .d.'))
    return dict(rustwood_sapling=sapling,rust_thistle=thistle,wire_bramble=wire)


# Five columns of bits per letter for captions on the inspection sheet only.
TYPE = dict(zip('ABCDEFGHIJKLMNOPQRSTUVWXYZ', (
    '7e0909097e','7f49494936','3e41414122','7f4141221c','7f49494941','7f09090901',
    '3e4149497a','7f0808087f','00417f4100','204040403f','7f08142241','7f40404040',
    '7f020c027f','7f0204087f','3e4141413e','7f09090906','3e4151215e','7f09192946',
    '2649494932','01017f0101','3f4040403f','1f2040201f','7f2018207f','6314081463',
    '0304780403','6151494543')))


def gallery(realms):
    side,step,band = 240,258,286
    sheet = [['191d25']*(step*6+18) for _ in range(band*4+14)]
    def rect(x,y,w,h,color):
        for row in sheet[y:y+h]:
            row[x:x+w]=[color]*w
    def label(x,y,name):
        x += (side-12*len(name)+2)//2
        for ch in name.upper():
            for dx,bits in enumerate(bytes.fromhex(TYPE.get(ch,''))):
                for dy in range(7):
                    if bits & (1<<dy):
                        rect(x+2*dx,y+2*dy,2,2,'dfdfdc')
            x += 12
    def shade(c,amount):
        return bytes(round(n*amount) for n in bytes.fromhex(c)).hex()
    for r,(wood,plants,ground,front) in enumerate(realms):
        top = 16+r*band
        for i,(name,tile) in enumerate(wood.items()):
            left = 18+i*step
            for y in range(48):
                for x in range(48):
                    rect(left+5*x,top+5*y,5,5,tile[y%16][x%16] or '39404d')
            label(left,top+252,name.replace('_',' '))
        for i,(name,tile) in enumerate(plants.items()):
            left = 18+(3+i)*step+(3-len(plants))*step//2
            rect(left,top,side,side,'303743')
            # Shallow ledge with the realm's top face and a darker exposed edge.
            for y in range(16):
                for x in range(16):
                    shadow = .72 if (x-7.5)**2+1.5*(y-8)**2<17 else 1.
                    rect(left+8+14*x,top+181+2*y,14,2,shade(ground[y][x],shadow))
            for y in range(2):
                for x in range(16):
                    rect(left+8+14*x,top+213+y*10,14,10,shade(front[y][x],.78))
            for y,row in enumerate(tile):
                for x,c in enumerate(row):
                    if c:
                        rect(left+24+12*x,top+5+12*y,12,12,c)
            label(left,top+252,name.replace('_',' '))
    png(PREVIEW,sheet)


def main():
    plate = clockwork()['clockwork_plate']
    basalt = depths()['ashen_basalt']
    turf = skyworks()
    sand = wastes()['rust_sand']
    realms = [(brasswood(),clock_plants(),plate,plate),
              (steamcap(),cave_plants(),basalt,basalt),
              (willow(),sky_plants(),turf['aether_turf_top'],turf['aether_turf_side']),
              (rustwood(),waste_plants(),sand,sand)]
    outputs = {}
    for wood,plants,_,_ in realms:
        for name,tile in {**wood,**plants}.items():
            assert len(tile)==16 and all(len(row)==16 for row in tile)
            assert all(c is None or len(bytes.fromhex(c))==3 for row in tile for c in row)
            holes = sum(row.count(None) for row in tile)
            if name.endswith('_leaves'):
                assert .15 <= holes/256 <= .30
            elif name in plants:
                assert holes and any(tile[-1][5:11])
            else:
                assert not holes
            outputs[name] = tile
    assert len(outputs)==23
    for name,tile in outputs.items():
        png(BLOCKS/(name+'.png'),tile)
    gallery(realms)


if __name__=='__main__':
    main()
