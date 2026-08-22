package com.example.omr

enum class QuestionStatus(val label: String, val emoji: String) {
    CORRETA("Correta", "✅"),
    ERRADA("Errada", "❌"),
    EM_BRANCO("Em branco", "⬜"),
    INVALIDA("Inválida", "⚠️")
}

data class QuestionResult(
    val numero: Int,
    val respostaAluno: String, // "A", "B", "C", "D", "E", "BLANK", "INVALID"
    val respostaCorreta: String,
    val status: QuestionStatus,
    val confianca: Int, // 0 - 100%
    val alternativasMarcadas: List<String> = emptyList()
)

data class OmrScanOutput(
    val provaId: Long? = null,
    val matricula: String? = null,
    val alunoId: Long? = null,
    val questoes: List<QuestionResult>,
    val totalQuestoes: Int,
    val acertos: Int,
    val erros: Int,
    val emBranco: Int,
    val invalidas: Int,
    val nota: Double,
    val aproveitamento: Double
)

enum class CameraGuideStatus(val instruction: String, val icon: String, val isReady: Boolean) {
    FORA_DO_ENQUADRAMENTO("Posicione a folha dentro da área", "📐", false),
    INCLINADA("Ajuste a posição", "🔄", false),
    LONGE("Aproxime a câmera", "🔍", false),
    ESCURA("Melhore a iluminação", "💡", false),
    PRONTA("Folha pronta", "✨", true)
}
