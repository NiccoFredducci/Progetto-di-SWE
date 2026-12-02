# Piano di implementazione progressiva

Questo piano descrive l'ordine di lavoro proposto per costruire e verificare il catalogo per incrementi. Ogni fase deve produrre un risultato osservabile e un percorso di verifica, senza richiedere che tutte le funzioni successive siano già disponibili.

## Stati di avanzamento

Usare esclusivamente questi valori nella colonna **Stato**:

- **Non iniziato** — il lavoro della fase non è cominciato.
- **Iniziato** — sono stati avviati alcuni elementi, ma manca ancora la parte principale.
- **A buon punto** — il risultato principale esiste, ma restano revisione, decisioni o verifiche.
- **Finito** — gli obiettivi della fase sono implementati e verificati; la documentazione riflette il risultato osservato.

Aggiornare questo piano insieme a `FEATURES.md` ogni volta che cambia lo stato di una fase o di una feature. Le feature restano in «Features da implementare» finché non sono completate e verificate. Una fase di progettazione non chiude questioni che l'autore deve ancora approvare.

## Roadmap

| Fase | Obiettivo | Stato |
|---|---|---|
| 1. Modello concettuale e relazioni | Distinguere framework generico e istanza per film; fissare le associazioni, le cardinalità e i vincoli approvati; isolare le domande da sottoporre all'autore prima di vincolare lo schema. | **Finito** |
| 2. Nucleo del framework | Modellare i concetti generici e le regole indipendenti dalla persistenza e dalla UI; verificare le invarianti con test di dominio. | **Finito** |
| 3. Servizi e associazioni | Implementare i casi d'uso e le relazioni tra profili, media, sezioni e autori; provarli con repository sostitutivi in memoria. | **Finito** |
| 4. Persistenza relazionale con ORM | Mappare i concetti nel database locale e verificare salvataggio, lettura, vincoli e relazioni con prove d'integrazione. | **Finito** |
| 5. Profili e interfaccia essenziale | Allineare selezione, creazione, modifica e cancellazione confermata dei profili ai servizi del framework; aggiungere la scelta della foto e verificarne i flussi. | **Finito** |
| 6. Consultazione e ricerca del catalogo | Presentare preferiti e sezioni, integrare ricerca tollerante e rimozione confermata dei generi senza eliminare i media. | **Finito** |
| 7. Inserimento e gestione di media, sezioni e autori | Aggiungere i form per film (media), generi (sezioni) e autori; applicare i limiti della creazione rapida e verificare le associazioni. | **Finito** |
| 8. Riproduzione dei film | Riprodurre il video locale in un player integrato, gestire gli errori senza modificare il catalogo e verificare il flusso. | **Finito** |

## Fase 1 — Primo modello concettuale

Questa fase è stata revisionata dall'autore. **Un film è un media nel framework**; un genere è una sezione e un autore di film è un autore/contributore. I profili condividono il catalogo globale; soltanto le loro preferenze sono personali.

### Relazioni approvate o direttamente espresse

| Relazione | Interpretazione per il dominio film |
|---|---|
| Profilo — media preferiti | Molti-a-molti: un profilo può preferire più media e lo stesso media può essere preferito da più profili. Le preferenze della sezione «Preferiti» appartengono al profilo attivo. |
| Profilo — autori preferiti | Molti-a-molti: un profilo può preferire più autori e lo stesso autore può essere preferito da più profili. |
| Sezione — media | Molti-a-molti e facoltativa da entrambi i lati: una sezione può essere vuota e un media può non avere sezioni. Nel caso film, il media è il film e la sezione è il genere. |
| Autore — media | Uno-a-molti facoltativa: un media può avere zero o un autore; un autore può essere associato a zero o più media. Quando più persone hanno contribuito, l'utente sceglie una persona o lascia l'associazione assente. |
| Autore — sezioni | Relazione derivata attraverso i media dell'autore e le sezioni di ciascun media. Il conteggio per genere è calcolato; non è un'associazione autonoma da duplicare nello schema. |
| Profilo — catalogo | Nessuna relazione di proprietà: contenuti aggiunti da qualunque profilo sono condivisi con tutti. Non sono previsti contenuti privati. |
| Profilo — cancellazione | Dopo la conferma, si elimina il profilo e si cancellano le sue sole relazioni di preferenza. Media, sezioni e autori condivisi rimangono nel catalogo. |

### Campi obbligatori e fallback visivi

- Profilo: il solo nome è obbligatorio. La foto può mancare; mostrare un colore saturo casuale e l'iniziale del nome.
- Media (film): file e titolo sono gli unici campi obbligatori tra i dati propri del media. L'associazione con un autore è facoltativa; descrizione, copertina caricata e sezioni possono mancare. Il catalogo fornisce comunque una copertina visiva; nell'istanza film il fallback è un'immagine verticale con colore saturo casuale e titolo centrato e adattato allo spazio.
- Autore: il solo nome è obbligatorio. Foto e descrizione possono mancare; il fallback per la foto usa colore saturo casuale e iniziale del nome. Il flusso di creazione rapida può quindi richiedere il solo nome.
- Sezione (genere): il solo nome è obbligatorio e può non avere media associati.
- L'applicazione mette a disposizione cartelle suggerite separate per video e locandine, ma non obbliga a usarle. Il database memorizza il percorso del file fornito dall'utente; l'implementazione può copiare file in un'area gestita, ma deve conservare il percorso fornito.
- La copertina caricata per un film è verticale, rapporto 3:4 (4:3 verticale), con avviso del ritaglio. Profili, autori e locandine mancanti hanno un segnaposto invece di un file immagine obbligatorio.
- Colore del segnaposto e percorso immagine sono concetti distinti: non trattare un valore colore come se fosse un percorso fisico. La rappresentazione del segnaposto (generazione a runtime, file generato o altro meccanismo esplicito) resta una scelta implementativa.

### Aspetti ancora da definire in fasi successive

- **Segnaposto** — Il comportamento visivo è deciso, ma la rappresentazione tecnica va progettata mantenendo separato il riferimento a un'immagine dal colore e dal testo generati. Il colore pseudo-casuale potrà essere persistente o stabile per identità; questa scelta non è ancora necessaria per il modello concettuale.
- **File** — Il riferimento al percorso scelto è richiesto; il meccanismo opzionale di copia e il comportamento se un file viene spostato, eliminato o diventa illeggibile andranno precisati con la persistenza e i flussi di errore.
- **Unicità e confronti** — È stata definita e implementata l'unicità dei nomi delle sezioni: Unicode NFC, confronto senza distinzione tra maiuscole/minuscole, spazi Unicode ai margini ignorati, sequenze interne di spazi ridotte a uno; gli accenti restano significativi. La fase 6 usa collazione italiana per l'ordine alfabetico, mentre la ricerca è tollerante anche verso accenti, spazi, ordine delle parole e punteggiatura. La ricerca non cambia l'unicità delle sezioni.
- **Interfaccia** — È ancora da definire come le preferenze di autori si rendono consultabili, oltre alla sezione dei media preferiti.

### Criterio di uscita della fase

La fase 1 è **Finita**: l'autore ha approvato condivisione, cardinalità, dati obbligatori, facoltatività delle sezioni e comportamento relazionale della cancellazione del profilo. Questa è la decisione concettuale di base, non ancora il diagramma UML o lo schema relazionale implementativo.

## Fasi successive: risultato e verifica prevista

### Fase 2 — Nucleo del framework

Sono stati introdotti `CatalogProfile`, `CatalogMedia`, `CatalogSection` e `CatalogAuthor` nel package `framework.domain`, con identificatori UUID e collezioni di associazioni non modificabili dall'esterno. Il modello non dipende da Swing o dalla persistenza e usa file generici (`Path`); un media può riferire zero o un autore e zero o più sezioni. Le preferenze del profilo sono insiemi personali di ID, mentre gli elementi condivisi non contengono un proprietario.

Gli otto test unitari del dominio sono stati eseguiti e superati. Coprono campi obbligatori e facoltativi, media senza sezioni, più sezioni per media, preferenze indipendenti e insiemi non modificabili. La fase è Finita per il perimetro del modello generico e delle sue invarianti locali.

Confine di questo incremento: il modello descrive i riferimenti alle entità, ma non verifica che gli ID associati esistano. Tale coerenza referenziale e l'unicità dei nomi delle sezioni appartengono ai servizi e alla persistenza. Il modello non genera copertine/avatar e non impone l'esistenza fisica dei percorsi, in modo da non confondere riferimenti a file, segnaposto e regole dell'istanza film.

### Fase 3 — Servizi e associazioni

Sono stati introdotti `CatalogService`, interfacce repository e adattatori in memoria per profili, media, sezioni e autori. Il servizio crea e modifica profili, aggiunge autori e media, gestisce preferenze personali, associazioni media-sezione e query per autore o sezione. Prima di salvare un media verifica l'esistenza dell'autore (se indicato) e delle sezioni referenziate. L'eliminazione di un profilo rimuove solo il profilo con le sue preferenze; gli elementi condivisi restano disponibili.

Il servizio crea sezioni e impedisce nomi duplicati normalizzando le forme Unicode canoniche, ignorando maiuscole/minuscole, spazi Unicode ai margini e sequenze multiple di spazi interni; non rimuove gli accenti. L'adattatore in memoria applica lo stesso criterio di confronto.

Sette test applicativi, insieme agli otto test di dominio, sono stati eseguiti con `mvn -o clean test`: 15 test superati, senza errori o fallimenti. Le prove usano repository in memoria. La fase 3 è Finita per i servizi applicativi e le associazioni concordate; la persistenza è trattata nella fase 4.

### Fase 4 — Persistenza relazionale con ORM

È stato scelto Hibernate ORM 7.4.17.Final con SQLite e il driver Xerial già presente. Hibernate 7.4 è la serie stabile corrente e dichiara supporto Java 27; il dialetto SQLite è invece distribuito nel modulo community e ha supporto best-effort, perciò è coperto da prove d'integrazione del progetto. Il framework resta indipendente da Hibernate: le quattro interfacce repository costituiscono le porte e gli adapter Hibernate traducono entità e associazioni.

Lo schema generato da Hibernate comprende profili, media, sezioni e autori; tabelle di collegamento per profilo-media preferiti, profilo-autori preferiti e media-sezioni; una chiave esterna facoltativa da media ad autore; identificatori UUID memorizzati come testo e percorsi file conservati come stringhe. `normalized_name` è univoco e calcolato con la regola approvata. L'integrità delle chiavi esterne SQLite è abilitata nella connessione. Ogni operazione di scrittura del repository usa una transazione.

Sette test d'integrazione su database temporanei verificano rilettura dopo chiusura/riapertura, relazioni e preferenze, query, cancellazione del profilo, unicità, riferimenti e importazione idempotente degli utenti preesistenti. Con `mvn -o clean test` sono passati tutti i 23 test (8 dominio, 8 applicativi, 7 persistenza). La fase 4 resta Finita; la fase 5 usa ora il servizio e gli adapter Hibernate.

### Fase 5 — Profili e interfaccia essenziale

L'applicazione è stata collegata a `CatalogService` e agli adapter Hibernate. La schermata iniziale mostra i profili in una fila centrata e una scheda con il simbolo «+» per crearne uno. La pagina condivisa di creazione/modifica permette nome obbligatorio, selezione o rimozione della foto, scelta del colore segnaposto, salvataggio e cancellazione con conferma. Il ritorno chiede conferma solo in presenza di modifiche; i dati del form restano presenti se la conferma viene annullata. Il confronto usa il colore iniziale effettivamente mostrato, anche per i profili importati senza colore persistito. Il servizio conserva le preferenze quando il profilo viene modificato. Un importatore copia una sola volta i profili dalla vecchia tabella `users`, senza rimuoverla. All'avvio, una migrazione aggiorna le installazioni precedenti rendendo nullable il riferimento autore-media, preservando i media e le relative sezioni.

La shell di catalogo consente impostazioni/uscita dal profilo, apre schede dimostrative per l'inserimento di film e autori e mostra una vista a griglia degli autori. L'aggiunta di un genere è invece già collegata a `CatalogService`: un overlay oscura la shell, accetta il nome della sezione, segnala gli errori inline e salva il genere nel database. Esc, il comando indietro e il clic sullo sfondo chiudono l'overlay senza conferma. I form dimostrativi di film e autore hanno campi informativi a sinistra e riquadro immagine in alto a destra, con pesi nominali 70/30; la descrizione è più alta degli altri campi. La scheda utente, le schede autore e la locandina film hanno rapporto verticale 3:4; le immagini profilo/autore vengono ritagliate nell'avatar circolare. Le schede di film e autore non salvano ancora dati; ricerca e consultazione restano successive. Il colore segnaposto mostrato nell'editor usa lo stesso valore persistito o la stessa derivazione stabile impiegata dalla selezione. Le icone di ricerca, profilo, ciak, regista e ritorno sono disegnate come icone vettoriali Swing e non dipendono dai glifi del font.

Le misure condivise di pagina, pulsanti e scheda dettagli, oltre ai tre raggi degli angoli per schede catalogo, pulsanti/ricerca e dettaglio media, sono in `UiMetrics`. Una politica di focus per schermata definisce l'ordine ciclico di Tab; le frecce attraversano i pulsanti e non sostituiscono l'editing del testo. L'interazione col puntatore sposta il focus sul controllo sotto il mouse; il successivo uso della tastiera riprende da lì. Il bordo più spesso non cambia le dimensioni esterne del controllo. Dopo ogni cambio schermata il primo comando riceve il focus iniziale.

La barra di ricerca della shell contiene la lente; barra, pulsanti e campi per il nome del profilo e del genere hanno angoli arrotondati a pillola. Il bordo di evidenziazione del campo ricerca si estende al componente barra.

Nei form dimostrativi film/autore il blocco dei campi è allineato in alto come l'area immagine. Nel modal di aggiunta genere il comando indietro è in alto a sinistra con margine, mentre Salva è in basso a destra. Le foto dei profili sono ritagliate dentro una maschera circolare e circondate da un tratto nero; il componente condiviso è predisposto anche per le foto autore. Spostando il puntatore su un'area non selezionabile la selezione visiva si annulla; il primo tasto ripristina soltanto l'evidenziazione dell'ultimo controllo selezionato. Il disegno dei bordi arrotondati di pulsanti, campi, schede e barra è stato uniformato con una geometria comune che centra il tratto nel bordo, senza sostituire i componenti Swing.

La navigazione supporta frecce, Tab, Invio e testo nei campi, lasciando sempre visibile il puntatore. Ogni movimento del mouse aggiorna la selezione sul controllo puntato; il passaggio su un'area vuota la cancella senza perdere il controllo puntato per ultimo. Se nessun controllo è evidenziato, la prima pressione non modificatrice ripristina soltanto la modalità tastiera e il bordo dell'ultimo controllo selezionato; il comando viene eseguito dalla pressione successiva. Il dispatcher consuma l'intera prima pressione, comprese ripetizione, immissione del carattere e rilascio. Se il mouse evidenzia già un controllo, la prima pressione esegue subito il comando. Un `KeyEventDispatcher` globale della schermata coordina il cambio di modalità prima delle normali azioni Swing; il listener AWT individua il componente alle coordinate reali del mouse, compresi gli spostamenti verso aree vuote che ricevono eventi tramite il contenitore. Tiene conto dei menu popup e della schermata in primo piano. I pulsanti e i campi usano la stessa distinzione tra focus e selezione visiva. Il campo nome della pagina condivisa di creazione/modifica profilo riusa lo stile a pillola del campo genere. Le card del profilo nuovo non disegnano un avatar circolare; le circonferenze delle foto sono centrate usando geometria frazionaria per evitare l'errore di arrotondamento di uno o due pixel.

La chiusura dell'overlay ripristina la schermata sottostante e il focus sul comando che lo ha aperto (oppure sul controllo effettivamente puntato), mantenendo la modalità di interazione. I dialoghi Swing di conferma e selezione file/colore conservano la propria gestione del focus.

Stato della fase 5: **Finito** per il perimetro di profili e interfaccia essenziale: 23 test automatici superati, compresi aggiornamento profilo, cancellazione e migrazioni. Le prove manuali hanno verificato navigazione verso le schede e la vista Autori, disposizione, avatar circolari, selezione mouse/tastiera e riattivazione in due pressioni con Invio, Tab, frecce e testo. Su un database isolato sono stati verificati importazione di un profilo legacy, coerenza del colore e uscita senza modifica, rifiuto del nome vuoto, creazione con una foto, riapertura del database, modifica del nome, rimozione della foto, scelta del colore, conferme di uscita e cancellazione (annullata e confermata). È stata inoltre verificata la creazione di un genere vuoto, il rifiuto inline di un nome equivalente anche dopo riapertura, la chiusura dell'overlay e il recupero dei comandi con due pressioni di Tab. Il database reale è rimasto invariato. Le schede film/autore e la ricerca sono dimostrative; consultazione, preferenze nell'interfaccia e gestione dei contenuti restano nelle fasi 6 e 7.

### Fase 6 — Consultazione e ricerca

Il framework offre `CatalogService.browse`, una consultazione che risolve le associazioni e produce `CatalogOverview`, una proiezione immutabile con profilo, preferiti, sezioni e media senza sezione. Riceve un comparatore e un predicato. `FilmCatalogController`, nel package `film.application`, specializza il risultato. Mostra Consigliati quando presenti, generi popolati, Senza genere se contiene film, Preferiti quando presenti e generi vuoti. Generi e titoli sono ordinati con collazione italiana senza distinzione di maiuscole. L'identificativo risolve le parità. I media con più generi appaiono in ognuno. I gruppi sintetici sono proiezioni per la consultazione.

Decisione aggiornata dell'autore: la ricerca richiede tutti i termini, anche in ordine diverso, con corrispondenze parziali nel titolo, nome autore e descrizione (non nel genere). `FilmSearchQuery` normalizza in NFKD, ignora maiuscole, accenti, spazi ripetuti e punteggiatura, accetta anche forme compatte con apostrofi o separatori omessi e ignora termini ripetuti. Le corrispondenze complete nel singolo campo precedono quelle combinate fra più campi: titolo, autore, descrizione, combinata. A parità di priorità vale l'ordine alfabetico italiano. Una query senza termini ripristina la vista normale; durante la ricerca non si mostrano preferiti, gruppi privi di risultati e comandi di cancellazione.

La schermata centrale mostra divisori e locandine 3:4 fino al bordo bianco, con ritaglio centrato o segnaposto stabile e titolo adattato. Titoli lunghi scorrono su una riga. La X nera su sfondo Honeydew ha contorno circolare soltanto se selezionata. Le barre di scorrimento sono nascoste: la rotella scorre verticalmente anche dai margini esterni, il trascinamento orizzontale di una scheda (o Shift+rotella) scorre la riga senza aprire il film; un clic normale apre i dettagli. `FadeViewport` aggiunge fasce sfumate orizzontali/verticali con padding compensativo, senza ridurre l'area nominale o disegnare la sfumatura quando non c'è contenuto oltre il bordo. Le frecce orizzontali percorrono la riga e quelle verticali cambiano gruppo, scegliendo l'indice corrispondente quando disponibile o il comando meno di una sezione vuota. Tab e la modalità mouse/tastiera rimangono comuni. Il dettaglio film mostra titolo, descrizione, autore e generi in ordine, senza percorso file; la locandina ha il pulsante Play non ancora attivo. Gli angoli del dettaglio hanno raggio doppio del raggio di riferimento dei pulsanti. Cuori e matita della griglia sono circolari; i titoli degli header con Indietro sono centrati sull'intera pagina. Le preferenze si aggiornano attraverso il servizio.

La cancellazione confermata di un genere usa `CatalogService.deleteSection` e il repository delle sezioni: Hibernate dissocia i media e rimuove la sezione nella stessa transazione; l'adattatore in memoria condivide il repository media. Il menu meno è presente solo per le sezioni reali, non per Preferiti/Senza genere, e solo a ricerca inattiva. I film, le altre associazioni e le preferenze sono conservati. I film senza sezioni residue compaiono in Senza genere; il nome del genere può essere riutilizzato. La creazione e la cancellazione dei generi sono già operative; la gestione completa del contenuto dei form resta in fase 7.

**Verifica:** 33 test automatici superati con `mvn -o clean test` (8 dominio, 8 servizi, 8 controller/consultazione, 9 integrazione). `catalog-demo` avvia un database isolato con due profili, nove film, cinque autori e cinque generi, con riferimenti video fittizi. Verifiche GUI: preferiti per profilo, ricerca `Sole`, `Zeta  sole` e `Sólé, ZÉTA`, ripristino con X, titoli lunghi, locandine senza cornice interna, scroll dai margini e trascinamento senza attivazione, sfumature, cambio gruppo con frecce, dettagli e Play disabilitato, cuori e header centrati, cancellazione annullata e confermata con film dissociati in Senza genere. Il database reale è rimasto invariato. La fase è **Finito**.

### Fase 7 — Inserimento e gestione

Costruire verticalmente i flussi: creazione autonoma di genere usando zero o più film esistenti; creazione autonoma di autore usando zero o più film esistenti e soli nome obbligatorio; aggiunta di film (media) con file e titolo obbligatori, autore facoltativo (creabile al volo con il solo nome), descrizione, locandina e generi facoltativi. Le scorciatoie di creazione di genere/autore sono solo nel form film. Offrire cartelle facoltative per video e locandine, lasciando scegliere qualunque percorso accessibile. Verificare i servizi senza UI, poi percorrere i form essenziali e le associazioni persistenti. Aggiornare relazione e istruzioni d'uso soltanto con comportamenti verificati.

Sono operativi i form condivisi di creazione/modifica di film e autori e la creazione di generi con selezione di film esistenti. Il form film seleziona un autore e più generi, permette la loro creazione rapida e salva titolo, percorso video, descrizione e locandina. Il form autore seleziona media esistenti e calcola i generi per numero di film, poi nome; la sostituzione di un autore richiede conferma. Le operazioni aggregate di autore e sezione vengono salvate in una transazione ORM. Il colore dell'avatar autore è distinto dal percorso. Invio nel campo testuale singolo richiama Salva (la descrizione multilinea conserva il ritorno a capo); la gestione comune di riattivazione tastiera resta applicata. Il ritaglio della locandina è allineato al bordo interno.

Verifica: 35 test automatici superati (8 dominio, 8 servizi, 9 controller, 10 integrazione). Nella demo sono stati verificati creazione rapida, scelta video, modifica film, genere autonomo, autore e conferma della riassegnazione. Le verifiche successive hanno confermato menu generi persistente, riepilogo, ricerca di opere negli editor, validazione inline e aggiornamento dei consigliati dopo la riassegnazione. Consigliati è un gruppo sintetico personale della specializzazione. Rimuove i duplicati e compare se contiene opere e la ricerca è inattiva. I pulsanti con testo variabile riservano spazio costante. Stato **Finito**.

### Fase 8 — Riproduzione dei film

Il comando Play apre un dialogo Swing con una superficie video OpenJFX 26. La specializzazione verifica il percorso locale e il formato; il modello e i repository restano indipendenti dal decoder. Il player supporta pausa/ripresa, posizione, volume, ripartenza da fine e ritorno al dettaglio con rilascio del player. Formato verificato: MP4 H.264 baseline con AAC su Windows; M4V è ammesso al controllo di estensione, non verificato per ogni codec.

La rifinitura usa la palette blu ardesia e il contrasto adattivo dei segnaposti. Il dettaglio autore calcola opere e generi nel controller film e riusa le query e le associazioni del framework. I menu ancorati condividono la geometria dei campi e il selettore del genere vive sul livello del proprio modale. Le aree scorrevoli riusano la viewport con bordi sfumati. La finestra principale alterna modalità senza bordi e finestra con F11. Il player inizia a schermo intero e mostra i controlli in sovrapposizione con un timer di inattività. La relazione collega modelli, flussi, test e schermate reali della demo. Stato **Finito**.

Verifica dell'aggiornamento: 45 test automatici. Nella demo sono stati osservati il conteggio delle opere di Sole Rossi, la selezione con mouse nei modali e con frecce e Invio nel menu dei generi, i valori del form conservati dopo F11 e il ritorno alla finestra del player dopo l'avvio a schermo intero. I comandi del video ricompaiono al movimento del mouse dopo l'attesa.

Le liste visibili indicano la condizione vuota e i selettori spiegano come associare i film disponibili. Nel modale di creazione del genere Esc chiude tutto il modale anche se la selezione è invisibile o il menu di ricerca è aperto. Il decoder parte dopo il montaggio a schermo intero. A fine video la ripartenza sostituisce il decoder sulla stessa superficie.

## Regola d'aggiornamento

Ad ogni incremento aggiornare lo stato della fase qui, le feature corrispondenti in `FEATURES.md`, le decisioni didattiche in `REQUIREMENTS.md` solo quando pertinenti e i capitoli LaTeX toccati. Il README documenta installazione, avvio e uso effettivamente verificato; non è il registro dettagliato della roadmap.
