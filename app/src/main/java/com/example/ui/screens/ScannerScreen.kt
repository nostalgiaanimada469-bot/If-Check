package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.entity.Aluno
import com.example.data.entity.Prova
import com.example.data.entity.Turma
import com.example.omr.CameraGuideStatus
import com.example.omr.OmrScanOutput
import com.example.omr.OmrScannerEngine
import com.example.ui.components.EmptyStateView
import com.example.ui.components.IfTopAppBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.IfCheckViewModel
import java.io.InputStream
import java.util.Locale
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    viewModel: IfCheckViewModel,
    provas: List<Prova>,
    alunos: List<Aluno>,
    turmas: List<Turma>,
    onOpenAddAluno: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    // Selected Prova & Aluno for the scan
    var selectedProva by remember { mutableStateOf(provas.firstOrNull()) }
    var selectedAluno by remember { mutableStateOf<Aluno?>(null) }
    var provaDropdownExpanded by remember { mutableStateOf(false) }
    var alunoDropdownExpanded by remember { mutableStateOf(false) }

    val scanOutput by viewModel.scanOutput.collectAsState()
    val isAnalyzing by viewModel.isAnalyzing.collectAsState()
    val cameraGuideStatus by viewModel.scannerCameraGuide.collectAsState()

    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    var showManualEditDialog by remember { mutableStateOf(false) }
    var showStudentNotFoundDialog by remember { mutableStateOf(false) }

    // Gallery Picker launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && selectedProva != null) {
            try {
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    viewModel.processBitmapScan(bitmap, selectedProva!!, selectedAluno)
                }
            } catch (e: Exception) {
                viewModel.showMessage("Erro ao ler imagem da galeria.")
            }
        }
    }

    Scaffold(
        topBar = {
            IfTopAppBar(
                title = "Escanear Folha de Prova",
                subtitle = selectedProva?.let { "${it.nome} • ${it.qtdQuestoes} questões" } ?: "Selecione uma prova",
                showBackButton = true,
                onBackClick = {
                    viewModel.clearScanData()
                    onBack()
                }
            )
        }
    ) { innerPadding ->
        if (provas.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.AssignmentLate,
                title = "Nenhuma prova disponível para escanear.",
                description = "Você precisa cadastrar uma prova e seu gabarito antes de realizar a correção óptica.",
                buttonText = "+ Criar Prova",
                onButtonClick = { viewModel.navigateTo(AppScreen.PROVAS) },
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Top Configuration Row (Select Prova & Aluno)
                Surface(
                    tonalElevation = 2.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Prova Selector
                        ExposedDropdownMenuBox(
                            expanded = provaDropdownExpanded,
                            onExpandedChange = { provaDropdownExpanded = !provaDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedProva?.let { "${it.nome} (${it.disciplina})" } ?: "Selecione a Prova *",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Prova a Corrigir *") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provaDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                                    .testTag("scan_prova_selector")
                            )

                            ExposedDropdownMenu(
                                expanded = provaDropdownExpanded,
                                onDismissRequest = { provaDropdownExpanded = false }
                            ) {
                                provas.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text("${p.nome} — ${p.disciplina} (${p.qtdQuestoes} Qs)") },
                                        onClick = {
                                            selectedProva = p
                                            provaDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Aluno Selector
                        val filteredAlunos = remember(selectedProva, alunos) {
                            if (selectedProva?.turmaId != null) {
                                alunos.filter { it.turmaId == selectedProva?.turmaId }
                            } else {
                                alunos
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = alunoDropdownExpanded,
                            onExpandedChange = { alunoDropdownExpanded = !alunoDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedAluno?.let { "${it.nome} (Matrícula: ${it.matricula})" } ?: "Aluno não identificado (Selecionar)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Identificação do Aluno") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = alunoDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                                    .testTag("scan_aluno_selector")
                            )

                            ExposedDropdownMenu(
                                expanded = alunoDropdownExpanded,
                                onDismissRequest = { alunoDropdownExpanded = false }
                            ) {
                                if (filteredAlunos.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Nenhum aluno nesta turma. Toque para cadastrar.") },
                                        onClick = {
                                            alunoDropdownExpanded = false
                                            onOpenAddAluno()
                                        }
                                    )
                                } else {
                                    filteredAlunos.forEach { a ->
                                        DropdownMenuItem(
                                            text = { Text("${a.nome} — Matrícula: ${a.matricula}") },
                                            onClick = {
                                                selectedAluno = a
                                                alunoDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // If scan output is ready, show Verification & Results card
                if (scanOutput != null && selectedProva != null) {
                    val output = scanOutput!!
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (output.nota >= 6.0) IfSuccessContainer.copy(alpha = 0.3f) else IfErrorContainer.copy(alpha = 0.3f)
                                ),
                                border = CardDefaults.outlinedCardBorder()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = selectedAluno?.nome ?: "Aluno a Confirmar",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "Matrícula: ${selectedAluno?.matricula ?: "Não selecionada"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Surface(
                                            color = if (output.nota >= 6.0) IfSuccessContainer else IfErrorContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "NOTA: ${String.format(Locale.US, "%.1f", output.nota)}",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (output.nota >= 6.0) IfSuccess else IfError
                                                ),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Metrics counters
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = "✅ ${output.acertos} Acertos", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text(text = "❌ ${output.erros} Erros", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text(text = "⬜ ${output.emBranco} Em branco", fontSize = 13.sp)
                                        Text(text = "⚠️ ${output.invalidas} Inválidas", fontSize = 13.sp)
                                    }
                                }
                            }
                        }

                        // Question by Question detected breakdown
                        item {
                            Text(
                                text = "Respostas Detectadas & Confiança OMR",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        itemsIndexed(output.questoes) { idx, q ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = CardDefaults.outlinedCardBorder(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Q${(idx + 1).toString().padStart(2, '0')}:",
                                            fontWeight = FontWeight.Bold
                                        )

                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "Marcada: [${q.respostaAluno}]",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        Text(
                                            text = "Gabarito: [${q.respostaCorreta}]",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${q.confianca}%",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (q.confianca >= 80) IfSuccess else IfWarning,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )

                                        Text(text = q.status.emoji)
                                    }
                                }
                            }
                        }

                        // Actions
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        if (selectedAluno == null) {
                                            showStudentNotFoundDialog = true
                                        } else {
                                            viewModel.setScanSelectedAluno(selectedAluno)
                                            viewModel.setScanSelectedProva(selectedProva)
                                            viewModel.saveCurrentScanResult()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IfEmeraldPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("save_scan_result_button")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Salvar Resultado da Prova", fontWeight = FontWeight.Bold)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showManualEditDialog = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Editar Respostas")
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.clearScanData() },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Escanear Outra")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Camera / Scanning Viewport
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                    ) {
                        if (hasCameraPermission) {
                            AndroidView(
                                factory = { ctx ->
                                    val previewView = PreviewView(ctx)
                                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                    cameraProviderFuture.addListener({
                                        val cameraProvider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.setSurfaceProvider(previewView.surfaceProvider)
                                        }

                                        val capture = ImageCapture.Builder()
                                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                            .build()
                                        imageCapture = capture

                                        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                                        try {
                                            cameraProvider.unbindAll()
                                            cameraProvider.bindToLifecycle(
                                                lifecycleOwner,
                                                cameraSelector,
                                                preview,
                                                capture
                                            )
                                        } catch (e: Exception) {
                                            // Handle bind failure gracefully
                                        }
                                    }, ContextCompat.getMainExecutor(ctx))
                                    previewView
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            // Request Permission State
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Permissão da Câmera Necessária",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "O IF Check precisa de acesso à câmera para fazer a leitura e correção óptica das folhas de respostas.",
                                    color = Color.LightGray,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    colors = ButtonDefaults.buttonColors(containerColor = IfEmeraldLight)
                                ) {
                                    Text("Conceder Permissão", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Alignment Overlay (Brackets & Guide Box)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height

                            val rectLeft = w * 0.10f
                            val rectTop = h * 0.15f
                            val rectRight = w * 0.90f
                            val rectBottom = h * 0.75f
                            val rectWidth = rectRight - rectLeft
                            val rectHeight = rectBottom - rectTop

                            // Semi-transparent darkened background around guide box
                            drawRect(
                                color = Color.Black.copy(alpha = 0.45f)
                            )

                            // Clear guide area border
                            drawRoundRect(
                                color = Color(0xFF10B981),
                                topLeft = Offset(rectLeft, rectTop),
                                size = Size(rectWidth, rectHeight),
                                style = Stroke(
                                    width = 3.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 15f))
                                )
                            )

                            // 4 Corner Alignment Target Brackets
                            val cornerLen = 36.dp.toPx()
                            val cornerStroke = 5.dp.toPx()
                            val bracketColor = Color(0xFF34D399)

                            // Top-Left
                            drawLine(bracketColor, Offset(rectLeft, rectTop), Offset(rectLeft + cornerLen, rectTop), cornerStroke)
                            drawLine(bracketColor, Offset(rectLeft, rectTop), Offset(rectLeft, rectTop + cornerLen), cornerStroke)

                            // Top-Right
                            drawLine(bracketColor, Offset(rectRight, rectTop), Offset(rectRight - cornerLen, rectTop), cornerStroke)
                            drawLine(bracketColor, Offset(rectRight, rectTop), Offset(rectRight, rectTop + cornerLen), cornerStroke)

                            // Bottom-Left
                            drawLine(bracketColor, Offset(rectLeft, rectBottom), Offset(rectLeft + cornerLen, rectBottom), cornerStroke)
                            drawLine(bracketColor, Offset(rectLeft, rectBottom), Offset(rectLeft, rectBottom - cornerLen), cornerStroke)

                            // Bottom-Right
                            drawLine(bracketColor, Offset(rectRight, rectBottom), Offset(rectRight - cornerLen, rectBottom), cornerStroke)
                            drawLine(bracketColor, Offset(rectRight, rectBottom), Offset(rectRight, rectBottom - cornerLen), cornerStroke)
                        }

                        // Guidance Feedback Banner at the top of viewfinder
                        Surface(
                            color = Color.Black.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 24.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = cameraGuideStatus.icon,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = cameraGuideStatus.instruction,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        // Bottom Viewport Controls
                        Surface(
                            color = Color.Black.copy(alpha = 0.85f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Gallery upload button
                                    IconButton(
                                        onClick = { galleryLauncher.launch("image/*") },
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.2f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PhotoLibrary,
                                            contentDescription = "Carregar da galeria",
                                            tint = Color.White
                                        )
                                    }

                                    // Main Camera Shutter Button
                                    Box(
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .border(4.dp, Color(0xFF10B981), CircleShape)
                                            .clickable {
                                                if (selectedProva == null) {
                                                    viewModel.showMessage("Selecione uma prova primeiro.")
                                                    return@clickable
                                                }

                                                val capture = imageCapture
                                                if (capture != null) {
                                                    capture.takePicture(
                                                        ContextCompat.getMainExecutor(context),
                                                        object : ImageCapture.OnImageCapturedCallback() {
                                                            override fun onCaptureSuccess(image: ImageProxy) {
                                                                val buffer = image.planes[0].buffer
                                                                val bytes = ByteArray(buffer.remaining())
                                                                buffer.get(bytes)
                                                                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                                                image.close()
                                                                if (bitmap != null) {
                                                                    viewModel.processBitmapScan(bitmap, selectedProva!!, selectedAluno)
                                                                }
                                                            }

                                                            override fun onError(exception: ImageCaptureException) {
                                                                viewModel.showMessage("Erro ao capturar foto: ${exception.message}")
                                                            }
                                                        }
                                                    )
                                                } else {
                                                    // Fallback simulated scan if camera not active
                                                    viewModel.processSimulatedScan(selectedProva!!, selectedAluno)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = "Capturar",
                                            tint = Color(0xFF0D5C46),
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }

                                    // Interactive Simulated Scan Trigger (Ensures 100% testability in emulator)
                                    IconButton(
                                        onClick = {
                                            if (selectedProva != null) {
                                                viewModel.processSimulatedScan(selectedProva!!, selectedAluno)
                                            } else {
                                                viewModel.showMessage("Selecione uma prova para simular leitura.")
                                            }
                                        },
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.2f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoFixHigh,
                                            contentDescription = "Simular Leitura OMR",
                                            tint = Color(0xFF34D399)
                                        )
                                    }
                                }

                                Text(
                                    text = "Toque no botão central para capturar ou use a varinha para teste",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.LightGray
                                )
                            }
                        }

                        if (isAnalyzing) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = Color(0xFF10B981))
                                    Text(
                                        text = "Processando gabarito óptico...",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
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

    // Student Not Found Dialog
    if (showStudentNotFoundDialog) {
        AlertDialog(
            onDismissRequest = { showStudentNotFoundDialog = false },
            icon = { Icon(Icons.Default.PersonSearch, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Aluno Não Identificado", fontWeight = FontWeight.Bold) },
            text = {
                Text("Selecione um aluno cadastrado ou adicione um novo aluno antes de salvar o resultado.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStudentNotFoundDialog = false
                        onOpenAddAluno()
                    }
                ) {
                    Text("Cadastrar Aluno")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showStudentNotFoundDialog = false
                        alunoDropdownExpanded = true
                    }
                ) {
                    Text("Selecionar Existente")
                }
            }
        )
    }

    // Manual Edit Answers Dialog
    if (showManualEditDialog && scanOutput != null && selectedProva != null) {
        val output = scanOutput!!
        val prova = selectedProva!!
        val alternatives = OmrScannerEngine.getAlternativesList(prova.tipoAlternativas)
        val editedAnswers = remember(output) {
            output.questoes.map { it.respostaAluno }.toMutableStateList()
        }

        AlertDialog(
            onDismissRequest = { showManualEditDialog = false },
            title = { Text("Editar Respostas Detectadas", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                ) {
                    Text("Corrija manualmente qualquer alternativa lida incorretamente:", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(editedAnswers) { idx, curAns ->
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
                                        val isSel = curAns == alt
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
                                                .clickable { editedAnswers[idx] = alt },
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
                        val reevaluated = OmrScannerEngine.evaluateAnswers(
                            prova = prova,
                            studentAnswers = editedAnswers.toList(),
                            confidences = List(editedAnswers.size) { 100 }
                        )
                        viewModel.setScanOutput(reevaluated)
                        showManualEditDialog = false
                    }
                ) {
                    Text("Aplicar Alterações")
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
