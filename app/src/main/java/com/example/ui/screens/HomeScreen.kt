package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.Aluno
import com.example.data.entity.Prova
import com.example.data.entity.Resultado
import com.example.data.entity.Turma
import com.example.ui.components.IfTopAppBar
import com.example.ui.components.MetricGridCard
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.IfCheckViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: IfCheckViewModel,
    turmas: List<Turma>,
    alunos: List<Aluno>,
    provas: List<Prova>,
    resultados: List<Resultado>,
    onOpenCreateTurma: () -> Unit,
    onOpenCreateAluno: () -> Unit,
    onOpenCreateProva: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    var showScannerWarningDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ProfessionalBackground,
        topBar = {
            IfTopAppBar(
                title = "IF Check",
                category = "SISTEMA DE GESTÃO",
                actions = {
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ProfessionalPrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Perfil",
                            tint = ProfessionalOnPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)
        ) {
            // 2x2 Metric Grid from Professional Polish design
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricGridCard(
                            title = "Turmas",
                            count = "${turmas.size}",
                            onClick = { viewModel.navigateTo(AppScreen.TURMAS) },
                            modifier = Modifier.weight(1f).testTag("metric_turmas")
                        )
                        MetricGridCard(
                            title = "Alunos",
                            count = "${alunos.size}",
                            onClick = { viewModel.navigateTo(AppScreen.ALUNOS) },
                            modifier = Modifier.weight(1f).testTag("metric_alunos")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricGridCard(
                            title = "Provas",
                            count = "${provas.size}",
                            onClick = { viewModel.navigateTo(AppScreen.PROVAS) },
                            modifier = Modifier.weight(1f).testTag("metric_provas")
                        )
                        MetricGridCard(
                            title = "Resultados",
                            count = "${resultados.size}",
                            onClick = { viewModel.navigateTo(AppScreen.RESULTADOS) },
                            modifier = Modifier.weight(1f).testTag("metric_resultados")
                        )
                    }
                }
            }

            // Action Buttons Section
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Primary Action: Criar Turma
                    Button(
                        onClick = onOpenCreateTurma,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ProfessionalPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("home_btn_criar_turma")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Criar Turma",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            )
                        )
                    }

                    // Secondary Action: Adicionar Aluno (Outlined)
                    OutlinedButton(
                        onClick = {
                            if (turmas.isEmpty()) {
                                viewModel.showMessage("É necessário criar uma turma antes de adicionar alunos.")
                            } else {
                                onOpenCreateAluno()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ProfessionalPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ProfessionalSurface,
                            contentColor = ProfessionalPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("home_btn_adicionar_aluno")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = null,
                            tint = ProfessionalPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Adicionar Aluno",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = ProfessionalPrimary
                            )
                        )
                    }

                    // Tonal Action: Escanear Prova
                    Button(
                        onClick = {
                            if (provas.isEmpty()) {
                                showScannerWarningDialog = true
                            } else {
                                viewModel.navigateTo(AppScreen.SCANNER)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ProfessionalPrimaryContainer,
                            contentColor = ProfessionalOnPrimaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("home_scanner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Escanear prova",
                            tint = ProfessionalOnPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Escanear Prova",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = ProfessionalOnPrimaryContainer
                            )
                        )
                    }
                }
            }

            // Section: Gerenciamento Rápido
            item {
                Text(
                    text = "Acesso Rápido",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = ProfessionalTextPrimary
                    ),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Turmas Card
            item {
                DashboardActionCard(
                    title = "Gerenciar Turmas",
                    countText = "${turmas.size} turmas cadastradas",
                    buttonText = "+ Turma",
                    icon = Icons.Default.Groups,
                    iconTint = ProfessionalPrimary,
                    onButtonClick = onOpenCreateTurma,
                    onCardClick = { viewModel.navigateTo(AppScreen.TURMAS) },
                    testTag = "card_turmas"
                )
            }

            // Provas Card
            item {
                DashboardActionCard(
                    title = "Gerenciar Provas",
                    countText = "${provas.size} provas criadas",
                    buttonText = "+ Prova",
                    icon = Icons.Default.Assignment,
                    iconTint = ProfessionalPrimary,
                    onButtonClick = onOpenCreateProva,
                    onCardClick = { viewModel.navigateTo(AppScreen.PROVAS) },
                    testTag = "card_provas"
                )
            }

            // Recent Corrections
            if (resultados.isNotEmpty()) {
                item {
                    Text(
                        text = "Últimas Provas Corrigidas",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = ProfessionalTextPrimary
                        ),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(resultados.take(4)) { resultado ->
                    val aluno = alunos.find { it.id == resultado.alunoId }
                    val prova = provas.find { it.id == resultado.provaId }
                    val turma = turmas.find { it.id == resultado.turmaId }

                    Card(
                        onClick = { viewModel.openResultadoDetail(resultado) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ProfessionalSurface),
                        border = BorderStroke(1.dp, ProfessionalBorder),
                        modifier = Modifier.fillMaxWidth()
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
                                    text = aluno?.nome ?: "Aluno desconhecido",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = ProfessionalTextPrimary
                                    )
                                )
                                Text(
                                    text = "${prova?.nome ?: "Prova"} • ${turma?.nome ?: "Turma"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ProfessionalTextSecondary
                                )
                                Text(
                                    text = dateFormat.format(Date(resultado.dataCorrecao)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ProfessionalTextMuted
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Surface(
                                    color = if (resultado.nota >= 6.0) IfSuccessContainer else IfErrorContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%.1f", resultado.nota),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (resultado.nota >= 6.0) IfSuccess else IfError
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${resultado.acertos}/${resultado.totalQuestoes} acertos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ProfessionalTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScannerWarningDialog) {
        AlertDialog(
            onDismissRequest = { showScannerWarningDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = ProfessionalPrimary
                )
            },
            title = {
                Text(
                    text = "Nenhuma Prova Criada",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = ProfessionalTextPrimary
                    )
                )
            },
            text = {
                Text(
                    text = "Para escanear e corrigir folhas de respostas, é necessário criar uma prova com gabarito primeiro.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ProfessionalTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showScannerWarningDialog = false
                        onOpenCreateProva()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProfessionalPrimary)
                ) {
                    Text("Criar Prova")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showScannerWarningDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ProfessionalBorder)
                ) {
                    Text("Entendi", color = ProfessionalTextSecondary)
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = ProfessionalSurface
        )
    }
}

@Composable
fun DashboardActionCard(
    title: String,
    countText: String,
    buttonText: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    onButtonClick: () -> Unit,
    onCardClick: () -> Unit,
    testTag: String
) {
    Card(
        onClick = onCardClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ProfessionalSurface),
        border = BorderStroke(1.dp, ProfessionalBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(ProfessionalPrimaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = ProfessionalOnPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = ProfessionalTextPrimary
                        )
                    )
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = ProfessionalTextSecondary
                        )
                    )
                }
            }

            if (buttonText != null) {
                FilledTonalButton(
                    onClick = onButtonClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ProfessionalPrimaryContainer,
                        contentColor = ProfessionalOnPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Text(
                        text = buttonText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = ProfessionalOnPrimaryContainer
                        )
                    )
                }
            }
        }
    }
}

