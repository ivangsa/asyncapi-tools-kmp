package com.asyncapi.kmp.handlebars.parser

/**
 * AST printer. `Program` decrements [padding] after its body, matching `printer.js`, so a block
 * leaves padding one lower for the following sibling.
 *
 * Upstream: `lib/handlebars/compiler/printer.js`
 */
internal fun print(ast: Node): String = Printer().print(ast)

private class Printer {
    private var padding = 0

    fun print(node: Node): String = when (node) {
        is Program -> printProgram(node)
        is MustacheStatement -> pad("{{ " + sexpr(node.path, node.params, node.hash) + " }}")
        is Decorator -> pad("{{ DIRECTIVE " + sexpr(node.path, node.params, node.hash) + " }}")
        is BlockStatement -> printBlock(node, directive = false)
        is DecoratorBlock -> printBlock(node, directive = true)
        is PartialStatement -> printPartial(node)
        is PartialBlockStatement -> printPartialBlock(node)
        is ContentStatement -> pad("CONTENT[ '" + node.value + "' ]")
        is CommentStatement -> pad("{{! '" + node.value + "' }}")
        is SubExpression -> sexpr(node.path, node.params, node.hash)
        is PathExpression -> (if (node.data) "@" else "") + "PATH:" + node.parts.joinToString("/")
        is StringLiteral -> "\"" + node.value + "\""
        is NumberLiteral -> "NUMBER{" + jsNumberToString(node.value) + "}"
        is BooleanLiteral -> "BOOLEAN{" + node.value + "}"
        is UndefinedLiteral -> "UNDEFINED"
        is NullLiteral -> "NULL"
        is Hash -> "HASH{" + node.pairs.joinToString(", ") { print(it) } + "}"
        is HashPair -> node.key + "=" + print(node.value)
    }

    private fun printProgram(program: Program): String {
        val out = StringBuilder()
        val params = program.blockParams
        if (params != null) {
            val line = StringBuilder("BLOCK PARAMS: [")
            for (param in params) line.append(' ').append(param)
            line.append(" ]")
            out.append(pad(line.toString()))
        }
        for (stmt in program.body) out.append(print(stmt))
        padding--
        return out.toString()
    }

    private fun printBlock(block: BlockBase, directive: Boolean): String {
        val out = StringBuilder()
        out.append(pad((if (directive) "DIRECTIVE " else "") + "BLOCK:"))
        padding++
        out.append(pad(sexpr(block.path, block.params, block.hash)))
        if (block.program != null) {
            out.append(pad("PROGRAM:"))
            padding++
            out.append(print(block.program!!))
            padding--
        }
        if (block.inverse != null) {
            if (block.program != null) padding++
            out.append(pad("{{^}}"))
            padding++
            out.append(print(block.inverse!!))
            padding--
            if (block.program != null) padding--
        }
        padding--
        return out.toString()
    }

    private fun printPartial(partial: PartialStatement): String {
        val content = StringBuilder("PARTIAL:")
        content.append(expressionOriginal(partial.name))
        if (partial.params.isNotEmpty()) content.append(' ').append(print(partial.params[0]))
        if (partial.hash != null) content.append(' ').append(print(partial.hash))
        return pad("{{> $content }}")
    }

    private fun printPartialBlock(partial: PartialBlockStatement): String {
        val content = StringBuilder("PARTIAL BLOCK:")
        content.append(expressionOriginal(partial.name))
        if (partial.params.isNotEmpty()) content.append(' ').append(print(partial.params[0]))
        if (partial.hash != null) content.append(' ').append(print(partial.hash))
        content.append(' ').append(pad("PROGRAM:"))
        padding++
        content.append(print(partial.program))
        padding--
        return pad("{{> $content }}")
    }

    private fun sexpr(path: Node, params: List<Node>, hash: Hash?): String {
        val rendered = params.joinToString(", ") { print(it) }
        val hashText = if (hash != null) " " + print(hash) else ""
        return print(path) + " [" + rendered + "]" + hashText
    }

    private fun pad(text: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < padding) {
            out.append("  ")
            i++
        }
        out.append(text).append('\n')
        return out.toString()
    }
}
