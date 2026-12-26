"""从上一版更新到 4.1：开着 iOS 玻璃的照旧用 iOS，数值不变；没开过的，打开时是 miuix。用法：upkind.py 输出目录 旧版.apk 新版.apk"""
from ui import *
old, new = sys.argv[2:4]; w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups()); dp = int(re.search(r'(\d+)', sh('wm density')).group(1)) / 160
def install(p, *f): r = subprocess.run(['adb', 'install', *f, p], capture_output=True, text=True); return (r.stdout + r.stderr).strip()
def go(n):
    p = find(n, quiet=True)
    if not p or p[1] > h * .93: p = scroll_to(n)
    p and sh(f'input tap {p[0]} {p[1]}'); time.sleep(2)
def up(n=7): [sh(f'input swipe {w//2} {h*45//100} {w//2} {h*88//100} 180') for _ in range(n)]; time.sleep(1.5)
def value(n):
    x = tree(); p = find(n, x, quiet=True); t = re.findall(r'<node [^>]*text="([^"]+)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)
    return next((a for a, l, o, r, b in t if p and abs((int(o) + int(b)) / 2 - p[1]) < 14 * dp and a != n and int(l) > w * .6), None)
def vals(): up(); r = []; [(scroll_to(n), r.append(value(n))) for n in ('Blur', 'Glass clarity', 'Refraction')]; return r
def fresh(): sh(f'pm uninstall {PKG}'); print('装旧版', install(old)); start(); tap('Settings'); time.sleep(2)
fresh(); go('Glass'); go('Liquid glass'); scroll_to('Refraction'); p = find('Refraction'); sh(f'input swipe {w//2} {p[1] + int(34*dp)} {int(w*.8)} {p[1] + int(34*dp)} 600'); time.sleep(2); a = vals(); shot('1_old'); print('旧版', a); back(); shot('1_old_calc')
print(install(new, '-r')); start(); shot('2_new_calc'); tap('Settings'); time.sleep(2); b = vals(); ok('iOS 用户的数值不变', a == b, (a, b)); up(); ok('还是 iOS', 'Reflection' not in texts() and 'iOS' in texts() and 'Use the iOS glass settings' not in texts()); shot('2_new'); go('miuix'); c = vals(); ok('切到 miuix 用自己的数值', c == ['5', '60%', '70%'], c); up(); go('iOS'); ok('切回来还是原来的', vals() == a)
fresh(); go('Glass'); back(); print(install(new, '-r')); start(); tap('Settings'); time.sleep(2); ok('没开过的还是关着', 'miuix' not in texts()); go('Liquid glass'); check('打开就是 miuix', ['miuix', 'Use the iOS glass settings']); shot('3_mx')
finish('更新后的玻璃种类')
