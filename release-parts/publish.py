"""Register a reviewed, signed APK; publish metadata only after download verification."""
from pathlib import Path
import hashlib,json,os,re,subprocess,zipfile,shutil
ROOT=Path.cwd();stage=ROOT/'release-parts';cfg=json.loads((stage/'artifact.json').read_text());latest=json.loads((stage/'latest-next.json').read_text())
sources={str(p.relative_to(stage/'source')):p.read_bytes() for p in (stage/'source').rglob('*') if p.is_file()}
intro='''# 현재 릴리스: 1.2.72 다운로드 센터 연결

versionCode93 / versionName1.2.72. 업데이트 다운로드 버튼은 고정 HTTPS 냐크로 다운로드 센터로 이동합니다. 메타데이터의 APK URL은 배포 파일 정보로 유지하며 앱 버튼은 외부 URL로 바뀌지 않습니다. 브라우저 선택·실패 안내·주소 복사·재시도와 실행 중 알림 보류를 유지합니다. 실제 설치 버전 비교·게임·제스처·오류 자료·BGM·권한은 변경하지 않았습니다.

Java 실제 helper 대역 검사, 최종 DEX249개 클래스 재분해 비교에서 MainActivity/ReleaseInfo/UpdateLinks3개만 변경됨을 확인했습니다. 기존 서명·16KB ZIP 정렬·패키지·버전·ZIP 내용을 검증했습니다. S26 실기기 브라우저·설치는 미검증입니다. 기존 앱의 버튼 연결을 받으려면 이 버전을 한번 직접 다운로드해 업데이트하세요.

'''
def command(*args):return subprocess.check_output(args,text=True).strip()
def blob(b):return hashlib.sha1(b'blob '+str(len(b)).encode()+b'\0'+b).hexdigest()
parts=[]
for part in cfg['parts']:
 b=(ROOT/part['path']).read_bytes();assert len(b)==part['size'] and blob(b)==part['sha'];parts.append(b)
data=b''.join(parts);assert len(data)==cfg['artifact']['size'] and blob(data)==cfg['artifact']['sha'] and hashlib.sha256(data).hexdigest()==cfg['artifact']['sha256']
folder=Path(os.environ['RUNNER_TEMP'])/'nyacro-center';folder.mkdir();apk=folder/'Nyacro-1.2.72.apk';apk.write_bytes(data)
sdk=Path(os.environ.get('ANDROID_HOME',os.environ.get('ANDROID_SDK_ROOT','/usr/local/lib/android/sdk')));options=[p for p in (sdk/'build-tools').iterdir() if all((p/n).exists() for n in ['apksigner','aapt','zipalign'])];tools=next((p for p in options if p.name=='35.0.0'),sorted(options,reverse=True)[0])
def cert(path):return re.search(r'certificate SHA-256 digest: (\w+)',command(str(tools/'apksigner'),'verify','--print-certs',str(path))).group(1)
assert cert(apk)==cert(ROOT/'AbyssHelper-latest.apk')==cfg['artifact']['certificate']
subprocess.run([str(tools/'zipalign'),'-c','-P','16','4',str(apk)],check=True)
assert "name='kr.abyss.helper' versionCode='93' versionName='1.2.72'" in command(str(tools/'aapt'),'dump','badging',str(apk))
with zipfile.ZipFile(ROOT/'AbyssHelper-latest.apk') as old,zipfile.ZipFile(apk) as new:
 assert new.testzip() is None and set(old.namelist())==set(new.namelist())
 assert {n for n in old.namelist() if not n.startswith('META-INF/') and old.read(n)!=new.read(n)}=={'AndroidManifest.xml','classes3.dex'}
command('git','fetch','origin','main');assert command('git','rev-parse','FETCH_HEAD')==cfg['base_main'],'Concurrent release: recheck main'
command('git','checkout','-B','main','FETCH_HEAD');command('git','config','user.name','github-actions[bot]');command('git','config','user.email','41898282+github-actions[bot]@users.noreply.github.com')
shutil.copyfile(apk,ROOT/'AbyssHelper-latest.apk')
for name,content in sources.items():
 target=ROOT/'maintenance/update-download'/name;target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(content)
command('git','add','AbyssHelper-latest.apk','maintenance/update-download');command('git','commit','-m','Connect Android updater to download center v1.2.72');command('git','push','origin','HEAD:main');artifact_commit=command('git','rev-parse','HEAD')
notes=folder/'notes.md';notes.write_text('[안드로이드 매크로 업데이트]\n1.2.72\n\n- 업데이트 버튼 다운로드 센터 연결\n\n- 브라우저 선택·실패 안내·주소 복사 유지\n')
check=subprocess.run(['gh','release','view','v1.2.72','--repo','cjsrnsz12/-'],capture_output=True)
if check.returncode!=0:subprocess.run(['gh','release','create','v1.2.72',str(apk),'--repo','cjsrnsz12/-','--target',artifact_commit,'--title','냐크로 Android v1.2.72','--notes-file',str(notes),'--latest'],check=True)
verify=folder/'verified';verify.mkdir();subprocess.run(['gh','release','download','v1.2.72','--repo','cjsrnsz12/-','--pattern',apk.name,'--dir',str(verify)],check=True);assert hashlib.sha256((verify/apk.name).read_bytes()).hexdigest()==cfg['artifact']['sha256']
release=json.loads(command('gh','api','repos/cjsrnsz12/-/releases/tags/v1.2.72'));asset=next(a for a in release['assets'] if a['name']==apk.name);assert asset['size']==len(data) and asset['digest']=='sha256:'+cfg['artifact']['sha256']
latest['apkUrl']=asset['browser_download_url'];assert latest['apkUrl']=='https://github.com/cjsrnsz12/-/releases/download/v1.2.72/Nyacro-1.2.72.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
for name in ['AGENTS.md','README.md']:
 p=ROOT/name;p.write_text(intro+p.read_text())
command('git','add','latest.json','AGENTS.md','README.md');command('git','commit','-m','Publish verified v1.2.72 download metadata');command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.72','apk_bytes':len(data),'sha256':cfg['artifact']['sha256'],'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD'),'url':latest['apkUrl']}))
