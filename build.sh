#!/bin/sh
set -e

APP=$(cd "$(dirname "$0")" && pwd)
SDK_ROOT=${ANDROID_SDK_ROOT:-/workspace/sdk}
BT=${ANDROID_BUILD_TOOLS:-$SDK_ROOT/bt/android-14}
ANDROID_JAR=${ANDROID_JAR:-$SDK_ROOT/platform/android-34/android.jar}
JAVA_HOME=${JAVA_HOME:-/workspace/jdkroot/usr/lib/jvm/java-21-openjdk-amd64}
export PATH="$JAVA_HOME/bin:$PATH"

rm -rf "$APP/build"
mkdir -p "$APP/build/gen" "$APP/build/classes" "$APP/build/dex"

"$BT/aapt2" compile --dir "$APP/res" -o "$APP/build/res.zip"
"$BT/aapt2" link -o "$APP/build/unsigned.apk" \
    -I "$ANDROID_JAR" \
    --manifest "$APP/AndroidManifest.xml" \
    --java "$APP/build/gen" \
    --min-sdk-version 24 --target-sdk-version 34 \
    --version-code 1 --version-name 1.0 \
    "$APP/build/res.zip"

javac --release 8 -nowarn \
    -classpath "$ANDROID_JAR" \
    -sourcepath "$APP/build/gen" \
    -d "$APP/build/classes" \
    "$APP"/src/com/example/moneywidget/*.java

R8_JAR=${R8_JAR:-$SDK_ROOT/r8-9.5.34.jar}
R8_VERSION=9.5.34
if [ ! -f "$R8_JAR" ]; then
    mkdir -p "$(dirname "$R8_JAR")"
    curl -fsSL "https://maven.google.com/com/android/tools/r8/$R8_VERSION/r8-$R8_VERSION.jar" -o "$R8_JAR"
fi
java -cp "$R8_JAR" com.android.tools.r8.D8 --release --min-api 24 --lib "$ANDROID_JAR" \
    --output "$APP/build/dex" \
    "$APP"/build/classes/com/example/moneywidget/*.class

(cd "$APP/build/dex" && "$BT/aapt" add ../unsigned.apk classes.dex)

"$BT/zipalign" -p -f 4 "$APP/build/unsigned.apk" "$APP/build/aligned.apk"

if [ ! -f "$APP/build/debug.keystore" ]; then
    keytool -genkeypair -keystore "$APP/build/debug.keystore" \
        -storepass android -keypass android -alias androiddebugkey \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US"
fi
"$BT/apksigner" sign --ks "$APP/build/debug.keystore" \
    --ks-pass pass:android --key-pass pass:android \
    --out "$APP/money-widget.apk" "$APP/build/aligned.apk"

echo "BUILD OK: $APP/money-widget.apk"
