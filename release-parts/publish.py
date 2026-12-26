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
apk=Path(os.environ['RUNNER_TEMP'])/'Nyacro-1.2.70.apk'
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
assert "name='kr.abyss.helper' versionCode='91' versionName='1.2.70'" in info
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
    target=ROOT/'maintenance/public-errors'/name
    target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(content)
assert command('git','hash-object','AbyssHelper-latest.apk')==config['artifact']['sha']
command('git','add','AbyssHelper-latest.apk','branding/nyacro_icon.png','maintenance/public-errors')
command('git','commit','-m','Release Android v1.2.70: downloadable error ZIP APK')
command('git','push','origin','HEAD:main')
artifact_commit=command('git','rev-parse','HEAD')
remote=command('git','ls-remote','origin','refs/heads/main').split()[0]
assert remote==artifact_commit

# Publish update metadata only after the verified APK is registered.
latest['apkUrl']=f'https://raw.githubusercontent.com/cjsrnsz12/-/{artifact_commit}/AbyssHelper-latest.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
(ROOT/'AGENTS.md').write_text('# 현재 릴리스: 1.2.70 오류 파일 다운로드\n\nversionCode91 / versionName1.2.70. 사용자가 공유 대신 다운로드를 요청했습니다. PublicErrors 로컬 전송 확인창과 공개 오류 상세의 파일 다운로드 버튼은 ErrorZip으로 사진·촬영 시각·당시 로그·닉네임을 묶어 ErrorDownload로 Download/냐크로에 저장합니다. 로컬 자료는 공개 등록 없이 저장하며 사진 포함 선택을 따릅니다. 첫 로컬 저장은 기존 닉네임 검증/저장을 사용합니다. 고정 ZIP 항목 이름·32k 로그 정제·JPEG128KiB/960px 검사·Unicode 파일명 처리를 사용하며 설정/자격 정보는 넣지 않습니다.\n\nMediaStore.Downloads/외부 기본 볼륨에 IS_PENDING=1로 만들고 ZIP을 닫은 뒤0으로 갱신하며 실패 시 생성한 항목을 삭제합니다. 저장은 단일 worker이며 완료 위치·실패 안내를 보여 줍니다. 추가 권한·공유 Intent·FileProvider·다른 앱 실행은 없습니다. 사용자가 내려받은 ZIP을 ChatGPT에 직접 첨부합니다. 기존 공개 전송 동의·오류 기록·사진 수집·게임 동작은 유지합니다.\n\n실제 Java/JVM 대역 검사로 ZIP 사진/로그/닉네임·사진 제외·자격 정보 정제·Unicode 파일명·다운로드 pending/쓰기/완료·실패 정리와 기존 Evidence/공개 오류 검사를 통과했습니다. 기존 서명·16KB 정렬·패키지·ZIP·최종 DEX 재분해 비교에서244개 클래스 중 PublicErrors/버전 및 새 다운로드 helpers만 변경했고 증거 수집·게임·제스처·BGM·리소스는 동일합니다. Manifest는 버전만 바꿨습니다. 실제 Android 기기 MediaStore 저장·UI는 미검증입니다. maintenance/public-errors의 소스·검사·download-1.2.70.patch를 참조하세요.\n\n'+old_agents)
(ROOT/'README.md').write_text('## 1.2.70 오류 파일 다운로드\n\n오류 전송 확인창과 오류 상세에서 파일 다운로드를 누르면 사진·촬영 시각·진행 로그·닉네임이 담긴 ZIP을 다운로드/냐크로 폴더에 저장합니다. 로컬 오류는 공개 전송 없이 저장할 수 있고 사진 포함 여부를 선택할 수 있습니다. 저장한 ZIP을 ChatGPT에 직접 첨부하세요.\n\n'+old_readme)
command('git','add','latest.json','AGENTS.md','README.md')
command('git','commit','-m','Publish v1.2.70 update metadata after APK verification')
command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.70','versionCode':91,'apk_blob':config['artifact']['sha'],
                  'apk_bytes':len(data),'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD')}))
