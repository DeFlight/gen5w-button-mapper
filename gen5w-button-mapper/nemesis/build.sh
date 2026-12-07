#!/bin/sh
# Builds the NEMESIS-only version (no HMG-API) into ../out/; run by ../build.sh:
#   gen5w-button-mapper-v<version>-nemesis-only-package.zip   the NEMESIS package
#   gen5w-button-mapper-v<version>-nemesis-only-usb.zip       a USB stick for it
# Pieces: the app (../src/app with app/ on top: Platform, Watch, manifest),
# the root service (root/ + native/), and the LivePatch dex pack for the CarPlay and Android
# Auto apps (patches/: edit.py on porter's deodex of the stock apps).
# Needs: JDK 17 (javac; d8 from build-tools 30 fails on JDK 21 classes), clang + lld, and:
#   ANDROID_JAR   android.jar for API 19      BUILD_TOOLS  build-tools (d8, aapt, zipalign, apksigner)
#   APP_KEYSTORE / APP_KEYSTORE_PASS  the app's key (the HMG-API version's, so it installs over it)
#   NEMESIS_SRC   "NEMESIS Source" of xwtk/hmg_nemesis (porter), built with make porter's host jar
#   STOCK         a folder with the car's stock framework/ and app/HKMC_DiPO, HKMC_GPM (.odex, .apk)
# Keys and stock files never go in this repository.
set -eu
cd "$(dirname "$0")/.."
: "${ANDROID_JAR:?}" "${BUILD_TOOLS:?}" "${APP_KEYSTORE:?}" "${APP_KEYSTORE_PASS:?}" "${NEMESIS_SRC:?}" "${STOCK:?}"
JAVAC=${JAVAC:-javac}
ID=gen5w-button-mapper
V=$(sed -n 's/.*"version": *"\([^"]*\)".*/\1/p' mod.json | head -1)
NV=$(echo "$V" | sed 's/-.*//')
B=out/build/nemesis-only
rm -rf $B && mkdir -p $B/app/src $B/app/cls $B/app/dex $B/stubs $B/root/cls $B/root/dex $B/p/cls $B/p/dex $B/pt/ref/stock $B/pt/ref/patched $B/pkg

# the app: the HMG-API version's sources with the NEMESIS pieces on top
cp -r src/app/java/. $B/app/src/
cp -r nemesis/app/java/. $B/app/src/
$JAVAC --release 8 -encoding UTF-8 -nowarn -cp "$ANDROID_JAR" -d $B/stubs $(find tools/stubs/com -name '*.java')
$JAVAC --release 8 -encoding UTF-8 -nowarn -cp "$ANDROID_JAR:$B/stubs" -d $B/app/cls $(find $B/app/src -name '*.java')
(cd $B/app/cls && jar cf ../classes.jar .)
"$BUILD_TOOLS/d8" --min-api 19 --lib "$ANDROID_JAR" --classpath $B/stubs --output $B/app/dex $B/app/classes.jar
"$BUILD_TOOLS/aapt" package -f -M nemesis/app/AndroidManifest.xml -S src/app/res -I "$ANDROID_JAR" -F $B/app/unsigned.apk
(cd $B/app/dex && "$BUILD_TOOLS/aapt" add ../unsigned.apk classes.dex >/dev/null)
"$BUILD_TOOLS/zipalign" -f 4 $B/app/unsigned.apk $B/app/aligned.apk
mkdir -p $B/pkg/app
"$BUILD_TOOLS/apksigner" sign --v4-signing-enabled false --ks "$APP_KEYSTORE" --ks-pass "pass:$APP_KEYSTORE_PASS" \
    --out $B/pkg/app/ButtonMapper.apk $B/app/aligned.apk

# the root service: bmd.jar (dex) and libbmd.so (freestanding ARM, no libc)
$JAVAC --release 8 -encoding UTF-8 -nowarn -cp "$ANDROID_JAR" -d $B/root/cls $(find nemesis/root/java -name '*.java')
(cd $B/root/cls && jar cf ../classes.jar .)
"$BUILD_TOOLS/d8" --min-api 19 --lib "$ANDROID_JAR" --output $B/root/dex $B/root/classes.jar
mkdir -p $B/pkg/bin $B/pkg/lib
(cd $B/root/dex && jar cfM ../../pkg/bin/bmd.jar classes.dex)
clang --target=armv7a-linux-gnueabi -mthumb -march=armv7-a -mfloat-abi=soft -Os -ffreestanding -fno-builtin -nostdlib \
    -fno-stack-protector -fPIC -shared -fuse-ld=lld -Wl,--build-id=none -Wl,-soname,libbmd.so -Wl,--hash-style=sysv \
    -fvisibility=hidden -Wall -o $B/pkg/lib/libbmd.so nemesis/native/bmd.c

# the LivePatch pack: Button Mapper's classes for each app, edit.py's calls into them
$JAVAC --release 8 -encoding UTF-8 -nowarn -cp "$ANDROID_JAR" -d $B/p/cls $(find nemesis/patches/java -name '*.java')
(cd $B/p/cls && jar cf ../classes.jar .)
"$BUILD_TOOLS/d8" --min-api 19 --lib "$ANDROID_JAR" --output $B/p/dex $B/p/classes.jar
java -jar /usr/share/java/baksmali.jar d -a 17 $B/p/dex/classes.dex -o $B/p/smali
PORTER="$NEMESIS_SRC/tools/porter.sh"
for a in HKMC_DiPO HKMC_GPM; do
    bash "$PORTER" deodex "$STOCK/app/$a.odex" "$B/pt/ref/stock/${a}_smali" "$STOCK/framework"
    cp -r "$B/pt/ref/stock/${a}_smali" "$B/pt/ref/patched/"
    mkdir -p "$B/pt/ref/patched/${a}_smali/com/deflight/bm"
done
cp $B/p/smali/com/deflight/bm/Dipo*.smali $B/pt/ref/patched/HKMC_DiPO_smali/com/deflight/bm/
cp $B/p/smali/com/deflight/bm/Aa*.smali $B/pt/ref/patched/HKMC_GPM_smali/com/deflight/bm/
python3 nemesis/patches/edit.py $B/pt/ref/patched
bash "$PORTER" pack --fp $B/pt $B/pkg/files/porter "$STOCK/app" HKMC_DiPO HKMC_GPM
for a in HKMC_DiPO HKMC_GPM; do   # the port LivePatch will do on the car, done here first on the stock files
    bash "$PORTER" device $B/pkg/files/porter $a "$STOCK/app/$a.odex" "$STOCK/app/$a.apk" $B/$a.dz $B/$a.report.json "$STOCK/framework"
    grep -q '"conflicts": \[\]' $B/$a.report.json || { echo "$a: the port has conflicts (see $B/$a.report.json)" >&2; exit 1; }
done

# the package and its USB stick
sed -e "s/@PACKAGE_VERSION@/$NV/" -e "s/@VERSION@/$V/" nemesis/pkg/NEMESIS.data.in > $B/pkg/NEMESIS.data
cp -r nemesis/pkg/svc $B/pkg/
cp icon/icon.png $B/pkg/icon.png   # favicon: the Store, My Packages and Package Manager
chmod 755 $B/pkg/svc/*.sh
P=$ID-v$V-nemesis-only-package.zip
(cd $B/pkg && find . -exec touch -d '2026-01-01 00:00:00' {} + && find . -type f | LC_ALL=C sort | sed 's|^\./||' | TZ=UTC zip -X -D -q ../../../$P -@)
mkdir -p $B/usb/packages
cp out/$P $B/usb/packages/deflight.buttonmapper.zip
printf '[nemesis]\nversion=1.0\ntype=install\npath=packages/deflight.buttonmapper.zip\n' > $B/usb/NEMESIS.data
(cd $B/usb && TZ=UTC zip -X -D -q -r ../../../$ID-v$V-nemesis-only-usb.zip NEMESIS.data packages)
