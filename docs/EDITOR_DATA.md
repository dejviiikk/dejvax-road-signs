# Formát vlastních tabulí

Registry ID nového bloku a jeho blokové entity je `dejvaxroadsigns:custom_sign`.
Původní registry ID a vlastnosti obyčejných značek zůstávají zachované.
Natáčení a materiál sloupku se ukládají do původních stavových vlastností
`facing`, `angle` a `mount`.

Bloková entita obsahuje `design_version=1`, `revision` a objekt `design`:

```json
{
  "rows": [
    {"text": "Olomouc 18 km", "road": "46", "arrows": 2},
    {"text": "Prostějov 9 km", "road": "150", "arrows": 1},
    {"text": "Brno 48 km", "road": "D1", "arrows": 4}
  ],
  "supplement": "",
  "style": 2,
  "font_size": 10,
  "width": 36,
  "height": 20
}
```

Tři řádky jsou pevný limit. Texty mají 64 znaků, čísla silnic 12 znaků.
Styl 0–3 znamená bílou, modrou, zelenou a žlutou tabuli. Písmo je 6–16.
Šířka 12–40 a výška 8–24 se měří v šestnáctinách bloku.
Při chybějících nebo neplatných uložených datech vznikne prázdný bezpečný návrh.

Maska šipek je součet příznaků: vlevo 1, přímo 2, vpravo 4,
šikmo vlevo 8, šikmo vpravo 16 a dolů 32. Všechny lze kombinovat.
Směry jsou lokální vzhledem k přední straně tabule.

Předmět zachovává návrh v komponentě `dejvaxroadsigns:sign_design`.
Komponenta používá stejný diskový codec a omezený síťový codec jako editor.
Rozbití vlastní tabule kopíruje komponentu z blokové entity; opětovné položení
ji načítá standardním mechanismem Minecraftu. Obsah je uveden také v tooltipu.

## Síť a životní cyklus

Server při otevření editoru ověří oprávnění a dosah a vytvoří editační relaci
vázanou na hráče, dimenzi, pozici a konkrétní instanci blokové entity.
Klient obdrží návrh, revizi a náhodný jednorázový token.

Paket uložení má pevně tři řádky, omezené délky textů a kontrolované hodnoty.
Server kontroluje relaci, dosah do osmi bloků, oprávnění stavět, přístup k místu,
aktuální blok a revizi. Při úspěchu zvýší revizi, označí data ke světovému
uložení, rozešle standardní aktualizaci blokové entity a odpoví editoru.

Při konfliktu se novější design nepřepisuje. Editor nabídne explicitní načtení
změn. Relace končí úspěšným uložením, odpojením nebo platnost ztratí po
12 000 herních ticích; při výměně bloku nelze token použít pro nový blok.
Uživatel může editor zavřít bez zápisu.

Úvodní chunk data i následné aktualizace obsahují celý návrh. Export struktur
využívá plná metadata blokové entity a nevyžaduje zvláštní postprocessing.
Testy provádějí export/import přes vanilla `StructureTemplate`, včetně
čtvrtotáček a zrcadlení.
