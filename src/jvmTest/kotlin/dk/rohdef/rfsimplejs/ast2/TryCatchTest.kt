package dk.rohdef.rfsimplejs.ast2

import arrow.core.Some
import com.github.mpe85.grampa.createGrammar
import com.github.mpe85.grampa.parser.Parser
import dk.rohdef.rfsimplejs.ast2.statement.BlockStatement
import dk.rohdef.rfsimplejs.ast2.statement.ChainedCall
import dk.rohdef.rfsimplejs.ast2.statement.FunctionCall
import dk.rohdef.rfsimplejs.ast2.statement.Identifier
import dk.rohdef.rfsimplejs.ast2.statement.logic.TryCatch
import dk.rohdef.rfsimplejs.grammar.JavaScriptGrammar
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@DisplayName("Try-catch statements")
class TryCatchTest : FunSpec({
    val grammar = JavaScriptGrammar::class.createGrammar()
    val parser = Parser(grammar)

    context("try-catch") {
        test("compact with parameter and empty catch block") {
            val code = "try{ nyt.foo(); }catch(x){}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                TryCatch(
                    BlockStatement(
                        ChainedCall(
                            Identifier("nyt"),
                            FunctionCall(Identifier("foo")),
                        ),
                    ),
                    Identifier("x"),
                    BlockStatement(),
                ),
            )
        }

        test("spaced with statements in try and catch blocks") {
            val code = """
                try {
                    foo();
                } catch (e) {
                    bar();
                }
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                TryCatch(
                    BlockStatement(
                        FunctionCall(Identifier("foo")),
                    ),
                    Identifier("e"),
                    BlockStatement(
                        FunctionCall(Identifier("bar")),
                    ),
                ),
            )
        }

        test("catch without parameter") {
            val code = """
                try {
                    doWork();
                } catch {
                    handleError();
                }
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                TryCatch(
                    BlockStatement(
                        FunctionCall(Identifier("doWork")),
                    ),
                    BlockStatement(
                        FunctionCall(Identifier("handleError")),
                    ),
                ),
            )
        }
    }

    context("try-catch-finally") {
        test("with try, catch, and finally blocks") {
            val code = """
                try {
                    foo();
                } catch (e) {
                    bar();
                } finally {
                    cleanup();
                }
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                TryCatch(
                    BlockStatement(
                        FunctionCall(Identifier("foo")),
                    ),
                    Some(Identifier("e")),
                    BlockStatement(
                        FunctionCall(Identifier("bar")),
                    ),
                    BlockStatement(
                        FunctionCall(Identifier("cleanup")),
                    ),
                ),
            )
        }
    }

    context("try-finally") {
        test("without catch clause") {
            val code = """
                try {
                    open();
                } finally {
                    close();
                }
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                TryCatch(
                    tryBlock = BlockStatement(
                        FunctionCall(Identifier("open")),
                    ),
                    finallyBlock = BlockStatement(
                        FunctionCall(Identifier("close")),
                    ),
                ),
            )
        }
    }

    context("toCode") {
        test("try-catch with parameter") {
            val statement = TryCatch(
                BlockStatement(
                    FunctionCall(Identifier("foo")),
                ),
                Identifier("e"),
                BlockStatement(
                    FunctionCall(Identifier("bar")),
                ),
            )

            statement.toCode() shouldBe """
                try {
                    foo()
                } catch (e) {
                    bar()
                } finally {
                    
                }
            """.trimIndent()
        }
    }
})
