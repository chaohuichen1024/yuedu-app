$ErrorActionPreference="Stop"
$PSNativeCommandUseErrorActionPreference=$true
New-Item -Force -ItemType Directory classes16,dex,../outputs | Out-Null
$base="D:\tools\YuniAndroid"
$j=(Resolve-Path "$base\java17\jdk*\bin").Path
$b="$base\build35-full\android-15"
$a="$base\api-full\android-35\android.jar"
& "$j\javac.exe" -encoding UTF-8 --release 8 -cp $a -d classes16 Main.java Mirror.java ScrollSpeed.java Narration.java Player.java Auth.java Session.java Catalog.java Pages.java Book.java Edge.java EdgeGec.java
& "$j\jar.exe" cf code.jar -C classes16 .
& "$j\java.exe" -cp "$b\lib\d8.jar" com.android.tools.r8.D8 --min-api 26 --lib $a --output dex code.jar
& "$b\aapt.exe" package -f -M AndroidManifest.xml -S res -A assets11 -I $a -F raw.apk dex
& "$b\zipalign.exe" -f 4 raw.apk aligned.apk
if(!(Test-Path test.jks)){ & "$j\keytool.exe" -genkeypair -keystore test.jks -storepass android -keypass android -alias test -dname CN=QingJian -keyalg RSA -validity 10000 }
& "$j\java.exe" -jar "$b\lib\apksigner.jar" sign --v4-signing-enabled false --ks test.jks --ks-pass pass:android --out QingJian-1.6.apk aligned.apk
& "$j\java.exe" -jar "$b\lib\apksigner.jar" verify QingJian-1.6.apk










