"""Register a reviewed, signed APK; publish metadata only after download verification."""
from pathlib import Path
import hashlib,json,os,re,subprocess,zipfile,shutil
ROOT=Path.cwd();stage=ROOT/'release-parts';cfg=json.loads((stage/'artifact.json').read_text());latest=json.loads((stage/'latest-next.json').read_text())
sources={str(p.relative_to(stage/'source')):p.read_bytes() for p in (stage/'source').rglob('*') if p.is_file()}
intro='# 1.2.75 자동 장면 저장\n\nAndroid 14 이상에서 자동 분석을 허용하면 직접 플레이 중 붉은 영역 증가나 화면 급변 전후 최대 3초를 저장합니다. 자동 기록 한도 300MB. 기존 녹화 보존. 모델 학습과 외부 전송은 없습니다.\n\n'
import struct
def raw(z,a,name):
 f=z.getinfo(name)
 pos=f.header_offset+30+sum(struct.unpack_from('<HH',a,f.header_offset+26))
 return a[pos:pos+f.compress_size]
import base64,zlib
def command(*args):return subprocess.check_output(args,text=True).strip()
a=Path('AbyssHelper-latest.apk').read_bytes()
delta=json.loads(zlib.decompress(base64.b64decode((stage/'patch.txt').read_bytes())))
z=zipfile.ZipFile('AbyssHelper-latest.apk')
data=b''.join(base64.b64decode(k) if isinstance(k,str) else raw(z,a,k[0]) for k in delta)
assert len(data)==cfg['artifact']['size'] and hashlib.sha256(data).hexdigest()==cfg['artifact']['sha256']
folder=Path(os.environ['RUNNER_TEMP'])/'nyacro-center';folder.mkdir();apk=folder/'Nyacro-1.2.75.apk';apk.write_bytes(data)
sdk=Path(os.environ.get('ANDROID_HOME',os.environ.get('ANDROID_SDK_ROOT','/usr/local/lib/android/sdk')));options=[p for p in (sdk/'build-tools').iterdir() if all((p/n).exists() for n in ['apksigner','aapt','zipalign'])];tools=next((p for p in options if p.name=='35.0.0'),sorted(options,reverse=True)[0])
def cert(path):return re.search(r'certificate SHA-256 digest: (\w+)',command(str(tools/'apksigner'),'verify','--print-certs',str(path))).group(1)
assert cert(apk)==cert(ROOT/'AbyssHelper-latest.apk')==cfg['artifact']['certificate']
subprocess.run([str(tools/'zipalign'),'-c','-P','16','4',str(apk)],check=True)
assert "name='kr.abyss.helper' versionCode='96' versionName='1.2.75'" in command(str(tools/'aapt'),'dump','badging',str(apk))
with zipfile.ZipFile(ROOT/'AbyssHelper-latest.apk') as old,zipfile.ZipFile(apk) as new:
 assert new.testzip() is None and set(old.namelist())==set(new.namelist())
 assert {n for n in old.namelist() if not n.startswith('META-INF/') and old.read(n)!=new.read(n)}=={'AndroidManifest.xml','classes3.dex'}
command('git','fetch','origin','main');assert command('git','rev-parse','FETCH_HEAD')==cfg['base_main'],'Concurrent release: recheck main'
command('git','checkout','-B','main','FETCH_HEAD');command('git','config','user.name','github-actions[bot]');command('git','config','user.email','41898282+github-actions[bot]@users.noreply.github.com')
shutil.copyfile(apk,ROOT/'AbyssHelper-latest.apk')
for name,content in sources.items():
 target=ROOT/'maintenance'/name;target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(content)
command('git','add','AbyssHelper-latest.apk','maintenance/learning');command('git','commit','-m','Add opt-in game window learning capture v1.2.75');command('git','push','origin','HEAD:main');artifact_commit=command('git','rev-parse','HEAD')
notes=folder/'notes.md';notes.write_text(latest['releaseNotes'])
check=subprocess.run(['gh','release','view','v1.2.75','--repo','cjsrnsz12/-'],capture_output=True)
if check.returncode!=0:subprocess.run(['gh','release','create','v1.2.75',str(apk),'--repo','cjsrnsz12/-','--target',artifact_commit,'--title','냐크로 Android v1.2.75','--notes-file',str(notes),'--latest'],check=True)
verify=folder/'verified';verify.mkdir();subprocess.run(['gh','release','download','v1.2.75','--repo','cjsrnsz12/-','--pattern',apk.name,'--dir',str(verify)],check=True);assert hashlib.sha256((verify/apk.name).read_bytes()).hexdigest()==cfg['artifact']['sha256']
release=json.loads(command('gh','api','repos/cjsrnsz12/-/releases/tags/v1.2.75'));asset=next(a for a in release['assets'] if a['name']==apk.name);assert asset['size']==len(data) and asset['digest']=='sha256:'+cfg['artifact']['sha256']
latest['apkUrl']=asset['browser_download_url'];assert latest['apkUrl']=='https://github.com/cjsrnsz12/-/releases/download/v1.2.75/Nyacro-1.2.75.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
for name in ['AGENTS.md','README.md']:
 p=ROOT/name;p.write_text(intro+p.read_text())
command('git','add','latest.json','AGENTS.md','README.md');command('git','commit','-m','Publish verified v1.2.75 download metadata');command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.75','apk_bytes':len(data),'sha256':cfg['artifact']['sha256'],'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD'),'url':latest['apkUrl']}))
