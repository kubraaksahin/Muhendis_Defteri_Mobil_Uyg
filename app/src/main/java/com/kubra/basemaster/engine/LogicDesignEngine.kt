package com.kubra.basemaster.engine

import java.util.Locale

enum class CanonicalFormMode {
    MINTERM,
    MAXTERM
}

data class TruthTableRow(
    val mintermIndex: Int,
    val inputs: Map<Char, Int>,
    val output: Int
)

data class KMapGroup(
    val cells: List<Pair<Int, Int>>,
    val term: String
)

data class LogicAnalysisResult(
    val variables: List<Char>,
    val rows: List<TruthTableRow>,
    val minterms: List<Int>,
    val maxterms: List<Int>,
    val sopExpression: String,
    val posExpression: String,
    val kMapGrid: List<List<Int>>,
    val rowLabels: List<String>,
    val colLabels: List<String>,
    val kMapGroups: List<KMapGroup>,
    val minimizedSop: String,
    val minimizedPos: String
)

object LogicDesignEngine {

    fun analyzeExpression(rawExpression: String, forcedVarCount: Int? = null): LogicAnalysisResult? {
        val cleaned = rawExpression.filter { !it.isDigit() }.trim()
        if (cleaned.isEmpty()) return null

        val detectedVars = cleaned.uppercase(Locale.US)
            .filter { it in listOf('A', 'B', 'C', 'D') }
            .toSet()

        val varCount = when {
            forcedVarCount != null && forcedVarCount in 1..4 -> forcedVarCount.coerceAtLeast(detectedVars.size.coerceAtLeast(1))
            detectedVars.isEmpty() -> 2
            else -> when (detectedVars.maxOf { it }) {
                'A' -> 1
                'B' -> 2
                'C' -> 3
                else -> 4
            }
        }.coerceIn(1, 4)

        val variables = listOf('A', 'B', 'C', 'D').take(varCount)
        val totalRows = 1 shl varCount

        val rows = (0 until totalRows).map { idx ->
            val inputMap = LinkedHashMap<Char, Int>()
            variables.forEachIndexed { pos, v ->
                val bit = (idx shr (varCount - 1 - pos)) and 1
                inputMap[v] = bit
            }
            val outVal = evaluateBoolean(cleaned, inputMap) ?: return null
            TruthTableRow(
                mintermIndex = idx,
                inputs = inputMap,
                output = if (outVal) 1 else 0
            )
        }

        val minterms = rows.filter { it.output == 1 }.map { it.mintermIndex }
        val maxterms = rows.filter { it.output == 0 }.map { it.mintermIndex }

        val sopExpression = buildSop(minterms, variables)
        val posExpression = buildPos(maxterms, variables)

        val kMapData = buildKMap(varCount, variables, rows, targetBit = 1)
        val minimizedSop = if (kMapData.groups.isEmpty()) {
            if (minterms.size == totalRows) "1" else "0"
        } else {
            kMapData.groups.joinToString(" + ") { it.term }
        }

        val kMapPosData = buildKMap(varCount, variables, rows, targetBit = 0)
        val minimizedPos = if (kMapPosData.groups.isEmpty()) {
            if (maxterms.size == totalRows) "0" else "1"
        } else {
            kMapPosData.groups.joinToString("") { it.term }
        }

        return LogicAnalysisResult(
            variables = variables,
            rows = rows,
            minterms = minterms,
            maxterms = maxterms,
            sopExpression = sopExpression,
            posExpression = posExpression,
            kMapGrid = kMapData.grid,
            rowLabels = kMapData.rowLabels,
            colLabels = kMapData.colLabels,
            kMapGroups = kMapData.groups,
            minimizedSop = minimizedSop,
            minimizedPos = minimizedPos
        )
    }

    private fun buildSop(minterms: List<Int>, variables: List<Char>): String {
        if (minterms.isEmpty()) return "0"
        if (minterms.size == (1 shl variables.size)) return "1"

        return minterms.joinToString(" + ") { m ->
            variables.mapIndexed { idx, v ->
                val bit = (m shr (variables.size - 1 - idx)) and 1
                if (bit == 1) "$v" else "$v'"
            }.joinToString("")
        }
    }

    private fun buildPos(maxterms: List<Int>, variables: List<Char>): String {
        if (maxterms.isEmpty()) return "1"
        if (maxterms.size == (1 shl variables.size)) return "0"

        return maxterms.joinToString("") { m ->
            val terms = variables.mapIndexed { idx, v ->
                val bit = (m shr (variables.size - 1 - idx)) and 1
                if (bit == 0) "$v" else "$v'"
            }.joinToString(" + ")
            "($terms)"
        }
    }

    private data class KMapInternal(
        val grid: List<List<Int>>,
        val rowLabels: List<String>,
        val colLabels: List<String>,
        val groups: List<KMapGroup>
    )

    private fun buildKMap(
        varCount: Int,
        variables: List<Char>,
        rows: List<TruthTableRow>,
        targetBit: Int = 1
    ): KMapInternal {
        val outputByIndex = rows.associate { it.mintermIndex to it.output }

        return when (varCount) {
            1 -> {
                val rowLabels = listOf("${variables[0]}=0", "${variables[0]}=1")
                val colLabels = listOf("Çıkış")
                val grid = listOf(
                    listOf(outputByIndex[0] ?: 0),
                    listOf(outputByIndex[1] ?: 0)
                )
                val groups = findGroups(grid, rowLabels, colLabels, variables, is2Var = false, is3Var = false, targetBit = targetBit)
                KMapInternal(grid, rowLabels, colLabels, groups)
            }
            2 -> {
                val rowLabels = listOf("${variables[0]}=0", "${variables[0]}=1")
                val colLabels = listOf("${variables[1]}=0", "${variables[1]}=1")
                val grid = listOf(
                    listOf(outputByIndex[0] ?: 0, outputByIndex[1] ?: 0),
                    listOf(outputByIndex[2] ?: 0, outputByIndex[3] ?: 0)
                )
                val groups = findGroups(grid, rowLabels, colLabels, variables, is2Var = true, is3Var = false, targetBit = targetBit)
                KMapInternal(grid, rowLabels, colLabels, groups)
            }
            3 -> {
                val rowLabels = listOf("${variables[0]}=0", "${variables[0]}=1")
                val colLabels = listOf("00", "01", "11", "10")
                val grayCols = listOf(0, 1, 3, 2)
                val grid = (0..1).map { r ->
                    grayCols.map { cBits ->
                        val idx = (r shl 2) or cBits
                        outputByIndex[idx] ?: 0
                    }
                }
                val groups = findGroups(grid, rowLabels, colLabels, variables, is2Var = false, is3Var = true, targetBit = targetBit)
                KMapInternal(grid, rowLabels, colLabels, groups)
            }
            else -> {
                val gray = listOf(0, 1, 3, 2)
                val rowLabels = listOf("00", "01", "11", "10")
                val colLabels = listOf("00", "01", "11", "10")
                val grid = gray.map { rBits ->
                    gray.map { cBits ->
                        val idx = (rBits shl 2) or cBits
                        outputByIndex[idx] ?: 0
                    }
                }
                val groups = findGroups(grid, rowLabels, colLabels, variables, is2Var = false, is3Var = false, targetBit = targetBit)
                KMapInternal(grid, rowLabels, colLabels, groups)
            }
        }
    }

    private fun findGroups(
        grid: List<List<Int>>,
        rowLabels: List<String>,
        colLabels: List<String>,
        variables: List<Char>,
        is2Var: Boolean,
        is3Var: Boolean,
        targetBit: Int = 1
    ): List<KMapGroup> {
        val numRows = grid.size
        val numCols = grid.firstOrNull()?.size ?: 0
        if (numRows == 0 || numCols == 0) return emptyList()

        val targets = mutableSetOf<Pair<Int, Int>>()
        for (r in 0 until numRows) {
            for (c in 0 until numCols) {
                if (grid[r][c] == targetBit) targets.add(r to c)
            }
        }
        if (targets.isEmpty()) return emptyList()

        val candidates = mutableListOf<List<Pair<Int, Int>>>()
        val rectSizes = listOf(
            4 to 4, 4 to 2, 2 to 4,
            4 to 1, 1 to 4, 2 to 2,
            2 to 1, 1 to 2, 1 to 1
        )

        for ((h, w) in rectSizes) {
            if (h > numRows || w > numCols) continue
            for (rStart in 0 until numRows) {
                for (cStart in 0 until numCols) {
                    val cells = mutableListOf<Pair<Int, Int>>()
                    var allMatch = true
                    for (dr in 0 until h) {
                        for (dc in 0 until w) {
                            val rr = (rStart + dr) % numRows
                            val cc = (cStart + dc) % numCols
                            if (grid[rr][cc] != targetBit) {
                                allMatch = false
                                break
                            }
                            cells.add(rr to cc)
                        }
                        if (!allMatch) break
                    }
                    if (allMatch) {
                        val distinct = cells.distinct()
                        if (candidates.none { it.toSet() == distinct.toSet() }) {
                            candidates.add(distinct)
                        }
                    }
                }
            }
        }

        val covered = mutableSetOf<Pair<Int, Int>>()
        val chosen = mutableListOf<KMapGroup>()

        for (groupCells in candidates.sortedByDescending { it.size }) {
            if (groupCells.any { it !in covered }) {
                covered.addAll(groupCells)
                val term = if (targetBit == 1) {
                    cellsToTerm(groupCells, rowLabels, colLabels, variables, is2Var, is3Var)
                } else {
                    cellsToMaxtermTerm(groupCells, rowLabels, colLabels, variables, is2Var, is3Var)
                }
                chosen.add(KMapGroup(cells = groupCells, term = term))
            }
        }

        return chosen
    }

    private fun cellsToTerm(
        cells: List<Pair<Int, Int>>,
        rowLabels: List<String>,
        colLabels: List<String>,
        variables: List<Char>,
        is2Var: Boolean,
        is3Var: Boolean
    ): String {
        val assignments = cells.map { (r, c) ->
            val rBits = rowLabels[r].filter { it == '0' || it == '1' }
            val cBits = colLabels[c].filter { it == '0' || it == '1' }
            when {
                variables.size == 1 -> listOf(variables[0] to rBits.first())
                is2Var -> listOf(variables[0] to rBits.first(), variables[1] to cBits.first())
                is3Var -> listOf(
                    variables[0] to rBits[0],
                    variables[1] to cBits[0],
                    variables[2] to cBits[1]
                )
                else -> listOf(
                    variables[0] to rBits[0],
                    variables[1] to rBits[1],
                    variables[2] to cBits[0],
                    variables[3] to cBits[1]
                )
            }
        }

        val varNames = assignments.first().map { it.first }
        val fixedParts = varNames.mapNotNull { v ->
            val vals = assignments.mapNotNull { list -> list.firstOrNull { it.first == v }?.second }.toSet()
            when {
                vals.size == 1 && vals.first() == '1' -> "$v"
                vals.size == 1 && vals.first() == '0' -> "$v'"
                else -> null
            }
        }

        return if (fixedParts.isEmpty()) "1" else fixedParts.joinToString("")
    }

    private fun cellsToMaxtermTerm(
        cells: List<Pair<Int, Int>>,
        rowLabels: List<String>,
        colLabels: List<String>,
        variables: List<Char>,
        is2Var: Boolean,
        is3Var: Boolean
    ): String {
        val assignments = cells.map { (r, c) ->
            val rBits = rowLabels[r].filter { it == '0' || it == '1' }
            val cBits = colLabels[c].filter { it == '0' || it == '1' }
            when {
                variables.size == 1 -> listOf(variables[0] to rBits.first())
                is2Var -> listOf(variables[0] to rBits.first(), variables[1] to cBits.first())
                is3Var -> listOf(
                    variables[0] to rBits[0],
                    variables[1] to cBits[0],
                    variables[2] to cBits[1]
                )
                else -> listOf(
                    variables[0] to rBits[0],
                    variables[1] to rBits[1],
                    variables[2] to cBits[0],
                    variables[3] to cBits[1]
                )
            }
        }

        val varNames = assignments.first().map { it.first }
        val fixedParts = varNames.mapNotNull { v ->
            val vals = assignments.mapNotNull { list -> list.firstOrNull { it.first == v }?.second }.toSet()
            when {
                vals.size == 1 && vals.first() == '0' -> "$v"
                vals.size == 1 && vals.first() == '1' -> "$v'"
                else -> null
            }
        }

        return if (fixedParts.isEmpty()) "0" else "(${fixedParts.joinToString(" + ")})"
    }

    private fun evaluateBoolean(expr: String, vars: Map<Char, Int>): Boolean? {
        val tokens = tokenize(expr.uppercase(Locale.US), vars) ?: return null
        if (tokens.isEmpty()) return null
        val parser = BooleanParser(tokens)
        val result = parser.parseOr() ?: return null
        return if (parser.isAtEnd()) result else null
    }

    private sealed interface Token {
        data class Value(val b: Boolean) : Token
        data object And : Token
        data object Or : Token
        data object Xor : Token
        data object Not : Token
        data object LParen : Token
        data object RParen : Token
    }

    private fun tokenize(expr: String, vars: Map<Char, Int>): List<Token>? {
        val raw = mutableListOf<Token>()
        var i = 0
        while (i < expr.length) {
            val ch = expr[i]
            when {
                ch.isDigit() -> return null
                ch.isWhitespace() -> i++
                ch in vars.keys -> {
                    raw.add(Token.Value((vars[ch] ?: 0) != 0))
                    i++
                }
                ch == '!' || ch == '~' -> {
                    raw.add(Token.Not)
                    i++
                }
                ch == '\'' -> {
                    if (raw.isEmpty()) return null
                    val prev = raw.removeAt(raw.lastIndex)
                    if (prev is Token.Value) {
                        raw.add(Token.Value(!prev.b))
                    } else if (prev is Token.RParen) {
                        raw.add(prev)
                        raw.add(Token.Not)
                    } else {
                        return null
                    }
                    i++
                }
                ch == '&' || ch == '*' -> {
                    raw.add(Token.And)
                    i++
                }
                ch == '|' || ch == '+' -> {
                    raw.add(Token.Or)
                    i++
                }
                ch == '^' -> {
                    raw.add(Token.Xor)
                    i++
                }
                ch == '(' -> {
                    raw.add(Token.LParen)
                    i++
                }
                ch == ')' -> {
                    raw.add(Token.RParen)
                    i++
                }
                else -> return null
            }
        }

        val expanded = mutableListOf<Token>()
        for (idx in raw.indices) {
            val cur = raw[idx]
            if (idx > 0) {
                val prev = raw[idx - 1]
                val prevEndsExpr = prev is Token.Value || prev is Token.RParen
                val curStartsExpr = cur is Token.Value || cur is Token.LParen || cur is Token.Not
                if (prevEndsExpr && curStartsExpr) {
                    expanded.add(Token.And)
                }
            }
            expanded.add(cur)
        }
        return expanded
    }

    private class BooleanParser(private val tokens: List<Token>) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        fun parseOr(): Boolean? {
            var left = parseXor() ?: return null
            while (!isAtEnd() && tokens[pos] is Token.Or) {
                pos++
                val right = parseXor() ?: return null
                left = left || right
            }
            return left
        }

        private fun parseXor(): Boolean? {
            var left = parseAnd() ?: return null
            while (!isAtEnd() && tokens[pos] is Token.Xor) {
                pos++
                val right = parseAnd() ?: return null
                left = left xor right
            }
            return left
        }

        private fun parseAnd(): Boolean? {
            var left = parseUnary() ?: return null
            while (!isAtEnd() && tokens[pos] is Token.And) {
                pos++
                val right = parseUnary() ?: return null
                left = left && right
            }
            return left
        }

        private fun parseUnary(): Boolean? {
            if (!isAtEnd() && tokens[pos] is Token.Not) {
                pos++
                val operand = parseUnary() ?: return null
                return !operand
            }
            return parsePrimary()
        }

        private fun parsePrimary(): Boolean? {
            if (isAtEnd()) return null
            return when (val t = tokens[pos]) {
                is Token.Value -> {
                    pos++
                    t.b
                }
                is Token.LParen -> {
                    pos++
                    val inside = parseOr() ?: return null
                    if (isAtEnd() || tokens[pos] !is Token.RParen) return null
                    pos++
                    inside
                }
                else -> null
            }
        }
    }
}