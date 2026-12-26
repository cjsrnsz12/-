from pathlib import Path
import argparse,subprocess,tempfile,os
p=argparse.ArgumentParser();p.add_argument('--android-jar',required=True);a=p.parse_args();r=Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory() as directory:
 d=Path(directory);prod=d/'production';tests=d/'tests';prod.mkdir();tests.mkdir()
 stub=d/'UiMotion.java';stub.write_text('package kr.abyss.helper;class UiMotion {static void button(android.widget.Button b){}}')
 compiler=['java','-m','jdk.compiler/com.sun.tools.javac.Main']
 subprocess.run(compiler+['-cp',a.android_jar,'-d',str(prod),str(r/'UpdateLinks.java'),str(stub)],check=True)
 cp=os.pathsep.join([str(prod),a.android_jar]);sources=[str(s) for s in (r/'tests').rglob('*.java')]
 subprocess.run(compiler+['-cp',cp,'-d',str(tests),*sources],check=True)
 subprocess.run(['java','-cp',str(tests)+os.pathsep+cp,'kr.abyss.helper.UpdateLinksTest'],check=True)
