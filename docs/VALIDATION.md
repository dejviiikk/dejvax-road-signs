# Ověření 0.2.0 ALPHA

Ověřeno 27. prosince 2026 na Windows, Java 25.0.5, Minecraft Java 26.3,
Fabric Loader 0.20.1 a Fabric API 0.170.0+26.3.

## Automatické kontroly

- `tools/build.ps1 -VerifyClient`: **BUILD SUCCESSFUL**.
- Serverový běh: **všech 6 požadovaných GameTestů prošlo** (5 testů modu + test prostředí Fabric).
- Ověřeno 73 značek, všech 16 natočení, zrcadlení a NBT roundtrip.
- Ověřeny původní uložené stavy všech 17 tabulí ze 0.1.0 ve čtyřech světových
  směrech a původní ID sloupku i předmětů.
- Ověřeno načtení receptů a přesné dropy pro samostatné i namontované tabule
  ve všech čtyřech materiálech, včetně původního ocelového sloupku.
- Ověřena montáž dvou tabulí, spotřeba tabulí a dílu sloupku při automatickém
  pokračování; bez dílu v inventáři se další namontovaný segment nevytvoří.
- Ověřeno otáčení klíčem v obou směrech a zamítnutí použití v adventure režimu.
- Klientský běh ověřil modely všech stavů a dostupnost všech pěti kreativních
  kategorií se správnými počty předmětů. Pořídil 11 screenshotů kategorií,
  montáže, rotací a převedeného starého světa.
- Klient znovu otevřel lokální kopii skutečného světa vytvořeného v 0.1.0
  a ověřil původních 17 tabulí na původních pozicích s kompatibilními výchozími
  vlastnostmi. Log: `DEJVAX: verified 17 original boards in a real 0.1.0 world.`
- `python tools/validate_assets.py`: 73 odlišných grafik, 78 bloků,
  694 platných JSON souborů a 5 840 kombinací stavů dopravních značek.
- Ve finálním klientském logu nebyly chyby modelů, textur ani loot tabulek modu.

## Rozsah

Testy ověřují vlastní mod a přechod ze 0.1.0 na stejném Minecraftu 26.3.
Integrace s dopravními/vozidlovými mody nebyla součástí tohoto vydání;
značky mají dekorativní funkci. Zpětný přechod do 0.1.0 neumí nové bloky.

GameTest světy, jejich lokální kompatibilitní kopie a logy zůstávají pod
ignorovaným adresářem `build/`. Do repozitáře ani vydání se nenahrávají.
