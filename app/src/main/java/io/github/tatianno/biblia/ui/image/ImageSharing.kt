package io.github.tatianno.biblia.ui.image

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val NotFileName = Regex("""[^\p{L}\p{N}]+""")

/** Grava a imagem no cache do app e devolve o endereço que outros aplicativos podem abrir. */
suspend fun saveImage(context: Context, image: ImageBitmap, reference: String): Uri =
    withContext(Dispatchers.IO) {
        val folder = File(context.cacheDir, "shared").apply { mkdirs() }
        // Quem recebeu uma imagem há pouco ainda pode estar lendo o arquivo.
        val expired = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(1)
        folder.listFiles()?.filter { it.lastModified() < expired }?.forEach { it.delete() }

        val name = reference.replace(NotFileName, "-").take(60).trim('-')
        val file = File(folder, "$name-${System.currentTimeMillis()}.png")
        file.outputStream().use {
            if (!image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)) {
                throw IOException()
            }
        }
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

fun shareImage(context: Context, uri: Uri, title: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // O ClipData leva a permissão de leitura também à miniatura do menu.
    send.clipData = ClipData.newRawUri(title, uri)
    context.startActivity(Intent.createChooser(send, title))
}
