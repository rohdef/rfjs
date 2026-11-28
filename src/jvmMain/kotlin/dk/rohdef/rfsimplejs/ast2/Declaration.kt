package dk.rohdef.rfsimplejs.ast2

import dk.rohdef.rfsimplejs.ast2.statement.Expression
import dk.rohdef.rfsimplejs.ast2.statement.Identifier

sealed interface Declaration<T : Declaration<T>> : Expression {
    val declarations: MutableMap<Identifier, Expression>

    fun declarationsAsCode(): String {
        return declarations
            .map { "${it.key.toCode()} = ${it.value.toCode()}" }
            .joinToString(",\n    ")
    }

    fun withDeclarion(identifier: Identifier, expression: Expression): T

    data class Variable(
        override val declarations: MutableMap<Identifier, Expression> = mutableMapOf(),
    ) : Declaration<Variable> {
        constructor(vararg declarations: Pair<Identifier, Expression>) : this(mutableMapOf(*declarations))

        override fun toCode() = "var ${declarationsAsCode()};"

        override fun withDeclarion(identifier: Identifier, expression: Expression): Variable {
            declarations[identifier] = expression
            return this
        }
    }

    data class Let(
        override val declarations: MutableMap<Identifier, Expression> = mutableMapOf(),
    ) : Declaration<Let> {
        constructor(vararg declarations: Pair<Identifier, Expression>) : this(mutableMapOf(*declarations))

        override fun toCode() = "let ${declarationsAsCode()};"

        override fun withDeclarion(identifier: Identifier, expression: Expression): Let {
            declarations[identifier] = expression
            return this
        }
    }

    data class Constant(
        override val declarations: MutableMap<Identifier, Expression> = mutableMapOf(),
    ) : Declaration<Constant> {
        constructor(vararg declarations: Pair<Identifier, Expression>) : this(mutableMapOf(*declarations))

        override fun toCode() = "const ${declarationsAsCode()};"

        override fun withDeclarion(identifier: Identifier, expression: Expression): Constant {
            declarations[identifier] = expression
            return this
        }
    }
}