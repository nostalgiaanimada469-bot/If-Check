package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.entity.Aluno
import com.example.data.entity.Prova
import com.example.data.entity.Resultado
import com.example.data.entity.Turma
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object ReportExporter {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    /**
     * Exports class results to CSV
     */
    fun exportTurmaCsv(
        context: Context,
        turma: Turma,
        provas: List<Prova>,
        alunos: List<Aluno>,
        resultados: List<Resultado>
    ): Intent? {
        return try {
            val sb = StringBuilder()
            sb.append("IF Check - Relatório da Turma: ${turma.nome}\n")
            sb.append("Série: ${turma.serie}; Turno: ${turma.turno}; Data de Geração: ${dateFormat.format(Date())}\n\n")
            sb.append("Matrícula,Aluno,Prova,Disciplina,Acertos,Total Questões,Nota,Aproveitamento (%),Status\n")

            val alunosMap = alunos.associateBy { it.id }
            val provasMap = provas.associateBy { it.id }

            for (res in resultados) {
                val aluno = alunosMap[res.alunoId]
                val prova = provasMap[res.provaId]
                val mat = aluno?.matricula ?: "-"
                val nome = aluno?.nome ?: "Aluno desconhecido"
                val pNome = prova?.nome ?: "Prova desconhecida"
                val disc = prova?.disciplina ?: "-"
                val status = if (res.nota >= 6.0) "Aprovado" else "Recuperação"

                sb.append("\"$mat\",\"$nome\",\"$pNome\",\"$disc\",${res.acertos},${res.totalQuestoes},${String.format(Locale.US, "%.1f", res.nota)},${String.format(Locale.US, "%.1f", res.aproveitamentoPercent)},\"$status\"\n")
            }

            saveAndShareTextFile(context, "relatorio_turma_${turma.id}.csv", "text/csv", sb.toString(), "Relatório da Turma ${turma.nome} (CSV)")
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Exports exam analytics to CSV
     */
    fun exportExamAnalyticsCsv(
        context: Context,
        prova: Prova,
        turma: Turma?,
        resultados: List<Resultado>
    ): Intent? {
        return try {
            val sb = StringBuilder()
            sb.append("IF Check - Análise da Prova: ${prova.nome}\n")
            sb.append("Disciplina: ${prova.disciplina}; Turma: ${turma?.nome ?: "Geral"}; Total Provas Corrigidas: ${resultados.size}\n\n")

            // Question error rate breakdown
            sb.append("Questão,Gabarito,Acertos (%),Erros (%),Em Branco (%),Inválidas (%)\n")
            val totalQ = prova.qtdQuestoes
            val gabaritoParts = prova.gabarito.split(",").map { it.trim() }

            for (q in 0 until totalQ) {
                var acertos = 0
                var erros = 0
                var emBranco = 0
                var invalidas = 0
                val totalRes = resultados.size

                val correct = if (q < gabaritoParts.size) gabaritoParts[q] else "-"

                for (res in resultados) {
                    val answers = res.respostasDetectadas.split(",")
                    val ans = if (q < answers.size) answers[q].trim() else "BLANK"
                    when (ans) {
                        "BLANK" -> emBranco++
                        "INVALID" -> invalidas++
                        correct -> acertos++
                        else -> erros++
                    }
                }

                val acertoPct = if (totalRes > 0) (acertos.toDouble() / totalRes * 100) else 0.0
                val erroPct = if (totalRes > 0) (erros.toDouble() / totalRes * 100) else 0.0
                val brancoPct = if (totalRes > 0) (emBranco.toDouble() / totalRes * 100) else 0.0
                val invalidaPct = if (totalRes > 0) (invalidas.toDouble() / totalRes * 100) else 0.0

                sb.append("${q + 1},\"$correct\",${String.format(Locale.US, "%.1f", acertoPct)},${String.format(Locale.US, "%.1f", erroPct)},${String.format(Locale.US, "%.1f", brancoPct)},${String.format(Locale.US, "%.1f", invalidaPct)}\n")
            }

            saveAndShareTextFile(context, "analise_prova_${prova.id}.csv", "text/csv", sb.toString(), "Análise da Prova ${prova.nome} (CSV)")
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Generates a clean PDF document for an individual student result or class summary
     */
    fun exportResultPdf(
        context: Context,
        resultado: Resultado,
        aluno: Aluno,
        prova: Prova,
        turma: Turma?
    ): Intent? {
        return try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 12f
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0D5C46")
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            // Header
            canvas.drawText("IF Check — Relatório Individual de Desempenho", 40f, 50f, titlePaint)
            paint.color = Color.parseColor("#0D5C46")
            paint.strokeWidth = 2f
            canvas.drawLine(40f, 65f, 555f, 65f, paint)

            // Info box
            paint.color = Color.parseColor("#F8FAFC")
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(40f, 80f, 555f, 200f, 8f, 8f, paint)

            paint.color = Color.parseColor("#CBD5E1")
            paint.style = Paint.Style.STROKE
            canvas.drawRoundRect(40f, 80f, 555f, 200f, 8f, 8f, paint)

            canvas.drawText("DADOS DO ALUNO E DA AVALIAÇÃO", 55f, 105f, headerPaint)
            canvas.drawText("Aluno(a): ${aluno.nome}", 55f, 130f, textPaint)
            canvas.drawText("Matrícula: ${aluno.matricula}", 55f, 150f, textPaint)
            canvas.drawText("Turma: ${turma?.nome ?: "Geral"}", 55f, 170f, textPaint)

            canvas.drawText("Prova: ${prova.nome}", 320f, 130f, textPaint)
            canvas.drawText("Disciplina: ${prova.disciplina}", 320f, 150f, textPaint)
            canvas.drawText("Data: ${dateFormat.format(Date(resultado.dataCorrecao))}", 320f, 170f, textPaint)

            // Grade & Score Highlight
            val scoreBoxColor = if (resultado.nota >= 6.0) Color.parseColor("#ECFDF5") else Color.parseColor("#FEF2F2")
            paint.color = scoreBoxColor
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(40f, 220f, 555f, 300f, 8f, 8f, paint)

            val scoreTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (resultado.nota >= 6.0) Color.parseColor("#047857") else Color.parseColor("#B91C1C")
                textSize = 32f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("NOTA: ${String.format(Locale.US, "%.1f", resultado.nota)}", 55f, 265f, scoreTextPaint)
            canvas.drawText("Aproveitamento: ${String.format(Locale.US, "%.1f", resultado.aproveitamentoPercent)}%", 55f, 285f, textPaint)

            canvas.drawText("Acertos: ${resultado.acertos} / ${resultado.totalQuestoes}", 320f, 250f, textPaint)
            canvas.drawText("Erros: ${resultado.erros}  |  Em Branco: ${resultado.emBranco}  |  Inválidas: ${resultado.invalidas}", 320f, 275f, textPaint)

            // Question by Question table
            canvas.drawText("DETALHAMENTO DAS QUESTÕES", 40f, 335f, headerPaint)
            var yPos = 360f

            val gabaritoParts = prova.gabarito.split(",").map { it.trim() }
            val studentAnswers = resultado.respostasDetectadas.split(",").map { it.trim() }
            val confs = resultado.confiancas.split(",").map { it.trim() }

            for (i in 0 until resultado.totalQuestoes) {
                val correct = if (i < gabaritoParts.size) gabaritoParts[i] else "-"
                val studentAns = if (i < studentAnswers.size) studentAnswers[i] else "BLANK"
                val conf = if (i < confs.size) confs[i] else "95"

                val isCorrect = studentAns == correct
                val statusStr = when (studentAns) {
                    "BLANK" -> "Em branco"
                    "INVALID" -> "Inválida"
                    correct -> "Correta"
                    else -> "Incorreta"
                }

                paint.color = if (isCorrect) Color.parseColor("#F0FDF4") else Color.parseColor("#F8FAFC")
                paint.style = Paint.Style.FILL
                canvas.drawRect(40f, yPos - 12f, 555f, yPos + 8f, paint)

                canvas.drawText("Q${(i + 1).toString().padStart(2, '0')}: Marcada: [$studentAns]  |  Gabarito: [$correct]  |  $statusStr (Confiança: $conf%)", 50f, yPos, textPaint)
                yPos += 20f
                if (yPos > 790f) break
            }

            // Footer
            textPaint.color = Color.GRAY
            canvas.drawText("Documento gerado eletronicamente pelo IF Check em ${dateFormat.format(Date())}", 40f, 820f, textPaint)

            pdfDocument.finishPage(page)

            val cachePath = File(context.cacheDir, "reports")
            cachePath.mkdirs()
            val file = File(cachePath, "resultado_${aluno.matricula}_prova_${prova.id}.pdf")
            val outputStream = FileOutputStream(file)
            pdfDocument.writeTo(outputStream)
            outputStream.close()
            pdfDocument.close()

            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Relatório de Desempenho - ${aluno.nome}")
                putExtra(Intent.EXTRA_TEXT, "Relatório individual do aluno ${aluno.nome} na prova ${prova.nome}.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Intent.createChooser(shareIntent, "Exportar Relatório PDF")
        } catch (e: Exception) {
            null
        }
    }

    private fun saveAndShareTextFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
        title: String
    ): Intent? {
        return try {
            val cachePath = File(context.cacheDir, "reports")
            cachePath.mkdirs()
            val file = File(cachePath, fileName)
            file.writeText(content)

            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, content)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Intent.createChooser(shareIntent, title)
        } catch (e: Exception) {
            null
        }
    }
}
