# Changelog

Diese Datei dokumentiert die nennenswerten Änderungen an Tafel Admin auf Deutsch, kurz und knapp gehalten. Jede neue Funktion oder Korrektur, die für Anwender:innen sichtbar ist, ergänzt hier einen Eintrag unter `## [Unreleased]`. Die Release-Pipeline übernimmt neu hinzugekommene Zeilen automatisch in die Release-Notes auf GitHub (siehe `release.yml` und CLAUDE.md, Abschnitt "Changelog").
Jeder Eintrag ist eine einzelne, nicht umgebrochene Zeile, die mit `- ` beginnt - die Release-Pipeline erkennt einen neuen Changelog-Eintrag genau daran.
## [Unreleased]
- Benutzer und Kunden → Anlegen/Bearbeiten: Die Leiste mit "Speichern" bleibt jetzt immer ganz am unteren Bildschirmrand, statt am Seitenende nach oben zu rutschen.
- Dunkles Design: Rot umrandete Schaltflächen wie "Entfernen" oder "Löschen" sind jetzt besser lesbar.

## [1.39.4] - 2026-12-29
- Kunden → Detailansicht → Dokumente: Der Hinweis "Kein Scanner verfügbar" verschwindet jetzt auch dann von selbst, wenn der Scanner-Ordner nur ganz kurz nicht erreichbar war.

## [1.39.0] - 2026-12-20
- Anmeldung → Kulanzpaket: Ein Kulanzpaket bekommt keine Ticket-Nummer mehr; Kulanzpakete werden ganz am Ende nach allen Tickets in der Reihenfolge der Ausgabe aufgerufen (Ticket-Monitor zeigt "Kulanzpaket") und stehen am Ende der Kundenliste; bereits ausgegebene Kulanzpakete verlieren ihre Ticket-Nummer, und die Kulanzpakete-Liste zeigt keine Ticket-Nummer mehr.

## [1.38.0] - 2026-12-18
- Auswertungen → Kulanzpakete: Neue Schaltfläche "Datenschutzerklärung (Kulanzpaket)" erstellt ein Informationsblatt zum Ausdrucken und Mitgeben an Personen, die ein Kulanzpaket bekommen; der Dialog "Kulanzpaket ausgeben" erinnert daran.

## [1.37.0] - 2026-12-18
- Anmeldung: Neue Schaltfläche "Kulanzpaket" gibt Personen ohne Kundennummer (z. B. wenn die Unterlagen für die Aufnahme fehlen) ein Ticket mit Personenanzahl; Name und Geburtsdatum werden erfasst, der Dialog zeigt frühere Kulanzpakete derselben Person und passende registrierte Kunden (auch bei Tippfehlern im Namen oder Geburtsdatum), und nach einem Jahr wird der Name automatisch gelöscht; es wird am Ticket-Monitor aufgerufen, steht auf der Kundenliste als "Kulanz" an seiner Ticket-Nummer und wird im Tagesreport und im Statistik-Export als Kulanzpakete gezählt.
- Auswertungen: Neue Seite "Kulanzpakete" listet alle ausgegebenen Kulanzpakete mit Datum, Ticket-Nummer, Name, Geburtsdatum und Personenanzahl und lässt sich nach Namen durchsuchen.

## [1.36.0] - 2026-12-16
- Anmeldung → Ticket-Monitor - Steuerung: Mit "Weiter (teilweise bezahlt)" (Tastenkürzel T) lässt sich erfassen, dass ein Haushalt nur einen Teil des Unkostenbeitrags gezahlt hat (z. B. 3 € statt 4 €); nach Abschluss der Ausgabe wird nur der fehlende Rest als offener Unkostenbeitrag vorgemerkt.

## [1.35.17] - 2026-12-12
- Übersicht → Routenstatus: Das Häkchen bei erfassten Routen sitzt wieder mittig neben dem Routennamen statt etwas zu hoch.
- Kunden → Detailansicht: Der Button zum Erfassen einer neuen Notiz ist jetzt mit "Neue Notiz" beschriftet und steht zusätzlich im Tab "Notizen", statt nur als grünes "+" bei "Aktuellste Notiz".
- Kunden → Dokumente: Ist der Scanner-Ordner nicht erreichbar, ist die Quelle "Scanner" ausgegraut und es erscheint "Kein Scanner verfügbar", statt einen leeren Ordner anzuzeigen; sobald er wieder erreichbar ist, steht sie von selbst wieder zur Verfügung.
- Support-Anfrage: Der mitgeschickte Screenshot zeigt die Seite wieder in der Schrift der Anwendung; Button-Beschriftungen erscheinen darin nicht mehr abgeschnitten oder in einer Serifenschrift.

## [1.35.10] - 2026-11-15
- Kunden: Das erste Stammdatenblatt, der erste Kundenausweis und die übrigen PDFs nach einem Update oder Neustart brauchen nicht mehr einige Sekunden, weil der Server das PDF-Erstellen schon beim Start vorbereitet.

## [1.35.7] - 2026-11-02
- Ticket-Monitor, Übersicht und die übrigen Live-Anzeigen bleiben nicht mehr minutenlang stehen, wenn ein Gerät (z. B. ein Handy ohne Netz oder ein Laptop im Ruhezustand) die Verbindung verliert, ohne sie zu schließen; außerdem belasten viele gleichzeitig geöffnete Übersichten den Server bei jeder Änderung deutlich weniger.
- Kundensuche, Anmeldung zur Ausgabe, Ticket-Monitor und Übersicht antworten bei vielen Kunden und an Tagen mit vielen Tickets deutlich schneller; die Suchergebnisse bleiben dabei dieselben.

## [1.35.6] - 2026-11-01
- Anmeldung: Das Prüfen des Passworts braucht deutlich weniger Rechenzeit und Arbeitsspeicher, die Anmeldung geht dadurch schneller, und viele gleichzeitige Anmeldungen bringen den Server nicht mehr ins Stocken; ist er trotzdem kurz ausgelastet, erscheint die Bitte, es gleich noch einmal zu versuchen, statt dass die Anmeldung hängen bleibt.

## [1.35.3] - 2026-10-27
- Logistik → Warenerfassung: Ein geleertes Mengenfeld (z. B. beim Löschen der Zahl, bevor die neue eingetippt wird) führt nicht mehr zu "Die Anfrage war ungültig oder unvollständig." und hält danach erfasste Mengen nicht mehr in der Warteschlange zurück; verlässt man das leere Feld, erscheint wieder die zuletzt gespeicherte Menge.

## [1.35.0] - 2026-10-18
- Anmeldung und Kundendetails: Ein Doppelklick auf "Ticket löschen" oder "Rückgängig" löscht das Ticket nur noch einmal, statt mehrere Fehlermeldungen ("Interner Serverfehler!", "Löschen des Tickets ... fehlgeschlagen!") zu zeigen, obwohl das Ticket gelöscht wurde.
- Ein Tab, der über ein Update hinweg offen geblieben ist, lädt eine Seite, deren Programmteile es nicht mehr gibt, jetzt einmal automatisch neu, statt das Öffnen stillschweigend zu verweigern; außerdem erscheint der Hinweis "Eine neue Version ist verfügbar" (und das automatische Neuladen des Ticketmonitors) jetzt zuverlässig.
- Kunden → Kunden suchen: Während einer Ausgabe führt das neue Feld "Ticketnummer der laufenden Ausgabe" direkt zum Kunden, der dieses Ticket erhalten hat - etwa wenn ein Kunde nur mit seiner Ticketnummer kommt.
- Ticket-Monitor - Steuerung: Mit "Überspringen (Kunde nicht da)" geht es zum nächsten Ticket weiter, ohne einen Unkostenbeitrag zu verrechnen; kommt der Kunde doch noch, öffnet der Zurück-Pfeil das übersprungene Ticket wieder.
- Einstellungen → Grenzwerte: Ein Betrag lässt sich jetzt auch im Voraus mit einem späteren Gültigkeitsbeginn hinterlegen (z. B. die Werte des nächsten Jahres ab 01.01.), wird in der neuen Spalte "Geplant" neben dem aktuellen Betrag angezeigt, kann bis dahin geändert oder entfernt werden, und ein Hinweis oben zeigt, ab wann bereits neue Beträge hinterlegt sind.
- Die Einkommensgrenzen für 2027 (Armutsgefährdungsschwelle EU-SILC 2025: 1.827 € für einen Einpersonenhaushalt) sind bereits hinterlegt und gelten automatisch ab 01.01.2027; Familienbeihilfe, Kinderabsetzbetrag und Geschwisterstaffelung bleiben 2027 unverändert.

## [1.34.1] - 2026-10-17
- Der Bestätigungscode in der E-Mail zur Zwei-Faktor-Anmeldung wird von E-Mail-Programmen nicht mehr als Telefonnummer erkannt und verlinkt.
- Mein Konto → Zwei-Faktor-Authentifizierung: Ein Sicherheitsschlüssel (z. B. ein YubiKey) lässt sich jetzt über "Sicherheitsschlüssel hinzufügen" direkt einrichten, ohne dass der Browser zuerst den Passkey im Gerät oder ein Smartphone anbietet; der Hinweistext erklärt, dass ein Sicherheitsschlüssel auch an gemeinsam genutzten PCs funktioniert, und empfiehlt einen Ersatzschlüssel.

## [1.34.0] - 2026-10-17
- Die Sperre eines Kunden lässt sich jetzt über "Weitere Aktionen → Sperre bearbeiten" ändern (Kategorie, Sperrgrund und Enddatum), ohne den Kunden zuerst entsperren zu müssen; Zeitpunkt und Benutzer der ursprünglichen Sperrung bleiben dabei erhalten.
- Beim Sperren eines Kunden ist die Kategorie nicht mehr mit "Sonstiger Grund" vorausgewählt, sondern muss bewusst gewählt werden; bestehende Sperren ohne Kategorie erhalten einmalig "Sonstiger Grund".

## [1.33.0] - 2026-10-16
- Mein Konto → Zwei-Faktor-Authentifizierung zeigt jetzt oben, ob und wie viele Methoden das Konto schützen, und warnt, wenn nur eine leicht zu verlierende eingerichtet ist (etwa nur der Code per E-Mail oder ein einzelner Passkey); jede Methode steht in einer eigenen, aufklappbaren Zeile, in der sie auch entfernt wird, Passkeys zeigen ihre Art (Gerät oder Sicherheitsschlüssel), und das Bestätigen mit einer bestehenden Methode geschieht in einem gemeinsamen Fenster.

## [1.32.0] - 2026-10-16
- Mein Konto → Zwei-Faktor-Authentifizierung: Neben der Authenticator-App und dem Code per E-Mail gibt es jetzt den Passkey als dritte Methode (Fingerabdruck, Gesichtserkennung, Geräte-PIN oder Sicherheitsschlüssel) - zusätzlich zu einer anderen Methode oder für sich allein; bei der Anmeldung genügt dann "Mit Passkey bestätigen" statt eines Codes. Geht das Gerät mit dem einzigen Passkey verloren, setzt ein Administrator die Zwei-Faktor-Authentifizierung in der Benutzerverwaltung zurück.

## [1.31.0] - 2026-10-16
- Eine geänderte eigene E-Mail-Adresse wird erst übernommen, nachdem sie über einen Link an die bisherige Adresse bestätigt wurde.
- Neu: "Passwort vergessen?" auf der Anmeldeseite - wer eine E-Mail-Adresse hinterlegt hat, erhält einen einmal gültigen Link (eine Stunde gültig) und vergibt damit selbst ein neues Passwort.
- Die Suche nach Kunden, Benutzern und Mitarbeitern ignoriert jetzt Akzente und Sonderzeichen (z. B. findet "Ozturk" auch "Öztürk"), findet Kunden auch über Geburtsdatum und Arbeitgeber und Benutzer über die E-Mail-Adresse; die Mitarbeitersuche ist tippfehlertolerant wie die Kundensuche.
- Lehnt die Anwendung ein neues Fahrzeug ab (etwa weil ein anderes Fahrzeug das Kennzeichen inzwischen erhalten hat), steht der Grund jetzt direkt im Fenster "Fahrzeug anlegen", das offen bleibt, statt erst nach dem Schließen als Meldung zu erscheinen.
- Neu unter Mein Konto: "Sitzungen" zeigt, auf welchen Geräten man angemeldet ist, und beendet einzelne oder alle anderen Sitzungen; Administratoren können auf der Detailseite eines Benutzers alle seine Sitzungen beenden. Ein neues Passwort sowie das Deaktivieren, Umbenennen oder Löschen eines Benutzers melden ihn überall sofort ab, und "Abmelden" beendet nur noch die Sitzung auf diesem Gerät. Nach dem Einspielen dieser Version muss sich jede:r einmal neu anmelden.
- Neue Passwörter dürfen keine häufig verwendeten Passwörter, keine Zeichenfolgen wie "1234" oder "abcd" und nicht vier gleiche Zeichen hintereinander mehr enthalten.
- In der Schnellsuche (Strg+K) öffnet die Eingabetaste jetzt zuverlässig den ersten Treffer zur gerade eingetippten Eingabe statt eines Treffers der vorherigen Eingabe; in der Kunden- und Benutzersuche bricht ein spät eintreffendes Suchergebnis das Öffnen eines angeklickten Treffers nicht mehr ab.
- Seiten hinter der Anmeldung laden schneller, weil die Anwendung die Benutzerdaten pro Seitenwechsel nur noch einmal statt mehrmals abfragt.
- Ein gesperrter Kunde erhält kein Ticket mehr, auch nicht über eine Seite, die vor dem Sperren geöffnet wurde; die Anmeldung zeigt dann die Sperre an.
- Die Mitarbeitersuche behandelt "%" und "_" jetzt als normale Zeichen, statt dabei alle Mitarbeiter zu finden.
- Ein Kennzeichen kann nur noch einmal vergeben werden: Der Dialog "Fahrzeug anlegen" erkennt ein bestehendes Fahrzeug jetzt auch, wenn er geöffnet wurde, bevor die Fahrzeugliste geladen war, und der Server lehnt ein doppeltes Kennzeichen ab.
- Neue "Notfallliste": ein druckbares PDF aller aktuell bezugsberechtigten Kunden (mit Sperren) für den Fall, dass die Anwendung während einer Ausgabe nicht erreichbar ist; mit eigener Berechtigung, jeder Abruf wird im Zugriffsprotokoll festgehalten.
- Die Seitenleiste zeigt jetzt in "Mein Konto" und in den Einstellungen statt des Hauptmenüs die Themen bzw. Bereiche dieses Teils, nach Gruppen geordnet und mit "Zurück zur Anwendung" ganz oben; die Reiter in "Mein Konto" entfallen dafür, und die Themen von "Mein Konto" lassen sich auch über die Schnellsuche (Strg+K) öffnen.
- Im Zugriffsprotokoll heißen die protokollierten Abrufe der Kunden-Auswertungen (Über Limit, Gesperrt, Neu & Verlängert, Duplikate, Vorschau beim Zusammenführen) und der Protokoll-Abfragen jetzt auf Deutsch statt mit ihrem technischen Namen, und ihre Filterangaben stehen ohne irreführendes "Nr." davor.
- Der Seitentitel in der Kopfzeile überdeckt bei geöffneter Ausgabe und eingeblendeter Seitenleiste nicht mehr die Uhrzeit, und in der Waren-Eingabe am Handy passen die Reiter "Route" und "Waren" samt ihrem Speicherstand wieder vollständig in die Breite (dort steht nur noch das Symbol ✓, ● bzw. !); dazu zeigen 31 Abbildungen im Benutzerhandbuch wieder den aktuellen Stand der Anwendung.
- Die 500-Fehlerseite verweist für eine Support-Anfrage jetzt richtig auf die Kopfzeile statt auf das Hauptmenü, und beim Löschen eines Benutzers steht zwischen Benutzername und Name wieder ein Leerzeichen.

## [1.30.2] - 2026-10-13
- Ein falsch eingegebenes Passwort zählt wieder als ein Fehlversuch: bisher wurde die abgelehnte Anmeldung im Hintergrund ein zweites Mal gesendet, sodass die Sperre nach der Hälfte der eingestellten Versuche griff, jeder Tippfehler zweimal unter "Anmeldeversuche" stand und die Fehlermeldung doppelt so lange auf sich warten ließ. Dasselbe gilt für jede andere Aktion, die mangels Berechtigung abgelehnt wird - auch sie wird nicht mehr wiederholt.
- Das Anwendungsprotokoll meldet eine abgerissene Live-Verbindung nur noch einmal statt einmal pro abonniertem Thema (bisher vier bis fünf gleichlautende Zeilen), und jede offene Live-Verbindung erhält nur noch ein Lebenszeichen pro Intervall.
- Nach der Eingabe des Codes der Zwei-Faktor-Authentifizierung erscheint im Anwendungsprotokoll kein Client-Fehler "NG05601" mehr, wenn im Browser kein Service Worker registriert ist, und die Push-Registrierung des Geräts wird erst nach dem Code abgefragt statt davor (bisher eine abgelehnte Anfrage pro Anmeldung). Ein Client-Fehler, den niemand abgefangen hat, nennt im Protokoll nun auch die Stelle im Programm, an der er entstand.

## [1.30.0] - 2026-10-12
- Neue Versionen werden jetzt ohne Unterbrechung eingespielt, auch während einer Ausgabe: Die Anwendung bleibt dabei erreichbar, und geöffnete Seiten verbinden sich von selbst mit der neuen Version.
- In der Kundenansicht erstellt "Daten ausdrucken → Stammdaten und Ausweis" jetzt beide Dokumente in einer PDF-Datei (zuerst den Ausweis, danach das Stammdatenblatt); die Einzeldrucke bleiben als "Nur Stammdaten" und "Nur Ausweis" erhalten.
- Screenreader lesen bei "Stopp erledigt" und "Rückgängig machen" in der Routenführung sowie bei "Route in Karte öffnen" in den Routen-Einstellungen jetzt zuerst die sichtbare Beschriftung der Schaltfläche vor - wichtig auch für die Sprachsteuerung, die eine Schaltfläche über ihren sichtbaren Text anspricht.
- Datumsfelder zeigen das Datum jetzt überall als TT.MM.JJJJ und Uhrzeiten im 24-Stunden-Format - unabhängig davon, in welcher Sprache der Browser läuft (bisher erschien z. B. auf einem englisch eingestellten Browser MM/TT/JJJJ). Ein Datum kann wie bisher getippt werden, auch ohne Punkte ("24121980") oder mit zweistelligem Jahr ("1.2.85"), oder über das Kalender-Symbol im Feld ausgewählt werden; eine Eingabe, die kein Datum ist, wird als "Ungültiges Datum" gemeldet.

## [1.29.1] - 2026-10-09
- Die digitale Ausgabe des Kundenausweises ("Daten ausdrucken → Ausweis digital …": Download als PDF oder Bild, Versand per E-Mail) wurde wieder entfernt; der Ausweis wird wie bisher ausgedruckt. Bereits erfasste Versand-Einträge im Verlauf eines Kunden bleiben sichtbar.

## [1.29.0] - 2026-10-08
- Der Kundenausweis kann jetzt digital ausgegeben werden: über "Daten ausdrucken → Ausweis digital …" lässt er sich als PDF im Kartenformat und als Bild herunterladen oder direkt an die beim Kunden hinterlegte E-Mail-Adresse senden; der Versand wird im Verlauf des Kunden festgehalten.

## [1.28.5] - 2026-10-04
- Die Live-Aktualisierung (Übersicht, Ticketmonitor, Glocke) soll in Firefox nicht mehr rund alle 30 Sekunden abreißen und neu aufgebaut werden: die Verbindung läuft nun am Service Worker der Anwendung vorbei.
- Ein abgemeldeter Tab und ein Tab, der noch auf den Code der Zwei-Faktor-Authentifizierung wartet, fragen den Server nicht mehr laufend im Hintergrund an; läuft die Sitzung in einem offen gelassenen Tab ab, wechselt er von selbst zur Anmeldeseite.
- Das Anwendungsprotokoll meldet erwartbare Ergebnisse nicht mehr als Fehler: eine unbekannte Kundennummer, ein falscher Code bei der Anmeldung und eine vom Browser beendete Live-Verbindung erscheinen dort nicht mehr als Client-Fehler bzw. als Fehler mit Stacktrace.
- Der Ticket-Monitor (Vollbildansicht) lädt sich nach dem Einspielen einer neuen Version von selbst neu, statt auf einen Klick auf "Neu laden" zu warten; außerdem fragt jeder offen gelassene Tab nun alle 30 Minuten nach einer neuen Version, sodass der Hinweis "Eine neue Version ist verfügbar." auch ohne erneutes Laden der Seite erscheint.
- Das Server-Zugriffsprotokoll (access.log) enthält pro Anfrage nun die Dauer in Millisekunden und ein Kennzeichen, wie die Verbindung endete (`+` offen gehalten, `-` geschlossen, `X` abgebrochen): eine vom Browser beendete Live-Verbindung steht dort weiterhin mit Status 500, ist am `X` aber von einem echten Serverfehler zu unterscheiden. Eine eigene `server.tomcat.accesslog.pattern`-Einstellung in der `config.yml` kann damit entfallen.
- Die Statusabfrage des Containers (`/actuator/health`) baut nicht mehr bei jedem Aufruf eine Verbindung zum Mailserver auf; ein nicht erreichbarer Mailserver lässt den Container damit nicht mehr als fehlerhaft erscheinen.

## [1.28.4] - 2026-10-03
- Im dunklen Design ist das Logo auf der Anmeldeseite, bei der Code-Eingabe, beim Einrichten der Zwei-Faktor-Authentifizierung und beim erzwungenen Passwortwechsel wieder gut lesbar: es steht dort nun wie in der Seitenleiste auf weißem Grund.

## [1.28.2] - 2026-10-03
- Kunden mit unvollständigen Daten (z. B. ohne Geschlecht) lassen sich wieder sperren, entsperren, deaktivieren und verlängern; bisher schlug das mit "Validierung fehlgeschlagen" fehl. Fehlt ein Geburtsdatum, weist das Verlängern nun ausdrücklich darauf hin, da es für die Einkommensprüfung nötig ist.
- Beim Sperren, Entsperren und Deaktivieren eines Kunden erscheint keine Rückfrage zum Einkommenslimit mehr.
- Ältere Kundennotizen zeigen Zeilenumbrüche wieder als Zeilenumbruch statt als sichtbares `<br/>` im Text.

## [1.28.0] - 2026-09-30
- Auf der Einstellungen-Übersicht hat jede Kachel jetzt ein passendes Symbol.

## [1.27.1] - 2026-09-29
- Neue Seite "Retourkisten" (Logistik → Retourkisten) zeigt je Route und Filiale, welche Kisten wie oft zurückgebracht werden müssen und seit wann; über "Retourniert" wird eine Filiale als erledigt markiert, nicht mitgenommene Kisten bleiben bis zur Rückgabe in der Liste; dieselbe Bestätigung ("Abgegeben") gibt es im Routen-Navi direkt beim Stopp.
- Die Einstellungen sind übersichtlicher: In der Seitenleiste gibt es nur noch einen Menüpunkt "Einstellungen", der eine Übersichtsseite mit allen Einstellungsbereichen nach Themen gruppiert (Logistik, Kunden & Betreuung, System) öffnet; die Schnellsuche (Strg+K) findet weiterhin jeden Bereich direkt.
- Neue Glocke in der Kopfzeile: sie sammelt Push-Benachrichtigungen (auch für Benutzer ohne aktiviertes Push, beim nächsten Login) und Ankündigungen, die Administratoren unter Einstellungen → Ankündigungen für alle Benutzer veröffentlichen, mit Zähler für ungelesene Einträge; neue Ankündigungen werden zusätzlich als Push-Benachrichtigung verschickt (unter Mein Konto → Benachrichtigungen abschaltbar).
- Die Seite "Kunden-Übersicht" heißt jetzt "Neu & Verlängert" (Name der Seite und der zugehörigen Berechtigung) und steht in der Gruppe "Auswertungen" an erster Stelle; die Ausgabe wird dort über eine einfache Auswahlliste statt einem Suchfeld gewählt.
- Die Ausgabe-Auswahl auf den Seiten "Statistiken → Allgemein" und "Einstellungen → E-Mails erneut senden" ist jetzt ebenfalls eine einfache Auswahlliste statt einem Suchfeld.
- Neue Seite "Gesperrte Kunden" (Kunden → Auswertungen → Gesperrte Kunden) listet alle gesperrten Kunden mit Sperrgrund, Sperrdatum und Enddatum und markiert Sperren ohne Enddatum, die überprüft werden müssen; "Bestätigen" startet die Frist für die nächste Überprüfung neu, und wöchentlich erinnert eine neue Benachrichtigung "Sperren überprüfen" daran, solange Überprüfungen offen sind.
- Die ausdruckbare Datenschutzerklärung nennt jetzt unter "Speicherdauer", dass die Daten eines Haushalts mit Hausverbot für die Dauer des Hausverbots aufbewahrt werden, statt nur die allgemeine Löschfrist anzugeben.

## [1.26.0] - 2026-09-28
- Im Kundenformular kann eine weitere Person jetzt per Klick auf "Zum Hauptbezieher machen" zur Hauptbezugsperson des Haushalts gemacht werden; die bisherige Hauptbezugsperson wird dabei automatisch zur weiteren Person.

## [1.25.0] - 2026-09-28
- Eine Kundensperre kann jetzt zusätzlich mit einer Kategorie (Hausverbot, Verstoß gegen die Hausordnung, Missbrauch der Leistungen oder Sonstiger Grund) und einem Datum ("Gesperrt bis") versehen werden, ab dem sie automatisch wieder aufgehoben wird; ohne Datum bleibt die Sperre wie bisher dauerhaft bestehen. Ein mit "Hausverbot" gesperrter Kunde wird zudem nicht mehr automatisch wegen abgelaufener Gültigkeit gelöscht, solange die Sperre besteht.
- Sperren, Entsperren, Verlängern und Deaktivieren eines Kunden lösen jetzt keine Duplikat-Meldung ("Möglicherweise bereits vorhanden ... Trotzdem speichern?") mehr aus, wenn sich dabei weder Namen, Geburtsdaten noch die Adresse ändern - bisher erschien diese Meldung auch bei diesen Schnellaktionen, sobald der Kunde irgendeinen erkannten Duplikat-Kandidaten hatte.

## [1.24.2] - 2026-09-27
- "Kunden > Duplikate" erkennt jetzt auch Haushalte, bei denen ein anderes Haushaltsmitglied (nicht die Hauptperson) mit Namen und Geburtsdatum zu einem Mitglied eines anderen Haushalts passt - bisher wurden nur die Hauptpersonen der beiden Haushalte verglichen, sodass ein wiederangelegter Haushalt mit neuer Hauptperson nicht als Duplikat auffiel.

## [1.24.1] - 2026-09-27
- Die Seite "Einstellungen > Anstehende Löschungen" zeigt jetzt auch dann, welche Benutzerkonten, Kunden oder Mitarbeiter demnächst automatisch gelöscht würden, wenn die automatische Löschung für den jeweiligen Bereich abgeschaltet ist - bisher stand dort nur der Hinweis "Die automatische Löschung ist deaktiviert." ohne die Vorschau der betroffenen Datensätze.

## [1.24.0] - 2026-09-27
- Wer sich anmeldet, obwohl die Zwei-Faktor-Authentifizierung für alle vorgeschrieben ist und noch etwas davon fehlt (eine Methode, eine E-Mail-Adresse, oder beides), richtet das jetzt direkt im Anmelde-Vorgang ein - nicht mehr erst nach dem Einloggen in "Mein Konto".
- Ist die Zwei-Faktor-Authentifizierung für alle vorgeschrieben, braucht jedes Benutzerkonto jetzt eine E-Mail-Adresse, unabhängig von der gewählten Methode; das Leeren des Felds unter "Meine Daten" oder in der Benutzerverwaltung wird dann mit einer Fehlermeldung abgelehnt.
- Bei der Zwei-Faktor-Authentifizierung ist die Authenticator-App jetzt als "Empfohlen" gekennzeichnet und wird zuerst angeboten - ein Code aus einer App gilt als sicherer als einer per E-Mail.
- Der Tagesbericht zeigt Notschlafstellen-Adressen ohne Stiege/Top jetzt sauber ohne das überflüssige ", Stiege , Top ," in der Adresse.
- Das Benutzer-Icon oben rechts zeigt jetzt die Anfangsbuchstaben von Vor- und Nachname statt der ersten Zeichen des Benutzernamens (bei der Personalnummer als Benutzername waren das nur die ersten beiden Ziffern); nach dem Ändern des Namens in "Mein Konto" aktualisiert es sich sofort.
- Nach einem Abmelden und Anmelden im selben Browser-Tab zeigt die Übersicht bei laufender Ausgabe nicht mehr fälschlich "Geschlossen" an, sondern gleich den aktuellen Stand.
- Benutzerkonten und Mitarbeiter sind jetzt getrennte Datensätze ohne Verbindung: Ein Benutzerkonto trägt Personalnummer, Vor- und Nachname selbst und das Benutzerformular nimmt sie direkt entgegen, statt einen Mitarbeiter zu verknüpfen; Mitarbeiter sind nur noch Fahrer:innen und Beifahrer:innen und lassen sich immer löschen und exportieren. Wer als Aussteller eines Kunden, als Verfasser:in einer Notiz oder beim Abhaken eines Routenstopps zu einem Benutzerkonto gehörte, bleibt erhalten; ohne Konto steht dort "Mitarbeiter gelöscht".
- Mitarbeiter werden automatisch gelöscht, wenn sie 2 Jahre lang in keiner Warenerfassung mehr als Fahrer:in oder Beifahrer:in eingetragen wurden, und Benutzerkonten (außer Administrator-Konten), wenn sie sich 1 Jahr lang nicht angemeldet haben - bisher waren es bei beiden 7 Jahre; Haushalte bleiben bei 7 Jahren. Benutzerkonten, für die noch kein Login erfasst ist, gelten mit diesem Update als gerade angemeldet und werden erst nach einem Jahr ohne Anmeldung gelöscht.
- Administratoren bekommen täglich eine Push-Benachrichtigung ("Daten werden bald gelöscht"), solange Benutzerkonten, Kunden oder Mitarbeiter in den nächsten 30 Tagen von der automatischen Bereinigung gelöscht werden; sie öffnet die neue Seite "Einstellungen > Anstehende Löschungen", die seitenweise auflistet, was gelöscht wird (Benutzerkonten, Kunden, Mitarbeiter, jeder Abschnitt mit eigener Seitennavigation, nur für Administratoren), und lässt sich in "Mein Konto" unter Benachrichtigungen abschalten.
- Die Datenauskunft führt Mitarbeiter jetzt einfach als "Mitarbeiter" (nicht mehr "ohne Konto"), und das Löschen eines Benutzerkontos löscht keinen Mitarbeiter-Datensatz mehr mit.
- In den Ergebnissen von "Benutzer suchen" und "Kunden suchen" hat jede Zeile eine Schaltfläche zum Löschen mit Sicherheitsabfrage; auch "Benutzer löschen" in den Benutzerdetails fragt jetzt vorher nach.
- Die Datenschutzerklärung für Mitarbeiter:innen beschreibt den Mitarbeiter-Datensatz jetzt als eigenen, vom Benutzerkonto unabhängigen Datensatz.

## [1.23.3] - 2026-09-25
- "Mein Konto" nutzt jetzt die volle Breite des Inhaltsbereichs statt einer schmalen, zentrierten Spalte.

## [1.23.2] - 2026-09-25
- Eine weitere Methode der Zwei-Faktor-Authentifizierung (Authenticator-App oder Code per E-Mail) lässt sich nur noch einrichten, wenn man zusätzlich einen aktuellen Code der bereits eingerichteten Methode eingibt, und die E-Mail-Adresse unter "Meine Daten" nur noch mit einem aktuellen Code, solange der Code per E-Mail eingerichtet ist - damit ein unbeaufsichtigt angemeldeter Browser die Zwei-Faktor-Authentifizierung nicht auf eine fremde App oder Adresse umleiten kann.
- Wird eine Zwei-Faktor-Methode ein- oder ausgeschaltet, von einem Administrator zurückgesetzt oder die E-Mail-Adresse des Benutzerkontos geändert, bekommt der Benutzer eine Sicherheits-E-Mail (bei einer geänderten Adresse an die bisherige).
- In der Benutzerverwaltung lässt sich das eigene Passwort nicht mehr setzen (das geht nur unter "Mein Konto" > "Passwort" mit dem aktuellen Passwort), die eigene E-Mail-Adresse bei eingerichtetem Code per E-Mail nicht mehr, und die E-Mail-Adresse eines Administrator-Kontos kann nur noch ein Administrator ändern.
- Ein falsches aktuelles Passwort beim Ändern des eigenen Passworts zählt jetzt wie bei der Anmeldung als Fehlversuch und führt nach mehreren Versuchen zur vorübergehenden Sperre.
- Die Einstellung `tafeladmin.mfa.emailCodeForTests` (fester Code für automatische Tests) wird außerhalb der Test-Profile nicht mehr akzeptiert: Die Anwendung startet damit nicht, und ein nachträglich in die Konfiguration geschriebener Wert wird ignoriert.

## [1.23.1] - 2026-09-25
- In der Benutzer-Detailansicht steht das Zurücksetzen der Zwei-Faktor-Authentifizierung jetzt als Schaltfläche "Zurücksetzen" direkt neben dem Status und nicht mehr im Menü "Benutzer-Status ändern".
- Ein per E-Mail gesendeter Bestätigungscode der Zwei-Faktor-Authentifizierung gilt nur für die Anmeldung, für die er gesendet wurde: Beginnt man eine neue Anmeldung, wird ein noch offener Code der früheren ungültig; die Codeseite ist ohne Anmeldung nicht mehr zu sehen.
- Die Reiter von "Mein Konto" haben jetzt wie die Reiter der Kunden-Detailansicht abgerundete Ecken und einen grauen Rahmen.

## [1.23.0] - 2026-09-25
- "Mein Konto" beginnt mit dem neuen Reiter "Meine Daten": Dort sieht man Benutzername und Personalnummer und ändert Vorname, Nachname und E-Mail-Adresse des eigenen Benutzerkontos selbst; der Reiter Zwei-Faktor-Authentifizierung nennt die Adresse, an die der Code per E-Mail geht, und verweist dorthin, solange keine hinterlegt ist.

## [1.22.0] - 2026-09-24
- Das Benutzermenü führt jetzt zu einer eigenen Seite "Mein Konto" mit den Reitern Passwort, Zwei-Faktor-Authentifizierung, Benachrichtigungen, Design und Datenschutz; jeder Reiter hat eine eigene Adresse, und das Ändern des Passworts verlässt die Seite nicht mehr.
- Die Anmeldung lässt sich zusätzlich mit einer Zwei-Faktor-Authentifizierung absichern - per Authenticator-App oder per Code an die E-Mail-Adresse des Benutzerkontos, einzeln oder beides; ein Administrator kann sie für jemanden zurücksetzen, der das Handy verloren hat, und der Betreiber kann sie für alle Benutzer vorschreiben.
- Benutzer haben jetzt eine optionale E-Mail-Adresse (Benutzer anlegen/bearbeiten, Detailansicht, Datenexport), an die auch die Codes der Zwei-Faktor-Authentifizierung gesendet werden.

## [1.21.1] - 2026-09-21
- Die Anwendung gibt es jetzt auch im dunklen Design: Über das Benutzermenü → Design lässt sich zwischen Hell, Dunkel und System (folgt der Einstellung des Geräts, Standard) wählen, die Auswahl wird zum eigenen Benutzerkonto gespeichert und gilt auf jedem Gerät.
- Das Benutzermenü ist in die Gruppen Konto, Datenschutz, Hilfe und Abmelden gegliedert, jede mit eigener Überschrift, und statt des Avatar-Bildes zeigt es die Initialen des Benutzernamens.
- Länder haben unter Einstellungen → Länder keinen Code mehr, sie bestehen nur noch aus ihrem Namen; die Suche durchsucht den Namen, und ein bereits vorhandener Name wird beim Anlegen oder Umbenennen abgelehnt.
- Die Kunden-Suche zeigt in einer neuen Spalte "Offener Unkostenbeitrag" den offenen Betrag je Kunde an - auch in der Kartenansicht auf schmalen Bildschirmen -, ein Strich steht bei Kunden ohne offenen Betrag.
- Ein bei der Kunden-, Benutzer-, Mitarbeiter-, Anmelde-Versuche- oder Datenauskunft-Suche eingegebener Suchbegriff landet jetzt in keinem Fall mehr im technischen Server-Zugriffsprotokoll (access.log), unabhängig von dessen Konfiguration.
- Bricht eine Live-Verbindung (Übersicht, Ausgabe, Ticket-Bildschirm) ab, steht im Anwendungsprotokoll jetzt, welche Verbindung wie lange offen war und woran sie scheiterte - bei unerwarteten Fehlern samt Stack-Trace.
- In der Kopfzeile wird jetzt die aktuelle Uhrzeit angezeigt (nicht auf Smartphones), und während einer geöffneten Ausgabe zusätzlich die Anzahl der angemeldeten Kunden, die sich live mit jeder Anmeldung aktualisiert (ab Bildschirmbreite XL).

## [1.19.7] - 2026-09-18
- Ein fehlgeschlagener Klick auf "Tag starten" oder "Annehmen" im Check-in erzeugt keinen zusätzlichen, nichtssagenden Fehlereintrag "Fehler: [object Object]" im Protokoll mehr, und unerwartete Fehler nennen jetzt Status und Adresse der Anfrage.
- Die gedruckte Bezugskarte passt jetzt auch bei langen Namen (z. B. bei "Ausgestellt von") in ihren Streifen, und die rote Trennlinie der Außenseite reicht wieder bis zur Schnittkante.

## [1.19.5] - 2026-09-16
- Die Seite "Kunden-Duplikate" lädt jetzt in jedem Fall schnell, statt bei wenigen, weit gestreuten Duplikaten mehrere Sekunden zu benötigen.

## [1.19.4] - 2026-09-16
- Die Seite "Kunden-Duplikate" lädt jetzt zuverlässig schnell, auch direkt nach einem Deployment.

## [1.19.3] - 2026-09-16
- Die Seite "Kunden-Duplikate" lädt wieder in gewohnter Geschwindigkeit, statt mehrere Sekunden zu benötigen.
- Die Schwelle für die Benachrichtigung "Ungewöhnlich viele Zugriffe" wurde angehoben, damit das Durchsehen mehrerer Seiten der jetzt zuverlässigeren Kunden-Duplikate-Erkennung nicht fälschlich als auffälliger Zugriff gemeldet wird.

## [1.19.2] - 2026-09-16
- Die Duplikatserkennung bei Kund:innen erkennt jetzt auch dann ein mögliches Duplikat, wenn ein doppelter Nachname bei den beiden Einträgen unterschiedlich auf Vor- und Nachname aufgeteilt wurde.

## [1.19.0] - 2026-09-03
- Die Auswahl einer Ausgabe (Statistik, erneuter Mail-Versand, Kunden-Übersicht) und einer Filiale bei einem Routenstopp lässt sich jetzt durch Eingabe eingrenzen, statt nur aus einer langen Liste ausgewählt zu werden.

## [1.18.0] - 2026-09-03
- Die Angabe zum Build unter der Version in der Seitenleiste sowie in den technischen Infos einer Support-Anfrage zeigt jetzt nur noch das Datum, statt Datum und Uhrzeit.

## [1.17.0] - 2026-09-02
- Das Routen-Navi bietet bei mehr als zehn offenen Stopps jetzt mehrere Karten-Links zu je zehn Stopps an, statt die restliche Route nur bis zum zehnten Stopp abzudecken, und öffnet die Navigation zu einer Filiale wahlweise auch in Apple Maps.
- Das Routen-Navi lässt sich am Handy jetzt auch durch Wischen nach links/rechts zwischen Stopps blättern, und eine Routennotiz sowie die Karten-Links für die restliche Route werden erst nach Antippen eingeblendet, statt den aktuellen Stopp dauerhaft zu verdrängen.
- Die Routenauswahl im Routen-Navi klappt jetzt zu einer einzeiligen Zusammenfassung zusammen, sobald eine Route geladen ist, statt dauerhaft die volle Auswahlbox anzuzeigen.

## [1.16.2] - 2026-09-02
- Ein aus dem Scanner-Ordner importiertes Dokument verschwindet jetzt sofort aus der Dateiliste, statt erst beim nächsten Aktualisierungsintervall.
- Die nächtliche Bereinigung verwaister Dokumentdateien bricht jetzt ab, wenn ungewöhnlich viele Dateien als verwaist erscheinen (z. B. nach einer Änderung des Speicherpfads), statt versehentlich alle Dokumente zu löschen.
- Ein manueller erneuter Versand der Statistik-Mails berücksichtigt jetzt nur beendete Ausgaben, statt eine noch laufende Ausgabe fälschlich als abgeschlossenen Tag mit auszuweisen.
- Der CSV-Export der Tagesreports und Spenden zeigt bei einem erneuten Mail-Versand einer älteren Ausgabe deren Zeile jetzt an der richtigen Stelle der Jahresübersicht an, statt immer als letzte Zeile.
- Der CSV-Export "Verteilung Nationalitäten" zeigt jetzt getrennte Spalten für Haushalte und Personen an, statt in der Spalte "Haushalte" tatsächlich Personen zu zählen.
- Die Anmeldung (Check-in) funktioniert jetzt auch für Benutzer:innen, die ausschließlich die Berechtigung "Anmeldung" besitzen, statt mit einer Zugriffsfehlermeldung abzubrechen.
- Die Warnung administrativer Konten bei ungewöhnlich vielen Datenzugriffen berücksichtigt jetzt eine laufende Ausgabe mit einer höheren Schwelle, statt bei jedem regulären Ausgabetag auszulösen.
- Ein minimaler Layoutfehler auf der gedruckten Bezugskarte, der zu einer Warnung bei jeder Erstellung eines neuen Haushalts führte, wurde behoben.
- Das Löschen des letzten offenen Tickets löst jetzt ebenfalls die Benachrichtigung "Alle Kunden abgearbeitet" aus, statt sie ganz ausfallen zu lassen.
- Der GDPR-Datenexport eines Benutzerkontos zeigt jetzt für alle Benachrichtigungsarten die deutsche Bezeichnung an, statt für zwei davon den internen Systemnamen.
- Die Suche in "Anmelde-Versuche" behandelt `%` und `_` in der Eingabe jetzt als normale Zeichen, statt sie als Platzhalter zu verwenden.
- Die Aktionen "Kunde sperren/entsperren/deaktivieren" bieten bei einem noch nicht geprüften möglichen Duplikat bzw. einem zu hohen Einkommen jetzt denselben Bestätigungsdialog wie das Verlängern an, statt wirkungslos mit einer irreführenden Fehlermeldung abzubrechen.
- Ein nicht als Ticket lesbarer QR-Code (z. B. ein Dokument oder ein Poster) löst am Scanner jetzt keine wiederholt aufblitzende Rückmeldung mehr aus und wird nicht mehr fälschlich als ungültige Zahl an den Server gesendet.
- CSV-Exporte maskieren jetzt Zellen, die mit einem Formelzeichen (=, +, -, @) beginnen, statt sie unverändert zu exportieren und damit eine Formelausführung beim Öffnen in Excel zu riskieren.
- Der CSV-Export der Statistiken bezeichnet die Zeile der in Notschlafstellen versorgten Personen jetzt korrekt als Gesamtsumme des Zeitraums, statt fälschlich als Durchschnitt pro Ausgabe.
- Erfasste Retourware bei der Warenerfassung geht jetzt nicht mehr verloren, wenn ein gerade gespeicherter Wechsel der Filiale mit einer weiteren gleichzeitigen Speicherung derselben Route zusammentrifft oder wenn eine verzögerte Serverantwort erst nach dem Wechsel zur nächsten Filiale eintrifft.
- Ein gleichzeitiges Erfassen einer Zahlung und das automatische Vormerken des Unkostenbeitrags beim Beenden derselben Ausgabe führt jetzt nicht mehr dazu, dass eine der beiden Änderungen verloren geht.
- Das Bearbeiten eines Haushalts kann nicht mehr über einen speziell konstruierten API-Aufruf dazu führen, dass der Haushalt am Ende ohne Hauptperson gespeichert wird.

## [1.16.1] - 2026-08-31
- Ein Haushalt, der in derselben Ausgabe sowohl "Neu" als auch "Verlängert" ist, wird in der Kundenübersicht jetzt korrekt in beiden Zeilen bedienbar angezeigt, statt zu einem defekten Klickverhalten zu führen.
- Beim Übernehmen von Personen aus dem Anspruch-Schnellcheck in "Kunden anlegen" wird die Familienbeihilfe-Kennzeichnung jetzt korrekt der tatsächlich als Hauptperson übernommenen Person zugeordnet, statt bei einer leer gelassenen ersten Zeile stillschweigend verloren zu gehen.
- Eine Person ohne erfasstes Geburtsdatum wird beim Check-in jetzt nicht mehr fälschlich als Kleinkind mitgezählt.
- Ein schneller Wechsel zwischen zwei Kundendetailseiten zeigt jetzt zuverlässig die Ticketnummer des aktuell angezeigten Kunden an, statt möglicherweise die einer zuvor angezeigten Person.
- Die Eingabe der Mitarbeiter:innen-Anzahl im Statistik-Eingabefeld des Dashboards wird bei einem ungültigen Wert (0 oder leer) jetzt nicht mehr gespeichert, statt trotz angezeigtem Fehler zu speichern.
- In der mobilen Warenerfassung werden Eingaben bei schnellem Filialwechsel oder einem Routenwechsel während des Ladens jetzt nicht mehr fälschlich einer falschen Filiale zugeordnet.
- Das Speichern einer reinen Retourware-Freitextzeile in der mobilen Warenerfassung entfernt jetzt korrekt die Markierung "Nicht gespeichert", statt weiterhin fälschlich vor ungespeicherten Änderungen zu warnen.
- Das Abrutschen vom Plus/Minus-Button während des Gedrückthaltens in der Warenmengen-Eingabe verschluckt jetzt nicht mehr den nächsten Tastendruck.
- Die Felder "Anzahl der Mitarbeiter" und "Personen in Notschlafstellen" im Statistik-Bereich sowie "Notizen zur Ausgabe" im Anmerkungen-Bereich der Übersicht behalten jetzt ihre Beschriftung, sobald ein Wert eingegeben ist, statt sie wie einen reinen Platzhalter verschwinden zu lassen.
- Die Kontrollkästchen im Dialog "Notschlafstellen auswählen" (Übersicht) sind jetzt einheitlich wie im Rest der Anwendung gestaltet, statt als unstylisierte Browser-Kontrollkästchen angezeigt zu werden.
- Die Auswahl einer Scanner-Datei beim Dokument-Hochladen zeigt jetzt einheitlich gestaltete Radio-Buttons, statt unstylisierter Browser-Radio-Buttons.
- Die E-Mail-Adressfelder unter Einstellungen → E-Mail-Empfänger sind jetzt einheitlich wie die übrigen Eingabefelder der Anwendung gestaltet.
- Die Ticketnummer-Zuweisung in der Kunden-Detailansicht ist jetzt Teil des Kopfbereichs (in derselben Zeile wie die Status-Chips), statt als eigener Bereich zwischen Kopfbereich und Tabs zu stehen.
- Eine E-Mail-Art ganz ohne konfigurierte Empfänger (z. B. der Tagesreport vor der Einrichtung) wird jetzt beim Versand übersprungen, statt erfolglos mehrfach wiederholt zu werden und dabei eine irreführende Fehlermeldung an Administrator:innen auszulösen.
- Das Entfernen einer gerade erst gespeicherten E-Mail-Adresse unter Einstellungen → E-Mail-Empfänger löscht jetzt zuverlässig die richtige Adresse, statt möglicherweise eine andere gleichzeitig gespeicherte zu entfernen.
- Beim Anlegen eines Benutzerkontos werden nicht übereinstimmende Passwort-Eingaben jetzt wie beim Bearbeiten abgelehnt, statt das Konto stillschweigend mit dem falsch wiederholten Passwort anzulegen.
- Ein Netzwerk- oder Serverfehler beim Ändern des Passworts zeigt jetzt eine Fehlermeldung an, statt ohne jede Rückmeldung wirkungslos zu bleiben.
- Zwei gleichzeitig erfasste Teilzahlungen des Unkostenbeitrags für denselben Haushalt werden jetzt beide berücksichtigt, statt dass eine der beiden Zahlungen stillschweigend verloren geht.
- Ein gleichzeitiges Löschen oder Deaktivieren der letzten beiden aktiven Administrator-Konten führt jetzt zuverlässig dazu, dass mindestens eines erhalten bleibt, statt dass am Ende kein Administrator-Konto mehr übrig ist.
- Ein gleichzeitiges Speichern der Routendaten bzw. Kilometerstände in der Warenerfassung für dieselbe Route führt jetzt nicht mehr zu einem unerwarteten Fehler.
- Ein Check-in oder eine Ticket-Aktion, die genau mit dem Schließen der Ausgabe zusammenfällt, führt jetzt zu einer verständlichen Meldung statt zu einem unerwarteten Fehler bzw. einem stillschweigend nicht berücksichtigten Unkostenbeitrag.

## [1.16.0] - 2026-08-31
- Der Abschnitt "Länder" im Benutzerhandbuch zeigt jetzt auch einen Screenshot der Verwaltungsseite, statt nur eine reine Textbeschreibung.
- Zwei gleichzeitige Speicherungen der Warenmenge in der Warenerfassung für unterschiedliche Filialen derselben Route (z. B. Handy und Desktop) überschreiben sich jetzt nicht mehr gegenseitig, statt bereits erfasste Mengen stillschweigend zu verlieren.
- Ein Wechsel der Route in der Warenerfassung fragt bei noch nicht gespeicherten Eingaben jetzt vorher nach Bestätigung, statt diese stillschweigend zu verwerfen.
- Eine ungültige Warenmenge in der Warenerfassung (Desktop) wird beim Speichern jetzt korrekt als "Warenmenge" statt fälschlich als "Retourware" gemeldet und nicht mehr an den Server gesendet.
- Eine ungültige Retourware-Eingabe wird beim Wechsel der Filiale in der mobilen Warenerfassung jetzt mit einem Hinweis verworfen, statt stillschweigend verloren zu gehen.
- Unter Einstellungen → Länder kann die Länderliste jetzt verwaltet werden (neue Länder anlegen, Name und Code bearbeiten, Aktivieren/Deaktivieren), statt nur eine feste, nicht änderbare Liste zur Auswahl der Staatsangehörigkeit zu sein.
- Ein gleichzeitiges Anmelden mit derselben Ticketnummer oder demselben Kunden an zwei Check-in-Plätzen sowie ein gleichzeitiges Abhaken desselben Routenpunkts durch Fahrer:in und Beifahrer:in führen jetzt zu einer verständlichen Meldung bzw. einem funktionierenden Ergebnis, statt zu einem unerwarteten Fehler.
- Ein deaktiviertes Benutzerkonto erhält jetzt keine Push-Benachrichtigungen mehr auf seinen Geräten, und ein fehlgeschlagenes Laden der Benachrichtigungseinstellungen zeigt jetzt einen Hinweis mit Wiederholen-Möglichkeit an, statt alle Schalter dauerhaft zu deaktivieren.
- Feldwerte im Zugriffsprotokoll (z. B. Ja/Nein-Felder, Geschlecht, Dokumentart, Grenzwert-Art, Mailtyp, Empfängertyp, Berechtigung) werden jetzt auf Deutsch angezeigt, statt als technischer, teils englischer Rohwert.
- Der CSV-Export der Tagesreports zeigt bei "Versorgte Personen" und "davon in Ausgabestelle" jetzt die korrekte Personenzahl, statt die Hauptbezieher doppelt zu zählen.
- Die Statistik-Kennzahlen "Spender (Anzahl)" und "Warenmenge (Durchschnitt pro Spender)" beziehen sich jetzt auf den gesamten gewählten Zeitraum, statt je nach gewählter Zeitauflösung unterschiedliche bzw. zu hohe Werte zu liefern.
- Die Statistik-Kennzahl "Notschlafstellen (Durchschnitt pro Ausgabe)" berücksichtigt jetzt auch Ausgaben ohne Notschlafstelle, statt den Durchschnitt zu hoch auszuweisen.
- Ein Kunde, dessen Verlängerung wegen eines zu hohen Einkommens ungültig gespeichert wird, scheint jetzt nicht mehr fälschlich als "Verlängert" in der Kundenübersicht und den Statistiken auf.
- Die Anzahl der Kinder unter 3 Jahren auf der Bezugskarte und dem Stammdatenblatt wird jetzt wie in den übrigen Auswertungen berechnet (unter statt bis einschließlich 3 Jahre, ohne von der Haushaltszählung ausgeschlossene Personen).
- Die Bezugskarte zeigt bei einer Adresse ohne Hausnummer jetzt keinen überflüssigen Bindestrich mehr an.
- Ein gesperrter Kunde kann jetzt nicht mehr über das Bearbeiten-Formular versehentlich entsperrt werden, und eine spätere Änderung an einem bereits gesperrten Kunden überschreibt nicht mehr, wann und von wem er gesperrt wurde.
- Beim Bearbeiten eines Benutzerkontos können Benutzername, Passwort und die Pflicht zur Passwort-Änderung eines Administrator-Kontos jetzt nur mehr von einem Administrator geändert werden, statt von jedem Konto mit der Berechtigung "Benutzerverwaltung".
- Wer das eigene Passwort über die Benutzerverwaltung (statt über "Passwort ändern") ändert, bleibt jetzt wie erwartet angemeldet, statt beim nächsten Klick unerwartet abgemeldet zu werden.
- Ein durch Abmelden oder Passwortänderung ungültig gewordenes Anmelde-Token wird jetzt auch während der Zeitumstellung von Sommer- auf Winterzeit korrekt erkannt.
- Anmerkungen einer Ausgabe sowie Routen-, Filial- und Retourkisten-Angaben werden im Tagesreport- und Retourkisten-Mail jetzt escaped angezeigt, statt enthaltenes HTML ungefiltert an die Mail-Empfänger auszuliefern.
- Bei der Ticket-Monitor-Steuerung aktiviert die Eingabetaste jetzt nur mehr den fokussierten Button (z. B. "Ticket zurück"), statt immer "Weiter (bezahlt)" auszulösen.
- Ein kurzzeitiger Verbindungsfehler beim Prüfen der Berechtigungen blendet jetzt nicht mehr fälschlich Menüpunkte und Bereiche aus, solange die Sitzung tatsächlich noch gültig ist.
- Der Download von PDF-, CSV- oder ZIP-Dateien zeigt bei einem vorübergehend nicht erreichbaren Server jetzt die korrekte Fehlermeldung an, statt einer technischen Fehlermeldung.
- Beim Bearbeiten eines Benutzerkontos bleibt "Speichern" nicht mehr fälschlich deaktiviert, wenn ein zuvor eingegebenes, nicht übereinstimmendes Passwort durch Einklappen des Passwort-zurücksetzen-Bereichs wieder verworfen wird.
- Der Dialog zum Anlegen einer neuen Notschlafstelle trägt jetzt den Titel "Notschlafstelle anlegen" statt "Notschlafstelle bearbeiten".
- Ein auf der Seite "Kunden-Duplikate" als "Kein Duplikat" markiertes Kundenpaar blockiert das Speichern der beiden Kunden jetzt nicht mehr, statt bei jeder weiteren Änderung erneut als möglicher Duplikat-Konflikt gemeldet zu werden.
- Wird das letzte verbleibende Duplikat-Paar auf der letzten Seite der Seite "Kunden-Duplikate" gelöscht oder als "Kein Duplikat" markiert, bleibt die Liste jetzt nutzbar, statt leer zu bleiben.

## [1.15.0] - 2026-08-30
- Die Screenshots im Benutzerhandbuch zeigen wieder den aktuellen Stand der Anwendung (u. a. Kunden anlegen/bearbeiten mit dem neuen Nationalität-Suchfeld und die Schnellsuche mit dem Kurzhinweis und der zweiten Aktion "Datenschutzerklärung (Mitarbeiter) herunterladen").
- Die Ergebnistabellen der Anmelde-Versuche, der Mitarbeiterliste und der Kinder-Auswertung lassen sich jetzt durch Klick auf eine Spaltenüberschrift auf- oder absteigend sortieren.
- Der Scanner-Bildschirm zeigt die Kamera-Vorschau nach dem Wechsel von der Kopplungs- in die Scan-Ansicht jetzt zuverlässig an, statt möglicherweise ein eingefrorenes Bild zu zeigen.
- Beim Verlassen des Scanner-Bildschirms wird die Kamera jetzt auch dann beendet, wenn die Scanner-Registrierung oder die Kamera-Erkennung zu diesem Zeitpunkt noch nicht abgeschlossen war.
- Bei der Kunden-Annahme zeigt die Scanner-Statusanzeige "AKTIV" jetzt erst an, wenn die Verbindung zum Scanner tatsächlich hergestellt wurde, statt unabhängig vom tatsächlichen Verbindungsstatus.
- Bei der Kunden-Annahme werden angezeigte Notiz und Ticket-Nummer jetzt immer dem zuletzt gesuchten bzw. gescannten Kunden zugeordnet, auch wenn eine vorherige, langsamere Suche erst danach beim Server antwortet.
- Die Screenshots im Benutzerhandbuch zeigen wieder den aktuellen Stand der Anwendung (u. a. Kunden-Detailansicht mit Notizen-Tab, Kunden-Suche mit den neuen Filtern, Zugriffsprotokoll, Datenauskunft, Benutzerverwaltung und Mitarbeiter-Einstellungen); die Beschreibung des Tabs "Verlauf" nennt jetzt auch die protokollierten Zugriffe.
- Beim Bearbeiten eines Benutzerkontos wird jetzt immer nur das über die Adresse ausgewählte Konto geändert, auch wenn das Bearbeitungsformular eine davon abweichende Kontokennung übermittelt.
- Beim Bearbeiten eines Benutzerkontos wird jetzt verhindert, dass eine bereits einem anderen Konto zugeordnete Personalnummer übernommen und dessen Mitarbeiter-Datensatz dadurch überschrieben wird.
- Beim Löschen mehrerer Treffer auf der Seite "Datenauskunft" schlägt der gesamte Vorgang jetzt nicht mehr fehl, wenn der mit einem gelöschten Benutzerkonto verknüpfte Mitarbeiter-Datensatz noch von einem anderen Benutzerkonto verwendet wird - der Mitarbeiter-Datensatz bleibt in diesem Fall bestehen.
- Die Ersteinrichtung des Administrator-Kontos schlägt jetzt nicht mehr fehl, wenn die Datenbank zwar noch keine Benutzerkonten, aber bereits einen zur konfigurierten Personalnummer passenden Mitarbeiter-Datensatz enthält.
- Die Ermittlung der Client-IP-Adresse (u. a. für Login-Sperren und die Anfragebegrenzung von Login/Support) vertraut jetzt nur mehr dem unmittelbaren Reverse-Proxy und lässt sich nicht mehr über einen gefälschten X-Forwarded-For-Header umgehen oder gezielt gegen eine fremde IP-Adresse missbrauchen.
- Beim Registrieren einer Push-Benachrichtigung wird die vom Browser übermittelte Push-Adresse jetzt geprüft; unverschlüsselte oder auf ein internes Netzwerk zeigende Adressen werden abgelehnt.
- Ein Login-Versuch ohne gültige Basic-Authentifizierung liefert jetzt wie ein fehlgeschlagener Login-Versuch einen regulären Fehlerstatus statt eines internen Serverfehlers.
- Beim Bearbeiten eines Kunden wird jetzt immer nur der über die Adresse ausgewählte Kunde geändert, auch wenn das Bearbeitungsformular eine davon abweichende Kundennummer übermittelt.
- Beim Bearbeiten eines Kunden wird jetzt verhindert, dass eine im Formular übermittelte Personen-ID einer Person zugeordnet wird, die nicht zu diesem Kunden gehört, oder dass beim Tausch des Hauptbeziehers mit einer weiteren Person eine der beiden Personen verloren geht.
- Beim Anlegen oder Bearbeiten eines Kunden wird jetzt sichergestellt, dass genau eine Person als Hauptbezieher markiert ist, statt ohne Hauptbezieher gespeichert zu werden oder erst später mit einem Serverfehler zu scheitern.
- Die Filter der Kunden-Suche (z. B. "Gültig", "Gesperrt", "Nachbearbeitung nötig") liefern jetzt auch bei einer negativen Auswahl das korrekte Ergebnis, statt in beiden Fällen dieselbe (positive) Trefferliste zu zeigen.
- Das Stammdatenblatt-PDF eines Kunden mit "Nachbearbeitung nötig" schlägt jetzt nicht mehr mit einem Serverfehler fehl, wenn eine weitere Person keinen Vor- oder Nachnamen hat - stattdessen wird wie bei den übrigen Feldern "-" angezeigt.
- Der Datenexport (DSGVO) eines Kunden verwendet für jedes enthaltene Dokument jetzt nur mehr den reinen Dateinamen als Eintrag im ZIP-Archiv, auch wenn ein vor längerer Zeit hochgeladenes Dokument noch einen vollständigen Pfad gespeichert hat.
- Beim Anlegen oder Bearbeiten eines Mitarbeiters wird eine Personalnummer mit führenden oder folgenden Leerzeichen jetzt korrekt auf Duplikate geprüft, statt fälschlich als frei zu gelten oder mit einem Serverfehler zu scheitern.
- Das Beenden einer Ausgabe schlägt jetzt nicht mehr mit einem Serverfehler fehl, wenn eine weitere Person ohne bekanntes Geburtsdatum eingecheckt ist - Statistik, offene Unkostenbeiträge und alle E-Mails gehen dadurch nicht mehr verloren; auch die "Kundenliste"-PDF lässt sich in diesem Fall wieder erzeugen.
- Beim Kunden-Check-in wird die bereits zugewiesene eigene Ticketnummer jetzt akzeptiert, statt fälschlich als "bereits vergeben" abgelehnt zu werden.
- Bei mehreren gleichzeitig laufenden Anwendungsinstanzen wird die laufende Ausgabe jetzt korrekt anhand ihres Beginns erkannt, statt anhand einer instanzabhängigen internen Kennung - vorher konnte eine bereits beendete Ausgabe fälschlich als laufend gelten und eine tatsächlich laufende als "nicht gestartet".
- Beim manuellen erneuten Versenden der E-Mails einer Ausgabe wird jetzt kein Serverfehler mehr ausgelöst, wenn parallel bereits eine zweite Ausgabe beendet wurde - stattdessen erscheint ein regulärer Fehlerhinweis; für eine noch nicht beendete Ausgabe wird der Versand jetzt abgelehnt statt E-Mails mit leeren Platzhalterwerten zu verschicken, und Geräte erhalten dabei keine erneute "Ausgabe beendet"-Benachrichtigung mehr.
- Die jahresübergreifenden Statistik-Exporte "Tagesreports" und "Spenden" führen die soeben beendete Ausgabe jetzt nicht mehr doppelt auf und verwenden dabei das Jahr der jeweiligen Ausgabe statt des aktuellen Datums, auch wenn der Export erst im neuen Jahr für eine Ausgabe des Vorjahres erneut versendet wird.
- Der Statistik-Export "Altersverteilung" zeigt die Kennzahl "Personen/Haushalt" jetzt mit zwei Nachkommastellen statt auf eine ganze Zahl abgerundet.
- Die Statistik-Kennzahlen "Bezugsberechtigte Personen" und "Bezugsberechtigte Haushalte mit Kindern" zählen nicht zum Haushalt zählende Personen jetzt nicht mehr mit.
- Die Kennzahl "Sonstige Aktualisierungen" im Tagesreport zeigt jetzt keinen negativen Wert mehr, wenn ein Kunde im selben Zeitraum sowohl neu angelegt als auch verlängert wurde.
- Der Statistik-Export "Haushaltsgrößen" berücksichtigt Haushalte mit mehr als 10 Personen jetzt in einer eigenen Zeile "11+", statt sie weder zu zählen noch in der Prozentsumme zu berücksichtigen.
- Die Retourkisten-E-Mail zeigt die Menge einer Filiale, die auf mehreren Routen angefahren wird, jetzt getrennt pro Route, statt sie über alle Routen hinweg zusammenzuzählen.
- Beim Erfassen der gefahrenen Kilometer einer Route wird jetzt verhindert, dass der Kilometerstand am Ende kleiner als der am Start ist.
- Beim Wechsel der Route in der mobilen Warenerfassung wird die noch nicht gespeicherte Retourware der zuletzt gezeigten Filiale jetzt korrekt der zuvor ausgewählten statt der neu ausgewählten Route zugeordnet; ohne Internetverbindung wird der Speicherversuch jetzt nicht mehr unternommen, sondern stattdessen gewarnt, dass die noch nicht gespeicherte Retourware verloren geht.
- Beim Bearbeiten des Kilometerstands einer Route bleibt eine Fehlermeldung ("KM Ende muss größer als KM Start sein" bzw. "nur gemeinsam") jetzt nicht mehr bestehen, nachdem der ursprüngliche Grund dafür behoben wurde.
- Der Auswahlpunkt "Bitte auswählen" im Routen-Dropdown der Warenerfassung führt jetzt nicht mehr zu einem Fehler, sondern setzt die Ansicht korrekt zurück; eine Route ohne Filialen führt in der mobilen Ansicht ebenfalls nicht mehr zu einem Fehler.
- Der Bildschirm bleibt während der Routenführung jetzt auch dann dauerhaft an, wenn er zwischenzeitlich vom Betriebssystem in den Hintergrund geschickt und die Bildschirm-Sperre dabei vom System selbst wieder freigegeben wurde.
- Das Bearbeiten einer Route (z. B. nur der Name) löscht den bereits erfassten Tagesfortschritt der Routenführung (abgehakte Stopps) jetzt nicht mehr, sofern sich die Stopps selbst nicht geändert haben.
- Die Nationalität lässt sich beim Anlegen oder Bearbeiten eines Kunden jetzt durch Eintippen aus der Länderliste suchen, statt nur über eine lange Auswahlliste durchgeblättert zu werden.
- Die Schnellsuche (Strg+K) nennt jetzt im Suchfeld sowie über einen Kurzhinweis, dass sie auch nach der Kundennummer sucht, und bietet unter "Aktionen" zusätzlich den Download der Datenschutzerklärung für Mitarbeiter:innen an.
- Der direkte Sprung zu einem Kunden oder Benutzer über eine reine Nummer erfolgt jetzt erst nach Enter oder Klick auf "Suchen", statt bereits während der Eingabe zu greifen und dadurch bei einer noch unvollständigen Nummer fälschlich zu einem anderen, kürzeren Datensatz zu springen.
- Die Nationalitäts-Suche beim Anlegen oder Bearbeiten eines Kunden zeigt jetzt zuerst die am häufigsten verwendeten Länder, durch einen Trennstrich abgesetzt von der restlichen, alphabetisch sortierten Liste.
- Ein durch die XSRF-Token-Race verursachter HTTP-403-Fehler zeigt jetzt keinen Fehler-Toast und Protokolleintrag mehr, wenn der automatische Wiederholungsversuch erfolgreich war.
- Die Anzeige "Live-Verbindung" erkennt jetzt auch eine durch einen Netzwerkfehler dauerhaft unterbrochene Verbindung, statt bei einer nie endgültig geschlossenen Verbindung fälschlich verbunden zu bleiben.
- Nach einem Abmelden und erneuten Anmelden in derselben Browser-Registerkarte wird der zuletzt bekannte Ausgabe-Status jetzt zurückgesetzt, statt bis zur nächsten Aktualisierung den Stand der vorherigen Sitzung zu zeigen; nach einem fehlgeschlagenen Abrufen der Benutzerinformationen (z. B. bei abgelaufener Sitzung) gilt die Anmeldung jetzt korrekt als beendet.
- Bei den Listen "Kinder-Statistik", "Mitarbeiter", "Zugriffsprotokoll", "Datenauskunft" und "Anmelde-Versuche" überschreibt eine langsamer eintreffende, veraltete Antwort jetzt nicht mehr das Ergebnis einer zwischenzeitlich schon ausgeführten neueren Suche bzw. Seitenumschaltung.
- Beim Bearbeiten eines Benutzerkontos wird ein im wieder eingeklappten Abschnitt "Passwort zurücksetzen" eingegebenes Passwort jetzt nur noch übernommen, wenn der Abschnitt beim Speichern tatsächlich noch geöffnet ist.
- Die Inline-Bearbeitung des Gewichts pro Einheit einer Lebensmittelkategorie verlangt jetzt wie beim Anlegen einen gültigen, nicht negativen Wert, statt erst beim Speichern mit einem allgemeinen Fehlerhinweis zu scheitern.
- Größere Datei-Downloads (z. B. DSGVO-Exporte als ZIP) werden jetzt zuverlässiger abgeschlossen, statt in manchen Browsern vorzeitig abgebrochen zu werden.
- Beim Löschen eines Kunden-Dokuments bzw. beim Importieren einer Scanner-Datei wird die Datei jetzt erst von der Festplatte entfernt, wenn die zugehörige Datenbank-Änderung tatsächlich abgeschlossen ist, statt dass ein anschließend fehlschlagender Vorgang eine bereits gelöschte Datei oder einen verlorenen Scan hinterlässt.
- Das Bearbeiten eines statischen Werts (z. B. einer Einkommensgrenze) schlägt jetzt mit einem regulären Fehlerhinweis fehl, wenn dieser Wert zwischenzeitlich bereits durch eine andere, gleichzeitige Änderung ersetzt wurde, statt zwei gleichzeitig gültige Einträge für denselben Wert anzulegen.
- Beim Speichern der E-Mail-Empfänger-Einstellungen wird ein unbekannter Mailtyp jetzt mit einem regulären Fehlerhinweis abgelehnt statt mit einem Serverfehler; eine bestehende Adresse kann dabei außerdem nicht mehr versehentlich einer anderen Mailtyp/Empfänger-Kategorie zugeordnet werden.
- Das Blättern in einer Liste mit Seitennummerierung (u. a. Zugriffsprotokoll, Benutzerliste, Mitarbeiterliste) liefert bei der Seitenzahl 0 oder einer negativen Seitenzahl jetzt die erste Seite statt eines Serverfehlers.
- Ein nicht antwortender Mailserver blockiert die geplanten Hintergrund-Jobs der Anwendung (u. a. E-Mail-Versand, Datenbereinigung) jetzt nicht mehr unbegrenzt lange.
- Die Ergebnistabellen der Kunden- und Benutzer-Suche lassen sich jetzt durch Klick auf eine Spaltenüberschrift (Nr., Name, Geb. Datum, Ausgestellt am, Gültig bis bzw. Personalnummer, Status) auf- oder absteigend sortieren.

## [1.14.0] - 2026-08-29
- Die Kunden-Suche bietet jetzt einen zusätzlichen Filter "Datenschutzerklärung veraltet", der Kunden zeigt, deren hochgeladene Datenschutzerklärung mit einer inzwischen geänderten Aufbewahrungsfrist bedruckt wurde.
- Das Benutzerhandbuch (Datenauskunft, "Technische Spuren nach der Löschung") nennt die "Kein Duplikat"-Einstufung nicht mehr als dauerhaft verbleibende Spur - sie wird seit der Umstellung auf Fremdschlüssel gemeinsam mit dem Haushalt gelöscht.
- Die Konfiguration für die Aufbewahrungsfrist von Haushalten (`tafeladmin.householdDeletion.retentionYears`) heißt jetzt `retentionTime` und wird wie bei Benutzerkonten/Mitarbeitern als Zeitraum (z. B. `7y`) statt als reine Jahreszahl angegeben.
- Der Menüpunkt "Änderungsprotokoll" heißt jetzt "Zugriffsprotokoll", da er neben Änderungen auch Zugriffe auf sensible Daten erfasst; die Benutzerhandbuch-Beschreibung des Öffnens der Kunden-Detailseite als Zugriff wurde dabei korrigiert. Der Filter "Art der Änderung" heißt aus demselben Grund jetzt "Art des Zugriffs".
- Die Kunden-Detailansicht zeigt die Stammdaten des Hauptbeziehers im Tab "Allgemeine Daten" jetzt zweispaltig über die volle Breite; ein neuer Tab "Notizen" nach "Weitere Personen" zeigt zusätzlich zur weiterhin dort sichtbaren aktuellsten Notiz (die sich jetzt auch direkt dort korrigieren oder löschen lässt) die vollständige, paginierte Liste aller Notizen statt eines Dialogs.
- Auf der Kunden-Annahme-Seite haben die Hinweise "Unkostenbeitrag offen" und "Datenschutzerklärung fehlt" jetzt einen sichtbaren Abstand zueinander, statt bei gleichzeitiger Anzeige direkt aneinanderzustoßen.
- Die Markierung nicht zum Haushalt zählender Personen heißt jetzt "Nicht im selben Haushalt" statt "Nicht im Haushalt".
- Die Kunden-Suche bietet jetzt einen zusätzlichen Filter "Wird in den nächsten 30 Tagen gelöscht", der Kunden zeigt, deren Daten wegen Ablaufs der Aufbewahrungsfrist bald automatisch entfernt werden.
- Eine neue Benachrichtigungsart "Bereinigungsjob auffällig" informiert Administrator:innen jetzt per Push, wenn eine automatische Lösch-Bereinigung (Haushalte, Benutzerkonten, Mitarbeiter oder Änderungsprotokoll) fehlschlägt oder mehr Datensätze als konfiguriert löschen würde - in letzterem Fall wird die Löschung dieses Durchlaufs abgebrochen, statt durchzuführen.
- Dateien im Scanner-Ordner, die nicht importiert oder gelöscht werden, werden jetzt nach 7 Tagen automatisch entfernt; Benutzer:innen mit der Berechtigung "Kunden-Dokumente" erhalten vorher eine Push-Benachrichtigung, damit die Datei rechtzeitig importiert oder bewusst gelöscht werden kann.
- Der Datenexport (DSGVO) für Kunden enthält jetzt zusätzlich das Verlängerungsdatum, ob eine Datenschutzerklärung vorliegt, wer Haushalt, Personen und Notizen zuletzt geändert hat sowie bei Dokumenten die zugeordnete Person und die hochladende Person; der Datenexport für Benutzerkonten enthält jetzt zusätzlich das Erstellungsdatum des Kontos, wann und von wem eine Berechtigung erteilt wurde, registrierte Push-Geräte und individuelle Benachrichtigungseinstellungen, offene Anmeldeversuche sowie die Login-Historie der letzten 30 Tage.
- Beim Löschen mehrerer Treffer auf der Seite "Datenauskunft" werden Dokumente eines Kunden jetzt erst dann endgültig von der Festplatte entfernt, wenn der gesamte Löschvorgang erfolgreich abgeschlossen ist - vorher konnten bei einem später fehlschlagenden Treffer (z. B. fehlende Berechtigung oder ein nicht löschbares letztes Administrator-Konto) bereits entfernte Dateien verwaist zurückbleiben.
- Änderungen an Mitarbeiter:innen (Anlegen, Bearbeiten, Löschen) werden jetzt im Änderungsprotokoll erfasst; beim Löschen eines Kunden werden dort jetzt auch die gelöschten Notizen vermerkt.
- Das Änderungsprotokoll zeigt Feldwerte (z. B. Adresse, Einkommen) aus Haushalts-, Personen-, Notiz- und Dokumenten-Einträgen jetzt nur noch mit zusätzlicher Berechtigung "Kundenverwaltung" an; der "Verlauf"-Tab in der Kundenansicht benötigt diese Berechtigung jetzt ebenfalls.
- Beim Löschen eines Benutzerkontos über die Seite "Datenauskunft" wird der verknüpfte Mitarbeiter-Datensatz jetzt sofort mitgelöscht, sofern er nicht noch anderswo verwendet wird (vorher blieb er bis zu 7 Jahre bestehen).
- Beim Hochladen eines Dokuments wird jetzt zusätzlich zur Dateiendung auch der tatsächliche Dateiinhalt geprüft, damit eine falsch deklarierte oder umbenannte Datei nicht mehr als Ausweis oder Einkommensnachweis akzeptiert wird.
- Ändern des eigenen Passworts sowie das Zurücksetzen eines Passworts durch eine Administration entziehen jetzt sofort allen bereits ausgestellten Anmeldungen dieses Benutzerkontos die Gültigkeit; ebenso macht ein Abmelden das dabei verwendete Anmeldeticket sofort ungültig, statt es nur im Browser zu entfernen.
- Das Änderungsprotokoll erfasst jetzt zusätzlich das Öffnen der Kunden-Detailansicht als Zugriff auf sensible Kundendaten, damit die Warnung bei ungewöhnlich vielen Zugriffen auch dieses Aufrufen erkennt.
- Der Hinweis auf eine neue verfügbare Version wird jetzt nicht mehr als Warnung, sondern als neutral-positive Meldung angezeigt.
- Beim Zusammenführen von Kunden werden verschobene Notizen und Dokumente im Änderungsprotokoll jetzt einzeln erfasst statt nur als Gesamtanzahl.
- Das Anliegen einer Support-Anfrage und der Text einer Kundennotiz sind jetzt auf eine maximale Länge begrenzt.
- Die Suche auf der Seite "Datenauskunft" durchsucht jetzt nur noch die Bereiche (Kunden, Benutzerkonten, Mitarbeiter ohne Konto), für die auch die jeweilige Fachbereichs-Berechtigung vorliegt, statt immer alle drei zu durchsuchen.
- Die Suche auf der Seite "Datenauskunft" zeigt jetzt einen Hinweis an, wenn in einem der drei Bereiche mehr als 20 Treffer vorliegen und daher nicht alle angezeigt werden.
- Beim Löschen mehrerer Treffer auf der Seite "Datenauskunft" wird jetzt namentlich aufgelistet, welcher Treffer bereits gelöscht war, statt nur eine Anzahl anzuzeigen.
- Fehlermeldungen bei fehlerhaft empfangenen Live-Aktualisierungen (SSE) enthalten jetzt keine Nutzdaten mehr, damit über die Support-Anfrage keine personenbezogenen Daten (z. B. Haushalts- oder Ticketnummern) versehentlich mitgeschickt werden.
- Beim endgültigen Löschen eines Haushalts werden jetzt auch dessen als "Kein Duplikat" abgelehnte Duplikat-Prüfungen mitgelöscht, statt dauerhaft in der Datenbank zu verbleiben.
- Die Live-Aktualisierung der Scanner-Dateiliste im Dokumente-Tab der Kundenansicht benötigt jetzt ebenfalls die Berechtigung "Kunden-Dokumente" statt der allgemeinen Kundenverwaltung.
- Der Download von Kundendokumenten sowie von DSGVO-Exporten (Benutzer, Mitarbeiter, Datenauskunft, Ausgabe-Kundenliste) schlägt nicht mehr fehl, wenn der Dateiname Sonderzeichen, Anführungszeichen oder Umlaute enthält.
- Der Download von Kunden-Stammdatenblatt/Ausweis, Kunden-ZIP-Export, Datenschutzerklärung-Vorlage, Auswertungen (über Limit, Kundenübersicht, Statistik-CSVs) sowie Scanner-Dateien schlägt jetzt ebenfalls nicht mehr fehl, wenn der Dateiname Sonderzeichen, Anführungszeichen oder Umlaute enthält.
- Anmeldungen und Support-Anfragen werden jetzt pro IP-Adresse begrenzt, um wiederholte automatisierte Anmeldeversuche zu erschweren; bei Überschreitung erscheint auf der Anmeldeseite ein eigener Hinweis statt der allgemeinen Fehlermeldung.
- Neben der Sperre pro Benutzerkonto nach zu vielen Fehlversuchen gibt es jetzt zusätzlich eine Sperre pro Internetadresse, falls von dort über viele verschiedene Benutzernamen hinweg zu viele Anmeldeversuche fehlschlagen.
- Ein wegen zu vieler Fehlversuche vorübergehend gesperrtes Benutzerkonto zeigt bei der Anmeldung jetzt dieselbe allgemeine Fehlermeldung wie ein falsches Passwort, statt eines eigenen Hinweises - damit von außen nicht erkennbar ist, welche Konten gerade gesperrt sind.
- Ein neu gewähltes Passwort muss jetzt sowohl Klein- als auch Großbuchstaben sowie eine Ziffer enthalten.
- Die Datenschutzerklärung für Kund:innen enthält jetzt zusätzlich Angaben zu Empfänger:innen, Datenübermittlung in Drittländer, Pflichtangaben/Folgen der Nichtbereitstellung sowie automatisierter Entscheidungsfindung; die genannte Aufbewahrungsfrist wird nicht mehr fest eingetragen, sondern aus der aktuellen Konfiguration übernommen.
- Mitarbeiter:innen können sich über das Benutzermenü jetzt eine eigene Datenschutzerklärung herunterladen; für Mitarbeiter:innen ohne eigenes Benutzerkonto steht dieselbe Datenschutzerklärung auch auf der Seite "Mitarbeiter" zum Download bereit.
- Die Datenschutzerklärung für Kund:innen und für Mitarbeiter:innen zeigt jetzt in der Fußzeile links das Erstellungsdatum und rechts die Seitenzahl an.
- Die Seitenzahl in der Fußzeile der DSGVO-Datenexporte (Kunden, Benutzerkonten, Mitarbeiter ohne Konto) sowie der Kundenliste zur Ausgabe überlagert nicht mehr den Inhalt, wenn dieser bis zum unteren Seitenrand reicht.
- Kundennotizen können jetzt im Dialog "Alle Notizen anzeigen" von der Person, die sie verfasst hat, nachträglich korrigiert oder endgültig gelöscht werden, statt nur unveränderlich angelegt werden zu können.
- Eine neu erfasste Kundennotiz mit mehreren Zeilen zeigt nicht mehr fälschlich das Zeichen "<br/>" anstelle eines Zeilenumbruchs an.
- Die DSGVO-Datenexporte für Benutzerkonten und Mitarbeiter ohne Konto sind jetzt jeweils eine ZIP-Datei statt einer einzelnen PDF-Datei und enthalten zusätzlich zur PDF-Datei dieselben Daten maschinenlesbar als JSON-Datei; der Kunden-Datenexport enthält diese JSON-Datei jetzt ebenfalls zusätzlich zur bestehenden PDF-Datei.
- Das Änderungsprotokoll erfasst jetzt zusätzlich das Öffnen der Detailansicht eines Benutzerkontos als Zugriff auf sensible Daten, damit die Warnung bei ungewöhnlich vielen Zugriffen auch dieses Aufrufen erkennt.
- Das Zugriffsprotokoll erfasst jetzt zusätzlich das eigene Durchsuchen sowie den Aufruf des Verlauf-Tabs einer Kundin/eines Kunden als Zugriff, damit auch das Lesen des Protokolls selbst nachvollziehbar bleibt.
- Die Push-Benachrichtigung bei einer endgültig fehlgeschlagenen E-Mail-Zustellung nennt die E-Mail jetzt nach ihrer Art und laufenden Nummer (z. B. "Support-Anfrage #123") statt nach ihrem Betreff, da dieser bei einer Support-Anfrage den von der meldenden Person frei gewählten Titel enthält.
- Die Datenschutzerklärung für Mitarbeiter:innen nennt jetzt zusätzlich die bei einer fehlgeschlagenen Anmeldung gespeicherte IP-Adresse samt Löschfrist; die Datenschutzerklärung für Kund:innen nennt jetzt zusätzlich das Änderungsprotokoll samt dessen Aufbewahrungsfrist.
- Die Berichte "Kunden über dem Limit", "Kunden-Übersicht" sowie die Kunden-Duplikate-Verwaltung erfordern jetzt zusätzlich zur jeweiligen eigenen Berechtigung auch die Berechtigung "Kundenverwaltung", da ihre Antworten vollständige Kundendaten enthalten.
- Der Aufruf der Berichte "Kunden über dem Limit" und "Kunden-Übersicht" (inkl. CSV-Export) sowie der Kunden-Duplikate und einer Zusammenführungs-Vorschau wird jetzt im Änderungsprotokoll als Zugriff erfasst und bei der Warnung wegen ungewöhnlich vieler Zugriffe stärker gewichtet als eine einzelne Kundenansicht.
- Ein bei der Kunden-, Benutzer-, Mitarbeiter- oder Datenauskunft-Suche eingegebener Suchbegriff landet jetzt weder im technischen Server-Zugriffsprotokoll (access.log) noch im Text einer darüber abgeschickten Support-Anfrage; beim Anlegen eines Kunden über die leere Kunden-Suche wird der vorausgefüllte Name außerdem nicht mehr in der Browser-Adresszeile angezeigt.
- Ein Fehler im Browser der Anwendung wird jetzt automatisch im technischen Server-Log vermerkt, damit er auffällt, auch wenn niemand dazu eine Support-Anfrage schreibt.

## [1.13.1] - 2026-08-26
- Der Button "Daten löschen" auf der Seite "Datenauskunft" ist jetzt als kritische Aktion hervorgehoben (rot statt neutral).
- Der Bestätigungsdialog beim Löschen eines Kunden weist jetzt darauf hin, wenn der Kunde noch ein Ticket in der laufenden Ausgabe hat, das dadurch aus der Warteschlange entfernt wird.

## [1.13.0] - 2026-08-26
- Im Benutzermenü kann jetzt unter "Meine Daten exportieren" eine DSGVO-Auskunft zum eigenen Benutzerkonto (Benutzername, Mitarbeiter-Stammdaten, Berechtigungen, Aktiv-Status, letzter Login) als PDF-Datei heruntergeladen werden; auf der Benutzerdetailseite steht derselbe Export für andere Benutzer:innen zur Verfügung.
- In der Kundenansicht kann unter "Weitere Aktionen" jetzt eine ZIP-Datei mit den vollständigen Kundendaten (Stammdaten, weitere Personen, Notizen, Teilnahme-Historie, Dokumentenliste) als PDF-Datei sowie allen hochgeladenen Dokumenten heruntergeladen werden, für die Beantwortung einer DSGVO-Auskunftsanfrage.
- Der Dokumente-Tab in der Kundenansicht (Ausweise, Einkommensnachweise) benötigt jetzt die eigene Berechtigung "Kunden-Dokumente" statt der allgemeinen Kundenverwaltung; bestehende Benutzer:innen mit Kundenverwaltung erhalten die neue Berechtigung automatisch mit.
- In der Mitarbeiterverwaltung kann jetzt pro Mitarbeiter eine DSGVO-Auskunft (Personalnummer, Name, Anlagedatum) als PDF-Datei heruntergeladen werden - der einzige Auskunftsweg für Mitarbeiter:innen ohne eigenes Benutzerkonto, z. B. reine Fahrer:innen.
- Eine neue Seite "Datenauskunft" durchsucht Kunden, Benutzerkonten und Mitarbeiter ohne Benutzerkonto mit einem einzigen Suchfeld und bietet je gefundenem Treffer den Datenexport (als ein gemeinsames ZIP bei mehreren ausgewählten Treffern) sowie die endgültige Löschung an - dafür ist die neue Berechtigung "Datenauskunft" zusätzlich zur jeweiligen Fachbereichs-Berechtigung erforderlich.
- Der Spenden-Export (TOeT_Spenden) zeigt für bereits erfasste Warenerfassungen dauerhaft die zum Erfassungszeitpunkt gültigen Namen von Route, Filiale und Lebensmittelkategorie, auch wenn diese später umbenannt werden.
- Die Kunden-Annahme zeigt jetzt einen Warnhinweis "Datenschutzerklärung fehlt", wenn für den angezeigten Haushalt noch keine unterschriebene Datenschutzerklärung als Dokument hochgeladen ist.

## [1.12.0] - 2026-08-25
- Beim Erfassen einer Notiz und beim Hochladen eines Dokuments erinnert jetzt ein Hinweis daran, nur für die Anspruchsprüfung notwendige Angaben zu erfassen - keine Angaben zu Gesundheit, Religion oder ähnlichen besonders schützenswerten Daten.
- Die Support-Anfrage weist jetzt im Dialog selbst darauf hin, bei einem Kundenanliegen die Kundennummer statt des Namens zu verwenden und die Kundenseite vor dem Öffnen zu verlassen, falls deren Inhalt nicht als Screenshot mitgeschickt werden soll.
- Das Änderungsprotokoll erfasst jetzt zusätzlich zu Änderungen auch eine kleine, gezielte Auswahl an Zugriffen auf sensible Kundendaten: den Download eines Dokuments, das Ansehen einer Scanner-Datei sowie die Erstellung des Stammdatenblatts, des Ausweises oder der Kundenliste einer Ausgabe.
- Administrator:innen werden jetzt per Push benachrichtigt, wenn ein Benutzerkonto innerhalb einer Stunde ungewöhnlich viele sensible Kundendaten abruft.
- Haushalte werden jetzt automatisch endgültig gelöscht (inkl. Personen, Notizen, Dokumenten und Ausgabe-Teilnahmen), sobald ihre Gültigkeit seit mehr als 7 Jahren abgelaufen ist.
- Benutzerkonten werden jetzt automatisch endgültig gelöscht, sobald sie sich seit mehr als 7 Jahren nicht mehr angemeldet haben (Administrator-Konten ausgenommen); Mitarbeiter:innen, auf die nirgends mehr verwiesen wird, werden nach 7 Jahren ebenso endgültig gelöscht.
- In der Kundenansicht kann jetzt unter "Daten ausdrucken" eine Datenschutzerklärung zum Ausdrucken und Unterschreiben heruntergeladen und nach der Unterschrift als eigener Dokumenttyp wieder hochgeladen werden.
- Bei der Kundensuche und in der Schnellsuche (Strg+K) kann die Datenschutzerklärung jetzt auch ohne Kundenbezug als Vorlage heruntergeladen werden, z. B. um sie einer Person schon vor der Kundenanlage zum Unterschreiben mitzugeben.
- Neuer Filter "Datenschutzerklärung fehlt" bei der Kundensuche, für Kunden ohne hochgeladene unterschriebene Datenschutzerklärung.
- Die Navigation in der Seitenleiste zeigt beim Überfahren mit der Maus jetzt wieder zuverlässig eine Hervorhebung an, auch auf Geräten, die fälschlicherweise als reine Touch-Geräte erkannt werden.

## [1.11.0] - 2026-08-24
- Mitarbeiter können jetzt jederzeit endgültig gelöscht werden; bereits erfasste Kundendaten, Notizen und Warenerfassungen, die auf einen gelöschten Mitarbeiter verweisen, zeigen stattdessen "Mitarbeiter gelöscht" an. Ist noch ein Benutzerkonto mit dem Mitarbeiter verknüpft, muss dieses zuerst entfernt werden.
- Kunden anlegen/bearbeiten warnt jetzt beim Speichern, wenn Name und Adresse einem bereits vorhandenen Kunden ähneln oder eine Person mit gleichem Namen und Geburtsdatum schon in einem anderen Haushalt erfasst ist - erst nach Bestätigung wird trotzdem gespeichert.

## [1.10.0] - 2026-08-24
- Die Release-Notes auf GitHub sind jetzt durchgehend auf Deutsch und enthalten wieder einen Link zum vollständigen Änderungsprotokoll.
- E-Mail-Empfänger: Entfernen eines bereits gespeicherten Empfängers wirkt jetzt sofort, ohne "Speichern".
- Fahrzeuge: ein noch nie in einer Warenerfassung verwendetes Fahrzeug kann jetzt endgültig gelöscht werden.

## [1.9.0] - 2026-08-22
- Übersicht: solange keine Ausgabe läuft, füllt eine Zusammenfassung der letzten Ausgabe (Kunden, Personen, Tickets, Warenmenge, Notschlafstellen) zusammen mit organisationsweiten Kennzahlen (Haushalte, Personen, Benutzer, Fahrzeuge, Notschlafstellen, Routen, Filialen, Mitarbeiter:innen) die Seite, statt leere Tageskacheln zu zeigen.

## [1.8.1] - 2026-08-21
- Interne Wartungsarbeiten (Dokumentation, Abhängigkeiten), keine sichtbaren Funktionsänderungen.

## [1.8.0] - 2026-08-17
- Einheitliches visuelles Design für E-Mails (Layout, Kopf- und Fußbereich).
- Einheitliches visuelles Design für alle PDF-Vorlagen (Ausweis, Stammdaten, Tagesbericht, Kundenliste).

## [1.7.0] - 2026-08-16
- Icons wurden von FontAwesome auf Material Symbols umgestellt (einheitlicheres Erscheinungsbild).
- Kundensuche: neuer Filter "Gesperrt"; der angezeigte Mitarbeitername wird synchron gehalten.
- Das Benutzermenü verlinkt direkt auf die aktuelle Version des Benutzerhandbuchs.
- Berechtigungsänderungen wirken jetzt sofort, ohne erneute Anmeldung.
- Routen-Navi springt automatisch zum nächsten Stopp, sobald einer abgeschlossen ist.
- Erfolgreiche Anmeldungen und der letzte Login-Zeitpunkt eines Benutzers werden protokolliert.

## [1.6.0] - 2026-08-15
- Umfassende UX/UI-Überarbeitung fast aller Bildschirme: Anmeldung, Passwort-Änderung, Fehlerseiten (404/500), Dashboard, Kundenbereich, Checkin/Scanner/Ticket-Monitor, Benutzerverwaltung, Einstellungen, Statistiken, Änderungsprotokoll und die Anwendungsnavigation.
- Neuer Einkommens-Schnellcheck, um die Anspruchsberechtigung vor der vollständigen Kundenanlage zu prüfen.
- Globale Schnellsuche (Strg+K) für Kunden und Navigation.
- Statistiken: Vergleich mit der Vorperiode sowie das laufende Jahr als Zeitraum.
- Änderungsprotokoll: Filter bleiben beim Blättern aktiv, Einträge werden nach Tag gruppiert.
- Familienbeihilfe-Stufe und Berechnung des Einkommens-Limits werden nachvollziehbar angezeigt.
- Geplante Wartungsjobs laufen nur noch einmal pro Serververbund statt je Instanz.
- Fehlgeschlagene E-Mails im Postausgang werden nach 30 Tagen automatisch gelöscht.

## [1.5.0] - 2026-08-10
- Routenführung umbenannt in "Routen-Navi", führt Fahrer:innen Stopp für Stopp inklusive Retourware.
- Dashboard zeigt den Fortschritt jeder Route.
- Support-Anfragen werden als E-Mail (mit Kontext und Screenshot) über einen Mail-Postausgang verschickt.
- Neues Änderungsprotokoll: Änderungen an Kunden, Personen, Benutzern u. a. werden nachvollziehbar protokolliert, inklusive Ansicht direkt am Kunden.
- Bei der Ersteinrichtung wird automatisch ein Administrator-Konto angelegt.
- Filialen und Routen werden in den Einstellungen als aufklappbare Listen verwaltet.
- Push-Benachrichtigungen für die Phasen eines Ausgabetags, mit Berechtigungssteuerung und Deep-Links.
- Neue Berechtigung "Administrator"; das letzte aktive Administrator-Konto kann nicht mehr entfernt werden.
- Kunden- und Benutzersuche nutzen jetzt eine unscharfe Volltextsuche über ein einziges Suchfeld.
- Tooltips für Icon-Buttons und Erklärungen zu Fachbegriffen ergänzt.

## [1.4.2] - 2026-08-08
- Interne Wartungsarbeiten, keine sichtbaren Funktionsänderungen.

## [1.4.1] - 2026-08-08
- Zuverlässigkeitskorrekturen: Server-Push-Verbindungen (SSE) verbinden sich nach einer Unterbrechung automatisch neu, verpasste Ereignisse werden nachgeliefert.
- Abmeldung: die Seite bleibt bis zur Weiterleitung sichtbar.
- Sperren-Fehler bei gleichzeitigen Ausgaben-Aktionen behoben.

## [1.4.0] - 2026-08-08
- Serverkonfiguration kann ohne Neustart der Anwendung aktualisiert werden.
- Der optionale Scanner-Ordner sowie die Umgebungskennzeichnung lassen sich pro Umgebung ein- und ausschalten.
- Warenerfassung: freie Retour-Positionen in einem eigenen Bereich mit einem gemeinsamen Speichern-Button; Retour-Kategorien werden in den Einstellungen verwaltet.
- Ladebildschirm zeigt App-Name und Umgebung.

## [1.3.0] - 2026-08-07
- Neu: optionale Web-Push-Benachrichtigungen, u. a. beim Start und Abschluss einer Ausgabe, inklusive eigener Geräteverwaltung mit Test-Benachrichtigung.

## [1.2.0] - 2026-08-07
- Anmeldeversuche wurden vom Bereich Einstellungen in den Bereich Benutzer verschoben.
- App-Titel und PWA-Symbol lassen sich pro Umgebung anpassen (Branding).
- Verbessertes Logging für Ausgaben-, Anmelde- und Kundenaktionen.

## [1.1.0] - 2026-08-05
- Neue Kunden-Übersicht: neue und erneuerte Haushalte je Ausgabe.
- Kunden-Unterseiten in der Navigation zu einer aufklappbaren Gruppe zusammengefasst.

## [1.0.2] - 2026-08-05
- Technische Umstellung der Web-Adressen (kein `#` mehr in der URL); bestehende Lesezeichen auf alte `#`-URLs sollten neu gesetzt werden.

## [1.0.1] - 2026-08-04
- Fehlerbehebung beim automatisierten Erstellen des Benutzerhandbuch-PDFs, kein Unterschied für Anwender:innen.

## [1.0.0] - 2026-08-04
- Offene Unkostenbeiträge können direkt am Ticket-Monitor beglichen werden.
- Dashboard zählt und listet nur vollständig erfasste Routen.
- Zusammenführen von Kundendubletten überarbeitet: Feld-für-Feld-Auswahl inklusive Übernahme von Personen, Notizen und Verlauf.
- Kombiniertes Kunden-PDF (Ausweis und Stammdaten) entfernt; verwaiste Dokumentdateien werden automatisch bereinigt.
- Dokumenten-Upload für Haushalte, inklusive Einbindung des Scanner-Ordners.
- Neue Einstellungsseite für Anmeldeversuche (mit Entsperren) und für Mitarbeiter:innen (mit Seitenweise-Anzeige).
- Neuer In-App-Support-Kontakt, der eine Meldung an das Entwicklungsteam erstellt.
- Warenerfassung ist als installierbare Web-App auch offline nutzbar.

## [0.5.0] - 2026-07-30
- Neue Verwaltungsseite für Fahrzeuge in den Einstellungen.

## [0.4.4] - 2026-07-30
- Interne Wartungsarbeiten, keine sichtbaren Funktionsänderungen.

## [0.4.3] - 2026-07-30
- Interne Wartungsarbeiten, keine sichtbaren Funktionsänderungen.

## [0.4.2] - 2026-07-29
- Interne Wartungsarbeiten, keine sichtbaren Funktionsänderungen.

## [0.4.1] - 2026-07-29
- Interne Wartungsarbeiten, keine sichtbaren Funktionsänderungen.

## [0.4.0] - 2026-07-29
- Berechtigungen werden bei Benutzern nun nach Kategorie gruppiert dargestellt (Anlage, Bearbeitung, Detailansicht).

## [0.3.2] - 2026-07-29
- Interne Wartungsarbeiten, keine sichtbaren Funktionsänderungen.

## [0.3.1] - 2026-07-29
- Anmeldeseite überarbeitet (Design, Autofill- und Enter-Tasten-Fehler behoben).
- Diverse kleinere UI-Korrekturen (Dialog-Kontrast, Kategorie-Umbenennung).

## [0.3.0] - 2026-07-29
- Allgemeine Verbesserungen am visuellen Erscheinungsbild.

## [0.2.1] - 2026-07-29
- Verbleibende Formulare von CoreUI auf Angular Material umgestellt.
- Kleinere Layout-Korrekturen (Tab-Ausrichtung, Kartenhöhen, Alleinerzieher-Feld).
- Release-Notes auf GitHub zeigen jetzt den Docker-Image-Verweis.

## [0.2.0] - 2026-07-28
- Neues Merkmal "Alleinerzieher" je Haushalt, inklusive Anzeige am Kunden und im Tagesbericht.

## [0.1.0] - 2026-07-28
- Erstes Release: automatisierte Versionsvergabe (SemVer) und Anzeige der laufenden Version in der Seitenleiste.
