# Java2 Kviz

Kviz za jednog ili dva igrača (mrežna igra), projektni zadatak iz kolegija **Programiranje u Javi 2**.

Autor: **Ante Bubalo**

## Pokretanje

Potrebno: **JDK 25**. Maven nije potrebno instalirati (koristi se Maven Wrapper).

**IntelliJ IDEA:** *File → Open* → `pom.xml` → *Open as Project*. Run konfiguracije su već u mapi `.run`:

| Konfiguracija | Što pokreće |
|---|---|
| `Kviz - jedan igrac` | igra za jednog igrača |
| `Kviz - Igrac 1` | igrač 1 (ujedno i RMI poslužitelj za chat i popis igrača) |
| `Kviz - Igrac 2` | igrač 2 |

**Iz terminala** (svaki igrač u svom terminalu, redoslijed pokretanja nije bitan):

```bash
./mvnw javafx:run                            # jedan igrač
./mvnw javafx:run -Djavafx.args=PLAYER_1
./mvnw javafx:run -Djavafx.args=PLAYER_2
```

Testovi: `./mvnw verify`

Adresa i portovi su u `conf/app.conf`. Za igru na dva računala `host.name` postavi na IP adresu računala Igrača 1.

## Kako se igra

1. Pokreni oba igrača i upiši nadimak. U statusnoj traci piše „Protivnik je spojen“, a desno dolje je popis igrača koji su online.
2. **Bilo koji igrač** odabere *Igra → Nova igra* i s popisa igrača odabere suigrača. Oba igrača dobivaju ista pitanja.
3. Svaki igrač odabere odgovor. Rezultat se **ne prikazuje odmah**: kad odgovore oba igrača
   (ili istekne vrijeme), obojici se u isto vrijeme prikažu točan odgovor i bodovi.
4. Nakon 3 sekunde slijedi sljedeće pitanje. Na kraju se prikazuje pobjednik.
5. Chat i popis igrača na dnu ekrana rade prije, za vrijeme i nakon igre.

Bodovi: točan odgovor donosi 500 bodova i do 500 bodova za brzinu. Netočan odgovor ili isteklo vrijeme donose 0.

## Gdje je što (ishodi učenja)

| Ishod | Što je napravljeno | Gdje |
|---|---|---|
| I1–I3 | hijerarhija pitanja (`Question` → `MultipleChoiceQuestion`, `TrueFalseQuestion`), model igre s JavaFX properties, MVC, bindingi, CSS pseudo-klase | `model/`, `controller/`, `kviz.css` |
| I4 | mreža u virtualnim nitima (`ExecutorService`), učitavanje pitanja i dokumentacije kao JavaFX `Task`, chat i popis igrača osvježava `ScheduledService`, sinkronizirani RMI klijent i thread-safe kolekcije | `network/`, `rmi/`, `controller/` |
| I5 | spremanje i učitavanje igre serijalizacijom (`game/save.dat`), HTML dokumentacija refleksijom (`doc/documentation.html`) | `repository/GameStateRepository`, `documentation/` |
| I6 | jedna trajna TCP veza s ponovnim spajanjem i `ObjectInputFilter`; odabir suigrača s popisa igrača i chat preko RMI-ja koji se pronalazi JNDI-jem; konfiguracija preko JNDI-ja | `network/`, `rmi/`, `jndi/` |
| I7 | pitanja se čitaju SAX parserom; postavke igre se dinamički čitaju i zapisuju DOM-om (`xml/gameConfiguration.xml`) | `repository/`, `xml/` |

Datoteke koje aplikacija stvara pri radu (`game/`, `doc/`) nisu u repozitoriju.
