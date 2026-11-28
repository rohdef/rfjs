package dk.rohdef.rfsimplejs.ast2.statement

data class BlockStatement(
    val statements: MutableList<Statement> = mutableListOf(),
) : Statement {
    constructor(vararg statements: Statement) : this(mutableListOf(*statements))

    override fun toCode() = statements.joinToString(";\n") { it.toCode() }

    fun withStatement(statement: Statement): BlockStatement {
        statements.add(statement)
        return this
    }
}
