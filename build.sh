#!/bin/bash
set -eu
BT=${BT:-../sdk/android-14}
JAR=${JAR:-../sdk/android-34/android.jar}
mkdir -p out/classes
java -jar ../sdk/ecj.jar -8 -proc:none -classpath "$JAR" -d out/classes Main.java
"$BT/d8" --lib "$JAR" --min-api 26 --output out out/classes/kz/mars/pocketstudio/*.class
"$BT/aapt" package -f -M AndroidManifest.xml -I "$JAR" -A assets -S res -F out/app.apk
(cd out && zip -q app.apk classes.dex)
"$BT/zipalign" -f 4 out/app.apk out/aligned.apk
"$BT/apksigner" sign --ks "${KEY:-../mars.p12}" --ks-pass file:"${PASS:-../pass}" --out out/MARS-Studio.apk out/aligned.apk
"$BT/apksigner" verify --verbose out/MARS-Studio.apk
