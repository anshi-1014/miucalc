"""模拟器测试共用的小工具。"""
import re, subprocess, sys, time, os
OUT = sys.argv[1]; os.makedirs(OUT, exist_ok=True); PKG = os.environ.get('PKG', 'io.github.anshi1014.miuicalc'); MAIN = f'{PKG}/io.github.anshi1014.miuicalc.MainActivity'
def adb(*a, **k): return subprocess.run(['adb', *a], capture_output=True, **k).stdout
def sh(c): return adb('shell', c).decode()
def tree():
    for _ in range(4):
        sh('uiautomator dump /sdcard/u.xml'); x = sh('cat /sdcard/u.xml')
        if "isn't responding" in x or 'isn&apos;t responding' in x:        # 模拟器自己的桌面卡住了，关掉再来
            n = next((n for n in re.findall(r'<node [^>]*>', x) if 'text="Close app"' in n), None)
            if n: q = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', n).group(1)))); sh(f'input tap {(q[0]+q[2])//2} {(q[1]+q[3])//2}'); time.sleep(3); sh(f'am start -W -n {MAIN}'); time.sleep(3); continue
        if 'hierarchy' in x: return x
        time.sleep(1)
    return ''
def find(name, x=None, last=False, quiet=False):
    x = x or tree(); ns = re.findall(r'<node [^>]*>', x)
    for n in reversed(ns) if last else ns:
        if f'content-desc="{name}"' in n or f'text="{name}"' in n:
            a = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', n).group(1)))); 
            if a[2] > a[0] and a[3] > a[1]: return (a[0]+a[2])//2, (a[1]+a[3])//2
    if not quiet: print('!! 找不到', name)
    return None
def tap(name, x=None, last=False):
    p = find(name, x, last)
    if p: sh(f'input tap {p[0]} {p[1]}')
def keys(s):
    x = tree()
    for k in s.split(): tap({'+':'Plus','-':'Minus','*':'Multiply','/':'Divide','=':'Equals','>':'Move right','F':'Fraction','R':'Square root','2^':'Square','AC':'Clear all','SD':'Switch fraction and decimal'}.get(k, k), x)
def shot(n): time.sleep(1.2); open(f'{OUT}/{n}.png', 'wb').write(adb('exec-out', 'screencap', '-p')); print('shot', n)
def scroll_to(n):
    w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size').splitlines()[-1]).groups())
    for _ in range(26):
        p = find(n, quiet=True)
        if p and p[1] < h * 88 // 100: return p
        sh(f'input swipe {w//2} {h*8//10} {w//2} {h*55//100} 500'); time.sleep(.6)
sh('settings put global hide_error_dialogs 1')          # 模拟器自己的桌面卡住时，不要挡住画面
fails = []
def texts(x=None):
    import html
    x = x or tree(); return [html.unescape(t) for t in re.findall(r'(?:text|content-desc)="([^"]+)"', x)]
def check(name, want, x=None):
    """画面上要有这些文字"""
    for _ in range(3):
        t = texts(x); miss = [w for w in ([want] if isinstance(want, str) else want) if w not in t]
        if not miss: break
        time.sleep(1); x = None
    print('OK  ' if not miss else 'FAIL', name, '' if not miss else f'缺少 {miss}，画面是 {t}'); fails.extend([name] if miss else [])
def start():
    for _ in range(3):      # 模拟器刚开机时桌面可能卡死，把画面抢走
        sh(f'am start -W -n {MAIN}'); time.sleep(3)
        if PKG in sh('dumpsys activity activities | grep -E "topResumedActivity|mResumedActivity|ResumedActivity:"'): break
        time.sleep(8)
def back(): sh('input keyevent 4'); time.sleep(1)
def ok(name, good, note=''): print('OK  ' if good else 'FAIL', name, note); fails.extend([] if good else [name])
def finish(title):
    log = adb('logcat', '-d', '-b', 'crash').decode(errors='replace'); bad = PKG in log
    open(f'{OUT}/crash.txt', 'w').write(log if bad else ''); print('CRASH' if bad else 'no crash', log[-3500:] if bad else '')
    print(title, '全部通过' if not fails and not bad else f'有 {len(fails)} 项失败'); sys.stdout.flush()
