#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set Android SDK root}" "${APKTOOL:?Set apktool 2.12.1 jar path}"
b="$ANDROID_HOME/build-tools/35.0.0"
a="$ANDROID_HOME/platforms/android-35/android.jar"
test -f base.dat
echo 'd7fa45fdc4012fc2c965739703e1303604158161facd399d65bf35fb0ee7878a  base.dat'|sha256sum -c -
work=$(mktemp -d)
mkdir -p "$work/classes" "$work/dex"
javac -source 11 -target 11 -cp "$a" -d "$work/classes" Learn*.java MacroService.java
"$b/d8" --lib "$a" --classpath "$work/classes" --min-api 30 --output "$work/dex" "$work"/classes/kr/abyss/helper/Learn*.class
(cd "$work/dex" && zip -q ../learn.apk classes.dex)
python3 - "$work" <<'PY'
import sys,zipfile
with zipfile.ZipFile('base.dat') as src,zipfile.ZipFile(sys.argv[1]+'/base.apk','w') as z:z.writestr('classes.dex',src.read('classes3.dex'))
PY
java -jar "$APKTOOL" d -r -f "$work/base.apk" -o code
java -jar "$APKTOOL" d -r -f "$work/learn.apk" -o "$work/helper"
python3 connect.py
d=code/smali/kr/abyss/helper
rm -f "$d"/Learn*.smali
cp "$work"/helper/smali/kr/abyss/helper/Learn*.smali "$d/"
sed -i 's/1\.2\.75/1.2.76/g' "$d"/{MainActivity,ReleaseInfo}.smali
sed -i 's/0x60\b/0x61/g' "$d"/ReleaseInfo.smali
java -jar "$APKTOOL" b code -o "$work/mini.apk"
python3 package.py
"$b/zipalign" -f -P 16 4 unsigned.apk aligned.apk
if [[ -n "${NYACRO_KEYSTORE:-}" ]]; then
 "$b/apksigner" sign --ks "$NYACRO_KEYSTORE" --out Nyacro-1.2.76.apk aligned.apk
 "$b/apksigner" verify --print-certs Nyacro-1.2.76.apk
fi
