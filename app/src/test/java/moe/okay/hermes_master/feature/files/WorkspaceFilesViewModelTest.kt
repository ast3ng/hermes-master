package moe.okay.hermes_master.feature.files

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.nio.file.Files
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import moe.okay.hermes_master.core.network.HermesOkHttpFactory
import moe.okay.hermes_master.core.storage.HermesPreferencesStore
import moe.okay.hermes_master.core.storage.InMemoryCredentialVault
import moe.okay.hermes_master.data.hermes.HermesRepository
import moe.okay.hermes_master.data.hermes.MockHermesClient
import moe.okay.hermes_master.data.hermes.RealHermesClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WorkspaceFilesViewModelTest {
    private val mainExecutor = Executors.newSingleThreadExecutor()
    private val mainDispatcher = mainExecutor.asCoroutineDispatcher()
    private lateinit var testScope: CoroutineScope
    private lateinit var tempDir: java.nio.file.Path
    private lateinit var repository: HermesRepository
    private lateinit var viewModel: WorkspaceFilesViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        tempDir = Files.createTempDirectory("hermes-files-test")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { tempDir.resolve("prefs.preferences_pb").toFile() },
        )
        val prefsStore = HermesPreferencesStore(dataStore)
        val vault = InMemoryCredentialVault()
        val realClient = RealHermesClient(
            okHttpClient = HermesOkHttpFactory.create(enableHttpLogging = false),
            credentialVault = vault,
            appScope = testScope,
        )
        val mockClient = MockHermesClient(scope = testScope, stepDelayMs = 0L)
        repository = HermesRepository(
            preferencesStore = prefsStore,
            credentialVault = vault,
            realClient = realClient,
            mockClient = mockClient,
            appScope = testScope,
        )
        viewModel = WorkspaceFilesViewModel(repository)
    }

    @After
    fun tearDown() {
        runBlocking { testScope.coroutineContext[Job]?.cancelAndJoin() }
        tempDir.toFile().deleteRecursively()
        Dispatchers.resetMain()
        mainDispatcher.close()
    }

    @Test
    fun browseWorkspaceDirectoriesFilterAndPreviewMarkdownImageAndBinaryFiles(): Unit = runBlocking {
        val collector = testScope.launch { viewModel.uiState.collect {} }
        try {
            withTimeout(5_000L) {
                viewModel.initialize(initialPath = null, sessionId = null)
                val initial = viewModel.uiState.first { !it.isLoadingDirectory && it.entries.isNotEmpty() }
                assertEquals("/workspace/hermes-master", initial.currentPath)
                assertTrue(initial.shortcuts.isNotEmpty())

                // Filter by query
                viewModel.updateSearchQuery("README")
                val filtered = viewModel.uiState.first { it.visibleEntries.size == 1 }
                assertEquals("README.md", filtered.visibleEntries.first().name)
                viewModel.updateSearchQuery("")

                // Open markdown file -> rendered by default, toggleable to source
                val readmeEntry = initial.entries.first { it.name == "README.md" }
                viewModel.openEntry(readmeEntry)
                val mdPreview = viewModel.uiState.first { it.previewState is WorkspaceFilePreviewState.Text }
                    .previewState as WorkspaceFilePreviewState.Text
                assertTrue(mdPreview.renderMarkdown)
                assertTrue(mdPreview.preview.text.contains("Hermes Master"))

                viewModel.toggleMarkdownRenderMode()
                val sourcePreview = viewModel.uiState.first {
                    (it.previewState as? WorkspaceFilePreviewState.Text)?.renderMarkdown == false
                }.previewState as WorkspaceFilePreviewState.Text
                assertFalse(sourcePreview.renderMarkdown)

                // Navigate into assets/ and preview PNG image
                val assetsDir = initial.entries.first { it.name == "assets" && it.isDirectory }
                viewModel.openEntry(assetsDir)
                val inAssets = viewModel.uiState.first {
                    !it.isLoadingDirectory && it.currentPath == "/workspace/hermes-master/assets"
                }
                val imgEntry = inAssets.entries.first { it.name == "architecture.png" }
                viewModel.openEntry(imgEntry)
                val imgPreview = viewModel.uiState.first { it.previewState is WorkspaceFilePreviewState.Image }
                    .previewState as WorkspaceFilePreviewState.Image
                assertTrue(imgPreview.bytes.isNotEmpty())

                // Navigate up -> navigate to reports/ -> preview binary PDF
                viewModel.navigateUp()
                val backRoot = viewModel.uiState.first {
                    !it.isLoadingDirectory && it.currentPath == "/workspace/hermes-master"
                }
                val reportsDir = backRoot.entries.first { it.name == "reports" && it.isDirectory }
                viewModel.openEntry(reportsDir)
                val inReports = viewModel.uiState.first {
                    !it.isLoadingDirectory && it.currentPath == "/workspace/hermes-master/reports"
                }
                val pdfEntry = inReports.entries.first { it.name == "release-audit.pdf" }
                viewModel.openEntry(pdfEntry)
                val pdfPreview = viewModel.uiState.first { it.previewState is WorkspaceFilePreviewState.Binary }
                    .previewState as WorkspaceFilePreviewState.Binary
                assertEquals("release-audit.pdf", pdfPreview.fileName)
            }
        } finally {
            collector.cancel()
        }
    }
}
