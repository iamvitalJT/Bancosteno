package com.iamvitaljt.bancosteno.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.domain.util.FileNameUtils

@Composable
fun NavDrawerContent(
    activeFileName: String,
    onOpenPreferences: () -> Unit,
    onOpen: () -> Unit,
    onRefresh: () -> Unit = {},
    onSave: () -> Unit,
    onSaveAs: () -> Unit,
    onOpenInfo: () -> Unit,
    onExit: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenPayees: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenScheduled: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    val cleanName = FileNameUtils.cleanFileName(activeFileName)
    var isFileSectionExpanded by remember { mutableStateOf(true) }

    ModalDrawerSheet {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = cleanName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // 1. Preferencias
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.preferences)) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onOpenPreferences()
                    }
                )

                // 2. Separador
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // 3. Archivo con flechita (KeyboardArrowDown / KeyboardArrowRight)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isFileSectionExpanded = !isFileSectionExpanded }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.file_menu_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        imageVector = if (isFileSectionExpanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Opciones desplegables de Archivo
                AnimatedVisibility(
                    visible = isFileSectionExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.padding(start = 16.dp)) {
                        // - Abrir
                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.open)) },
                            icon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                            selected = false,
                            onClick = {
                                onCloseDrawer()
                                onOpen()
                            }
                        )

                        // - Actualizar
                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.refresh)) },
                            icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                            selected = false,
                            onClick = {
                                onCloseDrawer()
                                onRefresh()
                            }
                        )

                        // - Guardar
                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.save)) },
                            icon = { Icon(Icons.Default.Save, contentDescription = null) },
                            selected = false,
                            onClick = {
                                onCloseDrawer()
                                onSave()
                            }
                        )

                        // - Guardar como
                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.save_as)) },
                            icon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null) },
                            selected = false,
                            onClick = {
                                onCloseDrawer()
                                onSaveAs()
                            }
                        )

                        // - Información
                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.info)) },
                            icon = { Icon(Icons.Default.Info, contentDescription = null) },
                            selected = false,
                            onClick = {
                                onCloseDrawer()
                                onOpenInfo()
                            }
                        )

                        // - Salir
                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.exit)) },
                            icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                            selected = false,
                            onClick = {
                                onCloseDrawer()
                                onExit()
                            }
                        )
                    }
                }

                // 4. Separador
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // 5. Gestor de Cuentas
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_accounts)) },
                    icon = { Icon(Icons.Default.AccountBalance, contentDescription = null) },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onOpenAccounts()
                    }
                )

                // 6. Gestor de Beneficiarios
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_payees)) },
                    icon = { Icon(Icons.Default.Person, contentDescription = null) },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onOpenPayees()
                    }
                )

                // 7. Gestor de Categorías
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_categories)) },
                    icon = { Icon(Icons.Default.Category, contentDescription = null) },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onOpenCategories()
                    }
                )

                // 8. Programadas y Plantillas
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_scheduled)) },
                    icon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onOpenScheduled()
                    }
                )
            }

            // Footer credits
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_version_label, com.iamvitaljt.bancosteno.BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
