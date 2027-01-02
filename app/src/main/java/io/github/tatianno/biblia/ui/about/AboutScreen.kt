package io.github.tatianno.biblia.ui.about

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.ui.components.BackButton

private const val LICENSE_URL = "https://creativecommons.org/licenses/by/3.0/br/"
private const val TRANSLATION_URL = "https://sites.google.com/site/biblialivre/"
private const val FILES_URL = "https://github.com/damarals/biblias"
private const val FONT_LICENSE_URL =
    "https://github.com/tatianno/biblia/blob/main/licenses/EBGaramond-OFL.txt"
private const val REPOSITORY = "github.com/tatianno/biblia"

/** O cartão de cima segue o Sobre do AmpSim para computador; abaixo dele, os créditos e os dados. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Text(
                stringResource(R.string.about),
                Modifier.padding(start = 4.dp),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 40.dp),
            ) {
                Card(context)

                Heading(R.string.about_text_title)
                Paragraph(R.string.about_text_credit)
                Link(R.string.about_text_license, LICENSE_URL)
                Link(R.string.about_text_source, TRANSLATION_URL)
                Paragraph(R.string.about_text_changes)
                Link(R.string.about_text_files, FILES_URL)

                Heading(R.string.about_font_title)
                Paragraph(R.string.about_font)
                Link(R.string.about_font_license, FONT_LICENSE_URL)

                Heading(R.string.about_data_title)
                Paragraph(R.string.about_data)
            }
        }
    }
}

/** O ícone, a versão, o repositório e o contato. */
@Composable
private fun Card(context: Context) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CardHeader(context)
        Line(R.string.about_repository, REPOSITORY, R.string.about_open) {
            open(context, "https://$REPOSITORY")
        }
        Line(
            R.string.about_contact, stringResource(R.string.about_issues), R.string.about_write,
        ) {
            open(context, "https://$REPOSITORY/issues")
        }
    }
}

@Composable
private fun CardHeader(context: Context) {
    val side = 88.dp
    val pixels = with(LocalDensity.current) { side.roundToPx() }
    val icon = remember(context, pixels) {
        context.packageManager.getApplicationIcon(context.packageName)
            .toBitmap(pixels, pixels).asImageBitmap()
    }
    val version = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    Row(
        Modifier.padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Image(icon, null, Modifier.size(side))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.cover_description),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp, lineHeight = 30.sp),
            )
            Text(
                stringResource(R.string.about_version, version),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.about_app),
                Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Um dado e o que fazer com ele. Sem largura para os dois, o valor desce para baixo do nome. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Line(label: Int, value: String, action: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlowRow(Modifier.weight(1f), itemVerticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(label),
                Modifier.width(92.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
        FilledTonalButton(onClick) { Text(stringResource(action)) }
    }
}

/** Abre [url] no navegador. Sem nenhum, diz o que não abriu. */
private fun open(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        val message = context.getString(R.string.about_cannot_open, url)
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun Heading(text: Int) {
    Text(
        stringResource(text),
        Modifier
            .padding(top = 28.dp, bottom = 4.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
}

@Composable
private fun Paragraph(text: Int) {
    Text(
        stringResource(text),
        Modifier.padding(vertical = 4.dp),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp, lineHeight = 24.sp),
    )
}

@Composable
private fun Link(text: Int, url: String) {
    val label = stringResource(text)
    Text(
        buildAnnotatedString { withLink(LinkAnnotation.Url(url)) { append(label) } },
        Modifier.padding(vertical = 8.dp),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp, lineHeight = 24.sp),
    )
}
