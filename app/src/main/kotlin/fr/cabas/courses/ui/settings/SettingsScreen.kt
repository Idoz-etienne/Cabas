package fr.cabas.courses.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.courses.BuildConfig
import fr.cabas.courses.R
import fr.cabas.courses.data.BackupRepository
import fr.cabas.courses.data.StoreRepository
import fr.cabas.courses.data.ThemeChoice
import fr.cabas.courses.data.ThemePreference
import fr.cabas.courses.ui.common.CardShape
import fr.cabas.courses.ui.common.FormColumn
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.card
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.CoroutineScope

/** US-08, et l'accès au mode d'emploi */
@Composable
fun SettingsScreen(
    theme: ThemePreference,
    stores: StoreRepository,
    backups: BackupRepository,
    appScope: CoroutineScope,
    onBack: () -> Unit,
    onGuide: () -> Unit,
) {
    val current by theme.choice.collectAsStateWithLifecycle()
    val colors = CabasTheme.colors
    Screen {
        Header(stringResource(R.string.settings), onBack)
        FormColumn {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.help),
                    Modifier.semantics { heading() },
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .card()
                        .clip(CardShape)
                        .clickable(role = Role.Button, onClick = onGuide)
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.guide), Modifier.weight(1f))
                    Icon(
                        painterResource(R.drawable.ic_back),
                        null,
                        Modifier.scale(scaleX = -1f, scaleY = 1f),
                        tint = colors.secondary,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.theme),
                    Modifier.semantics { heading() },
                    fontWeight = FontWeight.Bold,
                )
                Column(Modifier.fillMaxWidth().card().clip(CardShape).selectableGroup()) {
                    ThemeChoice.entries.forEachIndexed { index, choice ->
                        if (index > 0) HorizontalDivider(color = colors.chip)
                        ThemeRow(choice, choice == current) { theme.set(choice) }
                    }
                }
            }
            BackupSection(stores, backups, appScope)
            Text(
                stringResource(R.string.version, BuildConfig.VERSION_NAME),
                Modifier.fillMaxWidth(),
                fontSize = 13.sp,
                color = colors.secondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ThemeRow(choice: ThemeChoice, selected: Boolean, onSelect: () -> Unit) {
    val colors = CabasTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(24.dp).border(2.dp, colors.secondary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(12.dp).background(colors.text, CircleShape))
        }
        Text(
            stringResource(
                when (choice) {
                    ThemeChoice.Phone -> R.string.theme_phone
                    ThemeChoice.Light -> R.string.theme_light
                    ThemeChoice.Dark -> R.string.theme_dark
                },
            ),
        )
    }
}
