package com.iamvitaljt.bancosteno.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.domain.util.FileNameUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopMenuBar(
    activeFileName: String,
    isDirty: Boolean,
    isAutoSaveEnabled: Boolean,
    isJustSaved: Boolean,
    onOpenDrawer: () -> Unit,
    onSave: () -> Unit
) {
    val cleanName = FileNameUtils.cleanFileName(activeFileName)
    val displayTitle = if (isDirty) {
        "$cleanName ${stringResource(R.string.unsaved_tag)}"
    } else {
        cleanName
    }

    val currentIcon = when {
        isJustSaved -> Icons.Default.CheckCircle
        !isDirty -> Icons.Default.Check
        isAutoSaveEnabled -> Icons.Default.Sync
        else -> Icons.Default.Save
    }

    val currentIconTint = when {
        isJustSaved -> MaterialTheme.colorScheme.primary
        !isDirty -> MaterialTheme.colorScheme.primary
        isAutoSaveEnabled -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }

    TopAppBar(
        title = {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleMedium
            )
        },
        navigationIcon = {
            IconButton(onClick = onOpenDrawer) {
                Icon(imageVector = Icons.Default.Menu, contentDescription = "Menu")
            }
        },
        actions = {
            IconButton(onClick = onSave) {
                AnimatedContent(
                    targetState = currentIcon,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.8f)) togetherWith
                                (fadeOut(animationSpec = tween(180)) + scaleOut(targetScale = 0.8f))
                    },
                    label = "SaveIconAnimation"
                ) { icon ->
                    Icon(
                        imageVector = icon,
                        contentDescription = stringResource(R.string.save),
                        tint = currentIconTint
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}
