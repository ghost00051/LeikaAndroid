package ru.checktheplants.leika.ui.legal

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import ru.checktheplants.leika.R
import ru.checktheplants.leika.ui.components.LocalHaptics


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocsScreen(docId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val doc = remember(docId) { LegalDocs.byId(docId) }
    val haptics = LocalHaptics.current

    var textMode by rememberSaveable(doc.id) { mutableStateOf(false) }
    var zoom by rememberSaveable(doc.id) { mutableIntStateOf(1) }
    val lines by produceState<List<String>?>(null, doc.id) {
        value = withContext(Dispatchers.IO) {
            context.assets.open(doc.assetPath.removeSuffix(".pdf") + ".txt")
                .bufferedReader().use { it.readLines() }
        }
    }

    val pages by produceState<List<ImageBitmap>?>(initialValue = null, key1 = doc.id) {
        value = withContext(Dispatchers.IO) {
            renderPdf(context.applicationContext, doc.assetPath)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    haptics?.tick()
                    textMode = !textMode
                }) {
                    Text(if (textMode) "PDF" else "Текст")
                }
                if (!textMode) {
                    TextButton(
                        onClick = {
                            haptics?.click()
                            zoom--
                        }, enabled = zoom > 1,
                        modifier = Modifier.semantics { contentDescription = "Уменьшить" }
                    ) { Text("−") }
                    Text("${zoom * 100}%")
                    TextButton(
                        onClick = {
                            haptics?.click()
                            zoom++
                        }, enabled = zoom < 3,
                        modifier = Modifier.semantics { contentDescription = "Увеличить" }
                    ) { Text("+") }
                }
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = doc.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        haptics?.click()
                        onBack()
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = "Назад"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        if (textMode) {
            val text = lines.orEmpty()
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp)
            ) {
                items(text.size) { index ->
                    Text(text[index], style = MaterialTheme.typography.bodyLarge)
                }
            }
            return@Scaffold
        }
        val current = pages
        when {
            current == null -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            current.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Не удалось открыть документ. Попробуйте позже.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            else -> BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
                val pageWidth = maxWidth * zoom
                LazyColumn(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).width(pageWidth),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    itemsIndexed(current) { index, page ->
                        Image(
                            bitmap = page,
                            contentDescription = "Страница ${index + 1}",
                            modifier = Modifier.fillMaxWidth(),
                            contentScale = ContentScale.FillWidth
                        )
                    }
                }
            }
        }
    }
}

private fun renderPdf(context: Context, assetPath: String): List<ImageBitmap> = runCatching {
    val cacheFile = File(context.cacheDir, assetPath.substringAfterLast('/'))
    if (!cacheFile.exists() || cacheFile.length() == 0L) {
        context.assets.open(assetPath).use { input ->
            cacheFile.outputStream().use { output -> input.copyTo(output) }
        }
    }

    val descriptor = ParcelFileDescriptor.open(cacheFile, ParcelFileDescriptor.MODE_READ_ONLY)
    try {
        val renderer = PdfRenderer(descriptor)
        try {
            val metrics = context.resources.displayMetrics
            val targetWidth = (metrics.widthPixels - 32 * metrics.density)
                .toInt()
                .coerceIn(1280, 1600)

            val result = ArrayList<ImageBitmap>(renderer.pageCount)
            for (index in 0 until renderer.pageCount) {
                val page = renderer.openPage(index)
                try {
                    val height = (targetWidth * page.height.toFloat() / page.width.toFloat())
                        .toInt()
                        .coerceAtLeast(1)
                    val bitmap = createBitmap(targetWidth, height)
                    bitmap.eraseColor(android.graphics.Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    result.add(bitmap.asImageBitmap())
                } finally {
                    page.close()
                }
            }
            result
        } finally {
            renderer.close()
        }
    } finally {
        descriptor.close()
    }
}.getOrDefault(emptyList())
