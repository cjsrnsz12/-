"""Check references to app members in the decoded DEX, including stubs used by trial code."""
from pathlib import Path
import re,sys
root=Path(sys.argv[1])
classes={}
for f in root.rglob('*.smali'):
    body=f.read_text()
    key=re.search(r'^\.class .*?(L[^ ]+;)$',body,re.M)[1]
    decls=set(re.findall(r'^\.(?:field|method) (?:[^\n]*? )?([^ \n]+(?:\([^ \n]*\)\S+|:\S+))(?: = .*?)?$',body,re.M))
    classes[key]=(body,decls,re.search(r'^\.super (.*)$',body,re.M)[1])
refs=0
bad=set()
for cls,(body,decls,parent) in classes.items():
    for owner,member in re.findall(r'(Lkr/abyss/helper/[^; ]+;)->([^ \n,]+)',body):
        if owner not in classes:bad.add((owner,member));continue
        if '(' in member and not cls.startswith('Lkr/abyss/helper/Learn'):continue
        refs+=1
        c=owner
        while c in classes and member not in classes[c][1]:c=classes[c][2]
        if c not in classes and ('(' not in member or c=='Ljava/lang/Object;' and member.split('(')[0] not in ['getClass','toString','hashCode','equals','wait','notify','notifyAll']):bad.add((owner,member))
print(len(classes),'classes',refs,'references',len(bad),'unresolved',sorted(bad)[:6])
assert not bad
