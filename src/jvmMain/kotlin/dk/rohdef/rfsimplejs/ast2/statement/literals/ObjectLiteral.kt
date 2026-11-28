package dk.rohdef.rfsimplejs.ast2.statement.literals

import dk.rohdef.rfsimplejs.ast2.statement.Expression

data class ObjectLiteral(
    val properties: MutableMap<Expression, Expression> = mutableMapOf(),
) : SyntaticLiteral {
    constructor(vararg properties: Pair<Expression, Expression>) : this(mutableMapOf(*properties))

    override fun toCode() = """
        {
            ${properties.entries.joinToString(",\n") { (key, expression) -> "${key.toCode()}: ${expression.toCode()}" }}
        }
    """.trimIndent()

    fun withProperty(key: Expression, expression: Expression): ObjectLiteral {
        properties[key] = expression
        return this
    }
}
