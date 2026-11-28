package dk.rohdef.rfsimplejs.grammar

import arrow.core.Some
import arrow.core.none
import com.github.mpe85.grampa.grammar.AbstractGrammar
import com.github.mpe85.grampa.rule.Rule
import dk.rohdef.rfsimplejs.ast2.Declaration
import dk.rohdef.rfsimplejs.ast2.Program
import dk.rohdef.rfsimplejs.ast2.statement.*
import dk.rohdef.rfsimplejs.ast2.statement.binaryExpressions.ArithmeticExpression
import dk.rohdef.rfsimplejs.ast2.statement.binaryExpressions.BitwiseExpression
import dk.rohdef.rfsimplejs.ast2.statement.binaryExpressions.LogicExpression
import dk.rohdef.rfsimplejs.ast2.statement.literals.*
import dk.rohdef.rfsimplejs.ast2.statement.literals.Number
import dk.rohdef.rfsimplejs.ast2.statement.logic.*
import java.math.BigInteger
import dk.rohdef.rfsimplejs.ast2.statement.literals.Boolean as AstBoolean

open class JavaScriptGrammar : AbstractGrammar<Statement>() {
    override fun start(): Rule<Statement> = program() + eoi()

    open fun program(): Rule<Statement> = sequence(
        zeroOrMore(ignorable()),
        choice(
            sequence(
                statementList(),
                zeroOrMore(ignorable()),
                push {
                    val block = pop(it) as BlockStatement
                    Program(block.statements)
                },
            ),
            sequence(
                eoi(),
                push { Program(emptyList()) },
            ),
        ),
    )

    open fun topLevel(): Rule<Statement> = choice(
        sequence(
            test(choice(rightCurlyBracket, eoi())),
            push { BlockStatement() },
        ),
        sequence(
            statementList(),
            zeroOrMore(ignorable()),
        ),
    )

    open fun statementList(): Rule<Statement> = sequence(
        zeroOrMore(ignorable()),
        push { BlockStatement() },
        topLevelItem(),
        // TODO is this actually faster than it's counterpart?
        action {
            val statement = it.stack.pop()
            val block = it.stack.peek() as BlockStatement
            block.withStatement(statement)
            true
        },
        zeroOrMore(
            sequence(
                zeroOrMore(ignorable()),
                testNot(choice(rightCurlyBracket, eoi())),
                topLevelItem(),
                action {
                    val statement = it.stack.pop()
                    val block = it.stack.peek() as BlockStatement
                    block.withStatement(statement)
                    true
                },
            ),
        ),
    )

    open fun topLevelItem(): Rule<Statement> = choice(
        sequence(
            test(char('v')),
            sequence(
                test(sequence(string("var"), oneOrMore(sameLineWhitespace()))),
                variable(),
            ),
        ),
        sequence(
            test(char('i')),
            sequence(
                test(sequence(string("if"), zeroOrMore(whitespace()), char('('))),
                ifStatement(),
            ),
        ),
        sequence(
            test(char('f')),
            choice(
                sequence(test(sequence(string("function"), oneOrMore(whitespace()))), functionDeclaration()),
                sequence(
                    test(sequence(string("for"), zeroOrMore(whitespace()), char('('))),
                    choice(
                        // TODO would we win by moving this to the for? It seems cleaner
                        sequence(
                            test(sequence(string("for"), zeroOrMore(whitespace()), char('('), zeroOrMore(whitespace()), optional(choice(string("var"), string("let"), string("const"))), zeroOrMore(whitespace()), identifier(), oneOrMore(whitespace()), string("in"), testNot(identifierChars()))),
                            forInStatement(),
                        ),
                        forStatement(),
                    ),
                ),
            ),
        ),
        sequence(
            test(char('l')),
            sequence(
                test(sequence(string("let"), oneOrMore(sameLineWhitespace()))),
                let(),
            ),
        ),
        sequence(
            test(char('c')),
            choice(
                sequence(test(sequence(string("const"), oneOrMore(sameLineWhitespace()))), constant()),
                sequence(test(string("continue")), continueStatement()),
            ),
        ),
        sequence(
            test(char('w')),
            sequence(
                test(sequence(string("while"), zeroOrMore(whitespace()), char('('))),
                whileStatement(),
            ),
        ),
        sequence(
            test(char('s')),
            sequence(
                test(sequence(string("switch"), zeroOrMore(whitespace()), char('('))),
                switchStatement(),
            ),
        ),
        sequence(
            test(char('t')),
            sequence(
                test(sequence(string("try"), zeroOrMore(whitespace()), char('{'))),
                tryCatchStatement(),
            ),
        ),
        sequence(
            test(char('b')),
            sequence(
                test(string("break")),
                breakStatement(),
            ),
        ),
        expression(),
        blockStatement(),
    )

    open fun statement(): Rule<Statement> = sequence(
        topLevelItem(),
        zeroOrMore(sameLineWhitespace()),
    )

    open fun breakStatement(): Rule<Statement> = sequence(
        test(char('b')),
        string("break"),
        push { Break },
    )

    open fun continueStatement(): Rule<Statement> = sequence(
        test(char('c')),
        string("continue"),
        push { Continue },
    )

    open fun assignmentOperator(): Rule<Statement> = choice(
        sequence(
            test(char('=')),
            simpleAssignment(),
        ),
        sequence(
            test(char('+')),
            addAssignment(),
        ),
        sequence(
            test(char('-')),
            subAssignment(),
        ),
        sequence(
            test(char('*')),
            mulAssignment(),
        ),
        sequence(
            test(char('/')),
            divAssignment(),
        ),
        sequence(
            test(char('%')),
            modAssignment(),
        ),
    )

    open fun addAssignment(): Rule<Statement> = sequence(
        string("+="),
        zeroOrMore(whitespace()),
        expression(),
        push {
            val expression = pop(it) as Expression
            val target = pop(it) as Expression
            Assignment(target, ArithmeticExpression.Addition(target, expression))
        },
    )

    open fun subAssignment(): Rule<Statement> = sequence(
        string("-="),
        zeroOrMore(whitespace()),
        expression(),
        push {
            val expression = pop(it) as Expression
            val target = pop(it) as Expression
            Assignment(target, ArithmeticExpression.Subtraction(target, expression))
        },
    )

    open fun mulAssignment(): Rule<Statement> = sequence(
        string("*="),
        zeroOrMore(whitespace()),
        expression(),
        push {
            val expression = pop(it) as Expression
            val target = pop(it) as Expression
            Assignment(target, ArithmeticExpression.Multiplication(target, expression))
        },
    )

    open fun divAssignment(): Rule<Statement> = sequence(
        string("/="),
        zeroOrMore(whitespace()),
        expression(),
        push {
            val expression = pop(it) as Expression
            val target = pop(it) as Expression
            Assignment(target, ArithmeticExpression.Division(target, expression))
        },
    )

    open fun modAssignment(): Rule<Statement> = sequence(
        string("%="),
        zeroOrMore(whitespace()),
        expression(),
        push {
            val expression = pop(it) as Expression
            val target = pop(it) as Expression
            Assignment(target, ArithmeticExpression.Modulo(target, expression))
        },
    )

    open fun simpleAssignment(): Rule<Statement> = sequence(
        equalChar,
        testNot(choice(equalChar, char('>'))),
        zeroOrMore(whitespace()),
        expression(),
        push {
            val expression = pop(it) as Expression
            val target = pop(it) as Expression
            Assignment(target, expression)
        },
    )

    open fun ifStatement(): Rule<Statement> = sequence(
        string("if"),
        zeroOrMore(whitespace()),

        leftParenthesis,
        zeroOrMore(whitespace()),
        expression(),
        zeroOrMore(whitespace()),
        rightParenthesis,
        zeroOrMore(whitespace()),

        choice(
            blockStatement(),
            statement(),
        ),

        choice(
            sequence(
                test(
                    choice(
                        string("else"),
                        sequence(
                            oneOrMore(ignorable()),
                            string("else"),
                            testNot(identifierChars()),
                        ),
                    ),
                ),
                zeroOrMore(ignorable()),
                string("else"),
                testNot(identifierChars()),
                zeroOrMore(whitespace()),
                choice(
                    blockStatement(),
                    statement(),
                ),
                push {
                    val elseAction = pop(it)
                    val thenAction = pop(it)
                    val condition = pop(it) as Expression

                    IfStatement(condition, thenAction, elseAction)
                },
            ),

            push {
                val then = pop(it)
                val condition = pop(it) as Expression

                IfStatement(condition, then)
            },
        ),
    )

    open fun forInStatement(): Rule<Statement> = sequence(
        string("for"),
        zeroOrMore(whitespace()),

        leftParenthesis,
        zeroOrMore(whitespace()),

        choice(
            sequence(
                string("var"),
                oneOrMore(whitespace()),
                identifier(),
                oneOrMore(whitespace()),
                string("in"),
                testNot(identifierChars()),
                push {
                    val identifier = pop(it) as Identifier
                    Declaration.Variable(identifier to Undefined)
                },
            ),
            sequence(
                string("let"),
                oneOrMore(whitespace()),
                identifier(),
                oneOrMore(whitespace()),
                string("in"),
                testNot(identifierChars()),
                push {
                    val identifier = pop(it) as Identifier
                    Declaration.Let(identifier to Undefined)
                },
            ),
            sequence(
                string("const"),
                oneOrMore(whitespace()),
                identifier(),
                oneOrMore(whitespace()),
                string("in"),
                testNot(identifierChars()),
                push {
                    val identifier = pop(it) as Identifier
                    Declaration.Constant(identifier to Undefined)
                },
            ),
            sequence(
                identifier(),
                oneOrMore(whitespace()),
                string("in"),
                testNot(identifierChars()),
            ),
        ),

        zeroOrMore(whitespace()),

        expression(),
        zeroOrMore(whitespace()),

        rightParenthesis,
        zeroOrMore(whitespace()),

        choice(
            blockStatement(),
            statement(),
        ),

        push {
            val action = pop(it)
            val expression = pop(it) as Expression
            val variable = pop(it)

            ForInStatement(variable, expression, action)
        },
    )

    open fun forStatements(): Rule<Statement> = choice(
        sequence(
            test(anyOfChars(";)")),
            push { BlockStatement() },
        ),
        sequence(
            statement(),
            optional(
                sequence(
                    test(
                        choice(
                            comma,
                            sequence(
                                oneOrMore(whitespace()),
                                comma,
                            ),
                        ),
                    ),
                    push {
                        val first = pop(it)
                        BlockStatement(first)
                    },
                    oneOrMore(
                        sequence(
                            zeroOrMore(whitespace()),
                            comma,
                            zeroOrMore(whitespace()),
                            statement(),
                            push {
                                val next = pop(it)
                                val block = pop(it) as BlockStatement
                                block.withStatement(next)
                            },
                        ),
                    ),
                ),
            ),
        ),
        push { BlockStatement() },
    )

    open fun forStatement() = sequence(
        string("for"),
        zeroOrMore(whitespace()),

        leftParenthesis,

        zeroOrMore(whitespace()),
        forStatements(),
        zeroOrMore(whitespace()),

        semiColon,

        zeroOrMore(whitespace()),
        choice(
            sequence(
                test(semiColon),
                push { AstBoolean.True },
            ),
            expression(),
        ),
        zeroOrMore(whitespace()),

        semiColon,

        zeroOrMore(whitespace()),
        forStatements(),
        zeroOrMore(whitespace()),

        rightParenthesis,
        zeroOrMore(whitespace()),

        choice(
            blockStatement(),
            statement(),
        ),

        push {
            val action = pop(it)
            val update = pop(it)
            val condition = pop(it) as Expression
            val initialization = pop(it)

            ForStatement(initialization, condition, update, action)
        },
    )

    open fun whileStatement(): Rule<Statement> = sequence(
        string("while"),
        zeroOrMore(whitespace()),

        leftParenthesis,
        zeroOrMore(whitespace()),
        expression(),
        zeroOrMore(whitespace()),
        rightParenthesis,
        zeroOrMore(whitespace()),

        choice(
            blockStatement(),
            statement(),
        ),
        zeroOrMore(whitespace()),

        push {
            val action = pop(it)
            val condition = pop(it) as Expression

            WhileStatement(condition, action)
        },
    )

    open fun switchStatement(): Rule<Statement> = sequence(
        string("switch"),

        zeroOrMore(whitespace()),
        leftParenthesis,
        zeroOrMore(whitespace()),

        expression(),

        zeroOrMore(whitespace()),
        rightParenthesis,
        zeroOrMore(whitespace()),

        leftCurlyBracket,
        zeroOrMore(ignorable()),

        push {
            val subject = pop(it) as Expression
            Switch(subject, mutableListOf())
        },
        zeroOrMore(
            switchCase(),
        ),

        zeroOrMore(ignorable()),
        rightCurlyBracket,
    )

    open fun switchCase(): Rule<Statement> = sequence(
        choice(
            matchCase(),
            defaultCase(),
        ),
        zeroOrMore(ignorable()),
    )

    open fun matchCase(): Rule<Statement> = sequence(
        string("case"),
        choice(
            oneOrMore(whitespace()),
            test(leftParenthesis),
        ),

        expression(),
        zeroOrMore(whitespace()),
        colon,
        zeroOrMore(ignorable()),

        switchCaseBody(),

        push {
            val body = pop(it) as BlockStatement
            val match = pop(it) as Expression
            val switch = pop(it) as Switch
            switch.withCase(SwitchCase.Match(match, body))
        },
    )

    open fun defaultCase(): Rule<Statement> = sequence(
        string("default"),
        zeroOrMore(whitespace()),
        colon,
        zeroOrMore(ignorable()),

        switchCaseBody(),

        push {
            val body = pop(it) as BlockStatement
            val switch = pop(it) as Switch
            switch.withCase(SwitchCase.Default(body))
        },
    )

    open fun switchCaseBody(): Rule<Statement> = sequence(
        push { BlockStatement() },
        optional(
            sequence(
                switchCaseItem(),
                // TODO is this actually faster?
                action {
                    val statement = it.stack.pop()
                    val block = it.stack.peek() as BlockStatement
                    block.withStatement(statement)
                    true
                },
                zeroOrMore(
                    sequence(
                        zeroOrMore(ignorable()),
                        testNot(switchCaseTerminator()),
                        switchCaseItem(),
                        // TODO is this actually faster?
                        action {
                            val statement = it.stack.pop()
                            val block = it.stack.peek() as BlockStatement
                            block.withStatement(statement)
                            true
                        },
                    ),
                ),
            ),
        ),
        zeroOrMore(ignorable()),
    )

    open fun switchCaseItem(): Rule<Statement> = sequence(
        testNot(switchCaseTerminator()),
        choice(
            blockStatement(),
            topLevelItem(),
        ),
    )

    open fun switchCaseTerminator(): Rule<Statement> = choice(
        sequence(
            test(char('c')),
            sequence(
                string("case"),
                choice(
                    oneOrMore(whitespace()),
                    test(leftParenthesis),
                ),
            ),
        ),
        sequence(
            test(char('d')),
            sequence(string("default"), zeroOrMore(whitespace()), colon),
        ),
        rightCurlyBracket,
    )

    open fun tryCatchStatement(): Rule<Statement> = sequence(
        string("try"),
        zeroOrMore(whitespace()),
        blockStatement(),
        zeroOrMore(whitespace()),
        choice(
            sequence(
                string("catch"),
                zeroOrMore(whitespace()),
                choice(
                    sequence(
                        leftParenthesis,
                        zeroOrMore(whitespace()),
                        identifier(),
                        zeroOrMore(whitespace()),
                        rightParenthesis,
                    ),
                    push { Identifier("") },
                ),
                zeroOrMore(whitespace()),
                blockStatement(),
                zeroOrMore(whitespace()),
                choice(
                    sequence(
                        string("finally"),
                        zeroOrMore(whitespace()),
                        blockStatement(),
                        push {
                            val finallyBlock = pop(it) as BlockStatement
                            val catchBlock = pop(it) as BlockStatement
                            val catchParam = pop(it) as Identifier
                            val tryBlock = pop(it) as BlockStatement
                            TryCatch(tryBlock, if (catchParam.name.isEmpty()) none() else Some(catchParam), catchBlock, finallyBlock)
                        },
                    ),
                    push {
                        val catchBlock = pop(it) as BlockStatement
                        val catchParam = pop(it) as Identifier
                        val tryBlock = pop(it) as BlockStatement
                        if (catchParam.name.isEmpty()) {
                            TryCatch(tryBlock, catchBlock)
                        } else {
                            TryCatch(tryBlock, catchParam, catchBlock)
                        }
                    },
                ),
            ),
            sequence(
                string("finally"),
                zeroOrMore(whitespace()),
                blockStatement(),
                push {
                    val finallyBlock = pop(it) as BlockStatement
                    val tryBlock = pop(it) as BlockStatement
                    TryCatch(tryBlock = tryBlock, finallyBlock = finallyBlock)
                },
            ),
        ),
    )

    open fun functionDeclaration(): Rule<Statement> = sequence(
        string("function"),
        oneOrMore(whitespace()),
        identifier(),
        zeroOrMore(whitespace()),

        functionParameters(),
        blockStatement(),

        push {
            val blockStatement = pop(it) as BlockStatement
            val parameters = pop(it) as FunctionExpression.Parameters
            val identifier = pop(it) as Identifier

            Declaration.Variable(
                identifier to FunctionExpression(
                    parameters,
                    blockStatement,
                )
            )
        }
    )

    open fun functionExpression(): Rule<Statement> = sequence(
        string("function"),
        zeroOrMore(whitespace()),
        optional(
            sequence(
                identifier(),
                action { pop(it); true },
                zeroOrMore(whitespace()),
            ),
        ),

        functionParameters(),
        blockStatement(),

        push {
            val blockStatement = pop(it) as BlockStatement
            val parameters = pop(it) as FunctionExpression.Parameters

            FunctionExpression(
                parameters,
                blockStatement,
            )
        }
    )

    open fun functionParameters(): Rule<Statement> = sequence(
        leftParenthesis,
        push { FunctionExpression.Parameters() },
        zeroOrMore(whitespace()),
        optional(
            sequence(
                testNot(rightParenthesis),
                functionParameter(),

                zeroOrMore(
                    sequence(
                        test(
                            choice(
                                comma,
                                sequence(
                                    anyOfChars(" \t\r\n\u000B\u000C/"),
                                    oneOrMore(whitespace()),
                                    comma,
                                ),
                            ),
                        ),
                        zeroOrMore(whitespace()),
                        comma,
                        zeroOrMore(whitespace()),
                        functionParameter(),
                    )
                ),
            )
        ),
        zeroOrMore(whitespace()),
        rightParenthesis,
        zeroOrMore(whitespace()),
    )

    open fun functionParameter(): Rule<Statement> = choice(
        sequence(
            test(char('[')),
            functionArrayDestructureParameter(),
        ),
        sequence(
            test(char('{')),
            functionObjectDestructureParameter(),
        ),
        functionIdentifierParameter(),
    )

    open fun functionIdentifierParameter(): Rule<Statement> = sequence(
        identifier(),
        zeroOrMore(sameLineWhitespace()),
        choice(
            sequence(
                test(equalChar),
                equalChar,
                testNot(choice(equalChar, char('>'))),
                zeroOrMore(whitespace()),
                expression(),
                zeroOrMore(sameLineWhitespace()),

                push {
                    val expression = pop(it) as Expression
                    val identifier = pop(it) as Identifier
                    val parameters = pop(it) as FunctionExpression.Parameters

                    parameters.withParameter(identifier, expression)
                },
            ),

            push {
                val identifier = pop(it) as Identifier
                val parameters = pop(it) as FunctionExpression.Parameters

                parameters.withParameter(identifier)
            },
        ),
    )

    open fun functionArrayDestructureParameter(): Rule<Statement> = sequence(
        functionArrayDestructureParameter2(),

        push {
            val parameter = pop(it) as FunctionExpression.Parameter.ArrayDestructure
            val parameters = pop(it) as FunctionExpression.Parameters

            parameters.withParameter(parameter)
        },
    )

    open fun functionArrayDestructureParameter2(): Rule<Statement> = sequence(
        leftSquareBracket,

        push { FunctionExpression.Parameter.ArrayDestructure() },

        zeroOrMore(whitespace()),
        optional(arrayDestructureElements()),

        rightSquareBracket,
    )

    open fun arrayDestructureElements(): Rule<Statement> = sequence(
        arrayDestructureElement(),
        zeroOrMore(
            sequence(
                comma,
                zeroOrMore(whitespace()),
                arrayDestructureElement()
            ),
        ),
    )

    open fun arrayDestructureElement(): Rule<Statement> = sequence(
        identifier(),
        zeroOrMore(whitespace()),

        choice(
            sequence(
                equalChar,
                testNot(choice(equalChar, char('>'))),
                zeroOrMore(whitespace()),
                choice(
                    functionArrayDestructureParameter2(),
                    functionObjectDestructureParameter2(),
                    primaryExpression(),
                ),
                zeroOrMore(whitespace()),

                push {
                    val value = pop(it) as Expression
                    val element = pop(it) as Identifier
                    val parameter = pop(it) as FunctionExpression.Parameter.ArrayDestructure

                    parameter.withElement(FunctionExpression.Parameter.IdentifierParameter(element, value))
                },
            ),

            push {
                val element = pop(it) as Identifier
                val parameter = pop(it) as FunctionExpression.Parameter.ArrayDestructure

                parameter.withElement(FunctionExpression.Parameter.IdentifierParameter(element))
            },
        ),
    )

    open fun functionObjectDestructureParameter(): Rule<Statement> = sequence(
        functionObjectDestructureParameter2(),

        push {
            val parameter = pop(it) as FunctionExpression.Parameter.ObjectDestructure
            val parameters = pop(it) as FunctionExpression.Parameters

            parameters.withParameter(parameter)
        },
    )

    open fun functionObjectDestructureParameter2(): Rule<Statement> = sequence(
        leftCurlyBracket,

        push { FunctionExpression.Parameter.ObjectDestructure() },

        zeroOrMore(whitespace()),
        optional(objectDestructureElements()),

        rightCurlyBracket,
    )

    open fun objectDestructureElements(): Rule<Statement> = sequence(
        objectDestructureElement(),
        zeroOrMore(
            sequence(
                comma,
                zeroOrMore(whitespace()),
                objectDestructureElement()
            ),
        ),
    )

    open fun objectDestructureElement(): Rule<Statement> = sequence(
        identifier(),
        zeroOrMore(whitespace()),
        choice(
            sequence(
                equalChar,
                testNot(choice(equalChar, char('>'))),
                zeroOrMore(whitespace()),
                choice(
                    functionArrayDestructureParameter2(),
                    functionObjectDestructureParameter2(),
                    primaryExpression(),
                ),
                zeroOrMore(whitespace()),

                push {
                    val value = pop(it) as Expression
                    val element = pop(it) as Identifier
                    val parameter = pop(it) as FunctionExpression.Parameter.ObjectDestructure

                    parameter.withProperty(FunctionExpression.Parameter.IdentifierParameter(element, value))
                }
            ),

            push {
                val element = pop(it) as Identifier
                val parameter = pop(it) as FunctionExpression.Parameter.ObjectDestructure

                parameter.withProperty(FunctionExpression.Parameter.IdentifierParameter(element))
            },
        ),
    )

    open fun blockStatement(): Rule<Statement> = sequence(
        leftCurlyBracket,
        zeroOrMore(ignorable()),
        topLevel(),
        rightCurlyBracket,
    )

    open fun expression(): Rule<Statement> = sequence(
        choice(
            sequence(
                test(char('r')),
                sequence(
                    test(string("return")),
                    returnExpression(),
                ),
            ),
            sequence(
                test(char('f')),
                sequence(
                    test(string("function")),
                    functionExpression(),
                ),
            ),
            sequence(
                test(char('(')),
                lambdaParenthesizedExpression(),
            ),
            logicDisjunctionExpression(),
        ),
        optional(expressionPostfixOps()),
    )

    open fun expressionPostfixOps(): Rule<Statement> = sequence(
        testNot(anyOfChars(",;)]}:") or eoi()),
        zeroOrMore(sameLineWhitespace()),
        choice(
            sequence(
                test(char('=')),
                choice(
                    lambdaArrowBody(),
                    simpleAssignment(),
                ),
            ),
            sequence(
                // TODO won't this benefit from grouping?
                choice(
                    test(anyOfChars("+-*/%")),
                    test(sequence(oneOrMore(whitespace()), choice(string("++"), string("--")))),
                ),
                choice(
                    postfixExpression(),
                    assignmentOperator(),
                ),
            ),
            sequence(
                test(char('?')),
                ternaryExpression(),
            ),
            // TODO double ternary?
            sequence(
                test(sequence(anyOfChars(" \t\r\n\u000B\u000C/"), oneOrMore(whitespace()), char('?'))),
                oneOrMore(whitespace()),
                char('?'),
                zeroOrMore(whitespace()),
                expression(),
                zeroOrMore(whitespace()),
                char(':'),
                zeroOrMore(whitespace()),
                expression(),
                push {
                    val expression = pop(it) as Expression
                    val right = pop(it) as Expression
                    val left = pop(it) as Expression
                    TernaryExpression(left, right, expression)
                },
            ),
        ),
    )

    open fun lambdaParenthesizedExpression(): Rule<Statement> = sequence(
        test(sequence(char('('), zeroOrMore(anyOfChars("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_$ ,=\"'[]{}\r\n\t\u000B\u000C")), char(')'), zeroOrMore(anyOfChars(" \t\r\n\u000B\u000C")), string("=>"))),
        functionParameters(),
        zeroOrMore(whitespace()),
        string("=>"),
        zeroOrMore(whitespace()),
        choice(
            blockStatement(),
            lambdaExpressionBody(),
        ),
        push {
            val body = pop(it) as BlockStatement
            val parameters = pop(it) as FunctionExpression.Parameters
            FunctionExpression(parameters, body)
        },
    )

    open fun lambdaArrowBody(): Rule<Statement> = sequence(
        action { ctx -> ctx.stack.isNotEmpty() && ctx.stack.peek() is Identifier },
        test(sequence(zeroOrMore(anyOfChars(" \t\u000B\u000C")), string("=>"))),
        zeroOrMore(whitespace()),
        string("=>"),
        zeroOrMore(whitespace()),
        choice(
            blockStatement(),
            lambdaExpressionBody(),
        ),
        push {
            val body = pop(it) as BlockStatement
            val ident = pop(it) as Identifier
            FunctionExpression(FunctionExpression.Parameters().withParameter(ident), body)
        },
    )

    open fun lambdaExpressionBody(): Rule<Statement> = sequence(
        expression(),
        push {
            val expr = pop(it) as Expression
            BlockStatement(Return.Expression(expr))
        },
    )

    open fun returnExpression(): Rule<Statement> = sequence(
        string("return"),
        testNot(identifierChars()),
        choice(
            sequence(
                zeroOrMore(sameLineWhitespace()),
                testNot(anyOfChars(";\r\n}") or eoi()),
                expression(),
                push {
                    val expression = pop(it) as Expression
                    Return.Expression(expression)
                },
            ),
            push { Return.Void },
        ),
    )

    open fun primaryExpression(): Rule<Statement> = sequence(
        choice(
            sequence(
                test(leftParenthesis),
                enclosedExpression(),
            ),
            sequence(
                test(anyOfChars("!~+-")),
                prefixExpression(),
            ),
            keywordPrefixExpression(),
            literal(),
        ),
        optional(
            choice(
                sequence(
                    test(anyOfChars("([. \t\u000B\u000C/")),
                    zeroOrMore(sameLineWhitespace()),
                    zeroOrMore(callOrIndex()),
                    optional(asChainedCall()),
                ),
                sequence(
                    // TODO maybe also above? Mayme in chained call?
                    test(sequence(anyOfChars("\r\n"), oneOrMore(whitespace()), period)),
                    asChainedCall(),
                ),
            ),
        ),
    )

    open fun enclosedExpression(): Rule<Statement> = sequence(
        leftParenthesis,
        zeroOrMore(whitespace()),
        expression(),
        zeroOrMore(whitespace()),
        rightParenthesis,

        push {
            val expression = pop(it) as Expression
            EnclosedExpression(expression)
        }
    )

    open fun literal() = choice(
        sequence(
            test(anyOfChars("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ_$")),
            identifier(),
        ),
        sequence(
            test(anyOfChars("'\"")),
            stringLiteral(),
        ),
        sequence(
            test(anyOfChars("0123456789.")),
            numberLiteral(),
        ),
        sequence(
            test(char('{')),
            objectLiteral(),
        ),
        sequence(
            test(char('[')),
            array(),
        ),
        sequence(
            test(char('`')),
            templateLiteral(),
        ),
        sequence(
            test(char('/')),
            regexLiteral(),
        ),
        identifier(),
    )

    private val identifierCache = HashMap<String, Identifier>(4096)
    private val stringCache = HashMap<String, StringLiteral>(2048)
    private val smallIntegerCache = Array(256) { Number.SimpleNumber.IntegerNumber(BigInteger.valueOf(it.toLong())) }

    open fun identifier(): Rule<Statement> = sequence(
        sequence(
            identifierFirstChar(),
            zeroOrMore(identifierChars()),
        ),
        push {
            val text = it.previousMatch!!.toString()
            when (text[0]) {
                't' if text == "true" -> AstBoolean.True
                'f' if text == "false" -> AstBoolean.False
                'n' if text == "null" -> Null
                'u' if text == "undefined" -> Undefined
                else -> identifierCache.getOrPut(text) { Identifier(text) }
            }
        }
    )

    open fun identifierFirstChar(): Rule<Statement> = choice(
        anyOfChars("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ_$\u00E6\u00F8\u00E5\u00C6\u00D8\u00C5"),
        letter(),
    )

    open fun identifierChars(): Rule<Statement> = choice(
        oneOrMore(anyOfChars("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_$\u00E6\u00F8\u00E5\u00C6\u00D8\u00C5")),
        letterOrDigit(),
    )

    open fun stringLiteral(): Rule<Statement> = choice(
        doubleQuoteString(),
        singleQuoteString(),
    )

    open fun doubleQuoteString(): Rule<Statement> = sequence(
        char('"'),
        zeroOrMore(
            choice(
                oneOrMore(noneOfChars("\"\\")),
                sequence(char('\\'), anyChar()),
            ),
        ),
        push {
            // TODO speed benefit seems dubious with cache?
            val text = it.previousMatch!!.toString()
            if (text.length <= 16) stringCache.getOrPut(text) { StringLiteral(text) } else StringLiteral(text)
        },
        char('"'),
    )

    open fun singleQuoteString(): Rule<Statement> = sequence(
        char('\''),
        zeroOrMore(
            choice(
                oneOrMore(noneOfChars("'\\")),
                sequence(char('\\'), anyChar()),
            ),
        ),
        push {
            // TODO speed benefit seems dubious with cache?
            val text = it.previousMatch!!.toString()
            if (text.length <= 16) stringCache.getOrPut(text) { StringLiteral(text) } else StringLiteral(text)
        },
        char('\''),
    )

    open fun regexLiteral(): Rule<Statement> = sequence(
        char('/'),
        testNot(choice(char('/'), char('*'))),
        sequence(
            oneOrMore(regexBodyChar()),
        ),
        push {
            val value = it.previousMatch!!.toString()
            RegexLiteral(value)
        },
        char('/'),
        sequence(
            zeroOrMore(regexFlag()),
        ),
        push {
            val flags = it.previousMatch!!.toString()
            val regexLiteral = pop(it) as RegexLiteral
            RegexLiteral(regexLiteral.value, flags)
        },
    )

    open fun regexBodyChar(): Rule<Statement> = choice(
        oneOrMore(noneOfChars("/[\\\r\n")),
        sequence(
            char('\\'),
            anyChar(),
        ),
        regexCharacterClass(),
    )

    open fun regexCharacterClass(): Rule<Statement> = sequence(
        char('['),
        zeroOrMore(
            choice(
                oneOrMore(noneOfChars("]\\\\\r\n")),
                sequence(
                    char('\\'),
                    anyChar(),
                ),
            ),
        ),
        char(']'),
    )

    open fun regexFlag(): Rule<Statement> = choice(
        oneOrMore(charRange('a', 'z')),
        oneOrMore(charRange('A', 'Z')),
    )

    open fun numberLiteral(): Rule<Statement> = choice(
        sequence(
            test(char('0')),
            choice(
                sequence(
                    test(sequence(char('0'), anyOfChars("xX"))),
                    hexLiteral(),
                ),
                sequence(
                    test(sequence(char('0'), anyOfChars("bB"))),
                    binaryLiteral(),
                ),
                sequence(
                    test(sequence(zeroOrMore(digit()), char('.'))),
                    decimalLiteral(),
                ),
                integerLiteral(),
            ),
        ),
        sequence(
            test(sequence(zeroOrMore(digit()), char('.'))),
            decimalLiteral(),
        ),
        integerLiteral(),
    )

    open fun decimalLiteral(): Rule<Statement> = sequence(
        choice(
            // TODO is this faster than the optional version?
            sequence(
                oneOrMore(digit()),
                char('.'),
                zeroOrMore(digit()),
            ),
            sequence(
                char('.'),
                oneOrMore(digit()),
            ),
        ),
        push {
            Number.SimpleNumber.DecimalNumber(it.previousMatch.toString().toBigDecimal())
        },
        optional(scientificExponent()),
    )

    open fun integerLiteral(): Rule<Statement> = sequence(
        oneOrMore(digit()),
        push {
            val text = it.previousMatch!!
            if (text.length == 1) {
                smallIntegerCache[text[0].code - '0'.code]
            } else if (text.length <= 18) {
                val longVal = text.toString().toLong()
                if (longVal in 0..255) smallIntegerCache[longVal.toInt()]
                else Number.SimpleNumber.IntegerNumber(BigInteger.valueOf(longVal))
            } else {
                Number.SimpleNumber.IntegerNumber(text.toString().toBigInteger())
            }
        },
        optional(scientificExponent()),
    )

    open fun hexLiteral(): Rule<Statement> = sequence(
        sequence(
            char('0'),
            anyOfChars("xX"),
            oneOrMore(anyOfChars("0123456789abcdefABCDEF")),
        ),
        push {
            Number.HexadecimalNumber(it.previousMatch.toString())
        },
    )

    open fun binaryLiteral(): Rule<Statement> = sequence(
        sequence(
            char('0'),
            anyOfChars("bB"),
            oneOrMore(anyOfChars("01")),
        ),
        push {
            Number.BinaryNumber(it.previousMatch.toString())
        },
    )

    open fun signedIntegerLiteral(): Rule<Statement> = sequence(
        sequence(
            optional(anyOfChars("+-")),
            oneOrMore(digit()),
        ),
        push {
            val text = it.previousMatch.toString()
            val bigInt = if (text.length <= 18) BigInteger.valueOf(text.toLong()) else text.toBigInteger()
            Number.SimpleNumber.IntegerNumber(bigInt)
        },
    )

    open fun scientificExponent(): Rule<Statement> = sequence(
        anyOfChars("eE"),
        signedIntegerLiteral(),
        push {
            val exponent = pop(it) as Number.SimpleNumber.IntegerNumber
            val coefficient = pop(it) as Number.SimpleNumber
            Number.ScientificNumber(coefficient, exponent)
        },
    )

    open fun keywordPrefixExpression(): Rule<Statement> = sequence(
        test(anyOfChars("tdnva")),
        choice(
            sequence(
                test(char('t')),
                sequence(
                    test(sequence(string("typeof"), whitespace())),
                    keywordTypeOf(),
                ),
            ),
            sequence(
                test(char('d')),
                sequence(
                    test(sequence(string("delete"), whitespace())),
                    keywordDelete(),
                ),
            ),
            sequence(
                test(char('n')),
                sequence(
                    test(sequence(string("new"), whitespace())),
                    keywordNew(),
                ),
            ),
            sequence(
                test(char('v')),
                sequence(
                    test(sequence(string("void"), whitespace())),
                    keywordVoid(),
                ),
            ),
            sequence(
                test(char('a')),
                sequence(
                    test(sequence(string("await"), whitespace())),
                    keywordAwait(),
                ),
            ),
        ),
    )

    open fun keywordTypeOf(): Rule<Statement> = sequence(
        string("typeof "),
        zeroOrMore(whitespace()),
        expression(),
        push {
            val expression = pop(it) as Expression
            PrefixExpression.TypeOf(expression)
        },
    )

    open fun keywordDelete(): Rule<Statement> = sequence(
        string("delete "),
        zeroOrMore(whitespace()),
        expression(),
        push {
            val expression = pop(it) as Expression
            PrefixExpression.Delete(expression)
        },
    )

    open fun keywordNew(): Rule<Statement> = sequence(
        string("new "),
        zeroOrMore(whitespace()),
        expression(),
        push {
            val expression = pop(it) as Expression
            PrefixExpression.New(expression)
        },
    )

    open fun keywordVoid(): Rule<Statement> = sequence(
        string("void "),
        zeroOrMore(whitespace()),
        expression(),
        push {
            val expression = pop(it) as Expression
            PrefixExpression.Void(expression)
        },
    )

    open fun keywordAwait(): Rule<Statement> = sequence(
        string("await "),
        zeroOrMore(whitespace()),
        expression(),
        push {
            val expression = pop(it) as Expression
            PrefixExpression.Await(expression)
        },
    )

    open fun prefixExpression(): Rule<Statement> = choice(
        sequence(
            test(char('!')),
            prefixNot(),
        ),
        sequence(
            test(char('~')),
            prefixBitwiseNot(),
        ),
        sequence(
            test(char('+')),
            choice(
                sequence(
                    test(string("++")),
                    prefixIncrement(),
                ),
                prefixPlus(),
            ),
        ),
        sequence(
            test(char('-')),
            choice(
                sequence(
                    test(string("--")),
                    prefixDecrement(),
                ),
                prefixMinus(),
            ),
        ),
    )

    open fun prefixIncrement(): Rule<Statement> = sequence(
        string("++"),
        zeroOrMore(whitespace()),
        primaryExpression(),
        push {
            val expression = pop(it) as Expression
            PrefixExpression.Increment(expression)
        },
    )

    open fun prefixDecrement(): Rule<Statement> = sequence(
        string("--"),
        zeroOrMore(whitespace()),
        primaryExpression(),
        push {
            val expression = pop(it) as Expression
            PrefixExpression.Decrement(expression)
        },
    )

    open fun prefixNot(): Rule<Statement> = sequence(
        exclamation,
        zeroOrMore(whitespace()),
        primaryExpression(),
        push {
            val expression = pop(it) as Expression
            PrefixExpression.Not(expression)
        },
    )

    open fun prefixBitwiseNot(): Rule<Statement> = sequence(
        tilde,
        zeroOrMore(whitespace()),
        primaryExpression(),
        push {
            val expression = pop(it) as Expression
            PrefixExpression.BitwiseNot(expression)
        },
    )

    open fun prefixPlus(): Rule<Statement> = sequence(
        plus,
        zeroOrMore(whitespace()),
        primaryExpression(),
        push {
            val expression = pop(it) as Expression
            PrefixExpression.Plus(expression)
        },
    )

    open fun prefixMinus(): Rule<Statement> = sequence(
        minus,
        zeroOrMore(whitespace()),
        primaryExpression(),
        push {
            val expression = pop(it) as Expression
            PrefixExpression.Minus(expression)
        },
    )

    open fun postfixExpression(): Rule<Statement> = choice(
        postfixIncrement(),
        postfixDecrement(),
    )

    open fun postfixIncrement(): Rule<Statement> = sequence(
        zeroOrMore(whitespace()),
        string("++"),
        push {
            val expression = pop(it) as Expression
            PostfixExpression.Increment(expression)
        },
    )

    open fun postfixDecrement(): Rule<Statement> = sequence(
        zeroOrMore(whitespace()),
        string("--"),
        push {
            val expression = pop(it) as Expression
            PostfixExpression.Decrement(expression)
        },
    )

    open fun callOrIndex(): Rule<Statement> = sequence(
        test(anyOfChars("([")),
        choice(
            asFunctionCall(),
            asArrayReference(),
        ),
        zeroOrMore(sameLineWhitespace()),
    )

    open fun asChainedCall(): Rule<Statement> = sequence(
        choice(
            period,
            sequence(
                test(sequence(oneOrMore(whitespace()), period)),
                oneOrMore(whitespace()),
                period,
            ),
        ),
        zeroOrMore(whitespace()),
        choice(
            sequence(
                test(anyOfChars("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ_$\u00E6\u00F8\u00E5\u00C6\u00D8\u00C5")),
                identifier(),
            ),
            sequence(
                test(leftParenthesis),
                enclosedExpression(),
            ),
            sequence(
                test(anyOfChars("!~+-")),
                prefixExpression(),
            ),
            keywordPrefixExpression(),
            literal(),
        ),
        zeroOrMore(sameLineWhitespace()),
        zeroOrMore(callOrIndex()),
        optional(asChainedCall()),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            ChainedCall(left, right)
        },
    )

    open fun multiplicativeExpression(): Rule<Statement> = sequence(
        primaryExpression(),
        zeroOrMore(
            choice(
                sequence(
                    test(char('*')),
                    multiplication(),
                ),
                sequence(
                    test(char('/')),
                    division(),
                ),
                sequence(
                    test(char('%')),
                    modulo(),
                ),
            ),
        ),
    )

    open fun multiplication(): Rule<Statement> = sequence(
        star,
        testNot(equalChar),
        zeroOrMore(whitespace()),
        primaryExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            ArithmeticExpression.Multiplication(left, right)
        },
    )

    open fun division(): Rule<Statement> = sequence(
        slash,
        testNot(choice(slash, star, equalChar)),
        zeroOrMore(whitespace()),
        primaryExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            ArithmeticExpression.Division(left, right)
        },
    )

    open fun modulo(): Rule<Statement> = sequence(
        percent,
        testNot(equalChar),
        zeroOrMore(whitespace()),
        primaryExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            ArithmeticExpression.Modulo(left, right)
        },
    )

    open fun additativeExpression(): Rule<Statement> = sequence(
        multiplicativeExpression(),
        zeroOrMore(
            choice(
                sequence(
                    test(char('+')),
                    addition(),
                ),
                sequence(
                    test(char('-')),
                    subtraction(),
                ),
                sequence(
                    test(sequence(oneOrMore(whitespace()), anyOfChars("+-"))),
                    oneOrMore(whitespace()),
                    choice(
                        sequence(
                            test(char('+')),
                            addition(),
                        ),
                        sequence(
                            test(char('-')),
                            subtraction(),
                        ),
                    ),
                ),
            ),
        ),
    )

    open fun addition(): Rule<Statement> = sequence(
        plus,
        testNot(equalChar),
        zeroOrMore(whitespace()),
        multiplicativeExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            ArithmeticExpression.Addition(left, right)
        },
    )

    open fun subtraction(): Rule<Statement> = sequence(
        minus,
        testNot(equalChar),
        zeroOrMore(whitespace()),
        multiplicativeExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            ArithmeticExpression.Subtraction(left, right)
        },
    )

    open fun bitwiseShiftExpression(): Rule<Statement> = sequence(
        additativeExpression(),
        zeroOrMore(
            sequence(
                test(choice(string(">>>"), string(">>"), string("<<"))),
                choice(
                    unsignedRightShift(),
                    rightShift(),
                    leftShift(),
                ),
            ),
        ),
    )

    open fun unsignedRightShift(): Rule<Statement> = sequence(
        string(">>>"),
        testNot(char('=')),
        zeroOrMore(whitespace()),
        additativeExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            BitwiseExpression.UnsignedRightShift(left, right)
        },
    )

    open fun rightShift(): Rule<Statement> = sequence(
        string(">>"),
        testNot(char('=')),
        zeroOrMore(whitespace()),
        additativeExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            BitwiseExpression.RightShift(left, right)
        },
    )

    open fun leftShift(): Rule<Statement> = sequence(
        string("<<"),
        testNot(char('=')),
        zeroOrMore(whitespace()),
        additativeExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            BitwiseExpression.LeftShift(left, right)
        },
    )

    open fun logicComparison(): Rule<Statement> = sequence(
        bitwiseShiftExpression(),
        zeroOrMore(
            sequence(
                test(anyOfChars("=!<>")),
                choice(
                    nonCoercingEqualsComparison(),
                    nonCoercingNotEqualsComparison(),
                    equalsComparison(),
                    notEqualsComparison(),
                    lessThanOrEqualComparison(),
                    greaterThanOrEqualComparison(),
                    lessThanComparison(),
                    greaterThanComparison(),
                ),
            ),
        ),
    )

    open fun nonCoercingEqualsComparison(): Rule<Statement> = sequence(
        string("==="),
        zeroOrMore(whitespace()),
        bitwiseShiftExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            LogicExpression.NonCoercingEquals(left, right)
        },
    )

    open fun nonCoercingNotEqualsComparison(): Rule<Statement> = sequence(
        string("!=="),
        zeroOrMore(whitespace()),
        bitwiseShiftExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            PrefixExpression.Not(LogicExpression.NonCoercingEquals(left, right))
        },
    )

    open fun equalsComparison(): Rule<Statement> = sequence(
        string("=="),
        testNot(char('=')),
        zeroOrMore(whitespace()),
        bitwiseShiftExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            LogicExpression.Equals(left, right)
        },
    )

    open fun notEqualsComparison(): Rule<Statement> = sequence(
        string("!="),
        testNot(char('=')),
        zeroOrMore(whitespace()),
        bitwiseShiftExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            PrefixExpression.Not(LogicExpression.Equals(left, right))
        },
    )

    open fun lessThanOrEqualComparison(): Rule<Statement> = sequence(
        string("<="),
        zeroOrMore(whitespace()),
        bitwiseShiftExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            LogicExpression.LessThanOrEqual(left, right)
        },
    )

    open fun greaterThanOrEqualComparison(): Rule<Statement> = sequence(
        string(">="),
        zeroOrMore(whitespace()),
        bitwiseShiftExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            LogicExpression.GreaterThanOrEqual(left, right)
        },
    )

    open fun lessThanComparison(): Rule<Statement> = sequence(
        string("<"),
        testNot(choice(char('='), char('<'))),
        zeroOrMore(whitespace()),
        bitwiseShiftExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            LogicExpression.LessThan(left, right)
        },
    )

    open fun greaterThanComparison(): Rule<Statement> = sequence(
        string(">"),
        testNot(char('=')),
        zeroOrMore(whitespace()),
        bitwiseShiftExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            LogicExpression.GreaterThan(left, right)
        },
    )

    open fun bitwiseAndExpression(): Rule<Statement> = sequence(
        logicComparison(),
        zeroOrMore(
            sequence(
                test(sequence(char('&'), testNot(char('&')))),
                bitwiseAnd(),
            ),
        ),
    )

    open fun bitwiseAnd(): Rule<Statement> = sequence(
        char('&'),
        testNot(choice(char('&'), char('='))),
        zeroOrMore(whitespace()),
        logicComparison(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            BitwiseExpression.And(left, right)
        },
    )

    open fun bitwiseXorExpression(): Rule<Statement> = sequence(
        bitwiseAndExpression(),
        zeroOrMore(
            sequence(
                test(char('^')),
                bitwiseXor(),
            ),
        ),
    )

    open fun bitwiseXor(): Rule<Statement> = sequence(
        char('^'),
        testNot(char('=')),
        zeroOrMore(whitespace()),
        bitwiseAndExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            BitwiseExpression.Xor(left, right)
        },
    )

    open fun bitwiseOrExpression(): Rule<Statement> = sequence(
        bitwiseXorExpression(),
        zeroOrMore(
            sequence(
                test(sequence(char('|'), testNot(char('|')))),
                bitwiseOr(),
            ),
        ),
    )

    open fun bitwiseOr(): Rule<Statement> = sequence(
        char('|'),
        testNot(choice(char('|'), char('='))),
        zeroOrMore(whitespace()),
        bitwiseXorExpression(),
        push {
            val right = pop(it) as Expression
            val left = pop(it) as Expression
            BitwiseExpression.Or(left, right)
        },
    )

    open fun logicalConjunctionExpression(): Rule<Statement> = sequence(
        bitwiseOrExpression(),
        zeroOrMore(
            sequence(
                choice(
                    string("&&"),
                    sequence(
                        test(sequence(anyOfChars(" \t\r\n\u000B\u000C/"), oneOrMore(whitespace()), string("&&"))),
                        oneOrMore(whitespace()),
                        string("&&"),
                    ),
                ),
                zeroOrMore(whitespace()),
                bitwiseOrExpression(),
                push {
                    val right = pop(it) as Expression
                    val left = pop(it) as Expression
                    LogicExpression.LogicalAnd(left, right)
                },
            ),
        ),
    )

    open fun logicDisjunctionExpression(): Rule<Statement> = sequence(
        logicalConjunctionExpression(),
        zeroOrMore(
            sequence(
                choice(
                    string("||"),
                    sequence(
                        test(sequence(anyOfChars(" \t\r\n\u000B\u000C/"), oneOrMore(whitespace()), string("||"))),
                        oneOrMore(whitespace()),
                        string("||"),
                    ),
                ),
                zeroOrMore(whitespace()),
                logicalConjunctionExpression(),
                push {
                    val right = pop(it) as Expression
                    val left = pop(it) as Expression
                    LogicExpression.LogicalOr(left, right)
                },
            ),
        ),
    )

    open fun ternaryExpression(): Rule<Statement> = choice(
        sequence(
            test(char('?')),
            char('?'),
            zeroOrMore(whitespace()),
            expression(),
            zeroOrMore(whitespace()),
            char(':'),
            zeroOrMore(whitespace()),
            expression(),
            push {
                val expression = pop(it) as Expression
                val right = pop(it) as Expression
                val left = pop(it) as Expression
                TernaryExpression(left, right, expression)
            },
        ),
        sequence(
            test(sequence(anyOfChars(" \t\r\n\u000B\u000C/"), oneOrMore(whitespace()), char('?'))),
            oneOrMore(whitespace()),
            char('?'),
            zeroOrMore(whitespace()),
            expression(),
            zeroOrMore(whitespace()),
            char(':'),
            zeroOrMore(whitespace()),
            expression(),
            push {
                val expression = pop(it) as Expression
                val right = pop(it) as Expression
                val left = pop(it) as Expression
                TernaryExpression(left, right, expression)
            },
        ),
    )

    open fun asArrayReference(): Rule<Statement> = sequence(
        leftSquareBracket,
        zeroOrMore(whitespace()),
        expression(),
        zeroOrMore(whitespace()),
        rightSquareBracket,
        push {
            val reference = pop(it) as Expression
            val array = pop(it) as Expression
            ArrayReference(array, reference)
        },
    )

    open fun asFunctionCall(): Rule<Statement> = sequence(
        leftParenthesis,
        zeroOrMore(whitespace()),
        push {
            val expression = pop(it) as Expression
            FunctionCall(expression)
        },
        optional(
            sequence(
                testNot(rightParenthesis),
                expression(),
                action {
                    val parameter = it.stack.pop() as Expression
                    val functionCall = it.stack.peek() as FunctionCall
                    functionCall.withParameters(parameter)
                    true
                },
                zeroOrMore(
                    sequence(
                        test(choice(comma, sequence(anyOfChars(" \t\r\n\u000B\u000C/"), oneOrMore(whitespace()), comma))),
                        zeroOrMore(whitespace()),
                        char(','),
                        zeroOrMore(whitespace()),
                        expression(),
                        action {
                            val parameter = it.stack.pop() as Expression
                            val functionCall = it.stack.peek() as FunctionCall
                            functionCall.withParameters(parameter)
                            true
                        },
                    ),
                ),
            ),
        ),
        zeroOrMore(whitespace()),
        rightParenthesis,
    )

    open fun templateLiteral(): Rule<Statement> = sequence(
        char('`'),
        push { TemplateLiteral() },
        zeroOrMore(
            templateLiteralPart(),
        ),
        char('`'),
    )

    open fun templateLiteralPart(): Rule<Statement> = choice(
        templateLiteralExpression(),
        templateLiteralString(),
    )

    open fun templateLiteralExpression(): Rule<Statement> = sequence(
        string("\${"),
        zeroOrMore(whitespace()),
        expression(),
        zeroOrMore(whitespace()),
        char('}'),
        push {
            val expression = pop(it) as Expression
            val templateLiteral = pop(it) as TemplateLiteral
            templateLiteral.withPart(TemplateLiteral.TemplateLiteralPart.ExpressionPart(expression))
        },
    )

    open fun templateLiteralString(): Rule<Statement> = sequence(
        oneOrMore(
            choice(
                sequence(char('\\'), anyChar()),
                sequence(char('$'), testNot(char('{'))),
                noneOfChars("`\\$"),
            ),
        ),
        push {
            val text = it.previousMatch!!.toString()
            val templateLiteral = pop(it) as TemplateLiteral
            templateLiteral.withPart(TemplateLiteral.TemplateLiteralPart.StringPart(text))
        },
    )

    open fun objectLiteral() = sequence(
        leftCurlyBracket,
        push { ObjectLiteral() },
        zeroOrMore(whitespace()),
        optional(
            sequence(
                testNot(rightCurlyBracket),
                objectProperty(),
                zeroOrMore(
                    sequence(
                        test(choice(comma, sequence(anyOfChars(" \t\r\n\u000B\u000C/"), oneOrMore(whitespace()), comma))),
                        zeroOrMore(whitespace()),
                        comma,
                        zeroOrMore(whitespace()),
                        testNot(rightCurlyBracket),
                        objectProperty(),
                    ),
                ),
                optional(
                    sequence(
                        zeroOrMore(whitespace()),
                        comma,
                    ),
                ),
            )
        ),
        zeroOrMore(whitespace()),
        rightCurlyBracket,
    )

    open fun objectProperty() = sequence(
        objectPropertyKey(),
        zeroOrMore(whitespace()),
        colon,
        zeroOrMore(whitespace()),
        expression(),
        action {
            val expression = it.stack.pop() as Expression
            val key = it.stack.pop() as Expression
            val objectLiteral = it.stack.peek() as ObjectLiteral
            objectLiteral.withProperty(key, expression)
            true
        },
    )

    open fun objectPropertyKey(): Rule<Statement> = choice(
        sequence(
            test(anyOfChars("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ_$")),
            identifier(),
        ),
        sequence(
            test(anyOfChars("'\"")),
            stringLiteral(),
        ),
        sequence(
            test(anyOfChars("0123456789.")),
            numberLiteral(),
        ),
        identifier(),
    )

    open fun array() = sequence(
        leftSquareBracket,
        push { ArrayLiteral() },
        zeroOrMore(whitespace()),
        optional(
            sequence(
                testNot(rightSquareBracket),
                expression(),
                action {
                    val expression = it.stack.pop() as Expression
                    val array = it.stack.peek() as ArrayLiteral
                    array.withExpression(expression)
                    true
                },
                zeroOrMore(
                    sequence(
                        test(
                            choice(
                                comma,
                                sequence(
                                    anyOfChars(" \t\r\n\u000B\u000C/"),
                                    oneOrMore(whitespace()),
                                    comma,
                                ),
                            ),
                        ),
                        zeroOrMore(whitespace()),
                        comma,
                        zeroOrMore(whitespace()),
                        testNot(rightSquareBracket),
                        expression(),
                        action {
                            val literal = it.stack.pop() as Expression
                            val array = it.stack.peek() as ArrayLiteral
                            array.withExpression(literal)
                            true
                        },
                    ),
                ),
                optional(
                    sequence(
                        zeroOrMore(whitespace()),
                        comma,
                    ),
                ),
            ),
        ),

        zeroOrMore(whitespace()),
        rightSquareBracket,
    )

    open fun declaration() = choice(
        sequence(
            test(string("var")),
            variable(),
        ),
        sequence(
            test(string("let")),
            let(),
        ),
        sequence(
            test(string("const")),
            constant(),
        ),
    )

    open fun variable() = sequence(
        string("var"),
        oneOrMore(sameLineWhitespace()),
        push { Declaration.Variable() },
        lvalueExpressions(),
    )

    open fun constant() = sequence(
        string("const"),
        oneOrMore(sameLineWhitespace()),
        push { Declaration.Constant() },
        lvalueExpressions(),
    )

    open fun let() = sequence(
        string("let"),
        oneOrMore(sameLineWhitespace()),
        push { Declaration.Let() },
        lvalueExpressions(),
    )

    open fun lvalueExpressions(): Rule<Statement> = sequence(
        lvalueExpression(),
        zeroOrMore(
            sequence(
                test(
                    choice(
                        char(','),
                        sequence(
                            oneOrMore(sameLineWhitespace()),
                            char(','),
                        ),
                    ),
                ),
                zeroOrMore(sameLineWhitespace()),
                char(','),
                zeroOrMore(whitespace()),
                lvalueExpression(),
            )
        ),
    )

    open fun lvalueExpression(): Rule<Statement> = sequence(
        identifier(),
        zeroOrMore(sameLineWhitespace()),
        choice(
            sequence(
                test(char('=')),
                char('='),
                testNot(choice(equalChar, char('>'))),
                zeroOrMore(whitespace()),
                expression(),
                push {
                    val expression = pop(it) as Expression
                    val lvalue = pop(it) as Identifier
                    val declaration = pop(it) as Declaration<*>
                    declaration.withDeclarion(lvalue, expression)
                },
            ),
            push {
                val lvalue = pop(it) as Identifier
                val declaration = pop(it) as Declaration<*>
                declaration.withDeclarion(lvalue, Undefined)
            },
        ),
    )

    override fun whitespace(): Rule<Statement> = choice(
        oneOrMore(anyOfChars(" \t\r\n\u000B\u000C")),
        sequence(
            test(char('/')),
            comment(),
        ),
    )

    open fun ignorable() = choice(
        oneOrMore(anyOfChars(";\n\r \t\u000B\u000C")),
        sequence(
            test(char('/')),
            comment(),
        ),
    )

    open fun comment(): Rule<Statement> = sequence(
        char('/'),
        choice(
            sequence(
                char('/'),
                zeroOrMore(noneOfChars("\n\r")),
            ),
            sequence(
                char('*'),
                zeroOrMore(
                    choice(
                        oneOrMore(noneOfChars("*")),
                        sequence(char('*'), testNot(char('/'))),
                    ),
                ),
                string("*/"),
            ),
        ),
    )

    open fun sameLineWhitespace(): Rule<Statement> = choice(
        oneOrMore(anyOfChars(" \t\u000B\u000C")),
        sequence(
            test(string("/*")),
            blockComment(),
        ),
    )

    open fun blockComment(): Rule<Statement> = sequence(
        string("/*"),
        zeroOrMore(
            choice(
                oneOrMore(noneOfChars("*")),
                sequence(char('*'), testNot(char('/'))),
            ),
        ),
        string("*/"),
    )

    val colon = char(':')
    val semiColon = char(';')
    val period = char('.')
    val comma = char(',')

    val leftParenthesis = char('(')
    val rightParenthesis = char(')')
    val leftSquareBracket = char('[')
    val rightSquareBracket = char(']')
    val leftCurlyBracket = char('{')
    val rightCurlyBracket = char('}')

    val equalChar = char('=')
    val plus = char('+')
    val exclamation = char('!')
    val tilde = char('~')
    val minus = char('-')
    val star = char('*')
    val slash = char('/')
    val percent = char('%')
}