# Ověření 0.3.0 ALPHA — Custom Sign Editor

Windows, Java 25.0.5, Minecraft Java 26.3, Fabric Loader 0.20.1,
Fabric API 0.170.0+26.3. Reprodukovatelný vstup: `tools/build.ps1 -VerifyClient`.

**Výsledek 27. prosince 2026: BUILD SUCCESSFUL. Všech 11 požadovaných serverových
testů a celá klientská sada prošly.** Vizuálně zkontrolován náhled i hotová tabule
ve světě; test prošel také v okně 854 × 480 bez ztráty rozepsaného obsahu.

## Serverové GameTesty

Suite zahrnuje 11 požadovaných testů: pět testů editoru, pět předchozího obsahu
a kontrolu prostředí Fabric.

- Designový codec: tři textové řádky, čísla silnic, diakritika, více šipek,
  doplňková tabulka, styl, písmo a rozměry. Odmítnutí překročených mezí,
  neplatných masek šipek a řídicích/formátovacích znaků.
- Plná metadata blokové entity → uložení a nové načtení.
- Aktualizační paket blokové entity → klientská kopie se stejným designem.
- Loot komponenta předmětu → rozbití a obnovení obsahu při novém položení.
- Skutečný `StructureTemplate.fillFromWorld`, serializace exportu a následný
  import/placement ve všech čtvrtotáčkách se zrcadlením; zachování designu,
  směru a materiálu sloupku.
- Serializace síťového payloadu, dvě souběžné editace, odmítnutí staré revize,
  explicitní nové uložení po načtení konfliktu a jednorázovost editační relace.
- Odmítnutí vzdálené editace, neplatného tokenu, přístupu v adventure režimu
  a pokusu uložit obsah do mezitím vyměněného bloku.
- Regrese původních 73 značek, 16 rotací, zrcadlení, palet NBT ze 0.1.0,
  receptů, dropů, spotřeby sloupků a montážního klíče.

## Klient a dedikovaný server

Klientský test editoru otevírá skutečnou obrazovku pravým klikem přes herní
interakci, vyplní cíle a čísla silnic, používá šablonu a přepínače více šipek,
zobrazí náhled a odešle uložení běžným síťovým payloadem. Vyčká na serverové
potvrzení a ověří serverovou i klientskou blokovou entitu.

Test svět zavře a znovu otevře a ověří uchování českých textů. Následuje
dedikovaný testovací server, nové připojení klienta, uložení přes editor,
ověření klientských aktualizací a konflikt při souběžné změně. Po odpojení
a novém připojení ověří úvodní synchronizaci uložených dat chunku.

Předchozí klientský test kontroluje všechny modely a pět kreativních kategorií,
včetně sedmi předmětů vybavení. Volitelný lokální svět ze 0.1.0 ověřuje
zachování původních 17 tabulí a jejich orientace.

## Statická kontrola a rozsah

`python tools/validate_assets.py` ověřuje 73 odlišných grafik, 79 bloků,
698 JSON resource souborů a všechny kombinace původních směrových stavů.
Instalační JAR neobsahuje testovací třídy, testovací světy ani logy.

Multiplayer byl testován na lokálním dedikovaném serveru s reálným síťovým
přenosem a opětovným připojením. Konflikty dvou hráčů navíc ověřuje serverový
GameTest se dvěma oddělenými hráči. Integrace s cizími vozidlovými nebo
ochrannými mody nebyly součástí tohoto vydání.
