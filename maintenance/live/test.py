import os,subprocess
masks=['0'*1681,'1'*1681,''.join('1' if (i%41-24)**2+(i//41-20)**2<49 else '0' for i in range(1681))]
r=subprocess.check_output(['java','-cp',os.environ['RUNNER_TEMP'],'kr.abyss.helper.Check'],input='\n'.join(masks)+'\n',text=True).split()
assert r[:2]==['-1','-1'] and r[2] in ('5','6','7'),r
