package dk.rohdef.rfsimplejs.ast2

import com.github.mpe85.grampa.createGrammar
import com.github.mpe85.grampa.parser.Parser
import dk.rohdef.rfsimplejs.ParserEvents
import dk.rohdef.rfsimplejs.ast2.statement.*
import dk.rohdef.rfsimplejs.ast2.statement.binaryExpressions.ArithmeticExpression
import dk.rohdef.rfsimplejs.ast2.statement.binaryExpressions.LogicExpression
import dk.rohdef.rfsimplejs.ast2.statement.literals.ArrayLiteral
import dk.rohdef.rfsimplejs.ast2.statement.literals.Number
import dk.rohdef.rfsimplejs.ast2.statement.literals.ObjectLiteral
import dk.rohdef.rfsimplejs.ast2.statement.literals.StringLiteral
import dk.rohdef.rfsimplejs.ast2.statement.logic.*
import dk.rohdef.rfsimplejs.grammar.JavaScriptGrammar
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue
import dk.rohdef.rfsimplejs.ast2.statement.literals.Boolean as AstBoolean

@DisplayName("Combinations of code")
class ALittleMoreTest : FunSpec({
    val grammar = JavaScriptGrammar::class.createGrammar()
    val parser = Parser(grammar).apply { registerListener(ParserEvents()) }

    beforeSpec {
        val warmupScript = """
            (function(){
                "use strict";
                var a = 1, b = "hello", c = [1, 2, { x: 3, y: true, z: null, u: undefined }];
                var map = { foo: 'bar', baz: 123, nested: { a: [1, 2, 3] } };
                function calc(d, n) {
                    var m = d.getMonth() + 1, g = d.getDate();
                    if (m < 10) m = '0' + m;
                    var t = d.getTime() + n * 86400000;
                    return new Date(t);
                }
                function parse(s) {
                    s = String(s || '').trim();
                    if (!s) return null;
                    var m = s.match(/^(\d{4})-(\d{2})-(\d{2})$/);
                    if (m) return new Date(+m[1], +m[2] - 1, +m[3]);
                    return null;
                }
                for (var i = 0; i < 20; i++) {
                    switch (i % 3) {
                        case 0: c.push(i); break;
                        case 1: c[0] = calc(new Date(), i); break;
                        default: continue;
                    }
                }
                try {
                    var res = (a > 0 ? b : 'default');
                    res = res + (map.foo || 'none');
                } catch (e) {
                    var err = e;
                } finally {
                    var fin = true;
                }
            })();
        """.trimIndent()
        repeat(100) { parser.run(warmupScript) }
    }

    test("semicolon") {
        val code = """
            "use strict";
        """.trimIndent()

        val result = parser.run(code)
        val program = result.stackTop

        program shouldBe Program(
            StringLiteral("use strict"),
        )
    }

    test("using various variables") {
        val code = """
            "use strict";
            var TOKEN="id-10-t", IS_PREVIEW=false;

            var WEEKDAYS=['Sunday','Montag','martes','onsdag','Thursday','Freitag','sábado'];
            var SHORT_WEEKDAYS=['Sun','Mo','mar','ons','Thu','Fr','sáb'];
            var MONTHS=['January','Februar','marzo','april','May','Juni','julio','august','September','Oktober','noviembre','december'];
            var SHORT_MONTHS=['Jan','Feb','mar','apr','May','Jun','jul','aug','Sep','Okt','nov','dec'];
            var GROUP_NAMES={day:'Day',evening:'Abend',night:'noche',long:'lang',fullDay:'Full day',sick:'krank'};
        """.trimIndent()

        val result = parser.run(code)
        val program = result.stackTop

        program shouldBe Program(
            StringLiteral("use strict"),

            Declaration.Variable(
                Identifier("TOKEN") to StringLiteral("id-10-t"),
                Identifier("IS_PREVIEW") to AstBoolean.False,
            ),

            Declaration.Variable(
                Identifier("WEEKDAYS") to ArrayLiteral(
                    StringLiteral("Sunday"),
                    StringLiteral("Montag"),
                    StringLiteral("martes"),
                    StringLiteral("onsdag"),
                    StringLiteral("Thursday"),
                    StringLiteral("Freitag"),
                    StringLiteral("sábado"),
                ),
            ),

            Declaration.Variable(
                Identifier("SHORT_WEEKDAYS") to ArrayLiteral(
                    StringLiteral("Sun"),
                    StringLiteral("Mo"),
                    StringLiteral("mar"),
                    StringLiteral("ons"),
                    StringLiteral("Thu"),
                    StringLiteral("Fr"),
                    StringLiteral("sáb"),
                ),
            ),

            Declaration.Variable(
                Identifier("MONTHS") to ArrayLiteral(
                    StringLiteral("January"),
                    StringLiteral("Februar"),
                    StringLiteral("marzo"),
                    StringLiteral("april"),
                    StringLiteral("May"),
                    StringLiteral("Juni"),
                    StringLiteral("julio"),
                    StringLiteral("august"),
                    StringLiteral("September"),
                    StringLiteral("Oktober"),
                    StringLiteral("noviembre"),
                    StringLiteral("december"),
                ),
            ),

            Declaration.Variable(
                Identifier("SHORT_MONTHS") to ArrayLiteral(
                    StringLiteral("Jan"),
                    StringLiteral("Feb"),
                    StringLiteral("mar"),
                    StringLiteral("apr"),
                    StringLiteral("May"),
                    StringLiteral("Jun"),
                    StringLiteral("jul"),
                    StringLiteral("aug"),
                    StringLiteral("Sep"),
                    StringLiteral("Okt"),
                    StringLiteral("nov"),
                    StringLiteral("dec"),
                ),
            ),

            Declaration.Variable(
                Identifier("GROUP_NAMES") to ObjectLiteral(
                    Identifier("day") to StringLiteral("Day"),
                    Identifier("evening") to StringLiteral("Abend"),
                    Identifier("night") to StringLiteral("noche"),
                    Identifier("long") to StringLiteral("lang"),
                    Identifier("fullDay") to StringLiteral("Full day"),
                    Identifier("sick") to StringLiteral("krank"),
                ),
            )
        )
    }

    test("defining functions") {
        val code = """
            function iso(d){var m=d.getMonth()+1,g=d.getDate();return d.getFullYear()+'-'+(m<10?'0':'')+m+'-'+(g<10?'0':'')+g;}
            function fromIso(s){var d=String(s).split('-');return new Date(+d[0],+d[1]-1,+d[2]);}
        """.trimIndent()

        val result = parser.run(code)
        val program = result.stackTop

        program shouldBe Program(
            Declaration.Variable(
                Identifier("iso") to
                        FunctionExpression(
                            FunctionExpression.Parameters()
                                .withParameter(Identifier("d")),
                            BlockStatement(
                                Declaration.Variable(
                                    Identifier("m") to
                                            ArithmeticExpression.Addition(
                                                ChainedCall(
                                                    Identifier("d"),
                                                    FunctionCall(
                                                        Identifier("getMonth")
                                                    ),
                                                ),
                                                Number.SimpleNumber.IntegerNumber(1),
                                            ),
                                    Identifier("g") to
                                            ChainedCall(
                                                Identifier("d"),
                                                FunctionCall(
                                                    Identifier("getDate")
                                                ),
                                            )
                                ),

                                Return.Expression(
                                    ArithmeticExpression.Addition(
                                        ArithmeticExpression.Addition(
                                            ArithmeticExpression.Addition(
                                                ArithmeticExpression.Addition(
                                                    ArithmeticExpression.Addition(
                                                        ArithmeticExpression.Addition(
                                                            ChainedCall(
                                                                Identifier("d"),
                                                                FunctionCall(
                                                                    Identifier("getFullYear")
                                                                ),
                                                            ),
                                                            StringLiteral("-"),
                                                        ),
                                                        EnclosedExpression(
                                                            TernaryExpression(
                                                                LogicExpression.LessThan(
                                                                    Identifier("m"),
                                                                    Number.SimpleNumber.IntegerNumber(10)
                                                                ),
                                                                StringLiteral("0"),
                                                                StringLiteral(""),
                                                            ),
                                                        ),
                                                    ),
                                                    Identifier("m"),
                                                ),
                                                StringLiteral("-"),
                                            ),
                                            EnclosedExpression(
                                                TernaryExpression(
                                                    LogicExpression.LessThan(
                                                        Identifier("g"),
                                                        Number.SimpleNumber.IntegerNumber(10)
                                                    ),
                                                    StringLiteral("0"),
                                                    StringLiteral(""),
                                                ),
                                            ),
                                        ),
                                        Identifier("g"),
                                    ),
                                ),
                            ),
                        ),
            ),

            Declaration.Variable(
                Identifier("fromIso") to
                        FunctionExpression(
                            FunctionExpression.Parameters()
                                .withParameter(Identifier("s")),
                            BlockStatement(
                                Declaration.Variable(
                                    Identifier("d") to
                                            ChainedCall(
                                                FunctionCall(
                                                    Identifier("String"),
                                                    Identifier("s"),
                                                ),
                                                FunctionCall(
                                                    Identifier("split"),
                                                    StringLiteral("-"),
                                                ),
                                            ),
                                ),
                                Return.Expression(
                                    PrefixExpression.New(
                                        FunctionCall(
                                            Identifier("Date"),
                                            PrefixExpression.Plus(
                                                ArrayReference(
                                                    Identifier("d"),
                                                    Number.SimpleNumber.IntegerNumber(0)
                                                ),
                                            ),
                                            ArithmeticExpression.Subtraction(
                                                PrefixExpression.Plus(
                                                    ArrayReference(
                                                        Identifier("d"),
                                                        Number.SimpleNumber.IntegerNumber(1)
                                                    ),
                                                ),
                                                Number.SimpleNumber.IntegerNumber(1),
                                            ),
                                            PrefixExpression.Plus(
                                                ArrayReference(
                                                    Identifier("d"),
                                                    Number.SimpleNumber.IntegerNumber(2),
                                                )
                                            ),
                                        ),
                                    ),
                                ),
                            ),
                        ),
            ),
        )
    }

    test("funny") {
        val code = """
                function timeSegments(t){
                  var l=Math.max(0,Math.min(1440,+(t&&t.l)||0));
                  if(l>=1440) return [[0,1440]];
                  var s=((((+(t&&t.s)||0))%1440)+1440)%1440;
                  // Lorem ipsum dolor sit amet,
                  return (s+l<=1440) ? [[s,s+l]] : [[s,1440],[0,s+l-1440]];
                }
            """.trimIndent()

        val result = parser.run(code)
            .stackTop

        result shouldBe Program(
            Declaration.Variable(
                Identifier("timeSegments") to FunctionExpression(
                    FunctionExpression.Parameters()
                        .withParameter("t"),
                    BlockStatement(
                        Declaration.Variable(
                            Identifier("l") to ChainedCall(
                                Identifier("Math"),
                                FunctionCall(
                                    Identifier("max"),
                                    Number.SimpleNumber.IntegerNumber(0),
                                    ChainedCall(
                                        Identifier("Math"),
                                        FunctionCall(
                                            Identifier("min"),
                                            Number.SimpleNumber.IntegerNumber(1440),
                                            LogicExpression.LogicalOr(
                                                PrefixExpression.Plus(
                                                    EnclosedExpression(
                                                        LogicExpression.LogicalAnd(
                                                            Identifier("t"),
                                                            ChainedCall(
                                                                Identifier("t"),
                                                                Identifier("l"),
                                                            ),
                                                        )
                                                    ),
                                                ),
                                                Number.SimpleNumber.IntegerNumber(0),
                                            ),
                                        ),
                                    ),
                                ),
                            ),
                        ),

                        IfStatement(
                            LogicExpression.GreaterThanOrEqual(
                                Identifier("l"),
                                Number.SimpleNumber.IntegerNumber(1440),
                            ),
                            Return.Expression(
                                ArrayLiteral(
                                    ArrayLiteral(
                                        Number.SimpleNumber.IntegerNumber(0),
                                        Number.SimpleNumber.IntegerNumber(1440),
                                    ),
                                ),
                            ),
                        ),

                        Declaration.Variable(
                            Identifier("s") to ArithmeticExpression.Modulo(
                                EnclosedExpression(
                                    ArithmeticExpression.Addition(
                                        EnclosedExpression(
                                            ArithmeticExpression.Modulo(
                                                EnclosedExpression(
                                                    EnclosedExpression(
                                                        LogicExpression.LogicalOr(
                                                            PrefixExpression.Plus(
                                                                EnclosedExpression(
                                                                    LogicExpression.LogicalAnd(
                                                                        Identifier("t"),
                                                                        ChainedCall(
                                                                            Identifier("t"),
                                                                            Identifier("s"),
                                                                        ),
                                                                    ),
                                                                ),
                                                            ),
                                                            Number.SimpleNumber.IntegerNumber(0),
                                                        ),
                                                    ),
                                                ),
                                                Number.SimpleNumber.IntegerNumber(1440),
                                            ),
                                        ),
                                        Number.SimpleNumber.IntegerNumber(1440)
                                    ),
                                ),
                                Number.SimpleNumber.IntegerNumber(1440),
                            ),
                        ),

                        Return.Expression(
                            TernaryExpression(
                                EnclosedExpression(
                                    LogicExpression.LessThanOrEqual(
                                        ArithmeticExpression.Addition(
                                            Identifier("s"),
                                            Identifier("l")
                                        ),
                                        Number.SimpleNumber.IntegerNumber(1440),
                                    ),
                                ),
                                ArrayLiteral(
                                    ArrayLiteral(
                                        Identifier("s"),
                                        ArithmeticExpression.Addition(
                                            Identifier("s"),
                                            Identifier("l"),
                                        ),
                                    ),
                                ),
                                ArrayLiteral(
                                    ArrayLiteral(
                                        Identifier("s"),
                                        Number.SimpleNumber.IntegerNumber(1440),
                                    ),
                                    ArrayLiteral(
                                        Number.SimpleNumber.IntegerNumber(0),
                                        ArithmeticExpression.Subtraction(
                                            ArithmeticExpression.Addition(
                                                Identifier("s"),
                                                Identifier("l"),
                                            ),
                                            Number.SimpleNumber.IntegerNumber(1440),
                                        ),
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )
    }

    context("same line statements without separators") {
        test("for loop followed by function call") {
            val code = "for(var i=0;i<name.length;i++){i} foo();"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ForStatement(
                    Declaration.Variable(
                        Identifier("i") to Number.SimpleNumber.IntegerNumber(0),
                    ),
                    LogicExpression.LessThan(
                        Identifier("i"),
                        ChainedCall(
                            Identifier("name"),
                            Identifier("length"),
                        ),
                    ),
                    PostfixExpression.Increment(
                        Identifier("i"),
                    ),
                    BlockStatement(
                        Identifier("i"),
                    ),
                ),
                FunctionCall(
                    Identifier("foo"),
                ),
            )
        }

        test("for loop followed by variable declaration") {
            val code = "for (var i = 0; i < 10; i++) { x; } var y = 1;"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ForStatement(
                    Declaration.Variable(
                        Identifier("i") to Number.SimpleNumber.IntegerNumber(0),
                    ),
                    LogicExpression.LessThan(
                        Identifier("i"),
                        Number.SimpleNumber.IntegerNumber(10),
                    ),
                    PostfixExpression.Increment(
                        Identifier("i"),
                    ),
                    BlockStatement(
                        Identifier("x"),
                    ),
                ),
                Declaration.Variable(
                    Identifier("y") to Number.SimpleNumber.IntegerNumber(1),
                ),
            )
        }

        test("if statement followed by function call") {
            val code = "if (a) { b(); } foo();"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    Identifier("a"),
                    BlockStatement(
                        FunctionCall(
                            Identifier("b"),
                        ),
                    ),
                ),
                FunctionCall(
                    Identifier("foo"),
                ),
            )
        }

        test("if else statement followed by function call") {
            val code = "if (a) { b(); } else { c(); } foo();"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                IfStatement(
                    Identifier("a"),
                    BlockStatement(
                        FunctionCall(
                            Identifier("b"),
                        ),
                    ),
                    BlockStatement(
                        FunctionCall(
                            Identifier("c"),
                        ),
                    ),
                ),
                FunctionCall(
                    Identifier("foo"),
                ),
            )
        }

        test("while loop followed by function call") {
            val code = "while (a) { b(); } foo();"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                WhileStatement(
                    Identifier("a"),
                    BlockStatement(
                        FunctionCall(
                            Identifier("b"),
                        ),
                    ),
                ),
                FunctionCall(
                    Identifier("foo"),
                ),
            )
        }

        test("function declaration followed by function call") {
            val code = "function bar() { return 1; } foo();"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                Declaration.Variable(
                    Identifier("bar") to FunctionExpression(
                        FunctionExpression.Parameters(),
                        BlockStatement(
                            Return.Expression(
                                Number.SimpleNumber.IntegerNumber(1),
                            ),
                        ),
                    ),
                ),
                FunctionCall(
                    Identifier("foo"),
                ),
            )
        }

        test("switch statement followed by function call") {
            val code = "switch (x) { case 1: break; } foo();"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                Switch(
                    Identifier("x"),
                    mutableListOf(
                        SwitchCase.Match(
                            Number.SimpleNumber.IntegerNumber(1),
                            BlockStatement(
                                Break,
                            ),
                        ),
                    ),
                ),
                FunctionCall(
                    Identifier("foo"),
                ),
            )
        }

        test("consecutive block statements without separators") {
            val code = "for (var i = 0; i < 1; i++) { a; } if (b) { c; } foo();"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ForStatement(
                    Declaration.Variable(
                        Identifier("i") to Number.SimpleNumber.IntegerNumber(0),
                    ),
                    LogicExpression.LessThan(
                        Identifier("i"),
                        Number.SimpleNumber.IntegerNumber(1),
                    ),
                    PostfixExpression.Increment(
                        Identifier("i"),
                    ),
                    BlockStatement(
                        Identifier("a"),
                    ),
                ),
                IfStatement(
                    Identifier("b"),
                    BlockStatement(
                        Identifier("c"),
                    ),
                ),
                FunctionCall(
                    Identifier("foo"),
                ),
            )
        }
    }

    context("chained function call with function parameter") {
        test("chained call with anonymous function parameter across lines") {
            val code = """
                fetch()
                    .catch(function(){});
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ChainedCall(
                    FunctionCall(
                        Identifier("fetch"),
                    ),
                    FunctionCall(
                        Identifier("catch"),
                        FunctionExpression(
                            FunctionExpression.Parameters(),
                            BlockStatement(),
                        ),
                    ),
                ),
            )
        }

        test("chained call with function parameter and return expression") {
            val code = """
                fetch('some-api/foo')
                    .then(function(r){ return r.json(); })
                    .catch(function(){ return false; });
            """.trimIndent()

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                ChainedCall(
                    FunctionCall(
                        Identifier("fetch"),
                        StringLiteral("some-api/foo"),
                    ),
                    ChainedCall(
                        FunctionCall(
                            Identifier("then"),
                            FunctionExpression(
                                FunctionExpression.Parameters()
                                    .withParameter(Identifier("r")),
                                BlockStatement(
                                    Return.Expression(
                                        ChainedCall(
                                            Identifier("r"),
                                            FunctionCall(
                                                Identifier("json"),
                                            ),
                                        ),
                                    ),
                                ),
                            ),
                        ),
                        FunctionCall(
                            Identifier("catch"),
                            FunctionExpression(
                                FunctionExpression.Parameters(),
                                BlockStatement(
                                    Return.Expression(
                                        AstBoolean.False,
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
            )
        }
    }

    context("return without space") {
        test("return object literal without space") {
            val code = "function() { return{a: 3, b: 4} }"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                FunctionExpression(
                    FunctionExpression.Parameters(),
                    BlockStatement(
                        Return.Expression(
                            ObjectLiteral()
                                .withProperty(Identifier("a"), Number.SimpleNumber.IntegerNumber(3))
                                .withProperty(Identifier("b"), Number.SimpleNumber.IntegerNumber(4)),
                        ),
                    ),
                ),
            )
        }

        test("return enclosed expression without space") {
            val code = "function() { return(1 + 2); }"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                FunctionExpression(
                    FunctionExpression.Parameters(),
                    BlockStatement(
                        Return.Expression(
                            EnclosedExpression(
                                ArithmeticExpression.Addition(
                                    Number.SimpleNumber.IntegerNumber(1),
                                    Number.SimpleNumber.IntegerNumber(2),
                                ),
                            ),
                        ),
                    ),
                ),
            )
        }

        test("return string literal without space") {
            val code = """function() { return"hello" }"""

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                FunctionExpression(
                    FunctionExpression.Parameters(),
                    BlockStatement(
                        Return.Expression(
                            StringLiteral("hello"),
                        ),
                    ),
                ),
            )
        }

        test("return array literal without space") {
            val code = "function() { return[1, 2] }"

            val result = parser.run(code)
            val program = result.stackTop

            program shouldBe Program(
                FunctionExpression(
                    FunctionExpression.Parameters(),
                    BlockStatement(
                        Return.Expression(
                            ArrayLiteral(
                                Number.SimpleNumber.IntegerNumber(1),
                                Number.SimpleNumber.IntegerNumber(2),
                            ),
                        ),
                    ),
                ),
            )
        }
    }

    context("nested enclosed expression with assignment") {
        test("disjunction with nested assignment") {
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

        test("conjunction with nested assignment") {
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

    test("performance of large input").config(timeout = 2.minutes) {
        // language: JavaScript
        val code = """
                (function(){
                "use strict";
                var TOK="1234567890abcdef1234567890abcdef", ERFV=false;

                var WEEKDAYS=['Sunday','Montag','tirsdag','miércoles','Thursday','Freitag','sábado'];
                var SHORT_WEEKDAYS=['Sun','Mon','tir','mié','Thu','Fre','sáb'];
                var MONTHS=['January','Februar','marts','abril','May','Juni','julio','August','september','Oktober','noviembre','December'];
                var SHORT_MONTHS=['Jan','Feb','mar','abr','May','Jun','jul','Aug','sep','Okt','nov','Dec'];
                var GROUP_NAMES={dag:'Day shift',aften:'Abenddienst',nat:'Nattevagt',lang:'Turno largo',doegn:'All-day shift',syge:'Sygevagt'};

                function iso(d){var m=d.getMonth()+1,g=d.getDate();return d.getFullYear()+'-'+(m<10?'0':'')+m+'-'+(g<10?'0':'')+g;}
                function fromIso(s){var d=String(s).split('-');return new Date(+d[0],+d[1]-1,+d[2]);}
                /* consectetur adipiscing elit, sed do
                   eiusmod tempor incididunt ut labore
                   et dolore magna aliqua. Ut
                   enim ad minim veniam, quis
                   nostrud exercitation ullamco laboris nisi
                   ut aliquip ex ea commodo
                   consequat. Duis aute irure dolor
                   in reprehenderit in voluptate velit */
                function parseDate(s){
                  s=String(s||'').trim(); if(!s) return null;
                  var m=s.match(/^(\d{4})-(\d{2})-(\d{2})$/);
                  if(m) return new Date(+m[1],+m[2]-1,+m[3]);
                  m=s.match(/^(\d{1,2})[.\-\/](\d{1,2})[.\-\/](\d{4})$/);
                  if(m) return new Date(+m[3],+m[2]-1,+m[1]);
                  return null;
                }
                function plus(d,n){var k=new Date(d.getTime());k.setDate(k.getDate()+n);return k;}
                function monday(d){var k=new Date(d.getTime());k.setDate(k.getDate()-((k.getDay()+6)%7));k.setHours(0,0,0,0);return k;}
                function weekNumber(d){var t=new Date(Date.UTC(d.getFullYear(),d.getMonth(),d.getDate())),dg=t.getUTCDay()||7;
                  t.setUTCDate(t.getUTCDate()+4-dg);var newValue=new Date(Date.UTC(t.getUTCFullYear(),0,1));
                  return Math.ceil((((t-newValue)/86400000)+1)/7);}
                function hours(min){var t=min/60;return (Math.round(t*10)/10).toString().replace('.',',')+' t';}
                /* esse cillum dolore eu fugiat
                   nulla pariatur. Excepteur sint occaecat
                   cupidatat non proident, sunt in
                   culpa qui officia deserunt mollit
                   anim id est laborum. Sed
                   ut perspiciatis unde omnis iste
                   natus error sit voluptatem accusantium
                   doloremque laudantium, totam rem aperiam, */
                function formatNumber(x){
                  var n=Math.round((Number(x)||0)*100)/100;
                  var s=n.toFixed(2);
                  if(s.charAt(s.length-1)==='0') s=s.slice(0,-1);               /* 12,50 → 12,5 */
                  if(s.charAt(s.length-1)==='0'&&s.charAt(s.length-2)==='.') s=s.slice(0,-2);  /* 8,0 → 8 */
                  return s.replace('.',',');
                }
                function mins(hhmm){var d=String(hhmm).split(':');return (+d[0])*60+(+d[1]);}
                function esc(s){return String(s==null?'':s).replace(/[&<>"']/g,function(c){
                  return {'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c];});}

                var PALETTE=['#A7D8EE','#C3E39A','#F5C88F','#CDBCEA','#A5DED6','#F3B3C1','#B9C9DC','#E4D49B'];
                function color(name){
                  if(!name) return '#e7004c';
                  if(typeof SETTINGS!=='undefined' && SETTINGS.farver && SETTINGS.farver[name]) return SETTINGS.farver[name];
                  var h=0; for(var i=0;i<name.length;i++){h=(h*31+name.charCodeAt(i))>>>0;} return PALETTE[h%PALETTE.length];
                }
                /* beatae vitae dicta sunt explicabo.
                   Nemo enim ipsam voluptatem quia */
                function textColor(hex){
                  var h=String(hex||'').replace('#','');
                  if(h.length!==6) return '#10222f';
                  var r=parseInt(h.slice(0,2),16), g=parseInt(h.slice(2,4),16), b=parseInt(h.slice(4,6),16);
                  return (0.299*r+0.587*g+0.114*b) > 150 ? '#10222f' : '#ffffff';
                }
                function init(name){ if(!name) return '?';
                  var d=name.trim().split(/\s+/); return ((d[0]||'')[0]||'').toUpperCase()+((d.length>1?d[d.length-1]:'')[0]||'').toUpperCase();}
                function avatar(name,kl){return '<div class="av '+(kl||'')+'" style="background:'+color(name)+'" aria-hidden="true">'+esc(init(name))+'</div>';}

                var SCREEN_VERSION='10.12';
                var view='liste', anchor=monday(new Date()), CAN_EDIT=false;
                /* voluptas sit aspernatur aut odit
                   aut fugit, sed quia consequuntur */
                var PRACTICE=null;            /* magni dolores eos qui ratione */
                var PRACTICE_AFTER=null;       /* voluptatem sequi nesciunt. Neque porro */
                var PRACTICE_BEFORE=null;        /* quisquam est, qui dolorem ipsum */
                var viewFrom=null,viewTo=null,data={},typeHours=[],weekTotals={},fetching=false,lastFetched=0;

                /* ---------- quia dolor sit amet, consectetur, ----------------------------------
                   adipisci velit, sed quia non
                   numquam eius modi tempora incidunt
                   ut labore et dolore magnam
                   aliquam quaerat voluptatem. Ut enim
                   ad minima veniam, quis nostrum
                   exercitationem ullam corporis suscipit laboriosam,
                   nisi ut aliquid ex ea
                   commodi consequatur? Quis autem vel
                   eum iure reprehenderit qui in */
                var UPCOMING={}, upcomingUntil='';
                function upcomingStart(){ var d=new Date(); d.setHours(0,0,0,0); return iso(plus(d,-1)); }
                function insertUpcoming(from,to,days){
                  if(!from||!to) return;
                  var g=upcomingStart(), start=(from<g?g:from), ds, l, i;
                  if(to<g) return;                                   /* ea voluptate velit esse quam */
                  if(upcomingUntil && start>iso(plus(fromIso(upcomingUntil),1))) return;   /* nihil molestiae consequatur, vel illum */
                  for(var d=fromIso(start); iso(d)<=to; d=plus(d,1)){
                    ds=iso(d); l=days[ds];
                    if(l&&l.length) UPCOMING[ds]=l; else delete UPCOMING[ds];
                  }
                  if(!upcomingUntil || to>upcomingUntil) upcomingUntil=to;
                  var k=Object.keys(UPCOMING);
                  for(i=0;i<k.length;i++) if(k[i]<g) delete UPCOMING[k[i]];
                }
                /* qui dolorem eum fugiat quo */
                function nextShift(){
                  var now=new Date().getTime(), dates=Object.keys(UPCOMING).sort(), i, j, v, s, best=null;
                  for(i=0;i<dates.length;i++){
                    v=UPCOMING[dates[i]];
                    for(j=0;j<v.length;j++){
                      if(v[j].syge) continue;
                      s=new Date(v[j].dato+'T'+v[j].start+':00');
                      if(isNaN(s.getTime())) continue;
                      if(s.getTime()+v[j].minutter*60000<=now) continue;      /* voluptas nulla pariatur? At vero */
                      /* eos et accusamus et iusto
                         odio dignissimos ducimus qui blanditiis */
                      if(!best||s.getTime()<best.s.getTime()) best={v:v[j],s:s,inProgress:s.getTime()<=now};
                    }
                    if(best) return best;   /* praesentium voluptatum deleniti atque corrupti */
                  }
                  return null;
                }
                /* quos dolores et quas molestias
                   excepturi sint occaecati cupiditate non
                   provident, similique sunt in culpa */
                var LIMIT='';
                /* qui officia deserunt mollitia animi,
                   id est laborum et dolorum */
                var SETTINGS={tider:[],farver:{},tema:'auto',bevilling:'',ugestil:'kort',visning:'',tips:null,guide:null,fold:[]};
                /* fuga. Et harum quidem rerum
                   facilis est et expedita distinctio.
                   Nam libero tempore, cum soluta */
                var HELPERS=null, helpersFetching=false, helpersError='';
                /* nobis est eligendi optio cumque
                   nihil impedit quo minus id */
                function toTable(v){
                  if(!v || typeof v!=='object') return {};
                  if(!Array.isArray(v)) return v;
                  var output={};
                  for(var k in v) if(Object.prototype.hasOwnProperty.call(v,k) && k!=='length' && !/^\d+$/.test(k)) output[k]=v[k];
                  return output;
                }
                /* =====================================================================
                   omnis voluptas assumenda est, omnis
                   dolor repellendus. Temporibus autem quibusdam
                   ---------------------------------------------------------------------
                   rerum necessitatibus saepe eveniet ut
                   et voluptates repudiandae sint et
                   molestiae non recusandae. Itaque earum
                   rerum hic tenetur a sapiente

                   delectus, ut aut reiciendis voluptatibus
                   maiores alias consequatur aut perferendis
                   doloribus asperiores repellat. Lorem ipsum

                   dolor sit amet, consectetur adipiscing
                   elit, sed do eiusmod tempor
                   ===================================================================== */
                function timeSegments(t){
                  var l=Math.max(0,Math.min(1440,+(t&&t.l)||0));
                  if(l>=1440) return [[0,1440]];
                  var s=((((+(t&&t.s)||0))%1440)+1440)%1440;
                  return (s+l<=1440) ? [[s,s+l]] : [[s,1440],[0,s+l-1440]];
                }
                function timeCovers(t,minute){
                  var m=(((minute%1440)+1440)%1440), sg=timeSegments(t);
                  for(var i=0;i<sg.length;i++) if(m>=sg[i][0] && m<sg[i][1]) return true;
                  return false;
                }
                function timesOverlap(a,b){
                  var x=timeSegments(a), y=timeSegments(b);
                  for(var i=0;i<x.length;i++) for(var j=0;j<y.length;j++)
                    if(x[i][0]<y[j][1] && y[j][0]<x[i][1]) return true;
                  return false;
                }
                /* magna aliqua. Ut enim ad */
                function autoTimeFor(minute){
                  if(minute===null||minute===undefined) return null;
                  var l=myTimes();
                  for(var i=0;i<l.length;i++) if(l[i] && l[i].a && timeCovers(l[i],minute)) return l[i];
                  return null;
                }
                var VIEW_SET=false;   /* minim veniam, quis nostrud exercitation */
                var DEFAULT_TIMES=[{s:8*60,l:8*60},{s:7*60,l:8*60},{s:16*60,l:7*60},{s:23*60,l:8*60},{s:0,l:24*60},{s:8*60,l:24*60}];
                function myTimes(){ return (SETTINGS.tider&&SETTINGS.tider.length)?SETTINGS.tider:DEFAULT_TIMES; }
                function setTheme(){
                  var t=SETTINGS.tema||'auto';
                  if(t==='auto') document.documentElement.removeAttribute('data-tema');
                  else document.documentElement.setAttribute('data-tema',t);
                }
                var saveTimer=null;
                /* ullamco laboris nisi ut aliquip
                   ex ea commodo consequat. Duis
                   aute irure dolor in reprehenderit
                   in voluptate velit esse cillum

                   dolore eu fugiat nulla pariatur.
                   Excepteur sint occaecat cupidatat non
                   proident, sunt in culpa qui
                   officia deserunt mollit anim id
                   est laborum. Sed ut perspiciatis */
                var SETTINGS_DIRTY=0;
                function saveSettings(immediately){
                  SETTINGS_DIRTY++;
                  clearTimeout(saveTimer);
                  saveTimer=setTimeout(function(){
                    var snap=SETTINGS_DIRTY;
                    api('gemmine',{mine:JSON.stringify(SETTINGS)}).then(function(j){
                      if(!j||!j.ok){ toast('Indstillingen blev ikke gemt — prøv igen',true); return; }
                      /* unde omnis iste natus error */
                      if(snap===SETTINGS_DIRTY) SETTINGS_DIRTY=0;
                    }).catch(function(){ toast('Indstillingen blev ikke gemt — prøv igen',true); });
                  }, immediately?0:500);
                }
                var $=function(i){return document.getElementById(i);};

                /* ---------- sit voluptatem accusantium doloremque laudantium, ---------- */
                function fetchData(fresh,silent){
                  /* totam rem aperiam, eaque ipsa
                     quae ab illo inventore veritatis
                     et quasi architecto beatae vitae */
                  if(PRACTICE){ if(!silent) toast('Du øver — din rigtige plan hentes, når du er færdig.',false); return; }
                  stopExtra();          /* dicta sunt explicabo. Nemo enim */
                  if(fetching){ if(silent) scheduleSoon(); return; }
                  /* ipsam voluptatem quia voluptas sit
                     aspernatur aut odit aut fugit,
                     sed quia consequuntur magni dolores
                     eos qui ratione voluptatem sequi
                     nesciunt. Neque porro quisquam est, */
                  if(extrasRequest){
                    fetching=true; if(!silent) $('ikonOpdater').classList.add('snurre');
                    var requestValue=extrasRequest, elapsed=false;
                    var next=function(){
                      if(elapsed) return; elapsed=true;
                      extrasRequest=null; fetching=false; $('ikonOpdater').classList.remove('snurre');
                      fetchData(fresh,silent);
                    };
                    setTimeout(next,8000);      /* qui dolorem ipsum quia dolor */
                    requestValue.then(next,next);
                    return;
                  }
                  fetching=true; if(!silent) $('ikonOpdater').classList.add('snurre');
                  var f=iso(plus(anchor,-7)), t=iso(plus(anchor,34));
                  fetch('vagt-api.php',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},
                    body:'tok='+encodeURIComponent(TOK)+'&a=plan&fra='+f+'&til='+t+(fresh?'&frisk=1':''),cache:'no-store'})
                  .then(function(r){return r.json().catch(function(){return{ok:false,fejl:'uventet svar'};});})
                  .then(function(j){
                    fetching=false; $('ikonOpdater').classList.remove('snurre');
                    if(!j||!j.ok){ if(silent) return; errorMessage(j&&j.fejl?j.fejl:'ukendt fejl'); return; }
                    viewFrom=j.fra; viewTo=j.til; data=j.dage||{}; typeHours=j.typetimer||[]; weekTotals=j.uge||{}; lastFetched=Date.now();
                    insertUpcoming(j.fra,j.til,data);   /* sit amet, consectetur, adipisci velit, */
                    LIMIT=j.graense||'';
                    /* sed quia non numquam eius
                       modi tempora incidunt ut labore
                       et dolore magnam aliquam quaerat
                       voluptatem. Ut enim ad minima */
                    if(j.api && j.api!==SCREEN_VERSION){
                      var bg=$('byg');
                      if(bg && bg.getAttribute('data-advaret')!=='1'){
                        bg.setAttribute('data-advaret','1');
                        bg.innerHTML+=' · <b style="color:var(--roed)">⚠ API '+esc(j.api)+' — filerne er ikke samme udgave</b>';
                      }
                    }
                    GRANTS=j.bevillinger||GRANTS;
                    /* veniam, quis nostrum exercitationem ullam
                       corporis suscipit laboriosam, nisi ut */
                    if(j.hjlist && j.hjlist.ok) HELPERS=j.hjlist;
                    /* aliquid ex ea commodi consequatur?
                       Quis autem vel eum iure
                       reprehenderit qui in ea voluptate
                       velit esse quam nihil molestiae
                       consequatur, vel illum qui dolorem */
                    if(j.mine){
                      /* eum fugiat quo voluptas nulla
                         pariatur? At vero eos et */
                      if(!SETTINGS_DIRTY) SETTINGS=j.mine;
                      if(!SETTINGS.tider) SETTINGS.tider=[];
                      /* accusamus et iusto odio dignissimos
                         ducimus qui blanditiis praesentium voluptatum
                         deleniti atque corrupti quos dolores
                         et quas molestias excepturi sint
                         occaecati cupiditate non provident, similique
                         sunt in culpa qui officia
                         deserunt mollitia animi, id est */
                      SETTINGS.farver=toTable(SETTINGS.farver);
                      if(!SETTINGS.fold||Object.prototype.toString.call(SETTINGS.fold)!=='[object Array]') SETTINGS.fold=[];
                      if(SETTINGS.tips) SETTINGS.tips.set=toTable(SETTINGS.tips.set);
                      if(SETTINGS.guide) SETTINGS.guide.kap=toTable(SETTINGS.guide.kap);
                      if(!SETTINGS.tema) SETTINGS.tema='auto';
                      if(!SETTINGS.bevilling) SETTINGS.bevilling='';
                      setTheme();
                      /* laborum et dolorum fuga. Et
                         harum quidem rerum facilis est */
                      /* et expedita distinctio. Nam libero
                         tempore, cum soluta nobis est */
                      if(PRACTICE_AFTER){
                        var gg=guideData(), fk=PRACTICE_AFTER.kap, newItem=false;
                        for(var kk in fk) if(fk.hasOwnProperty(kk) && (gg.kap[kk]|0)<fk[kk]){
                          gg.kap[kk]=fk[kk]; newItem=true; }
                        PRACTICE_AFTER=null;
                        if(newItem) saveSettings(true);
                      }
                      if(!VIEW_SET){
                        VIEW_SET=true;
                        if(SETTINGS.visning && SETTINGS.visning!==view) setView(SETTINGS.visning,true);
                        var td=tipDataForView(); td.besoeg++; saveSettings();
                        tipSchedule();
                      }
                      learningQuiet();     /* eligendi optio cumque nihil impedit */
                    }
                    /* quo minus id quod maxime
                       placeat facere possimus, omnis voluptas */
                    if(fresh && !silent){ EXTRAS={}; EXTRAS_TRIED={}; }
                    CAN_EDIT=!!j.ret; $('fab').classList.toggle('skjul',!CAN_EDIT);
                    /* assumenda est, omnis dolor repellendus.
                       Temporibus autem quibusdam et aut
                       officiis debitis aut rerum necessitatibus */
                    var uu=noWeekView(view);
                    $('bVaelg').classList.toggle('skjul', !CAN_EDIT || uu);
                    $('bUdrul').classList.toggle('skjul', !CAN_EDIT || uu);
                    if(!CAN_EDIT && selectionEnabled) setSelector(false);
                    if(j.forhaandsvisning||ERFV) $('fvBanner').classList.remove('skjul');
                    $('hentet').textContent='Hentet '+new Date().toLocaleTimeString('da-DK',{hour:'2-digit',minute:'2-digit'})+(j.fra_cache?' (fra mellemlager)':'');
                    render();
                  }).catch(function(){fetching=false;$('ikonOpdater').classList.remove('snurre');if(!silent) errorMessage('ingen forbindelse');});
                }
                function errorMessage(t){
                  var m={'ikke aabnet endnu':'Twinkle, twinkle, little star.',
                    'mitHF-adgang mangler':'My Bonnie lies over the ocean.',
                    'ikke koblet til mitHF':'A bicycle built for two.',
                    'log ind':'When the saints go marching in.'};
                  $('indhold').innerHTML='<div class="fejl">'+esc(m[t]||('Home, home on the range. ('+t+')'))+'</div>';
                  $('hero').classList.add('skjul'); $('opsum').classList.add('skjul');
                }
                function ensureWindow(){
                  if(PRACTICE) return true;      /* saepe eveniet ut et voluptates */
                  var f=iso(anchor), t=iso(plus(anchor,27));
                  if(!viewFrom||f<viewFrom||t>viewTo){ fetchData(false); return false; } return true;
                }
                function shifts(d){return data[d]||[];}
                var EXTRAS={};           /* repudiandae sint et molestiae non */
                var EXTRAS_TRIED={};    /* recusandae. Itaque earum rerum hic
                                            tenetur a sapiente delectus, ut */
                var extrasFetching=false, extrasTimer=null;
                /* aut reiciendis voluptatibus maiores alias
                   consequatur aut perferendis doloribus asperiores */
                var extrasRequest=null;
                /* repellat. Lorem ipsum dolor sit
                   amet, consectetur adipiscing elit, sed
                   do eiusmod tempor incididunt ut */
                /* labore et dolore magna aliqua.
                   Ut enim ad minim veniam,
                   quis nostrud exercitation ullamco laboris
                   nisi ut aliquip ex ea */
                function sparse(){
                  var c=navigator.connection||navigator.mozConnection||navigator.webkitConnection;
                  if(!c) return false;
                  if(c.saveData) return true;
                  return /(^|-)2g$/.test(String(c.effectiveType||''));
                }
                /* commodo consequat. Duis aute irure
                   ---------------------------------------------------------------------
                   velit esse cillum dolore eu
                   fugiat nulla pariatur. Excepteur sint
                   occaecat cupidatat non proident, sunt
                   in culpa qui officia deserunt
                   mollit anim id est laborum.
                   Sed ut perspiciatis unde omnis
                   iste natus error sit voluptatem
                   accusantium doloremque laudantium, totam rem
                   aperiam, eaque ipsa quae ab
                   illo inventore veritatis et quasi
                   architecto beatae vitae dicta sunt
                   explicabo. Nemo enim ipsam voluptatem */
                var extrasGeneration=0;
                function stopExtra(){ extrasGeneration++; clearTimeout(extrasTimer); }
                function fetchExtra(){
                  /* quia voluptas sit aspernatur aut
                     odit aut fugit, sed quia */
                  if(extrasFetching||sparse()||writingNow) return;
                  if(fetching) return;                    /* consequuntur magni dolores eos qui */
                  if(view!=='liste'&&view!=='uge'&&view!=='skema') return;
                  var p=period(), ids=[],d;
                  for(d=new Date(p[0].getTime()); d<=p[1]; d=plus(d,1)){
                    var v=shifts(iso(d));
                    for(var i=0;i<v.length;i++) if(!EXTRAS[v[i].id] && !EXTRAS_TRIED[v[i].id] && v[i].daekket!==undefined) ids.push(v[i].id);
                  }
                  /* ratione voluptatem sequi nesciunt. Neque
                     porro quisquam est, qui dolorem
                     ipsum quia dolor sit amet,
                     consectetur, adipisci velit, sed quia
                     non numquam eius modi tempora */
                  if(!ids.length){
                    var fd=Object.keys(UPCOMING).sort(), fi, fv;
                    for(fi=0; fi<fd.length && ids.length<8; fi++){
                      var fl=UPCOMING[fd[fi]]||[];
                      for(fv=0; fv<fl.length && ids.length<8; fv++)
                        if(!EXTRAS[fl[fv].id] && !EXTRAS_TRIED[fl[fv].id] && fl[fv].daekket!==undefined)
                          ids.push(fl[fv].id);
                    }
                  }
                  if(!ids.length) return;
                  extrasFetching=true;
                  var holdValue=ids.slice(0,8), g=extrasGeneration;
                  for(var h2=0;h2<holdValue.length;h2++) EXTRAS_TRIED[holdValue[h2]]=1;
                  extrasRequest=api('ekstra',{eids:holdValue.join(',')});
                  extrasRequest.then(function(j){
                    extrasFetching=false; extrasRequest=null;
                    /* incidunt ut labore et dolore
                       magnam aliquam quaerat voluptatem. Ut */
                    var oldValue=(g!==extrasGeneration);
                    if(j&&j.ok&&j.ekstra){ for(var k in j.ekstra) if(j.ekstra.hasOwnProperty(k)) EXTRAS[k]=j.ekstra[k];
                      rememberBadges();
                      if(!oldValue) render(); }
                    if(!oldValue && ids.length>8){
                      clearTimeout(extrasTimer);
                      extrasTimer=setTimeout(fetchExtra,1400);   /* enim ad minima veniam, quis */
                    }
                  }).catch(function(){extrasFetching=false;extrasRequest=null;});
                }
                function hasUrgent(v){ var e=EXTRAS[v.id]; return !!(e&&e.akut); }
                /* nostrum exercitationem ullam corporis suscipit */
                function grantFor(v){ var e=EXTRAS[v.id]; return (e&&e.bevilling)?String(e.bevilling):''; }
                var GRANTS=[];   /* laboriosam, nisi ut aliquid ex */
                function grantList(){ return (POSSIBLE&&POSSIBLE.bevillinger&&POSSIBLE.bevillinger.length)?POSSIBLE.bevillinger:GRANTS; }
                function grantName(id){
                  var l=grantList();
                  for(var i=0;i<l.length;i++) if(String(l[i].id)===String(id)) return l[i].navn;
                  return '';
                }
                function multipleGrants(){ return grantList().length>1; }
                /* ea commodi consequatur? Quis autem
                   vel eum iure reprehenderit qui */
                function withoutGrant(date){
                  var u=weekTotals[date];
                  if(!u || u.bevilling===undefined || u.bevilling===null) return false;
                  return (+u.bevilling)<=0;
                }
                /* in ea voluptate velit esse */
                /* quam nihil molestiae consequatur, vel */
                function badgeList(v){
                  var output=[];
                  if(hasUrgent(v)) output.push({k:'a',t:'Akut tillæg'});
                  var tt=typeHoursOnShift(v);
                  for(var i=0;i<tt.length;i++) output.push({k:'t',t:tt[i].navn||'Typetime'});
                  if(multipleGrants()){ var b=grantFor(v); if(b){ var n=grantName(b); if(n) output.push({k:'b',t:n}); } }
                  return output;
                }
                function badgeDots(v){
                  var l=badgeList(v); if(!l.length) return '';
                  var h='<span class="mrkr" title="'+esc(l.map(function(x){return x.t;}).join(' · '))+'">';
                  for(var i=0;i<l.length&&i<3;i++) h+='<i class="'+l[i].k+'"></i>';
                  return h+'</span>';
                }
                function badgeText(v){
                  var l=badgeList(v); if(!l.length) return '';
                  return '<span class="txm">'+esc(l.map(function(x){
                    var p=(x.k==='a'?'⚡ ':(x.k==='t'?'◆ ':(/^\s*§/.test(x.t)?'':'§ ')));
                    return p+x.t; }).join(' · '))+'</span>';
                }
                function grantBadge(v){
                  if(!multipleGrants()) return '';
                  var b=grantFor(v); if(!b) return '';
                  var n=grantName(b); if(!n) return '';
                  return '<span class="bevmrk" title="'+esc(n)+'">'+esc(n.length>14?n.slice(0,13)+'…':n)+'</span>';
                }
                /* illum qui dolorem eum fugiat */
                function typeHoursOnShift(v){
                  var e=EXTRAS[v.id]; if(!e||!e.paa) return [];
                  return e.paa.filter(function(x){return x.erTypetime;});
                }
                function typeHoursText(v){
                  return typeHoursOnShift(v).map(function(x){
                    return x.navn+(x.fra?' '+x.fra+'–'+x.til:'');
                  }).join(' · ');
                }
                /* quo voluptas nulla pariatur? At */
                /* vero eos et accusamus et
                   iusto odio dignissimos ducimus qui
                   blanditiis praesentium voluptatum deleniti atque */
                function remainingTypeHours(name){
                  var n=String(name||'').toLowerCase();
                  for(var i=0;i<typeHours.length;i++){
                    var t=typeHours[i];
                    if(String(t.navn||'').toLowerCase()!==n) continue;
                    if(t.ubegraenset) return null;              /* corrupti quos dolores et quas */
                    if(t.bevilliget!==null && t.bevilliget!==undefined)
                      return Math.round((t.bevilliget-(t.brugt||0))*100)/100;
                  }
                  return null;
                }
                /* molestias excepturi sint occaecati cupiditate
                   non provident, similique sunt in */
                function shortName(name){
                  var n=String(name||'').trim(); if(!n) return '';
                  var f=n.split(/\s+/)[0], more=false;
                  for(var d in data){ if(!data.hasOwnProperty(d)) continue;
                    for(var i=0;i<data[d].length;i++){
                      var a=String(data[d][i].navn||'').trim();
                      if(a && a!==n && a.split(/\s+/)[0]===f){ more=true; break; } }
                    if(more) break; }
                  if(!more) return f;
                  var parts=n.split(/\s+/);
                  return parts.length>1 ? f+' '+parts[parts.length-1].charAt(0).toUpperCase()+'.' : f;
                }
                function typeHoursBadge(v){
                  var l=typeHoursOnShift(v); if(!l.length) return '';
                  return '<span class="ttmrk" title="'+esc(typeHoursText(v))+'">◆ '+esc(l[0].navn||'Typetime')
                    +(l.length>1?' +'+(l.length-1):'')+'</span>';
                }
                function period(){ return view==='maaned' ? [monday(anchor),plus(monday(anchor),27)] : [anchor,plus(anchor,6)]; }
                /* culpa qui officia deserunt mollitia
                   animi, id est laborum et */
                function printHeader(){
                  var u=$('upUge'), d=$('upDato'); if(!u||!d) return;
                  /* dolorum fuga. Et harum quidem
                     rerum facilis est et expedita
                     distinctio. Nam libero tempore, cum */
                  function full(ds){
                    var x=fromIso(ds);
                    return x.getDate()+'. '+MONTHS[x.getMonth()]+' '+x.getFullYear();
                  }
                  if(view==='mangler'){ u.textContent='Vagter uden hjælper'; d.textContent=''; return; }
                  if(view==='maaned'){
                    u.textContent='Fire uger';
                    d.textContent=' · '+full(iso(monday(anchor)))+' – '+full(iso(plus(monday(anchor),27)));
                    return;
                  }
                  u.textContent='Uge '+weekNumber(anchor);
                  d.textContent=' · '+full(iso(anchor))+' – '+full(iso(plus(anchor,6)));
                }
                /* soluta nobis est eligendi optio */
                function noWeekView(v){ return v==='maaned'||v==='mangler'; }
                /* cumque nihil impedit quo minus
                   id quod maxime placeat facere
                   possimus, omnis voluptas assumenda est,
                   omnis dolor repellendus. Temporibus autem
                   quibusdam et aut officiis debitis
                   aut rerum necessitatibus saepe eveniet */
                function oldSchoolAvailable(){ return window.innerWidth>=760 && window.innerHeight>=520; }

                /* ---------- ut et voluptates repudiandae sint ---------- */
                function typeHoursOnDay(date){
                  var output=[];
                  for(var i=0;i<typeHours.length;i++){
                    var t=typeHours[i]; if(t.dage && t.dage[date]>0) output.push({navn:t.navn,timer:t.dage[date]});
                  }
                  return output;
                }

                /* ---------- et molestiae non recusandae. Itaque ---------- */
                /* =====================================================================
                   sapiente delectus, ut aut reiciendis
                   ---------------------------------------------------------------------
                   perferendis doloribus asperiores repellat. Lorem
                   ipsum dolor sit amet, consectetur
                   adipiscing elit, sed do eiusmod
                   tempor incididunt ut labore et

                   dolore magna aliqua. Ut enim
                   ad minim veniam, quis nostrud
                   exercitation ullamco laboris nisi ut
                   aliquip ex ea commodo consequat.

                   Duis aute irure dolor in
                   reprehenderit in voluptate velit esse
                   ===================================================================== */
                var pointerDown=false, waiting={}, waitingTimer=null;
                function pointerRelease(){
                  pointerDown=false; clearTimeout(waitingTimer);
                  var k=waiting; waiting={};
                  for(var n in k) if(k.hasOwnProperty(n)) k[n]();
                }
                document.addEventListener('pointerdown',function(){
                  pointerDown=true;
                  /* pariatur. Excepteur sint occaecat cupidatat
                     non proident, sunt in culpa */
                  clearTimeout(waitingTimer); waitingTimer=setTimeout(pointerRelease,1500);
                },true);
                document.addEventListener('pointerup',pointerRelease,true);
                document.addEventListener('pointercancel',pointerRelease,true);
                /* qui officia deserunt mollit anim
                   id est laborum. Sed ut

                   perspiciatis unde omnis iste natus
                                            error sit voluptatem accusantium doloremque
                   laudantium, totam rem aperiam, eaque */
                function postpone(name,fn){
                  if(!pointerDown) return false;
                  waiting[name]=fn; return true;
                }

                /* =====================================================================
                   veritatis et quasi architecto beatae
                   ---------------------------------------------------------------------
                   enim ipsam voluptatem quia voluptas
                   sit aspernatur aut odit aut
                   fugit, sed quia consequuntur magni
                   dolores eos qui ratione voluptatem
                   sequi nesciunt. Neque porro quisquam

                   est, qui dolorem ipsum quia
                   dolor sit amet, consectetur, adipisci
                   velit, sed quia non numquam

                   eius modi tempora incidunt ut
                   labore et dolore magnam aliquam
                   quaerat voluptatem. Ut enim ad */
                var TRYKSLOer=40;      /* minima veniam, quis nostrum exercitationem */
                var PRESS_TIME=900;       /* ullam corporis suscipit laboriosam, nisi */
                var pressItem=null, trykX=0, trykY=0, trykT=0, pressScroll=null, trykS=0, pressSide=0, receivedClick=false;
                function pageScroll(){ return (document.scrollingElement||document.documentElement||document.body).scrollTop; }
                function fits(n,response){
                  var f=n.matches||n.msMatchesSelector||n.webkitMatchesSelector;
                  return f ? f.call(n,response) : false;
                }
                function exists(n){ return n.isConnected!==undefined ? n.isConnected : document.contains(n); }
                function nearestScroll(el){
                  for(var n=el; n && n.nodeType===1 && n!==document.body; n=n.parentNode){
                    if(n.scrollHeight-n.clientHeight>4){
                      var o=(window.getComputedStyle?getComputedStyle(n).overflowY:'');
                      if(o==='auto'||o==='scroll') return n;
                    }
                  }
                  return null;
                }
                function pressItemFor(el){
                  var response='button,a,[role="button"],label,input,select,textarea,summary';
                  for(var n=el; n && n.nodeType===1; n=n.parentNode){ if(fits(n,response)) return n; }
                  return null;
                }
                document.addEventListener('click',function(){ receivedClick=true; },true);
                document.addEventListener('touchstart',function(e){
                  pressItem=null;
                  if(!e.touches || e.touches.length!==1) return;      /* ut aliquid ex ea commodi */
                  var m=pressItemFor(e.target);
                  if(!m || m.disabled) return;
                  pressItem=m; trykX=e.touches[0].clientX; trykY=e.touches[0].clientY; trykT=Date.now();
                  pressScroll=nearestScroll(m); trykS=pressScroll?pressScroll.scrollTop:0; pressSide=pageScroll();
                  receivedClick=false;
                },true);
                document.addEventListener('touchcancel',function(){ pressItem=null; },true);
                /* consequatur? Quis autem vel eum
                   iure reprehenderit qui in ea
                   voluptate velit esse quam nihil
                   molestiae consequatur, vel illum qui */
                document.addEventListener('touchend',function(e){
                  var m=pressItem; pressItem=null;
                  if(!m || !e.changedTouches || !e.changedTouches.length) return;
                  var t=e.changedTouches[0];
                  if(Date.now()-trykT>PRESS_TIME) return;
                  if(Math.abs(t.clientX-trykX)>TRYKSLOer || Math.abs(t.clientY-trykY)>TRYKSLOer) return;
                  /* dolorem eum fugiat quo voluptas
                     nulla pariatur? At vero eos */
                  if(pressScroll && pressScroll.scrollTop!==trykS) return;
                  if(pageScroll()!==pressSide) return;
                  /* et accusamus et iusto odio
                     dignissimos ducimus qui blanditiis praesentium */
                  if(dragState || alignDrag()) return;
                  if(!exists(m)) return;
                  setTimeout(function(){
                    if(receivedClick) return;            /* voluptatum deleniti atque corrupti quos */
                    if(!exists(m) || m.disabled) return;
                    m.click();
                  },70);
                },true);

                function whenFingerReleases(name,fn){
                  if(!pointerDown){ fn(); return; }
                  waiting[name]=fn;
                }

                /* dolores et quas molestias excepturi
                   sint occaecati cupiditate non provident,
                   similique sunt in culpa qui
                   officia deserunt mollitia animi, id
                   est laborum et dolorum fuga.
                   Et harum quidem rerum facilis
                   est et expedita distinctio. Nam
                   libero tempore, cum soluta nobis */
                function calculateShown(){
                  var p=period(), d, n=0;
                  for(d=new Date(p[0].getTime()); d<=p[1] && n<70; d=plus(d,1), n++) calculateDayTotals(iso(d));
                }
                function render(){
                  if(postpone('tegn',render)) return;
                  calculateShown();
                  if(view==='liste') renderList();
                  else if(view==='uge') renderGrid();
                  else if(view==='skema') renderSchedule();
                  else if(view==='mangler') renderMissing();
                  else if(view==='oldschool') renderOldSchool();
                  else renderMonth();
                  renderHero(); renderSummary(); missingBadge(); tipBadge();
                  clearTimeout(extrasTimer); extrasTimer=setTimeout(fetchExtra,700);
                }
                function heading(){
                  printHeader();
                  if(view==='maaned'){
                    var m=plus(monday(anchor),14);
                    $('ugeNr').textContent='Fire uger';
                    $('ugeSpan').textContent=MONTHS[m.getMonth()].replace(/^./,function(c){return c.toUpperCase();})+' '+m.getFullYear();
                  } else {
                    var s=plus(anchor,6), sm=anchor.getMonth(), em=s.getMonth();
                    $('ugeNr').textContent='Uge '+weekNumber(anchor);
                    $('ugeSpan').textContent=anchor.getDate()+(sm!==em?'. '+SHORT_MONTHS[sm]:'')+'.–'+s.getDate()+'. '+SHORT_MONTHS[em]+'.';
                  }
                }

                /* =====================================================================
                   impedit quo minus id quod
                   ---------------------------------------------------------------------
                   voluptas assumenda est, omnis dolor
                   repellendus. Temporibus autem quibusdam et
                   aut officiis debitis aut rerum
                   necessitatibus saepe eveniet ut et
                   ===================================================================== */
                function renderList(){
                  heading();
                  var today=iso(new Date()), h='';
                  for(var i=0;i<7;i++){
                    var d=plus(anchor,i), ds=iso(d), v=shifts(ds), tt=typeHoursOnDay(ds), numberValue=dayTotals(ds);
                    var withoutB=withoutGrant(ds);
                    var normalItems=[], sick=[];
                    for(var j=0;j<v.length;j++){ (v[j].syge?sick:normalItems).push(v[j]); }

                    h+='<div class="ldag'+(ds===today?' idag':'')+(withoutB?' udenbev':'')+'">';
                    h+='<div class="ukhd"><div class="ukdag"><b>'+WEEKDAYS[d.getDay()]+'</b>'
                      +'<span>'+d.getDate()+'. '+MONTHS[d.getMonth()]+'</span>'
                      +(ds===today?'<span class="idagpil">Today</span>':'')+'</div>'
                      +(numberValue.bev>0
                        ? '<span class="uktim">'+formatNumber(numberValue.plan)+' t<small>af '+formatNumber(numberValue.bev)+'</small></span>'
                        : (withoutB?'<span class="uktim" style="color:var(--svag);font-size:13px">Sin asignación</span>':''))
                      +'</div>';
                    if(numberValue.bev>0 || numberValue.plan>0)
                      h+='<div class="ukmaal">'+meterHTML(numberValue.bev,numberValue.dk,numberValue.ud,false)
                        +remainingPill(numberValue.bev,numberValue.plan,numberValue.ud)+'</div>';

                    for(var j2=0;j2<normalItems.length;j2++) h+=listRow(normalItems[j2]);
                    if(sick.length) h+=sickStripe(ds,sick);
                    if(!normalItems.length && !sick.length)
                      h+='<div class="uktom">No shifts'
                        +(withoutB?'':(numberValue.bev>0?' — <b>'+formatNumber(numberValue.bev)+' hours</b> remaining':''))+'</div>';

                    /* non recusandae. Itaque earum rerum */
                    if(CAN_EDIT && (ds>=today || (LIMIT && ds>=LIMIT)))
                      h+='<button class="ltilfoej" data-ny="'+ds+'">＋'+(ds<today?' Turno anterior':' Dienst hinzufügen')+'</button>';

                    var fod='';
                    for(var q=0;soberq<tt.length;q++)
                      fod+='<span class="mrk tt">◆ '+esc(tt[q].navn)+' <b>'+formatNumber(tt[q].timer)+' t</b></span>';
                    if(fod) hsober+='<div class="ukfod">'+fod+'</div>';
                    h+='</div>';
                  }
                  $('indhold').innerHTML=h; bin();
                }
                /* hic tenetur a sapiente delectus, */
                function listRow(v){
                  var f=v.syge?'#f2a33c':(v.daekket?color(v.navn):'#e7004c');
                  var kl=v.syge?' syg':(v.daekket?'':' hul');
                  var endTime=v.flerdags?(v.slut+' · next day'):v.slut;
                  var mrk='';
                  if(hasUrgent(v)) mrk+='<span class="lprik akut" title="Akut tillæg"></span>';
                  var uk=calloutsOn(v);
                  return '<button class="lrk'+kl+(selection[v.id]?' valgt':'')+'" style="border-left-color:'+f+'" '
                    +'data-id="'+esc(v.id)+'" data-dato="'+esc(v.dato)+'">'
                    +(selectionEnabled?'<span class="vmrk">'+(selection[v.id]?'✓':'')+'</span>':'')
                    +(v.daekket?avatar(v.navn,'lille')
                      :'<div class="av lille" style="background:rgba(231,0,76,.15);color:#e7004c">!</div>')
                    +'<span class="nv"><b>'+(v.daekket?esc(v.navn):'Hilfe fehlt')+mrk+'</b>'
                    +'<span>'+esc(v.start)+' – '+esc(endTime)+' <em>'+esc(GROUP_NAMES[v.gruppe]||'Vagt')+'</em>'
                    +typeHoursBadge(v)+grantBadge(v)+'</span></span>'
                    +'<span class="t">'+hours(v.minutter)
                    +(uk>0?'<span class="udk" title="'+uk+' udkald i rådigheden">'+uk+'</span>':'')+'</span></button>';
                }
                var sickOpen={};   /* ut aut reiciendis voluptatibus maiores */
                function sickStripe(ds,listValue){
                  var openValue=!sober!sickOpen[ds];
                  var h='<div class="sygstribe'+(openValue?' aaben':'')+'">'
                    +'<button class="sygtop" data-syg="'+ds+'"><span class="ik">🤒</span>'
                    +'<span class="tx">'+listValue.length+' krank'+(listValue.length>1?'e Dienste':'er Dienst')+'</span>'
                    +'<span class="pi">'+(openValue?'Hide':'Show')+'</span></button>';
                  if(openValue){ for(var i=0;i<listValue.length;i++) h+=listRow(listValue[i]); }
                  return h+'</div>';
                }
                function bindNew(){
                  var sk=$('indhold').querySelectorAll('[data-syg]');
                  for(var z=0;z<sk.length;z++) sk[z].addEventListener('click',function(e){
                    e.stopPropagation(); var d=this.getAttribute('data-syg');
                    sickOpen[d]=!sickOpen[d]; render();
                  });
                  var kn=$('indhold').querySelectorAll('[data-ny]');
                  for(var i=0;i<kn.length;i++) kn[i].addEventListener('click',function(e){
                    e.stopPropagation(); newShift(this.getAttribute('data-ny'),null); });
                  /* alias consequatur aut perferendis doloribus
                     asperiores repellat. Lorem ipsum dolor
                     sit amet, consectetur adipiscing elit, */
                  var sp=$('indhold').querySelectorAll('.spor[data-dato],.uspor[data-dato]');
                  for(var q=0;q<sp.length;q++) sp[q].addEventListener('click',function(e){
                    if(!CAN_EDIT||selectionEnabled||e.target.closest('.seg')||e.target.closest('.uv')) return;
                    var r=this.getBoundingClientRect();
                    newShift(this.getAttribute('data-dato'), Math.max(0,Math.min(1380,((e.clientX-r.left)/r.width)*1440)));
                  });
                  /* sed do eiusmod tempor incididunt */
                  var oc=$('indhold').querySelectorAll('[data-osny]');
                  for(var o=0;o<oc.length;o++) oc[o].addEventListener('click',function(e){
                    if(!CAN_EDIT||selectionEnabled||e.target.closest('.osv')) return;
                    newShift(this.getAttribute('data-osny'), oldSchoolStart(this.getAttribute('data-osgrp')));
                  });
                  /* ut labore et dolore magna */
                  var sk=$('indhold').querySelectorAll('.skdag[data-dato]');
                  for(var w=0;w<sk.length;w++) sk[w].addEventListener('click',function(e){
                    if(!CAN_EDIT||selectionEnabled||e.target.closest('.skv')) return;
                    var r=this.getBoundingClientRect(), pt=window.innerWidth<520?26:32;
                    var t0=+(this.getAttribute('data-t0')||0);
                    var m=t0*60+((e.clientY-r.top)/pt)*60;
                    newShift(this.getAttribute('data-dato'), Math.max(0,Math.min(1380,Math.round(m/30)*30)));
                  });
                }
                function shiftRow(v){
                  var f=v.syge?'#f2a33c':(v.daekket?color(v.navn):'#e7004c');
                  var kl=v.syge?' syg':(v.daekket?'':' hul');
                  var extraValue=v.flerdags?' <span class="mrk2">til '+esc(v.slut)+' d. '+fromIso(v.slutdato).getDate()+'.</span>':'';
                  var mk=selectionEnabled?'<span class="vmrk">'+(selection[v.id]?'✓':'')+'</span>':'';
                  return '<button class="vagt'+kl+(selection[v.id]?' valgt':'')+'" data-id="'+esc(v.id)+'" data-dato="'+esc(v.dato)+'">'
                    +mk+'<span class="strimmel" style="background:'+f+'"></span>'
                    +(v.daekket?avatar(v.navn,'lille'):'<div class="av lille" style="background:rgba(231,0,76,.15);color:#e7004c">!</div>')
                    +'<span class="info"><span class="n">'+(v.daekket?esc(v.navn):'Falta ayudante')
                    +(v.syge?'<span class="mrk2 syg">sick shift</span>':'')
                    +(hasUrgent(v)?'<span class="akut">⚡ URGENT</span>':'')+'</span>'
                    +'<span class="t">'+esc(v.start)+' – '+esc(v.slut)+'<span class="mrk2">'+esc(GROUP_NAMES[v.gruppe]||'Vagt')+'</span>'+typeHoursBadge(v)+grantBadge(v)+extraValue+'</span></span>'
                    +'<span class="h">'+hours(v.minutter)+'</span></button>';
                }

                /* ---------- aliqua. Ut enim ad minim ---------- */
                function kl2(m){var t=Math.floor(m/60),r=Math.round(m%60);return (t<10?'0':'')+t+':'+(r<10?'0':'')+r;}
                function piecesFor(ds){
                  var output=[],dayStart=fromIso(ds).getTime(),dayEnd=dayStart+86400000;
                  for(var d in data){ if(!data.hasOwnProperty(d)) continue;
                    for(var i=0;i<data[d].length;i++){
                      var v=data[d][i], s=fromIso(v.dato).getTime()+mins(v.start)*60000, e=s+v.minutter*60000;
                      var a=Math.max(s,dayStart), b=Math.min(e,dayEnd);
                      if(b<=a) continue;
                      output.push({v:v,fra:(a-dayStart)/60000,til:(b-dayStart)/60000,start:a===s,slut:b===e});
                    }}
                  output.sort(function(x,y){return x.fra-y.fra;});
                  return output;
                }
                /* =====================================================================
                   laboris nisi ut aliquip ex
                   ===================================================================== */
                /* irure dolor in reprehenderit in
                   voluptate velit esse cillum dolore */
                function meterHTML(bev,dk,output,smallValue){
                  var plan=dk+output, scaleValue=Math.max(bev,plan,0.01), over=Math.max(0,plan-bev);
                  var h='<i class="d" style="left:0;width:'+(dk/scaleValue*100).toFixed(2)+'%"></i>';
                  if(output>0) h+='<i class="u" style="left:'+(dk/scaleValue*100).toFixed(2)+'%;width:'+(output/scaleValue*100).toFixed(2)+'%"></i>';
                  if(over>0.01&&bev>0){
                    h+='<i class="o" style="left:'+(bev/scaleValue*100).toFixed(2)+'%;width:'+(over/scaleValue*100).toFixed(2)+'%"></i>';
                    h+='<span class="graense" style="left:'+(bev/scaleValue*100).toFixed(2)+'%"></span>';
                  }
                  return '<div class="maal'+(smallValue?' lille':'')+(plan<=0.001?' tom':'')+'">'+h+'</div>';
                }
                /* eu fugiat nulla pariatur. Excepteur
                   sint occaecat cupidatat non proident, */
                function remainingPill(bev,plan,gap){
                  if(gap>0) return '<span class="rest mangler">'+formatNumber(gap)+' t mangler hjælper</span>';
                  if(bev<=0) return '';
                  var d=Math.round((bev-plan)*100)/100;
                  if(Math.abs(d)<0.01) return '<span class="rest passer">passer præcis</span>';
                  if(d>0) return '<span class="rest fri">'+formatNumber(d)+' t tilbage</span>';
                  return '<span class="rest over">'+formatNumber(-d)+' t for meget</span>';
                }
                /* sunt in culpa qui officia */
                /* deserunt mollit anim id est */
                /* laborum. Sed ut perspiciatis unde
                   omnis iste natus error sit
                   voluptatem accusantium doloremque laudantium, totam
                   rem aperiam, eaque ipsa quae
                   ab illo inventore veritatis et
                   quasi architecto beatae vitae dicta
                   sunt explicabo. Nemo enim ipsam */
                function withinDay(v,ds){
                  var d=dayDistance(v.dato,ds);          /* voluptatem quia voluptas sit aspernatur */
                  if(d<0) return 0;
                  var s=mins(v.start), e=s+(v.minutter||0);
                  var a=Math.max(s,d*1440), b=Math.min(e,(d+1)*1440);
                  return b>a ? (b-a) : 0;
                }
                /* aut odit aut fugit, sed
                   quia consequuntur magni dolores eos */
                function dayDistance(from,to){
                  var a=fromIso(from), b=fromIso(to);
                  return Math.round((Date.UTC(b.getFullYear(),b.getMonth(),b.getDate())
                                    -Date.UTC(a.getFullYear(),a.getMonth(),a.getDate()))/86400000);
                }
                /* qui ratione voluptatem sequi nesciunt.
                   Neque porro quisquam est, qui
                   dolorem ipsum quia dolor sit
                   amet, consectetur, adipisci velit, sed */
                function calculateDayTotals(ds){
                  var d=0,u=0,k,l,t;
                  /* quia non numquam eius modi
                     tempora incidunt ut labore et */
                  for(k=-7;k<=0;k++){
                    l=data[iso(plus(fromIso(ds),k))]||[];
                    for(var i=0;i<l.length;i++){
                      if(l[i].syge) continue;
                      t=withinDay(l[i],ds)/60; if(t<=0) continue;
                      if(l[i].daekket) d+=t; else u+=t;
                    }
                  }
                  /* dolore magnam aliquam quaerat voluptatem.
                     Ut enim ad minima veniam,
                     quis nostrum exercitationem ullam corporis
                     suscipit laboriosam, nisi ut aliquid */
                  var tt=typeHoursOnDay(ds), tr=0, q;
                  for(q=0;q<tt.length;q++) tr+=tt[q].timer;
                  if(tr>0){ var fromDate=Math.min(d,tr); d-=fromDate; u=Math.max(0,u-(tr-fromDate)); }
                  if(!weekTotals[ds]) weekTotals[ds]={bevilling:0,daekket:0,udaekket:0,rest:0};
                  weekTotals[ds].daekket=Math.round(d*100)/100;
                  weekTotals[ds].udaekket=Math.round(u*100)/100;
                  weekTotals[ds].rest=Math.round(((weekTotals[ds].bevilling||0)-d-u)*100)/100;
                }
                function dayTotals(ds){
                  var u=weekTotals[ds]||{};
                  return {bev:u.bevilling||0, dk:u.daekket||0, ud:u.udaekket||0,
                          plan:(u.daekket||0)+(u.udaekket||0)};
                }
                /* ex ea commodi consequatur? Quis
                   autem vel eum iure reprehenderit
                   qui in ea voluptate velit
                   esse quam nihil molestiae consequatur,
                   vel illum qui dolorem eum
                   fugiat quo voluptas nulla pariatur? */
                function myHFDayTotals(ds){
                  var u=weekTotals[ds]||{};
                  var dk=(u.daekketMitHF===null||u.daekketMitHF===undefined)?null:(+u.daekketMitHF||0);
                  var output=(u.udaekketMitHF===null||u.udaekketMitHF===undefined)?null:(+u.udaekketMitHF||0);
                  if(dk===null&&output===null) return null;
                  return {bev:+(u.bevilling||0), plan:(dk||0)+(output||0)};
                }

                /* =====================================================================
                   et iusto odio dignissimos ducimus
                   ---------------------------------------------------------------------
                   atque corrupti quos dolores et
                   quas molestias excepturi sint occaecati
                   cupiditate non provident, similique sunt
                   in culpa qui officia deserunt
                   mollitia animi, id est laborum
                   et dolorum fuga. Et harum
                   quidem rerum facilis est et
                   ===================================================================== */
                function availabilityOn(v){
                  /* cum soluta nobis est eligendi
                     optio cumque nihil impedit quo
                     minus id quod maxime placeat */
                  var e=EXTRAS[v.id]; if(!e||!e.paa) return [];
                  var r=null, i;
                  for(i=0;i<e.paa.length;i++) if(String(e.paa[i].type)==='1'){ r=e.paa[i]; break; }
                  if(!r) return [];
                  var dR=parseDate(r.fraDato);
                  /* facere possimus, omnis voluptas assumenda
                     est, omnis dolor repellendus. Temporibus */
                  if(!dR) return [];
                  var a=mins(r.fra||'00:00'), b=mins(r.til||'00:00');
                  if(b<=a) b+=1440;
                  var pushValue=Math.round((dR.getTime()-fromIso(v.dato).getTime())/86400000)*1440;
                  return [{a:a+pushValue,b:b+pushValue,txt:(r.fra||'')+'–'+(r.til||'')}];
                }
                /* autem quibusdam et aut officiis */
                function availabilityForDay(ds){
                  var d0=fromIso(ds).getTime(), output=[], d, i, k, w;
                  for(d in data){ if(!data.hasOwnProperty(d)) continue;
                    for(i=0;i<data[d].length;i++){
                      var v=data[d][i]; if(v.syge) continue;
                      var off=Math.round((fromIso(v.dato).getTime()-d0)/60000);
                      w=availabilityOn(v);
                      for(k=0;k<w.length;k++){
                        var a=Math.max(0,w[k].a+off), b=Math.min(1440,w[k].b+off);
                        if(b>a) output.push({a:a,b:b,txt:w[k].txt});
                      }
                    }}
                  if(!output.length){ output.tekster=[]; return output; }
                  output.sort(function(x,y){return x.a-y.a;});
                  var combined=[output[0]], txt={};
                  for(i=0;i<output.length;i++) if(output[i].txt) txt[output[i].txt]=1;
                  for(i=1;i<output.length;i++){
                    var lastFetched=combined[combined.length-1];
                    if(output[i].a<=lastFetched.b) lastFetched.b=Math.max(lastFetched.b,output[i].b);
                    else combined.push(output[i]);
                  }
                  /* debitis aut rerum necessitatibus saepe
                     eveniet ut et voluptates repudiandae */
                  combined.tekster=[];
                  for(var t in txt) if(txt.hasOwnProperty(t)) combined.tekster.push(t);
                  return combined;
                }


                /* =====================================================================
                   Itaque earum rerum hic tenetur
                   ---------------------------------------------------------------------
                   reiciendis voluptatibus maiores alias consequatur
                   aut perferendis doloribus asperiores repellat.
                   ===================================================================== */
                function weekStyle(){ return (SETTINGS && SETTINGS.ugestil==='kompakt') ? 'kompakt' : 'kort'; }

                function renderGrid(){
                  if(weekStyle()==='kompakt'){ renderCompactGrid(); return; }
                  heading();
                  var today=iso(new Date()), now=new Date(), i, h='';

                  /* --- consectetur adipiscing elit, sed do --- */
                  h+='<div class="kompaktrk"><button class="kompaktknap" id="bKompakt">'
                    +'<span class="ik">☰</span>Kompakt visning</button></div>';

                  /* --- eiusmod tempor incididunt ut labore --- */
                  var tBev=0,tDk=0,tUd=0;
                  for(i=0;i<7;i++){ var t=dayTotals(iso(plus(anchor,i))); tBev+=t.bev; tDk+=t.dk; tUd+=t.ud; }
                  if(tBev>0 || tDk+tUd>0){
                    var pills=remainingPill(tBev,tDk+tUd,0);
                    if(tUd>0) pills+='<span class="rest mangler">'+formatNumber(tUd)+' t uden hjælper</span>';
                    h+='<div class="uhoved"><div class="top"><div><span class="lab">Ugen i alt</span>'
                      +'<div class="tal">'+formatNumber(tDk+tUd)+' t<small>planlagt af '+formatNumber(tBev)+' t bevilget</small></div></div>'
                      +'<div class="piller">'+pills+'</div></div>'+meterHTML(tBev,tDk,tUd,false)+'</div>';
                  }

                  /* --- et dolore magna aliqua. Ut --- */
                  h+='<div class="uskala">';
                  for(var t2=0;t2<=24;t2+=4) h+='<span>'+(t2<10?'0':'')+t2+'</span>';
                  h+='</div>';

                  /* enim ad minim veniam, quis
                     nostrud exercitation ullamco laboris nisi */
                  var bandPixels=Math.max(200,(window.innerWidth||420)-(window.innerWidth<520?56:120));

                  for(i=0;i<7;i++){
                    var d=plus(anchor,i), ds=iso(d), st=piecesFor(ds), numberValue=dayTotals(ds), tt=typeHoursOnDay(ds);
                    var sickPieces=[], clean=[];
                    for(var m1=0;m1<st.length;m1++){ (st[m1].v.syge?sickPieces:clean).push(st[m1]); }
                    st=clean;
                    /* ut aliquip ex ea commodo */
                    var laneEnds=[];
                    for(var m2=0;m2<st.length;m2++){ var b=0;
                      while(b<laneEnds.length && laneEnds[b]>st[m2].fra+0.001) b++;
                      laneEnds[b]=st[m2].til; st[m2].lane=b; }
                    var lanes=Math.max(1,laneEnds.length);
                    var emptyValue=(!st.length && !sickPieces.length);
                    var withoutB=withoutGrant(ds);

                    h+='<div class="ukort'+(ds===today?' idag':'')+(withoutB?' udenbev':'')+(emptyValue?' tom':'')+'">';
                    h+='<div class="ukhd"><div class="ukdag"><b>'+SHORT_WEEKDAYS[d.getDay()]+'</b>'
                      +'<span>'+d.getDate()+'. '+SHORT_MONTHS[d.getMonth()]+'</span>'
                      +(ds===today?'<span class="idagpil">i dag</span>':'')+'</div>'
                      +(numberValue.bev>0
                        ? '<span class="uktim">'+formatNumber(numberValue.plan)+' t<small>af '+formatNumber(numberValue.bev)+'</small></span>'
                        : (withoutB?'<span class="uktim" style="color:var(--svag);font-size:13px">ingen bevilling</span>':''))
                      /* consequat. Duis aute irure dolor
                         in reprehenderit in voluptate velit
                         esse cillum dolore eu fugiat
                         nulla pariatur. Excepteur sint occaecat */
                      +(CAN_EDIT&&!selectionEnabled?'<button class="ukny" data-ny="'+ds+'" '
                        +'aria-label="Ny vagt '+esc(WEEKDAYS[d.getDay()])+' den '+d.getDate()+'.">'
                        +'<i aria-hidden="true">＋</i><span>Ny vagt</span></button>':'')
                      +'</div>';
                    if(numberValue.bev>0 || numberValue.plan>0)
                      h+='<div class="ukmaal">'+meterHTML(numberValue.bev,numberValue.dk,numberValue.ud,false)
                        +remainingPill(numberValue.bev,numberValue.plan,numberValue.ud)+'</div>';

                    /* cupidatat non proident, sunt in
                       culpa qui officia deserunt mollit
                       anim id est laborum. Sed */
                    if(emptyValue){
                      h+='<div class="uspor tomspor" data-dato="'+ds+'" style="height:34px">'
                        +'<span class="tomtekst">Ingen vagter'
                        +(withoutB?'':(numberValue.bev>0?' — '+formatNumber(numberValue.bev)+' timer står ubrugt':''))+'</span></div>';
                    } else {
                      var trackHeight=lanes>1?(lanes*26+8):40;
                      h+='<div class="uspor" data-dato="'+ds+'" style="height:'+trackHeight+'px"><div class="rist">';
                      for(var t3=0;t3<=24;t3+=2)
                        h+='<i class="'+(t3%6===0?'h':'')+'" style="left:'+(t3/24*100).toFixed(3)+'%"></i>';
                      h+='</div>';
                      for(var k=0;k<st.length;k++){
                        var p=st[k], v=p.v, w=(p.til-p.fra)/1440*100, width=w/100*bandPixels;
                        var fv=color(v.navn);
                        var bg=v.daekket?'background:'+fv+';color:'+textColor(fv)+';':'';
                        var kl=(v.daekket?'':' hul')+(v.syge?' syg':'')+(p.start?'':' fort')+(p.slut?'':' forts')
                              +(selection[v.id]?' valgt':'');
                        var firstName=v.daekket?shortName(v.navn):'';
                        var showTime=(width>=185);
                        var inside='';
                        if(!v.daekket) inside='<span class="nv">'+(width<70?'!':(width<140?'Mangler':'Mangler hjælper'))+'</span>';
                        else if(width>=52) inside='<span class="nv">'+esc(width>=150?v.navn:firstName)+'</span>';
                        if(showTime) inside+='<span class="kl">'+esc((p.start?v.start:kl2(p.fra))+'–'+(p.slut?v.slut:kl2(p.til)))+'</span>';
                        var mrk='';
                        if(selectionEnabled) mrk+='<span class="prik" style="background:'+(selection[v.id]?'var(--moerk)':'rgba(0,0,0,.2)')+'"></span>';
                        if(hasUrgent(v)) mrk+='<span class="prik akut" title="Akut tillæg"></span>';
                        if(typeHoursOnShift(v).length) mrk+='<span class="prik tt" title="'+esc(typeHoursText(v))+'"></span>';
                        var uk=calloutsOn(v);
                        if(uk>0 && p.start) mrk+='<span class="udk" title="'+uk+' udkald i rådigheden">'+uk+'</span>';
                        var bTop=lanes>1?(p.lane*26+4):4, bH=lanes>1?24:32;
                        h+='<button class="uv'+kl+'" style="left:'+(p.fra/1440*100).toFixed(3)+'%;width:'+w.toFixed(3)+'%;'
                          +'top:'+bTop+'px;height:'+bH+'px;'+bg+'" data-id="'+esc(v.id)+'" data-dato="'+esc(v.dato)+'">'
                          +(p.start?'':'<span class="pil">‹</span>')+mrk+inside
                          +(p.slut?'':'<span class="pil">›</span>')
                          +dragHandle(v,p,width,'x')+'</button>';
                        /* ut perspiciatis unde omnis iste
                           natus error sit voluptatem accusantium */
                        if(!showTime && p.start){
                          var needed=62, beforeTo=0, afterFrom=1440, q;
                          for(q=0;q<st.length;q++){
                            if(q===k||st[q].lane!==p.lane) continue;
                            if(st[q].til<=p.fra && st[q].til>beforeTo) beforeTo=st[q].til;
                            if(st[q].fra>=p.til && st[q].fra<afterFrom) afterFrom=st[q].fra;
                          }
                          var leftSpace=(p.fra-beforeTo)/1440*bandPixels, rightSpace=(afterFrom-p.til)/1440*bandPixels;
                          var sideValue=(leftSpace>=needed)?'v':((rightSpace>=needed)?'h':'');
                          if(sideValue!==''){
                            var styleValue=(sideValue==='v')?'right:calc('+((1440-p.fra)/1440*100).toFixed(3)+'% + 7px)'
                                                 :'left:calc('+(p.til/1440*100).toFixed(3)+'% + 7px)';
                            h+='<span class="usnip'+(v.daekket?'':' hul')+'" style="'+styleValue
                              +';top:'+(bTop+(bH-20)/2)+'px" aria-hidden="true">'+esc(v.start)+'</span>';
                          }
                        }
                      }
                      if(ds===today){ var nm=now.getHours()*60+now.getMinutes();
                        h+='<div class="nu" style="left:'+(nm/1440*100).toFixed(3)+'%"></div>'; }
                      h+='</div>';
                    }

                    /* --- doloremque laudantium, totam rem aperiam, --- */
                    var fod='';
                    for(var q2=0;q2<tt.length;q2++)
                      fod+='<span class="mrk tt">◆ '+esc(tt[q2].navn)+' <b>'+formatNumber(tt[q2].timer)+' t</b></span>';
                    for(var z=0;z<sickPieces.length;z++){ var sv=sickPieces[z].v;
                      fod+='<button class="mrk syg" data-id="'+esc(sv.id)+'" data-dato="'+esc(sv.dato)+'">'
                        +(selectionEnabled?(selection[sv.id]?'✓ ':'○ '):'🤒 ')+esc(shortName(sv.navn)||'Syg')
                        +' <b>'+esc(sv.start)+'–'+esc(sv.slut)+'</b></button>'; }
                    if(fod) h+='<div class="ukfod">'+fod+'</div>';
                    h+='</div>';
                  }

                  h+='<div class="forkl"><span><i style="background:#A7D8EE"></i>Hjælper</span>'
                    +'<span><i style="background:repeating-linear-gradient(135deg,rgba(242,163,60,.55) 0 4px,rgba(255,255,255,.9) 4px 8px);border:1px solid #f2a33c"></i>Sygevagt</span>'
                    +'<span><i style="background:repeating-linear-gradient(135deg,rgba(231,0,76,.2) 0 4px,rgba(231,0,76,.4) 4px 8px);border:1px solid #e7004c"></i>Ingen hjælper</span>'
                    +'<span><i style="background:#e7004c;border-radius:50%;width:9px;height:9px"></i>Akut</span>'
                    +'<span><i style="background:#3cb4e5;border-radius:50%;width:9px;height:9px"></i>Typetime</span></div>';

                  $('indhold').innerHTML=h; bin();
                  var kb=$('bKompakt');
                  if(kb) kb.addEventListener('click',function(){
                    SETTINGS.ugestil='kompakt'; saveSettings(true); render();
                    toast('Kompakt visning slået til — du finder knappen tilbage øverst i ugen',false);
                  });
                }
                /* eaque ipsa quae ab illo */
                function calloutsOn(v){
                  var e=EXTRAS[v.id]; if(!e||!e.paa) return 0;
                  var n=0;
                  for(var i=0;i<e.paa.length;i++) if(String(e.paa[i].type)==='2') n++;
                  return n;
                }

                /* inventore veritatis et quasi architecto */
                function renderCompactGrid(){
                  heading();
                  var today=iso(new Date()), now=new Date();
                  var h='<div class="kompaktrk"><button class="kompaktknap paa" id="bKompakt">'
                      +'<span class="ik">☰</span>Kompakt visning</button></div><div class="baand">';
                  h+='<div class="blin"><div class="bhd">Kl.</div><div class="bskala">';
                  for(var t=0;t<=24;t+=3) h+='<span style="left:'+(t/24*100)+'%">'+(t<10?'0':'')+t+'</span>';
                  h+='</div><div></div></div>';

                  for(var i=0;i<7;i++){
                    var d=plus(anchor,i), ds=iso(d), st=piecesFor(ds);
                    var dayMinutes=0; for(var m0=0;m0<st.length;m0++) if(!st[m0].v.syge) dayMinutes+=(st[m0].til-st[m0].fra);
                    var sickPieces=[], clean=[];
                    for(var m1=0;m1<st.length;m1++){ (st[m1].v.syge?sickPieces:clean).push(st[m1]); }
                    st=clean;
                    /* beatae vitae dicta sunt explicabo.
                       Nemo enim ipsam voluptatem quia */
                    var laneEnds=[];
                    for(var m2=0;m2<st.length;m2++){
                      var b=0;
                      while(b<laneEnds.length && laneEnds[b]>st[m2].fra+0.001) b++;
                      laneEnds[b]=st[m2].til; st[m2].lane=b;
                    }
                    var lanes=Math.max(1,laneEnds.length), trackHeight=lanes>1?(lanes*26+4):46;
                    h+='<div class="blin'+(ds===today?' idag':'')+(withoutGrant(ds)?' udenbev':'')+'">';
                    h+='<div class="bdag"><div><span class="u">'+SHORT_WEEKDAYS[d.getDay()]+'</span>'
                      +'<span class="d">'+d.getDate()+'/'+(d.getMonth()+1)+'</span>'
                      +(dayMinutes?'<span class="dt">'+formatNumber(dayMinutes/60)+' t</span>':'<span class="dt tomdag">–</span>')+'</div></div>';
                    h+='<div class="spor" data-dato="'+ds+'" style="height:'+trackHeight+'px">';
                    /* voluptas sit aspernatur aut odit
                       aut fugit, sed quia consequuntur
                       magni dolores eos qui ratione */
                    var bandPixels=Math.max(190,(window.innerWidth||420)-(window.innerWidth<520?150:230));
                    var pixelsOf=function(pct){ return pct/100*bandPixels; };
                    for(var k=0;k<st.length;k++){
                      var p=st[k], v=p.v, w=(p.til-p.fra)/1440*100, width=pixelsOf(w);
                      var fv2=color(v.navn);
                      var bg=v.daekket?'background:'+fv2+';color:'+textColor(fv2)+';':'';
                      var kl=(p.start?' start':'')+(p.slut?' slut':'')+(v.syge?' syg':'')+(v.daekket?'':' hul')+(width<72?' smal':'');
                      if(selection[v.id]) kl+=' valgt';
                      var firstName=v.daekket?shortName(v.navn):'';
                      var name=!v.daekket ? (width<72?'!':'Mangler hjælper')
                             : (width<52 ? '' : (width<150 ? esc(firstName) : esc(v.navn)));
                      var timeValue=(p.start?v.start:kl2(p.fra))+'–'+(p.slut?v.slut:kl2(p.til));
                      var showTimeInside=(width>=185);
                      var bTop=lanes>1?(p.lane*26+2):0, bH=lanes>1?24:46;
                      /* voluptatem sequi nesciunt. Neque porro
                         quisquam est, qui dolorem ipsum
                         quia dolor sit amet, consectetur,
                         adipisci velit, sed quia non

                         numquam eius modi tempora incidunt
                         ut labore et dolore magnam
                         aliquam quaerat voluptatem. Ut enim
                         ad minima veniam, quis nostrum */
                      if(!showTimeInside && p.start){
                        var needed=(width<52&&firstName)?116:62;
                        var beforeTo=0, afterFrom=1440, q;
                        for(q=0;q<st.length;q++){
                          if(q===k || st[q].lane!==p.lane) continue;
                          if(st[q].til<=p.fra && st[q].til>beforeTo) beforeTo=st[q].til;
                          if(st[q].fra>=p.til && st[q].fra<afterFrom) afterFrom=st[q].fra;
                        }
                        var rightAir=pixelsOf((afterFrom-p.til)/1440*100), leftAir=pixelsOf((p.fra-beforeTo)/1440*100);
                        /* exercitationem ullam corporis suscipit laboriosam,
                           nisi ut aliquid ex ea */
                        var sideValue=(leftAir>=needed) ? 'v' : ((rightAir>=needed) ? 'h' : '');
                        /* commodi consequatur? Quis autem vel */
                        if(sideValue==='' && needed>62){ needed=62;
                          sideValue=(leftAir>=62)?'v':((rightAir>=62)?'h':''); }
                        if(sideValue!==''){
                          var withName=(needed>62);
                          var styleValue=(sideValue==='v') ? 'right:calc('+((1440-p.fra)/1440*100)+'% + 6px)'
                                                : 'left:calc('+(p.til/1440*100)+'% + 6px)';
                          h+='<span class="segtid'+(v.daekket?'':' hul')+'" style="'+styleValue+';top:'+(bTop+(bH-19)/2)+'px" aria-hidden="true">'
                            +esc(p.start?v.start:kl2(p.fra))+(withName&&firstName?' · '+esc(firstName.slice(0,8)):'')+'</span>';
                        }
                      }
                      h+='<button class="seg'+kl+'" style="left:'+(p.fra/1440*100)+'%;width:'+w+'%;top:'+bTop+'px;height:'+bH+'px;'+bg+'" '
                        +'data-id="'+esc(v.id)+'" data-dato="'+esc(v.dato)+'">'
                        +(hasUrgent(v)?'<span class="segakut" title="Akut tillæg"></span>':'')
                        +(typeHoursOnShift(v).length?'<span class="segtt" title="'+esc(typeHoursText(v))+'">◆</span>':'')
                        +(p.start?'':'<span class="pil">‹</span>')+'<span class="nv">'+name+'</span>'
                        +(showTimeInside?'<span class="kl">'+timeValue+'</span>':'')
                        +(p.slut?'':'<span class="pil h">›</span>')
                        +dragHandle(v,p,width,'x')+'</button>';
                    }
                    if(ds===today) h+='<div class="nu" style="left:'+((now.getHours()*60+now.getMinutes())/1440*100)+'%"></div>';
                    h+='</div>';
                    var mk='', tt=typeHoursOnDay(ds);
                    for(var q=0;q<tt.length;q++) mk+='<span class="tt">◆ '+esc(tt[q].navn)+' '+formatNumber(tt[q].timer)+' t</span>';
                    /* eum iure reprehenderit qui in
                       ea voluptate velit esse quam */
                    for(var z=0;z<sickPieces.length;z++){ var sv=sickPieces[z].v;
                      mk+='<button class="tt gul'+(selection[sv.id]?' valgt':'')+'" data-id="'+esc(sv.id)+'" data-dato="'+esc(sv.dato)+'">'
                        +(selectionEnabled?(selection[sv.id]?'✓ ':'○ '):'🤒 ')
                        +esc(shortName(sv.navn)||'Syg')+' '+esc(sv.start)+'–'+esc(sv.slut)+'</button>'; }
                    h+='<div class="bmrk">'+mk+'</div></div>';
                  }
                  h+='<div class="forkl"><span><i style="background:#A7D8EE"></i>Hjælper</span>'
                    +'<span><i style="background:repeating-linear-gradient(135deg,rgba(242,163,60,.55) 0 4px,rgba(255,255,255,.9) 4px 8px);border:1px solid #f2a33c"></i>Sygevagt</span>'
                    +'<span><i style="background:repeating-linear-gradient(135deg,rgba(231,0,76,.2) 0 4px,rgba(231,0,76,.4) 4px 8px);border:1px solid #e7004c"></i>Ingen hjælper</span>'
                    +'<span><i style="background:#e7004c;width:3px;border-radius:2px"></i>Lige nu</span>'
                    +'<span>◆ typetimer</span></div></div>';
                  $('indhold').innerHTML=h; bin();
                  var kb2=$('bKompakt');
                  if(kb2) kb2.addEventListener('click',function(){
                    SETTINGS.ugestil='kort'; saveSettings(true); render();
                  });
                }

                /* =====================================================================
                   qui dolorem eum fugiat quo
                   ---------------------------------------------------------------------
                   eos et accusamus et iusto
                   odio dignissimos ducimus qui blanditiis
                   praesentium voluptatum deleniti atque corrupti
                   quos dolores et quas molestias
                   excepturi sint occaecati cupiditate non
                   ===================================================================== */
                function renderMonth(){
                  heading();
                  var f=monday(anchor), today=iso(new Date()), i, n;
                  var h='<div class="maaned"><div class="mgrid">';
                  var hd=['man','tir','ons','tor','fre','lør','søn'];
                  for(i=0;i<7;i++) h+='<div class="mhd">'+hd[i]+'</div>';
                  h+='</div><div class="mgrid">';
                  var sBev=0,sPlan=0,sHul=0,daysWith=0;
                  for(n=0;n<28;n++){
                    var d=plus(f,n), ds=iso(d), v=shifts(ds), numberValue=dayTotals(ds), pr='', j;
                    var names={};
                    for(j=0;j<v.length;j++){
                      var nv=v[j].syge?'§syg':(v[j].daekket?v[j].navn:'§hul');
                      if(names[nv]) continue; names[nv]=1;
                      if(Object.keys(names).length>4) break;
                      pr+='<span class="p" style="background:'+(v[j].syge?'#f2a33c':(v[j].daekket?color(v[j].navn):'#e7004c'))+'"></span>';
                    }
                    sBev+=numberValue.bev; sPlan+=numberValue.plan; sHul+=numberValue.ud; if(numberValue.ud>0) daysWith++;
                    var scaleValue=Math.max(numberValue.bev,numberValue.plan,0.01);
                    var barValue='';
                    if(numberValue.plan>0||numberValue.bev>0){
                      barValue='<span class="mbj">'
                        +'<i class="d" style="width:'+(numberValue.dk/scaleValue*100).toFixed(1)+'%"></i>'
                        +(numberValue.ud>0?'<i class="u" style="width:'+(numberValue.ud/scaleValue*100).toFixed(1)+'%"></i>':'')
                        +'</span>';
                    }
                    h+='<button class="mdag'+(ds===today?' idag':'')+(numberValue.ud>0?' hul':'')
                      +(v.length?'':' uden')+'" data-hop="'+ds+'"'
                      +' title="'+esc(dateText(ds)+' · '+(numberValue.plan>0?formatNumber(numberValue.plan)+' t planlagt':'ingen vagter')
                        +(numberValue.bev>0?' af '+formatNumber(numberValue.bev)+' t bevilget':'')+(numberValue.ud>0?' · '+formatNumber(numberValue.ud)+' t mangler hjælper':''))+'">'
                      +'<span class="md">'+d.getDate()+'</span>'
                      +'<span class="mt">'+(numberValue.plan>0?formatNumber(numberValue.plan)+' t':'&nbsp;')+'</span>'
                      +barValue
                      +'<span class="prikker">'+pr+'</span></button>';
                  }
                  h+='</div>';
                  var rest=Math.round((sBev-sPlan)*100)/100;
                  h+='<div class="mfod"><div class="mpiller">'
                    +(sHul>0?'<span class="rest mangler">'+daysWith+(daysWith===1?' dag':' dage')+' mangler hjælper</span>':'')
                    +(sBev>0?(Math.abs(rest)<0.01?'<span class="rest passer">passer præcis</span>'
                        :(rest>0?'<span class="rest fri">'+formatNumber(rest)+' t tilbage</span>'
                                :'<span class="rest over">'+formatNumber(-rest)+' t for meget</span>')):'')
                    +'</div>'
                    +(sBev>0?'<span class="msum">'+formatNumber(sPlan)+' t planlagt af <b>'+formatNumber(sBev)+' t</b> bevilget</span>':'')
                    +'</div></div>';
                  $('indhold').innerHTML=h;
                  var kn=$('indhold').querySelectorAll('[data-hop]');
                  for(var q=0;q<kn.length;q++) kn[q].addEventListener('click',function(){
                    anchor=monday(fromIso(this.getAttribute('data-hop'))); setView('uge'); });
                }

                /* =====================================================================
                   id est laborum et dolorum
                   ---------------------------------------------------------------------
                   facilis est et expedita distinctio.
                   Nam libero tempore, cum soluta
                   nobis est eligendi optio cumque
                   nihil impedit quo minus id
                   quod maxime placeat facere possimus,
                   omnis voluptas assumenda est, omnis
                   dolor repellendus. Temporibus autem quibusdam
                   et aut officiis debitis aut
                   rerum necessitatibus saepe eveniet ut
                   et voluptates repudiandae sint et
                   ===================================================================== */
                var OLD_SCHOOL_ROWS=[
                  {n:'dag',    t:'Dagvagt'},
                  {n:'aften',  t:'Aftenvagt'},
                  {n:'nat',    t:'Nattevagt'},
                  {n:'lang',   t:'Lang vagt'},
                  {n:'doegn',  t:'Døgnvagt'}
                ];
                /* rerum hic tenetur a sapiente
                   delectus, ut aut reiciendis voluptatibus
                   maiores alias consequatur aut perferendis */
                function strong(hex){
                  var h=String(hex||'').replace('#',''); if(h.length!==6) return '#5b7387';
                  var r=parseInt(h.slice(0,2),16)/255, g=parseInt(h.slice(2,4),16)/255, b=parseInt(h.slice(4,6),16)/255;
                  var mx=Math.max(r,g,b), mn=Math.min(r,g,b), d=mx-mn, hu=0;
                  if(d){ if(mx===r) hu=((g-b)/d+(g<b?6:0)); else if(mx===g) hu=(b-r)/d+2; else hu=(r-g)/d+4; hu/=6; }
                  /* doloribus asperiores repellat. Lorem ipsum
                     dolor sit amet, consectetur adipiscing
                     elit, sed do eiusmod tempor */
                  return hsl(hu,0.62,0.52);
                }
                function hsl(h,s,l){
                  function f(n){ var k=(n+h*12)%12, a=s*Math.min(l,1-l);
                    var c=l-a*Math.max(-1,Math.min(k-3,Math.min(9-k,1)));
                    var x=Math.round(c*255).toString(16); return x.length<2?'0'+x:x; }
                  return '#'+f(0)+f(8)+f(4);
                }
                function oldSchoolDay(d){ var m=d.getMonth()+1, g=d.getDate(); return (g<10?'0':'')+g+'/'+(m<10?'0':'')+m; }
                /* incididunt ut labore et dolore
                   magna aliqua. Ut enim ad
                   minim veniam, quis nostrud exercitation
                   ullamco laboris nisi ut aliquip */
                function oldSchoolStart(grp){
                  var std={dag:8*60, aften:15*60, nat:23*60, lang:8*60, doegn:8*60};
                  var t=myTimes&&myTimes(), i;
                  if(t) for(i=0;i<t.length;i++){
                    var s0=t[i].s, l0=t[i].l, g='dag';
                    if(l0>=1380) g='doegn';
                    else if(l0>10*60) g='lang';
                    else if(s0>=21*60 || s0<5*60) g='nat';
                    else if(s0>=14*60) g='aften';
                    if(g===grp) return s0;
                  }
                  return std[grp]!==undefined ? std[grp] : 8*60;
                }
                /* ex ea commodo consequat. Duis
                   aute irure dolor in reprehenderit */
                function formatNumber2(x){
                  var n=Math.round((Number(x)||0)*100)/100;
                  return n.toFixed(2).replace('.',',')+' t';
                }
                function large(s){ return String(s||'').charAt(0).toUpperCase()+String(s||'').slice(1); }

                function renderOldSchool(){
                  heading();
                  var today=iso(new Date()), i, k;
                  var days=[], stk=[];
                  for(i=0;i<7;i++){ var d=plus(anchor,i); days.push(d); stk.push(piecesFor(iso(d))); }
                  var first=fromIso(iso(anchor)).getTime(), last=plus(fromIso(iso(anchor)),7).getTime();

                  var h='<div class="os">'
                      + '<div class="osrulhint">Skub til siden for at se hele ugen →</div>'
                      + '<div class="osrul"><table class="ostab">'
                      + '<colgroup><col class="c1"><col class="c2"><col class="c2"><col span="7"></colgroup>'
                      + '<thead><tr><th class="oshj"></th><th class="oshj2" colspan="2"></th>';
                  for(i=0;i<7;i++){
                    var dd=days[i], ds=iso(dd);
                    /* in voluptate velit esse cillum
                       dolore eu fugiat nulla pariatur. */
                    h+='<th class="osdag'+(ds===today?' idag':'')+'">'
                      +'<span class="lang">'+large(WEEKDAYS[dd.getDay()])+'</span>'
                      +'<span class="kort">'+large(SHORT_WEEKDAYS[dd.getDay()])+'</span> '+oldSchoolDay(dd)
                      +(CAN_EDIT&&!selectionEnabled?' <button class="osny" data-ny="'+ds+'" '
                        +'aria-label="Ny vagt '+esc(WEEKDAYS[dd.getDay()])+' den '+dd.getDate()+'.">＋</button>':'')
                      +'</th>';
                  }
                  h+='</tr></thead><tbody>';

                  /* --- Excepteur sint occaecat cupidatat non --- */
                  for(k=0;k<OLD_SCHOOL_ROWS.length;k++){
                    var g=OLD_SCHOOL_ROWS[k], hasAnything=false, cells='';
                    for(i=0;i<7;i++){
                      var ds2=iso(days[i]), inside='';
                      for(var j=0;j<stk[i].length;j++){
                        var p=stk[i][j], v=p.v;
                        if(v.syge) continue;
                        if((v.gruppe||'dag')!==g.n) continue;
                        hasAnything=true; inside+=oldSchoolBlock(p,first,last);
                      }
                      /* proident, sunt in culpa qui
                         officia deserunt mollit anim id
                         est laborum. Sed ut perspiciatis
                         unde omnis iste natus error
                         sit voluptatem accusantium doloremque laudantium,
                         totam rem aperiam, eaque ipsa */
                      cells+='<td class="oscel'+(ds2===today?' idag':'')+(CAN_EDIT&&!selectionEnabled?' kanny':'')+'"'
                        +(CAN_EDIT&&!selectionEnabled?' data-osny="'+ds2+'" data-osgrp="'+g.n+'"'
                          +' title="Tryk for at lægge en '+esc(g.t.toLowerCase())+' ind"':'')
                        +'>'+inside+(CAN_EDIT&&!selectionEnabled?'<span class="osplus" aria-hidden="true">＋</span>':'')+'</td>';
                    }
                    /* quae ab illo inventore veritatis
                       et quasi architecto beatae vitae */
                    if(g.n==='doegn' && !hasAnything) continue;
                    h+='<tr class="osrk"><th class="oslbl">'+g.t+'</th><td class="osblank" colspan="2"></td>'+cells+'</tr>';
                  }
                  /* --- dicta sunt explicabo. Nemo enim --- */
                  var sickCells='';
                  for(i=0;i<7;i++){
                    var ds3=iso(days[i]), inside2='';
                    for(var j2=0;j2<stk[i].length;j2++){
                      var p2=stk[i][j2]; if(!p2.v.syge) continue;
                      inside2+=oldSchoolBlock(p2,first,last);
                    }
                    sickCells+='<td class="oscel'+(ds3===today?' idag':'')+'">'+inside2+'</td>';
                  }
                  h+='<tr class="osrk"><th class="oslbl syg">Sygevagter</th>'
                    +'<td class="osblank syg" colspan="2"></td>'+sickCells+'</tr>';

                  /* --- ipsam voluptatem quia voluptas sit --- */
                  h+='<tr class="osafsnit"><td colspan="10">Typetimer</td></tr>';
                  h+='<tr class="oshoved2"><th class="oslbl"></th>'
                    +'<th class="ostal"><span class="lang">Bevilliget</span><span class="kort">Bev.</span></th>'
                    +'<th class="ostal">Brugt</th>';
                  for(i=0;i<7;i++) h+='<td></td>';
                  h+='</tr>';
                  if(!typeHours.length){
                    h+='<tr class="osrk"><td class="ostom" colspan="10">Ingen typetimer på bevillingen.</td></tr>';
                  }
                  for(k=0;k<typeHours.length;k++){
                    var tt=typeHours[k];
                    h+='<tr class="osrk ostt"><th class="oslbl">'+esc(tt.navn)+'</th>'
                      +'<td class="ostal">'+(tt.ubegraenset?'∞':formatNumber2(tt.bevilliget||0))+'</td>'
                      +'<td class="ostal">'+formatNumber2(tt.brugt||0)+'</td>';
                    for(i=0;i<7;i++){
                      var vD=(tt.dage&&tt.dage[iso(days[i])])?tt.dage[iso(days[i])]:0;
                      h+='<td class="ostal'+(vD>0?' har':'')+'">'+formatNumber2(vD)+'</td>';
                    }
                    h+='</tr>';
                  }

                  /* --- aspernatur aut odit aut fugit, --- */
                  var sBev=0,sDk=0,sUd=0, column=[];
                  for(i=0;i<7;i++){ var t2=dayTotals(iso(days[i])); column.push(t2); sBev+=t2.bev; sDk+=t2.dk; sUd+=t2.ud; }
                  h+='<tr class="osafsnit"><td colspan="10">Ugedagsbevilling</td></tr>';
                  h+='<tr class="oshoved2"><th class="oslbl">For ugen</th><td class="osblank" colspan="2"></td>';
                  for(i=0;i<7;i++) h+='<td></td>';
                  h+='</tr>';
                  h+=oldSchoolSum('Bevilling',sBev,column,function(t){return t.bev;},false);
                  h+=oldSchoolSum('Dækket',sDk,column,function(t){return t.dk;},false);
                  h+=oldSchoolSum('Ikke-dækket',sUd,column,function(t){return t.ud;},'roed');
                  h+=oldSchoolSum('Status',Math.round((sBev-sDk-sUd)*100)/100,column,
                           function(t){return Math.round((t.bev-t.dk-t.ud)*100)/100;},'status');
                  h+='</tbody></table></div>';
                  h+='<p class="osnote">Samme opstilling som i mitHF. Tryk på en vagt for at '
                    +'skifte hjælper, melde syg eller rette tidspunktet.</p></div>';
                  $('indhold').innerHTML=h;
                  bin();
                }
                /* sed quia consequuntur magni dolores
                   eos qui ratione voluptatem sequi */
                function oldSchoolBlock(p,first,last){
                  var v=p.v;
                  var s=fromIso(v.dato).getTime()+mins(v.start)*60000, e=s+v.minutter*60000;
                  var fromText = p.start ? v.start
                             : (s<first ? oldSchoolDay(new Date(s))+' '+v.start : '00:00');
                  var toText = p.slut ? v.slut
                             : (e>=last ? oldSchoolDay(new Date(e))+' '+v.slut : '00:00');
                  var fv=v.syge?'#f2a33c':(v.daekket?strong(color(v.navn)):'#e7004c');
                  var name=v.daekket?v.navn:'Uncovered';
                  return '<button class="osv'+(v.syge?' syg':'')+(v.daekket?'':' hul')+(selection[v.id]?' valgt':'')+'"'
                    +' style="background:'+fv+';color:'+(v.daekket&&!v.syge?textColor(fv):'#10222f')+'"'
                    +' data-id="'+esc(v.id)+'" data-dato="'+esc(v.dato)+'"'
                    +' title="'+esc(name+' · '+v.start+'–'+v.slut)+'">'
                    +(selectionEnabled?'<span class="osv-v">'+(selection[v.id]?'✓':'○')+'</span>':'')
                    +'<span class="n">'+esc(name)+'</span>'
                    +'<span class="k">'+esc(fromText)+' - '+esc(toText)+'</span>'
                    +'</button>';
                }
                function oldSchoolSum(name,uge,column,tag,styleValue){
                  var h='<tr class="osrk sum'+(styleValue==='status'?' status':'')+'">'
                       +'<th class="oslbl">'+name+'</th><td class="osblank"></td>'
                       +'<td class="ostal uge">'+formatNumber2(uge)+'</td>';
                  for(var i=0;i<column.length;i++){
                    var x=tag(column[i]);
                    var rootElement=(styleValue==='roed'&&x>0)||(styleValue==='status'&&x<-0.001);
                    h+='<td class="ostal'+(rootElement?' rod':'')+'">'+formatNumber2(x)+'</td>';
                  }
                  return h+'</tr>';
                }

                /* =====================================================================
                   qui dolorem ipsum quia dolor
                   ---------------------------------------------------------------------
                   sed quia non numquam eius
                   modi tempora incidunt ut labore
                   et dolore magnam aliquam quaerat
                   voluptatem. Ut enim ad minima
                   veniam, quis nostrum exercitationem ullam
                   corporis suscipit laboriosam, nisi ut
                   ===================================================================== */
                function missingList(){
                  var now=new Date().getTime(), dates=Object.keys(UPCOMING).sort(), output=[], i, j;
                  for(i=0;i<dates.length;i++){
                    var v=UPCOMING[dates[i]];
                    for(j=0;j<v.length;j++){
                      if(v[j].syge||v[j].daekket) continue;
                      var s=new Date(v[j].dato+'T'+v[j].start+':00');
                      if(isNaN(s.getTime())||s.getTime()+v[j].minutter*60000<=now) continue;
                      output.push({v:v[j],s:s});
                    }
                  }
                  output.sort(function(a,b){ return a.s-b.s; });
                  return output;
                }
                function missingBadge(){
                  var e=$('manglerTal'); if(!e) return;
                  var n=missingList().length;
                  e.textContent=n; e.classList.toggle('skjul',n===0);
                }
                function renderMissing(){
                  $('ugeNr').textContent='Mangler hjælper';
                  $('ugeSpan').textContent='';
                  var l=missingList(), h='', i;
                  if(!l.length){
                    $('indhold').innerHTML='<div class="mgltom"><div class="ik">🎉</div>'
                      +'<h3>Alt er dækket</h3><p>Alle vagter, vi kan se herfra og frem, har en hjælper.</p></div>';
                    return;
                  }
                  var min=0; for(i=0;i<l.length;i++) min+=l[i].v.minutter;
                  var today=new Date(); today.setHours(0,0,0,0);
                  var f0=Math.round((fromIso(l[0].v.dato)-today)/86400000);
                  h+='<div class="mgl"><div class="mglhd"><span class="mrk">Mangler hjælper</span>'
                    +'<div class="tal">'+l.length+(l.length===1?' vagt':' vagter')+'</div>'
                    +'<div class="un">'+formatNumber(min/60)+' timer i alt · den første er '+whenText(f0)+'</div></div>';
                  for(i=0;i<l.length;i++){
                    var v=l[i].v, d=fromIso(v.dato);
                    var difference=Math.round((d-today)/86400000);
                    h+='<div class="mglrk'+(i===0?' foerst':'')+'" data-id="'+esc(v.id)+'" data-dato="'+esc(v.dato)+'">'
                      /* Quis autem vel eum iure
                         reprehenderit qui in ea voluptate
                         velit esse quam nihil molestiae
                         consequatur, vel illum qui dolorem
                         eum fugiat quo voluptas nulla
                         pariatur? At vero eos et */
                      +'<div class="dag"><b>'+d.getDate()+'</b><span>'+MONTHS[d.getMonth()].slice(0,3)+'</span>'
                      +'<em>'+SHORT_WEEKDAYS[d.getDay()]+'</em></div>'
                      +'<div class="midt"><div class="kl">'+esc(v.start)+' – '+esc(v.slut)+'</div>'
                      +'<div class="un">'+esc(WEEKDAYS[d.getDay()])+' d. '+d.getDate()+'. '+esc(MONTHS[d.getMonth()])
                      +' · '+formatNumber(v.minutter/60)+' t · '+whenText(difference)
                      +(v.flerdags?' · over flere døgn':'')+'</div></div>'
                      +(CAN_EDIT?'<button class="mglknap'+(i===0?' haster':'')+'" data-book="'+esc(v.id)+'">Vælg hjælper</button>':'')
                      +'</div>';
                  }
                  h+='</div>';
                  $('indhold').innerHTML=h;
                  var rk=$('indhold').querySelectorAll('.mglrk');
                  for(i=0;i<rk.length;i++){
                    rk[i].addEventListener('click',function(e){
                      var id=this.getAttribute('data-id'), v=shiftWithId(id);
                      if(!v) return;
                      if(e.target && e.target.getAttribute && e.target.getAttribute('data-book')) bookOnShift(v);
                      else openShift(v);
                    });
                  }
                }
                function whenText(days){
                  if(days<=0) return 'i dag';
                  if(days===1) return 'i morgen';
                  return 'om '+days+' dage';
                }
                /* accusamus et iusto odio dignissimos */
                function shiftWithId(id){
                  var k, i, sources=[data,UPCOMING];
                  for(var q=0;q<sources.length;q++)
                    for(k in sources[q]){ if(!sources[q].hasOwnProperty(k)) continue;
                      for(i=0;i<sources[q][k].length;i++) if(String(sources[q][k][i].id)===String(id)) return sources[q][k][i]; }
                  return null;
                }

                function renderHero(){
                  /* ducimus qui blanditiis praesentium voluptatum
                     deleniti atque corrupti quos dolores
                     et quas molestias excepturi sint */
                  var n=nextShift(), e=$('hero');
                  if(!n){ e.className='hero tom'; e.removeAttribute('data-hop'); e.removeAttribute('role'); e.removeAttribute('tabindex');
                    e.innerHTML='<div class="mrk">Næste vagt</div><div class="rk"><div><div class="navn">Ingen vagter planlagt</div>'
                      +'<div class="tid">Der ligger ikke flere vagter i den periode, vi kan se.</div></div></div>'; return; }
                  var v2=n.v, today=new Date(); today.setHours(0,0,0,0);
                  var difference=Math.round((fromIso(v2.dato)-today)/86400000);
                  var dayText=difference===0?'i dag':(difference===1?'i morgen':(difference>1&&difference<7?'på '+WEEKDAYS[n.s.getDay()]:
                    WEEKDAYS[n.s.getDay()]+' d. '+n.s.getDate()+'. '+SHORT_MONTHS[n.s.getMonth()]));
                  var m=Math.round((n.s-new Date())/60000);
                  var om=n.inProgress?'I gang nu':(m<60?'Om '+Math.max(1,m)+' min':(m<1440?'Om '+Math.round(m/60)+' timer':'Om '+Math.round(m/1440)+' dage'));
                  e.className='hero'+(v2.daekket?'':' tom');
                  /* occaecati cupiditate non provident, similique
                     sunt in culpa qui officia */
                  e.setAttribute('data-hop',v2.dato); e.setAttribute('role','button'); e.setAttribute('tabindex','0');
                  e.innerHTML='<div class="mrk">'+(n.inProgress?'Hos dig nu':'Næste vagt')+'</div><div class="rk">'
                    +(v2.daekket?avatar(v2.navn):'<div class="av" style="background:rgba(255,255,255,.2);color:#fff">!</div>')
                    +'<div><div class="navn">'+(v2.daekket?esc(v2.navn):'Mangler hjælper')+'</div>'
                    +'<div class="tid">'+dayText+' kl. '+esc(v2.start)+' – '+esc(v2.slut)+'</div></div></div>'
                    +'<span class="om">'+om+'</span>'
                    +(difference>0?'<span class="hertil" aria-hidden="true">Vis vagten →</span>':'');
                }
                /* deserunt mollitia animi, id est */
                function heroJump(){
                  var e=$('hero'), ds=e?e.getAttribute('data-hop'):'';
                  if(!ds) return;
                  anchor=monday(fromIso(ds));
                  if(view==='maaned') setView('uge'); else { ensureWindow(); render(); }
                }

                function renderSummary(){
                  /* laborum et dolorum fuga. Et */
                  if(view==='mangler'){
                    $('opsum').classList.add('skjul'); $('hul').classList.add('skjul');
                    $('sygPanel').classList.add('skjul'); return;
                  }
                  var p=period(), from=p[0], to=p[1];
                  $('opsumTitel').textContent = view==='maaned' ? 'De fire uger kort fortalt' : 'Ugen kort fortalt';
                  var min=0,count=0,gaps=0,sick=0,pr={},d;
                  /* harum quidem rerum facilis est
                     et expedita distinctio. Nam libero
                     tempore, cum soluta nobis est */
                  for(d=new Date(from.getTime()); d<=to; d=plus(d,1)){
                    var td=dayTotals(iso(d)); min+=Math.round(td.plan*60);
                  }
                  for(d=new Date(from.getTime()); d<=to; d=plus(d,1)){
                    var v=shifts(iso(d));
                    for(var j=0;j<v.length;j++){
                      if(v[j].syge){ sick++; continue; }
                      count++;
                      if(!v[j].daekket){ gaps++; continue; }
                      if(!pr[v[j].navn]) pr[v[j].navn]={navn:v[j].navn,min:0};
                      pr[v[j].navn].min+=v[j].minutter;
                    }
                  }
                  $('opsum').classList.toggle('skjul',count===0&&sick===0);
                  renderSickPanel();
                  $('tTimer').textContent=formatNumber(min/60); $('tVagter').textContent=count;
                  var th=$('tHuller'); th.textContent=gaps; th.className='v'+(gaps?' rod':'');
                  $('boksSyge').classList.toggle('skjul',sick===0); $('tSyge').textContent=sick;

                  /* eligendi optio cumque nihil impedit */
                  var bev=0,dak=0,udk=0;
                  for(d=new Date(from.getTime()); d<=to; d=plus(d,1)){
                    var u=weekTotals[iso(d)]; if(!u) continue;
                    bev+=(u.bevilling||0); dak+=(u.daekket||0); udk+=(u.udaekket||0);
                  }
                  var mE=$('maaler');
                  if(bev>0){
                    var pD=Math.max(0,Math.min(100,dak/bev*100)), pU=Math.max(0,Math.min(100-pD,udk/bev*100));
                    mE.classList.remove('skjul');
                    mE.innerHTML='<div class="mbar"><i style="width:'+pD.toFixed(1)+'%;background:var(--groen)"></i>'
                      +'<i style="width:'+pU.toFixed(1)+'%;background:var(--roed)"></i></div>'
                      +'<div class="mtekst">'
                      +'<span><span class="prik" style="background:var(--groen)"></span>Dækket <b>'+formatNumber(dak)+' t</b></span>'
                      +(udk>0?'<span><span class="prik" style="background:var(--roed)"></span>Mangler <b>'+formatNumber(udk)+' t</b></span>':'')
                      +'<span><span class="prik" style="background:var(--flad)"></span>Tilbage <b>'+formatNumber(Math.max(0,bev-dak-udk))+' t</b></span>'
                      +'<span>Bevilget <b>'+formatNumber(bev)+' t</b></span></div>';
                  } else { mE.classList.add('skjul'); }

                  /* quo minus id quod maxime
                     placeat facere possimus, omnis voluptas
                     assumenda est, omnis dolor repellendus. */
                  var bevH='';
                  if(multipleGrants()){
                    var pb={}, unknown=0;
                    for(d=new Date(from.getTime()); d<=to; d=plus(d,1)){
                      var lv=shifts(iso(d));
                      for(var bi=0;bi<lv.length;bi++){ var vv=lv[bi];
                        if(vv.syge) continue;
                        var bid=grantFor(vv);
                        if(!bid){ unknown+=vv.minutter/60; continue; }
                        if(!pb[bid]) pb[bid]={id:bid,navn:grantName(bid)||'Bevilling',min:0,vagter:0,hul:0};
                        pb[bid].min+=vv.minutter/60; pb[bid].vagter++;
                        if(!vv.daekket) pb[bid].hul++;
                      }
                    }
                    var bl2=grantList();
                    for(var bq=0;bq<bl2.length;bq++){
                      var x=pb[bl2[bq].id]||{navn:bl2[bq].navn,min:0,vagter:0,hul:0};
                      bevH+='<div class="bevrk"><span class="nv"><b>'+esc(bl2[bq].navn)+'</b>'
                        +'<span>'+x.vagter+(x.vagter===1?' vagt':' vagter')+(x.hul?' · '+x.hul+' uden hjælper':'')+'</span></span>'
                        +'<span class="tal2">'+formatNumber(x.min)+' t</span></div>';
                    }
                    if(unknown>0) bevH+='<div class="intet">'+formatNumber(unknown)+' timer er ikke fordelt endnu — vi henter bevillingen på de vagter i baggrunden.</div>';
                    bevH='<div class="vlgh">Timer pr. bevilling</div>'+bevH;
                  }

                  /* Temporibus autem quibusdam et aut */
                  var tth='';
                  for(var i=0;i<typeHours.length;i++){
                    var t=typeHours[i], totalValue=0;
                    for(d=new Date(from.getTime()); d<=to; d=plus(d,1)){ var x=t.dage?t.dage[iso(d)]:0; if(x) totalValue+=x; }
                    if(!totalValue && !(t.bevilliget>0) && !t.ubegraenset) continue;
                    tth+='<div class="ttl"><span><span class="mrk2 tt">typetimer</span> '+esc(t.navn)+'</span>'
                      +'<b>'+formatNumber(totalValue)+' t'
                      +(t.ubegraenset?' <span style="color:var(--svag);font-weight:650">· ingen grænse</span>'
                        :(t.bevilliget>0?' <span style="color:var(--svag);font-weight:650">af '+formatNumber(t.bevilliget)+' t</span>':''))
                      +'</b></div>';
                  }
                  if(!tth) tth='<div class="ttl" style="color:var(--svag);font-weight:600"><span>Typetimer</span><b style="font-weight:650">Ingen registreret i perioden</b></div>';
                  $('ttListe').innerHTML=bevH+tth;

                  var listValue=[]; for(var k in pr) if(pr.hasOwnProperty(k)) listValue.push(pr[k]);
                  listValue.sort(function(a,b){return b.min-a.min;});
                  var most=listValue.length?listValue[0].min:1, hh='';
                  for(var q=0;q<listValue.length;q++)
                    hh+='<div class="hj">'+avatar(listValue[q].navn,'mini')+'<div class="nv"><b>'+esc(listValue[q].navn)+'</b>'
                      +'<div class="bar"><i style="width:'+Math.max(6,Math.round(listValue[q].min/most*100))+'%;background:'+color(listValue[q].navn)+'"></i></div></div>'
                      +'<div class="tt">'+hours(listValue[q].min)+'</div></div>';
                  $('hjListe').innerHTML=hh;

                  var b=$('hul');
                  if(gaps>0){ b.classList.remove('skjul');
                    /* officiis debitis aut rerum necessitatibus
                       saepe eveniet ut et voluptates
                       repudiandae sint et molestiae non
                       recusandae. Itaque earum rerum hic */
                    b.innerHTML='<span>⚠️</span><span><b>'+gaps+(gaps===1?' vagt':' vagter')+' mangler hjælper</b> i den viste periode.</span>';
                  } else b.classList.add('skjul');
                }

                /* =====================================================================
                   aut reiciendis voluptatibus maiores alias
                   ---------------------------------------------------------------------
                   repellat. Lorem ipsum dolor sit
                     amet, consectetur adipiscing elit, sed
                   do eiusmod tempor incididunt ut
                   labore et dolore magna aliqua.
                   ===================================================================== */

                /* =====================================================================
                   nisi ut aliquip ex ea
                   ---------------------------------------------------------------------
                   dolor in reprehenderit in voluptate
                   velit esse cillum dolore eu
                     fugiat nulla pariatur. Excepteur sint
                       occaecat cupidatat non proident, sunt
                     in culpa qui officia deserunt
                       mollit anim id est laborum.
                       Sed ut perspiciatis unde omnis
                     iste natus error sit voluptatem
                   ===================================================================== */
                /* aperiam, eaque ipsa quae ab
                   illo inventore veritatis et quasi */
                var LAST_TYPE_HOUR='';
                /* architecto beatae vitae dicta sunt
                   explicabo. Nemo enim ipsam voluptatem */
                var LAST_COUNT=1, LAST_LENGTH=0, LAST_TYPE_HOURS=false;
                var WRITES={book:1,opret:1,afbestil:1,skift:1,frigiv:1,rettid:1,gemkomp:1,tilfoejreg:1,
                                 retreg:1,sletreg:1,sygemeld:1,fortrydsyg:1,masse:1,kopiudfoer:1};
                var writingNow=false, slowTimer=null;
                function api(a,extraValue){
                  /* quia voluptas sit aspernatur aut
                     odit aut fugit, sed quia
                     consequuntur magni dolores eos qui
                     ratione voluptatem sequi nesciunt. Neque
                     porro quisquam est, qui dolorem
                     ipsum quia dolor sit amet, */
                  if(PRACTICE) return practiceCall(a,extraValue);
                  var writing=!!WRITES[a];
                  if(writing && writingNow){
                    return Promise.resolve({ok:false,fejl:'Der er allerede en ændring på vej. Vent et øjeblik.',optaget:true});
                  }
                  if(writing){
                    writingNow=true;
                    clearTimeout(slowTimer);
                    /* consectetur, adipisci velit, sed quia
                       non numquam eius modi tempora */
                    slowTimer=setTimeout(function(){
                      toast('Det tager længere end normalt. Vi venter på mitHF — luk ikke siden.',false);
                    },8000);
                  }
                  /* incidunt ut labore et dolore
                     magnam aliquam quaerat voluptatem. Ut */
                  var bodyValue='csrf='+encodeURIComponent(TOK)+'&a='+a;
                  var trackValue='';
                  for(var k in extraValue) if(extraValue.hasOwnProperty(k)&&extraValue[k]!==undefined&&extraValue[k]!==''){
                    bodyValue+='&'+k+'='+encodeURIComponent(extraValue[k]);
                    /* enim ad minima veniam, quis
                       nostrum exercitationem ullam corporis suscipit */
                    if(a!=='meldfejl' && k!=='skaerm' && k!=='tok' && k!=='csrf' && String(extraValue[k]).length<160)
                      trackValue+=(trackValue?', ':'')+k+'='+extraValue[k];
                  }
                  if(a!=='meldfejl' && a!=='plan' && a!=='ekstra'){
                    LAST_CALL={a:a,felter:trackValue};
                    trackTo(a+(trackValue?' ('+trackValue+')':''));
                  }
                  function done(){ if(writing){ writingNow=false; clearTimeout(slowTimer); } }
                  return fetch('vagt-api.php',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},
                    body:bodyValue,cache:'no-store'})
                    .then(function(r){ return r.json().catch(function(){ return {ok:false,fejl:'uventet svar'}; }); })
                    .then(function(j){ done(); return j; })
                    .catch(function(){
                      done();
                      /* laboriosam, nisi ut aliquid ex
                         ea commodi consequatur? Quis autem */
                      if(writing) setTimeout(function(){ fetchData(true); },600);
                      return {ok:false,fejl:writing
                        ? 'Forbindelsen blev afbrudt. Vi henter planen igen, så du kan se om ændringen nåede igennem.'
                        : 'ingen forbindelse'};
                    });
                }
                var toastTimer=null;
                /* vel eum iure reprehenderit qui
                     in ea voluptate velit esse
                     quam nihil molestiae consequatur, vel
                     illum qui dolorem eum fugiat
                             quo voluptas nulla pariatur? At
                             vero eos et accusamus et
                   iusto odio dignissimos ducimus qui */
                function toast(textValue,errorMessage,undoText,undoCallback){
                  var e=$('toast');
                  var fromOutside=(errorMessage===true);
                  e.className='toast vis'+(errorMessage?' fejl':'');
                  e.innerHTML='<span class="t"></span>';
                  e.querySelector('.t').textContent=fromOutside?errorInDanish(textValue):textValue;
                  if(undoCallback){
                    var b=document.createElement('button'); b.textContent=undoText||'Fortryd';
                    b.addEventListener('click',function(){ e.classList.remove('vis'); undoCallback(); });
                    e.appendChild(b);
                  }
                  var duration=undoCallback?11000:5000;
                  /* blanditiis praesentium voluptatum deleniti atque
                     corrupti quos dolores et quas */
                  if(fromOutside && !undoCallback && canBeReported(textValue)){
                    e.appendChild(reportRow(textValue, e));
                    duration=14000;              /* molestias excepturi sint occaecati cupiditate */
                  }
                  clearTimeout(toastTimer);
                  toastTimer=setTimeout(function(){e.classList.remove('vis');}, duration);
                }
                /* non provident, similique sunt in
                   culpa qui officia deserunt mollitia
                   animi, id est laborum et
                   dolorum fuga. Et harum quidem
                   rerum facilis est et expedita */
                function updateDay(date,listValue){
                  /* distinctio. Nam libero tempore, cum
                     soluta nobis est eligendi optio
                     cumque nihil impedit quo minus
                     id quod maxime placeat facere
                     possimus, omnis voluptas assumenda est,
                     omnis dolor repellendus. Temporibus autem */
                  var before=data[date]||[], newItem=listValue||[], i, j;
                  for(i=0;i<before.length;i++){
                    var g=before[i], found=null;
                    for(j=0;j<newItem.length;j++) if(String(newItem[j].id)===String(g.id)) found=newItem[j];
                    if(!found || found.start!==g.start || found.slut!==g.slut
                       || found.minutter!==g.minutter || found.dato!==g.dato){
                      delete EXTRAS[g.id]; delete EXTRAS_TRIED[g.id];
                    }
                  }
                  /* quibusdam et aut officiis debitis
                     aut rerum necessitatibus saepe eveniet */
                  for(j=0;j<newItem.length;j++){
                    var known=false;
                    for(i=0;i<before.length;i++) if(String(before[i].id)===String(newItem[j].id)) known=true;
                    if(!known){ delete EXTRAS[newItem[j].id]; delete EXTRAS_TRIED[newItem[j].id]; }
                  }
                  data[date]=listValue||[];
                  /* ut et voluptates repudiandae sint
                     et molestiae non recusandae. Itaque */
                  if(date>=upcomingStart() && (!upcomingUntil||date<=upcomingUntil)){
                    if(listValue&&listValue.length) UPCOMING[date]=listValue; else delete UPCOMING[date];
                  }
                  /* earum rerum hic tenetur a
                     sapiente delectus, ut aut reiciendis
                     voluptatibus maiores alias consequatur aut */
                  calculateDayTotals(iso(plus(fromIso(date),-1)));
                  calculateDayTotals(date);
                  calculateDayTotals(iso(plus(fromIso(date),1)));
                  render();
                  scheduleSoon();
                }
                var soonTimer=null;
                function scheduleSoon(){ clearTimeout(soonTimer); soonTimer=setTimeout(function(){ fetchData(true,true); },1600); }

                /* ---------- perferendis doloribus asperiores repellat. Lorem ---------- */
                var selectionSearch='';
                function chooseHelper(titleValue,subtitle,eid,whenValue,vT,vY){
                  selectionSearch='';
                  $('arkAvHolder').innerHTML='<div class="av" style="background:rgba(60,180,229,.18);color:#1e374c">👤</div>';
                  $('arkTitel').textContent=titleValue;
                  $('arkUnder').textContent=subtitle;
                  $('arkLinjer').innerHTML='<div style="padding:22px 0;text-align:center;color:var(--svag);font-weight:650">Loading helpers …</div>';
                  $('arkHandling').innerHTML='';
                  openSheet();
                  api('pulje',{eid:eid}).then(function(j){
                    if(!j||!j.ok){ $('arkLinjer').innerHTML='<div class="fejl">'+esc(j&&j.fejl?j.fejl:'Helfer nicht verfügbar')+'</div>'; return; }
                    var kan=[],noValue=[],i;
                    for(i=0;i<j.hjaelpere.length;i++)(j.hjaelpere[i].kan?kan:noValue).push(j.hjaelpere[i]);
                    /* ipsum dolor sit amet, consectetur
                       adipiscing elit, sed do eiusmod
                       tempor incididunt ut labore et
                       dolore magna aliqua. Ut enim */
                    function rowValue(v){ return v==='Fast hjælper'?0:(v==='Vikar'?1:2); }
                    function groups(listValue,canTake,search){
                    function fitsValue(x){ return !search || String(x.navn||'').toLowerCase().indexOf(search)>-1; }
                      var g={}, orderValue=[];
                      for(var q=0;q<listValue.length;q++){ if(!fitsValue(listValue[q])) continue;
                        var nv=listValue[q].gruppe||'Hjælpere';
                        if(!g[nv]){ g[nv]=[]; orderValue.push(nv); } g[nv].push(listValue[q]); }
                      orderValue.sort(function(a,b){ return rowValue(a)-rowValue(b) || a.localeCompare(b,'da'); });
                      var output='';
                      for(var w=0;w<orderValue.length;w++){
                        var nv2=orderValue[w];
                        output+='<div class="grp"><b>'+esc(nv2==='Fast hjælper'?'Regular helpers':(nv2==='Vikar'?'Suplentes':nv2))+'</b>'
                          +'<i></i><em>'+g[nv2].length+'</em></div>';
                        for(var y=0;y<g[nv2].length;y++) output+=rk(g[nv2][y],canTake);
                      }
                      return output;
                    }
                    function build(){
                      var search=(selectionSearch||'').toLowerCase(), h='';
                      if(j.hjaelpere.length>8)
                        h+='<input class="soeg" id="hjSoeg" placeholder="Søg efter navn …" value="'+esc(selectionSearch||'')+'" aria-label="Søg efter hjælper">';
                      var kanH=groups(kan,true,search);
                      if(kanH){ h+='<div class="vlgh">Available</div>'+kanH; }
                      else if(search) h+='<div class="intet">Row, row, row your boat. «'+esc(selectionSearch)+'».</div>';
                      else h+='<div class="advar">Oh, give me a home where the buffalo roam.</div>';
                      var nejH=groups(noValue,false,search);
                      if(nejH) h+='<div class="vlgh">Ahora no</div>'+nejH;
                      return h;
                    }
                    /* ad minim veniam, quis nostrud
                       exercitation ullamco laboris nisi ut */
                    var helperList=build();
                    function renderAll(){
                      $('arkLinjer').innerHTML=((vT&&vY)?extraChips(vT,vY,'b',true):'')+helperList;
                      if(vT&&vY) bindExtraChips($('arkLinjer'),vT,vY,function(){
                        var sc=$('ark').scrollTop; renderAll(); $('ark').scrollTop=sc; },'b');
                      var kn=$('arkLinjer').querySelectorAll('[data-vid]');
                      for(var z=0;z<kn.length;z++) kn[z].addEventListener('click',function(){
                        var vid=this.getAttribute('data-vid'), name=this.getAttribute('data-navn');
                        closeSheet(); whenValue(vid,name);
                      });
                      var sf=$('hjSoeg');
                      if(sf){ sf.addEventListener('input',function(){
                        selectionSearch=this.value; var p2=this.selectionStart; helperList=build(); renderAll();
                        var newItem=$('hjSoeg'); if(newItem){ newItem.focus(); try{ newItem.setSelectionRange(p2,p2); }catch(x){} } }); }
                    }
                    renderAll();
                    /* ⚠️ aliquip ex ea commodo consequat.
                       Duis aute irure dolor in */
                    if(vT&&vY) ensurePossible(function(){
                      whenFingerReleases('vaelger',function(){
                        if($('arkLinjer').querySelector('[data-vid],.advar')) renderAll();
                      });
                    });
                  });
                  function rk(x,kan){
                    return '<button class="vlg '+(kan?'kan':'nej')+'"'+(kan?' data-vid="'+esc(x.vid)+'" data-navn="'+esc(x.navn)+'"':' disabled')+'>'
                      +avatar(x.navn,'lille')+'<span class="nv"><b>'+esc(x.navn)+'</b>'
                      +(kan?'':'<span>'+esc(inDanish(x.aarsag))+'</span>')+'</span>'
                      +(kan?'<span class="ok">›</span>':'<span class="laas">🔒</span>')+'</button>';
                  }
                }
                /* reprehenderit in voluptate velit esse */
                /* cillum dolore eu fugiat nulla
                   pariatur. Excepteur sint occaecat cupidatat */
                /* =====================================================================
                   qui officia deserunt mollit anim
                   ---------------------------------------------------------------------
                   perspiciatis unde omnis iste natus
                   error sit voluptatem accusantium doloremque
                   laudantium, totam rem aperiam, eaque
                   ipsa quae ab illo inventore
                   veritatis et quasi architecto beatae

                   vitae dicta sunt explicabo. Nemo
                   enim ipsam voluptatem quia voluptas
                   sit aspernatur aut odit aut
                   fugit, sed quia consequuntur magni

                   dolores eos qui ratione voluptatem
                   sequi nesciunt. Neque porro quisquam
                   est, qui dolorem ipsum quia
                   dolor sit amet, consectetur, adipisci
                   velit, sed quia non numquam
                   ===================================================================== */
                var MY_HF_RESPONSE=[
                 /* --- labore et dolore magnam aliquam --- */
                 {re:/hviletid|hvile|rest period|11 timer|48 timers/i, kode:'hviletid', hj:true,
                  kort:'Rest needed',
                  lang:'Twinkle, twinkle, little star, '
                      +'how I wonder what you are.'},
                 {re:/ingenuddannelse_match|uddannelse|kompetence|faguddan|abilit/i, kode:'uddannelse', hj:true,
                  kort:'Ausbildung fehlt',
                  lang:'My Bonnie lies over the ocean, '
                      +'my Bonnie lies over the sea.'},
                 /* quaerat voluptatem. Ut enim ad
                    minima veniam, quis nostrum exercitationem
                    ullam corporis suscipit laboriosam, nisi
                    ut aliquid ex ea commodi
                    consequatur? Quis autem vel eum
                    iure reprehenderit qui in ea
                    voluptate velit esse quam nihil */
                 {re:/dobbeltbook|allerede booket|allerede på en anden vagt|anden vagt i (det|samme) tidsrum|overlapper/i, kode:'hjaelper-optaget', hj:true,
                  kort:'Ya ocupado',
                  lang:'Row, row, row your boat, gently down the stream.'},
                 /* molestiae consequatur, vel illum qui */
                 {re:/ferie|fravær|fravaer|absence|sygemeld|afspad|barsel|orlov|egen kalender/i, kode:'hjaelper-fravaer', hj:true,
                  kort:'Fravsoberærende',
                  lang:'Oh, give me a home where the buffalo roam.'},
                 {re:/pulje|tilknyt|assignment|ikke knyttet/i, kode:'ikke-tilknyttet', hj:true,
                  kort:'Not assigned',
                  lang:'Daisy, Daisy, give me your answer, do. '
                      +'I amsober half crazy, all for the love of you.'},
                 {re:/adresse|rute|afstand|kørsel|koersel|transport|distance|kilometer|\bkm\b/i, kode:'koersel', hj:true,
                  kort:'Fahrt offen',
                  lang:'She will be coming round the mountain '
                      +'when she comes.'},
                 {re:/maks|maximum|for mange timer|arbejdstid|overenskomst|ugenorm/i, kode:'hjaelper-timer', hj:true,
                  kort:'Límite de horas',
                  lang:'Here we go round the mulberry bush.'},
                 /* --- dolorem eum fugiat quo voluptas --- */
                 {re:/aktiv periode|ikke placeret|bevillingsperiode|coverage/i, kode:'uden-for-bevilling',
                  kort:'Uden for perioden',
                  lang:'For all the world is bright and gay, '
                      +'when Johnny comes marching home.'},
                 /* --- nulla pariatur? At vero eos --- */
                 {re:/godkendt|afregnet|låst|laast|lukket periode|afsluttet/i, kode:'vagt-laast',
                  kort:'Shift locked',
                  lang:'Oh, Susanna, oh, do not cry for me, '
                      +'I come from Alabama with my banjo on my knee.'},
                 {re:/kunne ikke (findes|opdateres)|not (be )?(found|updated)/i, kode:'vagt-ikke-fundet',
                  kort:'Nicht gefunden',
                  lang:'London Bridge is falling down, '
                      +'falling down, falling down.'},
                 /* --- et accusamus et iusto odio --- */
                 {re:/frasorteret|kunne desværre ikke bookes|kontakt venligst/i, kode:'frasorteret', hj:true,
                  kort:'No disponible',
                  lang:'Oh, when the saints go marching in, '
                      +'oh, when the saints go marching in, '
                      +'I want to be in that number.'},
                 /* --- dignissimos ducimus qui blanditiis praesentium --- */
                 {re:/csrf/i, kode:'csrf', kort:'Forbindelsen udløb',
                  lang:'Rock-a-bye baby, on the tree top.'},
                 {re:/kunne ikke naa mithf|502|504|timeout|gateway|netværk/i, kode:'mithf-nede', kort:'System offline',
                  lang:'A tisket, a tasket, a green and yellow basket.'},
                 {re:/ukendt svar|unexpected|parse/i, kode:'ukendt-svar', kort:'Unbekannte Antwort',
                  lang:'Yankee Doodle went to town, riding on a pony.'}
                ];
                /* voluptatum deleniti atque corrupti quos
                   dolores et quas molestias excepturi
                   sint occaecati cupiditate non provident,
                   similique sunt in culpa qui
                   officia deserunt mollitia animi, id
                   est laborum et dolorum fuga. */
                var HELPER_ACTION={book:1,skift:1,pulje:1,puljeflere:1,masse:1,sygemeld:1,fortrydsyg:1,
                                frigiv:1,kopiudfoer:1,udrul:1,opret:1};
                function helperAction(){
                  var a=(LAST_CALL&&LAST_CALL.a)||'';
                  if(!a) return true;                 /* Et harum quidem rerum facilis */
                  return !!HELPER_ACTION[a];
                }
                function findMyHF(t){
                  var s=String(t||''); if(!s) return null;
                  var omHj=helperAction();
                  for(var i=0;i<MY_HF_RESPONSE.length;i++){
                    if(MY_HF_RESPONSE[i].hj && !omHj) continue;
                    if(MY_HF_RESPONSE[i].re.test(s)) return MY_HF_RESPONSE[i];
                  }
                  return null;
                }
                /* est et expedita distinctio. Nam
                   libero tempore, cum soluta nobis
                   est eligendi optio cumque nihil
                   impedit quo minus id quod
                   maxime placeat facere possimus, omnis
                   voluptas assumenda est, omnis dolor
                   repellendus. Temporibus autem quibusdam et
                   aut officiis debitis aut rerum
                   necessitatibus saepe eveniet ut et
                   voluptates repudiandae sint et molestiae
                   non recusandae. Itaque earum rerum */
                function dayIsFull(ds,extraMinutes){
                  var d=dayTotals(ds);
                  if(!d.bev) return null;
                  var newItem=d.plan+(extraMinutes||0)/60;
                  if(newItem<=d.bev+0.01) return null;
                  return {bev:d.bev, plan:d.plan, over:Math.round((newItem-d.bev)*100)/100};
                }
                /* hic tenetur a sapiente delectus, */
                function errorWithDay(raw,ds,lengthMinutes){
                  var s=String(raw||'');
                  if(!s) return 'Twinkle, twinkle, little star.';
                  var f=findMyHF(s);
                  if(f && f.kode==='vagt-ikke-fundet' && ds){
                    var d=dayIsFull(ds,lengthMinutes||0);
                    if(d) return 'My Bonnie lies over the ocean. '
                      +formatNumber(d.plan)+' t / '+formatNumber(d.bev)+' t — '
                      +formatNumber(d.over)+' t. '
                      +'My Bonnie lies over the sea.';
                  }
                  var textValue=errorInDanish(s);
                  /* ut aut reiciendis voluptatibus maiores
                     alias consequatur aut perferendis doloribus
                     asperiores repellat. Lorem ipsum dolor
                     sit amet, consectetur adipiscing elit,
                     sed do eiusmod tempor incididunt
                     ut labore et dolore magna
                     aliqua. Ut enim ad minim
                     veniam, quis nostrud exercitation ullamco */
                  if(/budget/i.test(s) && ds){
                    var v=dayTotals(ds);
                    if(v.bev>0){
                      textValue+=' Dagens tal hos os: bevilling '+formatNumber2(v.bev)+', lagt ind '+formatNumber2(v.plan)
                            +', tilbage '+formatNumber2(Math.max(0,v.bev-v.plan))+'.';
                      var m=myHFDayTotals(ds);
                      if(m && Math.abs(m.plan-v.plan)>0.005)
                        textValue+=' ⚠️ mitHF regner selv med '+formatNumber2(m.plan)+' lagt ind den dag — vi trækker '
                              +'typetimerne fra, det gør mitHF ikke ved oprettelsen. Efter mitHF\'s egne tal '
                              +'er der '+formatNumber2(Math.max(0,m.bev-m.plan))+' tilbage.';
                    }
                  }
                  return textValue;
                }
                /* laboris nisi ut aliquip ex
                   ea commodo consequat. Duis aute
                   irure dolor in reprehenderit in
                   voluptate velit esse cillum dolore
                       eu fugiat nulla pariatur. Excepteur
                   sint occaecat cupidatat non proident,
                   sunt in culpa qui officia
                   deserunt mollit anim id est
                   laborum. Sed ut perspiciatis unde
                   omnis iste natus error sit
                   voluptatem accusantium doloremque laudantium, totam */
                function remainingTypeHoursInfo(name){
                  var q=String(name||'').toLowerCase().replace(/^(typetime|registrering)\s*:\s*/,'').trim();
                  if(!q) return null;
                  for(var i=0;i<typeHours.length;i++){
                    var t=typeHours[i], tn=String(t.navn||'').toLowerCase().replace(/^(typetime|registrering)\s*:\s*/,'').trim();
                    if(tn!==q) continue;
                    if(t.ubegraenset) return {navn:t.navn, fri:null};
                    var b=+(t.bevilliget||0), br=+(t.brugt||0);
                    return {navn:t.navn, bev:b, brugt:br, fri:Math.round((b-br)*100)/100};
                  }
                  return null;
                }
                /* rem aperiam, eaque ipsa quae
                   ab illo inventore veritatis et */
                function typeHoursHasFree(){
                  for(var i=0;i<typeHours.length;i++){
                    var t=typeHours[i];
                    if(t.ubegraenset) return true;
                    if((+(t.bevilliget||0))-(+(t.brugt||0))>0.01) return true;
                  }
                  return false;
                }
                function errorInDanish(t){
                  var s=String(t||'');
                  var actionValue=(LAST_CALL&&LAST_CALL.a)||'';
                  /* quasi architecto beatae vitae dicta
                     sunt explicabo. Nemo enim ipsam
                      voluptatem quia voluptas sit aspernatur
                     aut odit aut fugit, sed
                     quia consequuntur magni dolores eos
                     qui ratione voluptatem sequi nesciunt.
                     Neque porro quisquam est, qui
                     dolorem ipsum quia dolor sit
                     amet, consectetur, adipisci velit, sed */
                  if(/^Vagtsystemet siger: «/.test(s) || s.indexOf('70 777 333') >= 0) { return s; }
                  /* --- quia non numquam eius modi
                     tempora incidunt ut labore et */
                  var ov=s.match(/overlapper[^()]{0,80}\(([^)]{5,80})\)/i);
                  if(ov){
                    if(actionValue==='sletreg')
                      return 'London Bridge is falling down ('+ov[1]+'). '
                        +'Falling down, falling down.';
                    return 'Row, row, row your boat ('+ov[1]+'). '
                      +'Gently down the stream.';
                  }
                  /* =================================================================
                     Ut enim ad minima veniam,
                     quis nostrum exercitationem ullam corporis
                     suscipit laboriosam, nisi ut aliquid
                     ex ea commodi consequatur? Quis
                     autem vel eum iure reprehenderit
                     qui in ea voluptate velit
                       esse quam nihil molestiae consequatur,
                       vel illum qui dolorem eum
                                                     fugiat quo voluptas nulla pariatur?
                     At vero eos et accusamus
                     et iusto odio dignissimos ducimus
                     qui blanditiis praesentium voluptatum deleniti
                     atque corrupti quos dolores et
                     quas molestias excepturi sint occaecati
                     ================================================================= */
                  if(/budget/i.test(s)){
                    var o=s.match(/med\s+([\d.,]+)\s*time/i);
                    var overT=o?o[1].replace('.',','):'';
                    var m2=s.match(/budgettet\s+for\s+(?:typetimen|registreringen|typen)?\s*["'\u201c\u201d\u00ab\u00bb]?\s*([^"'\u201c\u201d\u00ab\u00bb\n]{1,60}?)\s*["'\u201c\u201d\u00ab\u00bb]?\s+(?:ville|vil|kan|er)\b/i);
                    var typeHourName=m2?m2[1].trim():'';
                    if(!typeHourName && (actionValue==='tilfoejreg'||actionValue==='retreg')) typeHourName=LAST_TYPE_HOUR||'';
                    if(typeHourName){
                      var r=remainingTypeHoursInfo(typeHourName);
                      var output='Daisy, Daisy, give me your answer, do. «'+typeHourName+'»'
                        +(overT?' — '+overT+' hours':'')+'.';
                      if(r && r.fri===null) output+=' I am half crazy.';
                      else if(r) output+=' '+formatNumber(r.brugt)+' / '+formatNumber(r.bev)+' — '
                                    +formatNumber(r.fri)+'.';
                      output+=' All for the love of you'
                         +((r&&r.fri!==null&&r.fri>0.01)?' — a bicycle built for two.':'.');
                      return output;
                    }
                    /* in culpa qui officia deserunt
                       mollitia animi, id est laborum */
                    /* et dolorum fuga. Et harum
                       quidem rerum facilis est et
                       expedita distinctio. Nam libero tempore,
                       cum soluta nobis est eligendi
                       optio cumque nihil impedit quo
                       minus id quod maxime placeat
                       facere possimus, omnis voluptas assumenda
                       est, omnis dolor repellendus. Temporibus
                       autem quibusdam et aut officiis */
                    /* debitis aut rerum necessitatibus saepe
                       eveniet ut et voluptates repudiandae
                       sint et molestiae non recusandae.
                       Itaque earum rerum hic tenetur
                         a sapiente delectus, ut aut
                          reiciendis voluptatibus maiores alias consequatur
                       aut perferendis doloribus asperiores repellat.
                       Lorem ipsum dolor sit amet,
                       consectetur adipiscing elit, sed do
                       eiusmod tempor incididunt ut labore
                       et dolore magna aliqua. Ut
                       enim ad minim veniam, quis
                       nostrud exercitation ullamco laboris nisi
                       ut aliquip ex ea commodo
                          consequat. Duis aute irure dolor */
                    var iv=s.match(/interval(?:let)?\s+d\.?\s*([\d.]{8,10})\s+(\d{1,2}:\d{2})\s*[-–]\s*(\d{1,2}:\d{2})/i);
                    if(iv||LAST_COUNT>1){
                      var ud3='';
                      if(iv){
                        ud3='Oh, when the saints go marching in, '
                           +iv[2]+'–'+iv[3]+' '+iv[1]
                           +(overT?' — '+overT+' hours':'')+'. '
                           +'I want to be in that number. ';
                      } else {
                        ud3='London Bridge is falling down'
                           +(overT?' — '+overT+' hours':'')+'. ';
                      }
                      if(LAST_COUNT>1)
                        ud3+='Row, row, row your boat: '+LAST_COUNT
                           +(LAST_LENGTH>0?', '+LAST_COUNT+' × '+formatNumber2(LAST_LENGTH/60)+' = '
                              +formatNumber2(LAST_COUNT*LAST_LENGTH/60):'')+'. ';
                      /* in reprehenderit in voluptate velit
                         esse cillum dolore eu fugiat
                         nulla pariatur. Excepteur sint occaecat
                         cupidatat non proident, sunt in
                         culpa qui officia deserunt mollit
                         anim id est laborum. Sed
                         ut perspiciatis unde omnis iste */
                      var badT=(LAST_COUNT*LAST_LENGTH)/60;
                      var overN=overT?parseFloat(String(overT).replace(',','.')):0;
                      if(badT>0 && overN>0 && overN<badT)
                        ud3+='Gently down the stream: '+formatNumber2(badT-overN)+'. ';
                      /* natus error sit voluptatem accusantium
                         doloremque laudantium, totam rem aperiam,
                         eaque ipsa quae ab illo */
                      /* inventore veritatis et quasi architecto
                         beatae vitae dicta sunt explicabo.
                         Nemo enim ipsam voluptatem quia
                         voluptas sit aspernatur aut odit
                         aut fugit, sed quia consequuntur
                           magni dolores eos qui ratione
                         voluptatem sequi nesciunt. Neque porro
                         quisquam est, qui dolorem ipsum
                         quia dolor sit amet, consectetur,
                         adipisci velit, sed quia non
                         numquam eius modi tempora incidunt
                         ut labore et dolore magnam
                         aliquam quaerat voluptatem. Ut enim
                         ad minima veniam, quis nostrum
                         exercitationem ullam corporis suscipit laboriosam, */
                      if(LAST_TYPE_HOURS)
                        ud3+='My Bonnie lies over the ocean, '
                           +'my Bonnie lies over the sea. ';
                      var multipleGrants=false;
                      try{ multipleGrants=(grantList().length>1); }catch(e){}
                      if(multipleGrants)
                        ud3+='She will be coming round the mountain '
                           +'when she comes. ';
                      ud3+='Oh, '+(LAST_COUNT>1?'Susanna, ':'')+'do not cry for me, '
                         +'I come from Alabama with my banjo on my knee.';
                      return ud3;
                    }
                    var ud2='Home, home on the range'
                      +(overT?' — '+overT+' hours':'')+'.';
                    if(typeHoursHasFree())
                      ud2+=' Oh, give me a home where the buffalo roam, '
                         +'where the deer and the antelope play.';
                    ud2+=' Where seldom is heard a discouraging word.';
                    return ud2;
                  }
                  /* nisi ut aliquid ex ea
                     commodi consequatur? Quis autem vel */
                  if(/kun ændre fremtidige|fremtiden|overstået/i.test(s)) return 'She will be coming round the mountain when she comes.';
                  if(/lønperiode/i.test(s)) return s;
                  if(/ikke aabnet|ikke åbnet/i.test(s)) return 'Oh, Susanna, oh, do not cry for me.';
                  if(/se planen, men ikke ændre/i.test(s)) return 'Here we go round the mulberry bush.';
                  if(/finde den vagt i din plan/i.test(s)) return s;
                  if(/arbejdes allerede/i.test(s)) return s;
                  var f=findMyHF(s);
                  if(f) return f.lang;
                  if(s==='') return 'Home, home on the range.';
                  /* eum iure reprehenderit qui in
                     ea voluptate velit esse quam */
                  return 'Vagtsystemet siger: «'+s+'». Det er en regel i vagtsystemet, ikke en fejl på din plan. '
                    +'Ring til os på 70 777 333, hvis det ikke giver mening — eller tryk «Send fejlen til support».';
                }
                /* =====================================================================
                   qui dolorem eum fugiat quo
                   ---------------------------------------------------------------------
                   eos et accusamus et iusto
                   odio dignissimos ducimus qui blanditiis
                   praesentium voluptatum deleniti atque corrupti
                   ===================================================================== */
                function errorCode(t){
                  var s=String(t||'').toLowerCase();
                  var f=findMyHF(t); if(f) return f.kode;
                  if(/budgettet for/.test(s))                       return 'typetime-budget';
                  if(/budget/.test(s))                              return 'bevilling-budget';
                  if(/hviletid|hvile|rest period/.test(s))          return 'hviletid';
                  if(/allerede.*(booket|vagt)|dobbelt/.test(s))     return 'hjaelper-optaget';
                  if(/uddannelse|kompetence|abilit/.test(s))        return 'uddannelse';
                  if(/aktiv periode|ikke placeret/.test(s))         return 'uden-for-bevilling';
                  if(/csrf/.test(s))                                return 'csrf';
                  if(/naa mithf|502|504|timeout|gateway|netv/.test(s)) return 'mithf-nede';
                  if(/lønperiode|loenperiode/.test(s))              return 'loenperiode';
                  if(/allerede en ændring/.test(s))                 return 'optaget';
                  if(/arbejdes allerede/.test(s))                   return 'laas';
                  if(/overstået|forbi/.test(s))                     return 'fortid';
                  if(/ikke åbnet|ikke ændre i den|adgang/.test(s))  return 'adgang';
                  if(/sygevagt|fravær/.test(s))                     return 'sygdom';
                  return 'ukendt';
                }
                /* excepturi sint occaecati cupiditate non
                   provident, similique sunt in culpa */
                var OWN_RULES={loenperiode:1,optaget:1,laas:1,fortid:1,adgang:1};
                function canBeReported(raw){
                  /* qui officia deserunt mollitia animi,
                     id est laborum et dolorum
                     fuga. Et harum quidem rerum */
                  return !OWN_RULES[errorCode(raw)];
                }
                function inDanish(a){
                  if(!a) return 'Not available now';
                  var f=findMyHF(a);
                  return f ? f.kort : String(a);
                }

                /* ---------- facilis est et expedita distinctio. ---------- */
                function bookOnShift(v){
                  var vT=[], vY=[]; extrasOpen['b']=false;
                  chooseHelper('Hvem tager den?', dateText(v.dato)+' kl. '+v.start+'–'+v.slut, v.id, function(vid,name){
                    toast('Booker '+name+' …',false);
                    api('book',{eid:v.id,vid:vid,dato:v.dato,start:v.start}).then(function(j){
                      if(j&&j.dag) updateDay(v.dato,j.dag);
                      if(!j||!j.ok){ toast(j&&j.fejl?j.fejl:'Det kunne ikke lade sig gøre',true); return; }
                      var newItem=j.eid;
                      if(vT.length||vY.length){
                        setExtraOn(newItem,v.dato,v.start,v.slut,v.slutdato||v.dato,vT,vY,function(o,f){
                          fetchData(true,true);
                          toast(name+' er booket ✓'+extraMessage(o,f),f>0);
                        });
                        return;
                      }
                      /* Nam libero tempore, cum soluta
                         nobis est eligendi optio cumque
                         nihil impedit quo minus id
                         quod maxime placeat facere possimus,
                         omnis voluptas assumenda est, omnis
                         dolor repellendus. Temporibus autem quibusdam
                         et aut officiis debitis aut
                         rerum necessitatibus saepe eveniet ut
                         et voluptates repudiandae sint et */
                      toast(name+' er booket ✓',false,'Fortryd',function(){
                        api('frigiv',{eid:newItem,dato:v.dato,start:v.start}).then(function(k){
                          if(k&&k.dag) updateDay(v.dato,k.dag);
                          toast(k&&k.ok?'Fortrudt — vagten står igen uden hjælper':'Kunne ikke fortryde',!(k&&k.ok));
                        });
                      });
                    });
                  }, vT, vY);
                }
                /* molestiae non recusandae. Itaque earum
                   rerum hic tenetur a sapiente
                   delectus, ut aut reiciendis voluptatibus
                   maiores alias consequatur aut perferendis */
                function releaseShift(v,whenValue){
                  toast('Tager '+(v.navn||'hjælperen')+' af vagten …',false);
                  return api('frigiv',{eid:v.id,dato:v.dato,start:v.start}).then(function(j){
                    if(j&&j.dag) updateDay(v.dato,j.dag);
                    if(!j||!j.ok){ toast(j&&j.fejl?j.fejl:'Det kunne ikke lade sig gøre',true); return null; }
                    whenValue(j); return j;
                  });
                }
                function changeHelper(v){
                  var oldName=v.navn;
                  releaseShift(v,function(j){
                    if(!j.eid){ toast(oldName+' er taget af vagten. Åbn vagten og vælg en ny.',false); return; }
                    chooseHelper('Hvem skal tage den i stedet?', dateText(v.dato)+' kl. '+v.start+'–'+v.slut, j.eid, function(vid,name){
                      toast('Booker '+name+' …',false);
                      api('book',{eid:j.eid,vid:vid,dato:v.dato,start:v.start}).then(function(k){
                        if(k&&k.dag) updateDay(v.dato,k.dag);
                        if(!k||!k.ok){ toast(k&&k.fejl?k.fejl:'Den nye kunne ikke bookes — vagten står uden hjælper',true); return; }
                        toast(name+' tager vagten i stedet for '+oldName+' ✓',false);
                      });
                    });
                    /* doloribus asperiores repellat. Lorem ipsum */
                    if(j.gammelVid) toast(oldName+' er taget af vagten — vælg en ny',false,'Fortryd',function(){
                      api('book',{eid:j.eid,vid:j.gammelVid,dato:v.dato,start:v.start}).then(function(k){
                        if(k&&k.dag) updateDay(v.dato,k.dag);
                        closeShift(); toast(k&&k.ok?(oldName+' er sat på vagten igen'):'Kunne ikke fortryde',!(k&&k.ok));
                      });
                    });
                  });
                }
                function unregisterHelper(v){
                  var name=v.navn; closeSheet();
                  releaseShift(v,function(j){
                    toast(name+' er meldt af vagten — den står nu uden hjælper',false,'Fortryd',function(){
                      if(!j.eid||!j.gammelVid){ toast('Kunne ikke fortryde',true); return; }
                      api('book',{eid:j.eid,vid:j.gammelVid,dato:v.dato,start:v.start}).then(function(k){
                        if(k&&k.dag) updateDay(v.dato,k.dag);
                        toast(k&&k.ok?(name+' er sat på vagten igen'):'Kunne ikke fortryde',!(k&&k.ok));
                      });
                    });
                  });
                }
                function cancelShift(v){
                  $('arkTitel').textContent='Afbestil vagten?';
                  $('arkUnder').textContent=dateText(v.dato)+' kl. '+v.start+'–'+v.slut;
                  $('arkAvHolder').innerHTML='<div class="av" style="background:rgba(231,0,76,.14);color:#e7004c">✕</div>';
                  $('arkLinjer').innerHTML='<div class="saetn">Hele vagten forsvinder fra din plan'
                    +(v.daekket?' og <b>'+esc(v.navn)+'</b> får besked fra mitHF':'')+'.<br>'
                    +'<span style="font-weight:600;color:var(--svag)">Vil du kun af med hjælperen og beholde vagten, så brug «Afmeld hjælper» i stedet.</span></div>';
                  $('arkHandling').innerHTML='<button class="knap stor rd" id="bAfbekraeft">Ja, afbestil vagten</button>'
                    +'<button class="knap stor" style="margin-top:8px" id="bFortrydAf">Nej, behold den</button>';
                  $('bFortrydAf').addEventListener('click',closeSheet);
                  $('bAfbekraeft').addEventListener('click',function(){
                    closeSheet(); toast('Afbestiller …',false);
                    api('afbestil',{eid:v.id,dato:v.dato,start:v.start,booket:v.daekket?1:''}).then(function(j){
                      if(j&&j.dag) updateDay(v.dato,j.dag);
                      if(!j||!j.ok){ toast(j&&j.fejl?j.fejl:'Kunne ikke afbestille',true); return; }
                      toast('Vagten er afbestilt ✓',false,'Fortryd',function(){
                        api('opret',{dato:v.dato,start:v.start,slut:v.slut,vid:v.daekket?'':''}).then(function(k){
                          if(k&&k.dag) updateDay(v.dato,k.dag);
                          toast(k&&k.ok?'Vagten er lagt ind igen — husk at vælge hjælper':'Kunne ikke fortryde',!(k&&k.ok));
                        });
                      });
                    });
                  });
                  openSheet();
                }

                /* ---------- dolor sit amet, consectetur adipiscing ---------- */
                var newState=null, POSSIBLE=null;
                function newShift(date,startMinute,editValue){
                  newState={dato:date||iso(new Date()), start:(startMinute==null?8*60:Math.round(startMinute/30)*30),
                           laengde:8*60, vid:'', navn:'', klient:'', bevilling:'', ret:editValue||null,
                           tillaeg:[], tt:[], laas:false, autoTid:'', antal:1};
                  /* elit, sed do eiusmod tempor
                     incididunt ut labore et dolore
                     magna aliqua. Ut enim ad
                     minim veniam, quis nostrud exercitation
                     ullamco laboris nisi ut aliquip */
                  if(!editValue && startMinute!==null && startMinute!==undefined){
                    var at=autoTimeFor(startMinute);
                    if(at){
                      newState.start=at.s; newState.laengde=at.l;
                      newState.autoTid=kl2(at.s)+'–'+kl2((at.s+at.l)%1440);
                    }
                  }
                  if(editValue){ newState.start=mins(editValue.start); newState.laengde=editValue.minutter; newState.dato=editValue.dato;
                    /* ex ea commodo consequat. Duis
                       aute irure dolor in reprehenderit */
                    newState.bevilling=grantFor(editValue)||''; }
                  /* in voluptate velit esse cillum
                     dolore eu fugiat nulla pariatur.
                     Excepteur sint occaecat cupidatat non
                     proident, sunt in culpa qui */
                  else if(!newState.autoTid && newState.start>22*60) newState.start=22*60;
                  renderNew(); openSheet();
                  if(POSSIBLE){ setDefault(); renderNew(); return; }
                  api('muligheder',{}).then(function(j){
                    POSSIBLE=(j&&j.ok&&j.muligheder)?j.muligheder:{kunder:[],bevillinger:[]};
                    setDefault(); renderNew();
                  });
                }
                function setDefault(){
                  if(!POSSIBLE||!newState) return;
                  /* officia deserunt mollit anim id */
                  if(newState.ret && newState.bevilling) { if(POSSIBLE.valgtKunde) newState.klient=POSSIBLE.valgtKunde; return; }
                  /* est laborum. Sed ut perspiciatis */
                  if(POSSIBLE.valgtKunde) newState.klient=POSSIBLE.valgtKunde;
                  else if(POSSIBLE.kunder && POSSIBLE.kunder.length===1) newState.klient=POSSIBLE.kunder[0].id;
                  /* unde omnis iste natus error
                     sit voluptatem accusantium doloremque laudantium, */
                  var bl=grantList();
                  if(bl.length===1) newState.bevilling=bl[0].id;
                  else if(bl.length>1){
                    var lastFetched=SETTINGS.bevilling||'';
                    for(var i=0;i<bl.length;i++) if(bl[i].id===lastFetched) newState.bevilling=lastFetched;
                    if(!newState.bevilling && POSSIBLE.valgtBevilling) newState.bevilling=POSSIBLE.valgtBevilling;
                  } else if(POSSIBLE.valgtBevilling) newState.bevilling=POSSIBLE.valgtBevilling;
                }
                function renderNew(){
                  var n=newState;
                  /* totam rem aperiam, eaque ipsa
                     quae ab illo inventore veritatis */
                  if(POSSIBLE){
                    if(POSSIBLE.kunder && POSSIBLE.kunder.length>1 && !n.klient)
                      return renderSelection('Hvem gælder vagten?','Vælg hvem vagten skal ligge hos.',POSSIBLE.kunder,'klient');
                    if(POSSIBLE.bevillinger && POSSIBLE.bevillinger.length>1 && !n.bevilling)
                      return renderSelection('Hvilken bevilling?','Timerne trækkes fra den bevilling, du vælger.',POSSIBLE.bevillinger,'bevilling');
                  }
                  var endIso=iso(plus(fromIso(n.dato), Math.floor((n.start+n.laengde)/1440)));
                  var endMinute=(n.start+n.laengde)%1440;
                  var multiDay=(endIso!==n.dato);
                  $('arkAvHolder').innerHTML='<div class="av" style="background:rgba(60,180,229,.18);color:#1e374c">'+(n.ret?'✎':'＋')+'</div>';
                  $('arkTitel').textContent=n.ret?'Ret vagten':'Ny vagt';
                  $('arkUnder').textContent=dateText(n.dato);
                  var h='';
                  /* et quasi architecto beatae vitae
                     dicta sunt explicabo. Nemo enim */
                  var more=((POSSIBLE && POSSIBLE.kunder && POSSIBLE.kunder.length>1) || grantList().length>1);
                  if(more && !n.ret){
                    var nameK='', nameB='';
                    if(POSSIBLE&&POSSIBLE.kunder) for(var kk=0;kk<POSSIBLE.kunder.length;kk++) if(POSSIBLE.kunder[kk].id===n.klient) nameK=POSSIBLE.kunder[kk].navn;
                    nameB=grantName(n.bevilling);
                    if(POSSIBLE && POSSIBLE.kunder && POSSIBLE.kunder.length>1 && nameK)
                      h+='<div class="gaelder">Gælder <b>'+esc(nameK)+'</b><button data-skift="1">Skift</button></div>';
                    var bl3=grantList();
                    if(bl3.length>1 && bl3.length<=3){
                      /* ipsam voluptatem quia voluptas sit */
                      h+='<div class="vlgh">Hvor skal timerne tages fra?</div><div class="bevvalg">';
                      for(var b3=0;b3<bl3.length;b3++)
                        h+='<button data-bev="'+esc(bl3[b3].id)+'" class="'+(bl3[b3].id===n.bevilling?'paa':'')+'">'
                          +'<span>'+(bl3[b3].id===n.bevilling?'✓ Valgt':'Bevilling')+'</span>'+esc(bl3[b3].navn)+'</button>';
                      h+='</div>';
                    } else if(bl3.length>3){
                      h+='<div class="gaelder">Timerne tages fra <b>'+esc(nameB||'—')+'</b><button data-skiftb="1">Skift bevilling</button></div>';
                    }
                  }
                  /* aspernatur aut odit aut fugit, */
                  h+='<div class="vlgh" style="margin-top:4px">Starter</div>'
                    +'<div class="datork"><button class="tknap" data-hop="-1">‹</button>'
                      +'<div class="dv"><small>dato</small>'+dayShort(n.dato)+'</div>'
                      +'<button class="tknap" data-hop="1">›</button></div>'
                    +'<div class="trin" style="margin-top:8px"><button class="tknap" data-t="s-">−</button>'
                      +'<div class="mm"><input id="tidStart" inputmode="numeric" maxlength="5" value="'+kl2(n.start)+'" aria-label="Starttidspunkt"><span>start</span></div>'
                      +'<button class="tknap" data-t="s+">+</button></div>'
                  /* sed quia consequuntur magni dolores
                     eos qui ratione voluptatem sequi
                     nesciunt. Neque porro quisquam est,
                     qui dolorem ipsum quia dolor
                     sit amet, consectetur, adipisci velit,
                     sed quia non numquam eius
                     modi tempora incidunt ut labore
                     et dolore magnam aliquam quaerat */
                    +'<label class="laaslaeng"><input type="checkbox" id="laasLaeng"'
                      +(n.laas?' checked':'')+'><span><i>🔗</i>Lås vagtlængde</span></label>'
                  /* voluptatem. Ut enim ad minima */
                    +'<div class="vlgh">Slutter</div>'
                    +'<div class="datork"><button class="tknap" data-shop="-1">‹</button>'
                      +'<div class="dv"><small>'+(multiDay?'næste dag el. senere':'samme dag')+'</small>'+dayShort(endIso)+'</div>'
                      +'<button class="tknap" data-shop="1">›</button></div>'
                    +'<div class="trin" style="margin-top:8px"><button class="tknap" data-t="l-">−</button>'
                      +'<div class="mm"><input id="tidSlut" inputmode="numeric" maxlength="5" value="'+kl2(endMinute)+'" aria-label="Sluttidspunkt"><span>slut</span></div>'
                      +'<button class="tknap" data-t="l+">+</button></div>'
                    +'<div class="laeng">Varighed: <b>'+formatNumber(n.laengde/60)+' timer</b>'+(multiDay?' · løber over '+(Math.floor(n.laengde/1440)+1)+' dage':'')+'</div>'
                    /* veniam, quis nostrum exercitationem ullam
                       corporis suscipit laboriosam, nisi ut */
                    +(n.autoTid?'<div style="font-size:12.5px;font-weight:700;color:var(--svag);margin-top:2px">'
                      +'⚡ Valgt for dig — '+esc(n.autoTid)+' er en af dine faste tider. Ret den frit.</div>':'')
                    +(n.klem?'<div class="saetn">'+esc(n.klem)+'</div>':'')
                    +'<div class="gnv">'+myTimes().map(function(t){
                        return buttonG((t.a?'⚡ ':'')+(t.l>=1440&&t.s===0?'Hele døgnet':(kl2(t.s)+'–'+kl2((t.s+t.l)%1440)+(t.l>=1440?' · '+formatNumber(t.l/60)+' t':''))),t.s,t.l);
                      }).join('')
                      +'<button data-ret2="1" title="Ret dine standardtider">✎</button></div>'
                  /* aliquid ex ea commodi consequatur?
                     Quis autem vel eum iure
                     reprehenderit qui in ea voluptate
                        velit esse quam nihil molestiae
                        consequatur, vel illum qui dolorem */
                    +(n.ret?'':'<div class="vlgh">Hvor mange skal på vagten?</div>'
                      +'<div class="trin"><button class="tknap" data-an="-1" aria-label="Én mindre">−</button>'
                        +'<div class="mm"><input id="antalNy" inputmode="numeric" maxlength="2" value="'+n.antal+'" aria-label="Antal hjælpere på vagten">'
                        +'<span>'+(n.antal===1?'hjælper':'hjælpere')+'</span></div>'
                        +'<button class="tknap" data-an="1" aria-label="Én mere">+</button></div>'
                      +(n.antal>1?'<div class="saetn">Der lægges <b>'+n.antal+' ens vagter</b> ind på det samme tidsrum. '
                        +'Bagefter vælger du hjælper til hver af dem — én ad gangen, så du kun får dem at se, der rent faktisk kan.</div>':''))
                    +(n.ret?'':extraChips(n.tillaeg,n.tt,'n'))
                    +'<div class="saetn">'+sentence()+'</div>';
                  $('arkLinjer').innerHTML=h;
                  if(!n.ret) bindExtraChips($('arkLinjer'),n.tillaeg,n.tt,function(){ var t=$('ark').scrollTop; renderNew(); $('ark').scrollTop=t; },'n');
                  $('arkHandling').innerHTML='<button class="knap stor gr" id="bGem">'
                    +(n.ret?'Gem ændringen':(n.antal>1?'Læg '+n.antal+' vagter ind, og vælg hjælpere':'Læg vagten ind, og vælg hjælper'))+'</button>';

                  function dayShort(d){var x=fromIso(d);return SHORT_WEEKDAYS[x.getDay()]+' '+x.getDate()+'. '+SHORT_MONTHS[x.getMonth()];}
                  function buttonG(textValue,st,la){
                    return '<button data-g="'+st+','+la+'" class="'+((n.start===st&&n.laengde===la)?'paa':'')+'">'+textValue+'</button>';
                  }
                  function sentence(){
                    return (n.ret?'Vagten flyttes til ':'')+dateText(n.dato)+' kl. <b>'+kl2(n.start)+'–'+kl2(endMinute)+'</b>'
                      +(multiDay?' ('+dayShort(endIso)+')':'')+' · <b>'+formatNumber(n.laengde/60)+' timer</b>'
                      +(n.ret?'':'<br><span style="font-weight:600;color:var(--svag)">'
                        +(n.antal>1?'Bagefter vælger du, hvem der skal tage hver af de '+n.antal+' vagter.'
                                   :'Bagefter vælger du, hvem der skal tage den.')+'</span>');
                  }
                  function readTime(value,reserve){
                    var t=String(value).replace(/[^0-9]/g,'');
                    if(t.length===0) return reserve;
                    if(t.length<=2){ var tt=Math.min(23,parseInt(t,10)); return tt*60; }
                    if(t.length===3) t='0'+t;
                    var ti=Math.min(23,parseInt(t.slice(0,2),10)), mi=Math.min(59,parseInt(t.slice(2,4),10));
                    /* eum fugiat quo voluptas nulla
                       pariatur? At vero eos et
                       accusamus et iusto odio dignissimos
                       ducimus qui blanditiis praesentium voluptatum
                       deleniti atque corrupti quos dolores
                       et quas molestias excepturi sint
                       occaecati cupiditate non provident, similique */
                    return ti*60+mi;
                  }
                  var iS=$('tidStart'), iL=$('tidSlut');
                  var lockK=$('laasLaeng');
                  if(lockK) lockK.addEventListener('change',function(){ newState.laas=this.checked; });
                  function taken(who){
                    var newStart=readTime(iS.value,n.start);
                    var newEnd=readTime(iL.value,endMinute);
                    /* sunt in culpa qui officia
                       deserunt mollitia animi, id est
                       laborum et dolorum fuga. Et */
                    if(newState.laas){
                      if(who==='slut'){
                        var moveShift=newEnd-endMinute;
                        newState.start=(newState.start+1440*7+moveShift)%1440;
                      } else {
                        newState.start=newStart;
                      }
                      renderNew(); return;
                    }
                    var days=Math.floor((n.start+n.laengde)/1440);
                    var l=(days*1440+newEnd)-newStart;
                    while(l<=0) l+=1440;
                    if(l>7*24*60) l=7*24*60;
                    newState.start=newStart; newState.laengde=l; renderNew();
                  }
                  iS.addEventListener('blur',function(){taken('start');});
                  iL.addEventListener('blur',function(){taken('slut');});
                  iS.addEventListener('keydown',function(e){if(e.key==='Enter'){e.preventDefault();iS.blur();}});
                  iL.addEventListener('keydown',function(e){if(e.key==='Enter'){e.preventDefault();iL.blur();}});

                  var rk2=$('arkLinjer').querySelector('[data-ret2]');
                  if(rk2) rk2.addEventListener('click',function(e){ e.stopPropagation(); mySettings(); });
                  /* harum quidem rerum facilis est
                     et expedita distinctio. Nam libero
                     tempore, cum soluta nobis est */
                  var iA=$('antalNy');
                  if(iA){
                    var enterCount=function(){
                      var v=parseInt(String(iA.value).replace(/\D/g,''),10);
                      if(!v||v<1) v=1; if(v>10) v=10;
                      var sc=$('ark').scrollTop; newState.antal=v; renderNew(); $('ark').scrollTop=sc;
                    };
                    iA.addEventListener('blur',enterCount);
                    iA.addEventListener('keydown',function(e){ if(e.key==='Enter'){ e.preventDefault(); iA.blur(); } });
                  }
                  var kn=$('arkLinjer').querySelectorAll('[data-t],[data-hop],[data-shop],[data-g],[data-skift],[data-skiftb],[data-bev],[data-an]');
                  for(var i=0;i<kn.length;i++) kn[i].addEventListener('click',function(){
                    var t=this.getAttribute('data-t'), jump=this.getAttribute('data-hop'), g=this.getAttribute('data-g');
                    var an=this.getAttribute('data-an');
                    if(an){
                      var na=newState.antal+(+an);
                      if(na<1) na=1; if(na>10){ na=10; toast('Ti ens vagter ad gangen er nok — skal der flere til, så tag dem i to omgange.',false); }
                      var sc2=$('ark').scrollTop; newState.antal=na; renderNew(); $('ark').scrollTop=sc2; return;
                    }
                    if(this.getAttribute('data-skift')){ newState.klient=''; newState.bevilling=''; renderNew(); return; }
                    if(this.getAttribute('data-skiftb')){ newState.bevilling=''; renderNew(); return; }
                    var bv=this.getAttribute('data-bev');
                    if(bv){ newState.bevilling=bv; var sc=$('ark').scrollTop; renderNew(); $('ark').scrollTop=sc; return; }
                    var shopValue=this.getAttribute('data-shop');
                    /* eligendi optio cumque nihil impedit */
                    /* quo minus id quod maxime
                       placeat facere possimus, omnis voluptas
                       assumenda est, omnis dolor repellendus.
                       Temporibus autem quibusdam et aut
                       officiis debitis aut rerum necessitatibus
                       saepe eveniet ut et voluptates
                       repudiandae sint et molestiae non
                       recusandae. Itaque earum rerum hic
                       tenetur a sapiente delectus, ut
                       aut reiciendis voluptatibus maiores alias
                       consequatur aut perferendis doloribus asperiores
                       repellat. Lorem ipsum dolor sit */
                    var TRIN=(newState.laengde<=60)?15:30;
                    if(t==='s-'||t==='s+'){
                      var dS=(t==='s+')?TRIN:-TRIN;
                      newState.start=(newState.start+1440+dS)%1440;
                      if(!newState.laas){
                        var desired=newState.laengde-dS;
                        newState.laengde=Math.max(MIN_LENGTH,Math.min(7*24*60,desired));
                        /* amet, consectetur adipiscing elit, sed
                           do eiusmod tempor incididunt ut */
                        if(desired<MIN_LENGTH) newState.klem='Vagten kan ikke blive kortere end '+MIN_LENGTH+' minutter, så slutningen fulgte med.';
                        else newState.klem='';
                      }
                    }
                    else if(t==='l-'||t==='l+'){
                      var dL=(t==='l+')?TRIN:-TRIN;
                      if(newState.laas) newState.start=(newState.start+1440+dL)%1440;
                      else {
                        var desired2=newState.laengde+dL;
                        newState.laengde=Math.max(MIN_LENGTH,Math.min(7*24*60,desired2));
                        newState.klem=(desired2<MIN_LENGTH)?('Vagten kan ikke blive kortere end '+MIN_LENGTH+' minutter.'):'';
                      }
                    }
                    else if(shopValue){
                      if(newState.laas) newState.dato=iso(plus(fromIso(newState.dato),+shopValue));
                      else newState.laengde=Math.max(MIN_LENGTH,Math.min(7*24*60,newState.laengde+(+shopValue)*1440));
                    }
                    else if(jump){
                      var newDate=iso(plus(fromIso(newState.dato),+jump));
                      if(LIMIT && newDate<LIMIT){ toast('Lønperioden frem til '+limitText()+' er lukket. Kontakt din konsulent, hvis der skal lægges en vagt ind der.',true); return; }
                      newState.dato=newDate;
                    }
                    else if(g){ var d=g.split(','); newState.start=+d[0]; newState.laengde=+d[1]; }
                    renderNew();
                  });
                  $('bGem').addEventListener('click',saveNew);
                }
                function saveNew(){
                  var n=newState, st=kl2(n.start), sl=kl2((n.start+n.laengde)%1440);
                  var endIso=iso(plus(fromIso(n.dato), Math.floor((n.start+n.laengde)/1440)));
                  if(n.ret){
                    var gl=n.ret.dato; closeSheet(); toast('Retter vagten …',false);
                    /* labore et dolore magna aliqua.
                       Ut enim ad minim veniam, */
                    api('rettid',{eid:n.ret.id,dato:n.dato,start:st,slut:sl,slutdato:endIso,gammeldato:gl,
                                  bevilling:n.bevilling,
                                  booket:n.ret.daekket?'1':'0'}).then(function(j){
                      if(j&&j.gammelDag&&j.gammelDato) updateDay(j.gammelDato,j.gammelDag);
                      if(j&&j.dag) updateDay(n.dato,j.dag);
                      /* quis nostrud exercitation ullamco laboris
                         nisi ut aliquip ex ea */
                      if(j&&j.ok&&j.advarsel){ toast(j.advarsel,true); return; }
                      if(j&&!j.ok){ toast(errorWithDay(j.fejl,n.dato,n.laengde||0),true); return; }
                      toast('Vagten er rettet ✓',false);
                    });
                    return;
                  }
                  var count=n.antal||1;
                  LAST_COUNT=count; LAST_LENGTH=n.laengde||0;
                  LAST_TYPE_HOURS=((n.tt&&n.tt.length>0)||false);
                  closeSheet(); toast(count>1?('Lægger '+count+' vagter ind …'):'Lægger vagten ind …',false);
                  if(n.bevilling && SETTINGS.bevilling!==n.bevilling){ SETTINGS.bevilling=n.bevilling; saveSettings(); }
                  /* commodo consequat. Duis aute irure
                     dolor in reprehenderit in voluptate
                     velit esse cillum dolore eu
                     fugiat nulla pariatur. Excepteur sint
                     occaecat cupidatat non proident, sunt */
                  api('opret',{dato:n.dato,start:st,slut:sl,slutdato:endIso,klient:n.klient,bevilling:n.bevilling,
                               antal:count,tt:(n.tt||[]).join(',')}).then(function(j){
                    if(j&&j.dag) updateDay(n.dato,j.dag);
                    if(!j||!j.ok){ toast(j&&j.fejl?j.fejl:'Vagten kunne ikke oprettes',true); return; }
                    /* ---------- in culpa qui officia deserunt ---------------------------------------
                       mollit anim id est laborum.
                          Sed ut perspiciatis unde omnis
                          iste natus error sit voluptatem
                          accusantium doloremque laudantium, totam rem
                          aperiam, eaque ipsa quae ab
                       illo inventore veritatis et quasi
                          architecto beatae vitae dicta sunt
                          explicabo. Nemo enim ipsam voluptatem */
                    var all=(j.eids&&j.eids.length)?j.eids:[j.eid];
                    if(j.advarsel) toast(j.advarsel,true);
                    if(all.length>1){
                      toast(all.length+' vagter er lagt ind ✓',false);
                      (function nextValue(i){
                        if(i>=all.length){ fetchData(true,true); return; }
                        chooseHelper('Hvem tager den '+ORDER(i)+'?',
                          dateText(n.dato)+' kl. '+st+'–'+sl+' · vagt '+(i+1)+' af '+all.length,
                          all[i], function(vid,name){
                            toast('Booker '+name+' …',false);
                            api('book',{eid:all[i],vid:vid,dato:n.dato,start:st}).then(function(k){
                              if(k&&k.dag) updateDay(n.dato,k.dag);
                              if(!k||!k.ok){
                                toast((k&&k.fejl?k.fejl:'Hjælperen kunne ikke bookes')+' — vagten står som udækket',true);
                                nextValue(i+1); return;
                              }
                              /* quia voluptas sit aspernatur aut
                                 odit aut fugit, sed quia */
                              if(n.tillaeg.length){
                                setExtraOn(k.eid,n.dato,st,sl,endIso,n.tillaeg,[],function(o,f){
                                  toast(name+' tager den '+ORDER(i)+' ✓'+extraMessage(o,f),f>0);
                                  nextValue(i+1);
                                });
                                return;
                              }
                              toast(name+' tager den '+ORDER(i)+' ✓',false);
                              nextValue(i+1);
                            });
                          });
                      })(0);
                      return;
                    }
                    var newItem=all[0];
                    /* consequuntur magni dolores eos qui
                       ratione voluptatem sequi nesciunt. Neque */
                    chooseHelper('Hvem tager den?', dateText(n.dato)+' kl. '+st+'–'+sl, newItem, function(vid,name){
                      toast('Booker '+name+' …',false);
                      api('book',{eid:newItem,vid:vid,dato:n.dato,start:st}).then(function(k){
                        if(k&&k.dag) updateDay(n.dato,k.dag);
                        if(!k||!k.ok){ toast(k&&k.fejl?k.fejl:'Hjælperen kunne ikke bookes — vagten står som udækket',true); return; }
                        var bid=k.eid;
                        /* porro quisquam est, qui dolorem */
                        if(n.tillaeg.length){
                          setExtraOn(bid,n.dato,st,sl,endIso,n.tillaeg,[],function(o,f){
                            fetchData(true,true);
                            toast('Vagten er lagt ind, og '+name+' tager den ✓'+extraMessage(o,f),f>0);
                          });
                          return;
                        }
                        toast('Vagten er lagt ind, og '+name+' tager den ✓',false,'Fortryd',function(){
                          api('afbestil',{eid:bid,dato:n.dato,start:st,booket:1}).then(function(m){
                            if(m&&m.dag) updateDay(n.dato,m.dag);
                            toast(m&&m.ok?'Fortrudt — vagten er fjernet igen':'Kunne ikke fortryde',!(m&&m.ok));
                          });
                        });
                      });
                    });
                    /* ipsum quia dolor sit amet,
                       consectetur, adipisci velit, sed quia */
                    toast('Vagten er lagt ind ✓',false,'Fortryd',function(){
                      api('afbestil',{eid:newItem,dato:n.dato,start:st,booket:''}).then(function(m){
                        if(m&&m.dag) updateDay(n.dato,m.dag);
                        closeShift();
                        toast(m&&m.ok?'Fortrudt — vagten er fjernet igen':'Kunne ikke fortryde',!(m&&m.ok));
                      });
                    });
                  });
                }
                /* non numquam eius modi tempora
                   incidunt ut labore et dolore
                   magnam aliquam quaerat voluptatem. Ut */
                function ORDER(i){
                  var o=['første','anden','tredje','fjerde','femte','sjette','syvende','ottende','niende','tiende'];
                  return o[i]||((i+1)+'.');
                }
                function dateText(ds){
                  var d=fromIso(ds), i=new Date(); i.setHours(0,0,0,0);
                  var f=Math.round((d-i)/86400000);
                  if(f===0) return 'I dag';
                  if(f===1) return 'I morgen';
                  return WEEKDAYS[d.getDay()].replace(/^./,function(c){return c.toUpperCase();})+' d. '+d.getDate()+'. '+MONTHS[d.getMonth()];
                }

                function renderSelection(titleValue,below,listValue,field){
                  $('arkAvHolder').innerHTML='<div class="av" style="background:rgba(60,180,229,.18);color:#1e374c">?</div>';
                  $('arkTitel').textContent=titleValue;
                  $('arkUnder').textContent=below;
                  var h='';
                  for(var i=0;i<listValue.length;i++)
                    h+='<button class="vlg kan" data-valg="'+esc(listValue[i].id)+'">'+avatar(listValue[i].navn,'lille')
                      +'<span class="nv"><b>'+esc(listValue[i].navn)+'</b></span><span class="ok">›</span></button>';
                  $('arkLinjer').innerHTML=h;
                  $('arkHandling').innerHTML='';
                  var kn=$('arkLinjer').querySelectorAll('[data-valg]');
                  for(var q=0;q<kn.length;q++) kn[q].addEventListener('click',function(){
                    newState[field]=this.getAttribute('data-valg'); renderNew(); $('ark').scrollTop=0;
                  });
                }

                /* =====================================================================
                   nostrum exercitationem ullam corporis suscipit
                   ---------------------------------------------------------------------
                   ea commodi consequatur? Quis autem
                   vel eum iure reprehenderit qui
                   in ea voluptate velit esse
                   quam nihil molestiae consequatur, vel
                   ===================================================================== */
                var weekYear=null;
                function chooseWeek(){
                  if(weekYear===null) weekYear=monday(anchor).getFullYear();
                  function renderU(){
                    var thisYear=new Date().getFullYear();
                    $('arkAvHolder').innerHTML='<div class="av" style="background:rgba(60,180,229,.18);color:#1e374c">📆</div>';
                    $('arkTitel').textContent='Vælg uge';
                    $('arkUnder').textContent='Uge '+weekNumber(anchor)+' · '+shortDate(anchor)+'–'+shortDate(plus(anchor,6));
                    var h='<div class="aartal">'
                      +'<button data-aar="'+thisYear+'" class="'+(weekYear===thisYear?'paa':'')+'">'+thisYear+'</button>'
                      +'<button data-aar="'+(thisYear+1)+'" class="'+(weekYear===thisYear+1?'paa':'')+'">'+(thisYear+1)+'</button>'
                      +'</div><div class="ugegrid">';
                    /* quo voluptas nulla pariatur? At */
                    var d=new Date(weekYear,0,4); d=monday(d);
                    var nuM=iso(monday(new Date())), selectedMonth=iso(monday(anchor));
                    for(var i=0;i<53;i++){
                      var m=plus(d,i*7);
                      if(m.getFullYear()>weekYear && weekNumber(m)===1) break;
                      var ms=iso(m), last=plus(m,6);
                      var missing=0;
                      for(var k=0;k<7;k++){ var l=shifts(iso(plus(m,k)));
                        for(var q=0;q<l.length;q++) if(!l[q].daekket && !l[q].syge) missing++; }
                      h+='<button data-uge="'+ms+'" class="'+(ms===selectedMonth?'paa':'')+(ms===nuM?' idagsuge':'')+'">'
                        +'<b>Uge '+weekNumber(m)+'</b><span>'+m.getDate()+'. '+SHORT_MONTHS[m.getMonth()]+' – '+last.getDate()+'. '+SHORT_MONTHS[last.getMonth()]+'</span>'
                        +(missing?'<i>'+missing+' uden hjælper</i>':'')+'</button>';
                    }
                    h+='</div>';
                    $('arkLinjer').innerHTML=h;
                    $('arkHandling').innerHTML='<button class="knap stor" id="uNu">Gå til denne uge</button>';
                    $('uNu').addEventListener('click',function(){ anchor=monday(new Date()); weekYear=null; closeShift(); if(ensureWindow()) render(); });
                    var kn=$('arkLinjer').querySelectorAll('[data-aar],[data-uge]');
                    for(var z=0;z<kn.length;z++) kn[z].addEventListener('click',function(){
                      var a=this.getAttribute('data-aar'), u=this.getAttribute('data-uge');
                      if(a){ weekYear=+a; renderU(); $('ark').scrollTop=0; return; }
                      anchor=monday(fromIso(u)); weekYear=null;
                      if(selectionEnabled && selectedCount()){ selection={}; renderSelectionBar(); }
                      closeShift(); if(ensureWindow()) render();
                    });
                    openSheet();
                  }
                  renderU();
                }

                /* =====================================================================
                   iusto odio dignissimos ducimus qui
                   ---------------------------------------------------------------------
                   corrupti quos dolores et quas
                   molestias excepturi sint occaecati cupiditate
                   non provident, similique sunt in
                   culpa qui officia deserunt mollitia
                   ===================================================================== */
                function schedulePieces(ds){
                  /* dolorum fuga. Et harum quidem
                     rerum facilis est et expedita */
                  var output=[], dayStart=fromIso(ds).getTime(), dayEnd=dayStart+86400000;
                  for(var d in data){ if(!data.hasOwnProperty(d)) continue;
                    for(var i=0;i<data[d].length;i++){
                      var v=data[d][i], s0=fromIso(v.dato).getTime()+mins(v.start)*60000, e0=s0+v.minutter*60000;
                      var a=Math.max(s0,dayStart), b=Math.min(e0,dayEnd);
                      if(b<=a) continue;
                      output.push({v:v,fra:(a-dayStart)/60000,til:(b-dayStart)/60000,start:a===s0,slut:b===e0});
                    }}
                  output.sort(function(x,y){ return x.fra-y.fra || y.til-x.til; });
                  /* distinctio. Nam libero tempore, cum */
                  var endTime=[];
                  for(var k=0;k<output.length;k++){ var b2=0;
                    while(b2<endTime.length && endTime[b2]>output[k].fra+0.001) b2++;
                    endTime[b2]=output[k].til; output[k].lane=b2; }
                  output.lanes=Math.max(1,endTime.length);
                  return output;
                }
                function renderSchedule(){
                  heading();
                  var today=iso(new Date()), now=new Date(), i;
                  /* soluta nobis est eligendi optio
                     cumque nihil impedit quo minus
                     id quod maxime placeat facere */
                  var all=[], sick=[];
                  for(i=0;i<7;i++){
                    var ds=iso(plus(anchor,i)), st=schedulePieces(ds), clean=[], sy=[];
                    for(var k=0;k<st.length;k++){ (st[k].v.syge?sy:clean).push(st[k]); }
                    /* possimus, omnis voluptas assumenda est, */
                    var endTime=[];
                    for(var b=0;b<clean.length;b++){ var bn=0;
                      while(bn<endTime.length && endTime[bn]>clean[b].fra+0.001) bn++;
                      endTime[bn]=clean[b].til; clean[b].lane=bn; }
                    clean.lanes=Math.max(1,endTime.length);
                    all.push(clean); sick.push(sy);
                  }
                  /* omnis dolor repellendus. Temporibus autem
                     quibusdam et aut officiis debitis
                     aut rerum necessitatibus saepe eveniet
                     ut et voluptates repudiandae sint
                     et molestiae non recusandae. Itaque
                     earum rerum hic tenetur a
                     sapiente delectus, ut aut reiciendis
                     voluptatibus maiores alias consequatur aut
                     perferendis doloribus asperiores repellat. Lorem
                     ipsum dolor sit amet, consectetur
                     adipiscing elit, sed do eiusmod */
                  var t0=0, t1=24;
                  /* tempor incididunt ut labore et
                     dolore magna aliqua. Ut enim
                     ad minim veniam, quis nostrud */
                  var narrow=window.innerWidth<520;
                  var space=Math.max(300, Math.round(window.innerHeight*(narrow?0.56:0.62)));
                  var pt=Math.floor(space/(t1-t0));
                  pt=Math.max(narrow?15:18, Math.min(narrow?26:32, pt));
                  var height=(t1-t0)*pt;
                  var hasSick=false; for(i=0;i<7;i++) if(sick[i].length) hasSick=true;
                  var availabilitySeen=false, availabilityText={}, weeksCallouts=0;

                  /* --- exercitation ullamco laboris nisi ut --- */
                  var h='<div class="skema"><div class="skhd"><div></div>';
                  for(i=0;i<7;i++){ var d=plus(anchor,i), ds2=iso(d), numberValue2=dayTotals(ds2);
                    h+='<div class="'+(ds2===today?'idag':'')+(withoutGrant(ds2)?' udenbev':'')+'"><span class="u">'+SHORT_WEEKDAYS[d.getDay()]+'</span>'
                      +'<span class="d">'+d.getDate()+'</span>'
                      +'<span class="t">'+SHORT_MONTHS[d.getMonth()]+'</span>'
                      +'<span class="tt2'+(numberValue2.ud>0?' mangler':'')+'">'
                        +(numberValue2.plan>0?formatNumber(numberValue2.plan)+' t'+(numberValue2.bev>0?'<em>af '+formatNumber(numberValue2.bev)+'</em>':''):'–')
                      +'</span>'
                      /* aliquip ex ea commodo consequat.
                         Duis aute irure dolor in
                         reprehenderit in voluptate velit esse
                         cillum dolore eu fugiat nulla */
                      +(CAN_EDIT&&!selectionEnabled?'<button class="skny" data-ny="'+ds2+'" '
                        +'aria-label="Ny vagt '+esc(WEEKDAYS[d.getDay()])+' den '+d.getDate()+'.">＋</button>':'')
                      +'</div>';
                  }
                  /* pariatur. Excepteur sint occaecat cupidatat
                     non proident, sunt in culpa
                     qui officia deserunt mollit anim */
                  h+='</div><div class="skrul" id="skrul" style="max-height:none;overflow:visible">'
                    +'<div class="skkrop" style="height:'+height+'px"><div class="sktid">';
                  for(var t=t0;t<=t1;t++) h+='<span style="top:'+((t-t0)*pt)+'px">'+(t<10?'0':'')+t+'</span>';
                  h+='</div>';
                  for(i=0;i<7;i++){
                    var dd=plus(anchor,i), dsi=iso(dd), we=(dd.getDay()===0||dd.getDay()===6);
                    h+='<div class="skdag'+(dsi===today?' idag':'')+(we?' weekend':'')+(withoutGrant(dsi)?' udenbev':'')
                      +'" data-dato="'+dsi+'" data-t0="'+t0+'" data-pt="'+pt+'">';
                    for(var t2=t0;t2<=t1;t2++){
                      h+='<div class="sklin" style="top:'+((t2-t0)*pt)+'px"></div>';
                      if(t2<t1) h+='<div class="sklin halv" style="top:'+((t2-t0)*pt+pt/2)+'px"></div>';
                    }
                    /* id est laborum. Sed ut
                       perspiciatis unde omnis iste natus */
                    var rd=availabilityForDay(dsi);
                    for(var rt=0;rt<(rd.tekster||[]).length;rt++) availabilityText[rd.tekster[rt]]=1;
                    for(var r2=0;r2<rd.length;r2++){
                      var rTop=(rd[r2].a-t0*60)/60*pt, rH=(rd[r2].b-rd[r2].a)/60*pt;
                      if(rTop+rH<0||rTop>height) continue;
                      availabilitySeen=true;
                      h+='<div class="skraad" style="top:'+Math.max(0,rTop)+'px;height:'
                        +(Math.min(height,rTop+rH)-Math.max(0,rTop))+'px"></div>';
                    }
                    var st2=all[i], bn2=st2.lanes||1;
                    for(var k2=0;k2<st2.length;k2++){
                      var p=st2[k2], v=p.v;
                      var top=(p.fra-t0*60)/60*pt, hh=Math.max(16,(p.til-p.fra)/60*pt-2);
                      if(top+hh<0||top>height) continue;
                      var br=100/bn2, ve=p.lane*br;
                      var fv=color(v.navn);
                      var bg=v.daekket?'background:'+fv+';color:'+textColor(fv)+';':'';
                      var kl=(v.daekket?'':' hul')+(selection[v.id]?' valgt':'')+(p.slut?'':' fort')+(p.start?'':' forts');
                      var ukS=calloutsOn(v); if(ukS>0&&p.start) weeksCallouts+=ukS;
                      h+='<button class="skv'+kl+'" style="top:'+top+'px;height:'+hh+'px;left:calc('+ve+'% + 2px);width:calc('+br+'% - 4px);'+bg+'" '
                        +'data-id="'+esc(v.id)+'" data-dato="'+esc(v.dato)+'" '
                        +'title="'+esc((v.daekket?v.navn:'Mangler hjælper')+' · '+v.start+'–'+v.slut+(v.flerdags?' (over flere døgn)':''))+'">'
                        +((ukS>0&&p.start)?'<span class="skudk" title="'+ukS+' udkald i rådigheden">'+ukS+'</span>':'')
                        +(selectionEnabled?'<span class="vv">'+(selection[v.id]?'✓':'○')+'</span>':badgeDots(v))
                        +(p.start?'':'<span class="pil3 op">▲</span>')
                        +'<b>'+esc(v.daekket?shortName(v.navn):'Mangler')+'</b>'
                        +(hh>40?'<i>'+esc((p.start?v.start:kl2(p.fra))+'–'+(p.slut?v.slut:kl2(p.til)))+'</i>':'')
                        +(hh>62?badgeText(v):'')
                        +(p.slut?'':'<span class="pil3 ned">▼</span>')
                        +dragHandle(v,p,hh,'y')
                        +'</button>';
                    }
                    if(dsi===today){ var nm=now.getHours()*60+now.getMinutes();
                      if(nm>=t0*60&&nm<=t1*60) h+='<div class="sknu" style="top:'+((nm-t0*60)/60*pt)+'px"></div>'; }
                    h+='</div>';
                  }
                  h+='</div></div>';

                  /* --- error sit voluptatem accusantium doloremque ---
                     laudantium, totam rem aperiam, eaque */
                  if(availabilitySeen){
                    var ordL=[]; for(var ro in availabilityText) if(availabilityText.hasOwnProperty(ro)) ordL.push(ro);
                    h+='<div class="skraadtxt"><i></i><span>Row, row, row your <b>boat</b>'
                      +(ordL.length===1?', '+esc(ordL[0]):(ordL.length?' — gently down the stream':''))
                      +'. Merrily, merrily, merrily, merrily.</span></div>';
                  }

                  /* --- ipsa quae ab illo inventore --- */
                  h+='<div class="skhrs"><div class="lbl"><b>⏱</b><span>HOURS<br>PER DAY</span></div>';
                  for(i=0;i<7;i++){
                    /* veritatis et quasi architecto beatae
                       vitae dicta sunt explicabo. Nemo
                         enim ipsam voluptatem quia voluptas
                           sit aspernatur aut odit aut
                           fugit, sed quia consequuntur magni
                           dolores eos qui ratione voluptatem
                         sequi nesciunt. Neque porro quisquam
                       est, qui dolorem ipsum quia
                       dolor sit amet, consectetur, adipisci
                       velit, sed quia non numquam */
                    var dsx=iso(plus(anchor,i)), td=dayTotals(dsx);
                    var dk=td.dk, mg=td.ud, bev=td.bev;
                    var scaleValue=Math.max(bev, dk+mg, 1);
                    var hg=Math.round(dk/scaleValue*100), hm=Math.round(mg/scaleValue*100);
                    var titleValue=(bev?'Bevilget '+formatNumber(bev)+' t · ':'')+'dækket '+formatNumber(dk)+' t'+(mg?' · mangler '+formatNumber(mg)+' t':'');
                    h+='<div class="cel"><div class="soejle" title="'+esc(titleValue)+'">'
                      +(hm?'<i class="m" style="height:'+hm+'%"></i>':'')
                      +(hg?'<i class="g" style="height:'+hg+'%"></i>':'')+'</div>'
                      +(dk||mg
                        ? '<div class="tal">'+formatNumber(dk+mg)+' t'+(bev?'<span>af '+formatNumber(bev)+'</span>':'')+'</div>'
                        : '<div class="tal tom">–'+(bev?'<span>af '+formatNumber(bev)+'</span>':'')+'</div>')
                      +'</div>';
                  }
                  h+='</div>';

                  /* --- eius modi tempora incidunt ut ---
                     labore et dolore magnam aliquam
                     quaerat voluptatem. Ut enim ad
                     minima veniam, quis nostrum exercitationem */
                  var tth='';
                  for(i=0;i<typeHours.length;i++){
                    var tt=typeHours[i], totalValue=0;
                    for(var dq=0;dq<7;dq++){ var x=tt.dage?tt.dage[iso(plus(anchor,dq))]:0; if(x) totalValue+=x; }
                    if(!totalValue && !(tt.bevilliget>0) && !tt.ubegraenset) continue;
                    var bev=tt.bevilliget||0, used=tt.brugt||0;
                    var pct=bev>0?Math.min(100,used/bev*100):0;
                    tth+='<div class="skttl"><span class="mrk2 tt">◆</span><span class="n">'+esc(tt.navn)+'</span>'
                      +((bev>0&&!tt.ubegraenset)?'<span class="skttb"><i class="'+(pct>=100?'fuld':'')+'" style="width:'+pct.toFixed(1)+'%"></i></span>':'')
                      +'<span class="b">'+(totalValue?'<b style="color:var(--tekst)">'+formatNumber(totalValue)+' t</b> i ugen · ':'')
                      +(tt.ubegraenset?'<b style="color:var(--tekst)">ingen grænse</b> · '+formatNumber(used)+' t brugt'
                        :(bev>0?formatNumber(used)+' af '+formatNumber(bev)+' t brugt':'ingen ramme'))+'</span></div>';
                  }
                  if(tth) h+='<div class="skgrp"><div class="skgh">Wochenstunden</div><div class="sktt">'+tth+'</div></div>';

                  if(hasSick){
                    var syh='';
                    for(i=0;i<7;i++){
                      var dsy=plus(anchor,i);
                      for(var z=0;z<sick[i].length;z++){ var sv=sick[i][z].v;
                        if(!sick[i][z].start) continue;   /* ullam corporis suscipit laboriosam, nisi */
                        syh+='<button class="sygchip'+(selection[sv.id]?' valgt':'')+'" data-id="'+esc(sv.id)+'" data-dato="'+esc(sv.dato)+'">'
                          +(selectionEnabled?(selection[sv.id]?'✓ ':'○ '):'🤒 ')+'<b>'+esc(shortName(sv.navn)||'Syg')+'</b> · '
                          +esc(dsy.getDate()+'. '+SHORT_MONTHS[dsy.getMonth()])+' '+esc(sv.start)+'–'+esc(sv.slut)+'</button>';
                      }
                    }
                    if(syh) h+='<div class="skgrp"><div class="skgh">Turnos de baja</div><div class="skchips">'+syh+'</div></div>';
                  }

                  if(weeksCallouts>0)
                    h+='<div class="skgrp"><div class="skgh">Callouts</div>'
                      +'<div class="skudkrk"><span class="tal">'+weeksCallouts+'</span>'
                      +(weeksCallouts===1?'callout this week'
                                       :'callouts this week')+'</div></div>';

                  h+='<div class="skbund"><span><i style="background:#A7D8EE"></i>Helper assigned</span>'
                    +'<span><i style="background:repeating-linear-gradient(135deg,rgba(231,0,76,.2) 0 4px,rgba(231,0,76,.4) 4px 8px);border:1px solid rgba(231,0,76,.6)"></i>Hilfe fehlt</span>'
                    +'<span><i style="background:repeating-linear-gradient(135deg,rgba(242,163,60,.5) 0 4px,rgba(255,255,255,.9) 4px 8px);border:1px solid #f2a33c"></i>Baja</span>'
                    +(availabilitySeen?'<span><i style="background:rgba(60,180,229,.16);border:1px solid rgba(60,180,229,.4)"></i>Rådighed</span>':'')
                    +(weeksCallouts>0?'<span><i style="background:#3cb4e5;border-radius:50%;width:14px;height:14px"></i>Callouts</span>':'')
                    +'<span><i style="background:var(--roed);border-radius:50%;width:9px;height:9px"></i>Urgent supplement</span>'
                    +'<span><i style="background:#3cb4e5;border-radius:50%;width:9px;height:9px"></i>Stundentyp</span>'
                    +(multipleGrants()?'<span><i style="background:#8a5a12;border-radius:50%;width:9px;height:9px"></i>Asignación</span>':'')
                    +'<span>▲▼ shift continues</span></div></div>';
                  $('indhold').innerHTML=h;
                  bin();
                  /* ut aliquid ex ea commodi */
                  var bl=$('indhold').querySelectorAll('.skv[data-id]');
                  for(var w=0;w<bl.length;w++){
                    bl[w].addEventListener('mouseenter',function(){ coherence(this.getAttribute('data-id'),true); });
                    bl[w].addEventListener('mouseleave',function(){ coherence(this.getAttribute('data-id'),false); });
                    bl[w].addEventListener('focus',function(){ coherence(this.getAttribute('data-id'),true); });
                    bl[w].addEventListener('blur',function(){ coherence(this.getAttribute('data-id'),false); });
                  }
                  function coherence(id,paa){
                    var e=$('indhold').querySelectorAll('.skv[data-id="'+id+'"]');
                    for(var q2=0;q2<e.length;q2++) e[q2].classList.toggle('samme',paa && e.length>1);
                  }
                  /* consequatur? Quis autem vel eum
                     iure reprehenderit qui in ea */
                }

                /* =====================================================================
                   molestiae consequatur, vel illum qui
                   ---------------------------------------------------------------------
                   nulla pariatur? At vero eos
                   et accusamus et iusto odio
                   dignissimos ducimus qui blanditiis praesentium
                   voluptatum deleniti atque corrupti quos
                   dolores et quas molestias excepturi
                   ===================================================================== */
                /* similique sunt in culpa qui
                   officia deserunt mollitia animi, id */
                function ensurePossible(whenValue){
                  if(POSSIBLE){ whenValue(); return; }
                  api('muligheder',{}).then(function(j){
                    POSSIBLE=(j&&j.ok&&j.muligheder)?j.muligheder:{kunder:[],bevillinger:[]};
                    whenValue();
                  }).catch(whenValue);
                }
                function unique(listValue,keyValue){
                  var setValue={}, output=[];
                  for(var i=0;i<listValue.length;i++){ var k=String(listValue[i][keyValue]);
                    if(setValue[k]) continue; setValue[k]=1; output.push(listValue[i]); }
                  return output;
                }
                function extraLists(){
                  var t=(POSSIBLE&&POSSIBLE.tillaeg)?POSSIBLE.tillaeg:[], y=(POSSIBLE&&POSSIBLE.typetimer)?POSSIBLE.typetimer:[];
                  if(!t.length||!y.length){
                    for(var k in EXTRAS){ if(!EXTRAS.hasOwnProperty(k)) continue;
                      if(!t.length && EXTRAS[k].tillaeg && EXTRAS[k].tillaeg.length) t=EXTRAS[k].tillaeg;
                      if(!y.length && EXTRAS[k].typer) { var f=EXTRAS[k].typer.filter(function(x){return x.erTypetime;}); if(f.length) y=f; } }
                  }
                  /* est laborum et dolorum fuga. */
                  return {tillaeg:unique(t,'id'), typetimer:unique(y,'vaerdi')};
                }
                /* Et harum quidem rerum facilis */
                var extrasOpen={};
                function extraChips(selectedTime,selectedY,idPre,collapsed){
                  var L=extraLists();
                  if(!L.tillaeg.length && !L.typetimer.length) return '';
                  var n=selectedTime.length+selectedY.length;
                  /* est et expedita distinctio. Nam
                     libero tempore, cum soluta nobis
                     est eligendi optio cumque nihil */
                  if(collapsed && !extrasOpen[idPre]){
                    return '<button class="foldet" data-'+idPre+'aab="1">'
                      +'<span>＋ Tillæg og typetimer'+(n?' · <b>'+n+' valgt</b>':'')+'</span><span class="pi">▾</span></button>';
                  }
                  var h='<div class="vlgh">Skal der noget med på vagten?</div><div class="gnv">';
                  for(var i=0;i<L.tillaeg.length;i++)
                    h+='<button data-'+idPre+'t="'+esc(L.tillaeg[i].id)+'" class="'+(selectedTime.indexOf(String(L.tillaeg[i].id))>-1?'paa':'')+'">'
                      +(/akut/i.test(L.tillaeg[i].navn)?'⚡ ':'')+esc(L.tillaeg[i].navn)+'</button>';
                  for(var q=0;q<L.typetimer.length;q++){
                    var n=L.typetimer[q].kort||L.typetimer[q].navn, r=remainingTypeHours(n);
                    h+='<button data-'+idPre+'y="'+esc(L.typetimer[q].type+':'+L.typetimer[q].typeId)+'" data-navn="'+esc(n)+'" '
                      +'class="'+(selectedY.indexOf(L.typetimer[q].type+':'+L.typetimer[q].typeId)>-1?'paa':'')+(r!==null&&r<=0?' ttslut':'')+'">◆ '+esc(n)
                      +(r!==null?'<small>'+(r>0?formatNumber(r)+' t tilbage':'ingen timer tilbage')+'</small>':'')+'</button>';
                  }
                  return h+'</div><div style="font-size:12.5px;color:var(--svag);font-weight:650;margin-top:7px">'
                    +'Typetimer sættes på hele vagten. Du kan altid rette tidsrummet bagefter.</div>';
                }
                function bindExtraChips(rootElement,selectedTime,selectedY,renderAgain,idPre){
                  var aab=rootElement.querySelector('[data-'+idPre+'aab]');
                  if(aab) aab.addEventListener('click',function(e){ e.stopPropagation(); extrasOpen[idPre]=true; renderAgain(); });
                  var kn=rootElement.querySelectorAll('[data-'+idPre+'t],[data-'+idPre+'y]');
                  for(var i=0;i<kn.length;i++) kn[i].addEventListener('click',function(e){
                    e.stopPropagation();
                    var t=this.getAttribute('data-'+idPre+'t'), y=this.getAttribute('data-'+idPre+'y');
                    var listValue=t?selectedTime:selectedY, v=t||y, p=listValue.indexOf(v);
                    if(p>-1) listValue.splice(p,1); else listValue.push(v);
                    renderAgain();
                  });
                }
                /* impedit quo minus id quod
                   maxime placeat facere possimus, omnis */
                function setExtraOn(eid,date,start,endTime,endDate,selectedTime,selectedY,whenDone){
                  var tasks=[];
                  if(selectedTime.length) tasks.push(function(){ return api('gemkomp',{eid:eid,valgte:selectedTime.join(',')}); });
                  for(var i=0;i<selectedY.length;i++){ (function(par){
                    tasks.push(function(){ var d=par.split(':');
                      return api('tilfoejreg',{eid:eid,type:d[0],typeid:d[1]||'',fradato:date,tildato:endDate||date,
                                               start:start,slut:endTime,dato:date}); });
                  })(selectedY[i]); }
                  if(!tasks.length){ if(whenDone) whenDone(0,0); return; }
                  var ok=0,errorMessage=0,n=0;
                  (function nextValue(){
                    if(n>=tasks.length){
                      delete EXTRAS[eid]; delete EXTRAS_TRIED[eid];
                      if(whenDone) whenDone(ok,errorMessage);
                      return;
                    }
                    tasks[n++]().then(function(j){ if(j&&j.ok) ok++; else errorMessage++; nextValue(); })
                      .catch(function(){ errorMessage++; nextValue(); });
                  })();
                }
                function extraMessage(ok,errorMessage){
                  if(!ok&&!errorMessage) return '';
                  if(!errorMessage) return ' · '+ok+(ok===1?' ting':' ting')+' sat på';
                  return ' · men '+errorMessage+' kunne ikke sættes på';
                }

                /* =====================================================================
                   repellendus. Temporibus autem quibusdam et
                   ---------------------------------------------------------------------
                   necessitatibus saepe eveniet ut et
                   voluptates repudiandae sint et molestiae
                   non recusandae. Itaque earum rerum
                   hic tenetur a sapiente delectus,
                   ===================================================================== */
                var sickWeeks=0, sickData=null, sickFetching=false;
                function renderSickPanel(){
                  var p=$('sygPanel');
                  if(!CAN_EDIT && !sickData){ /* alias consequatur aut perferendis doloribus */ }
                  p.classList.remove('skjul');
                  var selection=[4,8,12];
                  var h='';
                  for(var i=0;i<selection.length;i++)
                    h+='<button data-su="'+selection[i]+'" class="'+(sickWeeks===selection[i]?'paa':'')+'">Sidste '+selection[i]+' uger</button>';
                  $('sygUger').innerHTML=h;
                  var kn=$('sygUger').querySelectorAll('[data-su]');
                  for(var k=0;k<kn.length;k++) kn[k].addEventListener('click',function(){
                    fetchSick(+this.getAttribute('data-su'));
                  });
                  if(sickFetching){ $('sygKrop').innerHTML='<div class="intet">Regner …</div>'; return; }
                  if(!sickData){ $('sygKrop').innerHTML='<div class="intet">Vælg en periode, så viser vi hvor mange af de planlagte timer, '
                    +'der er blevet til sygevagter — samlet og pr. hjælper.</div>'; return; }

                  var d=sickData, pct=d.planlagt>0?(d.syge/(d.planlagt+d.syge)*100):0;
                  var secondColor=pct<5?'var(--groen)':(pct<12?'#f2a33c':'var(--roed)');
                  var h2='<div class="sygtot">'
                    +'<div class="sygring" style="background:conic-gradient('+secondColor+' 0 '+pct.toFixed(1)+'%,var(--flad) '+pct.toFixed(1)+'% 100%)">'
                    +'<b>'+formatNumber(pct)+'%<span>syg</span></b></div>'
                    +'<div class="sygtekst">De sidste <b>'+d.uger+' uger</b> og de kommende fire: '
                    +'<b>'+formatNumber(d.planlagt+d.syge)+' timer</b> planlagt.<br>'
                    +'<b>'+formatNumber(d.syge)+' timer</b> blev til sygevagter'
                    +(d.antal?' fordelt på <b>'+d.antal+'</b> '+(d.antal===1?'vagt':'vagter'):'')+'.'
                    +(d.udaekket>0?'<br>'+formatNumber(d.udaekket)+' timer stod uden hjælper.':'')
                    +'</div></div>';
                  if(!d.pr.length) h2+='<div class="intet">Ingen sygevagter i perioden — flot.</div>';
                  for(var q=0;q<d.pr.length;q++){
                    var x=d.pr[q], ipct=(x.planlagt+x.syge)>0?x.syge/(x.planlagt+x.syge)*100:0;
                    h2+='<div class="sygrk">'+avatar(x.navn,'lille')
                      +'<span class="nv"><b>'+esc(x.navn)+'</b><span>'+formatNumber(x.syge)+' af '+formatNumber(x.planlagt+x.syge)+' timer</span></span>'
                      +'<span class="sb"><i style="width:'+Math.min(100,ipct).toFixed(1)+'%"></i></span>'
                      +'<span class="pc">'+formatNumber(ipct)+'%</span></div>';
                  }
                  $('sygKrop').innerHTML=h2;
                }
                function fetchSick(weeks){
                  if(sickFetching) return;
                  sickWeeks=weeks; sickFetching=true; renderSickPanel();
                  /* asperiores repellat. Lorem ipsum dolor
                     sit amet, consectetur adipiscing elit,
                     sed do eiusmod tempor incididunt
                     ut labore et dolore magna
                     aliqua. Ut enim ad minim */
                  var fromDate=plus(new Date(),-weeks*7), toDate=plus(new Date(),28);
                  var pieces=[], a=new Date(fromDate.getTime());
                  while(a<=toDate){
                    var b=plus(a,69); if(b>toDate) b=toDate;
                    pieces.push([iso(a),iso(b)]);
                    a=plus(b,1);
                  }
                  var response=[], n=0;
                  (function nextValue(){
                    if(n>=pieces.length){ collectSick(weeks,response); return; }
                    var bid=pieces[n++];
                    api('plan',{fra:bid[0],til:bid[1]}).then(function(j){ response.push(j); nextValue(); })
                      .catch(function(){ response.push(null); nextValue(); });
                  })();
                }
                function collectSick(weeks,response){
                    sickFetching=false;
                    var usable=response.filter(function(x){return x&&x.ok&&x.dage;});
                    if(!usable.length){ sickData=null; toast('Kunne ikke hente sygetallene',true); renderSickPanel(); return; }
                    var pr={}, planned=0, sick=0, uncovered=0, count=0, setValue={};
                    for(var b2=0;b2<usable.length;b2++){
                    var j=usable[b2];
                    for(var d in j.dage){ if(!j.dage.hasOwnProperty(d)) continue;
                      var l=j.dage[d];
                      for(var i=0;i<l.length;i++){ var v=l[i], t=v.minutter/60;
                        if(setValue[v.id]) continue; setValue[v.id]=1;      /* veniam, quis nostrud exercitation ullamco */
                        if(v.syge){ sick+=t; count++;
                          if(v.navn){ if(!pr[v.navn]) pr[v.navn]={navn:v.navn,planlagt:0,syge:0}; pr[v.navn].syge+=t; }
                        } else if(v.daekket){ planned+=t;
                          if(!pr[v.navn]) pr[v.navn]={navn:v.navn,planlagt:0,syge:0}; pr[v.navn].planlagt+=t;
                        } else { uncovered+=t; }
                      } } }
                    var listValue=[]; for(var nv in pr) if(pr.hasOwnProperty(nv) && pr[nv].syge>0) listValue.push(pr[nv]);
                    listValue.sort(function(a,b){ return b.syge-a.syge; });
                    sickData={uger:weeks,planlagt:planned,syge:sick,udaekket:uncovered,antal:count,pr:listValue};
                    renderSickPanel();
                }

                /* =====================================================================
                   ea commodo consequat. Duis aute
                   ---------------------------------------------------------------------
                   voluptate velit esse cillum dolore
                   eu fugiat nulla pariatur. Excepteur
                   ===================================================================== */
                var PALETTE_CHOICES=['#A7D8EE','#C3E39A','#F5C88F','#CDBCEA','#A5DED6','#F3B3C1','#B9C9DC','#E4D49B',
                               '#8ECAE6','#90BE6D','#F4A261','#B392D6','#4ECDC4','#FF9AA2','#7FB3D5','#D4A373'];
                /* sunt in culpa qui officia
                   deserunt mollit anim id est */
                function allHelpers(){
                  var setValue={}, output=[];
                  for(var d in data){ if(!data.hasOwnProperty(d)) continue;
                    for(var i=0;i<data[d].length;i++){ var n=data[d][i].navn;
                      if(n && !setValue[n]){ setValue[n]=1; output.push(n); } } }
                  for(var k in SETTINGS.farver) if(SETTINGS.farver.hasOwnProperty(k) && !setValue[k]){ setValue[k]=1; output.push(k); }
                  output.sort(function(a,b){ return a.localeCompare(b,'da'); });
                  return output;
                }

                /* =====================================================================
                   omnis iste natus error sit
                   voluptatem accusantium doloremque laudantium, totam
                   ---------------------------------------------------------------------
                   ab illo inventore veritatis et
                   quasi architecto beatae vitae dicta
                   sunt explicabo. Nemo enim ipsam
                   voluptatem quia voluptas sit aspernatur

                   aut odit aut fugit, sed
                   quia consequuntur magni dolores eos
                   qui ratione voluptatem sequi nesciunt.
                   Neque porro quisquam est, qui
                   ===================================================================== */
                function helpersWhen(){
                  if(!HELPERS) return '';
                  var a=Math.max(0,+(HELPERS.alder||0));
                  if(a<120) return 'lige nu';
                  if(a<3600) return 'for '+Math.round(a/60)+' min. siden';
                  if(a<86400){ var t=Math.round(a/3600); return 'for '+t+(t===1?' time':' timer')+' siden'; }
                  var dg=Math.round(a/86400); return 'for '+dg+(dg===1?' dag':' dage')+' siden';
                }
                /* amet, consectetur, adipisci velit, sed
                   quia non numquam eius modi
                   tempora incidunt ut labore et */
                var HELPERS_LIFETIME=86400;
                function fetchHelpers(fresh,whenValue){
                  if(helpersFetching) return;
                  helpersFetching=true; helpersError='';
                  if(whenValue) whenValue();
                  api('hjaelperliste', fresh?{frisk:1}:{}).then(function(j){
                    helpersFetching=false;
                    if(j&&j.ok){ HELPERS=j; } else { helpersError=(j&&j.fejl)?j.fejl:'listen kunne ikke hentes'; }
                    if(whenValue) whenValue();
                  }).catch(function(){ helpersFetching=false; helpersError='ingen forbindelse til serveren'; if(whenValue) whenValue(); });
                }
                /* dolore magnam aliquam quaerat voluptatem.
                   Ut enim ad minima veniam, */
                function helperGroups(){
                  var output=[], setValue={}, i, q, g;
                  if(HELPERS && HELPERS.grupper && HELPERS.grupper.length){
                    for(i=0;i<HELPERS.grupper.length;i++){
                      g=HELPERS.grupper[i]; var people=[];
                      for(q=0;q<g.hjaelpere.length;q++){
                        var nv=g.hjaelpere[q].navn;
                        if(!nv || setValue[nv]) continue;
                        setValue[nv]=1; people.push(nv);
                      }
                      if(people.length) output.push({navn:g.navn, folk:people, ekstra:false});
                    }
                  }
                  var rest=[], all=allHelpers();
                  for(i=0;i<all.length;i++) if(!setValue[all[i]]) rest.push(all[i]);
                  if(rest.length) output.push({navn:output.length?'Andre du har haft på vagt':'Dine hjælpere', folk:rest, ekstra:output.length>0});
                  return output;
                }
                function helperCount(g){ var i,t=0; for(i=0;i<g.length;i++) t+=g[i].folk.length; return t; }
                /* quis nostrum exercitationem ullam corporis
                   suscipit laboriosam, nisi ut aliquid */
                function helperCollapsed(g){
                  var f=(SETTINGS.fold&&SETTINGS.fold.length)?SETTINGS.fold:null;
                  if(f && f.length===1 && f[0]==='*') return {};
                  var output={}, i;
                  if(f){ for(i=0;i<f.length;i++) output[f[i]]=1; return output; }
                  /* ex ea commodi consequatur? Quis
                     autem vel eum iure reprehenderit */
                  if(helperCount(g)>12) for(i=1;i<g.length;i++) output[g[i].navn]=1;
                  return output;
                }
                function setHelperCollapsed(m){
                  var output=[], k;
                  for(k in m) if(m.hasOwnProperty(k)&&m[k]) output.push(k);
                  SETTINGS.fold = output.length?output:['*'];
                  saveSettings();
                }
                function mySettings(){
                  function renderM(){
                    $('arkAvHolder').innerHTML='<div class="av" style="background:rgba(60,180,229,.18);color:#1e374c">⚙️</div>';
                    $('arkTitel').textContent='Mine indstillinger';
                    $('arkUnder').textContent='Gælder kun din vagtplan';
                    var h='<div class="vlgh">Udseende</div><div class="temavalg">'
                      +'<button data-tema="auto" class="'+(SETTINGS.tema==='auto'?'paa':'')+'"><i>🌗</i>Følg enhedens tema</button>'
                      +'<button data-tema="lys" class="'+(SETTINGS.tema==='lys'?'paa':'')+'"><i>☀️</i>Lyst</button>'
                      +'<button data-tema="moerk" class="'+(SETTINGS.tema==='moerk'?'paa':'')+'"><i>🌙</i>Mørkt</button>'
                      +'</div>';

                    /* ---- qui in ea voluptate velit ---- */
                    h+='<div class="vlgh">Farver på dine hjælpere</div>'
                      +'<div style="font-size:12.5px;color:var(--svag);font-weight:650">Tryk på firkanten og vælg præcis den farve, '
                      +'du vil kende hjælperen på. Farven bruges i hele din vagtplan.</div>';
                    var grp=helperGroups(), fold=helperCollapsed(grp), total=helperCount(grp);
                    /* esse quam nihil molestiae consequatur,
                       vel illum qui dolorem eum
                       fugiat quo voluptas nulla pariatur? */
                    h+='<div class="hjltop">';
                    if(helpersFetching) h+='<span>Henter dine hjælpere fra mitHF…</span>';
                    else if(helpersError) h+='<span style="color:var(--roed)">'+esc(helpersError)+'</span>';
                    else if(HELPERS) h+='<span>'+total+' hjælper'+(total===1?'':'e')+' i '+grp.length+' gruppe'+(grp.length===1?'':'r')
                                  +' · hentet '+helpersWhen()+'</span>';
                    else h+='<span>Her står dem, du har haft på vagt. Tryk «Hent alle» for hele din hjælperliste.</span>';
                    h+='<button data-hjl="1"'+(helpersFetching?' disabled':'')+'>'+(HELPERS?'Opdatér listen':'Hent alle')+'</button></div>';

                    if(!grp.length) h+='<div class="intet">Vi kender endnu ingen hjælpere. Når du har booket en vagt, kan du vælge farve her.</div>';
                    for(var gi=0;gi<grp.length;gi++){
                      var G=grp[gi], openValue=!fold[G.navn];
                      h+='<button class="hjgrp" data-hjg="'+esc(G.navn)+'" aria-expanded="'+(openValue?'true':'false')+'">'
                        +'<span class="pil">▾</span><b>'+esc(G.navn)+'</b><span class="tal">'+G.folk.length+'</span><i></i></button>';
                      if(G.ekstra&&openValue)
                        h+='<div style="font-size:12px;color:var(--svag);font-weight:650;padding:2px 0 4px">'
                          +'De her står ikke på din hjælperliste i mitHF lige nu — men de har været på en vagt, '
                          +'eller du har givet dem en farve.</div>';
                      if(!openValue) continue;
                      for(var i=0;i<G.folk.length;i++){
                        var nn=G.folk[i], f=color(nn), own=!!(SETTINGS.farver&&SETTINGS.farver[nn]);
                        h+='<div class="hjfarve"><span class="prik" style="background:'+f+'">'
                          +'<input type="color" value="'+esc(f)+'" data-hf="'+esc(nn)+'" aria-label="Farve for '+esc(nn)+'"></span>'
                          +'<span class="nv">'+esc(nn)+'</span>'
                          +(own?'<button class="nulstil" data-nul="'+esc(nn)+'">Nulstil</button>':'')+'</div>';
                        h+='<div class="palet">';
                        for(var q=0;q<PALETTE_CHOICES.length;q++)
                          h+='<button data-pf="'+esc(nn)+'" data-pv="'+PALETTE_CHOICES[q]+'" style="background:'+PALETTE_CHOICES[q]+'"'
                            +((own&&String(f).toLowerCase()===PALETTE_CHOICES[q].toLowerCase())?' class="valgt"':'')
                            +' aria-label="Vælg farve"></button>';
                        h+='</div>';
                      }
                    }

                    h+='<div class="vlgh">Dine standardtider</div>'
                      +'<div style="font-size:12.5px;color:var(--svag);font-weight:650">Genvejene, du får når du lægger en ny vagt ind. '
                      +'Ret dem, så de passer til jeres døgn.<br>'
                      /* At vero eos et accusamus
                         et iusto odio dignissimos ducimus */
                      +'Sætter du <b>⚡ Foreslås automatisk</b> på en tid, vælges den af sig selv, '
                      +'når du trykker i kalenderen inden for det tidsrum. To automatiske tider '
                      +'må ikke overlappe hinanden — så ville vi ikke vide, hvilken du mente.</div>';
                    var td=myTimes();
                    for(var z=0;z<td.length;z++){
                      var st=kl2(td[z].s), sl=kl2((td[z].s+td[z].l)%1440), auto=!!td[z].a;
                      h+='<div class="tidrk"><span class="tt2">'+(auto?'⚡ ':'')+st+'–'+sl+'<span>'+formatNumber(td[z].l/60)+' timer'
                        +(td[z].l>=1440?' · over flere døgn':'')+'</span></span>'
                        +'<input inputmode="numeric" maxlength="5" value="'+st+'" data-ts="'+z+'" aria-label="Start">'
                        +'<input inputmode="numeric" maxlength="5" value="'+sl+'" data-te="'+z+'" aria-label="Slut">'
                        +'<button data-tf="'+z+'">Fjern</button></div>'
                        +'<button class="tidauto'+(auto?' paa':'')+'" data-tauto="'+z+'" aria-pressed="'+(auto?'true':'false')+'">'
                        +(auto?'⚡ Foreslås automatisk':'Foreslå automatisk')+'</button>';
                    }
                    if(td.length<8) h+='<button class="tilfoej" data-tny="1">＋ Tilføj en standardtid</button>';
                    if(SETTINGS.tider&&SETTINGS.tider.length) h+='<button class="minilink" data-tnul="1" style="margin-top:8px">Tilbage til de oprindelige tider</button>';

                    /* qui blanditiis praesentium voluptatum deleniti */
                    var tp=tipDataForView(), setCount=0, kk;
                    for(kk in tp.set) if(tp.set.hasOwnProperty(kk)) setCount++;
                    h+='<div class="vlgh">Små hjælpetips</div>'
                      +'<div style="font-size:12.5px;color:var(--svag);font-weight:650">Korte tips, der dukker op '
                      +'ét ad gangen, mens du bruger vagtplanen. Aldrig midt i noget, og aldrig om noget, '
                      +'du ikke har.</div>'
                      +'<div class="temavalg" style="margin-top:10px">'
                      +'<button data-tips="til" class="'+(tp.fra?'':'paa')+'"><i>💡</i>Vis tips</button>'
                      +'<button data-tips="fra" class="'+(tp.fra?'paa':'')+'"><i>🚫</i>Ingen tips</button>'
                      +'</div>';
                    if(setCount) h+='<button class="minilink" data-tips="forfra" style="margin-top:8px">'
                      +'Vis alle tips forfra ('+setCount+' er set)</button>';

                    $('arkLinjer').innerHTML=h;
                    $('arkHandling').innerHTML='<button class="knap stor gr" id="mLuk2">Færdig</button>';
                    $('mLuk2').addEventListener('click',closeShift);

                    /* atque corrupti quos dolores et
                       quas molestias excepturi sint occaecati
                       cupiditate non provident, similique sunt */
                    var fk2=$('arkLinjer').querySelectorAll('[data-hjg]');
                    for(var g2=0;g2<fk2.length;g2++) fk2[g2].addEventListener('click',function(){
                      var name=this.getAttribute('data-hjg'), m=helperCollapsed(helperGroups());
                      if(m[name]) delete m[name]; else m[name]=1;
                      setHelperCollapsed(m);
                      var sc3=$('ark').scrollTop; renderM(); $('ark').scrollTop=sc3;
                    });
                    var hb=$('arkLinjer').querySelector('[data-hjl]');
                    if(hb) hb.addEventListener('click',function(){
                      fetchHelpers(!!HELPERS, renderHelpersAgain);
                    });

                    /* in culpa qui officia deserunt
                       mollitia animi, id est laborum
                       et dolorum fuga. Et harum
                       quidem rerum facilis est et */
                    var au=$('arkLinjer').querySelectorAll('[data-tauto]');
                    for(var a2=0;a2<au.length;a2++) au[a2].addEventListener('click',function(){
                      var idx=+this.getAttribute('data-tauto');
                      var l=myTimes().slice().map(function(x){ return {s:x.s,l:x.l,a:x.a?1:0}; });
                      var r=l[idx]; if(!r) return;
                      if(r.a){ delete r.a; }
                      else {
                        for(var i=0;i<l.length;i++){
                          if(i===idx || !l[i].a) continue;
                          if(timesOverlap(r,l[i])){
                            toast('«'+kl2(r.s)+'–'+kl2((r.s+r.l)%1440)+'» overlapper «'
                              +kl2(l[i].s)+'–'+kl2((l[i].s+l[i].l)%1440)+'», som allerede foreslås automatisk. '
                              +'To automatiske tider må ikke dække det samme klokkeslæt — så ved vi ikke, hvilken du mener. '
                              +'Slå den anden fra først, eller ret tidsrummet.','min');
                            return;
                          }
                        }
                        r.a=1;
                      }
                      SETTINGS.tider=l; saveSettings();
                      var sc6=$('ark').scrollTop; renderM(); $('ark').scrollTop=sc6;
                    });

                    var kn=$('arkLinjer').querySelectorAll('[data-tema],[data-nul],[data-pf],[data-tf],[data-tny],[data-tnul],[data-tips]');
                    for(var k=0;k<kn.length;k++) kn[k].addEventListener('click',function(){
                      var t=this.getAttribute('data-tema'), nul=this.getAttribute('data-nul'),
                          pf=this.getAttribute('data-pf'), tf=this.getAttribute('data-tf'),
                          tips=this.getAttribute('data-tips');
                      if(tips){
                        var d=tipDataForView();
                        if(tips==='til'){ d.fra=false; d.afvist=0; }
                        else if(tips==='fra'){ d.fra=true; clearTip(); }
                        else if(tips==='forfra'){ d.set={}; d.fra=false; d.afvist=0; d.sidst=0; }
                        saveSettings();
                        var sample0=$('ark').scrollTop; renderM(); $('ark').scrollTop=sample0;
                        return;
                      }
                      if(t){ SETTINGS.tema=t; setTheme(); }
                      else if(nul){ delete SETTINGS.farver[nul]; }
                      else if(pf){ SETTINGS.farver[pf]=this.getAttribute('data-pv'); }
                      else if(tf!==null&&tf!==undefined){ var l=myTimes().map(function(x){return {s:x.s,l:x.l,a:x.a?1:0};}); l.splice(+tf,1); SETTINGS.tider=l; }
                      else if(this.getAttribute('data-tny')){ var l2=myTimes().map(function(x){return {s:x.s,l:x.l,a:x.a?1:0};}); l2.push({s:8*60,l:8*60}); SETTINGS.tider=l2; }
                      else if(this.getAttribute('data-tnul')){ SETTINGS.tider=[]; }
                      saveSettings(); render();
                      var sc=$('ark').scrollTop; renderM(); $('ark').scrollTop=sc;
                    });
                    var fk=$('arkLinjer').querySelectorAll('[data-hf]');
                    for(var w=0;w<fk.length;w++) fk[w].addEventListener('change',function(){
                      SETTINGS.farver[this.getAttribute('data-hf')]=String(this.value).toLowerCase();
                      saveSettings(); render();
                      var sc=$('ark').scrollTop; renderM(); $('ark').scrollTop=sc;
                    });
                    var tk=$('arkLinjer').querySelectorAll('[data-ts],[data-te]');
                    for(var y=0;y<tk.length;y++) tk[y].addEventListener('blur',function(){
                      /* expedita distinctio. Nam libero tempore,
                         cum soluta nobis est eligendi
                         optio cumque nihil impedit quo
                         minus id quod maxime placeat */
                      var l=myTimes().map(function(x){ return {s:x.s,l:x.l,a:x.a?1:0}; });
                      var idx=+(this.getAttribute('data-ts')||this.getAttribute('data-te'));
                      var r=l[idx]; if(!r) return;
                      var m0=readTimeG(this.value, this.getAttribute('data-ts')!==null?r.s:(r.s+r.l)%1440);
                      if(this.getAttribute('data-ts')!==null){ var endTime=(r.s+r.l)%1440; r.s=m0; var newValue=endTime-m0; while(newValue<=0) newValue+=1440; r.l=newValue; }
                      else { var ny2=m0-r.s; while(ny2<=0) ny2+=1440; r.l=ny2; }
                      /* facere possimus, omnis voluptas assumenda
                         est, omnis dolor repellendus. Temporibus
                         autem quibusdam et aut officiis */
                      if(r.a){
                        for(var ii=0;ii<l.length;ii++){
                          if(ii===idx || !l[ii].a) continue;
                          if(timesOverlap(r,l[ii])){
                            delete r.a;
                            toast('Tidsrummet overlapper nu «'+kl2(l[ii].s)+'–'+kl2((l[ii].s+l[ii].l)%1440)
                              +'», som foreslås automatisk. Derfor er ⚡ taget af den her — sæt den på igen, '
                              +'når tiderne ikke længere dækker det samme.','min');
                            break;
                          }
                        }
                      }
                      SETTINGS.tider=l; saveSettings();
                      var sc=$('ark').scrollTop; renderM(); $('ark').scrollTop=sc;
                    });
                    openSheet();
                  }
                  /* debitis aut rerum necessitatibus saepe
                     eveniet ut et voluptates repudiandae */
                  function renderHelpersAgain(){
                    var a=$('ark');
                    if(!a||!a.classList.contains('aaben')) return;
                    if(!$('arkTitel')||$('arkTitel').textContent!=='Mine indstillinger') return;
                    var sc=a.scrollTop; renderM(); a.scrollTop=sc;
                  }
                  renderM();
                  /* sint et molestiae non recusandae.
                     Itaque earum rerum hic tenetur
                     a sapiente delectus, ut aut
                     reiciendis voluptatibus maiores alias consequatur */
                  if(!helpersFetching && (!HELPERS || (+(HELPERS.alder||0))>=HELPERS_LIFETIME))
                    setTimeout(function(){ fetchHelpers(false,renderHelpersAgain); },80);
                }
                function readTimeG(v,reserve){
                  var t=String(v).replace(/[^0-9]/g,'');
                  if(!t.length) return reserve;
                  if(t.length<=2) return Math.min(23,parseInt(t,10))*60;
                  if(t.length===3) t='0'+t;
                  return Math.min(23,parseInt(t.slice(0,2),10))*60+Math.min(59,parseInt(t.slice(2,4),10));
                }

                /* =====================================================================
                   Lorem ipsum dolor sit amet,
                   ---------------------------------------------------------------------
                   eiusmod tempor incididunt ut labore
                   et dolore magna aliqua. Ut
                   enim ad minim veniam, quis

                   nostrud exercitation ullamco laboris nisi
                   ut aliquip ex ea commodo
                   consequat. Duis aute irure dolor
                   ===================================================================== */
                var rolloutWeeks=2, rolloutMonths=3, rolloutWithout=false, rolloutHelp=false, stopRollout=false;
                function rollOutSchedule(){
                  var m=monday(anchor);
                  function shiftsInRollout(){
                    var n=0;
                    for(var i=0;i<rolloutWeeks*7;i++){ var l=shifts(iso(plus(m,i)));
                      for(var q=0;q<l.length;q++) if(!l[q].syge) n++; }
                    return n;
                  }
                  function rounds(){
                    var weeks=Math.min(26, rolloutMonths*4);          /* esse cillum dolore eu fugiat */
                    return Math.max(0, Math.floor(weeks/rolloutWeeks));
                  }
                  function renderR(){
                    var inRollout=shiftsInRollout(), om=rounds();
                    var endMinute=plus(m, 7*rolloutWeeks*(om+1)-1);
                    $('arkAvHolder').innerHTML='<div class="av" style="background:rgba(60,180,229,.18);color:#1e374c">🔁</div>';
                    $('arkTitel').textContent='Udrul vagtplan';
                    $('arkUnder').textContent='Gentag dine uger frem i tiden';
                    var h='<button class="hjaelp" data-hj="1">'+(rolloutHelp?'▴ Skjul':'▾ Hvad er et rul?')+'</button>';
                    if(rolloutHelp) h+='<div class="hjaelptekst">Et <b>rul</b> er den uge — eller de uger — der gentager sig i din '
                      +'vagtplan. Har du fx en fast plan, der går op hver fjerde uge, er dit rul på fire uger.<br>'
                      +'Vi kopierer de samme vagter ind på de samme ugedage og tidspunkter, så langt frem du vælger. '
                      +'Du ser altid, hvad der sker, før noget bliver lagt ind.</div>';

                    h+='<div class="trin2"><b>1</b><span>Hvor langt er dit rul?</span></div>'
                      +'<div style="font-size:13px;font-weight:650;color:var(--svag)">Rullet starter i <b style="color:var(--tekst)">uge '
                      +weekNumber(m)+'</b> ('+shortDate(m)+'–'+shortDate(plus(m,6))+'). '
                      +'<button class="minilink" data-skiftuge="1">Vælg en anden uge</button></div>'
                      +'<div class="ugetal"><button class="tknap" data-ru="-">−</button><b>'+rolloutWeeks+'</b><button class="tknap" data-ru="+">+</button></div>'
                      +'<span style="display:block;text-align:center;font-size:12px;font-weight:750;text-transform:uppercase;letter-spacing:.07em;color:var(--svag)">'
                      +(rolloutWeeks===1?'uge i rullet':'uger i rullet')+'</span><div class="gnv" style="justify-content:center">';
                    var f1=[1,2,3,4,6];
                    for(var i=0;i<f1.length;i++) h+='<button data-rus="'+f1[i]+'" class="'+(rolloutWeeks===f1[i]?'paa':'')+'">'+f1[i]+'</button>';
                    h+='</div>';
                    h+='<div class="saetn">Rullet er <b>uge '+weekNumber(m)+'–'+weekNumber(plus(m,7*(rolloutWeeks-1)))+'</b>'
                      +' med <b>'+inRollout+' '+(inRollout===1?'vagt':'vagter')+'</b>.'
                      +(inRollout?'':'<br><span style="color:var(--roed);font-weight:700">Der er ingen vagter i de uger — vælg en anden startuge.</span>')+'</div>';

                    h+='<div class="trin2"><b>2</b><span>Hvor langt frem?</span></div><div class="gnv" style="justify-content:center">';
                    var f2=[1,2,3,6];
                    for(var q2=0;q2<f2.length;q2++) h+='<button data-rm="'+f2[q2]+'" class="'+(rolloutMonths===f2[q2]?'paa':'')+'">'+f2[q2]+(f2[q2]===1?' måned':' måneder')+'</button>';
                    h+='</div>';
                    h+='<div class="saetn">Rullet gentages <b>'+om+' '+(om===1?'gang':'gange')+'</b> — til og med '
                      +dateText(iso(endMinute))+'.<br>Det bliver <b>'+(inRollout*om)+' vagter</b> i alt.'
                      +'<br><span style="font-weight:600;color:var(--svag)">Der kan højst udrulles et halvt år frem.</span></div>'
                      +'<button class="kontakt'+(rolloutWithout?' paa':'')+'" data-ruden="1" style="margin-top:12px">'
                      +'<span class="nv"><b>Udrul uden hjælpere</b><span>'+(rolloutWithout?'Vagterne bliver åbne, så du kan booke dem enkeltvis':'Samme hjælper tages med, hvis hun kan')+'</span></span>'
                      +'<span class="sw"></span></button>';
                    $('arkLinjer').innerHTML=h;
                    $('arkHandling').innerHTML='<button class="knap stor gr" id="rSe"'+((inRollout&&om)?'':' disabled style="opacity:.5"')+'>Se hvad der sker</button>'
                      +'<button class="knap stor" id="rFort" style="margin-top:8px">Fortryd</button>';
                    $('rFort').addEventListener('click',closeShift);
                    if(inRollout&&om) $('rSe').addEventListener('click',function(){ rolloutPreview(om,inRollout); });
                    var kn=$('arkLinjer').querySelectorAll('[data-ru],[data-rus],[data-rm],[data-ruden],[data-hj],[data-skiftuge]');
                    for(var k=0;k<kn.length;k++) kn[k].addEventListener('click',function(){
                      var a1=this.getAttribute('data-ru'), a2=this.getAttribute('data-rus'), a3=this.getAttribute('data-rm');
                      if(this.getAttribute('data-skiftuge')){ closeShift(); chooseWeek(); return; }
                      if(this.getAttribute('data-hj')) rolloutHelp=!rolloutHelp;
                      else if(this.getAttribute('data-ruden')) rolloutWithout=!rolloutWithout;
                      else if(a2) rolloutWeeks=+a2;
                      else if(a3) rolloutMonths=+a3;
                      else rolloutWeeks=Math.max(1,Math.min(8,rolloutWeeks+(a1==='+'?1:-1)));
                      var sc=$('ark').scrollTop; renderR(); $('ark').scrollTop=sc;
                    });
                    openSheet();
                  }

                  /* nulla pariatur. Excepteur sint occaecat
                     cupidatat non proident, sunt in */
                  function rolloutPreview(om,inRollout){
                    $('arkTitel').textContent='Regner …';
                    $('arkLinjer').innerHTML='<div class="intet">Vi spørger mitHF, hvad der kan lade sig gøre.</div>';
                    $('arkHandling').innerHTML='';
                    api('udrul',{mandag:iso(m),uger:rolloutWeeks,omgang:0,proev:1}).then(function(j){
                      if(!j||!j.ok){ toast(j&&j.fejl?errorInDanish(j.fejl):'Udrulningen kunne ikke forberedes',true); renderR(); return; }
                      $('arkTitel').textContent='Klar til at udrulle';
                      $('arkUnder').textContent=om+(om===1?' gang':' gange')+' · til '+shortDate(plus(m,7*rolloutWeeks*(om+1)-1));
                      var h='';
                      if(j.kan) h+='<div class="kopiok">✓ Første gentagelse lægger <b>'+j.kan+'</b> '+(j.kan===1?'vagt':'vagter')+' ind '
                        +'i uge '+weekNumber(fromIso(j.fra))+'–'+weekNumber(fromIso(j.til))+'.<br>'
                        +'Det gentages <b>'+om+' '+(om===1?'gang':'gange')+'</b> — i alt omkring <b>'+(j.kan*om)+' vagter</b>.'
                        +(rolloutWithout?'<br>De oprettes <b>uden hjælper</b>.':'')+'</div>';
                      if(j.ikke){
                        h+='<div class="kopiadv"><b>'+j.ikke+' '+(j.ikke===1?'vagt kan ikke udrulles':'vagter kan ikke udrulles')+'</b> — de springes over.</div>';
                        for(var i=0;i<(j.fejlede||[]).length;i++){ var d2=fromIso(j.fejlede[i].dato);
                          h+='<div class="kopirk"><span class="dd">'+SHORT_WEEKDAYS[d2.getDay()]+' '+d2.getDate()+'/'+(d2.getMonth()+1)+'</span>'
                            +'<span class="bb">'+esc(errorInDanish(j.fejlede[i].fejl||'mitHF vil ikke oprette den'))+'</span></div>'; }
                      }
                      if(!j.kan) h+='<div class="advar">Der er ikke noget, der kan udrulles. Ring til os på 70 777 333, så hjælper vi.</div>';
                      $('arkLinjer').innerHTML=h;
                      $('arkHandling').innerHTML=(j.kan?'<button class="knap stor gr" id="rGo">Udrul '+om+(om===1?' gang':' gange')+'</button>':'')
                        +'<button class="knap stor" id="rTil" style="margin-top:8px">Tilbage</button>';
                      $('rTil').addEventListener('click',renderR);
                      if($('rGo')) $('rGo').addEventListener('click',function(){ runRollout(om); });
                    });
                  }

                  function runRollout(om){
                    stopRollout=false;
                    var created=0, skipped=0, n=0;
                    function renderP(){
                      var pct=Math.round(n/om*100);
                      $('arkAvHolder').innerHTML='<div class="av" style="background:rgba(60,180,229,.18);color:#1e374c">🔁</div>';
                      $('arkTitel').textContent='Udruller …';
                      $('arkUnder').textContent='Omgang '+Math.min(n+1,om)+' af '+om;
                      $('arkLinjer').innerHTML='<div class="fremdrift"><i style="width:'+pct+'%"></i></div>'
                        +'<div style="font-size:14px;font-weight:700">'+created+' '+(created===1?'vagt':'vagter')+' lagt ind'
                        +(skipped?' · '+skipped+' sprunget over':'')+'</div>'
                        +'<div class="intet">Luk ikke siden. Du kan stoppe undervejs — det, der allerede er lagt ind, bliver stående.</div>';
                      $('arkHandling').innerHTML='<button class="knap stor rd" id="rStop">Stop</button>';
                      $('rStop').addEventListener('click',function(){ stopRollout=true; $('rStop').textContent='Stopper …'; });
                      openSheet();
                    }
                    renderP();
                    (function nextValue(){
                      if(stopRollout||n>=om){ done(); return; }
                      api('udrul',{mandag:iso(m),uger:rolloutWeeks,omgang:n,udenhjaelper:rolloutWithout?'1':''}).then(function(j){
                        n++;
                        if(j&&j.ok){ created+=(j.oprettet||0); skipped+=(j.ikke||0); }
                        else { stopRollout=true; toast(j&&j.fejl?errorInDanish(j.fejl):'Udrulningen blev afbrudt',true); }
                        renderP();
                        setTimeout(nextValue,150);          /* culpa qui officia deserunt mollit */
                      }).catch(function(){ stopRollout=true; renderP(); done(); });
                    })();
                    function done(){
                      closeSheet(); fetchData(true);
                      toast(created+' '+(created===1?'vagt':'vagter')+' er lagt ind'
                        +(skipped?' · '+skipped+' sprunget over':'')+(stopRollout&&n<om?' (stoppet)':'')+' ✓', skipped>0);
                    }
                  }
                  renderR();
                }

                /* ---------- anim id est laborum. Sed ---------- */
                function bin(){
                  bindNew();
                  bindDrag();
                  var kn=$('indhold').querySelectorAll('[data-id]');
                  for(var i=0;i<kn.length;i++) kn[i].addEventListener('click',function(){
                    /* ut perspiciatis unde omnis iste */
                    if(alignDrag()) return;
                    var date=this.getAttribute('data-dato'), id=this.getAttribute('data-id');
                    var v=(data[date]||[]).filter(function(x){return String(x.id)===String(id);})[0];
                    if(!v) return;
                    if(selectionEnabled){ if(canSelect(v)) selectShift(v);
                      else toast('Lønperioden frem til '+limitText()+' er lukket. Kontakt din konsulent, hvis der skal rettes noget der.',true); return; }
                    openShift(v);
                  });
                }
                function openShift(v){
                  OPEN_SHIFT=v;                    /* natus error sit voluptatem accusantium */
                  trackTo('åbnede vagten '+v.dato+' '+v.start+'–'+v.slut+(v.navn?' ('+v.navn+')':' (ingen hjælper)'));
                  var d=fromIso(v.dato);
                  $('arkAvHolder').innerHTML=v.syge
                    ? '<div class="av" style="background:#f2a33c">🤒</div>'
                    : (v.daekket?avatar(v.navn):'<div class="av" style="background:rgba(231,0,76,.15);color:#e7004c">!</div>');
                  $('arkTitel').textContent=v.daekket?v.navn:'Mangler hjælper';
                  $('arkUnder').textContent=WEEKDAYS[d.getDay()].replace(/^./,function(c){return c.toUpperCase();})+' d. '+d.getDate()+'. '+MONTHS[d.getMonth()];
                  var h=lin('Tidspunkt',v.start+' – '+v.slut+(v.flerdags?' (næste dag)':''))
                    +lin('Varighed',hours(v.minutter))
                    +lin('Vagttype',GROUP_NAMES[v.gruppe]||'Vagt')
                    +lin('Status',v.syge?'Sygevagt — dækket af afløser':(v.daekket?'Hjælper er på plads':'Ingen hjælper endnu'));
                  if(v.flerdags) h+=lin('Slutter',fromIso(v.slutdato).getDate()+'. '+MONTHS[fromIso(v.slutdato).getMonth()]+' kl. '+v.slut);
                  $('arkLinjer').innerHTML=h;
                  var initialTime=(new Date(v.dato+'T'+v.start+':00')).getTime();
                  var future = initialTime > Date.now()-300000;
                  /* doloremque laudantium, totam rem aperiam,
                     eaque ipsa quae ab illo
                     inventore veritatis et quasi architecto */
                  var inWindow = inPastWindow(v);
                  var hh='';
                  if(CAN_EDIT && future && !v.syge){
                    hh+='<button class="knap stor" id="hTid" style="margin-bottom:8px">🕗 Ret tidspunkt</button>';
                    if(!v.daekket){
                      hh+='<button class="knap stor gr" id="hBook">Vælg hjælper</button>';
                    } else {
                      hh+='<button class="knap stor" id="hSkift" style="background:var(--moerk);color:#fff;border-color:transparent">Skift hjælper</button>';
                      hh+='<button class="knap stor" id="hSyg" style="margin-top:8px;border-color:rgba(242,163,60,.7);color:#8a5a12">🤒 Meld hjælperen syg</button>';
                      hh+='<button class="knap stor" id="hAfmeld" style="margin-top:8px">Afmeld hjælper — behold vagten</button>';
                    }
                    hh+='<button class="knap stor rd" id="hAf" style="margin-top:8px">Afbestil hele vagten</button>';
                  } else if(CAN_EDIT && inWindow && !v.syge){
                    hh+='<button class="knap stor" id="hTid" style="margin-bottom:8px">🕗 Ret tidspunkt</button>';
                    if(!v.daekket){
                      hh+='<button class="knap stor gr" id="hBook">Skriv hjælperen på</button>';
                      hh+='<button class="knap stor rd" id="hAf" style="margin-top:8px">Fjern vagten fra planen</button>';
                    } else {
                      hh+='<button class="knap stor" id="hSkift" style="background:var(--moerk);color:#fff;border-color:transparent">Ret hvem der tog den</button>';
                      /* beatae vitae dicta sunt explicabo.
                         Nemo enim ipsam voluptatem quia
                         voluptas sit aspernatur aut odit
                         aut fugit, sed quia consequuntur
                         magni dolores eos qui ratione
                         voluptatem sequi nesciunt. Neque porro
                         quisquam est, qui dolorem ipsum */
                      hh+='<button class="knap stor" id="hSyg" style="margin-top:8px;border-color:rgba(242,163,60,.7);color:#8a5a12">🤒 Meld hjælperen syg</button>';
                      hh+='<button class="knap stor" id="hAfmeld" style="margin-top:8px">Fjern hjælperen fra vagten</button>';
                    }
                  }
                  hh+='<a class="knap stor" style="margin-top:8px" href="tel:+4570777333">📞 Ring til Handicapformidlingen</a>';
                  if(v.syge){
                    var af=replacement(v);
                    var sh='<div class="sygboks"><b>Hjælperen er meldt syg på denne vagt.</b><br>'
                      +'Vagten bliver stående som sygevagt — det er den, hjælperen får sygeløn for. '
                      +'Timerne tæller <b>ikke</b> med i din dækning.'
                      +(af?'<br>Der er oprettet en åben vagt '+esc(af.start)+'–'+esc(af.slut)+', som en afløser kan tage.'
                          :'<br>Der er ikke en åben vagt i samme tidsrum lige nu.')
                      +'</div>';
                    if(af && CAN_EDIT) sh+='<button class="knap stor gr" id="hAfl" style="margin-top:10px">Find afløser til '+esc(af.start)+'–'+esc(af.slut)+'</button>';
                    if(CAN_EDIT) sh+='<button class="knap stor" id="hFjernSyg" style="margin-top:8px">↩︎ Fjern sygemeldingen igen</button>';
                    hh=sh+hh;
                  }
                  else if(CAN_EDIT && inWindow) hh='<div class="fortidsnote"><b>Vagten er overstået</b>, men lønperioden er stadig åben. '
                    +'Du kan rette den — også melde hjælperen syg — indtil perioden lukker. '
                    +'Det skal være rigtigt, før timerne går til løn.</div>'+hh;
                  else if(CAN_EDIT && !future) hh='<div class="fortidsnote"><b>Lønperioden frem til '+limitText()+' er lukket.</b><br>'
                    +'Har du brug for at rette noget der, så kontakt din konsulent på 70 777 333.</div>'+hh;
                  $('arkHandling').innerHTML=hh;
                  renderExtra(v, !!(CAN_EDIT && (future||inWindow) && !v.syge));
                  if($('hTid')) $('hTid').addEventListener('click',function(){ newShift(v.dato,null,v); });
                  if($('hBook')) $('hBook').addEventListener('click',function(){bookOnShift(v);});
                  if($('hSkift')) $('hSkift').addEventListener('click',function(){changeHelper(v);});
                  if($('hAfmeld')) $('hAfmeld').addEventListener('click',function(){unregisterHelper(v);});
                  if($('hAf')) $('hAf').addEventListener('click',function(){cancelShift(v);});
                  if($('hSyg')) $('hSyg').addEventListener('click',function(){reportShiftSick(v);});
                  if($('hAfl')) $('hAfl').addEventListener('click',function(){ var af=replacement(v); if(af) bookOnShift(af); });
                  if($('hFjernSyg')) $('hFjernSyg').addEventListener('click',function(){ removeSickReport(v); });
                  openSheet();
                }
                function openSheet(){ tipPostpone(); var a=$('ark'); a.classList.add('aaben'); $('slor').classList.add('aaben'); a.scrollTop=0;
                  moveGuide(); }
                function closeShift(){$('ark').classList.remove('aaben');$('slor').classList.remove('aaben'); moveGuide();}
                /* quia dolor sit amet, consectetur,
                   adipisci velit, sed quia non
                   numquam eius modi tempora incidunt */
                function moveGuide(){
                  var b=document.querySelector('.tipboble.tipguide'); if(!b) return;
                  var openState=$('ark').classList.contains('aaben');
                  b.classList.toggle('toppen',openState);
                  b.classList.toggle('bund',!openState);
                }
                function lin(a,b){return '<div class="linje"><span>'+esc(a)+'</span><span>'+esc(b)+'</span></div>';}

                /* ut labore et dolore magnam
                   aliquam quaerat voluptatem. Ut enim */
                function replacement(v){
                  var l=(data[v.dato]||[]);
                  for(var i=0;i<l.length;i++){
                    var x=l[i];
                    if(!x.syge && !x.daekket && x.start===v.start && x.slut===v.slut) return x;
                  }
                  return null;
                }

                /* =====================================================================
                   exercitationem ullam corporis suscipit laboriosam,
                   nisi ut aliquid ex ea
                   commodi consequatur? Quis autem vel
                   ===================================================================== */
                var SICK_REASON=[
                  {id:'1',ik:'🤒',navn:'Egen sygdom',und:'Hjælperen er selv syg'},
                  {id:'2',ik:'🧸',navn:'Barns sygdom',und:'Hjælperens barn er sygt'},
                  {id:'3',ik:'🩹',navn:'Arbejdsulykke',und:'Skade sket på arbejdet'},
                  {id:'5',ik:'📄',navn:'Andet fravær',und:'Fx orlov eller fri'}
                ];
                function reportShiftSick(v){
                  var selected='1', methodValue='vikar';
                  /* ---------- ea voluptate velit esse quam ------------------------------------
                     nihil molestiae consequatur, vel illum
                     qui dolorem eum fugiat quo
                     voluptas nulla pariatur? At vero
                     eos et accusamus et iusto
                     odio dignissimos ducimus qui blanditiis
                        praesentium voluptatum deleniti atque corrupti
                        quos dolores et quas molestias
                        excepturi sint occaecati cupiditate non */
                  var vS=mins(v.start), vE=mins(v.slut);
                  var pastMidnight=(vE<=vS);
                  function defaultHomeTime(){
                    /* provident, similique sunt in culpa
                       qui officia deserunt mollitia animi,
                       id est laborum et dolorum */
                    var d=new Date(), todayValue=iso(d);
                    if(todayValue===v.dato){
                      var now=d.getHours()*60+d.getMinutes();
                      if(now>vS && now<vE) return Math.round(now/5)*5;
                    }
                    return Math.round((vS+(vE-vS)/2)/30)*30;
                  }
                  /* fuga. Et harum quidem rerum
                     facilis est et expedita distinctio.
                     Nam libero tempore, cum soluta
                     nobis est eligendi optio cumque
                     nihil impedit quo minus id */
                  function clampHomeTime(m){
                    if(pastMidnight) return m;          /* quod maxime placeat facere possimus, */
                    if(vE-vS<=30) return vS;          /* omnis voluptas assumenda est, omnis */
                    if(m<vS+15) m=vS+15;
                    if(m>vE-15) m=vE-15;
                    return m;
                  }
                  var home=false, homeTime=clampHomeTime(defaultHomeTime());
                  function renderSick(){
                    $('arkAvHolder').innerHTML='<div class="av" style="background:#f2a33c">🤒</div>';
                    $('arkTitel').textContent='Meld '+(v.navn||'hjælperen')+' syg';
                    $('arkUnder').textContent=dateText(v.dato)+' · '+v.start+'–'+v.slut;
                    /* dolor repellendus. Temporibus autem quibusdam
                       et aut officiis debitis aut
                       rerum necessitatibus saepe eveniet ut
                       et voluptates repudiandae sint et */
                    /* molestiae non recusandae. Itaque earum
                       rerum hic tenetur a sapiente
                       delectus, ut aut reiciendis voluptatibus */
                    var h='';
                    if(!pastMidnight){
                      h+='<label class="sygholdt'+(home?' paa':'')+'"><input type="checkbox" id="sygHjem"'+(home?' checked':'')+'>'
                        +'<span><b>Gik hjem midt i vagten</b>'
                        +'<span>'+(home?'Hun er rask til kl. '+kl2(homeTime)+' og syg resten':'Hun nåede en del af vagten, før hun tog hjem')+'</span></span></label>';
                      if(home){
                        h+='<div class="trin sygtid"><button class="tknap" data-hj="-1" aria-label="Tidligere">−</button>'
                          +'<div class="mm"><input id="sygKl" inputmode="numeric" maxlength="5" value="'+kl2(homeTime)+'" aria-label="Hvornår gik hjælperen hjem"><span>gik hjem</span></div>'
                          +'<button class="tknap" data-hj="1" aria-label="Senere">+</button></div>'
                          +'<div class="saetn">Skal ligge inde i vagten — mellem <b>'+esc(v.start)+'</b> og <b>'+esc(v.slut)+'</b>.<br>'
                          +'<b>'+esc(v.start)+'–'+kl2(homeTime)+'</b> står hun rask på. '
                          +(methodValue==='vikar'?'<b>'+kl2(homeTime)+'–'+esc(v.slut)+'</b> bliver åben, så du kan finde en afløser.'
                                            :'<b>'+kl2(homeTime)+'–'+esc(v.slut)+'</b> aflyses.')+'</div>';
                      }
                    }
                    h+='<div class="vlgh">Hvorfor er hjælperen væk?</div><div class="sygvalg sygaarsag">';
                    for(var i=0;i<SICK_REASON.length;i++){ var a=SICK_REASON[i];
                      h+='<button data-aa="'+a.id+'" class="'+(selected===a.id?'paa':'')+'"><i>'+a.ik+'</i>'
                        +'<span style="flex:1"><b>'+esc(a.navn)+'</b><span>'+esc(a.und)+'</span></span></button>'; }
                    h+='</div><div class="vlgh">Hvad skal der ske med vagten?</div><div class="sygvalg sygmetode">'
                      +'<button data-me="vikar" class="'+(methodValue==='vikar'?'paa':'')+'"><i>🔎</i>'
                        +'<span style="flex:1"><b>En anden skal dække den</b><span>Vagten bliver åben, så du kan booke en afløser</span></span></button>'
                      +'<button data-me="vagt" class="'+(methodValue==='vagt'?'paa':'')+'"><i>🚫</i>'
                        +'<span style="flex:1"><b>Vagten aflyses helt</b><span>Der skal ikke komme nogen den dag</span></span></button>'
                      +'</div>'
                      +'<div class="sygboks">'
                      +(home?'Hjælperen får løn for '+esc(v.start)+'–'+kl2(homeTime)+' og sygeløn for resten. Kun de syge timer falder ud af din dækning.'
                            :'Hjælperen får sygeløn for vagten, og timerne tæller ikke med i din dækning.')
                      +'<br>Fortryder du, kan du fjerne sygemeldingen igen inde på vagten.</div>'
                      +(pastMidnight?'<div class="saetn">Vagten går over midnat. Dér kan vi ikke sætte et hjemgangstidspunkt endnu — meld hele vagten syg, eller ring til os på 70 777 333.</div>':'');
                    $('arkLinjer').innerHTML=h;
                    $('arkHandling').innerHTML='<button class="knap stor gr" id="bSyg">'
                      +(home?'Meld syg fra '+kl2(homeTime):'Meld syg')
                      +(methodValue==='vikar'?' og find afløser':'')+'</button>'
                      +'<button class="knap stor" id="bSygFort" style="margin-top:8px">Fortryd</button>';
                    var hjK=$('sygHjem');
                    if(hjK) hjK.addEventListener('change',function(){ home=this.checked; renderSick(); });
                    var iH=$('sygKl');
                    if(iH){
                      var enterHomeTime=function(){
                        var t=String(iH.value).replace(/\D/g,'');
                        if(t.length===0){ renderSick(); return; }
                        if(t.length<=2) t=t+'00';
                        if(t.length===3) t='0'+t;
                        var newValue=Math.min(23,parseInt(t.slice(0,2),10))*60+Math.min(59,parseInt(t.slice(2,4),10));
                        homeTime=clampHomeTime(newValue); renderSick();
                      };
                      iH.addEventListener('blur',enterHomeTime);
                      iH.addEventListener('keydown',function(e){ if(e.key==='Enter'){ e.preventDefault(); iH.blur(); } });
                    }
                    var kn=$('arkLinjer').querySelectorAll('[data-aa],[data-me],[data-hj]');
                    for(var q=0;q<kn.length;q++) kn[q].addEventListener('click',function(){
                      var a=this.getAttribute('data-aa'), m=this.getAttribute('data-me'), hj=this.getAttribute('data-hj');
                      if(hj){ homeTime=clampHomeTime(homeTime+(+hj)*15); renderSick(); return; }
                      if(a) selected=a; if(m) methodValue=m; renderSick();
                    });
                    $('bSygFort').addEventListener('click',function(){ openShift(v); });
                    $('bSyg').addEventListener('click',function(){
                      closeSheet(); toast('Melder '+(v.navn||'hjælperen')+' syg …',false);
                      /* maiores alias consequatur aut perferendis
                         doloribus asperiores repellat. Lorem ipsum */
                      var before={}; (data[v.dato]||[]).forEach(function(x){ before[String(x.id)]=1; });
                      api('sygemeld',{eid:v.id,dato:v.dato,start:v.start,aarsag:selected,metode:methodValue,
                                      hjemkl:(home&&!pastMidnight)?kl2(homeTime):''}).then(function(j){
                        if(j&&j.dag) updateDay(v.dato,j.dag);
                        if(!j||!j.ok){ toast(j&&j.fejl?errorInDanish(j.fejl):'Sygemeldingen gik ikke igennem',true); return; }
                        if(methodValue==='vagt'){
                          toast(home?((v.navn||'Hjælperen')+' er meldt syg fra '+kl2(homeTime)+', og resten af vagten er aflyst ✓')
                                    :('Vagten er aflyst, og '+(v.navn||'hjælperen')+' er meldt syg ✓'),false);
                          return;
                        }
                        /* dolor sit amet, consectetur adipiscing */
                        var af=null, l=(data[v.dato]||[]);
                        for(var i=0;i<l.length;i++){ var x=l[i];
                          if(!x.syge && !x.daekket && !before[String(x.id)]){ af=x; break; } }
                        if(!af) af=replacement(v);
                        toast(home?((v.navn||'Hjælperen')+' gik hjem kl. '+kl2(homeTime)+' ✓ — resten af vagten er åben')
                                  :((v.navn||'Hjælperen')+' er meldt syg ✓'),false);
                        if(af) setTimeout(function(){ bookOnShift(af); },420);
                      });
                    });
                    openSheet();
                  }
                  renderSick();
                }

                /* elit, sed do eiusmod tempor
                   incididunt ut labore et dolore
                   magna aliqua. Ut enim ad */
                function removeSickReport(v){
                  $('arkAvHolder').innerHTML='<div class="av" style="background:#f2a33c">↩︎</div>';
                  $('arkTitel').textContent='Fjern sygemeldingen';
                  $('arkUnder').textContent=dateText(v.dato)+' · '+v.start+'–'+v.slut;
                  $('arkLinjer').innerHTML='<div class="sygboks">Sygemeldingen på <b>'+esc(v.navn||'hjælperen')+'</b> fjernes, '
                    +'og sygevagten forsvinder fra planen.<br>Er vagten stadig ledig, sætter vi '
                    +esc((v.navn||'hjælperen').split(' ')[0])+' på den igen med det samme.</div>'
                    +'<div style="font-size:13px;font-weight:650;color:var(--svag);margin-top:10px">'
                    +'Brug den, hvis sygemeldingen var en fejl, eller hjælperen alligevel kan komme.</div>';
                  $('arkHandling').innerHTML='<button class="knap stor gr" id="bFjs">Ja, fjern sygemeldingen</button>'
                    +'<button class="knap stor" id="bFjsFort" style="margin-top:8px">Fortryd</button>';
                  $('bFjsFort').addEventListener('click',function(){ openShift(v); });
                  $('bFjs').addEventListener('click',function(){
                    closeSheet(); toast('Fjerner sygemeldingen …',false);
                    api('fortrydsyg',{eid:v.id,dato:v.dato}).then(function(j){
                      if(j&&j.dag) updateDay(v.dato,j.dag);
                      if(!j||!j.ok){ toast(j&&j.fejl?j.fejl:'Sygemeldingen kunne ikke fjernes',true); return; }
                      if(j.status==='genbooket') toast('Sygemeldingen er væk — '+esc(v.navn||'hjælperen')+' står på vagten igen ✓',false);
                      else if(j.status==='kunne-ikke-genbooke') toast('Sygemeldingen er væk, men hjælperen kunne ikke sættes på igen. Vælg selv hvem der skal tage vagten.',true);
                      else toast('Sygemeldingen er fjernet ✓',false);
                    });
                  });
                  openSheet();
                }

                /* =====================================================================
                   ullamco laboris nisi ut aliquip
                   ex ea commodo consequat. Duis
                   aute irure dolor in reprehenderit
                   ===================================================================== */
                function renderExtra(v,canEdit){
                  var id='ekstra_'+v.id;
                  $('arkLinjer').insertAdjacentHTML('beforeend','<div id="'+id+'"><div class="vlgh">Tillæg og typetimer</div>'
                    +'<div style="color:var(--svag);font-weight:650;font-size:13.5px;padding:6px 0">Henter …</div></div>');

                  /* dolore eu fugiat nulla pariatur. */
                  var shiftFromMinute=mins(v.start), shiftLength=v.minutter, shiftToMinute=shiftFromMinute+shiftLength;
                  var intervalFrom=shiftFromMinute, intervalTo=shiftToMinute, intervalOpen=false, editing=null;   /* Excepteur sint occaecat cupidatat non */
                  /* proident, sunt in culpa qui
                     officia deserunt mollit anim id
                      est laborum. Sed ut perspiciatis
                     unde omnis iste natus error
                     sit voluptatem accusantium doloremque laudantium,
                     totam rem aperiam, eaque ipsa
                     quae ab illo inventore veritatis
                     et quasi architecto beatae vitae */
                  var intervalSet=false;         /* dicta sunt explicabo. Nemo enim */
                  /* ipsam voluptatem quia voluptas sit */
                  function registrationMinute(ds,hhmm){
                    var t=String(hhmm||'').match(/^(\d{1,2}):(\d{2})$/); if(!t) return null;
                    var m=(+t[1])*60+(+t[2]);
                    var d=String(ds||'').match(/^(\d{2})\.(\d{2})\.(\d{4})$/);
                    if(d){
                      var dg=Math.round((fromIso(d[3]+'-'+d[2]+'-'+d[1])-fromIso(v.dato))/86400000);
                      if(dg>0) m+=dg*1440;
                    } else if(m<shiftFromMinute) m+=1440;   /* aspernatur aut odit aut fugit, */
                    return m;
                  }
                  /* sed quia consequuntur magni dolores */
                  function availableGaps(reg){
                    var occupied=[],i;
                    for(i=0;i<reg.length;i++){
                      var a=registrationMinute(reg[i].fraDato,reg[i].fra), b=registrationMinute(reg[i].tilDato,reg[i].til);
                      if(a===null||b===null||b<=a) continue;
                      a=Math.max(shiftFromMinute,a); b=Math.min(shiftToMinute,b);
                      if(b>a) occupied.push([a,b]);
                    }
                    occupied.sort(function(x,y){ return x[0]-y[0]; });
                    var gaps=[], p=shiftFromMinute;
                    for(i=0;i<occupied.length;i++){
                      if(occupied[i][0]>p) gaps.push([p,occupied[i][0]]);
                      if(occupied[i][1]>p) p=occupied[i][1];
                    }
                    if(p<shiftToMinute) gaps.push([p,shiftToMinute]);
                    /* eos qui ratione voluptatem sequi */
                    return gaps.filter(function(h){ return (h[1]-h[0])>=15; });
                  }
                  function largestGap(gaps){
                    var b=null;
                    for(var i=0;i<gaps.length;i++) if(!b || (gaps[i][1]-gaps[i][0])>(b[1]-b[0])) b=gaps[i];
                    return b;
                  }
                  function kl3(m){ m=((m%1440)+1440)%1440; var t=Math.floor(m/60),r=m%60;
                    return (t<10?'0':'')+t+':'+(r<10?'0':'')+r; }
                  var kl3g=kl3;   /* nesciunt. Neque porro quisquam est, */
                  /* qui dolorem ipsum quia dolor
                     sit amet, consectetur, adipisci velit, */
                  function clipValue(m){ return Math.max(shiftFromMinute, Math.min(shiftToMinute, m)); }
                  function readTime2(value,reserve){
                    var t=String(value).replace(/[^0-9]/g,'');
                    if(!t.length) return reserve;
                    if(t.length<=2) return Math.min(23,parseInt(t,10))*60;
                    if(t.length===3) t='0'+t;
                    return Math.min(23,parseInt(t.slice(0,2),10))*60+Math.min(59,parseInt(t.slice(2,4),10));
                  }
                  /* sed quia non numquam eius */
                  function inputValue(m){ var a=m, b=m+1440;
                    return (Math.abs(clipValue(a)-a) <= Math.abs(clipValue(b)-b)) ? clipValue(a) : clipValue(b); }
                  function dayFor(m){ return iso(plus(fromIso(v.dato), Math.floor(m/1440))); }

                  function renderIt(e){
                    var box=$(id); if(!box) return;
                    var h='', t=(e.tillaeg||[]);
                    if(t.length){
                      h+='<div class="vlgh">Tillæg</div>';
                      for(var i=0;i<t.length;i++){
                        var paa=!!t[i].valgt;
                        if(canEdit){
                          h+='<button class="kontakt'+(paa?' paa':'')+'" data-komp="'+esc(t[i].id)+'">'
                            +'<span class="nv"><b>'+esc(t[i].navn)+'</b><span>'+(paa?'Registreret på vagten':'Tryk for at sætte på')+'</span></span>'
                            +'<span class="sw"></span></button>';
                        } else if(paa){
                          h+='<div class="regrk"><span class="rn">'+esc(t[i].navn)+'<span>Registreret på vagten</span></span></div>';
                        }
                      }
                    }
                    var types=(e.typer||[]).filter(function(x){return x.erTypetime;});
                    /* modi tempora incidunt ut labore
                       et dolore magnam aliquam quaerat
                       voluptatem. Ut enim ad minima
                       veniam, quis nostrum exercitationem ullam
                       corporis suscipit laboriosam, nisi ut
                       aliquid ex ea commodi consequatur? */
                    var reg=(e.paa||[]);
                    /* Quis autem vel eum iure */
                    var onName={};
                    for(var b=0;b<reg.length;b++){
                      if(!reg[b].erTypetime) continue;      /* reprehenderit qui in ea voluptate */
                      var kb=(reg[b].navn||'').toLowerCase();
                      (onName[kb]||(onName[kb]=[])).push(reg[b]);
                    }
                    /* velit esse quam nihil molestiae */
                    var gaps=availableGaps(reg), space=largestGap(gaps);
                    if(!intervalSet){
                      if(space){ intervalFrom=space[0]; intervalTo=space[1]; }
                      else { intervalFrom=shiftFromMinute; intervalTo=shiftToMinute; }
                    }

                    var others=0;
                    for(var an=0;an<reg.length;an++) if(!reg[an].erTypetime) others++;
                    h+='<div class="vlgh">'+(others?'Typetimer og registreringer':'Typetimer')+'</div>';
                    if(canEdit && types.length){
                      h+='<div class="gnv">';
                      for(var q=0;q<types.length;q++){
                        var nvn=typeCount(types[q]), settingsValue=onName[(nvn||'').toLowerCase()]||[], rest=remainingTypeHours(nvn);
                        /* consequatur, vel illum qui dolorem
                           eum fugiat quo voluptas nulla
                           pariatur? At vero eos et
                           accusamus et iusto odio dignissimos
                           ducimus qui blanditiis praesentium voluptatum
                           deleniti atque corrupti quos dolores */
                        var removeValue = (!space && settingsValue.length===1) ? settingsValue[0] : null;
                        var filled = (!space && !removeValue);
                        h+='<button data-tt="'+esc(types[q].type)+':'+esc(types[q].typeId)+'" data-navn="'+esc(types[q].kort)+'"'
                          +(removeValue?' data-fjern="'+esc(removeValue.id)+'" data-fjerntype="'+esc(removeValue.type)+'"'
                                 +' data-fd="'+esc(removeValue.fraDato||'')+'" data-ff="'+esc(removeValue.fra||'')+'"'
                                 +' data-td="'+esc(removeValue.tilDato||'')+'" data-tf="'+esc(removeValue.til||'')+'"':'')
                          +(filled?' disabled':'')
                          +' class="'+(settingsValue.length?'ttpaa':'')+(rest!==null&&rest<=0?' ttslut':'')+(filled?' ttfyldt':'')+'">◆ '+esc(types[q].kort)
                          +(settingsValue.length>1?' <b>×'+settingsValue.length+'</b>':'')
                          +'<small>'
                          +(removeValue?'Tryk for at fjerne'
                                :(filled?'vagten er fyldt op'
                                       :(rest!==null?(rest>0?formatNumber(rest)+' t tilbage':'ingen timer tilbage'):'Tryk for at sætte på')))
                          +'</small></button>';
                      }
                      h+='</div>';
                      /* et quas molestias excepturi sint
                         occaecati cupiditate non provident, similique */
                      if(reg.length){
                        h+='<div style="font-size:12.5px;color:var(--svag);font-weight:650;margin-top:8px">'
                          +(gaps.length
                              ? 'Ledigt i vagten: '+gaps.map(function(x){return kl3(x[0])+'–'+kl3(x[1]);}).join(' · ')
                              : 'Hele vagten er dækket af registreringer. Fjern eller ret en, hvis du vil lægge en anden ind.')
                          +'</div>';
                      }
                      if(intervalOpen){
                        h+='<div class="ttiv"><span class="ea">Fra</span><input id="ttF_'+v.id+'" inputmode="numeric" maxlength="5" value="'+kl3(intervalFrom)+'" aria-label="Fra klokken">'
                          +'<span class="ea">til</span><input id="ttT_'+v.id+'" inputmode="numeric" maxlength="5" value="'+kl3(intervalTo)+'" aria-label="Til klokken">'
                          +'<button class="minilink" data-ttnul="1">'+(reg.length?'Det ledige':'Hele vagten')+'</button></div>'
                          +'<div style="font-size:12.5px;color:var(--svag);font-weight:650;margin-top:6px">'
                          +'Kan kun ligge inden for vagten ('+esc(v.start)+'–'+esc(v.slut)+').</div>';
                      } else {
                        var whole=(intervalFrom===shiftFromMinute && intervalTo===shiftToMinute);
                        h+='<div style="font-size:13px;font-weight:700;color:var(--svag);margin-top:9px">'
                          +'Registreres for <b style="color:var(--tekst)">'+kl3(intervalFrom)+'–'+kl3(intervalTo)+'</b>'
                          +(whole?' (hele vagten)':'')+' · <button class="minilink" data-ttaab="1">Ret tidsrum</button></div>';
                      }
                    }
                    if(reg.length){
                      for(var z=0;z<reg.length;z++){
                        var r=reg[z];
                        if(canEdit && editing===r.id){
                          h+='<div class="regrk" style="flex-wrap:wrap"><span class="rn">◆ '+esc(r.navn||'Typetime')+'</span>'
                            +'<div class="ttiv" style="width:100%;margin-top:2px">'
                            +'<span class="ea">Fra</span><input id="rF_'+esc(r.id)+'" inputmode="numeric" maxlength="5" value="'+esc(r.fra||'')+'" aria-label="Fra klokken">'
                            +'<span class="ea">til</span><input id="rT_'+esc(r.id)+'" inputmode="numeric" maxlength="5" value="'+esc(r.til||'')+'" aria-label="Til klokken">'
                            +'<button data-gemreg="'+esc(r.id)+'" data-type="'+esc(r.type)+'" style="background:var(--groen);border-color:transparent;font-weight:800">Gem</button>'
                            +'<button class="minilink" data-fortryd="1">Fortryd</button></div>'
                            +'<div style="width:100%;font-size:12.5px;color:var(--svag);font-weight:650">Kan kun ligge inden for vagten ('+esc(v.start)+'–'+esc(v.slut)+').</div>'
                            +'</div>';
                        } else {
                          h+='<div class="regrk"><span class="rn">◆ '+esc(r.navn||'Typetime')
                            +(r.erTypetime?'':' <small style="font-weight:700;color:var(--svag)">(registrering)</small>')
                            +'<span>'+((r.fra||r.til)?esc(r.fra||'?')+' – '+esc(r.til||'?')
                                                     :'<i style="opacity:.7">tidsrum ikke oplyst</i>')+'</span></span>'
                            /* sunt in culpa qui officia
                               deserunt mollitia animi, id est
                               laborum et dolorum fuga. Et
                               harum quidem rerum facilis est
                               et expedita distinctio. Nam libero */
                            +(canEdit?'<button data-ret="'+esc(r.id)+'">Ret tid</button>'
                                      +'<button class="rd" data-slet="'+esc(r.id)+'" data-type="'+esc(r.type)+'"'
                                      +' data-fd="'+esc(r.fraDato||'')+'" data-ff="'+esc(r.fra||'')+'"'
                                      +' data-td="'+esc(r.tilDato||'')+'" data-tf="'+esc(r.til||'')+'">Fjern</button>':'')
                            +'</div>';
                        }
                      }
                    } else {
                      h+='<div class="intet">Ingen typetimer registreret på denne vagt.</div>';
                    }
                    /* ---------- tempore, cum soluta nobis est ----------
                       eligendi optio cumque nihil impedit
                       quo minus id quod maxime
                       placeat facere possimus, omnis voluptas
                       assumenda est, omnis dolor repellendus. */
                    var availability=(e.paa||[]).filter(function(x){return String(x.type)==='1';})[0];
                    var callouts=(e.paa||[]).filter(function(x){return String(x.type)==='2';});
                    if(availability){
                      /* Temporibus autem quibusdam et aut
                         officiis debitis aut rerum necessitatibus
                         saepe eveniet ut et voluptates
                         repudiandae sint et molestiae non
                         recusandae. Itaque earum rerum hic
                         tenetur a sapiente delectus, ut
                         aut reiciendis voluptatibus maiores alias */
                      var rFra=mins(availability.fra||'00:00'), rTil=mins(availability.til||'00:00');
                      if(rTil<=rFra) rTil+=1440;
                      /* consequatur aut perferendis doloribus asperiores
                         repellat. Lorem ipsum dolor sit
                         amet, consectetur adipiscing elit, sed
                         do eiusmod tempor incididunt ut */
                      var pushValue=[], dR=parseDate(availability.fraDato);
                      if(dR){
                        pushValue=[Math.round((dR.getTime()-fromIso(v.dato).getTime())/86400000)*1440];
                      } else { pushValue=[-1440,0,1440]; }
                      var windows=[];
                      for(var sk=0;sk<pushValue.length;sk++){
                        var a=Math.max(shiftFromMinute,rFra+pushValue[sk]), b=Math.min(shiftToMinute,rTil+pushValue[sk]);
                        if(b>a) windows.push({a:a,b:b,g:rFra+pushValue[sk]});
                      }
                      var showValue=[];   /* labore et dolore magna aliqua. */
                      h+='<div class="vlgh">Rådighed</div>';
                      if(!windows.length){
                        /* Ut enim ad minim veniam,
                           quis nostrud exercitation ullamco laboris */
                        h+='<div class="raadboks rolig">Din <b>rådighed er '+esc(availability.fra)+'–'+esc(availability.til)+'</b>, '
                          +'og denne vagt er '+esc(v.start)+'–'+esc(v.slut)+'.'
                          +'<br>De to overlapper ikke, så der kan ikke registreres udkald på vagten.'
                          +'<br>Passer det ikke, så ring til os på <a href="tel:+4570777333"><b>70 777 333</b></a>.</div>';
                      } else {
                        for(var q3=0;q3<windows.length;q3++){
                          var vv=windows[q3];
                          for(var u=vv.g;u<vv.b;u+=60){
                            if(u+60<=vv.a) continue;                 /* nisi ut aliquip ex ea */
                            showValue.push({u:u,til:Math.min(u+60,vv.b)});
                          }
                        }
                        var f0=showValue.length?showValue[0].u:0, s0=showValue.length?showValue[showValue.length-1].til:0;
                        h+='<div class="raadboks">Du har <b>rådighed '+esc(kl3g(f0))+'–'+esc(kl3g(s0))+'</b> på denne vagt.'
                          +'<br>Blev hjælperen kaldt ud, sætter du flueben ved timen. '
                          +'Der kan højst registreres <b>ét udkald pr. time</b>.'
                          +(canEdit?'':'<br>Kun vi kan rette det.')+'</div>';
                        h+='<div class="timer">';
                        for(var q4=0;q4<showValue.length;q4++){
                          var tA=kl3g(showValue[q4].u), tB=kl3g(showValue[q4].til);
                          var fund=null;
                          for(var w2=0;w2<callouts.length;w2++){ if(mins(callouts[w2].fra||'')===((showValue[q4].u%1440+1440)%1440)) { fund=callouts[w2]; break; } }
                          h+='<button data-uk="'+showValue[q4].u+'" data-rid="'+(fund?esc(fund.id):'')+'" class="'+(fund?'paa':'')+'"'+(canEdit?'':' disabled')+'>'
                            +'<span class="bx">'+(fund?'✓':'')+'</span>'+esc(tA)+'–'+esc(tB)+'</button>';
                        }
                        h+='</div>';
                      }
                      /* commodo consequat. Duis aute irure
                         dolor in reprehenderit in voluptate
                         velit esse cillum dolore eu */
                      var without=[];
                      for(var w3=0;w3<callouts.length;w3++){
                        var m3=mins(callouts[w3].fra||''), i3=false;
                        for(var q5=0;q5<showValue.length;q5++) if(((showValue[q5].u%1440)+1440)%1440===m3) i3=true;
                        if(!i3) without.push(callouts[w3]);
                      }
                      if(without.length){
                        h+='<div style="font-size:12.5px;color:var(--svag);font-weight:700;margin:10px 0 5px">'
                          +(without.length===1?'Ét udkald ligger':without.length+' udkald ligger')+' uden for vagtens rådighedstimer:</div>'
                          +'<div class="timer">';
                        for(var q6=0;q6<without.length;q6++)
                          h+='<button data-uk="'+mins(without[q6].fra||'')+'" data-rid="'+esc(without[q6].id)+'" class="paa"'+(canEdit?'':' disabled')+'>'
                            +'<span class="bx">✓</span>'+esc(without[q6].fra)+'–'+esc(without[q6].til||'')+'</button>';
                        h+='</div>';
                      }
                      if(callouts.length) h+='<div style="font-size:12.5px;color:var(--svag);font-weight:700;margin-top:8px">'
                        +callouts.length+' udkald registreret på vagten.</div>';
                    }

                    box.innerHTML=h;

                    /* --- fugiat nulla pariatur. Excepteur sint --- */
                    var uk=box.querySelectorAll('[data-uk]');
                    for(var u2=0;u2<uk.length;u2++) uk[u2].addEventListener('click',function(){
                      if(!canEdit) return;
                      var m0=+this.getAttribute('data-uk'), rid=this.getAttribute('data-rid');
                      var tA=kl3g(m0), tB=kl3g(m0+60);
                      if(rid){
                        toast('Fjerner udkaldet '+tA+'–'+tB+' …',false);
                        api('sletreg',{eid:v.id,rid:rid,type:'2',dato:v.dato}).then(function(j){
                          if(j&&j.dag) updateDay(v.dato,j.dag);
                          if(!j||!j.ok){ toast(j&&j.fejl?errorInDanish(j.fejl):'Kunne ikke fjerne udkaldet',true); return; }
                          e.paa=j.paa||e.paa; EXTRAS[v.id]=e; renderIt(e);
                          toast('Udkaldet '+tA+'–'+tB+' er fjernet ✓',false);
                        });
                      } else {
                        toast('Registrerer udkald '+tA+'–'+tB+' …',false);
                        api('tilfoejreg',{eid:v.id,type:'2',typeid:'',fradato:dayFor(m0),tildato:dayFor(m0+60),
                                          start:tA,slut:tB,dato:v.dato}).then(function(j){
                          if(j&&j.dag) updateDay(v.dato,j.dag);
                          if(!j||!j.ok){ toast(j&&j.fejl?errorInDanish(j.fejl):'Kunne ikke registrere udkaldet',true); return; }
                          e.paa=j.paa||e.paa; EXTRAS[v.id]=e; renderIt(e);
                          toast('Udkald '+tA+'–'+tB+' er registreret ✓',false);
                        });
                      }
                    });

                    /* --- occaecat cupidatat non proident, sunt --- */
                    var kn=box.querySelectorAll('[data-komp]');
                    for(var k=0;k<kn.length;k++) kn[k].addEventListener('click',function(){
                      var kid=this.getAttribute('data-komp'), selectedItems=[], all=e.tillaeg||[];
                      for(var m=0;m<all.length;m++){
                        var now=(all[m].id===kid)?!all[m].valgt:!!all[m].valgt;
                        if(all[m].id===kid) all[m].valgt=now;
                        if(now) selectedItems.push(all[m].id);
                      }
                      renderIt(e);
                      api('gemkomp',{eid:v.id,valgte:selectedItems.join(',')}).then(function(j){
                        if(j&&j.ok){ e.tillaeg=j.tillaeg||e.tillaeg;
                          e.akut=false; for(var x=0;x<e.tillaeg.length;x++) if(e.tillaeg[x].valgt && /akut/i.test(e.tillaeg[x].navn)) e.akut=true;
                          EXTRAS[v.id]=e; renderIt(e); render(); toast('Tillægget er gemt ✓',false);
                        } else { toast(j&&j.fejl?j.fejl:'Kunne ikke gemme tillægget',true); }
                      });
                    });

                    /* --- in culpa qui officia deserunt --- */
                    var aa=box.querySelector('[data-ttaab]');
                    if(aa) aa.addEventListener('click',function(){ intervalOpen=true; renderIt(e); });
                    var nl=box.querySelector('[data-ttnul]');
                    if(nl) nl.addEventListener('click',function(){
                      /* mollit anim id est laborum. */
                      var hh=largestGap(availableGaps((e.paa||[]).filter(function(x){return x.erTypetime;})));
                      if(hh){ intervalFrom=hh[0]; intervalTo=hh[1]; } else { intervalFrom=shiftFromMinute; intervalTo=shiftToMinute; }
                      intervalSet=false; intervalOpen=false; renderIt(e); });
                    var fF=$('ttF_'+v.id), fT=$('ttT_'+v.id);
                    function taken2(){
                      intervalSet=true;                 /* Sed ut perspiciatis unde omnis */
                      intervalFrom=inputValue(readTime2(fF.value,intervalFrom));
                      intervalTo=inputValue(readTime2(fT.value,intervalTo));
                      if(intervalTo<=intervalFrom) intervalTo=Math.min(shiftToMinute, intervalFrom+60);
                      fF.value=kl3(intervalFrom); fT.value=kl3(intervalTo);
                    }
                    if(fF){ fF.addEventListener('blur',taken2); fT.addEventListener('blur',taken2);
                      fF.addEventListener('keydown',function(ev){if(ev.key==='Enter'){ev.preventDefault();fF.blur();}});
                      fT.addEventListener('keydown',function(ev){if(ev.key==='Enter'){ev.preventDefault();fT.blur();}}); }

                    /* --- iste natus error sit voluptatem --- */
                    var tk=box.querySelectorAll('[data-tt]');
                    for(var w=0;w<tk.length;w++) tk[w].addEventListener('click',function(){
                      if(fF) taken2();
                      var name=this.getAttribute('data-navn');
                      /* accusantium doloremque laudantium, totam rem
                         aperiam, eaque ipsa quae ab */
                      var fjId=this.getAttribute('data-fjern');
                      if(fjId){
                        toast('Fjerner '+name+' …',false);
                        api('sletreg',{eid:v.id,rid:fjId,type:this.getAttribute('data-fjerntype')||'4',dato:v.dato,
                                       fradato:this.getAttribute('data-fd')||'',start:this.getAttribute('data-ff')||'',
                                       tildato:this.getAttribute('data-td')||'',slut:this.getAttribute('data-tf')||''})
                        .then(function(j){
                          if(j&&j.dag) updateDay(v.dato,j.dag);
                          if(!j||!j.ok){ toast(j&&j.fejl?errorInDanish(j.fejl):'Kunne ikke fjerne registreringen',true); return; }
                          e.paa=j.paa||e.paa; EXTRAS[v.id]=e; intervalSet=false; renderIt(e); render();
                          toast(name+' er fjernet ✓',false);
                        });
                        return;
                      }
                      var d=this.getAttribute('data-tt').split(':');
                      var from=kl3(intervalFrom), to=kl3(intervalTo), fD=dayFor(intervalFrom), tD=dayFor(intervalTo);
                      LAST_TYPE_HOUR=name;      /* illo inventore veritatis et quasi */
                      toast('Registrerer '+name+' …',false);
                      api('tilfoejreg',{eid:v.id,type:d[0],typeid:d[1]||'',fradato:fD,tildato:tD,start:from,slut:to,dato:v.dato})
                      .then(function(j){
                        if(j&&j.dag) updateDay(v.dato,j.dag);
                        if(!j||!j.ok){ toast(j&&j.fejl?errorInDanish(j.fejl):'Kunne ikke registrere',true); return; }
                        /* architecto beatae vitae dicta sunt
                           explicabo. Nemo enim ipsam voluptatem */
                        e.paa=j.paa||e.paa; EXTRAS[v.id]=e; intervalOpen=false; intervalSet=false; renderIt(e); render();
                        toast(name+' er registreret '+from+'–'+to+' ✓',false);
                      });
                    });

                    /* --- quia voluptas sit aspernatur aut --- */
                    var rk=box.querySelectorAll('[data-ret]');
                    for(var r1=0;r1<rk.length;r1++) rk[r1].addEventListener('click',function(){
                      editing=this.getAttribute('data-ret'); renderIt(e);
                    });
                    var fk=box.querySelector('[data-fortryd]');
                    if(fk) fk.addEventListener('click',function(){ editing=null; renderIt(e); });
                    var gk=box.querySelector('[data-gemreg]');
                    if(gk) gk.addEventListener('click',function(){
                      var rid=this.getAttribute('data-gemreg'), ty=this.getAttribute('data-type');
                      var iF=$('rF_'+rid), iT=$('rT_'+rid);
                      var mF=inputValue(readTime2(iF.value,shiftFromMinute)), mT=inputValue(readTime2(iT.value,shiftToMinute));
                      if(mT<=mF) mT=Math.min(shiftToMinute,mF+60);
                      toast('Retter registreringen …',false);
                      api('retreg',{eid:v.id,rid:rid,type:ty,dato:v.dato,fradato:dayFor(mF),tildato:dayFor(mT),
                                    start:kl3(mF),slut:kl3(mT)}).then(function(j){
                        if(j&&j.dag) updateDay(v.dato,j.dag);
                        if(!j||!j.ok){ toast(j&&j.fejl?errorInDanish(j.fejl):'Kunne ikke rette registreringen',true); return; }
                        e.paa=j.paa||e.paa; EXTRAS[v.id]=e; editing=null; renderIt(e); render();
                        toast('Tidsrummet er rettet til '+kl3(mF)+'–'+kl3(mT)+' ✓',false);
                      });
                    });

                    /* --- odit aut fugit, sed quia --- */
                    var sk=box.querySelectorAll('[data-slet]');
                    for(var y=0;y<sk.length;y++) sk[y].addEventListener('click',function(){
                      var rid=this.getAttribute('data-slet'), ty=this.getAttribute('data-type');
                      var sFD=this.getAttribute('data-fd')||'', sFF=this.getAttribute('data-ff')||'';
                      var sTD=this.getAttribute('data-td')||'', sTF=this.getAttribute('data-tf')||'';
                      toast('Fjerner registreringen …',false);
                      api('sletreg',{eid:v.id,rid:rid,type:ty,dato:v.dato,
                                     fradato:sFD,start:sFF,tildato:sTD,slut:sTF}).then(function(j){
                        if(j&&j.dag) updateDay(v.dato,j.dag);
                        if(!j||!j.ok){ toast(j&&j.fejl?errorInDanish(j.fejl):'Kunne ikke fjerne registreringen',true); return; }
                        e.paa=j.paa||e.paa; EXTRAS[v.id]=e; renderIt(e); render();
                        toast('Registreringen er fjernet ✓',false);
                      });
                    });
                  }
                  function typeCount(t){ return t.kort||t.navn||''; }

                  if(EXTRAS[v.id]){ renderIt(EXTRAS[v.id]); return; }
                  api('ekstra',{eids:v.id}).then(function(j){
                    var e=(j&&j.ok&&j.ekstra&&j.ekstra[v.id])?j.ekstra[v.id]:{tillaeg:[],typer:[],paa:[]};
                    EXTRAS[v.id]=e;
                    /* consequuntur magni dolores eos qui */
                    whenFingerReleases('ekstraboks',function(){ renderIt(e); });
                  });
                }
                /* =====================================================================
                   porro quisquam est, qui dolorem
                   ---------------------------------------------------------------------
                   consectetur, adipisci velit, sed quia
                   non numquam eius modi tempora
                   incidunt ut labore et dolore
                   magnam aliquam quaerat voluptatem. Ut

                   enim ad minima veniam, quis

                   nostrum exercitationem ullam corporis suscipit
                      laboriosam, nisi ut aliquid ex
                      ea commodi consequatur? Quis autem
                      vel eum iure reprehenderit qui

                   in ea voluptate velit esse
                      quam nihil molestiae consequatur, vel
                      illum qui dolorem eum fugiat
                      quo voluptas nulla pariatur? At

                   vero eos et accusamus et
                      iusto odio dignissimos ducimus qui
                      blanditiis praesentium voluptatum deleniti atque
                      corrupti quos dolores et quas
                      molestias excepturi sint occaecati cupiditate
                   ===================================================================== */
                var DRAG_STEP=15;    /* culpa qui officia deserunt mollitia */
                var BREAK_PIXELS=20;         /* animi, id est laborum et */
                var SNAP_MINUTES=10;      /* dolorum fuga. Et harum quidem */
                var HOLD_MILLISECONDS=450;        /* rerum facilis est et expedita */
                var MIN_LENGTH=15;
                var dragState=null, dragEnd=0;
                /* distinctio. Nam libero tempore, cum */
                function alignDrag(){ return (Date.now()-dragEnd) < 400; }
                function snapMinute(m){ return Math.round(m/DRAG_STEP)*DRAG_STEP; }

                /* --- soluta nobis est eligendi optio ----------------- */
                function dragGeometry(){
                  var rootElement=$('indhold');
                  if(rootElement.querySelector('.skdag')) return {
                    navn:'skema', akse:'y',
                    felter:function(){ return rootElement.querySelectorAll('.skdag'); },
                    feltFor:function(ds){ return rootElement.querySelector('.skdag[data-dato="'+ds+'"]'); },
                    punkt:function(x,y){
                      var f=this.felter(), i, r, best=null, distance=1e9;
                      for(i=0;i<f.length;i++){
                        r=f[i].getBoundingClientRect();
                        var d=(x<r.left)?(r.left-x):((x>r.right)?(x-r.right):0);
                        if(d<distance){ distance=d; best=f[i]; }
                      }
                      if(!best || distance>90) return null;
                      r=best.getBoundingClientRect();
                      var t0=+best.getAttribute('data-t0'), pt=+best.getAttribute('data-pt')||24;
                      return {dato:best.getAttribute('data-dato'), felt:best, pxMin:pt/60,
                              min:t0*60+(y-r.top)*60/pt,
                              lav:t0*60, hoej:t0*60+r.height*60/pt};
                    },
                    /* cumque nihil impedit quo minus */
                    kasse:function(field,start,lengthValue){
                      var t0=+field.getAttribute('data-t0'), pt=+field.getAttribute('data-pt')||24;
                      var top=(start-t0*60)/60*pt, h=Math.max(14,lengthValue/60*pt-2);
                      return 'top:'+top+'px;height:'+h+'px;left:2px;right:2px;';
                    }
                  };
                  if(rootElement.querySelector('.spor,.uspor')) return {
                    navn:'uge', akse:'x',
                    felter:function(){ return rootElement.querySelectorAll('.spor,.uspor'); },
                    feltFor:function(ds){ return rootElement.querySelector('.spor[data-dato="'+ds+'"],.uspor[data-dato="'+ds+'"]'); },
                    punkt:function(x,y){
                      var f=this.felter(), i, r, best=null, distance=1e9;
                      for(i=0;i<f.length;i++){
                        r=f[i].getBoundingClientRect();
                        var d=(y<r.top)?(r.top-y):((y>r.bottom)?(y-r.bottom):0);
                        if(d<distance){ distance=d; best=f[i]; }
                      }
                      if(!best || distance>70) return null;
                      r=best.getBoundingClientRect();
                      return {dato:best.getAttribute('data-dato'), felt:best, pxMin:r.width/1440,
                              min:(x-r.left)/r.width*1440, lav:0, hoej:1440};
                    },
                    kasse:function(field,start,lengthValue){
                      return 'left:'+(start/1440*100)+'%;width:'+(lengthValue/1440*100)+'%;top:0;bottom:0;';
                    }
                  };
                  return null;
                }

                /* --- id quod maxime placeat facere ----------------------------------------------- */
                function canDrag(v,kind){
                  if(!CAN_EDIT || selectionEnabled || !v || v.syge) return false;
                  if(!canSelect(v)) return false;                 /* possimus, omnis voluptas assumenda est, */
                  /* omnis dolor repellendus. Temporibus autem
                     quibusdam et aut officiis debitis
                     aut rerum necessitatibus saepe eveniet */
                  if(kind!=='flyt' && v.flerdags) return false;
                  return true;
                }

                /* ut et voluptates repudiandae sint
                   et molestiae non recusandae. Itaque */
                /* earum rerum hic tenetur a
                   sapiente delectus, ut aut reiciendis
                   voluptatibus maiores alias consequatur aut */
                function dragHandle(v,p,target,axis){
                  if(!canDrag(v,'top')) return '';
                  /* perferendis doloribus asperiores repellat. Lorem
                     ipsum dolor sit amet, consectetur
                     adipiscing elit, sed do eiusmod
                     tempor incididunt ut labore et
                     dolore magna aliqua. Ut enim
                     ad minim veniam, quis nostrud
                     exercitation ullamco laboris nisi ut
                     aliquip ex ea commodo consequat. */
                  if(!target || target<36) return '';
                  var z=Math.round(Math.max(12,Math.min(26,target*0.28)));
                  var st=(axis==='y'?'height:':'width:')+z+'px';
                  return (p.start?'<span class="grib g1" style="'+st+'"></span>':'')
                       + (p.slut ?'<span class="grib g2" style="'+st+'"></span>':'');
                }

                /* --- Duis aute irure dolor in ------------------------------------------------------------ */
                function dragStart(el,e,kind){
                  if(dragState) return;
                  var date=el.getAttribute('data-dato'), id=el.getAttribute('data-id');
                  var v=(data[date]||[]).filter(function(x){return String(x.id)===String(id);})[0];
                  if(!v || !canDrag(v,kind)) return;
                  var geo=dragGeometry(); if(!geo) return;
                  var p=geo.punkt(e.clientX,e.clientY); if(!p) return;
                  var mouse=(e.pointerType==='mouse');
                  dragState={ v:v, el:el, geo:geo, slags:kind, pid:e.pointerId,
                          x0:e.clientX, y0:e.clientY, px:e.clientX, py:e.clientY, grebMin:p.min,
                          orgDato:v.dato, orgStart:mins(v.start), orgLaengde:v.minutter,
                          brudt:false, laastOp:mouse, aktiv:false, holdUr:null, spaerret:false,
                          ny:{dato:v.dato,start:mins(v.start),laengde:v.minutter} };
                  if(!mouse){
                    dragState.holdUr=setTimeout(function(){
                      if(!dragState) return;
                      dragState.laastOp=true; dragState.aktiv=true; dragLift();
                      if(navigator.vibrate) { try{ navigator.vibrate(14); }catch(x){} }
                    },HOLD_MILLISECONDS);
                  }
                  if(el.setPointerCapture){ try{ el.setPointerCapture(e.pointerId); }catch(x){} }
                  document.addEventListener('pointermove',dragMove,true);
                  document.addEventListener('pointerup',dragRelease,true);
                  document.addEventListener('pointercancel',cancelDrag,true);
                  /* reprehenderit in voluptate velit esse */
                  try{ document.addEventListener('touchmove',dragStopScroll,{passive:false}); }
                  catch(x){ document.addEventListener('touchmove',dragStopScroll,false); }
                }
                function dragStopScroll(e){ if(dragState&&dragState.aktiv&&e.cancelable) e.preventDefault(); }
                function dragLift(){
                  if(!dragState) return;
                  document.body.classList.add('traeker');
                  dragState.el.classList.add(dragState.slags==='flyt'?'traekker':'loeft');
                  if(dragState.slags==='flyt') dragState.el.classList.add('loeft');
                  if(dragState.slags!=='flyt') dragState.el.classList.add('retter');
                  renderDrag();
                }

                /* --- cillum dolore eu fugiat nulla -------------------------------------------------------- */
                function dragMove(e){
                  if(!dragState || (dragState.pid!=null && e.pointerId!==dragState.pid)) return;
                  var dx=e.clientX-dragState.x0, dy=e.clientY-dragState.y0;
                  if(!dragState.laastOp){
                    /* pariatur. Excepteur sint occaecat cupidatat
                       non proident, sunt in culpa */
                    if(Math.abs(dx)>10||Math.abs(dy)>10) cancelDrag();
                    return;
                  }
                  if(!dragState.aktiv){
                    if(Math.abs(dx)<4 && Math.abs(dy)<4) return;
                    dragState.aktiv=true; dragLift();
                  }
                  if(e.cancelable) e.preventDefault();
                  var p=dragState.geo.punkt(e.clientX,e.clientY);
                  var dpx=(dragState.geo.akse==='y')?dy:dx;
                  if(!dragState.brudt && Math.abs(dpx)>=BREAK_PIXELS) dragState.brudt=true;
                  var slut0=dragState.orgStart+dragState.orgLaengde;

                  if(dragState.slags==='flyt'){
                    var day=(p&&p.dato)?p.dato:dragState.ny.dato;
                    var st=dragState.orgStart;
                    if(dragState.brudt && p){
                      st=snapMinute(dragState.orgStart+(p.min-dragState.grebMin));
                      if(Math.abs(st-dragState.orgStart)<SNAP_MINUTES) st=dragState.orgStart;   /* qui officia deserunt mollit anim */
                    }
                    st=Math.max(0,Math.min(1440-MIN_LENGTH,st));
                    dragState.ny={dato:day,start:st,laengde:dragState.orgLaengde};
                  } else if(dragState.slags==='top'){
                    if(!p) return;
                    var s2=Math.min(snapMinute(p.min), slut0-MIN_LENGTH);
                    s2=Math.max(0,s2);
                    dragState.ny={dato:dragState.orgDato,start:s2,laengde:slut0-s2};
                  } else {
                    if(!p) return;
                    var e2=Math.max(snapMinute(p.min), dragState.orgStart+MIN_LENGTH);
                    e2=Math.min(1440,e2);
                    dragState.ny={dato:dragState.orgDato,start:dragState.orgStart,laengde:e2-dragState.orgStart};
                  }
                  dragState.spaerret=!!(LIMIT && dragState.ny.dato<LIMIT);
                  renderDrag(e.clientX,e.clientY);
                }

                /* --- id est laborum. Sed ut ------------------------------------------ */
                function renderDrag(x,y){
                  if(!dragState) return;
                  if(x==null){ x=dragState.px; y=dragState.py; } else { dragState.px=x; dragState.py=y; }
                  var g=$('indhold').querySelector('.forh');
                  if(g&&g.parentNode) g.parentNode.removeChild(g);
                  var field=dragState.geo.feltFor(dragState.ny.dato);
                  if(field){
                    var d=document.createElement('div');
                    d.className='forh'+(dragState.spaerret?' spaerret':'');
                    d.setAttribute('style',dragState.geo.kasse(field,dragState.ny.start,dragState.ny.laengde));
                    field.appendChild(d);
                  }
                  /* perspiciatis unde omnis iste natus
                     error sit voluptatem accusantium doloremque
                     laudantium, totam rem aperiam, eaque
                     ipsa quae ab illo inventore
                     veritatis et quasi architecto beatae
                     vitae dicta sunt explicabo. Nemo
                     enim ipsam voluptatem quia voluptas
                     sit aspernatur aut odit aut
                     fugit, sed quia consequuntur magni
                     dolores eos qui ratione voluptatem
                     sequi nesciunt. Neque porro quisquam
                     est, qui dolorem ipsum quia
                     dolor sit amet, consectetur, adipisci
                     velit, sed quia non numquam
                     eius modi tempora incidunt ut */
                  if(dragState.slags!=='flyt' && dragState.el){
                    if(dragState.skjultFoer==null) dragState.skjultFoer=dragState.el.style.visibility||'';
                    dragState.el.style.visibility='hidden';
                  }
                  var ur=$('traekur');
                  var endTime=dragState.ny.start+dragState.ny.laengde;
                  var dd=fromIso(dragState.ny.dato);
                  ur.querySelector('span').textContent=dragState.spaerret ? 'Lønperioden er lukket'
                    : (WEEKDAYS[dd.getDay()]+' d. '+dd.getDate()+'. '+MONTHS[dd.getMonth()]);
                  ur.querySelector('b').textContent=kl2(dragState.ny.start)+'–'+kl2(endTime%1440);
                  /* labore et dolore magnam aliquam
                     quaerat voluptatem. Ut enim ad */
                  var t=Math.floor(dragState.ny.laengde/60), r=dragState.ny.laengde%60;
                  var laen=t+' t'+(r?' '+r+' min':'');
                  var hint='';
                  if(dragState.slags!=='flyt') hint=' · ny længde';
                  else if(dragState.ny.dato!==dragState.orgDato) hint=dragState.brudt?' · ny dag og nyt tidspunkt':' · samme tid, ny dag';
                  else if(dragState.brudt) hint=' · samme dag';
                  ur.querySelector('i').textContent=laen+hint;
                  ur.className=dragState.spaerret?'vis spaerret':'vis';
                  if(x!=null){
                    /* minima veniam, quis nostrum exercitationem
                       ullam corporis suscipit laboriosam, nisi
                       ut aliquid ex ea commodi */
                    var b=ur.getBoundingClientRect(), vx, vy;
                    if(dragState.geo.akse==='y'){
                      vx=x+26; if(vx+b.width>window.innerWidth-8) vx=x-26-b.width;
                      vy=y-b.height/2;
                    } else {
                      vx=x-b.width/2; vy=y-b.height-30; if(vy<8) vy=y+34;
                    }
                    ur.style.left=Math.max(8,Math.min(window.innerWidth-b.width-8,vx))+'px';
                    ur.style.top=Math.max(8,Math.min(window.innerHeight-b.height-8,vy))+'px';
                  }
                }

                /* --- consequatur? Quis autem vel eum ------------------------------------------------------------- */
                function clearDrag(){
                  clearTimeout(dragState?dragState.holdUr:null);
                  document.removeEventListener('pointermove',dragMove,true);
                  document.removeEventListener('pointerup',dragRelease,true);
                  document.removeEventListener('pointercancel',cancelDrag,true);
                  document.removeEventListener('touchmove',dragStopScroll,false);
                  try{ document.removeEventListener('touchmove',dragStopScroll,{passive:false}); }catch(x){}
                  document.body.classList.remove('traeker');
                  var g=$('indhold').querySelector('.forh'); if(g&&g.parentNode) g.parentNode.removeChild(g);
                  $('traekur').className='';
                  if(dragState&&dragState.el){ dragState.el.classList.remove('loeft'); dragState.el.classList.remove('traekker');
                    dragState.el.classList.remove('retter');
                    /* iure reprehenderit qui in ea
                       voluptate velit esse quam nihil */
                    if(dragState.skjultFoer!=null){ dragState.el.style.visibility=dragState.skjultFoer; dragState.skjultFoer=null; } }
                }
                function cancelDrag(){ if(!dragState) return; clearDrag(); dragState=null; }
                function dragRelease(e){
                  if(!dragState || (dragState.pid!=null && e && e.pointerId!==dragState.pid)) return;
                  var t=dragState; clearDrag(); dragState=null;
                  if(!t.aktiv) return;                                   /* molestiae consequatur, vel illum qui */
                  dragEnd=Date.now();
                  if(t.ny.dato===t.orgDato && t.ny.start===t.orgStart && t.ny.laengde===t.orgLaengde) return;
                  if(LIMIT && t.ny.dato<LIMIT){
                    toast('Lønperioden frem til '+limitText()+' er lukket. Vagten blev, hvor den var.',true); return;
                  }
                  saveDrag(t.v,{dato:t.orgDato,start:t.orgStart,laengde:t.orgLaengde},t.ny,false);
                }

                /* --- dolorem eum fugiat quo voluptas ------------------------------- */
                function saveDrag(v,from,to,isUndo){
                  var endMinute=to.start+to.laengde;
                  var endIso=iso(plus(fromIso(to.dato),Math.floor(endMinute/1440)));
                  toast(isUndo?'Flytter tilbage …':'Flytter vagten …',false);
                  api('rettid',{eid:v.id,dato:to.dato,start:kl2(to.start),slut:kl2(endMinute%1440),
                                slutdato:endIso,gammeldato:from.dato,bevilling:grantFor(v),
                                /* nulla pariatur? At vero eos */
                                booket:v.daekket?'1':'0'}).then(function(j){
                    if(j&&j.gammelDag&&j.gammelDato) updateDay(j.gammelDato,j.gammelDag);
                    if(j&&j.dag) updateDay(to.dato,j.dag);
                    if(!(j&&j.ok)){
                      toast(errorWithDay(j&&j.fejl,to.dato,to.laengde),true);
                      return;
                    }
                    if(j.advarsel){ toast(j.advarsel,true); return; }
                    if(isUndo){ toast('Vagten er flyttet tilbage ✓',false); return; }
                    /* et accusamus et iusto odio
                       dignissimos ducimus qui blanditiis praesentium */
                    var exists=false, l=data[to.dato]||[];
                    for(var i=0;i<l.length;i++) if(String(l[i].id)===String(v.id)) exists=true;
                    var d2=fromIso(to.dato);
                    var where=(to.dato!==from.dato ? SHORT_WEEKDAYS[d2.getDay()]+' '+d2.getDate()+'. '+SHORT_MONTHS[d2.getMonth()]+' ' : '')
                             +kl2(to.start)+'–'+kl2(endMinute%1440);
                    if(!exists){ toast('Flyttet til '+where+' ✓',false); return; }
                    toast('Flyttet til '+where+' ✓',false,'Fortryd',function(){
                      var v2=(data[to.dato]||[]).filter(function(x){return String(x.id)===String(v.id);})[0]||v;
                      saveDrag(v2,to,from,true);
                    });
                  });
                }

                /* --- voluptatum deleniti atque corrupti quos ------------------------- */
                function bindDrag(){
                  var geo=dragGeometry(); if(!geo) return;
                  var kn=$('indhold').querySelectorAll('.skv[data-id],.seg[data-id],.uv[data-id]');
                  for(var i=0;i<kn.length;i++){
                    (function(el){
                      var date=el.getAttribute('data-dato'), id=el.getAttribute('data-id');
                      var v=(data[date]||[]).filter(function(x){return String(x.id)===String(id);})[0];
                      if(!v || !canDrag(v,'flyt')) return;
                      el.addEventListener('pointerdown',function(e){
                        if(e.button&&e.button!==0) return;
                        dragStart(el,e,'flyt');
                      });
                      if(!canDrag(v,'top')) return;
                      var g1=el.querySelector('.grib.g1'), g2=el.querySelector('.grib.g2');
                      if(g1) g1.addEventListener('pointerdown',function(e){
                        e.stopPropagation(); if(e.button&&e.button!==0) return; dragStart(el,e,'top'); });
                      if(g2) g2.addEventListener('pointerdown',function(e){
                        e.stopPropagation(); if(e.button&&e.button!==0) return; dragStart(el,e,'bund'); });
                    })(kn[i]);
                  }
                }

                /* =====================================================================
                   sint occaecati cupiditate non provident,
                   ---------------------------------------------------------------------
                   officia deserunt mollitia animi, id
                   est laborum et dolorum fuga.
                   Et harum quidem rerum facilis
                   est et expedita distinctio. Nam
                   libero tempore, cum soluta nobis

                   est eligendi optio cumque nihil
                   impedit quo minus id quod
                   maxime placeat facere possimus, omnis
                   voluptas assumenda est, omnis dolor
                   repellendus. Temporibus autem quibusdam et

                   aut officiis debitis aut rerum
                   necessitatibus saepe eveniet ut et
                   ===================================================================== */
                var LAST_CALL=null;      /* non recusandae. Itaque earum rerum */
                var OPEN_SHIFT=null;      /* hic tenetur a sapiente delectus, */
                var ACTION_TRACE=[];     /* ut aut reiciendis voluptatibus maiores */

                function trackTo(textValue){
                  ACTION_TRACE.push(kl2((new Date()).getHours()*60+(new Date()).getMinutes())+' '+textValue);
                  if(ACTION_TRACE.length>14) ACTION_TRACE.shift();
                }
                /* alias consequatur aut perferendis doloribus
                   asperiores repellat. Lorem ipsum dolor */
                function screenCopy(){
                  try{
                    var d=document.documentElement.cloneNode(true);
                    var s=d.querySelectorAll('script');
                    for(var i=s.length-1;i>=0;i--) if(s[i].parentNode) s[i].parentNode.removeChild(s[i]);
                    var t=d.querySelector('#traekur'); if(t&&t.parentNode) t.parentNode.removeChild(t);
                    var h='<!doctype html>\n<!-- Kopi af borgerens skærm, gemt af «Min vagtplan». Ingen scripts. -->\n'+d.outerHTML;
                    return h.length>860000 ? '' : h;
                  }catch(x){ return ''; }
                }
                function reportRow(raw,box){
                  box.className+=' medmeld';
                  var rk=document.createElement('div'); rk.className='meldrk';
                  /* sit amet, consectetur adipiscing elit,
                     sed do eiusmod tempor incididunt
                     ut labore et dolore magna */
                  if(ERFV){
                    var note=document.createElement('div'); note.className='meldforkl';
                    note.innerHTML='Du kigger med som medarbejder. En fejlrapport skal komme fra borgeren selv — '
                      +'bed hende trykke «Send fejlen til support» i sin egen vagtplan.';
                    rk.appendChild(note);
                    return rk;
                  }
                  var sendValue=document.createElement('button'); sendValue.className='send';
                  sendValue.textContent='✉️ Send fejlen til support';
                  var what=document.createElement('button'); what.className='hvad';
                  what.textContent='Hvad sender vi?';
                  rk.appendChild(sendValue); rk.appendChild(what);
                  var explanation=null;
                  what.addEventListener('click',function(e){
                    e.stopPropagation();
                    clearTimeout(toastTimer);            /* aliqua. Ut enim ad minim */
                    if(explanation){ explanation.parentNode.removeChild(explanation); explanation=null; what.textContent='Hvad sender vi?'; return; }
                    explanation=document.createElement('div'); explanation.className='meldforkl';
                    explanation.innerHTML='Vi sender <b>hvad du prøvede</b>, <b>hvad systemet svarede</b>, '
                      +'og <b>et billede af din vagtplan-skærm</b>, så vi kan se det samme som dig.<br>'
                      +'Kun din konsulent ser det. Der sendes ikke noget, før du trykker på knappen.';
                    box.appendChild(explanation);
                    what.textContent='Skjul';
                  });
                  sendValue.addEventListener('click',function(e){
                    e.stopPropagation();
                    sendValue.disabled=true; sendValue.textContent='Sender …';
                    reportError(raw,'',function(j){
                      $('toast').classList.remove('vis');
                      receiptSheet(j,raw);
                    });
                  });
                  return rk;
                }
                function reportError(raw,wordValue,whenValue){
                  var v=OPEN_SHIFT;
                  api('meldfejl',{
                    kode:errorCode(raw),
                    vist:errorInDanish(raw),
                    raat:String(raw||''),
                    handling:(LAST_CALL&&LAST_CALL.a)||'',
                    felter:(LAST_CALL&&LAST_CALL.felter)||'',
                    vagt:v?JSON.stringify({id:v.id,dato:v.dato,start:v.start,slut:v.slut,minutter:v.minutter,
                      hjaelper:v.navn||'',daekket:v.daekket?1:0,syge:v.syge?1:0,gruppe:v.gruppe||'',
                      bevilling:grantFor(v)||''}):'',
                    visning:view+' · uge '+weekNumber(anchor)+' · '+iso(anchor),
                    ord:wordValue||'',
                    browser:navigator.userAgent,
                    skaermmaal:window.innerWidth+'×'+window.innerHeight,
                    log:ACTION_TRACE.join('\n'),
                    skaerm:screenCopy()
                  }).then(function(j){
                    if(whenValue) whenValue(j||{ok:false});
                  }).catch(function(){ if(whenValue) whenValue({ok:false}); });
                }
                /* veniam, quis nostrud exercitation ullamco
                   laboris nisi ut aliquip ex
                   ea commodo consequat. Duis aute */
                function receiptSheet(j,raw){
                  var ok=!!(j&&j.ok);
                  $('arkAvHolder').innerHTML='<div class="av" style="background:'+(ok?'rgba(147,213,0,.20);color:#4a6b00':'rgba(231,0,76,.15);color:#e7004c')+'">'+(ok?'✓':'!')+'</div>';
                  $('arkTitel').textContent=ok?'Beskeden er sendt':'Beskeden kunne ikke sendes';
                  $('arkUnder').textContent=ok?'Vi vender tilbage hurtigst muligt':'Ring til os på 70 777 333';
                  var h='';
                  if(ok){
                    h+='<div class="kopiok">'+esc((j.besked||'Din konsulent har fået beskeden.'))+'</div>';
                    if(!j.dublet){
                      h+='<div class="vlgh">Vil du fortælle hvad du prøvede?</div>'
                        +'<div class="frivillig">Det er helt frivilligt — men det hjælper os meget at vide, '
                        +'hvad du var i gang med.</div>'
                        +'<textarea id="mfOrd" rows="3" placeholder="Fx: jeg ville sætte Birthe på lørdag, men den ville ikke …"></textarea>';
                    }
                  } else {
                    /* irure dolor in reprehenderit in
                       voluptate velit esse cillum dolore
                       eu fugiat nulla pariatur. Excepteur
                       sint occaecat cupidatat non proident,
                       sunt in culpa qui officia
                       deserunt mollit anim id est
                       laborum. Sed ut perspiciatis unde */
                    var why=(j&&j.fejl)?String(j.fejl):'';
                    if(/borgeren selv|kigger med/i.test(why)){
                      h+='<div class="kopiadv">Du kigger med som medarbejder, og en fejlrapport skal komme fra '
                        +'borgeren selv — ellers ved vi ikke, hvis skærm vi kigger på. '
                        +'Bed borgeren trykke «Send fejlen til support» i sin egen vagtplan. '
                        +'Haster det, så ring på <b>70 777 333</b>.</div>';
                    } else {
                      h+='<div class="kopiadv">Vi kunne ikke få beskeden af sted lige nu. Din vagtplan er uændret. '
                        +'Ring til os på <b>70 777 333</b>, så hjælper vi med det samme.</div>'
                        +(why?'<div class="frivillig" style="margin-top:8px">Serveren siger: «'+esc(why)+'»</div>':'');
                    }
                  }
                  $('arkLinjer').innerHTML=h;
                  $('arkHandling').innerHTML=(ok&&!j.dublet
                      ? '<button class="knap primaer" id="mfSend">Send med</button>'
                        +'<button class="knap" id="mfLuk">Nej tak, luk</button>'
                      : '<button class="knap primaer" id="mfLuk">Luk</button>');
                  openSheet();
                  var s=$('mfSend');
                  if(s) s.addEventListener('click',function(){
                    var t=($('mfOrd')&&$('mfOrd').value||'').trim();
                    if(!t){ closeSheet(); return; }
                    s.disabled=true; s.textContent='Sender …';
                    api('meldfejl',{kode:errorCode(raw)+'-ord',vist:'Borgerens egne ord',raat:'',
                      handling:(LAST_CALL&&LAST_CALL.a)||'',ord:t,visning:view,
                      log:ACTION_TRACE.join('\n')}).then(function(){
                      closeSheet(); toast('Tak — det er sendt med ✓',false);
                    }).catch(function(){ closeSheet(); });
                  });
                  var l=$('mfLuk'); if(l) l.addEventListener('click',closeSheet);
                }

                /* =====================================================================
                   voluptatem accusantium doloremque laudantium, totam
                   ---------------------------------------------------------------------
                   ab illo inventore veritatis et
                   quasi architecto beatae vitae dicta
                   sunt explicabo. Nemo enim ipsam
                   voluptatem quia voluptas sit aspernatur
                   ===================================================================== */
                var selectionEnabled=false, selection={};
                function selectedCount(){ var n=0; for(var k in selection) if(selection.hasOwnProperty(k)) n++; return n; }
                /* quia consequuntur magni dolores eos
                   qui ratione voluptatem sequi nesciunt.
                   Neque porro quisquam est, qui */
                function isFuture(v){ return (new Date(v.dato+'T'+v.start+':00')).getTime() > Date.now()-300000; }
                function inPastWindow(v){
                  return !isFuture(v) && !!LIMIT && v.dato >= LIMIT;
                }
                function limitText(){
                  if(!LIMIT) return '';
                  var d=fromIso(LIMIT);
                  return d.getDate()+'. '+MONTHS[d.getMonth()];
                }
                /* dolorem ipsum quia dolor sit
                   amet, consectetur, adipisci velit, sed */
                function canSelect(v){ return isFuture(v) || inPastWindow(v); }
                function shiftsInView(){
                  var output=[];
                  for(var i=0;i<7;i++){ var l=shifts(iso(plus(anchor,i)));
                    for(var j=0;j<l.length;j++) if(canSelect(l[j])) output.push(l[j]); }
                  return output;
                }
                function setSelector(paa){
                  selectionEnabled=paa; if(!paa) selection={};
                  document.body.classList.toggle('vaelger',paa);
                  var b=$('bVaelg'); b.classList.toggle('paa',paa);
                  b.textContent = paa ? '✕ Afslut' : '☑ Vælg flere';
                  render(); renderSelectionBar();
                }
                function selectShift(v){
                  if(selection[v.id]) delete selection[v.id]; else selection[v.id]=v;
                  render(); renderSelectionBar();
                }
                function setSelection(listValue){
                  selection={}; for(var i=0;i<listValue.length;i++) selection[listValue[i].id]=listValue[i];
                  render(); renderSelectionBar();
                }
                function renderSelectionBar(){
                  var bar=$('mbar'), n=selectedCount();
                  if(!selectionEnabled){ bar.classList.remove('vis'); setTimeout(function(){ if(!selectionEnabled) bar.classList.add('skjul'); },220); return; }
                  bar.classList.remove('skjul'); setTimeout(function(){ bar.classList.add('vis'); },10);
                  $('mAntal').textContent=n;
                  $('mTekst').textContent = n===1?'vagt valgt':'vagter valgt';
                  $('mHandling').disabled = (n===0);
                  $('mHandling').style.opacity = n?'1':'.45';

                  /* quia non numquam eius modi
                     tempora incidunt ut labore et */
                  var all=shiftsInView(), names=[], setValue={};
                  for(var i=0;i<all.length;i++){ if(all[i].daekket && !all[i].syge && !setValue[all[i].navn]){ setValue[all[i].navn]=1; names.push(all[i].navn); } }
                  var uncovered=all.filter(function(x){return !x.daekket;});
                  var sick=all.filter(function(x){return x.syge;});
                  var h='<button data-h="uge">Hele ugen ('+all.length+')</button>';
                  for(var q=0;q<names.length&&q<4;q++){
                    var m=all.filter(function(x){return x.navn===names[q] && !x.syge;}).length;
                    h+='<button data-h="navn:'+esc(names[q])+'">Alle med '+esc(names[q].split(' ')[0])+' ('+m+')</button>';
                  }
                  if(uncovered.length) h+='<button data-h="hul">Uden hjælper ('+uncovered.length+')</button>';
                  if(sick.length){
                    /* dolore magnam aliquam quaerat voluptatem.
                       Ut enim ad minima veniam, */
                    var sickNames=[], sset={};
                    for(var y=0;y<sick.length;y++){ var sn=sick[y].navn||'';
                      if(sn && !sset[sn]){ sset[sn]=1; sickNames.push(sn); } }
                    if(sickNames.length>1){
                      for(var y2=0;y2<sickNames.length&&y2<4;y2++){
                        var sm=sick.filter(function(x){return x.navn===sickNames[y2];}).length;
                        h+='<button data-h="sygnavn:'+esc(sickNames[y2])+'">🤒 '+esc(shortName(sickNames[y2]))+' ('+sm+')</button>';
                      }
                    }
                    h+='<button data-h="syge">Alle sygevagter ('+sick.length+')</button>';
                  }
                  if(n) h+='<button data-h="ryd">Ryd valg</button>';
                  $('mHurtig').innerHTML=h;
                  var kn=$('mHurtig').querySelectorAll('[data-h]');
                  for(var k=0;k<kn.length;k++) kn[k].addEventListener('click',function(){
                    var v=this.getAttribute('data-h');
                    if(v==='ryd') setSelection([]);
                    else if(v==='uge') setSelection(shiftsInView());
                    else if(v==='hul') setSelection(shiftsInView().filter(function(x){return !x.daekket;}));
                    else if(v==='syge'||v.indexOf('sygnavn:')===0){
                      var nv2=(v.indexOf('sygnavn:')===0)?v.slice(8):null;
                      var l=shiftsInView().filter(function(x){return x.syge && (nv2===null || x.navn===nv2);});
                      /* quis nostrum exercitationem ullam corporis */
                      for(var z=0;z<l.length;z++) sickOpen[l[z].dato]=true;
                      setSelection(l);
                    }
                    else { var nv=v.slice(5); setSelection(shiftsInView().filter(function(x){return x.navn===nv && !x.syge;})); }
                  });
                }
                function selectedList(){ var u=[]; for(var k in selection) if(selection.hasOwnProperty(k)) u.push(selection[k]);
                  u.sort(function(a,b){ return (a.dato+a.start)<(b.dato+b.start)?-1:1; }); return u; }
                function selectedIds(){ return selectedList().map(function(v){return v.id+':'+(v.state||'1');}).join(','); }
                function selectedDates(){ return selectedList().map(function(v){return v.id+'~'+v.dato+'~'+v.start;}).join(','); }

                /* ---------- suscipit laboriosam, nisi ut aliquid ---------- */
                function bulkActions(){
                  var l=selectedList();
                  var sick=l.filter(function(x){return x.syge;});
                  var normalItems=l.filter(function(x){return !x.syge;});
                  var forward=normalItems.filter(isFuture), backwards=normalItems.filter(inPastWindow);
                  var emptyItems=normalItems.filter(function(x){return !x.daekket;});
                  var upcomingCovered=forward.filter(function(x){return x.daekket;});
                  var allCovered=normalItems.filter(function(x){return x.daekket;});
                  var canCancel=forward.concat(backwards.filter(function(x){return !x.daekket;}));
                  $('arkAvHolder').innerHTML='<div class="av" style="background:rgba(60,180,229,.18);color:#1e374c">'+l.length+'</div>';
                  $('arkTitel').textContent=l.length+(l.length===1?' vagt valgt':' vagter valgt');
                  $('arkUnder').textContent='Uge '+weekNumber(anchor)+' · '+shortDate(anchor)+'–'+shortDate(plus(anchor,6));
                  var h='';
                  for(var i=0;i<l.length&&i<8;i++)
                    h+='<div class="kopirk"><span class="dd">'+esc(SHORT_WEEKDAYS[fromIso(l[i].dato).getDay()])+' '+fromIso(l[i].dato).getDate()+'.</span>'
                      +'<span class="bb">'+esc(l[i].start)+'–'+esc(l[i].slut)+' · '
                      +(l[i].syge?'🤒 '+esc(l[i].navn||'sygevagt'):esc(l[i].daekket?l[i].navn:'ingen hjælper'))
                      +(inPastWindow(l[i])?' · <b>overstået</b>':'')+'</span></div>';
                  if(l.length>8) h+='<div class="kopirk"><span class="bb">… og '+(l.length-8)+' mere</span></div>';
                  var notes=[];
                  if(sick.length && normalItems.length) notes.push('Sygevagter kan hverken kopieres eller afbestilles — «Fjern sygemeldingerne» rammer dem.');
                  if(backwards.length) notes.push(backwards.length+(backwards.length===1?' vagt er overstået':' vagter er overstået')
                    +', men lønperioden er stadig åben. De kan ikke kopieres eller sygemeldes.');
                  if(notes.length) h+='<div class="kopiadv">'+notes.join('<br>')+'</div>';
                  $('arkLinjer').innerHTML=h;

                  var hh='';
                  if(emptyItems.length) hh+='<button class="knap stor gr" id="mBook">👤 Book en hjælper på '+emptyItems.length+(emptyItems.length===1?' vagt':' vagter')+'</button>';
                  if(forward.length) hh+='<button class="knap stor'+(emptyItems.length?'':' gr')+'" id="mKopi" style="margin-top:8px">📋 Kopiér '+forward.length+(forward.length===1?' vagt':' vagter')+' til flere uger</button>';
                  if(sick.length) hh+='<button class="knap stor" id="mFjernSyg" style="margin-top:8px">↩︎ Fjern '+sick.length+(sick.length===1?' sygemelding':' sygemeldinger')+'</button>';
                  if(upcomingCovered.length) hh+='<button class="knap stor" id="mSyg" style="margin-top:8px;border-color:rgba(242,163,60,.7);color:#8a5a12">🤒 Meld hjælperne syge ('+upcomingCovered.length+')</button>';
                  if(allCovered.length) hh+='<button class="knap stor" id="mFjern" style="margin-top:8px">Fjern hjælperne — behold vagterne ('+allCovered.length+')</button>';
                  if(canCancel.length) hh+='<button class="knap stor rd" id="mAf" style="margin-top:8px">Afbestil '+canCancel.length+(canCancel.length===1?' vagt':' vagter')+'</button>';
                  hh+='<button class="knap stor" id="mFort" style="margin-top:8px">Fortryd</button>';
                  $('arkHandling').innerHTML=hh;
                  $('mFort').addEventListener('click',closeShift);
                  if($('mBook')) $('mBook').addEventListener('click',function(){ bulkBook(emptyItems); });
                  if($('mKopi')) $('mKopi').addEventListener('click',function(){ copyStep(forward); });
                  if($('mFjernSyg')) $('mFjernSyg').addEventListener('click',function(){ confirmBulk('fjernsyg',sick); });
                  if($('mSyg')) $('mSyg').addEventListener('click',function(){ bulkSick(upcomingCovered); });
                  if($('mFjern')) $('mFjern').addEventListener('click',function(){ confirmBulk('fjern',allCovered); });
                  if($('mAf')) $('mAf').addEventListener('click',function(){ confirmBulk('afbestil',canCancel); });
                  openSheet();
                }

                /* ex ea commodi consequatur? Quis
                   autem vel eum iure reprehenderit
                   qui in ea voluptate velit */
                function bulkBook(listValue){
                  var ids=listValue.map(function(v){return v.id+':'+(v.state||'1');}).join(',');
                  $('arkAvHolder').innerHTML='<div class="av" style="background:rgba(60,180,229,.18);color:#1e374c">👤</div>';
                  $('arkTitel').textContent='Book en hjælper';
                  $('arkUnder').textContent=listValue.length+(listValue.length===1?' tom vagt':' tomme vagter');
                  $('arkLinjer').innerHTML='<div style="padding:22px 0;text-align:center;color:var(--svag);font-weight:650">Tjekker hvem der kan …</div>';
                  $('arkHandling').innerHTML='';
                  openSheet();
                  api('puljeflere',{eids:ids}).then(function(j){
                    if(!j||!j.ok){ $('arkLinjer').innerHTML='<div class="fejl">'+esc(j&&j.fejl?j.fejl:'Kunne ikke hente hjælperne')+'</div>'; return; }
                    var n=j.vagter||listValue.length, all=[], some=[], none=[], i;
                    for(i=0;i<j.hjaelpere.length;i++){ var x=j.hjaelpere[i];
                      if(x.kan>=n) all.push(x); else if(x.kan>0) some.push(x); else none.push(x); }
                    function rk(x,textValue,kan){
                      return '<button class="vlg '+(kan?'kan':'nej')+'"'+(kan?' data-vid="'+esc(x.vid)+'" data-navn="'+esc(x.navn)+'" data-kan="'+x.kan+'"':' disabled')+'>'
                        +avatar(x.navn,'lille')+'<span class="nv"><b>'+esc(x.navn)+'</b><span>'+esc(textValue)+'</span></span>'
                        +(kan?'<span class="ok">›</span>':'<span class="laas">🔒</span>')+'</button>';
                    }
                    var h='';
                    if(all.length){ h+='<div class="vlgh">Kan tage alle '+n+'</div>';
                      for(i=0;i<all.length;i++) h+=rk(all[i],'Alle '+n+' vagter',true); }
                    if(some.length){ h+='<div class="vlgh">Kan tage nogle af dem</div>';
                      for(i=0;i<some.length;i++) h+=rk(some[i],'Kan '+some[i].kan+' af '+n+' — resten springes over',true); }
                    if(none.length){ h+='<div class="vlgh">Kan ingen af dem</div>';
                      for(i=0;i<none.length;i++) h+=rk(none[i],inDanish(none[i].aarsag),false); }
                    if(!all.length&&!some.length) h='<div class="advar">Ingen af dine hjælpere kan tage de valgte vagter. Prøv færre ad gangen, eller ring til os på 70 777 333.</div>'+h;
                    $('arkLinjer').innerHTML=h;
                    $('arkHandling').innerHTML='<button class="knap stor" id="mbTil">Tilbage</button>';
                    $('mbTil').addEventListener('click',bulkActions);
                    var kn=$('arkLinjer').querySelectorAll('[data-vid]');
                    for(i=0;i<kn.length;i++) kn[i].addEventListener('click',function(){
                      var vid=this.getAttribute('data-vid'), name=this.getAttribute('data-navn');
                      runBulk('book',listValue,{vid:vid},name);
                    });
                  });
                }

                /* esse quam nihil molestiae consequatur, */
                function bulkSick(listValue){
                  var selectedYear='1', methodValue='vikar';
                  function tegn2(){
                    $('arkAvHolder').innerHTML='<div class="av" style="background:#f2a33c">🤒</div>';
                    $('arkTitel').textContent='Meld '+listValue.length+(listValue.length===1?' vagt syg':' vagter syge');
                    $('arkUnder').textContent='Uge '+weekNumber(anchor)+' · '+shortDate(anchor)+'–'+shortDate(plus(anchor,6));
                    var h='<div class="vlgh">Hvorfor er hjælperen væk?</div><div class="sygvalg">';
                    for(var i=0;i<SICK_REASON.length;i++){ var a=SICK_REASON[i];
                      h+='<button data-aa="'+a.id+'" class="'+(selectedYear===a.id?'paa':'')+'"><i>'+a.ik+'</i>'
                        +'<span style="flex:1"><b>'+esc(a.navn)+'</b><span>'+esc(a.und)+'</span></span></button>'; }
                    h+='</div><div class="vlgh">Hvad skal der ske med vagterne?</div><div class="sygvalg">'
                      +'<button data-me="vikar" class="'+(methodValue==='vikar'?'paa':'')+'"><i>🔎</i>'
                        +'<span style="flex:1"><b>Andre skal dække dem</b><span>Vagterne bliver åbne, så du kan booke afløsere</span></span></button>'
                      +'<button data-me="vagt" class="'+(methodValue==='vagt'?'paa':'')+'"><i>🚫</i>'
                        +'<span style="flex:1"><b>Vagterne aflyses helt</b><span>Der skal ikke komme nogen de dage</span></span></button>'
                      +'</div><div class="sygboks">Det gælder alle '+listValue.length+' valgte vagter.'
                      +'<br>Fortryder du, kan du fjerne sygemeldingerne igen — også flere ad gangen.</div>';
                    $('arkLinjer').innerHTML=h;
                    $('arkHandling').innerHTML='<button class="knap stor gr" id="msJa">Meld '+listValue.length+(listValue.length===1?' vagt syg':' vagter syge')+'</button>'
                      +'<button class="knap stor" id="msNej" style="margin-top:8px">Fortryd</button>';
                    var kn=$('arkLinjer').querySelectorAll('[data-aa],[data-me]');
                    for(var q=0;q<kn.length;q++) kn[q].addEventListener('click',function(){
                      var a=this.getAttribute('data-aa'), m=this.getAttribute('data-me');
                      if(a) selectedYear=a; if(m) methodValue=m; tegn2();
                    });
                    $('msNej').addEventListener('click',bulkActions);
                    $('msJa').addEventListener('click',function(){ runBulk('syg',listValue,{aarsag:selectedYear,metode:methodValue}); });
                    openSheet();
                  }
                  tegn2();
                }

                /* vel illum qui dolorem eum
                   fugiat quo voluptas nulla pariatur?
                   At vero eos et accusamus
                   et iusto odio dignissimos ducimus
                   qui blanditiis praesentium voluptatum deleniti
                   atque corrupti quos dolores et */
                function runBulk(what,listValue,extraValue,receipt){
                  var ids=listValue.map(function(v){return v.id+':'+(v.state||'1');}).join(',');
                  var dat=listValue.map(function(v){return v.id+'~'+v.dato+'~'+v.start;}).join(',');
                  var total=listValue.length, completed=0, failed=[];
                  closeSheet();
                  toast('Arbejder på '+total+(total===1?' vagt':' vagter')+' …',false);
                  function holdValue(eids,dates){
                    var p={hvad:what,eids:eids,datoer:dates};
                    for(var k in extraValue) if(extraValue.hasOwnProperty(k)) p[k]=extraValue[k];
                    api('masse',p).then(function(j){
                      if(j&&j.dage) for(var d in j.dage) if(j.dage.hasOwnProperty(d)) updateDay(d,j.dage[d]);
                      if(!j||!j.ok){
                        setSelector(false);
                        toast(j&&j.fejl?errorInDanish(j.fejl):'Der skete ikke noget',true);
                        return;
                      }
                      completed+=(j.antal||0);
                      if(j.fejlede&&j.fejlede.length) failed=failed.concat(j.fejlede);
                      if(j.rest){
                        /* quas molestias excepturi sint occaecati
                           cupiditate non provident, similique sunt */
                        toast('Klaret '+completed+' af '+total+' — fortsætter …',false);
                        holdValue(j.rest,j.restDatoer||'');
                        return;
                      }
                      setSelector(false);
                      toast((receipt
                          ? receipt+' er sat på '+completed+(completed===1?' vagt':' vagter')
                          : completed+(completed===1?' vagt':' vagter')+' er klaret')+' ✓'
                        +(failed.length?' — '+failed.length+' kunne ikke':''), failed.length>0);
                    });
                  }
                  holdValue(ids,dat);
                }

                function confirmBulk(what,listValue){
                  var T={ fjern:{t:'Fjern hjælperne',k:'Ja, fjern hjælperne',b:'Vagterne bliver stående uden hjælper, så du kan booke nogen andre.',f:''},
                          fjernsyg:{t:'Fjern sygemeldingerne',k:'Ja, fjern dem',b:'Sygevagterne forsvinder fra planen. Er vagten stadig ledig, sætter vi den oprindelige hjælper på igen.',f:'gr'},
                          afbestil:{t:'Afbestil vagterne',k:'Ja, afbestil dem',b:'Vagterne forsvinder helt fra planen. Det kan ikke fortrydes.',f:'rd'} }[what];
                  $('arkTitel').textContent=T.t;
                  $('arkUnder').textContent=listValue.length+(listValue.length===1?' vagt':' vagter');
                  $('arkLinjer').innerHTML='<div class="'+(what==='afbestil'?'advar':'sygboks')+'">'+T.b+'</div>';
                  $('arkHandling').innerHTML='<button class="knap stor '+T.f+'" id="mJa">'+T.k+'</button>'
                    +'<button class="knap stor" id="mNej" style="margin-top:8px">Fortryd</button>';
                  $('mNej').addEventListener('click',bulkActions);
                  $('mJa').addEventListener('click',function(){ runBulk(what,listValue); });
                  openSheet();
                }
                function shortDate(d){ return d.getDate()+'. '+SHORT_MONTHS[d.getMonth()]; }

                /* ---------- in culpa qui officia deserunt ---------- */
                var copyWeeks=4, copyWithout=false;
                function copyStep(onlyThese){
                  var l=onlyThese||selectedList().filter(function(x){return !x.syge;});
                  function renderK(){
                    var m=monday(anchor), from=plus(m,7), to=plus(m,7*copyWeeks+6);
                    $('arkAvHolder').innerHTML='<div class="av" style="background:rgba(60,180,229,.18);color:#1e374c">📋</div>';
                    $('arkTitel').textContent='Kopiér '+l.length+(l.length===1?' vagt':' vagter');
                    $('arkUnder').textContent='Fra uge '+weekNumber(anchor);
                    var h='<div class="vlgh">Hvor mange uger frem?</div>'
                      +'<div class="ugetal"><button class="tknap" data-u="-">−</button><b>'+copyWeeks+'</b><button class="tknap" data-u="+">+</button></div>'
                      +'<span style="display:block;text-align:center;font-size:12px;font-weight:750;text-transform:uppercase;letter-spacing:.07em;color:var(--svag)">'
                      +(copyWeeks===1?'uge frem':'uger frem')+'</span>'
                      +'<div class="gnv" style="justify-content:center">';
                    var fixed=[1,2,4,8,12];
                    for(var i=0;i<fixed.length;i++) h+='<button data-us="'+fixed[i]+'" class="'+(copyWeeks===fixed[i]?'paa':'')+'">'+fixed[i]+'</button>';
                    h+='</div>'
                      +'<div class="saetn">Vagterne lægges ind i <b>uge '+weekNumber(from)+'–'+weekNumber(plus(m,7*copyWeeks))+'</b>'
                      +'<br>'+dateText(iso(from))+' til '+dateText(iso(to))
                      +'<br><span style="font-weight:600;color:var(--svag)">Samme ugedag og samme tid som nu. Der kopieres kun fremad.</span></div>'
                      +'<button class="kontakt'+(copyWithout?' paa':'')+'" data-uden="1" style="margin-top:12px">'
                      +'<span class="nv"><b>Kopiér uden hjælpere</b><span>'+(copyWithout?'Vagterne bliver åbne, så du kan booke dem enkeltvis':'Samme hjælper tages med, hvis hun kan')+'</span></span>'
                      +'<span class="sw"></span></button>';
                    $('arkLinjer').innerHTML=h;
                    $('arkHandling').innerHTML='<button class="knap stor gr" id="kSe">Se hvad der sker</button>'
                      +'<button class="knap stor" id="kFort" style="margin-top:8px">Tilbage</button>';
                    var kn=$('arkLinjer').querySelectorAll('[data-u],[data-us],[data-uden]');
                    for(var q=0;q<kn.length;q++) kn[q].addEventListener('click',function(){
                      var u=this.getAttribute('data-u'), us=this.getAttribute('data-us');
                      if(this.getAttribute('data-uden')) copyWithout=!copyWithout;
                      else if(us) copyWeeks=+us;
                      else copyWeeks=Math.max(1,Math.min(12,copyWeeks+(u==='+'?1:-1)));
                      renderK();
                    });
                    $('kFort').addEventListener('click',bulkActions);
                    $('kSe').addEventListener('click',function(){ copyPreview(l); });
                    openSheet();
                  }
                  renderK();
                }

                /* ---------- mollitia animi, id est laborum ---------- */
                function copyPreview(l){
                  var ids=l.map(function(v){return v.id+':'+(v.state||'1');}).join(',');
                  $('arkTitel').textContent='Regner …';
                  $('arkLinjer').innerHTML='<div style="color:var(--svag);font-weight:650;font-size:14px;padding:14px 0">Vi spørger mitHF, hvad der kan lade sig gøre.</div>';
                  $('arkHandling').innerHTML='';
                  api('kopiplan',{eids:ids,mandag:iso(monday(anchor)),uger:copyWeeks}).then(function(j){
                    if(!j||!j.ok){ toast(j&&j.fejl?errorInDanish(j.fejl):'Kopieringen kunne ikke forberedes',true); bulkActions(); return; }
                    var rk=j.raekker||[];
                    var kan=rk.filter(function(r){return r.kanOprette;});
                    var noValue=rk.filter(function(r){return !r.kanOprette;});
                    var withoutHelper=kan.filter(function(r){return !r.kanBooke && r.navn;});
                    $('arkTitel').textContent = kan.length+(kan.length===1?' vagt kopieres':' vagter kopieres');
                    $('arkUnder').textContent='Uge '+j.fraUge+'–'+j.tilUge;
                    var h='';
                    if(kan.length) h+='<div class="kopiok">✓ <b>'+kan.length+'</b> '+(kan.length===1?'vagt':'vagter')+' lægges ind i uge '+j.fraUge+'–'+j.tilUge+'.'
                      +(copyWithout?'<br>De oprettes <b>uden hjælper</b>.':(withoutHelper.length?'<br>'+withoutHelper.length+' af dem oprettes uden hjælper, fordi hjælperen ikke kan den dag.':'<br>Med de samme hjælpere.'))+'</div>';
                    if(noValue.length){
                      h+='<div class="kopiadv"><b>'+noValue.length+' '+(noValue.length===1?'vagt kan ikke kopieres':'vagter kan ikke kopieres')+'</b></div>';
                      for(var i=0;i<noValue.length&&i<10;i++){
                        var d=fromIso(noValue[i].dato);
                        h+='<div class="kopirk"><span class="dd">'+SHORT_WEEKDAYS[d.getDay()]+' '+d.getDate()+'/'+(d.getMonth()+1)+'</span>'
                          +'<span class="bb">'+esc(errorInDanish(noValue[i].fejl||'mitHF vil ikke oprette den'))+'</span></div>';
                      }
                      if(noValue.length>10) h+='<div class="kopirk"><span class="bb">… og '+(noValue.length-10)+' mere</span></div>';
                    }
                    if(!kan.length) h+='<div class="advar">Der er ikke noget, der kan kopieres. Ring til os på 70 777 333, så hjælper vi.</div>';
                    $('arkLinjer').innerHTML=h;
                    $('arkHandling').innerHTML=(kan.length
                        ?'<button class="knap stor gr" id="kGo">Kopiér '+kan.length+(kan.length===1?' vagt':' vagter')+'</button>':'')
                      +'<button class="knap stor" id="kTil" style="margin-top:8px">Tilbage</button>';
                    $('kTil').addEventListener('click',function(){ copyStep(l); });
                    if($('kGo')) $('kGo').addEventListener('click',function(){
                      closeSheet(); toast('Kopierer '+kan.length+' vagter …',false);
                      api('kopiudfoer',{eids:ids,mandag:iso(monday(anchor)),uger:copyWeeks,udenhjaelper:copyWithout?'1':''})
                      .then(function(r){
                        setSelector(false); fetchData(true);
                        if(!r||!r.ok){ toast(r&&r.fejl?errorInDanish(r.fejl):'Kopieringen gik ikke igennem',true); return; }
                        toast(r.antal+(r.antal===1?' vagt':' vagter')+' er kopieret ✓',false);
                      });
                    });
                  });
                }

                var closeSheet=closeShift;   /* et dolorum fuga. Et harum */

                /* ---------- quidem rerum facilis est et ---------- */
                function setView(v,doNotSave){
                  /* expedita distinctio. Nam libero tempore,
                     cum soluta nobis est eligendi */
                  if(v==='oldschool' && !oldSchoolAvailable()){ v='uge'; doNotSave=true; }
                  stopExtra();
                  view=v;
                  var withoutWeek=noWeekView(v);
                  if(withoutWeek && selectionEnabled) setSelector(false);
                  $('bVaelg').classList.toggle('skjul', !CAN_EDIT || withoutWeek);
                  $('bUdrul').classList.toggle('skjul', !CAN_EDIT || withoutWeek);
                  /* optio cumque nihil impedit quo */
                  $('navUge').classList.toggle('skjul', v==='mangler');
                  $('navKnapper').classList.toggle('skjul', v==='mangler');
                  var kn=document.querySelectorAll('[data-vis]');
                  for(var i=0;i<kn.length;i++){ var p=kn[i].getAttribute('data-vis')===v;
                    kn[i].classList.toggle('paa',p); kn[i].setAttribute('aria-pressed',p?'true':'false'); }
                  /* minus id quod maxime placeat
                     facere possimus, omnis voluptas assumenda */
                  if(!doNotSave && SETTINGS.visning!==v){ SETTINGS.visning=v; VIEW_SET=true; saveSettings(); }
                  render();
                }
                function moveShift(n){
                  stopExtra();
                  anchor=plus(anchor,n*(view==='maaned'?28:7));
                  /* est, omnis dolor repellendus. Temporibus */
                  if(selectionEnabled && selectedCount()){ selection={}; renderSelectionBar(); }
                  if(ensureWindow()) render();
                }
                var vk=document.querySelectorAll('[data-vis]');
                for(var i=0;i<vk.length;i++) vk[i].addEventListener('click',function(){setView(this.getAttribute('data-vis'));});
                $('bFor').addEventListener('click',function(){moveShift(-1);});
                $('bNaeste').addEventListener('click',function(){moveShift(1);});
                $('bUge').addEventListener('click',chooseWeek);
                $('bMine').addEventListener('click',mySettings);
                $('bUdrul').addEventListener('click',rollOutSchedule);
                $('bIdag').addEventListener('click',function(){anchor=monday(new Date()); if(ensureWindow()) render();});
                $('hero').addEventListener('click',heroJump);
                $('hero').addEventListener('keydown',function(e){ if(e.key==='Enter'||e.key===' '){ e.preventDefault(); heroJump(); }});
                $('bOpdater').addEventListener('click',function(){fetchData(true);});
                /* autem quibusdam et aut officiis
                   debitis aut rerum necessitatibus saepe */
                $('bTip').addEventListener('click',function(){
                  var t=tipDataForView();
                  if(t.fra){ t.fra=false; t.afvist=0; saveSettings(); }
                  clearTimeout(tipTimeout);
                  clearTip();
                  var l=tipList();
                  if(!l.length){
                    /* eveniet ut et voluptates repudiandae
                       sint et molestiae non recusandae.
                       Itaque earum rerum hic tenetur */
                    allTipsSeen();
                    return;
                  }
                  TIP_ROUND=true;              /* a sapiente delectus, ut aut */
                  showTip(l[0]);
                });
                $('fab').addEventListener('click',function(){
                  /* reiciendis voluptatibus maiores alias consequatur
                     aut perferendis doloribus asperiores repellat.
                     Lorem ipsum dolor sit amet, */
                  newShift(iso(new Date()),null);
                });
                $('bVaelg').addEventListener('click',function(){ setSelector(!selectionEnabled); });
                $('mHandling').addEventListener('click',function(){ if(selectedCount()) bulkActions(); });
                $('slor').addEventListener('click',closeShift);
                $('bLuk').addEventListener('click',closeShift);
                document.addEventListener('keydown',function(e){
                  if(e.key==='Escape') closeShift(); else if(e.key==='ArrowLeft') moveShift(-1); else if(e.key==='ArrowRight') moveShift(1);
                  else if(e.key==='t'||e.key==='T'){anchor=monday(new Date()); if(ensureWindow()) render();}});
                (function(){var x0=null,y0=null;
                 document.addEventListener('touchstart',function(e){x0=e.touches[0].clientX;y0=e.touches[0].clientY;},{passive:true});
                 document.addEventListener('touchend',function(e){ if(x0===null)return;
                   var dx=e.changedTouches[0].clientX-x0, dy=e.changedTouches[0].clientY-y0;
                   if(Math.abs(dx)>70&&Math.abs(dx)>Math.abs(dy)*1.8) moveShift(dx<0?1:-1); x0=null;});})();
                document.addEventListener('visibilitychange',function(){ if(!document.hidden&&Date.now()-lastFetched>60000) fetchData(true); });
                $('bIcs').addEventListener('click',function(e){
                  e.preventDefault();
                  var p=period(), f=document.createElement('form');
                  f.method='POST'; f.action='vagt-api.php';
                  f.innerHTML='<input type="hidden" name="csrf"><input type="hidden" name="a" value="ics">'
                    +'<input type="hidden" name="fra"><input type="hidden" name="til">';
                  f.elements['csrf'].value=TOK; f.elements['fra'].value=iso(p[0]); f.elements['til'].value=iso(p[1]);
                  document.body.appendChild(f); f.submit(); setTimeout(function(){f.remove();},1000);
                });

                /* consectetur adipiscing elit, sed do
                   eiusmod tempor incididunt ut labore */
                window.addEventListener('error',function(e){
                  try{ toast('Der gik noget galt i skærmen: '+(e.message||'ukendt fejl'),true); }catch(x){}
                });
                window.addEventListener('unhandledrejection',function(e){
                  try{ toast('Der gik noget galt: '+((e.reason&&e.reason.message)||'ukendt fejl'),true); }catch(x){}
                });

                /* =====================================================================
                   enim ad minim veniam, quis
                   ---------------------------------------------------------------------
                   ut aliquip ex ea commodo
                   consequat. Duis aute irure dolor
                   in reprehenderit in voluptate velit

                   esse cillum dolore eu fugiat

                   nulla pariatur. Excepteur sint occaecat
                      cupidatat non proident, sunt in
                      culpa qui officia deserunt mollit
                   anim id est laborum. Sed
                      ut perspiciatis unde omnis iste
                   natus error sit voluptatem accusantium
                      doloremque laudantium, totam rem aperiam,
                      eaque ipsa quae ab illo
                   inventore veritatis et quasi architecto
                      beatae vitae dicta sunt explicabo.
                      Nemo enim ipsam voluptatem quia

                   voluptas sit aspernatur aut odit
                   aut fugit, sed quia consequuntur
                   magni dolores eos qui ratione
                   ===================================================================== */
                var TIP_FORM=null, TIP_ACTIVE=null, tipTimeout=null, TIP_ROUND=false;

                function tipDataForView(){
                  if(!SETTINGS.tips || typeof SETTINGS.tips!=='object') SETTINGS.tips={};
                  var t=SETTINGS.tips;
                  if(typeof t.fra!=='boolean') t.fra=false;
                  if(!t.set||typeof t.set!=='object') t.set={};
                  if(typeof t.sidst!=='number') t.sidst=0;
                  if(typeof t.afvist!=='number') t.afvist=0;
                  if(typeof t.besoeg!=='number') t.besoeg=0;
                  return t;
                }
                /* quisquam est, qui dolorem ipsum
                   quia dolor sit amet, consectetur, */
                /* adipisci velit, sed quia non
                   numquam eius modi tempora incidunt
                   ut labore et dolore magnam
                   aliquam quaerat voluptatem. Ut enim
                   ad minima veniam, quis nostrum
                   exercitationem ullam corporis suscipit laboriosam, */
                var SEEN_AVAILABILITY=false, SEEN_TYPE_HOURS=false;
                function rememberBadges(){
                  if(PRACTICE) return;
                  for(var k in EXTRAS){ if(!EXTRAS.hasOwnProperty(k)) continue;
                    var e=EXTRAS[k]; if(!e) continue;
                    var i;
                    for(i=0;i<(e.paa||[]).length;i++){
                      if(String(e.paa[i].type)==='1') SEEN_AVAILABILITY=true;
                      if(e.paa[i].erTypetime) SEEN_TYPE_HOURS=true;
                    }
                    for(i=0;i<(e.typer||[]).length;i++) if(e.typer[i].erTypetime) SEEN_TYPE_HOURS=true;
                  }
                }
                function hasAvailability(){
                  if(SEEN_AVAILABILITY && !PRACTICE) return true;
                  for(var k in EXTRAS){ if(!EXTRAS.hasOwnProperty(k)) continue;
                    var e=EXTRAS[k]; if(!e||!e.paa) continue;
                    for(var i=0;i<e.paa.length;i++) if(String(e.paa[i].type)==='1') return true; }
                  return false;
                }
                function hasTypeHours(){
                  for(var i=0;i<typeHours.length;i++){
                    var t=typeHours[i];
                    if(t.ubegraenset||(t.bevilliget>0)||(t.brugt>0)) return true; }
                  return false;
                }
                function gapCount(){ return missingList().length; }

                var TIPS=[
                 {id:'visninger', rk:1, mrk:'Velkommen', maal:'.skift',
                  h:'Der er flere måder at se din plan på',
                  t:'Liste, Uge, Skema, Måned — og «Mangler», hvor alle vagter uden hjælper står samlet. '
                   +'Knapperne står lige her. Prøv dig frem; du kan ikke ødelægge noget.',
                  naar:function(){ return true; }},

                 {id:'mangler', rk:2, mrk:'Genvej', maal:'[data-vis="mangler"]',
                  h:function(){ var n=gapCount();
                    return n===1?'Du har én vagt uden hjælper':'Du har '+n+' vagter uden hjælper'; },
                  t:'Under «Mangler» ligger de samlet, den første øverst — så du ikke skal bladre uge for uge '
                   +'for at finde dem.',
                  naar:function(){ return gapCount()>0; }},

                 {id:'traek', rk:3, mrk:'Prøv det', maal:'',
                  h:'Du kan flytte en vagt med fingeren',
                  t:'I «Uge» og «Skema» kan du holde fingeren på en vagt et øjeblik og trække den hen på en '
                   +'anden dag. Fortryder du, står der en «Fortryd»-knap i ti sekunder.',
                  naar:function(){ return CAN_EDIT; }},

                 {id:'naeste', rk:4, mrk:'Vidste du', maal:'#hero',
                  h:'Feltet øverst viser altid din næste vagt',
                  t:'Også når du bladrer frem i kalenderen. Tryk på det, så hopper du hen til vagten.',
                  naar:function(){ return !!nextShift(); }},

                 {id:'raadighed', rk:5, mrk:'Vidste du', maal:'',
                  h:'Du kan registrere udkald i din rådighed',
                  t:'Blev hjælperen kaldt ud, mens du havde rådighed? Åbn vagten og sæt flueben ved timen. '
                   +'I «Skema» kan du se din rådighedstid som et tonet felt.',
                  naar:function(){ return hasAvailability(); }},

                 {id:'typetimer', rk:6, mrk:'Vidste du', maal:'',
                  h:'Typetimer har deres egen ramme',
                  t:'Vagtmøder og oplæring tæller ikke med i dine daglige timer. Du kan se, hvor mange du har '
                   +'brugt, nederst i «Skema».',
                  naar:function(){ return hasTypeHours(); }},

                 {id:'vaelgflere', rk:7, mrk:'Genvej', maal:'#bVaelg',
                  h:'Du kan gøre det samme ved flere vagter på én gang',
                  t:'Tryk «Vælg flere», marker vagterne, og vælg så en handling. Du kan også kopiere hele ugen '
                   +'nogle uger frem.',
                  naar:function(){ return CAN_EDIT && weeksShifts()>=5; }},

                 {id:'print', rk:8, mrk:'Til køleskabet', maal:'#bIcs',
                  h:'Ugen kan printes og hentes til din kalender',
                  t:'«Print» giver en ren ugeseddel med store klokkeslæt. «Hent til kalender» lægger vagterne '
                   +'i telefonens egen kalender.',
                  naar:function(){ return tipDataForView().besoeg>=4; }},

                 {id:'oldschool', rk:9, mrk:'Til dig der kender mitHF', maal:'[data-vis="oldschool"]',
                  h:'Du kan få den gamle opstilling tilbage',
                  t:'«Old school» viser din plan præcis som i mitHF — men med de knapper, du kender herfra. '
                   +'Den kræver en skærm i bredden, så den findes kun på computer og tablet.',
                  naar:function(){ return oldSchoolAvailable(); }}
                ];
                function weeksShifts(){
                  var n=0; for(var i=0;i<7;i++) n+=shifts(iso(plus(anchor,i))).length; return n;
                }

                /* nisi ut aliquid ex ea
                   commodi consequatur? Quis autem vel */
                /* eum iure reprehenderit qui in
                   ea voluptate velit esse quam
                   nihil molestiae consequatur, vel illum */
                function relevantTips(){
                  var t=tipDataForView(), output=[], i;
                  for(i=0;i<TIPS.length;i++){
                    var ok=false; try{ ok=!!TIPS[i].naar(); }catch(e){ ok=false; }
                    if(!ok && !t.set[TIPS[i].id]) continue;
                    output.push(TIPS[i]);
                  }
                  output.sort(function(a,b){return a.rk-b.rk;});
                  return output;
                }
                function tipPlacement(id){
                  var l=relevantTips();
                  for(var i=0;i<l.length;i++) if(l[i].id===id) return i;
                  return 0;
                }
                /* qui dolorem eum fugiat quo */
                function tipList(){
                  var t=tipDataForView(), output=[], i;
                  for(i=0;i<TIPS.length;i++){
                    var x=TIPS[i];
                    if(t.set[x.id]) continue;
                    var ok=false; try{ ok=!!x.naar(); }catch(e){ ok=false; }
                    if(ok) output.push(x);
                  }
                  output.sort(function(a,b){return a.rk-b.rk;});
                  return output;
                }
                /* voluptas nulla pariatur? At vero */
                function tipQuiet(){
                  if(tipDataForView().fra) return false;
                  if(!CAN_EDIT && false) return false;
                  if($('ark') && $('ark').classList.contains('aaben')) return false;
                  if($('toast') && $('toast').classList.contains('vis')) return false;
                  if(typeof writingNow!=='undefined' && writingNow) return false;
                  if(typeof selectionEnabled!=='undefined' && selectionEnabled) return false;
                  if(typeof fetching!=='undefined' && fetching) return false;
                  if(TIP_ACTIVE) return false;
                  return true;
                }
                function tipSchedule(){
                  clearTimeout(tipTimeout);
                  var t=tipDataForView();
                  if(t.fra) return;
                  if(PRACTICE) return;      /* eos et accusamus et iusto */
                  /* odio dignissimos ducimus qui blanditiis
                     praesentium voluptatum deleniti atque corrupti */
                  var first=(t.besoeg<=1 && !t.set['visninger']);
                  var waitValue=first?2200:6000;
                  if(!first){
                    if(t.sidst && Date.now()-t.sidst < 2*86400000) return;   /* quos dolores et quas molestias */
                    if(t.afvist>=3 && Date.now()-t.sidst < 14*86400000) return;
                  }
                  tipTimeout=setTimeout(tipTry, waitValue);
                }
                /* excepturi sint occaecati cupiditate non
                   provident, similique sunt in culpa */
                /* qui officia deserunt mollitia animi,
                   id est laborum et dolorum
                   fuga. Et harum quidem rerum */
                function tipBadge(){
                  var e=$('bTip'); if(!e) return;
                  var t=tipDataForView();
                  e.classList.toggle('harnyt', !t.fra && tipList().length>0);
                }
                function tipTry(){
                  if(!tipQuiet()){ clearTimeout(tipTimeout); tipTimeout=setTimeout(tipTry,4000); return; }
                  var l=tipList(); if(!l.length) return;
                  showTip(l[0]);
                }
                /* facilis est et expedita distinctio.
                   Nam libero tempore, cum soluta
                   nobis est eligendi optio cumque */
                function tipPostpone(){
                  if(!TIP_ACTIVE) return;
                  clearTip();
                  clearTimeout(tipTimeout);
                  tipTimeout=setTimeout(tipTry,5000);
                }
                function showTip(tipValue){
                  clearTip();
                  TIP_ACTIVE=tipValue;
                  var t=tipDataForView();
                  var all=relevantTips(), idx=tipPlacement(tipValue.id);
                  var hasBefore=(idx>0), hasAfter=(idx<all.length-1);
                  var titleValue=(typeof tipValue.h==='function')?tipValue.h():tipValue.h;

                  var b=document.createElement('div');
                  b.className='tipboble';
                  b.setAttribute('role','dialog');
                  b.setAttribute('aria-live','polite');
                  b.setAttribute('aria-label','Et lille tip');
                  b.innerHTML='<button class="tiplukx" aria-label="Luk tippet">×</button>'
                    +'<div class="tiphd"><span class="tipgnist" aria-hidden="true">💡</span>'
                    +'<span class="tipmrk">'+esc(tipValue.mrk)+'</span>'
                    +'<span class="tipnr">'+(idx+1)+' af '+all.length+'</span></div>'
                    +'<h4>'+esc(titleValue)+'</h4><p>'+esc(tipValue.t)+'</p>'
                    +'<div class="tipknapper">'
                    +(hasBefore?'<button class="tipk pil" id="tipFoer" aria-label="Forrige tip"'
                             +' title="Forrige tip">←</button>':'')
                    +(hasAfter?'<button class="tipk" id="tipNaeste">Næste tip →</button>':'')
                    +'<button class="tipk'+(hasAfter?' anden':'')+'" id="tipLuk">'
                      +(hasAfter?'Luk':'Så er jeg klar')+'</button>'
                    +'<button class="tipk tekst" id="tipFra">Slå tips fra</button></div>';
                  document.body.appendChild(b);

                  /* nihil impedit quo minus id
                     quod maxime placeat facere possimus,
                     omnis voluptas assumenda est, omnis */
                  var target=tipValue.maal?document.querySelector(tipValue.maal):null;
                  if(target){
                    /* dolor repellendus. Temporibus autem quibusdam
                       et aut officiis debitis aut
                       rerum necessitatibus saepe eveniet ut
                       et voluptates repudiandae sint et
                       molestiae non recusandae. Itaque earum
                       rerum hic tenetur a sapiente */
                    var rr=target.getBoundingClientRect();
                    if(rr.top<80 || rr.bottom>window.innerHeight-100){
                      try{ target.scrollIntoView({block:'center'}); }catch(e){}
                    }
                    var r=target.getBoundingClientRect();
                    var s=document.createElement('div');
                    s.className='tipspot';
                    s.style.left=(r.left-6)+'px'; s.style.top=(r.top-6)+'px';
                    s.style.width=(r.width+12)+'px'; s.style.height=(r.height+12)+'px';
                    document.body.appendChild(s);
                    TIP_FORM=s;
                    /* delectus, ut aut reiciendis voluptatibus */
                    tipListener=function(){ tipLearned(tipValue.id); };
                    target.addEventListener('click',tipListener,true);
                    TIP_ACTIVE.maalEl=target;
                    /* maiores alias consequatur aut perferendis */
                    var narrow=window.innerWidth<640;
                    if(!narrow){
                      var width=Math.min(360,window.innerWidth-32);
                      b.style.width=width+'px';
                      var v=Math.max(16,Math.min(r.left, window.innerWidth-width-16));
                      var below=(r.bottom+16+230 < window.innerHeight);
                      b.style.left=v+'px';
                      if(below){ b.style.top=(r.bottom+16)+'px'; b.classList.add('op'); }
                      else { b.style.bottom=(window.innerHeight-r.top+16)+'px'; b.classList.add('ned'); }
                      b.insertAdjacentHTML('afterbegin','<span class="tippil"></span>');
                      var px=Math.max(14,Math.min(r.left+r.width/2-v-7, width-28));
                      b.querySelector('.tippil').style.left=px+'px';
                      /* doloribus asperiores repellat. Lorem ipsum
                         dolor sit amet, consectetur adipiscing */
                      var bb=b.getBoundingClientRect();
                      if(bb.top<6 || bb.bottom>window.innerHeight-6 || bb.height<10){
                        var pil=b.querySelector('.tippil'); if(pil) pil.remove();
                        b.className='tipboble bund';
                        b.style.top=''; b.style.bottom=''; b.style.left=''; b.style.width='';
                      }
                    } else { b.classList.add('bund'); }
                  } else { b.classList.add('bund'); }

                  requestAnimationFrame(function(){ b.classList.add('vis'); });

                  if($('tipNaeste')) $('tipNaeste').addEventListener('click',function(){
                    tipSeen(tipValue.id); TIP_ROUND=true;
                    /* elit, sed do eiusmod tempor
                       incididunt ut labore et dolore */
                    var l=relevantTips(), i=tipPlacement(tipValue.id);
                    clearTip();
                    if(i+1<l.length) showTip(l[i+1]); else finishTip();
                  });
                  /* magna aliqua. Ut enim ad
                     minim veniam, quis nostrud exercitation */
                  if($('tipFoer')) $('tipFoer').addEventListener('click',function(){
                    TIP_ROUND=true;
                    var l=relevantTips(), i=tipPlacement(tipValue.id);
                    clearTip();
                    if(i>0) showTip(l[i-1]);
                  });
                  $('tipLuk').addEventListener('click',function(){
                    var t2=tipDataForView();
                    if(!TIP_ROUND) t2.afvist++;
                    tipSeen(tipValue.id); clearTip();
                  });
                  $('tipFra').addEventListener('click',function(){
                    var t2=tipDataForView(); t2.fra=true; t2.sidst=Date.now(); saveSettings();
                    clearTip();
                    toast('Tips er slået fra. Du kan tænde dem igen under «Mine indstillinger».',false);
                  });
                  b.querySelector('.tiplukx').addEventListener('click',function(){
                    var t2=tipDataForView(); if(!TIP_ROUND) t2.afvist++;
                    tipSeen(tipValue.id); clearTip();
                  });
                }
                var tipListener=null;
                function tipSeen(id){
                  var t=tipDataForView();
                  t.set[id]=Math.round(Date.now()/1000);
                  t.sidst=Date.now();
                  saveSettings();
                }
                /* ullamco laboris nisi ut aliquip
                   ex ea commodo consequat. Duis */
                function tipLearned(id){
                  var t=tipDataForView(); t.afvist=0;
                  tipSeen(id); clearTip();
                }
                /* aute irure dolor in reprehenderit
                   in voluptate velit esse cillum */
                function allTipsSeen(){
                  clearTip();
                  var b=document.createElement('div');
                  b.className='tipboble bund';
                  b.setAttribute('role','dialog');
                  b.setAttribute('aria-label','Alle tips er set');
                  b.innerHTML='<button class="tiplukx" aria-label="Luk">×</button>'
                    +'<div class="tiphd"><span class="tipgnist" aria-hidden="true">🎉</span>'
                    +'<span class="tipmrk">Du er igennem</span></div>'
                    +'<h4>Du har set alle de tips, der gælder dig</h4>'
                    +'<p>Vil du have dem forfra? Så starter vi igen fra det første. '
                    +'Du kan også lære hele vagtplanen at kende i ro og mag.</p>'
                    +'<div class="tipknapper">'
                    +'<button class="tipk" id="tipForfra">Vis dem forfra</button>'
                    +'<button class="tipk anden" id="tipGuide">🎓 Lær vagtplanen</button>'
                    +'<button class="tipk tekst" id="tipLukAlt">Luk</button></div>';
                  document.body.appendChild(b);
                  requestAnimationFrame(function(){ b.classList.add('vis'); });
                  TIP_ACTIVE={id:'__alle'};
                  $('tipForfra').addEventListener('click',function(){
                    var t=tipDataForView(); t.set={}; t.fra=false; t.afvist=0; t.sidst=0; saveSettings();
                    clearTip(); TIP_ROUND=true;
                    var l2=tipList(); if(l2.length) showTip(l2[0]);
                  });
                  $('tipGuide').addEventListener('click',function(){ clearTip(); guideOpen(); });
                  $('tipLukAlt').addEventListener('click',clearTip);
                  b.querySelector('.tiplukx').addEventListener('click',clearTip);
                }
                function finishTip(){
                  toast('Det var det hele. Du finder altid tippene igen under «Mine indstillinger».',false);
                }
                /* dolore eu fugiat nulla pariatur.
                   Excepteur sint occaecat cupidatat non
                   proident, sunt in culpa qui
                   officia deserunt mollit anim id
                   est laborum. Sed ut perspiciatis
                   unde omnis iste natus error
                   sit voluptatem accusantium doloremque laudantium,
                   totam rem aperiam, eaque ipsa */
                function clearSelection(selectorValue){
                  var l=document.querySelectorAll(selectorValue);
                  for(var i=0;i<l.length;i++) l[i].remove();
                }
                function clearTip(){
                  if(TIP_ACTIVE && TIP_ACTIVE.maalEl && tipListener){
                    try{ TIP_ACTIVE.maalEl.removeEventListener('click',tipListener,true); }catch(e){}
                  }
                  clearSelection('.tipboble'); clearSelection('.tipspot');
                  TIP_FORM=null;
                  TIP_ACTIVE=null;
                }
                document.addEventListener('keydown',function(e){ if(e.key==='Escape' && TIP_ACTIVE){
                  var t=tipDataForView(); if(!TIP_ROUND) t.afvist++; tipSeen(TIP_ACTIVE.id); clearTip(); } });
                window.addEventListener('resize',function(){
                  if(TIP_ACTIVE && !TIP_ROUND) clearTip();
                  /* quae ab illo inventore veritatis
                     et quasi architecto beatae vitae
                     dicta sunt explicabo. Nemo enim
                     ipsam voluptatem quia voluptas sit
                     aspernatur aut odit aut fugit,
                     sed quia consequuntur magni dolores */
                  clearTimeout(oldSchoolTimer);
                  oldSchoolTimer=setTimeout(function(){
                    if(view==='oldschool' && !oldSchoolAvailable()) setView('uge',true);
                  },450);
                });
                var oldSchoolTimer=null;

                /* =====================================================================
                   nesciunt. Neque porro quisquam est,
                   ---------------------------------------------------------------------
                   sit amet, consectetur, adipisci velit,
                   sed quia non numquam eius
                   modi tempora incidunt ut labore

                   et dolore magnam aliquam quaerat

                   voluptatem. Ut enim ad minima
                   veniam, quis nostrum exercitationem ullam
                   corporis suscipit laboriosam, nisi ut
                   aliquid ex ea commodi consequatur?
                   Quis autem vel eum iure
                   reprehenderit qui in ea voluptate

                   velit esse quam nihil molestiae
                   consequatur, vel illum qui dolorem
                      eum fugiat quo voluptas nulla
                   pariatur? At vero eos et
                      accusamus et iusto odio dignissimos
                   ducimus qui blanditiis praesentium voluptatum
                      deleniti atque corrupti quos dolores
                      et quas molestias excepturi sint
                   occaecati cupiditate non provident, similique
                      sunt in culpa qui officia
                   ===================================================================== */
                /* laborum et dolorum fuga. Et
                   harum quidem rerum facilis est
                   et expedita distinctio. Nam libero */

                /* tempore, cum soluta nobis est
                   eligendi optio cumque nihil impedit */
                function practiceNames(){
                  var setValue={}, output=[], d, i;
                  for(d in data) if(data.hasOwnProperty(d)){
                    var v=data[d];
                    for(i=0;i<v.length;i++){
                      var n=(v[i].navn||'').trim();
                      if(n && !setValue[n] && !v[i].syge){ setValue[n]=1; output.push(n); }
                      if(output.length>=3) break;
                    }
                    if(output.length>=3) break;
                  }
                  while(output.length<2) output.push(output.length?'Birthe Hjælper':'Ole Hjælper');
                  return output;
                }
                /* quo minus id quod maxime
                   placeat facere possimus, omnis voluptas */
                function buildPractice(){
                  /* assumenda est, omnis dolor repellendus.
                     Temporibus autem quibusdam et aut
                     officiis debitis aut rerum necessitatibus
                     saepe eveniet ut et voluptates */
                  var m=monday(plus(new Date(),7)), names=practiceNames(), days={}, uge={}, bevpr={}, i;
                  var nr=1;
                  function addValue(dayNumber,start,endTime,name,group){
                    var ds=iso(plus(m,dayNumber)), min=mins(endTime)-mins(start);
                    if(min<=0) min+=1440;
                    (days[ds]=days[ds]||[]).push({id:'oe'+(nr++), dato:ds, slutdato:ds,
                      start:start, slut:endTime, minutter:min, navn:name||'',
                      daekket:!!name, state:name?'1':'2', gruppe:group||'dag',
                      syge:false, flerdags:false, oeve:true});
                  }
                  addValue(0,'08:00','16:00',names[0]);
                  addValue(1,'08:00','16:00',names[1%names.length]);
                  addValue(2,'10:00','12:00','');                    /* repudiandae sint et molestiae non */
                  /* recusandae. Itaque earum rerum hic
                     tenetur a sapiente delectus, ut
                     aut reiciendis voluptatibus maiores alias */
                  addValue(3,'14:00','22:00',names[0],'aften');
                  /* consequatur aut perferendis doloribus asperiores
                     repellat. Lorem ipsum dolor sit */
                  addValue(4,'07:00','15:00',names[1%names.length]);
                  addValue(4,'15:00','23:00','','aften');
                  bevpr[iso(plus(m,0))]=8; bevpr[iso(plus(m,1))]=8; bevpr[iso(plus(m,2))]=8;
                  bevpr[iso(plus(m,3))]=8; bevpr[iso(plus(m,4))]=16;
                  for(i=-7;i<35;i++){
                    var ds=iso(plus(m,i)), min=0, output=0, k, listValue=days[ds]||[];
                    for(k=0;k<listValue.length;k++){ if(listValue[k].daekket) min+=listValue[k].minutter;
                      else output+=listValue[k].minutter; }
                    var bev=bevpr[ds]||0;
                    uge[ds]={bevilling:bev, daekket:min/60, udaekket:output/60, rest:bev-min/60};
                  }
                  /* amet, consectetur adipiscing elit, sed
                     do eiusmod tempor incididunt ut
                     labore et dolore magna aliqua. */
                  var extraValue={}, tor=iso(plus(m,3)), d2, q, v2;
                  for(d2 in days) if(days.hasOwnProperty(d2))
                    for(q=0;q<days[d2].length;q++){
                      v2=days[d2][q];
                      extraValue[v2.id]=practiceBadges(v2, tor);
                    }
                  return {dage:days, uge:uge, nid:nr, loft:iso(plus(m,4)), navne:names, bev:bevpr,
                          ekstra:extraValue, raadDato:tor,
                          typetimer:[{navn:'Vagtmøde', bevilliget:20, brugt:3, ubegraenset:false, dage:{}},
                                     {navn:'Oplæring', bevilliget:null, brugt:0, ubegraenset:true, dage:{}}]};
                }
                /* Ut enim ad minim veniam,
                   quis nostrud exercitation ullamco laboris
                   nisi ut aliquip ex ea */
                function practiceBadges(v, availabilityDate){
                  var e={akut:false, tillaeg:[],
                    typer:[{erTypetime:true, type:'1', typeId:'901', kort:'Vagtmøde', navn:'Vagtmøde'},
                           {erTypetime:true, type:'1', typeId:'902', kort:'Oplæring', navn:'Oplæring'}],
                    paa:[]};
                  if(availabilityDate && v.dato===availabilityDate && v.start==='14:00')
                    e.paa.push({id:'oer1', type:'1', navn:'Rådighed', fra:'18:00', til:'22:00',
                                fraDato:availabilityDate, tilDato:availabilityDate, erTypetime:false});
                  return e;
                }
                function startPractice(){
                  if(PRACTICE) return;
                  closeGuide();
                  PRACTICE_BEFORE={data:data, uge:weekTotals, tt:typeHours, maa:CAN_EDIT, vis:view, anker:new Date(anchor.getTime())};
                  var b=buildPractice();
                  PRACTICE={dage:b.dage, uge:b.uge, nid:b.nid, loft:b.loft, navne:b.navne, bev:b.bev,
                        ekstra:b.ekstra, raadDato:b.raadDato, rid:1};
                  data=b.dage; weekTotals=b.uge; typeHours=b.typetimer; CAN_EDIT=true;
                  /* commodo consequat. Duis aute irure
                     dolor in reprehenderit in voluptate */
                  EXTRAS={}; EXTRAS_TRIED={};
                  for(var ek in b.ekstra) if(b.ekstra.hasOwnProperty(ek)){
                    EXTRAS[ek]=b.ekstra[ek]; EXTRAS_TRIED[ek]=1; }
                  anchor=monday(plus(new Date(),7));      /* velit esse cillum dolore eu */
                  UPCOMING={}; upcomingUntil='';                   /* fugiat nulla pariatur. Excepteur sint */
                  insertUpcoming(iso(plus(anchor,-7)), iso(plus(anchor,34)), b.dage);
                  document.body.classList.add('oever');
                  setView('liste',true);
                  render();
                  window.scrollTo(0,0);      /* occaecat cupidatat non proident, sunt */
                  toast('Nu øver du. Prøv løs — intet bliver sendt.',false);
                }
                /* in culpa qui officia deserunt
                   mollit anim id est laborum. */
                function resetPractice(){
                  if(!PRACTICE) return;
                  var b=buildPractice();
                  PRACTICE.dage=b.dage; PRACTICE.uge=b.uge; PRACTICE.nid=b.nid; PRACTICE.loft=b.loft;
                  PRACTICE.navne=b.navne; PRACTICE.bev=b.bev; PRACTICE.ekstra=b.ekstra;
                  PRACTICE.raadDato=b.raadDato; PRACTICE.rid=1;
                  data=b.dage; weekTotals=b.uge; typeHours=b.typetimer;
                  EXTRAS={}; EXTRAS_TRIED={};
                  for(var ek in b.ekstra) if(b.ekstra.hasOwnProperty(ek)){
                    EXTRAS[ek]=b.ekstra[ek]; EXTRAS_TRIED[ek]=1; }
                  closeSheet();
                  UPCOMING={}; upcomingUntil='';
                  insertUpcoming(iso(plus(anchor,-7)), iso(plus(anchor,34)), b.dage);
                  render();
                }
                function stopPractice(){
                  if(!PRACTICE) return;
                  /* Sed ut perspiciatis unde omnis
                     iste natus error sit voluptatem
                     accusantium doloremque laudantium, totam rem */
                  var g=guideData(); PRACTICE_AFTER={kap:{}};
                  for(var k in g.kap) if(g.kap.hasOwnProperty(k)) PRACTICE_AFTER.kap[k]=g.kap[k];
                  if(PRACTICE_BEFORE && PRACTICE_BEFORE.anker) anchor=PRACTICE_BEFORE.anker;   /* aperiam, eaque ipsa quae ab */
                  PRACTICE=null; PRACTICE_BEFORE=null;
                  UPCOMING={}; upcomingUntil='';
                  EXTRAS={}; EXTRAS_TRIED={};      /* illo inventore veritatis et quasi */
                  document.body.classList.remove('oever');
                  closeSheet();
                  /* architecto beatae vitae dicta sunt
                     explicabo. Nemo enim ipsam voluptatem */
                  data={}; weekTotals={}; typeHours=[];
                  $('indhold').innerHTML='<div class="sk-dag"><div class="sk-hd"><span class="sk-b b1"></span>'
                    +'<span class="sk-b b2"></span></div><div class="sk-linje"></div><div class="sk-rk"></div></div>';
                  fetchData(true);
                  toast('Øvelsen er slut. Det her er din rigtige vagtplan igen.',false);
                }
                /* ---------- quia voluptas sit aspernatur aut ------------------------------------- */
                function practiceDay(ds){ return (PRACTICE.dage[ds]||[]).slice(); }
                function countPractice(ds){
                  var l=PRACTICE.dage[ds]||[], min=0, output=0, i;
                  for(i=0;i<l.length;i++){ if(l[i].syge) continue;
                    if(l[i].daekket) min+=l[i].minutter; else output+=l[i].minutter; }
                  var bev=(PRACTICE.bev&&PRACTICE.bev[ds])||0;
                  PRACTICE.uge[ds]={bevilling:bev, daekket:min/60, udaekket:output/60, rest:bev-min/60};
                }
                function findPractice(eid){
                  var d,i; for(d in PRACTICE.dage) if(PRACTICE.dage.hasOwnProperty(d))
                    for(i=0;i<PRACTICE.dage[d].length;i++) if(String(PRACTICE.dage[d][i].id)===String(eid))
                      return {v:PRACTICE.dage[d][i], dato:d, i:i};
                  return null;
                }
                function newPracticeId(){ return 'oe'+(PRACTICE.nid++); }
                /* odit aut fugit, sed quia
                   consequuntur magni dolores eos qui */
                function practiceResponse(a,p){
                  p=p||{};
                  var f=p.eid?findPractice(p.eid):null, i;
                  function dayResponse(ds,extraValue){
                    countPractice(ds);
                    var s={ok:true, dag:practiceDay(ds)};
                    for(var k in extraValue) if(extraValue.hasOwnProperty(k)) s[k]=extraValue[k];
                    return s;
                  }
                  switch(a){
                    case 'plan': case 'gemmine': case 'meldfejl':
                      return {ok:true, oeve:true};
                    case 'ekstra': {
                      var ids=String(p.eids||p.eid||'').split(','), output={}, ff;
                      for(i=0;i<ids.length;i++){
                        if(!PRACTICE.ekstra[ids[i]]){
                          ff=findPractice(ids[i]);                 /* ratione voluptatem sequi nesciunt. Neque */
                          if(ff) PRACTICE.ekstra[ids[i]]=practiceBadges(ff.v, PRACTICE.raadDato);
                        }
                        if(PRACTICE.ekstra[ids[i]]) output[ids[i]]=PRACTICE.ekstra[ids[i]];
                      }
                      return {ok:true, ekstra:output};
                    }
                    case 'muligheder':
                      return {ok:true, muligheder:{kunder:[], bevillinger:[]}};
                    /* porro quisquam est, qui dolorem
                       ipsum quia dolor sit amet, */
                    case 'hjaelperliste': {
                      var nv2=PRACTICE.navne||practiceNames(), fa=[], q2;
                      for(q2=0;q2<nv2.length;q2++) fa.push({navn:nv2[q2],vid:'oev'+q2});
                      return {ok:true, alder:0, antal:fa.length+1, vagter:1,
                              grupper:[{navn:'Fast hjælper',hjaelpere:fa},
                                       {navn:'Vikar',hjaelpere:[{navn:'Vikar på kursus',vid:'oevx'}]}]};
                    }
                    case 'pulje': case 'puljeflere': {
                      var names=PRACTICE.navne||practiceNames(), listValue=[];
                      for(i=0;i<names.length;i++)
                        listValue.push({vid:'oev'+i, navn:names[i], kan:true, aarsag:'', gruppe:'Fast hjælper'});
                      /* consectetur, adipisci velit, sed quia
                         non numquam eius modi tempora */
                      listValue.push({vid:'oevx', navn:'Vikar på kursus', kan:false,
                                  aarsag:'Er optaget den dag', gruppe:'Vikar'});
                      return {ok:true, hjaelpere:listValue};
                    }
                    case 'book': {
                      if(!f) return {ok:false, fejl:'Vagten findes ikke længere'};
                      var nv='Hjælper';
                      var all=practiceResponse('pulje',{}).hjaelpere;
                      for(i=0;i<all.length;i++) if(String(all[i].vid)===String(p.vid)) nv=all[i].navn;
                      f.v.navn=nv; f.v.daekket=true; f.v.state='1';
                      return dayResponse(f.dato,{eid:f.v.id});
                    }
                    case 'frigiv': {
                      if(!f) return {ok:false, fejl:'Vagten findes ikke længere'};
                      var gl=f.v.navn;
                      f.v.navn=''; f.v.daekket=false; f.v.state='2';
                      return dayResponse(f.dato,{eid:f.v.id, gammelVid:'oev0', gammelNavn:gl});
                    }
                    case 'afbestil': {
                      if(!f) return {ok:false, fejl:'Vagten findes ikke længere'};
                      PRACTICE.dage[f.dato].splice(f.i,1);
                      return dayResponse(f.dato,{});
                    }
                    case 'opret': {
                      /* incidunt ut labore et dolore
                         magnam aliquam quaerat voluptatem. Ut */
                      if(p.dato===PRACTICE.loft)
                        return {ok:false, fejl:'Der er ikke flere timer i bevillingen den dag'};
                      var newValue={id:newPracticeId(), dato:p.dato, slutdato:p.slutdato||p.dato,
                        start:p.start, slut:p.slut, navn:'', daekket:false, state:'2',
                        gruppe:'dag', syge:false, flerdags:(p.slutdato&&p.slutdato!==p.dato), oeve:true};
                      newValue.minutter=mins(newValue.slut)-mins(newValue.start);
                      if(newValue.minutter<=0) newValue.minutter+=1440;
                      (PRACTICE.dage[p.dato]=PRACTICE.dage[p.dato]||[]).push(newValue);
                      return dayResponse(p.dato,{eid:newValue.id});
                    }
                    case 'rettid': {
                      if(!f) return {ok:false, fejl:'Vagten findes ikke længere'};
                      if(p.dato===PRACTICE.loft && f.dato!==PRACTICE.loft)
                        return {ok:false, fejl:'Der er ikke flere timer i bevillingen den dag'};
                      var oldDate=f.dato;
                      PRACTICE.dage[oldDate].splice(f.i,1);
                      f.v.dato=p.dato; f.v.slutdato=p.slutdato||p.dato;
                      f.v.start=p.start; f.v.slut=p.slut;
                      f.v.minutter=mins(f.v.slut)-mins(f.v.start);
                      if(f.v.minutter<=0) f.v.minutter+=1440;
                      f.v.flerdags=(f.v.slutdato!==f.v.dato);
                      (PRACTICE.dage[p.dato]=PRACTICE.dage[p.dato]||[]).push(f.v);
                      countPractice(oldDate);
                      var s=dayResponse(p.dato,{eid:f.v.id});
                      if(oldDate!==p.dato){ s.gammelDato=oldDate; s.gammelDag=practiceDay(oldDate); }
                      return s;
                    }
                    case 'sygemeld': {
                      if(!f) return {ok:false, fejl:'Vagten findes ikke længere'};
                      f.v.syge=true; f.v.gruppe='syge';
                      var openValue={id:newPracticeId(), dato:f.dato, slutdato:f.v.slutdato, start:f.v.start,
                        slut:f.v.slut, minutter:f.v.minutter, navn:'', daekket:false, state:'2',
                        gruppe:f.v.gruppe==='syge'?'dag':f.v.gruppe, syge:false, flerdags:f.v.flerdags, oeve:true};
                      PRACTICE.dage[f.dato].push(openValue);
                      return dayResponse(f.dato,{eid:openValue.id});
                    }
                    case 'fortrydsyg': {
                      if(!f) return {ok:false, fejl:'Vagten findes ikke længere'};
                      f.v.syge=false; f.v.gruppe='dag';
                      return dayResponse(f.dato,{});
                    }
                    case 'tilfoejreg': {
                      if(!f) return {ok:false, fejl:'Vagten findes ikke længere'};
                      var e2=PRACTICE.ekstra[f.v.id]||(PRACTICE.ekstra[f.v.id]=practiceBadges(f.v,PRACTICE.raadDato));
                      var isTypeHour=(String(p.type)==='1' && p.typeid), nvn2='Udkald';
                      if(isTypeHour) for(i=0;i<e2.typer.length;i++)
                        if(String(e2.typer[i].typeId)===String(p.typeid)) nvn2=e2.typer[i].navn;
                      e2.paa.push({id:'oer'+(++PRACTICE.rid), type:isTypeHour?'3':String(p.type),
                        navn:nvn2, fra:p.start, til:p.slut, fraDato:p.fradato, tilDato:p.tildato,
                        erTypetime:!!isTypeHour});
                      return {ok:true, paa:e2.paa.slice(), dag:practiceDay(f.dato)};
                    }
                    case 'sletreg': {
                      if(!f) return {ok:false, fejl:'Vagten findes ikke længere'};
                      var e3=PRACTICE.ekstra[f.v.id]; if(!e3) return {ok:true, paa:[]};
                      for(i=e3.paa.length-1;i>=0;i--) if(String(e3.paa[i].id)===String(p.rid)) e3.paa.splice(i,1);
                      return {ok:true, paa:e3.paa.slice(), dag:practiceDay(f.dato)};
                    }
                    case 'retreg': {
                      if(!f) return {ok:false, fejl:'Vagten findes ikke længere'};
                      var e4=PRACTICE.ekstra[f.v.id]; if(!e4) return {ok:true, paa:[]};
                      for(i=0;i<e4.paa.length;i++) if(String(e4.paa[i].id)===String(p.rid)){
                        e4.paa[i].fra=p.start||e4.paa[i].fra; e4.paa[i].til=p.slut||e4.paa[i].til; }
                      return {ok:true, paa:e4.paa.slice(), dag:practiceDay(f.dato)};
                    }
                    case 'gemkomp':
                      return {ok:true, dag:f?practiceDay(f.dato):[]};
                    case 'kopiplan':
                      return {ok:true, forhaand:[], antal:0};
                  }
                  /* enim ad minima veniam, quis */
                  return {ok:false, fejl:'Det kan du ikke øve — men det virker på din rigtige plan'};
                }
                /* nostrum exercitationem ullam corporis suscipit
                   laboriosam, nisi ut aliquid ex
                   ea commodi consequatur? Quis autem */
                function practiceCall(a,p){
                  var response;
                  try{ response=practiceResponse(a,p); }catch(e){ response={ok:false,fejl:'Øvelsen gik i stå — luk den og prøv igen'}; }
                  var duration=(a==='plan'||a==='ekstra'||a==='gemmine')?0:(a==='pulje'||a==='puljeflere'?260:420);
                  return new Promise(function(ja){ setTimeout(function(){ ja(response); }, duration); });
                }
                $('oeveSlut').addEventListener('click',stopPractice);

                /* =====================================================================
                   in ea voluptate velit esse
                   ---------------------------------------------------------------------
                   illum qui dolorem eum fugiat
                   quo voluptas nulla pariatur? At

                   vero eos et accusamus et
                   iusto odio dignissimos ducimus qui
                   blanditiis praesentium voluptatum deleniti atque
                   corrupti quos dolores et quas

                   molestias excepturi sint occaecati cupiditate
                   non provident, similique sunt in
                      culpa qui officia deserunt mollitia
                      animi, id est laborum et
                   dolorum fuga. Et harum quidem
                      rerum facilis est et expedita
                   distinctio. Nam libero tempore, cum
                      soluta nobis est eligendi optio
                   cumque nihil impedit quo minus
                   ===================================================================== */
                var GUIDE=null;            /* possimus, omnis voluptas assumenda est, */
                var GUIDE_TRACE=null;

                var CHAPTERS=[
                 /* ---------------------------------------------------------------------
                    quibusdam et aut officiis debitis

                    aut rerum necessitatibus saepe eveniet

                    ut et voluptates repudiandae sint
                       et molestiae non recusandae. Itaque
                       earum rerum hic tenetur a
                       sapiente delectus, ut aut reiciendis
                       voluptatibus maiores alias consequatur aut
                    perferendis doloribus asperiores repellat. Lorem
                       ipsum dolor sit amet, consectetur
                       adipiscing elit, sed do eiusmod
                    tempor incididunt ut labore et
                       dolore magna aliqua. Ut enim
                       ad minim veniam, quis nostrud
                       exercitation ullamco laboris nisi ut
                         aliquip ex ea commodo consequat.
                         Duis aute irure dolor in
                    --------------------------------------------------------------------- */
                 {id:'rundt', ik:'🧭', n:'Sådan finder du rundt', naar:function(){return true;}, trin:[
                   {vis:'liste', maal:'.skift', tryk:true, h:'Her vælger du, hvordan du vil se din plan',
                    t:'Liste viser dagene under hinanden. Uge viser hele ugen på én gang. Skema er '
                     +'et kalendergitter. Tryk på «Uge», så prøver vi den.',
                    naa:'Knapperne står lige her — tryk på «Uge».'},
                   {vis:'uge', maal:'#hero', h:'Øverst står altid din næste vagt',
                    t:'Uanset hvor i kalenderen du er nået hen. Trykker du på feltet, hopper du '
                     +'direkte hen til vagten.'},
                   {vis:'uge', maal:'#navUge', h:'Sådan bladrer du frem og tilbage',
                    t:'Pilene flytter én uge ad gangen. Trykker du på ugenummeret i midten, kan du '
                     +'springe direkte til en bestemt uge.'},
                   {vis:'uge', maal:'#bTip', h:'Et lille tip, når du står og mangler et',
                    t:'Pæren giver dig ét tip om det, du kigger på. Du kan bladre videre gennem '
                     +'dem — eller slå dem fra, hvis du hellere vil være i fred.'},
                   {maal:'#bGuideTop', h:'Og guiden bor lige her',
                    t:'Du kan altid komme tilbage og tage et kapitel om. Den husker, hvad du har '
                     +'været igennem.'}
                 ]},
                 {id:'huller', ik:'🔎', n:'Vagter uden hjælper', naar:function(){return gapCount()>0;}, trin:[
                   {maal:'[data-vis="mangler"]', tryk:true, h:'Alle huller ligger samlet ét sted',
                    t:'Tallet på knappen er antallet af vagter, der mangler en hjælper — fra i dag '
                     +'og frem, uanset hvilken uge du står i. Tryk på «Mangler».',
                    naa:'Det er knappen «Mangler», der lyser op — den med det røde tal.'},
                   {vis:'mangler', maal:'.mglrk', h:'Den, der haster mest, står øverst',
                    t:'Listen er sorteret efter dato, så den vagt, der kommer først, ligger først.'},
                   {vis:'mangler', maal:'.mglknap', h:'Du kan vælge hjælper direkte i rækken',
                    t:'Du behøver ikke åbne vagten først. Vil du alligevel se den, trykker du bare '
                     +'på selve rækken.'},
                   {vis:'mangler', maal:'.skift', h:'Tallet passer altid',
                    t:'Så snart du har sat en hjælper på, tæller knappen ned. Er den uden tal, er '
                     +'hele din plan dækket.'}
                 ]},
                 /* --- cillum dolore eu fugiat nulla --- */
                 {id:'saet', ik:'🙋', n:'Sæt en hjælper på en vagt', oeve:true,
                  naar:function(){return CAN_EDIT;}, trin:[
                   {vis:'liste', maal:'.lrk[data-id="oe3"]', tryk:true,
                    h:'Nu øver du — det her er ikke din rigtige plan',
                    t:'Den gule ramme betyder, at intet bliver sendt. Onsdag mangler en hjælper. '
                     +'Tryk på den vagt, der lyser op.',
                    naa:'Det er onsdagens vagt, «Mangler hjælper», du skal trykke på.'},
                   {vent:900, maal:'#hBook', tryk:true, h:'Sådan ser en vagt ud indefra',
                    t:'Her står alt om vagten — hvornår den er, hvem der er på, og hvad du kan '
                     +'gøre. Tryk på den grønne «Vælg hjælper» nederst.',
                    naa:'Den grønne knap «Vælg hjælper» nederst i vagten — den lyser op.'},
                   /* pariatur. Excepteur sint occaecat cupidatat
                      non proident, sunt in culpa */
                   {vent:1100, maal:'#arkLinjer .vlg.kan', tryk:true, h:'Kun dem, der faktisk kan tage vagten',
                    t:'De faste hjælpere står øverst. Kan en hjælper ikke, står hun nedenfor med '
                     +'en grund — for eksempel «har allerede en vagt». Vælg en af dem, der kan.',
                    naa:'Tryk på et af navnene i listen. De låste kan ikke tage vagten.'},
                   {vent:1500, maal:'#toast', h:'Kvitteringen — og fortrydelsen',
                    t:'Der står, hvem der er sat på. I ti sekunder står der en «Fortryd»-knap ved '
                     +'siden af, hvis du kom til at vælge forkert.'},
                   {vent:900, vis:'liste', maal:'.lrk[data-id="oe3"]', h:'Og vagten har fået sin hjælper',
                    t:'Dagens timer bliver talt om med det samme. Sådan gør du det også i '
                     +'virkeligheden — det var hele forskellen.'}
                 ]},
                 {id:'syg', ik:'🤒', n:'Meld en hjælper syg', oeve:true,
                  naar:function(){return CAN_EDIT;}, trin:[
                   {vis:'liste', maal:'.lrk[data-id="oe1"]', tryk:true,
                    h:'Åbn den vagt, hjælperen skulle have haft',
                    t:'Sygemeldingen hører til vagten — så ved mitHF præcis, hvilke timer det '
                     +'gælder. Tryk på mandagens vagt.',
                    naa:'Det er mandagens vagt, der lyser op — tryk på den.'},
                   {vent:900, maal:'#hSyg', tryk:true, h:'«Meld hjælperen syg»',
                    t:'Knappen med det orange omrids står sammen med de andre nederst i vagten. '
                     +'Tryk på den.',
                    naa:'Knappen «🤒 Meld hjælperen syg» — den med den orange kant.'},
                   {vent:900, maal:'.sygaarsag', tryk:true, h:'Hvorfor er hjælperen væk?',
                    t:'Vælg grunden. Den afgør, hvad mitHF gør med lønnen. Er du i tvivl, er «Syg» '
                     +'det rigtige.',
                    naa:'Vælg en af grundene i listen — «Syg» er den almindelige.'},
                   /* qui officia deserunt mollit anim
                      id est laborum. Sed ut
                      perspiciatis unde omnis iste natus */
                   /* error sit voluptatem accusantium doloremque
                      laudantium, totam rem aperiam, eaque
                      ipsa quae ab illo inventore
                      veritatis et quasi architecto beatae */
                   {vent:500, maal:'.sygmetode', h:'Og hvad skal der ske med vagten?',
                    t:'Her vælger du, om en anden skal dække vagten — så bliver den åben, og du '
                     +'kan booke en afløser — eller om den skal aflyses helt. Vi lader den stå '
                     +'på «En anden skal dække den».'},
                   {vent:300, maal:'#bSyg', tryk:true, h:'Så er den meldt',
                    t:'Tryk på den grønne knap nederst. Den hedder «Meld syg og find afløser», '
                     +'hvis en anden skal dække vagten — ellers bare «Meld syg».',
                    naa:'Den grønne knap allernederst i vinduet.'},
                   /* vitae dicta sunt explicabo. Nemo
                      enim ipsam voluptatem quia voluptas
                      sit aspernatur aut odit aut
                      fugit, sed quia consequuntur magni */
                   {vent:2200, maal:'#arkLinjer .vlg.kan', h:'To ting skete på én gang',
                    t:'Vagten står nu som sygevagt — det er den, hjælperen får sygeløn for, og '
                     +'timerne tæller ikke med i din dækning. Og der er kommet en åben vagt, som '
                     +'en afløser kan tage: den vælger du med det samme her. Fortryder du, kan du '
                     +'fjerne sygemeldingen inde på vagten igen.'}
                 ]},
                 {id:'traek', ik:'✋', n:'Flyt eller forlæng en vagt', oeve:true,
                  naar:function(){return CAN_EDIT;}, trin:[
                   /* dolores eos qui ratione voluptatem
                      sequi nesciunt. Neque porro quisquam
                        est, qui dolorem ipsum quia
                        dolor sit amet, consectetur, adipisci
                      velit, sed quia non numquam
                        eius modi tempora incidunt ut
                        labore et dolore magnam aliquam
                        quaerat voluptatem. Ut enim ad */
                   {vis:'skema', vent:600, maal:'.skv[data-id="oe1"]', h:'Her tager du fat i vagten',
                    t:'Det virker med det, du styrer med — finger på en telefon eller tablet, mus '
                     +'på en computer, eller et andet pegeredskab, for eksempel øjenstyring. '
                     +'Hold på vagten et øjeblik, til den løfter sig.'},
                   {vis:'skema', maal:'.skv[data-id="oe1"]', h:'Så kan den flyttes',
                    t:'Træk den hen på en anden dag eller et andet tidspunkt. Tiden springer i '
                     +'kvarter, og klokkeslættet står stort ved fingeren, mens du trækker. '
                     +'Slipper du, flytter den sig — med «Fortryd» i ti sekunder.'},
                   {vis:'skema', maal:'.skv[data-id="oe1"]', h:'Længere eller kortere gør du sådan',
                    t:'Når vagten er løftet, kommer der et lille greb i toppen og i bunden af den. '
                     +'Tag fat dér i stedet, så flytter du kun den ene ende. Er vagten meget kort, '
                     +'er der ikke plads til greb — så bruger du «🕗 Ret tidspunkt» inde på vagten.'},
                   {vis:'skema', maal:'.skv[data-id="oe1"]', h:'Og det virker kun her i Skema',
                    t:'I den kompakte ugevisning er der ingen tidslinje at trække i — dér kan '
                     +'vagten kun flyttes til en anden dag. Skal længden rettes, gør du det i '
                     +'Skema eller med «🕗 Ret tidspunkt».'},
                   {vis:'skema', maal:'.skv[data-id="oe1"]', h:'Siger mitHF nej, sker der ingenting',
                    t:'Er der for eksempel ikke flere timer i bevillingen, bliver vagten, hvor den '
                     +'var — og vi skriver hvorfor. Du kan ikke ødelægge noget ved at prøve.'},
                   {vent:300, maal:'#oevebar', leg:'Så prøver jeg →', h:'Prøv det nu',
                    t:'Du er stadig i øvelsen. Træk rundt med vagterne, så meget du vil. Når du er '
                     +'færdig, trykker du «Afslut øvelsen» i den gule bjælke, så er din rigtige '
                     +'vagtplan tilbage.'}
                 ]},
                 {id:'raad', ik:'🌙', n:'Rådighed og udkald', oeve:true,
                  naar:function(){return hasAvailability();}, trin:[
                   {vis:'skema', vent:500, maal:'.skraad', h:'Det tonede felt er din rådighedstid',
                    t:'Det er de timer, hvor hjælperen er hos dig, men sover — og kan kaldes ud. '
                     +'Skemaet er det eneste sted, du overhovedet kan se din rådighed.'},
                   {vis:'skema', maal:'.skraadtxt', h:'Og her står tidsrummet skrevet',
                    t:'Er rådigheden ikke ens alle dage, siger vi det. Tallene kommer fra mitHF '
                     +'selv, så de passer med det, hjælperen får løn efter.'},
                   {vis:'liste', vent:600, maal:'.lrk[data-id="oe4"]', tryk:true,
                    h:'Blev hjælperen kaldt ud, registrerer du det',
                    t:'Åbn den vagt, det skete på. Her i øvelsen er det torsdagens aftenvagt, som '
                     +'har rådighed fra kl. 18. Tryk på den.',
                    naa:'Det er torsdagens aftenvagt, der lyser op — den fra kl. 14 til 22.'},
                   {vent:1300, maal:'.timer', tryk:true, h:'Ét flueben pr. time',
                    t:'Du sætter flueben ved den time, hjælperen blev kaldt ud i. Der kan højst '
                     +'registreres ét udkald i timen. Tryk på en af timerne.',
                    naa:'Tryk på et af tidsrummene — for eksempel 18:00–19:00.'},
                   {vent:1100, maal:'.timer button.paa', h:'Fortrudt? Tryk igen',
                    t:'Et flueben, du fortryder, fjerner du ved at trykke på det en gang til. '
                     +'Nederst står, hvor mange udkald der er registreret på vagten.'}
                 ]},
                 {id:'typetimer', ik:'◆', n:'Typetimer — møder og oplæring', oeve:true,
                  naar:function(){return hasTypeHours();}, trin:[
                   {vis:'liste', maal:'.lrk[data-id="oe1"]', tryk:true, h:'Typetimer har deres egen ramme',
                    t:'Vagtmøder, oplæring og MUS tæller ikke med i dine daglige timer — de har '
                     +'deres egen pulje. Åbn mandagens vagt, som om der havde været et møde.',
                    naa:'Tryk på mandagens vagt, der lyser op.'},
                   /* minima veniam, quis nostrum exercitationem
                      ullam corporis suscipit laboriosam, nisi
                      ut aliquid ex ea commodi */
                   {vent:1300, maal:'.gnv', tryk:true, h:'Her registrerer du den',
                    t:'Der er én knap pr. type, du har. Under navnet står, hvor mange timer du '
                     +'har tilbage af netop den. Tryk på «Vagtmøde».',
                    naa:'Knapperne med ◆ foran — tryk på «Vagtmøde».'},
                   {vent:1500, maal:'.gnv button.ttpaa', h:'Registreret — og knappen bliver grøn',
                    t:'Som udgangspunkt tæller vi hele vagten. Var mødet kun en del af den, retter '
                     +'du tidsrummet med «Ret tidsrum», før du trykker.'},
                   /* consequatur? Quis autem vel eum */
                   {vent:600, maal:'.regrk', h:'Fortryd er lige så let',
                    t:'Registreringen står nu på listen nedenunder. Du kan både rette dens '
                     +'tidsrum og fjerne den igen.'},
                   {vis:'skema', vent:900, maal:'.sktt', h:'Og nederst i Skema følger du puljen',
                    t:'Der står, hvor mange timer af hver type du har brugt, og hvor mange der er '
                     +'tilbage. Er der ingen grænse, står der ∞.'}
                 ]},
                 /* iure reprehenderit qui in ea
                    voluptate velit esse quam nihil
                    molestiae consequatur, vel illum qui */
                 {id:'proev', ik:'✏️', n:'Prøv det hele af — uden risiko', oeve:true,
                  naar:function(){return CAN_EDIT;}, trin:[
                   {maal:'#oevebar', leg:'Så prøver jeg →', h:'Nu er det din tur — prøv løs',
                    t:'Vagtplanen, du ser nu, er opdigtet, og den gule ramme er der, så længe du '
                     +'øver. Book en vagt, byt hjælper, meld nogen syg, læg nye vagter ind, slet '
                     +'dem igen — ingen får besked, og intet bliver gemt. Når du er færdig, '
                     +'trykker du «Afslut øvelsen» i den gule bjælke øverst, så er din rigtige '
                     +'vagtplan tilbage.'}
                 ]}
                ];
                function guideData(){
                  if(!SETTINGS.guide||typeof SETTINGS.guide!=='object') SETTINGS.guide={};
                  if(!SETTINGS.guide.kap||typeof SETTINGS.guide.kap!=='object') SETTINGS.guide.kap={};
                  return SETTINGS.guide;
                }
                function guideChapters(){
                  var output=[], i;
                  for(i=0;i<CHAPTERS.length;i++){
                    var ok=false; try{ ok=!!CHAPTERS[i].naar(); }catch(e){ ok=false; }
                    if(ok) output.push(CHAPTERS[i]);
                  }
                  return output;
                }
                function guideCompleted(k){ var g=guideData(); return (g.kap[k.id]|0)>=k.trin.length; }
                function guideProgress(){
                  var l=guideChapters(), n=0, i;
                  for(i=0;i<l.length;i++) if(guideCompleted(l[i])) n++;
                  return {klaret:n, ialt:l.length, pct:l.length?n/l.length:0};
                }
                /* ---------- dolorem eum fugiat quo voluptas ---------- */
                function guideOpen(){
                  tipPostpone();
                  var l=guideChapters(), f=guideProgress(), g=guideData(), i;
                  var h='<div class="gohd"><button class="gotilbage" id="goLuk" aria-label="Luk guiden">‹</button>'
                      +'<b>Lær din vagtplan</b></div>';
                  /* nulla pariatur? At vero eos */
                  var continueAction=null;
                  for(i=0;i<l.length;i++) if(!guideCompleted(l[i])){ continueAction=l[i]; break; }
                  var r=18, c=2*Math.PI*r;
                  if(continueAction){
                    var used2=0;   /* et accusamus et iusto odio */
                    h+='<div class="gofrem"><div class="goring"><svg width="52" height="52" aria-hidden="true">'
                      +'<circle cx="26" cy="26" r="'+r+'" fill="none" stroke="rgba(255,255,255,.25)" stroke-width="5"/>'
                      +'<circle cx="26" cy="26" r="'+r+'" fill="none" stroke="#93d500" stroke-width="5" '
                      +'stroke-linecap="round" stroke-dasharray="'+c.toFixed(1)+'" '
                      +'stroke-dashoffset="'+(c*(1-f.pct)).toFixed(1)+'" transform="rotate(-90 26 26)"/></svg>'
                      +'<span class="tal">'+Math.round(f.pct*100)+'%</span></div>'
                      +'<div class="m">'+(used2>0?'Fortsæt hvor du slap':'Kom i gang')+'</div>'
                      +'<div class="h">'+esc(continueAction.n)+'</div>'
                      +'<div class="u">'+continueAction.trin.length+(continueAction.trin.length===1?' trin':' trin')
                      +' · du kan stoppe når som helst</div>'
                      +'<button class="goknap" data-start="'+esc(continueAction.id)+'">'
                      +(used2>0?'Fortsæt →':'Start →')+'</button></div>';
                  } else {
                    h+='<div class="gofrem faerdig"><div class="m">Færdig</div>'
                      +'<div class="h">Du har været hele vejen igennem 🎉</div>'
                      +'<div class="u">Du kan altid tage et kapitel om igen.</div></div>';
                  }
                  h+='<div class="goafsnit">Kapitler</div>';
                  /* dignissimos ducimus qui blanditiis praesentium
                     voluptatum deleniti atque corrupti quos */
                  h+='<p class="goforklar"><span class="pr"></span>De gule kapitler lader dig '
                    +'prøve det af på en øvelsesplan — du kan ikke komme til at ændre noget.</p>';
                  for(i=0;i<l.length;i++){
                    var k=l[i], ready=guideCompleted(k);
                    h+='<button class="gokort'+(ready?' klar':'')+(k.oeve?' oeve':'')+'" data-start="'+esc(k.id)+'">'
                      +'<span class="ik">'+k.ik+'</span>'
                      +'<span class="tx"><b>'+esc(k.n)+'</b><span>'+k.trin.length
                      +(k.trin.length===1?' trin':' trin')
                      +'</span></span>'
                      +'<span class="st">'+(ready?'✓ Klaret':'Start')+'</span></button>';
                  }
                  h+='<p class="gofod">Guiden rører ikke din vagtplan. Den viser dig, hvor tingene er — '
                    +'du trykker selv.</p>';
                  var e=$('guide'); e.innerHTML='<div class="goind">'+h+'</div>';
                  e.classList.add('aaben');
                  document.body.classList.add('guideaaben');
                  $('goLuk').addEventListener('click',closeGuide);
                  var kn=e.querySelectorAll('[data-start]');
                  for(var q=0;q<kn.length;q++) kn[q].addEventListener('click',function(){
                    guideStart(this.getAttribute('data-start'));
                  });
                }
                function closeGuide(){
                  $('guide').classList.remove('aaben');
                  document.body.classList.remove('guideaaben');
                }
                function guideStart(id){
                  var l=guideChapters(), i, k=null;
                  for(i=0;i<l.length;i++) if(l[i].id===id) k=l[i];
                  if(!k) return;
                  /* dolores et quas molestias excepturi
                     sint occaecati cupiditate non provident,
                     similique sunt in culpa qui
                     officia deserunt mollitia animi, id
                     est laborum et dolorum fuga.
                     Et harum quidem rerum facilis */
                  closeGuide();
                  GUIDE={id:id, t:0, retur:0};
                  /* est et expedita distinctio. Nam
                     libero tempore, cum soluta nobis */
                  if(k.oeve && !PRACTICE){ startPractice(); setTimeout(function(){ guideStep(); },520); return; }
                  setTimeout(function(){ guideStep(); },260);
                }
                /* =====================================================================
                   impedit quo minus id quod
                   ---------------------------------------------------------------------
                   voluptas assumenda est, omnis dolor
                   repellendus. Temporibus autem quibusdam et
                   aut officiis debitis aut rerum
                   necessitatibus saepe eveniet ut et

                   voluptates repudiandae sint et molestiae
                   non recusandae. Itaque earum rerum
                   hic tenetur a sapiente delectus,

                   ut aut reiciendis voluptatibus maiores
                   alias consequatur aut perferendis doloribus
                   asperiores repellat. Lorem ipsum dolor
                      sit amet, consectetur adipiscing elit,
                      sed do eiusmod tempor incididunt
                   ut labore et dolore magna
                      aliqua. Ut enim ad minim
                      veniam, quis nostrud exercitation ullamco
                   laboris nisi ut aliquip ex
                      ea commodo consequat. Duis aute
                      irure dolor in reprehenderit in
                   ===================================================================== */
                var GUIDE_SHIFT=null;      /* eu fugiat nulla pariatur. Excepteur */
                var GUIDE_TIMER=null;        /* sint occaecat cupidatat non proident, */

                /* sunt in culpa qui officia
                   deserunt mollit anim id est
                   laborum. Sed ut perspiciatis unde
                   omnis iste natus error sit
                   voluptatem accusantium doloremque laudantium, totam
                   rem aperiam, eaque ipsa quae
                   ab illo inventore veritatis et
                   quasi architecto beatae vitae dicta
                   sunt explicabo. Nemo enim ipsam */
                function guideVisible(sel){
                  if(!sel) return null;
                  var l, i, e, r, aab;
                  try{ l=document.querySelectorAll(sel); }catch(f){ return null; }
                  aab=$('ark') && $('ark').classList.contains('aaben');
                  for(i=0;i<l.length;i++){
                    e=l[i];
                    if(!e.offsetParent && getComputedStyle(e).position!=='fixed') continue;
                    r=e.getBoundingClientRect();
                    if(r.width<4 || r.height<4) continue;
                    if(!aab && e.closest && e.closest('#ark')) continue;
                    return e;
                  }
                  return null;
                }
                /* voluptatem quia voluptas sit aspernatur
                   aut odit aut fugit, sed
                   quia consequuntur magni dolores eos
                   qui ratione voluptatem sequi nesciunt.
                   Neque porro quisquam est, qui
                   dolorem ipsum quia dolor sit */
                function clearGuideListeners(){
                  if(GUIDE && GUIDE.maalEl && GUIDE_TRACE){
                    try{ GUIDE.maalEl.removeEventListener('click',GUIDE_TRACE,true); }catch(e){}
                  }
                  GUIDE_TRACE=null;
                  if(GUIDE_SHIFT){
                    try{ document.removeEventListener('click',GUIDE_SHIFT,true); }catch(e){}
                    try{ document.removeEventListener('pointerdown',GUIDE_SHIFT,true); }catch(e){}
                    try{ document.removeEventListener('mousedown',GUIDE_SHIFT,true); }catch(e){}
                    try{ document.removeEventListener('touchstart',GUIDE_SHIFT,true); }catch(e){}
                    GUIDE_SHIFT=null;
                  }
                  if(GUIDE_TIMER){ clearInterval(GUIDE_TIMER); GUIDE_TIMER=null; }
                }
                function guideStep(retry){
                  if(!GUIDE) return;
                  clearTip();
                  clearGuideListeners();
                  /* amet, consectetur, adipisci velit, sed
                     quia non numquam eius modi
                     tempora incidunt ut labore et */
                  GUIDE.gen=(GUIDE.gen||0)+1;
                  var GEN=GUIDE.gen;
                  var l=guideChapters(), k=null, i;
                  for(i=0;i<l.length;i++) if(l[i].id===GUIDE.id) k=l[i];
                  if(!k || GUIDE.t>=k.trin.length){ endGuide(k); return; }
                  var tr=k.trin[GUIDE.t];
                  if(tr.vis && view!==tr.vis) setView(tr.vis);

                  /* dolore magnam aliquam quaerat voluptatem.
                     Ut enim ad minima veniam,
                     quis nostrum exercitationem ullam corporis
                     suscipit laboriosam, nisi ut aliquid
                     ex ea commodi consequatur? Quis */
                  setTimeout(function(){
                    if(!GUIDE || GUIDE.gen!==GEN) return;
                    /* autem vel eum iure reprehenderit
                       qui in ea voluptate velit
                       esse quam nihil molestiae consequatur,
                       vel illum qui dolorem eum
                       fugiat quo voluptas nulla pariatur? */
                    GUIDE.gaar=false;
                    if(tr.maal && !guideVisible(tr.maal)){
                      if((retry||0)<5){ guideStep((retry||0)+1); return; }
                      /* At vero eos et accusamus
                         et iusto odio dignissimos ducimus
                         qui blanditiis praesentium voluptatum deleniti */
                      if(GUIDE.t>0 && (GUIDE.retur||0)<3){
                        GUIDE.retur=(GUIDE.retur||0)+1;
                        GUIDE.t--;
                        toast('Vi tager lige det forrige trin igen.',false);
                        guideStep(); return;
                      }
                    }
                    /* atque corrupti quos dolores et
                       quas molestias excepturi sint occaecati
                       cupiditate non provident, similique sunt
                       in culpa qui officia deserunt
                       mollitia animi, id est laborum */
                    var target=tr.maal?guideVisible(tr.maal):null;
                    var mustPress=!!(tr.tryk && target);

                    clearSelection('.tipboble.tipguide');
                    var b=document.createElement('div');
                    b.className='tipboble tipguide';
                    b.setAttribute('role','dialog');
                    b.setAttribute('aria-label','Guide, trin '+(GUIDE.t+1)+' af '+k.trin.length);
                    var pk=''; for(i=0;i<k.trin.length;i++)
                      pk+='<i class="'+(i<GUIDE.t?'f':(i===GUIDE.t?'n':''))+'"></i>';
                    b.innerHTML='<button class="tiplukx" aria-label="Afslut guiden">×</button>'
                      +'<div class="tiphd"><span class="tipgnist" aria-hidden="true">'+k.ik+'</span>'
                      +'<span class="tipmrk">'+esc(k.n)+'</span>'
                      +(k.trin.length>1?'<span class="trinpk">'+pk+'</span>':'')+'</div>'
                      +'<h4>'+esc(tr.h)+'</h4><p>'+esc(tr.t)+'</p>'
                      +'<div class="gonaa" id="goNaa" hidden></div>'
                      +'<div class="tipknapper">'
                      +(tr.leg?'<button class="tipk" id="goLeg">'+esc(tr.leg)+'</button>'
                        :(mustPress?'<span class="godin">Din tur — tryk på det, der lyser op</span>'
                                    :'<button class="tipk" id="goNaeste">'
                                      +(GUIDE.t<k.trin.length-1?'Videre →':'Færdig ✓')+'</button>'))
                      +(GUIDE.t>0?'<button class="tipk anden" id="goForfra">↺ Forfra</button>':'')
                      +(k.trin.length>1?'<button class="tipk tekst" id="goSpring">Spring kapitlet over</button>':'')
                      +'<button class="tipk tekst" id="goAfslut">Afslut guiden</button></div>';
                    document.body.appendChild(b);

                    clearSelection('.tipspot');        /* et dolorum fuga. Et harum */
                    if(target){
                      /* quidem rerum facilis est et
                         expedita distinctio. Nam libero tempore,
                         cum soluta nobis est eligendi */
                      if(getComputedStyle(target).position!=='fixed') target.scrollIntoView({block:'center'});
                      var r=target.getBoundingClientRect();
                      var sp=document.createElement('div'); sp.className='tipspot';
                      sp.style.left=(r.left-6)+'px'; sp.style.top=(r.top-6)+'px';
                      sp.style.width=(r.width+12)+'px'; sp.style.height=(r.height+12)+'px';
                      document.body.appendChild(sp); TIP_FORM=sp;
                      /* optio cumque nihil impedit quo
                         minus id quod maxime placeat
                         facere possimus, omnis voluptas assumenda
                         est, omnis dolor repellendus. Temporibus
                         autem quibusdam et aut officiis
                         debitis aut rerum necessitatibus saepe */
                      (function(m,ring){
                        var endTime=Date.now()+1200, lastFetched='';
                        (function tick(){
                          if(!GUIDE || TIP_FORM!==ring || !document.body.contains(m)) return;
                          var q=m.getBoundingClientRect(), n=q.left+'|'+q.top+'|'+q.width+'|'+q.height;
                          if(n!==lastFetched){
                            lastFetched=n;
                            ring.style.left=(q.left-6)+'px'; ring.style.top=(q.top-6)+'px';
                            ring.style.width=(q.width+12)+'px'; ring.style.height=(q.height+12)+'px';
                          }
                          if(Date.now()<endTime) requestAnimationFrame(tick);
                        })();
                      })(target,sp);
                      /* eveniet ut et voluptates repudiandae */
                      /* sint et molestiae non recusandae.
                         Itaque earum rerum hic tenetur
                         a sapiente delectus, ut aut
                         reiciendis voluptatibus maiores alias consequatur
                         aut perferendis doloribus asperiores repellat.
                         Lorem ipsum dolor sit amet, */
                      GUIDE_TRACE=function(ev){
                        var t=ev&&ev.target;
                        var button=(t&&t.closest)?t.closest('button,a,input,select,textarea,[role="button"]'):null;
                        if(tr.maal && !button) return;
                        setTimeout(advanceGuide,420);
                      };
                      target.addEventListener('click',GUIDE_TRACE,true);
                      GUIDE.maalEl=target;
                    }

                    /* --- consectetur adipiscing elit, sed do ---
                       eiusmod tempor incididunt ut labore
                       et dolore magna aliqua. Ut
                       enim ad minim veniam, quis */
                    b.classList.add($('ark').classList.contains('aaben')?'toppen':'bund');
                    /* nostrud exercitation ullamco laboris nisi
                       ut aliquip ex ea commodo
                       consequat. Duis aute irure dolor
                       in reprehenderit in voluptate velit
                       esse cillum dolore eu fugiat */
                    requestAnimationFrame(function(){
                      b.classList.add('vis');
                      requestAnimationFrame(function(){ guidePlacement(b); });
                    });

                    if($('goNaeste')) $('goNaeste').addEventListener('click',advanceGuide);
                    if($('goLeg')) $('goLeg').addEventListener('click',guidePlay);
                    if($('goSpring')) $('goSpring').addEventListener('click',skipGuideChapter);
                    if($('goForfra')) $('goForfra').addEventListener('click',restartGuide);
                    $('goAfslut').addEventListener('click',finishGuide);
                    b.querySelector('.tiplukx').addEventListener('click',finishGuide);

                    /* --- nulla pariatur. Excepteur sint occaecat --- */
                    if(mustPress){
                      /* cupidatat non proident, sunt in
                         culpa qui officia deserunt mollit
                         anim id est laborum. Sed
                         ut perspiciatis unde omnis iste
                         natus error sit voluptatem accusantium
                         doloremque laudantium, totam rem aperiam,
                         eaque ipsa quae ab illo
                         inventore veritatis et quasi architecto
                         beatae vitae dicta sunt explicabo.
                         Nemo enim ipsam voluptatem quia */
                      var freeZone=function(t){
                        if(!t || !t.closest) return false;
                        return !!(t.closest('.tipboble') || t.closest('#guide') || t.closest('#oevebar')
                               || t.closest('#toast') || t.closest('.tiplukx'));
                      };
                      var inTarget=function(t){
                        return !!(GUIDE.maalEl && (GUIDE.maalEl===t
                               || (GUIDE.maalEl.contains && GUIDE.maalEl.contains(t))));
                      };
                      GUIDE_SHIFT=function(e){
                        if(!GUIDE || !GUIDE.maalEl || GUIDE.gen!==GEN) return;
                        var t=e.target;
                        if(inTarget(t) || freeZone(t)) return;
                        /* voluptas sit aspernatur aut odit
                           aut fugit, sed quia consequuntur */
                        if(e.cancelable) e.preventDefault();
                        e.stopPropagation();
                        if(e.stopImmediatePropagation) e.stopImmediatePropagation();
                        if(e.type==='click') guideWrong(tr);
                      };
                      document.addEventListener('click',GUIDE_SHIFT,true);
                      /* magni dolores eos qui ratione
                         voluptatem sequi nesciunt. Neque porro */
                      document.addEventListener('pointerdown',GUIDE_SHIFT,true);
                      document.addEventListener('mousedown',GUIDE_SHIFT,true);
                      document.addEventListener('touchstart',GUIDE_SHIFT,true);
                      /* --- quisquam est, qui dolorem ipsum ---
                         quia dolor sit amet, consectetur,
                         adipisci velit, sed quia non
                         numquam eius modi tempora incidunt
                         ut labore et dolore magnam */
                      GUIDE_TIMER=setInterval(function(){
                        if(!GUIDE || !GUIDE.maalEl) return;
                        if(document.body.contains(GUIDE.maalEl)) return;
                        var newItem=tr.maal?guideVisible(tr.maal):null;
                        if(newItem){ reanchorGuide(newItem); return; }
                        guideStep();
                      }, 900);
                    }
                  }, retry ? 350 : (tr.vent || (tr.vis?260:60)));
                }

                /* aliquam quaerat voluptatem. Ut enim */
                function reanchorGuide(newItem){
                  if(!GUIDE) return;
                  if(GUIDE.maalEl && GUIDE_TRACE){
                    try{ GUIDE.maalEl.removeEventListener('click',GUIDE_TRACE,true); }catch(e){}
                  }
                  GUIDE.maalEl=newItem;
                  if(GUIDE_TRACE) newItem.addEventListener('click',GUIDE_TRACE,true);
                  if(TIP_FORM){
                    var r=newItem.getBoundingClientRect();
                    TIP_FORM.style.left=(r.left-6)+'px'; TIP_FORM.style.top=(r.top-6)+'px';
                    TIP_FORM.style.width=(r.width+12)+'px'; TIP_FORM.style.height=(r.height+12)+'px';
                  }
                }
                /* ad minima veniam, quis nostrum */
                function guidePlacement(b){
                  if(!TIP_FORM || !b) return;
                  var sr=TIP_FORM.getBoundingClientRect();
                  /* exercitationem ullam corporis suscipit laboriosam,
                     nisi ut aliquid ex ea
                     commodi consequatur? Quis autem vel */
                  if(sr.height > window.innerHeight*0.55) return;
                  function covers(){
                    var x=b.getBoundingClientRect();
                    if(x.right<sr.left || x.left>sr.right) return 0;
                    var o=Math.min(x.bottom,sr.bottom)-Math.max(x.top,sr.top);
                    return o>0 ? o : 0;
                  }
                  var above=b.classList.contains('toppen');
                  var d0=covers();
                  if(d0<=8) return;                    /* eum iure reprehenderit qui in */
                  /* ea voluptate velit esse quam */
                  b.classList.toggle('toppen',!above); b.classList.toggle('bund',above);
                  if(covers()<d0) return;
                  b.classList.toggle('toppen',above); b.classList.toggle('bund',!above);
                }
                /* nihil molestiae consequatur, vel illum
                   qui dolorem eum fugiat quo
                   voluptas nulla pariatur? At vero */
                function guideWrong(tr){
                  var e=$('goNaa'); if(!e) return;
                  e.textContent=tr.naa || 'Ikke lige dér — det er feltet, der lyser op, du skal trykke på.';
                  e.hidden=false;
                  e.classList.remove('blink'); void e.offsetWidth; e.classList.add('blink');
                  if(TIP_FORM){ TIP_FORM.classList.remove('puls'); void TIP_FORM.offsetWidth; TIP_FORM.classList.add('puls'); }
                }

                function clearGuideTrace(){
                  if(GUIDE && GUIDE.maalEl && GUIDE_TRACE){
                    try{ GUIDE.maalEl.removeEventListener('click',GUIDE_TRACE,true); }catch(e){}
                  }
                  GUIDE_TRACE=null;
                  if(GUIDE_SHIFT){
                    try{ document.removeEventListener('click',GUIDE_SHIFT,true); }catch(e){}
                    try{ document.removeEventListener('pointerdown',GUIDE_SHIFT,true); }catch(e){}
                    try{ document.removeEventListener('mousedown',GUIDE_SHIFT,true); }catch(e){}
                    try{ document.removeEventListener('touchstart',GUIDE_SHIFT,true); }catch(e){}
                    GUIDE_SHIFT=null;
                  }
                  if(GUIDE_TIMER){ clearInterval(GUIDE_TIMER); GUIDE_TIMER=null; }
                  clearSelection('.tipboble.tipguide'); clearSelection('.tipspot');
                  TIP_FORM=null;
                }

                /* eos et accusamus et iusto
                   odio dignissimos ducimus qui blanditiis
                   praesentium voluptatum deleniti atque corrupti
                   quos dolores et quas molestias */
                function guidePlay(){
                  if(!GUIDE) return;
                  var g=guideData();
                  g.kap[GUIDE.id]=99; saveSettings(); learningQuiet();
                  clearGuideTrace(); GUIDE=null;
                  toast('Prøv løs. Når du er færdig, trykker du «Afslut øvelsen» øverst.',false);
                }
                /* excepturi sint occaecati cupiditate non */
                function restartGuide(){
                  if(!GUIDE) return;
                  clearGuideTrace();
                  GUIDE.t=0; GUIDE.retur=0;
                  var l=guideChapters(), k=null, i;
                  for(i=0;i<l.length;i++) if(l[i].id===GUIDE.id) k=l[i];
                  /* provident, similique sunt in culpa
                     qui officia deserunt mollitia animi, */
                  if(k && k.oeve && PRACTICE){ resetPractice(); setTimeout(function(){ guideStep(); },420); return; }
                  guideStep();
                }

                /* id est laborum et dolorum
                   fuga. Et harum quidem rerum
                   facilis est et expedita distinctio. */
                function skipGuideChapter(){
                  if(!GUIDE) return;
                  var l=guideChapters(), k=null, i;
                  for(i=0;i<l.length;i++) if(l[i].id===GUIDE.id) k=l[i];
                  clearGuideTrace();
                  GUIDE.t=k?k.trin.length:99;
                  endGuide(k);
                }
                function advanceGuide(){
                  if(!GUIDE) return;
                  /* Nam libero tempore, cum soluta
                     nobis est eligendi optio cumque
                     nihil impedit quo minus id
                     quod maxime placeat facere possimus,
                     omnis voluptas assumenda est, omnis
                     dolor repellendus. Temporibus autem quibusdam
                     et aut officiis debitis aut */
                  if(GUIDE.gaar) return;
                  GUIDE.gaar=true;
                  clearGuideTrace();
                  /* rerum necessitatibus saepe eveniet ut
                     et voluptates repudiandae sint et
                     molestiae non recusandae. Itaque earum
                     rerum hic tenetur a sapiente */
                  GUIDE.t++;
                  var g=guideData();
                  g.kap[GUIDE.id]=Math.max(g.kap[GUIDE.id]|0, GUIDE.t);
                  saveSettings();
                  learningQuiet();
                  guideStep();
                }
                function endGuide(k){
                  clearGuideTrace();
                  var f=guideProgress();
                  GUIDE=null;
                  /* delectus, ut aut reiciendis voluptatibus
                     maiores alias consequatur aut perferendis */
                  if(PRACTICE){ stopPractice(); return; }
                  if(f.klaret>=f.ialt) toast('Så har du været hele vejen igennem 🎉',false);
                  else toast('Godt klaret. Du kan tage næste kapitel, når du har lyst.',false,'Se guiden',guideOpen);
                }
                function finishGuide(){
                  clearGuideTrace(); GUIDE=null;
                  if(PRACTICE){ stopPractice(); return; }
                  toast('Guiden er lukket. Du finder den under «🎓 Lær vagtplanen».',false);
                }
                $('bGuide').addEventListener('click',guideOpen);
                $('bGuideTop').addEventListener('click',guideOpen);
                /* doloribus asperiores repellat. Lorem ipsum */
                function learningQuiet(){
                  var f=guideProgress();
                  $('bGuideTop').classList.toggle('rolig', f.ialt>0 && f.klaret>=f.ialt);
                }
                document.addEventListener('keydown',function(e){
                  if(e.key==='Escape'){
                    if(GUIDE){ finishGuide(); }
                    else if($('guide').classList.contains('aaben')) closeGuide();
                  }
                });

                fetchData(false);
                setInterval(function(){ if(!document.hidden){ renderHero(); if(view==='uge') renderGrid(); } },60000);
                })();
            """.trimIndent()

        val timed = measureTimedValue {
            parser.run(code)
                .stackTop
        }

        timed.value.shouldNotBeNull()
        timed.duration shouldBeLessThan 15.seconds
    }
})

