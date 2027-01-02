"""Metronome's phone clips (no watch). python3 clips/metronome.py tempo beats ..."""
import sys; sys.path.insert(0,'clips')
from film import *
M='com.k1monfared.metronome'; APP='Metronome for Android 1.2'; PLAY=(540,2037)
def T(x,w=.8):
    p=x if isinstance(x,tuple) else cen(find(x,True)); sh(f'input tap {p[0]} {p[1]}'); time.sleep(w)
def cen(n): return ((n[1][0]+n[1][2])//2,(n[1][1]+n[1][3])//2)
def L(pre=False):
    d={}
    for n in nodes():
        if n[0] and n[0] not in d: d[n[0]]=cen(n)
    return d
def P(d,start):
    k=[k for k in d if k.startswith(start)]
    if not k: raise SystemExit(f'no {start!r} in {list(d)}')
    return d[k[0]]
def fresh():
    sh(f'am force-stop {M}; pm clear {M}; pm grant {M} android.permission.POST_NOTIFICATIONS; monkey -p {M} -c android.intent.category.LAUNCHER 1; cmd statusbar collapse'); time.sleep(3.5)
    if find('Skip',True): T('Skip')
    return L()
def clear(c):
    f=[q for q in nodes() if q[3]=='EditText'][0][1]; x,y=f[2]-40,(f[1]+f[3])//2+8
    t=time.time(); sh(f'input tap {x} {y}'); c.log(t-c.t0,x,y,'tap the text field',None,False); time.sleep(.5)
    sh('input keyevent '+'67 '*24); c.last=time.time(); time.sleep(.3); print('field now',[q for q in nodes() if q[3]=='EditText'][0][0:1])
def beats(d): return {int(k.split()[1].rstrip(',')):v for k,v in d.items() if k.startswith('Beat ') and 'Tap to change' in k}
UPS=((540,1750),(540,1000))

def tempo():
    d=fresh(); s=P(d,'Tempo, '); c=Clip('metronome-tempo',APP,'Setting the tempo: the slider, the step buttons, and typing an exact number.'); c.start()
    s1=[n for n in nodes() if n[0].startswith('Tempo, ')][0][1]; x0=lambda b:int(s1[0]+22+(b-2)/498*(s1[2]-s1[0]-44)); b0=int([k for k in d if k.startswith('Tempo, ')][0].split()[1])
    c.tap(PLAY,'tap play','the metronome plays, at 100 beats per minute')
    c.drag([(x0(b0),s[1]),(x0(200),s[1])],'drag the slider right','the slider moves the tempo in big steps',steps=20)
    c.drag([(x0(200),s[1]),(x0(120),s[1])],'drag the slider left','and back down',steps=16)
    for k,see in (('+10','the buttons change it by 10, ...'),('+5','... 5 ...'),('+1','... or 1'),('-1','and the same going down: 1, ...'),('-5','... 5 ...'),('-10','... and 10')): c.tap(d[k],f'tap {k}',see,gap=1.2)
    num=(480,447); c.tap(num,'tap the number','the number is tapped and a box opens for an exact tempo'); time.sleep(1); clear(c); c.type('92','92 is typed',gap=.4)
    c.tap('Set','tap Set','the tempo is exactly 92'); c.tap(PLAY,'tap stop','stopped',gap=3); c.stop()
def beats_():
    d=fresh()
    for _ in range(3): T(d['+'],.4)
    b=beats(L()); print(b); d=fresh(); b4=beats(d)
    c=Clip('metronome-beats',APP,'Beats per bar and the circles: accent, normal and silent beats, up to 16 in two rows, then 7/8 as 3 + 2 + 2.'); c.start()
    c.tap(b4[2],'tap the second circle','each tap changes a beat: from normal ...'); c.tap(b4[2],'tap it again','... through silent and accent ...',gap=1.2); c.tap(b4[2],'tap it a third time','... and back to normal',gap=1.2)
    for i in range(5): c.tap(d['+'],'tap plus','plus adds beats' if i==0 else 'from nine beats the circles sit in two rows' if i==4 else None,gap=1.4 if i in(0,) else .7)
    for i in range(2): c.tap(d['-'],'tap minus','minus takes beats away, down to seven' if i==0 else None,gap=1.6 if i==0 else .8)
    n=0
    for k in (2,3,5,7): c.tap(b[k],f'tap circle {k}','2, 3, 5 and 7 are made silent, leaving 1, 4 and 6' if k==2 else None,gap=1.6 if k==2 else .9)
    c.tap(PLAY,'tap play','7/8 as 3 + 2 + 2: the beat falls on 1, 4 and 6'); c.tap(PLAY,'tap stop','stopped',gap=9); time.sleep(.5); print([k for k in L() if k.startswith('Beat ')]); c.stop()
def sound():
    d=fresh(); c=Clip('metronome-sound-vibrate',APP,'Sound and vibration: pick the clicks, switch vibration on and set its strength, then play with vibration only.'); c.start()
    a=find('Accent sound',True); 
    if not a: c.tap(d['Sound'],'tap Sound','Sound is switched on')
    N=nodes(); row=lambda s:[cen(q) for q in N if q[0] not in('Accent sound','Normal sound') and abs(cen(q)[1]-cen([z for z in N if z[0]==s][0])[1])<50][-1]
    p=row('Accent sound'); c.tap(p,'tap the accent sound','Sound is on. The list of sounds for the accent opens'); time.sleep(.7); o=[q for q in nodes() if q[0]]; print([q[0] for q in o]); c.tap(cen(o[3]),'tap a sound','one is picked, and played once as the list closes')
    p=row('Normal sound'); c.tap(p,'tap the normal sound','the same for the normal beats'); time.sleep(.7); o=[q for q in nodes() if q[0]]; c.tap(cen(o[4]),'tap a sound','picked, and played once')
    c.tap(d['Vibrate'],'tap Vibrate','Vibrate is switched on, and its strength appears'); time.sleep(.8); e=L()
    if '25%' not in e or e['25%'][1]>1850: c.swipe(*UPS,'scroll down','the strengths',ms=500); time.sleep(.5); e=L()
    for k in ('25%','50%','75%','100%'): c.tap(e[k],f'tap {k}','from 25% ...' if k=='25%' else '... to 100%' if k=='100%' else None,gap=1.1)
    d2=L(); c.tap(d2['Sound'],'tap Sound','Sound is switched off: only vibration is left'); c.tap(PLAY,'tap play','it plays with vibration only'); c.tap(PLAY,'tap stop','stopped',gap=5); c.stop()
def lights():
    d=fresh(); c=Clip('metronome-lights',APP,'Seeing the beat: the Circles, Screen and Light buttons while the metronome plays.'); on={q:1 for q in ()}; c.start()
    c.tap(PLAY,'tap play','the metronome plays')
    c.tap(d['Circles'],'tap Circles','the circles light up with each beat',gap=2.5); c.tap(d['Screen'],'tap Screen','the whole screen flashes too',gap=4)
    c.tap(d['Light'],'tap Light','the camera light blinks on all beats',gap=4); c.tap(d['Light'],'tap Light again','then on the accent only',gap=3); c.tap(d['Light'],'tap Light a third time','then it is off',gap=3)
    c.tap(d['Screen'],'tap Screen','the screen stops flashing'); c.tap(PLAY,'tap stop','stopped',gap=4); c.stop()
def land():
    d=fresh(); T(PLAY,1.5); sh('input swipe 540 1750 540 700 500'); time.sleep(1); e=L(); T(PLAY,1); print({k:v for k,v in e.items() if ' ms' in k}); fresh()
    c=Clip('metronome-land-on-the-beat',APP,'Land on the beat: small shifts while it plays, to put the clicks on the beat of another song.'); c.start()
    c.tap(PLAY,'tap play','the metronome plays'); c.swipe((540,1750),(540,700),'scroll down','below, "Land on the beat" is there while it plays',ms=500)
    for i,(k,see) in enumerate((('-20 ms','the clicks come 20 ms earlier with each tap'),('-20 ms',None),('-20 ms',None),('-5 ms','smaller steps of 5 ms'),('-5 ms',None),('+5 ms','and later, by 5 ms ...'),('+20 ms','... or 20 ms'),('+20 ms',None))): c.tap(e[k],f'tap {k}',see,gap=2 if i in(0,3,5) else 1.3)
    c.tap(PLAY,'tap stop','stopped, and the buttons go away',gap=4); c.stop()
    p='clips/raw/metronome-land-on-the-beat.json'; j=json.load(open(p)); j['extra']=['The clip has no sound, and no song is playing next to it on the phone. The change is in the sound only: nothing on the screen moves with these buttons except the button that is pressed.']; json.dump(j,open(p,'w'))
def presets():
    d=fresh(); T(d['+10']); T(d['Save preset']); f=[q for q in nodes() if q[3]=='EditText'][0]; T(cen(f)); sh('input keyevent 123; input keyevent '+'67 '*20+"; input text 'Slow%sblues'"); T('Save',1); 
    for _ in range(2): T(d['+10'],.4)
    time.sleep(8)      # the 'Saved' message goes away
    c=Clip('metronome-presets',APP,'Presets: save a tempo and beats under a name, load it, share it, rename it and delete it, and move them all in a file.'); c.start()
    c.tap(d['Save preset'],'tap Save','Save, in the bottom bar, asks for a name'); time.sleep(1); clear(c); c.type('Warm up','a name is typed: Warm up',gap=.4); c.tap('Save','tap Save in the box','saved')
    c.tap('Presets','tap the Presets tab','the Presets tab lists the saved ones'); time.sleep(.6); N=[q for q in nodes() if q[0]]; print([q[0] for q in N]); m=[cen(q) for q in N if q[0]=='More']; r={q[0]:cen(q) for q in N}
    mo=lambda s: min(m,key=lambda p:abs(p[1]-r[s][1]))
    c.tap(mo('Slow blues'),'tap More','More, beside a preset, has the rest'); c.tap('Load into editor','tap Load into editor','it is loaded into the Metronome tab'); c.tap('Presets','tap the Presets tab','back to the list')
    c.tap(mo('Slow blues'),'tap More',None); q=[z for z in nodes() if z[0]=='Share'][-1]; c.tap(cen(q),'tap Share in the menu','one preset can be sent to someone'); time.sleep(1); c.key(4,2.2); c.note('the share sheet closes')
    c.tap(mo('Slow blues'),'tap More',None); c.tap('Rename','tap Rename','it can be renamed'); time.sleep(1); clear(c); c.type('Blues','a new name is typed: Blues',gap=.4); b=[z for z in nodes() if z[0] in('Rename','Save','OK','Done')][-1]; c.tap(cen(b),'confirm the name','renamed')
    time.sleep(.8); N=[q for q in nodes() if q[0]]; m=[cen(q) for q in N if q[0]=='More']; r={q[0]:cen(q) for q in N}
    c.tap(mo('Blues'),'tap More',None); c.tap('Delete','tap Delete','or deleted: it asks first'); time.sleep(.8); b=[z for z in nodes() if z[0]=='Delete'][-1]; c.tap(cen(b),'tap Delete in the box','deleted')
    c.tap('Export','tap Export','Export writes all presets to a file'); time.sleep(1); c.key(4,2); c.note('the file screen closes'); time.sleep(.6)
    if not find('Import',True): sh('input keyevent 4'); time.sleep(.6)
    c.tap('Import','tap Import','Import reads them back from a file'); time.sleep(1); c.key(4,2); c.note('the file screen closes'); c.tap('Share','tap Share at the top','and Share sends them all'); c.stop(3)
def settings():
    d=fresh(); c=Clip('metronome-settings',APP,'The settings: vibration, screen, colors of the lights, backup, and what to download for a Garmin watch.'); c.start()
    c.tap('Settings','tap the Settings tab','the Settings tab'); time.sleep(.6); e=L(); print(list(e)[:25]); v=[k for k in e if k in('Media','Alarm','Ring','Notification','Touch','Default','Standard')]
    if v: c.tap(e[v[1] if len(v)>1 else v[0]],f'tap {v[1] if len(v)>1 else v[0]}','if you cannot feel the vibration, try another method ...')
    c.tap(e['Test vibration'],'tap Test vibration','... and test it'); c.tap(e['Vibration help'],'tap Vibration help','Vibration help lists what to check on the phone'); c.key(4,3); c.note('the help closes'); time.sleep(.6)
    def sc(see,a=1700,b=900): c.swipe((540,a),(540,b),'scroll down',see,ms=800,gap=1.3); time.sleep(.9); return L()
    e=L()
    if e.get('Dimmed',(0,9999))[1]>1900: e=sc('Keep the screen on')
    k=[q for q in e if q=='Always' or 'playing' in q]; c.tap(e[k[-1]],f'tap {k[-1]}','the screen can be kept on'); c.tap(e['Dimmed'],'tap Dimmed','and dimmed meanwhile')
    e=sc('Lights: the colors'); N=nodes(); a=[cen(q) for q in N if q[0]=='Purple']; g=[cen(q) for q in N if q[0]=='Green']; print(a,g); c.tap(a[0],'tap purple for the accent','a color for the accent ...'); c.tap(g[-1],'tap green for the normal beats','... and one for the normal beats')
    ms=[q for q in e if q.endswith(' ms')]
    if not ms: e=sc('the length of the screen flash',1500,1100); ms=[q for q in e if q.endswith(' ms')]
    c.tap(e['700 ms'],'tap 700 ms','how long the screen flash lasts'); e=sc('Backup: these settings can be saved to a file and loaded again'); 
    e=sc('Garmin watch: the two downloads a watch needs'); 
    if not any(q[3]=='EditText' for q in nodes()): e=sc('the search for your watch model')
    f=[q for q in nodes() if q[3]=='EditText'][0]; c.tap(cen(f),'tap the model field','the watch model is searched for'); c.type('fenix 8','fenix 8 is typed',gap=.8,delay=.05); time.sleep(.8); r=[q for q in nodes() if 'nix 8' in q[0] and q[3]!='EditText']; print([q[0][:50] for q in r]); c.tap(cen(r[0]),'tap a model','and the one file for it can be downloaded'); c.stop(3)
def extra(id,*t):
    x=f'clips/raw/{id}.json'; j=json.load(open(x)); j['extra']=list(t); json.dump(j,open(x,'w'))
if __name__=='__main__':
    for a in sys.argv[1:]:
        try: globals()[a]()
        except (SystemExit,KeyError,IndexError) as e: print('STOPPED',a,repr(e)[:600]); sh('pkill -INT screenrecord')
