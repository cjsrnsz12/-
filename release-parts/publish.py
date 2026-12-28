"""Register a reviewed, signed APK; publish metadata only after download verification."""
from pathlib import Path
import hashlib,json,os,re,subprocess,zipfile,shutil
ROOT=Path.cwd();stage=ROOT/'release-parts';cfg=json.loads((stage/'artifact.json').read_text());latest=json.loads((stage/'latest-next.json').read_text())
sources={str(p.relative_to(stage/'source')):p.read_bytes() for p in (stage/'source').rglob('*') if p.is_file()}
intro='# 1.2.73 화면 전환 종료 방어\n\n첨부 모바일 기록에는 클리어 터치 직후 Android reason=4 종료만 있으며 실제 예외 스택·화면은 없습니다. 이 기기 원인을 확정하거나 실기기 재현 성공을 주장하지 마세요.\n\nMacroService$4의 어비스·레이드 메인 스레드 결과 처리에는 finally로 캡처만 반환한 후 예외를 다시 던지는 경로가 있었습니다. RuntimeException에 한해 FrameSafety로 매크로를 중지하고 기존 로컬 오류 안내를 남긴 뒤 캡처 임대를 해제하고 busy를 풀어 앱 전체 종료를 방어합니다. Error 등 치명 오류의 원래 전파는 유지합니다. 정상 판단·세션/전경/영역·GestureGate 검사를 바꾸지 않습니다.\n\n터치의 Path/StrokeDescription/Builder 생성도 기존 RuntimeException 처리 안으로 넣었습니다. 실패하면 기존 stopError를 사용하고 상세 예외를 로컬에 기록합니다.\n\nCrashJournal은 실제 Java 예외의 클래스·메시지·스택/원인을 정제·최대12k자로 기록합니다. 최초 Activity 실행 및 실행 시작 시 설치하고 기존 Android uncaught handler를 그대로 호출합니다. 이 처리로 치명 오류를 숨기거나 계속 동작하지 않습니다. AtomicFile을 사용하고24시간 지난 자료를 정리합니다. Evidence.attach는 같은 실행 이후·오류 이전30초 이내 자료만 기존 오류 로그와 합치며 공개 전송은 매번 기존 사용자 동의를 따릅니다. 자동 업로드·권한 추가는 없습니다.\n\nJVM Android 대역 검사: 예외 시 정지·프레임 반환·busy 해제, 안내/정리 재실패, 기본 handler 한 번 위임, 예외 시간·실행 분리, 자격 정보 정제·크기 제한·오류 첨부. 기존 사진/로그/닉네임/다운로드 ZIP/실패 정리 검사를 통과했습니다. 최종 DEX252개 클래스 재분해 비교, 기존 인증서·16KB ZIP 정렬·패키지·버전·ZIP 내용 보존을 검증했습니다. 실제 Android 기기는 미검증입니다.\n\nintegration-1.2.73.patch는1.2.72 기준 연결/버전 변경입니다. Java helpers와 Evidence를 Android35/D8 min-api30으로 컴파일하고 MacroService/PublicErrors 컴파일용 stubs는 APK에 포함하지 않습니다. 기존 APK의 classes3.dex 및 manifest 버전만 교체하고 리소스·음원·권한·기타DEX는 보존합니다.\n\n\n'
def command(*args):return subprocess.check_output(args,text=True).strip()
def blob(b):return hashlib.sha1(b'blob '+str(len(b)).encode()+b'\0'+b).hexdigest()
parts=[]
for part in cfg['parts']:
 b=(ROOT/part['path']).read_bytes();assert len(b)==part['size'] and blob(b)==part['sha'];parts.append(b)
data=b''.join(parts);assert len(data)==cfg['artifact']['size'] and blob(data)==cfg['artifact']['sha'] and hashlib.sha256(data).hexdigest()==cfg['artifact']['sha256']
folder=Path(os.environ['RUNNER_TEMP'])/'nyacro-center';folder.mkdir();apk=folder/'Nyacro-1.2.73.apk';apk.write_bytes(data)
sdk=Path(os.environ.get('ANDROID_HOME',os.environ.get('ANDROID_SDK_ROOT','/usr/local/lib/android/sdk')));options=[p for p in (sdk/'build-tools').iterdir() if all((p/n).exists() for n in ['apksigner','aapt','zipalign'])];tools=next((p for p in options if p.name=='35.0.0'),sorted(options,reverse=True)[0])
def cert(path):return re.search(r'certificate SHA-256 digest: (\w+)',command(str(tools/'apksigner'),'verify','--print-certs',str(path))).group(1)
assert cert(apk)==cert(ROOT/'AbyssHelper-latest.apk')==cfg['artifact']['certificate']
subprocess.run([str(tools/'zipalign'),'-c','-P','16','4',str(apk)],check=True)
assert "name='kr.abyss.helper' versionCode='94' versionName='1.2.73'" in command(str(tools/'aapt'),'dump','badging',str(apk))
with zipfile.ZipFile(ROOT/'AbyssHelper-latest.apk') as old,zipfile.ZipFile(apk) as new:
 assert new.testzip() is None and set(old.namelist())==set(new.namelist())
 assert {n for n in old.namelist() if not n.startswith('META-INF/') and old.read(n)!=new.read(n)}=={'AndroidManifest.xml','classes3.dex'}
command('git','fetch','origin','main');assert command('git','rev-parse','FETCH_HEAD')==cfg['base_main'],'Concurrent release: recheck main'
command('git','checkout','-B','main','FETCH_HEAD');command('git','config','user.name','github-actions[bot]');command('git','config','user.email','41898282+github-actions[bot]@users.noreply.github.com')
shutil.copyfile(apk,ROOT/'AbyssHelper-latest.apk')
for name,content in sources.items():
 target=ROOT/'maintenance'/name;target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(content)
command('git','add','AbyssHelper-latest.apk','maintenance/frame-safety','maintenance/public-errors');command('git','commit','-m','Protect frame callbacks and attach exception detail v1.2.73');command('git','push','origin','HEAD:main');artifact_commit=command('git','rev-parse','HEAD')
notes=folder/'notes.md';notes.write_text('[안드로이드 매크로 업데이트]\n1.2.73\n\n- 클리어·화면 전환 예외 종료 방어\n\n- 터치 생성 오류 처리 보강\n\n- 상세 예외 기록 첨부\n')
check=subprocess.run(['gh','release','view','v1.2.73','--repo','cjsrnsz12/-'],capture_output=True)
if check.returncode!=0:subprocess.run(['gh','release','create','v1.2.73',str(apk),'--repo','cjsrnsz12/-','--target',artifact_commit,'--title','냐크로 Android v1.2.73','--notes-file',str(notes),'--latest'],check=True)
verify=folder/'verified';verify.mkdir();subprocess.run(['gh','release','download','v1.2.73','--repo','cjsrnsz12/-','--pattern',apk.name,'--dir',str(verify)],check=True);assert hashlib.sha256((verify/apk.name).read_bytes()).hexdigest()==cfg['artifact']['sha256']
release=json.loads(command('gh','api','repos/cjsrnsz12/-/releases/tags/v1.2.73'));asset=next(a for a in release['assets'] if a['name']==apk.name);assert asset['size']==len(data) and asset['digest']=='sha256:'+cfg['artifact']['sha256']
latest['apkUrl']=asset['browser_download_url'];assert latest['apkUrl']=='https://github.com/cjsrnsz12/-/releases/download/v1.2.73/Nyacro-1.2.73.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
for name in ['AGENTS.md','README.md']:
 p=ROOT/name;p.write_text(intro+p.read_text())
command('git','add','latest.json','AGENTS.md','README.md');command('git','commit','-m','Publish verified v1.2.73 download metadata');command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.73','apk_bytes':len(data),'sha256':cfg['artifact']['sha256'],'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD'),'url':latest['apkUrl']}))
