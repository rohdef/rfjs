package dk.rohdef.rfsimplejs.ast2.statement.literals

import dk.rohdef.rfsimplejs.ast2.statement.Expression

data class ArrayLiteral(
    val expressions: MutableList<Expression> = mutableListOf(),
) : SyntaticLiteral {
    constructor(vararg expressions: Expression) : this(mutableListOf(*expressions))

    fun withExpression(expression: Expression): ArrayLiteral {
        expressions.add(expression)
        return this
    }

    override fun toCode() = "[${expressions.joinToString(", ")}]"
}
