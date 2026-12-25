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
apk=Path(os.environ['RUNNER_TEMP'])/'Nyacro-1.2.69.apk'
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
assert "name='kr.abyss.helper' versionCode='90' versionName='1.2.69'" in info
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
command('git','commit','-m','Release Android v1.2.69: consented game photos and progress logs APK')
command('git','push','origin','HEAD:main')
artifact_commit=command('git','rev-parse','HEAD')
remote=command('git','ls-remote','origin','refs/heads/main').split()[0]
assert remote==artifact_commit

# Publish update metadata only after the verified APK is registered.
latest['apkUrl']=f'https://raw.githubusercontent.com/cjsrnsz12/-/{artifact_commit}/AbyssHelper-latest.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
(ROOT/'AGENTS.md').write_text('# 현재 릴리스: 1.2.69 오류 직전 게임 화면·진행 로그 첨부\n\nversionCode90 / versionName1.2.69. Evidence는 기존 자른/마스킹된 게임 분석 화면을3초 간격으로 압축하고 기존 전경·영역·세션·GestureGate 확인을 모두 통과한 프레임만 보관합니다. JPEG 최대960px·128KiB, 진행 로그28k자, 이전2개+현재 실행3개를 로컬 AtomicFile로 기록하며 저장 작업은 단일 병합 worker입니다. 오류 시점에 해당하는 실행의 로그·사진을 PublicErrors.queue에서 고정합니다. 다른 실행·미래·30초 이상 지난 사진은 제외합니다. 갑작스러운 종료의 마지막 저장 진행 중 자료는 누락될 수 있고 과거 누락 자료는 복구하지 못합니다. Android 종료 사유·status·description도 기록하되 이진 tombstone은 읽지 않습니다.\n\n공개 동의와 닉네임 정책은 유지하며 사진 미리보기·별도 포함 체크를 추가했습니다. 체크 해제 시 사진은 보내지 않습니다. 누구나 보는 보관함이며 채팅·게임 닉네임이 사진에 보일 수 있음을 알립니다. 서버는 private-schema RLS/권한을 유지하고 로그32k자, JPEG 실제 SOF 크기·바이트·촬영 시각·사진 동의를 검증합니다. PC1.1.75 ZIP은 사진·진행 기록·화면 정보·닉네임을 포함합니다. 기존 공개 기록·이전 클라이언트는 호환되며 관리자 전용 자료는 공개하지 않습니다.\n\n실제 Java/JVM 대역 검사: 로그 고정·파일 복구·실행 분리·승인 전 사진 제외·오래된/미래 사진 제외·닉네임·정제. 실제 서버 전송/조회/PC ZIP 사진·로그 바이트 왕복, SQL 롤백 계약과 권한 검사를 통과했습니다. APK 서명·16KB 정렬·패키지·ZIP·최종 DEX 재분해 검사에서238개 클래스 중 보고 helper와5개 연결/버전 클래스만 변경했습니다. 인식·판정·제스처·BGM·테마 로직은 유지합니다. 물리 Android 기기 캡처·강제 종료·UI는 미검증입니다. 유지보수 소스·검사·연결 patch는 maintenance/public-errors를 참조하세요.\n\n'+old_agents)
(ROOT/'README.md').write_text('## 1.2.69 오류 화면·진행 로그\n\n오류 직전 게임 화면과 당시 로그를 함께 보관합니다. 전송 전에 사진을 확인하고 포함 여부를 선택할 수 있으며, PC 오류 ZIP에서 사진·로그·촬영 시각을 확인할 수 있습니다. 갑작스러운 종료는 마지막으로 저장된 게임 화면을 사용하며 촬영 시각으로 구분합니다. 이전 버전의 누락 자료는 복구하지 못합니다.\n\n'+old_readme)
command('git','add','latest.json','AGENTS.md','README.md')
command('git','commit','-m','Publish v1.2.69 update metadata after APK verification')
command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.69','versionCode':90,'apk_blob':config['artifact']['sha'],
                  'apk_bytes':len(data),'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD')}))
