<?xml version="1.0" encoding="UTF-8"?>
<!--
    The Art. 13 GDPR privacy notice for persons who receive a goodwill package ("Kulanzpaket")
    without being customers (GDPR gap G30). Purely informational like the staff notice
    (staff-pdf/includes/privacy-notice.xsl), so there is nothing to sign, and generic: it is printed
    ahead and handed out at check-in. Controller, contact and complaints wording are the same as in
    the other two notices; the legal basis (legitimate interest) is the operator's to confirm.
-->
<xsl:stylesheet xmlns:xsl="http://www.w3.org/1999/XSL/Transform" xmlns:fo="http://www.w3.org/1999/XSL/Format"
                version="1.1" exclude-result-prefixes="fo">
    <xsl:include href="/pdf-templates/common/includes/branding.xsl"/>

    <xsl:template name="goodwill-privacy-notice">
        <!-- id="main" is what the document's own page-number-citation-last (footer "Seite X von Y") targets. -->
        <fo:block font-family="Helvetica" start-indent="0pt" end-indent="0pt" id="main">
            <xsl:call-template name="document-header">
                <xsl:with-param name="title" select="'Datenschutzerklärung für Kulanzpakete'"/>
                <xsl:with-param name="subtitle" select="concat('Stand ', ./issuedAtDate)"/>
                <xsl:with-param name="logoContentType" select="./logoContentType"/>
                <xsl:with-param name="logoBytes" select="./logoBytes"/>
            </xsl:call-template>
            <xsl:call-template name="goodwill-privacy-notice-body"/>
        </fo:block>
    </xsl:template>

    <xsl:template name="goodwill-privacy-notice-body">
        <xsl:call-template name="section-title">
            <xsl:with-param name="text" select="'Welche Daten wir verarbeiten und warum'"/>
        </xsl:call-template>
        <fo:block font-size="9.5pt" color="{$tafelInk}" space-after="3mm" line-height="1.35">
            Wenn Sie ohne Kundennummer ein Lebensmittelpaket („Kulanzpaket“) erhalten, speichern wir Ihren
            Vor- und Nachnamen, Ihr Geburtsdatum, die Ticket-Nummer, die Anzahl der Personen (davon
            Kinder unter 3 Jahren) und den Tag der Ausgabe. Wir verwenden Ihren Namen und Ihr
            Geburtsdatum, um bei einem weiteren Besuch zu erkennen, ob Sie bereits ein Kulanzpaket
            erhalten haben oder bereits als Kund:in registriert sind. Ihr Name steht weder auf der
            Kundenliste noch am Ticket-Monitor.
        </fo:block>
        <xsl:call-template name="section-title">
            <xsl:with-param name="text" select="'Rechtsgrundlage'"/>
        </xsl:call-template>
        <fo:block font-size="9.5pt" color="{$tafelInk}" space-after="3mm" line-height="1.35">
            Die Verarbeitung erfolgt auf Grundlage unseres berechtigten Interesses (Art. 6 Abs. 1 lit. f
            DSGVO), die begrenzt verfügbaren Lebensmittel gerecht zu verteilen und Kulanzpakete
            nachvollziehbar auszugeben.
        </fo:block>
        <xsl:call-template name="section-title">
            <xsl:with-param name="text" select="'Empfänger und Kategorien von Empfängern'"/>
        </xsl:call-template>
        <fo:block font-size="9.5pt" color="{$tafelInk}" space-after="3mm" line-height="1.35">
            Zugriff auf Ihre Daten haben unsere mit der Ausgabe betrauten Mitarbeiter:innen und Freiwilligen
            sowie von uns beauftragte Dienstleister, die für uns als Auftragsverarbeiter im Sinne des
            Art. 28 DSGVO tätig sind (Betrieb der technischen Infrastruktur).
        </fo:block>
        <xsl:call-template name="section-title">
            <xsl:with-param name="text" select="'Datenübermittlung in Drittländer'"/>
        </xsl:call-template>
        <fo:block font-size="9.5pt" color="{$tafelInk}" space-after="3mm" line-height="1.35">
            Eine Übermittlung Ihrer Daten in Länder außerhalb der EU/des EWR findet nicht statt.
        </fo:block>
        <xsl:call-template name="section-title">
            <xsl:with-param name="text" select="'Speicherdauer'"/>
        </xsl:call-template>
        <fo:block font-size="9.5pt" color="{$tafelInk}" space-after="3mm" line-height="1.35">
            Ihr Name und Ihr Geburtsdatum werden nach <xsl:value-of select="./retentionText"/>, gerechnet ab
            dem Tag der Ausgabe, automatisch gelöscht. Danach bleiben nur Angaben ohne Namen
            (Ticket-Nummer, Anzahl der Personen, Tag der Ausgabe) für die Statistik erhalten.
        </fo:block>
        <xsl:call-template name="section-title">
            <xsl:with-param name="text" select="'Pflichtangaben und Folgen der Nichtbereitstellung'"/>
        </xsl:call-template>
        <fo:block font-size="9.5pt" color="{$tafelInk}" space-after="3mm" line-height="1.35">
            Sie sind nicht verpflichtet, uns diese Daten zu geben. Ohne Namen und Geburtsdatum können wir
            Ihnen jedoch kein Kulanzpaket ausgeben.
        </fo:block>
        <xsl:call-template name="section-title">
            <xsl:with-param name="text" select="'Automatisierte Entscheidungsfindung'"/>
        </xsl:call-template>
        <fo:block font-size="9.5pt" color="{$tafelInk}" space-after="3mm" line-height="1.35">
            Es findet keine automatisierte Entscheidungsfindung einschließlich Profiling im Sinne des Art. 22
            DSGVO statt. Das System zeigt frühere Pakete nur an; ob Sie ein Paket erhalten,
            entscheidet immer ein Mensch.
        </fo:block>
        <xsl:call-template name="section-title">
            <xsl:with-param name="text" select="'Ihre Rechte und Kontakt'"/>
        </xsl:call-template>
        <fo:block font-size="9.5pt" color="{$tafelInk}" line-height="1.35">
            Sie haben das Recht auf Auskunft über die Sie betreffenden personenbezogenen Daten (Art. 15
            DSGVO), auf Berichtigung (Art. 16 DSGVO), Löschung (Art. 17 DSGVO) und Einschränkung der
            Verarbeitung (Art. 18 DSGVO). Sie können diese Rechte jederzeit bei uns geltend machen und
            haben zudem das Recht auf Beschwerde bei der österreichischen Datenschutzbehörde
            (Barichgasse 40–42, 1030 Wien).
        </fo:block>
        <!-- Art. 21(4): the right to object has to be presented separately from other information. -->
        <fo:block font-size="9.5pt" font-weight="bold" color="{$tafelInk}" space-before="3mm" line-height="1.35">
            Widerspruchsrecht: Sie können der Verarbeitung Ihrer Daten aus Gründen, die sich aus Ihrer
            besonderen Situation ergeben, jederzeit widersprechen (Art. 21 DSGVO).
        </fo:block>
        <fo:block font-size="9.5pt" color="{$tafelInk}" space-before="3mm" line-height="1.35">
            Verantwortlicher: Österreichisches Rotes Kreuz, Landesverband Wien, Nottendorfergasse 21,
            1030 Wien. Kontakt für Anliegen zum Datenschutz: datenschutz@wrk.at, Tel. 050 144.
        </fo:block>
    </xsl:template>
</xsl:stylesheet>
