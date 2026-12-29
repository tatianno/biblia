package io.github.tatianno.biblia.ui.about

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.ui.components.BackButton

private const val LICENSE_URL = "https://creativecommons.org/licenses/by/3.0/br/"
private const val TRANSLATION_URL = "https://sites.google.com/site/biblialivre/"
private const val FILES_URL = "https://github.com/damarals/biblias"
private const val FONT_LICENSE_URL =
    "https://github.com/tatianno/biblia/blob/main/licenses/EBGaramond-OFL.txt"
private const val CODE_URL = "https://github.com/tatianno/biblia"

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val version = remember(context) { versionName(context) }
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
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 40.dp),
            ) {
                Text(
                    stringResource(R.string.cover_description),
                    style = MaterialTheme.typography.displaySmall,
                )
                Text(
                    stringResource(R.string.about_version, version),
                    Modifier.padding(top = 4.dp, bottom = 12.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Paragraph(R.string.about_app)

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

                Heading(R.string.about_code_title)
                Link(R.string.about_code, CODE_URL)
            }
        }
    }
}

private fun versionName(context: Context): String =
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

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
