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
apk=Path(os.environ['RUNNER_TEMP'])/'Nyacro-1.2.67.apk'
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
manifest=command(str(tools/'aapt'),'dump','xmltree',str(apk),'AndroidManifest.xml')
assert 'kr.abyss.helper.ChristmasPlaybackService' in manifest
assert 'android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK' in manifest
assert 'android.permission.WAKE_LOCK' in manifest
assert 'foregroundServiceType(0x01010599)=(type 0x11)0x2' in manifest
assert "name='kr.abyss.helper' versionCode='88' versionName='1.2.67'" in info
with zipfile.ZipFile(ROOT/'AbyssHelper-latest.apk') as before,zipfile.ZipFile(apk) as after:
    assert after.testzip() is None and set(after.namelist())==set(before.namelist())
    assert after.getinfo('assets/christmas_bgm.mp3').compress_type==zipfile.ZIP_STORED
    allowed={'AndroidManifest.xml','classes3.dex','assets/christmas_bgm.mp3'}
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
command('git','commit','-m','Release Android v1.2.67: whole Christmas theme and uploaded background music APK')
command('git','push','origin','HEAD:main')
artifact_commit=command('git','rev-parse','HEAD')
remote=command('git','ls-remote','origin','refs/heads/main').split()[0]
assert remote==artifact_commit

# Publish update metadata only after the verified APK is registered.
latest['apkUrl']=f'https://raw.githubusercontent.com/cjsrnsz12/-/{artifact_commit}/AbyssHelper-latest.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
(ROOT/'AGENTS.md').write_text("""# 현재 릴리스: 1.2.67 앱 전체 크리스마스 테마와 첨부 BGM

versionCode88 / versionName1.2.67. 배경·설정 카드·버튼·탭의 크리스마스 색상을 강화하고 ChristmasCard의 금색 테두리와 카드 리본을 추가했습니다. 한국 시간2026년12월25일 한정이며 사용자 테마 설정을 쓰지 않고26일 자동 복원합니다.

사용자가 직접 첨부한 MP3만 사용해 All I Want for Christmas Is You BGM으로 교체했습니다. 외부에서 곡을 가져오거나 재현하지 않았습니다. 기존 녹음의 음량(-10dB)·짧은 시작/끝 페이드만 조절했고 원본 업로드는 변경하지 않았습니다. 다른 창/앱 전환과 홈 이동으로는 멈추지 않으며, 알림/앱의 음악 끄기·앱 종료(뒤로/최근앱 제거)·26일에는 정지합니다. 별도 non-exported ChristmasPlaybackService를 mediaPlayback foregroundServiceType으로 등록하고 정상 권한 FOREGROUND_SERVICE_MEDIA_PLAYBACK/WAKE_LOCK만 추가했습니다. 창 포커스와 음향 포커스를 구분하며 통화/일시중단 요청은 존중합니다.

patch_media_service.py는 기존 binary XML 노드와 리소스 ID를 보존하고 기존 string pool에 서비스/권한 문자열만 추가합니다. media service 형식2와 기존 specialUse 서비스가 유지되는 것을 aapt로 확인했습니다. 기존 서명·16KB 정렬·ZIP·패키지·MP3 STORED/해시·DEX helper 참조 검사를 통과했습니다. 게임·제스처·오류 보고 코드는 동일합니다. 실제 Android 기기 배경 재생/청음은 미검증입니다.

"""+old_agents)
(ROOT/'README.md').write_text("""## 1.2.67 앱 전체 크리스마스 테마와 BGM

배경·카드·버튼·설정까지 크리스마스 색상과 리본 장식을 적용했습니다. 사용자 첨부 음원으로 BGM을 교체했으며 다른 앱으로 전환해도 재생을 유지합니다. 알림이나 앱의 음악 끄기 버튼으로 멈출 수 있습니다. 한국 시간2026년12월26일에는 테마가 복원되고 음악도 정지합니다.

"""+old_readme)
command('git','add','latest.json','AGENTS.md','README.md')
command('git','commit','-m','Publish v1.2.67 update metadata after APK verification')
command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.67','versionCode':88,'apk_blob':config['artifact']['sha'],
                  'apk_bytes':len(data),'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD')}))
