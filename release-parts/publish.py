"""Publish the reviewed signed artifact, then enable update metadata after byte verification."""
from pathlib import Path
import hashlib,json,os,re,subprocess,zipfile,shutil

ROOT=Path.cwd();stage=ROOT/'release-parts'
cfg=json.loads((stage/'artifact.json').read_text())
latest=json.loads((stage/'latest-next.json').read_text())
sources={str(p.relative_to(stage/'source')):p.read_bytes() for p in (stage/'source').rglob('*') if p.is_file()}
intro=(stage/'intro.md').read_text();notes_text=(stage/'notes.md').read_text()
def command(*args):return subprocess.check_output(args,text=True).strip()
def blob(b):return hashlib.sha1(b'blob '+str(len(b)).encode()+b'\0'+b).hexdigest()
parts=[]
for part in cfg['parts']:
    b=(ROOT/part['path']).read_bytes()
    assert len(b)==part['size'] and blob(b)==part['sha']
    parts.append(b)
data=b''.join(parts)
assert len(data)==cfg['artifact']['size'] and blob(data)==cfg['artifact']['sha']
assert hashlib.sha256(data).hexdigest()==cfg['artifact']['sha256']
folder=Path(os.environ['RUNNER_TEMP'])/'nyacro-scroll';folder.mkdir()
apk=folder/'Nyacro-1.2.82.apk';apk.write_bytes(data)
sdk=Path(os.environ.get('ANDROID_HOME',os.environ.get('ANDROID_SDK_ROOT','/usr/local/lib/android/sdk')))
options=[p for p in (sdk/'build-tools').iterdir() if all((p/n).exists() for n in ['apksigner','aapt','zipalign'])]
tools=next((p for p in options if p.name=='35.0.0'),sorted(options,reverse=True)[0])
def cert(path):
    return re.search(r'certificate SHA-256 digest: (\w+)',command(str(tools/'apksigner'),'verify','--print-certs',str(path))).group(1)
assert cert(apk)==cert(ROOT/'AbyssHelper-latest.apk')==cfg['artifact']['certificate']
subprocess.run([str(tools/'zipalign'),'-c','-P','16','4',str(apk)],check=True)
assert "name='kr.abyss.helper' versionCode='103' versionName='1.2.82'" in command(str(tools/'aapt'),'dump','badging',str(apk))
with zipfile.ZipFile(ROOT/'AbyssHelper-latest.apk') as old,zipfile.ZipFile(apk) as new:
    assert new.testzip() is None and set(old.namelist())==set(new.namelist())
    assert {n for n in old.namelist() if not n.startswith('META-INF/') and old.read(n)!=new.read(n)}=={'AndroidManifest.xml','classes3.dex'}
command('git','fetch','origin','main')
assert command('git','rev-parse','FETCH_HEAD')==cfg['base_main'],'Concurrent release: review new main first'
command('git','checkout','-B','main','FETCH_HEAD')
command('git','config','user.name','github-actions[bot]')
command('git','config','user.email','41898282+github-actions[bot]@users.noreply.github.com')
shutil.copyfile(apk,ROOT/'AbyssHelper-latest.apk')
for name,content in sources.items():
    target=ROOT/'maintenance'/name;target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(content)
command('git','add','AbyssHelper-latest.apk','maintenance/season3-intro')
command('git','commit','-m','Recognize selected purple difficulty outline before entry v1.2.82')
command('git','push','origin','HEAD:main')
artifact_commit=command('git','rev-parse','HEAD')
notes=folder/'notes.md';notes.write_text(notes_text)
# A new immutable tag: never replace a released binary or set metadata before validation.
check=subprocess.run(['gh','release','view','v1.2.82','--repo','cjsrnsz12/-'],capture_output=True)
assert check.returncode!=0,'Release already exists: stop and verify it manually'
subprocess.run(['gh','release','create','v1.2.82',str(apk),'--repo','cjsrnsz12/-','--target',artifact_commit,'--title','냐크로 모바일 업데이트 · v1.2.82','--notes-file',str(notes),'--latest'],check=True)
verify=folder/'verified';verify.mkdir()
subprocess.run(['gh','release','download','v1.2.82','--repo','cjsrnsz12/-','--pattern',apk.name,'--dir',str(verify)],check=True)
assert hashlib.sha256((verify/apk.name).read_bytes()).hexdigest()==cfg['artifact']['sha256']
release=json.loads(command('gh','api','repos/cjsrnsz12/-/releases/tags/v1.2.82'))
asset=next(a for a in release['assets'] if a['name']==apk.name)
assert asset['size']==len(data) and asset['digest']=='sha256:'+cfg['artifact']['sha256']
assert latest['apkUrl']==asset['browser_download_url']
command('git','fetch','origin','main')
assert command('git','rev-parse','FETCH_HEAD')==artifact_commit,'Concurrent change: stop before metadata'
(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
for name in ['AGENTS.md','README.md']:
    p=ROOT/name;p.write_text(intro+p.read_text())
command('git','add','latest.json','AGENTS.md','README.md')
command('git','commit','-m','Publish verified v1.2.82 purple selection fix metadata')
command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.82','apk_bytes':len(data),'sha256':cfg['artifact']['sha256'],'artifact_commit':artifact_commit,'metadata_commit':command('git','rev-parse','HEAD'),'url':latest['apkUrl']}))

