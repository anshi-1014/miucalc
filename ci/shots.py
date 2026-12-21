"""在模拟器里像真人一样点一遍，存下截图。"""
import re, subprocess, sys, time, os
OUT = sys.argv[1]; os.makedirs(OUT, exist_ok=True); PKG = 'io.github.anshi1014.miuicalc'
def adb(*a, **k): return subprocess.run(['adb', *a], capture_output=True, **k).stdout
def sh(c): return adb('shell', c).decode()
def tree():
    for _ in range(4):
        sh('uiautomator dump /sdcard/u.xml'); x = sh('cat /sdcard/u.xml')
        if 'hierarchy' in x: return x
        time.sleep(1)
    return ''
def find(name, x=None):
    x = x or tree()
    for n in re.findall(r'<node [^>]*>', x):
        if f'content-desc="{name}"' in n or f'text="{name}"' in n:
            a = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', n).group(1)))); 
            if a[2] > a[0] and a[3] > a[1]: return (a[0]+a[2])//2, (a[1]+a[3])//2
    print('!! 找不到', name); return None
def tap(name, x=None):
    p = find(name, x)
    if p: sh(f'input tap {p[0]} {p[1]}')
def keys(s):
    x = tree(); 
    for k in s.split(): tap({'+':'Plus','-':'Minus','*':'Multiply','/':'Divide','=':'Equals','>':'Move right','F':'Fraction','R':'Square root','2^':'Square','AC':'Clear all','SD':'Switch fraction and decimal'}.get(k, k), x)
def shot(n): time.sleep(1.2); open(f'{OUT}/{n}.png', 'wb').write(adb('exec-out', 'screencap', '-p')); print('shot', n)
sh('settings put global window_animation_scale 1'); sh(f'am start -W -n {PKG}/.MainActivity'); time.sleep(4)
keys('AC 1 F 2 > + R 8 > * 3 2^'); shot('01_edit'); keys('='); shot('02_done'); keys('SD'); shot('03_dec')
w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups())
sh(f'input swipe {w//2} {h*7//10} {w//2} {h*4//10} 250'); shot('04_open'); tap('Second function'); shot('05_shift'); tap('Second function')
keys('AC 1 / 0 ='); shot('06_err'); tap('History'); shot('07_history'); sh('input keyevent 4'); time.sleep(1)
tap('Variables'); shot('08_vars'); sh('input keyevent 4'); time.sleep(1)
tap('Settings'); shot('09_settings'); tap('Casio style'); shot('10_set_casio'); sh(f'input swipe {w//2} {h*8//10} {w//2} {h*4//10} 400'); shot('11_set_mid'); sh(f'input swipe {w//2} {h*8//10} {w//2} {h*3//10} 150'); time.sleep(1); shot('12_set_low'); sh(f'input swipe {w//2} {h*8//10} {w//2} {h*2//10} 100'); time.sleep(1); tap('华文'); shot('13_set_zh')
sh('input keyevent 4'); time.sleep(1); shot('14_casio_zh'); sh('cmd uimode night yes'); time.sleep(1); shot('15_casio_dark')
tap('设置'); time.sleep(1); tap('上滑展开'); time.sleep(1); tap('自定义按键位置'); time.sleep(1); a, b = find('sin'), find('π')
if a and b: sh(f'input swipe {a[0]} {a[1]} {b[0]} {b[1]} 700')
shot('16_drag'); tap('cos'); shot('17_pick'); sh('input keyevent 4'); time.sleep(1); tap('完成'); time.sleep(1); tap('设置'); time.sleep(1); tap('自定义颜色'); shot('18_colour')
sh('input keyevent 4'); time.sleep(1); sh('input keyevent 4'); time.sleep(1); sh(f'am force-stop {PKG}'); sh(f'am start -W -n {PKG}/.MainActivity'); time.sleep(3); shot('19_reopen')
log = adb('logcat', '-d', '-b', 'crash').decode(errors='replace'); open(f'{OUT}/crash.txt', 'w').write(log); print('CRASH:' if PKG in log else 'no crash', log[-3500:] if PKG in log else '')
