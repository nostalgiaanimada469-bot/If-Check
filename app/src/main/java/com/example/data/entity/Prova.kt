package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "provas")
data class Prova(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nome: String,
    val disciplina: String,
    val descricao: String = "",
    val turmaId: Long? = null, // null means general or applicable to multiple
    val qtdQuestoes: Int, // e.g. 5, 10, 15, 20
    val tipoAlternativas: String, // "A-B", "A-C", "A-D", "A-E"
    val gabarito: String = "", // Comma-separated or JSON list of answers: e.g. "A,B,C,D,E,A,B,C,D,E"
    val pontuacaoMaxima: Double = 10.0,
    val createdAt: Long = System.currentTimeMillis()
)
