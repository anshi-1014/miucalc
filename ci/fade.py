"""把每一种过渡录下来，看中间的画面。用法：fade.py 输出目录"""
from ui import *
import os
sh(f'settings put global miu_dbg {os.environ.get("DBG", "0")}'); sh(f'pm clear {PKG}'); sh('logcat -c -b crash'); sh('cmd uimode night no; settings put system accelerometer_rotation 0; settings put system user_rotation 0'); start(); w, h = 1080, 2400; dp = 2.625
def go(n, last=False):
    for _ in range(4):
        if find(n, quiet=True, last=last): break
        time.sleep(1)
    else: scroll_to(n)
    tap(n, last=last); time.sleep(1.5)
def top(): [sh(f'input swipe {w//2} {h*45//100} {w//2} {h*85//100} 200') for _ in range(9)]; time.sleep(1.5)
def pid(): return sh(f'pidof {PKG}').strip()
born = pid()
def film(name, act, secs=9):
    """开始录，做一个动作，录完拿出来"""
    p = subprocess.Popen(['adb', 'shell', f'screenrecord --time-limit {secs} --bit-rate 12000000 /sdcard/v.mp4']); time.sleep(1.3); act(); p.wait(); time.sleep(.5)
    subprocess.run(['adb', 'pull', '/sdcard/v.mp4', f'{OUT}/{name}.mp4'], capture_output=True); shot(f'{name}_end'); ok(f'{name} 没有重开', pid() == born)
def press(n, last=False): p = find(n, last=last); return lambda: sh(f'input tap {p[0]} {p[1]}')
def at(x, y): return lambda: sh(f'input tap {int(x)} {int(y)}')
part = sys.argv[2]
def night(on, name): film(name, lambda: sh(f'cmd uimode night {"yes" if on else "no"}'), 9)
def slow():
    """动画速度调到最慢，模拟器一秒只有几帧，才看得到中间"""
    go('Settings'); scroll_to('Speed'); y = find('Speed')[1]; sh(f'input tap {int(w*.09)} {y + int(34*dp)}'); time.sleep(1); print('速度', [t for t in texts() if t.endswith('%')]); back(); time.sleep(1)
if part != 'edit': slow(); keys('AC 1 2 8 * 4 =')
if part == 'look':
    night(1, 'a_dark_flat'); night(0, 'a_light_flat')
    go('Settings'); film('b_glass', press('Glass'))
    if find('Liquid glass', quiet=True): film('b_liquid', press('Liquid glass')); night(1, 'b_dark'); film('b_unliquid', press('Liquid glass'))
    film('b_flat', press('Flat')); film('b_glass2', press('Glass')); sh('cmd uimode night no'); time.sleep(4)
    scroll_to('Blue'); time.sleep(1); film('c_blue', press('Blue')); film('c_dark', press('Dark')); go('System')
    top(); go('Wallpaper'); go('Ocean'); film('d_ocean', press('Apply')); go('Sunset'); film('d_sunset', press('Apply')); back(); time.sleep(1); back(); time.sleep(1)
    night(1, 'e_calc_dark'); night(0, 'e_calc_light'); go('Convert'); night(1, 'e_conv_dark')
if part == 'col':
    go('Settings'); go('Glass'); time.sleep(4); scroll_to('Blue'); time.sleep(1); print('滚好了', bool(pid()))
    for r in range(3):
        for n in ('Blue', 'Green', 'Red', 'Purple'): film(f'z{r}_{n}', press(n), 5)
if part == 'calc':           # 计算和换算页跟着系统换深浅色，键盘不能动
    def y(): b = [int(v) for v in re.findall(r'\d+', re.search(r'content-desc="7"[^>]*bounds="([^"]*)"', tree()).group(1))]; return b[1]
    y0 = y(); night(1, 'm1_dark'); night(0, 'm2_light'); go('Settings'); go('Glass'); time.sleep(5); back(); time.sleep(1); night(1, 'm3_glass_dark'); night(0, 'm4_glass_light'); ok('键盘没有动', y() == y0)
    go('Convert'); night(1, 'm5_conv_dark'); go('Length'); night(0, 'm6_len_light')
if part == 'move':
    glass = len(sys.argv) > 3
    if glass: go('Settings'); go(sys.argv[3]); back(); time.sleep(1)
    go('Convert'); go('Finance'); film('f_loan', press('Loan')); film('f_save', press('Savings')); check('存款还在', 'Starting amount'); back(); time.sleep(1); go('Date'); film('g_add', press('Add or subtract')); check('键盘出来', ['Result', '7']); film('g_gap', press('Days between')); x = texts(); ok('键盘收起', '7' not in x and 'Difference' in x); back(); time.sleep(1)
    p = find('Mass'); sh(f'input swipe {p[0]} {p[1]} {p[0]} {p[1]} 1300'); time.sleep(3); shot('h_edit')
    film('h_none', press('None')); film('h_framed', press('Framed')); film('h_panel', press('One panel')); film('h_framed2', press('Framed')); film('h_panel2', lambda: [press('None')(), press('One panel')()]); ok('圆角在', 'Corner radius' in texts()); go('None'); ok('圆角收起', 'Corner radius' not in texts())
    go('Framed'); go('Tax'); shot('h_hidden'); go('One panel'); shot('h_hidden_panel'); go('Tax'); shot('h_back'); go('Done'); shot('h_done'); go('Calculate')
if part == 'flow':           # 4.0：滑块不停住、半途打断、连点颜色、过渡中滚动和返回
    go('Settings'); y = find('Flat')[1]
    def seq(*steps):
        """一次发出去，中间隔几秒，模拟连着按"""
        return lambda: sh('; '.join(f'input {a}; sleep {t}' for a, t in steps))
    def t(n): p = find(n); return f'tap {p[0]} {p[1]}'
    a, b = t('Flat'), t('Glass')
    film('k1_glass', seq((b, 0)), 12); film('k2_flip', seq((a, 2.4), (b, 2.4), (a, .5), (b, 0)), 13); check('最后是玻璃', 'Glass clarity')
    p, q = find('Flat'), find('Glass'); D = lambda m, n, ms: f'swipe {m[0]} {m[1]} {n[0]} {n[1]} {ms}'
    if find('Liquid glass', quiet=True):
        c = t('Liquid glass'); film('k3_liquid', seq((c, 0)), 12); film('k3b_dark', lambda: sh('cmd uimode night yes'), 7); film('k3c_drag', seq((c, 2.6), (D(q, (q[0]-200, q[1]), 900), .3), (D(q, (q[0]-200, q[1]), 900), 0)), 9); sh('cmd uimode night no'); time.sleep(5)
    scroll_to('Blue'); time.sleep(1); cs = [t(n) for n in ('Blue', 'Green', 'Red', 'Purple') if find(n, quiet=True)]; film('k4_colours', seq(*[(x, .45) for x in cs]), 9)
    d, l = t('Dark'), t('Light'); film('k5_dark', seq((d, 0)), 12); film('k5b_light', seq((l, 2.2), (d, 0)), 11); film('k6_scroll', seq((l, 2.2), (f'swipe {w//2} {h*8//10} {w//2} {h*6//10} 500', 0)), 9)
    top(); film('k7_back', seq((t('Flat'), 2.2), ('keyevent 4', 0)), 8); ok('回到计算', 'Calculate' in texts()); go('Settings'); top()
    film('k8_drag', lambda: sh('input ' + D(p, q, 900)), 8); check('拖到玻璃', 'Glass clarity'); ok('没有重开', pid() == born)
if part == 'edit':           # 反复进出编辑，和旧版对照
    log = subprocess.Popen(f'adb logcat > {OUT}/logcat.txt', shell=True); go('Settings'); go('Glass')
    if len(sys.argv) > 3: go(sys.argv[3])
    back(); time.sleep(1); go('Convert')
    for i in range(6):
        p = find('Mass'); sh(f'input swipe {p[0]} {p[1]} {p[0]} {p[1]} 1300'); time.sleep(3); ok(f'第 {i + 1} 次进编辑', 'Done' in texts())
        for n in ('None', 'Framed', 'One panel', 'Framed'): go(n)
        shot(f'e_{i}'); go('Done'); time.sleep(1)
    log.kill()
if part == 'rapid':          # 快速连点，不能闪退，最后的样子要对
    go('Settings'); go('Glass'); top(); q = [find(n) for n in ('Flat', 'Glass')]
    for i in range(16): sh(f'input tap {q[i % 2][0]} {q[i % 2][1]}'); time.sleep((.05, .2, .45)[i % 3])
    time.sleep(6); check('连点后是玻璃', 'Glass clarity'); shot('i_rapid'); ok('连点没有重开', pid() == born)
    for i in range(6): sh(f'cmd uimode night {("yes", "no")[i % 2]}'); time.sleep(.4)
    time.sleep(6); shot('i_night'); scroll_to('Animations'); go('Animations'); top(); go('Flat'); check('关掉动画也能换', 'Advanced textures'); shot('i_still'); go('Glass'); back(); time.sleep(1); go('Convert'); go('Date'); go('Add or subtract'); check('没动画也有键盘', ['Result', '7']); back(); time.sleep(1); go('Calculate'); ok('全程没有重开', pid() == born)
finish('过渡动画 ' + part)
