package dk.rohdef.rfsimplejs.benchmark

import com.github.mpe85.grampa.createGrammar
import com.github.mpe85.grampa.parser.Parser
import dk.rohdef.rfsimplejs.grammar.JavaScriptGrammar
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue

@DisplayName("JavaScript Parser Performance Benchmarks")
class PerformanceBenchmarkTest : FunSpec({
    val grammar = JavaScriptGrammar::class.createGrammar()
    val parser = Parser(grammar)

    fun runBenchmark(
        name: String,
        code: String,
        warmupIterations: Int = 3,
        benchmarkIterations: Int = 10,
    ): BenchmarkResult {
        // Warmup phase
        repeat(warmupIterations) {
            val result = parser.run(code)
            result.matched shouldBe true
            result.stackTop.shouldNotBeNull()
        }

        // Measurement phase
        val durations = mutableListOf<Duration>()
        repeat(benchmarkIterations) {
            val timed = measureTimedValue {
                parser.run(code)
            }
            timed.value.matched shouldBe true
            timed.value.stackTop.shouldNotBeNull()
            durations.add(timed.duration)
        }

        val totalDuration = durations.reduce { acc, d -> acc + d }
        val avgDuration = totalDuration / benchmarkIterations
        val minDuration = durations.minOrNull() ?: Duration.ZERO
        val maxDuration = durations.maxOrNull() ?: Duration.ZERO
        val linesCount = code.lines().size
        val charCount = code.length
        val charsPerMs = if (avgDuration.inWholeMicroseconds > 0) {
            (charCount.toDouble() / (avgDuration.inWholeMicroseconds / 1000.0))
        } else 0.0

        println(
            "Benchmark [$name]: " +
                "avg=${avgDuration}, min=${minDuration}, max=${maxDuration}, " +
                "chars=$charCount, lines=$linesCount, throughput=${String.format("%.2f", charsPerMs)} chars/ms",
        )

        avgDuration shouldBeLessThan 5.seconds

        return BenchmarkResult(
            name = name,
            averageDuration = avgDuration,
            minDuration = minDuration,
            maxDuration = maxDuration,
            totalChars = charCount,
            totalLines = linesCount,
        )
    }

    context("Micro benchmarks - Individual language constructs") {
        test("variable declarations and assignments") {
            val code = """
                var a = 1, b = "hello", c = true, d = null, e = undefined;
                let x = 100, y = 200, z = x + y * 2;
                const PI = 3.1415926535, TAU = PI * 2;
                a += 10;
                b = 'updated ' + b;
                x = y = z = 42;
            """.trimIndent()

            val result = runBenchmark("variable-declarations", code)
            result.totalLines shouldBe code.lines().size
        }

        test("arithmetic, bitwise, and boolean expressions") {
            val code = """
                var result = ((a + b) * (c - d) / (e % f)) + (g << 2) - (h >> 1) + (i >>> 3);
                var mask = (flags & 0xFF) | (options ^ 0x0F) & ~excluded;
                var condition = (x > 0 && y <= 100) || (!isReady && count !== 0) || (a === b ? x : y);
            """.trimIndent()

            val result = runBenchmark("expressions-and-precedence", code)
            result.totalLines shouldBe code.lines().size
        }

        test("literals (objects, arrays, regex, and template strings)") {
            val code = """
                var obj = {
                    "id": 101,
                    name: 'sample',
                    active: true,
                    nested: { x: 10, y: 20, z: [1, 2, 3, { k: "v" }] },
                    pattern: /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/gim,
                    description: `Item ${'$'}{"id"}: ${'$'}{name} is ${'$'}{active ? 'enabled' : 'disabled'}`
                };
                var arr = [1, "two", false, null, undefined, [3, 4], { a: 1 }];
            """.trimIndent()

            val result = runBenchmark("complex-literals", code)
            result.totalLines shouldBe code.lines().size
        }

        test("control flow (if-else, while, for, for-in, switch, try-catch)") {
            val code = """
                if (x > 10) {
                    doSomething();
                } else if (x > 5) {
                    fallback();
                } else {
                    reset();
                }

                while (hasMore()) {
                    processNext();
                    if (shouldStop()) break;
                }

                for (var i = 0, len = items.length; i < len; i++) {
                    total += items[i];
                }

                for (var key in config) {
                    validate(key, config[key]);
                }

                switch (status) {
                    case "INIT":
                        setup();
                        break;
                    case "RUNNING":
                        update();
                        break;
                    default:
                        cleanup();
                }

                try {
                    riskyOperation();
                } catch (e) {
                    logError(e);
                } finally {
                    closeResources();
                }
            """.trimIndent()

            val result = runBenchmark("control-flow", code)
            result.totalLines shouldBe code.lines().size
        }

        test("functions, closures, lambdas, and chained calls") {
            val code = """
                function calculateTotal(items, taxRate, discount) {
                    var subtotal = 0;
                    for (var i = 0; i < items.length; i++) {
                        subtotal += items[i].price * items[i].quantity;
                    }
                    var afterDiscount = subtotal - (discount || 0);
                    return afterDiscount + (afterDiscount * taxRate);
                }

                var double = x => x * 2;
                var add = (a, b = 0) => a + b;
                var transform = items => items.map(x => x * 2).filter(x => x > 10);

                var result = api.getUsers()
                    .filter(u => u.active)
                    .map(u => ({ id: u.id, fullName: u.firstName + ' ' + u.lastName }))
                    .sort((a, b) => a.id - b.id);
            """.trimIndent()

            val result = runBenchmark("functions-and-chains", code)
            result.totalLines shouldBe code.lines().size
        }
    }

    context("Medium benchmark - Realistic utility module") {
        test("date and scheduling helper module") {
            val code = """
                (function() {
                    "use strict";
                    var UGEDAGE = ['søndag', 'mandag', 'tirsdag', 'onsdag', 'torsdag', 'fredag', 'lørdag'];
                    var MDR = ['januar', 'februar', 'marts', 'april', 'maj', 'juni', 'juli', 'august', 'september', 'oktober', 'november', 'december'];
                    var GRUPPENAVN = { dag: 'Dagvagt', aften: 'Aftenvagt', nat: 'Nattevagt', doegn: 'Døgnvagt' };

                    function iso(d) {
                        var m = d.getMonth() + 1;
                        var g = d.getDate();
                        return d.getFullYear() + '-' + (m < 10 ? '0' : '') + m + '-' + (g < 10 ? '0' : '') + g;
                    }

                    function fraIso(s) {
                        var d = String(s).split('-');
                        return new Date(+d[0], +d[1] - 1, +d[2]);
                    }

                    function datoLoes(s) {
                        s = String(s || '').trim();
                        if (!s) return null;
                        var m = s.match(/^(\d{4})-(\d{2})-(\d{2})$/);
                        if (m) return new Date(+m[1], +m[2] - 1, +m[3]);
                        m = s.match(/^(\d{1,2})[.\-\/](\d{1,2})[.\-\/](\d{4})$/);
                        if (m) return new Date(+m[3], +m[2] - 1, +m[1]);
                        return null;
                    }

                    function plus(d, n) {
                        var k = new Date(d.getTime());
                        k.setDate(k.getDate() + n);
                        return k;
                    }

                    function mandag(d) {
                        var k = new Date(d.getTime());
                        k.setDate(k.getDate() - ((k.getDay() + 6) % 7));
                        k.setHours(0, 0, 0, 0);
                        return k;
                    }

                    function ugenr(d) {
                        var t = new Date(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()));
                        var dg = t.getUTCDay() || 7;
                        t.setUTCDate(t.getUTCDate() + 4 - dg);
                        var ny = new Date(Date.UTC(t.getUTCFullYear(), 0, 1));
                        return Math.ceil((((t - ny) / 86400000) + 1) / 7);
                    }

                    function timer(min) {
                        var t = min / 60;
                        return (Math.round(t * 10) / 10).toString().replace('.', ',') + ' t';
                    }

                    function tTal(x) {
                        var n = Math.round((Number(x) || 0) * 100) / 100;
                        var s = n.toFixed(2);
                        if (s.charAt(s.length - 1) === '0') s = s.slice(0, -1);
                        if (s.charAt(s.length - 1) === '0' && s.charAt(s.length - 2) === '.') s = s.slice(0, -2);
                        return s.replace('.', ',');
                    }

                    function mins(hhmm) {
                        var d = String(hhmm).split(':');
                        return (+d[0]) * 60 + (+d[1]);
                    }

                    function esc(s) {
                        return String(s == null ? '' : s).replace(/[&<>"']/g, function(c) {
                            return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
                        });
                    }

                    var PALET = ['#A7D8EE', '#C3E39A', '#F5C88F', '#CDBCEA', '#A5DED6', '#F3B3C1', '#B9C9DC', '#E4D49B'];
                    function farve(navn) {
                        if (!navn) return '#e7004c';
                        var h = 0;
                        for (var i = 0; i < navn.length; i++) {
                            h = (h * 31 + navn.charCodeAt(i)) >>> 0;
                        }
                        return PALET[h % PALET.length];
                    }

                    function paaFarve(hex) {
                        var h = String(hex || '').replace('#', '');
                        if (h.length !== 6) return '#10222f';
                        var r = parseInt(h.slice(0, 2), 16);
                        var g = parseInt(h.slice(2, 4), 16);
                        var b = parseInt(h.slice(4, 6), 16);
                        return (0.299 * r + 0.587 * g + 0.114 * b) > 150 ? '#10222f' : '#ffffff';
                    }

                    function init(navn) {
                        if (!navn) return '?';
                        var d = navn.trim().split(/\s+/);
                        return ((d[0] || '')[0] || '').toUpperCase() + ((d.length > 1 ? d[d.length - 1] : '')[0] || '').toUpperCase();
                    }

                    function avatar(navn, kl) {
                        return '<div class="av ' + (kl || '') + '" style="background:' + farve(navn) + '">' + esc(init(navn)) + '</div>';
                    }
                })();
            """.trimIndent()

            val result = runBenchmark("realistic-date-and-ui-helpers", code, warmupIterations = 3, benchmarkIterations = 10)
            result.totalLines shouldBe code.lines().size
        }
    }

    context("Macro and Scalability benchmark") {
        test("repeated and scaled script parsing throughput") {
            val baseUnit = """
                function processTransaction(account, amount, type) {
                    if (amount <= 0) {
                        return { success: false, error: "Invalid amount" };
                    }
                    var fee = type === "express" ? 2.50 : 0.50;
                    var total = amount + fee;
                    if (account.balance < total) {
                        return { success: false, error: "Insufficient funds" };
                    }
                    account.balance -= total;
                    account.history.push({ timestamp: new Date().getTime(), amount: amount, fee: fee, type: type });
                    return { success: true, newBalance: account.balance };
                }
            """.trimIndent()

            val scaledCode = buildString {
                append("(function() {\n")
                repeat(20) { index ->
                    append("// Section $index\n")
                    append(baseUnit.replace("processTransaction", "processTransaction_$index"))
                    append("\n\n")
                }
                append("})();\n")
            }

            val result = runBenchmark("scaled-multi-function-script", scaledCode, warmupIterations = 3, benchmarkIterations = 10)
            result.totalLines shouldBe scaledCode.lines().size
        }
    }
})

data class BenchmarkResult(
    val name: String,
    val averageDuration: Duration,
    val minDuration: Duration,
    val maxDuration: Duration,
    val totalChars: Int,
    val totalLines: Int,
)
