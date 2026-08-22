package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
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
import com.example.omr.OmrScannerEngine
import com.example.omr.QuestionStatus
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.IfTopAppBar
import com.example.ui.components.QuestionStatusBadge
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.IfCheckViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultadosScreen(
    viewModel: IfCheckViewModel,
    resultados: List<Resultado>,
    alunos: List<Aluno>,
    provas: List<Prova>,
    turmas: List<Turma>
) {
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    var selectedTurmaFilter by remember { mutableStateOf<Long?>(null) }
    var selectedProvaFilter by remember { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredResults = remember(resultados, alunos, provas, selectedTurmaFilter, selectedProvaFilter, searchQuery) {
        resultados.filter { res ->
            val aluno = alunos.find { it.id == res.alunoId }
            val prova = provas.find { it.id == res.provaId }

            val matchesTurma = selectedTurmaFilter == null || res.turmaId == selectedTurmaFilter
            val matchesProva = selectedProvaFilter == null || res.provaId == selectedProvaFilter
            val matchesSearch = searchQuery.isBlank() ||
                    (aluno?.nome?.contains(searchQuery, ignoreCase = true) == true) ||
                    (aluno?.matricula?.contains(searchQuery, ignoreCase = true) == true) ||
                    (prova?.nome?.contains(searchQuery, ignoreCase = true) == true) ||
                    (prova?.disciplina?.contains(searchQuery, ignoreCase = true) == true)

            matchesTurma && matchesProva && matchesSearch
        }
    }

    Scaffold(
        topBar = {
            IfTopAppBar(
                title = "Resultados",
                subtitle = "${resultados.size} provas corrigidas",
                actions = {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.SCANNER) },
                        modifier = Modifier.testTag("scan_from_results_button")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Escanear Nova Prova", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    ) { innerPadding ->
        if (resultados.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.Assessment,
                title = "Ainda não existem resultados.",
                description = "Escaneie folhas de respostas com a câmera para gerar notas e análises estatísticas automaticamente.",
                buttonText = "📷 Escanear Prova",
                onButtonClick = { viewModel.navigateTo(AppScreen.SCANNER) },
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Search
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar por aluno, matrícula, prova ou matéria...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Limpar")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )

                // Filters row
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedTurmaFilter == null && selectedProvaFilter == null,
                            onClick = {
                                selectedTurmaFilter = null
                                selectedProvaFilter = null
                            },
                            label = { Text("Todos") }
                        )
                    }

                    // Turma filters
                    items(turmas, key = { "turma_${it.id}" }) { turma ->
                        FilterChip(
                            selected = selectedTurmaFilter == turma.id,
                            onClick = {
                                selectedTurmaFilter = if (selectedTurmaFilter == turma.id) null else turma.id
                            },
                            label = { Text("Turma: ${turma.nome}") }
                        )
                    }

                    // Prova filters
                    items(provas, key = { "prova_${it.id}" }) { prova ->
                        FilterChip(
                            selected = selectedProvaFilter == prova.id,
                            onClick = {
                                selectedProvaFilter = if (selectedProvaFilter == prova.id) null else prova.id
                            },
                            label = { Text("Prova: ${prova.nome}") }
                        )
                    }
                }

                if (filteredResults.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nenhum resultado corresponde aos filtros selecionados.",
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
                        items(filteredResults, key = { it.id }) { res ->
                            val aluno = alunos.find { it.id == res.alunoId }
                            val prova = provas.find { it.id == res.provaId }
                            val turma = turmas.find { it.id == res.turmaId }

                            Card(
                                onClick = { viewModel.openResultadoDetail(res) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = CardDefaults.outlinedCardBorder(),
                                modifier = Modifier.fillMaxWidth().testTag("resultado_card_${res.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = aluno?.nome ?: "Aluno",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "Matrícula: ${aluno?.matricula ?: "-"} • Turma: ${turma?.nome ?: "Sem turma"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Prova: ${prova?.nome ?: "Prova"} (${prova?.disciplina ?: "-"})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (res.editadoManualmente) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "✏️ Editado manualmente",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFD97706)
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Surface(
                                            color = if (res.nota >= 6.0) IfSuccessContainer else IfErrorContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = String.format(Locale.US, "%.1f", res.nota),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (res.nota >= 6.0) IfSuccess else IfError
                                                ),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${res.acertos}/${res.totalQuestoes} acertos (${String.format(Locale.US, "%.0f", res.aproveitamentoPercent)}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultadoDetailScreen(
    viewModel: IfCheckViewModel,
    resultado: Resultado,
    alunos: List<Aluno>,
    provas: List<Prova>,
    turmas: List<Turma>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val aluno = alunos.find { it.id == resultado.alunoId }
    val prova = provas.find { it.id == resultado.provaId }
    val turma = turmas.find { it.id == resultado.turmaId }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    var showManualEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var expandedQuestionIdx by remember { mutableStateOf<Int?>(null) }

    val gabaritoParts = remember(prova) {
        prova?.gabarito?.split(",")?.map { it.trim() } ?: emptyList()
    }
    val studentAnswers = remember(resultado) {
        resultado.respostasDetectadas.split(",").map { it.trim() }
    }
    val confidences = remember(resultado) {
        resultado.confiancas.split(",").map { it.trim().toIntOrNull() ?: 95 }
    }

    Scaffold(
        topBar = {
            IfTopAppBar(
                title = "Resultado da Avaliação",
                subtitle = aluno?.nome ?: "Aluno",
                showBackButton = true,
                onBackClick = onBack,
                actions = {
                    // Export PDF Button
                    IconButton(
                        onClick = {
                            if (aluno != null && prova != null) {
                                val intent = ReportExporter.exportResultPdf(
                                    context = context,
                                    resultado = resultado,
                                    aluno = aluno,
                                    prova = prova,
                                    turma = turma
                                )
                                if (intent != null) context.startActivity(intent)
                                else viewModel.showMessage("Erro ao gerar PDF.")
                            }
                        },
                        modifier = Modifier.testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Exportar PDF")
                    }

                    // Delete Result Button
                    IconButton(
                        onClick = { showDeleteConfirmDialog = true },
                        modifier = Modifier.testTag("delete_resultado_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Excluir Resultado", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Student & Exam Header Info
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = aluno?.nome ?: "Aluno desconhecido",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Matrícula: ${aluno?.matricula ?: "-"} • Turma: ${turma?.nome ?: "Sem turma"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Prova: ${prova?.nome ?: "-"} (${prova?.disciplina ?: "-"})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Data da correção: ${dateFormat.format(Date(resultado.dataCorrecao))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }

                            Surface(
                                color = if (resultado.nota >= 6.0) IfSuccessContainer else IfErrorContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "NOTA",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f", resultado.nota),
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (resultado.nota >= 6.0) IfSuccess else IfError
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Stats bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("✅ Acertos", style = MaterialTheme.typography.labelSmall)
                                Text("${resultado.acertos}", fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("❌ Erros", style = MaterialTheme.typography.labelSmall)
                                Text("${resultado.erros}", fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("⬜ Branco", style = MaterialTheme.typography.labelSmall)
                                Text("${resultado.emBranco}", fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("⚠️ Inválidas", style = MaterialTheme.typography.labelSmall)
                                Text("${resultado.invalidas}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Manual Edit Correction Action
            item {
                Button(
                    onClick = { showManualEditDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("button_edit_correction")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Editar Correção Manualmente", fontWeight = FontWeight.Bold)
                }
            }

            // Detailed Question List
            item {
                Text(
                    text = "Detalhamento das Questões",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            items(resultado.totalQuestoes) { idx ->
                val correct = if (idx < gabaritoParts.size) gabaritoParts[idx] else "-"
                val studentAns = if (idx < studentAnswers.size) studentAnswers[idx] else "BLANK"
                val conf = if (idx < confidences.size) confidences[idx] else 95

                val status = when (studentAns) {
                    "BLANK" -> QuestionStatus.EM_BRANCO
                    "INVALID" -> QuestionStatus.INVALIDA
                    correct -> QuestionStatus.CORRETA
                    else -> QuestionStatus.ERRADA
                }

                val isExpanded = expandedQuestionIdx == idx

                Card(
                    onClick = {
                        expandedQuestionIdx = if (isExpanded) null else idx
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Q${(idx + 1).toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )

                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Marcada: [$studentAns]",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuestionStatusBadge(status = status)
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null
                                )
                            }
                        }

                        // Expanded Diagnostic Details
                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = "• Resposta do aluno: $studentAns", style = MaterialTheme.typography.bodySmall)
                                Text(text = "• Gabarito oficial: $correct", style = MaterialTheme.typography.bodySmall)
                                Text(text = "• Status: ${status.label}", style = MaterialTheme.typography.bodySmall)
                                Text(text = "• Nível de confiança da leitura: $conf%", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    if (showDeleteConfirmDialog) {
        ConfirmActionDialog(
            show = true,
            title = "Excluir Resultado",
            message = "Tem certeza que deseja excluir este resultado da prova de ${aluno?.nome ?: "aluno"}?",
            confirmButtonText = "Excluir",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteResultado(resultado)
                showDeleteConfirmDialog = false
            },
            onDismiss = { showDeleteConfirmDialog = false }
        )
    }

    // Manual Edit Answers Dialog
    if (showManualEditDialog && prova != null) {
        val alternatives = OmrScannerEngine.getAlternativesList(prova.tipoAlternativas)
        val editedAnswers = remember(resultado) {
            resultado.respostasDetectadas.split(",").toMutableStateList()
        }

        AlertDialog(
            onDismissRequest = { showManualEditDialog = false },
            title = { Text("Editar Correção da Prova", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                ) {
                    Text(
                        text = "Altere a resposta marcada em cada questão. O sistema recalculará a nota e estatísticas automaticamente.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(resultado.totalQuestoes) { idx ->
                            val current = if (idx < editedAnswers.size) editedAnswers[idx] else "BLANK"

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Q${(idx + 1).toString().padStart(2, '0')}:",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(60.dp)
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    (alternatives + listOf("BLANK", "INVALID")).forEach { alt ->
                                        val isSel = current == alt
                                        val label = when (alt) {
                                            "BLANK" -> "BR"
                                            "INVALID" -> "INV"
                                            else -> alt
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                                .border(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                                .clickable {
                                                    while (editedAnswers.size <= idx) {
                                                        editedAnswers.add("BLANK")
                                                    }
                                                    editedAnswers[idx] = alt
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateResultadoManual(
                            resultado = resultado,
                            prova = prova,
                            newAnswers = editedAnswers.toList(),
                            confidences = List(editedAnswers.size) { 100 }
                        )
                        showManualEditDialog = false
                    }
                ) {
                    Text("Salvar Correção")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showManualEditDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
