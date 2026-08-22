package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.Aluno
import com.example.data.entity.Prova
import com.example.data.entity.Resultado
import com.example.data.entity.Turma
import com.example.omr.OmrScannerEngine
import com.example.sheet.AnswerSheetGenerator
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
fun ProvasScreen(
    viewModel: IfCheckViewModel,
    provas: List<Prova>,
    turmas: List<Turma>,
    resultados: List<Resultado>,
    onOpenCreateProva: () -> Unit,
    onEditProva: (Prova) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var provaToDelete by remember { mutableStateOf<Prova?>(null) }
    var provaImpactCount by remember { mutableIntStateOf(0) }
    var provaForGabaritoEdit by remember { mutableStateOf<Prova?>(null) }

    Scaffold(
        topBar = {
            IfTopAppBar(
                title = "Provas",
                subtitle = "${provas.size} provas criadas",
                actions = {
                    IconButton(
                        onClick = onOpenCreateProva,
                        modifier = Modifier.testTag("add_prova_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Criar prova",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (provas.isNotEmpty()) {
                FloatingActionButton(
                    onClick = onOpenCreateProva,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_create_prova")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Criar prova")
                }
            }
        }
    ) { innerPadding ->
        if (provas.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.Assignment,
                title = "Nenhuma prova criada.",
                description = "Você ainda não criou nenhuma prova. Configure o número de questões, alternativas e cadastre o gabarito.",
                buttonText = "+ Criar prova",
                onButtonClick = onOpenCreateProva,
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
                items(provas, key = { it.id }) { prova ->
                    val turma = turmas.find { it.id == prova.turmaId }
                    val provaResults = resultados.filter { it.provaId == prova.id }

                    ProvaCard(
                        prova = prova,
                        turmaNome = turma?.nome ?: "Geral (Todas as turmas)",
                        resultsCount = provaResults.size,
                        hasGabarito = prova.gabarito.isNotBlank(),
                        onClick = { viewModel.openProvaDetail(prova) },
                        onEdit = { onEditProva(prova) },
                        onEditGabarito = { provaForGabaritoEdit = prova },
                        onDuplicate = { viewModel.duplicateProva(prova) },
                        onGenerateSheets = { viewModel.openSheetViewer(prova) },
                        onViewResults = {
                            viewModel.navigateTo(AppScreen.RESULTADOS)
                        },
                        onDelete = {
                            coroutineScope.launch {
                                val impact = viewModel.getProvaImpact(prova.id)
                                provaImpactCount = impact
                                provaToDelete = prova
                            }
                        }
                    )
                }
            }
        }
    }

    // Delete confirmation dialog
    if (provaToDelete != null) {
        val warnings = mutableListOf<String>()
        if (provaToDelete?.gabarito?.isNotBlank() == true) warnings.add("Gabarito oficial cadastrado.")
        warnings.add("Folhas de respostas geradas para esta prova.")
        if (provaImpactCount > 0) warnings.add("$provaImpactCount resultado(s) de provas corrigidas.")

        ConfirmActionDialog(
            show = true,
            title = "Excluir Prova",
            message = "Tem certeza que deseja excluir a prova '${provaToDelete?.nome}'?",
            confirmButtonText = "Excluir Prova",
            isDestructive = true,
            warningDetails = warnings,
            onConfirm = {
                provaToDelete?.let { viewModel.deleteProva(it) }
                provaToDelete = null
            },
            onDismiss = { provaToDelete = null }
        )
    }

    // Edit Gabarito Dialog
    if (provaForGabaritoEdit != null) {
        EditGabaritoDialog(
            prova = provaForGabaritoEdit!!,
            onDismiss = { provaForGabaritoEdit = null },
            onSave = { newGabarito ->
                viewModel.updateGabarito(provaForGabaritoEdit!!.id, newGabarito)
                provaForGabaritoEdit = null
            }
        )
    }
}

@Composable
fun ProvaCard(
    prova: Prova,
    turmaNome: String,
    resultsCount: Int,
    hasGabarito: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onEditGabarito: () -> Unit,
    onDuplicate: () -> Unit,
    onGenerateSheets: () -> Unit,
    onViewResults: () -> Unit,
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
            .testTag("prova_card_${prova.id}")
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
                            .background(Color(0xFFFEF3C7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assignment,
                            contentDescription = null,
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = prova.nome,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${prova.disciplina} • $turmaNome",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("prova_menu_button_${prova.id}")
                    ) {
                        Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Opções")
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Editar informações") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Editar gabarito") },
                            leadingIcon = { Icon(Icons.Default.FactCheck, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEditGabarito()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Gerar folhas de resposta") },
                            leadingIcon = { Icon(Icons.Default.Print, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onGenerateSheets()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicar prova") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ver resultados") },
                            leadingIcon = { Icon(Icons.Default.Assessment, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onViewResults()
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Excluir prova", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Specs row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "${prova.qtdQuestoes} Questões (${prova.tipoAlternativas})",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                    )
                }

                Surface(
                    color = if (hasGabarito) IfSuccessContainer else IfWarningContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (hasGabarito) "Gabarito Ativo" else "Sem Gabarito",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (hasGabarito) IfSuccess else IfWarning
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrEditProvaDialog(
    provaToEdit: Prova? = null,
    turmas: List<Turma>,
    preselectedTurmaId: Long? = null,
    existingResultsCount: Int = 0,
    onDismiss: () -> Unit,
    onSave: (nome: String, disciplina: String, descricao: String, turmaId: Long?, qtdQuestoes: Int, tipoAlternativas: String) -> Unit
) {
    var nome by remember { mutableStateOf(provaToEdit?.nome ?: "") }
    var disciplina by remember { mutableStateOf(provaToEdit?.disciplina ?: "") }
    var descricao by remember { mutableStateOf(provaToEdit?.descricao ?: "") }
    var selectedTurmaId by remember { mutableStateOf(provaToEdit?.turmaId ?: preselectedTurmaId) }
    var qtdQuestoes by remember { mutableIntStateOf(provaToEdit?.qtdQuestoes ?: 10) }
    var tipoAlternativas by remember { mutableStateOf(provaToEdit?.tipoAlternativas ?: "A-E") }

    var turmaDropdownExpanded by remember { mutableStateOf(false) }
    var tipoDropdownExpanded by remember { mutableStateOf(false) }

    val tipos = listOf("A-B", "A-C", "A-D", "A-E")
    val isFormValid = nome.isNotBlank() && disciplina.isNotBlank() && qtdQuestoes in 1..50

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (provaToEdit == null) "Criar Prova" else "Editar Prova",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text("Nome da prova *") },
                    placeholder = { Text("Ex: Avaliação Bimestral 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_prova_nome")
                )

                OutlinedTextField(
                    value = disciplina,
                    onValueChange = { disciplina = it },
                    label = { Text("Disciplina *") },
                    placeholder = { Text("Ex: Matemática, Física, Português...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_prova_disciplina")
                )

                // Turma dropdown
                ExposedDropdownMenuBox(
                    expanded = turmaDropdownExpanded,
                    onExpandedChange = { turmaDropdownExpanded = !turmaDropdownExpanded }
                ) {
                    val currentTurma = turmas.find { it.id == selectedTurmaId }
                    OutlinedTextField(
                        value = currentTurma?.nome ?: "Geral (Todas as turmas)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Turma") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = turmaDropdownExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = turmaDropdownExpanded,
                        onDismissRequest = { turmaDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Geral (Todas as turmas)") },
                            onClick = {
                                selectedTurmaId = null
                                turmaDropdownExpanded = false
                            }
                        )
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Qtd Questoes counter
                    OutlinedTextField(
                        value = qtdQuestoes.toString(),
                        onValueChange = {
                            val num = it.toIntOrNull()
                            if (num != null && num in 1..50) qtdQuestoes = num
                        },
                        label = { Text("Qtd Questões") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_prova_qtd_questoes")
                    )

                    // Tipo Alternativas dropdown
                    ExposedDropdownMenuBox(
                        expanded = tipoDropdownExpanded,
                        onExpandedChange = { tipoDropdownExpanded = !tipoDropdownExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = tipoAlternativas,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Alternativas") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tipoDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )

                        ExposedDropdownMenu(
                            expanded = tipoDropdownExpanded,
                            onDismissRequest = { tipoDropdownExpanded = false }
                        ) {
                            tipos.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t) },
                                    onClick = {
                                        tipoAlternativas = t
                                        tipoDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = { Text("Descrição (opcional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (existingResultsCount > 0 && provaToEdit != null && qtdQuestoes < provaToEdit.qtdQuestoes) {
                    Text(
                        text = "Aviso: Diminuir a quantidade de questões poderá alterar resultados já corrigidos ($existingResultsCount).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isFormValid) {
                        onSave(nome, disciplina, descricao, selectedTurmaId, qtdQuestoes, tipoAlternativas)
                        onDismiss()
                    }
                },
                enabled = isFormValid,
                modifier = Modifier.testTag("save_prova_button")
            ) {
                Text(if (provaToEdit == null) "Criar Prova" else "Salvar")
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

@Composable
fun EditGabaritoDialog(
    prova: Prova,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val total = prova.qtdQuestoes
    val alternatives = OmrScannerEngine.getAlternativesList(prova.tipoAlternativas)
    val parsedInitial = remember(prova) {
        OmrScannerEngine.parseGabarito(prova.gabarito, total).toMutableStateList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Cadastrar Gabarito — ${prova.nome}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                Text(
                    text = "Selecione a resposta correta para cada questão ($total questões):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(total) { idx ->
                        val currentAnswer = if (idx < parsedInitial.size) parsedInitial[idx] else ""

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
                                text = "Questão ${(idx + 1).toString().padStart(2, '0')}:",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.width(90.dp)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                alternatives.forEach { alt ->
                                    val isSelected = currentAnswer == alt
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                            )
                                            .border(
                                                1.5.dp,
                                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                CircleShape
                                            )
                                            .clickable {
                                                while (parsedInitial.size <= idx) {
                                                    parsedInitial.add("")
                                                }
                                                parsedInitial[idx] = alt
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = alt,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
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
                    val formatted = OmrScannerEngine.formatGabarito(parsedInitial)
                    onSave(formatted)
                },
                modifier = Modifier.testTag("save_gabarito_button")
            ) {
                Text("Salvar Gabarito")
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
fun SheetViewerScreen(
    viewModel: IfCheckViewModel,
    prova: Prova,
    turmas: List<Turma>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val turma = turmas.find { it.id == prova.turmaId }
    val sheetBitmap = remember(prova, turma) {
        AnswerSheetGenerator.generateSheetBitmap(prova, turma)
    }

    Scaffold(
        topBar = {
            IfTopAppBar(
                title = "Folha de Respostas OMR",
                subtitle = prova.nome,
                showBackButton = true,
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = {
                            val intent = AnswerSheetGenerator.shareSheetImage(context, prova, turma)
                            if (intent != null) context.startActivity(intent)
                            else viewModel.showMessage("Erro ao gerar folha para impressão.")
                        },
                        modifier = Modifier.testTag("share_sheet_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Imprimir / Compartilhar")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            val intent = AnswerSheetGenerator.shareSheetImage(context, prova, turma)
                            if (intent != null) context.startActivity(intent)
                            else viewModel.showMessage("Erro ao compartilhar.")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Imprimir / Compartilhar Folha (PDF/PNG)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            bitmap = sheetBitmap.asImageBitmap(),
                            contentDescription = "Folha de Respostas OMR",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                }
            }
        }
    }
}
