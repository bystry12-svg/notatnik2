JAK ZBUDOWAC APK PRZEZ GITHUB ACTIONS

1. Zaloguj sie na github.com lub zaloz bezplatne konto.
2. Utworz nowe repozytorium, np. Notatnik. Ustaw je jako Private.
3. Rozpakuj to archiwum na komputerze.
4. Wgraj cala zawartosc folderu Notatnik/Notatnik do repozytorium.
   Plik .github/workflows/build-apk.yml musi pozostac w tej sciezce.
5. Zatwierdz (Commit) pliki do galezi main.
6. Otworz zakladke Actions w repozytorium.
7. Wybierz workflow "Build Android APK". Po dodaniu plikow powinien
   uruchomic sie automatycznie. Mozesz tez wybrac Run workflow.
8. Poczekaj na zielony status zakonczenia.
9. Otworz zakonczone uruchomienie workflow. Na dole, w sekcji Artifacts,
   pobierz "Notatnik-debug-apk".
10. Rozpakuj pobrane archiwum ZIP. Plik app-debug.apk skopiuj na telefon
    i uruchom. Android moze poprosic o zezwolenie na instalowanie aplikacji
    z tej przegladarki lub menedzera plikow.

Repozytorium moze pozostac prywatne. APK debug nie jest podpisany kluczem
produkcyjnym Google Play. To wystarcza do prywatnej instalacji testowej.

Jesli kompilacja sie nie powiedzie, otworz logi kroku "Build debug APK"
i przeslij ich tresc. Samo dodanie workflow nie oznacza jeszcze, ze APK
zostalo zbudowane. APK powstanie dopiero po udanym uruchomieniu Actions.
