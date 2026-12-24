"""拍 README 用的截图，英文中文各一套。之后用 preview.py 拼起来。"""
from ui import *
sh('settings put global sysui_demo_allowed 1')
def bar(): [sh('am broadcast -a com.android.systemui.demo -e command ' + c) for c in ('enter', 'clock -e hhmm 0930', 'notifications -e visible false', 'network -e wifi show -e level 4 -e fully true', 'network -e mobile show -e level 4 -e datatype none', 'battery -e level 100 -e plugged false')]
def go(n):
    if not find(n, quiet=True): scroll_to(n)
    tap(n); time.sleep(2)
w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups())
def up(): [sh(f'input swipe {w//2} {h*45//100} {w//2} {h*85//100} 200') for _ in range(6)]; time.sleep(1.5)
E = {k: k for k in 'Settings Glass Wallpaper Ocean Violet Mint Apply Dark Light Convert Calculate Currency Flat Back'.split()} | {'lang': 'English', 'Spots': 'Spots', 'Liquid': 'Liquid glass', 'clear': 'Clear all', '/': 'Fraction', '>': 'Move right', '+': 'Plus', '*': 'Multiply', 'R': 'Square root', '2^': 'Square', '=': 'Equals'}
Z = dict(zip('Spots Liquid Settings Glass Wallpaper Ocean Violet Mint Apply Dark Light Convert Calculate Currency Flat Back lang clear / > + * R 2^ ='.split(), '光斑 液态玻璃 设置 玻璃 壁纸 海蓝 紫霞 薄荷 确认 深色 浅色 换算 计算 汇率 扁平 返回 中文 全部清除 分数 右移 加 乘 平方根 平方 等于'.split())) | {'>': '光标右移'}
for name, T in (('zh', Z), ('en', E)):
    sh('cmd uimode night no'); sh(f'pm clear {PKG}'); start(); bar(); tap('Settings'); time.sleep(2); scroll_to(T['lang']); tap(T['lang']); time.sleep(2); back(); bar()
    def calc():
        x = tree()
        for k in 'clear 1 / 2 > + R 8 > * 3 2^ ='.split(): tap(T.get(k, k), x)
        time.sleep(1.5)
    calc(); shot(f'{name}_1_flat')
    go(T['Settings']); go(T['Glass']); back(); time.sleep(1.5); calc(); sh(f'input swipe {w//2} {h*7//10} {w//2} {h*4//10} 250'); time.sleep(2); shot(f'{name}_2_glass'); sh(f'input swipe {w//2} {h*45//100} {w//2} {h*75//100} 300'); time.sleep(2)
    go(T['Settings']); go(T['Flat']); go(T['Wallpaper']); shot(f'{name}_3_walls'); go(T['Ocean']); go(T['Apply']); back(); back(); go(T['Convert']); shot(f'{name}_4_convert'); go(T['Currency']); time.sleep(8); x = tree(); [tap(k, x, True) for k in '1 0 0'.split()]; time.sleep(1.5); shot(f'{name}_5_money'); back(); back()
    go(T['Settings']); go(T['Glass']); go(T['Wallpaper']); go(T['Violet']); go(T['Apply']); back(); go(T['Dark']); back(); time.sleep(2); calc(); shot(f'{name}_6_dark')
    go(T['Settings']); go(T['Light']); up(); go(T['Wallpaper']); go(T['Spots']); go(T['Apply']); back(); up(); go(T['Liquid']); back(); time.sleep(2); calc(); shot(f'{name}_7_liquid'); go(T['Settings']); go(T['Dark']); back(); time.sleep(3); shot(f'{name}_8_liquid_dark')
sh('am broadcast -a com.android.systemui.demo -e command exit'); finish('README 截图')
