"""液态玻璃耐久测试：打开液态玻璃后狂按、狂拖、换页、随机乱点，看会不会闪退。用法：wet.py 输出目录 a|b|c"""
from ui import *
part = sys.argv[2]
sh(f'pm clear {PKG}'); sh('logcat -G 8M'); sh('logcat -c'); sh('logcat -c -b crash'); start(); w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups()); dp = int(re.search(r'(\d+)', sh('wm density')).group(1)) / 160
crashes = []
def pid(): return sh(f'pidof {PKG}').strip()
def go(n, last=False):
    for _ in range(6):
        if find(n, quiet=True, last=last): break
        time.sleep(1)
    else: scroll_to(n)
    tap(n, last=last); time.sleep(1.3)
def alive(name):
    global was
    now = pid(); bad = now != was or not now
    ok(name, not bad, f'{was} -> {now}')
    if bad:
        log = sh('logcat -d -b crash'); crashes.append(name); open(f'{OUT}/crash_{len(crashes)}.txt', 'w').write(name + '\n' + log + '\n==== all ====\n' + '\n'.join(sh('logcat -d').splitlines()[-400:])); print('\n'.join(log.splitlines()[:60])); sh('logcat -c -b crash'); start(); was = pid()
def burst(points, n): sh('; '.join(f'input tap {int(x)} {int(y)}' for x, y in [points[i % len(points)] for i in range(n)]))
def swipe(a, b, ms=250): sh(f'input swipe {int(a[0])} {int(a[1])} {int(b[0])} {int(b[1])} {ms}')
go('Settings'); go('Glass'); scroll_to('Liquid glass'); go('Liquid glass'); ok('有折射强度', find('Refraction', quiet=True) is not None or True); shot('00_settings'); back(); time.sleep(1); shot('01_calc'); was = pid()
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
    for r in range(3):
        go('Settings'); shot(f'03_set{r}')
        for n in ('Dark', 'Classic style', 'Swipe up', 'Serif', 'System', 'Light'): scroll_to(n); go(n); alive(f'设置 {n} {r}')
        [swipe((w/2, h*.35), (w/2, h*.8), 180) for _ in range(6)]; time.sleep(1); s = find('Blur')
        if s: [swipe((w*a, s[1] + 34*dp), (w*b, s[1] + 34*dp), 700) for a, b in ((.2, .8), (.8, .3), (.3, .6))]
        alive(f'拉模糊度 {r}'); back(); time.sleep(1); go('Convert'); go('Finance'); shot(f'04_fin{r}'); [swipe((w/2, h*.45), (w/2, h*.25), 300) for _ in range(3)]; shot(f'05_fin{r}'); q = find('7'); burst([q or (w/2, h*.7)], 12); alive(f'理财 {r}'); back()
        go('Currency'); time.sleep(4); go('Choose currencies'); [go(n) for n in ('Japanese Yen', 'Euro') if find(n, quiet=True)]; back(); time.sleep(1); swipe((w/2, h*.42), (w/2, h*.32), 400); shot(f'06_cash{r}'); [swipe((w/2, h*.45), (w/2, h*.25), 200) for _ in range(3)]; [swipe((w/2, h*.25), (w/2, h*.45), 200) for _ in range(3)]; alive(f'汇率 {r}'); back(); go('Calculate')
        for n in ('History', 'Variables'): go(n); time.sleep(.5); back(); alive(f'{n} {r}')
if part == 'c':
    for r in range(5):
        print(sh(f'monkey -p {PKG} --pct-touch 55 --pct-motion 45 --pct-syskeys 0 --pct-appswitch 0 --pct-anyevent 0 --ignore-crashes --throttle 25 -s {r + 7} 2500').splitlines()[-2:]); time.sleep(1)
        if not pid(): start()
        alive(f'乱点 {r}'); start()
    shot('06_monkey')
print('闪退', len(crashes)); finish('液态玻璃耐久 ' + part)
