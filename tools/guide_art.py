"""Render the guide's animated pictures of the villager-sized mobs and the bosses.
Run python -B tools/guide_art.py [name ...]. Uses the real models and animations, like action_art.py.
"""
import sys
sys.dont_write_bytecode = True
import subprocess
from pathlib import Path
import action_art as art

OUT = Path(__file__).resolve().parents[1]/'docs/img'
W, H = 640, 400
L, R = (30,14,310,386), (330,14,610,386)
MID = (70,10,570,390)
SCENES = {
    'clockwork-folk': [('tinker',L,30,'idle',('repair',.2,.4)), ('clockwork_guard',R,-26,'walk',('attack',.55,.28))],
    'steam-folk': [('stoker',L,30,'walk',('throw',.2,.28)), ('diver',R,-28,'walk',('grab',.58,.34))],
    'sky-folk': [('sky_trader',L,30,'idle',('trade',.2,.34)), ('wind_monk',R,-28,'idle',('gust',.55,.36))],
    'rust-folk': [('scavenger',L,30,'idle',('barter',.12,.7)), ('welder',R,-28,'walk',('weld',.5,.32))],
    'governor': [('governor',MID,-28,'idle',('attack',.35,.4))],
    'overpressure': [('overpressure',MID,28,'walk',('attack',.35,.4))],
    'dreadnought': [('dreadnought',MID,34,'idle',('attack',.35,.4))],
    'scrap-colossus': [('scrap_colossus',MID,-26,'walk',('attack',.35,.4))],
}


def render(name):
    actors = [art.actor(n,rect,yaw,14,base,event) for n,rect,yaw,base,event in SCENES[name]]
    frames = []
    for i in range(36):
        canvas = art.Canvas(W,H)
        for layer,draw in enumerate(actors):
            draw(canvas,i,layer)
        frames.append(canvas.frame())
    graph = ('split[a][b];[a]palettegen=max_colors=192:reserve_transparent=1[p];[b][p]paletteuse=dither=none')
    gif = subprocess.check_output(art.FF+['-f','rawvideo','-pix_fmt','rgb24','-s',f'{W}x{H}','-r','18','-i','pipe:0',
            '-filter_complex',graph,'-loop','0','-f','gif','-'],input=b''.join(frames))
    (OUT/f'{name}.gif').write_bytes(gif)
    print(name,len(gif),flush=True)


if __name__ == '__main__':
    for scene in sys.argv[1:] or SCENES:
        render(scene)
