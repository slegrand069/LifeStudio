param([string]$Root = (Split-Path -Parent $PSScriptRoot))
$catalog = Get-Content -LiteralPath (Join-Path $Root 'app/src/main/assets/catalog/lifestudio_initial.json') -Raw -Encoding UTF8 | ConvertFrom-Json
$lines = [Collections.Generic.List[string]]::new()
function Add-Row([string[]]$Cells) {
    $escaped = $Cells | ForEach-Object { ($_ -replace '\|', '\|' -replace '[\r\n]+', ' ') }
    $lines.Add('| ' + ($escaped -join ' | ') + ' |')
}
$lines.Add('# EVO-0005 — Audit des valeurs du référentiel initial')
$lines.Add('')
$lines.Add('Source exhaustive des catégories initiales et de leurs valeurs : app/src/main/assets/catalog/lifestudio_initial.json. Les exemples numériques sont illustratifs. Chaque ligne sémantique énumère les choix réels. Les mesures facultatives sont indiquées séparément. Le libellé de la vue quotidienne est le titre de l''événement, librement modifiable.')
$lines.Add('')
$lines.Add('| Information attendue | Famille | Catégorie | Champ ou mesure | Type de donnée | Unité | Format actuel | Exemple proposé | Particularités ou contraintes |')
$lines.Add('|---|---|---|---|---|---|---|---|---|')
foreach ($family in $catalog.families) {
    foreach ($category in $family.categories) {
        $labels = @($category.values | ForEach-Object { $_.label })
        $constraint = if ($labels.Count -gt 1) { 'Choix unique parmi les valeurs, sans présélection arbitraire' } else { 'Valeur sémantique unique, sélection automatique' }
        $example = if ($labels.Count -gt 1) { "$($category.label) – $($labels[0])" } else { $category.label }
        Add-Row @('Valeur sémantique', $family.label, $category.label, ($labels -join ' / '), 'Énumération', '—', 'Titre en Jour, sens en fiche', $example, $constraint)
        if ($null -ne $category.measure) {
            $measure = $category.measure
            $unit = if ($measure.unit) { $measure.unit } else { '—' }
            $required = if ($measure.required) { 'Mesure déclarée obligatoire' } else { 'Mesure facultative' }
            switch ($measure.type) {
                'duration' { $format = 'H:MM en fiche, masquée en Jour sauf source automatique écran'; $sample = "$($category.label) – 1h30"; $detail = 'Minutes entières ≥ 0, heures sans limite de 23' }
                'integer' { $format = 'Nombre et unité en fiche'; $sample = ("$($category.label) – 2 $unit").Replace(' – 2 —', ' – 2'); $detail = 'Nombre entier' }
                'decimal' { $format = 'Nombre décimal et unité en fiche'; $sample = ("$($category.label) – 1,4 $unit").Replace(' – 1,4 —', ' – 1,4'); $detail = 'Stockage décimal sous forme de texte' }
                default { throw "Type inconnu : $($measure.type)" }
            }
            Add-Row @('Mesure', $family.label, $category.label, 'Mesure', $measure.type, $unit, $format, $sample, "$required ; $detail")
        }
    }
}
$destination = Join-Path $Root 'docs/LifeStudio_LIFE08A_EVO0005_Tableau.md'
[IO.File]::WriteAllLines($destination, $lines, [Text.UTF8Encoding]::new($false))
Write-Output "Tableau écrit : $destination ($($lines.Count) lignes)"
