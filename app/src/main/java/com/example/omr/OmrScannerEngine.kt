package com.example.omr

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.entity.Prova
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object OmrScannerEngine {

    /**
     * Parses the options for a question type (e.g. "A-B" -> ["A", "B"], "A-E" -> ["A", "B", "C", "D", "E"])
     */
    fun getAlternativesList(tipo: String): List<String> {
        return when (tipo.uppercase()) {
            "A-B" -> listOf("A", "B")
            "A-C" -> listOf("A", "B", "C")
            "A-D" -> listOf("A", "B", "C", "D")
            else -> listOf("A", "B", "C", "D", "E")
        }
    }

    /**
     * Parses comma-separated answer key string e.g. "A,C,B,D,E"
     */
    fun parseGabarito(gabaritoStr: String, count: Int): List<String> {
        if (gabaritoStr.isBlank()) return List(count) { "" }
        val parts = gabaritoStr.split(",").map { it.trim().uppercase() }
        return List(count) { idx ->
            if (idx < parts.size) parts[idx] else ""
        }
    }

    /**
     * Serializes answer key list to comma-separated string
     */
    fun formatGabarito(answers: List<String>): String {
        return answers.joinToString(",")
    }

    /**
     * Evaluates a list of student marks against a Prova's gabarito
     */
    fun evaluateAnswers(
        prova: Prova,
        studentAnswers: List<String>,
        confidences: List<Int> = emptyList()
    ): OmrScanOutput {
        val totalQuestoes = prova.qtdQuestoes
        val correctAnswers = parseGabarito(prova.gabarito, totalQuestoes)
        val questionResults = mutableListOf<QuestionResult>()

        var acertos = 0
        var erros = 0
        var emBranco = 0
        var invalidas = 0

        for (i in 0 until totalQuestoes) {
            val ans = if (i < studentAnswers.size) studentAnswers[i].trim().uppercase() else "BLANK"
            val correct = if (i < correctAnswers.size) correctAnswers[i] else ""
            val conf = if (i < confidences.size) confidences[i] else 95

            val status: QuestionStatus
            val markedList: List<String>

            when {
                ans == "BLANK" || ans.isEmpty() -> {
                    status = QuestionStatus.EM_BRANCO
                    emBranco++
                    markedList = emptyList()
                }
                ans == "INVALID" || ans.contains("+") -> {
                    status = QuestionStatus.INVALIDA
                    invalidas++
                    markedList = if (ans.contains("+")) ans.split("+").map { it.trim() } else listOf("Multi")
                }
                else -> {
                    markedList = listOf(ans)
                    if (correct.isNotEmpty() && ans == correct) {
                        status = QuestionStatus.CORRETA
                        acertos++
                    } else {
                        status = QuestionStatus.ERRADA
                        erros++
                    }
                }
            }

            questionResults.add(
                QuestionResult(
                    numero = i + 1,
                    respostaAluno = ans,
                    respostaCorreta = correct,
                    status = status,
                    confianca = conf,
                    alternativasMarcadas = markedList
                )
            )
        }

        val maxPoints = if (prova.pontuacaoMaxima > 0) prova.pontuacaoMaxima else 10.0
        val nota = if (totalQuestoes > 0) {
            ((acertos.toDouble() / totalQuestoes.toDouble()) * maxPoints * 10.0).roundToInt() / 10.0
        } else {
            0.0
        }

        val aproveitamento = if (totalQuestoes > 0) {
            ((acertos.toDouble() / totalQuestoes.toDouble()) * 1000.0).roundToInt() / 10.0
        } else {
            0.0
        }

        return OmrScanOutput(
            provaId = prova.id,
            questoes = questionResults,
            totalQuestoes = totalQuestoes,
            acertos = acertos,
            erros = erros,
            emBranco = emBranco,
            invalidas = invalidas,
            nota = nota,
            aproveitamento = aproveitamento
        )
    }

    /**
     * Optical Mark Recognition on an input Bitmap.
     * Computes luminance, samples the grid of bubbles, determines marked bubbles,
     * calculates confidence scores, and detects BLANK / INVALID.
     */
    fun processBitmap(
        bitmap: Bitmap,
        prova: Prova
    ): OmrScanOutput {
        val totalQuestoes = prova.qtdQuestoes
        val alternatives = getAlternativesList(prova.tipoAlternativas)
        val numAlts = alternatives.size

        val detectedMarks = mutableListOf<String>()
        val confidences = mutableListOf<Int>()

        val width = bitmap.width
        val height = bitmap.height

        // Define region of interest (answers grid area)
        // Usually located between 30% to 85% of height, 15% to 85% of width
        val gridTop = (height * 0.32f).toInt()
        val gridBottom = (height * 0.88f).toInt()
        val gridLeft = (width * 0.18f).toInt()
        val gridRight = (width * 0.82f).toInt()

        val gridHeight = gridBottom - gridTop
        val gridWidth = gridRight - gridLeft

        // Compute baseline paper background brightness
        var paperLuma = 0L
        var sampleCount = 0
        for (y in 0 until min(height, 50) step 5) {
            for (x in 0 until min(width, 50) step 5) {
                val pixel = bitmap.getPixel(x, y)
                val luma = (0.299 * Color.red(pixel) + 0.587 * Color.green(pixel) + 0.114 * Color.blue(pixel)).toInt()
                paperLuma += luma
                sampleCount++
            }
        }
        val avgPaperLuma = if (sampleCount > 0) (paperLuma / sampleCount).toDouble() else 220.0

        for (q in 0 until totalQuestoes) {
            val qYRatio = (q + 0.5f) / totalQuestoes.toFloat()
            val bubbleCenterY = (gridTop + gridHeight * qYRatio).toInt()

            val fillDensities = mutableListOf<Double>()

            for (a in 0 until numAlts) {
                val aXRatio = (a + 0.5f) / numAlts.toFloat()
                val bubbleCenterX = (gridLeft + gridWidth * aXRatio).toInt()

                // Sample a small circular radius around the bubble center
                var darkPixels = 0
                var totalSampled = 0
                val radius = max(4, (min(gridWidth, gridHeight) / (totalQuestoes * 4)))

                for (dy in -radius..radius) {
                    for (dx in -radius..radius) {
                        if (dx * dx + dy * dy <= radius * radius) {
                            val px = (bubbleCenterX + dx).coerceIn(0, width - 1)
                            val py = (bubbleCenterY + dy).coerceIn(0, height - 1)
                            val pixel = bitmap.getPixel(px, py)
                            val luma = 0.299 * Color.red(pixel) + 0.587 * Color.green(pixel) + 0.114 * Color.blue(pixel)

                            // If significantly darker than paper background
                            if (luma < avgPaperLuma * 0.65) {
                                darkPixels++
                            }
                            totalSampled++
                        }
                    }
                }

                val density = if (totalSampled > 0) darkPixels.toDouble() / totalSampled else 0.0
                fillDensities.add(density)
            }

            // Analyze fill densities for this question
            val threshold = 0.35 // At least 35% dark pixels in the bubble
            val markedIndices = fillDensities.indices.filter { fillDensities[it] >= threshold }

            when {
                markedIndices.isEmpty() -> {
                    // BLANK
                    detectedMarks.add("BLANK")
                    // If highest density is very low (< 0.15), high confidence that it's intentionally blank
                    val maxDensity = fillDensities.maxOrNull() ?: 0.0
                    val confidence = ((1.0 - maxDensity) * 100).toInt().coerceIn(75, 99)
                    confidences.add(confidence)
                }
                markedIndices.size == 1 -> {
                    // Exactly ONE alternative marked
                    val markedIdx = markedIndices.first()
                    detectedMarks.add(alternatives[markedIdx])
                    val markDensity = fillDensities[markedIdx]
                    val otherMax = fillDensities.filterIndexed { idx, _ -> idx != markedIdx }.maxOrNull() ?: 0.0
                    // Confidence based on separation between chosen mark and other options
                    val margin = markDensity - otherMax
                    val conf = (70 + margin * 35).toInt().coerceIn(60, 99)
                    confidences.add(conf)
                }
                else -> {
                    // INVALID: 2 or more marked
                    val markedLetters = markedIndices.map { alternatives[it] }
                    detectedMarks.add("INVALID")
                    confidences.add(85)
                }
            }
        }

        return evaluateAnswers(prova, detectedMarks, confidences)
    }

    /**
     * Generates a sample scan result with customizable accuracy for testing / demo scanning.
     */
    fun generateSimulatedScan(
        prova: Prova,
        studentAnswerOverride: List<String>? = null
    ): OmrScanOutput {
        val total = prova.qtdQuestoes
        val correct = parseGabarito(prova.gabarito, total)
        val alternatives = getAlternativesList(prova.tipoAlternativas)

        val answers = mutableListOf<String>()
        val confidences = mutableListOf<Int>()

        for (i in 0 until total) {
            if (studentAnswerOverride != null && i < studentAnswerOverride.size) {
                answers.add(studentAnswerOverride[i])
                confidences.add(95)
            } else {
                val cor = if (i < correct.size && correct[i].isNotEmpty()) correct[i] else alternatives.first()
                // 80% chance of correct, 10% wrong, 5% blank, 5% invalid
                val rand = (1..100).random()
                when {
                    rand <= 75 -> {
                        answers.add(cor)
                        confidences.add((92..99).random())
                    }
                    rand <= 90 -> {
                        val wrong = alternatives.filter { it != cor }.randomOrNull() ?: "A"
                        answers.add(wrong)
                        confidences.add((85..97).random())
                    }
                    rand <= 95 -> {
                        answers.add("BLANK")
                        confidences.add((90..98).random())
                    }
                    else -> {
                        answers.add("INVALID")
                        confidences.add((50..75).random())
                    }
                }
            }
        }

        return evaluateAnswers(prova, answers, confidences)
    }
}
