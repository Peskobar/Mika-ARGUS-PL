# Raport testów · Mika ARGUS Personal Edition 1.0

## Badany artefakt

| Parametr | Wartość |
| --- | --- |
| Kod aplikacji | d191fd6ede270e12097ff08adbf1083b08d32559 |
| Baza | Mika v0.1.52 · f7056491cd4aab979fd0e3837710d3d11613b444 |
| Nazwa | MIKA-ARGUS-PL-1.0.apk |
| Rozmiar | 138 158 393 bajtów |
| SHA-256 APK | 4f69e86b1e0511e4166983e7fb2a49f304bb5407a7fc864d572bb96a9dba15bf |
| SHA-256 certyfikatu | 3815e992e0c6d2531db073a160b336e32ba0468484c2279b2dd23c5f938a9308 |
| Pakiet | com.wangzan101.mika.argus.pl · versionCode 100 |
| ABI | arm64-v8a |
| minSdk / targetSdk | 29 / 35 |

AAPT2 odczytał nazwę pakietu, wersję, aktywność startową, ABI i polski katalog. Apksigner zweryfikował APK Signature Scheme v2 i jeden certyfikat. Zipalign potwierdził wyrównanie. Test ZIP potwierdził osadzony rootfs oraz natywne biblioteki ARM64 dla PRoot, mikarun i sherpa-onnx. Manifest zawiera odrębne authorities dla edycji osobistej oraz locales_config z językiem pl. Dane oficjalnej aplikacji pozostają w innym pakiecie.

## Testy automatyczne

| Polecenie lub zakres | Wynik |
| --- | --- |
| Kontrola tłumaczeń upstream | 4 489 wspólnych zasobów w 14 językach, bez braków |
| Kontrola pełnego katalogu PL | 4 497 kluczy, w tym 53 zasoby liczby mnogiej. Brak różnic kluczy i struktury znaczników |
| Python, narzędzia i18n | 13 testów zakończonych powodzeniem |
| Python, katalog głosowy | 23 testy zakończone powodzeniem |
| Python, narzędzie pobierania logów | 7 testów zakończonych powodzeniem |
| Python, CLI | 106 testów zakończonych powodzeniem |
| Go, jednostkowe Relay | Zakończone powodzeniem na Go 1.27.4 |
| :app:assembleRelease | Zakończone powodzeniem, razem z lintVitalRelease |
| JVM, core:test | 4 584 przypadki, 0 błędów, 1 pominięcie |
| JVM, core:repoTest | 52 przypadki, 0 błędów, 1 pominięcie |
| JVM, reguły pamięci w 14 językach | 15 testów, 0 błędów w oddzielnym przebiegu MemoryRequestsTest |
| JVM, app:testDebugUnitTest | 4 285 przypadków, 0 błędów, 0 pominięć |
| Android, app:assembleDebugAndroidTest | Testy skompilowane i spakowane do APK testowego |

Gradle zakończył przebieg core:test, app:testDebugUnitTest i app:assembleDebugAndroidTest z kodem 0. Zestaw JVM zawiera 8 921 przypadków, z czego 8 919 przeszło, a dwa pominięto. Pominięcia dotyczą narzędzi ponownego oceniania nagranych przebiegów RescoreRecordedRuns oraz RescoreEvalRun.

## Android 14 na emulatorze

Testy wykonano na AOSP API 34 x86_64. Emulator uruchomił uniwersalny wariant release podpisany tym samym certyfikatem. Zainstalowany plik miał tę samą sumę SHA-256 co wariant uniwersalny na hoście. Pięć plików DEX i tablica zasobów resources.arsc są identyczne w wariancie uniwersalnym i dostarczonym ARM64.

- Android wyświetlił [pl] jako język aplikacji na świeżej instalacji. W głównej aktywności sprawdzono polski ekran „Cześć, tu Mika”. Przycisk „Zacznij” otworzył polski ekran „Skonfiguruj model” z wyborem ChatGPT oraz innymi metodami logowania. Test zakończono przed logowaniem.
- Zmiana języka aplikacji przez systemowy LocaleManager na en przełączyła ekran po ponownym uruchomieniu na „Hi, I’m Mika”. Powrót do pl przywrócił polski ekran powitalny.
- Pierwszy przebieg instrumentacji objął osiem przypadków. Trzy testy PersonalSystemTextTest przeszły. Pięć przypadków Compose zatrzymało się przed asercjami, ponieważ deklaracja aktywności androidx.activity.ComponentActivity z ui-test-manifest jest dostępna w wariancie debug. Wiersz o skompilowaniu testów dotyczy wariantu debug. Ta próba instrumentacji dotyczyła podpisanego wydania release.
- Drugi przebieg na release objął 28 przypadków. Przeszło 26, w tym ponownie trzy testy PersonalSystemTextTest. Dwa testy ochrony plików pominięto, ponieważ system plików emulatora odmówił utworzenia twardych dowiązań w katalogu testowym. Pozostałe wyniki obejmują obrót, rozmiar i znaczniki czasu klatek wirtualnego ekranu, ścieżki i izolację plików Linux Sandbox oraz zachowanie harmonogramu po usunięciu konwersacji. Test klatek używał zastępczej implementacji usługi ekranu. Nie uruchomiono pełnego zestawu instrumentacji debug.
- W tej sesji nie było fizycznego Galaxy S23 ani zalogowanych kont dostawców. Pełne sterowanie telefonem, sesja z GPT-6.2, rozpoznanie rzeczywistej mowy, odsłuch polskiego głosu i uruchomienie ARM64 Linux Sandbox pozostają bez potwierdzenia na One UI.

## Zakres sprawdzenia funkcji

| Funkcja | Dowód |
| --- | --- |
| Polski interfejs | Pełna zgodność kluczy w Android XML, argumenty formatowania, struktura znaczników i rejestracja pl w wydaniu |
| Pamięć | Testy zapisu, korekty, usunięcia, zaprzeczeń, pytań i zapisu bez polskich znaków. Testy magazynu i kopii zapasowej pracowały na danych testowych |
| STT i TTS | Testy doboru polskiego Whispera, kolejności rozpoznawania, pl-PL, głosu offline i obniżenia tonu w systemowym TTS |
| Logowanie dostawców | Zachowane przepływy kodu urządzenia i OAuth. Testy JVM z podmienionymi odpowiedziami sieciowymi |
| MCP, harmonogram, Skills i sterowanie | Testy JVM ścieżek z kodu bazowego. Sprawdzenie odrębnych komponentów i authorities w scalonym manifeście oraz kompatybilności wtyczek względem 0.1.52 |
| Linux Sandbox | Zawartość ARM64 i rootfs potwierdzone w podpisanym APK. Testy JVM kontraktów plików i wykonywania. Uruchomienie ARM64 wymaga odpowiedniego urządzenia |

## Problemy w toku pracy

- JVM w środowisku Cloud wymagała ustawienia parametrów proxy i zaufanego magazynu certyfikatów, żeby pobrać Gradle i dostawców zależności. Pozostały w lokalnym skrypcie roboczym.
- Równoległy przebieg Gradle przekroczył limit pamięci. Powtórzenie przy mniejszej liczbie workerów i wyłączonej równoległości zakończyło się poprawnie.
- Wczesne testy wykazały brak polskich reguł pamięci oraz stałe oczekujące 13 języków. Dodano polskie reguły i zaktualizowano pokrycie pożegnań i pakietów głosowych. Końcowy przebieg JVM nie zgłosił tych błędów.
- Po rozłączeniu wykonawcy Cloud odzyskano ten sam workspace, wznowiono kompilację i weryfikację, a na czas przebiegów Gradle wyłączono emulator.
- Bazowy AGP 8.7.3 zgłasza ostrzeżenie o compileSdk 36, bo producent deklarował testy do SDK 35. Zachowano konfigurację bazową i sprawdzono końcowy APK dla API 34.
- Emulator używał TCG bez KVM. Optymalizacja ART przekroczyła limit oczekiwania procesu adb i czasowo blokowała uruchomienie aplikacji. Po zakończeniu instalacji sprawdzono podpisany pakiet, polski start i przejście do konfiguracji modelu.
