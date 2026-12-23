"""sheet.py <dir> <out.jpg> [name part...]: contact sheet of the lab's pictures."""
import sys
from pathlib import Path
from PIL import Image
f = [p for p in sorted(Path(sys.argv[1], 'screenshots').glob('*.png')) if len(sys.argv) < 4 or any(k in p.name for k in sys.argv[3:])]
c = 1 if len(f) == 1 else 2 if len(f) <= 6 else 3; w = 1920 // c; h = w * 9 // 16; s = Image.new('RGB', (c * w, -(-len(f) // c) * h))
for i, p in enumerate(f): s.paste(Image.open(p).convert('RGB').resize((w, h), Image.LANCZOS), (i % c * w, i // c * h))
s.save(sys.argv[2], quality=88); print([p.stem for p in f])
