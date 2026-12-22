# Passradar

Gratis Android-app med åpen kildekode som hjelper deg å finne et **pass- og ID-kontor** hos politiet: liste, kart og avstand, med lenke til politiets timebestilling.

> **Varslene er stoppet.** Passradar varslet tidligere om ledige timer for pass og nasjonalt ID-kort. I desember 2026 flyttet politiet timebestillingen til politiet.no, og nå må du logge inn med ID-porten for å se ledige timer. Fra versjon 1.3.0 viser appen derfor ikke ledige timer, og den sender ingen varsler om dem. Eldre versjoner finner heller ingen timer, selv om de fortsatt sier at varsler er på.

*[English below](#english)*

<p>
  <img src="fastlane/metadata/android/nb-NO/images/phoneScreenshots/1_oversikt.png" width="200" alt="Oversikt">
  <img src="fastlane/metadata/android/nb-NO/images/phoneScreenshots/2_kart.png" width="200" alt="Kart">
  <img src="fastlane/metadata/android/nb-NO/images/phoneScreenshots/3_kontor.png" width="200" alt="Et kontor">
  <img src="fastlane/metadata/android/nb-NO/images/phoneScreenshots/4_morkt.png" width="200" alt="Mørkt tema">
</p>

## Last ned

Passradar er gratis på [Google Play](https://play.google.com/store/apps/details?id=io.github.passradar). Du kan også laste ned APK-filen fra [Releases](../../releases), se [Installere](#installere).

Feil og ønsker tas imot som [saker (issues)](../../issues).

## Funksjoner

- **Kontorliste** med politiets pass- og ID-kontorer i hele landet, med adresser og søk
- **Avstand:** kontorene nærmest deg først («Nær meg» er standard), ellers i alfabetisk rekkefølge
- **Kart** over kontorene (kartdata fra Kartverket), også i mørk utgave
- **Tjenester:** velg hva du trenger time til (pass/ID-kort, fødselsnummer osv.), og se bare kontorene som tilbyr det
- **Favoritter** øverst i lista og med stjerne på kartet
- **Lenke** til politiets timebestilling, der du logger inn og velger tjeneste, kontor og tidspunkt selv
- **Lyst og mørkt tema**, Material 3 med «liquid glass» (uskarpt glass på Android 12+, ugjennomsiktig på eldre)
- Virker på **Android 5.0 og nyere**, testet på Android 5 og Android 17
- Norsk og engelsk: følger språket på telefonen, eller velg selv under *Innstillinger*

## Slik virker det

Listene over kontorer og tjenester ligger i appen. De ble hentet fra politiets timebestilling i oktober 2026, og kartposisjonene kommer fra Kartverket. Det eneste appen henter fra nettet, er kartet. Den kontakter ikke politiet: når du vil bestille, åpner den politiets egen side i nettleseren.

Fulgte du kontorer i en eldre versjon, ligger de som favoritter etter oppdateringen, og du får én beskjed om at varslene er stoppet. Etter det gjør ikke appen noe i bakgrunnen.

Appen er laget fra bunnen av ut fra politiets offentlige nettside, og bygger ikke på koden til andre apper.

## Kjente begrensninger

- Appen kan ikke vise ledige timer. Politiet krever innlogging med ID-porten for det, og Passradar ber deg aldri om å logge inn.
- Kontorlista blir bare oppdatert med nye versjoner av appen. Nye kontorer kan mangle, og nedlagte kan fortsatt stå der. Sjekk [politiets egen oversikt](https://www.politiet.no/tjenester/pass-og-id-kort/kontorer) før du reiser.
- Politiets bestillingsside kan ikke åpnes med kontor eller tjeneste ferdig valgt.

## Personvern

Ingen konto, ingen sporing, ingen reklame, ingen analyse. Appen kontakter bare `cache.kartverket.no` (kart). Favorittene, innstillingene dine og eventuell omtrentlig posisjon (avrundet, bare brukt til avstander) ligger bare på telefonen. Se [personvernerklæringen](PRIVACY.md).

## Installere

Installer fra [Google Play](https://play.google.com/store/apps/details?id=io.github.passradar), eller last ned APK-filen fra [Releases](../../releases) og åpne den på telefonen. Da må du tillate installasjon fra ukjente kilder for nettleseren eller filbehandleren du bruker. Versjonene fra Google Play og GitHub er signert ulikt, så bytter du kilde, må du avinstallere først.

Første gang du åpner appen, spør den om posisjonen din, så kontorene nær deg kan stå først. Det er valgfritt.

## Bygge selv

Krever JDK 17 eller nyere og Android SDK, eller bare [Android Studio](https://developer.android.com/studio).

```bash
./gradlew assembleDebug            # app/build/outputs/apk/debug/
./gradlew testDebugUnitTest        # enhetstester
./gradlew assembleRelease          # optimalisert APK
./gradlew bundleRelease -Pplay     # app-pakke til Google Play
```

Uten signeringsnøkkel blir release-APK-en signert med debug-nøkkelen, så den kan installeres for testing. Hvordan du lager en ekte nøkkel og publiserer, står i [PUBLISHING.md](PUBLISHING.md).

### Teste beskjeden om at varslene er stoppet

Debug-bygget har en mottaker som viser beskjeden på nytt. Legg først til minst én favoritt. På Android 13 og nyere må du også tillate varsler i Android-innstillingene, for appen spør ikke lenger om det selv.

```bash
adb shell am broadcast -n io.github.passradar.debug/io.github.passradar.DebugReceiver
```

## Prosjektstruktur

| Sti | Innhold |
| --- | --- |
| `app/src/main/java/io/github/passradar/data/` | Kontorliste, lagring og logikk, og politiets gamle API |
| `app/src/main/java/io/github/passradar/domain/` | Når skal brukeren varsles? (`WatchEvaluator`), ventetid og søk |
| `app/src/main/java/io/github/passradar/work/` | Bakgrunnssjekk med WorkManager (avlyser seg selv mens varslene er stoppet) |
| `app/src/main/java/io/github/passradar/ui/` | Skjermene (Jetpack Compose); `ui/glass/` er glass-effekten |
| `app/src/main/assets/offices.json` | Kontorliste med kartposisjoner |
| `app/src/main/assets/services.json` | Tjenesteliste |
| `app/src/play/AndroidManifest.xml` | Det som skiller Google Play-bygget fra de andre (gjelder alle release-bygg mens varslene er stoppet) |
| `fastlane/metadata/android/` | Butikktekster, ikon, funksjonsgrafikk og skjermbilder |
| `tools/update_offices.py` | Lagde kontor- og tjenestelisten. **Virker ikke nå**, fordi politiets API er stengt |
| `tools/make_icons.py` | Tegner PNG-ikonene for gamle Android-versjoner |
| `tools/make_feature_graphic.ps1` | Tegner funksjonsgrafikken til Google Play |

### Vedlikehold

- **Slå varslene på igjen:** Koden for ledige timer, ventetider og varsler er beholdt bak én bryter, `passradar.appointmentsOpen` i `gradle.properties`. Mens den er `false`, kontakter ikke appen politiet, planlegger ingen jobber og ber ikke om å få varsle eller kjøre i bakgrunnen. Åpner politiet dataene igjen:
  1. Tilpass `data/PolitietApi.kt`, `data/QmaticParser.kt` og `tools/update_offices.py` til det nye API-et.
  2. Sett bryteren til `true`. Du kan prøve den først med `./gradlew assembleDebug -Ppassradar.appointmentsOpen=true`. Da kommer varselfanen, ventetidene og innstillingene for sjekkene tilbake, med de gamle tekstene.
  3. Skriv om det som sier at varslene er stoppet: denne fila, `PRIVACY.md`, `PUBLISHING.md`, og butikktekstene, funksjonsgrafikken og skjermbildene i `fastlane/metadata/android/`.
- **Nye eller nedlagte kontorer eller tjenester:** `tools/update_offices.py` virker ikke nå, for skriptet leser fra det stengte API-et. Rett `offices.json` for hånd ut fra [politiets egen oversikt](https://www.politiet.no/tjenester/pass-og-id-kort/kontorer), og gi ut en ny versjon.
- **Bibliotekversjoner:** AndroidX-bibliotekene er låst til de siste versjonene som støtter Android 5.0 (se kommentaren i `gradle/libs.versions.toml`). Nyere versjoner krever Android 6 eller 7.
- **Gamle telefoner:** Android 7.1 og eldre stoler ikke på rotsertifikatene til politiets server og Kartverket. Appen har dem med (`res/raw`) og bruker dem bare der (`net/LegacyTls.kt`).
- **Kildekodelenke i appen:** sett `passradar.sourceUrl` i `gradle.properties`.

## Ansvarsfraskrivelse

Passradar er uavhengig og ikke tilknyttet eller godkjent av Politiet. Kontorlista kan være utdatert eller feil. Timen bestiller du alltid selv hos politiet.

## Lisens

[GNU General Public License v3.0 eller nyere](LICENSE). Du kan bruke, endre og dele appen fritt, men endrede versjoner som deles, må også ha åpen kildekode under samme lisens.

---

## English

**Passradar** is a free, open-source Android app that helps you find a **Norwegian passport and ID card office**: a list, a map and distances, with a link to the police's booking page.

> **Alerts have stopped.** Passradar used to alert people about free appointments for passports and national ID cards. In December 2026 the police moved the booking to politiet.no, and you now have to log in with ID-porten (Norwegian electronic ID) to see free appointments. From version 1.3.0 the app therefore shows no free appointments and sends no alerts about them. Older versions can't find any either, even though they still say that alerts are on.

- The police's passport and ID offices across Norway, with addresses and search
- The offices nearest you first ("Near me" by default), and your favourites at the top
- Map of the offices, with map data from Kartverket
- Choose what you need an appointment for and see only the offices that offer it
- A link to the police's booking page, where you log in and pick the service, office and time yourself
- Light and dark theme, Material 3 with a "liquid glass" look
- Norwegian and English: follows the phone's language, or pick one in Settings
- Android 5.0+, no server, no tracking. The only thing the app downloads is the map. See the [privacy policy](PRIVACY.md).

The office list is part of the app and can become outdated, so check [the police's own list](https://www.politiet.no/tjenester/pass-og-id-kort/kontorer) before you travel.

**Get it on [Google Play](https://play.google.com/store/apps/details?id=io.github.passradar)**, or download the APK from [Releases](../../releases).

Build with `./gradlew assembleDebug`; see [PUBLISHING.md](PUBLISHING.md) (Norwegian) for releases. Licensed under GPL-3.0-or-later. Not affiliated with the Norwegian Police.
