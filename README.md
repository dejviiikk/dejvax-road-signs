# Dejvax Road Signs — 0.3.0 ALPHA

**Custom Sign Editor** přidává vlastní tabule upravované přímo ve hře.
Fabric mod obsahuje také **73 českých dopravních značek**
pro **Minecraft Java 26.3**. Obsahuje také prázdnou tabuli, čtyři provedení
sloupků a montážní klíč. Repozitář i vydání jsou soukromé.

## Instalace a aktualizace

1. Použij Minecraft Java **26.3**, **Javu 25** a **Fabric Loader 0.20.1+**.
2. Do složky `mods` vlož **Fabric API pro 26.3** a **dejvax-road-signs-0.3.0-alpha.jar**.
3. Při aktualizaci nahraď původní JAR; ve složce nech jednu verzi modu.
4. Spusť Fabric profil. Na multiplayeru musí mít mod i Fabric API server a všichni hráči.

JAR a SHA256SUMS.txt najdeš v [soukromém vydání](https://github.com/dejviiikk/dejvax-road-signs/releases/tag/v0.3.0-alpha).

## Editor vlastních značek

Vyrob **Vlastní dopravní tabuli** z prázdné tabule a inkoustového váčku
(beztvarý recept), nebo ji vezmi v kreativní kategorii **Sloupky a montáž**.
Tabuli polož samostatně nebo na jeden ze čtyř sloupků. Editor otevřeš
**pravým tlačítkem s prázdnou rukou**. Montážní klíč nadále slouží k natáčení.

Editor nabízí:

- Tři řádky s vlastními názvy, vzdálenostmi nebo libovolným krátkým textem.
- Samostatné pole čísla silnice pro každý řádek, například `I/46`, `II/150`, `D1`.
- Šest nezávislých šipek na řádku: vlevo, přímo, vpravo, šikmo vlevo/vpravo a dolů.
  Lze zapnout více směrů současně.
- Doplňkovou tabulku pod hlavní tabulí.
- Bílou, modrou, zelenou a žlutou předvolbu vzhledu.
- Velikost písma **6–16 px**; dlouhý text se při vykreslení zmenší, aby nepřetékal.
- Šířku **12–40 šestnáctin bloku** (0,75–2,5 bloku) a výšku
  **8–24 šestnáctin bloku** (0,5–1,5 bloku).
- Samostatnou kartu živého náhledu; při větším rozlišení také náhled vedle textových polí.

Na kartě **Vzhled** tlačítko šablony postupně aplikuje čtyři návrhy:
směrovou tabuli **Olomouc 18 km / Prostějov 9 km / Brno 48 km**, obec DEJVAX,
místní cíle a doplňkovou tabulku. Po aplikaci můžeš změnit všechny položky.
Šablona nahrazuje aktuální rozpracovaný obsah; změny se do světa zapíší až po **Uložit**.
Tlačítko **Zrušit** nebo Escape rozpracované změny zahodí.

Každý textový řádek a doplňková tabulka mají limit **64 znaků**, číslo silnice
**12 znaků**. Podporována je česká diakritika. Text je prostý; neprovádí příkazy,
neobsahuje klikací akce ani barevné formátovací kódy.

## Ukládání, multiplayer a struktury

Obsah je součástí blokové entity a ukládá se se světem. Změny potvrzuje server,
který zároveň aktualizuje klienty sledující daný chunk. Při opětovném připojení
hráč obdrží uložený obsah s daty chunku. Rozpracovaný editor svět nemění.

Při souběžné úpravě server odmítne přepsat novější verzi tabule. Editor nabídne
**Načíst změny**; teprve poté můžeš pokračovat a znovu uložit. Ukládání vyžaduje
aktivní editor, povolení stavět, dosah do osmi bloků a přístup k danému místu.
Po delší nečinnosti, odchodu mimo dosah nebo výměně bloku otevři tabuli znovu.

**Vanilla structure block** zachovává text, šipky, vzhled i rozměry tabule,
protože export obsahuje NBT blokové entity. Rotace a zrcadlení struktur zachovají
orientaci tabule i namontovaný materiál sloupku. Uvnitř tabule jsou směry šipek
vztažené k její přední straně; při zrcadlení se nezrcadlí samotné písmo.

Po rozbití v survivalu tabule uchová obsah v komponentě předmětu. Při novém
položení se obsah obnoví a v tooltipu předmětu uvidíš uložené názvy.
Kopírování samotného ID bloku bez blokové entity (například pouhé `/setblock`)
vytvoří novou prázdnou tabuli.

## Značky a kreativní inventář

Inventář má pět vlastních záložek:

- **Výstražné značky:** 18 druhů včetně zatáček, prací na silnici, obou železničních
  přejezdů, dětí, smyku, nerovností, zúžení, klesání a zvěře.
- **Zákazy a přednost:** 30 druhů včetně původních značek, limitů 10–130,
  předjíždění, zákazů pro různé druhy vozidel, výšky, hmotnosti a konců zákazů.
- **Příkazové značky:** 11 druhů včetně směrů vlevo/vpravo/přímo, objíždění,
  kruhového objezdu a stezek.
- **Informativní značky:** 14 druhů včetně obce, dálnice, jednosměrky, slepé ulice,
  zastávky autobusu, čerpací stanice a obytné zóny. Tabule obce nesou nápis DEJVAX.
- **Sloupky a montáž:** ocelový, pozinkovaný, tmavý hranatý a betonový sloupek,
  prázdná tabule, vlastní dopravní tabule a montážní klíč.

Úplný seznam stabilních ID je v [katalogu](docs/SIGNS.md).
Značky jsou dekorativní; rychlostní limity ani zákazy automaticky nevynucují pravidla.

## Montáž více značek a natáčení

1. Postav jeden nebo několik sloupků nad sebe.
2. Drž značku a klikni na sloupek. Tabule se nasadí přímo do jeho pozice a
   zachová provedení sloupku.
3. Další tabuli nasaď na další díl stejného sloupku nebo ji polož na horní
   stranu namontované značky. Pokračování sloupku se vytvoří ve stejném provedení.
   Pro automatické pokračování potřebuješ v survivalu další díl tohoto sloupku
   v inventáři; při montáži se spotřebuje.
   Každá tabule zabírá vlastní blokovou výšku; celý sloupec tvoří souvislý sloupek.
4. Značka se při položení natočí podle pohledu hráče na nejbližší z **16 směrů**.
5. **Montážní klíč + pravé tlačítko:** otočení o **22,5°**. **Shift + pravé tlačítko:**
   otočení o stejný krok opačným směrem.

Klíč se nespotřebovává. Rozbitá namontovaná značka v survivalu vrátí **tabuli
i příslušný díl sloupku**. Samostatně položená tabule vrátí jen tabuli.
Tabule lze pokládat také samostatně pro volnější kreativní stavění.

## Survival recepty

- **4 prázdné tabule:** řádek tří papírů nad řádkem tří železných ingotů.
- **Značka:** jedna prázdná tabule v řezačce kamene → výběr libovolné značky.
- **8 ocelových sloupků:** tři železné ingoty svisle.
- **Pozinkovaný sloupek:** ocelový sloupek + železný nuget, beztvarý recept.
- **Tmavý sloupek:** ocelový sloupek + černé barvivo, beztvarý recept.
- **6 betonových sloupků:** tři bloky světle šedého betonu svisle.
- **Montážní klíč:** pracovní stůl, vzor níže (`I` = železný ingot, `S` = tyčka, `.` = prázdné pole).

```text
.I.
.II
S..
```

## Kompatibilita se světy 0.1.0

Všech 18 původních ID bloků a předmětů zůstává zachováno: 16 dopravních značek,
prázdná tabule a původní ocelový sloupek. Zachována je i vlastnost `facing`.
Nové vlastnosti `angle=0` a `mount=none` mají kompatibilní výchozí hodnoty,
takže původní tabule zůstanou ve stejné pozici a světové orientaci.
Modely a textury původních značek dostávají nové zpracování.

Zpětný přechod z 0.2.0 do 0.1.0 nepodporuje nově přidané bloky.

## Vývoj a ověření

Java 25, Fabric Loom 1.20.2, Fabric Loader 0.20.1 a Fabric API 0.170.0+26.3.
Projekt používá oficiální názvy tříd Minecraftu a standardní Fabric 26.3 layout.

```powershell
# Sestavení a serverové testy; Windows skript vybere Javu z PATH.
rtk proxy powershell -NoProfile -File tools/build.ps1

# Sestavení, serverové i klientské testy v samostatném Gradle procesu.
rtk proxy powershell -NoProfile -File tools/build.ps1 -VerifyClient

# Kontrola katalogu, všech modelů, textur, překladů a kombinací stavů.
rtk proxy python tools/validate_assets.py

# Regenerace runtime assetů a Java katalogu (Python + Pillow + Arial Bold / DejaVu Sans Bold).
rtk proxy python tools/generate_assets.py
```

Na ostatních systémech s Javou 25: `./gradlew build`, případně `./gradlew runClientGameTest`.
Vývojový klient: `./gradlew runClient`. Hotový JAR je v `build/libs/`.
Soubor `-sources.jar` obsahuje zdroje, do hry se neinstaluje.

Serverové GameTesty ověřují staré NBT palety, 16 rotací a zrcadlení, ukládání,
recepty, přesné dropy pro všechny materiály sloupků, survival montáž dvou tabulí
a oprávnění montážního klíče. Klient kontroluje modely všech stavů a pořizuje
screenshoty jednotlivých kategorií, montáže a inventáře.

Volitelná lokální kopie skutečného světa 0.1.0 pod
`build/compat-fixtures/0.1.0-world/` umožní klientskému testu ověřit i aktualizaci
celého uloženého světa. Kopíruje se pouze do testovacího adresáře. Bez tohoto
lokálního vzorku stále vždy běží testy kompatibility uložených NBT stavů.
Světy, logy a testovací mod se do herního JARu ani Git repozitáře nepřibalují.

Datový formát a síťový životní cyklus vlastních tabulí popisuje
[EDITOR_DATA.md](docs/EDITOR_DATA.md). Rozsah ověření je v
[VALIDATION.md](docs/VALIDATION.md).

## Licence

Soukromý projekt, všechna práva vyhrazena. Viz [LICENSE](LICENSE).
