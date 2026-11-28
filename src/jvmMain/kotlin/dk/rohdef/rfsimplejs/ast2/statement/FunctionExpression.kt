package dk.rohdef.rfsimplejs.ast2.statement

import dk.rohdef.rfsimplejs.ast2.statement.literals.Undefined

data class FunctionExpression(
    val parameters: Parameters,
    val body: BlockStatement,
) : Expression {
    override fun toCode() = "function (${parameters.toCode()}) {\n${body.toCode() }}\n}"

    data class Parameters(
        val parameters: MutableList<Parameter> = mutableListOf(),
    ) : Statement {
        override fun toCode() = parameters.joinToString(", ") { it.toCode() }

        constructor(vararg parameters: Parameter) : this(mutableListOf(*parameters))

        fun withParameter(identifier: String) = withParameter(Parameter.IdentifierParameter(identifier, Undefined))
        fun withParameter(identifier: Identifier) = withParameter(Parameter.IdentifierParameter(identifier, Undefined))
        fun withParameter(identifier: String, value: Expression) = withParameter(Parameter.IdentifierParameter(identifier, value))
        fun withParameter(identifier: Identifier, value: Expression) = withParameter(Parameter.IdentifierParameter(identifier, value))
        fun withParameter(parameter: Parameter): Parameters {
            parameters.add(parameter)
            return this
        }
    }

    sealed interface Parameter : Expression {
        data class IdentifierParameter(
            val identifier: Identifier,
            val value: Expression,
        ) : Parameter {
            constructor(identifier: String) : this(Identifier(identifier), Undefined)
            constructor(identifier: Identifier) : this(identifier, Undefined)
            constructor(identifier: String, expression: Expression) : this(Identifier(identifier), expression)

            override fun toCode() = "${identifier.toCode()} = ${value.toCode()}"
        }

        data class ObjectDestructure(
            val properties: MutableList<Parameter> = mutableListOf(),
        ) : Parameter {
            constructor(vararg properties: Parameter) : this(mutableListOf(*properties))

            override fun toCode(): String {
                TODO("Not yet implemented")
            }

            fun withProperty(property: Parameter): ObjectDestructure {
                properties.add(property)
                return this
            }
        }

        data class ArrayDestructure(
            val elements: MutableList<Parameter> = mutableListOf(),
        ) : Parameter {
            constructor(vararg elements: Parameter) : this(mutableListOf(*elements))

            override fun toCode(): String {
                TODO("Not yet implemented")
            }

            fun withElement(element: Parameter): ArrayDestructure {
                elements.add(element)
                return this
            }
        }
    }
}
