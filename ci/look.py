"""把每种样式、深浅色和壁纸都拍下来，给过渡动画的样本用。用法：look.py 输出目录"""
from ui import *
sh(f'pm clear {PKG}'); sh('logcat -c -b crash'); sh('settings put global sysui_demo_allowed 1; cmd uimode night no'); start(); w, h = 1080, 2400
D = 'am broadcast -a com.android.systemui.demo -e command '
sh(D + 'enter; ' + D + 'clock -e hhmm 1014; ' + D + 'notifications -e visible false; ' + D + 'battery -e level 100 -e plugged false; ' + D + 'network -e wifi show -e level 4 -e fully true')
keys('AC 1 2 8 * 4 + R 8 1 ='); time.sleep(1); sh(f'cmd locale set-app-locales {PKG} --user 0 --locales zh-Hans-CN'); time.sleep(4); start()
def go(n):
    for _ in range(4):
        if find(n, quiet=True): break
        time.sleep(1)
    else: scroll_to(n)
    tap(n); time.sleep(1.5)
def three(tag):
    """计算、换算、设置三页，各拍浅色和深色"""
    for page in ('calc', 'conv', 'set'):
        if page == 'conv': go('换算')
        if page == 'set': go('计算'); go('设置')
        for n, m in (('no', 'light'), ('yes', 'dark')): sh(f'cmd uimode night {n}'); time.sleep(3); shot(f'{tag}_{m}_{page}'); open(f'{OUT}/{tag}_{page}.xml', 'w').write(tree())
        sh('cmd uimode night no'); time.sleep(1.5)
    back(); time.sleep(1)
def wall(n): go('设置'); go('壁纸'); go(n); go('确认'); back(); time.sleep(1); back() if find('壁纸', quiet=True) else None; time.sleep(1)
def style(*n): go('设置'); [go(x) for x in n]; back(); time.sleep(1)
three('flat_none')
for z, e in (('光斑', 'spots'), ('海蓝', 'ocean'), ('日落', 'sunset')):
    wall(z); three(f'flat_{e}'); style('玻璃'); three(f'glass_{e}'); style('液态玻璃'); three(f'liquid_{e}'); style('液态玻璃', '扁平')
finish('样子')
