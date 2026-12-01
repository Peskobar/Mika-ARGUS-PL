# Baza, audyt i aktualizacja

Najnowsze stabilne wydanie GitHub w dniu 2026-12-01 to v0.1.52, opublikowane 2026-11-29. Tag wskazuje f7056491cd4aab979fd0e3837710d3d11613b444. Lokalna gałąź argus-pl-1.0 odchodzi bezpośrednio od tego commitu. Commit kodu to d191fd6ede270e12097ff08adbf1083b08d32559.

Wyszukano PR-y GitHub dla Polish, polski, localization, translation i values-pl. Nie znaleziono polskiej lokalizacji. Wydanie bazowe ma 13 języków interfejsu. Kod UI używa zasobów Androida i AppLanguage, teksty poza UI przechodzą także przez UiText. Od Androida 13 wybór zapisuje LocaleManager, starsze wersje używają ustawień aplikacji. Baza rejestrowała turecki w aplikacji i pomijała go w locales_config.xml. Edycja osobista rejestruje oba języki, polski i turecki.

[Wydanie bazowe](https://github.com/wangzan101/Mika/releases/tag/v0.1.52) · [Wyszukiwanie PR-ów](https://github.com/wangzan101/Mika/pulls?q=is%3Apr+localization)

## Architektura i zależności

| Obszar | Implementacja pochodząca z Miki |
| --- | --- |
| Android | Moduł app, Kotlin i Jetpack Compose, usługi Androida, uprawnienia, WebView, powiadomienia i systemowe ustawienia języka |
| Agent | Moduł core JVM zawiera pętlę agenta, modele i protokoły, kontrakty narzędzi, serializację, harmonogram, pamięć i logikę wykonywania zadań |
| Telefon | Wirtualny ekran, usługa ułatwień dostępu i pomocnik uruchamiany m.in. przez bezprzewodowy ADB lub Shizuku, z zachowaniem ścieżki bez roota |
| Linux Sandbox | Natywne programy ARM64, PRoot i skompresowany rootfs systemu, osadzone w paczce. Katalog piaskownicy jest prywatny dla danej instalacji |
| Sieć i modele | OkHttp i kotlinx.serialization, konfiguracja dostawców, własne klucze i istniejące logowanie kont. Rozpoznawanie tekstu używa ML Kit |
| Głos | Android SpeechRecognizer i TextToSpeech, adaptery STT i TTS dostawców, Whisper przez sherpa-onnx, osobna konfiguracja połączeń |
| Pamięć | Lokalne magazyny rozmów, profili i pamięci, szyfrowane pola chronione kluczami Android Keystore |
| MCP i Skills | Aplikacja może łączyć się z serwerami MCP i udostępniać własny serwer za zgodą użytkownika. Logika odkrywania, wtyczek i Skills pochodzi z bazy |
| CI | Testy JVM core i app, budowa APK i kompilacja testów Androida, Python CLI i narzędzia tłumaczeń, testy Go i integracyjne Relay |

Dodano polskie zasoby i ustawienia w istniejących ścieżkach. Działanie dostawców, narzędzi i izolacji piaskownicy wciąż zależy od konfiguracji urządzenia i dostępnych uprawnień. Zachowano Apache 2.0, NOTICE oraz licencje i informacje o komponentach zewnętrznych. Edycja nie dodaje bibliotek wykonawczych ani płatnych zależności. Dostawcy mogą naliczać opłaty na obowiązującym już koncie.

[LICENSE](LICENSE) · [NOTICE](NOTICE) · [Informacje o komponentach](licenses/THIRD_PARTY_NOTICES.md) · [CI upstream](.github/workflows/ci.yml)

## Skutki osobnego applicationId

- Podpis i pakiet odseparują dane, uprawnienia, pliki, usługi i klucze Keystore obu aplikacji. Zezwolenia na mikrofon, powiadomienia czy ułatwienia dostępu aktywuje się dla edycji osobistej. Tylko jedna aplikacja może pełnić niektóre role Androida, w tym domyślny asystent i dialer.
- Namespace Kotlin i nazwy klas usług pozostają com.wangzan101.mika. Manifest po scaleniu rozwiązuje klasy i authorities na podstawie konfiguracji kompilacji. Pomocnik ADB dostaje rzeczywistą ścieżkę APK, pakiet, UID i przypięty certyfikat. Sparuj swoją instalację ponownie. W konsoli używaj identyfikatora pakietu edycji z osobna.
- OAuth pozostał w istniejących przepływach z przeglądarką, wymianą kodu i tokenami przechowywanymi przez aplikację. Wykorzystują kod urządzenia albo lokalny callback i nie rejestrują nowego schematu URL z applicationId. Konto, polityka organizacji i dostępność modelu u dostawcy nadal decydują o powodzeniu. Katalog bazy zawiera warianty GPT-6.2, m.in. gpt-6.2-sol i gpt-6.2-astra. Po pomyślnym logowaniu wybierz identyfikator z listy zwróconej przez dostawcę. Pobranie listy nie potwierdza możliwości wykonania zapytania.
- Własny serwer MCP może użyć portu 8765, wspólnego domyślnego portu obu instalacji. Przy pracy na tym samym urządzeniu wybierz inny dostępny port w jednej z nich i użyj tokenu odpowiedniej instalacji. CLI upstream obsługuje mika connect --package com.wangzan101.mika.argus.pl. Sufiks pakietu jest również uwzględniony w ścieżkach wygenerowanych skryptów USB.
- Porównanie aktualizacji w aplikacji korzysta z oficjalnej wersji bazowej. Instalacja i rejestracja wtyczek używają tej samej wersji bazowej do sprawdzenia pola minApp. Otwierany link wyświetla oficjalne informacje o wydaniu. Oddzielne aktualizacje wersji osobistej muszą być podpisane tym samym kluczem i zachowywać jej pakiet.

[Modele i logowanie](docs/models.en.md) · [Połączenia z komputerem](docs/computer.en.md) · [MCP](docs/mcp.en.md)

## Eksport i import

W ustawieniach kopii zapasowej istniejący BackupEngine eksportuje konfigurację, rozmowy i pamięć, przygotowuje manifest ZIP, odszyfrowuje obsługiwane sekrety i szyfruje je pod kluczami instalacji docelowej podczas importu. ZIP jest **jawny** i może zawierać klucze API, tokeny i dane logowania. Eksport ustawień bez sekretów nie ma osobnego trybu w tym wydaniu. Dla migracji użyj eksportu w źródłowej instalacji i importu w świeżej edycji osobistej. Przy imporcie na istniejących danych aplikacja prosi o zgodę na zastąpienie. Upstream sprawdza listę, rozmiar i ścieżki przed zapisem. Nie zapewnia transakcyjnego cofnięcia wszystkich plików po awarii podczas końcowych podmian.

Bezprzewodowe parowanie ADB, stan ułatwień dostępu, pliki Linux Sandbox, załączniki biblioteki i pakiety głosowe wymagają osobnego odtworzenia. Audyt potwierdza ścieżkę w kodzie i testy w repozytorium. Migracji rzeczywistych danych użytkownika nie wykonywano.

## Termux i ARGUS HIVE

- **Termux.** Mika i Termux mają oddzielne katalogi prywatne. Można wykorzystać dokumenty udostępnione przez systemowy wybór plików albo istniejący HTTP MCP na urządzeniu z autoryzacją. Sprawdzono w kodzie, że interfejs i CLI obsługują jawny adres i token. Uruchomienie upstream CLI z Pythonem w Termuxie wymaga osobnego sprawdzenia na urządzeniu. Tryb USB i ustawienia wymagające uprawnień ADB nadal wymagają uprawnionego klienta.
- **ARGUS HIVE.** Protokół v1 opisuje tablicę w Bibliotece ChatGPT i osobne wpisy Markdown w katalogu ARGUS_HIVE/INBOX. Mika nie ma wbudowanego klienta Biblioteki ChatGPT. Przy obecnym protokole ścieżką jest wymiana plików za pomocą wyboru dokumentów lub udostępniania. Po udostępnieniu autoryzowanego serwera MCP można użyć istniejącego klienta Miki. W tym środowisku nie udostępniono narzędzia Files do odczytu Biblioteki. Nie sprawdzono zawartości INBOX ani przepływu na żywo.

## Przeniesienie na następne oficjalne wydanie

~~~sh
git fetch origin --tags
git switch -c argus-pl-next NOWY_TAG
git cherry-pick 7d925df13b545b9f2a3444c5d3545b4324a7ef46^..d191fd6ede270e12097ff08adbf1083b08d32559
python3 tools/i18n/translations.py check
./gradlew :core:test :app:testDebugUnitTest :app:assembleDebugAndroidTest
~~~

Rozwiąż konflikty zasobów w values-pl. Porównaj definicje angielskie z nowego tagu oraz zmiany w mechanizmach języka, OAuth, uprawnień, helpera i testów. Ustaw nową wartość UPSTREAM_VERSION, zwiększ versionCode, zachowaj applicationId i użyj tego samego podpisu release. Archiwum źródłowe zawiera pełne drzewo, a plik patch pozwala nałożyć zmiany na świeży checkout tagu bazowego.

Aby odtworzyć gałąź na tagu bazowym przy użyciu pliku patch, utwórz nową gałąź poleceniem git switch -c argus-pl-1.0 v0.1.52 i użyj git am -- /ścieżka/MIKA-ARGUS-PL-1.0.patch. Plik patch można też zweryfikować przed zmianą drzewa poleceniem git apply --check.
