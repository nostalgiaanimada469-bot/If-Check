package com.example.data.repository

import com.example.data.dao.IfCheckDao
import com.example.data.entity.Aluno
import com.example.data.entity.Prova
import com.example.data.entity.Resultado
import com.example.data.entity.Turma
import kotlinx.coroutines.flow.Flow

class IfCheckRepository(private val dao: IfCheckDao) {

    // Turmas
    val allTurmas: Flow<List<Turma>> = dao.getAllTurmas()
    val turmasCount: Flow<Int> = dao.getTurmasCount()

    suspend fun getTurmaById(id: Long): Turma? = dao.getTurmaById(id)
    suspend fun insertTurma(turma: Turma): Long = dao.insertTurma(turma)
    suspend fun updateTurma(turma: Turma) = dao.updateTurma(turma)
    suspend fun deleteTurma(turma: Turma) = dao.deleteTurma(turma)
    suspend fun countAlunosInTurma(turmaId: Long): Int = dao.countAlunosInTurma(turmaId)
    suspend fun countProvasInTurma(turmaId: Long): Int = dao.countProvasInTurma(turmaId)
    suspend fun countResultadosInTurma(turmaId: Long): Int = dao.countResultadosInTurma(turmaId)

    // Alunos
    val allAlunos: Flow<List<Aluno>> = dao.getAllAlunos()
    val alunosCount: Flow<Int> = dao.getAlunosCount()

    fun getAlunosByTurma(turmaId: Long): Flow<List<Aluno>> = dao.getAlunosByTurma(turmaId)
    suspend fun getAlunoById(id: Long): Aluno? = dao.getAlunoById(id)
    suspend fun getAlunoByMatricula(matricula: String): Aluno? = dao.getAlunoByMatricula(matricula)
    suspend fun insertAluno(aluno: Aluno): Long = dao.insertAluno(aluno)
    suspend fun updateAluno(aluno: Aluno) = dao.updateAluno(aluno)
    suspend fun deleteAluno(aluno: Aluno) = dao.deleteAluno(aluno)
    suspend fun countResultadosInAluno(alunoId: Long): Int = dao.countResultadosInAluno(alunoId)

    // Provas
    val allProvas: Flow<List<Prova>> = dao.getAllProvas()
    val provasCount: Flow<Int> = dao.getProvasCount()

    fun getProvasByTurma(turmaId: Long): Flow<List<Prova>> = dao.getProvasByTurma(turmaId)
    suspend fun getProvaById(id: Long): Prova? = dao.getProvaById(id)
    suspend fun insertProva(prova: Prova): Long = dao.insertProva(prova)
    suspend fun updateProva(prova: Prova) = dao.updateProva(prova)
    suspend fun deleteProva(prova: Prova) = dao.deleteProva(prova)
    suspend fun countResultadosInProva(provaId: Long): Int = dao.countResultadosInProva(provaId)

    // Resultados
    val allResultados: Flow<List<Resultado>> = dao.getAllResultados()
    val resultadosCount: Flow<Int> = dao.getResultadosCount()

    fun getResultadosByProva(provaId: Long): Flow<List<Resultado>> = dao.getResultadosByProva(provaId)
    fun getResultadosByAluno(alunoId: Long): Flow<List<Resultado>> = dao.getResultadosByAluno(alunoId)
    fun getResultadosByTurma(turmaId: Long): Flow<List<Resultado>> = dao.getResultadosByTurma(turmaId)
    suspend fun getResultadoById(id: Long): Resultado? = dao.getResultadoById(id)
    suspend fun insertResultado(resultado: Resultado): Long = dao.insertResultado(resultado)
    suspend fun updateResultado(resultado: Resultado) = dao.updateResultado(resultado)
    suspend fun deleteResultado(resultado: Resultado) = dao.deleteResultado(resultado)
}
