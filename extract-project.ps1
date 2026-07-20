# export_kotlin_auto_discover_v2.ps1
# Auto-discover ALLE mapper, find .kt-filer, eksportér pr. undermappe.
# v2: Dependency-headers, index-fil, mappe-beskrivelser, sti-sanitering.
#
# Brug:
#   .\export_kotlin_auto_discover_v2.ps1              # Standard: imports fjernet, deps i header
#   .\export_kotlin_auto_discover_v2.ps1 -KeepImports # Behold ALLE import-linjer i body
#   .\export_kotlin_auto_discover_v2.ps1 -NoIndex     # Spring export_index.txt over

param(
    [switch]$KeepImports,
    [switch]$NoIndex
)

$ProjectRoot = (Get-Location).Path

# ═══════════════════════════════════════════════════════════
# 1. FIND PAKKERODEN AUTOMATISK
# ═══════════════════════════════════════════════════════════
$javaRoot = Join-Path $ProjectRoot "app\src\main\java"

if (-not (Test-Path $javaRoot)) {
    Write-Error "Kan ikke finde: $javaRoot"
    Write-Error "Kør scriptet fra projektets rodmappe (der hvor 'app\' ligger)."
    exit 1
}

$current = $javaRoot
$pakkeRod = $null
while ($true) {
    $underMapper = Get-ChildItem -Path $current -Directory -ErrorAction SilentlyContinue
    $ktFilerHer  = Get-ChildItem -Path $current -File -Filter "*.kt" -ErrorAction SilentlyContinue

    if ($underMapper.Count -eq 1 -and $ktFilerHer.Count -eq 0) {
        $current = $underMapper[0].FullName
    } else {
        $pakkeRod = $current
        break
    }
}

if (-not $pakkeRod) {
    Write-Error "Kunne ikke automatisk finde pakkeroden under $javaRoot"
    exit 1
}

Write-Host "Pakkerod fundet: $pakkeRod" -ForegroundColor Cyan
Write-Host ""

# ═══════════════════════════════════════════════════════════
# 2. MAPPE-BESKRIVELSER (longest prefix match)
# ═══════════════════════════════════════════════════════════
$LayerDescriptions = @{
    "data\local"      = "Room DAO'er, AppDatabase, TypeConverters. Direkte DB-adgang. Ingen forretningslogik."
    "data\repository" = "Repository pattern. Bro mellem DAO og ViewModel. Transaktions-håndtering, copy-strategier, optimistic UI persistence."
    "data\models"     = "Entity-klasser og data-modeller for Room. SSOT for DB-skema."
    "domain"          = "Ren forretningslogik. ProgressionEngine, calculators, TimerManager. Ingen Android-dependencies."
    "ui\screens"      = "Compose screens og ViewModels. MVI state-håndtering, ghost set lifecycle, optimistic UI."
    "ui\components"   = "Genbrugelige Compose UI-komponenter. Numpad, set rows, chips."
    "services"        = "Foreground services. WorkoutTimerService med audio focus og notification."
    "nav"             = "Navigation graph, scaffold, bottom bar. ViewModel-scoping via NavBackStackEntry."
    "di"              = "Hilt dependency injection moduler. Json-parser, database, repository bindings."
}

function Get-LayerDescription {
    param([string]$MappeSti)
    $bestMatch = ""
    $bestDesc  = "(ingen beskrivelse — tilføj i LayerDescriptions)"
    foreach ($key in $LayerDescriptions.Keys) {
        if ($MappeSti -like "$key*" -and $key.Length -gt $bestMatch.Length) {
            $bestMatch = $key
            $bestDesc  = $LayerDescriptions[$key]
        }
    }
    return $bestDesc
}

# ═══════════════════════════════════════════════════════════
# 3. SCAN ALLE .kt-FILER
# ═══════════════════════════════════════════════════════════
Write-Host "Scanner alle .kt-filer..." -ForegroundColor Cyan

$alleKtFiler = Get-ChildItem -Path $pakkeRod -Recurse -File -Filter "*.kt" -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notmatch "\\build\\" }

Write-Host "Fundet $($alleKtFiler.Count) .kt-filer." -ForegroundColor Green
Write-Host ""

# ═══════════════════════════════════════════════════════════
# 4. GRUPPÉR EFTER RELATIV MAPPESTI
# ═══════════════════════════════════════════════════════════
$grupper = @{}

foreach ($fil in $alleKtFiler) {
    $relDir = $fil.DirectoryName.Substring($pakkeRod.Length).TrimStart("\")
    if ([string]::IsNullOrWhiteSpace($relDir)) { $relDir = "root" }

    if (-not $grupper.ContainsKey($relDir)) {
        $grupper[$relDir] = [System.Collections.Generic.List[System.IO.FileInfo]]::new()
    }
    $grupper[$relDir].Add($fil)
}

Write-Host "Fundet $($grupper.Count) unikke mapper med .kt-filer." -ForegroundColor Green
Write-Host ""

# ═══════════════════════════════════════════════════════════
# 5. HJÆLPEFUNKTIONER
# ═══════════════════════════════════════════════════════════

# Ekstrahér KUN interne projekt-dependencies (com.example.mymenuapp.*)
function Get-InternalDependencies {
    param([string]$RawContent)
    if ([string]::IsNullOrWhiteSpace($RawContent)) { return "" }
    $deps = ($RawContent -split "`r?`n" |
        Where-Object { $_ -match '^\s*import\s+com\.example\.mymenuapp\.' } |
        ForEach-Object { ($_ -replace '^\s*import\s+', '').Trim() } |
        Sort-Object -Unique) -join ", "
    return $deps
}

# Skriv én fil med header + dependency-spor + valgfri import-bevarelse
function Write-FileEntry {
    param(
        [System.IO.StreamWriter]$Writer,
        [string]$FilePath,
        [bool]$KeepImportsInBody
    )
    try {
        # FIX: Sanitér sti — fjern embeddede linjeskift (IronLogScaffold-bug)
        $rel = $FilePath.Substring($ProjectRoot.Length).TrimStart("\")
        $rel = ($rel -replace "[\r\n]+", "").Trim()

        $rawContent = Get-Content $FilePath -Raw -Encoding UTF8

        # Ekstrahér interne dependencies FØR eventuel import-fjernelse
        $internalDeps = Get-InternalDependencies -RawContent $rawContent

        $Writer.WriteLine("=" * 80)
        $Writer.WriteLine("FIL: $rel")
        if ($internalDeps) {
            $Writer.WriteLine("DEPENDENCIES: $internalDeps")
        }
        $Writer.WriteLine("=" * 80)

        if ($rawContent) {
            if ($KeepImportsInBody) {
                $Writer.WriteLine($rawContent)
            } else {
                $cleanContent = ($rawContent -split "`r?`n" |
                    Where-Object { $_ -notmatch '^\s*import\s+' }) -join "`n"
                $Writer.WriteLine($cleanContent)
            }
        }
        $Writer.WriteLine("")
        return $true
    }
    catch {
        Write-Warning "Kunne ikke laese filen: $FilePath"
        return $false
    }
}

# ═══════════════════════════════════════════════════════════
# 6. EKSPORTÉR ÉN TXT PR. MAPPE
# ═══════════════════════════════════════════════════════════
Write-Host "Eksporterer:" -ForegroundColor Cyan

$opsummering = @()

foreach ($mappeSti in ($grupper.Keys | Sort-Object)) {
    $filer = $grupper[$mappeSti] | Sort-Object Name
    $desc  = Get-LayerDescription -MappeSti $mappeSti

    $txtNavn = "export_" + ($mappeSti -replace "\\", "_") + ".txt"
    $outPath = Join-Path $ProjectRoot $txtNavn

    $sw = [System.IO.StreamWriter]::new($outPath, $false, [System.Text.Encoding]::UTF8)

    # Mappe-header med beskrivelse
    $sw.WriteLine("#" * 80)
    $sw.WriteLine("# MAPPE: $mappeSti")
    $sw.WriteLine("# BESKRIVELSE: $desc")
    $sw.WriteLine("# FILER: $($filer.Count)")
    $sw.WriteLine("#" * 80)
    $sw.WriteLine("")

    $fundne = 0
    foreach ($fil in $filer) {
        if (Write-FileEntry -Writer $sw -FilePath $fil.FullName -KeepImportsInBody $KeepImports) {
            $fundne++
        }
    }

    $sw.Flush()
    $sw.Close()

    $sizeKb = 0
    if (Test-Path $outPath) {
        $sizeKb = [math]::Round((Get-Item $outPath).Length / 1KB, 1)
    }

    Write-Host "  [$txtNavn] -- $fundne filer, $sizeKb KB"
    $opsummering += [PSCustomObject]@{
        Fil    = $txtNavn
        Mapper = $mappeSti
        Filer  = $fundne
        KB     = $sizeKb
    }
}

# ═══════════════════════════════════════════════════════════
# 7. KONFIG-FILER
# ═══════════════════════════════════════════════════════════
$configFiler = @(
    "app\src\main\AndroidManifest.xml",
    "build.gradle.kts",
    "app\build.gradle.kts"
)

$configPath = Join-Path $ProjectRoot "export_config.txt"
$sw = [System.IO.StreamWriter]::new($configPath, $false, [System.Text.Encoding]::UTF8)
$sw.WriteLine("#" * 80)
$sw.WriteLine("# KONFIGURATION: Manifest, build scripts")
$sw.WriteLine("#" * 80)
$sw.WriteLine("")

$configFundne = 0
foreach ($relFil in $configFiler) {
    $fuldSti = Join-Path $ProjectRoot $relFil
    if (Test-Path $fuldSti) {
        if (Write-FileEntry -Writer $sw -FilePath $fuldSti -KeepImportsInBody $false) {
            $configFundne++
        }
    }
}

$sw.Flush()
$sw.Close()

$configSizeKb = 0
if (Test-Path $configPath) {
    $configSizeKb = [math]::Round((Get-Item $configPath).Length / 1KB, 1)
}

Write-Host "  [export_config.txt] -- $configFundne filer, $configSizeKb KB"
$opsummering += [PSCustomObject]@{
    Fil    = "export_config.txt"
    Mapper = "(konfiguration)"
    Filer  = $configFundne
    KB     = $configSizeKb
}

# ═══════════════════════════════════════════════════════════
# 8. INDEX-FIL MED DEPENDENCY-GRAPH
# ═══════════════════════════════════════════════════════════
if (-not $NoIndex) {
    Write-Host ""
    Write-Host "Genererer dependency-index..." -ForegroundColor Cyan

    $indexPath = Join-Path $ProjectRoot "export_index.txt"
    $sw = [System.IO.StreamWriter]::new($indexPath, $false, [System.Text.Encoding]::UTF8)

    $sw.WriteLine("=" * 80)
    $sw.WriteLine("IRONLOG PROJECT INDEX — DEPENDENCY GRAPH")
    $sw.WriteLine("Generated: $(Get-Date -Format 'yyyy-MM-dd HH:mm')")
    $sw.WriteLine("Total .kt files: $($alleKtFiler.Count)")
    $sw.WriteLine("Total mapper: $($grupper.Count)")
    $sw.WriteLine("=" * 80)
    $sw.WriteLine("")

    foreach ($mappeSti in ($grupper.Keys | Sort-Object)) {
        $filer = $grupper[$mappeSti] | Sort-Object Name
        $desc  = Get-LayerDescription -MappeSti $mappeSti

        $sw.WriteLine("MAPPE: $mappeSti")
        $sw.WriteLine("  Beskrivelse: $desc")
        $sw.WriteLine("  Filer ($($filer.Count)):")

        foreach ($fil in $filer) {
            $rawContent = Get-Content $fil.FullName -Raw -Encoding UTF8
            $deps = Get-InternalDependencies -RawContent $rawContent
            $depStr = if ($deps) { " -> [$deps]" } else { " -> (ingen interne deps)" }
            $sw.WriteLine("    - $($fil.Name)$depStr")
        }
        $sw.WriteLine("")
    }

    $sw.Flush()
    $sw.Close()

    $indexSizeKb = [math]::Round((Get-Item $indexPath).Length / 1KB, 1)
    Write-Host "  [export_index.txt] -- $indexSizeKb KB"

    $opsummering += [PSCustomObject]@{
        Fil    = "export_index.txt"
        Mapper = "(index)"
        Filer  = $alleKtFiler.Count
        KB     = $indexSizeKb
    }
}

# ═══════════════════════════════════════════════════════════
# 9. OPSUMMERING
# ═══════════════════════════════════════════════════════════
Write-Host ""
Write-Host "════════════════════════════════════════════" -ForegroundColor Green
Write-Host "  OPSUMMERING" -ForegroundColor Green
Write-Host "════════════════════════════════════════════" -ForegroundColor Green

$totalFiler = ($opsummering | Measure-Object -Property Filer -Sum).Sum
$totalKB    = ($opsummering | Measure-Object -Property KB -Sum).Sum

$opsummering | Format-Table -AutoSize

Write-Host "  I alt: $totalFiler filer, $([math]::Round($totalKB, 1)) KB" -ForegroundColor Green
Write-Host "  Eksporteret til: $ProjectRoot" -ForegroundColor Green
Write-Host ""
Write-Host "Faerdig!" -ForegroundColor Green