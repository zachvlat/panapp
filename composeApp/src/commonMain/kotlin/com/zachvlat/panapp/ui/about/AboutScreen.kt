package com.zachvlat.panapp.ui.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.about_description
import com.zachvlat.panapp.resources.language
import com.zachvlat.panapp.resources.language_automatic
import com.zachvlat.panapp.resources.theme
import com.zachvlat.panapp.resources.theme_amoled
import com.zachvlat.panapp.resources.theme_dark
import com.zachvlat.panapp.resources.theme_dynamic
import com.zachvlat.panapp.resources.theme_light
import com.zachvlat.panapp.ui.language.Language
import com.zachvlat.panapp.ui.language.LanguageStore
import com.zachvlat.panapp.ui.theme.ThemeChoice
import com.zachvlat.panapp.ui.theme.ThemeStore
import com.zachvlat.panapp.ui.theme.effectiveTheme
import com.zachvlat.panapp.ui.theme.supportsDynamicColors
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun AboutScreen() = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    Text(stringResource(Res.string.about_description), Modifier.padding(16.dp))
    LanguagePicker()
    ThemePicker()
}

@Composable
private fun LanguagePicker(store: LanguageStore = koinInject()) {
    val choice by store.choice.collectAsStateWithLifecycle()
    Picker(stringResource(Res.string.language), listOf(null) + Language.entries, choice, store::select) { language ->
        when (language) {
            null -> stringResource(Res.string.language_automatic)
            // Each language in its own words, so it can be found from the other one.
            Language.Greek -> "Ελληνικά"
            Language.English -> "English"
        }
    }
}

@Composable
private fun ThemePicker(store: ThemeStore = koinInject()) {
    val choice by store.choice.collectAsStateWithLifecycle()
    val themes = ThemeChoice.entries.filter { it != ThemeChoice.Dynamic || supportsDynamicColors }
    Picker(stringResource(Res.string.theme), themes, effectiveTheme(choice), store::select) { stringResource(it.label) }
}

@Composable
private fun <T> Picker(
    title: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
) {
    Text(
        title,
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
    Column(Modifier.selectableGroup()) {
        options.forEach { option ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(option == selected, role = Role.RadioButton) { onSelect(option) }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = option == selected, onClick = null)
                Text(label(option), Modifier.padding(start = 16.dp))
            }
        }
    }
}

private val ThemeChoice.label
    get() = when (this) {
        ThemeChoice.Light -> Res.string.theme_light
        ThemeChoice.Dark -> Res.string.theme_dark
        ThemeChoice.Amoled -> Res.string.theme_amoled
        ThemeChoice.Dynamic -> Res.string.theme_dynamic
    }
