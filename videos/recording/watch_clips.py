"""Metronome's watch clips, in the simulator. python3 clips/watch_clips.py touch|buttons|settings|join"""
from wfilm import *
APP='Metronome for Garmin, in the Connect IQ simulator'
def touch():
    c=WClip('metronome-watch-a',APP+' (Fenix 8 47mm)','touch'); c.start()
    c.wtap(360,690,'tap the screen','a tap on the screen starts it, and the ring follows the beat'); c.wtap(360,690,'tap the screen again','another tap stops it',gap=4.5)
    c.wdrag((360,430),(360,560),'drag down','a finger drags down and the tempo goes up',ms=900); c.wdrag((360,560),(360,470),'drag up','up, and it goes down',ms=800)
    c.wdrag((360,420),(360,600),'flick down','a quick flick: the number keeps running after the finger lifts',ms=150,rest=0)
    c.wtap(447,357,'tap right of the beat count','a tap on the right half of the beat count adds a beat ...',gap=3.5); c.wtap(447,357,'tap right of the beat count again',None,gap=1.2); c.wtap(278,357,'tap left of the beat count','... and on the left half takes one away'); c.wtap(278,357,'tap left of the beat count again',None,gap=1.2); time.sleep(1); grab('clips/raw/w1.png')
    for i,see in enumerate(('a tap on a dot changes that beat: silent ...','... accent ...','... and normal again')): c.wtap(334,553,'tap the second dot',see,gap=1.7 if i==0 else 1.3)
    c.stop()
S,U,DN,B=(662,340),(21,468),(50,605),(655,600)
def buttons():
    c=WClip('metronome-watch-b',APP+' (Instinct 3 AMOLED 50mm)','buttons'); c.start()
    c.wtap(*S,'press START','a watch without a touch screen: a box marks what the buttons act on. START plays ...'); c.wtap(*S,'press START again','... and stops',gap=4)
    c.wtap(*U,'press UP','UP moves the box up, to the dots'); c.wtap(*S,'press START','START goes into the dots'); c.wtap(*DN,'press DOWN','DOWN moves to the next dot',gap=1.3); c.wtap(*S,'press START','START changes it',gap=1.3); c.wtap(*B,'press BACK','BACK comes out again',gap=1.5)
    c.wtap(*U,'press UP','up to the settings ...',gap=1.4); c.wtap(*U,'press UP','... and to the tempo',gap=1.2); c.wtap(*S,'press START','START, and now UP and DOWN change the tempo',gap=1.4)
    for i in range(3): c.wtap(*U,'press UP','UP, faster' if i==0 else None,gap=1.2 if i==0 else .7)
    c.wtap(*DN,'press DOWN','DOWN, slower',gap=1.2); c.wtap(*S,'press START','START again to finish',gap=1.3); time.sleep(.5); grab('clips/raw/w2.png'); c.stop()
def settings():
    c=WClip('metronome-watch-settings',APP+' (Fenix 8 47mm)',"The watch app's own settings: feedback, beep tones, vibration strength, tempo step and Water mode."); c.start()
    R=(360,473)
    c.wtap(171,476,'tap the menu icon','the settings open')
    for i in range(4): c.wtap(*R,'tap Feedback','Feedback: each tap goes on to the next of beep, vibration, both and silent' if i==0 else None,gap=1.8 if i==0 else 1.2)
    nxt=lambda see: c.wdrag((360,600),(360,490),'slide up to the next row',see,ms=500,gap=1.4)
    nxt('the next row: the tone of the accent'); c.wtap(*R,'tap the accent tone','another tone'); c.wtap(*R,'tap the accent tone again',None,gap=1.2)
    nxt('the tone of the normal beats'); c.wtap(*R,'tap the normal tone','another tone')
    nxt('the strength of the vibration'); c.wtap(*R,'tap the strength','another strength'); c.wtap(*R,'tap the strength again',None,gap=1.2)
    nxt('Tempo step: how much one press of UP or DOWN changes the tempo'); c.wtap(*R,'tap Tempo step','another step'); c.wtap(*R,'tap Tempo step again',None,gap=1.2)
    nxt('Water mode'); time.sleep(.6); grab('clips/raw/w3.png'); c.wtap(*R,'tap Water mode','Water mode turns the touch screen off, so drops press nothing'); time.sleep(1); grab('clips/raw/w4.png')
    c.stop()
def join():
    """touch + buttons in one file, with the second watch's smaller window centred on white"""
    a,b=(json.load(open(f'clips/raw/metronome-watch-{k}.json')) for k in 'ab'); i='metronome-watch'; A=a['end']
    subprocess.run(['nice','ffmpeg','-nostdin','-loglevel','error','-y','-i',f'clips/raw/{i}-a.mp4','-i',f'clips/raw/{i}-b.mp4','-filter_complex',f'[0:v]trim=0:{A:.3f},setpts=PTS-STARTPTS,fps=30[p];[1:v]trim=0:{b["end"]:.3f},setpts=PTS-STARTPTS,fps=30,crop=692:866:2:0,pad={WW}:{WH}:10:24:white[q];[p][q]concat=n=2:v=1[o]','-map','[o]','-c:v','libx264','-preset','veryfast','-crf','8',f'clips/raw/{i}.mp4'],check=True)
    for e in b['ev']:
        e['t']+=A
        if 'x' in e: e['x']+=8; e['y']+=24
    b['ev'].insert(0,dict(t=A+.1,note=True,see='the second watch has buttons only'))
    json.dump(dict(id=i,app=APP+' (Fenix 8 47mm with touch, then Instinct 3 AMOLED 50mm with buttons only)',about='Metronome on a Garmin watch: start and stop, tempo, beats and dots by touch, then the same with buttons only.',ev=a['ev']+b['ev'],end=A+b['end'],w=WW,h=WH,offset=0),open(f'clips/raw/{i}.json','w'),indent=1)
if __name__=='__main__':
    for x in sys.argv[1:]: globals()[x]()
