package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.entity.Aluno
import com.example.data.entity.Prova
import com.example.data.entity.Resultado
import com.example.data.entity.Turma
import com.example.data.repository.IfCheckRepository
import com.example.omr.CameraGuideStatus
import com.example.omr.OmrScanOutput
import com.example.omr.OmrScannerEngine
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

enum class AppScreen {
    HOME,
    TURMAS,
    ALUNOS,
    PROVAS,
    SCANNER,
    RESULTADOS,
    GERENCIAR,
    TURMA_DETAIL,
    ALUNO_HISTORY,
    PROVA_DETAIL,
    RESULTADO_DETAIL,
    SHEET_VIEWER
}

data class TurmaImpact(
    val alunosCount: Int,
    val provasCount: Int,
    val resultadosCount: Int
)

data class ClassStats(
    val totalAlunos: Int,
    val totalResultados: Int,
    val mediaTurma: Double,
    val maiorNota: Double,
    val menorNota: Double,
    val aproveitamentoMedio: Double
)

data class QuestionStats(
    val numero: Int,
    val respostaGabarito: String,
    val acertosPct: Double,
    val errosPct: Double,
    val brancoPct: Double,
    val invalidaPct: Double,
    val totalRespostas: Int
)

class IfCheckViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: IfCheckRepository

    init {
        val db = AppDatabase.getDatabase(application)
        repository = IfCheckRepository(db.ifCheckDao())
    }

    // --- State Streams ---
    val turmas: StateFlow<List<Turma>> = repository.allTurmas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alunos: StateFlow<List<Aluno>> = repository.allAlunos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val provas: StateFlow<List<Prova>> = repository.allProvas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val resultados: StateFlow<List<Resultado>> = repository.allResultados
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active Navigation & Selection ---
    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _selectedTurma = MutableStateFlow<Turma?>(null)
    val selectedTurma: StateFlow<Turma?> = _selectedTurma.asStateFlow()

    private val _selectedAluno = MutableStateFlow<Aluno?>(null)
    val selectedAluno: StateFlow<Aluno?> = _selectedAluno.asStateFlow()

    private val _selectedProva = MutableStateFlow<Prova?>(null)
    val selectedProva: StateFlow<Prova?> = _selectedProva.asStateFlow()

    private val _selectedResultado = MutableStateFlow<Resultado?>(null)
    val selectedResultado: StateFlow<Resultado?> = _selectedResultado.asStateFlow()

    // --- Scanner State ---
    private val _scannerCameraGuide = MutableStateFlow(CameraGuideStatus.FORA_DO_ENQUADRAMENTO)
    val scannerCameraGuide: StateFlow<CameraGuideStatus> = _scannerCameraGuide.asStateFlow()

    private val _scanOutput = MutableStateFlow<OmrScanOutput?>(null)
    val scanOutput: StateFlow<OmrScanOutput?> = _scanOutput.asStateFlow()

    private val _scanSelectedAluno = MutableStateFlow<Aluno?>(null)
    val scanSelectedAluno: StateFlow<Aluno?> = _scanSelectedAluno.asStateFlow()

    private val _scanSelectedProva = MutableStateFlow<Prova?>(null)
    val scanSelectedProva: StateFlow<Prova?> = _scanSelectedProva.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    // --- Feedback Toast / Snackbar ---
    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    fun clearUserMessage() {
        _userMessage.value = null
    }

    fun showMessage(msg: String) {
        _userMessage.value = msg
    }

    // --- Navigation Handlers ---
    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun openTurmaDetail(turma: Turma) {
        _selectedTurma.value = turma
        _currentScreen.value = AppScreen.TURMA_DETAIL
    }

    fun openAlunoHistory(aluno: Aluno) {
        _selectedAluno.value = aluno
        _currentScreen.value = AppScreen.ALUNO_HISTORY
    }

    fun openProvaDetail(prova: Prova) {
        _selectedProva.value = prova
        _currentScreen.value = AppScreen.PROVA_DETAIL
    }

    fun openSheetViewer(prova: Prova) {
        _selectedProva.value = prova
        _currentScreen.value = AppScreen.SHEET_VIEWER
    }

    fun openResultadoDetail(resultado: Resultado) {
        _selectedResultado.value = resultado
        _currentScreen.value = AppScreen.RESULTADO_DETAIL
    }

    // --- Turmas Operations ---
    fun createTurma(nome: String, serie: String, turno: String, descricao: String = "") {
        viewModelScope.launch {
            val nova = Turma(
                nome = nome.trim(),
                serie = serie.trim(),
                turno = turno,
                descricao = descricao.trim()
            )
            repository.insertTurma(nova)
            showMessage("Turma '${nova.nome}' criada com sucesso!")
        }
    }

    fun updateTurma(turma: Turma) {
        viewModelScope.launch {
            repository.updateTurma(turma)
            if (_selectedTurma.value?.id == turma.id) {
                _selectedTurma.value = turma
            }
            showMessage("Turma '${turma.nome}' atualizada com sucesso!")
        }
    }

    fun deleteTurma(turma: Turma) {
        viewModelScope.launch {
            repository.deleteTurma(turma)
            if (_selectedTurma.value?.id == turma.id) {
                _selectedTurma.value = null
                _currentScreen.value = AppScreen.TURMAS
            }
            showMessage("Turma '${turma.nome}' excluída.")
        }
    }

    suspend fun getTurmaImpact(turmaId: Long): TurmaImpact {
        val a = repository.countAlunosInTurma(turmaId)
        val p = repository.countProvasInTurma(turmaId)
        val r = repository.countResultadosInTurma(turmaId)
        return TurmaImpact(a, p, r)
    }

    // --- Alunos Operations ---
    fun createAluno(
        nome: String,
        matricula: String,
        turmaId: Long,
        email: String = "",
        observacoes: String = ""
    ) {
        viewModelScope.launch {
            val novo = Aluno(
                nome = nome.trim(),
                matricula = matricula.trim(),
                turmaId = turmaId,
                email = email.trim(),
                observacoes = observacoes.trim()
            )
            repository.insertAluno(novo)
            showMessage("Aluno(a) '${novo.nome}' cadastrado(a) com sucesso!")
        }
    }

    fun updateAluno(aluno: Aluno) {
        viewModelScope.launch {
            repository.updateAluno(aluno)
            if (_selectedAluno.value?.id == aluno.id) {
                _selectedAluno.value = aluno
            }
            showMessage("Dados de '${aluno.nome}' atualizados!")
        }
    }

    fun moveAlunoTurma(aluno: Aluno, novaTurmaId: Long) {
        viewModelScope.launch {
            val updated = aluno.copy(turmaId = novaTurmaId)
            repository.updateAluno(updated)
            if (_selectedAluno.value?.id == aluno.id) {
                _selectedAluno.value = updated
            }
            showMessage("Aluno '${aluno.nome}' movido para a nova turma.")
        }
    }

    fun deleteAluno(aluno: Aluno) {
        viewModelScope.launch {
            repository.deleteAluno(aluno)
            if (_selectedAluno.value?.id == aluno.id) {
                _selectedAluno.value = null
                _currentScreen.value = AppScreen.ALUNOS
            }
            showMessage("Aluno '${aluno.nome}' excluído.")
        }
    }

    suspend fun getAlunoImpact(alunoId: Long): Int {
        return repository.countResultadosInAluno(alunoId)
    }

    fun generateAutomaticMatricula(): String {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val rand = (1000..9999).random()
        return "$year$rand"
    }

    // --- Provas Operations ---
    fun createProva(
        nome: String,
        disciplina: String,
        descricao: String,
        turmaId: Long?,
        qtdQuestoes: Int,
        tipoAlternativas: String,
        gabarito: String = ""
    ) {
        viewModelScope.launch {
            val defaultGabarito = if (gabarito.isNotBlank()) {
                gabarito
            } else {
                List(qtdQuestoes) { "A" }.joinToString(",")
            }
            val nova = Prova(
                nome = nome.trim(),
                disciplina = disciplina.trim(),
                descricao = descricao.trim(),
                turmaId = turmaId,
                qtdQuestoes = qtdQuestoes,
                tipoAlternativas = tipoAlternativas,
                gabarito = defaultGabarito
            )
            val id = repository.insertProva(nova)
            showMessage("Prova '${nova.nome}' criada com sucesso!")
        }
    }

    fun updateProva(prova: Prova) {
        viewModelScope.launch {
            repository.updateProva(prova)
            if (_selectedProva.value?.id == prova.id) {
                _selectedProva.value = prova
            }
            showMessage("Prova '${prova.nome}' atualizada!")
        }
    }

    fun duplicateProva(prova: Prova) {
        viewModelScope.launch {
            val copia = prova.copy(
                id = 0,
                nome = "${prova.nome} (Cópia)",
                createdAt = System.currentTimeMillis()
            )
            repository.insertProva(copia)
            showMessage("Prova duplicada como '${copia.nome}'!")
        }
    }

    fun updateGabarito(provaId: Long, newGabarito: String) {
        viewModelScope.launch {
            val p = repository.getProvaById(provaId) ?: return@launch
            val updated = p.copy(gabarito = newGabarito)
            repository.updateProva(updated)
            if (_selectedProva.value?.id == provaId) {
                _selectedProva.value = updated
            }
            showMessage("Gabarito da prova '${p.nome}' salvo com sucesso!")
        }
    }

    fun deleteProva(prova: Prova) {
        viewModelScope.launch {
            repository.deleteProva(prova)
            if (_selectedProva.value?.id == prova.id) {
                _selectedProva.value = null
                _currentScreen.value = AppScreen.PROVAS
            }
            showMessage("Prova '${prova.nome}' excluída.")
        }
    }

    suspend fun getProvaImpact(provaId: Long): Int {
        return repository.countResultadosInProva(provaId)
    }

    // --- Scanner & OMR Logic ---
    fun setScannerGuideStatus(status: CameraGuideStatus) {
        _scannerCameraGuide.value = status
    }

    fun setScanSelectedProva(prova: Prova?) {
        _scanSelectedProva.value = prova
    }

    fun setScanSelectedAluno(aluno: Aluno?) {
        _scanSelectedAluno.value = aluno
    }

    fun setScanOutput(output: OmrScanOutput?) {
        _scanOutput.value = output
    }

    fun clearScanData() {
        _scanOutput.value = null
        _scanSelectedAluno.value = null
        _scannerCameraGuide.value = CameraGuideStatus.FORA_DO_ENQUADRAMENTO
    }

    fun processBitmapScan(bitmap: Bitmap, prova: Prova, aluno: Aluno? = null) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            _scanSelectedProva.value = prova
            _scanSelectedAluno.value = aluno

            try {
                val output = OmrScannerEngine.processBitmap(bitmap, prova)
                _scanOutput.value = output
                _scannerCameraGuide.value = CameraGuideStatus.PRONTA
            } catch (e: Exception) {
                showMessage("Erro ao processar folha: ${e.message}")
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun processSimulatedScan(prova: Prova, aluno: Aluno? = null) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            _scanSelectedProva.value = prova
            _scanSelectedAluno.value = aluno

            val output = OmrScannerEngine.generateSimulatedScan(prova)
            _scanOutput.value = output
            _scannerCameraGuide.value = CameraGuideStatus.PRONTA
            _isAnalyzing.value = false
        }
    }

    fun saveCurrentScanResult() {
        val output = _scanOutput.value ?: return
        val prova = _scanSelectedProva.value ?: return
        val aluno = _scanSelectedAluno.value ?: return

        viewModelScope.launch {
            val respostasStr = output.questoes.joinToString(",") { it.respostaAluno }
            val confiancasStr = output.questoes.joinToString(",") { it.confianca.toString() }

            val resultado = Resultado(
                provaId = prova.id,
                alunoId = aluno.id,
                turmaId = aluno.turmaId,
                respostasDetectadas = respostasStr,
                confiancas = confiancasStr,
                totalQuestoes = output.totalQuestoes,
                acertos = output.acertos,
                erros = output.erros,
                emBranco = output.emBranco,
                invalidas = output.invalidas,
                nota = output.nota,
                aproveitamentoPercent = output.aproveitamento,
                editadoManualmente = false,
                dataCorrecao = System.currentTimeMillis()
            )

            val id = repository.insertResultado(resultado)
            val saved = resultado.copy(id = id)
            _selectedResultado.value = saved
            clearScanData()
            _currentScreen.value = AppScreen.RESULTADO_DETAIL
            showMessage("Resultado da prova salvo com sucesso! Nota: ${saved.nota}")
        }
    }

    // --- Results & Manual Correction ---
    fun updateResultadoManual(
        resultado: Resultado,
        prova: Prova,
        newAnswers: List<String>,
        confidences: List<Int>
    ) {
        viewModelScope.launch {
            val reevaluated = OmrScannerEngine.evaluateAnswers(prova, newAnswers, confidences)
            val respostasStr = reevaluated.questoes.joinToString(",") { it.respostaAluno }
            val confiancasStr = reevaluated.questoes.joinToString(",") { it.confianca.toString() }

            val updated = resultado.copy(
                respostasDetectadas = respostasStr,
                confiancas = confiancasStr,
                acertos = reevaluated.acertos,
                erros = reevaluated.erros,
                emBranco = reevaluated.emBranco,
                invalidas = reevaluated.invalidas,
                nota = reevaluated.nota,
                aproveitamentoPercent = reevaluated.aproveitamento,
                editadoManualmente = true
            )

            repository.updateResultado(updated)
            _selectedResultado.value = updated
            showMessage("Correção atualizada! Nova nota: ${updated.nota}")
        }
    }

    fun deleteResultado(resultado: Resultado) {
        viewModelScope.launch {
            repository.deleteResultado(resultado)
            if (_selectedResultado.value?.id == resultado.id) {
                _selectedResultado.value = null
                _currentScreen.value = AppScreen.RESULTADOS
            }
            showMessage("Resultado excluído.")
        }
    }

    // --- Analytics Computations ---
    fun computeClassStats(turmaId: Long, allAlunos: List<Aluno>, allResultados: List<Resultado>): ClassStats {
        val classAlunos = allAlunos.filter { it.turmaId == turmaId }
        val classResults = allResultados.filter { it.turmaId == turmaId }

        if (classResults.isEmpty()) {
            return ClassStats(
                totalAlunos = classAlunos.size,
                totalResultados = 0,
                mediaTurma = 0.0,
                maiorNota = 0.0,
                menorNota = 0.0,
                aproveitamentoMedio = 0.0
            )
        }

        val grades = classResults.map { it.nota }
        val media = (grades.average() * 10).toInt() / 10.0
        val maior = grades.maxOrNull() ?: 0.0
        val menor = grades.minOrNull() ?: 0.0
        val aproveitamento = (classResults.map { it.aproveitamentoPercent }.average() * 10).toInt() / 10.0

        return ClassStats(
            totalAlunos = classAlunos.size,
            totalResultados = classResults.size,
            mediaTurma = media,
            maiorNota = maior,
            menorNota = menor,
            aproveitamentoMedio = aproveitamento
        )
    }

    fun computeExamQuestionAnalysis(prova: Prova, allResultados: List<Resultado>): List<QuestionStats> {
        val examResults = allResultados.filter { it.provaId == prova.id }
        val totalQ = prova.qtdQuestoes
        val gabaritoParts = prova.gabarito.split(",").map { it.trim() }

        val list = mutableListOf<QuestionStats>()

        for (q in 0 until totalQ) {
            val correct = if (q < gabaritoParts.size) gabaritoParts[q] else "-"
            var acertos = 0
            var erros = 0
            var emBranco = 0
            var invalidas = 0
            val total = examResults.size

            for (res in examResults) {
                val ansList = res.respostasDetectadas.split(",").map { it.trim() }
                val studentAns = if (q < ansList.size) ansList[q] else "BLANK"
                when (studentAns) {
                    "BLANK" -> emBranco++
                    "INVALID" -> invalidas++
                    correct -> acertos++
                    else -> erros++
                }
            }

            val acertosPct = if (total > 0) ((acertos.toDouble() / total) * 1000).toInt() / 10.0 else 0.0
            val errosPct = if (total > 0) ((erros.toDouble() / total) * 1000).toInt() / 10.0 else 0.0
            val brancoPct = if (total > 0) ((emBranco.toDouble() / total) * 1000).toInt() / 10.0 else 0.0
            val invalidasPct = if (total > 0) ((invalidas.toDouble() / total) * 1000).toInt() / 10.0 else 0.0

            list.add(
                QuestionStats(
                    numero = q + 1,
                    respostaGabarito = correct,
                    acertosPct = acertosPct,
                    errosPct = errosPct,
                    brancoPct = brancoPct,
                    invalidaPct = invalidasPct,
                    totalRespostas = total
                )
            )
        }

        return list
    }
}
