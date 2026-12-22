param([string]$sdk=$env:ANDROID_HOME,[string]$jdk=$env:JAVA_HOME,[string]$OutFile)
$ErrorActionPreference='Stop'
if(!$jdk -or !$sdk){throw 'Provide -jdk (JDK 21) and -sdk (Android SDK with platform & build-tools 36).'}
$env:JAVA_HOME=$jdk
$env:PATH="$jdk\bin;$env:PATH"
$bt=Join-Path $sdk 'build-tools\36.0.0'
$android=Join-Path $sdk 'platforms\android-36\android.jar'
function Invoke-AndroidTool([string]$tool){ & $tool @args; if($LASTEXITCODE -ne 0){throw "$tool failed ($LASTEXITCODE)"} }
Push-Location $PSScriptRoot
try {
 # A standalone clone builds inside the repository. Also support the local 源码/ layout.
 if(!$OutFile){
    $OutFile=if((Split-Path -Leaf $PSScriptRoot) -eq '源码' -and (Test-Path -LiteralPath '..\使用说明.md')){'..\OrbitWeather.apk'}else{'.\OrbitWeather.apk'}
 }
 if([IO.Path]::GetExtension($OutFile) -ine '.apk'){throw 'Use an .apk output path.'}
 $b="tmp\"+[Guid]::NewGuid().ToString("N").Substring(0,10)
 New-Item -ItemType Directory -Path "$b\classes","$b\dex",'private' -Force | Out-Null
 Copy-Item -LiteralPath app\assets -Destination "$b\assets" -Recurse
 Copy-Item -LiteralPath LICENSE -Destination "$b\assets\OrbitWeather-MIT.txt"
 Invoke-AndroidTool "$bt\aapt2.exe" compile --dir app\res -o "$b\res.zip"
 Invoke-AndroidTool "$bt\aapt2.exe" link -o "$b\base.apk" -I $android --manifest app\AndroidManifest.xml "$b\res.zip"
 $files=Get-ChildItem -LiteralPath app\src -Filter "*.java" -File | ForEach-Object {$_.FullName}
 Invoke-AndroidTool "$jdk\bin\javac.exe" --release 8 -encoding UTF-8 -cp $android -d "$b\classes" @files
 Invoke-AndroidTool "$jdk\bin\jar.exe" cf "$b\code.jar" -C "$b\classes" .
 Invoke-AndroidTool "$jdk\bin\java.exe" -cp "$bt\lib\d8.jar" com.android.tools.r8.D8 --release --lib $android --min-api 26 --output "$b\dex" "$b\code.jar"
 # jar keeps nested asset paths slash-separated on Windows.
 Invoke-AndroidTool "$jdk\bin\jar.exe" uf "$b\base.apk" -C "$b\dex" classes.dex -C "$b" assets
 Invoke-AndroidTool "$bt\zipalign.exe" -f 4 "$b\base.apk" "$b\aligned.apk"
 if((Test-Path -LiteralPath private\coast.jks) -ne (Test-Path -LiteralPath private\coast.sec)){
   throw 'Incomplete signing files. Restore the matching pair in private/ before building.'
 }
 if(!(Test-Path -LiteralPath private\coast.jks)){
   $random=New-Object byte[] 32
   [Security.Cryptography.RandomNumberGenerator]::Fill($random)
   $env:COAST_PASS=[Convert]::ToBase64String($random)
   $env:COAST_PASS | ConvertTo-SecureString -AsPlainText -Force | ConvertFrom-SecureString | Set-Content -LiteralPath private\coast.sec
   Invoke-AndroidTool "$jdk\bin\keytool.exe" -genkeypair -alias coast -keystore private\coast.jks -keyalg RSA -keysize 3072 -validity 12000 '-storepass:env' COAST_PASS '-keypass:env' COAST_PASS -dname 'CN=OrbitWeather, O=OrbitWeather'
 }
 $env:COAST_PASS=[Net.NetworkCredential]::new("",(Get-Content -LiteralPath private\coast.sec | ConvertTo-SecureString)).Password
 Invoke-AndroidTool "$jdk\bin\java.exe" -jar "$bt\lib\apksigner.jar" sign --ks private\coast.jks --ks-pass env:COAST_PASS --ks-key-alias coast --key-pass env:COAST_PASS --v4-signing-enabled false --out "$b\OrbitWeather.apk" "$b\aligned.apk"
 Invoke-AndroidTool "$jdk\bin\java.exe" -jar "$bt\lib\apksigner.jar" verify --verbose "$b\OrbitWeather.apk"
 Copy-Item -LiteralPath "$b\OrbitWeather.apk" -Destination $OutFile -Force
 Invoke-AndroidTool "$bt\aapt2.exe" dump badging $OutFile | Select-String 'package:|sdkVersion|launchable-activity|uses-permission:'
 Write-Host "APK $((Resolve-Path -LiteralPath $OutFile).Path)"
} finally {$env:COAST_PASS=$null;Pop-Location}
