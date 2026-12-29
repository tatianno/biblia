package io.github.tatianno.biblia.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.preferences.LineSpacing
import io.github.tatianno.biblia.data.preferences.ReadingSettings
import io.github.tatianno.biblia.data.preferences.ThemeMode
import io.github.tatianno.biblia.ui.theme.BibliaThemeTokens
import io.github.tatianno.biblia.ui.theme.DarkInk
import io.github.tatianno.biblia.ui.theme.DarkPaper
import io.github.tatianno.biblia.ui.theme.LightInk
import io.github.tatianno.biblia.ui.theme.LightPaper
import io.github.tatianno.biblia.ui.theme.SepiaInk
import io.github.tatianno.biblia.ui.theme.SepiaPaper
import kotlin.math.roundToInt

private class ThemeOption(val mode: ThemeMode, val label: Int, val paper: Color, val ink: Color)

private val ThemeOptions = listOf(
    ThemeOption(ThemeMode.LIGHT, R.string.theme_light, LightPaper, LightInk),
    ThemeOption(ThemeMode.SEPIA, R.string.theme_sepia, SepiaPaper, SepiaInk),
    ThemeOption(ThemeMode.DARK, R.string.theme_dark, DarkPaper, DarkInk),
)

private class SpacingOption(val spacing: LineSpacing, val label: Int, val gap: Dp)

private val SpacingOptions = listOf(
    SpacingOption(LineSpacing.COMPACT, R.string.spacing_compact, 3.dp),
    SpacingOption(LineSpacing.NORMAL, R.string.spacing_normal, 6.dp),
    SpacingOption(LineSpacing.WIDE, R.string.spacing_wide, 9.dp),
)

/** Ajustes aplicados na hora: o texto atrás do painel serve de prévia. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingSettingsSheet(
    settings: ReadingSettings,
    onThemeChange: (ThemeMode) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (LineSpacing) -> Unit,
    onAbout: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val darkIcons = !BibliaThemeTokens.extras.isDark
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BibliaThemeTokens.extras.chromeBackground,
        contentColor = colors.onBackground,
        scrimColor = Color.Black.copy(alpha = 0.24f),
        // O painel é outra janela, e os ícones do sistema seguem a dele.
        properties = ModalBottomSheetProperties(
            isAppearanceLightStatusBars = darkIcons,
            isAppearanceLightNavigationBars = darkIcons,
        ),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 8.dp),
        ) {
            Label(R.string.theme)
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ThemeOptions.forEach { option ->
                    ThemeCard(option, option.mode == settings.themeMode) { onThemeChange(option.mode) }
                }
            }
            FontSizeControl(settings.fontSizeSp, onFontSizeChange)
            Label(R.string.line_spacing)
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SpacingOptions.forEach { option ->
                    SpacingCard(option, option.spacing == settings.lineSpacing) {
                        onLineSpacingChange(option.spacing)
                    }
                }
            }
            HorizontalDivider(Modifier.padding(top = 20.dp), color = colors.outline)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onAbout)
                    .heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.about),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                )
                Icon(
                    painterResource(R.drawable.ic_next),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Label(text: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(text),
        modifier.padding(bottom = 8.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelLarge,
    )
}

@Composable
private fun RowScope.ThemeCard(option: ThemeOption, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(option.paper)
                .optionBorder(selected),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Aa",
                Modifier.clearAndSetSemantics { },
                color = option.ink,
                fontFamily = FontFamily.Serif,
                fontSize = 26.sp,
            )
        }
        Text(
            stringResource(option.label),
            Modifier.padding(vertical = 6.dp),
            color = if (selected) colors.onBackground else colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun FontSizeControl(fontSizeSp: Float, onChange: (Float) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(R.string.font_size)
    // O valor local acompanha o dedo sem esperar a gravação.
    var size by remember { mutableFloatStateOf(fontSizeSp) }
    Row(Modifier.padding(top = 12.dp)) {
        Label(R.string.font_size, Modifier.weight(1f))
        Text(size.roundToInt().toString(), style = MaterialTheme.typography.labelLarge)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("A", Modifier.clearAndSetSemantics { }, fontFamily = FontFamily.Serif, fontSize = 16.sp)
        Slider(
            value = size,
            onValueChange = {
                val rounded = it.roundToInt().toFloat()
                if (rounded != size) {
                    size = rounded
                    onChange(rounded)
                }
            },
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = label },
            valueRange = ReadingSettings.MIN_FONT_SIZE_SP..ReadingSettings.MAX_FONT_SIZE_SP,
            steps = (ReadingSettings.MAX_FONT_SIZE_SP - ReadingSettings.MIN_FONT_SIZE_SP).toInt() - 1,
            colors = SliderDefaults.colors(
                inactiveTrackColor = colors.outline,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
        Text("A", Modifier.clearAndSetSemantics { }, fontFamily = FontFamily.Serif, fontSize = 28.sp)
    }
}

@Composable
private fun RowScope.SpacingCard(option: SpacingOption, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(option.label)
    Column(
        Modifier
            .weight(1f)
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.background else colors.primaryContainer)
            .optionBorder(selected)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(option.gap, Alignment.CenterVertically),
    ) {
        repeat(3) {
            Box(
                Modifier
                    .width(32.dp)
                    .height(1.8.dp)
                    .background(colors.onBackground),
            )
        }
    }
}

@Composable
private fun Modifier.optionBorder(selected: Boolean): Modifier {
    val colors = MaterialTheme.colorScheme
    return border(
        if (selected) 2.5.dp else 1.dp,
        if (selected) colors.primary else colors.outline,
        RoundedCornerShape(12.dp),
    )
}
