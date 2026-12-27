# Dejvax Road Signs

Soukromý Fabric mod s českými dopravními značkami pro **Minecraft Java 26.3**.

## Instalace

1. Nainstaluj Minecraft Java **26.3** a **Fabric Loader 0.20.1 nebo novější**.
2. Použij **Javu 25 nebo novější**, podporovanou touto verzí hry.
3. Do složky `mods` vlož **Fabric API pro 26.3** a `dejvax-road-signs-0.1.0.jar`.
4. Spusť Fabric profil. V kreativním inventáři otevři **Dejvax – Dopravní značky**.

Na multiplayeru musí být mod i Fabric API na serveru a u všech hráčů.

## Obsah první verze

- STOP / Stůj, dej přednost v jízdě!
- Dej přednost v jízdě a hlavní pozemní komunikace.
- Zákaz vjezdu a zákaz vjezdu všech vozidel.
- Rychlostní limity 30, 50, 70 a 90.
- Zákaz stání a zákaz zastavení.
- Přikázaný směr jízdy přímo a vpravo.
- Parkoviště, přechod pro chodce a jiné nebezpečí.
- Prázdná tabule a kovový sloupek.

Značky jsou dekorativní bloky. Rychlostní limity ani zákazy automaticky
neomezují hráče nebo vozidla jiných modů.

## Stavění a survival

Sloupky skládej na sebe a nahoru polož značku. Při položení směřuje přední
strana k hráči. Směr změníš rozbitím a novým položením z požadované strany.
Všechny značky mají čtyři vodorovné směry a podporují rotace struktur.
Značky i sloupky po rozbití v survivalu vypadnou jako předmět.

**4 prázdné tabule:** pracovní stůl, řádek tří papírů nad řádkem tří
železných ingotů. **8 sloupků:** tři železné ingoty svisle pod sebou.
V **řezačce kamene** vyber z jedné prázdné tabule libovolnou značku.
Značky lze položit i samostatně pro volnější kreativní stavění.

## Vývoj

Projekt vychází z oficiálního Fabric example mod pro 26.3 a používá oficiální
názvy Minecraftu, Fabric Loom 1.20.2 a Javu 25.

```powershell
# Windows: použije java.exe z PATH a podle něj nastaví JAVA_HOME pro tento proces.
rtk proxy powershell -NoProfile -File tools/build.ps1

# Ostatní systémy s nastaveným JAVA_HOME pro Javu 25:
./gradlew build

# Vývojový klient:
./gradlew runClient
```

Výsledný mod: `build/libs/dejvax-road-signs-0.1.0.jar`.
Soubor se suffixem `-sources.jar` je pro čtení zdrojů, do hry se neinstaluje.
`build` také spouští serverové Fabric GameTesty. Testovací mod se do výsledného
JARu nepřibaluje.

Klientský test s vytvořením ukázkového světa a screenshotem:

```powershell
rtk proxy powershell -NoProfile -File tools/build.ps1 -GradleTasks runClientGameTest

# Sestavení, serverové testy i klientská kontrola najednou:
rtk proxy powershell -NoProfile -File tools/build.ps1 -VerifyClient
```

Screenshoty vznikají pod `build/run/clientGameTest/`. Klientský test spouští
skutečný herní klient a vyžaduje funkční grafický ovladač.

Textury jsou původní, generované skriptem `tools/generate_assets.py`.
K jejich přegenerování je potřeba Python, Pillow a Arial Bold nebo DejaVu Sans
Bold. Pro běžné sestavení Python potřeba není; všechny herní assety jsou v Gitu.

## Licence

Soukromý projekt, všechna práva vyhrazena. Viz [LICENSE](LICENSE).
