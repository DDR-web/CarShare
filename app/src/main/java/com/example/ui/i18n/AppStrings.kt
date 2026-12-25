package com.example.ui.i18n

interface AppStrings {
    val languageCode: String
    val carAvailable: String
    val carInUse: String
    val fuel: String
    val battery: String
    val fuelBattery: String
    val currentLocation: String
    val defaultLocation: String
    val sharedSchedule: String
    val now: String
    val noBookings: String
    val settings: String
    val language: String
    val italian: String
    val english: String
    val userNames: String
    val user1: String
    val user2: String
    val carModel: String
    val skodaFabia: String
    val propulsionType: String
    val petrolDiesel: String
    val electric: String
    val theme: String
    val standardTheme: String
    val princessTheme: String
    val yellowOledTheme: String
    val darkBlueTheme: String
    val locationSource: String
    val bookingGpsMode: String
    val smartTagMode: String
    val smartTagNameLabel: String
    val smartTagNamePlaceholder: String
    val reportBug: String
    val sendReport: String
    val bugDescription: String
    val save: String
    val cancel: String
    val close: String
    val delete: String
    val confirmDeletePrompt: String
    val saving: String
    val bookingTitle: String
    val bookingDetails: String
    val editBooking: String
    val newBooking: String
    fun bookingReadOnlyHint(ownerName: String): String
    val date: String
    val startTime: String
    val endTime: String
    val driver: String
    val notes: String
    val adjustLevel: String
    val levelUpdated: String
    val retry: String
    val errorLoadingBookings: String
    val activeNow: String

    val notificationChannelName: String
    val newBookingTitle: String
    val updatedBookingTitle: String
    val deletedBookingTitle: String
    val notificationPermissionHint: String

    val invalidDateError: String
    val invalidTimeRangeError: String
    val overlappingBookingError: String
    val profileUpdated: String
    val settingsSaved: String
    val bookingCreated: String
    val bookingUpdated: String
    val bookingDeleted: String
    val reportSent: String
    val operationCompleted: String
    val profileTitle: String
    val uploadGalleryPhoto: String
    val orPickAnimalAvatar: String

    // Group & Onboarding
    val welcomeTitle: String
    val welcomeSubtitle: String
    val createGroupTitle: String
    val createGroupSubtitle: String
    val joinGroupTitle: String
    val joinGroupSubtitle: String
    val scanQrCode: String
    val inviteCodeLabel: String
    val inviteCodePlaceholder: String
    val joinGroupAction: String
    val createGroupAction: String
    val invalidInviteCode: String
    val groupNotFound: String
    val selectYourNameTitle: String
    val selectYourNameSubtitle: String
    val continueAction: String
    val backAction: String
    val sharedCarGroup: String
    val showQrInvite: String
    val shareQrTitle: String
    val shareQrHint: String
    val copyCode: String
    val codeCopied: String
    val rotateInviteCode: String
    val rotateInviteCodeConfirmTitle: String
    val rotateInviteCodeConfirmMessage: String
    val inviteCodeRotated: String
    val connectedDevicesTitle: String
    val thisDeviceLabel: String
    val removeDeviceAction: String
    val removeDeviceConfirmTitle: String
    val removeDeviceConfirmMessage: String
    val deviceRemoved: String
    fun connectedDevicesCount(count: Int, max: Int): String
    val setHomeGarageHere: String
    val homeGarageSet: String
    val homeGarageRemoved: String
    val homeGarageConfigured: String
    val homeGarageNotSet: String
    val homeGarageManageTitle: String
    val homeGarageManageMessage: String
    val homeGarageChangeAction: String
    val homeGarageRemoveAction: String
    val homeGarageConfirmChangeTitle: String
    val homeGarageConfirmChangeMessage: String
    val homeGarageConfirmChangeAction: String
    val homeGarageConfirmRemoveTitle: String
    val homeGarageConfirmRemoveMessage: String
    val homeGarageConfirmRemoveAction: String
    val leaveGroup: String
    val confirmLeaveGroup: String

    // Runtime Firebase Setup (Universal BYOF APK)
    val firebaseSetupTitle: String
    val firebaseSetupSubtitle: String
    val firebaseSetupSteps: String
    val firebaseImportJsonAction: String
    val firebaseManualToggle: String
    val firebaseConnectAction: String
    val firebaseInvalidConfigError: String
    val changeFirebaseProject: String
    val firebaseSwitchWarningTitle: String
    val firebaseSwitchWarningBody: String
    val firebaseSwitchWarningReadCarefully: String
    val firebaseSwitchWarningConfirm: String
    fun firebaseSwitchWarningWait(seconds: Int): String

    // App Updates (GitHub Releases)
    val checkForUpdates: String
    val checkingForUpdates: String
    val appUpToDate: String
    val updateCheckError: String
    val updateAvailableTitle: String
    val updateDownloadSize: String
    val updateLater: String
    val updateNow: String
    val updateDownloading: String
    val updateReadyToInstall: String
    val updateInstallPermissionNeeded: String
    val updateAllowInstallAction: String
    val updateInstallNow: String
    val updateDownloadError: String

    // Usage Statistics
    val statsTitle: String
    val statsButton: String
    val statsPeriodMonth: String
    val statsPeriodYear: String
    val statsPeriodAll: String
    val statsTotalHours: String
    val statsTotalBookings: String
    val statsNoData: String
    fun statsBookingsCount(count: Int): String

    // Parking & Find My Car
    val parkingTitle: String
    val parkingTabCompass: String
    val parkingTabMap: String
    val parkHereAction: String
    val parkingNoteLabel: String
    val parkingNotePlaceholder: String
    val parkingSaved: String
    val parkingCleared: String
    val parkingSaveError: String
    val parkingMarkAtHome: String
    val parkingNoSpotTitle: String
    val parkingNoSpotSubtitle: String
    val parkingWaitingGps: String
    val parkingGrantLocationPermission: String
    val parkingCenterOnCar: String
    val parkingOpenGoogleMaps: String
    val parkingDirectionAhead: String
    val parkingDirectionSlightRight: String
    val parkingDirectionRight: String
    val parkingDirectionSlightLeft: String
    val parkingDirectionLeft: String
    val parkingDirectionBehind: String
    val parkingGpsAccuracyPrefix: String
    val parkingSmartTagRadarTitle: String
    val parkingBleVeryClose: String
    val parkingBleClose: String
    val parkingBleNearby: String
    val parkingBleFar: String
    val parkingBleSearching: String
    val parkingBleOff: String
    val parkingBleGrantPermission: String
    val parkingOpenTagApp: String
    val parkingPickPinTitle: String
    val parkingPickPinHint: String
    val parkingMyLocation: String
    val parkingConfirmPin: String
    fun parkedByLabel(name: String, timeText: String): String

    fun newBookingText(who: String, date: String, startTime: String, endTime: String): String
    fun updatedBookingText(who: String, date: String, startTime: String, endTime: String): String
    fun deletedBookingText(who: String, date: String, startTime: String, endTime: String): String
    fun greeting(userName: String): String
    fun greeting(user1: String, user2: String): String = greeting(user1)

    companion object {
        fun forLanguage(lang: String): AppStrings = when (lang.lowercase()) {
            "en" -> EnglishStrings
            else -> ItalianStrings
        }
    }
}

object ItalianStrings : AppStrings {
    override val languageCode: String = "it"
    override val carAvailable: String = "Auto Disponibile"
    override val carInUse: String = "Auto in Uso"
    override val fuel: String = "Carburante"
    override val battery: String = "Batteria"
    override val fuelBattery: String = "Carburante/Batteria"
    override val currentLocation: String = "Posizione:"
    override val defaultLocation: String = "Garage di Casa"
    override val sharedSchedule: String = "Programma Condiviso"
    override val now: String = "Adesso"
    override val noBookings: String = "Nessuna prenotazione per questo giorno."
    override val settings: String = "Impostazioni"
    override val language: String = "Lingua"
    override val italian: String = "Italiano"
    override val english: String = "Inglese"
    override val userNames: String = "Nomi Utenti"
    override val user1: String = "Utente 1"
    override val user2: String = "Utente 2"
    override val carModel: String = "Modello Auto"
    override val skodaFabia: String = "Skoda Fabia"
    override val propulsionType: String = "Alimentazione"
    override val petrolDiesel: String = "Benzina/Diesel"
    override val electric: String = "Elettrica"
    override val theme: String = "Tema"
    override val standardTheme: String = "Standard"
    override val princessTheme: String = "Princess"
    override val yellowOledTheme: String = "Yellow OLED"
    override val darkBlueTheme: String = "Dark Blue"
    override val locationSource: String = "Rilevamento Posizione"
    override val bookingGpsMode: String = "GPS Prenotazione"
    override val smartTagMode: String = "Smart Tag (Bluetooth)"
    override val smartTagNameLabel: String = "Nome / MAC Smart Tag Bluetooth"
    override val smartTagNamePlaceholder: String = "Es. SmartTag, Tile, Auto BT"
    override val reportBug: String = "Segnala bug"
    override val sendReport: String = "Invia segnalazione"
    override val bugDescription: String = "Descrivi il problema riscontrato..."
    override val save: String = "Salva"
    override val cancel: String = "Annulla"
    override val close: String = "Chiudi"
    override val delete: String = "Elimina"
    override val confirmDeletePrompt: String = "Sei sicuro di voler eliminare questa prenotazione?"
    override val saving: String = "Salvataggio..."
    override val bookingTitle: String = "Prenotazione"
    override val bookingDetails: String = "Dettagli Prenotazione"
    override val editBooking: String = "Modifica Prenotazione"
    override val newBooking: String = "Nuova Prenotazione"
    override fun bookingReadOnlyHint(ownerName: String): String =
        "Solo $ownerName può modificare o eliminare questa prenotazione."
    override val date: String = "Data"
    override val startTime: String = "Ora Inizio"
    override val endTime: String = "Ora Fine"
    override val driver: String = "Conducente"
    override val notes: String = "Note (opzionale)"
    override val adjustLevel: String = "Regola livello"
    override val levelUpdated: String = "Livello aggiornato con successo"
    override val retry: String = "Riprova"
    override val errorLoadingBookings: String = "Errore durante l'operazione"
    override val activeNow: String = "IN CORSO"

    override val notificationChannelName: String = "Nuove prenotazioni"
    override val newBookingTitle: String = "Nuova prenotazione auto"
    override val updatedBookingTitle: String = "Prenotazione modificata"
    override val deletedBookingTitle: String = "Prenotazione cancellata"
    override val notificationPermissionHint: String = "Consenti le notifiche per sapere quando l'auto viene prenotata"

    override val invalidDateError: String = "Inserisci una data valida (es. GG/MM/AAAA)"
    override val invalidTimeRangeError: String = "L'ora di fine deve essere successiva all'ora di inizio"
    override val overlappingBookingError: String = "Esiste già una prenotazione sovrapposta in questa fascia oraria"
    override val profileUpdated: String = "Profilo aggiornato"
    override val settingsSaved: String = "Impostazioni salvate"
    override val bookingCreated: String = "Prenotazione creata"
    override val bookingUpdated: String = "Prenotazione aggiornata"
    override val bookingDeleted: String = "Prenotazione cancellata"
    override val reportSent: String = "Segnalazione inviata"
    override val operationCompleted: String = "Operazione completata"
    override val profileTitle: String = "Foto Profilo & Avatar"
    override val uploadGalleryPhoto: String = "Carica foto dalla galleria"
    override val orPickAnimalAvatar: String = "Oppure scegli un animaletto:"

    override val welcomeTitle: String = "Benvenuto su CarShare"
    override val welcomeSubtitle: String = "Condividi la tua auto con famiglia o amici in tempo reale."
    override val createGroupTitle: String = "Crea nuovo gruppo auto"
    override val createGroupSubtitle: String = "Configura i conducenti e ottieni un QR da far scansionare."
    override val joinGroupTitle: String = "Unisciti a un'auto esistente"
    override val joinGroupSubtitle: String = "Inquadra il QR o inserisci il codice invito a 6 caratteri."
    override val scanQrCode: String = "Scansiona QR Code"
    override val inviteCodeLabel: String = "Codice Invito (6 caratteri)"
    override val inviteCodePlaceholder: String = "Es. A7K9P2"
    override val joinGroupAction: String = "Unisciti al gruppo"
    override val createGroupAction: String = "Crea e inizia"
    override val invalidInviteCode: String = "Inserisci un codice valido di 6 caratteri"
    override val groupNotFound: String = "Codice invito non trovato o non valido"
    override val selectYourNameTitle: String = "Chi usa questo telefono?"
    override val selectYourNameSubtitle: String = "Scegli il tuo nome per ricevere solo le notifiche degli altri."
    override val continueAction: String = "Continua"
    override val backAction: String = "Indietro"
    override val sharedCarGroup: String = "Auto Condivisa & Invito"
    override val showQrInvite: String = "Mostra QR"
    override val shareQrTitle: String = "Invita a condividere l'auto"
    override val shareQrHint: String = "Fai inquadrare questo QR oppure condividi il codice qui sotto."
    override val copyCode: String = "Copia codice"
    override val codeCopied: String = "Codice copiato!"
    override val rotateInviteCode: String = "Rigenera codice"
    override val rotateInviteCodeConfirmTitle: String = "Rigenerare il codice invito?"
    override val rotateInviteCodeConfirmMessage: String = "Il codice attuale smetterà di funzionare subito e verrà creato un nuovo codice e QR. I dispositivi già collegati resteranno nel gruppo."
    override val inviteCodeRotated: String = "Nuovo codice invito generato"
    override val connectedDevicesTitle: String = "Dispositivi collegati"
    override val thisDeviceLabel: String = "Questo dispositivo"
    override val removeDeviceAction: String = "Rimuovi"
    override val removeDeviceConfirmTitle: String = "Rimuovere questo dispositivo?"
    override val removeDeviceConfirmMessage: String = "Il dispositivo perderà l'accesso al gruppo finché non rientrerà con un codice invito valido."
    override val deviceRemoved: String = "Dispositivo rimosso dal gruppo"
    override fun connectedDevicesCount(count: Int, max: Int): String = "$count / $max dispositivi"
    override val setHomeGarageHere: String = "Imposta qui Garage di Casa"
    override val homeGarageSet: String = "Garage di Casa salvato"
    override val homeGarageRemoved: String = "Posizione casa rimossa dalla mappa"
    override val homeGarageConfigured: String = "Posizione casa impostata"
    override val homeGarageNotSet: String = "Posizione casa non ancora impostata"
    override val homeGarageManageTitle: String = "Modifica posizione di Casa"
    override val homeGarageManageMessage: String = "La posizione di Casa è già configurata per tutto il gruppo condiviso. Cosa vuoi fare?"
    override val homeGarageChangeAction: String = "Sostituisci con GPS attuale"
    override val homeGarageRemoveAction: String = "Rimuovi dalla mappa"
    override val homeGarageConfirmChangeTitle: String = "Conferma cambio posizione"
    override val homeGarageConfirmChangeMessage: String = "Sei davvero sicuro di voler sovrascrivere la posizione di Casa con la tua posizione GPS attuale? Questa modifica aggiornerà il Garage di Casa per tutti i membri del gruppo."
    override val homeGarageConfirmChangeAction: String = "Sì, sovrascrivi Casa"
    override val homeGarageConfirmRemoveTitle: String = "Rimuovere Casa dalla mappa?"
    override val homeGarageConfirmRemoveMessage: String = "Sei davvero sicuro di voler rimuovere la posizione di Casa dalla mappa? Una volta rimossa potrai impostarla di nuovo normalmente quando vorrai."
    override val homeGarageConfirmRemoveAction: String = "Sì, rimuovi"
    override val leaveGroup: String = "Cambia / Esci dal gruppo"
    override val confirmLeaveGroup: String = "Vuoi scollegare questo telefono dal gruppo auto attuale?"

    override val firebaseSetupTitle: String = "Collega il tuo Firebase"
    override val firebaseSetupSubtitle: String = "CarShare usa il tuo progetto Firebase gratuito (piano Spark) così i tuoi dati restano solo tuoi."
    override val firebaseSetupSteps: String = "1. Crea un progetto gratuito su console.firebase.google.com\n2. Attiva Anonymous Auth e Firestore Database (e carica firestore.rules)\n3. Registra l'app Android com.carshare.app e scarica google-services.json sul telefono"
    override val firebaseImportJsonAction: String = "Importa google-services.json"
    override val firebaseManualToggle: String = "Oppure inserisci i dati manualmente"
    override val firebaseConnectAction: String = "Collega Firebase"
    override val firebaseInvalidConfigError: String = "File o dati Firebase non validi. Assicurati di usare il tuo google-services.json reale."
    override val changeFirebaseProject: String = "Cambia progetto Firebase"
    override val firebaseSwitchWarningTitle: String = "ATTENZIONE: Cambio progetto Firebase"
    override val firebaseSwitchWarningBody: String = "Stai per scollegare questo dispositivo dal progetto Firebase attuale.\n\n• Verrai disconnesso immediatamente dal gruppo auto condiviso.\n• Dovrai importare un nuovo file google-services.json (o inserire manualmente le credenziali) e rientrare in un gruppo.\n• Se hai toccato per sbaglio o non vuoi cambiare database, premi Annulla subito."
    override val firebaseSwitchWarningReadCarefully: String = "Leggi attentamente l'avviso prima di procedere"
    override val firebaseSwitchWarningConfirm: String = "Sì, cambia Firebase"
    override fun firebaseSwitchWarningWait(seconds: Int): String = "Attendi ${seconds}s"

    override val checkForUpdates: String = "Controlla aggiornamenti"
    override val checkingForUpdates: String = "Controllo aggiornamenti..."
    override val appUpToDate: String = "L'app è già aggiornata"
    override val updateCheckError: String = "Impossibile controllare gli aggiornamenti"
    override val updateAvailableTitle: String = "Aggiornamento disponibile"
    override val updateDownloadSize: String = "Dimensione download"
    override val updateLater: String = "Più tardi"
    override val updateNow: String = "Aggiorna"
    override val updateDownloading: String = "Download aggiornamento in corso..."
    override val updateReadyToInstall: String = "Download completato! Tocca qui sotto per installare la nuova versione."
    override val updateInstallPermissionNeeded: String = "Consenti l'installazione di app da CarShare nelle impostazioni Android, poi tocca Installa."
    override val updateAllowInstallAction: String = "Consenti installazione"
    override val updateInstallNow: String = "Installa ora"
    override val updateDownloadError: String = "Errore durante il download"

    override val statsTitle: String = "Statistiche Utilizzo"
    override val statsButton: String = "Statistiche"
    override val statsPeriodMonth: String = "Mese"
    override val statsPeriodYear: String = "Anno"
    override val statsPeriodAll: String = "Tutto"
    override val statsTotalHours: String = "Ore totali"
    override val statsTotalBookings: String = "Prenotazioni"
    override val statsNoData: String = "Nessuna prenotazione registrata in questo periodo."
    override fun statsBookingsCount(count: Int): String = if (count == 1) "1 prenotazione" else "$count prenotazioni"

    override val parkingTitle: String = "Trova Auto"
    override val parkingTabCompass: String = "Bussola"
    override val parkingTabMap: String = "Mappa"
    override val parkHereAction: String = "Parcheggia qui"
    override val parkingNoteLabel: String = "Nota parcheggio (opzionale)"
    override val parkingNotePlaceholder: String = "Es. Piano -2, colonna B4, lato farmacia"
    override val parkingSaved: String = "Posizione parcheggio salvata!"
    override val parkingCleared: String = "Auto segnata al Garage di Casa"
    override val parkingSaveError: String = "Impossibile rilevare la posizione GPS"
    override val parkingMarkAtHome: String = "Al Garage"
    override val parkingNoSpotTitle: String = "Nessun parcheggio salvato"
    override val parkingNoSpotSubtitle: String = "Tocca \"Parcheggia qui\" quando scendi dall'auto per salvare la posizione esatta per tutto il gruppo."
    override val parkingWaitingGps: String = "Acquisizione segnale GPS..."
    override val parkingGrantLocationPermission: String = "Consenti posizione GPS"
    override val parkingCenterOnCar: String = "Centra sull'auto"
    override val parkingOpenGoogleMaps: String = "Naviga su Google Maps"
    override val parkingDirectionAhead: String = "Dritto davanti a te"
    override val parkingDirectionSlightRight: String = "Leggermente a destra"
    override val parkingDirectionRight: String = "Gira a destra"
    override val parkingDirectionSlightLeft: String = "Leggermente a sinistra"
    override val parkingDirectionLeft: String = "Gira a sinistra"
    override val parkingDirectionBehind: String = "Alle tue spalle"
    override val parkingGpsAccuracyPrefix: String = "Precisione GPS"
    override val parkingSmartTagRadarTitle: String = "Radar Smart Tag (Bluetooth)"
    override val parkingBleVeryClose: String = "Vicinissimo (< 3 m)"
    override val parkingBleClose: String = "Vicino (~5–10 m)"
    override val parkingBleNearby: String = "Rilevato (~15 m)"
    override val parkingBleFar: String = "Segnale debole"
    override val parkingBleSearching: String = "In ascolto segnale tag..."
    override val parkingBleOff: String = "Bluetooth spento"
    override val parkingBleGrantPermission: String = "Attiva scansione Bluetooth"
    override val parkingOpenTagApp: String = "Apri"
    override val parkingPickPinTitle: String = "Posiziona il parcheggio"
    override val parkingPickPinHint: String = "Sposta e zooma per centrare il punto esatto"
    override val parkingMyLocation: String = "Mia posizione"
    override val parkingConfirmPin: String = "Salva parcheggio"
    override fun parkedByLabel(name: String, timeText: String): String =
        if (timeText.isNotBlank()) "Parcheggiata da $name · $timeText" else "Parcheggiata da $name"

    override fun newBookingText(who: String, date: String, startTime: String, endTime: String): String =
        "$who ha prenotato l'auto per il $date dalle $startTime alle $endTime"

    override fun updatedBookingText(who: String, date: String, startTime: String, endTime: String): String =
        "$who ha modificato la prenotazione del $date ($startTime–$endTime)"

    override fun deletedBookingText(who: String, date: String, startTime: String, endTime: String): String =
        "$who ha cancellato la prenotazione del $date ($startTime–$endTime)"

    override fun greeting(userName: String): String = "Ciao $userName"
    override fun greeting(user1: String, user2: String): String = "Ciao $user1"
}

object EnglishStrings : AppStrings {
    override val languageCode: String = "en"
    override val carAvailable: String = "Car Available"
    override val carInUse: String = "Car in Use"
    override val fuel: String = "Fuel"
    override val battery: String = "Battery"
    override val fuelBattery: String = "Fuel/Battery"
    override val currentLocation: String = "Current Location:"
    override val defaultLocation: String = "Home Garage"
    override val sharedSchedule: String = "Shared Schedule"
    override val now: String = "Now"
    override val noBookings: String = "No bookings for this day."
    override val settings: String = "Settings"
    override val language: String = "Language"
    override val italian: String = "Italian"
    override val english: String = "English"
    override val userNames: String = "User Names"
    override val user1: String = "User 1"
    override val user2: String = "User 2"
    override val carModel: String = "Car Model"
    override val skodaFabia: String = "Skoda Fabia"
    override val propulsionType: String = "Propulsion Type"
    override val petrolDiesel: String = "Petrol/Diesel"
    override val electric: String = "Electric"
    override val theme: String = "Theme"
    override val standardTheme: String = "Standard"
    override val princessTheme: String = "Princess"
    override val yellowOledTheme: String = "Yellow OLED"
    override val darkBlueTheme: String = "Dark Blue"
    override val locationSource: String = "Location Tracking"
    override val bookingGpsMode: String = "Booking GPS"
    override val smartTagMode: String = "Smart Tag (Bluetooth)"
    override val smartTagNameLabel: String = "Bluetooth Smart Tag Name / MAC"
    override val smartTagNamePlaceholder: String = "E.g. SmartTag, Tile, Car BT"
    override val reportBug: String = "Report bug"
    override val sendReport: String = "Send report"
    override val bugDescription: String = "Describe the issue encountered..."
    override val save: String = "Save"
    override val cancel: String = "Cancel"
    override val close: String = "Close"
    override val delete: String = "Delete"
    override val confirmDeletePrompt: String = "Are you sure you want to delete this booking?"
    override val saving: String = "Saving..."
    override val bookingTitle: String = "Booking"
    override val bookingDetails: String = "Booking Details"
    override val editBooking: String = "Edit Booking"
    override val newBooking: String = "New Booking"
    override fun bookingReadOnlyHint(ownerName: String): String =
        "Only $ownerName can edit or delete this booking."
    override val date: String = "Date"
    override val startTime: String = "Start Time"
    override val endTime: String = "End Time"
    override val driver: String = "Driver"
    override val notes: String = "Notes (optional)"
    override val adjustLevel: String = "Adjust level"
    override val levelUpdated: String = "Level updated successfully"
    override val retry: String = "Retry"
    override val errorLoadingBookings: String = "Error loading bookings"
    override val activeNow: String = "NOW"

    override val notificationChannelName: String = "New bookings"
    override val newBookingTitle: String = "New car booking"
    override val updatedBookingTitle: String = "Booking updated"
    override val deletedBookingTitle: String = "Booking cancelled"
    override val notificationPermissionHint: String = "Allow notifications to know when the car gets booked"

    override val invalidDateError: String = "Enter a valid date (e.g. DD/MM/YYYY)"
    override val invalidTimeRangeError: String = "End time must be after start time"
    override val overlappingBookingError: String = "This time slot overlaps an existing booking"
    override val profileUpdated: String = "Profile updated"
    override val settingsSaved: String = "Settings saved"
    override val bookingCreated: String = "Booking created"
    override val bookingUpdated: String = "Booking updated"
    override val bookingDeleted: String = "Booking deleted"
    override val reportSent: String = "Report sent"
    override val operationCompleted: String = "Operation completed"
    override val profileTitle: String = "Profile Photo & Avatar"
    override val uploadGalleryPhoto: String = "Upload photo from gallery"
    override val orPickAnimalAvatar: String = "Or choose an animal avatar:"

    override val welcomeTitle: String = "Welcome to CarShare"
    override val welcomeSubtitle: String = "Share your car with family or friends in real time."
    override val createGroupTitle: String = "Create a new car group"
    override val createGroupSubtitle: String = "Set up drivers and get a QR code to share."
    override val joinGroupTitle: String = "Join an existing car"
    override val joinGroupSubtitle: String = "Scan the QR code or enter the 6-character invite code."
    override val scanQrCode: String = "Scan QR Code"
    override val inviteCodeLabel: String = "Invite Code (6 characters)"
    override val inviteCodePlaceholder: String = "E.g. A7K9P2"
    override val joinGroupAction: String = "Join group"
    override val createGroupAction: String = "Create & start"
    override val invalidInviteCode: String = "Enter a valid 6-character code"
    override val groupNotFound: String = "Invite code not found or invalid"
    override val selectYourNameTitle: String = "Who uses this phone?"
    override val selectYourNameSubtitle: String = "Choose your name so you only get notifications for other drivers."
    override val continueAction: String = "Continue"
    override val backAction: String = "Back"
    override val sharedCarGroup: String = "Shared Car & Invite"
    override val showQrInvite: String = "Show QR"
    override val shareQrTitle: String = "Invite to share this car"
    override val shareQrHint: String = "Scan this QR code or share the 6-character code below."
    override val copyCode: String = "Copy code"
    override val codeCopied: String = "Code copied!"
    override val rotateInviteCode: String = "Rotate code"
    override val rotateInviteCodeConfirmTitle: String = "Rotate invite code?"
    override val rotateInviteCodeConfirmMessage: String = "The current code will stop working immediately and a new code & QR will be generated. Already connected devices will stay in the group."
    override val inviteCodeRotated: String = "New invite code generated"
    override val connectedDevicesTitle: String = "Connected devices"
    override val thisDeviceLabel: String = "This device"
    override val removeDeviceAction: String = "Remove"
    override val removeDeviceConfirmTitle: String = "Remove this device?"
    override val removeDeviceConfirmMessage: String = "This device will lose access to the group until it rejoins with a valid invite code."
    override val deviceRemoved: String = "Device removed from group"
    override fun connectedDevicesCount(count: Int, max: Int): String = "$count / $max devices"
    override val setHomeGarageHere: String = "Set current GPS as Home"
    override val homeGarageSet: String = "Home Garage saved"
    override val homeGarageRemoved: String = "Home location removed from map"
    override val homeGarageConfigured: String = "Home location set"
    override val homeGarageNotSet: String = "Home location not set yet"
    override val homeGarageManageTitle: String = "Edit Home location"
    override val homeGarageManageMessage: String = "The Home location is already set for the entire shared group. What would you like to do?"
    override val homeGarageChangeAction: String = "Replace with current GPS"
    override val homeGarageRemoveAction: String = "Remove from map"
    override val homeGarageConfirmChangeTitle: String = "Confirm Home change"
    override val homeGarageConfirmChangeMessage: String = "Are you sure you want to overwrite the Home location with your current GPS position? This will update Home Garage for everyone in the group."
    override val homeGarageConfirmChangeAction: String = "Yes, overwrite Home"
    override val homeGarageConfirmRemoveTitle: String = "Remove Home from map?"
    override val homeGarageConfirmRemoveMessage: String = "Are you sure you want to remove the Home location from the map? Once removed, you can set it again normally anytime."
    override val homeGarageConfirmRemoveAction: String = "Yes, remove"
    override val leaveGroup: String = "Switch / Leave group"
    override val confirmLeaveGroup: String = "Disconnect this phone from the current car group?"

    override val firebaseSetupTitle: String = "Connect your Firebase"
    override val firebaseSetupSubtitle: String = "CarShare runs on your own free Firebase Spark project so your data stays completely private."
    override val firebaseSetupSteps: String = "1. Create a free project at console.firebase.google.com\n2. Enable Anonymous Auth & Firestore Database (and deploy firestore.rules)\n3. Add Android app com.carshare.app and download google-services.json to your phone"
    override val firebaseImportJsonAction: String = "Import google-services.json"
    override val firebaseManualToggle: String = "Or enter credentials manually"
    override val firebaseConnectAction: String = "Connect Firebase"
    override val firebaseInvalidConfigError: String = "Invalid Firebase file or fields. Make sure you select your real google-services.json."
    override val changeFirebaseProject: String = "Switch Firebase project"
    override val firebaseSwitchWarningTitle: String = "WARNING: Switch Firebase project"
    override val firebaseSwitchWarningBody: String = "You are about to disconnect this device from the current Firebase project.\n\n• You will be immediately signed out of the shared car group.\n• You will need to import a new google-services.json file (or enter credentials manually) and rejoin a group.\n• If you tapped this by mistake or do not want to switch databases, tap Cancel now."
    override val firebaseSwitchWarningReadCarefully: String = "Read the warning carefully before continuing"
    override val firebaseSwitchWarningConfirm: String = "Yes, switch Firebase"
    override fun firebaseSwitchWarningWait(seconds: Int): String = "Wait ${seconds}s"

    override val checkForUpdates: String = "Check for updates"
    override val checkingForUpdates: String = "Checking for updates..."
    override val appUpToDate: String = "You're up to date"
    override val updateCheckError: String = "Could not check for updates"
    override val updateAvailableTitle: String = "Update Available"
    override val updateDownloadSize: String = "Download size"
    override val updateLater: String = "Later"
    override val updateNow: String = "Update"
    override val updateDownloading: String = "Downloading update..."
    override val updateReadyToInstall: String = "Download complete! Tap below to install the new version."
    override val updateInstallPermissionNeeded: String = "Allow CarShare to install apps in Android Settings, then tap Install."
    override val updateAllowInstallAction: String = "Allow installation"
    override val updateInstallNow: String = "Install now"
    override val updateDownloadError: String = "Download failed"

    override val statsTitle: String = "Usage Statistics"
    override val statsButton: String = "Stats"
    override val statsPeriodMonth: String = "Month"
    override val statsPeriodYear: String = "Year"
    override val statsPeriodAll: String = "All Time"
    override val statsTotalHours: String = "Total Hours"
    override val statsTotalBookings: String = "Bookings"
    override val statsNoData: String = "No bookings recorded in this period."
    override fun statsBookingsCount(count: Int): String = if (count == 1) "1 booking" else "$count bookings"

    override val parkingTitle: String = "Find My Car"
    override val parkingTabCompass: String = "Compass"
    override val parkingTabMap: String = "Map"
    override val parkHereAction: String = "Park here"
    override val parkingNoteLabel: String = "Parking note (optional)"
    override val parkingNotePlaceholder: String = "E.g. Level -2, pillar B4, near pharmacy"
    override val parkingSaved: String = "Parking spot saved!"
    override val parkingCleared: String = "Car marked at Home Garage"
    override val parkingSaveError: String = "Could not acquire GPS location"
    override val parkingMarkAtHome: String = "At Garage"
    override val parkingNoSpotTitle: String = "No parking spot saved"
    override val parkingNoSpotSubtitle: String = "Tap \"Park here\" when you leave the car to save the exact location for everyone in your group."
    override val parkingWaitingGps: String = "Acquiring GPS fix..."
    override val parkingGrantLocationPermission: String = "Allow GPS location"
    override val parkingCenterOnCar: String = "Center on car"
    override val parkingOpenGoogleMaps: String = "Navigate in Google Maps"
    override val parkingDirectionAhead: String = "Straight ahead"
    override val parkingDirectionSlightRight: String = "Slightly to your right"
    override val parkingDirectionRight: String = "To your right"
    override val parkingDirectionSlightLeft: String = "Slightly to your left"
    override val parkingDirectionLeft: String = "To your left"
    override val parkingDirectionBehind: String = "Behind you"
    override val parkingGpsAccuracyPrefix: String = "GPS accuracy"
    override val parkingSmartTagRadarTitle: String = "Smart Tag Radar (Bluetooth)"
    override val parkingBleVeryClose: String = "Very close (< 3 m)"
    override val parkingBleClose: String = "Close (~5–10 m)"
    override val parkingBleNearby: String = "Detected (~15 m)"
    override val parkingBleFar: String = "Weak signal"
    override val parkingBleSearching: String = "Listening for tag signal..."
    override val parkingBleOff: String = "Bluetooth is off"
    override val parkingBleGrantPermission: String = "Enable Bluetooth scan"
    override val parkingOpenTagApp: String = "Open"
    override val parkingPickPinTitle: String = "Adjust parking spot"
    override val parkingPickPinHint: String = "Drag & zoom map to pinpoint the exact spot"
    override val parkingMyLocation: String = "My location"
    override val parkingConfirmPin: String = "Save spot"
    override fun parkedByLabel(name: String, timeText: String): String =
        if (timeText.isNotBlank()) "Parked by $name · $timeText" else "Parked by $name"

    override fun newBookingText(who: String, date: String, startTime: String, endTime: String): String =
        "$who booked the car on $date from $startTime to $endTime"

    override fun updatedBookingText(who: String, date: String, startTime: String, endTime: String): String =
        "$who updated their booking on $date ($startTime–$endTime)"

    override fun deletedBookingText(who: String, date: String, startTime: String, endTime: String): String =
        "$who cancelled the booking on $date ($startTime–$endTime)"

    override fun greeting(userName: String): String = "Hi $userName"
    override fun greeting(user1: String, user2: String): String = "Hi $user1"
}
