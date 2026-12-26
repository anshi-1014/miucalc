"""同一台模拟器上比较新旧两版：画了几帧、每帧多久、打开要多久，顺便拍下同样的画面来比对。
用法：perf.py 输出目录 样式(Liquid glass/Glass/Flat) 旧.apk 新.apk"""
from ui import *
look, old, new = sys.argv[2:5]; w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups())
def go(n):
    p = find(n, quiet=True) or scroll_to(n); sh(f'input tap {p[0]} {p[1]}'); time.sleep(2)
def up(): [sh(f'input swipe {w//2} {h*45//100} {w//2} {h*85//100} 200') for _ in range(6)]; time.sleep(1.5)
def gfx(name, act, wait=1.0):
    sh(f'dumpsys gfxinfo {PKG} reset'); act(); time.sleep(wait); t = sh(f'dumpsys gfxinfo {PKG}')
    g = lambda k: (re.search(k + r': (\d+)', t) or [0, '?'])[1]
    print(f'{tag:4} {name:14} 帧数 {g("Total frames rendered"):>5}  中位 {g("50th percentile"):>4}  90% {g("90th percentile"):>4}  GPU 中位 {g("50th gpu percentile"):>4}  GPU 90% {g("90th gpu percentile"):>4}', flush=True)
def cold(name, n=8):
    v = []
    for _ in range(n): sh(f'am force-stop {PKG}'); time.sleep(1.5); v.append(int((re.search(r'TotalTime: (\d+)', sh(f'am start -W -n {MAIN}')) or [0, 0])[1])); time.sleep(2.5)
    print(f'{tag:4} {name:14} {sorted(v)}  中位 {sorted(v)[n//2]} ms', flush=True)
for tag, apk in (('旧', old), ('新', new), ('旧2', old), ('新2', new)):
    adb('uninstall', PKG); print(adb('install', '-r', apk).decode().strip()); start(); sh('cmd uimode night no'); time.sleep(2)
    if look != 'Flat': tap('Settings'); time.sleep(2); up(); go('Wallpaper'); go('Ocean'); go('Apply'); back(); time.sleep(2); up(); go('Glass'); time.sleep(2); shot(f'{tag}_glass'); up(); look == 'Glass' or go(look); os.environ.get('KIND') and time.sleep(2) or os.environ.get('KIND') and find(os.environ['KIND'], quiet=True) and go(os.environ['KIND']); shot(f'{tag}_setup'); back(); time.sleep(3)
    k = tree(); shot(f'{tag}_ready'); p = [find(n, k) for n in '7 8 9 4 5 6 1 2 3 Plus 7 8'.split()]
    [sh(f'input tap {x} {y}') for x, y in p[:4]]; time.sleep(3); f = '' if '2' in tag else tag
    if f: shot({'旧': 'old', '新': 'new'}[f] + '_calc')
    gfx('主画面不动 10 秒', lambda: time.sleep(10), 0)
    gfx('按 12 个键', lambda: [sh(f'input tap {x} {y}') for x, y in p], 1.5)
    gfx('连按 12 个键', lambda: sh(';'.join(f'input tap {x} {y}' for x, y in p)), 1.5)
    tap('Settings'); time.sleep(3)
    if f: shot({'旧': 'old', '新': 'new'}[f] + '_set')
    gfx('设置不动 10 秒', lambda: time.sleep(10), 0)
    gfx('设置滑动', lambda: [sh(f'input swipe {w//2} {h*a//100} {w//2} {h*b//100} 300') for a, b in ((75, 45), (75, 45), (45, 75), (45, 75))], 1.5)
    back(); time.sleep(1); tap('Convert'); time.sleep(3)
    if f: shot({'旧': 'old', '新': 'new'}[f] + '_conv')
    gfx('换算不动 10 秒', lambda: time.sleep(10), 0); tap('Calculate'); time.sleep(2)
    print(tag, '内存', re.sub(r'\s+', ' ', (re.search(r'TOTAL PSS:.*', sh(f'dumpsys meminfo {PKG}')) or ['?'])[0]))
    cold('冷启动 刚装好'); sh(f'am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE -n {PKG}/androidx.profileinstaller.ProfileInstallReceiver'); time.sleep(3)
    print(sh(f'cmd package compile -m speed-profile -f {PKG}').strip()); cold('冷启动 系统优化后')
finish('新旧比较')
