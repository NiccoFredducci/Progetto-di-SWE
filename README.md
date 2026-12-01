# Catalogo multimediale locale

Applicazione desktop Java per esplorare e organizzare un catalogo multimediale locale. Il progetto è concepito con un nucleo riutilizzabile per cataloghi generici e una specializzazione concreta per i film: nel nucleo gli elementi sono media collegati a file, le categorie sono sezioni e le persone associate sono autori/contributori; nell'applicazione specifica i media sono film e le sezioni sono generi.

Il lavoro privilegia modello di dominio, servizi, relazioni e persistenza. L'interfaccia serve a esplorare e verificare il sistema e non ne costituisce l'obiettivo principale.

Nel disegno approvato, tutti i profili condividono media, sezioni e autori; soltanto le preferenze appartengono al singolo profilo. Il dettaglio delle fasi è nella [roadmap](IMPLEMENTATION.md).

## Stato attuale

Sono implementate e verificate la gestione dei profili e l'interfaccia essenziale (fase 5), oltre a consultazione, ricerca e preferenze (fase 6):

- La selezione mostra schede verticali 3:4 con avatar circolari e una scheda con il simbolo +. Creazione e modifica condividono la stessa pagina; il nome è obbligatorio, la foto è facoltativa e il colore del segnaposto viene conservato separatamente dal percorso del file. La cancellazione richiede conferma e rimuove soltanto profilo e preferenze.
- Il programma usa `CatalogService` e gli adapter Hibernate/SQLite. L'avvio importa i profili JDBC precedenti e aggiorna in modo conservativo lo schema per consentire media senza autore.
- Il menu del catalogo apre le schede dimostrative di film e autore, la vista Autori e l'overlay per creare un genere vuoto. Creazione, controllo del nome univoco e cancellazione confermata dei generi sono operativi. I film vengono dissociati dal genere rimosso, senza eliminare contenuti o preferenze. Salvataggio e modifica dei form film/autore e gestione autonoma delle associazioni appartengono alla fase 7.
- `CatalogService.browse` restituisce una proiezione generica del catalogo; `FilmCatalogController` specializza la consultazione per i film. La vista mostra preferiti personali (se presenti), generi popolati, film senza genere e generi vuoti, con ordinamento alfabetico italiano. La ricerca filtra per titolo, autore e descrizione e li ordina per priorità di corrispondenza all'interno di ciascun genere.
- Le locandine verticali sono ritagliate a copertura o mostrate con titolo e colore di segnaposto stabile. I dettagli del film e la griglia degli autori permettono di alternare le preferenze personali tramite cuori.
- Il puntatore resta visibile: quando passa sopra un controllo, lo evidenzia; quando si sposta su un'area vuota, il bordo torna normale. Se nessun controllo è evidenziato, il primo tasto ripristina soltanto l'ultimo controllo senza eseguire il comando; i tasti successivi navigano, attivano o inseriscono testo. Se il controllo è già evidenziato dal mouse, il primo comando si esegue subito. I campi di testo conservano le frecce per il cursore. Chiudendo l'overlay, il focus torna al catalogo.
- La lente è interna alla barra di ricerca. Pulsanti, barra e campi per il nome del profilo e del genere hanno forma a pillola. I parametri grafici comuni sono in `UiMetrics`.

La suite di 33 test automatici passa. Su database isolati sono stati verificati i flussi dei profili, la creazione e cancellazione dei generi, la ricerca, i dettagli e le preferenze nell'interfaccia.


## Cosa installare

- **JDK 27, non solo JRE.** Il progetto usa Java 27 (`pom.xml`); serve quindi un JDK 27 per compilare ed eseguire. È possibile scaricare Eclipse Temurin dalla [pagina ufficiale delle release](https://adoptium.net/temurin/releases/). `javac` deve essere disponibile nel terminale. Java 27 è la versione stabile più recente disponibile al momento della scelta, ma non è una release LTS: riceve aggiornamenti fino a marzo 2027, quindi in seguito andrà rivalutato l'aggiornamento a una versione successiva.
- **Apache Maven 3.9.0 o successivo.** Il comando di avvio usa Exec Maven Plugin 3.7.0, che richiede Maven 3.9.0 e JDK 8 o successivo. Installazione e archivio sono disponibili nella [guida ufficiale Maven](https://maven.apache.org/install.html).
- **Dipendenze Java gestite da Maven.** Oltre al driver SQLite, il progetto dichiara Hibernate ORM 7.4.17.Final e il modulo `hibernate-community-dialects`. Non devi installarli manualmente: Maven li scarica al primo build. Hibernate 7.4 supporta Java 27; il dialetto SQLite è un modulo community con supporto best-effort e viene verificato dai test d'integrazione del progetto.
- **Font Lato (facoltativo).** L'interfaccia usa Lato quando è installato nel sistema; altrimenti usa il font sans-serif disponibile. Non è necessario installare il font per avviare l'applicazione.
- **Connessione Internet al primo avvio della build.** Maven deve scaricare il driver SQLite e i plugin dichiarati nel progetto; dopo il download, questi componenti restano nella cache locale di Maven.

Non serve installare SQLite separatamente: il driver JDBC dichiarato nel `pom.xml` crea e usa il file database locale.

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

Maven scarica le dipendenze di test al primo utilizzo. `clean` elimina gli artefatti generati in `target` e forza la ricompilazione; è utile anche se VS Code ha lasciato lì classi obsolete. I 33 test correnti sono stati superati (8 dominio, 8 servizi, 8 controller/consultazione, 9 integrazione). Verificano campi obbligatori, profili, preferenze, associazioni, unicità, riferimenti, importazione e migrazione, raggruppamento, ordinamento, ricerca tollerante e combinata, cancellazione di un genere senza perdita di film/preferenze e rilettura di SQLite dopo riapertura.

La console mantiene il riepilogo standard di Maven/Surefire, senza stampe aggiuntive per ogni asserzione. I metodi di test hanno nomi descrittivi in italiano e descrizioni JUnit leggibili negli ambienti compatibili. I risultati dettagliati sono consultabili nei file generati in `target/surefire-reports/`; la relazione LaTeX collega ciascun caso alla regola di dominio verificata.

## Uso attualmente previsto

1. All'avvio, la schermata mostra i profili salvati in una fila centrata. Frecce sinistra/destra spostano il focus; Tab e Invio consentono di raggiungere e attivare i controlli.
2. Seleziona un profilo per aprire la shell del catalogo. Dal menu del profilo puoi aprire le impostazioni oppure uscire e tornare alla selezione.
3. Premi la scheda «+» per aprire il form di creazione. Inserisci il nome obbligatorio; puoi caricare una foto oppure impostare il colore del segnaposto. Il form salva il profilo e torna alla selezione.
4. Dalle impostazioni puoi modificare nome e foto. «Rimuovi» elimina la foto selezionata e torna al segnaposto; «Cambia colore» seleziona il colore del segnaposto. La cancellazione del profilo è in fondo al form e richiede conferma.
5. Se premi indietro dopo aver modificato il form, conferma l'uscita per scartare le modifiche; se annulli, resti nel form con i dati inseriti.

Il nome vuoto viene rifiutato mantenendo i dati del form. Dalla shell puoi aprire le schede dimostrative di film/autore e l'elenco autori; per tornare al catalogo usa «Indietro». «Aggiungi genere» apre la sovrapposizione con il campo del nome a pillola, il comando «Indietro» in alto a sinistra e «Salva» in basso a destra. Inserisci il nome e premi «Salva». Il nome vuoto o equivalente a un genere esistente mostra un messaggio rosso sotto la barra. Esc con selezione attiva, «Indietro» o un clic sullo sfondo annullano senza conferma. La creazione e il rifiuto dei duplicati sono stati verificati dall'interfaccia e dopo riapertura del database. Chiudendo l'overlay si torna a navigare nel catalogo con mouse o tastiera.

### Consultare il catalogo

- Scorri con la rotella verticalmente, anche dai margini esterni della pagina. Ordine: «Preferiti» se presenti, generi popolati alfabeticamente, «Senza genere» se contiene film, generi vuoti alfabeticamente. Trascina orizzontalmente una locandina tenendo premuto il mouse, oppure usa Shift+rotella. Il trascinamento non apre il film; le barre sono nascoste e i bordi in scorrimento sfumano. Tab raggiunge i controlli, sinistra/destra percorrono la riga e su/giù passano alle sezioni adiacenti.
- Digita nella barra di ricerca: tutti i termini devono corrispondere almeno parzialmente, ma l'ordine, maiuscole, accenti, spazi ripetuti e punteggiatura non contano. Priorità per campo: titolo, autore, descrizione, poi termini distribuiti fra campi diversi. A parità vale l'ordine alfabetico italiano. Non cerca i nomi dei generi. Preferiti, gruppi privi di risultati e tasti meno sono nascosti. Premi la X per ripristinare la vista completa.
- Clicca una locandina o aprila con Invio per consultare titolo, descrizione, autore e generi. Il cuore del film e quello accanto all'autore alternano le preferenze del profilo attivo. «Indietro» o Esc con selezione attiva chiudono i dettagli. La sezione Preferiti si aggiorna al ritorno. Il pulsante Play sotto la locandina è disabilitato fino alla fase di riproduzione.
- A ricerca inattiva, il tasto meno a destra di un genere apre la conferma di eliminazione. Confermando, la sezione scompare e tutti i suoi film perdono solo quell'associazione; quelli senza generi residui compaiono in Senza genere. Annullando non cambia nulla. Preferiti e Senza genere non sono eliminabili.
- Apri «Autori» in basso a destra: la griglia mostra le schede degli autori con un cuore in alto a destra. Le preferenze sono personali; il catalogo rimane lo stesso per ogni profilo.

### Demo di consultazione (facoltativa, senza modificare il catalogo reale)

Per poter verificare la consultazione prima che i form di inserimento dei film/autori siano operativi, avvia una demo da terminale VS Code nella root:

```powershell
mvn -o -Pcatalog-demo test-compile exec:java
```

Se Maven non ha ancora tutte le dipendenze in cache, ometti `-o`. Il profilo Maven avvia la classe di prova con un nuovo file SQLite dentro `target/catalog-demo-*`, separato da `data/catalogo.db`. Contiene due profili (Ada e Bruno), nove film, cinque autori e cinque generi di esempio; i video sono riferimenti fittizi, non file riproducibili. Non si installano dipendenze aggiuntive e i dati dimostrativi non vengono importati nel catalogo reale. Ogni avvio della demo costruisce un nuovo insieme di dati; `mvn clean` rimuove gli artefatti della demo in `target`.

1. Seleziona Ada: «Preferiti» contiene `Zeta sole`. Esci e seleziona Bruno: il catalogo condiviso è lo stesso senza la sezione Preferiti.
2. Cerca `Sole`: in Dramma trovi `Asole`, `Zeta sole`, `Brina`, `Cielo`, `Alba` in quest'ordine. Cerca `Zeta  sole` o `Sólé, ZÉTA`: trovi `Zeta sole` in entrambi i generi associati. `Caffè` trova `Caffe` e `Caffè`. Cerca una parola inesistente; la X riporta alla vista normale.
3. Apri `Zeta sole` e alterna il cuore del film e dell'autore. Torna al catalogo e ripeti con un altro profilo. Nella griglia Autori verifica i cuori e le quattro schede per riga.
4. Trascina Dramma orizzontalmente per raggiungere il titolo lungo; verifica che il dettaglio non si apra e che le locandine arrivino al bordo bianco. Scorri dai margini, controlla le sfumature e usa su/giù su un film per cambiare gruppo. Aggiungi un genere vuoto e controlla l'ordine.
5. Nel catalogo dimostrativo premi il meno di Dramma, annulla e poi conferma: il genere scompare, i film restano negli altri generi o in Senza genere. Durante una ricerca i meno non compaiono.

Per avviare il catalogo reale usa il normale comando `mvn clean compile exec:java`. Le schede di creazione/modifica di film e autori non salvano ancora e i comandi matita sono disabilitati: queste operazioni appartengono alla fase 7. La riproduzione tramite Play appartiene alla fase 8.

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

Il PDF risultante è `docs/report.pdf` (salvo diversa cartella di output configurata nell'estensione). La relazione descrive il modello generico e i servizi attualmente realizzati, insieme alle verifiche effettivamente eseguite; viene ampliata quando si completano ulteriori parti del progetto.

Per controllare che gli strumenti siano raggiungibili:

```powershell
latexmk -v
pdflatex --version
perl -v
```

Se VS Code segnala che `latexmk` o Perl non è disponibile, controlla che MiKTeX e Perl siano nel `PATH`, installa il pacchetto `latexmk` da MiKTeX Console e riavvia VS Code. MiKTeX può inoltre chiedere di scaricare pacchetti LaTeX mancanti durante la prima compilazione.
