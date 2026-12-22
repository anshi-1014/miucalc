"""3.0 的新功能：a 拖动分段按钮、撤销、通透度；b 壁纸；c 汇率。用法：v3.py 输出目录 a|b|c [basic]"""
from ui import *
part = sys.argv[2]; basic = len(sys.argv) > 3; slow = 1.2 if basic else 2
sh(f'pm clear {PKG}'); sh('logcat -c -b crash'); start(); w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups()); dp = int(re.search(r'(\d+)', sh('wm density')).group(1)) / 160
def node(n, x=None):
    for t in re.findall(r'<node [^>]*>', x or tree()):
        if f'content-desc="{n}"' in t or f'text="{n}"' in t: a = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', t).group(1)))); return a
def go(n, last=False):
    for _ in range(8):
        if find(n, quiet=True, last=last): break
        time.sleep(1)
    else: scroll_to(n)
    tap(n, last=last); time.sleep(slow)
def drag(p, q, hold=None, steps=10):
    """按住 p 拖到 q，可以停住截图，再放手"""
    if basic: sh(f'input swipe {p[0]} {p[1]} {q[0]} {q[1]} 500'); return time.sleep(slow)      # 旧系统没有分段按住的指令
    sh(f'input motionevent DOWN {p[0]} {p[1]}; ' + '; '.join(f'input motionevent MOVE {int(p[0]+(q[0]-p[0])*i/steps)} {int(p[1]+(q[1]-p[1])*i/steps)}' for i in range(1, steps + 1)))
    if hold: time.sleep(.4); shot(hold)
    sh(f'input motionevent UP {q[0]} {q[1]}'); time.sleep(slow)
def line(): return next((t for t in texts() if re.match(r'^[\d+×÷−/().]+( = |$)', t) and ('+' in t or '=' in t or '/' in t)), '')
glass = lambda: 'Glass clarity' in texts()

if part == 'a':
    print('== 顶部切换'); c, v = find('Calculate'), find('Convert'); drag(c, v, None if basic else '01_half', 10); ok('拖到换算', find('Length', quiet=True) is not None)
    if not basic: mid = ((c[0] + v[0]) // 2 - int(8 * dp), c[1]); drag(v, mid, '02_halfway'); ok('过半就停在计算', find('Equals', quiet=True) is not None and find('Length', quiet=True) is None); drag(c, (c[0] + int(14 * dp), c[1])); ok('拖一点点会弹回', find('Equals', quiet=True) is not None and find('Length', quiet=True) is None)
    else: drag(v, c); ok('拖回计算', find('Equals', quiet=True) is not None)
    tap('Convert'); time.sleep(slow); ok('点按还是可以', find('Length', quiet=True) is not None); tap('Calculate'); time.sleep(slow); ok('点回计算', find('Equals', quiet=True) is not None)
    print('== 设置里的分段按钮'); go('Settings'); f, g = find('Flat'), find('Glass'); drag(f, g, '03_seg'); ok('拖到玻璃', glass()); drag(g, f); ok('拖回扁平', not glass()); tap('Glass'); time.sleep(slow); ok('点按玻璃', glass()); shot('04_settings')
    y0 = find('Layout')[1]; p = find('Swipe up'); sh(f'input swipe {p[0]} {p[1]} {p[0]} {p[1]-int(150*dp)} 500'); time.sleep(slow); q = node('Layout'); ok('按着它上下滑，页面会滚动', q is None or q[1] < y0 - 20, f'{y0} {q}'); back(); ok('没有误触成经典样式', find('Second function', quiet=True) is None); go('Settings')
    print('== 通透度'); scroll_to('Glass clarity'); n = node('Glass clarity'); y = n[3] + int(34 * dp)
    for k, x in (('05_clear', w - int(40 * dp)), ('06_milky', int(40 * dp))): sh(f'input swipe {w//2} {y} {x} {y} 500'); time.sleep(slow); shot(k + '_set'); back(); time.sleep(1); shot(k); go('Settings')
    back(); time.sleep(1)
    print('== 撤销'); ok('还没输入时没有撤销', find('Undo', quiet=True) is None); keys('1 + 2 3'); shot('07_undo'); go('Undo'); ok('撤销一步', line().startswith('1+2 '), line()); tap('Clear all'); time.sleep(1); go('Undo'); ok('清除后撤销', line().startswith('1+2 '), line()); keys('= 7'); go('Undo'); ok('算完重新输入后撤销', line().startswith('1+2'), line())
    for _ in range(3): tap('Undo'); time.sleep(.5)
    time.sleep(1); ok('撤销完就收起来', find('Undo', quiet=True) is None); keys('1 F 2'); go('Settings'); go('Classic style'); back(); time.sleep(1.5); shot('08_undo_classic'); go('Undo'); time.sleep(1); shot('09_undo_classic2'); go('Settings'); go('Swipe up'); back()
if part == 'b':
    keys('AC 1 F 2 > + R 8 > * 3 2^ ='); go('Settings'); go('Glass'); go('Wallpaper'); shot('10_walls')
    print('== 预设'); go('Ocean'); shot('11_preview'); check('有取消和确认', ['Cancel', 'Apply']); go('Cancel'); back(); ok('取消不会换', 'Spots' in texts()); go('Wallpaper'); go('Ocean'); sh('input keyevent 4'); time.sleep(slow); ok('预览按返回是取消', find('Built in', quiet=True) is not None or find('Mint', quiet=True) is not None)
    for n in ['Ocean', 'Mint', 'Violet'] + ([] if basic else ['Sunset', 'Mono', 'Solid', 'Spots']):
        scroll_to(n); go(n); go('Apply'); back(); back(); time.sleep(1); shot(f'12_{n}')
        if not basic: sh('cmd uimode night yes'); time.sleep(3); shot(f'12_{n}_dark'); sh('cmd uimode night no'); time.sleep(3)
        go('Settings'); ok(f'{n} 套用了', n in texts()); go('Wallpaper')
    if not basic:
        print('== 照片'); sh(f'input swipe {w//2} {h//3} {w//2} {h*8//10} 300'); time.sleep(1); go('Add photo'); time.sleep(6); x = tree(); m = [n for n in re.findall(r'<node [^>]*>', x) if re.search(r'content-desc="(Photo|Image|Media)[^"]*20', n)]; ok('相册里有图', bool(m))
        def first(): a = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', m[0]).group(1)))); sh(f'input tap {(a[0]+a[2])//2} {(a[1]+a[3])//2}'); time.sleep(5)
        first(); shot('13_photo_preview'); check('照片预览', ['Blur', 'Dimming', 'Cancel', 'Apply']); drag((w // 2, h // 3), (w // 2 - int(90 * dp), h // 3)); shot('14_photo_moved'); go('Cancel'); check('取消就不存', 'My photos  0/8')
        go('Add photo'); time.sleep(5); first(); drag((w // 2, h // 3), (w // 2 + int(120 * dp), h // 3)); n = node('Blur'); y = n[3] + int(34 * dp); sh(f'input swipe {w//4} {y} {int(40*dp)} {y} 400'); time.sleep(slow); shot('15_photo_sharp'); go('Apply'); check('确认才存', 'My photos  1/8'); shot('16_walls'); back(); back(); time.sleep(1); shot('17_photo')
        sh('cmd uimode night yes'); time.sleep(3); shot('17_photo_dark'); sh('cmd uimode night no'); time.sleep(3); sh(f'am force-stop {PKG}'); start(); time.sleep(1); shot('18_reopen'); go('Convert'); shot('19_photo_convert'); go('Length'); shot('19_photo_length'); back(); go('Calculate')
        go('Settings'); ok('重开后还是照片', 'My photo' in texts()); go('Flat'); back(); time.sleep(1); shot('20_flat_photo'); go('Settings'); go('Wallpaper'); shot('21_walls_flat'); a = node('Photo 1'); sh(f'input swipe {(a[0]+a[2])//2} {(a[1]+a[3])//2} {(a[0]+a[2])//2} {(a[1]+a[3])//2} 900'); time.sleep(slow); shot('22_delete'); go('Delete'); check('删掉了', 'My photos  0/8'); ok('回到没有壁纸', find('None', quiet=True) is not None); back(); back(); time.sleep(1); shot('23_flat_plain')
        go('Settings'); go('Wallpaper'); go('Ocean'); shot('24_flat_preview'); go('Apply'); back(); back(); time.sleep(1); shot('25_flat_ocean')
if part == 'c':
    go('Convert'); check('首页有汇率', 'Currency'); shot('30_home'); go('Currency'); time.sleep(8); shot('31_money'); t = texts(); hint = next((x for x in t if x.startswith('1 MYR = ')), ''); rate = float(hint.split()[3]) if hint else 0; ok('拿到汇率', .1 < rate < .5, hint); ok('写明日期', any(re.match(r'Rates from 20\d\d-\d\d-\d\d', x) for x in t), [x for x in t if 'ates' in x])
    x = tree(); [tap(k, x, True) for k in '1 0 0'.split()]; time.sleep(1); t = texts(); val = next((float(x) for x in t if re.match(r'^\d+\.\d\d$', x)), 0); ok('100 马币', abs(val - 100 * rate) < .02, f'{val} {rate}'); tap('Swap units'); time.sleep(1); t = texts(); val = next((float(x) for x in t if re.match(r'^\d+\.\d\d$', x)), 0); ok('对调', abs(val * rate - 100) < .1, val); shot('32_swap')
    go('Malaysian Ringgit'); shot('33_list'); p = find('Search currencies') or (w // 2, h // 2); sh(f'input tap {p[0]} {p[1]}'); time.sleep(2); sh('input text sing'); time.sleep(2); shot('34_search'); go('Singapore Dollar'); time.sleep(1); check('换成新元', 'SGD'); shot('35_sgd'); back()
    if basic: finish('3.0 测试 c'); sys.exit()        # 这台旧模拟器断不了网
    sh('svc wifi disable'); sh('svc data disable'); time.sleep(6); sh(f'am force-stop {PKG}'); start(); go('Convert'); go('Currency'); time.sleep(3); ok('没网用上次的汇率', any(x.startswith('1 USD = ') for x in texts()), [x for x in texts() if 'USD' in x])
    p = find(next((x for x in texts() if x.startswith('Rates from')), 'x'), quiet=True); p and sh(f'input tap {p[0]} {p[1]}'); time.sleep(10); t = texts(); ok('没网会说明日期', any(x.startswith('Offline. Using rates from 20') for x in t), [x for x in t if 'ates' in x]); shot('36_offline'); back(); back()
    sh(f'pm clear {PKG}'); start(); go('Convert'); go('Currency'); time.sleep(10); check('第一次就没网', ['No rates yet. Connect to the internet and try again.', 'Try again']); shot('37_none'); sh('svc wifi enable'); sh('svc data enable'); time.sleep(15); go('Try again'); time.sleep(8); ok('连上后再试成功', any(x.startswith('1 MYR = ') for x in texts())); shot('38_again')
finish('3.0 测试 ' + part)
