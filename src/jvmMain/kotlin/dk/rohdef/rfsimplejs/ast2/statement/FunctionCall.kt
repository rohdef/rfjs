package dk.rohdef.rfsimplejs.ast2.statement

data class FunctionCall(
    val callee: Expression,
    val parameters: MutableList<Expression> = mutableListOf(),
) : Expression {
    constructor(callee: Expression, vararg parameters: Expression) : this(callee, mutableListOf(*parameters))

    fun withParameters(vararg newParameters: Expression): FunctionCall {
        parameters.addAll(newParameters)
        return this
    }

    override fun toCode() = "${callee.toCode()}(${parameters.joinToString(", ") { it.toCode() }})"
}