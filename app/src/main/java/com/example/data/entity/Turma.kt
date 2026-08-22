package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "turmas")
data class Turma(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nome: String,
    val serie: String,
    val turno: String, // "Manhã", "Tarde", "Noite", "Integral"
    val descricao: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
