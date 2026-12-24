"""Transfer a locally signed APK without changing its bytes or signing key."""
from pathlib import Path
import hashlib,json,os,re,shutil,subprocess,zipfile

ROOT=Path.cwd()
config=json.loads((ROOT/'release-parts/artifact.json').read_text())
latest=json.loads((ROOT/'release-parts/latest-next.json').read_text())
art=(ROOT/'branding/nyacro_icon.png').read_bytes()
old_agents=(ROOT/'AGENTS.md').read_text()
old_readme=(ROOT/'README.md').read_text()
source_files={str(p.relative_to(ROOT/'release-parts/source')):p.read_bytes() for p in (ROOT/'release-parts/source').rglob('*') if p.is_file()}

def command(*args):
    return subprocess.check_output(args,text=True).strip()

def blob(data):
    return hashlib.sha1(b'blob '+str(len(data)).encode()+b'\0'+data).hexdigest()

segments=[]
for part in config['parts']:
    data=(ROOT/part['path']).read_bytes()
    assert len(data)==part['size'] and blob(data)==part['sha']
    segments.append(data)
data=b''.join(segments)
assert len(data)==config['artifact']['size'] and blob(data)==config['artifact']['sha']
assert hashlib.sha256(data).hexdigest()==config['artifact']['sha256']
assert blob(art)==config['icon_blob']
apk=Path(os.environ['RUNNER_TEMP'])/'Nyacro-1.2.63.apk'
apk.write_bytes(data)

sdk=Path(os.environ.get('ANDROID_HOME',os.environ.get('ANDROID_SDK_ROOT','/usr/local/lib/android/sdk')))
options=[p for p in (sdk/'build-tools').iterdir() if all((p/name).exists() for name in ('apksigner','aapt','zipalign'))]
assert options,'Android SDK build tools required'
tools=next((p for p in options if p.name=='35.0.0'),sorted(options,reverse=True)[0])

def certificate(path):
    output=command(str(tools/'apksigner'),'verify','--print-certs',str(path))
    return re.search(r'certificate SHA-256 digest: (\w+)',output).group(1)

assert certificate(apk)==certificate(ROOT/'AbyssHelper-latest.apk')==config['artifact']['certificate']
subprocess.run([str(tools/'zipalign'),'-c','-P','16','4',str(apk)],check=True)
info=command(str(tools/'aapt'),'dump','badging',str(apk))
assert "name='kr.abyss.helper' versionCode='84' versionName='1.2.63'" in info
with zipfile.ZipFile(ROOT/'AbyssHelper-latest.apk') as before,zipfile.ZipFile(apk) as after:
    assert after.testzip() is None and set(before.namelist())==set(after.namelist())
    allowed={'AndroidManifest.xml','classes3.dex'}
    changed={n for n in before.namelist() if not n.startswith('META-INF/') and before.read(n)!=after.read(n)}
    assert changed==allowed,changed

# Fail safely if another mobile release landed while this upload was prepared.
command('git','fetch','origin','main')
assert command('git','rev-parse','FETCH_HEAD')==config['base_main'],'Main changed; recheck before publishing'
command('git','checkout','-B','main','FETCH_HEAD')
command('git','config','user.name','github-actions[bot]')
command('git','config','user.email','41898282+github-actions[bot]@users.noreply.github.com')
shutil.copyfile(apk,ROOT/'AbyssHelper-latest.apk')
(ROOT/'branding').mkdir(exist_ok=True)
(ROOT/'branding/nyacro_icon.png').write_bytes(art)
for name,content in source_files.items():
    target=ROOT/'maintenance/public-errors'/name
    target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(content)
assert command('git','hash-object','AbyssHelper-latest.apk')==config['artifact']['sha']
command('git','add','AbyssHelper-latest.apk','branding/nyacro_icon.png','maintenance/public-errors')
command('git','commit','-m','Release Android v1.2.63: public error archive and consented nickname reports APK')
command('git','push','origin','HEAD:main')
artifact_commit=command('git','rev-parse','HEAD')
remote=command('git','ls-remote','origin','refs/heads/main').split()[0]
assert remote==artifact_commit

# Publish update metadata only after the verified APK is registered.
latest['apkUrl']=f'https://raw.githubusercontent.com/cjsrnsz12/-/{artifact_commit}/AbyssHelper-latest.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
(ROOT/'AGENTS.md').write_text("""# 현재 릴리스: 1.2.63 공개 오류 보관함과 닉네임

versionCode84 / versionName1.2.63. 설정의 ‘오류 보관함’은 관리자 인증 없이 공개 오류 목록과 상세를 보여 줍니다. 첫 오류 전송 때 별도 닉네임을 입력해 기기에 저장하고 매번 공개 동의를 확인합니다. 취소하면 전송하지 않습니다. 오류는 기존 MobileDiagnostics가 실제 오류를 저장하는 시점에 연결하며 중복은 2분간 합칩니다. 화면 사진·설정·플레이어 인증은 보내지 않습니다. 앱이 보이면 확인창, 서비스 오류 후 오버레이 권한이 있으면 확인창, 그렇지 않으면 알림과 다음 앱 실행에서 확인합니다. 기존 관리자 전용 기록은 공개하지 않으며 별도 nyacro-errors API를 사용합니다.

maintenance/public-errors에 신규 Java 원본과 검사 소스를 보관합니다. 현재 배포본 기준 MainActivity/MobileDiagnostics/ReleaseInfo3개만 수정하고 PublicErrors 클래스만 추가했습니다. 재분해 비교에서 다른198개 중195개 및 기존 게임 동작 코드는 동일하며 기존 서명 인증서·16KB 정렬·패키지·ZIP 검사를 통과했습니다. 실제 Java 닉네임/정제·공개 API 조회와 롤백 SQL 계약 검사를 통과했습니다. 물리 Android 기기의 화면·터치 검증은 하지 않았습니다.

"""+old_agents)
(ROOT/'README.md').write_text("""## 1.2.63 공개 오류 보관함

설정 → 오류 보관함에서 누구나 공개 오류 기록을 볼 수 있습니다. 첫 전송 때 닉네임을 입력하면 기기에 저장됩니다. 오류마다 공개할 내용과 전송 여부를 확인하며 취소하면 보내지 않습니다. 기존 관리자 전용 기록은 공개하지 않습니다. PC에서는 보낸 사람의 닉네임이 포함된 오류 ZIP도 내려받을 수 있습니다.

"""+old_readme)
command('git','add','latest.json','AGENTS.md','README.md')
command('git','commit','-m','Publish v1.2.63 update metadata after APK verification')
command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.63','versionCode':84,'apk_blob':config['artifact']['sha'],
                  'apk_bytes':len(data),'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD')}))
