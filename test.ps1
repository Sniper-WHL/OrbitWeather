param([string]$jdk=$env:JAVA_HOME)
$ErrorActionPreference='Stop'
if(!$jdk){throw 'Set JAVA_HOME or supply -jdk with the path to JDK 21.'}
$work=Join-Path $PSScriptRoot ('tmp\check-'+[Guid]::NewGuid().ToString('N').Substring(0,10))
$sources=@('app\src\Pixels.java','app\src\Coast.java','app\src\Harbor.java','app\src\Marks.java','tests\Inspect.java','tests\WaterCheck.java')
$files=$sources | ForEach-Object {Join-Path $PSScriptRoot $_}
New-Item -ItemType Directory -Path $work -Force | Out-Null
Push-Location -LiteralPath $work
try {
    & "$jdk\bin\javac.exe" --release 8 -encoding UTF-8 -d . @files
    if($LASTEXITCODE -ne 0){throw 'Scene test compilation failed.'}
    foreach($test in 'Inspect','WaterCheck'){
        & "$jdk\bin\java.exe" '-Djava.awt.headless=true' -cp . "dev.orbitweather.coast.$test"
        if($LASTEXITCODE -ne 0){throw "$test failed."}
    }
    Write-Host "Scene previews $work"
} finally {
    Pop-Location
}
