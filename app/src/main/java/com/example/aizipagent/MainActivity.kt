package com.example.aizipagent

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } catch (_: Exception) { }
            }
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF7B61FF),
                    onPrimary = Color.White,
                    background = Color(0xFF0A0E1A),
                    surface = Color(0xFF141826)
                )
            ) {
                LiquidGlassChatScreen()
            }
        }
    }
}

@Composable
fun LiquidGlassChatScreen(vm: ChatViewModel = viewModel()) {
    val context = LocalContext.current
    val messages by vm.messages.collectAsState()
    val loading by vm.loading.collectAsState()
    var input by remember { mutableStateOf("") }
    var attachedFile by remember { mutableStateOf<File?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            attachedFile = copyUriToTemp(context, it)
        }
    }

    // Background gradient "liquid"
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0B1020),
                        Color(0xFF1A1035),
                        Color(0xFF0D1B2A),
                        Color(0xFF2A0F3D)
                    )
                )
            )
    ) {
        // Orbs dekoratif (blur)
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopStart)
                .offset((-80).dp, (-60).dp)
                .blur(80.dp)
                .background(Color(0xFF7B61FF).copy(alpha = 0.5f), RoundedCornerShape(50))
        )
        Box(
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.BottomEnd)
                .offset(60.dp, 80.dp)
                .blur(90.dp)
                .background(Color(0xFF00E5FF).copy(alpha = 0.4f), RoundedCornerShape(50))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header glass
            GlassBar {
                Text(
                    "AI ZIP Agent",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(12.dp))

            // Chat list
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        GlassBubble(isUser = isUser) {
                            if (msg.fileName != null) {
                                Text(
                                    "📎 ${msg.fileName}",
                                    color = Color(0xFFB5A8FF),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(
                                msg.content,
                                color = Color.White.copy(alpha = 0.95f),
                                fontSize = 14.sp
                            )
                            if (msg.isZipResult && msg.filePath != null) {
                                Spacer(Modifier.height(8.dp))
                                GlassButton(
                                    onClick = {
                                        val file = File(msg.filePath)
                                        try {
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file
                                            )
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/zip"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(send, "Simpan / bagikan ZIP"))
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Gagal membuka ZIP: ${e.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                ) {
                                    Text("⬇️ Simpan / Bagikan ZIP", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            if (loading) {
                Text(
                    "AI sedang berpikir...",
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(4.dp)
                )
            }

            if (attachedFile != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "📎 ${attachedFile!!.name}",
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Hapus",
                        color = Color(0xFFFF6B8A),
                        modifier = Modifier.clickable { attachedFile = null }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Input glass
            GlassBar {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "📎",
                        fontSize = 20.sp,
                        modifier = Modifier
                            .clickable { picker.launch("*/*") }
                            .padding(8.dp)
                    )
                    BasicTextFieldGlass(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = "Ketik perintah..."
                    )
                    Spacer(Modifier.width(8.dp))
                    GlassButton(onClick = {
                        if (input.isNotBlank() || attachedFile != null) {
                            vm.send(input, attachedFile)
                            input = ""
                            attachedFile = null
                        }
                    }) {
                        Text("Kirim", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun GlassBar(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.15f),
                        Color.White.copy(alpha = 0.05f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.4f),
                        Color.White.copy(alpha = 0.05f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        content()
    }
}

@Composable
fun GlassBubble(isUser: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val bg = if (isUser) {
        Brush.linearGradient(
            listOf(
                Color(0xFF7B61FF).copy(alpha = 0.55f),
                Color(0xFF5A4FFF).copy(alpha = 0.35f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    }

    Column(
        modifier = Modifier
            .widthIn(max = 300.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.5f),
                        Color.White.copy(alpha = 0.05f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(12.dp),
        content = content
    )
}

@Composable
fun GlassButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF7B61FF).copy(alpha = 0.8f),
                        Color(0xFF00E5FF).copy(alpha = 0.5f)
                    )
                )
            )
            .border(
                1.dp,
                Color.White.copy(alpha = 0.4f),
                RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        content()
    }
}

@Composable
fun BasicTextFieldGlass(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = ""
) {
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(
            color = Color.White,
            fontSize = 14.sp
        ),
        modifier = modifier,
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 14.sp
                    )
                }
                inner()
            }
        }
    )
}

fun copyUriToTemp(context: Context, uri: Uri): File {
    val name = "upload_${System.currentTimeMillis()}"
    val temp = File(context.cacheDir, name)
    context.contentResolver.openInputStream(uri)?.use { input ->
        temp.outputStream().use { output -> input.copyTo(output) }
    }
    return temp
}
