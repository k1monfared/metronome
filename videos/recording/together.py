"""metronome-together: phone and watch filmed at once, put side by side on one 1920x2400 picture. Needs relay.py, the patched builds and raw/wr.prg."""
from wfilm import *
from metronome import M,cen,L
CW,CH,WX,WYO=1920,2400,1148,743          # the watch picture sits at (WX,WYO)
class Both(Clip):
    def start(s,lead=1.8):
        i=s.id; s.w_=WClip(i+'-w',s.app,''); s.w_.start(0); super().start(lead)
    def stop(s,hold=2.2):
        s.quiet(hold); i=s.id; super().stop(0); s.w_.stop(0)
        d=json.load(open(f'clips/raw/{i}.json')); P=packets(f'clips/raw/{i}.mp4'); off=[]
        for e in d['ev']:
            if e.get('note'): continue
            b=[p for p in P if p<e['t']-.12]; a=[p for p in P if p>=e['t']-.12]
            if a and b and a[0]-b[-1]>.45 and a[0]-e['t']<.45: off.append(a[0]-e['t'])
        off.sort(); m=off[len(off)//2] if off else .08; print('matched',len(off),'offset',m)
        os.replace(f'clips/raw/{i}.mp4',f'clips/raw/{i}-p.mp4'); dly=s.w_.t0-s.t0+m; E=d['end']+m
        w=f'trim=start={-dly:.3f},setpts=PTS-STARTPTS' if dly<0 else f'tpad=start_mode=clone:start_duration={dly:.3f}'
        subprocess.run(['nice','ffmpeg','-nostdin','-loglevel','error','-y','-i',f'clips/raw/{i}-p.mp4','-i',f'clips/raw/{i}-w.mp4','-filter_complex',
          f'color=white:s={CW}x{CH}:r=30:d={E:.3f}[k];[0:v]fps=30,tpad=stop_mode=clone:stop_duration=9[p];[1:v]fps=30,crop=704:912:4:3,{w},tpad=stop_mode=clone:stop_duration=9[q];[k][p]overlay=0:0[a];[a][q]overlay={WX}:{WYO}[o]','-map','[o]','-t',f'{E:.3f}','-c:v','libx264','-preset','veryfast','-crf','10',f'clips/raw/{i}.mp4'],check=True)
        d.update(w=CW,h=CH,offset=m,end=E-m,extra=['Phone on the left, watch on the right, recorded at the same moment. All touches are on the phone.','Filmed with the patched filming builds of the phone app, the add-on and the watch app: the only change is that their messages go through a small relay on the same computer, because the watch simulator has no Bluetooth link to the emulator. What the apps show and do is the same.'])
        json.dump(d,open(f'clips/raw/{i}.json','w'),indent=1)
def ready():
    sh(f'am force-stop {M}; am force-stop {M}.garmin; pm clear {M}; pm grant {M} android.permission.POST_NOTIFICATIONS; monkey -p {M} -c android.intent.category.LAUNCHER 1; cmd statusbar collapse'); time.sleep(4)
def together():
    ready(); d=L(); print(d); SEND=d['Send to watch']; sh(f'input tap {SEND[0]} {SEND[1]}'); time.sleep(3); grab('clips/raw/t0.png')
    c=Both('metronome-together','Metronome for Android 1.2 with the watch add-on, and the watch app on a Fenix 8 47mm in the simulator','Phone and Garmin watch together: send a tempo, start either one or both, and let the watch follow the phone.'); c.start()
    c.tap(d['+10'],'tap +10','the phone is set to 110, ...'); c.tap(d['+10'],'tap +10 again','... 120',gap=1)
    c.tap(SEND,'tap Send','Send: the watch changes to 120 too')
    c.tap(d['Play Watch'],'tap the Watch play button','the middle button starts the watch, from the phone',gap=3); c.tap(d['Play Watch'],'tap it again','and stops it',gap=4)
    c.tap(d['Play Phone'],'tap the Phone play button','the left button plays on the phone only'); c.tap(d['Play Phone'],'tap it again','stopped',gap=3)
    c.tap(d['Play Phone and watch'],'tap the Phone and watch play button','the right button plays on both'); c.tap(d['Play Phone and watch'],'tap it again','both stop',gap=4.5)
    c.tap(d['Watch'],'tap the Watch tab','the Watch tab shows the connected watch',gap=2.2); time.sleep(.8); n=find('Watch follows the phone',True); c.tap((965,cen(n)[1]),'turn on Watch follows the phone','"Watch follows the phone" is switched on')
    c.tap(d['Metronome'],'tap the Metronome tab','back on the Metronome tab'); c.tap(d['-10'],'tap -10','now every change goes to the watch by itself: the tempo ...'); c.tap(d['+'],'tap plus beats','... and the beats',gap=2.6); c.stop(3.2)
if __name__=='__main__': together()
