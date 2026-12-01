# RF Simple JS

RF Simple JS parses JavaScript into a simple abstract syntax tree (AST) for data extraction and analysis. It is not a fully compliant JavaScript parser and may accept invalid constructs.

## Installation

TBD.

## Versioning

Builds require Git history and Python 3. Stable releases use `vMAJOR.MINOR.PATCH` tags; subsequent commits produce prerelease versions. Conventional Commits select the next major (breaking change), minor (`feat`), or patch (`fix` or other commits) version. Before the first tag, the base version is `1.0.0`.

## Quickstart

```kotlin
import com.github.mpe85.grampa.createGrammar
import com.github.mpe85.grampa.parser.Parser
import dk.rohdef.rfsimplejs.grammar.JavaScriptGrammar

val grammar = JavaScriptGrammar::class.createGrammar()
val parser = Parser(grammar)
val result = parser.run("var answer = 42;")
val ast = result.stackTop
```

## Limitations

Classes, modules (`import`, `export`, etc.), and `do {} while (condition)` loops are not supported.

## Thanks

Personal thanks to Marco Perazzo, author of [Grampa](https://github.com/mpe85/grampa), for his assistance and advice.