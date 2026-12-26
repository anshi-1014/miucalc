"""横屏、平板、折叠屏的样子和操作。用 wm size 在同一台模拟器上换形状。用法：wide.py 输出目录 phone|tablet|fold"""
from ui import *
part = sys.argv[2]
def shape(w, h, dpi, rot):
    sh(f'settings put system accelerometer_rotation 0; settings put system user_rotation {rot}; wm size {w}x{h}; wm density {dpi}'); time.sleep(4); start()
def size():
    x = tree(); m = [list(map(int, re.findall(r'\d+', b))) for b in re.findall(r'bounds="([^"]*)"', x)]
    if not m: print('模拟器断线'); os._exit(0)
    return max(a[2] for a in m), max(a[3] for a in m)
def go(n, last=False):
    for _ in range(4):
        if find(n, quiet=True, last=last): break
        time.sleep(1)
    else: seek(n)
    tap(n, last=last); time.sleep(1.4)
def seek(n):
    """在能滚动的那一边找，横放时选项在右边"""
    W, H = size(); x = W * 3 // 4 if W > H else W // 2
    for d in (1, -1):
        for _ in range(26):
            p = find(n, quiet=True)
            if p and p[1] < H * .9: return p
            a, b = (H * .82, H * .3) if d > 0 else (H * .35, H * .85); sh(f'input swipe {x} {int(a)} {x} {int(b)} 500'); time.sleep(.5)
    print('!! 找不到', n)
def has(name, *want):
    x = tree(); bad = [w for w in want if not find(w, x, quiet=True)]; ok(name, not bad, f'缺少 {bad}' if bad else '')
def inside(name):
    """没有按键跑出屏幕或互相盖住"""
    x = tree(); W, H = size(); r = {}
    for k in '7 8 9 4 5 6 1 2 3 0'.split() + ['Decimal point', 'Equals', 'Plus', 'sin', 'Square root', 'Clear all']:
        for n in re.findall(r'<node [^>]*>', x):
            if f'content-desc="{k}"' in n: r[k] = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', n).group(1)))); break
    hit = [(a, b) for a in r for b in r if a < b and r[a][0] < r[b][2] and r[b][0] < r[a][2] and r[a][1] < r[b][3] and r[b][1] < r[a][3]]
    ok(name, len(r) >= 16 and not hit and all(v[2] <= W and v[3] <= H for v in r.values()), f'{len(r)} 个键，重叠 {hit[:3]}'); return r
def tour(tag, full=True):
    keys('AC 1 2 8 * 4 +'); go('Square root'); keys('8 1 ='); time.sleep(1.5); shot(f'{tag}_01calc'); r = inside(f'{tag} 按键排得下'); ok(f'{tag} 算得对', '521' in tree())
    a = r.get('7'); 
    if a: sh(f'input swipe {a[0]+20} {a[1]+20} {a[0]+20} {max(140, a[1]-400)} 200'); time.sleep(5); keys('AC'); time.sleep(1); q = inside(f'{tag} 上滑不会动'); ok(f'{tag} 位置一样', all(abs(q[k][i] - r[k][i]) < 6 for k in q if k != '7' for i in range(4)), str([(k, r[k], q[k]) for k in q if q[k] != r[k]][:3]))
    keys('AC F 1 >'); shot(f'{tag}_02type'); keys('AC')
    go('Convert'); shot(f'{tag}_03conv'); has(f'{tag} 换算首页', 'Length', 'Currency', 'Tax')
    go('Length'); x = tree(); keys('5'); shot(f'{tag}_04len'); back(); time.sleep(1); go('Currency'); time.sleep(3); shot(f'{tag}_05cash')
    if full: go('Choose currencies'); shot(f'{tag}_06pick'); back(); time.sleep(1)
    back(); time.sleep(1); go('Finance'); shot(f'{tag}_07fin'); back(); time.sleep(1); go('Number bases'); shot(f'{tag}_08radix'); back(); time.sleep(1); go('Date'); shot(f'{tag}_09date')
    if full: go('Start date'); shot(f'{tag}_10pickdate'); back(); time.sleep(1)
    back(); time.sleep(1); p = find('Mass')
    if full and p: sh(f'input swipe {p[0]} {p[1]} {p[0]} {p[1]} 1200'); time.sleep(1.5); shot(f'{tag}_11edit'); e = find('Done', quiet=True); ok(f'{tag} 长按进入自定义', e is not None); go('Done') if e else back()
    go('Calculate'); go('Settings'); shot(f'{tag}_12set'); W, H = size(); x = W * 3 // 4 if W > H else W // 2; sh(f'input swipe {x} {int(H*.8)} {x} {int(H*.3)} 600'); time.sleep(1.5); shot(f'{tag}_13set')
    if full: print(tag, 'Wallpaper 在', find('Wallpaper', quiet=True)); [sh(f'input swipe {x} {int(H*.45)} {x} {int(H*.85)} 300') for _ in range(4)]; time.sleep(1.5); go('Wallpaper'); shot(f'{tag}_14wall'); go('Ocean'); shot(f'{tag}_15preview'); go('Cancel'); back(); time.sleep(1); seek('About Miucalc'); go('About Miucalc'); shot(f'{tag}_16about'); back(); time.sleep(1)
    back(); time.sleep(1); go('History'); shot(f'{tag}_17hist'); back(); time.sleep(1); go('Variables'); shot(f'{tag}_18vars'); back(); time.sleep(1); has(f'{tag} 回到计算页', 'Convert', 'Settings')
def look(*names):
    go('Settings')
    for n in names: seek(n); go(n)
    back(); time.sleep(1)
def casio(tag): look('Classic style'); keys('AC 7 * 8 ='); time.sleep(1); shot(f'{tag}_20casio'); inside(f'{tag} 经典样式排得下'); look('Swipe up')
def edit(tag): go('Settings'); seek('Rearrange keys'); go('Rearrange keys'); shot(f'{tag}_21edit'); go('Done')
sh(f'pm clear {PKG}'); sh('logcat -c -b crash'); sh('cmd uimode night yes'); start()
if not os.environ.get('OLD'): go('Settings'); go('Glass'); seek('Liquid glass'); go('Liquid glass'); back(); time.sleep(1)
if part == 'phone':
    shot('p_00'); shape(1080, 2400, 420, 1); tour('land'); casio('land'); edit('land'); sh('cmd uimode night no'); time.sleep(3); shot('land_22light'); go('Convert'); shot('land_23light'); go('Calculate')
    shape(1080, 2400, 480, 1); tour('small', False); shape(1080, 2400, 420, 0); shot('p_99'); inside_portrait = find('7'); ok('转回直的', inside_portrait is not None)
if part == 'tablet': shape(1600, 2560, 320, 0); tour('tabp'); casio('tabp'); edit('tabp')
if part == 'tabletl':
    shape(1600, 2560, 320, 1); tour('tabl'); casio('tabl'); sh('cmd uimode night no'); time.sleep(3); shot('tabl_22light'); go('Convert'); shot('tabl_23light'); go('Calculate'); go('Settings'); shot('tabl_24light'); back()
if part == 'fold':
    shape(1768, 2208, 420, 0); tour('fold', False); casio('fold'); look('Flat'); shot('fold_25flat'); go('Convert'); shot('fold_26flat'); go('Calculate'); shape(1080, 2400, 420, 1); shot('land_27flat'); go('Settings'); shot('land_28flat'); back(); casio('flat')
if part == 'flat':            # 没有液态玻璃时：扁平、普通玻璃，横屏和平板
    look('Flat'); shape(1080, 2400, 420, 1); tour('flatl', False); casio('flatl'); sh('cmd uimode night no'); time.sleep(3); shot('flatl_22light'); go('Convert'); shot('flatl_23light'); go('Calculate')
    look('Glass'); go('Settings'); seek('Liquid glass'); go('Liquid glass'); back(); time.sleep(1); shot('glassl_01'); go('Convert'); shot('glassl_02'); go('Currency'); time.sleep(2); shot('glassl_03'); back(); time.sleep(1); go('Calculate')
    shape(1600, 2560, 320, 1); shot('glasst_01'); go('Settings'); shot('glasst_02'); back(); time.sleep(1); shape(1600, 2560, 320, 0); shot('glasst_03'); go('Convert'); shot('glasst_04'); go('Calculate')
if part == 'nav':             # 三键导航时，弹窗最下面的按钮不能被挡住
    sh('cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton'); time.sleep(4); start(); W, H = size()
    bar = int(48 * int(re.search(r'(\d+)', sh('wm density')).group(1)) / 160)
    def low(tag, name):
        x = tree(); q = [list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', n).group(1)))) for n in re.findall(r'<node [^>]*>', x) if f'text="{name}"' in n]; H2 = 2400; shot(f'nav_{tag}'); ok(f'{tag} 没被导航栏挡住', bool(q) and q[-1][3] <= H2 - bar, f'{q[-1:]} 导航栏从 {H2 - bar} 开始')
    go('Convert'); go('Date'); go('Start date'); low('日期', 'OK'); back(); time.sleep(1); back(); time.sleep(1); go('Currency'); time.sleep(2); go('Choose currencies'); low('货币', 'Done'); back(); time.sleep(1); back(); time.sleep(1); go('Calculate')
    keys('AC 1 + 2 ='); go('History'); low('历史', 'Clear history'); back(); time.sleep(1); go('Settings'); seek('About Miucalc'); go('About Miucalc'); low('关于', 'Open-source licences')
if part == 'wall':            # 平板：往下滑过以后，壁纸那一行还点得到吗
    shape(1600, 2560, 320, 0); go('Settings')
    for i in range(3):
        print(i, 'Wallpaper 在', find('Wallpaper', quiet=True)); shot(f'w{i}_set'); go('Wallpaper'); shot(f'w{i}_wall'); print(i, '壁纸页开了', bool(find('Ocean', quiet=True)))
        if find('Ocean', quiet=True): back(); time.sleep(1.5)
        sh(f'input swipe 800 2000 800 {1700 - 500 * i} 600'); time.sleep(1.5)
finish('宽屏 ' + part)
