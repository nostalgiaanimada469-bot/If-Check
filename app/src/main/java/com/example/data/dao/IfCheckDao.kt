package com.example.data.dao

import androidx.room.*
import com.example.data.entity.Aluno
import com.example.data.entity.Prova
import com.example.data.entity.Resultado
import com.example.data.entity.Turma
import kotlinx.coroutines.flow.Flow

@Dao
interface IfCheckDao {

    // --- TURMAS ---
    @Query("SELECT * FROM turmas ORDER BY nome ASC")
    fun getAllTurmas(): Flow<List<Turma>>

    @Query("SELECT * FROM turmas WHERE id = :id")
    suspend fun getTurmaById(id: Long): Turma?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTurma(turma: Turma): Long

    @Update
    suspend fun updateTurma(turma: Turma)

    @Delete
    suspend fun deleteTurma(turma: Turma)

    @Query("SELECT COUNT(*) FROM turmas")
    fun getTurmasCount(): Flow<Int>

    // --- ALUNOS ---
    @Query("SELECT * FROM alunos ORDER BY nome ASC")
    fun getAllAlunos(): Flow<List<Aluno>>

    @Query("SELECT * FROM alunos WHERE turmaId = :turmaId ORDER BY nome ASC")
    fun getAlunosByTurma(turmaId: Long): Flow<List<Aluno>>

    @Query("SELECT * FROM alunos WHERE id = :id")
    suspend fun getAlunoById(id: Long): Aluno?

    @Query("SELECT * FROM alunos WHERE matricula = :matricula LIMIT 1")
    suspend fun getAlunoByMatricula(matricula: String): Aluno?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAluno(aluno: Aluno): Long

    @Update
    suspend fun updateAluno(aluno: Aluno)

    @Delete
    suspend fun deleteAluno(aluno: Aluno)

    @Query("SELECT COUNT(*) FROM alunos")
    fun getAlunosCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM alunos WHERE turmaId = :turmaId")
    suspend fun countAlunosInTurma(turmaId: Long): Int

    // --- PROVAS ---
    @Query("SELECT * FROM provas ORDER BY createdAt DESC")
    fun getAllProvas(): Flow<List<Prova>>

    @Query("SELECT * FROM provas WHERE turmaId = :turmaId OR turmaId IS NULL ORDER BY createdAt DESC")
    fun getProvasByTurma(turmaId: Long): Flow<List<Prova>>

    @Query("SELECT * FROM provas WHERE id = :id")
    suspend fun getProvaById(id: Long): Prova?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProva(prova: Prova): Long

    @Update
    suspend fun updateProva(prova: Prova)

    @Delete
    suspend fun deleteProva(prova: Prova)

    @Query("SELECT COUNT(*) FROM provas")
    fun getProvasCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM provas WHERE turmaId = :turmaId")
    suspend fun countProvasInTurma(turmaId: Long): Int

    // --- RESULTADOS ---
    @Query("SELECT * FROM resultados ORDER BY dataCorrecao DESC")
    fun getAllResultados(): Flow<List<Resultado>>

    @Query("SELECT * FROM resultados WHERE provaId = :provaId ORDER BY dataCorrecao DESC")
    fun getResultadosByProva(provaId: Long): Flow<List<Resultado>>

    @Query("SELECT * FROM resultados WHERE alunoId = :alunoId ORDER BY dataCorrecao DESC")
    fun getResultadosByAluno(alunoId: Long): Flow<List<Resultado>>

    @Query("SELECT * FROM resultados WHERE turmaId = :turmaId ORDER BY dataCorrecao DESC")
    fun getResultadosByTurma(turmaId: Long): Flow<List<Resultado>>

    @Query("SELECT * FROM resultados WHERE id = :id")
    suspend fun getResultadoById(id: Long): Resultado?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResultado(resultado: Resultado): Long

    @Update
    suspend fun updateResultado(resultado: Resultado)

    @Delete
    suspend fun deleteResultado(resultado: Resultado)

    @Query("SELECT COUNT(*) FROM resultados")
    fun getResultadosCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM resultados WHERE provaId = :provaId")
    suspend fun countResultadosInProva(provaId: Long): Int

    @Query("SELECT COUNT(*) FROM resultados WHERE turmaId = :turmaId")
    suspend fun countResultadosInTurma(turmaId: Long): Int

    @Query("SELECT COUNT(*) FROM resultados WHERE alunoId = :alunoId")
    suspend fun countResultadosInAluno(alunoId: Long): Int
}
