# Raport kompletności tłumaczenia

| Metryka | Wynik |
| --- | --- |
| Język zasobów i systemowego wyboru | pl |
| Język polskiego rozpoznawania i syntezy | pl-PL |
| Wszystkie wpisy w values-pl | 4 497 w 81 plikach XML |
| Zwykłe ciągi | 4 444 |
| Zasoby liczby mnogiej | 53 × one, few, many i other |
| Zasoby pominięte w kluczach lokalizacji zgodnie z translatable=false | 18 |
| Brakujące i nadmiarowe klucze w polskim katalogu | 0 / 0 |
| Niezgodności struktury znaczników | 0 |
| Chińskie znaki w polskich zasobach | 0 |
| Ciągi identyczne z wartościami domyślnymi | 61, w tym nazwy, skróty, jednostki i formaty techniczne |

Kontrola upstream tools/i18n/translations.py check przeszła dla 4 489 wspólnych zasobów w 14 językach. Osiem tekstów dotyczących edycji ARGUS lub przeniesionych z kodu jest dodatkowo w argus.xml. Ich zasoby bazowe i polskie porównano osobno. Formy liczb mnogich wdrożono ręcznie. Daty w panelach aplikacji używają polskiej kolejności dzień–miesiąc–rok.

Pierwszy przekład publicznego katalogu Miki przygotowano maszynowo z angielskiej wersji źródłowej. Ręcznie sprawdzono i poprawiono formy liczby mnogiej, wybrane kwestie modelu i logowania, onboarding, ostrzeżenia kopii zapasowej, próbki głosu, ustawienia osobowości i formatowanie dat. Automatyczna kompletność zasobów nie jest dowodem jakości języka każdego komunikatu w kontekście.

Przegląd literałów interfejsu objął bezpośrednie wywołania Compose Text, Toast i opisy dostępności. Dwa teksty w ustawieniach profilu połączeń przeniesiono do zasobów. Symbole, nazwy usług, adresy URL, polecenia i identyfikatory protokołów pozostają czytelne w oryginalnym zapisie. Na ekranie konfiguracji modelu w emulatorze potwierdzono polskie instrukcje i oryginalne nazwy dostawców, w tym chińskie marki. Wiele wewnętrznych wyjątków i promptów rdzenia ma oryginalny język. Błędy dostawcy, komunikaty systemu Android, treści witryn, surowe logi, część zasobów HTML, wtyczki oraz osobny komputerowy panel CLI mogą wyświetlać angielski lub chiński. Opisy przewodników i materiały repozytorium poza edycją aplikacji zachowują język upstream.

[Tłumaczenia values-pl](app/src/main/res/values-pl) · [Narzędzia kontroli zasobów](tools/i18n/README.md)
