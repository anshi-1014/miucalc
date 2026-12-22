"""拼 README 用的预览图。用法：preview.py 输出.jpg 图1.png 图2.png …"""
import sys
from PIL import Image
out, *fs = sys.argv[1:]; W, H, G = 450, 1000, 28
im = Image.new('RGB', (G + len(fs) * (W + G), H + 2 * G), (237, 237, 237))
for i, f in enumerate(fs): im.paste(Image.open(f).convert('RGB').resize((W, H), Image.LANCZOS), (G + i * (W + G), G))
im.save(out, quality=88, optimize=True)
