# Måltidsplaneraren: projektplan (v2.6)

Uppdaterad 2026-11-29 efter fortsatt genomgång av hur receptförslagen ska fungera. Begreppen finns i [`CONTEXT.md`](../CONTEXT.md) och teknikvalet i [ADR 0001](../docs/adr/0001-java-istallet-for-go.md). Den tidigare versionen finns kvar som [v2.5](./projektplan-v2.5.md).

Utgångspunkten är densamma som tidigare. Appen ska fungera i vardagen så tidigt som möjligt. Den körs lokalt hemma, säkerhetskopieras till Google Drive och nås från telefonens webbläsare över det lokala nätverket. AI, RAG och agentverktyg byggs ovanpå en bas som redan fungerar, inte före den.

## Ändringar sedan v2.5

- **Barndagsblock:** sammanhängande barndagar lagas som exakt en sats. Barndagar väljer därför bland recept som både är barnvänliga och håller.
- **Helgblock och vardagsblock:** fisksatsen läggs i ett vardagsblock och barnens val i helgblocket.
- **Taco på fredagar:** när ett helgblock som börjar på en fredag får taco gäller tacosatsen bara fredagen, och resten av helgen blir Restdag.
- **Förskolemat:** ett fast schema per veckodag (mån veg, ons fisk, tors veg). Dagar då förskolan kan servera flera kategorier (tis, fre) räknas inte. Barnsatsen undviker förskolans kategori på blockets dagar. Förskolans fisk räknas in i fiskmålet, som är exakt en fisk per veckomeny för barnen.
- **Förskolefri dag:** vid lov eller VAB markeras en enskild dag, och då gäller inte förskolematen.
- **Antagen veckomeny och karens flyttas in i M1.** En meny är först ett förslag och blir antagen med en knapp, eller automatiskt dagen efter inköpsdagen. Recept som fanns med i den föregående antagna menyn får karens. Det som räknas är menyn när perioden tog slut. Karensen gäller bara förslag, aldrig när du eller barnen väljer själva, och den ger vika när inget annat passar.
- **Förslagsvikter:** Barnfavorit (barndagar), Helgmat (helgblock) och *taco* (helgblock som börjar på en fredag) får var sin vikt, som går att ställa in och är 3 som standard. Vikterna läggs ihop.
- **Barnens val:** görs bara i menyer med minst två barndagsblock, i helgblocket och aldrig i fiskblocket. Förslaget väljs bland alla barnvänliga recept, med vikterna inräknade.
- **Ett recept förekommer högst en gång per veckomeny.**
- **Tema är borttaget.** T1-3b stryks. Rutinen ligger nu i fisken, barnens val, helgmaten och tacovikten.
- **T1-3 delas upp** i T1-3 (satser och dagbeslut), T1-3c (receptförslag) och T1-3d (antagen meny och karens). Det gör att varje ticket går att avsluta på en eller ett par kvällar.
- **T3-5 krymper** till mjuk nedviktning utöver karensen.

### Hur barnens satser blir med 2-2-3 och nuvarande förskolemat

| Veckomeny | Block | Middagen undviker | Resultat |
|---|---|---|---|
| Kort (mån–lör) | ons–tors (vardag) | fisk (ons), veg (tors) | Kött eller kyckling. Fiskmålet är uppfyllt av förskolan |
| Lång (sön–sön) | mån–tis (vardag) | veg (mån) | **Fisk** |
| Lång (sön–sön) | fre–sön (helg) | – | **Barnens val**, med högre vikt för helgmat och taco. Taco ger Restdag lör–sön |

Det blir 3 tillagningar för barnen på 14 dagar, och 4 de helger det blir taco.

## Beslut från intervjuerna

### Planläge och tid

- **Nuläge:** inget är byggt ännu, så allt börjar i Fas 0.
- **Tid:** ungefär 1–2 timmar i veckan, i små steg som går att avsluta på en kväll.
- **Största smärtan:** veckomenyn och inköpslistan.
- **MVP:** recept, en veckomeny som följer barndagsschemat, förskolematen och historiken, och en sammanslagen inköpslista. Den körs först på laptopen (M1).
- **Ordning efter MVP:** först barnens val, nödlösningar och baslistan (Fas 1B), sedan drift och backup (Fas 2), och först därefter skafferi och AI.
- **AI/LLM/RAG:** får vänta till efter M2.
- **Inköpslistan i butiken:** i v1 räcker det att kopiera eller dela listan som text (T1-10).
- **Receptbiblioteket:** Markdown-filer i `./import` som importeras med ett skript (T1-8).

### Teknikval (se ADR 0001)

- **Backend:** Java (Spring Boot som standardval). **Frontend:** React som Vite-SPA. **Standardval:** Flyway och JUnit 5, med Maven eller Gradle.

### Domänmodell i korthet

| | Barndag | Barnfri dag |
|---|---|---|
| Antal som äter | 3 | 1 |
| Väljer bland | Huvudrätter som är barnvänliga och håller (taco på fredagar undantaget) | Lätta huvudrätter |
| Satser | Exakt en per barndagsblock | Så få lätta satser som möjligt, med recept som håller |
| Kategorimål | Exakt en fisk per veckomeny, förskolans fisk inräknad | Egna mål som går att ställa in |
| Förskolemat | Undviks | Påverkar inte |
| Förslagsvikter | Barnfavorit, plus Helgmat och taco i helgblocket | Inga |
| Karens | Ja | Ja |

Villkoren släpps i den här ordningen när inget recept passar: **kategorimål → karens**. Lätt och Barnvänlig släpps aldrig.

### Utanför omfånget

- **Frysinventarie.**
- **Teman per veckodag.**
- **Näringsbedömning per recept:** systemet varierar kategorierna och tar hänsyn till förskolematen, men det bedömer inte hur näringsriktigt ett recept är.
- **Barnen som enskilda personer.**

## Tidsrealism (att flagga)

Före M1 finns ungefär 21 tickets (Fas 0: 6, Fas 1: 15). Därefter kommer 3 i Fas 1B och 10 i Fas 2. Fas 1 har fått två tickets fler, eftersom T1-3 är uppdelad och förskolemat och karens har tillkommit. T1-3b är struken. Grovt räknat blir det 3,5–4,5 månader till M1 och 6,5–7,5 månader till M2. Uppskattningen är mycket osäker.

- **Om M1 drar iväg** är det i första hand förslagsvikterna (i T1-3c) och förskolefria dagar (i T1-2c) som kan skjutas till Fas 1B.
- Backup och återställningstest (T2-5–T2-7) får inte tummas på.

**Omprövningspunkt:** efter T1-3c omskattas tempot och omfånget justeras.

## Förutsättningar

- **Stack:** Java-backend och React-frontend (Vite).
- **Databas:** Postgres med pgvector, lokalt i Docker och med en volym på värden.
- **Drift:** NUC:en (Proxmox) från Fas 2. Utvecklingen sker på laptopen.
- **Åtkomst:** Caddy är den enda ingången på hemnätet, från Fas 2.
- **Backup:** nattlig pg_dump som rclone skickar till Google Drive. Återställningen testas.
- **LLM:** Anthropic API. Utan nätverk eller nyckel faller appen tillbaka på den regelbaserade menyn.
- **Minne:** JVM:ens minne begränsas uttryckligen i Compose (T2-1).

## Målarkitektur

```
Telefon (webbläsare) ──► Caddy :80 ──┬─► React-bygge (statiska filer)
                                     └─► Java-API (/api) ──► Postgres + pgvector (lokal volym)
                                                  │
Backup-jobb (cron) ── pg_dump ── rclone ──► Google Drive
(senare, utåtgående anrop) Anthropic API · embeddings-API · Open-Meteo
```

## Antaganden att bekräfta

- "Lokalt" betyder NUC:en hemma, som alltid är på.
- Hushållet använder appen på hemmets wifi. I butiken används den kopierade inköpslistan.
- Appen nås inte utifrån, och ingen port öppnas mot internet.
- När AI-funktioner används skickas receptdata externt, och varje anrop kostar.
- Vårdnadsmönstret är regelbundet. Barndagarna ändras med kort varsel ungefär en gång i månaden, och det hanteras manuellt.
- Förskolans matsedel är ungefär fast per veckodag.
- NUC:ens virtuella maskin har tillräckligt med RAM. Det kontrolleras i T2-1.

## Milstolpar

- **M1 (slut på Fas 1, MVP):** hela grundflödet fungerar på laptopen och är testat i mobilbredd. Recepten är importerade och märkta. Menyn följer barndagsschemat, inköpsregeln, barndagsblocken, förskolematen, kategorimålen och karensen. Den första riktiga veckomenyn och inköpslistan kan göras och antas.
- **M1B (slut på Fas 1B):** barnens val, nödlösningar och baslistan fungerar.
- **M2 (slut på Fas 2):** v1 används på riktigt på NUC:en, nås från telefonen, och backupen är återställningstestad.

## Prioriterad ordning

1. Fas 0 → Fas 1 → M1
2. Fas 1B → M1B
3. Fas 2 → M2
4. Fas 3 (skafferi, preferenser, mjuk nedviktning, förslag på restdagar)
5. Fas 4–6 (LLM, RAG, agenter)
6. Backlog

---

## Fas 0: grund (slimmad)

**T0-1 Java-skelett (S)**: ett Spring Boot-projekt, mappstruktur och en hälsoendpoint.
- AC: bygg- och ramverksval nedskrivna i README · /api/health svarar 200 · strukturen är commitad
- DoD: bygget fungerar · README beskriver hur man startar lokalt

**T0-2 Compose-skelett (M)**: tjänsterna db (pgvector) och api (Java). Vites dev-server används på laptopen. Konfigurationen ligger i .env.
- AC: `docker compose up` fungerar från en ren checkout · multi-stage build eller Jib · JVM:ens minne begränsat · inga hemligheter i git
- DoD: verifierat på en ren maskin · dokumenterat

**T0-3 Lokal Postgres med pgvector (S)**
- AC: extensionen är aktiverad · den namngivna volymen finns kvar efter down/up · Java når databasen
- DoD: en testrad finns kvar efter omstart

**T0-4 Migrationsverktyg (S)**: Flyway.
- AC: migrationer körs automatiskt eller med ett kommando · vid fel stoppas starten tydligt
- DoD: kan köras om · dokumenterat

**T0-5 Schema för recept och varor (M)**: receptmallen innehåller metriska enheter, total_time_min, portionsantal, valfria näringsvärden, kategori (för huvudrätter), märkningar, ingredienser och instruktioner. Varuregistret: varje ingrediens pekar på en vara och har mängd, enhet och en valfri beskrivning.
- AC: schemat är granskat mot `CONTEXT.md` · märkningarna (huvudrätt, barnvänlig, barnfavorit, lätt, håller, helgmat, nödlösning, fria etiketter som *taco*) kan läggas till utan migration · embeddings väntar till Fas 5
- DoD: migrationen är körd · schemat är dokumenterat

**T0-6 React-skelett (S)**: Vite + React. Dev-servern proxar /api.
- AC: en sida visar svaret från /api/health
- DoD: bygget fungerar

## Fas 1: grundfunktioner (M1 = MVP)

**T1-1 CRUD-endpoints för recept (M)**
- AC: POST/GET/PUT/DELETE · ingredienser kopplas till varor, och en ny vara skapas om den saknas · tydligt fel vid ogiltig indata
- DoD: enhetstester · manuellt testat

**T1-2 Kategorier och märkningar (S)**
- AC: kategorin är begränsad till kött/kyckling/fisk/vegetarisk och krävs för huvudrätter · API:t filtrerar på kategori och märkning
- DoD: alla kategorier och märkningar är testade

**T1-2b Barndagsschema, vårdnadsmönster och inköpsdag (M)**: ett eller flera vårdnadsmönster (2-2-3, 5-2-5-2, 7-7), vart och ett med ett datum från vilket det gäller och en inköpsregel. Överstyrningar per dag och flyttad inköpsdag per vecka.
- AC: API:t returnerar dagtyp (efter var barnen äter middag) för ett datumintervall · det mönster som senast har börjat gälla styr · en överstyrning väger tyngre än mönstret · API:t returnerar inköpsdagarna, menyperioderna och barndagsblocken (helg- eller vardagsblock) · ogiltig indata avvisas
- DoD: enhetstest över minst fyra veckor med 2-2-3 (perioder på 6 och 8 dagar), byte till 7-7, överstyrning och flyttad inköpsdag

**T1-2c Förskolemat och förskolefria dagar (S)**, *ny*. En hushållsinställning anger förskolematen per veckodag, med en kategori eller ingen. Enskilda vardagar kan markeras som förskolefria.
- AC: förskolematen kan sättas och tömmas per veckodag · API:t returnerar förskolematen för ett datumintervall, och förskolefria dagar och helger ger ingen · ändringar kräver ingen kodändring
- DoD: enhetstest med förskolefri dag och helg

**T1-3 Veckomeny: perioder, block, satser och dagbeslut (M)**, *uppdelad*. Det här är menyns skelett, utan själva receptvalet.
- AC: menyn täcker perioden från en inköpsdag till dagen före nästa · varje menydag har ett dagbeslut (Recept/Restdag/Ingen middag) · varje barndagsblock blir exakt en sats · barnfria block blir så få satser som möjligt · ett recept som inte håller ger en sats på en dag · antalet som äter följer dagtypen och kan ändras per dag · menyn sparas som förslag och kan hämtas igen
- DoD: enhetstest för satsbildningen med menyer på 6 och 8 dagar, sammanhängande block och dagar som ändrats manuellt

**T1-3c Receptförslag (M)**, *ny*. Väljer recept till satserna i T1-3.
- AC: barnsatser väljer bland huvudrätter som är barnvänliga och håller · barnfria satser väljer lätta huvudrätter · barnsatsen undviker förskolans kategori på blockets dagar · exakt en fisk per veckomeny för barnen, där förskolans fisk räknas in, och en eventuell fisksats läggs i ett vardagsblock · kategorimålen för barnfria dagar respekteras · ett recept förekommer högst en gång per meny · förslagsvikterna (barnfavorit, helgmat, taco i helgblock som börjar på en fredag) går att ställa in med 3 som standard · när inget passar släpps villkoren i ordningen kategorimål → karens, och Lätt och Barnvänlig släpps aldrig · tacoregeln: om ett helgblock som börjar på en fredag får taco gäller det fredagen, och resten av blocket blir Restdag
- DoD: enhetstest för varje regel · testat med normalt och glest bibliotek · ett statistiskt test visar att vikterna ger fler favoriter
*Omprövningspunkt: omskatta tempot efter den här ticketen.*

**T1-3d Antagen veckomeny och karens (S)**, *ny*.
- AC: en meny kan antas med en knapp · en meny som inte har antagits antas automatiskt dagen efter inköpsdagen · recept i den föregående antagna menyn, räknat på menyn när perioden tog slut, får karens i förslagen · karensen gäller aldrig manuella val · ett förslag som går förbi karensen markeras "upprepad från förra veckan"
- DoD: enhetstest för automatisk antagning, karens, recept som byttes bort och en karens som ger vika

**T1-4 Byt enskild rätt i menyn (S)**
- AC: en dag kan bytas mot ett annat recept, slumpat eller valt, och recept med karens visas men kan väljas · bara den dagen lämnar sin sats · byts tillagningsdagen flyttas tillagningen till nästa dag
- DoD: enhetstest · manuellt testat

**T1-5 Inköpslista med sammanslagning per vara (M)**
- AC: ingredienserna räknas per sats och skalas med antalet som äter delat med portionsantalet · sammanslagning per vara · metriska enheter räknas om, och styck och vikt hålls isär · listan följer menyn, men bockade varor ligger kvar · Restdag och Ingen middag ger inga varor · bockstatusen sparas i databasen
- DoD: test med överlappande varor och med skalning

**T1-6 UI: receptlista och receptvy (M)**
- AC: lista med namn, kategori, tid och märkningar · detaljvy · mobil först
- DoD: testat i mobilbredd

**T1-7 UI: skapa, redigera och ta bort recept (M)**
- AC: formuläret följer receptmallen, med portionsantal och märkningar · ingredienser väljer en vara eller skapar en ny · fungerar med mobiltangentbord
- DoD: ett recept skapat, ändrat och raderat hela vägen

**T1-8 Import av befintliga Markdown-recept (M)**: två format (det äldre med `**Ingredienser**`/`**Gör såhär**`, det nyare med `**N portioner**` och kursiva mängder).
- AC: båda formaten tolkas · `tags` mappas till märkningar och kategori · saknas portionsantal sätts 4 och receptet flaggas · ingredienser mappas till varor · rader som inte går att tolka flaggas · körningen kan upprepas utan dubbletter
- DoD: minst ungefär 20 huvudrätter är inlagda · märkningarna Lätt, Håller, Barnvänlig och Helgmat är satta · det finns **minst 2 fiskrätter som är barnvänliga och håller**, och tillräckligt många kött- eller kycklingrätter som är barnvänliga och håller för den korta menyn
- **Förutsättning:** 64 av 67 filer i `./import` är tomma och måste kopieras om.

**T1-9 UI: veckomeny och inköpslista (M)**
- AC: perioden visas dag för dag, med barndag eller barnfri dag och förskolemat · satserna och tillagningsdagen syns · dagbeslut per dag · dagtypen kan överstyras, inköpsdagen flyttas och förskolefria dagar markeras · knapparna "generera ny", "byt rätt" och "anta meny" fungerar · menyn visar om den är ett förslag eller antagen · inköpslistan kan bockas av · stora tryckytor
- DoD: genomkört i mobilbredd: generera → anta → öppna listan → bocka av

**T1-9b Dashboard-endpoint (S)**, *ny*. En kompakt endpoint, till exempel `/api/dashboard/today`, som Home Assistant kan läsa (se T2-10).
- AC: endpointen returnerar dagens och morgondagens middag (recept, Restdag eller Ingen middag), dagtyp, om det är tillagningsdag och om menyn är antagen · en kort sammanfattning ryms i högst 255 tecken, och detaljerna ligger i separata fält · servern räknar fram "i dag" i hushållets tidszon
- DoD: enhetstest för datumgränser (midnatt, inköpsdag, mellan två menyer)

**T1-10 Kopiera inköpslistan som text (S)**
- AC: listan kopieras eller delas som ren text, grupperad, utan bockade varor
- DoD: testat på telefonen

## Fas 1B: barnens val, nödlösningar och baslistan (M1B)

**T1-11 Barnens val (S)**
- AC: barnens val görs bara i menyer med minst två barndagsblock, i helgblocket och aldrig i fiskblocket · menyn föreslår ett barnvänligt recept utan karens, med förslagsvikterna · barnen kan välja vilket barnvänligt recept som helst, även ett med karens · valet kan göras innan menyn genereras eller efteråt
- DoD: enhetstest för placering och val som går förbi karensen · manuellt genomkört

**T1-12 Nödlösningar (S)**
- AC: recept kan märkas som nödlösning · en egen vy nås med ett tryck · en nödlösning kan bytas in mot en dag, och bara den dagen lämnar satsen · en nödlösning lägger aldrig något på inköpslistan
- DoD: testat med minst tre märkta recept, även för fallet att barnen kommer med kort varsel

**T1-13 Fast baslista (S)**
- AC: baslistan kan redigeras · den visas som en egen grupp och slås aldrig ihop med receptens ingredienser · bockstatusen nollställs när en ny veckomeny börjar
- DoD: genomkört från mobilen

## Fas 2: hemmadrift, nätverk och backup (M2)

**T2-1 Produktionsklar Compose på NUC:en (M)**
- AC: restart-policyn är unless-stopped · loggrotation · healthchecks · hemligheter i .env på värden · beständig volym · JVM:ens minne är avstämt mot RAM · Caddy routar enligt arkitekturen
- DoD: omstart och krasch är testade · dokumenterat

**T2-2 Stabil adress (S)**: DHCP-reservation och ett lokalt namn.
- AC: IP-adressen är stabil · namnet går att slå upp från telefonen
- DoD: verifierat efter omstart

**T2-3 Åtkomst från telefonen (S)**
- AC: appen öppnas via namnet · bara Caddy är exponerad
- DoD: testat på hemmets wifi

**T2-4 Enkelt åtkomstskydd (S)**
- AC: delat lösenord via basic auth · beslutet om gästnät är dokumenterat
- DoD: oinloggad åtkomst ger 401

**T2-5 Koppling till Google Drive för backup (S)**
- AC: rclone fungerar från NUC:en · token ligger utanför git · OAuth-appen är i produktionsläge
- DoD: fungerar fortfarande efter en vecka

**T2-6 Nattlig databasbackup (M)**
- AC: schemalagd · filnamn med datum · retention definierad · beslutet om kryptering är dokumenterat
- DoD: ett helt dygn har körts och filen finns på Drive

**T2-7 Återställningstest (S)**
- AC: återställning till en tom Postgres · recept, varor, menyer (både förslag och antagna) med satser, inköpslistan och hushållsinställningarna (vårdnadsmönster, överstyrningar, förskolemat, förskolefria dagar, kategorimål, förslagsvikter, baslistan) finns med · körbar rutin
- DoD: genomfört på riktigt

**T2-8 Backupövervakning (S)**
- AC: tiden för senaste lyckade backup syns · ett misslyckande syns
- DoD: ett provocerat fel har upptäckts

**T2-9 Drift- och deploydokumentation (S)**
- AC: uppdatering, rollback och återställning · följbar utan förkunskaper
- DoD: testkörd

**T2-10 Veckomenyn i Home Assistant (S)**, *ny*. En REST-sensor i Home Assistant läser T1-9b och visar menyn på en dashboard hemma. Integrationen bara visar menyn, och inget styrs från HA.
- AC: HA läser endpointen via Caddy · inloggningen är löst utan att resten av appen öppnas, till exempel med en egen token för just den endpointen eller med att bara HA:s IP-adress släpps igenom · beslutet är dokumenterat tillsammans med T2-4 · ett dashboardkort visar dagens och morgondagens middag och dagtyp
- DoD: kortet visas i HA, och sensorn klarar omstart av både appen och HA
- *Notera:* ett iframe-kort ingår inte. Det kräver HTTPS (B-3) om HA nås via HTTPS.

## Fas 3: skafferi, preferenser och vardagsstöd

**T3-1 CRUD för skafferiet (M)**, kopplad till varuregistret.
**T3-2 UI: skafferi (M)**
**T3-3 Allergi- och preferensfiltrering (S)**
**T3-4 Skafferimedveten meny och inköpslista (M)**
**T3-5 Mjuk nedviktning utöver karensen (S)**, *ändrad*. Recept som har använts de senaste veckorna, utöver den föregående menyn, får lägre vikt men utesluts inte. Bygger på historiken med antagna menyer från T1-3d.
**T3-7 Föreslagna restdagar (S)**: appen lägger in restdagar automatiskt utifrån barndagsschemat.
**T3-8 Lovperioder (S)**, *ny, valfri*: förskolefria perioder läggs in i förväg, om det blir tjatigt att markera dagarna en och en.

## Fas 4: LLM (via API) och väder

Påbörjas efter M2.

**T4-1 Claude som LLM-provider (S)**: ett providergränssnitt med en implementation mot Anthropic och en mock. Kostnaderna loggas.
**T4-2 Menygenerering via LLM (M)**: respekterar samma regler som T1-3–T1-3d och T1-11, och faller tillbaka på den regelbaserade menyn.
**T4-3 Väder från Open-Meteo (M)**
**T4-4 Utvärdera menykvaliteten (S)**

## Fas 5: RAG

**T5-1 Välj embeddingmodell (S)** · **T5-2 Embeddings för recept (M)** · **T5-3 Semantisk receptsökning (M)**

## Fas 6: agentverktyg

**T6-1 import_recipe_from_url (M)** · **T6-2 Spike: Apple Påminnelser (S)** · **T6-3 Export till Påminnelser (M)** · **T6-4 Agentorkestrering (L)** · **T6-5 Arkitekturdiagram (S)**

AC och DoD för Fas 3–6 är oförändrade sedan [v2.5](./projektplan-v2.5.md), utom där det står *ändrad* eller *ny*.

## Backlog

- **B-1 Streckkodsskanning via Open Food Facts (M)**
- **B-2 Åtkomst utanför hemmet (M)**, uppskjuten
- **B-3 HTTPS på hemnätet och installation som app (S)**
- **B-4 Dubbelsats-tips (S)**: en flagga för att frysa in, som inte ska blandas ihop med Sats eller Håller
- **B-5 Inköpslistan som att göra-lista i Home Assistant (M)**: appen synkar inköpslistan till en att göra-lista i HA. Med fjärråtkomst till HA kan den ersätta B-2 och T6-2–T6-3. Den blir aktuell om HA-integrationen ska göra mer än att visa menyn.

## Öppna frågor

- **Förskolemat som hårt eller mjukt villkor:** ska undvikandet av förskolans kategori kunna ge vika när inget recept passar, och i så fall var i ordningen?
- **Kategorimål för barnfria dagar:** vilka siffror ska gälla, till exempel minst en vegetarisk sats?
- **Java-ramverk och byggverktyg (T0-1).**
- **Importen (T1-8):** kopiera om de 64 tomma receptfilerna.
- **RAM i NUC:ens virtuella maskin (T2-1).**
- **Tempo:** följ upp efter T1-3c.

Storlekar: S = liten, M = medium, L = stor.
