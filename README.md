# Pascal to Jasmin Compiler (STuPS / CoBa2025)

Ein Compiler, der Pascal-Quellcode in JVM-Bytecode uebersetzt. Der Compiler nutzt ANTLR 4 als Parser-Generator und erzeugt Jasmin-Assembler-Code, der anschliessend zu ausfuehrbaren Java-`.class`-Dateien assembliert wird.

## Features

- **Pascal-Compiler**: Uebersetzt Pascal-Programme in JVM-Bytecode
- **Typueberpruefung**: Semantische Analyse mit detaillierten Fehlermeldungen
- **Unterstuetzte Datentypen**: `integer`, `double`, `string`, `boolean`
- **Funktionen & Prozeduren**: Inklusive Rekursion und lokale Variablen
- **Kontrollstrukturen**: `if/then/else`, `while/do`, `begin/end`-Bloecke
- **Liveness-Analyse**: Datenflussanalyse zur Bestimmung der minimalen Registeranzahl
- **Konstantenpropagation**: Optimierungsanalyse fuer konstante Ausdruecke

## Voraussetzungen

- **Java JDK 8** oder hoeher
- Kein weiteres Setup noetig — Gradle Wrapper und Jasmin-Assembler sind im Repository enthalten

## Projekt bauen

```bash
# Linux / macOS
./gradlew build

# Windows
gradlew.bat build
```

## Verwendung

### Pascal-Programm kompilieren und ausfuehren

```bash
# Kompilieren (erzeugt .j und .class Dateien im output/ Verzeichnis)
./gradlew run --args="-compile MeinProgramm.pas"

# Erzeugten Bytecode ausfuehren
java -cp output/classes MeinProgramm
```

### Liveness-Analyse ausfuehren

Gibt die minimal benoetigte Anzahl an Registern aus:

```bash
./gradlew run --args="-liveness MeinProgramm.pas"
```

### Konstantenpropagation ausfuehren

Gibt den Zustand der Konstanten an jeder Zeile aus:

```bash
./gradlew run --args="-constants MeinProgramm.pas"
```

### Debug-Modus

```bash
./gradlew run --args="-debug -compile MeinProgramm.pas"
```

## Beispielprogramme

### Hello World

```pascal
program Test;
begin
  writeln(42)
end.
```

### Fibonacci (Rekursion)

```pascal
program Fibonacci;
function Fib(n: integer): integer;
begin
  if n > 0 then
    if n <= 2 then
      Fib := 1
    else
      Fib := Fib(n-1) + Fib(n-2)
  else
    Fib := 0
end;
begin
  writeln(Fib(10))
end.
```

### Funktionen und Prozeduren

```pascal
program FuncTest;

function Add(a, b: integer): integer;
begin
  Add := a + b
end;

procedure SetAndPrint(val: integer);
begin
  writeln(val)
end;

begin
  writeln(Add(3, 4));
  SetAndPrint(99)
end.
```

## Unterstuetzte Pascal-Syntax

| Kategorie | Elemente |
|---|---|
| **Datentypen** | `integer`, `double`, `string`, `boolean` |
| **Arithmetik** | `+`, `-`, `*`, `/`, `mod` |
| **Vergleich** | `=`, `<>`, `<`, `>`, `<=`, `>=` |
| **Logik** | `and`, `or`, `not` |
| **Zuweisung** | `:=` |
| **Kontrollfluss** | `if/then/else`, `while/do` |
| **Bloecke** | `begin/end` |
| **Ausgabe** | `writeln(ausdruck)` |
| **Kommentare** | `// Zeile`, `(* Block *)`, `{ Block }` |

## Projektstruktur

```
src/
├── main/
│   ├── antlr/
│   │   └── Pascal.g4                 # ANTLR-Grammatik
│   └── java/com/wiegand/luca/
│       ├── StupsCompiler.java        # Haupteinstiegspunkt (CLI)
│       ├── TypeCheckVisitor.java     # Semantische Analyse
│       ├── CodeGenVisitor.java       # Codeerzeugung (AST -> Jasmin)
│       ├── SymbolTable.java          # Symboltabelle
│       ├── JasminEmitter.java        # Jasmin-Ausgabe-Hilfsfunktionen
│       ├── LocalVarTable.java        # JVM-Variablen-Slot-Verwaltung
│       ├── ConstantPropagationAnalyzer.java
│       └── cfg/                      # Kontrollflussgraph-Analyse
│           ├── Instruction.java
│           ├── BasicBlock.java
│           ├── ControlFlowGraph.java
│           └── LivenessAnalyzer.java
└── test/
    └── java/com/wiegand/luca/       # JUnit-5-Tests

libs/
└── jasmin.jar                        # Jasmin-Assembler (mitgeliefert)

output/
├── jasmin/                           # Erzeugte .j Dateien
└── classes/                          # Erzeugte .class Dateien
```

## Kompilierungs-Pipeline

```
Pascal-Quellcode (.pas)
        │
        ▼
   ANTLR 4 Lexer/Parser (Pascal.g4)
        │
        ▼
   Parse Tree (AST)
        │
        ▼
   TypeCheckVisitor (Semantische Analyse)
        │
        ▼
   CodeGenVisitor (Codeerzeugung)
        │
        ▼
   Jasmin-Assembler (.j)
        │
        ▼
   jasmin.jar (Assemblierung)
        │
        ▼
   JVM-Bytecode (.class)
```

## Tests ausfuehren

```bash
# Alle Tests
./gradlew test

# Einzelne Testklasse
./gradlew test --tests "com.wiegand.luca.ArithmeticTest"

# Ausfuehrliche Ausgabe
./gradlew test --info
```

## Technologie-Stack

| Komponente | Technologie |
|---|---|
| Sprache | Java (JDK 8+) |
| Build-System | Gradle (Kotlin DSL) |
| Parser-Generator | ANTLR 4.13.2 |
| Assembler | Jasmin (mitgeliefert) |
| Test-Framework | JUnit 5 |
| Zielplattform | JVM-Bytecode |
