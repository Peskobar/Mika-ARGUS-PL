# ACE-MIKA-003 — Wspólny materiał dowodowy (nie lista nakazanych poprawek)

Baza kodu audytowanego: d191fd6ede270e12097ff08adbf1083b08d32559.
Baza obu gałęzi wykonawczych: b6a3db4f063024d51da96a9ba58d4cf0ac14eb87.
Upstream: f7056491cd4aab979fd0e3837710d3d11613b444 (v0.1.52).
Lokalizatory poniżej odnoszą się do badanego commitu; przed zmianą sprawdź obecny kod i rzeczywiste numery linii. Nie utożsamiaj obserwacji z potwierdzonym skutkiem na urządzeniu.

## A — Bezpieczeństwo i prywatność
A01 | core/.../safety/gate/IrreversibleDetector.kt:100–135; ConfirmationGate.kt:231–235. Słowniki i wzorce walut nie obejmują odpowiednio polskich przycisków i PLN/EUR. Istnieją też sygnały resource-id, inne heurystyki i potwierdzenia. Nie dowiedziono ominięcia wszystkich bramek. Zbadaj klasyfikację, kontrolę kwoty i waluty, zmianę odbiorcy, niejednoznaczność i rzeczywiste granice autoryzacji.
A02 | app/.../plugin/PluginScriptRunner.kt:15–55. ProcessBuilder uruchamia systemową powłokę, przekazuje envProvider. Zbadaj deklarowane zaufanie do wtyczki, dostęp do danych i sieci, dziedziczenie sekretów, anulowanie, limity i izolację; nie uznawaj PRoot za granicę bezpieczeństwa jądra.
A03 | app/.../plugin/PluginPromptHook.kt:10–33. promptTransform może zastąpić prompt; mutableMap cache. Oceń zakres współdzielenia instancji, unieważnienie cache, ochronę niezmienników bezpieczeństwa i kompatybilność API wtyczek. Sam prompt nie jest egzekwowalnym uprawnieniem.
A04 | AndroidManifest.xml:512–518; app/.../task/ExternalSchedule.kt:23–103. Exported receiver bez permission, przełącznik i limit 5/min; brak widocznej weryfikacji nadawcy. Zbadaj faktyczny dostęp po włączeniu, źródło/autoryzację zadań, zachowanie po restarcie i migrację Termux.
A05 | app/src/main/res/xml/network_security_config.xml. Globalny cleartext i zaufanie do user CA. Rozróżnij klientów HTTP od nasłuchującego MCP; zachowaj uzasadnione lokalne integracje, nie zakładaj że XML obsługuje CIDR. Sprawdź endpoint, redirect, TLS, certyfikaty i konsekwencje dla LAN/VPN.
A06 | app/.../backup/BackupEngine.kt:25–31,176–191. ZIP migracyjny może zawierać odszyfrowane poświadczenia. Sprawdź bezpieczny eksport/import, świadomą zgodę, wariant bez sekretów, kompatybilność starych kopii.
A07 | docs/mcp.en.md, RemoteAccess/RemoteHost, ADB/Shizuku, remote unlock, PRoot. Dokumentacja wskazuje plaintext HTTP i token Bearer; sprawdź rzeczywiste granice, domyślne wyłączenia, rotację, zakres uprawnień, relay i ochronę danych. Nie osłabiaj istniejących zabezpieczeń.
A08 | Zewnętrzne treści (web, dokumenty, MCP, powiadomienia, wyniki zadań, skills) -> model -> akcje, pamięć, delegowanie. Hipoteza: utrata informacji o pochodzeniu/zaufaniu. Sprawdź istniejące Untrusted, ConfirmationGate, taint, reguły pamięci i rzeczywistą ścieżkę autoryzacji. Testy wyłącznie syntetyczne.
A09 | Eksport HTML: HtmlExportBackend.kt:47–69, HtmlText.kt, HtmlExportBackendTest.kt. Istnieje escapowanie, sanitizacja URL i CSP; brak dowodu XSS. Nie zmieniaj bez konkretnej reprodukcji.

## B — Koszty i dostawcy
B01 | core/.../agent/ModelCaller.kt:145–179; Failover.kt:18–35. Eskalacja light->main, przełączanie dostawców po błędach/limitach. Funkcjonalne mechanizmy awaryjne, nie automatyczny dowód opłaty. Sprawdź skuteczną politykę na każdym rzeczywistym wywołaniu.
B02 | app/.../settings/ProviderServices.kt:175–235. Osobne ścieżki Google grounding, TTS, obrazów i wideo. Część nie używa meteringu rozmów, komentarze wskazują odrębne liczniki; prześledź callerów przed wnioskiem.
B03 | Do sprawdzenia: DecisionSettings, AndroidTranscribePort, VendorAdapters, RealtimeAdapters, RunLearning, ConversationTitler, PersonalAgent.compact, retry, fallback, pule modeli/kluczy, proaktywność, MCP, plugins, harmonogram, import, test połączenia, zadania już rozpoczęte. Mapa kompletna dopiero po prześledzeniu realnych połączeń.
B04 | core/.../model/usage/UsageLedger.kt:120–147. Opóźniony flush i celowe osobne rozliczenie Proactive. Zbadaj utratę liczników po awarii, wyścigi równoległych wywołań, brak usage przy przerwaniu i różnicę między limitem tokenów a faktyczną opłatą.
B05 | ProviderServices.kt:215. imageModel używa providerKey, inne ścieżki używają activeApiKey/parseKeys. Zweryfikuj zachowanie wielu kluczy na atrapach.
B06 | Hipoteza Hydrogen: brak deepSeekDirect w UsageSource fallback; zweryfikuj ścieżkę i wycenę, nie zakładaj aktualnych cen.
B07 | Dostęp subskrypcyjny ChatGPT, modele katalogowe, lokalne endpointy. Nie potwierdzono realnego logowania ani tego, że plan konsumencki pokrywa wszystkie wywołania. Nie obchodź limitów ani mechanizmów autoryzacji.

## C — Polski język, pamięć i komunikacja
C01 | app/.../personal/PersonalRuntime.kt:91–97. Warunek remember obejmuje chińskie/angielskie frazy, nie polskie. Zbadaj autentyczność cytatu i rzeczywistą intencję użytkownika.
C02 | core/.../learn/memory/MemoryIndex.kt:10–41. ASCII [A-Za-z0-9]+ rozcina polskie słowa. Unicode fix musi zachować osobne zasady segmentacji Han i inne języki.
C03 | MemoryExtractor.kt:27–39,103–105. FORGET, ONE_OFF nie obejmują typowych polskich fraz; MemoryNote po chińsku. Sprawdź wszystkie ścieżki add/update/forget, zgodę i cytaty.
C04 | core/.../general/MemoryRequests.kt:529–558. Potencjalne konflikty poleceń, negacji, pytań hipotetycznych. Przykład „nie zapomnij usunąć...” wymaga testu pełnej logiki. Audytor błędnie twierdził, że „proszę nie usuwaj” nie pasuje do negacji — regex obejmuje „nie usuwaj”. Nie zakładaj pozostałych wyników bez testów.
C05 | core/.../personal/PersonalAgent.kt:327–356, PersonalRuntime.kt:106–115. Szkielet promptu chiński, polska dyrektywa istnieje. Zbadaj skutki dla komunikatów i narzędzi, bez wymogu bezsensownego tłumaczenia identyfikatorów.
C06 | ModelOptions.kt:97, CallModeScreen.kt:135. Locale wpływa na liczby. Przecinek dziesiętny w UI jest prawidłowy; błąd dopiero jeśli trafia do protokołu, parsera lub niespójnego formatu technicznego.
C07 | VoiceInput.kt:84–87, SystemTtsModel.kt:71–74. Preferencja offline PL i niższy pitch to wymagania użytkownika, nie usterka. Utrzymaj wybór jawny i możliwość ustawienia głosu. Nie gwarantuj płci/jakości konkretnego TTS.

## D — Niezawodność, odzyskiwanie i dane
D01 | TaskService.kt:290–303, TaskLaunchOps.kt:278–289. scope.cancel i zapis workflows.complete mogą kolidować. Istnieje workflowInterrupted. Sprawdź rzeczywiste przejścia, kolejność i idempotencję; nie utrzymuj bez końca anulowanych korutyn.
D02 | BackupEngine.kt:305–320. Staging, kolejne delete/rename i usuwanie obsolete; catch czyści tmp, nie przywraca stanu. Uwzględnij crash/reboot, brak miejsca, stare-only i nowe-only, spójność live state. Sam rollback w catch nie chroni przed śmiercią procesu.
D03 | ScreenAccessibility.kt:154–168. Timeout callbacku zwraca true celowo, aby uniknąć ponownego wstrzyknięcia gestu innym kanałem; komentarz wskazuje kontrolę po akcji. Prześledź weryfikację wyniku; nie zamieniaj mechanicznie true na false. Nie powtarzaj nieodwracalnej operacji bez ustalenia stanu.
D04 | Triggers.kt:198–206,319–333. Unknown jest uwzględniane w pruneCompleted, ale nie identycznie w mark; możliwe osierocone Dispatched. Sprawdź legalne późne potwierdzenia i politykę recovery.
D05 | RunRecovery, FileRunStateStore, FileOutboxStore, PhoneSeats, TriggerRuntime. Hipotezy: przerwanie między wykonaniem a zapisem, kolejki, anulowanie, utrata modelu, timeout, restart. Nie twierdź, że operacja nie zaszła, jeśli wynik jest nieznany.
D06 | Galaxy S23/One UI: współbieżny Whisper, PRoot, helper, VirtualDisplay, Doze, zmiana sieci, restart. Brak fizycznego testu. Hipotezy, nie potwierdzone defekty.

## E — Izolacja edycji
E01 | ExternalSchedule.kt:23, manifest:516. Stała akcja com.wangzan101.mika.SCHEDULE może obejmować obie instalacje, jeśli spełniono warunki odbioru.
E02 | core/.../proactive/NoticeFilter.kt:29,38. startsWith("com.wangzan101.mika") obejmuje oryginał i ARGUS. Oceń prawidłową granicę self i kompatybilność.
E03 | companions/mika/scripts/mika_cli.py:29. Domyślny upstream package, istnieje --package. Ustal bezpieczną autodetekcję/wybór bez przypadkowego sterowania inną instalacją.
E04 | CommsData.kt:137. Stały prefiks akcji SMS; kolizja nieudowodniona, prześledź PendingIntent i odbiorniki.
E05 | Domyślny MCP port 8765. Potencjalna kolizja, port jest konfigurowalny.
E06 | MikaLinks/UpdateChecker: upstream release check. AboutScreen.kt:209–211,311–321 zawiera upstreamOnly, otwierający stronę wydania zamiast pobierania APK. Nie uznawaj automatycznej instalacji za potwierdzoną. Zweryfikuj także inne ścieżki aktualizacji.
E07 | applicationId com.wangzan101.mika.argus.pl; namespace com.wangzan101.mika. Zachowaj poprawne nazwy klas, dynamiczne authorities, helper handoff, Shizuku, certyfikaty, OAuth, CLI i istniejące dane. Nie zastępuj globalnie namespace.

## F — Odbiór i dowody
F01 | TEST_REPORT deklaruje 8921 testów JVM, 8919 pass i 2 skip, testy emulatora i ARM64 APK. To raport historyczny, nie wynik obecnej gałęzi. Nie uruchomiono pełnego odbioru fizycznego S23, realnego ARM64 sandbox, realnych sesji modelu i mowy.
F02 | Podpis: istniejący klucz musi pozostać bezpieczny i dostępny właścicielowi dla aktualizacji. Nie odczytuj/publikuj prywatnego klucza ani haseł. Nie zastępuj podpisu produkcyjnego. Testowe APK oznacz wyraźnie jako testowe.
F03 | Aktualny zakres testów regresji ARGUS, polskie bramki, pamięć, koszt, chaos, współistnienie pakietów, plugin i backup. Uruchom dostępne testy na kontrolowanych danych; brak środowiska raportuj.
F04 | Pierwsze audyty Gemini i Grok, późniejszy Hydrogen (16 zgłoszeń SONNET-001..016) oraz kontrola ChatGPT są materiałem wejściowym, nie dowodem skuteczności napraw. Sonnet nie uzyskał dostępu; nie przypisuj mu tych znalezisk.
