"""2.1.0 的新功能：关于、彩蛋、拖键盘、显示区位置、换算排布。"""
from ui import *
from PIL import Image
import io
def grab(): return Image.open(io.BytesIO(adb('exec-out', 'screencap', '-p'))).convert('RGB')
def go(n, last=False): tap(n, last=last); time.sleep(1.2)
def setting(n): go('Settings'); scroll_to(n); go(n)
def box(n):
    for t in re.findall(r'<node [^>]*>', tree()):
        if f'content-desc="{n}"' in t: a = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', t).group(1)))); return a
    return None
def shown(): return next((t for t in texts() if re.match(r'^[\d+×÷−]{2,}( = |$)', t)), None)
sh(f'pm clear {PKG}'); sh('logcat -c -b crash'); start()
w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups()); dp = int(re.search(r'(\d+)', sh('wm density')).group(1)) / 160

print('== 拖键盘')
def drag(y0, moves, name):
    """按下后一步步移，停住看按键在哪里，再放手"""
    a = box('8'); x = w // 2; y = y0; sh(f'input motionevent DOWN {x} {y}'); r = []
    for d in moves:
        for _ in range(6): y += int(d * dp / 6); sh(f'input motionevent MOVE {x} {y}')
        time.sleep(.3); r.append(box('8')); shot(f'{name}_{len(r)}')
    time.sleep(.4); sh(f'input motionevent UP {x} {y}'); time.sleep(1.5); return a, r, box('8')
mid = h * 7 // 10
a, r, z = drag(mid, [60, 80, 80], 'pull_closed'); ok('收起时往下拉：往下移', r[0][1] > a[1] + 10 and r[1][1] > r[0][1] + 10, f'{a} {r}'); ok('按键没有变形', all(abs((q[3]-q[1]) - (a[3]-a[1])) <= 2 for q in r)); ok('越拉越重', r[2][1] - r[1][1] < r[1][1] - r[0][1], [q[1] for q in r]); ok('放手回原位', z == a, f'{z}')
sh(f'input swipe {w//2} {mid} {w//2} {h*4//10} 250'); time.sleep(1.5); ok('上滑展开', box('sin') is not None); shot('pull_open_0')
def size(q): return q[3] - q[1]
a, r, z = drag(mid, [40, 20, 20], 'pull_open_small'); ok('展开后往下拉：跟着手指收', size(a) < size(r[0]) < size(r[1]) < size(r[2]), f'{a} {r}'); z0 = z
a, r, z = drag(mid, [45], 'pull_open_back') if box('sin') else (None, None, None); ok('小拉放手还是展开', z is None or z == a, f'{z}')
if not box('sin'): sh(f'input swipe {w//2} {mid} {w//2} {h*4//10} 250'); time.sleep(1.5)
a, r, z = drag(mid, [150], 'pull_open_big'); s = box('sin'); ok('大拉放手收起', s is None or s[3] - s[1] < 5, f'{s}')
keys('AC 1 2 3 + 4 5'); p = subprocess.Popen(['adb', 'shell', 'screenrecord --bit-rate 16000000 --time-limit 14 /sdcard/m.mp4']); time.sleep(1.5)
for up in (1, 0, 1, 0): y1, y2 = (mid, h*4//10) if up else (h*45//100, h*75//100); sh(f'input swipe {w//2} {y1} {w//2} {y2} 220'); time.sleep(1.2)
sh(f'input swipe {w//2} {mid} {w//2} {h*4//10} 150; input swipe {w//2} {h*45//100} {w//2} {h*75//100} 150; input swipe {w//2} {mid} {w//2} {h*4//10} 150'); time.sleep(1.5)     # 动画途中打断
p.wait(); adb('pull', '/sdcard/m.mp4', f'{OUT}/motion.mp4')
if box('sin'): sh('input keyevent 4'); time.sleep(1.2)
if len(sys.argv) > 2: finish('键盘测试'); sys.exit()

print('== 彩蛋')
def yellow(im): return sum(1 for p in im.resize((w // 8, h // 8)).get_flattened_data() if p[0] > 225 and p[1] > 170 and p[2] < 110 and p[1] - p[2] > 90)
def egg(after=''):
    e = find('Equals'); sh('; '.join([f'input tap {e[0]} {e[1]}'] * 10) + '; sleep 0.35; screencap -p /sdcard/e0.png; ' + after + 'screencap -p /sdcard/e1.png; sleep 0.5; screencap -p /sdcard/e2.png; sleep 3; screencap -p /sdcard/e3.png'); out = []
    for i in range(4): sh('true'); im = Image.open(io.BytesIO(adb('exec-out', 'cat', f'/sdcard/e{i}.png'))).convert('RGB'); out.append(im)
    return out
keys('AC 1 0 1 4'); base = yellow(grab()); im = egg(); y = [yellow(i) - base for i in im]; [i.save(f'{OUT}/egg_{k}.png') for k, i in enumerate(im)]; ok('墨镜掉下来', max(y[:3]) > 20, y); ok('之后消失', y[3] < 5, y)
keys('AC 1 0 1 4'); c = find('Clear all'); im = egg(f'input tap {c[0]} {c[1]}; sleep 0.3; '); y = [yellow(i) - base for i in im]; [i.save(f'{OUT}/egg_cancel_{k}.png') for k, i in enumerate(im)]; ok('点别的键就取消', y[0] > 20 and y[1] < 5, y)
keys('AC 1 0 1 5'); im = egg(); ok('1015 不会触发', max(yellow(i) - base for i in im) < 5)

print('== 显示区')
def layout(e, r, v, name):
    go('Settings'); scroll_to('Position'); x = tree(); n = {'l': 'Left', 'c': 'Centre', 'r': 'Right'}
    tap(n[e], x); tap(n[r], x, True); go(v); shot(f'set_{name}'); back()
def caret(name, x0, y0):
    """点算式最左边，再打 9，9 要在最前面"""
    keys('AC 1 2 3 4 5 6'); sh(f'input tap {x0} {y0}'); time.sleep(.5); keys('9'); t = shown(); ok(f'{name}：点哪里光标就到哪里', t is not None and t.startswith('9123456'), t)
top = find('DEG')[1]
layout('l', 'r', 'Split', 'split'); keys('AC 1 F 2 > + R 8 > * 3 2^ ='); shot('disp_split'); keys('AC 1 2 3 + 4 5 6'); shot('disp_split_typing'); caret('靠左分开', int(26 * dp), top + int(60 * dp))
keys('AC'); shot('disp_split_empty'); keys('1 2 3 4 5 6 7 8 9 + 1 2 3 4 5 6 7 8 9 * 1 2 3 4 5 6 7 8 9'); shot('disp_split_long'); keys('AC 1 / 0 ='); shot('disp_split_err')
sh(f'input swipe {w//2} {mid} {w//2} {h*4//10} 250'); time.sleep(1.5); keys('AC 1 F 2 > + 3'); shot('disp_split_open'); sh('input keyevent 4'); time.sleep(1.2)
layout('c', 'c', 'Middle', 'mid'); keys('AC 1 F 2 > + R 8 > * 3 2^ ='); shot('disp_mid'); keys('AC 1 + 2'); shot('disp_mid_typing'); keys('AC 1 / 0 ='); shot('disp_mid_err')
layout('l', 'l', 'Near keys', 'left'); keys('AC 1 F 2 > + R 8 > * 3 2^ ='); shot('disp_left'); keys('AC 1 / 0 ='); shot('disp_left_err')
go('Settings'); go('Classic style'); back(); layout('l', 'r', 'Split', 'classic'); keys('AC 1 F 2 > + R 8 > * 3 2^ ='); shot('disp_classic'); sh(f'am force-stop {PKG}'); start(); shot('disp_classic_reopen')
go('Settings'); go('Swipe up'); back(); layout('r', 'r', 'Near keys', 'default'); keys('AC 1 F 2 > + R 8 > * 3 2^ ='); shot('disp_default')

print('== 换算排布')
def pos(n): return find(n, quiet=True)
setting('Rearrange converters'); shot('arr_0'); p = {n: pos(n) for n in ('Length', 'Mass', 'Area', 'Time', 'Data', 'Volume')}
sh(f"input draganddrop {p['Length'][0]} {p['Length'][1]} {p['Volume'][0]} {p['Volume'][1]} 1500"); time.sleep(1.5); q = {n: pos(n) for n in p}; near = lambda a, b: a and b and abs(a[0]-b[0]) < 12 and abs(a[1]-b[1]) < 12
ok('拖动换位', near(q['Length'], p['Volume']) and near(q['Mass'], p['Length']) and near(q['Volume'], p['Data']), f'{p} {q}'); shot('arr_1')
go('Tax'); go('BMI'); shot('arr_hidden'); go('Done'); x = texts(); ok('隐藏了', 'Tax' not in x and 'BMI' not in x and 'Date' in x, x); shot('arr_done'); sh(f'am force-stop {PKG}'); start(); go('Convert'); x = texts(); ok('重开还记得', 'Tax' not in x and near(pos('Mass'), p['Length']), x)
go('Mass'); check('还能正常打开', 'Kilogram'); back(); back(); setting('Rearrange converters'); go('Tax'); shot('arr_restore'); sh('input keyevent 4'); time.sleep(1); x = texts(); ok('放回来', 'Tax' in x and 'Done' not in x)
back(); setting('Rearrange converters'); go('Reset'); ok('恢复默认', near(pos('Length'), p['Length']) and near(pos('Volume'), p['Volume'])); go('Done')

print('== 关于'); back(); setting('About Miucalc'); shot('about'); check('关于', ['Version 2.1.1', 'Check for updates', 'Source code', 'Report a problem', 'Open-source licences'])
go('Open-source licences'); shot('about_licence'); back(); back()
for n, u in (('Check for updates', 'miucalc/releases/latest'), ('Source code', 'anshi-1014/miucalc'), ('Report a problem', 'miucalc/issues')):
    start(); setting('About Miucalc'); go(n); time.sleep(3); d = sh('dumpsys activity activities'); t = re.search(r'topResumedActivity=.*', d); ok(f'{n} 打开浏览器', t and PKG not in t.group(0), t and t.group(0)); shot('link_' + u.split('/')[-1]); sh(f'am force-stop {PKG}'); sh('input keyevent 3'); time.sleep(1)
start(); go('Settings'); scroll_to('华文'); go('华文'); scroll_to('关于 Miucalc'); go('关于 Miucalc'); shot('zh_about'); back(); back(); go('设置'); scroll_to('上下位置'); shot('zh_display'); back(); go('设置'); scroll_to('自定义换算排布'); shot('zh_keypad'); go('自定义换算排布'); go('理财'); shot('zh_arr'); sh('cmd uimode night yes'); time.sleep(2); shot('zh_arr_dark'); go('完成')
finish('新功能测试')
