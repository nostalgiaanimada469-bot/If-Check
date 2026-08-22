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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.components.IfTopAppBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.IfCheckViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GerenciarScreen(
    viewModel: IfCheckViewModel,
    turmas: List<Turma>,
    alunos: List<Aluno>,
    provas: List<Prova>,
    resultados: List<Resultado>,
    onOpenCreateTurma: () -> Unit,
    onOpenAddAluno: () -> Unit,
    onOpenCreateProva: () -> Unit
) {
    val context = LocalContext.current
    var selectedAnalyticsProva by remember { mutableStateOf(provas.firstOrNull()) }
    var provaAnalyticsDropdownExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            IfTopAppBar(
                title = "Gerenciar",
                subtitle = "Painel Administrativo e Estatísticas"
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
        ) {
            // Category: Modules Administration
            item {
                Text(
                    text = "Módulos de Gestão",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            // 1. Turmas Management
            item {
                AdminModuleCard(
                    title = "Turmas",
                    description = "Criar, editar, consultar alunos e excluir turmas cadastradas.",
                    countBadge = "${turmas.size} turmas",
                    icon = Icons.Default.Groups,
                    iconTint = IfEmeraldPrimary,
                    primaryActionText = "+ Nova Turma",
                    onPrimaryAction = onOpenCreateTurma,
                    onCardClick = { viewModel.navigateTo(AppScreen.TURMAS) }
                )
            }

            // 2. Alunos Management
            item {
                AdminModuleCard(
                    title = "Alunos",
                    description = "Cadastrar alunos com matrícula, editar, mover de turma e ver histórico.",
                    countBadge = "${alunos.size} alunos",
                    icon = Icons.Default.Person,
                    iconTint = IfTealSecondary,
                    primaryActionText = "+ Novo Aluno",
                    onPrimaryAction = {
                        if (turmas.isEmpty()) {
                            viewModel.showMessage("Crie uma turma primeiro para associar alunos.")
                        } else {
                            onOpenAddAluno()
                        }
                    },
                    onCardClick = { viewModel.navigateTo(AppScreen.ALUNOS) }
                )
            }

            // 3. Provas Management
            item {
                AdminModuleCard(
                    title = "Provas e Avaliações",
                    description = "Criar provas, configurar alternativas, duplicar e gerar folhas de respostas.",
                    countBadge = "${provas.size} provas",
                    icon = Icons.Default.Assignment,
                    iconTint = Color(0xFFD97706),
                    primaryActionText = "+ Nova Prova",
                    onPrimaryAction = onOpenCreateProva,
                    onCardClick = { viewModel.navigateTo(AppScreen.PROVAS) }
                )
            }

            // 4. Resultados e Correções
            item {
                AdminModuleCard(
                    title = "Resultados e Correções",
                    description = "Visualizar notas, realizar correções manuais e exportar relatórios.",
                    countBadge = "${resultados.size} resultados",
                    icon = Icons.Default.FactCheck,
                    iconTint = IfSuccess,
                    primaryActionText = "Ver Resultados",
                    onPrimaryAction = { viewModel.navigateTo(AppScreen.RESULTADOS) },
                    onCardClick = { viewModel.navigateTo(AppScreen.RESULTADOS) }
                )
            }

            // Question Analytics Section (Análise de Erros por Questão)
            item {
                Text(
                    text = "Análise de Dificuldade por Questão",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (provas.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Nenhuma prova cadastrada para análise.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Selector for exam
                            ExposedDropdownMenuBox(
                                expanded = provaAnalyticsDropdownExpanded,
                                onExpandedChange = { provaAnalyticsDropdownExpanded = !provaAnalyticsDropdownExpanded }
                            ) {
                                val current = selectedAnalyticsProva ?: provas.firstOrNull()
                                OutlinedTextField(
                                    value = current?.let { "${it.nome} (${it.disciplina})" } ?: "Selecione a Prova",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Selecionar Prova para Diagnóstico") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provaAnalyticsDropdownExpanded) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor()
                                )

                                ExposedDropdownMenu(
                                    expanded = provaAnalyticsDropdownExpanded,
                                    onDismissRequest = { provaAnalyticsDropdownExpanded = false }
                                ) {
                                    provas.forEach { p ->
                                        DropdownMenuItem(
                                            text = { Text("${p.nome} — ${p.disciplina}") },
                                            onClick = {
                                                selectedAnalyticsProva = p
                                                provaAnalyticsDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            val activeProva = selectedAnalyticsProva ?: provas.firstOrNull()
                            if (activeProva != null) {
                                val examStats = viewModel.computeExamQuestionAnalysis(activeProva, resultados)
                                val examResults = resultados.filter { it.provaId == activeProva.id }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Total de avaliações: ${examResults.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (examResults.isNotEmpty()) {
                                        TextButton(
                                            onClick = {
                                                val turma = turmas.find { it.id == activeProva.turmaId }
                                                val intent = ReportExporter.exportExamAnalyticsCsv(
                                                    context = context,
                                                    prova = activeProva,
                                                    turma = turma,
                                                    resultados = examResults
                                                )
                                                if (intent != null) context.startActivity(intent)
                                                else viewModel.showMessage("Erro ao exportar análise.")
                                            }
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Exportar CSV", fontSize = 12.sp)
                                        }
                                    }
                                }

                                if (examResults.isEmpty()) {
                                    Text(
                                        text = "Nenhuma folha corrigida para esta prova ainda.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        examStats.forEach { qStat ->
                                            val isHard = qStat.acertosPct < 50.0

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (isHard) IfErrorContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = "Q${qStat.numero.toString().padStart(2, '0')}:",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp
                                                    )
                                                    Text(
                                                        text = "Gabarito: [${qStat.respostaGabarito}]",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (isHard) {
                                                        Text(
                                                            text = "⚠️ Alta taxa de erro",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                color = IfError,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        )
                                                    }
                                                }

                                                Text(
                                                    text = "${String.format(Locale.US, "%.0f", qStat.acertosPct)}% acertos",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (qStat.acertosPct >= 60.0) IfSuccess else IfError
                                                    )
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
}

@Composable
fun AdminModuleCard(
    title: String,
    description: String,
    countBadge: String,
    icon: ImageVector,
    iconTint: Color,
    primaryActionText: String,
    onPrimaryAction: () -> Unit,
    onCardClick: () -> Unit
) {
    Card(
        onClick = onCardClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier.fillMaxWidth()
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
                            .background(iconTint.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                text = countBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                FilledTonalButton(
                    onClick = onPrimaryAction,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(text = primaryActionText, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
    }
}
