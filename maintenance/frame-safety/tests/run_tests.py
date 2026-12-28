from pathlib import Path
import argparse,subprocess,tempfile,os
p=argparse.ArgumentParser();p.add_argument('--android-jar',required=True);p.add_argument('--json-jar',required=True);a=p.parse_args();root=Path(__file__).resolve().parents[1];public=root.parent/'public-errors';compiler=['java','-m','jdk.compiler/com.sun.tools.javac.Main']
with tempfile.TemporaryDirectory() as folder:
 d=Path(folder);prod=d/'production';tests=d/'tests';prod.mkdir();tests.mkdir()
 stub=d/'MacroService.java';stub.write_text('package kr.abyss.helper;abstract class MacroService extends android.content.Context {boolean running,destroyed,busy;void stopError(String s){}void finishCapture(android.graphics.Bitmap b){}}')
 cat=d/'CatButtons.java';cat.write_text('package kr.abyss.helper;class CatButtons {static void ensure(android.widget.Button b){}}')
 subprocess.run(compiler+['-cp',a.android_jar,'-d',str(prod),*[str(f) for f in public.glob('*.java')],*[str(f) for f in root.glob('*.java')],str(stub),str(cat)],check=True)
 sources=list((public/'tests/download').rglob('*.java'))+list((public/'tests/evidence').rglob('*.java'))+list((public/'tests/android/os').glob('*.java'))+list((root/'tests').glob('*.java'))
 cp=os.pathsep.join([str(prod),a.json_jar,a.android_jar]);subprocess.run(compiler+['-cp',cp,'-d',str(tests),*[str(f) for f in sources]],check=True)
 subprocess.run(['java','-cp',str(tests)+os.pathsep+cp,'kr.abyss.helper.FrameSafetyTest'],check=True)
