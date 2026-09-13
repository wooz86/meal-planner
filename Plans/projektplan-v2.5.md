# Måltidsplaneraren: projektplan (v2.5)

Uppdaterad 2026-11-29 efter en genomgång av domänmodellen. Begreppen finns i [`CONTEXT.md`](../CONTEXT.md) och teknikvalet i [ADR 0001](../docs/adr/0001-java-istallet-for-go.md). Utgångspunkten är densamma som tidigare. Appen ska fungera i vardagen så tidigt som möjligt. Den körs lokalt hemma, säkerhetskopieras till Google Drive och nås från telefonens webbläsare över det lokala nätverket. AI, RAG och agentverktyg byggs ovanpå en bas som redan fungerar, inte före den.

## Ändringar sedan v2.4

- **Satser:** ett recept lagas i en sats som kan räcka till flera menydagar. En sats gäller bara dagar av samma dagtyp och ligger alltid inom en och samma veckomeny. Inköpslistan räknas per sats. Bara recept märkta **Håller** får ingå i en sats som räcker mer än en dag.
- **Dagbeslut:** varje menydag är exakt ett av *Recept*, *Restdag* eller *Ingen middag*. Ordet "rester" ersätts av Restdag, och "hoppa över" ersätts av Ingen middag.
- **Ätande och portionsantal:** recepten får ett portionsantal. Antalet som äter följer dagtypen, 3 på en barndag och 1 på en barnfri dag, och kan ändras för en enskild dag.
- **Barnfria dagar:** de väljer bara bland recept märkta **Lätt**. Som standard planeras en lätt sats som räcker flera dagar.
- **Barndagar:** de väljer bara bland recept märkta **Barnvänlig**, och lätta recept får ingå. Kategorimålet är exakt en fisksats per veckomeny. Teman gäller bara på barndagar.
- **Vårdnadsmönster:** mönstret är generellt (2-2-3, 5-2-5-2 eller 7-7) och har ett datum från vilket det gäller. Ett nytt mönster kan alltså ersätta det gamla när barnen blir äldre.
- **Inköpsdag och veckomeny:** inköpsdagen bestäms av mönstrets inköpsregel. För 2-2-3 är det söndag, eller måndag om söndagen är en barndag. En veckomeny gäller från en inköpsdag till dagen före nästa, och med 2-2-3 växlar den mellan 6 och 8 dagar. Inköpsdagen kan flyttas manuellt en enskild vecka.
- **Varuregister:** varje ingrediens pekar på en vara. Inköpslistan slår ihop ingredienserna per vara, men mängder i styck och i gram hålls isär.
- **Baslistan:** den flyttas från Fas 3 till Fas 1B och heter nu T1-13.
- **Restdag (T3-7):** den blir mindre, eftersom Restdag redan finns som dagbeslut i M1. Kvar i Fas 3 är att appen föreslår restdagar automatiskt.
- **Importen (T1-8):** den läser två Markdown-format och sätter 4 portioner med en flagga när portionsantal saknas. Bara recept märkta `huvudrätt` kan väljas till en meny.
- **Barnens val:** barnen gör ett gemensamt val per veckomeny. Det läggs helst på en barndag utan tema och går före temat om de hamnar på samma dag.
- **Täta schemaändringar har prövats.** Barndagarna ändras med kort varsel ungefär en gång i månaden. Det hanteras med överstyrning, byte av rätt, nödlösningar, Restdag och Ingen middag. Modellen ändras alltså inte för det.

## Beslut från intervjuerna

### Planläge och tid

- **Nuläge:** inget är byggt ännu, så allt börjar i Fas 0.
- **Tid:** ungefär 1–2 timmar i veckan. Planen består därför av små steg som går att avsluta på en kväll.
- **Största smärtan:** veckomenyn och inköpslistan. Det är dem v1 ska lösa.
- **MVP:** recept, en veckomeny som följer barndagsschemat och teman, och en sammanslagen inköpslista. Den körs först på laptopen (M1).
- **Ordning efter MVP:** först barnens val, nödlösningar och baslistan (Fas 1B), sedan drift och backup (Fas 2), och först därefter skafferi och AI.
- **AI/LLM/RAG:** får vänta till efter M2. Ingen tidig LLM-spik.
- **Inköpslistan i butiken (B-2):** i v1 räcker det att kopiera eller dela listan som text.
- **Receptbiblioteket:** de recept som finns är Markdown-filer i `./import` och importeras med ett skript (T1-8).

### Teknikval (2026-11-28, se ADR 0001)

- **Backend:** Java i stället för Go.
- **Frontend:** React som Vite-app (SPA). Caddy serverar de byggda filerna i drift.
- **Standardval som kan ändras i T0-1:** Spring Boot, Maven eller Gradle, Flyway och JUnit 5.

### Domänmodell (2026-11-29)

Alla begrepp är definierade i [`CONTEXT.md`](../CONTEXT.md). De viktigaste reglerna:

| Dagtyp | Som äter | Väljer bland | Standard | Teman | Kategorimål |
|---|---|---|---|---|---|
| Barndag | 3 | Barnvänliga huvudrätter | Recept | Ja | Exakt 1 fisk per veckomeny, övriga mål ställbara |
| Barnfri dag | 1 | Lätta huvudrätter | Lätt sats som räcker flera dagar | Nej | Egna, ställbara |

### Utanför omfånget

- **Frysinventarie**, alltså portioner, datum och koppling till menyn, är bortvalt helt. Dubbelsats-tipset (B-4) är bara en flagga på receptet.
- **Näringsbedömning:** systemet varierar kategorierna, men det bedömer inte hur näringsriktigt ett recept är.
- **Barnen som personer:** barnens val görs gemensamt, och barnen finns inte som enskilda personer i modellen.

## Tidsrealism (att flagga)

Före M1 finns ungefär 18 tickets (Fas 0: 6, Fas 1: 12). Därefter kommer 3 i Fas 1B och 9 i Fas 2. Med 1–2 timmar i veckan blir det grovt räknat 3–4 månader till M1 och 6–7 månader till M2. Uppskattningen är mycket osäker.

Satser, inköpsregeln och skalningen efter antal som äter gör T1-2b, T1-3 och T1-5 större än i v2.4. T1-2b och T1-3 räknas nu som M. Byte till Java bör korta enskilda tickets, men det är inte mätt.

- Fas 0 är slimmad, och Caddy införs först i Fas 2.
- M1 är första tillfället då familjen kan använda appen.
- Backup och återställningstest (T2-5–T2-7) får inte tummas på.
- **Om M1 drar iväg skjuts T1-3b (teman) först till Fas 1B.** Därefter kan kategorimålen förenklas till att bara gälla fisk på barndagar.

**Omprövningspunkt:** efter T1-3 (veckomenyn) omskattas tempot och omfånget justeras.

## Förutsättningar

- **Stack:** Java-backend och React-frontend (Vite).
- **Databas:** Postgres med pgvector, lokalt i Docker och med en volym på värden.
- **Drift:** NUC:en (Proxmox) efter MVP (Fas 2). Utvecklingen sker på laptopen.
- **Åtkomst:** Caddy är den enda ingången på hemnätet, från Fas 2. Den serverar React-bygget och skickar /api vidare till Java-API:t.
- **Backup:** nattlig pg_dump som rclone skickar till Google Drive. Återställningen testas.
- **LLM:** Anthropic API. Embeddings hämtas från ett externt API (T5-1). Utan nätverk eller nyckel faller appen tillbaka på den regelbaserade menyn.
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
- Hushållet använder appen på hemmets wifi. I butiken används den kopierade inköpslistan (T1-10).
- Appen nås inte utifrån, och ingen port öppnas mot internet.
- När AI-funktioner används skickas receptdata till externa API:er, och varje anrop kostar.
- Vårdnadsmönstret är regelbundet och kan beskrivas med ett startdatum. Avvikelser hanteras med överstyrningar. Barndagarna ändras med kort varsel ungefär en gång i månaden.
- NUC:ens virtuella maskin har tillräckligt med RAM för JVM:en och Postgres. Det kontrolleras i T2-1.

## Milstolpar

- **M1 (slut på Fas 1, MVP):** hela grundflödet fungerar på laptopen och är testat i mobilbredd. Recepten är importerade. Menyn följer barndagsschemat, inköpsregeln, satserna och teman. Den första riktiga veckomenyn och inköpslistan kan göras.
- **M1B (slut på Fas 1B):** barnens val, nödlösningar och baslistan fungerar.
- **M2 (slut på Fas 2):** v1 används på riktigt. Den kör på NUC:en, nås från telefonen, och backupen till Google Drive är återställningstestad.

## Prioriterad ordning

1. Fas 0 (slimmad) → Fas 1 → M1
2. Fas 1B → M1B
3. Fas 2 → M2
4. Fas 3 (skafferi, preferenser, historik, förslag på restdagar)
5. Fas 4–6 (LLM, RAG, agenter)
6. Backlog (B-1 – B-4)

---

## Fas 0: grund (slimmad)

**T0-1 Java-skelett (S)**: ett Spring Boot-projekt (om du inte väljer något annat), mappstruktur och en hälsoendpoint.
- AC: bygg- och ramverksval nedskrivna i README · /api/health svarar 200 · strukturen är commitad
- DoD: bygget fungerar · README beskriver hur man startar lokalt

**T0-2 Compose-skelett (M)**: tjänsterna db (pgvector-image) och api (Java). Frontenden körs med Vites dev-server på laptopen. Konfigurationen ligger i .env.
- AC: `docker compose up` startar db och api från en ren checkout · multi-stage build eller Jib för api · JVM:ens minne begränsat · hemligheter ligger inte i git
- DoD: verifierat på en ren maskin · dokumenterat i README

**T0-3 Lokal Postgres med pgvector (S)**
- AC: pgvector-extensionen är aktiverad · data ligger på en namngiven volym och finns kvar efter down/up · Java når databasen
- DoD: anslutningen är verifierad från Java · en testrad finns kvar efter omstart

**T0-4 Migrationsverktyg (S)**: Flyway eller motsvarande.
- AC: migrationer körs via verktyget, automatiskt vid start eller med ett kommando · vid fel stoppas starten tydligt
- DoD: kan köras om utan krasch · dokumenterat

**T0-5 Schema för recept och varor (M)**, *ändrad*. Receptmallen innehåller metriska enheter, total_time_min, **portionsantal**, valfria EU-näringsvärden, kategori (bara för huvudrätter), **märkningar**, ingredienser och instruktioner. Ett **varuregister** finns, och varje ingrediens pekar på en vara och har mängd, enhet och en valfri beskrivning som "hackad". Manuellt inlagda och LLM-genererade recept behandlas likadant.
- AC: schemat är granskat mot receptmallen och `CONTEXT.md` · ett testrecept med ingredienser som pekar på varor skapas och läses via SQL · märkningar (huvudrätt, barnvänlig, barnfavorit, lätt, håller, nödlösning, fria tema-etiketter) kan läggas till utan att befintliga rader behöver migreras · embeddings-kolumnen väntar till Fas 5
- DoD: migrationen är körd · schemat är dokumenterat

**T0-6 React-skelett (S)**: Vite + React (TypeScript om du vill). Dev-servern proxar /api.
- AC: en sida anropar /api/health via proxyn och visar svaret
- DoD: bygget fungerar · körs mot det lokala Java-API:t

## Fas 1: grundfunktioner (M1 = MVP)

**T1-1 CRUD-endpoints för recept (M)**
- AC: POST/GET/PUT/DELETE enligt receptmallen · ingredienser kopplas till varor (en ny vara skapas om den saknas) · tydligt fel vid ogiltig indata
- DoD: enhetstester för lyckade och felaktiga fall · manuellt testat · granskad

**T1-2 Kategorier och märkningar (S)**, *ändrad*.
- AC: kategorin är begränsad till kött/kyckling/fisk/vegetarisk och krävs bara för huvudrätter · filtrering i API:t på kategori och märkning (huvudrätt, barnvänlig, lätt, håller)
- DoD: alla fyra kategorier och märkningarna är testade · migrationen är körd

**T1-2b Barndagsschema, vårdnadsmönster och inköpsdag (M)**, *ändrad, var S*. En hushållsinställning med ett eller flera **vårdnadsmönster**. Varje mönster är en upprepad följd av block, till exempel 2-2-3, 5-2-5-2 eller 7-7, och har ett datum från vilket det gäller och en **inköpsregel** (önskad veckodag och en reservdag). Enskilda dagar kan överstyras, och inköpsdagen kan flyttas en enskild vecka.
- AC: API:t returnerar dagtyp (barndag/barnfri dag, definierat av var barnen äter middag) för ett valfritt datumintervall · det mönster som senast har börjat gälla styr · en överstyrning väger tyngre än mönstret · API:t returnerar inköpsdagarna och perioderna för veckomenyerna i ett intervall · en flyttad inköpsdag gäller · ogiltiga mönster och datum avvisas tydligt
- DoD: enhetstest över minst fyra veckor med 2-2-3, inklusive perioder på 6 och 8 dagar, byte till 7-7 mitt i intervallet, överstyrning och flyttad inköpsdag

**T1-3 Regelbaserad veckomeny med satser (M)**, *ändrad*. Ingen LLM. Menyn täcker perioden från en inköpsdag till dagen före nästa. Varje menydag får ett **dagbeslut** (Recept/Restdag/Ingen middag). Recepten grupperas i **satser**.
- AC: barndagar väljer barnvänliga huvudrätter, och barnfria dagar väljer lätta huvudrätter · antalet som äter följer dagtypen och kan ändras per dag · en sats täcker bara sammanhängande dagar av samma dagtyp, ligger inom menyn och räcker bara mer än en dag om receptet håller · barnfria dagar blir som standard så få lätta satser som möjligt · i en meny som är längre än sju dagar ingår sista dagen som standard i en sats som lagas dagen före · kategorimålen gäller per dagtyp, med exakt en fisksats per veckomeny på barndagar, och eftersträvas utan att ge fel när biblioteket är glest · en dag kan sättas till Restdag eller Ingen middag · menyn sparas och kan hämtas igen
- DoD: enhetstest för satsbildningen, kategorimålen och dagtyperna · testat med både normalt och glest bibliotek och med menyer på 6 och 8 dagar

*Omprövningspunkt: omskatta tempot efter den här ticketen.*

**T1-3b Teman per veckodag (S)**, *ändrad*. Fasta och valfria teman per veckodag, som pekar på en märkning (*taco*, *pasta*) eller en kategori (fisk). Ett tema gäller bara när dagen är en barndag.
- AC: ett tema kopplas till en veckodag och kan vara tomt · menyn följer temat när det finns ett matchande barnvänligt recept, och annars används vanlig fördelning utan fel · teman ignoreras på barnfria dagar · teman kan ändras utan kodändring
- DoD: enhetstest med och utan matchande recept och för ett tema på en barnfri dag
*Om M1 drar iväg kan den här ticketen skjutas till Fas 1B. Rotation av teman ingår inte.*

**T1-4 Byt enskild rätt i menyn (S)**, *ändrad*.
- AC: en dag kan bytas mot ett annat recept (slumpat eller valt) · bara den dagen lämnar sin sats · byts tillagningsdagen flyttas tillagningen till nästa dag i satsen · resten av menyn ändras inte
- DoD: enhetstest, inklusive byte av tillagningsdagen · manuellt testat

**T1-5 Inköpslista med sammanslagning per vara (M)**, *ändrad*.
- AC: ingredienserna räknas per sats och skalas med antalet som äter delat med receptets portionsantal · sammanslagningen sker per vara · metriska enheter räknas om (g/kg, dl/l, msk/tsk/krm) · styck och vikt för samma vara hålls isär som delrader · listan följer menyn som den ser ut nu, men bockade varor ligger kvar · Restdag och Ingen middag ger inga varor · bockstatusen sparas i databasen så att alla enheter ser samma lista
- DoD: test med överlappande varor (g och kg, styck och g) och med skalning · enhetstest för logiken

**T1-6 UI: receptlista och receptvy (M)**
- AC: lista med namn, kategori, tid och märkningar · detaljvy med ingredienser och instruktioner · tomma och laddande tillstånd hanteras · mobil först
- DoD: testat i mobilbredd · fungerar mot det riktiga API:t

**T1-7 UI: skapa, redigera och ta bort recept (M)**
- AC: formuläret följer receptmallen, inklusive portionsantal och märkningar · ingredienser väljer en vara eller skapar en ny · valideringen visas begripligt · fungerar med mobiltangentbord
- DoD: testat i mobilbredd · ett recept skapat, ändrat och raderat hela vägen

**T1-8 Import av befintliga Markdown-recept (M)**, *ändrad*. Recepten ligger i `./import`. Det finns två format:
- *Äldre:* YAML-frontmatter med `tags`, sedan `**Ingredienser**` med punktlista, ibland underrubriker som "Sås:", och `**Gör såhär**` med punktlista. Portionsantal saknas.
- *Nyare:* frontmatter med `tags`, en beskrivning, `**N portioner**`, mängder i kursiv stil (`- *400 g* spaghetti`) och numrerade steg.
- AC: skriptet läser alla .md-filer i katalogen · båda formaten tolkas · `tags` mappas till märkningar (`huvudrätt` → Huvudrätt, `barnvänligt` → Barnvänlig, `vegetariskt`/`kött`/… → kategori) · `favorit` behålls som fri märkning · saknas portionsantal sätts 4 och receptet flaggas · ingredienser mappas till varor · enheter normaliseras (dl, msk, tsk, krm räknas som metriska) och rader som inte går att tolka flaggas · recept som inte gick att tolka rapporteras i stället för att hoppas över tyst · skriptet kan köras om utan dubbletter
- DoD: minst ungefär 20 huvudrätter är inlagda och alla fyra kategorier finns med · märkningarna Lätt och Håller är satta på relevanta recept · veckomenyn ger varierade resultat
- **Förutsättning:** 64 av 67 filer i `./import` är tomma (0 byte), troligen iCloud- eller Obsidian-filer som inte var nedladdade. De måste kopieras om.

**T1-9 UI: veckomeny och inköpslista (M)**, *ändrad*.
- AC: menyn visar perioden dag för dag och markerar tydligt barndagar och barnfria dagar · satserna syns, så att det framgår vilka dagar som hör ihop och vilken som är tillagningsdagen · varje dag har sitt dagbeslut (Recept/Restdag/Ingen middag) · dagtypen kan överstyras och inköpsdagen flyttas · temat visas på barndagar · "generera ny" och "byt rätt" fungerar · inköpslistan visar grupperade varor som kan bockas av · stora tryckytor
- DoD: manuellt genomkört i mobilbredd: generera meny → öppna listan → bocka av

**T1-10 Kopiera inköpslistan som text (S)**
- AC: en knapp kopierar listan som ren text, eller öppnar delningsarket, med en vara per rad och grupperad · bockade varor tas inte med
- DoD: testat på telefonen genom att klistra in i Anteckningar eller Påminnelser

## Fas 1B: barnens val, nödlösningar och baslistan (M1B)

**T1-11 Barnens val (S)**, *ändrad*.
- AC: recept kan märkas som barnfavorit (bara barnvänliga recept) · menyn reserverar en barndag per veckomeny för barnens gemensamma val, helst en barndag utan tema · hamnar valet på en dag med tema gäller valet · utan barnfavoriter faller menyn tillbaka på en vanlig dag · valet kan göras i UI:t innan menyn genereras
- DoD: enhetstest för reservationen med och utan favoriter och med och utan teman · manuellt genomkört

**T1-12 Nödlösningar (S)**
- AC: recept kan märkas som nödlösning · en egen vy nås med ett tryck från menyn · en knapp byter in en nödlösning mot en dag, och bara den dagen lämnar sin sats · en nödlösning lägger aldrig något på inköpslistan · funktionen kräver inte skafferiet (Fas 3)
- DoD: testat med minst tre märkta recept · manuellt genomkört, även för fallet att barnen kommer med kort varsel

**T1-13 Fast baslista (S)**, *flyttad från T3-6*. Basvaror (mjölk, bröd, ägg, frukt med mera) visas som en egen grupp på inköpslistan som kan bockas av.
- AC: baslistan kan redigeras · den visas som en egen grupp · den slås aldrig ihop med receptens ingredienser, så samma vara kan stå både där och bland ingredienserna · bockstatusen nollställs när en ny veckomeny börjar
- DoD: manuellt genomkört från mobilen

## Fas 2: hemmadrift, nätverk och backup (M2)

**T2-1 Produktionsklar Compose på NUC:en (M)**: Docker i en virtuell maskin eller LXC på Proxmox. Caddy blir den enda ingången.
- AC: restart-policyn är unless-stopped · loggrotation · healthchecks · hemligheter i .env på värden · databasvolymen ligger på beständig lagring · JVM:ens minne är begränsat och avstämt mot den virtuella maskinens RAM · Caddy routar enligt målarkitekturen
- DoD: omstart av den virtuella maskinen och krasch av en enskild container är testade · verifierat via Caddy · dokumenterat

**T2-2 Stabil adress (S)**: DHCP-reservation och ett lokalt namn (mDNS, till exempel mealplanner.local, eller router-DNS).
- AC: IP-adressen ändras inte vid omstart · namnet går att slå upp från telefonen
- DoD: verifierat efter omstart · dokumenterat

**T2-3 Åtkomst från telefonen (S)**
- AC: appen öppnas via namnet · Caddy är den enda exponerade porten · ingen portforwarding
- DoD: testat på telefonen på hemmets wifi, även efter att telefonen har varit utanför nätet

**T2-4 Enkelt åtkomstskydd (S)**
- AC: ett delat lösenord via basic auth i Caddy · beslutet om att separera gästnätet är dokumenterat
- DoD: oinloggad åtkomst ger 401 · telefonen kan spara inloggningen

**T2-5 Koppling till Google Drive för backup (S)**: en rclone-remote mot en egen mapp, med en egen OAuth-klient i produktionsläge.
- AC: `rclone lsd` mot Drive fungerar från NUC:en · token ligger utanför git · inställningen är dokumenterad
- DoD: fungerar fortfarande efter minst en vecka

**T2-6 Nattlig databasbackup (M)**: `pg_dump -Fc`, komprimering och rclone till Drive.
- AC: körningen är schemalagd · filnamnen innehåller datum · retention definierad (till exempel 14 dagliga och 8 veckovisa) · beslutet om kryptering är dokumenterat
- DoD: ett helt schemalagt dygn har körts och filen finns på Drive

**T2-7 Återställningstest (S)**
- AC: den senaste dumpen återställs i en tom Postgres · recept, varor, menyer med satser, inköpslistan och hushållsinställningar (vårdnadsmönster, överstyrningar, teman, kategorimål, baslistan) finns med · stegen finns som en körbar rutin
- DoD: genomfört på riktigt och upprepat efter varje större schemaändring

**T2-8 Backupövervakning (S)**
- AC: tiden för senaste lyckade backup syns · en misslyckad körning syns
- DoD: ett avsiktligt fel har provocerats fram och upptäckts
*Om tiden är knapp tas den här ticketen sist i Fas 2, men den stryks inte.*

**T2-9 Drift- och deploydokumentation (S)**
- AC: steg för uppdatering, rollback och återställning · instruktionen går att följa utan förkunskaper
- DoD: instruktionen har testkörts en gång

## Fas 3: skafferi, preferenser och vardagsstöd

**T3-1 CRUD för skafferiet (M)**: saldot kopplas till varor i varuregistret.
- AC: POST/GET/PUT/DELETE · saldot kan justeras utan att posten raderas
- DoD: enhetstester · manuellt testat

**T3-2 UI: skafferi (M)**
- AC: lista, lägg till och justera mängd
- DoD: testat i mobilbredd

**T3-3 Allergi- och preferensfiltrering (S)**
- AC: recept märks med allergener och preferenser · menyn utesluter de som matchar
- DoD: testat med två inställningar

**T3-4 Skafferimedveten meny och inköpslista (M)**
- AC: recept som täcks av skafferiet prioriteras · inköpslistan drar av det som redan finns · fungerar med tomt skafferi
- DoD: testat med fullt och tomt skafferi

**T3-5 Två veckors historik med mjuk nedviktning (M)**
- AC: 14 dagars användning spåras · recept som använts nyligen viktas ned men utesluts inte · förutsättning för att teman ska kunna rotera
- DoD: testat med glest bibliotek

**T3-7 Föreslagna restdagar (S)**, *ändrad*. Restdag finns redan som dagbeslut. Här lägger appen in restdagar automatiskt utifrån barndagsschemat, till exempel före ett byte.
- AC: en inställning anger vilken dag som blir restdag, relativt schemat, eller stänger av funktionen · restdagen läggs in som dagbeslut när menyn genereras
- DoD: enhetstest med och utan restdag

## Fas 4: LLM (via API) och väder

Fas 4 påbörjas först efter M2.

**T4-1 Claude som LLM-provider (S)**: ett providergränssnitt i Java med en implementation mot Anthropic och en mock. Modellen väljs i konfigurationen när arbetet börjar.
- AC: nyckeln ligger i en miljövariabel · timeout och retry · svaren parsas till receptstrukturen · kostnaderna loggas
- DoD: testat mot det riktiga API:t · kostnaden per menygenerering är dokumenterad

**T4-2 Menygenerering via LLM (M)**: respekterar dagtyper, satser, Lätt och Barnvänlig, kategorimål, teman och barnens val.
- AC: kan växlas mot den regelbaserade menyn · vid fel används den regelbaserade menyn · genererade recept valideras innan de sparas
- DoD: felscenarierna är testade

**T4-3 Väder från Open-Meteo (M)**
- AC: vädret används som signal · ett uteblivet svar är inte kritiskt
- DoD: testat med två väderlägen

**T4-4 Utvärdera menykvaliteten (S)**
- AC: minst 5 fall är dokumenterade · en rekommendation är nedskriven
- DoD: beslutet om standardläge är dokumenterat

## Fas 5: RAG

**T5-1 Välj embeddingmodell (S)**
- AC: beslutet och motiveringen är nedskrivna · dimensionen är fastställd
- DoD: migrationen för vektorkolumnen och indexet är körd

**T5-2 Embeddings för recept (M)**
- AC: alla recept får embeddings · körningen kan upprepas utan dubbletter · vid API-fel görs ett nytt försök senare
- DoD: antalet är verifierat

**T5-3 Semantisk receptsökning (M)**
- AC: endpointen returnerar de mest lika recepten · resultaten är rimligt relevanta för tre testfrågor
- DoD: test · sökruta i UI:t

## Fas 6: agentverktyg

**T6-1 Verktyg: import_recipe_from_url (M)**
- AC: receptet struktureras enligt mallen · tre sajters struktur hanteras
- DoD: testat mot tre verkliga URL:er

**T6-2 Spike: inköpslistan till Apple Påminnelser (S)**
- AC: en väg är vald och motiverad · ett fungerande proof of concept finns
- DoD: beslutet är dokumenterat

**T6-3 Export till Påminnelser (M)**
- AC: varje vara blir en egen post · inga dubbletter
- DoD: verifierat manuellt

**T6-4 Agentorkestrering (L)**
- AC: meny → sammanslagning → export hela vägen · fel rapporteras tydligt
- DoD: end-to-end-test och ett felscenario är genomförda

**T6-5 Uppdatera arkitekturdiagrammet (S)**
- AC: diagrammet speglar driften, backupen och de externa API:erna
- DoD: sparat i ett redigerbart format

## Backlog

**B-1 Streckkodsskanning via Open Food Facts (M)**
**B-2 Åtkomst utanför hemmet (M)**, *uppskjuten*: till exempel Tailscale eller en PWA med offline-cache.
**B-3 HTTPS på hemnätet och installation som app (S)**
**B-4 Dubbelsats-tips (S)**: en flagga för recept som passar att dubblas och frysas in, utan lagerhantering. Den ska inte blandas ihop med Sats eller Håller.

## Öppna frågor

- **Java-ramverk och byggverktyg (T0-1):** Spring Boot? Maven eller Gradle?
- **Kategorimål (T1-3):** vilka siffror ska gälla, utöver exakt en fisksats på barndagar? Till exempel minst en vegetarisk sats på barnfria dagar?
- **Teman (T1-3b):** vilka teman per veckodag vill ni börja med?
- **Importen (T1-8):** kopiera om de 64 tomma receptfilerna.
- **RAM i NUC:ens virtuella maskin:** avgör JVM-inställningarna i T2-1.
- **Tempo:** följ upp efter T1-3.

Storlekar: S = liten, M = medium, L = stor.
