package dk.rohdef.rfsimplejs.ast2.statement.logic

import arrow.core.Option
import arrow.core.Some
import arrow.core.getOrElse
import arrow.core.none
import dk.rohdef.rfsimplejs.ast2.statement.BlockStatement
import dk.rohdef.rfsimplejs.ast2.statement.Identifier
import dk.rohdef.rfsimplejs.ast2.statement.Statement

data class TryCatch(
    val tryBlock: BlockStatement = BlockStatement(),
    val catchParameter: Option<Identifier> = none(),
    val catchBlock: BlockStatement = BlockStatement(),
    val finallyBlock: BlockStatement = BlockStatement(),
) : Statement {
    constructor(
        tryBlock: BlockStatement,
        catchBlock: BlockStatement,
    ) : this(
        tryBlock,
        none(),
        catchBlock,
        BlockStatement(),
    )

    constructor(
        tryBlock: BlockStatement,
        catchParameter: Identifier,
        catchBlock: BlockStatement,
    ) : this(
        tryBlock,
        Some(catchParameter),
        catchBlock,
        BlockStatement(),
    )

    constructor(
        tryBlock: BlockStatement,
        catchParameter: String,
        catchBlock: BlockStatement,
    ) : this(
        tryBlock,
        Some(Identifier(catchParameter)),
        catchBlock,
        BlockStatement(),
    )

    constructor(
        tryBlock: BlockStatement,
        catchBlock: BlockStatement,
        finallyBlock: BlockStatement,
    ) : this(
        tryBlock,
        none(),
        catchBlock,
        finallyBlock,
    )

    constructor(
        tryBlock: BlockStatement,
        catchParameter: Identifier,
        catchBlock: BlockStatement,
        finallyBlock: BlockStatement,
    ) : this(
        tryBlock,
        Some(catchParameter),
        catchBlock,
        finallyBlock,
    )

    constructor(
        tryBlock: BlockStatement,
        catchParameter: String,
        catchBlock: BlockStatement,
        finallyBlock: BlockStatement,
    ) : this(
        tryBlock,
        Some(Identifier(catchParameter)),
        catchBlock,
        finallyBlock,
    )

    override fun toCode() = """
        try {
            ${tryBlock.toCode()}
        } catch ${catchParameter.map { "(${it.name}) " }.getOrElse { "" }}{
            ${catchBlock.toCode()}
        } finally {
            ${finallyBlock.toCode()}
        }
    """.trimIndent()
}
