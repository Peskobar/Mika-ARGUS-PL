# ACE-MIKA-003 · Plan toru Codex

Punkt startowy `ea8f9e28a230daad7b1de5727162d4624f7ac469`. Wspólna baza i odczytany `main` wskazują `b6a3db4f063024d51da96a9ba58d4cf0ac14eb87`. Dwa commity ponad bazą dodają dokumenty wejściowe. Prace są prowadzone na `codex/argus-next`.

## Kolejność

1. Odtworzyć testy bazowe i zidentyfikować źródła danych, granice uprawnień i punkty wykonania. Zapisać status każdej obserwacji w FINDINGS.
2. Rozdzielić polską stronę repozytorium i źródło dokumentacji upstream tak, by generator i testy nadal mogły wykrywać regresje.
3. Wzmocnić istniejące bramki operacji i dostępu zewnętrznego. Testować na syntetycznych ekranach i pakietach bez wykonywania operacji zewnętrznych. Osobno zbadać efekt nieznany i zasady późnego potwierdzenia.
4. Użyć istniejących reguł pamięci w ścieżkach osobistej i po zadaniu. Sprawdzić polską morfologię poleceń, pochodzenie cytatu oraz segmentację Han.
5. Zmierzyć rzeczywistą ścieżkę kosztu i eksportu danych. Wprowadzać zabezpieczenia z czytelnym zakresem. Nie nazywać licznika tokenów ograniczeniem opłat ani szyfrowania w urządzeniu ochroną eksportu ZIP.
6. Uruchomić testy JVM, kontrolę spójności zasobów, lint i budowę debug według dostępnych narzędzi. Wykonać odbiór na tych urządzeniach, które rzeczywiście są dostępne. Przygotować handoff i potwierdzić zdalny SHA toru oraz SHA `main`.

## Zależności i bramki

- Baza testów → regresje zmienionych modułów → pełna weryfikacja → rekomendacja dla koordynatora.
- Detektor etykiet + parser kwot → wiązanie zgody → syntetyczny test ścieżki działania.
- Manifest + ograniczenie odbiorcy → migracja skryptów → sprawdzenie API 34 i dwóch pakietów.
- Pochodzenie wypowiedzi + rozpoznawanie intencji → zapis i ekstrakcja pamięci → niezmienniki magazynu.
- Inwentaryzacja transportów → granica polityki kosztowej → test odmowy przed wywołaniem. Bez potwierdzonego pokrycia wszystkich transportów i zewnętrznego kodu rekomendacja kosztowa pozostaje HOLD.
- Format eksportu i zachowanie importu → test awarii I/O i odtworzenia. Przebieg jednostkowy nie zastępuje testu śmierci procesu na urządzeniu.

## Środowisko i ograniczenia

Dostępny checkout Git oraz przygotowane wcześniej JDK 17 i Android SDK. Startowy wolny obszar dyskowy VM to około 160 MiB. Obrazy testowe i logi można trzymać w pamięci współdzielonej, jeśli pozwala budżet RAM. Brak fizycznego S23, KVM, aktywnych połączeń z dostawcami i uprawnień do produkcyjnego podpisu w zakresie misji. Testy korzystają z lokalnych danych syntetycznych. Nie przewiduje się publikacji binariów, kontaktu z płatnymi usługami ani zmian `main`.
