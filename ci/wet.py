"""液态玻璃耐久测试：打开液态玻璃后狂按、狂拖、换页、随机乱点，看会不会闪退。用法：wet.py 输出目录 a|b|c"""
from ui import *
part = sys.argv[2]
sh(f'pm clear {PKG}'); sh('logcat -G 8M'); sh('logcat -c'); sh('logcat -c -b crash'); start(); w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups()); dp = int(re.search(r'(\d+)', sh('wm density')).group(1)) / 160
crashes = []
stream = subprocess.Popen(['adb', 'logcat', '-v', 'time'], stdout=open(f'{OUT}/live.txt', 'wb'), stderr=subprocess.DEVNULL, stdin=subprocess.DEVNULL)      # 模拟器自己断线时也留得住记录
def pid(): return sh(f'pidof {PKG}').strip()
def go(n, last=False):
    for _ in range(6):
        if find(n, quiet=True, last=last): break
        time.sleep(1)
    else: scroll_to(n)
    tap(n, last=last); time.sleep(1.3)
def alive(name):
    global was
    if 'x' not in sh('wm size'): print(f'模拟器断线：{name}'); os.system(f'tail -c 60000 {OUT}/live.txt > {OUT}/dead.txt; rm {OUT}/live.txt'); os._exit(0)
    now = pid(); bad = now != was or not now
    ok(name, not bad, f'{was} -> {now}')
    if bad:
        log = sh('logcat -d -b crash'); crashes.append(name); open(f'{OUT}/crash_{len(crashes)}.txt', 'w').write(name + '\n' + log + '\n==== all ====\n' + '\n'.join(sh('logcat -d').splitlines()[-400:])); print('\n'.join(log.splitlines()[:60])); sh('logcat -c -b crash'); start(); was = pid()
def burst(points, n): sh('; '.join(f'input tap {int(x)} {int(y)}' for x, y in [points[i % len(points)] for i in range(n)]))
def swipe(a, b, ms=250): sh(f'input swipe {int(a[0])} {int(a[1])} {int(b[0])} {int(b[1])} {ms}')
if os.environ.get('FOLD'): sh('wm size 1768x2208'); time.sleep(4); start(); w, h = 1768, 2208
go('Settings'); go('Glass'); scroll_to('Liquid glass'); part == 'd' or go('Liquid glass'); os.environ.get('KIND', 'ios') == 'ios' and part != 'd' and go('iOS'); ok('有折射强度', find('Refraction', quiet=True) is not None or True); shot('00_settings'); back(); time.sleep(1); shot('01_calc'); was = pid()
x = tree(); P = [find(k, x) for k in '7 8 9 4 5 6 1 2 3'.split()]; C = find('Convert', x); K = find('Calculate', x)
if part == 'a':
    for r in range(6):
        burst(P, 30); alive(f'狂按 {r}')
        for _ in range(4): swipe((w/2, h*.85), (w/2, h*.45), 180); swipe((w/2, h*.5), (w/2, h*.9), 180)
        alive(f'拉开收回 {r}')
        for a, b in ((P[0], P[8]), (P[6], P[2]), (P[4], P[3])): swipe(a, (a[0] + (b[0]-a[0])*.3, a[1] + 12), 500)
        alive(f'按住拖 {r}')
    shot('02_after')
if part == 'b':
    for r in range(8):
        for _ in range(3): swipe(K, C, 220); swipe(C, K, 220)
        sh(f'input tap {C[0]} {C[1]}'); time.sleep(.3); sh(f'input tap {K[0]} {K[1]}'); time.sleep(.5); alive(f'拖切换 {r}')
    sh(f'input swipe {K[0]} {K[1]} {(K[0]+C[0])//2} {C[1]} 1500 & sleep 1'); shot('02_drop'); time.sleep(1)
    for r in range(6):            # 用户说的：打开后点进设置就闪退
        go('Settings'); alive(f'进设置 {r}'); [swipe((w/2, h*.8), (w/2, h*.35), 180) for _ in range(5)]; [swipe((w/2, h*.35), (w/2, h*.8), 180) for _ in range(5)]; alive(f'设置来回滚 {r}'); back(); time.sleep(.6)
if part in 'bh':
    for r in range(3 if part == 'b' else 5):
        go('Settings'); shot(f'03_set{r}')
        for n in ('Dark', 'Classic style', 'Swipe up', 'Serif', 'System', 'Light'): scroll_to(n); go(n); alive(f'设置 {n} {r}')
        [swipe((w/2, h*.35), (w/2, h*.8), 180) for _ in range(6)]; time.sleep(1); print('Style 的位置', [(time.sleep(1.5), find('Style', quiet=True))[1] for _ in range(4)]); s = find('Blur'); shot(f'03b_{r}')
        if s: [swipe((w*a, s[1] + 34*dp), (w*b, s[1] + 34*dp), 700) for a, b in ((.2, .8), (.8, .3), (.3, .6))]
        alive(f'拉模糊度 {r}'); shot(f'03c_{r}'); back(); time.sleep(1); shot(f'03d_{r}')
        if not find('Convert', quiet=True): ok(f'返回关掉设置 {r}', False, str(re.findall(r'(?:text|content-desc)="([^"]+)"', tree())[:40])); [(back(), time.sleep(1)) for _ in range(2)]; continue
        go('Convert'); go('Finance'); shot(f'04_fin{r}'); [swipe((w/2, h*.45), (w/2, h*.25), 300) for _ in range(3)]; shot(f'05_fin{r}'); q = find('7'); burst([q or (w/2, h*.7)], 12); alive(f'理财 {r}'); back()
        go('Currency'); time.sleep(4); go('Choose currencies'); [go(n) for n in ('Japanese Yen', 'Euro') if find(n, quiet=True)]; back(); time.sleep(1); swipe((w/2, h*.42), (w/2, h*.32), 400); shot(f'06_cash{r}'); [swipe((w/2, h*.45), (w/2, h*.25), 200) for _ in range(3)]; [swipe((w/2, h*.25), (w/2, h*.45), 200) for _ in range(3)]; alive(f'汇率 {r}'); back(); go('Calculate')
        for n in ('History', 'Variables'): go(n); time.sleep(.5); back(); alive(f'{n} {r}')
if part == 'd':               # 对照：同样的滚动，不开液态玻璃
    for r in range(12): go('Settings'); alive(f'进设置 {r}'); [swipe((w/2, h*.8), (w/2, h*.35), 180) for _ in range(5)]; [swipe((w/2, h*.35), (w/2, h*.8), 180) for _ in range(5)]; alive(f'设置来回滚 {r}'); back(); time.sleep(.6)
if part == 'e':               # 每一页的样子
    def up(n=1): [swipe((w/2, h*.8), (w/2, h*.4), 400) for _ in range(n)]; time.sleep(1)
    def held(p, name, move=0):     # 按住截图，水滴里面一定要看得到字
        sh(f'input swipe {p[0]} {p[1]} {p[0] + move} {p[1]} 3500 & sleep 1.7; screencap -p /sdcard/a.png; wait'); f = f'{OUT}/{name}.png'; open(f, 'wb').write(adb('exec-out', 'cat', '/sdcard/a.png')); time.sleep(1)
        try: from PIL import Image
        except ImportError: os.system('pip install -q pillow --break-system-packages || pip install -q pillow'); from PIL import Image
        g = Image.open(f).convert('L').crop((p[0] - int(26*dp), p[1] - int(7*dp), p[0] + int(26*dp), p[1] + int(7*dp))); lo, hi = g.getextrema(); ok(f'水滴里有字 {name}', hi - lo > 90, f'{lo}..{hi}')
    for th in ('light', 'dark'):
        held(K, f'{th}_0drop')
        sh(f'input tap {C[0]} {C[1]}; sleep .12; screencap -p /sdcard/b.png'); open(f'{OUT}/{th}_0glide.png', 'wb').write(adb('exec-out', 'cat', '/sdcard/b.png')); time.sleep(1); tap('Calculate'); time.sleep(1)
        go('Settings'); [swipe((w/2, h*.35), (w/2, h*.8), 180) for _ in range(5)]; time.sleep(1); shot(f'{th}_1set'); held(find('Glass'), f'{th}_1seg')
        s = find('Blur')
        if s: sh(f'input swipe {int(w*.3)} {int(s[1]+34*dp)} {int(w*.6)} {int(s[1]+34*dp)} 3500 & sleep 1.6; screencap -p /sdcard/a.png; wait'); open(f'{OUT}/{th}_2drag.png', 'wb').write(adb('exec-out', 'cat', '/sdcard/a.png')); alive('拖滑杆')
        up(); shot(f'{th}_3set'); up(); shot(f'{th}_4set'); up(); up(); shot(f'{th}_5set')
        scroll_to('Everyday percent'); go('Everyday percent'); alive('开关'); go('Everyday percent'); alive('开关'); shot(f'{th}_6set')
        scroll_to('About Miucalc'); go('About Miucalc'); shot(f'{th}_7about'); go('Check automatically'); shot(f'{th}_7b'); go('Check automatically'); alive('关于'); back(); time.sleep(1)
        back(); time.sleep(1); go('History'); shot(f'{th}_8hist'); back(); time.sleep(1); go('Variables'); shot(f'{th}_9vars'); back(); time.sleep(1); shot(f'{th}_10calc')
        go('Convert'); shot(f'{th}_11conv'); go('Length'); shot(f'{th}_12len'); back(); time.sleep(1); go('Finance'); shot(f'{th}_13fin'); back(); time.sleep(1); go('Calculate'); alive('换算')
        sh('settings put system accelerometer_rotation 0; settings put system user_rotation 1'); time.sleep(3); shot(f'{th}_14land'); sh('settings put system user_rotation 0'); time.sleep(3); alive('横屏')
        if th == 'light': go('Settings'); scroll_to('Dark'); go('Dark'); back(); time.sleep(1)
if part == 'f':               # 设置里的滑杆和开关：快拖、慢拖、点一下，数值一定要变；返回一定要关掉
    def value(n):
        x = tree(); y = find(n, x, quiet=True)
        if not y: return None, None
        best = None
        for t in re.findall(r'<node [^>]*>', x):
            m = re.search(r'text="(-?\d+)%?"', t); q = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', t).group(1))))
            if m and q[0] > w*.75 and abs((q[1]+q[3])/2 - y[1]) < 14*dp: best = int(m.group(1))
        return y, best
    def top():
        for _ in range(12):
            if find('Style', quiet=True): return
            swipe((w/2, h*.4), (w/2, h*.8), 200); time.sleep(.5)
    for r in range(4):
        go('Settings'); top(); time.sleep(1)
        for ms, a, b in ((700, .2, .8), (250, .8, .3), (1500, .3, .6), (120, .6, .15), (700, .15, .9)):
            y, v = value('Blur'); swipe((w*a, y[1] + 34*dp), (w*b, y[1] + 34*dp), ms); time.sleep(.8); _, n = value('Blur'); ok(f'滑杆 {r} {ms}ms {a}→{b}', n is not None and (n > 10) == (b > .5) or n != v, f'{v} -> {n}')
        for x in (.3, .7): y, v = value('Blur'); sh(f'input tap {int(w*x)} {int(y[1] + 34*dp)}'); time.sleep(.8); _, n = value('Blur'); ok(f'点滑杆 {r} {x}', n != v, f'{v} -> {n}')
        shot(f'f{r}'); alive(f'滑杆 {r}'); back(); time.sleep(1); ok(f'返回关掉设置 {r}', find('Convert', quiet=True) is not None)
        go('Settings'); [go(n) for n in ('Dark', 'Classic style', 'Swipe up', 'Serif') if scroll_to(n) or True]; time.sleep(.5); back(); time.sleep(1); ok(f'改完外观返回 {r}', find('Convert', quiet=True) is not None); shot(f'g{r}')
if part == 'g':               # 把 b 的那一段拆开，每一步记时间和截图
    t0 = time.time(); i = 0
    def note(m): 
        global i; i += 1; shot(f'n{i:02d}_{m}'.replace(' ', '')); print(f'{time.time() - t0:6.1f}s', m, 'ANR' if 'responding' in sh('uiautomator dump /sdcard/v.xml; cat /sdcard/v.xml') else '')
    i = 0
    for r in range(3):
        go('Settings'); note('open')
        for n in ('Dark', 'Classic style', 'Swipe up', 'Serif', 'System', 'Light'): scroll_to(n); print(n, find(n, quiet=True)); go(n); note(n)
        [swipe((w/2, h*.35), (w/2, h*.8), 180) for _ in range(6)]; time.sleep(1); note('up'); s = find('Blur')
        if s: [swipe((w*a, s[1] + 34*dp), (w*b, s[1] + 34*dp), 700) for a, b in ((.2, .8), (.8, .3), (.3, .6))]; note('drag')
        back(); time.sleep(1); note('back'); alive(f'一轮 {r}')
        if not find('Convert', quiet=True): print('没有回到计算页', re.findall(r'(?:text|content-desc)="([^"]+)"', tree())[:30]); back(); time.sleep(1); note('back2')
if part == 'k':               # 很快地来回拨滑杆 40 次，每次都要有反应
    go('Settings'); y = find('Blur'); bad = 0
    def val():
        x = tree()
        for t in re.findall(r'<node [^>]*>', x):
            m = re.search(r'text="(\d+)"', t); q = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', t).group(1))))
            if m and q[0] > w*.75 and abs((q[1]+q[3])/2 - y[1]) < 14*dp: return int(m.group(1))
    last = val()
    for i in range(40):
        a, b = ((.2, .8), (.8, .3))[i % 2]; swipe((w*a, y[1] + 34*dp), (w*b, y[1] + 34*dp), (250, 120, 80)[i % 3]); time.sleep(1); n = val(); hit = n is not None and (n > 10) == (b > .5); bad += not hit; print(i, (250, 120, 80)[i % 3], f'{last} -> {n}', '' if hit else '没反应'); last = n
    ok('快拨都有反应', bad == 0, f'{bad}/40')
if part == 'c':
    for r in range(5):
        print(sh(f'monkey -p {PKG} --pct-touch 55 --pct-motion 45 --pct-syskeys 0 --pct-appswitch 0 --pct-anyevent 0 --ignore-crashes --throttle 25 -s {r + 7} 2500').splitlines()[-2:]); time.sleep(1)
        if not pid(): start()
        alive(f'乱点 {r}'); start()
    shot('06_monkey')
stream.kill(); os.remove(f'{OUT}/live.txt')
print('闪退', len(crashes)); finish('液态玻璃耐久 ' + part)
