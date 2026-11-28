package dk.rohdef.rfsimplejs.ast2

import com.github.mpe85.grampa.createGrammar
import com.github.mpe85.grampa.parser.Parser
import dk.rohdef.rfsimplejs.ast2.statement.*
import dk.rohdef.rfsimplejs.ast2.statement.binaryExpressions.ArithmeticExpression
import dk.rohdef.rfsimplejs.ast2.statement.binaryExpressions.LogicExpression
import dk.rohdef.rfsimplejs.ast2.statement.literals.Boolean
import dk.rohdef.rfsimplejs.ast2.statement.literals.Number
import dk.rohdef.rfsimplejs.ast2.statement.literals.StringLiteral
import dk.rohdef.rfsimplejs.ast2.statement.logic.ForStatement
import dk.rohdef.rfsimplejs.ast2.statement.logic.IfStatement
import dk.rohdef.rfsimplejs.ast2.statement.logic.TernaryExpression
import dk.rohdef.rfsimplejs.ast2.statement.logic.WhileStatement
import dk.rohdef.rfsimplejs.grammar.JavaScriptGrammar
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@DisplayName("Logic expressions")
class LogicExpressionTest : FunSpec({
    val grammar = JavaScriptGrammar::class.createGrammar()
    val parser = Parser(grammar)

    context("ternary") {
        test("simple") {
            val code = "true ? 1 : 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                TernaryExpression(
                    Boolean.True,
                    Number.SimpleNumber.IntegerNumber(1),
                    Number.SimpleNumber.IntegerNumber(2),
                ),
            )
        }

        test("multiline") {
            val code = """
                (true
                    ? ''
                    : '')
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                EnclosedExpression(
                    TernaryExpression(
                        Boolean.True,
                        StringLiteral(""),
                        StringLiteral(""),
                    ),
                ),
            )
        }

        test("utilize a bit") {
            val code = "a === b ? foo : '2'"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                TernaryExpression(
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Identifier("foo"),
                    StringLiteral("2"),
                ),
            )
        }

        test("utilize a lot") {
            val code = "(a === b?list[1]:list[0]) > 42 ? (foo?a:'3') : '2'"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                TernaryExpression(
                    LogicExpression.GreaterThan(
                        EnclosedExpression(
                            TernaryExpression(
                                LogicExpression.NonCoercingEquals(
                                    Identifier("a"),
                                    Identifier("b"),
                                ),
                                ArrayReference(
                                    Identifier("list"),
                                    Number.SimpleNumber.IntegerNumber(1),
                                ),
                                ArrayReference(
                                    Identifier("list"),
                                    Number.SimpleNumber.IntegerNumber(0),
                                ),
                            ),
                        ),
                        Number.SimpleNumber.IntegerNumber(42),
                    ),
                    EnclosedExpression(
                        TernaryExpression(
                            Identifier("foo"),
                            Identifier("a"),
                            StringLiteral("3"),
                        ),
                    ),
                    StringLiteral("2"),
                ),
            )
        }
    }

    context("if") {
        test("simple") {
            val code = "if (true) 1 else 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    Boolean.True,
                    Number.SimpleNumber.IntegerNumber(1),
                    Number.SimpleNumber.IntegerNumber(2),
                ),
            )
        }

        test("simple with semicolons") {
            val code = "if(true) a; else b;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    Boolean.True,
                    Identifier("a"),
                    Identifier("b"),
                ),
            )
        }

        test("utilize a bit") {
            val code = "if (a === b) foo else '2'"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Identifier("foo"),
                    StringLiteral("2"),
                ),
            )
        }

        test("utilize a lot") {
            val code = "if ((a === b ? list[1] : list[0]) > 42) if (foo) a else '3' else '2'"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    LogicExpression.GreaterThan(
                        EnclosedExpression(
                            TernaryExpression(
                                LogicExpression.NonCoercingEquals(
                                    Identifier("a"),
                                    Identifier("b"),
                                ),
                                ArrayReference(
                                    Identifier("list"),
                                    Number.SimpleNumber.IntegerNumber(1),
                                ),
                                ArrayReference(
                                    Identifier("list"),
                                    Number.SimpleNumber.IntegerNumber(0),
                                ),
                            ),
                        ),
                        Number.SimpleNumber.IntegerNumber(42),
                    ),
                    IfStatement(
                        Identifier("foo"),
                        Identifier("a"),
                        StringLiteral("3"),
                    ),
                    StringLiteral("2"),
                ),
            )
        }

        test("simple without else") {
            val code = "if (true) 1"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    Boolean.True,
                    Number.SimpleNumber.IntegerNumber(1),
                ),
            )
        }

        test("utilize a bit without else") {
            val code = "if (a === b) foo"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Identifier("foo"),
                ),
            )
        }

        test("then block without else") {
            val code = "if (a === b) { foo }"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    BlockStatement(
                        Identifier("foo"),
                    ),
                ),
            )
        }

        test("empty then block without else") {
            val code = "if (true) {}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    Boolean.True,
                    BlockStatement(),
                ),
            )
        }

        test("newline before disjunction in condition") {
            val code = """
                if(foo
                   || bar){}
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    LogicExpression.LogicalOr(
                        Identifier("foo"),
                        Identifier("bar"),
                    ),
                    BlockStatement(),
                ),
            )
        }

        test("newline before conjunction in condition") {
            val code = """
                if(foo
                   && bar){}
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    LogicExpression.LogicalAnd(
                        Identifier("foo"),
                        Identifier("bar"),
                    ),
                    BlockStatement(),
                ),
            )
        }

        test("then block and else statement") {
            val code = "if (true) { 1 } else 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    Boolean.True,
                    BlockStatement(
                        Number.SimpleNumber.IntegerNumber(1),
                    ),
                    Number.SimpleNumber.IntegerNumber(2),
                ),
            )
        }

        test("then statement and else block") {
            val code = "if (true) 1 else { 2 }"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    Boolean.True,
                    Number.SimpleNumber.IntegerNumber(1),
                    BlockStatement(
                        Number.SimpleNumber.IntegerNumber(2),
                    ),
                ),
            )
        }

        test("then block and else block") {
            val code = "if (a === b) { foo } else { '2' }"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    BlockStatement(
                        Identifier("foo"),
                    ),
                    BlockStatement(
                        StringLiteral("2"),
                    ),
                ),
            )
        }

        test("empty then block and empty else block") {
            val code = "if (true) {} else {}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    Boolean.True,
                    BlockStatement(),
                    BlockStatement(),
                ),
            )
        }

        test("multiple statements in then and else blocks") {
            val code = """
                if (a === b) {
                    foo;
                    1;
                } else {
                    '2';
                    bar;
                }
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    BlockStatement(
                        Identifier("foo"),
                        Number.SimpleNumber.IntegerNumber(1),
                    ),
                    BlockStatement(
                        StringLiteral("2"),
                        Identifier("bar"),
                    ),
                ),
            )
        }
    }

    context("for") {
        test("simple") {
            val code = "for (let i = 0; i < 10; i = i + 1) foo"
//            val code = "for (let i = 0; i < 10; i = i + 1) foo"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ForStatement(
                    Declaration.Let(
                        Identifier("i") to Number.SimpleNumber.IntegerNumber(0),
                    ),
                    LogicExpression.LessThan(
                        Identifier("i"),
                        Number.SimpleNumber.IntegerNumber(10),
                    ),
                    Assignment(
                        Identifier("i"),
                        ArithmeticExpression.Addition(
                            Identifier("i"),
                            Number.SimpleNumber.IntegerNumber(1),
                        ),
                    ),
                    Identifier("foo"),
                ),
            )
        }

        test("utilize a bit") {
            val code = "for (a = 0; a === b; a++) foo"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ForStatement(
                    Assignment(
                        Identifier("a"),
                        Number.SimpleNumber.IntegerNumber(0),
                    ),
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    PostfixExpression.Increment(
                        Identifier("a"),
                    ),
                    Identifier("foo"),
                ),
            )
        }

        test("utilize a lot") {
            val code = "for ((a === b ? list[1] : list[0]) > 42; foo; a = a + 1) for (foo; a; b) a"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ForStatement(
                    LogicExpression.GreaterThan(
                        EnclosedExpression(
                            TernaryExpression(
                                LogicExpression.NonCoercingEquals(
                                    Identifier("a"),
                                    Identifier("b"),
                                ),
                                ArrayReference(
                                    Identifier("list"),
                                    Number.SimpleNumber.IntegerNumber(1),
                                ),
                                ArrayReference(
                                    Identifier("list"),
                                    Number.SimpleNumber.IntegerNumber(0),
                                ),
                            ),
                        ),
                        Number.SimpleNumber.IntegerNumber(42),
                    ),
                    Identifier("foo"),
                    Assignment(
                        Identifier("a"),
                        ArithmeticExpression.Addition(
                            Identifier("a"),
                            Number.SimpleNumber.IntegerNumber(1),
                        ),
                    ),
                    ForStatement(
                        Identifier("foo"),
                        Identifier("a"),
                        Identifier("b"),
                        Identifier("a"),
                    ),
                ),
            )
        }

        test("block") {
            val code = "for (a = 0; a === b; a = a + 1) { foo }"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ForStatement(
                    Assignment(
                        Identifier("a"),
                        Number.SimpleNumber.IntegerNumber(0),
                    ),
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Assignment(
                        Identifier("a"),
                        ArithmeticExpression.Addition(
                            Identifier("a"),
                            Number.SimpleNumber.IntegerNumber(1),
                        ),
                    ),
                    BlockStatement(
                        Identifier("foo"),
                    ),
                ),
            )
        }

        test("empty block") {
            val code = "for (;;) {}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ForStatement(
                    BlockStatement(),
                    Boolean.True,
                    BlockStatement(),
                    BlockStatement(),
                ),
            )
        }

        test("multiple statements in block") {
            val code = """
                for (a = 0; a === b; a = a + 1) {
                    foo;
                    1;
                }
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ForStatement(
                    Assignment(
                        Identifier("a"),
                        Number.SimpleNumber.IntegerNumber(0),
                    ),
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Assignment(
                        Identifier("a"),
                        ArithmeticExpression.Addition(
                            Identifier("a"),
                            Number.SimpleNumber.IntegerNumber(1),
                        ),
                    ),
                    BlockStatement(
                        Identifier("foo"),
                        Number.SimpleNumber.IntegerNumber(1),
                    ),
                ),
            )
        }

        test("multiple initiations") {
            val code = "for (a=42, b=11; a>b; b++) {}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ForStatement(
                    BlockStatement(
                        Assignment(
                            Identifier("a"),
                            Number.SimpleNumber.IntegerNumber(42),
                        ),
                        Assignment(
                            Identifier("b"),
                            Number.SimpleNumber.IntegerNumber(11),
                        ),
                    ),
                    LogicExpression.GreaterThan(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    PostfixExpression.Increment(
                        Identifier("b"),
                    ),
                    BlockStatement(),
                ),
            )
        }

        test("multiple mutations") {
            val code = "for (a=300; a>b; b++, a--) {}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ForStatement(
                    Assignment(
                        Identifier("a"),
                        Number.SimpleNumber.IntegerNumber(300),
                    ),
                    LogicExpression.GreaterThan(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    BlockStatement(
                        PostfixExpression.Increment(
                            Identifier("b"),
                        ),
                        PostfixExpression.Decrement(
                            Identifier("a"),
                        ),
                    ),
                    BlockStatement(),
                ),
            )
        }
    }

    context("while") {
        test("simple") {
            val code = "while (true) 1"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                WhileStatement(
                    Boolean.True,
                    Number.SimpleNumber.IntegerNumber(1),
                ),
            )
        }

        test("utilize a bit") {
            val code = "while (a === b) foo"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                WhileStatement(
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Identifier("foo"),
                ),
            )
        }

        test("utilize a lot") {
            val code = "while ((a === b ? list[1] : list[0]) > 42) while (foo) a"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                WhileStatement(
                    LogicExpression.GreaterThan(
                        EnclosedExpression(
                            TernaryExpression(
                                LogicExpression.NonCoercingEquals(
                                    Identifier("a"),
                                    Identifier("b"),
                                ),
                                ArrayReference(
                                    Identifier("list"),
                                    Number.SimpleNumber.IntegerNumber(1),
                                ),
                                ArrayReference(
                                    Identifier("list"),
                                    Number.SimpleNumber.IntegerNumber(0),
                                ),
                            ),
                        ),
                        Number.SimpleNumber.IntegerNumber(42),
                    ),
                    WhileStatement(
                        Identifier("foo"),
                        Identifier("a"),
                    ),
                ),
            )
        }

        test("block") {
            val code = "while (a === b) { foo }"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                WhileStatement(
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    BlockStatement(
                        Identifier("foo"),
                    ),
                ),
            )
        }

        test("empty block") {
            val code = "while (true) {}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                WhileStatement(
                    Boolean.True,
                    BlockStatement(),
                ),
            )
        }

        test("multiple statements in block") {
            val code = """
                while (a === b) {
                    foo;
                    1;
                }
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                WhileStatement(
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    BlockStatement(
                        Identifier("foo"),
                        Number.SimpleNumber.IntegerNumber(1),
                    ),
                ),
            )
        }
    }

    xcontext("do while") {
    }
})