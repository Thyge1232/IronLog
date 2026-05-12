# export_kotlin_project.ps1
# Eksporterer IronLog-kode opdelt i lag til separate txt-filer
# Koer fra projektets rodmappe: .\export_kotlin_project.ps1

$ProjectRoot = (Get-Location).Path

$Layers = [ordered]@{
    "export_data.txt" = @(
        "WorkoutDao.kt", "ExerciseDao.kt", "SetDao.kt", "PeriodizationDao.kt",
        "ExerciseEquivalenceDao.kt", "AnalyticsDao.kt", "UserPreferencesDao.kt",
        "MuscleGroupTargetDao.kt",
        "LoggingRepository.kt", "TrainingProgramRepository.kt",
        "ExerciseRepository.kt", "UserPreferencesRepository.kt",
        "MuscleGroupTargetRepository.kt", "AnalyticsRepository.kt",
        "AppDatabase.kt", "Converters.kt",
        "AndroidManifest.xml", "build.gradle.kts"
    )
    "export_domain.txt" = @(
        "ProgressionEngine.kt", "BlockType.kt", "OneRMCalculator.kt",
        "SetMetricsCalculator.kt", "TimerManager.kt", "HardSetConstants.kt",
        "AnalyticsCalculator.kt", "ExerciseEquivalence.kt",
        "WorkoutSessionState.kt", "WorkoutPageState.kt", "ToggleMutation.kt",
        "FocusTarget.kt"
    )
    "export_ui.txt" = @(
        "WorkoutSessionViewModel.kt", "AnalyticsViewModel.kt",
        "WorkoutCalendarScreen.kt", "WorkoutSessionScreen.kt",
        "ExerciseGridCard.kt", "UnifiedSetRow.kt", "SwipeAdjustCell.kt",
        "CustomNumpad.kt", "IronLogScaffold.kt", "VolumeChip.kt",
        "TimerChip.kt", "QuickExercisePickerSheet.kt", "EmptyWorkoutContent.kt",
        "WorkoutTimerService.kt"
    )
}

$allFiles = Get-ChildItem -Path $ProjectRoot -Recurse -File -ErrorAction SilentlyContinue |
    Where-Object {
        $_.FullName -notmatch "\\build\\" -and
        ($_.Extension -in @(".kt", ".xml", ".kts"))
    }

$index = @{}
foreach ($f in $allFiles) {
    if (-not $index.ContainsKey($f.Name)) {
        $index[$f.Name] = [System.Collections.Generic.List[string]]::new()
    }
    $index[$f.Name].Add($f.FullName)
}

function Write-Layer {
    param($outputFile, $fileNames)
    $outPath = Join-Path (Get-Location) $outputFile
    $sw = [System.IO.StreamWriter]::new($outPath, $false, [System.Text.Encoding]::UTF8)
    $found = 0
    $missing = @()

    foreach ($name in $fileNames) {
        if ($index.ContainsKey($name)) {
            foreach ($path in $index[$name]) {
                $rel = $path.Substring($ProjectRoot.Length).TrimStart("\")
                $sw.WriteLine("=" * 80)
                $sw.WriteLine("FIL: $rel")
                $sw.WriteLine("=" * 80)
                $sw.WriteLine((Get-Content $path -Raw -Encoding UTF8))
                $sw.WriteLine("")
                $found++
            }
        } else {
            $missing += $name
        }
    }

    $sw.Flush()
    $sw.Close()

    $sizeKb = [math]::Round((Get-Item $outPath).Length / 1KB, 1)
    Write-Host "  $outputFile -- $found filer, $sizeKb KB"
    if ($missing.Count -gt 0) {
        Write-Host "  MANGLER: $($missing -join ", ")" -ForegroundColor Yellow
    }
}

Write-Host ""
Write-Host "Eksporterer lag:"
foreach ($entry in $Layers.GetEnumerator()) {
    Write-Layer $entry.Key $entry.Value
}

Write-Host ""
Write-Host "Faerdig! Upload de 3 txt-filer til Claude."