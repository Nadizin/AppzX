package com.appzx.manager.data

import com.appzx.manager.ui.components.formatDatePtBr
import com.appzx.manager.ui.components.formatDateTimePtBr
import com.appzx.manager.ui.components.formatFileSize
import com.appzx.manager.ui.components.formatFileTimestamp
import com.appzx.manager.ui.components.formatIsoDateTime
import java.nio.charset.StandardCharsets
import java.util.Locale

enum class ExportFormat(
    val label: String,
    val shortLabel: String,
    val extension: String,
    val mimeType: String,
    val description: String,
    val isBinary: Boolean = false
) {
    TXT(
        label = "Texto simples",
        shortLabel = "TXT",
        extension = "txt",
        mimeType = "text/plain",
        description = "Leitura rápida para notas e mensagens"
    ),
    PDF(
        label = "Documento PDF",
        shortLabel = "PDF",
        extension = "pdf",
        mimeType = "application/pdf",
        description = "Relatório visual pronto para imprimir ou enviar",
        isBinary = true
    ),
    MARKDOWN(
        label = "Markdown",
        shortLabel = "MD",
        extension = "md",
        mimeType = "text/markdown",
        description = "Ideal para Notion, Obsidian e GitHub"
    ),
    CSV(
        label = "Planilha CSV",
        shortLabel = "CSV",
        extension = "csv",
        mimeType = "text/csv",
        description = "Compatível com Excel e Google Sheets"
    ),
    JSON(
        label = "JSON estruturado",
        shortLabel = "JSON",
        extension = "json",
        mimeType = "application/json",
        description = "Backup técnico e automação"
    ),
    PACKAGE_LIST(
        label = "Só pacotes",
        shortLabel = "Pacotes",
        extension = "txt",
        mimeType = "text/plain",
        description = "Um packageName por linha"
    ),
    ADB_COMMANDS(
        label = "Script ADB",
        shortLabel = "ADB",
        extension = "sh",
        mimeType = "text/x-sh",
        description = "Comandos prontos para limpeza via PC"
    )
}

enum class ExportScope(
    val label: String,
    val slug: String,
    val description: String
) {
    CURRENT_FILTERED("Lista atual", "filtrada", "Respeita busca e filtros ativos"),
    ALL("Todos", "todos", "Todos os apps instalados"),
    USER_ONLY("Usuário", "usuario", "Somente apps do usuário"),
    BLOATWARE_ONLY("Bloatware", "bloatware", "Somente bloatware detectado"),
    SYSTEM_ONLY("Sistema", "sistema", "Somente apps do sistema"),
    CUSTOM_CATEGORIES("Personalizado", "personalizada", "Escolha categorias específicas")
}

enum class ExportField(
    val label: String,
    val csvHeader: String,
    val jsonKey: String
) {
    NAME("Nome", "Nome", "name"),
    PACKAGE_NAME("Pacote", "Pacote", "packageName"),
    CATEGORY("Categoria", "Categoria", "category"),
    VERSION("Versão", "Versao", "version"),
    SIZE("Tamanho", "Tamanho", "size"),
    INSTALL_DATE("Instalação", "InstaladoEm", "firstInstallTime"),
    UPDATE_DATE("Atualização", "AtualizadoEm", "lastUpdateTime"),
    INSTALLER("Origem", "Origem", "installer"),
    STATUS("Status", "Status", "status"),
    TARGET_SDK("Target SDK", "TargetSDK", "targetSdk"),
    CATEGORY_REASON("Motivo", "Motivo", "categoryReason"),
    PLAY_STORE_URL("Link Play Store", "PlayStoreURL", "playStoreUrl")
}

enum class ExportSortOrder(val label: String) {
    CURRENT("Mesma da tela"),
    NAME_ASC("Nome (A–Z)"),
    SIZE_DESC("Maior tamanho"),
    RECENT_DESC("Mais recentes"),
    CATEGORY("Por categoria")
}

enum class MarkdownStyle(val label: String) {
    LIST("Lista"),
    TABLE("Tabela")
}

enum class PdfTheme(val label: String) {
    LIGHT("Claro (impressão)"),
    DARK("Escuro (AppzX)")
}

data class PdfReportRow(
    val title: String,
    val subtitle: String,
    val details: List<String>,
    val category: AppCategory,
    val isEnabled: Boolean
)

data class PdfReportSection(
    val title: String?,
    val category: AppCategory?,
    val rows: List<PdfReportRow>
)

data class PdfReportDocument(
    val title: String,
    val deviceLabel: String,
    val exportedAtLabel: String,
    val scopeLabel: String,
    val totalApps: Int,
    val userCount: Int,
    val bloatwareCount: Int,
    val systemCount: Int,
    val includeHeader: Boolean,
    val sections: List<PdfReportSection>
)

data class ExportConfig(
    val format: ExportFormat = ExportFormat.TXT,
    val scope: ExportScope = ExportScope.CURRENT_FILTERED,
    val customCategories: Set<AppCategory> = setOf(AppCategory.USER, AppCategory.BLOATWARE),
    val selectedFields: Set<ExportField> = defaultFields,
    val sortOrder: ExportSortOrder = ExportSortOrder.CURRENT,
    val includeHeader: Boolean = true,
    val groupByCategory: Boolean = false,
    val includeDisabledApps: Boolean = true,
    val onlyLaunchableApps: Boolean = false,
    val csvDelimiter: CsvDelimiter = CsvDelimiter.COMMA,
    val csvIncludeBom: Boolean = true,
    val jsonPrettyPrint: Boolean = true,
    val markdownStyle: MarkdownStyle = MarkdownStyle.LIST,
    val pdfTheme: PdfTheme = PdfTheme.LIGHT,
    val adbCommandMode: AdbCommandMode = AdbCommandMode.UNINSTALL_USER_0,
    val adbIncludeComments: Boolean = true
) {
    companion object {
        val defaultFields: Set<ExportField> = setOf(
            ExportField.NAME,
            ExportField.PACKAGE_NAME,
            ExportField.CATEGORY,
            ExportField.VERSION,
            ExportField.SIZE
        )

        val essentialFields: Set<ExportField> = setOf(
            ExportField.NAME,
            ExportField.PACKAGE_NAME,
            ExportField.CATEGORY
        )

        fun fromSettings(settings: AdvancedSettings): ExportConfig = ExportConfig(
            format = settings.defaultExportFormat,
            csvDelimiter = settings.defaultCsvDelimiter,
            adbCommandMode = settings.defaultAdbCommandMode,
            includeHeader = settings.defaultIncludeExportHeader
        )
    }
}

data class ExportMetadata(
    val generatedAtMs: Long = System.currentTimeMillis(),
    val deviceLabel: String = ""
)

data class ExportResult(
    val content: String,
    val fileName: String,
    val mimeType: String,
    val appCount: Int,
    val byteSize: Int,
    val includeUtf8Bom: Boolean
)

object AppListExporter {

    private val utf8BomBytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    fun playStoreUrl(packageName: String): String =
        "https://play.google.com/store/apps/details?id=$packageName"

    fun resolveApps(
        allApps: List<InstalledAppInfo>,
        filteredApps: List<InstalledAppInfo>,
        currentSortOrder: SortOrder,
        config: ExportConfig
    ): List<InstalledAppInfo> {
        val base = when (config.scope) {
            ExportScope.CURRENT_FILTERED -> filteredApps
            ExportScope.ALL -> allApps
            ExportScope.USER_ONLY -> allApps.filter { it.category == AppCategory.USER }
            ExportScope.BLOATWARE_ONLY -> allApps.filter { it.category == AppCategory.BLOATWARE }
            ExportScope.SYSTEM_ONLY -> allApps.filter { it.category == AppCategory.SYSTEM }
            ExportScope.CUSTOM_CATEGORIES -> allApps.filter { it.category in config.customCategories }
        }

        val refined = base.filter { app ->
            if (!config.includeDisabledApps && !app.isEnabled) return@filter false
            if (config.onlyLaunchableApps && !app.canLaunch) return@filter false
            true
        }

        return sortApps(refined, config.sortOrder, currentSortOrder)
    }

    fun export(
        apps: List<InstalledAppInfo>,
        config: ExportConfig,
        metadata: ExportMetadata = ExportMetadata()
    ): ExportResult {
        val orderedFields = orderedSelectedFields(config.selectedFields)

        val content = when (config.format) {
            ExportFormat.TXT, ExportFormat.PDF -> exportTxt(apps, config, metadata, orderedFields)
            ExportFormat.MARKDOWN -> exportMarkdown(apps, config, metadata, orderedFields)
            ExportFormat.CSV -> exportCsv(apps, config, orderedFields)
            ExportFormat.JSON -> exportJson(apps, config, metadata, orderedFields)
            ExportFormat.PACKAGE_LIST -> exportPackageList(apps, config, metadata)
            ExportFormat.ADB_COMMANDS -> exportAdbCommands(apps, config, metadata)
        }

        val includeBom = config.format == ExportFormat.CSV && config.csvIncludeBom
        val rawBytes = content.toByteArray(StandardCharsets.UTF_8).size
        val byteSize = if (includeBom) rawBytes + utf8BomBytes.size else rawBytes
        val fileName = buildFileName(config, metadata.generatedAtMs)

        return ExportResult(
            content = content,
            fileName = fileName,
            mimeType = config.format.mimeType,
            appCount = apps.size,
            byteSize = byteSize,
            includeUtf8Bom = includeBom
        )
    }

    fun buildPdfReport(
        apps: List<InstalledAppInfo>,
        config: ExportConfig,
        metadata: ExportMetadata = ExportMetadata()
    ): PdfReportDocument {
        val fields = orderedSelectedFields(config.selectedFields)
        val (user, bloat, system) = countSummary(apps)

        val sections = if (config.groupByCategory) {
            groupAppsByCategory(apps).map { (category, groupApps) ->
                PdfReportSection(
                    title = "${category.label} (${groupApps.size})",
                    category = category,
                    rows = groupApps.map { app -> buildPdfRow(app, fields) }
                )
            }
        } else {
            listOf(
                PdfReportSection(
                    title = null,
                    category = null,
                    rows = apps.map { app -> buildPdfRow(app, fields) }
                )
            )
        }

        return PdfReportDocument(
            title = "AppzX — Lista de Aplicativos",
            deviceLabel = metadata.deviceLabel,
            exportedAtLabel = formatDateTimePtBr(metadata.generatedAtMs),
            scopeLabel = config.scope.label,
            totalApps = apps.size,
            userCount = user,
            bloatwareCount = bloat,
            systemCount = system,
            includeHeader = config.includeHeader,
            sections = sections
        )
    }

    fun estimatePdfPageCount(
        appCount: Int,
        includeHeader: Boolean,
        groupByCategory: Boolean
    ): Int {
        if (appCount <= 0) return 0
        val headerUnits = if (includeHeader) 2 else 0
        val groupUnits = if (groupByCategory) 2 else 0
        val totalUnits = appCount + headerUnits + groupUnits
        return ((totalUnits + 8) / 9).coerceAtLeast(1)
    }

    private fun buildPdfRow(
        app: InstalledAppInfo,
        fields: List<ExportField>
    ): PdfReportRow {
        val hasName = ExportField.NAME in fields
        val hasPackage = ExportField.PACKAGE_NAME in fields

        val titleField: ExportField
        val title: String
        val subtitle: String

        when {
            hasName && hasPackage -> {
                titleField = ExportField.NAME
                title = app.name
                subtitle = app.packageName
            }
            hasName -> {
                titleField = ExportField.NAME
                title = app.name
                subtitle = ""
            }
            hasPackage -> {
                titleField = ExportField.PACKAGE_NAME
                title = app.packageName
                subtitle = ""
            }
            else -> {
                titleField = fields.first()
                title = fieldValueText(app, titleField)
                subtitle = ""
            }
        }

        val consumedFields = buildSet {
            add(titleField)
            if (hasName && hasPackage) add(ExportField.PACKAGE_NAME)
        }

        val details = fields
            .filter { it !in consumedFields && it != ExportField.CATEGORY }
            .map { field ->
                when (field) {
                    ExportField.VERSION -> "Versão: ${app.versionName} (${app.versionCode})"
                    ExportField.SIZE -> "Tamanho: ${formatFileSize(app.sizeBytes)}"
                    ExportField.INSTALL_DATE -> "Instalação: ${formatDatePtBr(app.firstInstallTime)}"
                    ExportField.UPDATE_DATE -> "Atualização: ${formatDatePtBr(app.lastUpdateTime)}"
                    ExportField.INSTALLER -> "Origem: ${app.installerLabel}"
                    ExportField.STATUS -> "Status: ${if (app.isEnabled) "Ativo" else "Desativado"}"
                    ExportField.TARGET_SDK -> "Target SDK: API ${app.targetSdk}"
                    ExportField.CATEGORY_REASON -> "Motivo: ${app.categoryReason}"
                    ExportField.PLAY_STORE_URL -> "Play Store: ${playStoreUrl(app.packageName)}"
                    else -> fieldValueText(app, field)
                }
            }

        return PdfReportRow(
            title = title,
            subtitle = subtitle,
            details = details,
            category = app.category,
            isEnabled = app.isEnabled
        )
    }

    private fun orderedSelectedFields(selected: Set<ExportField>): List<ExportField> {
        val ordered = ExportField.entries.filter { it in selected }
        return ordered.ifEmpty { listOf(ExportField.PACKAGE_NAME) }
    }

    private fun sortApps(
        apps: List<InstalledAppInfo>,
        exportSort: ExportSortOrder,
        screenSort: SortOrder
    ): List<InstalledAppInfo> {
        val effective = when (exportSort) {
            ExportSortOrder.CURRENT -> when (screenSort) {
                SortOrder.NAME_ASC -> ExportSortOrder.NAME_ASC
                SortOrder.SIZE_DESC -> ExportSortOrder.SIZE_DESC
                SortOrder.RECENT_DESC -> ExportSortOrder.RECENT_DESC
            }
            else -> exportSort
        }

        return when (effective) {
            ExportSortOrder.NAME_ASC -> apps.sortedWith(
                compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
            ExportSortOrder.SIZE_DESC -> apps.sortedWith(
                compareByDescending<InstalledAppInfo> { it.sizeBytes }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
            ExportSortOrder.RECENT_DESC -> apps.sortedWith(
                compareByDescending<InstalledAppInfo> { it.lastUpdateTime }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
            ExportSortOrder.CATEGORY -> apps.sortedWith(
                compareBy<InstalledAppInfo> { categoryOrder(it.category) }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
            ExportSortOrder.CURRENT -> apps
        }
    }

    private fun categoryOrder(category: AppCategory): Int = when (category) {
        AppCategory.USER -> 0
        AppCategory.BLOATWARE -> 1
        AppCategory.SYSTEM -> 2
    }

    private fun buildFileName(config: ExportConfig, generatedAtMs: Long): String {
        val timestamp = formatFileTimestamp(generatedAtMs)
        return "appzx-${config.scope.slug}-$timestamp.${config.format.extension}"
    }

    private fun countSummary(apps: List<InstalledAppInfo>): Triple<Int, Int, Int> {
        val user = apps.count { it.category == AppCategory.USER }
        val bloat = apps.count { it.category == AppCategory.BLOATWARE }
        val system = apps.count { it.category == AppCategory.SYSTEM }
        return Triple(user, bloat, system)
    }

    private fun groupAppsByCategory(apps: List<InstalledAppInfo>): List<Pair<AppCategory, List<InstalledAppInfo>>> {
        return AppCategory.entries
            .map { category -> category to apps.filter { it.category == category } }
            .filter { (_, list) -> list.isNotEmpty() }
    }

    private fun fieldValueText(app: InstalledAppInfo, field: ExportField): String = when (field) {
        ExportField.NAME -> app.name
        ExportField.PACKAGE_NAME -> app.packageName
        ExportField.CATEGORY -> app.category.label
        ExportField.VERSION -> "${app.versionName} (${app.versionCode})"
        ExportField.SIZE -> formatFileSize(app.sizeBytes)
        ExportField.INSTALL_DATE -> formatDatePtBr(app.firstInstallTime)
        ExportField.UPDATE_DATE -> formatDatePtBr(app.lastUpdateTime)
        ExportField.INSTALLER -> app.installerLabel
        ExportField.STATUS -> if (app.isEnabled) "Ativo" else "Desativado"
        ExportField.TARGET_SDK -> "API ${app.targetSdk}"
        ExportField.CATEGORY_REASON -> app.categoryReason
        ExportField.PLAY_STORE_URL -> playStoreUrl(app.packageName)
    }

    private fun formatTxtLine(app: InstalledAppInfo, fields: List<ExportField>): String {
        val firstField = fields.first()
        val remaining = fields.drop(1)

        val head = when (firstField) {
            ExportField.NAME -> app.name
            ExportField.PACKAGE_NAME -> app.packageName
            else -> "${firstField.label}: ${fieldValueText(app, firstField)}"
        }

        if (remaining.isEmpty()) return "- $head"

        val details = remaining.joinToString(" · ") { field ->
            when (field) {
                ExportField.NAME -> app.name
                ExportField.PACKAGE_NAME -> app.packageName
                ExportField.CATEGORY -> app.category.label
                ExportField.VERSION -> "v${app.versionName} (${app.versionCode})"
                ExportField.SIZE -> formatFileSize(app.sizeBytes)
                ExportField.INSTALL_DATE -> "Inst: ${formatDatePtBr(app.firstInstallTime)}"
                ExportField.UPDATE_DATE -> "Atual: ${formatDatePtBr(app.lastUpdateTime)}"
                ExportField.INSTALLER -> "Origem: ${app.installerLabel}"
                ExportField.STATUS -> if (app.isEnabled) "Ativo" else "Desativado"
                ExportField.TARGET_SDK -> "API ${app.targetSdk}"
                ExportField.CATEGORY_REASON -> "Motivo: ${app.categoryReason}"
                ExportField.PLAY_STORE_URL -> playStoreUrl(app.packageName)
            }
        }
        return "- $head | $details"
    }

    private fun exportTxt(
        apps: List<InstalledAppInfo>,
        config: ExportConfig,
        metadata: ExportMetadata,
        fields: List<ExportField>
    ): String = buildString {
        if (config.includeHeader) {
            val (user, bloat, system) = countSummary(apps)
            appendLine("AppzX — Lista de Aplicativos")
            if (metadata.deviceLabel.isNotBlank()) {
                appendLine("Aparelho: ${metadata.deviceLabel}")
            }
            appendLine("Exportado em: ${formatDateTimePtBr(metadata.generatedAtMs)}")
            appendLine("Total: ${apps.size} (Usuário: $user · Bloatware: $bloat · Sistema: $system)")
            appendLine("Escopo: ${config.scope.label}")
            appendLine("==================================================")
            appendLine()
        }

        if (config.groupByCategory) {
            val groups = groupAppsByCategory(apps)
            groups.forEachIndexed { index, (category, groupApps) ->
                if (index > 0) appendLine()
                appendLine("[${category.label} (${groupApps.size})]")
                groupApps.forEach { app ->
                    appendLine(formatTxtLine(app, fields))
                }
            }
        } else {
            apps.forEach { app ->
                appendLine(formatTxtLine(app, fields))
            }
        }
    }.trimEnd()

    private fun exportMarkdown(
        apps: List<InstalledAppInfo>,
        config: ExportConfig,
        metadata: ExportMetadata,
        fields: List<ExportField>
    ): String = buildString {
        if (config.includeHeader) {
            val (user, bloat, system) = countSummary(apps)
            appendLine("# AppzX — Lista de Aplicativos")
            appendLine()
            if (metadata.deviceLabel.isNotBlank()) {
                appendLine("- **Aparelho:** ${escapeMarkdownInline(metadata.deviceLabel)}")
            }
            appendLine("- **Exportado em:** ${formatDateTimePtBr(metadata.generatedAtMs)}")
            appendLine("- **Escopo:** ${config.scope.label}")
            appendLine("- **Total:** ${apps.size} apps (Usuário: $user · Bloatware: $bloat · Sistema: $system)")
            appendLine()
        }

        if (config.groupByCategory) {
            val groups = groupAppsByCategory(apps)
            groups.forEachIndexed { index, (category, groupApps) ->
                if (index > 0) appendLine()
                appendLine("## ${category.label} (${groupApps.size})")
                appendLine()
                appendMarkdownSection(this, groupApps, fields, config.markdownStyle)
            }
        } else {
            appendMarkdownSection(this, apps, fields, config.markdownStyle)
        }
    }.trimEnd()

    private fun appendMarkdownSection(
        sb: StringBuilder,
        apps: List<InstalledAppInfo>,
        fields: List<ExportField>,
        style: MarkdownStyle
    ) {
        when (style) {
            MarkdownStyle.TABLE -> {
                val headers = fields.joinToString(" | ") { it.label }
                val separators = fields.joinToString(" | ") { "---" }
                sb.appendLine("| $headers |")
                sb.appendLine("| $separators |")
                apps.forEach { app ->
                    val row = fields.joinToString(" | ") { field ->
                        when (field) {
                            ExportField.PACKAGE_NAME -> "`${escapeMarkdownTableCell(app.packageName)}`"
                            ExportField.PLAY_STORE_URL -> {
                                val url = playStoreUrl(app.packageName)
                                "[Play Store]($url)"
                            }
                            else -> escapeMarkdownTableCell(fieldValueText(app, field))
                        }
                    }
                    sb.appendLine("| $row |")
                }
            }
            MarkdownStyle.LIST -> {
                apps.forEach { app ->
                    val parts = fields.map { field ->
                        when (field) {
                            ExportField.NAME -> "**${escapeMarkdownInline(app.name)}**"
                            ExportField.PACKAGE_NAME -> "`${escapeMarkdownInline(app.packageName)}`"
                            ExportField.CATEGORY -> app.category.label
                            ExportField.VERSION -> "v${escapeMarkdownInline(app.versionName)} (${app.versionCode})"
                            ExportField.SIZE -> formatFileSize(app.sizeBytes)
                            ExportField.INSTALL_DATE -> "Inst: ${formatDatePtBr(app.firstInstallTime)}"
                            ExportField.UPDATE_DATE -> "Atual: ${formatDatePtBr(app.lastUpdateTime)}"
                            ExportField.INSTALLER -> escapeMarkdownInline(app.installerLabel)
                            ExportField.STATUS -> if (app.isEnabled) "Ativo" else "Desativado"
                            ExportField.TARGET_SDK -> "API ${app.targetSdk}"
                            ExportField.CATEGORY_REASON -> escapeMarkdownInline(app.categoryReason)
                            ExportField.PLAY_STORE_URL -> "[Play Store](${playStoreUrl(app.packageName)})"
                        }
                    }
                    sb.appendLine("- ${parts.joinToString(" · ")}")
                }
            }
        }
    }

    private fun escapeMarkdownInline(value: String): String {
        return value.replace('\n', ' ').replace('\r', ' ').trim()
    }

    private fun escapeMarkdownTableCell(value: String): String {
        return value
            .replace("\r\n", " ")
            .replace('\n', ' ')
            .replace('\r', ' ')
            .replace("|", "\\|")
            .trim()
    }

    private fun exportCsv(
        apps: List<InstalledAppInfo>,
        config: ExportConfig,
        fields: List<ExportField>
    ): String {
        val delimiter = config.csvDelimiter.symbol
        return buildString {
            if (config.includeHeader) {
                appendLine(fields.joinToString(delimiter) { escapeCsv(it.csvHeader, delimiter) })
            }
            apps.forEach { app ->
                val row = fields.joinToString(delimiter) { field ->
                    val value = when (field) {
                        ExportField.INSTALL_DATE -> formatIsoDateTime(app.firstInstallTime)
                        ExportField.UPDATE_DATE -> formatIsoDateTime(app.lastUpdateTime)
                        ExportField.SIZE -> formatFileSize(app.sizeBytes)
                        ExportField.TARGET_SDK -> app.targetSdk.toString()
                        else -> fieldValueText(app, field)
                    }
                    escapeCsv(value, delimiter)
                }
                appendLine(row)
            }
        }.trimEnd()
    }

    internal fun escapeCsv(value: String, delimiter: String): String {
        val needsQuotes = value.contains(delimiter) ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        if (!needsQuotes) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }

    private fun exportJson(
        apps: List<InstalledAppInfo>,
        config: ExportConfig,
        metadata: ExportMetadata,
        fields: List<ExportField>
    ): String {
        val pretty = config.jsonPrettyPrint
        val nl = if (pretty) "\n" else ""
        val sep = if (pretty) ": " else ":"
        val commaSep = if (pretty) ", " else ","

        fun indent(level: Int): String = if (pretty) "  ".repeat(level) else ""

        fun encodeApp(app: InstalledAppInfo, level: Int): String {
            val entries = mutableListOf<String>()
            fields.forEach { field ->
                when (field) {
                    ExportField.NAME -> entries += "\"name\"$sep${jsonString(app.name)}"
                    ExportField.PACKAGE_NAME -> entries += "\"packageName\"$sep${jsonString(app.packageName)}"
                    ExportField.CATEGORY -> entries += "\"category\"$sep${jsonString(app.category.name)}"
                    ExportField.VERSION -> {
                        entries += "\"versionName\"$sep${jsonString(app.versionName)}"
                        entries += "\"versionCode\"$sep${app.versionCode}"
                    }
                    ExportField.SIZE -> {
                        entries += "\"sizeBytes\"$sep${app.sizeBytes}"
                        entries += "\"sizeFormatted\"$sep${jsonString(formatFileSize(app.sizeBytes))}"
                    }
                    ExportField.INSTALL_DATE -> entries += "\"firstInstallTime\"$sep${jsonString(formatIsoDateTime(app.firstInstallTime))}"
                    ExportField.UPDATE_DATE -> entries += "\"lastUpdateTime\"$sep${jsonString(formatIsoDateTime(app.lastUpdateTime))}"
                    ExportField.INSTALLER -> entries += "\"installer\"$sep${jsonString(app.installerLabel)}"
                    ExportField.STATUS -> {
                        entries += "\"enabled\"$sep${app.isEnabled}"
                        entries += "\"status\"$sep${jsonString(if (app.isEnabled) "Ativo" else "Desativado")}"
                    }
                    ExportField.TARGET_SDK -> entries += "\"targetSdk\"$sep${app.targetSdk}"
                    ExportField.CATEGORY_REASON -> entries += "\"categoryReason\"$sep${jsonString(app.categoryReason)}"
                    ExportField.PLAY_STORE_URL -> entries += "\"playStoreUrl\"$sep${jsonString(playStoreUrl(app.packageName))}"
                }
            }

            return if (pretty) {
                buildString {
                    append(indent(level))
                    append("{\n")
                    entries.forEachIndexed { idx, entry ->
                        append(indent(level + 1))
                        append(entry)
                        if (idx < entries.lastIndex) append(",")
                        append("\n")
                    }
                    append(indent(level))
                    append("}")
                }
            } else {
                "{${entries.joinToString(commaSep)}}"
            }
        }

        if (!config.includeHeader) {
            return buildString {
                append("[")
                if (apps.isNotEmpty()) {
                    append(nl)
                    apps.forEachIndexed { idx, app ->
                        append(encodeApp(app, 1))
                        if (idx < apps.lastIndex) append(",")
                        append(nl)
                    }
                }
                append("]")
            }
        }

        val (user, bloat, system) = countSummary(apps)
        return buildString {
            append("{")
            append(nl)
            append(indent(1)).append("\"generator\"$sep\"AppzX\",").append(nl)
            append(indent(1)).append("\"exportedAt\"$sep").append(jsonString(formatIsoDateTime(metadata.generatedAtMs))).append(",").append(nl)
            if (metadata.deviceLabel.isNotBlank()) {
                append(indent(1)).append("\"device\"$sep").append(jsonString(metadata.deviceLabel)).append(",").append(nl)
            }
            append(indent(1)).append("\"scope\"$sep").append(jsonString(config.scope.name)).append(",").append(nl)
            append(indent(1)).append("\"summary\"$sep{")
            append(nl)
            append(indent(2)).append("\"total\"$sep${apps.size},").append(nl)
            append(indent(2)).append("\"user\"$sep$user,").append(nl)
            append(indent(2)).append("\"bloatware\"$sep$bloat,").append(nl)
            append(indent(2)).append("\"system\"$sep$system").append(nl)
            append(indent(1)).append("},").append(nl)
            append(indent(1)).append("\"apps\"$sep[")
            if (apps.isNotEmpty()) {
                append(nl)
                apps.forEachIndexed { idx, app ->
                    append(encodeApp(app, 2))
                    if (idx < apps.lastIndex) append(",")
                    append(nl)
                }
                append(indent(1))
            }
            append("]").append(nl)
            append("}")
        }
    }

    private fun jsonString(value: String): String = "\"${escapeJson(value)}\""

    internal fun escapeJson(value: String): String = buildString(value.length + 8) {
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        append(ch)
                    }
                }
            }
        }
    }

    private fun exportPackageList(
        apps: List<InstalledAppInfo>,
        config: ExportConfig,
        metadata: ExportMetadata
    ): String = buildString {
        if (config.includeHeader) {
            appendLine("# AppzX — Lista de pacotes")
            if (metadata.deviceLabel.isNotBlank()) {
                appendLine("# Aparelho: ${metadata.deviceLabel}")
            }
            appendLine("# Exportado em: ${formatDateTimePtBr(metadata.generatedAtMs)}")
            appendLine("# Escopo: ${config.scope.label} (${apps.size} pacotes)")
            appendLine()
        }

        if (config.groupByCategory) {
            val groups = groupAppsByCategory(apps)
            groups.forEachIndexed { index, (category, groupApps) ->
                if (index > 0) appendLine()
                appendLine("# === ${category.label} (${groupApps.size}) ===")
                groupApps.forEach { app -> appendLine(app.packageName) }
            }
        } else {
            apps.forEach { app -> appendLine(app.packageName) }
        }
    }.trimEnd()

    private fun exportAdbCommands(
        apps: List<InstalledAppInfo>,
        config: ExportConfig,
        metadata: ExportMetadata
    ): String = buildString {
        appendLine("#!/usr/bin/env sh")
        if (config.includeHeader) {
            appendLine("# AppzX — Script ADB")
            if (metadata.deviceLabel.isNotBlank()) {
                appendLine("# Aparelho: ${metadata.deviceLabel}")
            }
            appendLine("# Exportado em: ${formatDateTimePtBr(metadata.generatedAtMs)}")
            appendLine("# Modo: ${config.adbCommandMode.label} — ${config.adbCommandMode.description}")
            appendLine("# Total: ${apps.size} pacotes")
            appendLine("# ATENÇÃO: revise cada pacote antes de executar no computador com adb conectado.")
            appendLine()
        }

        val prefix = config.adbCommandMode.commandPrefix
        if (config.groupByCategory) {
            val groups = groupAppsByCategory(apps)
            groups.forEachIndexed { index, (category, groupApps) ->
                if (index > 0) appendLine()
                appendLine("# === ${category.label} (${groupApps.size}) ===")
                groupApps.forEach { app ->
                    if (config.adbIncludeComments) {
                        appendLine("# ${escapeMarkdownInline(app.name)} (${app.category.label})")
                    }
                    appendLine("$prefix ${app.packageName}")
                }
            }
        } else {
            apps.forEach { app ->
                if (config.adbIncludeComments) {
                    appendLine("# ${escapeMarkdownInline(app.name)} (${app.category.label})")
                }
                appendLine("$prefix ${app.packageName}")
            }
        }
    }.trimEnd()
}
