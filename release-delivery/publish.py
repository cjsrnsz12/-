from pathlib import Path
import subprocess,hashlib,json,os,re
ROOT=Path.cwd();EXPECTED='5c7ef91d732a5f13b8db7adb532552ef89995cd9aa24d661cc2cc49165918dbe';BASE='18a2aa335892a0981d73aa6369b6ad3451e7d9fc'
def command(*args):return subprocess.check_output(args,text=True).strip()
command('git','fetch','origin','main');assert command('git','rev-parse','FETCH_HEAD')==BASE
command('git','checkout','-B','main','FETCH_HEAD')
apk=ROOT/'AbyssHelper-latest.apk';assert hashlib.sha256(apk.read_bytes()).hexdigest()==EXPECTED
sdk=Path(os.environ.get('ANDROID_HOME',os.environ.get('ANDROID_SDK_ROOT','/usr/local/lib/android/sdk')))
options=[p for p in (sdk/'build-tools').iterdir() if (p/'apksigner').exists()];tools=next((p for p in options if p.name=='35.0.0'),sorted(options,reverse=True)[0])
cert=command(str(tools/'apksigner'),'verify','--print-certs',str(apk));assert 'eff93d55544a040ed64fa197e23205e7e9f7d57708a7ee6c6f5fa00c4733b6f8' in cert
folder=Path(os.environ['RUNNER_TEMP'])/'update-delivery';folder.mkdir();asset=folder/'Nyacro-1.2.71.apk';asset.write_bytes(apk.read_bytes())
notes=folder/'notes.md';notes.write_text('''[안드로이드 매크로 업데이트]
1.2.71

- 업데이트 버튼 반응 개선

- 브라우저 선택창·실패 안내·링크 복사

- 실제 설치 버전 기준 업데이트 판정
''')
check=subprocess.run(['gh','release','view','v1.2.71','--repo','cjsrnsz12/-'],capture_output=True)
if check.returncode!=0:subprocess.run(['gh','release','create','v1.2.71',str(asset),'--repo','cjsrnsz12/-','--target',BASE,'--title','냐크로 Android v1.2.71','--notes-file',str(notes),'--latest'],check=True)
verify=folder/'download';verify.mkdir();subprocess.run(['gh','release','download','v1.2.71','--repo','cjsrnsz12/-','--pattern',asset.name,'--dir',str(verify)],check=True)
assert hashlib.sha256((verify/asset.name).read_bytes()).hexdigest()==EXPECTED
release=json.loads(command('gh','api','repos/cjsrnsz12/-/releases/tags/v1.2.71'))
info=next(a for a in release['assets'] if a['name']==asset.name)
assert info['digest']=='sha256:'+EXPECTED and info['size']==len(apk.read_bytes())
url=info['browser_download_url'];assert url=='https://github.com/cjsrnsz12/-/releases/download/v1.2.71/Nyacro-1.2.71.apk'
latest=json.loads((ROOT/'latest.json').read_text());assert latest['versionCode']==92 and latest['versionName']=='1.2.71'
latest['apkUrl']=url;(ROOT/'latest.json').write_text(json.dumps(latest,ensure_ascii=False,indent=2)+'\n')
intro='## 1.2.71 다운로드 전달 경로\n\n기존 raw 파일 서버의503 응답을 확인해 동일한 검증 APK를 GitHub Releases로도 배포하고 latest.json의 apkUrl을 릴리스 자산으로 전환했습니다. 버전·APK·서명은 그대로이며 릴리스 자산을 실제로 내려받아 SHA-256이 일치하는지 확인했습니다.\n\n'
for name in ('AGENTS.md','README.md'):
 p=ROOT/name;p.write_text(intro+p.read_text())
command('git','config','user.name','github-actions[bot]');command('git','config','user.email','41898282+github-actions[bot]@users.noreply.github.com')
command('git','add','latest.json','AGENTS.md','README.md');command('git','commit','-m','Use verified GitHub release APK delivery for v1.2.71');command('git','push','origin','HEAD:main')
print(json.dumps({'ok':True,'version':'1.2.71','url':url,'sha256':EXPECTED,'bytes':len(apk.read_bytes()),'metadata_commit':command('git','rev-parse','HEAD')}))
