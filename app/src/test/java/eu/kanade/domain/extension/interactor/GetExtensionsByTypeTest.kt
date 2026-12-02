package eu.kanade.domain.extension.interactor

import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.model.Extension
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mihon.domain.extension.model.ContentWarning
import mihon.domain.extension.model.ExtensionStore
import org.junit.jupiter.api.Test

class GetExtensionsByTypeTest {

    private val store = ExtensionStore(
        indexUrl = "https://example.com/index.min.json",
        name = "Test Store",
        badgeLabel = "TEST",
        signingKey = "key",
        contact = ExtensionStore.Contact(website = "https://example.com", discord = null),
        isLegacy = true,
        extensionListUrl = null,
        iconUrl = null,
    )

    @Test
    fun `filtered not-loaded extensions are excluded from updates and notLoaded`() = runTest {
        val enabledLanguages = MutableStateFlow(setOf("en"))
        val enabledContentWarnings = MutableStateFlow(setOf(ContentWarning.SAFE))
        val preferences = mockk<SourcePreferences> {
            every { this@mockk.enabledLanguages.changes() } returns enabledLanguages
            every { this@mockk.enabledContentWarnings.changes() } returns enabledContentWarnings
        }

        val filteredNsfw = Extension.NotLoaded(
            name = "Hidden 18+",
            pkgName = "eu.kanade.tachiyomi.extension.en.hidden",
            versionName = "1.0",
            versionCode = 1L,
            isShared = true,
            contentWarning = ContentWarning.NSFW,
            signatures = listOf("key"),
            hasUpdate = true,
            reason = Extension.NotLoaded.Reason.Filtered,
        )
        val untrustedSafe = Extension.NotLoaded(
            name = "Untrusted Safe",
            pkgName = "eu.kanade.tachiyomi.extension.en.untrusted",
            versionName = "1.0",
            versionCode = 1L,
            isShared = true,
            contentWarning = ContentWarning.SAFE,
            signatures = listOf("key"),
            hasUpdate = true,
            reason = Extension.NotLoaded.Reason.Untrusted("key"),
        )

        val extensionManager = mockk<ExtensionManager> {
            every { loadedExtensionsFlow } returns MutableStateFlow(emptyList())
            every { notLoadedExtensionsFlow } returns MutableStateFlow(listOf(filteredNsfw, untrustedSafe))
            every { availableExtensionsFlow } returns MutableStateFlow(emptyList())
        }

        val result = GetExtensionsByType(preferences, extensionManager).subscribe().first()

        result.updates shouldContainExactly listOf(untrustedSafe)
        result.notLoaded.shouldBeEmpty()
    }

    @Test
    fun `available extensions react to enabledContentWarnings changes`() = runTest {
        val enabledLanguages = MutableStateFlow(setOf("en"))
        val enabledContentWarnings = MutableStateFlow(setOf(ContentWarning.SAFE))
        val preferences = mockk<SourcePreferences> {
            every { this@mockk.enabledLanguages.changes() } returns enabledLanguages
            every { this@mockk.enabledContentWarnings.changes() } returns enabledContentWarnings
        }

        val safeAvailable = Extension.Available(
            name = "Safe Source",
            pkgName = "eu.kanade.tachiyomi.extension.en.safe",
            versionName = "1.0",
            versionCode = 1L,
            libVersion = 1.5,
            lang = "en",
            contentWarning = ContentWarning.SAFE,
            sources = listOf(
                Extension.Available.Source(
                    id = 1L,
                    lang = "en",
                    name = "Safe Source",
                    baseUrl = "https://safe.example",
                ),
            ),
            apkUrl = "safe.apk",
            iconUrl = "safe.png",
            store = store,
        )
        val nsfwAvailable = Extension.Available(
            name = "NSFW Source",
            pkgName = "eu.kanade.tachiyomi.extension.en.nsfw",
            versionName = "1.0",
            versionCode = 1L,
            libVersion = 1.5,
            lang = "en",
            contentWarning = ContentWarning.NSFW,
            sources = listOf(
                Extension.Available.Source(
                    id = 2L,
                    lang = "en",
                    name = "NSFW Source",
                    baseUrl = "https://nsfw.example",
                ),
            ),
            apkUrl = "nsfw.apk",
            iconUrl = "nsfw.png",
            store = store,
        )

        val extensionManager = mockk<ExtensionManager> {
            every { loadedExtensionsFlow } returns MutableStateFlow(emptyList())
            every { notLoadedExtensionsFlow } returns MutableStateFlow(emptyList())
            every { availableExtensionsFlow } returns MutableStateFlow(listOf(safeAvailable, nsfwAvailable))
        }

        val flow = GetExtensionsByType(preferences, extensionManager).subscribe()

        flow.first().available.map { it.name } shouldContainExactly listOf("Safe Source")

        enabledContentWarnings.value = setOf(ContentWarning.SAFE, ContentWarning.NSFW)
        flow.first().available.map { it.name } shouldContainExactly listOf("NSFW Source", "Safe Source")
    }
}
