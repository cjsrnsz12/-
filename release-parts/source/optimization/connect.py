"""Apply only reviewed call-site and stale-capture changes to v1.2.77 smali."""
from pathlib import Path
import sys

d=Path(sys.argv[1])/'smali/kr/abyss/helper'
p=d/'MacroService$4$1.smali';s=p.read_text()
old='invoke-virtual {v0, p1, p2}, Landroid/graphics/Bitmap;->getPixel(II)I'
assert s.count(old)==1
s=s.replace(old,'invoke-static {v0, p1, p2}, Lkr/abyss/helper/GeometryRows;->color(Landroid/graphics/Bitmap;II)I')
p.write_text(s)
p=d/'MacroService$4.smali';s=p.read_text()
start=s.index('.method private synthetic lambda$onSuccess$3(')
at=s.index('    :try_start_0',start)
guard='''    # Discard obsolete captures before wrap/copy/geometry/OCR work.
    iget-object v3, v15, Lkr/abyss/helper/MacroService$4;->this$0:Lkr/abyss/helper/MacroService;
    move-object/from16 v5, p1
    invoke-static {v3, v14, v5}, Lkr/abyss/helper/CaptureFreshness;->keep(Lkr/abyss/helper/MacroService;ILandroid/hardware/HardwareBuffer;)Z
    move-result v4
    if-nez v4, :current_capture
    return-void
    :current_capture

'''
assert ':current_capture' not in s
s=s[:at]+guard+s[at:];p.write_text(s)
for name in ['MainActivity.smali','ReleaseInfo.smali']:
    p=d/name;s=p.read_text();assert '1.2.77' in s
    s=s.replace('1.2.77','1.2.78')
    if name=='ReleaseInfo.smali':
        assert s.count('0x62')==2;s=s.replace('0x62','0x63')
    p.write_text(s)
