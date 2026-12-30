NOTATNIK ANDROID, PROJEKT DO PRYWATNEJ INSTALACJI

Co zostało poprawione
- Codzienny budzik nie jest już przesuwany na kolejny dzień przy każdym
  uruchomieniu lub powrocie do aplikacji.
- Termin codziennego budzika jest przesuwany dopiero wtedy, gdy poprzedni
  termin już minął. Obsługa zmiany czasu pozostaje oparta na Calendar.

Budowanie APK w Android Studio
1. Zainstaluj Android Studio.
2. Rozpakuj archiwum i otwórz folder Notatnik/Notatnik jako projekt.
3. Jeśli Android Studio zapyta o Gradle, wybierz Gradle 8.9.
4. Zainstaluj Android SDK Platform 35, jeśli IDE o to poprosi.
5. Wybierz Build > Build Bundle(s) / APK(s) > Build APK(s).
6. Gotowy APK znajdziesz w app/build/outputs/apk/debug/app-debug.apk.

Uwaga
W tym archiwum nie ma gotowego APK. Projekt nie został tutaj skompilowany,
ponieważ środowisko nie zawiera Android SDK ani Gradle.
