# ACE-MIKA-003 · Pakiety do przeglądu koordynatora

Pakiety są względne do wspólnej bazy. Przenieś wskazany commit bez dokumentów tej misji, rozwiązuj konflikty w kodzie i uruchom wskazane testy. Do wycofania pojedynczego pakietu użyj `git revert` odpowiedniego commitu na docelowej gałęzi. Powtórz testy ścieżki po wycofaniu.

| Pakiet | Typ i commit | Moduły, kryterium przeniesienia i konsekwencje |
| --- | --- | --- |
| ACE-01 | ATOMIC · `e2f68adf` | Polski landing oraz generator dokumentacji upstream. `:core:repoTest`. W tym commicie są też PLAN i pierwszy CHECKPOINT, które można pominąć przy przenoszeniu mechanizmu. |
| A04/E01 | ATOMIC · `0a91144f` | Manifest, odbiornik i opis ustawienia. `ManifestProvidersTest`, osobny test pakietów i ADB na urządzeniu. Migracja publicznej akcji broadcast do `${applicationId}.SCHEDULE`, zachowany format extras. |
| A01 | ATOMIC · `bc0c3adf` | Detektor i walidacja zgód. `IrreversibleDetectorTest`, `ConfirmationGateTest`. Zgoda na PLN/EUR z walutą, pełne dopasowanie tytułu odbiorcy. Brak zmiany identyfikatorów protokołu. |
| C01–C04 | ATOMIC · `0b9dd363` | Pamięć osobista, ekstrakcja i indeks. `PersonalAgentTest`, `MemoryExtractorTest`, `MemoryRequestsTest`, `MemoryIndexTest`. Zapis zgodny wstecznie, zmienione rozumienie poleceń i dobór wyników. |
| A06/D02/ACE-02 | ATOMIC · `2038ff01` | Eksport i import Android, potwierdzenie użytkownika. `BackupEngineTest`. Brak zmiany formatu ZIP. Minimalne miejsce na kopię plików zmienianych i usuwanych. |
| A02/A03 | ATOMIC · `e4ff7a48` | Wtyczki, składanie promptu i ustawienia środowiska. `PluginPromptHookTest`, `PluginScriptRunnerTest`. Globalne zmienne skryptowe pozostają dostępne dla narzędzi wtyczek. Transformacja promptu przestaje dziedziczyć je po cichu. |
| D04/E02 | ATOMIC · `71c50d01` | Rejestr harmonogramu i filtr pakietu. `TriggerEngineTest`, `NoticeFilterTest`. Bez zmiany serializacji. Stan nieznany przyjmuje wyłącznie dowód zakończenia. |
| B05/B06 | ATOMIC · `c1a8d649` | Adapter obrazu i pomiar modelu. `ImageModelSettingsTest`, `ProviderStoreTest`. Nie wprowadza limitu pieniężnego. |
| E03 | ATOMIC · `58ec2e55` | CLI Python. `python3 -m unittest discover -s companions/mika/tests`. Przy dwóch znanych pakietach konieczne `--package`. Połączenie z jawnym URL korzysta z osobnej ścieżki. |
| A08/ACE-03 | COUPLED · `2eec9894`, `05f62d09` | Zmienić razem Androidowy dobór trybu, `ConfirmDecision` i oczekiwanie audytu MCP. Test `UnavailableApprovalTest` z polską etykietą zależy od `bc0c3adf`. Pochodzenie uruchomienia ma pierwszeństwo przed globalną autonomią. |
| B01–B04, D02, A02 | CONCEPT_ONLY | Projekt bramki kosztu, trwały recovery importu oraz izolacja kodu wtyczek w [DECISIONS.md](DECISIONS.md). Osobne scenariusze awarii i kontrakty przed wdrożeniem. |
