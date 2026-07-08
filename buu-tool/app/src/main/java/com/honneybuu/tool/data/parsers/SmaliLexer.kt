package com.honneybuu.tool.data.parsers

/**
 * Smali Lexer - Tokenisiert Smali-Code
 * Smali ist das Bytecode-Format von Android (Java → Dex → Smali)
 *
 * Format Beispiel:
 * .class Lcom/example/MainActivity;
 * .method public onCreate(Landroid/os/Bundle;)V
 *     .registers 2
 *     invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
 *     return-void
 * .end method
 */

enum class SmaliTokenType {
    // Direktiven
    CLASS, METHOD, FIELD, ANNOTATION, ENUM, IMPLEMENTS, SOURCE, DEBUG, SPARSE_SWITCH, PACKED_SWITCH,
    
    // Keywords
    PUBLIC, PRIVATE, PROTECTED, STATIC, FINAL, VOLATILE, TRANSIENT, SYNCHRONIZED, NATIVE, ABSTRACT, STRICTFP,
    
    // Registers
    REGISTER, PARAMETER,
    
    // Instructions
    INVOKE, RETURN, IF, GOTO, THROW, NEW_INSTANCE, CONST,
    
    // Types
    TYPE, PRIMITIVE,
    
    // Literals
    STRING, NUMBER, BOOLEAN,
    
    // Operators
    COLON, COMMA, DOT, ARROW, LBRACE, RBRACE, LPAREN, RPAREN, LBRACKET, RBRACKET,
    
    // Comments
    COMMENT, LINE_COMMENT,
    
    // Other
    IDENTIFIER, WHITESPACE, EOF, ERROR
}

data class SmaliToken(
    val type: SmaliTokenType,
    val text: String,
    val line: Int,
    val column: Int,
    val startOffset: Int,
    val endOffset: Int
)

/**
 * Smali Lexer - Konvertiert Smali-String zu Token-Liste
 */
class SmaliLexer(private val input: String) {
    private var pos = 0
    private var line = 1
    private var column = 1
    private val tokens = mutableListOf<SmaliToken>()

    fun tokenize(): List<SmaliToken> {
        while (pos < input.length) {
            when {
                peek() == '#' -> scanLineComment()
                peek() == '\n' -> {
                    pos++
                    line++
                    column = 1
                }
                peek()?.isWhitespace() == true -> scanWhitespace()
                peek() == '.' -> scanDirective()
                peek() == ':' -> addToken(SmaliTokenType.COLON)
                peek() == ',' -> addToken(SmaliTokenType.COMMA)
                peek() == '→' || (peek() == '-' && peekNext() == '>') -> {
                    if (peek() == '-') {
                        pos += 2
                        column += 2
                    } else {
                        pos++
                        column++
                    }
                    addToken(SmaliTokenType.ARROW)
                }
                peek() == '{' -> addToken(SmaliTokenType.LBRACE)
                peek() == '}' -> addToken(SmaliTokenType.RBRACE)
                peek() == '(' -> addToken(SmaliTokenType.LPAREN)
                peek() == ')' -> addToken(SmaliTokenType.RPAREN)
                peek() == '[' -> addToken(SmaliTokenType.LBRACKET)
                peek() == ']' -> addToken(SmaliTokenType.RBRACKET)
                peek() == '"' -> scanString()
                peek() == 'p' && pos + 1 < input.length && input[pos + 1].isDigit() -> scanRegister()
                peek() == 'v' && pos + 1 < input.length && input[pos + 1].isDigit() -> scanRegister()
                peek()?.isDigit() == true || (peek() == '-' && peekNext()?.isDigit() == true) -> scanNumber()
                peek()?.isLetter() == true -> scanIdentifierOrKeyword()
                else -> {
                    pos++
                    column++
                }
            }
        }
        tokens.add(SmaliToken(SmaliTokenType.EOF, "", line, column, pos, pos))
        return tokens
    }

    private fun scanLineComment() {
        val startPos = pos
        val startCol = column
        while (peek() != '\n' && pos < input.length) {
            pos++
            column++
        }
        tokens.add(SmaliToken(SmaliTokenType.LINE_COMMENT, input.substring(startPos, pos), line, startCol, startPos, pos))
    }

    private fun scanWhitespace() {
        while (peek()?.isWhitespace() == true && peek() != '\n') {
            pos++
            column++
        }
    }

    private fun scanDirective() {
        val startPos = pos
        val startCol = column
        pos++ // .
        column++

        while (peek()?.isLetterOrDigit() == true || peek() == '_' || peek() == '-') {
            pos++
            column++
        }

        val directive = input.substring(startPos + 1, pos)
        val tokenType = when (directive) {
            "class" -> SmaliTokenType.CLASS
            "method" -> SmaliTokenType.METHOD
            "field" -> SmaliTokenType.FIELD
            "annotation" -> SmaliTokenType.ANNOTATION
            "enum" -> SmaliTokenType.ENUM
            "implements" -> SmaliTokenType.IMPLEMENTS
            "source" -> SmaliTokenType.SOURCE
            "debug" -> SmaliTokenType.DEBUG
            "sparse-switch" -> SmaliTokenType.SPARSE_SWITCH
            "packed-switch" -> SmaliTokenType.PACKED_SWITCH
            else -> SmaliTokenType.DIRECTIVE
        }
        tokens.add(SmaliToken(tokenType, input.substring(startPos, pos), line, startCol, startPos, pos))
    }

    private fun scanString() {
        val startPos = pos
        val startCol = column
        pos++ // "
        column++
        while (peek() != '"' && pos < input.length && peek() != '\n') {
            if (peek() == '\\') {
                pos += 2
                column += 2
            } else {
                pos++
                column++
            }
        }
        if (peek() == '"') {
            pos++
            column++
        }
        tokens.add(SmaliToken(SmaliTokenType.STRING, input.substring(startPos, pos), line, startCol, startPos, pos))
    }

    private fun scanRegister() {
        val startPos = pos
        val startCol = column
        pos++ // p oder v
        column++
        while (peek()?.isDigit() == true) {
            pos++
            column++
        }
        tokens.add(SmaliToken(SmaliTokenType.REGISTER, input.substring(startPos, pos), line, startCol, startPos, pos))
    }

    private fun scanNumber() {
        val startPos = pos
        val startCol = column
        if (peek() == '-') {
            pos++
            column++
        }
        while (peek()?.isDigit() == true || peek() == '.' || peek() == 'x' || peek() == 'X') {
            pos++
            column++
        }
        tokens.add(SmaliToken(SmaliTokenType.NUMBER, input.substring(startPos, pos), line, startCol, startPos, pos))
    }

    private fun scanIdentifierOrKeyword() {
        val startPos = pos
        val startCol = column
        while (peek()?.isLetterOrDigit() == true || peek() == '_' || peek() == '/' || peek() == ';' || peek() == '$') {
            pos++
            column++
        }
        val text = input.substring(startPos, pos)
        val tokenType = when (text) {
            "public" -> SmaliTokenType.PUBLIC
            "private" -> SmaliTokenType.PRIVATE
            "protected" -> SmaliTokenType.PROTECTED
            "static" -> SmaliTokenType.STATIC
            "final" -> SmaliTokenType.FINAL
            "volatile" -> SmaliTokenType.VOLATILE
            "transient" -> SmaliTokenType.TRANSIENT
            "synchronized" -> SmaliTokenType.SYNCHRONIZED
            "native" -> SmaliTokenType.NATIVE
            "abstract" -> SmaliTokenType.ABSTRACT
            "strictfp" -> SmaliTokenType.STRICTFP
            "invoke-virtual", "invoke-super", "invoke-direct", "invoke-static", "invoke-interface" -> SmaliTokenType.INVOKE
            "return", "return-void" -> SmaliTokenType.RETURN
            "if-eqz", "if-nez", "if-ltz", "if-lez", "if-gtz", "if-gez" -> SmaliTokenType.IF
            "goto" -> SmaliTokenType.GOTO
            "throw" -> SmaliTokenType.THROW
            "new-instance" -> SmaliTokenType.NEW_INSTANCE
            "const" -> SmaliTokenType.CONST
            "true", "false" -> SmaliTokenType.BOOLEAN
            else -> if (text.startsWith("L") && text.endsWith(";")) SmaliTokenType.TYPE else SmaliTokenType.IDENTIFIER
        }
        tokens.add(SmaliToken(tokenType, text, line, startCol, startPos, pos))
    }

    private fun addToken(type: SmaliTokenType) {
        val startPos = pos
        val startCol = column
        pos++
        column++
        tokens.add(SmaliToken(type, input.substring(startPos, pos), line, startCol, startPos, pos))
    }

    private fun peek(): Char? = if (pos < input.length) input[pos] else null
    private fun peekNext(): Char? = if (pos + 1 < input.length) input[pos + 1] else null
}

// Extension für smaliTokenType
private const val DIRECTIVE = "DIRECTIVE"
