package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import com.example.ui.viewmodel.TurmaImpact
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurmasScreen(
    viewModel: IfCheckViewModel,
    turmas: List<Turma>,
    alunos: List<Aluno>,
    provas: List<Prova>,
    resultados: List<Resultado>,
    onOpenCreateTurma: () -> Unit,
    onEditTurma: (Turma) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var turmaToDelete by remember { mutableStateOf<Turma?>(null) }
    var turmaImpactInfo by remember { mutableStateOf<TurmaImpact?>(null) }

    Scaffold(
        topBar = {
            IfTopAppBar(
                title = "Turmas",
                subtitle = "${turmas.size} turmas cadastradas",
                actions = {
                    IconButton(
                        onClick = onOpenCreateTurma,
                        modifier = Modifier.testTag("add_turma_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Criar turma",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (turmas.isNotEmpty()) {
                FloatingActionButton(
                    onClick = onOpenCreateTurma,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_create_turma")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Criar turma")
                }
            }
        }
    ) { innerPadding ->
        if (turmas.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.Groups,
                title = "Nenhuma turma cadastrada.",
                description = "Você ainda não criou nenhuma turma. Crie turmas para organizar seus alunos e provas.",
                buttonText = "+ Criar turma",
                onButtonClick = onOpenCreateTurma,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
            ) {
                items(turmas, key = { it.id }) { turma ->
                    val turmaAlunos = alunos.filter { it.turmaId == turma.id }
                    val turmaProvas = provas.filter { it.turmaId == turma.id }
                    val stats = viewModel.computeClassStats(turma.id, alunos, resultados)

                    TurmaCard(
                        turma = turma,
                        alunosCount = turmaAlunos.size,
                        provasCount = turmaProvas.size,
                        mediaTurma = stats.mediaTurma,
                        hasResults = stats.totalResultados > 0,
                        onClick = { viewModel.openTurmaDetail(turma) },
                        onEdit = { onEditTurma(turma) },
                        onViewAlunos = {
                            viewModel.openTurmaDetail(turma)
                        },
                        onViewProvas = {
                            viewModel.openTurmaDetail(turma)
                        },
                        onViewResultados = {
                            viewModel.openTurmaDetail(turma)
                        },
                        onDelete = {
                            coroutineScope.launch {
                                val impact = viewModel.getTurmaImpact(turma.id)
                                turmaImpactInfo = impact
                                turmaToDelete = turma
                            }
                        }
                    )
                }
            }
        }
    }

    // Delete Confirmation Dialog with detailed impact warning
    if (turmaToDelete != null) {
        val impact = turmaImpactInfo ?: TurmaImpact(0, 0, 0)
        val warnings = mutableListOf<String>()
        if (impact.alunosCount > 0) warnings.add("${impact.alunosCount} aluno(s) vinculados a esta turma.")
        if (impact.provasCount > 0) warnings.add("${impact.provasCount} prova(s) vinculadas.")
        if (impact.resultadosCount > 0) warnings.add("${impact.resultadosCount} resultado(s) de provas registrados.")
        if (warnings.isEmpty()) warnings.add("Nenhum dado dependente encontrado.")

        ConfirmActionDialog(
            show = true,
            title = "Excluir Turma",
            message = "Tem certeza que deseja excluir a turma '${turmaToDelete?.nome}'?",
            confirmButtonText = "Excluir Turma",
            isDestructive = true,
            warningDetails = warnings,
            onConfirm = {
                turmaToDelete?.let { viewModel.deleteTurma(it) }
                turmaToDelete = null
                turmaImpactInfo = null
            },
            onDismiss = {
                turmaToDelete = null
                turmaImpactInfo = null
            }
        )
    }
}

@Composable
fun TurmaCard(
    turma: Turma,
    alunosCount: Int,
    provasCount: Int,
    mediaTurma: Double,
    hasResults: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onViewAlunos: () -> Unit,
    onViewProvas: () -> Unit,
    onViewResultados: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("turma_card_${turma.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = turma.nome,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "${turma.serie} • Turno ${turma.turno}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("turma_menu_button_${turma.id}")
                    ) {
                        Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Opções da turma")
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Editar turma") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ver alunos") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onViewAlunos()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ver provas") },
                            leadingIcon = { Icon(Icons.Default.Assignment, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onViewProvas()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ver resultados") },
                            leadingIcon = { Icon(Icons.Default.Assessment, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onViewResultados()
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Excluir turma", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            if (turma.descricao.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = turma.descricao,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick metrics row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "$alunosCount alunos",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                    )
                    Text(
                        text = "$provasCount provas",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                    )
                }

                if (hasResults) {
                    Text(
                        text = "Média: ${String.format(Locale.US, "%.1f", mediaTurma)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (mediaTurma >= 6.0) IfSuccess else IfError
                        )
                    )
                } else {
                    Text(
                        text = "Sem avaliações",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurmaDetailScreen(
    viewModel: IfCheckViewModel,
    turma: Turma,
    alunos: List<Aluno>,
    provas: List<Prova>,
    resultados: List<Resultado>,
    onBack: () -> Unit,
    onOpenAddAluno: (Turma) -> Unit,
    onOpenCreateProva: (Turma) -> Unit
) {
    val context = LocalContext.current
    val classAlunos = alunos.filter { it.turmaId == turma.id }
    val classProvas = provas.filter { it.turmaId == turma.id || it.turmaId == null }
    val classResults = resultados.filter { it.turmaId == turma.id }
    val stats = viewModel.computeClassStats(turma.id, alunos, resultados)

    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            IfTopAppBar(
                title = turma.nome,
                subtitle = "${turma.serie} • ${turma.turno}",
                showBackButton = true,
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = {
                            val intent = ReportExporter.exportTurmaCsv(
                                context = context,
                                turma = turma,
                                provas = provas,
                                alunos = classAlunos,
                                resultados = classResults
                            )
                            if (intent != null) context.startActivity(intent)
                            else viewModel.showMessage("Nenhum dado para exportar.")
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Exportar Relatório")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Stats Header Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Desempenho Geral da Turma",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Alunos", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "${stats.totalAlunos}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Column {
                            Text(text = "Média", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = if (stats.totalResultados > 0) String.format(Locale.US, "%.1f", stats.mediaTurma) else "-",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (stats.mediaTurma >= 6.0) IfSuccess else IfError
                                )
                            )
                        }
                        Column {
                            Text(text = "Maior Nota", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = if (stats.totalResultados > 0) String.format(Locale.US, "%.1f", stats.maiorNota) else "-",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Column {
                            Text(text = "Aproveitamento", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = if (stats.totalResultados > 0) "${String.format(Locale.US, "%.0f", stats.aproveitamentoMedio)}%" else "-",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Tabs
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Alunos (${classAlunos.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Provas (${classProvas.size})") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Resultados (${classResults.size})") }
                )
            }

            when (selectedTab) {
                0 -> {
                    // Alunos da Turma
                    if (classAlunos.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.Person,
                            title = "Nenhum aluno nesta turma.",
                            description = "Cadastre os alunos que pertencem a esta turma.",
                            buttonText = "+ Adicionar Aluno",
                            onButtonClick = { onOpenAddAluno(turma) }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(classAlunos, key = { it.id }) { aluno ->
                                val alunoResults = classResults.filter { it.alunoId == aluno.id }
                                val avg = if (alunoResults.isNotEmpty()) alunoResults.map { it.nota }.average() else null

                                Card(
                                    onClick = { viewModel.openAlunoHistory(aluno) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = CardDefaults.outlinedCardBorder()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(text = aluno.nome, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "Matrícula: ${aluno.matricula}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        if (avg != null) {
                                            Surface(
                                                color = if (avg >= 6.0) IfSuccessContainer else IfErrorContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "Média: ${String.format(Locale.US, "%.1f", avg)}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (avg >= 6.0) IfSuccess else IfError
                                                    ),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Provas da Turma
                    if (classProvas.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.Assignment,
                            title = "Nenhuma prova para esta turma.",
                            description = "Crie uma avaliação destinada a esta turma.",
                            buttonText = "+ Criar Prova",
                            onButtonClick = { onOpenCreateProva(turma) }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(classProvas, key = { it.id }) { prova ->
                                Card(
                                    onClick = { viewModel.openProvaDetail(prova) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = CardDefaults.outlinedCardBorder()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(text = prova.nome, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${prova.disciplina} • ${prova.qtdQuestoes} questões",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // Resultados da Turma
                    if (classResults.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.Assessment,
                            title = "Ainda não existem resultados.",
                            description = "Escaneie as folhas de resposta dos alunos para gerar notas.",
                            buttonText = "📷 Escanear Prova",
                            onButtonClick = { viewModel.navigateTo(AppScreen.SCANNER) }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(classResults, key = { it.id }) { resultado ->
                                val aluno = classAlunos.find { it.id == resultado.alunoId }
                                val prova = provas.find { it.id == resultado.provaId }

                                Card(
                                    onClick = { viewModel.openResultadoDetail(resultado) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = CardDefaults.outlinedCardBorder()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(text = aluno?.nome ?: "Aluno", fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${prova?.nome ?: "Prova"} • Matrícula: ${aluno?.matricula ?: "-"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrEditTurmaDialog(
    turmaToEdit: Turma? = null,
    onDismiss: () -> Unit,
    onSave: (nome: String, serie: String, turno: String, descricao: String) -> Unit
) {
    var nome by remember { mutableStateOf(turmaToEdit?.nome ?: "") }
    var serie by remember { mutableStateOf(turmaToEdit?.serie ?: "") }
    var turno by remember { mutableStateOf(turmaToEdit?.turno ?: "Manhã") }
    var descricao by remember { mutableStateOf(turmaToEdit?.descricao ?: "") }
    var turnoMenuExpanded by remember { mutableStateOf(false) }

    val turnos = listOf("Manhã", "Tarde", "Noite", "Integral")
    val isFormValid = nome.isNotBlank() && serie.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (turmaToEdit == null) "Criar Turma" else "Editar Turma",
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
                    label = { Text("Nome da turma *") },
                    placeholder = { Text("Ex: 1º Ano A") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_turma_nome")
                )

                OutlinedTextField(
                    value = serie,
                    onValueChange = { serie = it },
                    label = { Text("Ano / Série *") },
                    placeholder = { Text("Ex: 1º Ano Ensino Médio") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_turma_serie")
                )

                // Turno dropdown
                ExposedDropdownMenuBox(
                    expanded = turnoMenuExpanded,
                    onExpandedChange = { turnoMenuExpanded = !turnoMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = turno,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Turno") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = turnoMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = turnoMenuExpanded,
                        onDismissRequest = { turnoMenuExpanded = false }
                    ) {
                        turnos.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t) },
                                onClick = {
                                    turno = t
                                    turnoMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = { Text("Descrição (opcional)") },
                    placeholder = { Text("Ex: Turma da manhã integrada") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isFormValid) {
                        onSave(nome, serie, turno, descricao)
                        onDismiss()
                    }
                },
                enabled = isFormValid,
                modifier = Modifier.testTag("save_turma_button")
            ) {
                Text(if (turmaToEdit == null) "Criar Turma" else "Salvar Alterações")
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
