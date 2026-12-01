# ACE-MIKA-003 · Decyzje techniczne

## ADR 1 · Zgoda na akcję pozostaje jednorazowa

Same etykiety, tekst ekranu i kwoty mogą dawać różne sygnały. Hipotezę o brakującym słowniku weryfikują syntetyczne przyciski bez resource ID. Hipotezę o błędnym porównaniu weryfikuje ekran z tą samą liczbą, lecz inną walutą. Obie zależą od rzeczywistej ścieżki `classify → ConfirmationGate → wykonawca`, więc sam wynik słownika nie potwierdza blokady.

Rozważono wielojęzyczny klasyfikator modelowy oraz deterministyczne rozszerzenie istniejącej bramki. Wybrano opcję lokalną, niezależną od języka aplikacji i bez dodatkowych połączeń. Dla zapisu PLN/EUR waluta jest obowiązkowa. Dla wcześniej obsługiwanego juana zachowano zgodność deklaracji bez waluty. Dokładne dopasowanie tytułu odbiorcy może wymagać ręcznego kroku przy nagłówku łączącym imię i status. W osobnym pakiecie nieobecny użytkownik lub pochodzenie spoza UI nie pozwalają ominąć polityki przez globalną autonomię. Reguły zwykłego, nadzorowanego trybu pozostają odrębnym problemem odbiorczym.

## ADR 2 · Autoryzacja wejścia harmonogramu

Limit tempa i akceptacja formatu regulują rozmiar i czas żądania. Uprawnienie nadawcy rozstrzyga Android przed uruchomieniem odbiornika. Rozważono wspólny transport MCP z Bearerem, osobny token w intencie i ponowne użycie istniejącego uprawnienia usług ADB. Wybrano uprawnienie `INTERACT_ACROSS_USERS_FULL` używane przez pomocnik i MCP USB. Akcję związano z aktualnym `applicationId`. Termux wymaga autoryzowanego transportu ADB albo odrębnego, już skonfigurowanego połączenia MCP. Stary broadcast ARGUS trzeba zmienić na `${applicationId}.SCHEDULE`. Bez testu sparowania na One UI zgodność sprzętowa pozostaje niepotwierdzona.

## ADR 3 · Dane i granica odtworzenia

Dwie konkurencyjne przyczyny utraty spójności to błąd drugiej podmiany przy żywym procesie oraz śmierć procesu między dwiema operacjami. Test z wstrzykniętym błędem weryfikuje pierwszą. Nie rozstrzyga drugiej. Rozważono zmianę formatu archiwum, pełny dziennik transakcji przy starcie i zachowanie dotychczasowego formatu z lokalnym cofnięciem. Wybrano zgodny pakiet zmian z jednoznacznym potwierdzeniem eksportu, limitem dekompresji, plikami poprzedniej wersji i atomową podmianą pojedynczego pliku. Zapis poprzednich plików zwiększa wymagane wolne miejsce. Jeśli zapis kopii się nie powiedzie, import nie przejdzie do podmian.

**Alternatywa dla koordynatora:** dziennik w `noBackupFilesDir` z atomowym markerem oraz odzyskiwaniem przed inicjalizacją magazynów. Kontrakt powinien określić wyłączność importu, kolejność synchronizacji katalogów, aktualizację języka systemowego i zachowanie po zabiciu procesu między zapisem dziennika a każdą podmianą. Do czasu takiego testu produkcja pozostaje HOLD.

## ADR 4 · Zakres kosztowy

W `NetProxy` wspólna ścieżka transportu miesza model, logowanie, aktualizację, pobranie obrazu i inne rodzaje ruchu. Zablokowanie tylko głównego modelu nie obejmie role fallback, WebSocket, głosu i narzędzi. Allowlista samych domen nie wiąże zgody z kontem, konkretnym modelem i rolą. Lokalny adres może pośredniczyć w płatnym API. `UsageLedger` służy do raportowania, a odpowiedź może nie zawierać użycia.

Wdrożono naprawy klucza obrazu i oznaczenia endpointu DeepSeek w zapasowym pomiarze. Nie uruchomiono żadnego płatnego endpointu. **Alternatywa dla koordynatora:** odrębna bramka przy wysłaniu żądania dla jawnie podpisanej konfiguracji dostawcy (endpoint, konto i model), sprawdzana ponownie przy każdej próbie i przekierowaniu. Zgody lokalne poza przenośnym backupem, brak zgody przy nowym lub zmienionym połączeniu, osobna polityka dla narzędzi z dowolnym dostępem sieciowym. Warunek odbioru to zero zabronionych wywołań widocznych w serwerach testowych. Polityka zerowych opłat produktu pozostaje HOLD.

## ADR 5 · Wtyczki oraz przenoszenie zmian

Dwie obserwacje dają różne skutki. Cache może powtórzyć poprzedni prompt po wyłączeniu wtyczki i dziedziczony proces może dostać niepotrzebne zmienne. Usunięcie wtyczek zmieniłoby funkcjonalność, a PRoot nie daje izolacji jądra. Wybrano ograniczony cache i rozdzielenie środowisk, z zachowaniem skryptów zaakceptowanych przez użytkownika. Anulowanie kończy bezpośredni proces i nie jest gwarancją dla wszystkich niezależnych procesów potomnych. **Alternatywa dla koordynatora:** osobny sandbox z wyłączoną domyślnie siecią i z przyznawaniem zasobów per wtyczka. Zabezpieczenia powinny być egzekwowane poza promptem.
