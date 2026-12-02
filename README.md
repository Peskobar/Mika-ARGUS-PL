# Mika ARGUS Personal Edition 1.0

Mika ARGUS to polska edycja asystenta dla Androida, przygotowana z myślą o Samsungu Galaxy S23 z Androidem 14. Możesz wpisać lub podyktować zadanie. Po skonfigurowaniu sterowania Mika może korzystać z aplikacji na osobnym ekranie wirtualnym, podczas gdy Ty używasz telefonu.

## Co oferuje

- **Polski interfejs i odpowiedzi.** Polski jest domyślny przy pierwszym uruchomieniu. Język możesz zmienić w ustawieniach aplikacji lub Androida. Większy tekst i odstępy ułatwiają czytanie odpowiedzi.
- **Dyktowanie i czytanie po polsku.** Po pobraniu modelu Whisper dyktowanie może działać lokalnie. Systemowe czytanie preferuje dostępny polski głos offline.
- **Zadania i pliki.** Mika może przeglądać strony, pracować z plikami w piaskownicy Linux, pamiętać Twoje preferencje i wykonywać zadania według harmonogramu.
- **Wybór modelu i narzędzi.** Możesz połączyć konto u obsługiwanego dostawcy lub użyć klucza API. Dostępne są też umiejętności (Skills), połączenia MCP i opcjonalny profil **REUSE FIRST**, który zachęca do korzystania z istniejących rozwiązań.

## Instalacja na Androidzie

1. Pobierz podpisany `MIKA-ARGUS-PL-1.0.apk`, jeśli otrzymałeś paczkę wydania. Publiczny załącznik APK w sekcji wydań oczekuje na dodanie.
2. Otwórz APK na urządzeniu ARM64. W razie potrzeby zezwól Androidowi na instalację z wybranego źródła. Edycja instaluje się obok oficjalnej Miki pod identyfikatorem `com.wangzan101.mika.argus.pl`.
3. Otwórz Mikę i wybierz dostawcę modelu. Jeśli chcesz, by Mika obsługiwała aplikacje na telefonie, przejdź przez konfigurator sterowania i sparuj debugowanie bezprzewodowe. Root nie jest wymagany.

Polski start i przełączanie języka sprawdzono na emulatorze Androida 14. Funkcje zależne od konkretnego telefonu, głosu i konta dostawcy opisano w raporcie testów. [Instrukcja kompilacji i instalacji](BUILD.md) · [Raport testów](TEST_REPORT.md) · [Wydania na GitHubie](https://github.com/Peskobar/Mika-ARGUS-PL/releases)

## Dokumentacja po polsku

Raport CG-04 opisuje zgody na wywołania, ograniczenia i wyniki testów tej gałęzi. [Raport CG-04](docs/ace-mika-003/CG-04-RESULT.md)

- [Zmiany w wersji 1.0](CHANGELOG.md)
- [Kompletność tłumaczenia](TRANSLATION_REPORT.md)
- [Baza, licencje i przenoszenie zmian](UPSTREAM_SYNC.md)

Projekt bazuje na Mice **v0.1.52** i korzysta z licencji Apache 2.0. [Oficjalne wydanie Miki](https://github.com/wangzan101/Mika/releases/tag/v0.1.52) · [Licencja](LICENSE) · [Informacje o autorstwie](NOTICE)
