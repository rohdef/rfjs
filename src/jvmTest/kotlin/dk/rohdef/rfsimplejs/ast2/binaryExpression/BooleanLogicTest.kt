package dk.rohdef.rfsimplejs.ast2.binaryExpression

import com.github.mpe85.grampa.createGrammar
import com.github.mpe85.grampa.parser.Parser
import dk.rohdef.rfsimplejs.ast2.Program
import dk.rohdef.rfsimplejs.ast2.statement.ArrayReference
import dk.rohdef.rfsimplejs.ast2.statement.Assignment
import dk.rohdef.rfsimplejs.ast2.statement.EnclosedExpression
import dk.rohdef.rfsimplejs.ast2.statement.Identifier
import dk.rohdef.rfsimplejs.ast2.statement.PrefixExpression
import dk.rohdef.rfsimplejs.ast2.statement.binaryExpressions.ArithmeticExpression
import dk.rohdef.rfsimplejs.ast2.statement.binaryExpressions.LogicExpression
import dk.rohdef.rfsimplejs.ast2.statement.literals.*
import dk.rohdef.rfsimplejs.ast2.statement.literals.Boolean
import dk.rohdef.rfsimplejs.ast2.statement.literals.Number
import dk.rohdef.rfsimplejs.grammar.JavaScriptGrammar
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@DisplayName("Boolean logic")
class BooleanLogicTest : FunSpec({
    val grammar = JavaScriptGrammar::class.createGrammar()
    val parser = Parser(grammar)

    context("equals `==`") {
        test("compares two numbers") {
            val code = "1 == 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.Equals(
                    Number.SimpleNumber.IntegerNumber(1),
                    Number.SimpleNumber.IntegerNumber(2),
                ),
            )
        }

        test("compares boolean and string") {
            val code = "true == \"false\";"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.Equals(
                    Boolean.True,
                    StringLiteral("false"),
                ),
            )
        }

        test("compares array and object") {
            val code = "[]=={}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.Equals(
                    ArrayLiteral(),
                    ObjectLiteral(),
                ),
            )
        }

        test("compares with negative number") {
            val code = "3==-9"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.Equals(
                    Number.SimpleNumber.IntegerNumber(3),
                    PrefixExpression.Minus(
                        Number.SimpleNumber.IntegerNumber(9),
                    ),
                ),
            )
        }

        test("with odd whitespaces") {
            val code = "29.5   \t==   \n19;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.Equals(
                    Number.SimpleNumber.DecimalNumber("29.5".toBigDecimal()),
                    Number.SimpleNumber.IntegerNumber(19),
                ),
            )
        }

        test("associates to the right") {
            val code = "a == b == c"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.Equals(
                    LogicExpression.Equals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Identifier("c"),
                ),
            )
        }
    }

    context("non-coercing equals `===`") {
        test("compares two numbers") {
            val code = "1 === 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.NonCoercingEquals(
                    Number.SimpleNumber.IntegerNumber(1),
                    Number.SimpleNumber.IntegerNumber(2),
                ),
            )
        }

        test("compares boolean and string") {
            val code = "true === \"false\";"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.NonCoercingEquals(
                    Boolean.True,
                    StringLiteral("false"),
                ),
            )
        }

        test("compares array and object") {
            val code = "[]==={}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.NonCoercingEquals(
                    ArrayLiteral(),
                    ObjectLiteral(),
                ),
            )
        }

        test("compares with negative number") {
            val code = "3===-9"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.NonCoercingEquals(
                    Number.SimpleNumber.IntegerNumber(3),
                    PrefixExpression.Minus(
                        Number.SimpleNumber.IntegerNumber(9),
                    ),
                ),
            )
        }

        test("with odd whitespaces") {
            val code = "29.5   \t===   \n19;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.NonCoercingEquals(
                    Number.SimpleNumber.DecimalNumber("29.5".toBigDecimal()),
                    Number.SimpleNumber.IntegerNumber(19),
                ),
            )
        }

        test("associates to the left") {
            val code = "a === b === c"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.NonCoercingEquals(
                    LogicExpression.NonCoercingEquals(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Identifier("c"),
                ),
            )
        }
    }

    context("not equals `!=`") {
        test("compares two numbers") {
            val code = "1 != 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.Equals(
                        Number.SimpleNumber.IntegerNumber(1),
                        Number.SimpleNumber.IntegerNumber(2),
                    ),
                ),
            )
        }

        test("compares boolean and string") {
            val code = "true != \"false\";"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.Equals(
                        Boolean.True,
                        StringLiteral("false"),
                    ),
                ),
            )
        }

        test("compares array and object") {
            val code = "[]!={}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.Equals(
                        ArrayLiteral(),
                        ObjectLiteral(),
                    ),
                ),
            )
        }

        test("compares with negative number") {
            val code = "3!=-9"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.Equals(
                        Number.SimpleNumber.IntegerNumber(3),
                        PrefixExpression.Minus(
                            Number.SimpleNumber.IntegerNumber(9),
                        ),
                    ),
                ),
            )
        }

        test("with odd whitespaces") {
            val code = "29.5   \t!=   \n19;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.Equals(
                        Number.SimpleNumber.DecimalNumber("29.5".toBigDecimal()),
                        Number.SimpleNumber.IntegerNumber(19),
                    ),
                ),
            )
        }

        test("associates to the left") {
            val code = "a != b != c"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.Equals(
                        PrefixExpression.Not(
                            LogicExpression.Equals(
                                Identifier("a"),
                                Identifier("b"),
                            ),
                        ),
                        Identifier("c"),
                    ),
                ),
            )
        }
    }

    context("non-coercing not equals `!==`") {
        test("compares two numbers") {
            val code = "1 !== 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.NonCoercingEquals(
                        Number.SimpleNumber.IntegerNumber(1),
                        Number.SimpleNumber.IntegerNumber(2),
                    )
                )
            )
        }

        test("compares boolean and string") {
            val code = "true !== \"false\";"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.NonCoercingEquals(
                        Boolean.True,
                        StringLiteral("false"),
                    )
                )
            )
        }

        test("compares array and object") {
            val code = "[]!=={}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.NonCoercingEquals(
                        ArrayLiteral(),
                        ObjectLiteral(),
                    )
                )
            )
        }

        test("compares negative number") {
            val code = "3!== -9"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.NonCoercingEquals(
                        Number.SimpleNumber.IntegerNumber(3),
                        PrefixExpression.Minus(
                            Number.SimpleNumber.IntegerNumber(9),
                        ),
                    )
                )
            )
        }

        test("with odd whitespaces") {
            val code = "29.5   \t!==   \n19;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.NonCoercingEquals(
                        Number.SimpleNumber.DecimalNumber("29.5".toBigDecimal()),
                        Number.SimpleNumber.IntegerNumber(19),
                    )
                )
            )
        }

        test("associates to the left") {
            val code = "a !== b !== c"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                PrefixExpression.Not(
                    LogicExpression.NonCoercingEquals(
                        PrefixExpression.Not(
                            LogicExpression.NonCoercingEquals(
                                Identifier("a"),
                                Identifier("b"),
                            ),
                        ),
                        Identifier("c"),
                    ),
                ),
            )
        }
    }

    context("or `||`") {
        test("compares two numbers") {
            val code = "1 || 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalOr(
                    Number.SimpleNumber.IntegerNumber(1),
                    Number.SimpleNumber.IntegerNumber(2),
                )
            )
        }

        test("compares boolean and string") {
            val code = "true || \"false\";"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalOr(
                    Boolean.True,
                    StringLiteral("false"),
                )
            )
        }

        test("compares array and object") {
            val code = "[]||{}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalOr(
                    ArrayLiteral(),
                    ObjectLiteral(),
                )
            )
        }

        test("compares negative number") {
            val code = "3||-9"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalOr(
                    Number.SimpleNumber.IntegerNumber(3),
                    PrefixExpression.Minus(
                        Number.SimpleNumber.IntegerNumber(9),
                    ),
                )
            )
        }

        test("with odd whitespaces") {
            val code = "29.5   \t||   \n19;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalOr(
                    Number.SimpleNumber.DecimalNumber("29.5".toBigDecimal()),
                    Number.SimpleNumber.IntegerNumber(19),
                )
            )
        }

        test("associates to the left") {
            val code = "a || b || c"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalOr(
                    LogicExpression.LogicalOr(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Identifier("c"),
                ),
            )
        }

        test("newline before operator") {
            val code = """
                foo
                   || bar
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalOr(
                    Identifier("foo"),
                    Identifier("bar"),
                ),
            )
        }

        test("nested enclosed expression with assignment") {
            val code = "(foo[i]||(foo[i]=[]));"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                EnclosedExpression(
                    LogicExpression.LogicalOr(
                        ArrayReference(
                            Identifier("foo"),
                            Identifier("i"),
                        ),
                        EnclosedExpression(
                            Assignment(
                                ArrayReference(
                                    Identifier("foo"),
                                    Identifier("i"),
                                ),
                                ArrayLiteral(),
                            ),
                        ),
                    ),
                ),
            )
        }
    }

    context("and `&&`") {
        test("compares two numbers") {
            val code = "1 && 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalAnd(
                    Number.SimpleNumber.IntegerNumber(1),
                    Number.SimpleNumber.IntegerNumber(2),
                ),
            )
        }

        test("compares boolean and string") {
            val code = "true && \"false\";"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalAnd(
                    Boolean.True,
                    StringLiteral("false"),
                ),
            )
        }

        test("compares array and object") {
            val code = "[]&&{}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalAnd(
                    ArrayLiteral(),
                    ObjectLiteral(),
                ),
            )
        }

        test("compares negative number") {
            val code = "3&&-9"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalAnd(
                    Number.SimpleNumber.IntegerNumber(3),
                    PrefixExpression.Minus(
                        Number.SimpleNumber.IntegerNumber(9),
                    ),
                ),
            )
        }

        test("with odd whitespaces") {
            val code = "29.5   \t&&   \n19;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalAnd(
                    Number.SimpleNumber.DecimalNumber("29.5".toBigDecimal()),
                    Number.SimpleNumber.IntegerNumber(19),
                ),
            )
        }

        test("associates to the left") {
            val code = "a && b && c"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalAnd(
                    LogicExpression.LogicalAnd(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Identifier("c"),
                ),
            )
        }

        test("newline before operator") {
            val code = """
                foo
                   && bar
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalAnd(
                    Identifier("foo"),
                    Identifier("bar"),
                ),
            )
        }

        test("nested enclosed expression with assignment") {
            val code = "(foo[i]&&(foo[i]=[]));"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                EnclosedExpression(
                    LogicExpression.LogicalAnd(
                        ArrayReference(
                            Identifier("foo"),
                            Identifier("i"),
                        ),
                        EnclosedExpression(
                            Assignment(
                                ArrayReference(
                                    Identifier("foo"),
                                    Identifier("i"),
                                ),
                                ArrayLiteral(),
                            ),
                        ),
                    ),
                ),
            )
        }
    }

    context("less than `<`") {
        test("compares two numbers") {
            val code = "1 < 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LessThan(
                    Number.SimpleNumber.IntegerNumber(1),
                    Number.SimpleNumber.IntegerNumber(2),
                ),
            )
        }

        test("compares boolean and string") {
            val code = "true < \"false\";"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LessThan(
                    Boolean.True,
                    StringLiteral("false"),
                ),
            )
        }

        test("compares array and object") {
            val code = "[]<{}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LessThan(
                    ArrayLiteral(),
                    ObjectLiteral(),
                ),
            )
        }

        test("compares with negative number") {
            val code = "3<-9"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LessThan(
                    Number.SimpleNumber.IntegerNumber(3),
                    PrefixExpression.Minus(
                        Number.SimpleNumber.IntegerNumber(9),
                    ),
                ),
            )
        }

        test("with odd whitespaces") {
            val code = "29.5   \t<   \n19;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LessThan(
                    Number.SimpleNumber.DecimalNumber("29.5".toBigDecimal()),
                    Number.SimpleNumber.IntegerNumber(19),
                ),
            )
        }
    }

    context("greater than `>`") {
        test("compares two numbers") {
            val code = "1 > 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.GreaterThan(
                    Number.SimpleNumber.IntegerNumber(1),
                    Number.SimpleNumber.IntegerNumber(2),
                ),
            )
        }

        test("compares boolean and string") {
            val code = "true > \"false\";"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.GreaterThan(
                    Boolean.True,
                    StringLiteral("false"),
                ),
            )
        }

        test("compares array and object") {
            val code = "[]>{}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.GreaterThan(
                    ArrayLiteral(),
                    ObjectLiteral(),
                ),
            )
        }

        test("compares negative number") {
            val code = "3>-9"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.GreaterThan(
                    Number.SimpleNumber.IntegerNumber(3),
                    PrefixExpression.Minus(
                        Number.SimpleNumber.IntegerNumber(9),
                    ),
                ),
            )
        }

        test("with odd whitespaces") {
            val code = "29.5   \t>   \n19;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.GreaterThan(
                    Number.SimpleNumber.DecimalNumber("29.5".toBigDecimal()),
                    Number.SimpleNumber.IntegerNumber(19),
                )
            )
        }
    }

    context("less than or equal `<=`") {
        test("compares two numbers") {
            val code = "1 <= 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LessThanOrEqual(
                    Number.SimpleNumber.IntegerNumber(1),
                    Number.SimpleNumber.IntegerNumber(2),
                )
            )
        }

        test("compares boolean and string") {
            val code = "true <= \"false\";"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LessThanOrEqual(
                    Boolean.True,
                    StringLiteral("false"),
                )
            )
        }

        test("compares array and object") {
            val code = "[]<={}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LessThanOrEqual(
                    ArrayLiteral(),
                    ObjectLiteral(),
                )
            )
        }

        test("compares negative number") {
            val code = "3<=-9"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LessThanOrEqual(
                    Number.SimpleNumber.IntegerNumber(3),
                    PrefixExpression.Minus(
                        Number.SimpleNumber.IntegerNumber(9),
                    ),
                )
            )
        }

        test("with odd whitespaces") {
            val code = "29.5   \t<=   \n19;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LessThanOrEqual(
                    Number.SimpleNumber.DecimalNumber("29.5".toBigDecimal()),
                    Number.SimpleNumber.IntegerNumber(19),
                )
            )
        }
    }

    context("greater than or equal `>=`") {
        test("compares two numbers") {
            val code = "1 >= 2"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.GreaterThanOrEqual(
                    Number.SimpleNumber.IntegerNumber(1),
                    Number.SimpleNumber.IntegerNumber(2),
                )
            )
        }

        test("compares boolean and string") {
            val code = "true >= \"false\";"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.GreaterThanOrEqual(
                    Boolean.True,
                    StringLiteral("false"),
                )
            )
        }

        test("compares array and object") {
            val code = "[]>={}"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.GreaterThanOrEqual(
                    ArrayLiteral(),
                    ObjectLiteral(),
                )
            )
        }

        test("compares negative number") {
            val code = "3>=-9"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.GreaterThanOrEqual(
                    Number.SimpleNumber.IntegerNumber(3),
                    PrefixExpression.Minus(
                        Number.SimpleNumber.IntegerNumber(9),
                    ),
                )
            )
        }

        test("with odd whitespaces") {
            val code = "29.5   \t>=   \n19;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.GreaterThanOrEqual(
                    Number.SimpleNumber.DecimalNumber("29.5".toBigDecimal()),
                    Number.SimpleNumber.IntegerNumber(19),
                )
            )
        }
    }

    context("mathematical operations are before comparisons") {
        test("low precedence mathematical operator before comparison") {
            val code = "a + b < c"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LessThan(
                    ArithmeticExpression.Addition(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Identifier("c"),
                ),
            )
        }

        test("high precedence mathematical operator before comparison") {
            val code = "a * b > c"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.GreaterThan(
                    ArithmeticExpression.Multiplication(
                        Identifier("a"),
                        Identifier("b"),
                    ),
                    Identifier("c"),
                ),
            )
        }

        test("two comparisons with left, middle, and right mathematical operations") {
            val code = "a + b < c * d == e - f"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.Equals(
                    LogicExpression.LessThan(
                        ArithmeticExpression.Addition(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        ArithmeticExpression.Multiplication(
                            Identifier("c"),
                            Identifier("d"),
                        ),
                    ),
                    ArithmeticExpression.Subtraction(
                        Identifier("e"),
                        Identifier("f"),
                    ),
                ),
            )
        }
    }

    context("combinations") {
        context("`&&` has precedence over `||`") {
            test("operator precedence in the middle") {
                val code = "a || b && c || d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalOr(
                        LogicExpression.LogicalOr(
                            Identifier("a"),
                            LogicExpression.LogicalAnd(
                                Identifier("b"),
                                Identifier("c"),
                            ),
                        ),
                        Identifier("d"),
                    ),
                )
            }

            test("operator precedence to the left") {
                val code = "a && b || c || d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalOr(
                        LogicExpression.LogicalOr(
                            LogicExpression.LogicalAnd(
                                Identifier("a"),
                                Identifier("b"),
                            ),
                            Identifier("c"),
                        ),
                        Identifier("d"),
                    ),
                )
            }

            test("operator precedence to the right") {
                val code = "a || b || c && d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalOr(
                        LogicExpression.LogicalOr(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        LogicExpression.LogicalAnd(
                            Identifier("c"),
                            Identifier("d"),
                        ),
                    ),
                )
            }

            test("operator precedence on both sides") {
                val code = "a && b || c && d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalOr(
                        LogicExpression.LogicalAnd(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        LogicExpression.LogicalAnd(
                            Identifier("c"),
                            Identifier("d"),
                        ),
                    ),
                )
            }
        }

        context("comparisons evaluated before `&&` and `||`") {
            test("comparisons before `&&`") {
                val code = "a < b && c > d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalAnd(
                        LogicExpression.LessThan(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        LogicExpression.GreaterThan(
                            Identifier("c"),
                            Identifier("d"),
                        ),
                    ),
                )
            }

            test("less than or equal and greater than or equal before `&&`") {
                val code = "a <= b && c >= d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalAnd(
                        LogicExpression.LessThanOrEqual(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        LogicExpression.GreaterThanOrEqual(
                            Identifier("c"),
                            Identifier("d"),
                        ),
                    ),
                )
            }

            test("equality and not equals before `&&`") {
                val code = "a == b && c != d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalAnd(
                        LogicExpression.Equals(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        PrefixExpression.Not(
                            LogicExpression.Equals(
                                Identifier("c"),
                                Identifier("d"),
                            ),
                        ),
                    ),
                )
            }

            test("strict equality and strict not equals before `&&`") {
                val code = "a === b && c !== d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalAnd(
                        LogicExpression.NonCoercingEquals(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        PrefixExpression.Not(
                            LogicExpression.NonCoercingEquals(
                                Identifier("c"),
                                Identifier("d"),
                            ),
                        ),
                    ),
                )
            }

            test("comparisons before `||`") {
                val code = "a < b || c > d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalOr(
                        LogicExpression.LessThan(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        LogicExpression.GreaterThan(
                            Identifier("c"),
                            Identifier("d"),
                        ),
                    ),
                )
            }

            test("less than or equal and greater than or equal before `||`") {
                val code = "a <= b || c >= d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalOr(
                        LogicExpression.LessThanOrEqual(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        LogicExpression.GreaterThanOrEqual(
                            Identifier("c"),
                            Identifier("d"),
                        ),
                    ),
                )
            }

            test("equality and not equals before `||`") {
                val code = "a == b || c != d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalOr(
                        LogicExpression.Equals(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        PrefixExpression.Not(
                            LogicExpression.Equals(
                                Identifier("c"),
                                Identifier("d"),
                            ),
                        ),
                    ),
                )
            }

            test("strict equality and strict not equals before `||`") {
                val code = "a === b || c !== d"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalOr(
                        LogicExpression.NonCoercingEquals(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        PrefixExpression.Not(
                            LogicExpression.NonCoercingEquals(
                                Identifier("c"),
                                Identifier("d"),
                            ),
                        ),
                    ),
                )
            }

            test("comparisons with `&&` and `||` combined") {
                val code = "a < b || c == d && e > f"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalOr(
                        LogicExpression.LessThan(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                        LogicExpression.LogicalAnd(
                            LogicExpression.Equals(
                                Identifier("c"),
                                Identifier("d"),
                            ),
                            LogicExpression.GreaterThan(
                                Identifier("e"),
                                Identifier("f"),
                            ),
                        ),
                    ),
                )
            }

            test("complex comparisons with `&&` and `||`") {
                val code = "a <= b && c !== d || e >= f && g === h"

                val result = parser.run(code)
                val program = result.stackTop

                program shouldBe Program(
                    LogicExpression.LogicalOr(
                        LogicExpression.LogicalAnd(
                            LogicExpression.LessThanOrEqual(
                                Identifier("a"),
                                Identifier("b"),
                            ),
                            PrefixExpression.Not(
                                LogicExpression.NonCoercingEquals(
                                    Identifier("c"),
                                    Identifier("d"),
                                ),
                            ),
                        ),
                        LogicExpression.LogicalAnd(
                            LogicExpression.GreaterThanOrEqual(
                                Identifier("e"),
                                Identifier("f"),
                            ),
                            LogicExpression.NonCoercingEquals(
                                Identifier("g"),
                                Identifier("h"),
                            ),
                        ),
                    ),
                )
            }
        }

        test("parenthesis enclosed and precedence") {
            val code = "( a || b ) && ( c < d || e > f )"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                LogicExpression.LogicalAnd(
                    EnclosedExpression(
                        LogicExpression.LogicalOr(
                            Identifier("a"),
                            Identifier("b"),
                        ),
                    ),
                    EnclosedExpression(
                        LogicExpression.LogicalOr(
                            LogicExpression.LessThan(
                                Identifier("c"),
                                Identifier("d"),
                            ),
                            LogicExpression.GreaterThan(
                                Identifier("e"),
                                Identifier("f"),
                            ),
                        ),
                    ),
                ),
            )
        }
    }
})