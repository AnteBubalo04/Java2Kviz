# Java2 Kviz

Kviz za jednog ili dva igrača, projektni zadatak iz kolegija **Programiranje u Javi 2**.

Autor: **Ante Bubalo**

## Pokretanje (IntelliJ IDEA)

Projekt koristi **JDK 25** i **JavaFX 25**. Maven nije potrebno instalirati (koristi se Maven Wrapper: `./mvnw javafx:run`). Run konfiguracije su već u mapi `.run`:

| Konfiguracija | Što pokreće |
|---|---|
| `Kviz - jedan igrac` | igra za jednog igrača (argument `SINGLE_PLAYER`) |
| `RMI server` | RMI registry s chat servisom (`hr.algebra.kviz.rmi.RmiServer`) |
| `Kviz - Igrac 1` | igrač 1 (argument `PLAYER_1`) |
| `Kviz - Igrac 2` | igrač 2 (argument `PLAYER_2`) |

Za igru u dvoje: pokreni **RMI server**, zatim **Igrača 1** i **Igrača 2**.
Igrač 1 klikne *Igra → Nova igra*: pitanja se šalju Igraču 2 i igra počinje kod oba igrača.

Portovi i adresa nalaze se u `conf/app.conf`. Za igru na dva računala `host.name` postavi na IP adresu drugog računala.

## Pravila

- Točan odgovor nosi 500 bodova i do 500 bodova bonusa za brzinu. Netočan odgovor ili isteklo vrijeme nose 0 bodova.
- U igri za dvoje sljedeće pitanje dolazi kad oba igrača odgovore ili kad istekne vrijeme.
- Spremanje i učitavanje igre postoje samo u igri za jednog igrača.

## Što je gdje (po ishodima učenja)

| Ishod | Gdje |
|---|---|
| **I1–I3** hijerarhija klasa, JavaFX, MVC | `Question` → `MultipleChoiceQuestion`, `TrueFalseQuestion`; model u `model`, prikaz u `MainScreen.fxml`, logika u `KvizMainController` i `GameUtils` |
| **I4** dretve i sinkronizacija | server dretva i dretva po klijentu (`KvizApplication`), učitavanje pitanja u novoj dretvi, `SaveTheLastGameMoveThread` / `ReadTheLastGameMoveThread` s `wait()` / `notifyAll()`, `Timeline` za odbrojavanje i osvježavanje, `Platform.runLater` |
| **I5** serijalizacija i dokumentacija | `GameUtils.saveGame` / `loadGame` (`game/save.dat`), `DocumentationUtils` (Reflection → `doc/documentation.html`) |
| **I6** mreža, RMI, JNDI | socketi u `KvizApplication` (šalju se `GameState` i `GameMove`), RMI chat u paketu `rmi`, JNDI čitanje `conf/app.conf` u `ConfigurationReader` |
| **I7** XML (DOM i SAX) | `XmlUtils` (DOM): potezi za replay u `xml/gameMoves.xml` s DTD provjerom i postavke u `xml/gameConfiguration.xml`; `QuestionUtils` (SAX): baza pitanja `questions.xml` |
