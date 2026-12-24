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
apk=Path(os.environ['RUNNER_TEMP'])/'Nyacro-1.2.66.apk'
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
assert "name='kr.abyss.helper' versionCode='87' versionName='1.2.66'" in info
with zipfile.ZipFile(ROOT/'AbyssHelper-latest.apk') as before,zipfile.ZipFile(apk) as after:
    assert after.testzip() is None and set(after.namelist())==set(before.namelist())|{'assets/christmas_bgm.mp3'}
    assert after.getinfo('assets/christmas_bgm.mp3').compress_type==zipfile.ZIP_STORED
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
command('git','commit','-m','Release Android v1.2.66: quiet Christmas music APK')
command('git','push','origin','HEAD:main')
artifact_commit=command('git','rev-parse','HEAD')
remote=command('git','ls-remote','origin','refs/heads/main').split()[0]
assert remote==artifact_commit

# Publish update metadata only after the verified APK is registered.
latest['apkUrl']=f'https://raw.githubusercontent.com/cjsrnsz12/-/{artifact_commit}/AbyssHelper-latest.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
(ROOT/'AGENTS.md').write_text("""# 현재 릴리스: 1.2.66 잔잔한 크리스마스 BGM

versionCode87 / versionName1.2.66. Sound 플러그인으로 생성한 새 연주곡을 기존 음원의 음량·페이드 조정만 거쳐 assets/christmas_bgm.mp3에 포함했습니다. 외부 보호 음원을 가져오거나 코드로 작곡하지 않았습니다. 음원은60초, 조용한 레벨(-16.8dBFS peak, 약-32.7dBFS mean), 양 끝 페이드입니다. 새 파일은 ZIP_STORED로 넣어 AssetManager.openFd가 읽도록 했습니다.

ChristmasMusic는 한국 시간2026년12월25일, Activity가 resumed·hasWindowFocus일 때만 재생합니다. 음악 켜기·끄기는 독립 로컬 환경설정에 저장하며 앱 이탈·종료·날짜 만료 시 MediaPlayer/오디오 포커스를 해제합니다. 다른 음악·통화 중에는 시작하지 않고 포커스 상실 시 멈춥니다. ChristmasDecor에 attach/detach/paint를 연결했습니다. 게임·날짜 조건·장식·오류 보고 코드는 동일하며 음악6개 클래스를 추가했습니다. 기존 서명·16KB 정렬·패키지·ZIP/음원 해시·DEX 재분해 검사를 통과했습니다. 실제 Android 기기 재생·청음은 미검증입니다.

"""+old_agents)
(ROOT/'README.md').write_text("""## 1.2.66 잔잔한 크리스마스 BGM

음악 켜기·끄기 버튼과 잔잔한 크리스마스 연주곡을 추가했습니다. 한국 시간2026년12월25일에 앱 화면을 보고 있을 때만 재생하며 앱을 벗어나거나26일이 되면 멈춥니다. 소리 선택은 기기에 저장됩니다. 다른 음악·통화가 재생 중일 때는 시작하지 않습니다.

"""+old_readme)
command('git','add','latest.json','AGENTS.md','README.md')
command('git','commit','-m','Publish v1.2.66 update metadata after APK verification')
command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.66','versionCode':87,'apk_blob':config['artifact']['sha'],
                  'apk_bytes':len(data),'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD')}))
