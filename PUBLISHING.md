# Publisere appen

Steg for steg fra kildekode til Google Play, pluss gratis alternativer. Kravene er sjekket i oktober 2026 – Google endrer dem jevnlig, så sjekk lenkene underveis.

## 1. Før første utgivelse

Disse valgene er vanskelige eller umulige å endre senere:

- [x] **Navn:** Passradar. Vil du bytte senere, se [sjekklisten nederst](#bytte-navn).
- [x] **Pakkenavn (`applicationId`)** i `app/build.gradle.kts`: `io.github.passradar`, som passer med GitHub-organisasjonen `passradar`. Det kan **aldri** endres etter første publisering på Google Play.
- [x] **Kildekodelenke:** `passradar.sourceUrl` i `gradle.properties` peker på repoet, så «Om appen» lenker dit.
- [x] **Kontakt** i [PRIVACY.md](PRIVACY.md): viser til GitHub-saker. Vil du heller oppgi en e-postadresse, legg den inn der (to steder). Google Play krever i tillegg en kontakt-e-post i Play Console.

## 2. Koden på GitHub

Koden ligger i [github.com/passradar/passradar](https://github.com/passradar/passradar). Nye endringer legger du ut med `git push`.

Personvernerklæringen har dermed en offentlig adresse som Google Play kan lenke til:
`https://github.com/passradar/passradar/blob/main/PRIVACY.md`

## 3. Utviklerkonto på Google Play

1. Registrer deg på [play.google.com/console/signup](https://play.google.com/console/signup). Det koster **25 USD én gang**.
2. Velg **personlig konto** (eller organisasjon, som krever D-U-N-S-nummer, f.eks. for et enkeltpersonforetak). Google verifiserer identiteten din med legitimasjon.
3. Utviklernavnet og kontakt-e-posten vises offentlig i butikken.

**Viktig for nye personlige kontoer:** Før appen kan publiseres for alle, må den ha vært i en *lukket test* med **minst 12 testere som har vært med sammenhengende i 14 dager**. Deretter søker du om produksjonstilgang. Organisasjonskontoer er unntatt. ([Googles hjelpeside](https://support.google.com/googleplay/android-developer/answer/14151465))

## 4. Signeringsnøkkel

Google Play bruker *Play App Signing*: Google holder selve signeringsnøkkelen, og du signerer opplastingene med en **opplastingsnøkkel**. Den samme nøkkelen signerer APK-ene på GitHub.

`keytool` følger med Java. På Windows ligger den i `bin`-mappa til Java-installasjonen og er ofte ikke i PATH, så bruk hele stien. Kjør kommandoen i prosjektmappa, så havner nøkkelen der bygget leter etter den (PowerShell):

```powershell
cd C:\Passvarsling
& "$env:LOCALAPPDATA\Programs\jdk-21\bin\keytool.exe" -genkeypair -v -keystore release.jks -alias passradar -keyalg RSA -keysize 4096 -validity 10000
```

Har du Android Studio, finnes den også i `C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe`.

`keytool` spør etter et passord (to ganger), navn, organisasjon, by og landkode (`NO`), og til slutt om alt stemmer (`yes`). Nøkkelfila bruker samme passord for nøkkelen, så de to passordene under blir like.

Lag så `keystore.properties` i prosjektmappa (den og `release.jks` er i `.gitignore`, så de havner ikke på GitHub):

```properties
storeFile=release.jks
storePassword=…
keyAlias=passradar
keyPassword=…
```

**Ta sikkerhetskopi** av `release.jks` og passordet et trygt sted, for eksempel i en passordbehandler. Mister du nøkkelen, kan Google tilbakestille opplastingsnøkkelen for Play, men brukere som har appen fra GitHub eller F-Droid, må avinstallere og installere på nytt for å få oppdateringer.

> Apper fra Google Play blir signert med Googles nøkkel, APK-er fra GitHub med din. Android godtar ikke oppdatering på tvers, så en bruker må holde seg til én kilde (eller avinstallere først).

## 5. Bygg app-pakken

Bygget trenger Java. Står det «JAVA_HOME is not set», må du fortelle PowerShell hvor Java ligger. Dette gjelder bare vinduet du står i:

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\jdk-21"
```

Vil du slippe det hver gang, kan du lagre det for brukeren din og åpne et nytt PowerShell-vindu etterpå:

```powershell
[Environment]::SetEnvironmentVariable("JAVA_HOME", "$env:LOCALAPPDATA\Programs\jdk-21", "User")
```

Bygg så app-pakken fra prosjektmappa:

```powershell
./gradlew bundleRelease -Pplay
```

Fila havner i `app/build/outputs/bundle/release/app-release.aab`.

`-Pplay` fjerner tillatelsen til å be direkte om unntak fra batterioptimalisering (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`). Google Play tillater den bare for noen få typer apper, og den kan gi avslag. Uten den åpner appen i stedet Androids egen innstillingsside, med et hint om hva brukeren skal velge. GitHub-/F-Droid-bygg (uten `-Pplay`) beholder den direkte dialogen.

Mens varslene er stoppet (`passradar.appointmentsOpen=false` i `gradle.properties`), sjekker ikke appen noe i bakgrunnen, og da er tillatelsen fjernet fra alle release-bygg.

## 6. Opprett appen i Play Console

**Opprett app:** navn, standardspråk *norsk (no-NO)*, «App», «Gratis». Google Play bruker koden `no-NO` for norsk; mappene i `fastlane/` heter `nb-NO` fordi F-Droid bruker den koden.

**Butikkoppføring** – alt ligger klart i `fastlane/metadata/android/`. Teksten, grafikken og skjermbildene må stemme med det appen gjør, ellers kan Google avvise den som villedende («Misleading Claims»). Mens varslene er stoppet, skal ingenting der love varsler eller ledige timer.

| Felt | Fil |
| --- | --- |
| Navn (maks 30 tegn) | `nb-NO/title.txt` |
| Kort beskrivelse (maks 80) | `nb-NO/short_description.txt` |
| Full beskrivelse (maks 4000) | `nb-NO/full_description.txt` |
| Ikon 512 × 512 | `en-US/images/icon.png` |
| Funksjonsgrafikk 1024 × 500 | `nb-NO/images/featureGraphic.png` |
| Skjermbilder (2–8) | `nb-NO/images/phoneScreenshots/` |

Legg også til engelsk (en-US) som oversettelse med filene i `en-US/`. Kategori: *Reise og lokalt* passer godt.

**Appinnhold** (under «Policy og programmer»):

- **Personvernerklæring:** lenken fra steg 2.
- **Annonser:** Nei.
- **Apptilgang:** Velg at all funksjonalitet er tilgjengelig uten spesiell tilgang. Appen har ingen innlogging, og kontorlista, søket og kartet virker også utenfor Norge. Den gamle merknaden om norske nettverk og ledige timer gjaldt til og med versjon 1.2.1 og skal fjernes.
- **Innholdsvurdering:** fyll ut spørreskjemaet; ingenting av vold, sex, rus eller pengespill → laveste aldersgrense.
- **Målgruppe:** 18+ (appen er ikke laget for barn).
- **Datasikkerhet:** *Ingen data samles inn eller deles.* Begrunnelse: posisjonen behandles bare på telefonen, og det eneste appen henter fra nettet, er kartet fra Kartverket. Ingen analyse, reklame eller krasjrapportering.
- **Offentlige apper:** Appen er ikke laget av eller for en myndighet. Google krever da en tydelig ansvarsfraskrivelse og en *fungerende* lenke til den offisielle kilden i beskrivelsen. Beskrivelsene i `fastlane/` begynner med ansvarsfraskrivelsen og lenker til politiets oversikt over passkontorer på `www.politiet.no`. Ikke lenk til `pass-og-id.politiet.no`: den er stengt, og Google avviste appen for en «ødelagt kildelenke» da den lenken ble brukt.
- Nyheter, helse, finans, forgrunnstjenester, bakgrunnsposisjon: ikke relevant / nei.

## 7. Lukket test (12 testere i 14 dager)

1. **Testing → Lukket testing:** opprett et spor, legg til testerne (en e-postliste eller en Google-gruppe).
2. Last opp `app-release.aab`, skriv versjonsnotater (fra `fastlane/metadata/android/*/changelogs/`), og send til gjennomgang. Notatene skrives med språkmerker, `<no-NO>…</no-NO>` og `<en-US>…</en-US>`. Får du beskjed om at appen trenger minst API 24 for «Automatic protection», slår du den av under *Test and release → App integrity*. Den er valgfri, og appen støtter Android 5.0.
3. Del opt-in-lenken. Hver tester må godta invitasjonen med Google-kontoen sin og installere appen fra Play.
4. Hold minst 12 testere påmeldt i 14 sammenhengende dager. Venner og familie med Android-telefon fungerer fint; be dem gjerne prøve lista, søket og kartet og si fra om feil.
5. **Oversikt → Søk om produksjonstilgang**, og svar på spørsmålene om testen.

## 8. Produksjon

Når tilgangen er godkjent: **Produksjon → Opprett utgivelse**, velg samme app-pakke (eller last opp en ny), og rull ut. Gjennomgangen tar vanligvis fra noen timer til noen dager.

## 9. Oppdateringer

1. Øk `versionCode` (heltall, alltid høyere) og `versionName` i `app/build.gradle.kts`.
2. Skriv endringslogg i `fastlane/metadata/android/nb-NO/changelogs/<versionCode>.txt` (og `en-US`).
3. `./gradlew bundleRelease -Pplay` og last opp.
4. Endrer oppdateringen hva appen gjør, må du også oppdatere butikkoppføringen (tekst, grafikk og skjermbilder) og «Appinnhold» i Play Console. Det som ligger i `fastlane/`, blir ikke lastet opp av seg selv.

Google krever at appen sikter mot en nyere Android-versjon omtrent hvert år: fra 31. august 2026 må nye apper og oppdateringer ha `targetSdk` 36 (det har appen nå). Neste krav ventes å bli 37 i august 2027. Bump `compileSdk`/`targetSdk`, test, og gi ut en oppdatering i god tid. ([Googles krav](https://developer.android.com/google/play/requirements/target-sdk))

## 10. Gratis alternativer

- **GitHub Releases:** Legg nøkkelen inn som hemmeligheter i repoet under *Settings → Secrets and variables → Actions → New repository secret*:
  - `SIGNING_KEYSTORE_BASE64`: nøkkelfila som tekst. Denne PowerShell-kommandoen kopierer den til utklippstavla: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\Passvarsling\release.jks")) | Set-Clipboard`
  - `SIGNING_STORE_PASSWORD` og `SIGNING_KEY_PASSWORD`: passordet
  - `SIGNING_KEY_ALIAS`: `passradar`

  Deretter lager en tagg en signert APK og en utgivelse automatisk: `git tag v1.1.0` og `git push origin v1.1.0`.
- **F-Droid:** Appen bruker ingen Google-tjenester eller sporingsbiblioteker og har metadata i `fastlane/`, så den passer. Send den inn etter [F-Droids veiledning](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/). F-Droid bygger appen selv fra kildekoden.
- **IzzyOnDroid:** et F-Droid-kompatibelt arkiv som henter APK-en fra GitHub Releases. Raskere å komme inn i enn F-Droid.

> **Utviklerverifisering:** Google innfører krav om at alle Android-apper på sertifiserte telefoner skal komme fra en verifisert utvikler, også apper som installeres utenfor Play. Det håndheves fra 30. september 2026 i Brasil, Indonesia, Singapore og Thailand, og skal etter planen gjelde hele verden i 2027. Har du en Play Console-konto, kan du registrere deg der; for hobbyprosjekter finnes også en gratis konto med begrenset distribusjon. Følg med på [developer.android.com/developer-verification](https://developer.android.com/developer-verification/guides) før du satser på bare APK-distribusjon.

## Bytte navn

Om appen skal hete noe annet enn «Passradar»:

1. `app_name` i `app/src/main/res/values/strings.xml` (resten av tekstene i appen henter navnet derfra).
2. `fastlane/metadata/android/*/title.txt` og `full_description.txt` (begge språk).
3. Ny funksjonsgrafikk: `powershell -File tools/make_feature_graphic.ps1 -name "Nytt navn"`.
4. `README.md`, `PRIVACY.md` og navnet på APK-fila i `.github/workflows/release.yml`.
5. `User-Agent` i `app/src/main/java/io/github/passradar/net/Http.kt`, så politiet ser riktig navn.
6. Valgfritt: `rootProject.name` i `settings.gradle.kts`. Kodepakkene (`io.github.passradar`) kan bli som de er.
