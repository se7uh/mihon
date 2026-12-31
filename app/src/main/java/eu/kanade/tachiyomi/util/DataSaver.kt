package eu.kanade.tachiyomi.util

import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.domain.source.service.SourcePreferences.DataSaver.BANDWIDTH_HERO
import eu.kanade.domain.source.service.SourcePreferences.DataSaver.NONE
import eu.kanade.domain.source.service.SourcePreferences.DataSaver.WSRV_NL
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import okhttp3.Response
import tachiyomi.core.common.preference.Preference
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

interface DataSaver {

    fun compress(imageUrl: String): String

    companion object {
        val NoOp = object : DataSaver {
            override fun compress(imageUrl: String): String {
                return imageUrl
            }
        }

        suspend fun getImage(source: HttpSource, page: Page, dataSaver: DataSaver, existingSize: Long = 0L): Response {
            val imageUrl = page.imageUrl ?: return source.getImage(page, existingSize)
            val originalImageUrl = imageUrl
            page.imageUrl = dataSaver.compress(imageUrl)
            return try {
                source.getImage(page, existingSize)
            } finally {
                page.imageUrl = originalImageUrl
            }
        }
    }
}

fun DataSaver(source: Source, preferences: SourcePreferences): DataSaver {
    val dataSaver = preferences.dataSaver().get()
    if (dataSaver != NONE && source.id.toString() in preferences.dataSaverExcludedSources().get()) {
        return DataSaver.NoOp
    }
    return createDataSaver(dataSaver, preferences)
}

@JvmName("DataSaverNullable")
fun DataSaver(source: Source?, preferences: SourcePreferences): DataSaver {
    if (source != null) return DataSaver(source, preferences)
    return createDataSaver(preferences.dataSaver().get(), preferences)
}

private fun createDataSaver(type: SourcePreferences.DataSaver, preferences: SourcePreferences): DataSaver {
    return when (type) {
        NONE -> DataSaver.NoOp
        BANDWIDTH_HERO -> BandwidthHeroDataSaver(preferences)
        WSRV_NL -> WsrvNlDataSaver(preferences)
    }
}

private class BandwidthHeroDataSaver(preferences: SourcePreferences) : DataSaver {
    private val dataSavedServer = preferences.dataSaverServer().get().trimEnd('/')
    private val apiKey = preferences.dataSaverApiKey().get().trim()

    private val ignoreJpg = preferences.dataSaverIgnoreJpeg().get()
    private val ignoreGif = preferences.dataSaverIgnoreGif().get()

    private val format = preferences.dataSaverImageFormatJpeg().toIntRepresentation()
    private val quality = preferences.dataSaverImageQuality().get()
    private val colorBW = preferences.dataSaverColorBW().toIntRepresentation()
    private val avifEnabled = preferences.dataSaverAvif().toIntRepresentation()

    override fun compress(imageUrl: String): String {
        return if (dataSavedServer.isNotBlank() && !imageUrl.contains(dataSavedServer)) {
            when {
                imageUrl.contains(
                    ".jpeg",
                    true,
                ) || imageUrl.contains(".jpg", true) -> if (ignoreJpg) imageUrl else getUrl(imageUrl)
                imageUrl.contains(".gif", true) -> if (ignoreGif) imageUrl else getUrl(imageUrl)
                else -> getUrl(imageUrl)
            }
        } else {
            imageUrl
        }
    }

    private fun getUrl(imageUrl: String): String {
        // Network Request sent for the Bandwidth Hero Proxy server
        return buildBandwidthHeroUrl(dataSavedServer, format, quality, colorBW, avifEnabled, imageUrl, apiKey)
    }

    private fun Preference<Boolean>.toIntRepresentation() = if (get()) "1" else "0"
}

internal fun buildBandwidthHeroUrl(
    server: String,
    format: String,
    quality: Int,
    colorBW: String,
    avifEnabled: String,
    imageUrl: String,
    apiKey: String = "",
): String {
    val encodedImageUrl = URLEncoder.encode(imageUrl, StandardCharsets.UTF_8.toString())
    val encodedApiKey = URLEncoder.encode(apiKey, StandardCharsets.UTF_8.toString())
    val apiKeyParam = if (apiKey.isNotBlank()) "&key=$encodedApiKey" else ""
    return "$server/?jpeg=$format&l=$quality&bw=$colorBW&avif=$avifEnabled&url=$encodedImageUrl$apiKeyParam"
}

private class WsrvNlDataSaver(preferences: SourcePreferences) : DataSaver {
    private val ignoreJpg = preferences.dataSaverIgnoreJpeg().get()
    private val ignoreGif = preferences.dataSaverIgnoreGif().get()

    private val format = preferences.dataSaverImageFormatJpeg().get()
    private val quality = preferences.dataSaverImageQuality().get()

    override fun compress(imageUrl: String): String {
        return when {
            imageUrl.contains(
                ".jpeg",
                true,
            ) || imageUrl.contains(".jpg", true) -> if (ignoreJpg) imageUrl else getUrl(imageUrl)
            imageUrl.contains(".gif", true) -> if (ignoreGif) imageUrl else getUrl(imageUrl)
            else -> getUrl(imageUrl)
        }
    }

    private fun getUrl(imageUrl: String): String {
        // Network Request sent to wsrv
        return "https://wsrv.nl/?url=$imageUrl" +
            if (imageUrl.contains(".webp", true) || imageUrl.contains(".gif", true)) {
                if (!format) {
                    // Preserve output image extension for animated images(.webp and .gif)
                    "&q=$quality&n=-1"
                } else {
                    // Do not preserve output Extension if User asked to convert into Jpeg
                    "&output=jpg&q=$quality&n=-1"
                }
            } else {
                if (format) {
                    "&output=jpg&q=$quality"
                } else {
                    "&output=webp&q=$quality"
                }
            }
    }
}
