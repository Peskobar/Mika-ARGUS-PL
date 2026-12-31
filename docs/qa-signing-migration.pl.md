# Mika QA: trwały podpis i kontrola aktualizacji

## Stan zastany
- APK działający na S23 (dbf0008): package `com.wangzan101.mika.argus.pl.qa`, versionCode **100**, cert SHA-256 `be732a4c2acc621e9aa9d345be869bb0f11d08216fee55400844f8fa4227b574`.
- Dowód: GitHub Actions run 52712718325, job 163138673460, weryfikacja `apksigner`. To zwykły Android Debug certyfikat, **nie klucz prywatny**.
- 31.12.2026, odczyt ustawień GitHub: repozytorium nie miało sekretów Actions ani środowisk. Poprzedni workflow nie eksportował keystore, a runner był hostowany. Nie odzyskano klucza starego APK. Nie twierdzimy, że nie istnieje w żadnej prywatnej kopii.
- Nie używać podpisu Mika ani Mika Dev; sam APK oraz certyfikat nie pozwalają odtworzyć klucza. Gate odrzuca standardowy certyfikat z CN=Android Debug i znany poprzedni efemeryczny odcisk, nawet gdy odcisk został omyłkowo wpisany jako oczekiwany. Brak lub niejednoznaczny subject certyfikatu również blokuje wydanie. To ochrona przed zwykłym debug signerem, nie dowód pochodzenia dowolnego klucza — operator nadal weryfikuje dedykowany klucz QA.
- Ten patch NIE tworzy klucza, sekretu ani wydania; nie odinstalowuje aplikacji. Domyślna publikacja jest wyłączona.

## Jednorazowe przygotowanie, tylko po osobnej zgodzie właściciela
1. Najpierw zabezpieczyć dane MIKA QA; sprawdzić, co eksport obejmuje, w tym ustawienia i historia. Nie eksportować tokenów OAuth do zwykłych plików. Upewnić się, że właściciel może zalogować się ponownie. Nie dotykać Mika ani Mika Dev.
2. Poprzedni odcisk należy do standardowego efemerycznego podpisu Android Debug. Nie używamy go nawet w razie odzyskania. Właściciel zatwierdza utworzenie dedykowanego klucza QA i chronionej kopii zapasowej. Nowy certyfikat oznacza, że Android nie zaakceptuje aktualizacji starego debug APK. Jednorazowa migracja wymaga zgody właściciela, zweryfikowanego backupu i potwierdzonego nowego APK. Nie obchodzić weryfikacji podpisu, nie wymuszać odinstalowania.
3. Administrator tworzy GitHub Environment `mika-qa-signing` z ograniczeniem do zaufanych, zatwierdzonych gałęzi (po scaleniu do wspólnie zatwierdzonej gałęzi QA), recenzją wdrożenia przez właściciela i zakazem automatycznego zatwierdzania, jeśli plan GitHub wspiera tę funkcję. Jeśli nie można wymusić odpowiedniej ochrony, pozostawić klucz lokalnie w zaufanym środowisku; STOP dla podpisywania w Actions.
4. W chronionym środowisku (NIE jako pliki w repo, NIC w logach ani w czacie) skonfigurować cztery sekrety: `MIKA_QA_KEYSTORE_B64`, `MIKA_QA_STORE_PASSWORD`, `MIKA_QA_KEY_PASSWORD`, `MIKA_QA_KEY_ALIAS`. Kopię klucza przechowywać niezależnie i bezpiecznie.
5. Ustawić zmienne środowiska `MIKA_QA_EXPECTED_CERT_SHA256` (niezależnie potwierdzony odcisk podpisującego) oraz `MIKA_QA_LAST_VERSION_CODE` (ostatnia wydana wersja, minimum 100; po każdej zatwierdzonej publikacji zwiększyć do nowej wartości przed następną). Te zmienne są danymi publicznymi, ale zmiany muszą być kontrolowane przez właściciela. Sama blokada współbieżności nie zapisuje historii wersji.
6. Ręcznie uruchomić workflow z `qa_version_code` większym od ostatniego wydania, `publish_artifact=false` dla próby CI. Po akceptacji wyniku publikacja jest osobnym świadomym uruchomieniem z `publish_artifact=true`. Nie uruchamiać workflow z niezatwierdzonego kodu: same sekrety nie zabezpieczą przed złośliwym workflow.
7. Dopiero jeśli trzeba zmienić podpis, na S23 po zatwierdzonym backupie i zgodzie użytkownika jednorazowo odinstalować WYŁĄCZNIE stary pakiet QA i zainstalować podpisaną wersję 101+. Nie usuwać oryginalnego APK ani backupu przed udanym testem nowej wersji. Ręczne odtworzenie ustawień/loginów może być wymagane, nawet jeśli eksport istnieje.

## Testy akceptacyjne, najpierw emulator
- Zbudować dwie wersje QA N i N+1 z tym samym certyfikatem, sprawdzić niezależnie `apksigner verify --print-certs`, package i versionCode, SHA-256 ZIP/APK.
- Na testowym emulatorze: instalacja N, zapisać ustawienia i niesekretną historię testową oraz model dostawcy (bez prawdziwych tokenów), zamknąć/otworzyć aplikację.
- `adb install -r` N+1 bez odinstalowania; uruchomić, potwierdzić typ/model, testową historię i stan konfiguracji. Sprawdzić trwałość po force-stop i ponownym uruchomieniu. Rozdzielić rzeczywiste uprawnienia Androida od stanu kreatora.
- Negatywnie: APK z innym podpisem i APK z niższym versionCode muszą zostać odrzucone. Nie stosować opcji `-d` ani odinstalowania w tym teście. Dane N+1 mają zostać nienaruszone.
- Na S23 po ewentualnej jednorazowej migracji i teście emulatora: jedna kolejna aktualizacja z tym samym certyfikatem, bez usuwania danych. Zweryfikować ustawienia modeli, brak powtórnego kreatora, tekst i głos bez testowania prywatnych danych przez zewnętrzne modele.
- GO wyłącznie po rzeczywistej weryfikacji podpisu i aktualizacji. Poprawny wynik regresji gate sam nie dowodzi poprawności APK, Gradle ani zachowania fizycznego telefonu.

## Test gate offline
`python3 tools/test-qa-signing-gate.py` wykorzystuje wyłącznie dane syntetyczne, bez kluczy, tokenów i sieci. Gate sprawdza certyfikat i subject, blokuje Android Debug także przy dopasowanym oczekiwanym odcisku oraz poprzedni efemeryczny odcisk, sprawdza package, wersję, brak konfiguracji oraz konflikty. Workflow weryfikuje prawdziwy podpis po `apksigner sign` i odcina publikację w razie błędu. Pary APK nie zbudowano w tej fazie.
