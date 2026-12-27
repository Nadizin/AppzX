package com.appzx.manager

import com.appzx.manager.data.AdbCommandMode
import com.appzx.manager.data.AppCategory
import com.appzx.manager.data.AppListExporter
import com.appzx.manager.data.CsvDelimiter
import com.appzx.manager.data.ExportConfig
import com.appzx.manager.data.ExportField
import com.appzx.manager.data.ExportFormat
import com.appzx.manager.data.ExportMetadata
import com.appzx.manager.data.ExportScope
import com.appzx.manager.data.ExportSortOrder
import com.appzx.manager.data.InstalledAppInfo
import com.appzx.manager.data.MarkdownStyle
import com.appzx.manager.data.PdfTheme
import com.appzx.manager.data.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppListExporterTest {

    private val metadata = ExportMetadata(
        generatedAtMs = 1_735_000_000_000L,
        deviceLabel = "Pixel 8 (Android 15)"
    )

    private val sampleApps = listOf(
        InstalledAppInfo(
            name = "Signal",
            packageName = "org.thoughtcrime.securesms",
            versionName = "7.20.1",
            versionCode = 72001L,
            category = AppCategory.USER,
            categoryReason = "Aplicativo instalado manualmente pelo usuário.",
            isSystemApp = false,
            isUpdatedSystemApp = false,
            isEnabled = true,
            canLaunch = true,
            sizeBytes = 90_000_000L,
            firstInstallTime = 1_700_000_000_000L,
            lastUpdateTime = 1_734_000_000_000L,
            targetSdk = 35,
            installerLabel = "Google Play"
        ),
        InstalledAppInfo(
            name = "Meta | \"Promo\"",
            packageName = "com.facebook.services",
            versionName = "1.0.5",
            versionCode = 105L,
            category = AppCategory.BLOATWARE,
            categoryReason = "Serviço pré-instalado da Meta em segundo plano.",
            isSystemApp = true,
            isUpdatedSystemApp = false,
            isEnabled = false,
            canLaunch = false,
            sizeBytes = 12_000_000L,
            firstInstallTime = 1_690_000_000_000L,
            lastUpdateTime = 1_730_000_000_000L,
            targetSdk = 34,
            installerLabel = "Pré-instalado"
        ),
        InstalledAppInfo(
            name = "Configurações",
            packageName = "com.android.settings",
            versionName = "15",
            versionCode = 35L,
            category = AppCategory.SYSTEM,
            categoryReason = "Componente essencial do sistema Android.",
            isSystemApp = true,
            isUpdatedSystemApp = false,
            isEnabled = true,
            canLaunch = true,
            sizeBytes = 40_000_000L,
            firstInstallTime = 1_680_000_000_000L,
            lastUpdateTime = 1_732_000_000_000L,
            targetSdk = 35,
            installerLabel = "Pré-instalado"
        )
    )

    @Test
    fun exportTxt_includesHeaderGroupingAndFields() {
        val config = ExportConfig(
            format = ExportFormat.TXT,
            includeHeader = true,
            groupByCategory = true,
            selectedFields = setOf(ExportField.NAME, ExportField.PACKAGE_NAME, ExportField.STATUS)
        )
        val result = AppListExporter.export(sampleApps, config, metadata)

        assertTrue(result.content.contains("AppzX — Lista de Aplicativos"))
        assertTrue(result.content.contains("Pixel 8 (Android 15)"))
        assertTrue(result.content.contains("[Usuário (1)]"))
        assertTrue(result.content.contains("[Bloatware (1)]"))
        assertTrue(result.content.contains("org.thoughtcrime.securesms"))
        assertTrue(result.content.contains("Desativado"))
        assertTrue(result.fileName.endsWith(".txt"))
        assertFalse(result.includeUtf8Bom)
    }

    @Test
    fun exportMarkdown_tableAndListStylesEscapePipes() {
        val tableResult = AppListExporter.export(
            apps = sampleApps,
            config = ExportConfig(
                format = ExportFormat.MARKDOWN,
                markdownStyle = MarkdownStyle.TABLE,
                selectedFields = setOf(ExportField.NAME, ExportField.PACKAGE_NAME, ExportField.PLAY_STORE_URL)
            ),
            metadata = metadata
        )
        assertTrue(tableResult.content.contains("| Nome | Pacote | Link Play Store |"))
        assertTrue(tableResult.content.contains("Meta \\| \"Promo\""))
        assertTrue(tableResult.content.contains("[Play Store](https://play.google.com/store/apps/details?id=org.thoughtcrime.securesms)"))

        val listResult = AppListExporter.export(
            apps = sampleApps,
            config = ExportConfig(
                format = ExportFormat.MARKDOWN,
                markdownStyle = MarkdownStyle.LIST,
                groupByCategory = true
            ),
            metadata = metadata
        )
        assertTrue(listResult.content.contains("## Bloatware (1)"))
        assertTrue(listResult.content.contains("- **Signal**"))
        assertTrue(listResult.fileName.endsWith(".md"))
    }

    @Test
    fun exportCsv_handlesDelimitersQuotingAndBom() {
        val commaResult = AppListExporter.export(
            apps = sampleApps,
            config = ExportConfig(
                format = ExportFormat.CSV,
                csvDelimiter = CsvDelimiter.COMMA,
                csvIncludeBom = true,
                selectedFields = setOf(ExportField.NAME, ExportField.PACKAGE_NAME, ExportField.CATEGORY)
            ),
            metadata = metadata
        )
        assertTrue(commaResult.includeUtf8Bom)
        assertTrue(commaResult.content.startsWith("Nome,Pacote,Categoria"))
        assertTrue(commaResult.content.contains("\"Meta | \"\"Promo\"\"\""))

        val semicolonResult = AppListExporter.export(
            apps = sampleApps,
            config = ExportConfig(
                format = ExportFormat.CSV,
                csvDelimiter = CsvDelimiter.SEMICOLON,
                csvIncludeBom = false,
                includeHeader = false,
                selectedFields = setOf(ExportField.NAME, ExportField.PACKAGE_NAME)
            ),
            metadata = metadata
        )
        assertFalse(semicolonResult.includeUtf8Bom)
        assertTrue(semicolonResult.content.startsWith("Signal;org.thoughtcrime.securesms"))
    }

    @Test
    fun exportJson_supportsHeaderAndBareArrayAndEscapesStrings() {
        val wrapped = AppListExporter.export(
            apps = sampleApps,
            config = ExportConfig(
                format = ExportFormat.JSON,
                includeHeader = true,
                jsonPrettyPrint = true,
                selectedFields = setOf(
                    ExportField.NAME,
                    ExportField.PACKAGE_NAME,
                    ExportField.VERSION,
                    ExportField.SIZE,
                    ExportField.STATUS
                )
            ),
            metadata = metadata
        )
        assertTrue(wrapped.content.contains("\"generator\": \"AppzX\""))
        assertTrue(wrapped.content.contains("\"total\": 3"))
        assertTrue(wrapped.content.contains("\"name\": \"Meta | \\\"Promo\\\"\""))
        assertTrue(wrapped.content.contains("\"versionCode\": 72001"))
        assertTrue(wrapped.content.contains("\"sizeBytes\": 90000000"))
        assertTrue(wrapped.content.contains("\"enabled\": false"))

        val compactArray = AppListExporter.export(
            apps = listOf(sampleApps.first()),
            config = ExportConfig(
                format = ExportFormat.JSON,
                includeHeader = false,
                jsonPrettyPrint = false,
                selectedFields = setOf(ExportField.PACKAGE_NAME)
            ),
            metadata = metadata
        )
        assertEquals("[{\"packageName\":\"org.thoughtcrime.securesms\"}]", compactArray.content)
    }

    @Test
    fun exportPackageList_outputsOnePackagePerLine() {
        val result = AppListExporter.export(
            apps = sampleApps,
            config = ExportConfig(
                format = ExportFormat.PACKAGE_LIST,
                includeHeader = false,
                groupByCategory = false
            ),
            metadata = metadata
        )
        val lines = result.content.lines()
        assertEquals(
            listOf(
                "org.thoughtcrime.securesms",
                "com.facebook.services",
                "com.android.settings"
            ),
            lines
        )
    }

    @Test
    fun exportAdbCommands_supportsUninstallAndDisableModes() {
        val uninstall = AppListExporter.export(
            apps = listOf(sampleApps[1]),
            config = ExportConfig(
                format = ExportFormat.ADB_COMMANDS,
                adbCommandMode = AdbCommandMode.UNINSTALL_USER_0,
                adbIncludeComments = true
            ),
            metadata = metadata
        )
        assertTrue(uninstall.content.startsWith("#!/usr/bin/env sh"))
        assertTrue(uninstall.content.contains("# Meta | \"Promo\" (Bloatware)"))
        assertTrue(uninstall.content.contains("adb shell pm uninstall --user 0 com.facebook.services"))
        assertTrue(uninstall.fileName.endsWith(".sh"))

        val disable = AppListExporter.export(
            apps = listOf(sampleApps[1]),
            config = ExportConfig(
                format = ExportFormat.ADB_COMMANDS,
                adbCommandMode = AdbCommandMode.DISABLE_USER_0,
                adbIncludeComments = false,
                includeHeader = false
            ),
            metadata = metadata
        )
        assertFalse(disable.content.contains("# Meta"))
        assertTrue(disable.content.contains("adb shell pm disable-user --user 0 com.facebook.services"))
    }

    @Test
    fun resolveApps_filtersByScopeFlagsAndSortOrder() {
        val onlyBloat = AppListExporter.resolveApps(
            allApps = sampleApps,
            filteredApps = sampleApps.take(1),
            currentSortOrder = SortOrder.NAME_ASC,
            config = ExportConfig(scope = ExportScope.BLOATWARE_ONLY)
        )
        assertEquals(listOf("com.facebook.services"), onlyBloat.map { it.packageName })

        val currentFiltered = AppListExporter.resolveApps(
            allApps = sampleApps,
            filteredApps = sampleApps.take(1),
            currentSortOrder = SortOrder.NAME_ASC,
            config = ExportConfig(scope = ExportScope.CURRENT_FILTERED)
        )
        assertEquals(listOf("org.thoughtcrime.securesms"), currentFiltered.map { it.packageName })

        val customLaunchableEnabled = AppListExporter.resolveApps(
            allApps = sampleApps,
            filteredApps = sampleApps,
            currentSortOrder = SortOrder.NAME_ASC,
            config = ExportConfig(
                scope = ExportScope.CUSTOM_CATEGORIES,
                customCategories = setOf(AppCategory.USER, AppCategory.BLOATWARE),
                includeDisabledApps = false,
                onlyLaunchableApps = true
            )
        )
        assertEquals(listOf("org.thoughtcrime.securesms"), customLaunchableEnabled.map { it.packageName })

        val sortedBySize = AppListExporter.resolveApps(
            allApps = sampleApps,
            filteredApps = sampleApps,
            currentSortOrder = SortOrder.NAME_ASC,
            config = ExportConfig(
                scope = ExportScope.ALL,
                sortOrder = ExportSortOrder.SIZE_DESC
            )
        )
        assertEquals(
            listOf("org.thoughtcrime.securesms", "com.android.settings", "com.facebook.services"),
            sortedBySize.map { it.packageName }
        )
    }

    @Test
    fun exportPdf_metadataAndReportStructureWorkProperly() {
        val groupedConfig = ExportConfig(
            format = ExportFormat.PDF,
            pdfTheme = PdfTheme.DARK,
            includeHeader = true,
            groupByCategory = true,
            selectedFields = setOf(
                ExportField.NAME,
                ExportField.PACKAGE_NAME,
                ExportField.CATEGORY,
                ExportField.VERSION,
                ExportField.SIZE,
                ExportField.PLAY_STORE_URL
            )
        )

        val result = AppListExporter.export(sampleApps, groupedConfig, metadata)
        assertTrue(result.fileName.endsWith(".pdf"))
        assertEquals("application/pdf", result.mimeType)
        assertFalse(result.includeUtf8Bom)
        assertTrue(result.content.contains("AppzX — Lista de Aplicativos"))
        assertTrue(result.content.contains("Signal"))

        val groupedReport = AppListExporter.buildPdfReport(sampleApps, groupedConfig, metadata)
        assertEquals(3, groupedReport.totalApps)
        assertEquals(1, groupedReport.userCount)
        assertEquals(1, groupedReport.bloatwareCount)
        assertEquals(1, groupedReport.systemCount)
        assertEquals(3, groupedReport.sections.size)
        assertEquals("Usuário (1)", groupedReport.sections.first().title)

        val firstRow = groupedReport.sections.first().rows.first()
        assertEquals("Signal", firstRow.title)
        assertEquals("org.thoughtcrime.securesms", firstRow.subtitle)
        assertTrue(firstRow.details.any { it.contains("7.20.1") })
        assertTrue(firstRow.details.any { it.contains("play.google.com/store/apps/details?id=org.thoughtcrime.securesms") })

        val flatReport = AppListExporter.buildPdfReport(
            sampleApps,
            groupedConfig.copy(groupByCategory = false),
            metadata
        )
        assertEquals(1, flatReport.sections.size)
        assertEquals(null, flatReport.sections.first().title)
        assertEquals(3, flatReport.sections.first().rows.size)

        assertEquals(0, AppListExporter.estimatePdfPageCount(0, includeHeader = true, groupByCategory = true))
        assertEquals(1, AppListExporter.estimatePdfPageCount(3, includeHeader = true, groupByCategory = false))
        assertTrue(AppListExporter.estimatePdfPageCount(25, includeHeader = true, groupByCategory = true) >= 3)
    }
}
