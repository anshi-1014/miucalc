"""把换算页点一遍：核对数字，存下截图。"""
from ui import *
N = {'>': 'Next field', '~': 'Swap units', '-': 'Plus or minus', '.': 'Decimal point', 'AC': 'Clear all', 'DEL': 'Delete'}; Z = {'>': '下一项', '~': '对调单位', '-': '正负号', '.': '小数点', 'AC': '全部清除', 'DEL': '删除'}
def pad(s, m=N):
    x = tree()
    for k in s.split(): tap(m.get(k, k), x, True)
    time.sleep(.6)
def go(n): tap(n); time.sleep(1.2)
def scroll_to(n):
    w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size').splitlines()[-1]).groups())
    for _ in range(14):
        if f'text="{n}"' in tree(): return
        sh(f'input swipe {w//2} {h*8//10} {w//2} {h*5//10} 500'); time.sleep(.6)
sh(f'pm clear {PKG}'); sh('logcat -c -b crash'); start(); shot('00_calc'); keys('AC 1 2 + 3 ='); go('Convert'); shot('01_home')
check('首页 14 项', ['Length', 'Mass', 'Area', 'Time', 'Data', 'Volume', 'Speed', 'Temperature', 'Number bases', 'Discount', 'Tax', 'BMI', 'Date', 'Finance'])
go('Length'); check('长度默认', ['1', '0.3937007874']); pad('2 5'); check('25 cm', '9.842519685'); pad('~'); check('25 in', '63.5'); shot('02_length'); go('Inch'); shot('03_units'); go('Foot'); check('25 ft', '762')
pad('AC'); check('清除', '0'); pad('5 .  5 DEL'); check('删除', '5.'); go('152.4'); pad('1 0 0'); check('反过来输入', '3.280839895'); back()
for t, k, w in [('Mass', '7 0', '154.3235835'), ('Area', '1 0 0', '1076.391042'), ('Time', '1 . 5', '90'), ('Data', '5', '5000'), ('Volume', '2', '2000'), ('Speed', '1 0 0', '62.13711922')]:
    go(t); pad(k); check(t, w); back()
go('Temperature'); pad('4 0 -'); check('−40', ['−40']); shot('04_temp'); pad('9 9 9'); shot('05_zero'); check('绝对零度', "Can't go below absolute zero (−273.15 °C)"); back()
go('Number bases'); pad('2 5 5'); check('进制', ['FF', '377', '1111 1111']); go('HEX'); pad('A B C D E F'); check('十六进制', '11259375'); shot('06_radix'); back()
go('Discount'); pad('5 9 . 9 > 2 0'); check('折扣', ['47.92', '11.98']); shot('07_discount'); back()
go('Tax'); check('默认 8%', '8'); pad('1 0 0'); check('税', ['108.00', '8.00']); shot('08_tax'); go('Tax included'); pad('1 0 8'); check('已含税', '100.00'); pad('> 6'); check('改税率', '101.89'); back()
go('BMI'); pad('1 7 0 > 6 5'); check('BMI', ['22.5', 'Normal']); shot('09_bmi'); back()
go('Finance'); pad('1 0 0 0 0 > 5 0 0 > 3 . 5 > 1 0'); check('存款', ['85899.70', '15899.70'][:2 if len(sys.argv) < 3 else 1]); shot('10_savings'); go('Loan'); pad('5 0 0 0 0 0 > 4 > 3 0'); check('贷款', ['2387.08', '359347.53'][:2 if len(sys.argv) < 3 else 1]); shot('11_loan'); back()
go('Date'); check('日期', '0 days'); shot('12_date'); go('End date'); shot('13_picker'); w, h = map(int, re.search(r'(\d+)x(\d+)', sh('wm size')).groups()); p = find('OK'); y0 = p[1] - h * 14 // 100
sh(f'input swipe {w*5//6} {y0} {w*5//6} {y0-h*6//100} 400'); time.sleep(2); shot('14_picked'); tap('OK'); time.sleep(1.5); shot('15_between'); go('Add or subtract'); pad('1 0 0'); shot('16_add'); back()
back(); check('返回到计算器', ['12+3 = 15']); go('Convert')
sh(f'am force-stop {PKG}'); start(); go('Convert'); go('Tax'); check('税率有记住', '6'); shot('17_kept'); back()
if len(sys.argv) < 3:
    tap('Settings'); time.sleep(1); scroll_to('华文'); tap('华文'); time.sleep(1); back(); shot('20_home_zh'); sh('cmd uimode night yes'); time.sleep(2); shot('21_home_dark')
    for i, (t, k) in enumerate([('长度', '2 5'), ('温度', '3 7'), ('进制', '2 5 5'), ('折扣', '1 0 0 > 1 2'), ('税', '1 0 0'), ('BMI', '1 6 0 > 6 1 . 5'), ('理财', '1 0 0 0 0 > 5 0 0'), ('日期', '')]):
        go(t)
        if t == '日期': go('相差几天')
        if t == '理财': go('存款')
        pad(k, Z); shot(f'22_zh_{i}')
        if t == '折扣': check('8.8 折', '8.8 折')
        if t == '长度': go('厘米'); shot('22_zh_units'); back()
        if t == '日期': go('结束日期'); shot('22_zh_picker'); back(); go('加减天数'); pad('1 0 0 -', Z); shot('22_zh_minus')
        back()
    sh('cmd uimode night no'); back(); shot('23_calc_zh')
    sh('wm size 720x1280'); sh('wm density 320'); time.sleep(4); start(); shot('30_small_calc'); go('换算'); shot('31_small_home')
    for i, t in enumerate(['长度', '进制', '税', '理财']):
        go(t)
        if t == '理财': go('存款'); check('小屏看得到结果', '到期总额')
        shot(f'32_small_{i}'); back()
    sh('settings put system font_scale 1.3'); time.sleep(3); shot('33_big_font'); go('理财'); shot('34_big_finance'); back(); go('长度'); shot('35_big_length'); back(); back(); shot('36_big_calc')
    sh('settings put system font_scale 1.0'); sh('wm size reset'); sh('wm density reset'); time.sleep(3)
finish('换算测试')
