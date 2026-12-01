# ACE-MIKA-003 — kontynuacja ChatGPT / etap 1

Status: PARTIAL / do integracyjnego odbioru Android. Nie jest to wydanie produkcyjne.

Baza: końcowy commit Codexa 1fcfca5ed6cab6e5763a2c9cceb59d170faa2682.
Gałąź: chatgpt/argus-next. Kod i testy do 3d2886ef93c29f03641cf2c831dcb0e751fceb79.
Nie zastępuj raportów Codexa; ich wyniki dotyczą jego rewizji, nie tej gałęzi.

## Pakiet CG-01 — trwały dziennik importu (D02/ADR 3)

ImportJournal przechowuje oryginalne bajty w prywatnym katalogu noBackupFilesDir/backup-import-journal. Blokada plikowa i procesowa serializuje eksport/import. Kopie i manifest są zapisywane i synchronizowane przed atomowym opublikowaniem katalogu active; dopiero wtedy wolno zmieniać pliki docelowe. Zatwierdzenie to atomowa zmiana nazwy active -> retired. Odzyskiwanie odtwarza dane ze snapshotów nie zużywając ich podczas podmiany, więc może zostać przerwane i ponowione. Sprawdza ścieżki i istnienie wszystkich wymaganych snapshotów. Błędny dziennik nie jest automatycznie kasowany. BackupEngine przekazuje operacje do dziennika; MikaApp.attachBaseContext wywołuje recovery przed inicjalizacją magazynów. Format przenośnego ZIP nie został zmieniony.

Dowód: rzeczywisty kod ImportJournal.kt (blob a6b5ccad12c5c2dd8befbc51ba1f9b09dd481c86, SHA256 0e6cb4ff8af98289d942849e1f8813a7b90cf59bc8dc1e89950550b10583529a) skompilowano z JournalCheck.kt (blob 5e835d4094a55cd5ae0ec81fbaa6fd4661b0f7ed) lokalnym kotlinc-jvm 1.9.0 na OpenJDK 21.0.12. Sprawdzono zgodność blobów odczytanych z GitHuba z lokalnymi plikami. Wyniki: PASS commit, io (błąd po podmianie), corrupt (niepoprawny manifest), outside (cel poza korzeniami), retry (odzyskiwanie nieudane i powtórzone), faktyczne Runtime.halt(77) po trzech podmianach, recover w nowym procesie JVM i ponowny recover. Wszystkie dane syntetyczne. Dodano również regresję BackupEngineTest.interruptedImportIsRecoveredByANewJournalInstance; nie wykonano jej w Gradle.

Granice: sprawdzono przerwanie procesu JVM, nie nagły zanik zasilania ani Android. Nie zweryfikowano atomowych zmian nazw pomiędzy noBackupFilesDir i filesDir/shared_prefs na One UI. Brak globalnej blokady innych magazynów aplikacji podczas importu; istniejące zadania i cache w RAM mogą nadal kolidować. Aplikacja musi zostać ponownie uruchomiona zgodnie z obecnym UI. Zmiana języka następuje po zatwierdzeniu plików i nie wchodzi w tę samą transakcję. Przerwanie przed publikacją active może pozostawić osierocone pliki staging .tmp; nie są eksportowane. Uszkodzenie dziennika lub niewystarczające miejsce na odtworzenie zatrzymuje start, zachowuje dane do odzyskania; potrzebny odbiór interfejsu naprawczego. Nie wprowadzono szyfrowania ZIP ani eksportu bez sekretów. Nie deklaruj pełnego D02 jako zamkniętego.

## Pakiet CG-02 — bramka rzeczywistej próby HTTP (B01–B04/ADR 4)

Wykorzystano istniejący punkt ModelHttpAttempts.start, który HttpSupport wywołuje dla oznaczonych InferenceRequest przed newCall/enqueue (zarówno zwykłe żądanie, jak i SSE). Dodano osobny callback przed każdą próbą, zachowując istniejący retry-only callback oraz dotychczasowe API metered przez przeciążenie. Sprawdzenie i inkrementacja licznika w ramach jednej logicznej sesji są synchronizowane. Odmowa nie inkrementuje licznika. MeteredModel ponownie sprawdza istniejący limit zadania, a ProviderModelFactory i ProviderServices ponownie sprawdzają istniejący budżet dostawcy/proaktywny na każdej oznaczonej próbie. Stare zachowanie zgody retry proaktywnego pozostaje.

Dowód: skompilowano i wykonano ModelHttpAttempts.kt (blob 14d236535c35d1377fd6f6cd11bf2c7a475bb018) z AttemptCheck.kt (blob 90abf6921a9260b685330f4b0bf179b64504735e). PASS odmowa pierwszej próby, cofnięcie zgody, odmowa retry, zachowanie starego callbacku; 25 rund po 16 równoczesnych prób, dokładnie 4 zaakceptowane i 12 odrzuconych w każdej rundzie. Nie wykonywano żądań sieciowych. Dodano regresję ProactiveRetryBudgetTest.perAttemptAdmissionRejectsBeforeFirstRequestOrRetry dla lokalnego MockWebServer; pozostaje do uruchomienia w Gradle.

Granice: to nie jest ZERO EXTRA COST. Dotychczasowe limity tokenów nie są zgodą na koszt. Brak rezerwacji wydatków między osobnymi wywołaniami, rozliczenia nieznanego użycia, trwałego dziennika kosztów i powiązania zgody z kontem, konkretnym modelem i endpointem. Zmiana nie obejmuje wewnętrznych redirectów/retry OkHttp, nieoznaczonych ścieżek, testu połączenia, głosu, wideo, obrazu, wyszukiwania, Jev, zewnętrznych MCP i dowolnego kodu wtyczki. Nie włączono nowego globalnego przełącznika ani automatycznej klasyfikacji subskrypcji.

## Następny krok dla polityki kosztowej (projekt, nie wykonanie)
- Rozszerzyć istniejące podejście TriageConsent o zakres: provider, konto/generacja poświadczeń, model, rola, protokół, endpoint i opcje rozliczeń. Uprawnienie jawnie nadawane przez użytkownika, przechowywane poza przenośnym backupem; odwołanie/zmiana konta lub konfiguracji unieważnia.
- Wykorzystać CG-02 w ścieżkach tekstowych, dodatkowo egzekwować politykę w sieciowym punkcie rzeczywistego wysłania (łącznie z redirectami). Zweryfikować osobne adaptery mediów, realtime i wyszukiwania. Sama nazwa hosta, OAuth albo localhost nie dowodzą braku opłat.
- Nieznana taryfa = odmowa w trybie ścisłym; dozwolone bezpłatne/subskrypcyjne ścieżki wymagają świadomej zgody i zachowują limity dostawcy. Nie przechodzić automatycznie na płatne fallbacki.
- Osobno rozstrzygnąć granicę sieciową dowolnych skryptów i MCP. Jeżeli nie można zagwarantować egzekwowania, tryb ścisły musi jawnie wyłączyć takie niekontrolowane wywołania. Nie deklarować globalnej ochrony na podstawie samych testów modeli konwersacyjnych.
- Trwały ledger i rezerwacje prób przed wysłaniem, z oddzielną ewidencją nieznanych kosztów; nie zastępują polityki dopuszczenia.

## Odtworzenie lokalnych testów
Z katalogu repo, bez Android SDK i bez sieci, z kotlinc oraz java:
```sh
set -eu
d=$(mktemp -d)
trap 'rm -rf "$d"' EXIT
kotlinc app/src/main/java/com/wangzan101/mika/backup/ImportJournal.kt tools/ace-mika/JournalCheck.kt -include-runtime -d "$d/journal.jar"
for case in commit io corrupt outside retry; do java -jar "$d/journal.jar" "$case" "$d/$case"; done
set +e
java -jar "$d/journal.jar" crash "$d/crash"
rc=$?
set -e
test "$rc" -eq 77
java -jar "$d/journal.jar" recover "$d/crash"
kotlinc core/src/main/kotlin/com/wangzan101/mika/core/model/usage/ModelHttpAttempts.kt tools/ace-mika/AttemptCheck.kt -include-runtime -d "$d/attempt.jar"
java -jar "$d/attempt.jar"
```
## Odbiór
Brak Android SDK/Gradle i sieci do klonowania w środowisku testowym ChatGPT; publikacja przez autoryzowany konektor GitHub. Nie wykonano pełnej kompilacji, lint, testów Gradle ani APK. W pierwszej kolejności uruchomić testy BackupEngineTest, ProactiveRetryBudgetTest, pełne testy rdzenia/aplikacji i debug APK na API 34. Na S23: kontrolowane dane, przerwanie importu w kilku momentach, recovery na starcie, aktywne zadania i zgoda/odmowa rzeczywistej próby. Status wydania nadal HOLD. Nie scalamy main. Rollback: odwrócić cały pakiet CG-01 łącznie z hookiem startup i testem; nie usuwać dziennika przy aktywnym imporcie. CG-02 przenosić razem z overloadem metered i wiringiem obu fabryk. Bez zmian kont, podpisu i danych użytkownika.
