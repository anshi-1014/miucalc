"""3.1 的新功能：a 换算首页（长按、外框、收放）和按压；b 历史记录、重做、汇率；c 高级材质和主题色。用法：v31.py 输出目录 a|b|c [basic]"""
from ui import *
from PIL import Image
import io
part = sys.argv[2]; basic = len(sys.argv) > 3; slow = 1.2 if basic else 1.8
sh(f'pm clear {PKG}'); sh('logcat -c -b crash'); start(); w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups()); dp = int(re.search(r'(\d+)', sh('wm density')).group(1)) / 160
def nodes(x=None): return re.findall(r'<node [^>]*>', x or tree())
def box(n, x=None):
    for t in nodes(x):
        if f'content-desc="{n}"' in t or f'text="{n}"' in t: return list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', t).group(1))))
def go(n, last=False):
    for _ in range(6):
        if find(n, quiet=True, last=last): break
        time.sleep(1)
    else: scroll_to(n)
    tap(n, last=last); time.sleep(slow)
def down(p): sh(f'input motionevent DOWN {p[0]} {p[1]}')
def move(p, q, n=10): sh('; '.join(f'input motionevent MOVE {int(p[0]+(q[0]-p[0])*i/n)} {int(p[1]+(q[1]-p[1])*i/n)}' for i in range(1, n + 1)))
def up(p): sh(f'input motionevent UP {p[0]} {p[1]}'); time.sleep(slow)
def grab(): return Image.open(io.BytesIO(adb('exec-out', 'screencap', '-p'))).convert('RGB')
def cut(n, q): im = grab(); im.crop(q).save(f'{OUT}/{n}.png'); print('shot', n)
def gone(n): return find(n, quiet=True) is None
def swipe(p, q, ms=400): sh(f'input swipe {int(p[0])} {int(p[1])} {int(q[0])} {int(q[1])} {ms}'); time.sleep(slow)

if part == 'a':
    if not basic:
        print('== 按键和分段按钮'); k = box('8'); c = ((k[0]+k[2])//2, (k[1]+k[3])//2); around = [k[0]-20, k[1]-20, k[2]+20, k[3]+20]; cut('key_0', around); down(c); time.sleep(.6); cut('key_1', around); up(c); cut('key_2', around)
        s = box('Calculate'); c = ((s[0]+s[2])//2, (s[1]+s[3])//2); bar = [0, s[1]-30, w, s[3]+30]; cut('seg_0', bar); down(c); time.sleep(.6); cut('seg_1', bar); up(c)
    go('Convert'); shot('01_home'); p = {n: find(n) for n in ('Length', 'Mass', 'Area', 'Time', 'Data', 'Volume', 'Currency')}
    if not basic:
        print('== 倾斜'); q = box('Data'); m = int(40 * dp); area = [q[0]-m, q[1]-m, q[2]+m, q[3]+m]; cut('tilt_0', area)
        for n, dx, dy in (('tl', -.3, -.3), ('tr', .3, -.3), ('bl', -.3, .3), ('br', .3, .3)): a = (int(p['Data'][0] + dx * 100 * dp), int(p['Data'][1] + dy * 80 * dp)); sh(f'input swipe {a[0]} {a[1]} {a[0]} {a[1]} 700 & sleep .75; screencap -p /sdcard/t.png; wait'); time.sleep(1.5); im = Image.open(io.BytesIO(adb('exec-out', 'cat', '/sdcard/t.png'))).convert('RGB'); im.crop(area).save(f'{OUT}/tilt_{n}.png'); t = texts(); print('   ', n, '打开了' if 'Back' in t else '进入自定义' if 'Done' in t else '还在首页'); back() if 'Back' in t or 'Done' in t else None; time.sleep(1)
        a = p['Mass']; swipe(a, (a[0], a[1] + int(60 * dp)), 300); ok('移开手指不会打开', not gone('Length') and gone('Done') and gone('Back'))
        print('== 长按 0.8 秒'); down(p['Mass']); time.sleep(.25); early = grab(); time.sleep(1.6); shot('02_held'); a, z = p['Mass'], p['Volume']; move(a, z); time.sleep(.8); shot('03_dragging'); up(z); q = {n: find(n, quiet=True) for n in p}; near = lambda a, b: a and b and abs(a[0]-b[0]) < 14 and abs(a[1]-b[1]) < 14
        ok('长按进入自定义', not gone('Done')); ok('不放手直接拖过去', (lambda dy: near(q['Mass'], (p['Volume'][0], p['Volume'][1] + dy)) and near(q['Area'], (p['Mass'][0], p['Mass'][1] + dy)))(q['Length'][1] - p['Length'][1]), f'{p} {q}'); shot('04_dropped')
    else: swipe(p['Mass'], p['Mass'], 1300); ok('长按进入自定义', not gone('Done')); near = lambda a, b: a and b and abs(a[0]-b[0]) < 14 and abs(a[1]-b[1]) < 14
    print('== 外框'); check('外框选项', ['Icon frame', 'None', 'Framed', 'One panel', 'Corner radius', '46%']); swipe((w - 20, h * 7 // 10), (w - 20, h * 5 // 10)); g = box('Corner radius'); y = g[3] + int(30 * dp); swipe((w // 2, y), (w - int(36 * dp), y)); shot('05_round'); swipe((w // 2, y), (int(36 * dp), y)); shot('06_square'); sq = next((t for t in texts() if re.match(r'^\d+%$', t)), ''); ok('圆角调到最小', sq and int(sq[:-1]) < 8, sq)
    go('None'); shot('07_none'); ok('无框没有圆角滑杆', gone('Corner radius')); go('One panel'); shot('08_panel'); check('整块有自己的圆角', '30%'); go('Framed'); check('有框的圆角还记得', sq); go('One panel')
    x = tree(); top = box('Icon frame', x)[1]
    for i, n in enumerate(('Tax', 'BMI', 'Date')): go(n); shot(f'09_hide_{i}'); print('   外框选项在', box('Icon frame')[1])
    ok('少三个收一行', top - box('Icon frame')[1] > 80 * dp, f'{top} {box("Icon frame")}'); go('Done'); shot('10_panel_done'); ok('退出后没有选项', gone('Icon frame'))
    sh(f'am force-stop {PKG}'); start(); go('Convert'); shot('11_reopen'); ok('重开还记得', gone('Tax')); a = find('Length')
    if not basic: down(a); time.sleep(.5); q = box('Length'); cut('sink_panel', [0, q[1]-60, w//2, q[3]+60]); sh(f'input motionevent MOVE {a[0]} {a[1]+300}'); up((a[0], a[1]+300)); go('Done') if not gone('Done') else None; a = find('Length')
    swipe(a, a, 250); t = texts(); shot('11_short'); ok('按不够久是打开', 'Done' not in t and 'Back' in t, t[:6]); back(); time.sleep(1); swipe((w//2, h*9//10), (w//2, h*9//10), 1400); ok('按空白处也进入', not gone('Done')); go('Reset'); x = tree(); q = [find(n, x) for n in ('Time', 'Data')]; ok('恢复默认', near(q[0], (p['Time'][0], q[0][1])) and near(q[1], (p['Data'][0], q[0][1]))); check('外框也恢复', '46%'); shot('12_reset'); go('Tax'); go('Tax'); ok('放回去', not gone('Tax')); back(); time.sleep(1); ok('返回是离开自定义', gone('Icon frame') and not gone('Mass'))
    go('Settings'); go('Dark'); back(); shot('13_dark'); go('Length'); shot('14_tool'); back()
if part == 'b':
    print('== 重做'); keys('1 + 2 3'); go('Undo'); go('Undo'); t = texts(); shot('20_redo'); go('Redo'); ok('重做一步', any(x.startswith('1+2 ') or x == '1+2 = 3' for x in texts()), texts()[:4]); go('Redo'); ok('重做完就没有了', any(x.startswith('1+23') for x in texts()) and gone('Redo')); go('Undo'); keys('9'); time.sleep(1); ok('新输入后不能重做', gone('Redo'))
    print('== 历史记录'); go('History'); check('空的', 'Nothing here yet. Press = and your calculation is kept here.'); ok('空的没有清空', gone('Clear history')); shot('21_empty'); back(); time.sleep(1)
    for s in ('1 + 1', '2 + 2', '3 + 3', '4 + 4'): keys('AC ' + s + ' =')
    go('History'); shot('22_history'); at = lambda n: (lambda q: ((q[0]+q[2])//2, (q[1]+q[3])//2))(box(n))
    y = lambda n: at(n)[1]
    if not basic: a = (w * 8 // 10, y('2+2')); down(a); move(a, (w * 5 // 10, a[1])); time.sleep(.4); shot('23_swiping'); move((w * 5 // 10, a[1]), a); time.sleep(.3); up(a); ok('拉回来就不删', not gone('2+2'))
    a = y('2+2'); swipe((w * 85 // 100, a), (w * 15 // 100, a)); x = tree(); check('左滑删除', ['Deleted 1 entry', 'Undo'], x); ok('不见了', find('2+2', x, quiet=True) is None); u = find('Undo', x, True); sh(f'input tap {u[0]} {u[1]}'); time.sleep(1); ok('撤销回来', not gone('2+2')); a = y('1+1'); sh('; '.join([f'input swipe {w*85//100} {a} {w*15//100} {a} 300; sleep 1.2'] * 2)); x = tree(); check('连删两条', 'Deleted 2 entries', x); u = find('Undo', x, True); sh(f'input tap {u[0]} {u[1]}'); time.sleep(1.5); shot('24_restored'); ok('撤销都回来', not gone('1+1') and not gone('2+2'))
    a = y('1+1'); swipe((w * 25 // 100, a), (w * 85 // 100, a)); x = texts(); ok('右滑置顶', 'Pinned' in x and y('1+1') < y('4+4')); shot('25_pinned'); go('Clear history'); check('先问', ['Clear history?', 'This deletes 3 entries. Pinned entries are kept (1).', 'Cancel', 'Clear']); shot('26_ask'); go('Cancel'); ok('取消不删', not gone('4+4')); go('Clear history'); go('Clear'); z = tree(); x = texts(z); ok('清空留下置顶', '1+1' in x and '4+4' not in x, x); u = find('Undo', z, True); u and sh(f'input tap {u[0]} {u[1]}'); time.sleep(1.5); ok('清空也能撤销', not gone('4+4')); go('Clear history'); back(); time.sleep(1); go('History'); ok('按返回等于取消', not gone('4+4')); go('Clear history'); go('Clear'); time.sleep(9); ok('提示会自己消失', gone('Deleted 3 entries')); ok('只剩置顶就没有清空', gone('Clear history')); back(); time.sleep(1); sh(f'am force-stop {PKG}'); start(); go('History'); ok('重开还在置顶', 'Pinned' in texts() and gone('4+4')); a = y('1+1'); swipe((w * 25 // 100, a), (w * 85 // 100, a)); ok('取消置顶', gone('Pinned')); go('1+1'); ok('点了可以编辑', any(t.startswith('1+1') for t in texts()))
    print('== 汇率'); go('Convert'); go('Currency'); time.sleep(8); shot('30_money'); t = texts(); num = lambda t: [float(x) for x in t if re.match(r'^\d+(\.\d+)?$', x)]; rate = lambda: {m[1]: float(m[2]) for x in texts() for m in [re.match(r'^1 (\w{3}) = ([\d.]+) (\w{3})$', x)] if m}; r = rate(); ok('四种货币', set(r) == {'SGD', 'USD', 'CNY'} and 2 < r['SGD'] < 5, r); ok('写明日期', any(re.match(r'Rates from 20\d\d-\d\d-\d\d, pull', x) for x in t) or any('Pull down to update' in x for x in t), [x for x in t if 'ates' in x])
    x = tree(); [tap(k, x, True) for k in '1 0 0'.split()]; time.sleep(1); t = texts(); ok('100 马币换新元', any(abs(v - 100 / r['SGD']) < .02 for v in num(t)), num(t)); go('Singapore Dollar'); x = tree(); [tap(k, x, True) for k in '1 0'.split()]; time.sleep(1); t = texts(); ok('点新元就用新元输入', any(abs(v - 10 * r['SGD']) < .02 for v in num(t)), num(t)); shot('31_sgd'); tap('Next field'); time.sleep(1); shot('32_next')
    go('Choose currencies'); shot('33_pick'); go('Chinese Yuan'); time.sleep(.5); p = find('Search currencies'); sh(f'input tap {p[0]} {p[1]}'); time.sleep(2); sh('input text yen'); time.sleep(2); shot('34_search'); go('Japanese Yen'); back(); time.sleep(1); go('Done') if not gone('Done') else None; t = texts(); ok('勾选', 'Japanese Yen' in t and 'Chinese Yuan' not in t, t); shot('35_picked')
    if not basic: down((w // 2, int(130 * dp))); move((w // 2, int(130 * dp)), (w // 2, int(560 * dp)), 16); time.sleep(.5); shot('36_pull'); sh(f'input motionevent UP {w//2} {int(560*dp)}'); time.sleep(.3); open(f'{OUT}/37_refresh.png', 'wb').write(adb('exec-out', 'screencap', '-p')); time.sleep(5); shot('38_after')
    back(); go('Length'); check('别的换算照旧', ['1', '0.3937007874']); back()
    if not basic: sh('svc wifi disable'); sh('svc data disable'); time.sleep(6); sh(f'am force-stop {PKG}'); start(); go('Convert'); go('Currency'); time.sleep(3); ok('没网用上次的', 'Japanese Yen' in texts()); down((w // 2, int(130 * dp))); move((w // 2, int(130 * dp)), (w // 2, int(560 * dp)), 16); up((w // 2, int(560 * dp))); time.sleep(9); ok('没网会说明', any(x.startswith('Offline. Using rates from 20') for x in texts()), [x for x in texts() if 'ates' in x]); shot('39_offline'); sh('svc wifi enable'); sh('svc data enable')
if part == 'c':
    keys('AC 1 F 2 > + R 8 > * 3 2^ ='); go('History'); shot('40_plain_sheet'); back(); time.sleep(1); go('Settings'); check('高级材质默认开', 'Advanced textures'); shot('41_plain_settings'); swipe((w//2, h*8//10), (w//2, h*6//10), 600); shot('42_plain_scrolled'); swipe((w//2, h*8//10), (w//2, h*35//100), 600); shot('43_plain_scrolled'); back()
    def wall(n): go('Settings'); swipe((w//2, h*5//10), (w//2, h*9//10), 200); swipe((w//2, h*5//10), (w//2, h*9//10), 200); go('Wallpaper'); scroll_to(n); go(n); shot(f'preview_{n}'); go('Apply'); back()
    def pages(tag): back(); time.sleep(1); shot(f'{tag}_calc'); go('Convert'); shot(f'{tag}_convert'); go('Length'); shot(f'{tag}_length'); go('Inch'); shot(f'{tag}_sheet'); back(); back(); go('Calculate'); go('History'); shot(f'{tag}_history'); back(); time.sleep(1); go('Settings'); shot(f'{tag}_settings'); swipe((w//2, h*8//10), (w//2, h*4//10), 600); shot(f'{tag}_scrolled'); go('About Miucalc') if not basic else None; shot(f'{tag}_about'); back() if not basic else None; back(); time.sleep(1)
    def blue(): return [n for n in nodes() if re.search(r'content-desc="(Xiaomi orange|Blue)"', n) and re.search('(selected|checked)="true"', n)]
    wall('Ocean'); scroll_to('Match wallpaper'); shot('44_match'); swipe((w//2, h*8//10), (w//2, h*6//10), 600); shot('44_match2'); swipe((w//2, h*6//10), (w//2, h*8//10), 600); ok('跟着壁纸时没有单独选的颜色', not blue()); pages('ocean')
    if not basic: sh('cmd uimode night yes'); time.sleep(3); start(); go('Settings'); pages('ocean_dark'); sh('cmd uimode night no'); time.sleep(3)
    go('Settings'); scroll_to('Blue'); go('Blue'); ok('自己选颜色就不跟了', bool(blue())); back(); time.sleep(1); shot('45_blue'); go('Settings'); go('Match wallpaper'); ok('再打开就跟回去', not blue()); back(); wall('Sunset'); back(); time.sleep(1); shot('46_sunset')
    go('Settings'); swipe((w//2, h*5//10), (w//2, h*9//10), 200); swipe((w//2, h*5//10), (w//2, h*9//10), 200); go('Advanced textures'); pages('off'); go('Settings'); swipe((w//2, h*5//10), (w//2, h*9//10), 200); swipe((w//2, h*5//10), (w//2, h*9//10), 200); go('Advanced textures'); go('Glass'); ok('玻璃没有高级材质开关', gone('Advanced textures')); pages('glass')
finish('3.1 测试 ' + part)
