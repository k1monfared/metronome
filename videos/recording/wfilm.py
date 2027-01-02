"""Films the watch simulator on display :9 the way film.py films the phone. Touches and button presses are real mouse events."""
import os; os.environ['DISPLAY']=':9'
import sys; sys.path.insert(0,'clips')
from film import *
from Xlib import X,display
from Xlib.ext import xtest
D=display.Display(':9'); WW,WH,OY=712,918,28
def mv(x,y): xtest.fake_input(D,X.MotionNotify,x=int(x),y=int(y)); D.sync()
def btn(dn): xtest.fake_input(D,X.ButtonPress if dn else X.ButtonRelease,1); D.sync()
def grab(f): subprocess.run(['import','-window','root',f])
class WClip(Clip):
    """positions are display pixels; the files get video pixels"""
    def start(s,lead=1.6):
        mv(900,1100); os.makedirs('clips/raw',exist_ok=True); s.w,s.h=WW,WH; s.errf=f'clips/raw/{s.id}.err'
        s.p=subprocess.Popen(['ffmpeg','-nostdin' if False else '-hide_banner','-y','-f','x11grab','-draw_mouse','0','-framerate','30','-video_size',f'{WW}x{WH}','-i',f':9+0,{OY}','-c:v','libx264','-preset','ultrafast','-crf','10',f'clips/raw/{s.id}.mp4'],stdin=subprocess.PIPE,stderr=open(s.errf,'w'))
        for _ in range(80):
            m=re.search(r'start: (\d+\.\d+)',open(s.errf).read())
            if m: break
            time.sleep(.05)
        s.t0=float(m.group(1)); s.last=time.time(); time.sleep(lead); s.last=0
    def wtap(s,x,y,what,see=None,gap=None,ms=90,react=False):
        s.quiet((s.gap if gap is None else gap)-.25); mv(x,y); time.sleep(.25); t=time.time(); btn(1); time.sleep(ms/1000); btn(0); s.last=time.time(); s.log(t-s.t0,x,y-OY,what,see,react)
    def wdrag(s,a,b,what,see=None,ms=900,rest=.3,gap=None):
        s.quiet((s.gap if gap is None else gap)-.2); mv(*a); time.sleep(.2); t=time.time(); btn(1)
        n=max(4,ms//30)
        for i in range(1,n+1): mv(a[0]+(b[0]-a[0])*i/n,a[1]+(b[1]-a[1])*i/n); time.sleep(ms/1000/n)
        u=time.time(); time.sleep(rest); btn(0); s.last=time.time(); s.log(t-s.t0,a[0],a[1]-OY,what+', start',see,False); s.log(u-s.t0,b[0],b[1]-OY,what+', end',None,False)
    def stop(s,hold=2.2,**kw):
        s.quiet(hold); s.end=time.time()-s.t0; s.p.stdin.write(b'q'); s.p.stdin.flush(); s.p.wait(timeout=20)
        json.dump(dict(id=s.id,app=s.app,about=s.about,ev=s.ev,end=s.end-.1,w=WW,h=WH,offset=0,**kw),open(f'clips/raw/{s.id}.json','w'),indent=1); print(f'{s.id}: filmed {s.end:.0f} s',flush=True)
