package com.example.sheet

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.entity.Aluno
import com.example.data.entity.Prova
import com.example.data.entity.Turma
import com.example.omr.OmrScannerEngine
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object AnswerSheetGenerator {

    /**
     * Generates a high-quality Bitmap representing the physical OMR Answer Sheet.
     */
    fun generateSheetBitmap(
        prova: Prova,
        turma: Turma? = null,
        aluno: Aluno? = null,
        width: Int = 1200,
        height: Int = 1700
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background: Pure clean white
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        // 1. Draw 4 Corner Alignment Markers (Crucial for OMR)
        val markerSize = 60f
        paint.color = Color.BLACK
        paint.style = Paint.Style.FILL

        // Top-Left
        canvas.drawRect(50f, 50f, 50f + markerSize, 50f + markerSize, paint)
        // Top-Right
        canvas.drawRect(width - 50f - markerSize, 50f, width - 50f, 50f + markerSize, paint)
        // Bottom-Left
        canvas.drawRect(50f, height - 50f - markerSize, 50f + markerSize, height - 50f, paint)
        // Bottom-Right
        canvas.drawRect(width - 50f - markerSize, height - 50f - markerSize, width - 50f, height - 50f, paint)

        // 2. Header Area
        boldPaint.textSize = 34f
        boldPaint.color = Color.parseColor("#0D5C46") // IF Emerald
        canvas.drawText("IF CHECK — FOLHA DE RESPOSTAS OMR", 140f, 90f, boldPaint)

        paint.color = Color.parseColor("#0D5C46")
        paint.strokeWidth = 3f
        canvas.drawLine(140f, 105f, width - 140f, 105f, paint)

        // Metadata box
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.DKGRAY
            strokeWidth = 2f
        }
        canvas.drawRoundRect(140f, 120f, width - 140f, 320f, 12f, 12f, metaPaint)

        textPaint.textSize = 24f
        textPaint.color = Color.BLACK
        boldPaint.textSize = 24f
        boldPaint.color = Color.BLACK

        canvas.drawText("PROVA: ${prova.nome.uppercase()}", 160f, 160f, boldPaint)
        canvas.drawText("DISCIPLINA: ${prova.disciplina}", 160f, 195f, textPaint)
        canvas.drawText("TURMA: ${turma?.nome ?: "Geral"}", 160f, 230f, textPaint)

        val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(prova.createdAt))
        canvas.drawText("DATA: $dateStr", width - 420f, 160f, textPaint)
        canvas.drawText("QUESTÕES: ${prova.qtdQuestoes}", width - 420f, 195f, textPaint)
        canvas.drawText("CÓDIGO: #IF-${prova.id.toString().padStart(4, '0')}", width - 420f, 230f, boldPaint)

        // Student Info Fill-in Box
        val studentName = aluno?.nome ?: "_________________________________________________________"
        val studentMat = aluno?.matricula ?: "____________________"
        canvas.drawText("ALUNO(A): $studentName", 160f, 275f, boldPaint)
        canvas.drawText("MATRÍCULA: $studentMat", 160f, 305f, textPaint)

        // Instructions banner
        paint.color = Color.parseColor("#F1F5F9")
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(140f, 335f, width - 140f, 395f, 8f, 8f, paint)

        textPaint.textSize = 19f
        textPaint.color = Color.parseColor("#334155")
        canvas.drawText(
            "INSTRUÇÕES: Preencha totalmente a bolha com caneta preta ou azul:  Exemplo: ●  (Evite ✖ ou ✔)",
            160f,
            372f,
            textPaint
        )

        // 3. OMR Bubble Grid Area
        val alternatives = OmrScannerEngine.getAlternativesList(prova.tipoAlternativas)
        val totalQ = prova.qtdQuestoes

        // Determine number of columns (1 or 2 columns based on question count)
        val numCols = if (totalQ > 15) 2 else 1
        val questionsPerCol = (totalQ + numCols - 1) / numCols

        val startY = 430f
        val bubbleRadius = 18f
        val optionSpacing = 68f
        val rowHeight = 46f

        val colWidth = (width - 280f) / numCols

        for (q in 0 until totalQ) {
            val col = q / questionsPerCol
            val rowInCol = q % questionsPerCol

            val colStartX = 150f + col * colWidth
            val qY = startY + rowInCol * rowHeight

            // Draw Question Number (e.g. "01", "02")
            boldPaint.textSize = 22f
            boldPaint.color = Color.parseColor("#0F172A")
            val qNumStr = (q + 1).toString().padStart(2, '0')
            canvas.drawText("$qNumStr.", colStartX, qY + 7f, boldPaint)

            // Draw Alternatives Bubbles
            val bubbleStartX = colStartX + 60f

            for (a in alternatives.indices) {
                val bX = bubbleStartX + a * optionSpacing
                val bY = qY

                // Outer Circle
                val bubbleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                    color = Color.parseColor("#334155")
                }
                canvas.drawCircle(bX, bY, bubbleRadius, bubbleStroke)

                // Letter inside bubble
                val letterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#1E293B")
                    textSize = 19f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(alternatives[a], bX, bY + 7f, letterPaint)
            }
        }

        // 4. Footer & Barcode/Scan Alignment Trackers
        val footerY = height - 120f
        paint.color = Color.LTGRAY
        paint.strokeWidth = 1.5f
        canvas.drawLine(140f, footerY, width - 140f, footerY, paint)

        textPaint.textSize = 18f
        textPaint.color = Color.GRAY
        canvas.drawText("IF Check — Sistema de Avaliação e Correção Óptica OMR", 140f, footerY + 35f, textPaint)
        canvas.drawText("Folha oficial para leitura digital", width - 420f, footerY + 35f, textPaint)

        // Draw bottom timing track (series of small black squares between corner markers)
        paint.color = Color.BLACK
        paint.style = Paint.Style.FILL
        for (x in 160 until (width - 160) step 40) {
            canvas.drawRect(x.toFloat(), height - 80f, x + 15f, height - 65f, paint)
        }

        return bitmap
    }

    /**
     * Saves generated bitmap to cache file and creates a share intent.
     */
    fun shareSheetImage(
        context: Context,
        prova: Prova,
        turma: Turma? = null,
        aluno: Aluno? = null
    ): Intent? {
        return try {
            val bitmap = generateSheetBitmap(prova, turma, aluno)
            val cachePath = File(context.cacheDir, "sheets")
            cachePath.mkdirs()
            val file = File(cachePath, "folha_resposta_prova_${prova.id}.png")
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()

            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Folha de Respostas - ${prova.nome}")
                putExtra(Intent.EXTRA_TEXT, "Folha de respostas OMR gerada pelo IF Check para a prova ${prova.nome}.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Intent.createChooser(shareIntent, "Compartilhar Folha de Respostas")
        } catch (e: Exception) {
            null
        }
    }
}
