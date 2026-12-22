"""玻璃样式和检查更新。"""
from ui import *
def go(n, last=False): tap(n, last=last); time.sleep(1.3)
basic = len(sys.argv) > 2
sh(f'pm clear {PKG}'); sh('logcat -c -b crash'); start(); w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups()); mid = h * 7 // 10
def why():
    """App 不见了的话，说清楚是闪退、没反应还是被系统收掉"""
    log = adb('logcat', '-d', '-b', 'all').decode(errors='replace').splitlines(); hit = [l for l in log if re.search(r'am_anr|am_crash|am_proc_died|am_kill|lowmemorykiller|Fatal signal|ANR in|FATAL EXCEPTION|OutOfMemory|F DEBUG', l)]
    print('   --- 系统记录'); [print('   ', l[:260]) for l in hit[-45:]]
def speed(name):
    """来回拖键盘，量每帧时间。模拟器没有显卡，只能拿来互相比较"""
    sh(f'dumpsys gfxinfo {PKG} reset'); sh('; '.join([f'input swipe {w//2} {mid} {w//2} {h*4//10} 300; input swipe {w//2} {h*45//100} {w//2} {h*75//100} 300'] * 3)); time.sleep(1); t = sh(f'dumpsys gfxinfo {PKG}'); g = {k: (re.search(k + r': (\S+)', t) or [0, '?'])[1] for k in ('Total frames rendered', '50th percentile', '90th percentile', '50th gpu percentile', '90th gpu percentile')}; print('   速度', name, g)
if not basic: sh('wm size 540x1200'); sh('wm density 210'); time.sleep(4); w, h = 540, 1200; mid = h * 7 // 10; start()
def calc(): keys('AC 1 F 2 > + R 8 > * 3 2^ =')
def up(): sh(f'input swipe {w//2} {mid} {w//2} {h*4//10} 250'); time.sleep(1.5)
calc(); shot('01_flat'); speed('扁平'); go('Settings'); shot('02_settings'); go('Light glass'); back(); shot('02_lite'); speed('轻玻璃'); go('Settings'); go('Glass'); back(); time.sleep(3); shot('03_glass'); speed('玻璃'); why(); up(); shot('04_glass_open')
sh(f'input motionevent DOWN {w//2} {mid}') if not basic else None
if not basic:
    for i in range(12): sh(f'input motionevent MOVE {w//2} {mid + i * h // 160}')
    shot('05_glass_drag'); sh(f'input motionevent UP {w//2} {mid + h // 14}'); time.sleep(1.5); sh('input keyevent 4') if find('sin', quiet=True) else None; time.sleep(1)
sh(f'am force-stop {PKG}'); start(); check('重开后还是对的', ['Equals']); shot('06_reopen')
go('Settings'); go('Dark'); back(); shot('07_dark'); up(); shot('08_dark_open'); sh('input keyevent 4'); time.sleep(1)
go('Settings'); go('Light'); go('Classic style'); back(); shot('09_classic'); go('Settings'); go('Dark'); back(); shot('10_classic_dark'); go('Settings'); go('Light'); go('Swipe up'); back()
go('Convert'); shot('11_convert'); go('Length'); shot('12_length'); back(); back(); go('History'); shot('13_history'); back()
print('== 检查更新'); go('Settings'); scroll_to('About Miucalc'); go('About Miucalc'); check('版本', 'Version 3.0.0-beta1'); check('自动检查', 'Check automatically'); shot('20_about'); go('Check for updates'); time.sleep(6); t = texts(); ok('手动检查', 'You have the latest version' in t or "Couldn't check. Check your connection and try again" in t, [x for x in t if 'version' in x or 'check' in x]); shot('21_checked')
sh('svc wifi disable'); sh('svc data disable'); time.sleep(3); go('Check for updates'); time.sleep(3); ok('没网时会说明', "Couldn't check. Check your connection and try again" in texts()); shot('22_offline'); sh('svc wifi enable'); sh('svc data enable'); time.sleep(8); back(); back()
if not basic:
    print(subprocess.run(['adb', 'install', '-r', '-d', 'apk/outdated.apk'], capture_output=True, text=True).stdout.strip()); sh(f'pm clear {PKG}'); start(); time.sleep(6); x = texts(); hint = next((t for t in x if t.startswith('Update available')), None); ok('打开就提示新版本', hint is not None, hint); shot('30_hint')
    if hint:
        keys('1 + 2'); ok('提示不挡计算', any(t.startswith('1+2') for t in texts())); go(hint); check('更新内容', ['Download', 'Skip this version']); shot('31_notes'); go('Download'); time.sleep(3); t = re.search(r'topResumedActivity=.*', sh('dumpsys activity activities')); ok('去下载会开浏览器', t and PKG not in t.group(0), t and t.group(0))
        start(); ok('没处理会再提示', find(hint, quiet=True) is not None); go('Skip this version'); ok('跳过就不见', find(hint, quiet=True) is None); sh(f'am force-stop {PKG}'); start(); time.sleep(3); ok('跳过后不再提示', find(hint, quiet=True) is None)
sh('wm size reset'); sh('wm density reset')
why(); finish('试用版测试')
