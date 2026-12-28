"""Real reporting logic with small Android file/bitmap/clock adapters, not a device test."""
from pathlib import Path
import argparse,subprocess,tempfile,os
parser=argparse.ArgumentParser();parser.add_argument('--android-jar',required=True);parser.add_argument('--json-jar',required=True);a=parser.parse_args()
r=Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory() as folder:
 p=Path(folder);production=p/'production';tests=p/'tests';production.mkdir();tests.mkdir()
 stub=p/'CatButtons.java';stub.write_text('package kr.abyss.helper; class CatButtons {static void ensure(android.widget.Button b){}}')
 compiler=['java','-m','jdk.compiler/com.sun.tools.javac.Main']
 subprocess.run(compiler+['-cp',a.android_jar,'-d',str(production),*[str(f) for f in r.glob('*.java')],str(r.parent/'frame-safety/CrashJournal.java'),str(stub)],check=True)
 sources=list((r/'tests/download').rglob('*.java'))+list((r/'tests/evidence').rglob('*.java'))+list((r/'tests/android/os').glob('*.java'))+[r/'tests/PublicErrorsTest.java']
 cp=os.pathsep.join([str(production),a.json_jar,a.android_jar])
 subprocess.run(compiler+['-cp',cp,'-d',str(tests),*[str(s) for s in sources]],check=True)
 for name in ('EvidenceTest','PublicErrorsTest','ErrorDownloadTest'):
  subprocess.run(['java','-cp',str(tests)+os.pathsep+cp,'kr.abyss.helper.'+name],check=True)
