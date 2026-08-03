# ANTLR Docker Environment

Docker environment for [ANTLR 4](https://www.antlr.org) (ANother Tool for
Language Recognition), a powerful parser generator for reading, processing,
and translating structured text.

The image bundles a JDK, the ANTLR "complete" jar, and two convenience
commands — `antlr4` (the generator) and `grun` (the TestRig) — so you can go
from a `.g4` grammar to a running parser in seconds.

## Getting Started

### 1. Build and start the container

```bash
docker compose up -d --build
```

### 2. Enter the container

```bash
docker compose exec antlr bash
```

### 3. Run the example

```bash
cd /workspace/examples

# Generate the Java lexer + parser from the grammar
antlr4 Expr.g4

# Compile the generated code
javac Expr*.java

# Parse the sample input and print the parse tree (text form)
grun Expr prog -tree input.txt
```

Output:
```
(prog (stat (expr (expr x)) ...) ...)
```

Try the token stream instead:
```bash
grun Expr prog -tokens input.txt
```

### 4. Stop the container

```bash
docker compose down
```

## For Students

Create your own folder inside `workspace/examples/` with your name or project:

```
workspace
├── juan
│   └── Json.g4
├── maria
│   └── Calc.g4
└── proyecto1
    └── MiniLang.g4
```

Inside the container, navigate to your folder and follow the same three steps:

```bash
cd /workspace/examples/tu-carpeta
antlr4 MiGramatica.g4
javac MiGramatica*.java
grun MiGramatica startRule -tree input.txt
```

> `startRule` is the name of the top-level **parser rule** you want to start
> parsing from (e.g. `prog` in the example grammar).

## Useful ANTLR Commands

| Command | Description |
|---------|-------------|
| `antlr4 File.g4` | Generate the Java lexer + parser |
| `antlr4 -visitor File.g4` | Also generate a visitor base class |
| `antlr4 -listener File.g4` | Generate a listener base class (on by default) |
| `antlr4 -Dlanguage=Python3 File.g4` | Generate a parser in another target language |
| `antlr4 -o gen File.g4` | Write generated files into `gen/` |
| `grun Grammar rule -tree file` | Parse `file` and print the parse tree as text |
| `grun Grammar rule -tokens file` | Print the token stream |
| `grun Grammar rule` | Read input from stdin (end with `Ctrl-D`) |

> Note: `grun`'s `-gui` option opens a graphical tree viewer, which needs a
> display and won't work in this headless container. Use `-tree` for a text
> version instead.

## Other Target Languages

The `-Dlanguage=` flag makes ANTLR emit a parser for a language other than
Java (Python3, JavaScript, TypeScript, Go, C++, C#, ...). You'll still run the
`antlr4` generator with the JDK in this container, but you compile/run the
generated code with that language's own runtime, which you'd add on top of
this image.

## File Structure

```
antlr-docker/
├── Dockerfile
├── docker-compose.yml
├── README.md
├── .gitignore
├── bin/
│   ├── antlr4          # wrapper for the ANTLR generator
│   └── grun            # wrapper for the TestRig
└── workspace/
    └── examples/
        ├── Expr.g4     # example arithmetic grammar
        └── input.txt   # sample input to parse
```

## Notes

- Generated files (`Expr*.java`, `*.tokens`, `*.interp`, `*.class`) are
  excluded from git — regenerate them with `antlr4`.
- Only commit your `.g4` grammar source files (and any hand-written driver
  code, like a `Main.java` or a visitor implementation).
- `CLASSPATH` is preconfigured inside the container so `javac`/`java` can find
  the ANTLR runtime without any extra flags.
