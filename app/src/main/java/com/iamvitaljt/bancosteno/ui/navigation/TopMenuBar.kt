package com.iamvitaljt.bancosteno.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.domain.util.FileNameUtils
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopMenuBar(
    activeFileName: String,
    isDirty: Boolean,
    isAutoSaveEnabled: Boolean,
    isJustSaved: Boolean,
    onOpenSettings: () -> Unit,
    onSave: () -> Unit
) {
    val cleanName = FileNameUtils.cleanFileName(activeFileName)
    val displayTitle = if (isDirty) {
        "$cleanName ${stringResource(R.string.unsaved_tag)}"
    } else {
        cleanName
    }

    val isAmoled = MaterialTheme.colorScheme.background == Color.Black
    val barContainerColor = if (isAmoled) Color.Black else MaterialTheme.colorScheme.primary
    val barContentColor = if (isAmoled) Color.White else MaterialTheme.colorScheme.onPrimary

    val currentIcon = when {
        isJustSaved -> LucideIcons.SaveCheck
        !isDirty -> LucideIcons.Check
        isAutoSaveEnabled -> LucideIcons.Refresh
        else -> LucideIcons.SavePen
    }

    val currentIconTint = when {
        isJustSaved || !isDirty -> barContentColor
        isAutoSaveEnabled -> barContentColor.copy(alpha = 0.85f)
        else -> Color(0xFFFFD54F) // Dorado/ámbar de advertencia de cambios sin guardar
    }

    TopAppBar(
        title = {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleMedium
            )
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
                ) { iconRes ->
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = stringResource(R.string.save),
                        tint = currentIconTint
                    )
                }
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(id = LucideIcons.Settings),
                    contentDescription = stringResource(R.string.settings),
                    tint = barContentColor
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = barContainerColor,
            titleContentColor = barContentColor
        )
    )
}
