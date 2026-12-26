"""4.1：miuix 液态玻璃、共用手感、按钮组。用法：mx.py 输出目录 look|set|feel|flat"""
from ui import *
part = sys.argv[2]; w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups()); dp = int(re.search(r'(\d+)', sh('wm density')).group(1)) / 160; api = int(sh('getprop ro.build.version.sdk'))
if api >= 30: sh('settings put system screen_off_timeout 1800000')
def go(n):
    if 'x' not in sh('wm size'): print('模拟器断线：', n); os._exit(0)
    p = find(n, quiet=True)
    if not p or p[1] > h * .93: p = scroll_to(n)
    if not p: print('!! 找不到', n); return
    sh(f'input tap {p[0]} {p[1]}'); time.sleep(1.8)
def up(n=7): [sh(f'input swipe {w//2} {h*45//100} {w//2} {h*88//100} 500') for _ in range(n)]; time.sleep(1.5)
def held(p, name, to=None, wait=.7):
    """按住（或拖到一半）时截图"""
    q = to or p; sh(f'input swipe {p[0]} {p[1]} {q[0]} {q[1]} 3200 & sleep {wait}; screencap -p /sdcard/a.png; wait'); open(f'{OUT}/{name}.png', 'wb').write(adb('exec-out', 'cat', '/sdcard/a.png')); print('shot', name); time.sleep(1)
def value(n):
    """滑杆右边写的数值"""
    x = tree(); p = find(n, x, quiet=True); t = re.findall(r'<node [^>]*text="([^"]+)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)
    return next((a for a, l, o, r, b in t if p and abs((int(o) + int(b)) / 2 - p[1]) < 14 * dp and a != n and int(l) > w * .6), None)
def vals(): up(); r = {}; [(scroll_to(n), r.__setitem__(n, value(n))) for n in ('Blur', 'Glass clarity', 'Refraction')]; return list(r.values())
def liquid(kind='miuix'): tap('Settings'); time.sleep(2); go('Glass'); go('Liquid glass'); kind == 'ios' and go('iOS')
sh(f'pm clear {PKG}'); sh('logcat -c -b crash'); sh('cmd uimode night no'); start()
if part == 'look':
    shot('00_flat'); liquid(os.environ.get('KIND', 'miuix')); shot('01_set'); back(); keys('1 F 2 > + R 8 > * 3 2^'); shot('02_calc'); keys('='); shot('03_done')
    k = tree(); held(find('5', k), '04_key'); held(find('Calculate', k), '05_seg'); held(find('Calculate', k), '06_drag', find('Convert', k), 1.8); time.sleep(1); find('Length', quiet=True) or tap('Convert'); time.sleep(2); shot('07_conv'); go('Length'); shot('08_len'); q = find('7', quiet=True); q and held(q, '09_pad'); back(); go('Currency'); time.sleep(3); shot('10_cash'); back(); tap('Calculate'); time.sleep(1.5)
    go('History'); shot('11_hist'); back(); go('Variables'); shot('12_vars'); back(); g = find('3', quiet=True); sh(f'input swipe {w//2} {h*80//100} {w//2} {h*45//100} 250'); time.sleep(1.5); shot('13_open'); sh('cmd uimode night yes'); time.sleep(4); shot('14_dark'); tap('Settings'); time.sleep(2); shot('15_dark_set'); go('Wallpaper'); shot('16_wall'); go('Violet'); shot('17_pre'); go('Apply'); time.sleep(2); back(); back(); shot('18_violet_dark'); go('History'); shot('19_hist_dark'); back(); sh('cmd uimode night no'); time.sleep(4); shot('20_violet')
    tap('Settings'); time.sleep(2); go('Classic style'); back(); shot('21_casio'); sh('settings put system accelerometer_rotation 0; settings put system user_rotation 1'); time.sleep(4); shot('22_land'); sh('settings put system user_rotation 0'); time.sleep(3)
if part == 'set':
    if api < 33: tap('Settings'); time.sleep(2); go('Glass'); ok('旧系统没有液态玻璃', not scroll_to('Refraction') and not find('miuix', quiet=True)); finish('miuix 玻璃'); sys.exit()
    liquid(); check('打开就是 miuix', ['miuix', 'iOS', 'Use the iOS glass settings']); v = vals(); ok('miuix 默认数值', v == ['5', '60%', '70%'], v); scroll_to('Reflection'); ok('反光默认 100', value('Reflection') == '100', value('Reflection')); shot('1_mx')
    p = find('Reflection'); sh(f'input swipe {w//2} {p[1] + int(34*dp)} {int(w*.93)} {p[1] + int(34*dp)} 600'); time.sleep(1.5); r = value('Reflection'); ok('反光能拉到 200 附近', r and int(r) >= 130, r); shot('2_shine')
    up(); go('iOS'); time.sleep(1); ok('iOS 没有反光和同步', 'Reflection' not in texts() and 'Use the iOS glass settings' not in texts()); v = vals(); ok('iOS 默认数值', v == ['5', '40%', '50%'], v); scroll_to('Refraction'); p = find('Refraction'); sh(f'input swipe {w//2} {p[1] + int(34*dp)} {int(w*.8)} {p[1] + int(34*dp)} 600'); time.sleep(1.5); a = value('Refraction'); ok('iOS 折射改了', a != '50%', a); shot('3_ios')
    up(); go('miuix'); time.sleep(1); v = vals(); ok('miuix 没被影响', v == ['5', '60%', '70%'], v); up(); go('Use the iOS glass settings'); time.sleep(1); v = vals(); ok('同步 iOS', v == ['5', '40%', a], v); shot('4_same'); up(); go('Use the iOS glass settings'); time.sleep(1); v = vals(); ok('关掉同步变回来', v == ['5', '60%', '70%'], v)
    sh(f'am force-stop {PKG}'); start(); tap('Settings'); time.sleep(2); check('重开还是 miuix', ['miuix', 'Use the iOS glass settings']); scroll_to('Reflection'); ok('反光记得住', value('Reflection') == r, value('Reflection'))
    up(); [go(n) for n in ('Flat', 'Glass')]; check('换一圈样式还在', ['miuix', 'Use the iOS glass settings'])
    up()
    for _ in range(4):
        x = tree(); a, b = find('miuix', x), find('iOS', x)
        for p in (b, a, b, a): sh(f'input tap {p[0]} {p[1]}'); time.sleep(.25)
    time.sleep(3); check('连着换很多次', ['miuix', 'iOS', 'Use the iOS glass settings']); shot('5_after'); back(); shot('6_calc')
if part in ('feel', 'flat'):
    if part == 'feel': liquid(); back()
    ok('还没输入时不能撤销', find('Undo', quiet=True) is None); check('历史记录按钮在', 'History'); g = find('History'); ok('按钮组在显示区上面', g[0] < w * .5, g); keys('1 + 2 3'); time.sleep(.5); go('Undo'); go('Undo'); t = texts(); ok('撤销两步', any(x.startswith('1+') and '23' not in x for x in t), t[:8]); go('Redo'); go('Redo'); ok('重做两步', any(x.startswith('1+23') for x in texts())); ok('没得重做', find('Redo', quiet=True) is None); shot('1_group'); k = tree(); held(find('Undo', k), '2_undo'); held(find('History', k), '3_hist'); time.sleep(1); 'Clear history' in texts() or 'Nothing here yet. Press = and your calculation is kept here.' in texts() or go('History'); shot('4_sheet'); back()
    for n in ('5', 'Equals'): held(find(n), f'5_{n}')
    tap('Settings'); time.sleep(2); go('Rearrange keys'); shot('6_edit'); ok('排按键时按钮组收起来', find('History', quiet=True) is None); go('Done'); check('排完又出来', 'History'); tap('Convert'); time.sleep(2); ok('换算页没有按钮组', find('History', quiet=True) is None); tap('Calculate'); time.sleep(1.5)
    x = '1 F 2 F 3 F 4'; keys('AC'); sh(f'input swipe {w//2} {h*80//100} {w//2} {h*45//100} 250'); time.sleep(1.5); keys('1 F 2 F 3 > > + R 8 9 6 5 > + 1 F 7 F 9 > > + 2 F 5 ='); shot('7_tall'); g = find('History'); ok('展开后历史记录回到右上角', g and g[0] > w * .6, g); go('Undo'); shot('7b_marks'); go('History'); ok('展开后也打得开历史', 'Clear history' in texts()); back(); keys('AC'); tap('Settings'); time.sleep(2); go('Split'); back(); keys('1 F 2 > + 3 ='); shot('8_split'); tap('Settings'); time.sleep(2); up(12); go('Classic style'); back(); shot('9_casio'); tap('Settings'); time.sleep(2); up(12); go('Swipe up'); back(); [sh(f'input swipe {w//2} {h*40//100} {w//2} {h*85//100} 400') or time.sleep(1.5) for _ in range(3) if find('SHIFT', quiet=True) or find('Second function', quiet=True)]; g = find('History'); ok('收起后按钮组回来', g and g[0] < w * .5, g); shot('10_closed')
if part == 'tile':           # 换算图标：倾斜时的卡片、长按进自定义
    liquid(os.environ.get('KIND', 'miuix')); back(); tap('Convert'); time.sleep(2); p = find('Mass'); x, y = int(p[0] + 45 * dp), int(p[1] + 30 * dp)
    for i, (dx, dy) in enumerate(((-45, -30), (45, 30))):
        a, b = int(p[0] + dx * dp), int(p[1] + dy * dp); sh(f'(input swipe {a} {b} {a} {b} 740 &) ; sleep .62; screencap -p /sdcard/t{i}.png; sleep 2'); adb('pull', f'/sdcard/t{i}.png', f'{OUT}/1_tilt{i}.png'); time.sleep(1); back(); time.sleep(1.2)
    for i in range(6):
        if i % 2: sh(f'input swipe {p[0]} {p[1]} {p[0]} {p[1]} 1200')
        else: sh(f'input motionevent DOWN {p[0]} {p[1]}'); time.sleep(1.8); sh(f'input motionevent UP {p[0]} {p[1]}')
        time.sleep(1.5); e = find('Done', quiet=True); ok(f'长按进入自定义 {i}', e is not None); go('Done') if e else back(); time.sleep(1)
    sh(f'input swipe {p[0]} {p[1]} {p[0]} {p[1]} 150'); time.sleep(1.5); ok('轻点是打开', find('Kilogram', quiet=True) is not None); shot('2_open')
if part == 'sync':           # 反复开关“同步”，每次都要生效
    def state():
        x = tree(); p = find('Use the iOS glass settings', x, quiet=True)
        for n in re.findall(r'<node [^>]*checkable="true"[^>]*>', x):
            a = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', n).group(1))))
            if p and a[1] <= p[1] <= a[3]: return 'checked="true"' in n, p
        return None, p
    liquid(); up(); go('iOS'); go('miuix')
    for r in range(14):
        fast = r % 2; up(2 if fast else 7); a, p = state(); sh(f'input tap {p[0]} {p[1]}'); time.sleep(.1 if fast else 2.5); fast and up(1); time.sleep(2); b, _ = state(); v = value('Refraction'); ok(f'第 {r} 次', a is not None and b == (not a) and v == ('50%' if b else '70%'), (a, b, v))
finish('miuix 玻璃 ' + part)
