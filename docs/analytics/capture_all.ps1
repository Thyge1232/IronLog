$adb = "C:\Users\thyge\AppData\Local\Android\Sdk\platform-tools\adb.exe"
$device = "mba6skkfrwgi4tqw"

function Capture ($name) {
    Write-Host "Capturing $name"
    & $adb -s $device shell screencap -p /sdcard/img.png
    & $adb -s $device pull /sdcard/img.png docs/analytics/screenshots/${name}.png
    & $adb -s $device shell rm /sdcard/img.png

    & $adb -s $device shell uiautomator dump /sdcard/dump.xml
    & $adb -s $device pull /sdcard/dump.xml docs/analytics/${name}.xml
    & $adb -s $device shell rm /sdcard/dump.xml
}

# Fane 1: Top
Capture "analytics-body-01-top"

# Fane 1: Mid
& $adb -s $device shell input swipe 300 1700 300 700 400
Start-Sleep -Seconds 1
Capture "analytics-body-02-mid"

# Fane 1: Bottom
& $adb -s $device shell input swipe 300 1700 300 700 400
Start-Sleep -Seconds 1
Capture "analytics-body-03-bottom"

# Scroll back to top
& $adb -s $device shell input swipe 300 700 300 1700 300
Start-Sleep -Seconds 1
& $adb -s $device shell input swipe 300 700 300 1700 300
Start-Sleep -Seconds 1

# Skift til fane 2
& $adb -s $device shell input tap 750 350
Start-Sleep -Seconds 1

# Fane 2: Top
Capture "analytics-exercise-01-top"

# Fane 2: Mid
& $adb -s $device shell input swipe 300 1700 300 700 400
Start-Sleep -Seconds 1
Capture "analytics-exercise-02-mid"

# Fane 2: Bottom
& $adb -s $device shell input swipe 300 1700 300 700 400
Start-Sleep -Seconds 1
Capture "analytics-exercise-03-bottom"

# Scroll back to top
& $adb -s $device shell input swipe 300 700 300 1700 300
Start-Sleep -Seconds 1
& $adb -s $device shell input swipe 300 700 300 1700 300
Start-Sleep -Seconds 1

# Skift til fane 1
& $adb -s $device shell input tap 250 350
Start-Sleep -Seconds 1

Write-Host "Done"
