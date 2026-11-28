package dk.rohdef.rfsimplejs.ast2.statement.literals

import dk.rohdef.rfsimplejs.ast2.statement.Expression

data class TemplateLiteral(val values: MutableList<TemplateLiteralPart> = mutableListOf()) : LexicalLiteral {
    constructor(vararg values: TemplateLiteralPart) : this(mutableListOf(*values))

    override fun toCode(): String = "`${values.joinToString("") { it.toCode() }}`"

    fun withPart(part: TemplateLiteralPart): TemplateLiteral {
        values.add(part)
        return this
    }

    sealed interface TemplateLiteralPart {
        fun toCode(): String

        data class StringPart(val value: String) : TemplateLiteralPart {
            override fun toCode(): String = value
        }

        data class ExpressionPart(val expression: Expression) : TemplateLiteralPart {
            override fun toCode(): String = "\${${expression.toCode()}}"
        }
    }
}