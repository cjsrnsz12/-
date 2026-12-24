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
apk=Path(os.environ['RUNNER_TEMP'])/'Nyacro-1.2.65.apk'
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
assert "name='kr.abyss.helper' versionCode='86' versionName='1.2.65'" in info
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
command('git','commit','-m','Release Android v1.2.65: Christmas ribbon and ornaments APK')
command('git','push','origin','HEAD:main')
artifact_commit=command('git','rev-parse','HEAD')
remote=command('git','ls-remote','origin','refs/heads/main').split()[0]
assert remote==artifact_commit

# Publish update metadata only after the verified APK is registered.
latest['apkUrl']=f'https://raw.githubusercontent.com/cjsrnsz12/-/{artifact_commit}/AbyssHelper-latest.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
(ROOT/'AGENTS.md').write_text("""# 현재 릴리스: 1.2.65 크리스마스 리본과 장식

versionCode86 / versionName1.2.65. 기존 2026년 12월 25일 하루 테마에 리본 매듭·전구 가랜드·트리·오너먼트·선물 상자를 추가했습니다. ChristmasOrnaments는 입력·네트워크·타이머가 없는 장식 전용 View이며 배너 아래 별도84dp 영역에 배치합니다. 종료일에는 배너와 함께 사라집니다. 한국 시간 조건과 사용자 테마 자동 복원은 동일합니다.

직전222개 클래스 중219개는 동일하며 MainActivity/ReleaseInfo 버전과 ChristmasDecor 합성3개만 수정하고 ChristmasOrnaments1개 클래스를 추가했습니다. 시간 조건·UiConfig·게임 동작·오류 보고는 동일합니다. 기존 인증서·16KB 정렬·ZIP·패키지·DEX 재분해 비교 검사를 통과했습니다. maintenance/christmas2026에 최신 장식 소스와 직전 버전 연결 patch를 보관합니다. 실제 Android 기기 표시는 미검증입니다.

"""+old_agents)
(ROOT/'README.md').write_text("""## 1.2.65 크리스마스 리본과 장식

리본과 매듭, 전구 가랜드, 트리·오너먼트·선물 상자를 추가했습니다. 장식은 별도 영역에 배치되며 한국 시간 2026년 12월 25일에만 표시되고 26일에는 기존 테마로 자동 복원됩니다.

"""+old_readme)
command('git','add','latest.json','AGENTS.md','README.md')
command('git','commit','-m','Publish v1.2.65 update metadata after APK verification')
command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.65','versionCode':86,'apk_blob':config['artifact']['sha'],
                  'apk_bytes':len(data),'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD')}))
