# ACE-MIKA-003 · Przekazanie toru Codex

**Status produktu: HOLD przed publikacją.** Pakiety w [CONTRIBUTIONS.md](CONTRIBUTIONS.md) można rozpatrywać osobno po porównaniu testów oraz przeglądzie krzyżowym. Wszystkie prace były prowadzone na `codex/argus-next`. Nie czytano rozwiązania drugiego toru i nie scalano zmian.

| Punkt | SHA |
| --- | --- |
| Wspólna baza produktu, odniesienie dla `main` | `b6a3db4f063024d51da96a9ba58d4cf0ac14eb87` |
| Wejście toru wraz z dokumentami misji | `ea8f9e28a230daad7b1de5727162d4624f7ac469` |
| Kod i testy po naprawach, przed commitem raportu | `05f62d09f034f71a6dd26f862cdaba2c3e47a5a3` |

## Wykonane prace

- `e2f68adf` rozdziela polski README i plik podlegający generatorowi oraz testom upstream.
- `0a91144f`, `58ec2e55` i część `71c50d01` zawężają wejście harmonogramu, wiążą je z identyfikatorem pakietu i eliminują cichy wybór pomiędzy dwiema instalacjami w CLI. Te pakiety są od siebie niezależne.
- `bc0c3adf` rozpoznaje polskie etykiety, wiąże zgody z odbiorcą oraz kwotą i walutą. `2eec9894` blokuje pominięcie polityki zgody w uruchomieniach spoza nadzorowanego UI. Pakiety można oceniać oddzielnie. Test polskiej płatności w drugim pakiecie korzysta ze słownika pierwszego.
- `0b9dd363` używa wspólnych reguł pamięci w ścieżkach osobistej i po zadaniu oraz poprawia wyszukiwanie danych Unicode.
- `2038ff01` dodaje potwierdzenie eksportu ZIP, ogranicza rozpakowywanie podczas odczytu i cofa zastosowane podmiany przy błędzie I/O w tym samym procesie.
- `e4ff7a48` zawęża środowisko skryptu promptu, odświeża cache po zmianie wtyczki oraz kończy proces bezpośredni przy anulowaniu.
- `71c50d01` stabilizuje obsługę niepotwierdzonego okna harmonogramu. `c1a8d649` ujednolica pomiar zapasowego modelu i dobór klucza obrazu.
- `05f62d09` weryfikuje zachowanie audytu dla dozwolonego narzędzia MCP i zachowuje asercje wykonania, wyniku i zakończenia sesji.

Zachowano identyfikator edycji `com.wangzan101.mika.argus.pl`, namespace, format kopii i serializację harmonogramu. Sygnały odbioru są w [TESTS.md](TESTS.md), obserwacje w [FINDINGS.md](FINDINGS.md), a decyzje i alternatywy w [DECISIONS.md](DECISIONS.md).

Zaliczone wyniki obejmują 8 936 testów JVM, 107 testów CLI, 13 testów narzędzi tłumaczeń i budowę dwóch APK debug. Na emulatorze Androida 14 potwierdzono zainstalowany APK o oczekiwanej sumie i język `[pl]`. Pełny lint i wykonanie testów instrumentacyjnych pozostają bez pozytywnego wyniku po ograniczeniach opisanych w TESTS.

## Ryzyka i odbiór fizyczny

- Bramka kosztowa dla wszystkich rzeczywistych transportów, zastępczych modeli, głosu, mediów, MCP i wtyczek pozostaje do wdrożenia. Podpisanie zgody powinno rozróżniać konto, model, rolę, endpoint, kolejne próby i konfigurację zmienioną po imporcie lub restarcie.
- Potrzebny trwały dziennik importu z odbiorem po zabiciu procesu i braku miejsca oraz osobna decyzja o przenośnym eksporcie bez poświadczeń. Ochrona procesu skryptów przed dostępem do prywatnych plików i sieci wymaga innej granicy wykonania.
- Potrzebny odbiór zachowania standardowej i autonomicznej sesji pierwszoplanowej dla wszystkich nieodwracalnych działań. Polski słownik i wiązanie zgody dotyczą rozpoznanych przypadków, a opis płatności nie rozszerza automatycznie pozostałych reguł produktu.
- Bezpieczny tryb bieżącego odbioru to osobna instalacja `.dev` bez kont, lokalna mowa i endpointy testowe pod własną kontrolą. W testach lokalnych pozostawić wyłączone wtyczki z kodem, integracje zewnętrzne i połączenia sieciowe. To ograniczenie konfiguracji testowej, z osobną bramką kosztową do wdrożenia w produkcie.
- Na fizycznym Galaxy S23 sprawdzić współistnienie dwóch instalacji i działanie autoryzowanego ADB, odmowę dla zwykłego klienta, utratę sieci i helpera, Doze, restart, LMK, wiele zadań, wirtualny ekran, lokalny polski Whisper i systemowy głos, import z kontrolowanym przerwaniem oraz Linux Sandbox ARM64. Wykonać na danych i endpointach syntetycznych. Dopuścić do publikacji dopiero po pokryciu twardych bramek.

## Integracje i wycofanie

- Dla Termuksa użyć istniejącego autoryzowanego transportu ADB albo skonfigurowanego MCP. `--package com.wangzan101.mika.argus.pl` wybiera edycję ARGUS. Nie udostępniać MCP publicznie. Na Tailscale weryfikować konkretny bind i uczestników połączenia. ARGUS HIVE pozostaje ręczną wymianą ustrukturyzowanych plików.
- Wycofywać commitami `git revert` na uprawnionej gałęzi w kolejności odwrotnej do integracji. Cofnięcie A04/E01 i A08/ACE-03 przywraca wcześniejsze granice zaufania. Przed takim odwróceniem wyłączyć zewnętrzne zadania i zweryfikować konfigurację autonomii. Po cofnięciu pakietu backup sprawdzić kompatybilność archiwum i dopiero potem importować dane. Nigdy nie zastępować działającego podpisu wydania podpisem debug.
