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
apk=Path(os.environ['RUNNER_TEMP'])/'Nyacro-1.2.71.apk'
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
assert "name='kr.abyss.helper' versionCode='92' versionName='1.2.71'" in info
with zipfile.ZipFile(ROOT/'AbyssHelper-latest.apk') as before,zipfile.ZipFile(apk) as after:
    assert after.testzip() is None and set(after.namelist())==set(before.namelist())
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
    target=ROOT/'maintenance/update-download'/name
    target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(content)
assert command('git','hash-object','AbyssHelper-latest.apk')==config['artifact']['sha']
command('git','add','AbyssHelper-latest.apk','branding/nyacro_icon.png','maintenance/update-download')
command('git','commit','-m','Release Android v1.2.71: visible updater browser handoff APK')
command('git','push','origin','HEAD:main')
artifact_commit=command('git','rev-parse','HEAD')
remote=command('git','ls-remote','origin','refs/heads/main').split()[0]
assert remote==artifact_commit

# Publish update metadata only after the verified APK is registered.
latest['apkUrl']=f'https://raw.githubusercontent.com/cjsrnsz12/-/{artifact_commit}/AbyssHelper-latest.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
(ROOT/'AGENTS.md').write_text('# 현재 릴리스: 1.2.71 업데이트 버튼 반응 개선\n\nversionCode92 / versionName1.2.71. 사용자는 S26 울트라에서 업데이트 버튼 무반응을 보고했습니다. APK v69/v70 서명·공개 파일 무결성·16KB ZIP/ELF 정렬은 정상이며 실제 기기 증상을 재현하지 못했습니다. 기존 다운로드는 예외 안내 없이 ACTION_VIEW만 호출했고 UI Panel/Notice5곳에 오래된 versionCode76 상수가 남아 있었습니다.\n\nUpdateLinks는 명시적 BROWSABLE 브라우저 선택창을 열고 기존 상태 영역에 다운로드/설치 방법과 선택 가능한 주소를 표시합니다. 시작 실패는 안내창·링크 복사·재시도를 제공하고 UiMotion.button을 사용합니다. URL은 HTTPS/host/userinfo를 검증하며 누락·오염 주소는 공식 저장소의 최신 APK 주소로 대체합니다. 실제 PackageManager.getLongVersionCode를 사용해 UI 비교와 읽음 상태를 처리하고 다른 안내창으로 진입이 거절되면 안내합니다. 네트워크 Updater의 실제 버전 비교/타임아웃 및 실행 중 알림 보류는 유지합니다. 설치·보안 설정을 자동 변경하거나 새 설치 권한을 추가하지 않았습니다. 기존 앱에서 버튼이 동작하지 않으면 새 APK를 직접 받아 업데이트해야 합니다.\n\n실제 Java/JVM Android 대역 검사로 링크·선택창 Intent·핸들러 없음/실행 거절·런타임 버전/차기 버전/조회 실패를 통과했습니다. 최종 APK249개 클래스 중4개 연결/버전 클래스와 새 helper만 변경했고 게임·제스처·오류 사진/다운로드·BGM·리소스·권한은 동일합니다. 기존 서명·16KB 정렬·ZIP·버전·DEX 재분해 검사를 통과했습니다. 물리 S26 울트라 브라우저/설치 UI는 미검증이며 이 사용자 기기 원인을 확정하지 마세요. 소스·검사·연결 patch는 maintenance/update-download를 참조하세요.\n\n'+old_agents)
(ROOT/'README.md').write_text('## 1.2.71 업데이트 버튼 반응 개선\n\n업데이트 다운로드를 누르면 받을 브라우저를 선택하고 APK를 내려받아 열어 설치하도록 안내합니다. 링크가 열리지 않으면 주소 복사·재시도를 제공합니다. 업데이트 화면은 실제 설치 버전으로 비교합니다. 기존 버튼이 동작하지 않는 경우 이 버전 APK를 직접 받아 업데이트해 주세요.\n\n'+old_readme)
command('git','add','latest.json','AGENTS.md','README.md')
command('git','commit','-m','Publish v1.2.71 update metadata after APK verification')
command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.71','versionCode':92,'apk_blob':config['artifact']['sha'],
                  'apk_bytes':len(data),'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD')}))
