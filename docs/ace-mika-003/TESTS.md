# ACE-MIKA-003 · Weryfikacja

## Baza i środowisko

- Baza produktu `b6a3db4f063024d51da96a9ba58d4cf0ac14eb87`, wejście toru `ea8f9e28a230daad7b1de5727162d4624f7ac469`. Kod badanej rewizji podano w HANDOFF.
- JDK 17, Gradle Wrapper 8.11.1, AGP 8.7.3, compileSdk 36. Sieć testów ograniczona do atrap i usług lokalnych. Urządzenie fizyczne Galaxy S23 z Androidem 14 i One UI nie było dostępne.
- Uruchomienie `:core:test :app:testDebugUnitTest` na bazie zatrzymało się w `:core:repoTest`. Zbadano 52 testy repo, 48 przeszło, 3 nie przeszły i 1 pominięto. Niepowodzenia `ReadmeSectionsTest.readmeMatchesGenerated`, `ReadmeTranslationsTest.translationsAreUpToDate` i `translationsKeepStructure` mają wspólną przyczynę ACE-01.
- Przebieg bazowy z `-x :core:repoTest` ponownie użył lokalnego wyniku `:core:test` i wykonał testy aplikacji. 4 284 przeszły, a jeden test `BundledRuntimeTest` zatrzymał się na braku miejsca w katalogu tymczasowym. Przebieg końcowy używa osobnego katalogu tymczasowego z zapasem miejsca.
- Pierwszy przebieg celowany `:core:test` objął detektor, bramkę, pamięć i agenta osobistego oraz zależny `:core:repoTest`. Przeszedł. Następny przebieg rozpoczęto przed zamknięciem zmian przypisania pochodzenia uruchomienia. Zatrzymał się na niezgodnych wejściach w kompilacji aplikacji. Wynik poniżej odnosi się do przebiegu rozpoczętego po zamknięciu zmian.
- Przebieg równoległy po dodaniu wymogu pochodzenia wykazał jedną różnicę w `McpServerTest`. Wywołanie nadal się wykonało. Test oczekiwał braku rekordu audytowego, a od tej zmiany dozwolone wywołanie pozostawia wynik `allowed`. `05f62d09` weryfikuje oba zachowania. W tym samym przebiegu kompilator aplikacji przekroczył budżet pamięci, więc kompilację rozdzielono od weryfikacji testowej.

## Polecenia

```sh
export JAVA_HOME=/ścieżka/do/jdk17
export ANDROID_HOME=/ścieżka/do/android-sdk
export JAVA_TOOL_OPTIONS='-Djava.io.tmpdir=/ścieżka/do/tmp-z-miejscem'
./gradlew --offline --console=plain --no-parallel --max-workers=2 --continue -PdevInstall \
  :core:test :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:assembleDebug :app:lintDebug
python3 -m unittest discover -s companions/mika/tests -v
python3 tools/i18n/translations.py check
python3 -m unittest discover -s tools/i18n -v
```

Weryfikacja Python CLI zakończyła się **107/107**. Narzędzia tłumaczeń **13/13**, a kontrola zasobów potwierdziła 4 489 wspólnych wpisów w 14 językach. Statystyki końcowego Gradle i Androida znajdują się niżej.

## Artefakty debug i odzyskanie budowy

Kompilacja sekwencyjna z wykonaniem Kotlin w procesie Gradle przeszła dla aplikacji i APK instrumentacji. Po wygenerowaniu APK narzędzie nie zdołało zapisać metadanych IDE z powodu pełnego dysku. Przeniesienie katalogu wytworzonego APK i starych wyników pośrednich do pamięci współdzielonej umożliwiło dokończenie metadanych oraz pakietu testów.

```sh
./gradlew --offline --console=plain --no-parallel --max-workers=1 \
  -Pkotlin.compiler.execution.strategy=in-process \
  '-Dorg.gradle.jvmargs=-Xmx4300m -Dfile.encoding=UTF-8 -XX:ActiveProcessorCount=4' \
  -PdevInstall --continue :app:assembleDebug :app:assembleDebugAndroidTest \
  :app:testDebugUnitTest :core:test :app:lintDebug
```

| Artefakt lub kontrola | Wynik |
| --- | --- |
| APK aplikacji `.dev` | `4daa95597d2401fcb1ed6fafc7586730de8efad1981eb102a51bbf4835aea47a` |
| APK instrumentacji `.dev.test` | `6919186eb3c6a05148f9f208e85ae8421cab3468cedd44f237fcbf6158dd8a44` |
| Weryfikacja podpisów dla API 34 | Oba pakiety podpisane tym samym certyfikatem `Android Debug` o SHA-256 `6cce9761778118fef41926ce21936a26f426e0eaeefe6f7f1c4f1b7f4170ce5e` |
| ABI i zawartość aplikacji | `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`. Potwierdzono bibliotekę głosową ARM64 i dołączony rootfs. Test ZIP obu plików przeszedł. |
| Scalony manifest | `com.wangzan101.mika.argus.pl.dev`, versionCode 100, targetSdk 35, osobne authorities. `ExternalScheduleReceiver` ma `INTERACT_ACROSS_USERS_FULL` oraz akcję `com.wangzan101.mika.argus.pl.dev.SCHEDULE`. |
| JVM aplikacji | `:app:testDebugUnitTest` · 4 293 przeszły, 0 porażek, 0 pominięć. |
| JVM rdzenia | `:core:test` · 4 592 przeszły, 0 porażek, 1 pominięcie. |
| Spójność repozytorium | `:core:repoTest` · 51 przeszło, 0 porażek, 1 pominięcie. |

Łącznie **8 936 testów JVM przeszło**, a dwa pominięto celowo. Są to `RescoreRecordedRuns.rescore` i `RescoreEvalRun.rescore`, uruchamiane z osobnym materiałem. Pliki binarne pozostały w środowisku testowym.

Pełny `:app:lintDebug` zatrzymano na `lintAnalyzeDebug`, gdy analizator przez ponad sześć minut obciążał środowisko blisko limitu 8 GiB. Kompilacja, oba APK i wyniki JVM były wtedy gotowe. Zakończenie tego procesu zwolniło pamięć dla emulatora. Wynik pełnego lint ma status BLOCKED. Weryfikacja XML, scalonego manifestu i zasobów pozostaje odrębnym dowodem.

### Sumy SHA-256 zapisów weryfikacji

| Przebieg | SHA-256 logu |
| --- | --- |
| Bazowe testy repo | `3cac46e4dd2ae6a6294d06891493405591dad8e895fca40a14eed84bbeaf6392` |
| Bazowe testy JVM aplikacji | `f6c258cbe72a48c21eede157db4f110d61ba272f529645816b1aa4ef663ee61d` |
| Wstępne testy celowane | `e3cf4e0aa65780460846b802bfce2a2a04c632158a25264c69afd57f96db81c7` |
| Końcowa kompilacja i JVM, przerwany lint | `92dde6fa63587253184f66fea829f974c7bac22e611b82b799325c988f3de7dc` |
| Odczyt obu APK | `ad7637c483b53d91adee26116a0f87bbd7f011ec77ad8ef16f6f349068d6e8f4` |
| CLI | `b426241c3c037392b0cc9821f6ec4e849fe2e9fccb0df9b4f2a034b4ff722d58` |
| Instalacja i start na API 34 | `e59abe30b9011e4fee99bef2383d6be8de3a4488a3e0fcd6262ed045511fd542` |

## Emulator Android 14

**PARTIAL.** Emulator API 34 x86_64 wystartował w trybie TCG bez KVM. Pierwsze uruchomienia przekroczyły limit startu lub straciły proces przy ponownym połączeniu środowiska. Po dłuższym starcie system zgłosił `sys.boot_completed=1`, a `com.android.shell` miał `INTERACT_ACROSS_USERS_FULL`.

`adb install -r --no-streaming` przekroczyło limit hosta, ale sesja instalatora była już zatwierdzona. Po jej zakończeniu sprawdzono rejestrację `.dev` i zgodność SHA-256 pliku na urządzeniu z plikiem zbudowanym lokalnie. Instalacja `.dev.test` zgłosiła `Success`. Android rozpoznał klasę startową, uruchomił proces aplikacji i zgłosił język `[pl]`.

`uiautomator` początkowo zwrócił pusty korzeń. W późniejszej kontroli aktywnym ekranem pozostawał launcher. `am instrument` przekroczyło 180 s bez raportu przypadków, więc wynik instrumentacji ma status BLOCKED. Dziennik emulatora zawiera także awarię `com.android.systemui` związaną z nieważnym identyfikatorem subskrypcji. Brak podstaw do przypisania tej awarii kodowi Miki. Na emulatorze potwierdzono instalację, uruchomienie procesu i polskie ustawienie języka. Ekran powitalny, pełny przebieg instrumentacji i odbiór sprzętowy nie zostały potwierdzone.

## Odbiór T01–T12

| Test | Dowód i granica |
| --- | --- |
| T01 · Polski UI | `IrreversibleDetectorTest`, `ConfirmationGateTest`, `UnavailableApprovalTest`. Przyciski, PLN/EUR, przecinek, wąska spacja, zmiana kwoty i odbiorcy, niepowiązane teksty. Bez transakcji i bez deklaracji kompletności klasyfikacji dowolnego ekranu. |
| T02 · Zgoda | `ManifestProvidersTest` weryfikuje ograniczenie odbiornika i przestrzeń pakietu. `UnavailableApprovalTest` weryfikuje brak wykonania płatności dla Trigger, Channel i MCP z autonomią. Uprawnienie sparowanego ADB i nadawcy dwóch niezależnych aplikacji wymaga odbioru na urządzeniu. |
| T03 · Koszt | `ImageModelSettingsTest` przechwytuje jeden nagłówek klucza na lokalnym `MockWebServer`. `ProviderStoreTest` rozróżnia endpoint w metryce. Bramka zerowych opłat wszystkich ról, retry i importu pozostaje HOLD. |
| T04 · Pamięć | `PersonalAgentTest`, `MemoryExtractorTest`, `MemoryIndexTest`, `MemoryRequestsTest`. Fałszywa odpowiedź modelu, rzeczywiste narzędzie i magazyn w testach. Rozpoznanie negacji, cytatów, jednorazowości i Unicode. |
| T05 · Dane | `BackupEngineTest` weryfikuje starszy format, limit strumienia i błąd drugiej podmiany, zachowanie starego pliku i cofnięcie. Przerwanie procesu podczas importu oraz bezpieczny zakres eksportu bez sekretów pozostają HOLD. |
| T06 · Wynik akcji | `TriggerEngineTest.uncertainWindowCannotBeReopenedButCanReceiveLateEvidence`. `Unknown` blokuje ponowną dyspozycję w tym samym oknie i dopuszcza dowód zakończenia. Cały łańcuch gestu z nieznanym callbackiem pozostaje PARTIAL. |
| T07 · Cykl życia | Testy rejestrów i odzyskania okna nie zastępują Doze, LMK, zmiany sieci i utraty ADB na fizycznym telefonie. |
| T08 · Wtyczki | `PluginPromptHookTest` i `PluginScriptRunnerTest` używają atrap i lokalnych skryptów. Utrata dostępu do plików lub sieci nie jest gwarantowana, ponieważ uruchamiane są pod UID aplikacji. |
| T09 · Pakiet | Deklaracje w manifeście, CLI Python z jedną i dwiema instalacjami, zgodność `applicationId` i `namespace` w konfiguracji Gradle. Certyfikat debug i ABI według weryfikacji artefaktu. Konta, integracje i certyfikat release poza bieżącym odbiorem. |
| T10 · Regresje | Kontrola zasobów PL, testy repozytorium i modułów. Wyniki poprzedniego wydania w `TEST_REPORT.md` mają własny SHA. |
| T11 · Użyteczność | Zmiana tekstu zgody na eksport używa zasobów interfejsu. Polski opis odbiornika ADB wyjaśnia ograniczenie. Pełny przegląd tekstów zgody i blokady kosztu w użyciu pozostaje HOLD. |
| T12 · Handoff | Porównanie bazy i odczyt zdalnej gałęzi po wypchnięciu. TASK i EVIDENCE pozostają dokumentami wejściowymi. |
