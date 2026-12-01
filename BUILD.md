# Kompilacja i instalacja

| Parametr | Wartość |
| --- | --- |
| Pakiet Android | com.wangzan101.mika.argus.pl |
| Wersja | 1.0, versionCode 100 |
| APK docelowy | ARM64, arm64-v8a |
| Kotlin i Java | Toolchain JDK 17 |
| Gradle i AGP | Wrapper 8.11.1, AGP 8.7.3 z bazy |
| SDK | compileSdk 36, targetSdk 35, minSdk 29 |
| Narzędzia SDK | platform-tools, platforms;android-36, build-tools;34.0.0 i 35.0.0 |
| Kod aplikacji wydania | d191fd6ede270e12097ff08adbf1083b08d32559 |

Android 14 ma API 34 i mieści się w deklarowanym zakresie instalacji. Galaxy S23 korzysta z ABI arm64-v8a. Weryfikacja funkcji One UI jest opisana w raporcie testów.

## Budowa lokalna

Zainstaluj JDK 17 i Android SDK. Ustaw JAVA_HOME oraz ANDROID_HOME lub wskaż SDK polem sdk.dir w lokalnym pliku local.properties. Zaakceptuj licencje SDK. Gradle pobiera zależności z repozytoriów Google i Maven Central. Rdzeń Linux Sandbox i AAR sherpa-onnx są już w drzewie źródeł.

~~~sh
sdkmanager 'platform-tools' 'platforms;android-36' 'build-tools;34.0.0' 'build-tools;35.0.0'
sdkmanager --licenses
~~~

Ustaw MIKA_ARGUS_KEYSTORE na bezwzględną ścieżkę do własnego magazynu PKCS#12. Podaj hasło w MIKA_ARGUS_KEYSTORE_PASSWORD, najlepiej przez menedżer sekretów lub interaktywne wczytanie. Alias klucza to mika-argus-pl. W Gradle podpis release włącza się, gdy ustawione są obie zmienne. Budowa release bez nich daje niepodpisany APK. Poniższe polecenia tworzą nowy klucz i kompilują APK.

~~~bash
install -d -m 700 ~/.local/share/mika-argus-signing
export MIKA_ARGUS_KEYSTORE="$HOME/.local/share/mika-argus-signing/personal-release.p12"
keytool -genkeypair -storetype PKCS12 -keystore "$MIKA_ARGUS_KEYSTORE" \
  -alias mika-argus-pl -keyalg RSA -keysize 3072 -validity 10000 \
  -dname 'CN=Mika ARGUS Personal Edition'
read -rsp 'Hasło magazynu: ' MIKA_ARGUS_KEYSTORE_PASSWORD
export MIKA_ARGUS_KEYSTORE_PASSWORD
printf '\n'
./gradlew --max-workers=2 :app:assembleRelease
cp app/build/outputs/apk/release/app-arm64-v8a-release.apk MIKA-ARGUS-PL-1.0.apk
apksigner verify --verbose --print-certs MIKA-ARGUS-PL-1.0.apk
sha256sum MIKA-ARGUS-PL-1.0.apk
unset MIKA_ARGUS_KEYSTORE_PASSWORD
~~~

Budowa z archiwum bez historii Git pokazuje identyfikator dev. Aby zachować identyfikator źródłowy, zbuduj z commitu kodu w lokalnym repozytorium. Nałożenie dostarczonego patcha na tag bazowy odtwarza treść zmian. Może nadać commitom nowe identyfikatory.

Pierwszy podpis dostarczonego APK powstał w prywatnym magazynie ~/.local/share/mika-argus-signing/personal-release.p12 środowiska Cloud. Hasło jest w pliku password w tym samym katalogu. Zabezpiecz dostęp do obu plików poza czasowym środowiskiem Cloud, jeśli kolejne kompilacje mają aktualizować pierwszą instalację. Android wymaga tego samego podpisu i rosnącego versionCode. Nowo wygenerowany klucz pozwala podpisać pierwszą instalację na urządzeniu bez edycji osobistej.

## Testy

~~~sh
./gradlew --max-workers=2 :core:test :app:testDebugUnitTest :app:assembleDebugAndroidTest
python3 tools/i18n/translations.py check
python3 -m unittest discover -s tools/i18n -v
adb devices -l
./gradlew :app:connectedDebugAndroidTest
~~~

Uruchamiaj testy debug na osobnym emulatorze albo z -PdevInstall, aby pakiet debug z osobnym podpisem miał sufiks .dev obok release. Android nie zaktualizuje pakietu release podpisem debug.

## Galaxy S23

Zainstaluj podpisany APK z Plików albo przez adb. Oficjalna aplikacja ma pakiet com.wangzan101.mika. Po pierwszym otwarciu edycja osobista ustawia polski. Język możesz zmienić w ustawieniach aplikacji lub w systemowym wyborze języka aplikacji. Zaloguj dostawcę z ekranu konfiguracji modeli, a sterowanie telefonem włącz zgodnie z instrukcją w aplikacji. Przy instalacji z pliku One UI może wymagać zgody na instalację z wybranego źródła i zezwolenia na ograniczone ustawienia dla usługi ułatwień dostępu.

~~~sh
adb install -r MIKA-ARGUS-PL-1.0.apk
~~~

W ustawieniach zamiany mowy na tekst pobierz Whisper Base. Tryb automatyczny wybierze zainstalowany pakiet z polskim i skorzysta z rozpoznawania Androida, gdy takiego pakietu nie ma. Pakiet Whisper można także wybrać bezpośrednio. W ustawieniach syntezy wybierz systemowe czytanie i posłuchaj zainstalowanych głosów pl-PL. Android nie przekazuje płci głosu w swoim API. Wybór konkretnego męskiego głosu zależy od silnika i zainstalowanych danych. Przy ręcznie wybranym głosie obowiązują cechy danego głosu.

[Instrukcja sterowania telefonem](docs/setup-guide.en.md) · [Konfiguracja modeli i głosu](docs/models.en.md)
