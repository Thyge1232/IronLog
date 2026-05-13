# export_kotlin_project_split_no_imports.ps1
# Eksporterer IronLog-kode opdelt i lag til separate txt-filer
# Fjerner automatisk 'import'-linjer for at spare tokens
# Koer fra projektets rodmappe: .\export_kotlin_project_split_no_imports.ps1

$ProjectRoot = (Get-Location).Path

$Layers = @(
    @{
        Name = "export_data.txt"
        Files = @(
            "WorkoutDao.kt", "ExerciseDao.kt", "SetDao.kt", "PeriodizationDao.kt",
            "ExerciseEquivalenceDao.kt", "AnalyticsDao.kt", "UserPreferencesDao.kt",
            "MuscleGroupTargetDao.kt",
            "LoggingRepository.kt", "TrainingProgramRepository.kt",
            "ExerciseRepository.kt", "UserPreferencesRepository.kt",
            "MuscleGroupTargetRepository.kt", "AnalyticsRepository.kt",
            "AppDatabase.kt", "Converters.kt",
            "AndroidManifest.xml", "build.gradle.kts"
        )
    },
    @{
        Name = "export_domain.txt"
        Files = @(
            "ProgressionEngine.kt", "BlockType.kt", "OneRMCalculator.kt",
            "SetMetricsCalculator.kt", "TimerManager.kt", "HardSetConstants.kt",
            "AnalyticsCalculator.kt", "ExerciseEquivalence.kt",
            "WorkoutSessionState.kt", "WorkoutPageState.kt", "ToggleMutation.kt",
            "FocusTarget.kt"
        )
    },
    @{
        Name = "export_ui_viewmodels.txt"
        Files = @(
            "WorkoutSessionViewModel.kt", "AnalyticsViewModel.kt", "WorkoutTimerService.kt"
        )
    },
    @{
        Name = "export_ui_screens.txt"
        Files = @(
            "WorkoutCalendarScreen.kt", "WorkoutSessionScreen.kt",
            "QuickExercisePickerSheet.kt", "EmptyWorkoutContent.kt", "IronLogScaffold.kt"
        )
    },
    @{
        Name = "export_ui_components.txt"
        Files = @(
            "ExerciseGridCard.kt", "UnifiedSetRow.kt", "SwipeAdjustCell.kt",
            "CustomNumpad.kt", "VolumeChip.kt", "TimerChip.kt"
        )
    }
)

Write-Host "Scanner projektstruktur..." -ForegroundColor Cyan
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

Write-Host "Fundet $($allFiles.Count) filer." -ForegroundColor Green
Write-Host ""

function Write-Layer {
    param(
        [string]$outputFileName,
        [string[]]$fileNames
    )
    
    $outPath = Join-Path (Get-Location) $outputFileName
    $sw = [System.IO.StreamWriter]::new($outPath, $false, [System.Text.Encoding]::UTF8)
    
    $foundCount = 0
    $missingFiles = @()

    foreach ($name in $fileNames) {
        if ($index.ContainsKey($name)) {
            foreach ($path in $index[$name]) {
                try {
                    $rel = $path.Substring($ProjectRoot.Length).TrimStart("\")
                    $sw.WriteLine("=" * 80)
                    $sw.WriteLine("FIL: $rel")
                    $sw.WriteLine("=" * 80)

                    # --- IMPORT-FJERNELSE START ---
                    $rawContent = Get-Content $path -Raw -Encoding UTF8
                    if ($rawContent) {
                        # Split i linjer, fjern dem der starter med 'import ', saml igen
                        $cleanContent = ($rawContent -split "`r?`n" | 
                            Where-Object { $_ -notmatch '^\s*import\s+' }) -join "`n"
                        $sw.WriteLine($cleanContent)
                    }
                    # --- IMPORT-FJERNELSE SLUT ---

                    $sw.WriteLine("")
                    $foundCount++
                }
                catch {
                    Write-Warning "Kunne ikke læse filen: $path"
                }
            }
        } else {
            $missingFiles += $name
        }
    }

    $sw.Flush()
    $sw.Close()

    $sizeKb = 0
    if (Test-Path $outPath) {
        $sizeKb = [math]::Round((Get-Item $outPath).Length / 1KB, 1)
    }
    
    Write-Host "  [$outputFileName] -- $foundCount filer, $sizeKb KB (imports fjernet)"
    
    if ($missingFiles.Count -gt 0) {
        Write-Host "  ADVARSEL: Følgende filer blev ikke fundet:" -ForegroundColor Yellow
        $missingFiles | ForEach-Object { Write-Host "    - $_" -ForegroundColor Yellow }
    }
}

Write-Host "Eksporterer lag:" -ForegroundColor Cyan
foreach ($layer in $Layers) {
    Write-Layer -outputFileName $layer.Name -fileNames $layer.Files
}

Write-Host ""
Write-Host "Faerdig! Upload de 5 txt-filer til Claude." -ForegroundColor Green