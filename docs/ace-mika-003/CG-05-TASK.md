# CG-05 — uprawnienia usług głosowych i rezerwacja kosztów

Punkt wyjścia to wynik CG-04 na gałęzi `codex/argus-next`. Wersja kodu CG-04 w APK testowym to `3f7c7a1df70d95413653ed2bbd87c5156d4b8607`. W poleceniu wykonawczym zapisz bieżący SHA gałęzi i własny tor zapisu. Zachowaj osobny pakiet testowy. Wystarczą serwery lokalne, syntetyczne konta i kontrolowany Android.

## Kolejność

1. **Android 14.** Sprawdź systemowe potwierdzenie zgody dla zatwierdzenia, anulowania, zmiany ekranu, zablokowania ekranu i importu w trakcie potwierdzania. Na kontrolowanym urządzeniu użyj normalnych narzędzi Miki do sprawdzenia, czy agent może wywołać zgodę bez ręcznego uwierzytelnienia. Sprawdź polskie Whisper, TTS offline i ekran wirtualny na S23 bez roota.
2. **Mowa i Jev.** Zidentyfikuj osobne konta głosowe, protokoły i endpointy. Podłącz wspólną bramkę do rzeczywistych żądań uploadu, testów i strumieni. W sesjach WebSocket sprawdzaj otwarcie, wznowienie i wysyłanie kolejnych danych po cofnięciu zgody. Zachowaj właściwości silników lokalnych. Przywracaj zdalną ścieżkę po sprawdzeniu jej granicy. Dla Jev użyj osobnego zakresu, także przy pożyczonym kluczu Gemini.
3. **Próba i rozliczenie.** Zapisz trwałą rezerwację w `UsageLedger` przed wysyłką. Rozróżnij odrzucone żądanie przed transportem, wysłane żądanie bez odpowiedzi, raport dostawcy i koszt potwierdzony przez dostawcę. Traktuj kwotę nieznaną osobno. Zabezpiecz równoległe próby, retry, fallback i restart podczas wysyłki. Użyj klucza idempotencji tylko tam, gdzie dostawca go dokumentuje.
4. **Przepływy zewnętrzne.** Uzupełnij tryb ograniczeń w punktach wejścia niezależnych od głównego zadania, m.in. narzędziach konfiguracji MCP i wtyczek. Oceń jawne uprawnienia do generowanych plików z CDN i sterowania innymi aplikacjami. Sprawdź odrębną politykę przekierowań klientów metadanych, także dla nagłówków klucza usługodawcy. Traktuj PRoot jako sposób uruchomienia środowiska Linux. Egzekwowanie sieci wymaga własnej granicy.
5. **Kopie.** Sprawdź wzajemne wykluczanie importu i zapisów aplikacji oraz odzyskiwanie uszkodzonego dziennika bez usuwania danych. Zbadaj przerwanie procesu po kolejnych krokach przy rzeczywistym formacie Androida.

## Warunki odbioru

- Udowodnij liczbę wysyłek i wynik każdej odmowy lokalnym serwerem, także po restarcie i pod obciążeniem równoległym.
- W tabeli rozlicz oddzielnie testy Kotlin/JVM, Gradle i Android. Publikuj tylko rzeczywiście osiągnięte wyniki.
- Użyj osobnego `applicationId` do testów. Publikacja wydania i operacje na kluczu wydania wymagają odrębnego polecenia.
- Utrzymaj polski interfejs. Przygotuj raport, APK testowe i listę obszarów nadal nieobjętych rezerwacją.
