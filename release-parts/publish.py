"""Transfer a locally signed APK without changing its bytes or signing key."""
from pathlib import Path
import hashlib,json,os,re,shutil,subprocess,zipfile

ROOT=Path.cwd()
config=json.loads((ROOT/'release-parts/artifact.json').read_text())
latest=json.loads((ROOT/'release-parts/latest-next.json').read_text())
art=(ROOT/'branding/nyacro_icon.png').read_bytes()
old_agents=(ROOT/'AGENTS.md').read_text()
old_readme=(ROOT/'README.md').read_text()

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
apk=Path(os.environ['RUNNER_TEMP'])/'Nyacro-1.2.62.apk'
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
assert "name='kr.abyss.helper' versionCode='83' versionName='1.2.62'" in info
with zipfile.ZipFile(ROOT/'AbyssHelper-latest.apk') as before,zipfile.ZipFile(apk) as after:
    assert after.testzip() is None and set(before.namelist())==set(after.namelist())
    allowed={'AndroidManifest.xml','classes3.dex','res/drawable-nodpi-v4/abyss_art.png',
             *[f'res/mipmap-{d}-v4/ic_launcher.png' for d in ('mdpi','hdpi','xhdpi','xxhdpi','xxxhdpi')]}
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
assert command('git','hash-object','AbyssHelper-latest.apk')==config['artifact']['sha']
command('git','add','AbyssHelper-latest.apk','branding/nyacro_icon.png')
command('git','commit','-m','Release Android v1.2.62: shared burgundy cat icon APK')
command('git','push','origin','HEAD:main')
artifact_commit=command('git','rev-parse','HEAD')
remote=command('git','ls-remote','origin','refs/heads/main').split()[0]
assert remote==artifact_commit

# Publish update metadata only after the verified APK is registered.
latest['apkUrl']=f'https://raw.githubusercontent.com/cjsrnsz12/-/{artifact_commit}/AbyssHelper-latest.apk'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
(ROOT/'AGENTS.md').write_text('''# 현재 릴리스: 1.2.62 모바일·PC 공통 고양이 아이콘

검붉은 배경과 밝은 고양이 문양을 모바일/PC 공통 아이콘으로 적용했습니다. versionCode83 / versionName1.2.62이며 기존 패키지·서명키를 유지합니다. 현재 배포 APK를 기준으로 버전 표시와 ReleaseInfo 안내만 수정했으며, 재분해 비교에서 그 외 게임 동작 클래스는 모두 동일합니다. 6개 아이콘 PNG와 버전 manifest/classes3 메타데이터만 변경했습니다. branding/nyacro_icon.png는 PC와 동일한 원본입니다. 서명·16KB 정렬·ZIP·패키지 검사를 완료했으며 실제 Android 기기의 표시·터치는 미검증입니다.

'''+old_agents)
(ROOT/'README.md').write_text('''## 1.2.62 모바일·PC 공통 아이콘

앱 아이콘을 검붉은 배경과 밝은 고양이 문양으로 변경했습니다. PC 냐크로와 같은 디자인을 사용하며 기존 서명키와 게임 동작을 유지합니다.

'''+old_readme)
command('git','add','latest.json','AGENTS.md','README.md')
command('git','commit','-m','Publish v1.2.62 update metadata after APK verification')
command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.62','versionCode':83,'apk_blob':config['artifact']['sha'],
                  'apk_bytes':len(data),'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD')}))
