// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.delugelauncher.R
import dev.delugelauncher.data.LanguagePrefs

/**
 * One selectable language.
 *
 * [tag] is the BCP-47 tag stored in the preference, and [label] is the language's own name
 * — deliberately not translated: a list of languages is the one screen where reading the
 * name in the language you do not speak yet is the point.
 */
private data class LanguageOption(val tag: String?, val label: String)

private val LANGUAGES = listOf(
    LanguageOption(null, "System default"),
    LanguageOption("en", "English"),
    LanguageOption("zh-CN", "\u7b80\u4f53\u4e2d\u6587"),
    LanguageOption("zh-TW", "\u7e41\u9ad4\u4e2d\u6587"),
    LanguageOption("ja", "\u65e5\u672c\u8a9e"),
    LanguageOption("ko", "\ud55c\uad6d\uc5b4"),
    LanguageOption("de", "Deutsch"),
    LanguageOption("es", "Español"),
    LanguageOption("fr", "Français"),
    LanguageOption("it", "Italiano"),
    LanguageOption("pt-BR", "Português (Brasil)"),
    LanguageOption("ru", "Русский"),
)

/** The tag currently in force, or null while the system's own language is being used. */
fun currentLanguageTag(context: Context): String? = LanguagePrefs.read(context)

/**
 * Picks the launcher's own language.
 *
 * Choosing one recreates the Activity: the language is applied by wrapping every Context,
 * which happens before the first composition, so a running screen has to be built again to
 * change what it says. That is the same restart Android's own per-app language does, and it
 * is why the choice is written before the call rather than after it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val selected = currentLanguageTag(context)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_language)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            items(LANGUAGES) { option ->
                val isSelected = when {
                    option.tag == null -> selected == null
                    selected == null -> false
                    else -> selected.startsWith(option.tag)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            LanguagePrefs.write(context, option.tag)
                            context.findActivity()?.recreate()
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = isSelected, onClick = null)
                    Spacer(Modifier.width(16.dp))
                    Text(
                        text = option.tag?.let { LanguagePrefs.displayName(it) }
                            ?: stringResource(R.string.settings_language_system),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

/** The Activity behind a Context, which a Compose `LocalContext` is wrapped inside. */
private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
