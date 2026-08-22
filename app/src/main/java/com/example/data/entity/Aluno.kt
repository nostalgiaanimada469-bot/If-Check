package com.example.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "alunos",
    foreignKeys = [
        ForeignKey(
            entity = Turma::class,
            parentColumns = ["id"],
            childColumns = ["turmaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("turmaId"), Index(value = ["matricula"], unique = false)]
)
data class Aluno(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nome: String,
    val matricula: String,
    val turmaId: Long,
    val email: String = "",
    val observacoes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
