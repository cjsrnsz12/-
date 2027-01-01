#!/usr/bin/env bash
# Use only with the original 1.2.78 APK. No signing material required.
set -eu
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Android SDK}" "${APKTOOL:?absolute path of apktool 2.12.1 jar}"
base="../../AbyssHelper-latest.apk"
echo "9bf9111e87ef63047c641c7106299f20475a610e80770eafcf96e87d1b75a132  $base" | sha256sum -c -
work=$(mktemp -d)
mkdir "$work/classes" "$work/dex"
sdk="$ANDROID_HOME/platforms/android-35/android.jar"
javac -source 11 -target 11 -cp "$sdk" -d "$work/classes" Learn{Battle,Judge,Ring,Weights}.java MacroService.java RundaCheck.java Check.java
RUNNER_TEMP="$work/classes" python3 test.py
if [[ -f ../../../parity.py ]]; then python3 ../../../parity.py "$work/classes"; fi
"$ANDROID_HOME/build-tools/35.0.0/d8" --min-api 30 --lib "$sdk" --classpath "$work/classes" --output "$work/dex" "$work"/classes/kr/abyss/helper/Learn*.class
unzip -p "$base" classes3.dex > "$work/classes.dex"
(cd "$work"; zip -q base.apk classes.dex; cd dex; zip -q ../addon.apk classes.dex)
java -jar "$APKTOOL" d -r "$work/base.apk" -o "$work/base"
java -jar "$APKTOOL" d -r "$work/addon.apk" -o "$work/add"
d=smali/kr/abyss/helper
rm -f "$work/base/$d"/Learn{Battle,Judge,Weights,Ring}*.smali
cp "$work/add/$d/"*.smali "$work/base/$d/"
sed -i 's/1\.2\.78/1.2.79/g;s/0x63$/0x64/' "$work/base/$d"/{MainActivity,ReleaseInfo}.smali
java -jar "$APKTOOL" b "$work/base" -o "$work/merged.apk"
java -jar "$APKTOOL" d -r "$work/merged.apk" -o "$work/final"
python3 verify_trial.py "$work/final/smali"
unzip -p "$work/merged.apk" classes.dex > "$work/classes3.dex"
python3 trial_package.py "$base" "$work/classes3.dex" "$work/unsigned.apk"
echo "Unsigned APK: $work/unsigned.apk"
