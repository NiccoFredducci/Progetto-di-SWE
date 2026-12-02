# Catalogo multimediale locale

Applicazione desktop Java per esplorare e organizzare un catalogo multimediale locale. Il progetto è concepito con un nucleo riutilizzabile per cataloghi generici e una specializzazione concreta per i film: nel nucleo gli elementi sono media collegati a file, le categorie sono sezioni e le persone associate sono autori/contributori; nell'applicazione specifica i media sono film e le sezioni sono generi.

Il lavoro privilegia modello di dominio, servizi, relazioni e persistenza. L'interfaccia serve a esplorare e verificare il sistema e non ne costituisce l'obiettivo principale.

Nel disegno approvato, tutti i profili condividono media, sezioni e autori; soltanto le preferenze appartengono al singolo profilo. Il dettaglio delle fasi è nella [roadmap](IMPLEMENTATION.md).

## Stato attuale

L’applicazione comprende gestione dei profili, consultazione e preferenze, gestione dei contenuti condivisi e riproduzione integrata.

- La selezione mostra schede verticali 3:4 con avatar circolari e una scheda con il simbolo +. Creazione e modifica condividono la stessa pagina; il nome è obbligatorio, la foto è facoltativa e il colore del segnaposto viene conservato separatamente dal percorso del file. La cancellazione richiede conferma e rimuove soltanto profilo e preferenze.
- Il programma usa `CatalogService` e gli adapter Hibernate/SQLite. L'avvio importa i profili JDBC precedenti e aggiorna in modo conservativo lo schema per consentire media senza autore.
- Il menu del catalogo apre i form di film e autori e il modale per creare un genere, anche associando opere esistenti. Dalla griglia Autori si apre la scheda delle opere e dei generi. La cancellazione confermata di un genere rimuove l'associazione ai film e conserva contenuti e preferenze.
- `CatalogService.browse` restituisce una proiezione generica del catalogo; `FilmCatalogController` specializza la consultazione per i film. La vista mostra preferiti personali e consigliati (se presenti), generi popolati, film senza genere e generi vuoti, con ordinamento alfabetico italiano. La ricerca filtra per titolo, autore e descrizione e li ordina per priorità di corrispondenza all'interno di ciascun genere.
- Le locandine verticali sono ritagliate a copertura o mostrate con titolo e colore di segnaposto stabile. I dettagli del film e la griglia degli autori permettono di alternare le preferenze personali tramite cuori.
- Il puntatore resta visibile: quando passa sopra un controllo, lo evidenzia; quando si sposta su un'area vuota, il bordo torna normale. Se nessun controllo è evidenziato, il primo tasto ripristina soltanto l'ultimo controllo senza eseguire il comando; i tasti successivi navigano, attivano o inseriscono testo. Se il controllo è già evidenziato dal mouse, il primo comando si esegue subito. I campi di testo conservano le frecce per il cursore. Chiudendo l'overlay, il focus torna al catalogo.
- La lente è interna alla barra di ricerca. Pulsanti, barra e campi per il nome del profilo e del genere hanno forma a pillola. I parametri grafici comuni sono in `UiMetrics`.

La suite di 45 test automatici passa. Su database isolati sono stati verificati i flussi dei profili, la creazione e cancellazione dei generi, la ricerca, i dettagli e le preferenze nell'interfaccia.


## Cosa installare

- **JDK 27, non solo JRE.** Il progetto usa Java 27 (`pom.xml`); serve quindi un JDK 27 per compilare ed eseguire. È possibile scaricare Eclipse Temurin dalla [pagina ufficiale delle release](https://adoptium.net/temurin/releases/). `javac` deve essere disponibile nel terminale. Java 27 è la versione stabile più recente disponibile al momento della scelta, ma non è una release LTS: riceve aggiornamenti fino a marzo 2027, quindi in seguito andrà rivalutato l'aggiornamento a una versione successiva.
- **Apache Maven 3.9.0 o successivo.** Il comando di avvio usa Exec Maven Plugin 3.7.0, che richiede Maven 3.9.0 e JDK 8 o successivo. Installazione e archivio sono disponibili nella [guida ufficiale Maven](https://maven.apache.org/install.html).
- **Dipendenze Java gestite da Maven.** Oltre al driver SQLite, il progetto dichiara Hibernate ORM 7.4.17.Final e il modulo `hibernate-community-dialects`. Non devi installarli manualmente: Maven li scarica al primo build. Hibernate 7.4 supporta Java 27; il dialetto SQLite è un modulo community con supporto best-effort e viene verificato dai test d'integrazione del progetto.
- **Font Lato (facoltativo).** L'interfaccia usa Lato quando è installato nel sistema; altrimenti usa il font sans-serif disponibile. Non è necessario installare il font per avviare l'applicazione.
- **Connessione Internet al primo avvio della build.** Maven deve scaricare il driver SQLite e i plugin dichiarati nel progetto; dopo il download, questi componenti restano nella cache locale di Maven.

Non serve installare SQLite separatamente: il driver JDBC dichiarato nel `pom.xml` crea e usa il file database locale. Il player usa OpenJFX 26 (`javafx-swing` e `javafx-media`): Maven scarica anche i moduli nativi della piattaforma. Non serve installare JavaFX a mano o un player esterno. La riproduzione è verificata su Windows con JDK 27; su altre piattaforme la disponibilità dei codec varia.

### Controllare Java e Maven

Apri un nuovo terminale PowerShell nella cartella del progetto ed esegui:

```powershell
java -version
javac -version
mvn -version
```

`javac` deve rispondere con la versione 27; se il comando non viene trovato, è installato solo un runtime o il percorso del JDK non è nel `PATH`. L'output di `mvn -version` mostra anche quale Java Maven sta usando: deve essere il JDK 27. Dopo aver installato o modificato il `PATH`, chiudi e riapri VS Code e i terminali.

## Compilare e avviare

Dalla cartella principale della repository, esegui:

```powershell
mvn clean compile exec:java
```

La prima esecuzione può richiedere qualche minuto per scaricare le dipendenze. La finestra dell'applicazione rimane aperta finché non viene chiusa.

## Eseguire i test

I test automatici usano JUnit 5 e Maven Surefire; non richiedono l'installazione separata di JUnit. Dalla cartella principale, con JDK 27 e Maven configurati come sopra, esegui:

```powershell
mvn clean test
```

Maven scarica le dipendenze di test al primo utilizzo. `clean` elimina gli artefatti generati in `target` e forza la ricompilazione. I 45 test correnti sono stati superati (8 dominio, 11 servizi, 10 controller/consultazione, 10 integrazione SQLite, 3 riferimenti video, 3 UI). Coprono campi e relazioni di dominio, persistenza e migrazioni, conteggi dei generi per autore, ricerca e ordinamento del catalogo.

La console mantiene il riepilogo standard di Maven/Surefire, senza stampe aggiuntive per ogni asserzione. I metodi di test hanno nomi descrittivi in italiano e descrizioni JUnit leggibili negli ambienti compatibili. I risultati dettagliati sono consultabili nei file generati in `target/surefire-reports/`; la relazione LaTeX collega i casi rilevanti alle regole e ai casi d’uso verificati.

## Utilizzo

1. All'avvio, la schermata mostra i profili salvati in una fila centrata. Frecce sinistra/destra spostano il focus; Tab e Invio consentono di raggiungere e attivare i controlli.
2. Seleziona un profilo per aprire la shell del catalogo. Dal menu del profilo puoi aprire le impostazioni oppure uscire e tornare alla selezione.
3. Premi la scheda «+» per aprire il form di creazione. Inserisci il nome obbligatorio; puoi caricare una foto oppure impostare il colore del segnaposto. Il form salva il profilo e torna alla selezione.
4. Dalle impostazioni puoi modificare nome e foto. «Rimuovi» elimina la foto selezionata e torna al segnaposto; «Cambia colore» seleziona il colore del segnaposto. La cancellazione del profilo è in fondo al form e richiede conferma.
5. Se premi indietro dopo aver modificato il form, conferma l'uscita per scartare le modifiche; se annulli, resti nel form con i dati inseriti.

Il nome vuoto viene rifiutato mantenendo i dati del form. Dalla shell puoi aprire i form di film/autore e l'elenco autori; per tornare al catalogo usa «Indietro». «Aggiungi genere» apre la sovrapposizione con il campo del nome a pillola, il comando «Indietro» in alto a sinistra e «Salva» in basso a destra. Inserisci il nome e premi «Salva». Il nome vuoto o equivalente a un genere esistente mostra un messaggio rosso sotto la barra. Esc con selezione attiva, «Indietro» o un clic sullo sfondo annullano senza conferma. La creazione e il rifiuto dei duplicati sono stati verificati dall'interfaccia e dopo riapertura del database. Chiudendo l'overlay si torna a navigare nel catalogo con mouse o tastiera.

### Consultare il catalogo

- L'app si apre a schermo intero senza bordi. Premi **F11** per passare alla finestra e viceversa. La schermata corrente conserva il proprio stato.
- Scorri con la rotella anche dai margini della pagina. Il catalogo mostra Consigliati se presenti, generi popolati in ordine alfabetico, Senza genere se contiene film, Preferiti se presenti e infine i generi vuoti in ordine alfabetico. Trascina orizzontalmente una locandina oppure usa Shift+rotella. I bordi sfumano dove il contenuto prosegue. Tab raggiunge i controlli. Sinistra e destra percorrono la riga, su e giù cambiano sezione.
- Digita nella barra di ricerca: tutti i termini devono corrispondere almeno parzialmente, ma l'ordine, maiuscole, accenti, spazi ripetuti e punteggiatura non contano. Priorità per campo: titolo, autore, descrizione, poi termini distribuiti fra campi diversi. A parità vale l'ordine alfabetico italiano. Non cerca i nomi dei generi. Preferiti, Consigliati, gruppi privi di risultati e tasti meno sono nascosti. Premi la X per ripristinare la vista completa.
- Clicca una locandina o aprila con Invio per consultare titolo, descrizione, autore e generi. Il cuore del film e quello accanto all'autore alternano le preferenze del profilo attivo. «Indietro» o Esc con selezione attiva chiudono i dettagli. Le sezioni Preferiti e Consigliati si aggiornano al ritorno. Premi Play sotto la locandina per aprire il player integrato.
- A ricerca inattiva, il tasto meno a destra di un genere apre la conferma di eliminazione. Confermando, la sezione scompare e tutti i suoi film perdono solo quell'associazione; quelli senza generi residui compaiono in Senza genere. Annullando non cambia nulla. Preferiti, Consigliati e Senza genere non sono eliminabili.
- Apri **Autori** in basso a destra e seleziona una tessera con clic o Invio. La scheda mostra la foto a sinistra e, a destra, nome, descrizione, film prodotti e generi. Ogni film conta in tutti i generi a cui appartiene. I generi sono ordinati per conteggio decrescente e poi per nome. Cuore e matita restano disponibili nella griglia e nel dettaglio.

### Demo di consultazione (facoltativa, senza modificare il catalogo reale)

Per provare l’applicazione senza toccare il catalogo reale, avvia la demo da terminale VS Code nella cartella del progetto:

```powershell
mvn -o -Pcatalog-demo test-compile exec:java
```

Se Maven non ha ancora tutte le dipendenze in cache, ometti `-o`. Il profilo Maven avvia la classe di prova con un nuovo file SQLite dentro `target/catalog-demo-*`, separato da `data/catalogo.db`. Contiene due profili (Ada e Bruno), nove film, cinque autori e cinque generi di esempio; `Zeta sole` include un MP4 sintetico H.264/AAC di 20 secondi; gli altri film sono volutamente senza file, così puoi provare il messaggio di errore. Non si installano dipendenze aggiuntive e i dati dimostrativi non vengono importati nel catalogo reale. Ogni avvio della demo costruisce un nuovo insieme di dati; `mvn clean` rimuove gli artefatti della demo in `target`.

1. Seleziona Ada: «Preferiti» contiene `Zeta sole`. Esci e seleziona Bruno: il catalogo condiviso è lo stesso senza la sezione Preferiti.
2. Cerca `Sole`: in Dramma trovi `Asole`, `Zeta sole`, `Brina`, `Cielo`, `Alba` in quest'ordine. Cerca `Zeta  sole` o `Sólé, ZÉTA`: trovi `Zeta sole` in entrambi i generi associati. `Caffè` trova `Caffe` e `Caffè`. Cerca una parola inesistente; la X riporta alla vista normale.
3. Apri `Zeta sole` e alterna il cuore del film e dell'autore. Torna al catalogo e ripeti con un altro profilo. Nella griglia Autori verifica i cuori e le quattro schede per riga.
4. Trascina Dramma orizzontalmente per raggiungere il titolo lungo; verifica che il dettaglio non si apra e che le locandine arrivino al bordo bianco. Scorri dai margini, controlla le sfumature e usa su/giù su un film per cambiare gruppo. Aggiungi un genere vuoto e controlla l'ordine.
5. Nel catalogo dimostrativo premi il meno di Dramma, annulla e poi conferma: il genere scompare, i film restano negli altri generi o in Senza genere. Durante una ricerca i meno non compaiono.

Per avviare il catalogo reale usa il normale comando `mvn clean compile exec:java`. I form di creazione/modifica film e autore sono disponibili. La riproduzione tramite Play è integrata.

Se l'output di Maven mostra errori di compilazione Java come `Unresolved compilation problem` anche se il JDK segnalato è corretto, controlla che il build automatico dell'estensione Java di VS Code non stia sovrascrivendo `target/classes`. In questo workspace `java.autobuild.enabled` è disattivato (configurazione locale esclusa da Git); ricompila con Maven dopo aver riaperto la finestra VS Code.

Il database SQLite viene creato automaticamente in `data/catalogo.db`, relativo alla cartella da cui si avvia il comando. I dati creati rimangono locali. Il database e i suoi file ausiliari sono esclusi da Git.

## Generare e visualizzare la relazione LaTeX

La relazione principale è [`docs/report.tex`](docs/report.tex), che include i capitoli nella sottocartella `docs/chapters/`.

Hai già installato MiKTeX, Perl e l'estensione LaTeX Workshop. Verifica anche che il pacchetto MiKTeX `latexmk` sia installato (in **MiKTeX Console → Packages**). La ricetta predefinita di LaTeX Workshop usa `latexmk`, che con MiKTeX richiede Perl disponibile nel `PATH`.

### Da Visual Studio Code

1. Apri la cartella principale della repository in VS Code.
2. Apri `docs/report.tex`.
3. Esegui **LaTeX Workshop: Build LaTeX project** dalla Command Palette, oppure premi `Ctrl+Alt+B`.
4. Apri il PDF generato con **LaTeX Workshop: View LaTeX PDF** dalla Command Palette, con `Ctrl+Alt+V` o dall'icona dell'estensione nell'editor.

### Da PowerShell

```powershell
Set-Location docs
latexmk -pdf report.tex
```

Il PDF risultante è `docs/report.pdf` (salvo diversa cartella di output configurata nell'estensione). La relazione descrive il modello generico e i servizi attualmente realizzati, insieme alle verifiche effettivamente eseguite; include screenshot, diagrammi e collegamenti fra casi d’uso e verifiche.

Per controllare che gli strumenti siano raggiungibili:

```powershell
latexmk -v
pdflatex --version
perl -v
```

Se VS Code segnala che `latexmk` o Perl non è disponibile, controlla che MiKTeX e Perl siano nel `PATH`, installa il pacchetto `latexmk` da MiKTeX Console e riavvia VS Code. MiKTeX può inoltre chiedere di scaricare pacchetti LaTeX mancanti durante la prima compilazione.


### Verificare la gestione dei contenuti

Avvia la demo con `mvn -o -Pcatalog-demo test-compile exec:java`.
- Aggiungi un film: scegli un video locale, titolo, eventuali descrizione, locandina, autore e generi. I pulsanti + creano subito un autore o genere con il solo nome; questi elementi condivisi rimangono anche se si annulla il form del film.
- I percorsi selezionati restano nel database. Le cartelle facoltative suggerite sono `data/video` e `data/locandine`. L’inserimento controlla estensione e accessibilità; la compatibilità del codec viene verificata in riproduzione. Per il player usa un MP4/M4V H.264 con audio AAC.
- Modifica un film dal dettaglio; modifica un autore dalla griglia. Il form autore seleziona film esistenti e visualizza i generi ordinati per conteggio e nome. Il cambio di associazione da un altro autore richiede conferma.
- Crea un genere dall'overlay e seleziona i film esistenti da associare. Verifica il rifiuto di un nome duplicato.
- Le liste vuote indicano cosa contengono e, dove possibile, come aggiungere una voce. Nel modale del genere **Esc** annulla subito la creazione, anche quando il menu dei risultati è aperto.
- Invio nel campo Nome/Titolo equivale a Salva; nelle descrizioni multilinea conserva l'inserimento di nuove righe. Se manca un dato obbligatorio il form non viene azzerato.

- Consigliati apre il catalogo quando contiene almeno un film di un autore preferito che il profilo attivo non ha già tra i preferiti. Durante una ricerca il gruppo è nascosto. Nei form autore e genere, digita il titolo di un film esistente e scegli un risultato nel menu agganciato al campo. Puoi usare frecce e Invio oppure il mouse. Per togliere un film prima di salvare, selezionalo nella lista e premi **Rimuovi film selezionato**. Nel form film il menu dei generi resta aperto per le selezioni multiple.

### Riprodurre un video

1. Apri il dettaglio di un film e premi **Play**. Il player si apre a schermo intero e adatta il video al monitor mantenendo le proporzioni. Quando i rapporti d'aspetto differiscono, lo spazio residuo resta nero.
2. Usa **Pausa / Riproduci**, barra di posizione e volume. A fine video, **Riproduci** riparte dall'inizio nella stessa finestra. Se sposti la barra dopo la fine, il player torna in pausa nella posizione scelta. A schermo intero i comandi spariscono dopo circa 2,5 secondi di inattività e ricompaiono al movimento del mouse o all'uso della tastiera.
3. Premi **Esc**, **F11** o il pulsante schermo intero per tornare alla finestra del player. Nella finestra, **Indietro** o **Esc** chiudono il player, mentre **F11** riattiva lo schermo intero.
4. Se il file è stato spostato, aggiorna il percorso da **Modifica**. Il player accetta MP4/M4V. Il formato verificato su Windows è MP4 H.264/AAC.

**Prova rapida:** nella demo seleziona Ada, apri `Zeta sole` e premi Play; prova pausa, trascinamento della posizione, ripresa e fine. Apri `Brina` per il caso di file mancante. Per rigenerare catture della GUI usa `mvn -o -Pcatalog-demo '-Dcatalog.demo.capture=true' test-compile exec:java`: **F12** salva solo la superficie dell’app dimostrativa in `target/screenshots`.
