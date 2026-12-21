# Recepti – Android aplikacija

Android aplikacija za upravljanje receptima, namirnicama i listama za kupovinu. Projekat iz predmeta Mobilne aplikacije, SIIT, FTN, 2026/2027.

## Tim
- Student 1: Aleksandar Spasojevic SV68/2024
- Student 2: Ilija Todorovic SV31/2024
- Student 3: Stefan Dragovic SV35/2024

## Tehnologije
- Java, Android SDK (minSdk 26)
- Material Design 3
- Firebase Authentication i Cloud Firestore
- SQLite za lokalnu evidenciju namirnica
- Retrofit za Open Food Facts

## Pokretanje
1. Instalirati Android Studio.
2. Klonirati repozitorijum: File → New → Project from Version Control.
3. Fajl `google-services.json` preuzeti od člana tima zaduženog za Firebase i staviti ga u folder `app/`. Ovaj fajl se ne commit-uje.
4. Sačekati Gradle sync, napraviti emulator u Device Manager-u i pokrenuti aplikaciju dugmetom Run.

## Rad sa Git-om
- `main` je verzija za odbranu, a `develop` zajednička grana. Izmene u obe idu samo preko pull request-a.
- Svaki zadatak je GitHub issue. Grana se zove `feature/<opis>`, a ispravka `fix/<opis>`.
- Commit poruka počinje sa `feat:`, `fix:`, `refactor:`, `docs:` ili `chore:`.
- Pull request ide u `develop`, u opisu ima `Closes #<broj issue-a>`.