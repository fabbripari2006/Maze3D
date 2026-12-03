# Maze3D

Videogioco di labirinto 3D in prima persona, scritto in Java per il corso PAJC (UNIBS).
Ogni giocatore parte in un angolo del labirinto e deve raggiungere il proprio tesoro, che si trova nella parte opposta. Vince chi ci arriva per primo.

## Stato del progetto

| Parte | Stato |
|---|---|
| Modello di gioco (labirinto, giocatori, collisioni, vittoria) | completo, con test |
| Client single-player (raycasting 3D in Swing, minimappa) | completo |
| Codifica del labirinto e protocollo di rete | completo, con test |
| Server multiplayer (socket, gestione partite) | da fare |
| Client multiplayer (connessione al server) | da fare |

## Requisiti

- Java 17
- Maven 3.x

## Struttura

Progetto Maven multi-modulo, package base `it.unibs.pajc.maze`.

```
maze3d
├── common   modello di gioco e protocollo di rete (condiviso)
│   ├── model   Maze, Cell, Direction, MazeGenerator, Game, Player, PlayerInput, Collision
│   └── net     MazeEncoder, Protocol, Message e i messaggi
├── server   applicazione server (maze-server.jar)
└── client   applicazione client con interfaccia Swing (maze-client.jar)
```

Il modulo `common` non dipende da nessun altro modulo. `net` usa `model`, mai il contrario.

## Compilare, testare, avviare

```
mvn clean package        compila, esegue i test e crea i jar
mvn test                 solo i test
java -jar client/target/maze-client.jar
java -jar server/target/maze-server.jar
```

## Come si gioca

| Tasto | Azione |
|---|---|
| W / S | avanti / indietro |
| A / D | spostamento laterale sinistra / destra |
| Freccia sinistra / destra | rotazione |
| M | mostra o nasconde la minimappa |

Dal menu iniziale si scelgono righe e colonne del labirinto (da 2 a 50) e si avvia la partita single-player.

## Regole

- Il labirinto è perfetto: ogni cella è raggiungibile e c'è un solo percorso tra due celle (generato con DFS ricorsiva con stack).
- Il giocatore parte nel quadrante in alto a sinistra, il tesoro è nel quadrante opposto (in basso a destra).
- Si vince entrando nella cella del tesoro. Quando c'è un vincitore la partita finisce e nessuno si muove più.
- Il movimento e le collisioni sono calcolati da `Game`, che limita tempo trascorso e input a valori sicuri.

## Codifica del labirinto

Il labirinto viaggia in rete come una stringa, con **una cifra esadecimale maiuscola per ogni cella**.
La cifra è la somma dei valori dei muri presenti:

| Muro | Valore |
|---|---|
| nord | 1 |
| est | 2 |
| sud | 4 |
| ovest | 8 |

Le celle sono scritte **riga per riga**, da sinistra a destra e dall'alto in basso, quindi la stringa è lunga `larghezza × altezza`. Larghezza e altezza non sono nella stringa: viaggiano accanto, nel messaggio `MAZE`.

Esempi:

| Labirinto | Stringa |
|---|---|
| 1x1 chiuso | `F` |
| 2x1 con il muro tra le due celle aperto | `D7` |
| 2x2 completamente aperto | `93C6` |

Per verificare un valore: `1101` in binario (13, cioè `D`) significa muri nord, sud e ovest presenti e muro est assente.

`MazeEncoder.encode` trasforma un `Maze` in stringa, `MazeEncoder.decode(stringa, larghezza, altezza)` lo ricostruisce. La decodifica lancia `IllegalArgumentException` se la lunghezza non torna o se c'è un carattere non esadecimale.

## Protocollo di rete

Protocollo **testuale a righe** (codifica UTF-8):

- un messaggio è una riga, terminata da a capo;
- la prima parola è il comando, in maiuscolo;
- i parametri seguono, separati da spazi (più spazi o tab consecutivi contano come uno);
- i numeri decimali usano sempre il punto (`2.5`), mai la virgola;
- gli id dei giocatori non possono contenere spazi, tab o a capo.

Nel codice ogni messaggio è un `record` che implementa l'interfaccia `Message`.
`Protocol.serialize(msg)` produce la riga, `Protocol.parse(riga)` la riconverte in messaggio e lancia `IllegalArgumentException` se la riga non è valida.

### Messaggi dal client al server

| Comando | Parametri | Significato |
|---|---|---|
| `HELLO` | `id` | il giocatore si presenta |
| `INPUT` | `forward strafe turn` | stato dei comandi, ciascun valore tra -1 e 1 |
| `BYE` | (nessuno) | il giocatore si disconnette |

Esempio: `INPUT 1.0 0.0 -1.0` (avanti e rotazione a sinistra).

### Messaggi dal server al client

| Comando | Parametri | Significato |
|---|---|---|
| `WELCOME` | `id` | id assegnato al giocatore |
| `MAZE` | `dati larghezza altezza` | labirinto codificato come sopra |
| `SETUP` | `x y angolo tesoroX tesoroY` | posizione e angolo di partenza, cella del tesoro del giocatore |
| `STATE` | `n` seguito da `n` gruppi `id x y angolo` | posizione di tutti i giocatori |
| `WINNER` | `id` | la partita è finita, vince `id` |
| `ERROR` | `testo` | comando non valido; il testo può contenere spazi |

Esempi:

```
MAZE 93C6 2 2
SETUP 0.5 0.5 0.0 1 1
STATE 2 anna 1.5 2.5 0.0 luca 3.5 1.5 3.14
STATE 0
WINNER anna
ERROR comando non riconosciuto
```

Il tesoro viene inviato solo nel `SETUP` del proprio giocatore e non compare mai in `STATE`, perché è privato.

### Sequenza di connessione prevista

1. Il client si connette e invia `HELLO id`.
2. Il server risponde con `WELCOME id`, `MAZE ...` e `SETUP ...`.
3. Durante la partita il client invia `INPUT` e il server invia `STATE` a intervalli regolari.
4. Quando un giocatore raggiunge il tesoro il server invia `WINNER id` a tutti.
5. Il client chiude con `BYE`.

Il server è l'unico a calcolare il movimento: i client mandano solo i comandi e disegnano ciò che il server comunica.

### Righe non valide

`parse` rifiuta con `IllegalArgumentException`:

- riga `null`, vuota o fatta di soli spazi;
- comando sconosciuto (i comandi distinguono maiuscole e minuscole);
- numero di parole diverso da quello previsto;
- numeri non validi (testo, virgola decimale, decimale al posto di un intero);
- dimensioni del labirinto minori di 1, coordinate negative;
- `STATE` con numero di giocatori negativo o non coerente con i dati;
- id non valido.

## Test

I test sono JUnit 5 e si trovano accanto ai sorgenti, nelle cartelle `src/test`:

| Classe | Cosa verifica |
|---|---|
| `MazeTest`, `MazeGeneratorTest` | muri, generazione, raggiungibilità, labirinto perfetto |
| `CollisionTest`, `PlayerTest`, `GameTest` | collisioni, angoli, spawn, movimento, vittoria |
| `MazeEncoderTest` | codifica e decodifica, errori, giro completo su molti labirinti |
| `ProtocolTest` | righe prodotte e lette, righe non valide, giro completo di ogni messaggio |
| `InputHandlerTest`, `RaycasterTest` | tasti, normalizzazione diagonale, raggi e distanze |