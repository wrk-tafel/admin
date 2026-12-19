<a id="kapitel-anmeldung"></a>

# Anmeldung (Check-in)

Der Bereich "Anmeldung" wird während eines laufenden Ausgabetags verwendet, um Kunden zu erfassen (per Ticket-Nummer oder Scanner) und den Ablauf mit dem Ticket-Monitor zu steuern.

Die Menüpunkte in diesem Bereich sind nur aktiv, solange ein Ausgabetag gestartet ist (siehe [Übersicht](README.md#übersicht-dashboard)).

## Kunden-Annahme

Unter **Anmeldung → Annahme** wird die Kundennummer eines Kunden eingegeben (oder per Scanner-Handy gescannt), um dessen Kundendaten während der Ausgabe direkt anzuzeigen. Der Bildschirm ist bewusst für schnelles, wiederholtes Arbeiten ausgelegt: Eingabe, Status, Kontext, Ticket-Nummer und Aktionen sind in dieser Reihenfolge in einer einzigen Spalte angeordnet, und die Eingabetaste übernimmt sowohl die Kundensuche als auch das Annehmen, ohne die Maus zu benötigen.

![Kunden-Annahme](images/anmeldung-annahme.jpg)

- **Kundennummer**: Manuelle Eingabe der Kundennummer, falls kein Scanner verwendet wird. Mit **Anzeigen** oder der Eingabetaste wird der Kunde geöffnet.
- **Scanner**: Kompakter Bereich rechts in derselben Zeile zur Auswahl eines aktiven Scanners, falls mehrere Scanner-Handys im Einsatz sind (siehe [Scanner](#scanner) weiter unten). Der Status (Aktiv/Inaktiv) zeigt, ob eine Verbindung zum ausgewählten Scanner besteht. Da diese Auswahl in der Regel nur einmal pro Schicht getroffen wird, nimmt sie bewusst wenig Platz ein.
- **Kulanzpaket**: Gibt ein Paket (ohne Ticket-Nummer, wird ganz am Ende aufgerufen) an Personen aus, die (noch) keine Kundennummer haben – siehe [Kulanzpaket](#kulanzpaket) weiter unten.
- **Zuletzt angenommen**: Erscheint nach dem Annehmen eines Kunden (bzw. nach dem Ausgeben eines Kulanzpakets) als eigene Zeile mit Kundennummer und Ticket-Nummer (bei einem Kulanzpaket stattdessen mit der Personenanzahl) sowie einem **Rückgängig**-Button, um eine falsch eingegebene Ticket-Nummer sofort zu korrigieren, ohne den Kunden erneut suchen zu müssen. Dieselbe Rückgängig-Aktion steht zusätzlich kurz als Hinweis mit Aktions-Button an.

Wurde ein Kunde angezeigt, erscheint darunter ein großflächiges, farbiges Statusband (grün/gelb/rot) mit dem Status in großer Schrift sowie der entscheidenden Zusatzinformation direkt darunter: bei GÜLTIG bzw. GÜLTIG – läuft bald ab [innerhalb der nächsten 8 Wochen] das Gültig-bis-Datum, bei UNGÜLTIG das Datum, seit dem die Gültigkeit abgelaufen ist, und bei GESPERRT der hinterlegte Sperrgrund. Ist zusätzlich ein Unkostenbeitrag offen, wird der Betrag als eigene Kennzeichnung im Statusband angezeigt, damit er nicht übersehen wird. Liegt für den Haushalt noch keine unterschriebene Datenschutzerklärung als Dokument vor, erscheint dort ebenso eine Kennzeichnung "Datenschutzerklärung fehlt", damit das direkt bei der Annahme nachgeholt werden kann (Upload über die Kundendetailansicht, siehe [Kunden](kunden.md#dokumente)). Darunter stehen Kundennummer, Name, Geburtsdatum/Alter und Adresse in einer Zeile beisammen, sodass die Identität ohne weiteren Klick geprüft werden kann. Danach folgt die letzte Notiz zum Haushalt – ist eine vorhanden, ist sie farblich/mit Symbol hervorgehoben, da sie oft wichtige Hinweise für die Annahme enthält. Haushaltsgröße und Anzahl der Personen unter 3 Jahren werden als große Zahlen dargestellt, da diese beiden Werte bei jeder Annahme relevant sind. Die weiteren Haushaltspersonen werden darunter kompakt zeilenweise aufgelistet (Name, Geburtsdatum/Alter, Geschlecht, Land; nicht im Haushalt lebende Personen sind eigens gekennzeichnet und zählen nicht zur Haushaltsgröße). Bei aktivem Ausgabetag folgt die Eingabe einer Ticket-Nummer, um den Kunden mit **Annehmen** der laufenden Ausgabe zuzuweisen. Ein gesperrter Kunde erhält kein Ticket – auch dann nicht, wenn er gesperrt wurde, nachdem er hier angezeigt wurde: Die Anwendung lehnt die Zuweisung mit einer Meldung ab und lädt den Kunden neu, sodass das Statusband dann GESPERRT samt Sperrgrund zeigt. Ein Kunde mit abgelaufener Gültigkeit kann dagegen weiterhin angenommen werden. Der gesamte Ablauf ist so kompakt gehalten, dass er ohne Scrollen auf einen Bildschirm passt. Ist bereits ein Ticket zugewiesen, kann die Eingabe über **Abbrechen** verworfen bzw. das Ticket über den Papierkorb-Button wieder gelöscht werden.

![Kunden-Annahme mit Kunde](images/anmeldung-annahme-kunde.jpg)

## Kulanzpaket

Manchmal bekommt jemand ein Paket, der noch kein Kunde ist – etwa eine Person, die zur Aufnahme gekommen ist, aber die nötigen Unterlagen nicht dabei hat. Damit sie trotzdem aufgerufen wird und auf der Kundenliste steht (statt händisch nachgetragen zu werden), gibt es in der **Kunden-Annahme** die Schaltfläche **Kulanzpaket**. Ein Kulanzpaket bekommt **keine Ticket-Nummer**: Kulanzpakete kommen ganz am Ende dran – nach allen Tickets, in der Reihenfolge, in der sie ausgegeben wurden. Die Schaltfläche öffnet einen Dialog mit diesen Feldern:

- **Vorname**, **Nachname** und **Geburtsdatum**: Wer das Paket bekommt (alle drei Pflicht), am besten so wie im Ausweis.
- **Personen**: Für wie viele Personen das Paket ist (mindestens 1).
- **davon unter 3 Jahren**: Wie viele davon Kleinkinder sind; das kann nicht mehr sein als die Personenanzahl.

Sobald Vorname, Nachname und Geburtsdatum eingegeben sind, zeigt der Dialog, ob diese Person schon einmal ein Kulanzpaket bekommen hat: entweder "Noch kein Kulanzpaket an diese Person ausgegeben." oder "Bereits … Kulanzpakete erhalten" mit Datum, Name, Geburtsdatum und Personenanzahl jedes früheren Pakets. Gefunden wird ein früheres Paket auch bei kleinen Abweichungen – nach denselben Regeln wie die Duplikaterkennung bei Kunden: bei gleichem Geburtsdatum und ähnlichem Namen (Tippfehler, andere Schreibweise wie "Mohamed"/"Mohammed", Vor- und Nachname vertauscht) mit dem Zusatz "(ähnlicher Name)", und bei gleichem Namen mit anderem Geburtsdatum (etwa ein Tippfehler im Datum) mit dem Zusatz "(gleicher Name, anderes Geburtsdatum)" – dann ohne das gespeicherte Geburtsdatum, da es nur über den Namen gefunden wurde. Groß-/Kleinschreibung spielt keine Rolle. So lässt sich die Aussage "Ich war schon einmal da" sofort überprüfen.

Nach denselben Regeln wird auch unter den registrierten Kunden gesucht – über alle Personen eines Haushalts, nicht nur die Hauptperson. Gibt es einen Treffer, erscheint darüber rot der Hinweis "Möglicherweise bereits Kunde – bitte normal über die Kundennummer annehmen" mit Kundennummer, Name, Geburtsdatum, ob es eine weitere Person im Haushalt ist, und ob der Kunde gültig, abgelaufen oder gesperrt ist. Ist die Person bereits Kunde, wird sie wie gewohnt über die Kundennummer angenommen; ist der Kunde gesperrt, soll ein Kulanzpaket die Sperre nicht umgehen. Der Hinweis ist nur eine Information – ob es ein weiteres Paket gibt, entscheidet das Team. Wurde der Kunde nur über den Namen gefunden (anderes Geburtsdatum), steht sein Geburtsdatum nicht dabei.

![Kulanzpaket – Person ist möglicherweise bereits Kunde](images/anmeldung-kulanzpaket-kunde.jpg)

Bitte jeder Person, die ein Kulanzpaket bekommt, das Blatt **Datenschutzerklärung (Kulanzpaket)** mitgeben. Es erklärt, welche Daten gespeichert werden, wofür und wie lange; unterschreiben muss sie nichts. Am besten vor der Ausgabe einige Blätter ausdrucken, siehe [Kulanzpakete-Liste](#kulanzpakete-liste).

Der Name erscheint weder auf der Kundenliste noch am Ticket-Monitor. Nach einem Jahr (gerechnet ab dem Tag der Ausgabe) werden Name und Geburtsdatum automatisch gelöscht; das Paket selbst bleibt mit seiner Personenanzahl für die Statistik erhalten. Mit **Ausgeben** wird das Kulanzpaket vergeben; es erscheint als "Zuletzt angenommen: Kulanzpaket (… Personen) → wird am Ende aufgerufen" und kann wie ein normaler Check-in über **Rückgängig** wieder zurückgenommen werden, solange es noch nicht aufgerufen wurde.

![Kulanzpaket ausgeben](images/anmeldung-kulanzpaket.jpg)

Ein Kulanzpaket verhält sich danach wie jedes andere Ticket, mit diesen Unterschieden:

- Kulanzpakete werden erst aufgerufen, wenn alle Tickets mit Nummer durch sind – auch ein Kunde, der nach einem Kulanzpaket angenommen wurde, kommt vorher dran. Am **Ticket-Monitor** steht dann statt einer Nummer "Kulanzpaket", am **Ticket-Monitor – Steuerung** ebenso, und statt Haushaltsnummer und Name "Kulanzpaket (… Personen)". **Ticket zurück** geht in derselben Reihenfolge zurück. Da für ein Kulanzpaket kein Unkostenbeitrag anfällt, gibt es dort statt "bezahlt / nicht bezahlt / teilweise bezahlt" nur die Schaltfläche **Weiter (Kulanzpaket)** (Tastenkürzel Enter); **Überspringen** funktioniert wie gewohnt.
- Auf der **Kundenliste** stehen die Kulanzpakete am Ende, nach allen Tickets – ohne Ticket-Nummer ("–") und in der Spalte der Kundennummer mit "Kulanz" – und zählen bei der Anzahl der Haushalte und Personen mit. Fällt die Halbzeit in die Kulanzpakete, steht oben "Halbzeit – bei den Kulanzpaketen".
- In der **Übersicht** zählt es als angemeldetes Ticket mit seinen Personen.
- Unter **Kunden → Auswertungen → Kulanzpakete** sind alle ausgegebenen Kulanzpakete aufgelistet, siehe [Kulanzpakete-Liste](#kulanzpakete-liste).
- Im **Tagesreport** und im Statistik-Export werden Kulanzpakete als eigene Zahl geführt ("Kulanzpakete / Personen"), nicht als Haushalte – in die Auswertungen nach Alter, Herkunftsland und Haushaltsgröße fließen sie nicht ein, da zu den Personen nichts weiter bekannt ist. Bei den versorgten Personen im Statistik-Export sind sie mitgezählt.

![Ticket-Monitor – Steuerung bei einem Kulanzpaket](images/anmeldung-ticketmonitor-kulanzpaket.jpg)

<a id="kulanzpakete-liste"></a>
### Kulanzpakete-Liste

Unter **Kunden → Auswertungen → Kulanzpakete** werden alle ausgegebenen Kulanzpakete aufgelistet, die neueste Ausgabe zuerst – mit Datum der Ausgabe, Name, Geburtsdatum und Personenanzahl (samt Kleinkindern unter 3 Jahren). Über das Feld **Name suchen** lässt sich die Liste auf einen Namen eingrenzen; Groß-/Kleinschreibung, Umlaute und "ß"/"ss" spielen dabei keine Rolle. Die Seite steht allen Benutzern mit der Berechtigung für die Kunden-Annahme zur Verfügung.

Die Schaltfläche **Datenschutzerklärung (Kulanzpaket)** neben der Überschrift erstellt das Informationsblatt als PDF-Datei zum Ausdrucken. Es enthält keine Personendaten und ist für alle gleich; eine laufende Ausgabe ist dafür nicht nötig.

![Kulanzpakete-Liste](images/anmeldung-kulanzpakete-liste.jpg)

Ist bei einem Paket die Aufbewahrungsfrist von einem Jahr abgelaufen, steht statt des Namens "gelöscht" – das Paket selbst bleibt für die Statistik in der Liste.

## Scanner

**"Scanner" ist in der Regel kein eigenes Gerät, sondern ein normales Smartphone**: Unter **Anmeldung → Scanner** wird auf einem Mobiltelefon (oder Tablet/PC) im Browser dessen Kamera als Barcode-/QR-Code-Scanner für Kundenausweise verwendet. Jedes Gerät, auf dem diese Seite geöffnet wird, meldet sich als eigener Scanner an und kann anschließend unter **Kunden-Annahme** ausgewählt werden. Die Seite ist für die Bedienung mit einer Hand am Telefon ausgelegt und läuft in zwei aufeinanderfolgenden Ansichten ab:

**Kopplungs-Ansicht** (bevor die Kamera das erste Mal erfolgreich gestartet ist): Die Scanner-Nummer wird groß und zentriert angezeigt, damit sie quer durch den Raum vorgelesen und in der **Kunden-Annahme** ausgewählt werden kann. Darunter befindet sich das Dropdown **Kamera**, über das bei mehreren Kameras am Gerät (z. B. Front-/Rückkamera eines Handys) die gewünschte ausgewählt werden kann – ohne gespeicherte Auswahl wird automatisch die Rückkamera bevorzugt. Der Status zeigt "Bereit" bzw. "Nicht bereit", je nachdem ob die Kamera aktiv ist. Ist am Gerät keine Kamera verfügbar, erscheint stattdessen die Meldung "Es wurde keine Kamera gefunden. Bitte schließen Sie eine Kamera an und laden Sie die Seite neu."

![Scanner](images/anmeldung-scanner.jpg)

**Scan-Ansicht** (sobald die Kamera das erste Mal erfolgreich gestartet hat): Das Kamerabild rückt in den Vordergrund, die Scanner-Nummer wird zu einer kleinen Anzeige in der oberen Ecke verkleinert. Unterstützt das Gerät eine Taschenlampe, erscheint oben rechts ein Taschenlampen-Symbol zum Ein-/Ausschalten (z. B. für dunkle Ladezonen).

Ein erfolgreich erkannter Code wird unmissverständlich bestätigt: Der Bildschirm blendet kurz eine großflächige Farbfläche mit der erkannten Kundennummer ein (grün bei einem neuen Scan, orange bei einem unmittelbar wiederholten Scan desselben Codes), zusätzlich vibriert das Gerät (sofern unterstützt) und gibt einen kurzen Signalton aus.

![Scanner aktiv](images/anmeldung-scanner-aktiv.jpg)

Bricht während des Scannens entweder die Kamera oder die Anmeldung des Scanners beim Server ab, wird das Kamerabild vollflächig mit der Meldung "Verbindung getrennt" überlagert, statt dass dies nur an einem kleinen Status-Symbol erkennbar wäre – über den Button **Erneut verbinden** kann die Anmeldung neu versucht werden.

Damit der Bildschirm während einer laufenden Ausgabe nicht von selbst sperrt, wird er – sofern vom Gerät/Browser unterstützt – automatisch wachgehalten.

## Ticket-Monitor – Steuerung

Unter **Anmeldung → Ticket-Monitor** wird der Ablauf der Ticket-Ausgabe gesteuert, die auf einem zweiten Bildschirm (Kundenanzeige) für die wartenden Kunden sichtbar ist. Der Bildschirm ist um die eine Aktion aufgebaut, die während einer Ausgabe hunderte Male wiederholt wird – das Aufrufen des nächsten Tickets – alles andere (Startzeit, Umschalten der Anzeige, Vorschau) ist daneben untergebracht.

![Ticket-Monitor Steuerung](images/anmeldung-ticketmonitor-steuerung.jpg)

- **Aktuelles Ticket**: Die gerade aufgerufene Ticket-Nummer wird sehr groß dargestellt, daneben die Warteschlangen-Info ("X / Y verarbeitet", "Z verbleibend"). Ist dem Ticket ein Kunde zugeordnet, werden Haushaltsnummer und Name direkt darunter angezeigt. Mit den Pfeilen links und rechts über der Ticket-Nummer kann in der Warteschlange zurück- und wieder vorgeblättert werden – der Zurück-Pfeil öffnet das zuletzt abgeschlossene Ticket wieder, der Vor-Pfeil schließt es erneut, ohne die dabei bereits getroffene Bezahlt-Entscheidung zu ändern. Der Vor-Pfeil ist daher nur aktiv, solange zuvor zurückgeblättert wurde; ganz vorne in der Warteschlange geht es ausschließlich über die **Weiter**-Buttons weiter.
- **Weiter (bezahlt) / Weiter (nicht bezahlt)**: Schaltet zum nächsten Ticket weiter und vermerkt gleichzeitig, ob der Unkostenbeitrag beglichen wurde. **Weiter (bezahlt)** ist als primäre, gefüllte Aktion hervorgehoben, **Weiter (nicht bezahlt)** als davon klar unterscheidbare, umrandete Aktion – zusätzlich funktionieren die Tastenkürzel **Enter** (bezahlt) und **N** (nicht bezahlt), solange kein Eingabefeld oder Dialog aktiv ist.
- **Weiter (teilweise bezahlt)**: Kann ein Kunde nur einen Teil des Unkostenbeitrags zahlen (z. B. 3 € statt 4 €), öffnet dieser Button einen Dialog für den **bezahlten Betrag**; mit **Weiter** (oder Enter im Feld) wird zum nächsten Ticket weitergeschaltet. Nach Abschluss der Ausgabe wird nur der fehlende Rest (im Beispiel 1 €) als offener Unkostenbeitrag vorgemerkt. **Abbrechen** lässt das Ticket offen. Tastenkürzel: **T**. Mehr dazu unter [Unkostenbeitrag teilweise bezahlt](#teilweise-bezahlt).
- **Überspringen (Kunde nicht da)**: Ist der aufgerufene Kunde gerade nicht da, schaltet dieser Button zum nächsten Ticket weiter, ohne eine Bezahlt-Entscheidung zu vermerken – für ein übersprungenes Ticket wird kein Unkostenbeitrag verrechnet, auch keiner als offener Betrag für die nächste Ausgabe. Es zählt danach wie ein abgeschlossenes Ticket. Kommt der Kunde doch noch, öffnet der Zurück-Pfeil das übersprungene Ticket wieder; es wird dann mit **Weiter (bezahlt)** bzw. **Weiter (nicht bezahlt)** ganz normal abgeschlossen.
- **Unkostenbeitrag (bestehend)**: Direkt am Ticket-Panel angehängt, da er sich immer auf den gerade aufgerufenen Haushalt bezieht. Zeigt einen noch offenen Unkostenbeitrag des aktuellen Kunden aus einer früheren Ausgabe. Mit **Alles bezahlt** wird der offene Betrag zur Gänze als bezahlt vermerkt, über **Betrag eintragen** ein Teilbetrag erfasst und über **Betrag bearbeiten** ein bereits eingetragener Betrag korrigiert – jede Aktion öffnet einen eigenen Dialog.
- **Monitor zeigt**: Ein Umschalter (Startzeit / Aktuelles Ticket) zeigt auf einen Blick, was der Kundenmonitor gerade anzeigt. Bei **Startzeit** erscheint zusätzlich das Eingabefeld für die Uhrzeit, ab der die Ticket-Nummern hochgezählt werden sollen, mit **Anzeigen** (oder Enter im Eingabefeld) zum Bestätigen. Die angezeigte Startzeit bleibt auch für einen erst danach geöffneten Monitor erhalten. **Aktuelles Ticket** springt sofort zur laufenden Ticket-Nummer.
- **Live-Ansicht**: Maßstabsgetreue Vorschau (16:9) dessen, was auf dem Kundenmonitor angezeigt wird, mit einer Kennzeichnung, ob die Verbindung zum Monitor besteht. Über **Monitor öffnen** wird die Vollbildansicht (siehe unten) in einem neuen Fenster/Tab geöffnet, das z. B. auf einen zweiten Bildschirm gezogen werden kann.

<a id="teilweise-bezahlt"></a>
### Unkostenbeitrag teilweise bezahlt

![Ticket-Monitor – Dialog "teilweise bezahlt"](images/anmeldung-ticketmonitor-teilweise-bezahlt.jpg)

**Falschen Betrag korrigieren:** Solange die Ausgabe läuft, lässt sich ein Tippfehler einfach ausbessern: mit dem Zurück-Pfeil bis zu diesem Ticket zurückblättern und es über **Weiter (teilweise bezahlt)** mit dem richtigen Betrag erneut abschließen – oder über **Weiter (bezahlt)** bzw. **Weiter (nicht bezahlt)**, wenn das die richtige Wahl gewesen wäre. Es zählt immer die letzte Auswahl. Wurden danach schon weitere Tickets aufgerufen, geht es mit dem Vor-Pfeil wieder nach vorne; deren Bezahlt-Entscheidungen bleiben unverändert. Nach Abschluss der Ausgabe ist der Rest beim Kunden vorgemerkt und wird dort über den Button **Unkostenbeitrag → Betrag bearbeiten** korrigiert.

**Wo der offene Rest zu sehen ist** (ab dem Abschluss der Ausgabe):

- in der [Detailansicht des Kunden](kunden.md#kunden-detail) im Kopfbereich und am Button **Unkostenbeitrag**,
- in der [Kundensuche](kunden.md#kunden-suchen) in der Spalte "Offener Unkostenbeitrag" und über den Filter "Unkostenbeitrag offen",
- beim nächsten Besuch am Ticket-Monitor – Steuerung unter **Unkostenbeitrag (bestehend)**.

**Nicht verwechseln mit "Betrag eintragen":** **Weiter (teilweise bezahlt)** gilt für den Unkostenbeitrag der **heutigen** Ausgabe. **Betrag eintragen** unter **Unkostenbeitrag (bestehend)** gilt für Schulden aus **früheren** Ausgaben. Zahlt ein Kunde beides, wird zuerst der alte Betrag unter **Unkostenbeitrag (bestehend)** vermerkt und danach das Ticket mit einem der **Weiter**-Buttons abgeschlossen.

## Ticket-Monitor – Vollbildansicht

Die Vollbildansicht (`/anmeldung/ticketmonitor`) zeigt ausschließlich die aktuelle Ticket-Nummer in großer Schrift und ist für die Anzeige auf einem separaten Kundenbildschirm (z. B. einem Fernseher im Warteraum) gedacht.

![Ticket-Monitor Vollbild](images/anmeldung-ticketmonitor-fullscreen.jpg)

- **Vollbild-Button**: Unten rechts blendet ein Button die Browser-Oberfläche komplett aus (Vollbildmodus); nach dem Klick verschwindet er wieder von selbst, erscheint aber erneut, sobald der Vollbildmodus (z. B. über Esc) wieder verlassen wird.
- Solange die Seite geöffnet ist, verhindert die Anwendung, dass der Bildschirm des Anzeigegeräts automatisch in den Ruhezustand wechselt (sofern der Browser dies unterstützt) – auch nach einem Tab-Wechsel wird das beim Zurückkehren automatisch erneut sichergestellt.
- Wechselt die angezeigte Ticket-Nummer, wird sie kurz animiert (Skalierung/Aufblitzen), damit ein Wechsel auch im Augenwinkel auffällt; darunter erscheint zusätzlich klein die zuvor aufgerufene Nummer (z. B. "Zuvor: 41"), falls jemand den Wechsel verpasst hat. Über den Link-Parameter `?sound=1` (z. B. `/anmeldung/ticketmonitor?sound=1`) lässt sich zusätzlich ein kurzer Ton bei jedem Ticketwechsel aktivieren – nützlich für Räume, in denen der Monitor außerhalb des direkten Sichtfelds hängt.
- Bricht die Verbindung zum Server ab, wird das anstelle eines kleinen Hinweises groß und zentriert mit "Verbindung getrennt" sowie dem Zeitpunkt der letzten Anzeige angezeigt, damit das auch aus einiger Entfernung auffällt; sobald die Verbindung wiederhergestellt ist, aktualisiert sich die Anzeige automatisch.
- Wird eine neue Version der Anwendung eingespielt, lädt sich die Vollbildansicht innerhalb von etwa einer halben Stunde von selbst neu und zeigt danach wieder die aktuelle Ticket-Nummer; am Anzeigegerät muss dafür niemand etwas tun. Auf allen anderen Seiten erscheint stattdessen der Hinweis "Eine neue Version ist verfügbar." mit der Schaltfläche **Neu laden**, damit keine laufende Eingabe verloren geht.
