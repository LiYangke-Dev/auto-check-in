param($Tools="$PSScriptRoot\tools",$Sdk=$env:ANDROID_HOME,[string]$KeyStore)
$ErrorActionPreference="Stop"
if(!$Sdk){$Sdk=$env:ANDROID_SDK_ROOT}
if((Test-Path "$Tools\android-15\aapt2.exe") -and (Test-Path "$Tools\android-35\android.jar")){
 $bt=(Resolve-Path "$Tools\android-15").Path
 $jar=(Resolve-Path "$Tools\android-35\android.jar").Path
}else{
 if(!$Sdk){throw "Set ANDROID_HOME or pass -Sdk with Android SDK Platform 35 and Build Tools 35.0.0."}
 $bt=(Resolve-Path "$Sdk\build-tools\35.0.0").Path
 $jar=(Resolve-Path "$Sdk\platforms\android-35\android.jar").Path
}
$previous=$env:AC_PASS
$dest="$PSScriptRoot\out"
New-Item -ItemType Directory -Force $dest | Out-Null
if($KeyStore){$KeyStore=(Resolve-Path $KeyStore).Path;if(!$env:AC_PASS){throw "Set AC_PASS for the signing key"}}
$manifest=[xml](Get-Content -Raw -Encoding UTF8 "$PSScriptRoot\AndroidManifest.xml")
$version=$manifest.manifest.GetAttribute('versionName','http://schemas.android.com/apk/res/android')
if($version -notmatch '^\d+\.\d+\.\d+([+-][A-Za-z0-9.-]+)?$'){throw "Invalid versionName"}
$work=New-Item -ItemType Directory -Path "$dest\build-$([guid]::NewGuid().ToString('N'))"
Push-Location $work.FullName
try {
function Verify-Step { if ($LASTEXITCODE -ne 0) {throw "Build failed $LASTEXITCODE"} }
Copy-Item -Recurse "$PSScriptRoot\res" .
Copy-Item "$PSScriptRoot\AndroidManifest.xml" .
if(Test-Path "$PSScriptRoot\assets"){Copy-Item -Recurse "$PSScriptRoot\assets" .}else{New-Item -ItemType Directory assets | Out-Null}
New-Item -Force -ItemType Directory out,out\classes | Out-Null
& "$bt\aapt2.exe" compile --dir res -o out\res.zip
Verify-Step
& "$bt\aapt2.exe" link -o out\base.apk -I $jar --manifest AndroidManifest.xml --java out -A assets out\res.zip
Verify-Step
$files=(Get-ChildItem "$PSScriptRoot\src\*.java").FullName
$generated='package com.autocheck.app; final class AppVersion { static final String NAME="'+$version+'"; }'
Set-Content -LiteralPath out\AppVersion.java -Encoding Ascii -Value $generated
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -bootclasspath "$jar;$bt\core-lambda-stubs.jar" -d out\classes $files out\com\autocheck\app\R.java out\AppVersion.java
Verify-Step
# Test doubles are only on the host JVM classpath. Never package them in classes.dex.
$replay=(Get-ChildItem "$PSScriptRoot\test\replay" -Recurse -Filter *.java).FullName
New-Item -ItemType Directory out\replay | Out-Null
javac -encoding UTF-8 -cp "out\classes;$jar" -d out\replay $replay
Verify-Step
java -ea -cp "out\replay;out\classes;$jar" com.autocheck.app.ReceiptReplay
Verify-Step
jar cf out\code.jar -C out\classes .
Verify-Step
java -cp "$bt\lib\d8.jar" com.android.tools.r8.D8 --min-api 28 --lib $jar --output out out\code.jar
Verify-Step
Set-Location out
& "$bt\aapt.exe" add base.apk classes.dex
Verify-Step
& "$bt\zipalign.exe" -f 4 base.apk aligned.apk
Verify-Step
if(!$KeyStore){
 $dir="$env:LOCALAPPDATA\AutoCheckIn\dev"
 New-Item -ItemType Directory -Force $dir | Out-Null
 $KeyStore="$dir\debug.p12"
 if(!(Test-Path $KeyStore)){
  $env:AC_PASS=[guid]::NewGuid().ToString("N")
  [IO.File]::WriteAllText("$dir\debug.pass",$env:AC_PASS)
  keytool -genkeypair -keystore $KeyStore -storepass:env AC_PASS -alias autocheck -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=AutoCheckIn Debug"
  Verify-Step
 }
 $env:AC_PASS=Get-Content "$dir\debug.pass"
}
java -jar "$bt\lib\apksigner.jar" sign --ks $KeyStore --ks-pass env:AC_PASS --out signed.apk aligned.apk
Verify-Step
java -jar "$bt\lib\apksigner.jar" verify --verbose signed.apk
Verify-Step
Copy-Item signed.apk "$dest\AutoCheckIn-v$version.apk" -Force
Write-Host "AutoCheckIn $version verified: $dest\AutoCheckIn-v$version.apk"
}finally{
 $env:AC_PASS=$previous
Pop-Location
 if($work.Parent.FullName -eq [IO.Path]::GetFullPath($dest) -and $work.Name -match '^build-[a-f0-9]{32}$'){
  Remove-Item -LiteralPath $work.FullName -Force -Recurse
 }
}
