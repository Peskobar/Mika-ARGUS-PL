# ACE-MIKA-003 — wynik CG-04

**Status PARTIAL.** Rozmowa, test zapisanego modelu i testowana generacja obrazu wymagają odrębnych zgód. Zakres faktycznej weryfikacji opisano poniżej. Uprawnienia zdalnych usług mowy i decyzji oraz trwały pomiar wydatków pozostają w CG-05.

## Przejęcie zmian

Gałąź `codex/argus-next` przesunęła się przez fast-forward z `1fcfca5ed6cab6e5763a2c9cceb59d170faa2682` do `fbc156631c6aeff550de45f8eba5354527eed384`. Przegląd porównał kod i testy z tego zakresu. Obejmuje on 39 commitów wykonawczych CG-01/02/03 i jeden commit specyfikacji. Zmiany CG-04 są na tej samej gałęzi. [Historia przejęcia](https://github.com/Peskobar/Mika-ARGUS-PL/compare/1fcfca5ed6cab6e5763a2c9cceb59d170faa2682...fbc156631c6aeff550de45f8eba5354527eed384)

## Commity CG-04

- `dd6c87f3` zawiera bramki transportu, zgodę potwierdzaną w Androidzie, blokadę po imporcie i tryb ograniczeń narzędzi.
- `344338cb` dodaje test Androida dla urządzenia bez skonfigurowanej blokady.
- `ef064901` sprawdza zapasowy model i adapter obrazu na lokalnych serwerach.
- `3f7c7a1d` utrzymuje zgodność fabryki Jev z wywołaniami w testach.

## Co ustaliła integracja

- **CG-01.** Przejęty dziennik zachowuje oryginalne pliki przed publikacją katalogu `active`. Start aplikacji odzyskuje taki dziennik przed otwarciem magazynów. Do CG-04 dodano blokadę uzyskiwania zgód w procesie po rozpoczęciu przywracania. Po błędzie importu też trzeba ponownie uruchomić aplikację, aby wrócić do udzielania zgód. Blokada importu serializuje operacje kopii. Niezależni zapisujący nadal mogą działać w trakcie importu. Uszkodzona struktura dziennika może zablokować start.
- **CG-02.** Zachowano kontrolę przed próbami inferencji oznaczonymi w `HttpSupport`. OkHttp potrafi samoczynnie wysłać drugie żądanie po odpowiedzi HTTP 503 z `Retry-After: 0`. Chroniony klient przekazuje taki błąd do adaptera bez wewnętrznej retransmisji. Ewentualna kolejna próba adaptera przechodzi przez istniejący licznik. Limity opierają się na próbach i raportowanych tokenach.
- **CG-03.** Zastąpiono zgodę udzielaną samym dotknięciem przez potwierdzenie blokadą urządzenia Android. Wywołanie bez konfiguracji lub zgody kończy się typem `CostConsentRequired`. Przy ponownym testowaniu kodu wykryto wywołanie prywatnego pomocnika z obcej klasy testowej. Test korzysta teraz z publicznych operacji magazynu.
- **OAuth.** Wynik odświeżenia jest zapisywany tylko dla nadal aktywnego wcześniejszego stanu. ChatGPT zachowuje zgodę przy rotacji w tym samym łańcuchu, gdy pozostają ten sam podmiot, klient, token tożsamości i zakresy. Zmieniony token tożsamości lub zakres powoduje ponowne wymaganie zgody. xAI cofa stare zgody przy rotacji, ponieważ identyfikator odczytywany do wyświetlania nie jest zweryfikowanym dowodem tożsamości. Klient OAuth wyłącza automatyczne przekierowania. Katalog modeli ma osobny przepływ.
- **Poświadczenia i ustawienia.** Zgoda obejmuje jeden klucz albo sesję OAuth. Zestaw wielu kluczy może automatycznie zmieniać konto i pozostaje zablokowany w chronionych ścieżkach. Zmiana klucza, informacji o protokole lub katalogu i ustawienia warstwy usług odwołuje odpowiednią zgodę. Cofnięcie zgody blokuje kolejne wysyłki. Dostawca może rozliczyć żądanie, które już otrzymał.

## Ścieżki kosztów

| Ścieżka | Fabryka, adapter i transport | Granica i weryfikacja |
| --- | --- | --- |
| Rozmowa, obraz wejściowy, lekki model, grupy i fallback | `ProviderModelFactory` → OpenAI, Responses, Anthropic, Gemini → OkHttp | Zakres dostawcy, jednego poświadczenia, modelu, protokołu, adresu, tier. Testy lokalne zgody, cofnięcia, zmiany klucza, modelu zapasowego i przekierowania — PASS. |
| Aktywność proaktywna, harmonogram, prace po wyniku | `proactiveTargeted`, modele z magazynu i `RunTeardown` → odpowiedni model → OkHttp | Zgoda modelu i odziedziczone limity tokenów. Zakres rozmowy nadal obejmuje różne zastosowania tego samego modelu. Pełne rozliczenie na cel zadania — PARTIAL. |
| Test modelu | `ProviderStore.probe` → adapter rozmowy → OkHttp | Osobna zgoda dla zapisanego modelu i klucza. Test lokalny odróżnia rozmowę, obcy klucz i prawidłowe wywołanie. Pierwszą konfigurację można zapisać bez płatnej próby. Testy lokalne — PASS. |
| Logowanie, odświeżanie i katalogi | OAuth i `ModelCatalog` → oddzielne klienty HTTP | Przepływy tożsamości i metadanych. Testy syntetyczne trwałości zgody i konfliktu z wylogowaniem. Dostępność rzeczywistych dostawców wymaga kont użytkownika. |
| Google Search grounding | `resolveGrounding` → `GoogleGroundingSearch` → wspólny chroniony klient | Osobna zgoda dla konfiguracji Gemini. Przegląd ścieżki i test wspólnego transportu. Pełny test E2E tej funkcji — PARTIAL. |
| Czytanie zdalne w starszych ustawieniach | `ttsModel` → OpenAI Speech / Gemini TTS → wspólny klient | Osobny zakres protokołu i limitu tekstu. Test wspólnego transportu. Zdalne adaptery nowego katalogu mają blokadę wejścia do czasu powiązania ich kont. |
| STT, realtime i próby głosu | `VoiceAdapterRegistry`, `VoiceInput`, plikowy `AndroidTranscribePort`, próba Live ASR → HTTP / WebSocket | Ścieżki zdalne zinwentaryzowane w tych punktach mają blokadę wejścia. Osobne odblokowywanie kont, migracje z dostawcami głosu i powroty po błędzie — PARTIAL. Android System i paczki on-device pozostają dostępne. Dostęp do sieci w procesie systemowego silnika zależy od wybranej usługi Androida. |
| Obraz | `imageModel` → OpenAI Images / Gemini Image → wspólny klient | Zgoda ma osobną funkcję i parametry możliwości adaptera. Obcy adres pobrania obrazu jest odrzucany przez chroniony klient. Odbiór odpowiedzi z CDN — PARTIAL. |
| Wideo | `videoModel` → backend Ark → kontrolowany klient dla tworzenia i odpytywania | Osobna zgoda na model, protokół i preferencje zadania. Pobranie gotowego pliku korzysta z osobnego transportu i pozostaje poza zgodą. Test na prawdziwym backendzie pominięty. PARTIAL. |
| Jev i model decyzyjny | `DecisionSettings` → SystemOne / Google Decision → HTTP | W produkcji model decyzyjny jest wyłączony, a próba blokowana. Zapis konfiguracji pozostaje dostępny. Powrót przez niezależny zakres — PARTIAL. |
| MCP, wtyczki i skrypty | `RunToolStage` → połączenia MCP, hooki wtyczek, terminal, root | Ustawienia → Podczas pracy → Ogranicz zewnętrzne narzędzia zadań odcina je w nowych zadaniach. Ręczne strony obsługi MCP i wtyczek, ruch innych aplikacji i aktywne wcześniej procesy są poza zakresem. PARTIAL. |
| Przeglądarka i inne wyszukiwarki | `RunPrepStages` / `RunToolStage` → WebView, CDP, zewnętrzny WebSearch | Tryb ograniczeń wyłącza te narzędzia w nowych zadaniach. Pozostałe źródła ruchu w telefonie nadal mają własne granice. PARTIAL. |

## APK testowe

- Kod kompilacji `3f7c7a1df70d95413653ed2bbd87c5156d4b8607`. Wersja aplikacji 1.0, `versionCode` 100.
- Plik `MIKA-ARGUS-CG04-dev.apk`, 170 813 851 bajtów. Suma SHA-256 `8e033b46d3c6d5d04c98fbb2545bba579c8695d02b3574e027ab1acfca737053`.
- Identyfikator `com.wangzan101.mika.argus.pl.dev`. Min SDK 29, target SDK 35. APK zawiera między innymi `arm64-v8a` i `x86_64`.
- `apksigner` potwierdził podpis debugowy Androida ze schematem v2. APK udostępniono w katalogu pobierania workspace. Kod i dokumentację misji zapisano na gałęzi `codex/argus-next`.

Kompilację wykonano na JDK 17 i Android SDK 36. AGP 8.7.3 zgłosił ostrzeżenie o swojej macierzy wsparcia dla SDK 36. Z przystosowanej gałęzi można odtworzyć wariant testowy poleceniami:

```bash
./gradlew -PdevInstall :app:assembleDebug :app:assembleDebugAndroidTest
./gradlew -PdevInstall :app:testDebugUnitTest :core:test
```

## Zgoda na urządzeniu

Kod otwiera okno systemowego uwierzytelnienia wyłącznie z ekranu dostawcy. Wynik może zatwierdzić dokładnie wnioskowany zakres, jeśli w tym czasie pozostawał aktualny. Ekran dostawcy korzysta z istniejącej ochrony węzłów własnej aplikacji przed sterowaniem Miki. `selfConfig` nie udostępnia nadawania zgody, a `selfOperate` może otworzyć ekran. Test urządzenia bez PIN został skompilowany w APK instrumentacji. Wykonanie tego testu było zablokowane przez rozruch emulatora. Osobny test Androida obejmie pełny przepływ z podłączoną usługą dostępności. Status tej granicy jest PARTIAL.

## Weryfikacja

| Próba | Wynik |
| --- | --- |
| Kompilacja Androida offline | `:app:assembleDebug` i `:app:assembleDebugAndroidTest` zakończone. Oddzielny testowy pakiet ma identyfikator `com.wangzan101.mika.argus.pl.dev.test`. |
| JVM aplikacji | `:app:testDebugUnitTest` — 4301 zaliczonych, 0 błędów. W tym 7 testów zgody z serwerami lokalnymi i 16 testów kopii. |
| JVM biblioteki i testy repozytorium | `:core:test` — 4593 zaliczone, 1 pominięty test nagrania. `:core:repoTest` — 51 zaliczonych, 1 pominięty test nagrania. `:core:cliContractTest` — 1 zaliczony. Razem z aplikacją 8945 zaliczonych testów regresji JVM, 2 pominięte i 0 błędów. |
| Samodzielne Kotlin/JVM | Zaliczono przerwanie procesu z kodem 77, dwa odzyskania, błąd zapisu, wadliwy dziennik, ścieżkę spoza katalogów danych, ponowienie odzyskiwania oraz 25 współbieżnych rund weryfikacji limitów. Zaliczono też testy zakresu, adresów i cofnięcia zgody. |
| CLI i narzędzia | 107 testów CLI Pythona, 13 testów i18n, 7 testów eksportu logów i 23 testy paczek głosu zaliczone. |
| Tłumaczenia | 4489 zasobów w 14 językach w kontroli ogólnej. Osobno potwierdzono 22 pary kluczy ARGUS w wersji domyślnej i polskiej oraz zgodność pozycyjnych parametrów formatowania. |
| Uruchomienie Android 14 | BLOCKED — Android 14 x86_64 w trybie TCG nie ukończył rozruchu. Pierwszą próbę przerwano po dojściu do limitu pamięci przy równoległej pracy Gradle. W próbach sekwencyjnych usługa `vold` nie odczytała klucza metadanych i urządzenie wracało do bootloadera. Fabryczne odtworzenie obrazu wymagało 7372,8 MB przestrzeni, dostępne było około 4100 MB. ADB pozostawało `offline`, więc pakietów nie zainstalowano na emulatorze i testu instrumentacji nie uruchomiono. |
| Fizyczny Galaxy S23 | BLOCKED — brak dostępu do urządzenia. |

Testy modeli korzystały z syntetycznych poświadczeń i lokalnych serwerów. Podczas weryfikacji wykonano zero płatnych wywołań.

## Następne zadanie

Ogólna gwarancja ZERO EXTRA COST pozostaje otwarta. Rezerwacja finansowa wymaga niezależnego pomiaru wydatków, trwałego dziennika i obsługi niepełnego wyniku dostawcy. [CG-05](CG-05-TASK.md)
