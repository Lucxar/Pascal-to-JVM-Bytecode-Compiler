# Compilerbau Freischuss Phase 2 

## Phase 2 - Luca Wiegand - 3210431

---

## Tools / Versionen

* Java (JDK 21)
* ANTLR 4.13.2
*  Gradle (Kotlin DSL)

## Befehle

Da ich Gradle als build tool verwendet habe, sind hier unten noch einmal die wichtigsten Befehle aufgefuehrt, damit das Projekt erfolgreich gestartet werden kann.

### Grammatik-Generierung
Dieser Befehl erzeugt die notwendigen Java-Klassen aus den ANTLR-Grammatikdateien (*.g4):
```bash
./gradlew generateGrammarSource
```

### Build-Prozess
Um das Projekt vollständig zu bereinigen und neu zu übersetzen:
```bash
./gradlew clean build
```

### Compiler-Ausführung

Die Ausführung erfolgt über Gradle mit der Übergabe der Quelldatei und ist angelehnt an den im Aufgabenblatt beschriebenden Befehl:
```bash
./gradlew run --args="-compile <Filename.pas>"
```

#### Alternativ 
Alternativ ueber Java nach dem Build.
Erfordert einen korrekt gesetzten Classpath (inkl. ANTLR-Runtime):

```bash
java -cp "build/classes/java/main:build/resources/main:antlr-4.13.2-complete.jar" com.wiegand.luca.StupsCompiler -compile <Filename.pas>
```


