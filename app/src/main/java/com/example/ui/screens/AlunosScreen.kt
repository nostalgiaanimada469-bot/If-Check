package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.Aluno
import com.example.data.entity.Prova
import com.example.data.entity.Resultado
import com.example.data.entity.Turma
import com.example.export.ReportExporter
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.IfTopAppBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.IfCheckViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlunosScreen(
    viewModel: IfCheckViewModel,
    alunos: List<Aluno>,
    turmas: List<Turma>,
    resultados: List<Resultado>,
    onOpenAddAluno: () -> Unit,
    onEditAluno: (Aluno) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var selectedTurmaFilter by remember { mutableStateOf<Long?>(null) }

    var alunoToDelete by remember { mutableStateOf<Aluno?>(null) }
    var alunoImpactCount by remember { mutableIntStateOf(0) }

    var alunoToMove by remember { mutableStateOf<Aluno?>(null) }

    // Filter students by search and turma
    val filteredAlunos = remember(alunos, turmas, searchQuery, selectedTurmaFilter) {
        alunos.filter { aluno ->
            val matchesTurma = selectedTurmaFilter == null || aluno.turmaId == selectedTurmaFilter
            val turmaName = turmas.find { it.id == aluno.turmaId }?.nome ?: ""
            val matchesSearch = searchQuery.isBlank() ||
                    aluno.nome.contains(searchQuery, ignoreCase = true) ||
                    aluno.matricula.contains(searchQuery, ignoreCase = true) ||
                    turmaName.contains(searchQuery, ignoreCase = true)
            matchesTurma && matchesSearch
        }
    }

    Scaffold(
        topBar = {
            IfTopAppBar(
                title = "Alunos",
                subtitle = "${alunos.size} alunos cadastrados",
                actions = {
                    IconButton(
                        onClick = {
                            if (turmas.isEmpty()) {
                                viewModel.showMessage("Cadastre uma turma primeiro antes de adicionar alunos.")
                            } else {
                                onOpenAddAluno()
                            }
                        },
                        modifier = Modifier.testTag("add_aluno_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = "Adicionar aluno",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (alunos.isNotEmpty()) {
                FloatingActionButton(
                    onClick = {
                        if (turmas.isEmpty()) {
                            viewModel.showMessage("Cadastre uma turma primeiro antes de adicionar alunos.")
                        } else {
                            onOpenAddAluno()
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_aluno")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Adicionar aluno")
                }
            }
        }
    ) { innerPadding ->
        if (alunos.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.Person,
                title = "Nenhum aluno cadastrado.",
                description = "Você ainda não cadastrou nenhum aluno. Adicione alunos e organize-os em suas respectivas turmas.",
                buttonText = "+ Adicionar aluno",
                onButtonClick = {
                    if (turmas.isEmpty()) {
                        viewModel.showMessage("Crie uma turma primeiro para associar os alunos.")
                        viewModel.navigateTo(AppScreen.TURMAS)
                    } else {
                        onOpenAddAluno()
                    }
                },
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Pesquisar por nome, matrícula ou turma...") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "Buscar")
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Limpar busca")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("input_search_alunos")
                )

                // Turma Filter Chips
                if (turmas.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedTurmaFilter == null,
                                onClick = { selectedTurmaFilter = null },
                                label = { Text("Todas as Turmas") }
                            )
                        }
                        items(turmas, key = { it.id }) { turma ->
                            FilterChip(
                                selected = selectedTurmaFilter == turma.id,
                                onClick = {
                                    selectedTurmaFilter = if (selectedTurmaFilter == turma.id) null else turma.id
                                },
                                label = { Text(turma.nome) }
                            )
                        }
                    }
                }

                // Alunos List
                if (filteredAlunos.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nenhum aluno encontrado para os critérios selecionados.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                    ) {
                        items(filteredAlunos, key = { it.id }) { aluno ->
                            val turma = turmas.find { it.id == aluno.turmaId }
                            val alunoResults = resultados.filter { it.alunoId == aluno.id }

                            AlunoCard(
                                aluno = aluno,
                                turmaNome = turma?.nome ?: "Sem turma",
                                resultsCount = alunoResults.size,
                                averageGrade = if (alunoResults.isNotEmpty()) alunoResults.map { it.nota }.average() else null,
                                onClick = { viewModel.openAlunoHistory(aluno) },
                                onEdit = { onEditAluno(aluno) },
                                onMove = { alunoToMove = aluno },
                                onViewHistory = { viewModel.openAlunoHistory(aluno) },
                                onDelete = {
                                    coroutineScope.launch {
                                        val count = viewModel.getAlunoImpact(aluno.id)
                                        alunoImpactCount = count
                                        alunoToDelete = aluno
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    if (alunoToDelete != null) {
        val warnings = if (alunoImpactCount > 0) {
            listOf("Este aluno possui $alunoImpactCount resultado(s) de provas registrados. A exclusão poderá afetar o histórico.")
        } else {
            emptyList()
        }

        ConfirmActionDialog(
            show = true,
            title = "Excluir Aluno",
            message = "Tem certeza que deseja excluir o aluno '${alunoToDelete?.nome}'?",
            confirmButtonText = "Excluir",
            isDestructive = true,
            warningDetails = warnings,
            onConfirm = {
                alunoToDelete?.let { viewModel.deleteAluno(it) }
                alunoToDelete = null
            },
            onDismiss = { alunoToDelete = null }
        )
    }

    // Move to another class dialog
    if (alunoToMove != null) {
        MoveAlunoTurmaDialog(
            aluno = alunoToMove!!,
            turmas = turmas,
            onDismiss = { alunoToMove = null },
            onConfirm = { novaTurmaId ->
                viewModel.moveAlunoTurma(alunoToMove!!, novaTurmaId)
                alunoToMove = null
            }
        )
    }
}

@Composable
fun AlunoCard(
    aluno: Aluno,
    turmaNome: String,
    resultsCount: Int,
    averageGrade: Double?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onMove: () -> Unit,
    onViewHistory: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("aluno_card_${aluno.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = aluno.nome.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                Column {
                    Text(
                        text = aluno.nome,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Matrícula: ${aluno.matricula} • Turma: $turmaNome",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (averageGrade != null) {
                    Surface(
                        color = if (averageGrade >= 6.0) IfSuccessContainer else IfErrorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f", averageGrade),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (averageGrade >= 6.0) IfSuccess else IfError
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("aluno_menu_button_${aluno.id}")
                    ) {
                        Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Opções")
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Editar") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Mover para outra turma") },
                            leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onMove()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ver histórico") },
                            leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onViewHistory()
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Excluir", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrEditAlunoDialog(
    alunoToEdit: Aluno? = null,
    turmas: List<Turma>,
    preselectedTurmaId: Long? = null,
    viewModel: IfCheckViewModel,
    onDismiss: () -> Unit,
    onSave: (nome: String, matricula: String, turmaId: Long, email: String, observacoes: String) -> Unit
) {
    var nome by remember { mutableStateOf(alunoToEdit?.nome ?: "") }
    var matricula by remember { mutableStateOf(alunoToEdit?.matricula ?: "") }
    var selectedTurmaId by remember {
        mutableStateOf(alunoToEdit?.turmaId ?: preselectedTurmaId ?: turmas.firstOrNull()?.id ?: 0L)
    }
    var email by remember { mutableStateOf(alunoToEdit?.email ?: "") }
    var observacoes by remember { mutableStateOf(alunoToEdit?.observacoes ?: "") }

    var turmaDropdownExpanded by remember { mutableStateOf(false) }

    val isFormValid = nome.isNotBlank() && matricula.isNotBlank() && selectedTurmaId > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (alunoToEdit == null) "Adicionar Aluno" else "Editar Aluno",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text("Nome completo *") },
                    placeholder = { Text("Nome do aluno") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_aluno_nome")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = matricula,
                        onValueChange = { matricula = it },
                        label = { Text("Matrícula *") },
                        placeholder = { Text("Ex: 20261001") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_aluno_matricula")
                    )

                    FilledTonalButton(
                        onClick = {
                            matricula = viewModel.generateAutomaticMatricula()
                        },
                        modifier = Modifier
                            .height(56.dp)
                            .testTag("button_generate_matricula"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Gerar", fontSize = 12.sp)
                    }
                }

                // Turma selector dropdown
                ExposedDropdownMenuBox(
                    expanded = turmaDropdownExpanded,
                    onExpandedChange = { turmaDropdownExpanded = !turmaDropdownExpanded }
                ) {
                    val currentTurma = turmas.find { it.id == selectedTurmaId }
                    OutlinedTextField(
                        value = currentTurma?.nome ?: "Selecione uma turma",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Turma *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = turmaDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = turmaDropdownExpanded,
                        onDismissRequest = { turmaDropdownExpanded = false }
                    ) {
                        turmas.forEach { t ->
                            DropdownMenuItem(
                                text = { Text("${t.nome} (${t.serie})") },
                                onClick = {
                                    selectedTurmaId = t.id
                                    turmaDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-mail (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = observacoes,
                    onValueChange = { observacoes = it },
                    label = { Text("Observações (opcional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isFormValid) {
                        onSave(nome, matricula, selectedTurmaId, email, observacoes)
                        onDismiss()
                    }
                },
                enabled = isFormValid,
                modifier = Modifier.testTag("save_aluno_button")
            ) {
                Text(if (alunoToEdit == null) "Cadastrar Aluno" else "Salvar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveAlunoTurmaDialog(
    aluno: Aluno,
    turmas: List<Turma>,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var selectedTurmaId by remember { mutableStateOf(aluno.turmaId) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mover Aluno de Turma", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Selecione a nova turma para '${aluno.nome}':")

                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                ) {
                    val currentTurma = turmas.find { it.id == selectedTurmaId }
                    OutlinedTextField(
                        value = currentTurma?.nome ?: "Selecione a turma",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Nova Turma") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        turmas.forEach { t ->
                            DropdownMenuItem(
                                text = { Text("${t.nome} (${t.serie})") },
                                onClick = {
                                    selectedTurmaId = t.id
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(selectedTurmaId)
                    onDismiss()
                }
            ) {
                Text("Mover Aluno")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlunoHistoryScreen(
    viewModel: IfCheckViewModel,
    aluno: Aluno,
    turma: Turma?,
    provas: List<Prova>,
    resultados: List<Resultado>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val alunoResults = resultados.filter { it.alunoId == aluno.id }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    Scaffold(
        topBar = {
            IfTopAppBar(
                title = "Histórico do Aluno",
                subtitle = aluno.nome,
                showBackButton = true,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Student Profile Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = aluno.nome,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    Text(
                        text = "Matrícula: ${aluno.matricula} • Turma: ${turma?.nome ?: "Sem turma"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val avg = if (alunoResults.isNotEmpty()) alunoResults.map { it.nota }.average() else 0.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Provas Realizadas", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "${alunoResults.size}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Column {
                            Text("Média Geral", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = if (alunoResults.isNotEmpty()) String.format(Locale.US, "%.1f", avg) else "-",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (avg >= 6.0) IfSuccess else IfError
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Provas Realizadas",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (alunoResults.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.History,
                    title = "Este aluno ainda não possui resultados.",
                    description = "Quando o aluno realizar uma prova e ela for escaneada, os resultados aparecerão aqui."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(alunoResults, key = { it.id }) { resultado ->
                        val prova = provas.find { it.id == resultado.provaId }

                        Card(
                            onClick = { viewModel.openResultadoDetail(resultado) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = CardDefaults.outlinedCardBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = prova?.nome ?: "Prova",
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${prova?.disciplina ?: "-"} • ${resultado.acertos}/${resultado.totalQuestoes} acertos (${String.format(Locale.US, "%.0f", resultado.aproveitamentoPercent)}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = dateFormat.format(Date(resultado.dataCorrecao)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }

                                Surface(
                                    color = if (resultado.nota >= 6.0) IfSuccessContainer else IfErrorContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%.1f", resultado.nota),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (resultado.nota >= 6.0) IfSuccess else IfError
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
