"""先装上一版，留下记录和设置，再覆盖安装新版，看东西还在不在。用法：upgrade.py 输出目录 旧版.apk 新版.apk"""
from ui import *
old, new = sys.argv[2:4]
def info(): d = sh(f'dumpsys package {PKG}'); return {k: re.search(k + r'=(.+)', d).group(1).strip() for k in ('versionName', 'versionCode', 'firstInstallTime', 'lastUpdateTime')}
def install(p, *f): r = subprocess.run(['adb', 'install', *f, p], capture_output=True, text=True); return (r.stdout + r.stderr).strip()
def display(): return next((t for t in texts() if ' = ' in t), None)
sh(f'pm uninstall {PKG}'); print('装旧版', install(old)); a = info(); print(a); start()
keys('AC 2 5 6 *  4 ='); tap('Variables'); time.sleep(1); tap('Store'); time.sleep(1); back()
keys('AC 1 F 2 > + R 8 > * 3 2^ ='); d0 = display(); shot('1_old')
tap('Settings'); time.sleep(1); tap('Blue'); time.sleep(1); check('旧版版本号', 'Blue'); back(); shot('2_old_blue')
# 旧版放一张背景照片
adb('push', 'ci/bg.jpg', '/sdcard/Pictures/bg.jpg'); sh('am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/bg.jpg'); time.sleep(3); tap('Settings'); time.sleep(1); scroll_to('Choose image'); tap('Choose image'); time.sleep(6); x = tree()
m = [n for n in re.findall(r'<node [^>]*>', x) if re.search(r'content-desc="(Photo|Image|Media)[^"]*20', n)]; ok('旧版选到照片', bool(m))
if m: q = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]*)"', m[0]).group(1)))); sh(f'input tap {(q[0]+q[2])//2} {(q[1]+q[3])//2}'); time.sleep(5)
back(); time.sleep(1); shot('2_old_photo')
tap('Convert'); time.sleep(1); tap('Tax'); time.sleep(1.5); tap('Tax rate'); tap('6', last=True); time.sleep(1); check('旧版税率', '6'); back(); back()
sh('input keyevent 3'); time.sleep(2)
r = install(new, '-r'); print('覆盖安装', r); fails.extend([] if 'Success' in r else ['覆盖安装'])
b = info(); print(b); good = b['firstInstallTime'] == a['firstInstallTime'] and int(b['versionCode'].split()[0]) > int(a['versionCode'].split()[0]); ok('是更新，不是重装', good)
sh('logcat -c -b crash'); start(); d1 = display(); print('算式', d0, '→', d1); fails.extend([] if d0 and d0 == d1 else ['算式']); shot('3_new')
tap('History'); time.sleep(1); t = texts(); hist = '256×4' in t and '=1024' in t; print('OK  ' if hist else 'FAIL', '历史记录', [x for x in t if len(x) > 3][:8]); fails.extend([] if hist else ['历史记录']); shot('4_new_history'); back()
tap('Variables'); time.sleep(1); check('变量', '1024'); back()
tap('Settings'); time.sleep(1); shot('5_new_settings')
n = [x for x in re.findall(r'<node [^>]*>', tree()) if 'content-desc="Blue"' in x]; blue = bool(n) and re.search('(selected|checked)="true"', n[0]) is not None; print('OK  ' if blue else 'FAIL', '主题色还是蓝色'); fails.extend([] if blue else ['主题色']); back()
tap('Convert'); time.sleep(1.5); shot('6_new_convert'); tap('Tax'); time.sleep(1.5); check('改过的税率', '6'); shot('7_new_tax'); back(); back()
tap('Calculate'); time.sleep(1.5); tap('Settings'); time.sleep(1); check('照片还在用', 'My photo'); tap('Wallpaper'); time.sleep(2); check('照片搬进壁纸页', 'My photos  1/8'); shot('8_new_walls'); tap('Photo 1'); time.sleep(3); check('可以重新调整', ['Blur', '12', 'Dimming', '45%', 'Apply']); shot('9_new_preview'); tap('Cancel'); time.sleep(1); back(); tap('Glass'); time.sleep(2); back(); time.sleep(1); shot('10_new_glass')
finish('覆盖安装测试')
