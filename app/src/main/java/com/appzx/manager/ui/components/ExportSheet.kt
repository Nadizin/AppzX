package com.appzx.manager.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appzx.manager.data.AdbCommandMode
import com.appzx.manager.data.AppCategory
import com.appzx.manager.data.AppListExporter
import com.appzx.manager.data.CsvDelimiter
import com.appzx.manager.data.ExportConfig
import com.appzx.manager.data.ExportField
import com.appzx.manager.data.ExportFormat
import com.appzx.manager.data.ExportMetadata
import com.appzx.manager.data.ExportResult
import com.appzx.manager.data.ExportScope
import com.appzx.manager.data.ExportSortOrder
import com.appzx.manager.data.InstalledAppInfo
import com.appzx.manager.data.MarkdownStyle
import com.appzx.manager.data.PdfTheme
import com.appzx.manager.data.SortOrder
import com.appzx.manager.ui.export.CreateExportDocumentContract
import com.appzx.manager.ui.export.CreateExportDocumentRequest
import com.appzx.manager.ui.export.ExportFileHelper
import com.appzx.manager.ui.export.ShareTextOutcome
import com.appzx.manager.ui.theme.color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PendingExportPayload(
    val result: ExportResult,
    val apps: List<InstalledAppInfo>,
    val config: ExportConfig,
    val metadata: ExportMetadata
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportSheet(
    allApps: List<InstalledAppInfo>,
    filteredApps: List<InstalledAppInfo>,
    currentSortOrder: SortOrder,
    config: ExportConfig,
    onUpdateConfig: ((ExportConfig) -> ExportConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAdvancedOptions by remember { mutableStateOf(false) }
    var pendingSavePayload by remember { mutableStateOf<PendingExportPayload?>(null) }

    val deviceLabel = remember { ExportFileHelper.deviceDisplayLabel() }

    val resolvedApps = remember(allApps, filteredApps, currentSortOrder, config) {
        AppListExporter.resolveApps(
            allApps = allApps,
            filteredApps = filteredApps,
            currentSortOrder = currentSortOrder,
            config = config
        )
    }

    val exportMetadata = remember(resolvedApps, config, deviceLabel) {
        ExportMetadata(
            generatedAtMs = System.currentTimeMillis(),
            deviceLabel = deviceLabel
        )
    }

    val exportResult = remember(resolvedApps, config, exportMetadata) {
        AppListExporter.export(
            apps = resolvedApps,
            config = config,
            metadata = exportMetadata
        )
    }

    val isPdf = config.format == ExportFormat.PDF
    val estimatedPdfPages = remember(resolvedApps.size, config.includeHeader, config.groupByCategory) {
        AppListExporter.estimatePdfPageCount(
            appCount = resolvedApps.size,
            includeHeader = config.includeHeader,
            groupByCategory = config.groupByCategory
        )
    }

    val previewText = remember(exportResult.content) {
        val lines = exportResult.content.lines()
        val maxLines = 12
        if (lines.size <= maxLines) {
            exportResult.content
        } else {
            lines.take(maxLines).joinToString("\n") + "\n... (+${lines.size - maxLines} linhas)"
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = CreateExportDocumentContract()
    ) { uri ->
        val payload = pendingSavePayload ?: PendingExportPayload(
            result = exportResult,
            apps = resolvedApps,
            config = config,
            metadata = exportMetadata
        )
        pendingSavePayload = null
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = ExportFileHelper.buildExportBytes(
                            result = payload.result,
                            apps = payload.apps,
                            config = payload.config,
                            metadata = payload.metadata
                        )
                        ExportFileHelper.writeBytesToUri(context, uri, bytes).getOrThrow()
                    }
                }
                if (saved.isSuccess) {
                    Toast.makeText(
                        context,
                        "Salvo: ${payload.result.fileName}",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        saved.exceptionOrNull()?.message ?: "Erro ao salvar arquivo.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val canExport = resolvedApps.isNotEmpty()
    val formatUsesFields = config.format in setOf(
        ExportFormat.TXT,
        ExportFormat.PDF,
        ExportFormat.MARKDOWN,
        ExportFormat.CSV,
        ExportFormat.JSON
    )
    val formatSupportsGrouping = config.format in setOf(
        ExportFormat.TXT,
        ExportFormat.PDF,
        ExportFormat.MARKDOWN,
        ExportFormat.PACKAGE_LIST,
        ExportFormat.ADB_COMMANDS
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Exportar lista",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isPdf) {
                            "${exportResult.appCount} apps · ~$estimatedPdfPages pág. (PDF A4)"
                        } else {
                            "${exportResult.appCount} apps · ${formatFileSize(exportResult.byteSize.toLong())}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = config.format.shortLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Scope selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "O que exportar",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(ExportScope.entries) { scopeOption ->
                        val isSelected = config.scope == scopeOption
                        FilterChip(
                            selected = isSelected,
                            onClick = { onUpdateConfig { it.copy(scope = scopeOption) } },
                            shape = RoundedCornerShape(12.dp),
                            label = {
                                Text(
                                    text = scopeOption.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outline,
                                selectedBorderColor = Color.Transparent
                            )
                        )
                    }
                }

                AnimatedVisibility(visible = config.scope == ExportScope.CUSTOM_CATEGORIES) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppCategory.entries.forEach { category ->
                            val isSelected = category in config.customCategories
                            val catColor = category.color()
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onUpdateConfig { current ->
                                        val next = if (category in current.customCategories) {
                                            if (current.customCategories.size > 1) {
                                                current.customCategories - category
                                            } else {
                                                current.customCategories
                                            }
                                        } else {
                                            current.customCategories + category
                                        }
                                        current.copy(customCategories = next)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                label = {
                                    Text(
                                        text = category.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    selectedContainerColor = catColor,
                                    selectedLabelColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = MaterialTheme.colorScheme.outline,
                                    selectedBorderColor = Color.Transparent
                                )
                            )
                        }
                    }
                }

                Text(
                    text = config.scope.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Format selector (2-column grid)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Formato",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ExportFormat.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { format ->
                            FormatOptionCard(
                                format = format,
                                icon = formatIcon(format),
                                selected = config.format == format,
                                onClick = { onUpdateConfig { it.copy(format = format) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Collapsible advanced export options
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvancedOptions = !showAdvancedOptions }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Configuração avançada da exportação",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showAdvancedOptions) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = showAdvancedOptions) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                            if (formatUsesFields) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Campos incluídos",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(
                                                onClick = {
                                                    onUpdateConfig {
                                                        it.copy(selectedFields = ExportConfig.essentialFields)
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                            ) {
                                                Text("Essenciais", style = MaterialTheme.typography.labelSmall)
                                            }
                                            TextButton(
                                                onClick = {
                                                    onUpdateConfig {
                                                        it.copy(selectedFields = ExportField.entries.toSet())
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                            ) {
                                                Text("Todos", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ExportField.entries.forEach { field ->
                                            val isSelected = field in config.selectedFields
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    onUpdateConfig { current ->
                                                        val next = if (field in current.selectedFields) {
                                                            if (current.selectedFields.size > 1) {
                                                                current.selectedFields - field
                                                            } else {
                                                                current.selectedFields
                                                            }
                                                        } else {
                                                            current.customToggleField(field)
                                                        }
                                                        current.copy(selectedFields = next)
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                label = {
                                                    Text(
                                                        text = field.label,
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = MaterialTheme.colorScheme.surface,
                                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = MaterialTheme.colorScheme.outline,
                                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            // Export sort order
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Ordenação na exportação",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ExportSortOrder.entries.forEach { order ->
                                        val isSelected = config.sortOrder == order
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onUpdateConfig { it.copy(sortOrder = order) } },
                                            shape = RoundedCornerShape(10.dp),
                                            label = {
                                                Text(
                                                    text = order.label,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                labelColor = MaterialTheme.colorScheme.onSurface,
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = Color.White
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = isSelected,
                                                borderColor = MaterialTheme.colorScheme.outline,
                                                selectedBorderColor = Color.Transparent
                                            )
                                        )
                                    }
                                }
                            }

                            // General export toggles
                            ExportSwitchRow(
                                title = "Incluir cabeçalho e resumo",
                                subtitle = if (config.format == ExportFormat.CSV) {
                                    "Linha de nomes das colunas"
                                } else if (config.format == ExportFormat.JSON) {
                                    "Metadados, totais e lista em \"apps\""
                                } else {
                                    "Data, aparelho e contagem"
                                },
                                checked = config.includeHeader,
                                onCheckedChange = { checked ->
                                    onUpdateConfig { it.copy(includeHeader = checked) }
                                }
                            )

                            if (formatSupportsGrouping) {
                                ExportSwitchRow(
                                    title = "Agrupar por categoria",
                                    subtitle = "Separa Usuário, Bloatware e Sistema",
                                    checked = config.groupByCategory,
                                    onCheckedChange = { checked ->
                                        onUpdateConfig { it.copy(groupByCategory = checked) }
                                    }
                                )
                            }

                            ExportSwitchRow(
                                title = "Incluir apps desativados",
                                subtitle = "Mantém pacotes congelados no arquivo",
                                checked = config.includeDisabledApps,
                                onCheckedChange = { checked ->
                                    onUpdateConfig { it.copy(includeDisabledApps = checked) }
                                }
                            )

                            ExportSwitchRow(
                                title = "Apenas apps com ícone (abríveis)",
                                subtitle = "Ignora serviços sem tela inicial",
                                checked = config.onlyLaunchableApps,
                                onCheckedChange = { checked ->
                                    onUpdateConfig { it.copy(onlyLaunchableApps = checked) }
                                }
                            )

                            // Format-specific controls
                            when (config.format) {
                                ExportFormat.CSV -> {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Text(
                                        text = "Delimitador CSV",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CsvDelimiter.entries.forEach { delimiter ->
                                            val isSelected = config.csvDelimiter == delimiter
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    onUpdateConfig { it.copy(csvDelimiter = delimiter) }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                label = { Text(delimiter.label, style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = MaterialTheme.colorScheme.surface,
                                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                    selectedLabelColor = Color.White
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = MaterialTheme.colorScheme.outline,
                                                    selectedBorderColor = Color.Transparent
                                                )
                                            )
                                        }
                                    }
                                    ExportSwitchRow(
                                        title = "Incluir UTF-8 BOM",
                                        subtitle = "Melhora acentos ao abrir no Excel",
                                        checked = config.csvIncludeBom,
                                        onCheckedChange = { checked ->
                                            onUpdateConfig { it.copy(csvIncludeBom = checked) }
                                        }
                                    )
                                }

                                ExportFormat.JSON -> {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    ExportSwitchRow(
                                        title = "JSON formatado (identado)",
                                        subtitle = "Desative para gerar arquivo compacto",
                                        checked = config.jsonPrettyPrint,
                                        onCheckedChange = { checked ->
                                            onUpdateConfig { it.copy(jsonPrettyPrint = checked) }
                                        }
                                    )
                                }

                                ExportFormat.PDF -> {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Text(
                                        text = "Tema do PDF",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PdfTheme.entries.forEach { pdfTheme ->
                                            val isSelected = config.pdfTheme == pdfTheme
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    onUpdateConfig { it.copy(pdfTheme = pdfTheme) }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                label = { Text(pdfTheme.label, style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = MaterialTheme.colorScheme.surface,
                                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                    selectedLabelColor = Color.White
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = MaterialTheme.colorScheme.outline,
                                                    selectedBorderColor = Color.Transparent
                                                )
                                            )
                                        }
                                    }
                                }

                                ExportFormat.MARKDOWN -> {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Text(
                                        text = "Estilo do Markdown",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MarkdownStyle.entries.forEach { style ->
                                            val isSelected = config.markdownStyle == style
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    onUpdateConfig { it.copy(markdownStyle = style) }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                label = { Text(style.label, style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = MaterialTheme.colorScheme.surface,
                                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                    selectedLabelColor = Color.White
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = MaterialTheme.colorScheme.outline,
                                                    selectedBorderColor = Color.Transparent
                                                )
                                            )
                                        }
                                    }
                                }

                                ExportFormat.ADB_COMMANDS -> {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Text(
                                        text = "Modo de comando ADB",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AdbCommandMode.entries.forEach { mode ->
                                            val isSelected = config.adbCommandMode == mode
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    onUpdateConfig { it.copy(adbCommandMode = mode) }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = MaterialTheme.colorScheme.surface,
                                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                    selectedLabelColor = Color.White
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = MaterialTheme.colorScheme.outline,
                                                    selectedBorderColor = Color.Transparent
                                                )
                                            )
                                        }
                                    }
                                    Text(
                                        text = config.adbCommandMode.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    ExportSwitchRow(
                                        title = "Comentar nome do app",
                                        subtitle = "Adiciona # Nome (Categoria) antes do comando",
                                        checked = config.adbIncludeComments,
                                        onCheckedChange = { checked ->
                                            onUpdateConfig { it.copy(adbIncludeComments = checked) }
                                        }
                                    )
                                }

                                else -> Unit
                            }
                        }
                    }
                }
            }

            // Live preview card
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPdf) "Prévia do conteúdo (PDF)" else "Prévia",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = exportResult.fileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(
                            text = if (canExport) previewText else "Nenhum app corresponde ao escopo selecionado.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Export delivery actions (4 ways)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        pendingSavePayload = PendingExportPayload(
                            result = exportResult,
                            apps = resolvedApps,
                            config = config,
                            metadata = exportMetadata
                        )
                        saveLauncher.launch(
                            CreateExportDocumentRequest(
                                fileName = exportResult.fileName,
                                mimeType = exportResult.mimeType
                            )
                        )
                    },
                    enabled = canExport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPdf) "Salvar PDF" else "Salvar arquivo",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                FilledTonalButton(
                    onClick = {
                        val payload = PendingExportPayload(
                            result = exportResult,
                            apps = resolvedApps,
                            config = config,
                            metadata = exportMetadata
                        )
                        scope.launch {
                            val uriResult = withContext(Dispatchers.IO) {
                                runCatching {
                                    val bytes = ExportFileHelper.buildExportBytes(
                                        result = payload.result,
                                        apps = payload.apps,
                                        config = payload.config,
                                        metadata = payload.metadata
                                    )
                                    ExportFileHelper.createShareableFileUri(
                                        context = context,
                                        fileName = payload.result.fileName,
                                        bytes = bytes
                                    ).getOrThrow()
                                }
                            }
                            val uri = uriResult.getOrNull()
                            if (uri != null) {
                                val share = ExportFileHelper.shareFileUri(
                                    context = context,
                                    uri = uri,
                                    fileName = payload.result.fileName,
                                    mimeType = payload.result.mimeType
                                )
                                if (share.isFailure) {
                                    Toast.makeText(
                                        context,
                                        "Não foi possível compartilhar o arquivo.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    uriResult.exceptionOrNull()?.message ?: "Erro ao preparar arquivo.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    enabled = canExport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isPdf) "Compartilhar PDF" else "Compartilhar arquivo")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            when (ExportFileHelper.shareAsText(context, exportResult)) {
                                ShareTextOutcome.SHARED_AS_TEXT -> Unit
                                ShareTextOutcome.FALLBACK_TO_FILE -> {
                                    Toast.makeText(
                                        context,
                                        "Lista grande: compartilhando como arquivo.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                ShareTextOutcome.FAILED -> {
                                    Toast.makeText(
                                        context,
                                        "Não foi possível enviar o texto.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        enabled = canExport,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPdf) "Enviar resumo" else "Enviar texto", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            val copied = ExportFileHelper.copyToClipboard(context, exportResult)
                            Toast.makeText(
                                context,
                                if (copied) "Lista copiada!" else "Falha ao copiar.",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        enabled = canExport,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPdf) "Copiar resumo" else "Copiar", maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun ExportConfig.customToggleField(field: ExportField): Set<ExportField> =
    selectedFields + field

@Composable
private fun FormatOptionCard(
    format: ExportFormat,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = format.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = format.description,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExportSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

private fun formatIcon(format: ExportFormat): ImageVector = when (format) {
    ExportFormat.TXT -> Icons.Rounded.Description
    ExportFormat.PDF -> Icons.Rounded.PictureAsPdf
    ExportFormat.MARKDOWN -> Icons.Rounded.Code
    ExportFormat.CSV -> Icons.Rounded.TableChart
    ExportFormat.JSON -> Icons.Rounded.DataObject
    ExportFormat.PACKAGE_LIST -> Icons.Rounded.FormatListBulleted
    ExportFormat.ADB_COMMANDS -> Icons.Rounded.Terminal
}
