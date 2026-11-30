# Måltidsplaneraren

Ett hushålls planering av middagar: vilka recept som lagas vilka dagar, styrt av när barnen bor hemma, och vad som behöver handlas för det.

## Språk

Varje term har ett engelskt namn (_Engelska_) som används i kod, specar och issues. Ordlistan är källan för vad termen betyder.

### Recept

**Recept**:
En återanvändbar beskrivning av en rätt med ingredienser, instruktioner, tid och portionsantal.
_Engelska_: recipe
_Undvik_: Rätt, maträtt (när receptet som sådant avses)

**Huvudrätt**:
Ett recept märkt som middagsrätt. Det är bara huvudrätter som kan väljas till en veckomeny. Biblioteket innehåller även andra recept, som desserter, bröd och såser.
_Engelska_: main course
_Undvik_: Middagsrecept, maträtt

**Kategori**:
En huvudrätts huvudsakliga proteinslag, och exakt ett av: kött, kyckling, fisk, vegetarisk.
_Engelska_: category
_Undvik_: Typ, sort

**Barnvänlig**:
En märkning på en huvudrätt som säger att barnen äter den. Barndagar väljer bara bland barnvänliga huvudrätter.
_Engelska_: child-friendly
_Undvik_: Favorit (det betyder vuxnas favorit och påverkar inte menyn)

**Barnfavorit**:
En märkning på en barnvänlig huvudrätt som säger att barnen själva vill ha den. Den är starkare än Barnvänlig. När menyn föreslår recept för en barndag har en barnfavorit en större chans att väljas, enligt hushållets förslagsvikter.
_Engelska_: child favourite

**Förslagsvikt**:
Hur många gånger större chans ett recept med en viss märkning har att föreslås. Det finns en vikt för Barnfavorit (barndagar), en för Helgmat (helgblock) och en för *taco* (helgblock som börjar på en fredag). Varje vikt är en hushållsinställning, med 3 som standard, och vikterna läggs ihop när ett recept har flera märkningar. Ingen vikt gäller barnfria dagar.
_Engelska_: suggestion weight
_Undvik_: Favoritvikt, prioritet

**Lätt**:
En märkning på ett recept som säger att det är lågkalorimat, och som gör att receptet kan väljas en barnfri dag. Barnfria dagar väljer bara bland lätta huvudrätter, medan barndagar väljer bland barnvänliga huvudrätter, där lätta också kan ingå.
_Engelska_: light
_Undvik_: Diet, nyttigt, lågkalori (som term)

**Håller**:
En märkning på en huvudrätt som säger att rätten fortfarande är god dagen efter, till exempel en gratäng eller en gryta. Bara recept som håller får ingå i en sats som räcker till mer än en dag.
_Engelska_: keeps
_Undvik_: Värmbar, matlådevänlig

**Helgmat**:
En märkning på en huvudrätt som säger att den är lite godare och passar en helg med barnen. Den ger receptet högre vikt när menyn föreslår recept för ett helgblock.
_Engelska_: weekend food
_Undvik_: Festmat, fredagsmys

**Nödlösning**:
Ett recept märkt som alltid lagbart från det som normalt finns hemma, och som används när planen spricker.
_Engelska_: emergency meal
_Undvik_: Reservrätt, backup-recept

**Märkning**:
En etikett på ett recept, till exempel Lätt, Barnvänlig, Håller, Barnfavorit, Helgmat, Nödlösning eller en fri etikett som *taco* eller *pasta*. Ett recept kan ha flera märkningar.
_Engelska_: tag
_Undvik_: Tagg, flagga, etikett

**Portionsantal**:
Hur många personer ett recept räcker till som det är skrivet.
_Engelska_: serving count

### Hushåll

**Hushåll**:
De som äter middag hemma: en vuxen och två barn. Barnen bor där enligt barndagsschemat.
_Engelska_: household

**Ätande**:
Hur många som äter middag en viss menydag. Antalet följer av dagtypen (3 på en barndag, 1 på en barnfri dag) och kan ändras för en enskild dag.
_Engelska_: eaters

### Schema

**Barndagsschema**:
Hushållets regel för vilka dagar barnen äter middag hemma. Den består av ett eller flera vårdnadsmönster och av överstyrningar.
_Engelska_: household schedule
_Undvik_: Barnvecka, vårdnadsvecka

**Vårdnadsmönster**:
En upprepad följd av block med växlande dagtyp, till exempel 2-2-3, 5-2-5-2 eller 7-7, med ett startdatum och en inköpsregel. Ett visst datum styrs av det senaste mönstret som har börjat gälla.
_Engelska_: custody pattern
_Undvik_: Barnschema, växelschema

**Barndag**:
En dag då barnen enligt barndagsschemat äter middag hemma. Det är middagen som avgör, inte var barnen sover, så även en bytesdag följer den regeln.
_Engelska_: child day

**Barnfri dag**:
En dag då barnen enligt barndagsschemat inte äter middag hemma. Om inget annat har valts får den dagbeslutet Recept, med ett lätt recept i en sats som räcker till flera dagar.
_Engelska_: child-free day

**Barndagsblock**:
Sammanhängande barndagar inom en veckomeny. Ett barndagsblock lagas som exakt en sats.
_Engelska_: child-day block
_Undvik_: Barnperiod, barnhelg

**Helgblock**:
Ett barndagsblock som omfattar en lördag eller söndag. Om veckomenyn har barnens val hamnar det i helgblocket. Om ett helgblock som börjar på en fredag får *taco*, täcker tacosatsen bara fredagen och resten av blocket blir Restdag. Taco behöver då inte vara märkt Håller.
_Engelska_: weekend block
_Undvik_: Barnhelg

**Vardagsblock**:
Ett barndagsblock som inte är ett helgblock. Om veckomenyn behöver en fisksats för barnen läggs den i ett vardagsblock när det finns ett.
_Engelska_: weekday block

**Förskolemat**:
Den kategori som förskolan serverar till lunch en viss veckodag, enligt ett fast schema per veckodag. En dag där förskolan kan servera flera kategorier har ingen förskolemat och påverkar inte middagen. Ett barndagsblocks sats ska inte ha samma kategori som förskolematen på någon av blockets dagar, och förskolans fisk räknas in i barnens kategorimål för fisk.
_Engelska_: preschool lunch
_Undvik_: Skollunch, förskolemeny (när en enskild dags lunch avses)

**Förskolefri dag**:
En vardag som är markerad som att barnen inte äter lunch på förskolan, till exempel vid lov eller VAB. Förskolematen gäller inte den dagen.
_Engelska_: preschool-free day

**Överstyrning**:
Ett manuellt beslut om dagtypen för en enskild dag. Den väger tyngre än mönstret, till exempel vid semester eller byten.
_Engelska_: override

### Planering

**Veckomeny**:
Planen för menydagarna från en inköpsdag till och med dagen före nästa inköpsdag. Längden kan variera. Med 2-2-3 växlar den mellan 8 och 6 dagar.
_Engelska_: weekly menu
_Undvik_: Matsedel, plan

**Förslag**:
En veckomeny som ännu inte är antagen och som kan genereras om och ändras fritt.
_Engelska_: proposal
_Undvik_: Utkast

**Antagen veckomeny**:
En veckomeny som hushållet har bestämt sig för. Den antas med en knapp, och annars automatiskt dagen efter inköpsdagen. Bara antagna veckomenyer räknas i historiken.
_Engelska_: accepted menu
_Undvik_: Låst meny, fastställd meny

**Karens**:
Spärren som gör att menyn inte föreslår ett recept som ingick i föregående antagna veckomeny. Karensen gäller bara förslag. Ett recept som en person väljer själv, du eller barnen, får alltid väljas. Det som räknas är menyn som den såg ut när perioden tog slut, så ett recept som byttes bort får ingen karens. Om inget annat recept passar får karensen ge vika, och menyn visar då att receptet upprepas. Villkoren släpps i ordningen kategorimål, karens. Lätt och Barnvänlig släpps aldrig.
_Engelska_: cooldown
_Undvik_: Spärrtid

**Kategorimål**:
Önskat antal satser per kategori i en veckomeny, till exempel minst en fisk eller högst en kött. Ett mål eftersträvas men är aldrig ett krav. Barndagar och barnfria dagar har var sina kategorimål. För barndagar gäller exakt en fisk per veckomeny, och förskolans fisk på menyns barndagar räknas in. Om förskolan redan ger fisk innehåller menyn ingen fisksats för barnen.
_Engelska_: category target
_Undvik_: Fördelning, kvot

**Inköpsdag**:
Den dag då hushållet storhandlar och då en ny veckomeny börjar. Den bestäms av inköpsregeln i det vårdnadsmönster som gäller, och kan flyttas manuellt en enskild vecka.
_Engelska_: shopping day
_Undvik_: Handlingsdag

**Inköpsregel**:
Den del av ett vårdnadsmönster som anger en önskad veckodag för storhandling och en reservdag, som används när den önskade dagen är en barndag. För 2-2-3 är det söndag med måndag som reserv.
_Engelska_: shopping rule

**Menydag**:
En dag i veckomenyn med exakt ett dagbeslut.
_Engelska_: menu day

**Dagbeslut**:
Vad som gäller för middagen en menydag, och exakt ett av: Recept, Restdag eller Ingen middag. Barnens val och nödlösning beskriver hur receptet valdes och är inga egna dagbeslut.
_Engelska_: day decision

**Sats**:
Ett tillfälle då ett recept lagas, i en mängd som räcker till en eller flera menydagar. Ett recept ingår i högst en sats per veckomeny. Den kan bara räcka till fler än en dag om receptet håller. Menydagar med dagbeslutet Recept hör till en sats, och inköpslistan räknas per sats. En sats täcker bara menydagar av samma dagtyp och ligger helt inom en veckomeny. Den lagas på sin första menydag, som kallas tillagningsdag. Om en dag i satsen byts ut, lämnar bara den dagen satsen, och byts tillagningsdagen ut flyttas tillagningen till nästa dag i satsen.
_Engelska_: batch
_Undvik_: matlåda, dubbelsats (när en sats för flera dagar avses)

**Tillagningsdag**:
Den första menydagen i en sats, då rätten lagas.
_Engelska_: cooking day

**Restdag**:
Ett dagbeslut utan recept, då hushållet äter det som redan finns hemma i kyl och frys. Det kan gälla både en barndag och en barnfri dag.
_Engelska_: leftovers day
_Undvik_: Rester, rensdag, kylrensardag

**Ingen middag**:
Ett dagbeslut som innebär att ingen middag behövs hemma, till exempel för att man äter borta.
_Engelska_: no dinner
_Undvik_: Hoppa över, överhoppad dag

**Barnens val**:
Det barndagsblock i en veckomeny där barnen bestämmer rätten. Barnens val görs bara i veckomenyer som har minst två barndagsblock. Det läggs i helgblocket om det finns ett, och aldrig i det block som har veckans fisksats. Menyn föreslår ett barnvänligt recept utan karens och väger in förslagsvikterna. Barnen kan gemensamt välja ett annat, även ett med karens. Barnen finns inte som enskilda personer i modellen.
_Engelska_: children's choice

### Handla

**Vara**:
Det man köper i butiken, till exempel lök eller krossade tomater. Varor har ett eget register, och varje ingrediens i ett recept pekar på en vara.
_Engelska_: item
_Undvik_: Produkt, artikel

**Ingrediens**:
En rad i ett recept: en vara med mängd och enhet, och en valfri beskrivning som "hackad".
_Engelska_: ingredient

**Inköpslista**:
De ingredienser som veckomenyns satser kräver, sammanslagna per vara (mängder i olika slags enheter, som styck och gram, hålls isär) och delade av hushållet med gemensam bockstatus. Listan följer alltid menyn som den ser ut nu, men en vara som redan är bockad ligger kvar även om den inte längre behövs. En nödlösning lägger aldrig till något på listan.
_Engelska_: shopping list
_Undvik_: Handlingslista, shoppinglista

**Baslista**:
Hushållets fasta basvaror, till exempel mjölk, bröd och ägg, som ska fyllas på vid varje inköpsrunda. De visas som en egen grupp på inköpslistan och slås aldrig ihop med receptens ingredienser.
_Engelska_: staples list
_Undvik_: Stapelvaror, standardlista

## Utanför domänen

- **Frysinventarie**: portioner och datum i frysen modelleras inte (beslut 2026-11-28).
- **Tema**: menyn har inga teman per veckodag. Med ett barndagsblock per sats bestäms barnsatserna redan av fiskmålet och barnens val (beslut 2026-11-29).
