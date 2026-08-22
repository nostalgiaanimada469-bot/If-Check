package com.example.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "resultados",
    foreignKeys = [
        ForeignKey(
            entity = Prova::class,
            parentColumns = ["id"],
            childColumns = ["provaId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Aluno::class,
            parentColumns = ["id"],
            childColumns = ["alunoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("provaId"), Index("alunoId"), Index("turmaId")]
)
data class Resultado(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val provaId: Long,
    val alunoId: Long,
    val turmaId: Long,
    val respostasDetectadas: String, // e.g. "A,B,BLANK,INVALID,E"
    val confiancas: String, // e.g. "99,97,52,90,95"
    val totalQuestoes: Int,
    val acertos: Int,
    val erros: Int,
    val emBranco: Int,
    val invalidas: Int,
    val nota: Double, // e.g. 8.0
    val aproveitamentoPercent: Double, // e.g. 80.0
    val editadoManualmente: Boolean = false,
    val dataCorrecao: Long = System.currentTimeMillis()
)
