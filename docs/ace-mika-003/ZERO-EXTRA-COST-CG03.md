# CG-03 — ZERO EXTRA COST / zgoda na modele konwersacyjne

Status: PARTIAL, integracja do odbioru. Baza: 84a6b0d4c1e9d8fb1687f3ceafa5175e3132ac0f.
Nie jest to kompletna gwarancja zerowego rachunku. Nie zmieniono main, codex/argus-next ani hydrogen/argus-next.

## Co wdrożono
- ModelCostConsent (core): domyślna odmowa, zgoda wyłącznie w RAM procesu. Zakres: ID dostawcy i konfiguracji, rewizja poświadczeń, typ połączenia, baza dostawcy, model, protokół, endpoint, service tier. Nie klasyfikuje taryf; localhost, OAuth i LAN nie są dowodem braku kosztów.
- ProviderCostConsent: powiązanie zakresu z konkretną instancją modelu; przy każdym dopuszczeniu sprawdzana jest bieżąca konfiguracja. Kontrola przed wywołaniem, w istniejącej bramce oznaczonych prób HTTP (CG-02), oraz w aplikacyjnym i sieciowym interceptorze OkHttp. Dla strzeżonego klienta wyłączone automatyczne przekierowania i retryOnConnectionFailure. Porównanie protokołu, hosta, portu i granicy bazowej ścieżki.
- ProviderStore.create w aplikacji włącza politykę. Konstruktor fixture bez polityki zachowuje dotychczasowe zachowanie; zachowano trailing lambda modelFactory.
- Ścieżki modelFor/meteredWith (główny, lekki, wizyjny, proaktywny, członkowie puli) oraz modelForRoleConfig (fallback). Niezatwierdzony fallback nie przechodzi samego dopuszczenia. Zatwierdzony model może wykonywać wywołania w tych rolach, także w tle; dialog informuje o tym.
- Cofnięcie zgody konkretnego modelu lub całego dostawcy. Zmiana klucza unieważnia przed modyfikacją, nawet jeśli zapis się nie powiedzie. Usunięcie dostawcy i import kopii przez BackupScreen usuwają odpowiednie zgody. Restart zawsze zaczyna od braku zgód.
- UI: Ustawienia > Modele > Dostawca > ARGUS: zgody na zapytania modeli. Najpierw konfiguracja modelu, potem jego świadoma autoryzacja. PL i domyślne angielskie zasoby mają identyczne 11 kluczy. Dialog nie obiecuje darmowego planu i podaje zakres. Nie użyto prywatnych danych.
- PROBE ma jawny marker ClientSetup.connectionProbe pochodzący z rzeczywistego miejsca wywołania, a nie z ID konfiguracji. Istniejący test połączenia pozostawiono jako osobną, jeszcze nieobjętą ochroną ścieżkę.

## Dowody wykonania
W lokalnym kontenerze OpenJDK 21, kotlinc JVM, skompilowano razem:
- core/src/main/kotlin/com/wangzan101/mika/core/model/usage/ModelCostConsent.kt (Git blob 1a94c5c72ff16c556fac98c2dcd3d3dab054c6d8)
- tools/ace-mika/CostConsentCheck.kt (Git blob 288ddd33854e1b91f9eb1cabe3b3637cc40fa515)

Wynik rzeczywistego uruchomienia java -jar: cztery grupy PASS — domyślna odmowa i jawna zgoda; dziewięć zmian zakresu; kontrola URL i odrzucanie niebezpiecznej bazy; restart/cofnięcie zgody. Hash obu plików opublikowanych na GitHubie ponownie odczytano i porównano z lokalnymi blobami. Brak połączeń z usługami AI.

Dodano ModelCostConsentIntegrationTest z dwoma testami rzeczywistego adaptera wobec lokalnego MockWebServer: brak zapytań przed zgodą, po cofnięciu, po zmianie klucza i restarcie; stara instancja nie dziedziczy zgody nowego klucza; przekierowanie do innego serwera nie dochodzi do skutku. Te testy NIE zostały uruchomione. Brak Android SDK/Gradle. Sprawdzono statycznie połączenia modułów, sygnatury oraz klucze zasobów, nie pełną kompilację.

## Otwarte granice i decyzje
- CG-03 nie obejmuje prób połączenia/konfiguracji, katalogów, OAuth, STT/TTS poza konwersacją, realtime, generacji obrazu/wideo, wyszukiwania, Jev, zewnętrznych MCP oraz dowolnych pluginów/skryptów i ruchu przeglądarki. Użytkownik może ponosić koszty w tych ścieżkach. Nie używać nazwy ZERO EXTRA COST jako deklaracji gotowego produktu.
- Zgoda konwersacyjna dotyczy wszystkich ról wybranego modelu, nie osobnej zgody na każde zadanie. Użytkownik musi zatwierdzić taryfę samodzielnie. Brak sprawdzenia rachunków, rezerwacji budżetu i limitu kosztowego między współbieżnymi sesjami. Lokalny budżet tokenów nie jest gwarancją kwoty.
- Ścisła odmowa po każdej zmianie zapisanych poświadczeń obejmuje obecnie także OAuth refresh. Może wymagać ponownej zgody; do rozwiązania wiarygodna identyfikacja tej samej sesji/konta, bez poluzowania ochrony przy relogowaniu. Zgody nie są trwałe po restarcie. To świadomy konserwatywny wybór do odbioru na S23, nie finalny UX.
- UI wymaga rzeczywistej kontroli człowieka: odrębna ochrona ekranu autoryzacji przed samodzielną akcją agenta oraz test, że agent nie może nadać sobie zgody przez accessibility, pozostają otwarte. Brak izolacji dowolnego kodu wtyczki. To ogranicza poziom gwarancji.
- W toku trwającego wywołania cofnięcie zgody nie anuluje już wysłanego żądania ani naliczonego kosztu. Kolejne oznaczone próby i wymiany transportowe sprawdzają zgodę. Sprawdzenie przed wysłaniem nie zapewnia atomowości z operacjami dostawcy.
- Błąd wykorzystuje istniejący ModelError.BadResponse z komunikatem ARGUS; do poprawy osobny kod odmowy i polskie komunikaty na wszystkich ekranach. Ścisłe dopasowanie URL i wyłączenie redirect mogą blokować legalne bramy, które wymagają przekierowań. Do walidacji na kontrolowanych endpointach.
- Przed instalacją na S23: uruchomić nowy test integracyjny, cały ProviderStoreTest, ProactiveRetryBudgetTest, pełne testy core/app, lint, testy UI/zasobów i debug APK. Sprawdzić realny onboarding i zachowanie wszystkich dozwolonych adapterów bez rzeczywistych płatnych wywołań. HOLD dla produkcji.

## Następny pakiet CG-04
Mapowanie i wspólna bramka pozostałych adapterów z zachowaniem jawnego zakresu i świadomych zgód, wraz z osobną ochroną ruchu wykonywanego przez agenta/wtyczki. Osobno polityka rezerwacji kosztów, odwołanie zgody i mechanizm potwierdzania przez człowieka. Nie przenosić tej gałęzi na main bez testów.
