# ACE-MIKA-003 · Ustalenia

Odtworzenia dotyczą kodu wejściowego `ea8f9e28a230daad7b1de5727162d4624f7ac469`, chyba że podano inny commit. `REPRODUCED` oznacza odtworzenie w teście lub przebiegu bazowym. `VERIFIED_STATIC` oznacza potwierdzony przepływ w kodzie. `PARTIAL` oznacza potwierdzony fragment hipotezy albo fragment odbioru.

## Bezpieczeństwo i prywatność

| ID | Status · priorytet | Lokalizator, dowód i decyzja |
| --- | --- | --- |
| A01 | VERIFIED_STATIC · P0 | `IrreversibleDetector.matchName` i `ConfirmationGate.amountShown` w rdzeniu. Słownik oraz parser bazowy odrzucały polskie etykiety, a porównanie ignorowało jednostkę. W `bc0c3adf` dodano etykiety, waluty i dokładnego odbiorcę dla zgody na wysyłkę. `IrreversibleDetectorTest`, `ConfirmationGateTest`. Polityka pierwszoplanowej autonomii nadal wymaga osobnego odbioru. |
| A02 | VERIFIED_STATIC · P0 | `PluginScriptRunner.run` i `runStdin` dziedziczyły środowisko procesu i cały zestaw ustawień skryptowych. `e4ff7a48` ogranicza dziedziczenie i kończy bezpośredni proces przy anulowaniu. Narzędzia wtyczek nadal mogą otrzymać jawnie skonfigurowane zmienne. UID aplikacji nadal ma dostęp do jej plików i sieci. `PluginScriptRunnerTest`. |
| A03 | VERIFIED_STATIC · P1 | `PluginPromptHook.transform` przechowywał nieograniczony cache bez informacji o zmianie stanu wtyczki. `e4ff7a48` serializuje transformacje i odświeża wynik po zmianie aktywnych skryptów. Prompt pozostaje rozszerzalny i nie jest granicą uprawnień. `PluginPromptHookTest`. |
| A04 | VERIFIED_STATIC · P0 | `AndroidManifest.xml` i `ExternalScheduleReceiver.onReceive`. Włącznik i limit nie ustalały nadawcy. `0a91144f` używa uprawnienia systemowego już używanego przez usługę MCP i ogranicza akcję do pakietu. To samo źródło co E01. `ManifestProvidersTest` sprawdza deklarację, a faktyczne przyznanie uprawnienia na One UI wymaga odbioru. |
| A05 | VERIFIED_STATIC · P0 | `res/xml/network_security_config.xml`, `NetProxy.client`, `ProviderStore.http`. Globalne zezwolenie cleartext i user CA obejmuje więcej niż lokalne integracje. Rozdzielenie polityk dla HTTP klienta, WebView i serwera wymaga walidacji przekierowań i LAN. Zachowano działające konfiguracje, a wynik pozostaje otwarty. |
| A06 | VERIFIED_STATIC · P0 | `BackupEngine.export`, `BackupScreen`. Format migracji zapisuje odszyfrowane poświadczenia. `2038ff01` wymaga potwierdzenia przed wyborem miejsca zapisu. Brak wariantu uniwersalnie oczyszczającego dowolne dane oraz brak szyfrowania ZIP pozostają ograniczeniami. |
| A07 | PARTIAL · P1 | `docs/mcp.en.md`, `McpService`, `RemoteAccess`. Bearer i jawne HTTP są odrębnymi własnościami. Zmiana A04 dotyczy wejścia ADB, a nie serwera sieciowego. Rotacja i wszystkie tryby bind wymagają osobnego odbioru. |
| A08 | PARTIAL · P0 | `RunToolStage.assembleTools`, `ConfirmDecision.judge`, `UserUtterances`. Zewnętrzny tekst i pochodzenie uruchomienia to różne osie zaufania. `2eec9894` zachowuje blokadę nieodwracalnych działań spoza pierwszoplanowej sesji nawet przy włączonej autonomii. `UnavailableApprovalTest` przechodzi przez wykonawcę akcji. Pełny przebieg z niezaufanym tekstem ze wszystkich narzędzi pozostaje otwarty. |
| A09 | REJECTED · P2 | `HtmlExportBackend`, `HtmlText`, `HtmlExportBackendTest`. Obserwacja bazowa wskazuje escapowanie, ograniczenie URL i CSP. Brak dowodu usterki do naprawy. |

## Koszty i dostawcy

| ID | Status · priorytet | Lokalizator, dowód i decyzja |
| --- | --- | --- |
| B01 | VERIFIED_STATIC · P0 | `ModelCaller` i `Failover` mogą wybierać następnego dostawcę. `ProviderModelFactory.modelForRoleConfig` ma dzienny budżet lokalny, który nie identyfikuje taryfy wybranego dostawcy. Bramka kosztowa przed wysłaniem pozostaje do wdrożenia. |
| B02 | VERIFIED_STATIC · P0 | `ProviderServices.googleGroundingSearch`, `ttsModel`, `imageModel`, `videoModel` korzystają z odrębnych adapterów i klienta HTTP. Obsługa pojedynczego klucza obrazu poprawiona w B05. |
| B03 | PARTIAL · P0 | `DecisionSettings`, `Transcriber`, `VendorHttp.openSocket`, `RunToolStage`, `ProviderStore.probe`, `PersonalAgent` i `ModelCaller` pokazują różne punkty wejścia, w tym WebSocket i wywołania po zadaniu. Brak pełnego kontraktu dopuszczenia per dostawca, konto, model, rola i próba. MCP i kod wtyczek wymagają odrębnej granicy sieci. |
| B04 | VERIFIED_STATIC · P1 | `UsageLedger` i `MeteredModel`. Zapis licznika i raport użycia są późniejsze od wysłania. Limit tokenów ani rejestr cen nie potwierdzają faktury lub zerowej opłaty. |
| B05 | VERIFIED_STATIC · P1 | `ProviderServices.imageModel` przekazywał ciąg całej puli. `c1a8d649` wybiera aktywny klucz jak pozostałe ścieżki. `ImageModelSettingsTest` sprawdza nagłówek przechwycony przez lokalny serwer. |
| B06 | VERIFIED_STATIC · P1 | `ProviderModelFactory.modelForRoleConfig` nie nakładał `deepSeekDirect` jak podstawowy `meteredWith`. `c1a8d649` współdzieli regułę rzeczywistego endpointu. Test odróżnia endpoint oficjalny od bramki pośredniej z tą samą nazwą modelu. |
| B07 | UNVERIFIED · P0 | `ProviderAccounts`, modele katalogowe, lokalny HTTP. Dostępność logowania i rozliczenia zależą od konta i dostawcy. Brak testów prawdziwych kont w zakresie misji. |

## Pamięć i użyteczność

| ID | Status · priorytet | Lokalizator, dowód i decyzja |
| --- | --- | --- |
| C01 | VERIFIED_STATIC · P1 | `PersonalRuntime.remember` blokował polski zapis przez osobny regex. `0b9dd363` używa istniejących reguł w `PersonalAgent.execute`. Atrapowe wywołanie narzędzia w `PersonalAgentTest` sprawdza zapis i odmowy. |
| C02 | VERIFIED_STATIC · P1 | `MemoryIndex.Tokenize.terms`, ASCII dzieliło polskie słowa. `0b9dd363` normalizuje NFC i rozdziela segmentację Han. `MemoryIndexTest` sprawdza znaki składane i Han. |
| C03 | PARTIAL · P1 | `MemoryExtractor.apply`, `MemoryNote.text`. `0b9dd363` weryfikuje pełną wypowiedź oraz pochodzenie cytatu i używa `MemoryRequests` przy usunięciu. Tekst kart pamięci pozostaje zaległością lokalizacyjną. |
| C04 | VERIFIED_STATIC · P1 | `MemoryRequests.pl` obsługiwał negację „proszę nie usuwaj”. „Nie zapomnij usunąć” miało inną intencję niż samo „nie zapomnij”. Test `MemoryExtractorTest` przechodzi przez rzeczywisty zapis i usunięcie w magazynie testowym. |
| C05 | PARTIAL · P2 | `PersonalAgent` składa prompt, `PersonalRuntime.userInstructions` dodaje polską dyrektywę. Polskiej odpowiedzi i poprawnego narzędzia nie można wywnioskować z samego promptu. Użyto atrap i zachowano protokoły. |
| C06 | INTENTIONAL · P2 | `ModelOptions`, `CallModeScreen`. Przecinek dziesiętny w wyświetlaniu jest poprawny, bez potwierdzenia wycieku do parsera lub protokołu. |
| C07 | INTENTIONAL · P2 | `VoiceInput`, `SystemTtsModel`. Zachowano wybór ręczny oraz preferencję lokalnego polskiego głosu. Nie potwierdzono płci ani odsłuchu w One UI. |

## Niezawodność, pakiet i odbiór

| ID | Status · priorytet | Lokalizator, dowód i decyzja |
| --- | --- | --- |
| D01 | PARTIAL · P1 | `TaskService.onDestroy`, `TaskLaunchOps`, `workflowInterrupted`. Istnieje odrębne rozliczenie przerwania. Brak deterministycznego odtworzenia wyścigu przy przejęciu procesu. |
| D02 | VERIFIED_STATIC · P0 | `BackupEngine.import` wcześniej usuwał plik przed podmianą i nie cofał wcześniejszych zmian. `2038ff01` zachowuje oryginały, wymienia atomowo pojedynczy plik i cofa zastosowane zmiany po wyjątku. `BackupEngineTest` wstrzykuje błąd drugiej podmiany. Brak odtwarzania całej transakcji po śmierci procesu. |
| D03 | INTENTIONAL · P0 | Ścieżka timeoutu w `ScreenAccessibility` zapobiega ponownemu wstrzyknięciu. Brak sprawdzenia wszystkich dalszych decyzji przy nieznanym wyniku. Zmiany zwracanej wartości bez dowodu nie wprowadzono. |
| D04 | VERIFIED_STATIC · P1 | `Triggers.MemoryTriggerStore.mark`, `TriggerRuntime.recoverActive`. Stan Unknown mógł wrócić do dyspozycji pod tym samym kluczem. `71c50d01` blokuje ponowne otwarcie i przyjmuje spóźniony wynik końcowy. `TriggerEngineTest`. |
| D05 | PARTIAL · P0 | `RunRecovery`, `Outbox`, `FileTriggerStore`. Idempotencja w rejestrach nie gwarantuje potwierdzenia zewnętrznego skutku. D04 adresuje tylko jedną maszynę stanów. |
| D06 | BLOCKED · P0 | Bez fizycznego S23, One UI, ARM64 i dwóch sparowanych pakietów brak odbioru Doze, LMK, ADB i pracy przy zmianie sieci. |
| E01 | VERIFIED_STATIC · P0 | `AndroidManifest.xml` i `ExternalSchedule.action`. Łącznie z A04 akcja wynika z `applicationId`, a odbiornik porównuje akcję z `context.packageName`. |
| E02 | INTENTIONAL · P2 | `NoticeFilter.isSelf`. Rodzina Miki jest celowo pomijana, by unikać sprzężeń. `71c50d01` odróżnia pełny segment pakietu od podobnego prefiksu. `NoticeFilterTest`. |
| E03 | VERIFIED_STATIC · P1 | `mika_cli.py` miał domyślną instalację upstream. `58ec2e55` wybiera jedyną rozpoznaną instalację lub żąda jawnego `--package`. Test rozróżnia ARGUS, upstream i przypadek dwóch instalacji. |
| E04 | UNVERIFIED · P2 | `CommsData`. Stały prefiks sam nie dowodzi kolizji między pakietami. Operacji SMS ani prawdziwego konta nie używano. |
| E05 | INTENTIONAL · P2 | `UPSTREAM_SYNC.md`, konfiguracja MCP. `8765` może już być zajęty. Port jest konfigurowalny w każdej instalacji. |
| E06 | VERIFIED_STATIC · P2 | `AboutScreen.upstreamOnly`, `UpdateChecker`. Informacja o upstream kieruje na stronę wydania. Brak zmiany kanału aktualizacji. |
| E07 | PARTIAL · P0 | `app/build.gradle.kts` utrzymuje applicationId, namespace i wersję. `ManifestProvidersTest` sprawdza granice deklaracji, a pełna zgodność dwóch urządzeń i kont pozostaje otwarta. |
| F01 | INTENTIONAL · P2 | `TEST_REPORT.md` dotyczy poprzedniej wersji. Wyniki tej misji są w TESTS. |
| F02 | INTENTIONAL · P0 | Odbiór dotyczy wariantu `.dev` z konfiguracją debug. Dostęp do klucza release i publikacja produkcyjna są poza zakresem. |
| F03 | PARTIAL · P0 | Zestaw ścieżek i pozostałe luki pod T01–T12 w TESTS. |
| F04 | INTENTIONAL · P2 | EVIDENCE zachowano jako materiał wejściowy. Przypisania i scenariusze są odtwarzane lokalnie, bez odczytu drugiej gałęzi. |
| ACE-01 | REPRODUCED · P1 | `ReadmeSections.README` dotąd wskazywał polski README. Trzy porażki `:core:repoTest` na bazie. `e2f68adf` przenosi źródło upstream do `README.en.md`, aktualizuje generator i wejścia testów. |
| ACE-02 | VERIFIED_STATIC · P0 | `BackupScreen` wczytywał cały ZIP, a `BackupEngine.readBackup` sprawdzał rozmiar po rozpakowaniu wpisu. `2038ff01` czyta strumieniowo i sprawdza rozmiar po każdym bloku. Osobny test używa małego limitu syntetycznego. |
| ACE-03 | VERIFIED_STATIC · P0 | `ConfirmDecision.judge` omijał klasyfikację zgody przy autonomii bez sprawdzenia pochodzenia. `2eec9894` stosuje warunek pierwszoplanowej sesji i dodaje importowany tryb autonomii do syntetycznej próby regresji z nieaktywną zgodą. |

## Lokalizatory w dwóch wersjach

| ID | Plik | Wejście misji | Kod po zmianach |
| --- | --- | --- | --- |
| A01 | `IrreversibleDetector.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/core/src/main/kotlin/com/wangzan101/mika/core/safety/gate/IrreversibleDetector.kt#L327) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/core/src/main/kotlin/com/wangzan101/mika/core/safety/gate/IrreversibleDetector.kt#L341) |
| A01 | `ConfirmationGate.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/core/src/main/kotlin/com/wangzan101/mika/core/safety/gate/ConfirmationGate.kt#L176) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/core/src/main/kotlin/com/wangzan101/mika/core/safety/gate/ConfirmationGate.kt#L183) |
| A02 | `PluginScriptRunner.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/app/src/main/java/com/wangzan101/mika/plugin/PluginScriptRunner.kt#L27) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/app/src/main/java/com/wangzan101/mika/plugin/PluginScriptRunner.kt#L30) |
| A03 | `PluginPromptHook.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/app/src/main/java/com/wangzan101/mika/plugin/PluginPromptHook.kt#L17) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/app/src/main/java/com/wangzan101/mika/plugin/PluginPromptHook.kt#L21) |
| A04/E01 | `AndroidManifest.xml` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/app/src/main/AndroidManifest.xml#L513) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/app/src/main/AndroidManifest.xml#L513) |
| A05 | `network_security_config.xml` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/app/src/main/res/xml/network_security_config.xml#L10) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/app/src/main/res/xml/network_security_config.xml#L10) |
| A06/D02 | `BackupEngine.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/app/src/main/java/com/wangzan101/mika/backup/BackupEngine.kt#L253) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/app/src/main/java/com/wangzan101/mika/backup/BackupEngine.kt#L323) |
| ACE-02 | `BackupEngine.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/app/src/main/java/com/wangzan101/mika/backup/BackupEngine.kt#L400) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/app/src/main/java/com/wangzan101/mika/backup/BackupEngine.kt#L436) |
| ACE-03 | `ConfirmDecision.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/core/src/main/kotlin/com/wangzan101/mika/core/action/ConfirmDecision.kt#L63) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/core/src/main/kotlin/com/wangzan101/mika/core/action/ConfirmDecision.kt#L63) |
| B01 | `ModelCaller.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/core/src/main/kotlin/com/wangzan101/mika/core/agent/ModelCaller.kt#L40) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/core/src/main/kotlin/com/wangzan101/mika/core/agent/ModelCaller.kt#L40) |
| B05 | `ProviderServices.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/app/src/main/java/com/wangzan101/mika/settings/ProviderServices.kt#L210) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/app/src/main/java/com/wangzan101/mika/settings/ProviderServices.kt#L209) |
| B06 | `ProviderModelFactory.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/app/src/main/java/com/wangzan101/mika/settings/ProviderModelFactory.kt#L151) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/app/src/main/java/com/wangzan101/mika/settings/ProviderModelFactory.kt#L151) |
| C01 | `PersonalAgent.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/core/src/main/kotlin/com/wangzan101/mika/core/personal/PersonalAgent.kt#L315) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/core/src/main/kotlin/com/wangzan101/mika/core/personal/PersonalAgent.kt#L317) |
| C02 | `MemoryIndex.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/core/src/main/kotlin/com/wangzan101/mika/core/learn/memory/MemoryIndex.kt#L10) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/core/src/main/kotlin/com/wangzan101/mika/core/learn/memory/MemoryIndex.kt#L11) |
| C03/C04 | `MemoryExtractor.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/core/src/main/kotlin/com/wangzan101/mika/core/learn/memory/MemoryExtractor.kt#L61) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/core/src/main/kotlin/com/wangzan101/mika/core/learn/memory/MemoryExtractor.kt#L62) |
| D04 | `Triggers.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/core/src/main/kotlin/com/wangzan101/mika/core/trigger/Triggers.kt#L198) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/core/src/main/kotlin/com/wangzan101/mika/core/trigger/Triggers.kt#L198) |
| E02 | `NoticeFilter.kt` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/core/src/main/kotlin/com/wangzan101/mika/core/proactive/NoticeFilter.kt#L38) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/core/src/main/kotlin/com/wangzan101/mika/core/proactive/NoticeFilter.kt#L38) |
| E03 | `mika_cli.py` | [Linia w bazie](https://github.com/Peskobar/Mika-ARGUS-PL/blob/ea8f9e28a230daad7b1de5727162d4624f7ac469/companions/mika/scripts/mika_cli.py#L29) | [Linia w wyniku](https://github.com/Peskobar/Mika-ARGUS-PL/blob/05f62d09f034f71a6dd26f862cdaba2c3e47a5a3/companions/mika/scripts/mika_cli.py#L284) |
