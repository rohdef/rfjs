package dk.rohdef.rfsimplejs.ast2

import com.github.mpe85.grampa.createGrammar
import com.github.mpe85.grampa.parser.Parser
import dk.rohdef.rfsimplejs.ast2.statement.Identifier
import dk.rohdef.rfsimplejs.grammar.JavaScriptGrammar
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withTests
import io.kotest.matchers.shouldBe

@DisplayName("Identifiers")
class IdentifierTest : FunSpec({
    val grammar = JavaScriptGrammar::class.createGrammar()
    val parser = Parser(grammar)

    withTests(
        "first",
        "\$abe",
        "_yay",
        "æblegrød",
        "down19",
        "a_4_\$_what",
    ) {
        val result = parser.run(it)

        result.stackTop shouldBe Program(
            Identifier(it)
        )
    }
})