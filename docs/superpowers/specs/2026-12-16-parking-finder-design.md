# CarShare v2.2.0 — Parcheggio & Trova Auto (Design Spec)

## Obiettivo
Permettere a tutti i membri del gruppo di salvare la posizione esatta del parcheggio dell'auto (sincronizzata in tempo reale su Cloud Firestore) e ritrovarla facilmente tramite una schermata dedicata **Trova Auto** con:
1. **Bussola live stile Apple AirTag** (freccia direzionale animata + distanza in metri/km + feedback aptico quando si punta verso l'auto + radar di prossimità Bluetooth BLE per Smart Tag).
2. **Mappa interattiva OpenStreetMap** integrata direttamente nell'app (100% gratuita, zero API key per gli utenti GitHub BYOF) + bottone rapido **Naviga su Google Maps**.

## Posizionamento UI & Flusso Utente
- **Punto d'ingresso (Home)**: toccando il riquadro **Posizione** (`Current Location`) in `CarPlatformCard.kt` (subito sotto l'auto 3D) si apre la schermata/dialog dedicata **Trova Auto / Parcheggio** (`ParkingFinderDialog.kt`), mantenendo la barra inferiore completamente pulita.
- **Struttura della schermata (2 Tab + barra azioni)**:
  - **Header**: indirizzo formattato, badge *"Parcheggiata da [Nome] · [ora/data]"*, eventuale nota parcheggio (es. *"Piano -2, colonna B4"*), e pulsante chiudi.
  - **Tab 1 — Bussola (stile AirTag)**:
    - Grande freccia direzionale fluida su `Canvas` (adattata ai 4 temi: Standard, Princess, Yellow OLED, Dark Blue) che ruota in tempo reale usando `TYPE_ROTATION_VECTOR` (con fallback accelerometro + magnetometro) e il bearing GPS verso `(parkedLat, parkedLon)`.
    - Distanza live in grande (`18 m`, `1.2 km`) + stato direzionale (*"Dritto davanti a te"*, *"A destra"*, *"A sinistra"*, *"Dietro di te"*) + leggero tick aptico quando l'utente si allinea entro ±15° dall'auto.
    - **Card Radar Smart Tag (BLE)**: se lo Smart Tag è configurato nelle impostazioni (o rilevabile), mostra il segnale RSSI live (*"Vicinissimo < 3 m"*, *"Vicino ~5–10 m"*, *"Rilevato ~15 m"*, *"Fuori portata"*) con anello radar pulsante + tasto rapido per aprire l'app nativa del tag se installata (Samsung SmartThings, Google Trova il mio dispositivo, Tile).
  - **Tab 2 — Mappa (OpenStreetMap)**:
    - Mappa interattiva `osmdroid` con pin dell'auto parcheggiata, posizione attuale dell'utente (pallino blu), zoom/pan fluidi e tasto **Centra sull'auto**.
    - Tasto **Naviga su Google Maps** (`geo:lat,lon?q=lat,lon(CarShare)`) per le indicazioni pedonali turn-by-turn.
  - **Barra azioni in basso**:
    - Tasto primario **Parcheggia qui** (`Park here`): apre un rapido foglio/campo per inserire una nota opzionale (es. piano/colonna/riferimento), rileva il GPS ad alta precisione (`PRIORITY_HIGH_ACCURACY`), risolve l'indirizzo e salva tutto su Firestore (con vibrazione di conferma).
    - **Auto-salvataggio opzionale con Smart Tag**: quando la modalità Smart Tag è attiva e rileva il tag vicino durante il refresh/chiusura uso, aggiorna automaticamente anche coordinate `(parkedLat, parkedLon)` + `parkedBy` + `parkedAt` (preservando la nota manuale se l'utente l'ha inserita di recente sullo stesso punto).

## Dati & Sicurezza (Firestore)
Estensione retrocompatibile del documento `groups/{groupId}` (`CarGroup`):
- `parkedLat: Double?`
- `parkedLon: Double?`
- `parkedAddress: String` (mantiene sincronizzato anche `carLocation` per piena compatibilità con versioni precedenti)
- `parkedNote: String` (max 120 caratteri, opzionale)
- `parkedBy: String`
- `parkedAt: Long?` (epoch millis)

Le regole di sicurezza in `firestore.rules` verranno aggiornate tramite il subagent specializzato `firestore-rules-author` (validazione tipi, range lat `[-90, 90]`, lon `[-180, 180]`, lunghezze massime) e distribuite sul proprio progetto Firebase.

## Librerie & Vincoli
- **OpenStreetMap**: `org.osmdroid:osmdroid-android` (Apache 2.0, 0 chiavi API, configurazione `User-Agent` conforme alle policy OSM, cache tile locale).
- **Sensori**: `SensorManager` (`TYPE_ROTATION_VECTOR` con low-pass angular smoothing per evitare tremolii della freccia) + `FusedLocationProviderClient` (location updates live solo mentre il dialog è aperto, stop immediato su `DisposableEffect.onDispose` per zero consumo batteria).
- **Bilingue**: 100% IT & EN in `AppStrings.kt`.
- **Test unitari**: matematica bearing/distanza/normalizzazione angolare, classificazione prossimità BLE RSSI, formattazione distanza e stato direzionale.
