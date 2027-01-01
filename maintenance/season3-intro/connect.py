"""Connect the reviewed helper to v1.2.80. Compile-only stubs must not enter DEX."""
from pathlib import Path
import json,re,sys

d=Path(sys.argv[1])/'smali/kr/abyss/helper'
p=d/'MainActivity.smali';s=p.read_text()
start=s.index('    const-string v2, "\\ub09c\\uc774\\ub3c4 \\u00b7 \\uc5b4\\ub824\\uc6c0"')
end=s.index('    goto/16 :goto_6',start)
s=s[:start]+'''    invoke-static {v0, v1}, Lkr/abyss/helper/Season3Entry;->addRow(Lkr/abyss/helper/MainActivity;Landroid/widget/LinearLayout;)V

'''+s[end:]
assert s.count('Season3Entry;->addRow')==1
s=s.replace('1.2.80','1.2.81');p.write_text(s)
p=d/'MacroService.smali';s=p.read_text()
start=s.index('    const-string v2, "hard2"',s.index('.method beginRun()V'))
end=s.index('    iput-boolean v2, p0, Lkr/abyss/helper/MacroService;->hard2:Z',start)
s=s[:start]+'''    iget-object v2, p0, Lkr/abyss/helper/MacroService;->destination:Ljava/lang/String;
    invoke-static {v0, v2}, Lkr/abyss/helper/Season3Entry;->activeFlag(Landroid/content/SharedPreferences;Ljava/lang/String;)Z
    move-result v2

'''+s[end:]
start=s.index('    if-eqz v1, :cond_4',s.index('.method beginRun()V'))
end=s.index('    iget-object v3, p0, Lkr/abyss/helper/MacroService;->engine:',start)
s=s[:start]+'''    invoke-static {v0, v1}, Lkr/abyss/helper/Season3Entry;->label(Ljava/lang/String;Z)Ljava/lang/String;
    move-result-object v1

'''+s[end:];p.write_text(s)
p=d/'AbyssDifficultyVision.smali';s=p.read_text()
pat=r'\.method private static readSeason3\([^\n]+\n.*?\.end method'
s,n=re.subn(pat,'''.method private static readSeason3(Lkr/abyss/helper/Vision;Lkr/abyss/helper/Engine$Facts;)V
    .locals 0
    invoke-static {p0, p1}, Lkr/abyss/helper/Season3Entry;->read(Lkr/abyss/helper/Vision;Lkr/abyss/helper/Engine$Facts;)V
    return-void
.end method''',s,flags=re.S)
assert n==1;p.write_text(s)
p=d/'ReleaseInfo.smali';s=p.read_text();assert s.count('0x65')==2
s=s.replace('1.2.80','1.2.81').replace('0x65','0x66')
start=s.index('.method public static current()');end=s.index('.end method',start)
body=s[start:end]
for register,text in [('v0','시즌3 세 던전 입문·어려움 선택 및 선택 난이도 재입장 지원'),('v4','시즌3 어비스 입문 난이도 추가')]:
    body,n=re.subn(r'const-string '+register+r', "[^"]*"',lambda m:'const-string '+register+', '+json.dumps(text,ensure_ascii=True),body,count=1)
    assert n==1
s=s[:start]+body+s[end:];p.write_text(s)
