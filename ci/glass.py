"""玻璃样式和检查更新。"""
from ui import *
def go(n, last=False): tap(n, last=last); time.sleep(1.3)
part = sys.argv[2]; basic = part == 'basic'     # basic 旧系统全部跑；a 浅色和速度，b 深色和经典，c 检查更新
sh(f'pm clear {PKG}'); sh('logcat -c -b crash'); start(); w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups()); mid = h * 7 // 10
def why():
    """App 不见了的话，说清楚是闪退、没反应还是被系统收掉"""
    log = adb('logcat', '-d', '-b', 'all').decode(errors='replace').splitlines(); hit = [l for l in log if re.search(r'am_anr|am_crash|am_proc_died|am_kill|lowmemorykiller|Fatal signal|ANR in|FATAL EXCEPTION|OutOfMemory|F DEBUG', l)]
    print('   --- 系统记录'); [print('   ', l[:260]) for l in hit[-45:]]
def speed(name):
    """来回拖键盘，量每帧时间。模拟器没有显卡，只能拿来互相比较"""
    sh(f'dumpsys gfxinfo {PKG} reset'); sh('; '.join([f'input swipe {w//2} {mid} {w//2} {h*4//10} 300; input swipe {w//2} {h*45//100} {w//2} {h*75//100} 300'] * 3)); time.sleep(1); t = sh(f'dumpsys gfxinfo {PKG}'); g = {k: (re.search(k + r': (\S+)', t) or [0, '?'])[1] for k in ('Total frames rendered', '50th percentile', '90th percentile', '50th gpu percentile', '90th gpu percentile')}; print('   速度', name, g)
if not basic: sh('wm size 540x1200'); sh('wm density 210'); time.sleep(4); w, h = 540, 1200; mid = h * 7 // 10; start()
def has(n, t=12):
    for _ in range(t):
        p = find(n, quiet=True)
        if p: return p
        time.sleep(1)
def go(n, last=False):
    if not has(n): scroll_to(n)
    tap(n, last=last); time.sleep(1.3 if basic else 2.5)
def home():
    """回到计算器，不多按返回，免得退出 App"""
    for _ in range(4):
        if find('Equals', quiet=True) and find('History', quiet=True) and not find('Rearrange keys', quiet=True): return
        sh('input keyevent 4'); time.sleep(2 if basic else 4)
def fold():
    for t in re.findall(r'<node [^>]*>', tree()):
        if 'content-desc="sin"' in t: a = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', t).group(1)))); return sh(f'input swipe {w//2} {h*45//100} {w//2} {h*75//100} 400') and None or time.sleep(3) if a[3] - a[1] > 15 else None
def style(*names):
    go('Settings'); [go(n) for n in names]; home(); time.sleep(2)
def calc(): keys('AC 1 F 2 > + R 8 > * 3 2^ =')
def up(): sh(f'input swipe {w//2} {mid} {w//2} {h*4//10} 250'); time.sleep(1.5)
def pages(tag):
    go('Convert'); shot(f'{tag}_convert'); go('Length'); shot(f'{tag}_length'); back(); time.sleep(2); back(); time.sleep(2); go('Settings'); shot(f'{tag}_settings')
    sh(f'input swipe {w//2} {h*8//10} {w//2} {h*45//100} 500'); time.sleep(2); shot(f'{tag}_settings2'); go('About Miucalc'); shot(f'{tag}_about'); back(); time.sleep(2); home(); go('History'); shot(f'{tag}_history'); back(); time.sleep(2)
if part in ('basic', 'a'):
    calc(); shot('01_flat'); speed('扁平'); fold(); go('Settings'); shot('02_flat_settings'); home(); style('Glass'); shot('03_glass'); speed('玻璃'); fold()
    sh(f'input swipe {w//2} {mid} {w//2} {h*56//100} 200 & sleep .12; screencap -p /sdcard/m.png; wait'); open(f'{OUT}/05_mid.png', 'wb').write(adb('exec-out', 'cat', '/sdcard/m.png')); time.sleep(2); fold()
    up(); time.sleep(2); shot('04_open'); fold(); sh(f'am force-stop {PKG}'); start(); ok('重开后还是玻璃', has('Equals') is not None); shot('06_reopen'); pages('10')
if part in ('basic', 'b'):
    calc(); style('Glass', 'Dark')
    shot('07_dark'); pages('20'); style('Classic style'); shot('08_classic_dark'); style('Light'); shot('09_classic'); style('Swipe up')
if part in ('basic', 'c'):
    print('== 检查更新'); go('Settings'); go('About Miucalc'); check('版本', 'Version 3.0.0-beta2'); check('自动检查', 'Check automatically'); shot('20_about'); go('Check for updates'); time.sleep(6); t = texts(); ok('手动检查', 'You have the latest version' in t or "Couldn't check. Check your connection and try again" in t, [x for x in t if 'version' in x or 'check' in x]); shot('21_checked')
    sh('svc wifi disable'); sh('svc data disable'); time.sleep(8); go('Check for updates'); time.sleep(9); ok('没网时会说明', "Couldn't check. Check your connection and try again" in texts()); shot('22_offline'); sh('svc wifi enable'); sh('svc data enable'); time.sleep(8); back(); time.sleep(2); home(); style('Flat'); shot('40_flat_again')
if part == 'd':
    calc(); style('Glass'); go('Settings'); go('Rearrange keys'); time.sleep(2); shot('50_edit'); go('sin'); time.sleep(2); shot('51_pick'); back(); time.sleep(2); go('Done'); time.sleep(2)
    go('Settings'); go('Rearrange converters'); time.sleep(3); shot('52_tiles'); go('Done'); go('Date'); time.sleep(2); shot('53_date'); go('Start date'); time.sleep(2); shot('54_picker'); back(); time.sleep(2); back(); time.sleep(2); back(); time.sleep(2)
    go('Settings'); go('Choose image'); time.sleep(8); x = tree(); m = [n for n in re.findall(r'<node [^>]*>', x) if re.search(r'content-desc="(Photo|Image|Media)[^"]*20', n)]; ok('相册里有图', bool(m), len(m))
    if m: a = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', m[0]).group(1)))); sh(f'input tap {(a[0]+a[2])//2} {(a[1]+a[3])//2}'); time.sleep(7); shot('55_bgset'); home(); shot('56_bg'); speed('玻璃加背景图'); fold(); go('History'); shot('57_bg_history'); back(); time.sleep(2); style('Dark'); shot('58_bg_dark')
if part == 'c':
    print(subprocess.run(['adb', 'install', '-r', '-d', 'apk/outdated.apk'], capture_output=True, text=True).stdout.strip()); sh(f'pm clear {PKG}'); start(); time.sleep(6); x = texts(); hint = next((t for t in x if t.startswith('Update available')), None); ok('打开就提示新版本', hint is not None, hint); shot('30_hint')
    if hint:
        keys('1 + 2'); ok('提示不挡计算', any(t.startswith('1+2') for t in texts())); go(hint); check('更新内容', ['Download', 'Skip this version']); shot('31_notes'); go('Download'); t = None
        for _ in range(12):
            time.sleep(1.5); t = re.search(r'topResumedActivity=.*', sh('dumpsys activity activities'))
            if t and PKG not in t.group(0): break
        ok('去下载会开浏览器', t and PKG not in t.group(0), t and t.group(0))
        start(); ok('没处理会再提示', find(hint, quiet=True) is not None); go('Skip this version'); ok('跳过就不见', find(hint, quiet=True) is None); sh(f'am force-stop {PKG}'); start(); time.sleep(3); ok('跳过后不再提示', find(hint, quiet=True) is None)
sh('wm size reset'); sh('wm density reset')
why(); finish('试用版测试')
