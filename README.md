# JARVIS Advanced – Android

Kotlin Android projekt za glasovno upravljanje na hrvatskom jeziku.

## Funkcije ove verzije
- Hrvatsko prepoznavanje govora preko Android SpeechRecognizer.
- Reagira na izgovorenu naredbu koja sadrži riječ "Jarvis".
- Otvara Wolt, Glovo, Revolut, Google Maps, WhatsApp, YouTube, Bolt i Spotify ako su instalirani.
- Ako aplikacija nije instalirana, pokušava otvoriti njezinu web stranicu.
- Natrag, početni zaslon, skrolanje, glasnoća, Wi-Fi i Bluetooth postavke.
- Govorni odgovori preko Android TextToSpeech.
- GitHub Actions automatska izrada APK-a.

## Izrada APK-a preko GitHuba s mobitela
1. Napravi novi GitHub repository, npr. `JarvisAdvanced`.
2. Raspakiraj ZIP na mobitelu.
3. U repozitoriju odaberi **Add file → Upload files**.
4. Uploadaj sadržaj mape projekta, tako da `app`, `.github`, `build.gradle`, `settings.gradle` i `gradle.properties` budu u korijenu repozitorija.
5. Klikni **Commit changes**.
6. Otvori karticu **Actions** i odaberi workflow `Build JARVIS APK`.
7. Pričekaj da build završi zelenom kvačicom.
8. Otvori workflow run i preuzmi artifact `JARVIS-Advanced-debug`.
9. Raspakiraj artifact ZIP; unutra je `app-debug.apk`.
10. Otvori APK na Androidu i dopusti instalaciju iz tog izvora ako Android to zatraži.

## Prvo pokretanje
1. Otvori JARVIS Advanced.
2. Dopusti mikrofon i obavijesti.
3. Pritisni **POKRENI JARVIS**.
4. Za Natrag, Početni zaslon i skrolanje otvori postavke pristupačnosti i ručno uključi JARVIS.
5. Ostavi trajnu obavijest vidljivom dok servis koristi mikrofon.

## Primjeri
- "Jarvis, otvori Wolt"
- "Jarvis, otvori Glovo"
- "Jarvis, otvori Revolut"
- "Jarvis, otvori Google Maps"
- "Jarvis, otvori WhatsApp"
- "Jarvis, otvori YouTube"
- "Jarvis, otvori Bolt Food"
- "Jarvis, otvori Spotify"
- "Jarvis, natrag"
- "Jarvis, skrolaj dolje"
- "Jarvis, pojačaj glasnoću"

## Ograničenja i sigurnost
- Ovo je napredni MVP za upravljanje aplikacijama, a ne potpuna zamjena za sistemskog asistenta.
- SpeechRecognizer nije namjenski always-on wake-word engine. Androidova/Googleova govorna usluga može prestati slušati, tražiti mrežu ili ograničiti rad u pozadini.
- Android 14+ ograničava pokretanje mikrofonskih foreground servisa iz pozadine. Pokreni JARVIS dok je aplikacija otvorena.
- Wolt, Glovo i Bolt narudžbe obavljaju se u službenim aplikacijama. Ovaj projekt ih otvara, ali ne automatizira košaricu, adresu, narudžbu ili plaćanje.
- Plaćanja ostaju u službenoj aplikaciji. JARVIS ne traži niti sprema PIN, CVV, lozinke ili jednokratne kodove.
- Za napredni AI razgovor potreban je zaseban siguran serverski backend. API ključ se ne smije ugrađivati u APK ili javni GitHub repository.
- Accessibility Service daje široke mogućnosti pristupa ekranu. Uključi ga samo ako razumiješ dozvolu i koristi ga samo na svom uređaju.
- `QUERY_ALL_PACKAGES` podliježe pravilima Google Playa.

## Tehnički
- Kotlin, Android Gradle Plugin 8.7.3, Kotlin plugin 2.0.21
- Gradle 8.9, JDK 17
- compileSdk 35, minSdk 26
