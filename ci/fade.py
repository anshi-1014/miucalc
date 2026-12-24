"""把每一种过渡录下来，看中间的画面。用法：fade.py 输出目录"""
from ui import *
sh(f'pm clear {PKG}'); sh('logcat -c -b crash'); sh('cmd uimode night no; settings put system accelerometer_rotation 0; settings put system user_rotation 0'); start(); w, h = 1080, 2400; dp = 2.625
def go(n, last=False):
    for _ in range(4):
        if find(n, quiet=True, last=last): break
        time.sleep(1)
    else: scroll_to(n)
    tap(n, last=last); time.sleep(1.5)
def top(): [sh(f'input swipe {w//2} {h*45//100} {w//2} {h*85//100} 200') for _ in range(4)]; time.sleep(1.5)
def pid(): return sh(f'pidof {PKG}').strip()
born = pid()
def film(name, act, secs=5):
    """开始录，做一个动作，录完拿出来"""
    p = subprocess.Popen(['adb', 'shell', f'screenrecord --time-limit {secs} --bit-rate 12000000 /sdcard/v.mp4']); time.sleep(1.3); act(); p.wait(); time.sleep(.5)
    subprocess.run(['adb', 'pull', '/sdcard/v.mp4', f'{OUT}/{name}.mp4'], capture_output=True); shot(f'{name}_end'); ok(f'{name} 没有重开', pid() == born)
def press(n, last=False): p = find(n, last=last); return lambda: sh(f'input tap {p[0]} {p[1]}')
def at(x, y): return lambda: sh(f'input tap {int(x)} {int(y)}')
keys('AC 1 2 8 * 4 =')
film('a_dark_flat', lambda: sh('cmd uimode night yes')); film('a_light_flat', lambda: sh('cmd uimode night no'))
go('Settings'); film('b_glass', press('Glass')); film('b_liquid', press('Liquid glass')); film('b_dark', lambda: sh('cmd uimode night yes')); film('b_unliquid', press('Liquid glass')); film('b_flat', press('Flat')); film('b_glass2', press('Glass'))
scroll_to('Blue'); time.sleep(1); film('c_blue', press('Blue')); film('c_theme', press('Light', last=False)) if find('Light', quiet=True) else None
top(); go('Wallpaper'); go('Ocean'); film('d_ocean', press('Apply')); go('Sunset'); film('d_sunset', press('Apply')); back(); time.sleep(1); back(); time.sleep(1)
film('e_calc_dark', lambda: sh('cmd uimode night yes')); film('e_calc_light', lambda: sh('cmd uimode night no'))
go('Convert'); film('e_conv_dark', lambda: sh('cmd uimode night yes')); sh('cmd uimode night no'); time.sleep(3)
go('Finance'); keys('1 0 0 0'); film('f_loan', press('Loan')); film('f_save', press('Savings')); check('存款还在', 'Starting amount'); back(); time.sleep(1); go('Date'); film('g_add', press('Add or subtract')); check('键盘出来', ['Result', '7']); film('g_gap', press('Days between')); x = texts(); ok('键盘收起', '7' not in x and 'Difference' in x); back(); time.sleep(1)
p = find('Mass'); sh(f'input swipe {p[0]} {p[1]} {p[0]} {p[1]} 1300'); time.sleep(2.5); shot('h_edit')
film('h_none', press('None')); film('h_framed', press('Framed')); film('h_panel', press('One panel')); film('h_framed2', press('Framed')); film('h_panel2', lambda: [press('None')(), time.sleep(.2), at(w*.8, find('One panel', quiet=True)[1])()]); ok('圆角在', 'Corner radius' in texts()); go('None'); ok('圆角收起', 'Corner radius' not in texts())
go('Framed'); go('Tax'); shot('h_hidden'); go('One panel'); shot('h_hidden_panel'); go('Tax'); shot('h_back'); go('Done'); shot('h_done'); go('Calculate')
# 快速连点，不能闪退，最后的样子要对
go('Settings'); top(); q = [find(n) for n in ('Flat', 'Glass')]
for i in range(16): sh(f'input tap {q[i % 2][0]} {q[i % 2][1]}'); time.sleep((.05, .2, .45)[i % 3])
time.sleep(4); check('连点后是玻璃', ['Glass clarity', 'Liquid glass']); shot('i_rapid'); ok('连点没有重开', pid() == born)
for i in range(6): sh(f'cmd uimode night {("yes", "no")[i % 2]}'); time.sleep(.4)
time.sleep(4); shot('i_night'); scroll_to('Animations'); go('Animations'); top(); go('Flat'); check('关掉动画也能换', 'Advanced textures'); shot('i_still'); go('Glass'); back(); ok('全程没有重开', pid() == born)
finish('过渡动画')
