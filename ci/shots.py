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
    x = tree()
    for k in s.split(): tap({'+':'Plus','-':'Minus','*':'Multiply','/':'Divide','=':'Equals','>':'Move right','F':'Fraction','R':'Square root','2^':'Square','AC':'Clear all','SD':'Switch fraction and decimal'}.get(k, k), x)
def shot(n): time.sleep(1.2); open(f'{OUT}/{n}.png', 'wb').write(adb('exec-out', 'screencap', '-p')); print('shot', n)
sh('settings put global window_animation_scale 1'); sh(f'am start -W -n {PKG}/.MainActivity'); time.sleep(4)
keys('AC 1 F 2 > + R 8 > * 3 2^'); shot('01_edit'); keys('='); shot('02_done'); keys('SD'); shot('03_dec')
w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups())
sh(f'input swipe {w//2} {h*7//10} {w//2} {h*4//10} 250'); shot('04_open'); tap('Second function'); shot('05_shift'); tap('Second function')
keys('AC 1 / 0 ='); shot('06_err'); tap('History'); shot('07_history'); sh('input keyevent 4'); time.sleep(1)
tap('Variables'); shot('08_vars'); sh('input keyevent 4'); time.sleep(1)
def scroll_to(n):
    for _ in range(14):
        if f'text="{n}"' in tree(): return
        sh(f'input swipe {w//2} {h*8//10} {w//2} {h*5//10} 500'); time.sleep(.6)
def back(): sh('input keyevent 4'); time.sleep(1)
if len(sys.argv) > 2:                      # 旧系统只看主要画面
    tap('Settings'); shot('09_settings'); tap('Classic style'); back(); shot('10_classic')
else:
    tap('Settings'); time.sleep(1); scroll_to('华文'); tap('华文'); shot('09_lang'); scroll_to('开源授权'); tap('开源授权'); shot('10b_licence'); back(); shot('10_presets'); tap('保存现在的外观'); shot('11_save'); back(); back()
    tap('设置'); time.sleep(1); tap('自定义按键位置'); time.sleep(1.5); a, b = find('sin'), find('π'); print('sin/π', a, b)
    sh(f'input swipe {a[0]} {a[1]} {b[0]} {b[1]} 700'); time.sleep(1); print('sin/π', find('sin'), find('π')); shot('12_drag'); tap('cos'); shot('13_pick'); tap('任意底对数'); time.sleep(1); tap('完成'); shot('14_edited')
    y = h*6//10; sh(f'input motionevent DOWN {w//2} {y}'); [sh(f'input motionevent MOVE {w//2} {y+d}') for d in range(20, 240, 40)]; shot('15_half'); sh(f'input motionevent UP {w//2} {y+220}'); time.sleep(1)
    tap('设置'); time.sleep(1); tap('自定义颜色'); shot('16_colour'); back(); tap('蓝'); scroll_to('选择图片'); tap('选择图片'); time.sleep(4); x = tree()
    m = [n for n in re.findall(r'<node [^>]*>', x) if re.search(r'content-desc="(Photo|Image|Media)[^"]*20', n)]; print('相册', len(m))
    if m: q = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', m[0]).group(1)))); sh(f'input tap {(q[0]+q[2])//2} {(q[1]+q[3])//2}')
    else: print(re.findall(r'(?:text|content-desc)="([^"]+)"', x)[:30]); back()
    time.sleep(3); shot('17_bgset'); back(); keys('全部清除 7 分数 3 等于'); shot('18_bg'); sh('cmd uimode night yes'); time.sleep(1); shot('19_dark')
    sh(f'am force-stop {PKG}'); sh(f'am start -W -n {PKG}/.MainActivity'); time.sleep(3); shot('20_reopen')
log = adb('logcat', '-d', '-b', 'crash').decode(errors='replace'); open(f'{OUT}/crash.txt', 'w').write(log); print('CRASH:' if PKG in log else 'no crash', log[-3500:] if PKG in log else '')
