package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.entity.Aluno
import com.example.data.entity.Prova
import com.example.data.entity.Turma
import com.example.ui.components.IfBottomNavigation
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.IfCheckViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                IfCheckApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IfCheckApp(
    viewModel: IfCheckViewModel = viewModel()
) {
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Observe reactive state flows from database
    val turmas by viewModel.turmas.collectAsStateWithLifecycle()
    val alunos by viewModel.alunos.collectAsStateWithLifecycle()
    val provas by viewModel.provas.collectAsStateWithLifecycle()
    val resultados by viewModel.resultados.collectAsStateWithLifecycle()

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val selectedTurma by viewModel.selectedTurma.collectAsStateWithLifecycle()
    val selectedAluno by viewModel.selectedAluno.collectAsStateWithLifecycle()
    val selectedProva by viewModel.selectedProva.collectAsStateWithLifecycle()
    val selectedResultado by viewModel.selectedResultado.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()

    // Dialog control states
    var showCreateTurmaDialog by remember { mutableStateOf(false) }
    var turmaToEdit by remember { mutableStateOf<Turma?>(null) }

    var showCreateAlunoDialog by remember { mutableStateOf(false) }
    var alunoToEdit by remember { mutableStateOf<Aluno?>(null) }
    var preselectedTurmaForAluno by remember { mutableStateOf<Long?>(null) }

    var showCreateProvaDialog by remember { mutableStateOf(false) }
    var provaToEdit by remember { mutableStateOf<Prova?>(null) }
    var preselectedTurmaForProva by remember { mutableStateOf<Long?>(null) }

    // Show feedback messages
    LaunchedEffect(userMessage) {
        userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    // Handle system back navigation
    BackHandler(enabled = currentScreen != AppScreen.HOME) {
        when (currentScreen) {
            AppScreen.TURMA_DETAIL -> viewModel.navigateTo(AppScreen.TURMAS)
            AppScreen.ALUNO_HISTORY -> viewModel.navigateTo(AppScreen.ALUNOS)
            AppScreen.PROVA_DETAIL, AppScreen.SHEET_VIEWER -> viewModel.navigateTo(AppScreen.PROVAS)
            AppScreen.RESULTADO_DETAIL -> viewModel.navigateTo(AppScreen.RESULTADOS)
            AppScreen.SCANNER -> {
                viewModel.clearScanData()
                viewModel.navigateTo(AppScreen.HOME)
            }
            else -> viewModel.navigateTo(AppScreen.HOME)
        }
    }

    val isTopLevelScreen = currentScreen in listOf(
        AppScreen.HOME,
        AppScreen.TURMAS,
        AppScreen.ALUNOS,
        AppScreen.PROVAS,
        AppScreen.GERENCIAR
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (isTopLevelScreen) {
                IfBottomNavigation(
                    currentScreen = currentScreen,
                    onNavigate = { screen -> viewModel.navigateTo(screen) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isTopLevelScreen) PaddingValues(bottom = innerPadding.calculateBottomPadding()) else PaddingValues())
        ) {
            Crossfade(targetState = currentScreen, label = "screen_transition") { screen ->
                when (screen) {
                    AppScreen.HOME -> HomeScreen(
                        viewModel = viewModel,
                        turmas = turmas,
                        alunos = alunos,
                        provas = provas,
                        resultados = resultados,
                        onOpenCreateTurma = {
                            turmaToEdit = null
                            showCreateTurmaDialog = true
                        },
                        onOpenCreateAluno = {
                            alunoToEdit = null
                            preselectedTurmaForAluno = null
                            showCreateAlunoDialog = true
                        },
                        onOpenCreateProva = {
                            provaToEdit = null
                            preselectedTurmaForProva = null
                            showCreateProvaDialog = true
                        }
                    )

                    AppScreen.TURMAS -> TurmasScreen(
                        viewModel = viewModel,
                        turmas = turmas,
                        alunos = alunos,
                        provas = provas,
                        resultados = resultados,
                        onOpenCreateTurma = {
                            turmaToEdit = null
                            showCreateTurmaDialog = true
                        },
                        onEditTurma = { t ->
                            turmaToEdit = t
                            showCreateTurmaDialog = true
                        }
                    )

                    AppScreen.ALUNOS -> AlunosScreen(
                        viewModel = viewModel,
                        alunos = alunos,
                        turmas = turmas,
                        resultados = resultados,
                        onOpenAddAluno = {
                            alunoToEdit = null
                            preselectedTurmaForAluno = null
                            showCreateAlunoDialog = true
                        },
                        onEditAluno = { a ->
                            alunoToEdit = a
                            showCreateAlunoDialog = true
                        }
                    )

                    AppScreen.PROVAS -> ProvasScreen(
                        viewModel = viewModel,
                        provas = provas,
                        turmas = turmas,
                        resultados = resultados,
                        onOpenCreateProva = {
                            provaToEdit = null
                            preselectedTurmaForProva = null
                            showCreateProvaDialog = true
                        },
                        onEditProva = { p ->
                            provaToEdit = p
                            showCreateProvaDialog = true
                        }
                    )

                    AppScreen.SCANNER -> ScannerScreen(
                        viewModel = viewModel,
                        provas = provas,
                        alunos = alunos,
                        turmas = turmas,
                        onOpenAddAluno = {
                            alunoToEdit = null
                            showCreateAlunoDialog = true
                        },
                        onBack = { viewModel.navigateTo(AppScreen.HOME) }
                    )

                    AppScreen.RESULTADOS -> ResultadosScreen(
                        viewModel = viewModel,
                        resultados = resultados,
                        alunos = alunos,
                        provas = provas,
                        turmas = turmas
                    )

                    AppScreen.GERENCIAR -> GerenciarScreen(
                        viewModel = viewModel,
                        turmas = turmas,
                        alunos = alunos,
                        provas = provas,
                        resultados = resultados,
                        onOpenCreateTurma = {
                            turmaToEdit = null
                            showCreateTurmaDialog = true
                        },
                        onOpenAddAluno = {
                            alunoToEdit = null
                            preselectedTurmaForAluno = null
                            showCreateAlunoDialog = true
                        },
                        onOpenCreateProva = {
                            provaToEdit = null
                            preselectedTurmaForProva = null
                            showCreateProvaDialog = true
                        }
                    )

                    AppScreen.TURMA_DETAIL -> {
                        selectedTurma?.let { t ->
                            TurmaDetailScreen(
                                viewModel = viewModel,
                                turma = t,
                                alunos = alunos,
                                provas = provas,
                                resultados = resultados,
                                onBack = { viewModel.navigateTo(AppScreen.TURMAS) },
                                onOpenAddAluno = { tr ->
                                    alunoToEdit = null
                                    preselectedTurmaForAluno = tr.id
                                    showCreateAlunoDialog = true
                                },
                                onOpenCreateProva = { tr ->
                                    provaToEdit = null
                                    preselectedTurmaForProva = tr.id
                                    showCreateProvaDialog = true
                                }
                            )
                        } ?: run {
                            viewModel.navigateTo(AppScreen.TURMAS)
                        }
                    }

                    AppScreen.ALUNO_HISTORY -> {
                        selectedAluno?.let { a ->
                            val t = turmas.find { it.id == a.turmaId }
                            AlunoHistoryScreen(
                                viewModel = viewModel,
                                aluno = a,
                                turma = t,
                                provas = provas,
                                resultados = resultados,
                                onBack = { viewModel.navigateTo(AppScreen.ALUNOS) }
                            )
                        } ?: run {
                            viewModel.navigateTo(AppScreen.ALUNOS)
                        }
                    }

                    AppScreen.PROVA_DETAIL, AppScreen.SHEET_VIEWER -> {
                        selectedProva?.let { p ->
                            SheetViewerScreen(
                                viewModel = viewModel,
                                prova = p,
                                turmas = turmas,
                                onBack = { viewModel.navigateTo(AppScreen.PROVAS) }
                            )
                        } ?: run {
                            viewModel.navigateTo(AppScreen.PROVAS)
                        }
                    }

                    AppScreen.RESULTADO_DETAIL -> {
                        selectedResultado?.let { r ->
                            ResultadoDetailScreen(
                                viewModel = viewModel,
                                resultado = r,
                                alunos = alunos,
                                provas = provas,
                                turmas = turmas,
                                onBack = { viewModel.navigateTo(AppScreen.RESULTADOS) }
                            )
                        } ?: run {
                            viewModel.navigateTo(AppScreen.RESULTADOS)
                        }
                    }
                }
            }
        }
    }

    // Create / Edit Turma Dialog
    if (showCreateTurmaDialog) {
        CreateOrEditTurmaDialog(
            turmaToEdit = turmaToEdit,
            onDismiss = {
                showCreateTurmaDialog = false
                turmaToEdit = null
            },
            onSave = { nome, serie, turno, descricao ->
                if (turmaToEdit == null) {
                    viewModel.createTurma(nome, serie, turno, descricao)
                } else {
                    viewModel.updateTurma(
                        turmaToEdit!!.copy(
                            nome = nome,
                            serie = serie,
                            turno = turno,
                            descricao = descricao
                        )
                    )
                }
            }
        )
    }

    // Create / Edit Aluno Dialog
    if (showCreateAlunoDialog) {
        CreateOrEditAlunoDialog(
            alunoToEdit = alunoToEdit,
            turmas = turmas,
            preselectedTurmaId = preselectedTurmaForAluno,
            viewModel = viewModel,
            onDismiss = {
                showCreateAlunoDialog = false
                alunoToEdit = null
                preselectedTurmaForAluno = null
            },
            onSave = { nome, matricula, turmaId, email, obs ->
                if (alunoToEdit == null) {
                    viewModel.createAluno(nome, matricula, turmaId, email, obs)
                } else {
                    viewModel.updateAluno(
                        alunoToEdit!!.copy(
                            nome = nome,
                            matricula = matricula,
                            turmaId = turmaId,
                            email = email,
                            observacoes = obs
                        )
                    )
                }
            }
        )
    }

    // Create / Edit Prova Dialog
    if (showCreateProvaDialog) {
        CreateOrEditProvaDialog(
            provaToEdit = provaToEdit,
            turmas = turmas,
            preselectedTurmaId = preselectedTurmaForProva,
            existingResultsCount = resultados.count { it.provaId == provaToEdit?.id },
            onDismiss = {
                showCreateProvaDialog = false
                provaToEdit = null
                preselectedTurmaForProva = null
            },
            onSave = { nome, disc, desc, turmaId, qtdQ, tipoAlt ->
                if (provaToEdit == null) {
                    viewModel.createProva(nome, disc, desc, turmaId, qtdQ, tipoAlt)
                } else {
                    viewModel.updateProva(
                        provaToEdit!!.copy(
                            nome = nome,
                            disciplina = disc,
                            descricao = desc,
                            turmaId = turmaId,
                            qtdQuestoes = qtdQ,
                            tipoAlternativas = tipoAlt
                        )
                    )
                }
            }
        )
    }
}
