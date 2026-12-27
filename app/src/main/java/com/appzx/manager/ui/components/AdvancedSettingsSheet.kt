package com.appzx.manager.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.appzx.manager.data.AdbCommandMode
import com.appzx.manager.data.AdvancedSettings
import com.appzx.manager.data.CsvDelimiter
import com.appzx.manager.data.ExportFormat
import com.appzx.manager.data.SortOrder
import com.appzx.manager.data.parsePackageRules

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdvancedSettingsSheet(
    settings: AdvancedSettings,
    onUpdateSettings: (AdvancedSettings) -> Unit,
    onResetSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var customRulesText by remember { mutableStateOf(settings.customBloatwareRules.joinToString("\n")) }
    var ignoredRulesText by remember { mutableStateOf(settings.ignoredBloatwareRules.joinToString("\n")) }

    LaunchedEffect(settings.customBloatwareRules, settings.ignoredBloatwareRules) {
        val currentCustom = parsePackageRules(customRulesText)
        if (currentCustom != settings.customBloatwareRules) {
            customRulesText = settings.customBloatwareRules.joinToString("\n")
        }
        val currentIgnored = parsePackageRules(ignoredRulesText)
        if (currentIgnored != settings.ignoredBloatwareRules) {
            ignoredRulesText = settings.ignoredBloatwareRules.joinToString("\n")
        }
    }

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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Configurações avançadas",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Ajuste filtros, regras de detecção e padrões de exportação.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Section 1: View & Filters
            SettingsSectionCard(
                title = "Visualização e filtros",
                icon = Icons.Rounded.Tune
            ) {
                SettingsSwitchRow(
                    title = "Ocultar apps do sistema por padrão",
                    subtitle = "Inicia o app focando em Usuário e Bloatware",
                    checked = settings.defaultHideSystemApps,
                    onCheckedChange = { checked ->
                        onUpdateSettings(settings.copy(defaultHideSystemApps = checked))
                    }
                )
                SettingsSwitchRow(
                    title = "Mostrar apenas apps abríveis",
                    subtitle = "Esconde pacotes de serviço sem ícone na tela inicial",
                    checked = settings.onlyLaunchableApps,
                    onCheckedChange = { checked ->
                        onUpdateSettings(settings.copy(onlyLaunchableApps = checked))
                    }
                )
                SettingsSwitchRow(
                    title = "Mostrar apenas apps desativados",
                    subtitle = "Útil para revisar pacotes congelados",
                    checked = settings.onlyDisabledApps,
                    onCheckedChange = { checked ->
                        onUpdateSettings(settings.copy(onlyDisabledApps = checked))
                    }
                )
                SettingsSwitchRow(
                    title = "Metadados extras na lista",
                    subtitle = "Exibe versão, origem e Target SDK em cada item",
                    checked = settings.showExtendedMetadata,
                    onCheckedChange = { checked ->
                        onUpdateSettings(settings.copy(showExtendedMetadata = checked))
                    }
                )
                SettingsSwitchRow(
                    title = "Modo lista compacta",
                    subtitle = "Reduz altura e ícones para ver mais apps na tela",
                    checked = settings.compactListMode,
                    onCheckedChange = { checked ->
                        onUpdateSettings(settings.copy(compactListMode = checked))
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Ordenação padrão",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SortOrder.entries.forEach { order ->
                            val isSelected = settings.defaultSortOrder == order
                            SettingsChoiceChip(
                                label = order.label,
                                selected = isSelected,
                                onClick = {
                                    onUpdateSettings(settings.copy(defaultSortOrder = order))
                                }
                            )
                        }
                    }
                }
            }

            // Section 2: Bloatware Detection
            SettingsSectionCard(
                title = "Detecção de bloatware",
                icon = Icons.Rounded.Security
            ) {
                SettingsSwitchRow(
                    title = "Detectar partições OEM/operadora",
                    subtitle = "Marca apps abríveis em /preload, /oem e /carrier",
                    checked = settings.detectPreloadedPartitions,
                    onCheckedChange = { checked ->
                        onUpdateSettings(settings.copy(detectPreloadedPartitions = checked))
                    }
                )
                SettingsSwitchRow(
                    title = "Detectar parceiros pré-instalados",
                    subtitle = "Marca apps comerciais de terceiros vindos de fábrica",
                    checked = settings.detectPreloadedThirdParty,
                    onCheckedChange = { checked ->
                        onUpdateSettings(settings.copy(detectPreloadedThirdParty = checked))
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Regras extras de bloatware",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = customRulesText,
                        onValueChange = { customRulesText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        placeholder = {
                            Text(
                                text = "Ex.: com.oem.loja, com.parceiro.*",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Lista de exceções (ignorar bloatware)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = ignoredRulesText,
                        onValueChange = { ignoredRulesText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        placeholder = {
                            Text(
                                text = "Ex.: com.spotify.music, com.samsung.android.scloud",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                Text(
                    text = "Um pacote por linha ou separados por vírgula. Suporta prefixo com * (ex.: com.exemplo.*).",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilledTonalButton(
                    onClick = {
                        val custom = parsePackageRules(customRulesText)
                        val ignored = parsePackageRules(ignoredRulesText)
                        onUpdateSettings(
                            settings.copy(
                                customBloatwareRules = custom,
                                ignoredBloatwareRules = ignored
                            )
                        )
                        Toast.makeText(
                            context,
                            "Regras aplicadas (${custom.size} extras, ${ignored.size} exceções).",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Aplicar regras de detecção")
                }
            }

            // Section 3: Export Defaults
            SettingsSectionCard(
                title = "Padrões de exportação",
                icon = Icons.Rounded.FileDownload
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Formato inicial",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExportFormat.entries.forEach { format ->
                            SettingsChoiceChip(
                                label = format.shortLabel,
                                selected = settings.defaultExportFormat == format,
                                onClick = {
                                    onUpdateSettings(settings.copy(defaultExportFormat = format))
                                }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Delimitador CSV padrão",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CsvDelimiter.entries.forEach { delimiter ->
                            SettingsChoiceChip(
                                label = delimiter.label,
                                selected = settings.defaultCsvDelimiter == delimiter,
                                onClick = {
                                    onUpdateSettings(settings.copy(defaultCsvDelimiter = delimiter))
                                }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Modo ADB padrão",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AdbCommandMode.entries.forEach { mode ->
                            SettingsChoiceChip(
                                label = mode.label,
                                selected = settings.defaultAdbCommandMode == mode,
                                onClick = {
                                    onUpdateSettings(settings.copy(defaultAdbCommandMode = mode))
                                }
                            )
                        }
                    }
                }

                SettingsSwitchRow(
                    title = "Incluir cabeçalho por padrão",
                    subtitle = "Adiciona título/resumo ou linha de colunas no CSV",
                    checked = settings.defaultIncludeExportHeader,
                    onCheckedChange = { checked ->
                        onUpdateSettings(settings.copy(defaultIncludeExportHeader = checked))
                    }
                )
            }

            // Footer actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onResetSettings()
                        customRulesText = ""
                        ignoredRulesText = ""
                        Toast.makeText(context, "Padrões restaurados.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restaurar", maxLines = 1)
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Concluir",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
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

@Composable
private fun SettingsChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        label = {
            Text(
                text = label,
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
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline,
            selectedBorderColor = Color.Transparent
        )
    )
}
