"""图标和系统取色：换图标、回桌面、再打开、1014 隐藏图标、主题色跟着手机。"""
from ui import *
w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups()); api = int(sh('getprop ro.build.version.sdk'))
def go(n):
    p = find(n, quiet=True) or scroll_to(n); sh(f'input tap {p[0]} {p[1]}'); time.sleep(1.5)
def entry(): return re.findall(r'miuicalc/?(?:io\.github\.anshi1014\.miuicalc)?\.((?:Main|Icon)\w+)', sh(f'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER {PKG}' if api > 25 else f'pm dump {PKG} | grep -A9 "enabledComponents"'))
def launch(): sh(f'monkey -p {PKG} -c android.intent.category.LAUNCHER 1'); time.sleep(4)
def home(): sh('input keyevent 3'); time.sleep(6)
print('一开始', entry(), sh(f'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER {PKG}')[:300]); start(); time.sleep(4); tap('Settings'); time.sleep(2); sh('cmd uimode night no')
scroll_to('Orange icon'); shot('1_row'); check('没触发彩蛋看不到隐藏款', ['Original icon', 'White icon', 'Orange icon']); ok('隐藏款没出现', '1014 icon' not in texts())
for n, e in (('White icon', 'IconWhite'), ('Orange icon', 'IconOrange')):
    go(n); shot('2_' + e); a = sh(f'pidof {PKG}').strip(); home(); x = entry(); ok('换成 ' + e, x and set(x) == {e}, x); sh(f'input swipe {w//2} {h*80//100} {w//2} {h*20//100} 250'); time.sleep(3); shot('3_home_' + e); sh('input keyevent 3'); time.sleep(1)
    ok('没有被关掉', sh(f'pidof {PKG}').strip() == a); launch(); shot('4_again_' + e); find('Original icon', quiet=True) or tap('Settings'); time.sleep(2); scroll_to('Orange icon')
go('Original icon'); home(); x = entry(); ok('换回原本', set(x) <= {'MainActivity'}, x); launch(); find('7', quiet=True) or back(); time.sleep(1)
k = tree(); [tap(c, k) for c in '1 0 1 4'.split()]; e = find('Equals', k); [(sh(f'input tap {e[0]} {e[1]}'), time.sleep(.25)) for _ in range(10)]; time.sleep(1); shot('5_egg'); time.sleep(12)
tap('Settings'); time.sleep(2); p = scroll_to('Original icon'); sh(f'input swipe {w*85//100} {p[1]-60} {w*8//100} {p[1]-60} 300'); time.sleep(1); sh(f'input swipe {w*85//100} {p[1]-60} {w*8//100} {p[1]-60} 300'); time.sleep(1.5); shot('6_hidden'); check('隐藏款出现了', '1014 icon'); go('1014 icon'); home(); x = entry(); ok('换成隐藏款', not x or set(x) == {'IconEgg'}, x); sh(f'input swipe {w//2} {h*80//100} {w//2} {h*20//100} 250'); time.sleep(3); shot('7_home_egg'); launch()
if api >= 31:
    def pal(c): v = '{"android.theme.customization.system_palette":"%s","android.theme.customization.color_source":"preset","android.theme.customization.accent_color":"%s"}' % (c, c); sh(f"settings put secure theme_customization_overlay_packages '{v}'"); time.sleep(6)
    sh(f'am force-stop {PKG}'); launch(); tap('Settings'); time.sleep(2); go('Match your phone'); shot('8_sys'); pal('00AA55'); shot('8_sys_green'); pal('CC2288'); shot('8_sys_pink'); sh('cmd uimode night yes'); time.sleep(5); shot('8_sys_dark'); back(); shot('9_calc_dark'); sh('cmd uimode night no')
else: ok('旧系统没有这个开关', not find('Match your phone', quiet=True))
finish('图标和系统取色')
