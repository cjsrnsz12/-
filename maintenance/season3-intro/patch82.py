"""Version/embedded notes for the 1.2.81-based selected-outline fix.

Compile and copy only Season3Entry*.smali and Season3Selection.smali separately.
"""
from pathlib import Path
import json,re,sys

d=Path(sys.argv[1])/'smali/kr/abyss/helper'
p=d/'MainActivity.smali';s=p.read_text();assert '1.2.81' in s
p.write_text(s.replace('1.2.81','1.2.82'))
p=d/'ReleaseInfo.smali';s=p.read_text();assert s.count('0x66')==2
s=s.replace('1.2.81','1.2.82').replace('0x66','0x67')
start=s.index('.method public static current()');end=s.index('.end method',start);body=s[start:end]
for register,text in [('v0','보라색 입문 선택 테두리 인식 및 입장 진행 수정'),('v3','fix'),('v4','시즌3 입문 선택 확인 수정')]:
    body,n=re.subn(r'const-string '+register+r', "[^"]*"',lambda m:'const-string '+register+', '+json.dumps(text,ensure_ascii=True),body,count=1)
    assert n==1
p.write_text(s[:start]+body+s[end:])
