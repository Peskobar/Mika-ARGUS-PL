# CG-04 — ZERO EXTRA COST: domknięcie ścieżek i granicy zgody

Właściciel: ChatGPT. Status: READY (zadanie wyznaczone, implementacja jeszcze nie rozpoczęta).
Baza: 711cdfd80b2dc1155e21e393d86234c304aa1b82.
Jedyny tor zapisu: chatgpt/argus-next. Kontynuacja CG-01/02/03, nie nowy projekt.
Źródła: ZERO-EXTRA-COST-CG03.md, CHATGPT-FOLLOWUP.md, EVIDENCE.md B01–B07, DECISIONS.md ADR 4.

## Cel
Kontrola nieautoryzowanych wywołań kosztowych poza konwersacją, bez fałszywej gwarancji darmowości. Użytkownik, nie agent, nadaje zgodę. Zachować polski UX, lokalne STT/TTS, kompatybilność i dotychczasowe mechanizmy.

## Kolejność
1. Odbiór CG-03: sprawdzić aktualne sygnatury i wywołania, ryzyko regresji OAuth, fallback, konfiguracji i importu. Uruchomić istniejące testy integracyjne, jeżeli środowisko pozwala; brak środowiska raportować jako BLOCKED. Nie maskować usterek kolejną warstwą.
2. Granica zgody: prześledzić selfConfig, selfOperate, accessibility i systemową autoryzację człowieka. Wykorzystać istniejące mechanizmy potwierdzania; ocenić systemowe uwierzytelnienie urządzenia. Nie uznawać samego przycisku w UI ani FLAG_SECURE za dowód obecności człowieka. Bez możliwości weryfikacji pozostawić zakres oznaczony PARTIAL.
3. Inwentaryzacja rzeczywistych wywołań: probe, DecisionSettings/Jev, grounding i wyszukiwanie, TTS, STT, realtime/WebSocket, obraz/wideo, post-run, harmonogram, MCP, plugins i ruch przeglądarki. Dla każdej ścieżki: fabryka -> adapter -> transport -> tożsamość/endpoint -> aktualna bramka -> test. Rozróżnić katalog/logowanie od inferencji, lokalny silnik od usługi zdalnej.
4. Wdrożyć małe, testowalne pakiety rozszerzające istniejącą zgodę CG-03 na kolejne rzeczywiste ścieżki. Zakres powinien rozróżniać funkcję, konto/poświadczenia, model, endpoint i opcje wpływające na opłatę. Brak zgody albo nieznany zakres = odmowa w chronionej ścieżce. Nie zakładać, że OAuth lub LAN oznacza darmowy ruch. Preferować bezpłatne lokalne silniki, nie ograniczać ich bez przyczyny. Nie kopiować implementacji bramki per adapter.
5. Ustalić bezpieczną obsługę odświeżenia OAuth tego samego konta; nie przenosić zgody na inne konto i nie osłabiać obecnego zachowania, jeśli nie można wiarygodnie rozpoznać tożsamości. Wprowadzić jednoznaczny polski komunikat odmowy.
6. Zbadać niezależne granice MCP, wtyczek i skryptów. Jeśli nie da się egzekwować polityki na ich ruchu, opisać ograniczenie i jawny tryb ścisły odcinający niekontrolowaną ścieżkę. Nie udawać izolacji jądra przez PRoot.
7. Udokumentować kolejne pakiety oraz pozostały zakres rezerwacji budżetu, trwałego UsageLedger i nieznanego zużycia; nie utożsamiać tokenów z pieniędzmi.

## Testy i warunki odbioru
- Syntetyczne konta, lokalne serwery testowe: 0 niedozwolonych żądań w każdej deklarowanej jako chroniona ścieżce, również retry, redirect i fallback.
- Zatwierdzony zakres działa, cofnięcie zgody blokuje kolejne wywołania, zmiana konta/modelu/adresu/funkcji nie dziedziczy zgody. Już wysłane żądanie może być rozliczone.
- Lokalna mowa działa bez konieczności zgody na płatne API. Nowa instalacja i import nie dziedziczą zgód.
- Test odmowy samodzielnego nadania zgody przez agenta, o ile możliwy na kontrolowanym Androidzie. Wynik nieznany nie jest PASS.
- Testy JVM, Gradle i Android rozliczać osobno; żadnych prawdziwych płatnych wywołań. Wynik pełnej kompilacji i fizycznego S23 osobno.
- Zachować main, codex/argus-next i hydrogen/argus-next. Bez publikowania APK, zmiany klucza release i danych użytkownika.
- Wynik: CG-04-RESULT.md z macierzą pokrycia, commitami, rzeczywistymi testami, ograniczeniami i statusem PASS/PARTIAL/BLOCKED per ścieżka. Bez deklaracji pełnego ZERO EXTRA COST przed zamknięciem wszystkich granic.

REUSE FIRST / EVIDENCE FIRST / VH+ / brak dodatkowych wydatków.
