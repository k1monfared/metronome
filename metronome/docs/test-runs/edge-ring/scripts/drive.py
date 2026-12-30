import sys,time,subprocess,json,os
from Xlib import X,display
from Xlib.ext import xtest
dev=sys.argv[1]; D=display.Display()
j=json.load(open(os.path.expanduser('~/.Garmin/ConnectIQ/Devices/%s/simulator.json'%dev)))
L=j['display']['location']; W,H,OX,OY=L['width'],L['height'],L['x'],L['y']+28
K={k['id']:k['location'] for k in j['keys']}
OUT='/run-out/shots/'+dev; os.makedirs(OUT,exist_ok=True)
def mv(x,y): xtest.fake_input(D,X.MotionNotify,x=int(x),y=int(y)); D.sync()
def btn(t): xtest.fake_input(D,t,1); D.sync()
def click(x,y,hold=.1,after=.45): mv(x,y); time.sleep(.05); btn(X.ButtonPress); time.sleep(hold); btn(X.ButtonRelease); time.sleep(after)
def key(k,n=1):
    l=K[k]
    for _ in range(n): click(l['x']+l['width']/2,l['y']+28+l['height']/2)
def tap(fx,fy): click(OX+W*fx,OY+H*fy)
def drag(fy0,fy1):
    x=OX+W/2; mv(x,OY+H*fy0); btn(X.ButtonPress)
    for i in range(1,11): mv(x,OY+H*(fy0+(fy1-fy0)*i/10)); time.sleep(.03)
    time.sleep(.3); btn(X.ButtonRelease); time.sleep(.8)
def shot(name,full=False):
    a=['import','-window','root']+([] if full else ['-crop','%dx%d+%d+%d'%(W,H,OX,OY),'+repage'])
    subprocess.run(a+[OUT+'/'+name+'.png'],check=True)
def frames(n,c=0,pre='beats'):
    for i in range(c or (30 if n==7 else 14)): shot('%s%d-run%02d'%(pre,n,i)); time.sleep(.12)
shot('00-start')
if dev in ('fr55','instinct2'):
    key('enter'); time.sleep(.6); frames(4,12,'dots'); key('enter')
    key('up',2); shot('01-focus-settings'); key('enter'); time.sleep(.5); key('down',3); shot('02-menu'); key('enter'); shot('03-menu-edge'); key('esc'); time.sleep(.5)
    shot('04-back'); key('up',2)      # focus on beats
    def beats(delta):
        key('enter'); key('up' if delta>0 else 'down',abs(delta)); key('enter')
    cur=4
    for n in (3,4,7):
        beats(n-cur); cur=n; shot('beats%d-stopped'%n)
        key('up'); key('enter'); time.sleep(.6); frames(n); key('enter')   # START, stop
        key('down')                                                        # START wraps to beats
    beats(9); shot('beats16-stopped')
else:
    tap(.08,.5); time.sleep(.6); shot('01-menu-open')
    if 'down' in K: key('down',3); shot('02-menu'); key('enter')
    else: drag(.75,.25); shot('02-menu'); tap(.5,.64)
    shot('03-menu-edge'); key('esc'); time.sleep(.6); shot('04-back')
    cur=4
    for n in (3,4,7):
        for _ in range(abs(n-cur)): tap(.62 if n>cur else .38,.24)
        cur=n; shot('beats%d-stopped'%n); key('enter'); time.sleep(.6); frames(n)
        if n==7: shot('beats7-full',True)
        key('enter')
