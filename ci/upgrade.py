"""先装上一版，留下记录和设置，再覆盖安装新版，看东西还在不在。用法：upgrade.py 输出目录 旧版.apk 新版.apk"""
from ui import *
old, new = sys.argv[2:4]
def info(): d = sh(f'dumpsys package {PKG}'); return {k: re.search(k + r'=(.+)', d).group(1).strip() for k in ('versionName', 'versionCode', 'firstInstallTime', 'lastUpdateTime')}
def install(p, *f): r = subprocess.run(['adb', 'install', *f, p], capture_output=True, text=True); return (r.stdout + r.stderr).strip()
def display(): return next((t for t in texts() if ' = ' in t), None)
sh(f'pm uninstall {PKG}'); print('装旧版', install(old)); a = info(); print(a); start()
keys('AC 2 5 6 *  4 ='); tap('Variables'); time.sleep(1); tap('Store'); time.sleep(1); back()
keys('AC 1 F 2 > + R 8 > * 3 2^ ='); d0 = display(); shot('1_old')
tap('Settings'); time.sleep(1.5); scroll_to('Blue'); time.sleep(1); tap('Blue'); time.sleep(1); check('旧版选了蓝色', 'Blue'); back(); shot('2_old_blue')
# 旧版存一张照片当壁纸，隐藏一个换算
adb('push', 'ci/bg.jpg', '/sdcard/Pictures/bg.jpg'); sh('am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/bg.jpg'); time.sleep(3); tap('Settings'); time.sleep(1.5); tap('Wallpaper'); time.sleep(1.5); tap('Add photo'); time.sleep(6); x = tree()
m = [n for n in re.findall(r'<node [^>]*>', x) if re.search(r'content-desc="(Photo|Image|Media)[^"]*20', n)]; ok('旧版选到照片', bool(m))
if m: q = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', m[0]).group(1)))); sh(f'input tap {(q[0]+q[2])//2} {(q[1]+q[3])//2}'); time.sleep(5); tap('Apply'); time.sleep(3)
back(); time.sleep(1); scroll_to('Rearrange converters'); tap('Rearrange converters'); time.sleep(2); tap('BMI'); time.sleep(1); framed0 = 'Corner radius' in texts(); tap('Done'); time.sleep(1); shot('2_old_convert'); tap('Calculate'); time.sleep(1); shot('2_old_photo')
tap('Convert'); time.sleep(1); tap('Tax'); time.sleep(1.5); tap('Tax rate'); tap('6', last=True); time.sleep(1); check('旧版税率', '6'); back(); back()
# 桌面上放一个图标：更新后要还在，点了要能打开
w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups())
sh('input keyevent 3'); time.sleep(2); sh(f'input swipe {w//2} {h*80//100} {w//2} {h*20//100} 250'); time.sleep(3); p = find('Miucalc'); p and sh(f'input draganddrop {p[0]} {p[1]} {w//2} {h*45//100} 3000'); time.sleep(3)
sh('input keyevent 3'); time.sleep(3); ok('桌面放了图标', find('Miucalc', quiet=True)); shot('2_old_home')
r = install(new, '-r'); print('覆盖安装', r); fails.extend([] if 'Success' in r else ['覆盖安装'])
b = info(); print(b); good = b['firstInstallTime'] == a['firstInstallTime'] and int(b['versionCode'].split()[0]) > int(a['versionCode'].split()[0]); ok('是更新，不是重装', good)
time.sleep(4); sh('input keyevent 3'); time.sleep(3); shot('3_home'); p = find('Miucalc', quiet=True); ok('更新后桌面图标还在', p); sh('logcat -c -b crash'); p and sh(f'input tap {p[0]} {p[1]}'); time.sleep(4); ok('点桌面图标打得开', 'miuicalc' in sh('dumpsys activity activities | grep -i resumedactivity')); start(); d1 = display(); print('算式', d0, '→', d1); fails.extend([] if d0 and d0 == d1 else ['算式']); shot('3_new')
tap('History'); time.sleep(1); t = texts(); hist = '256×4' in t and '=1024' in t; print('OK  ' if hist else 'FAIL', '历史记录', [x for x in t if len(x) > 3][:8]); fails.extend([] if hist else ['历史记录']); shot('4_new_history'); back()
tap('Variables'); time.sleep(1); check('变量', '1024'); back()
tap('Settings'); time.sleep(1.5); shot('5_new_settings'); check('高级材质开着，照片还在用', ['Advanced textures', 'My photo'])
check('多了模糊度', 'Blur'); go = lambda n: (tap(n), time.sleep(1.5)); go('Glass'); check('玻璃样式', ['Blur', 'Glass clarity', 'Liquid glass']); shot('5_new_glass'); ok('液态玻璃默认关', 'Refraction' not in texts()); go('Liquid glass'); check('打开液态玻璃', 'Refraction'); shot('5_new_liquid'); go('Liquid glass'); go('Flat'); scroll_to('Blue'); n = [x for x in re.findall(r'<node [^>]*>', tree()) if 'content-desc="Blue"' in x]; blue = bool(n) and re.search('(selected|checked)="true"', n[0]) is not None; ok('主题色还是蓝色', blue); check('可以打开跟着壁纸', 'Match wallpaper'); shot('5_new_colour'); back(); time.sleep(1)
tap('Convert'); time.sleep(1.5); shot('6_new_convert'); ok('隐藏的还是隐藏', 'BMI' not in texts()); tap('Tax'); time.sleep(1.5); check('改过的税率', '6'); shot('7_new_tax'); back(); p = find('Mass'); sh(f'input swipe {p[0]} {p[1]} {p[0]} {p[1]} 1300'); time.sleep(2.5); x = tree(); f = [n for n in re.findall(r'<node [^>]*>', x) if re.search('(selected|checked)="true"', n)]; shot('6_new_frame'); ok('图标外框照旧', 'Icon frame' in texts(x) and ('Corner radius' in texts(x)) == framed0, f'原来{"有" if framed0 else "没有"}圆角选项'); tap('Done'); time.sleep(1); back(); time.sleep(1)
tap('Settings'); time.sleep(1.5); tap('Wallpaper'); time.sleep(2); check('照片还在', 'My photos  1/8'); shot('8_new_walls'); tap('Photo 1'); time.sleep(3); check('可以重新调整', ['Blur', 'Dimming', 'Apply']); shot('9_new_preview'); tap('Cancel'); time.sleep(1); back(); time.sleep(1); back(); time.sleep(1); tap('History'); time.sleep(1.5); shot('10_new_history')
finish('覆盖安装测试')
