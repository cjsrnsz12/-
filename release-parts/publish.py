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
apk=Path(os.environ['RUNNER_TEMP'])/'Nyacro-1.2.64.apk'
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
assert "name='kr.abyss.helper' versionCode='85' versionName='1.2.64'" in info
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
    target=ROOT/'maintenance/christmas2026'/name
    target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(content)
assert command('git','hash-object','AbyssHelper-latest.apk')==config['artifact']['sha']
command('git','add','AbyssHelper-latest.apk','branding/nyacro_icon.png','maintenance/christmas2026')
command('git','commit','-m','Release Android v1.2.64: one-day Christmas 2026 theme APK')
command('git','push','origin','HEAD:main')
artifact_commit=command('git','rev-parse','HEAD')
remote=command('git','ls-remote','origin','refs/heads/main').split()[0]
assert remote==artifact_commit

# Publish update metadata only after the verified APK is registered.
latest['apkUrl']=f'https://raw.githubusercontent.com/cjsrnsz12/-/{artifact_commit}/AbyssHelper-latest.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
(ROOT/'AGENTS.md').write_text("""# 현재 릴리스: 1.2.64 12월 25일 크리스마스 테마

versionCode85 / versionName1.2.64. 한국 시간 2026년 12월 25일 하루만 ChristmasClock 색상과 ChristmasDecor 눈송이 인사말을 적용합니다. UiConfig 생성 시 밝은/어두운 색상을 임시로 반환하며 사용자 설정을 저장하거나 덮어쓰지 않습니다. Activity가 화면에 보이는 동안만1초 날짜 확인을 실행하고 날짜가 바뀌면 현재 스크롤을 보존해 화면을 다시 그립니다. onPause에서 타이머를 제거하고 onResume에서 재개합니다. 26일 원래 디자인으로 돌아오며 다른 연도에는 작동하지 않습니다.

maintenance/christmas2026에 신규 Java와 연결 patch·시간 경계 검사 소스를 보관합니다. 직전219개 클래스 중216개는 동일하며 MainActivity/UiConfig/ReleaseInfo3개 시각·버전 클래스만 변경하고 Christmas3개 클래스를 추가했습니다. 기존 게임 엔진·오류 전송·서버는 동일합니다. KST 시작·종료·연도 및 밝은/어두운 원래 색상 복원 검사, DEX 재분해 비교, 기존 서명 인증서,16KB 정렬,ZIP·패키지 검사를 통과했습니다. 실제 Android 기기 화면·터치는 미검증입니다.

"""+old_agents)
(ROOT/'README.md').write_text("""## 1.2.64 12월 25일 크리스마스 테마

한국 시간 2026년 12월 25일 하루만 크리스마스 색상과 눈송이 인사말이 표시됩니다. 밝은·어두운 테마를 지원하며 26일에는 원래 선택한 디자인으로 자동 복원됩니다. 앱을 켜 둔 상태에서도 날짜 전환을 적용합니다.

"""+old_readme)
command('git','add','latest.json','AGENTS.md','README.md')
command('git','commit','-m','Publish v1.2.64 update metadata after APK verification')
command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.64','versionCode':85,'apk_blob':config['artifact']['sha'],
                  'apk_bytes':len(data),'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD')}))
