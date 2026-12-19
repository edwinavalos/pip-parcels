#!/bin/bash
set -eu
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:-$HOME/Library/Android/sdk}
export PATH="$sdk/build-tools/37.0.0:$PATH"
jar=$sdk/platforms/android-36.1/android.jar
mkdir -p build/classes
aapt package -f -M AndroidManifest.xml -S res -I "$jar" -F build/app.apk -J build
javac --release 8 -classpath "$jar" -d build/classes Main.java Game.java build/R.java
d8 --min-api 33 --lib "$jar" --output build build/classes/local/pipparcels/*.class
(cd build && zip -q app.apk classes.dex)
zipalign -f 4 build/app.apk build/aligned.apk
key=$HOME/.android/debug.keystore
if [ ! -f "$key" ]; then
key=build/local.keystore
[ -f "$key" ] || keytool -genkeypair -keystore "$key" -storepass android -alias androiddebugkey -keyalg RSA -validity 10000 -dname CN=Local
fi
apksigner sign --ks "$key" --ks-pass pass:android --out PipParcels.apk build/aligned.apk
apksigner verify PipParcels.apk
