package moe.okay.hermes_master.core.network

import java.util.Base64
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import moe.okay.hermes_master.core.model.GatewayAuthMode
import moe.okay.hermes_master.core.model.GatewayNodeConfig
import moe.okay.hermes_master.core.model.GatewayNodeSecret
import moe.okay.hermes_master.core.model.NodeKind
import moe.okay.hermes_master.core.model.WorkspaceShortcutKind
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HermesRestClientFilesTest {
    private lateinit var server: MockWebServer
    private lateinit var restClient: HermesRestClient
    private lateinit var node: GatewayNodeConfig
    private val secret = GatewayNodeSecret(nodeId = "test-node", bearerToken = "tok-files")

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        restClient = HermesRestClient(HermesOkHttpFactory.create(enableHttpLogging = false))
        node = GatewayNodeConfig(
            id = "test-node",
            name = "Test Gateway",
            baseUrl = server.url("/").toString().trimEnd('/'),
            kind = NodeKind.LOCAL_LOOPBACK,
            authMode = GatewayAuthMode.BEARER_TOKEN,
            allowInsecureCleartext = true,
        )
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun fileBrowserAndAttachmentEndpoints_parseGatewayPayloadsCorrectly() = runBlocking {
        // 1. /api/fs/default-cwd
        server.enqueue(
            MockResponse.Builder()
                .body("""{"cwd":"/home/ast/work","branch":"feature/files"}""")
                .build(),
        )
        val cwdRes = restClient.getDefaultCwd(node, secret, "default") as RestResult.Success
        assertEquals("/home/ast/work", cwdRes.value.cwd)
        assertEquals("feature/files", cwdRes.value.branch)
        assertEquals("Bearer tok-files", server.takeRequest().headers["Authorization"])

        // 2. /api/chat/workspaces
        server.enqueue(
            MockResponse.Builder()
                .body(
                    """
                    {
                      "default_cwd": "/home/ast/work",
                      "home": "/home/ast",
                      "projects": [
                        {"id": "p_1", "name": "Hermes Master", "folders": [{"path": "/home/ast/hermes-master", "is_primary": true}]}
                      ],
                      "repos": [
                        {"root": "/home/ast/hermes-agent", "label": "hermes-agent", "sessions": 4}
                      ]
                    }
                    """.trimIndent(),
                )
                .build(),
        )
        val catRes = restClient.getChatWorkspaces(node, secret, "default") as RestResult.Success
        assertEquals("/home/ast/work", catRes.value.defaultCwd)
        assertEquals(4, catRes.value.shortcuts.size)
        assertEquals(WorkspaceShortcutKind.DEFAULT_CWD, catRes.value.shortcuts[0].kind)
        assertEquals(WorkspaceShortcutKind.PROJECT, catRes.value.shortcuts[1].kind)
        assertEquals(WorkspaceShortcutKind.REPO, catRes.value.shortcuts[2].kind)
        assertEquals(4, catRes.value.shortcuts[2].sessionCount)
        assertEquals(WorkspaceShortcutKind.HOME, catRes.value.shortcuts[3].kind)
        server.takeRequest()

        // 3. /api/fs/list
        server.enqueue(
            MockResponse.Builder()
                .body(
                    """
                    {
                      "entries": [
                        {"name": "app", "path": "/home/ast/work/app", "isDirectory": true},
                        {"name": "README.md", "path": "/home/ast/work/README.md", "isDirectory": false}
                      ]
                    }
                    """.trimIndent(),
                )
                .build(),
        )
        val listRes = restClient.listFsDirectory(node, secret, "/home/ast/work", "default") as RestResult.Success
        assertEquals(2, listRes.value.entries.size)
        assertTrue(listRes.value.entries[0].isDirectory)
        assertFalse(listRes.value.entries[1].isDirectory)
        assertEquals("/home/ast", listRes.value.parentPath)
        server.takeRequest()

        // 4. /api/fs/read-text
        server.enqueue(
            MockResponse.Builder()
                .body(
                    """
                    {
                      "binary": false,
                      "byteSize": 24,
                      "language": "markdown",
                      "mimeType": "text/markdown",
                      "path": "/home/ast/work/README.md",
                      "text": "# Hello Hermes\n",
                      "truncated": false
                    }
                    """.trimIndent(),
                )
                .build(),
        )
        val textRes = restClient.readFsText(node, secret, "/home/ast/work/README.md", "default", "s-1") as RestResult.Success
        assertEquals("README.md", textRes.value.fileName)
        assertEquals("markdown", textRes.value.language)
        assertEquals("# Hello Hermes\n", textRes.value.text)
        assertFalse(textRes.value.binary)
        val textReq = server.takeRequest()
        assertTrue(textReq.url.encodedQuery.orEmpty().contains("session_id=s-1"))

        // 5. /api/fs/read-data-url
        val imgBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1, 2, 3)
        val b64 = Base64.getEncoder().encodeToString(imgBytes)
        server.enqueue(
            MockResponse.Builder()
                .body("""{"dataUrl":"data:image/png;base64,$b64"}""")
                .build(),
        )
        val dataUrlRes = restClient.readFsDataUrl(node, secret, "/home/ast/work/chart.png", "default", "s-1") as RestResult.Success
        assertArrayEquals(imgBytes, dataUrlRes.value.first)
        assertEquals("image/png", dataUrlRes.value.second)
        server.takeRequest()

        // 6. /api/fs/download
        val csvBytes = "a,b\n1,2\n".toByteArray()
        server.enqueue(
            MockResponse.Builder()
                .setHeader("Content-Type", "text/csv; charset=utf-8")
                .setHeader("Content-Disposition", "attachment; filename=\"metrics.csv\"")
                .body(String(csvBytes))
                .build(),
        )
        val dlRes = restClient.downloadFsFile(node, secret, "/home/ast/work/out.csv", "default", "s-1") as RestResult.Success
        assertEquals("metrics.csv", dlRes.value.fileName)
        assertEquals("text/csv", dlRes.value.mimeType)
        assertArrayEquals(csvBytes, dlRes.value.bytes)
        server.takeRequest()

        // 7. /api/media/proxy
        server.enqueue(
            MockResponse.Builder()
                .body("""{"data_url":"data:image/png;base64,$b64"}""")
                .build(),
        )
        val proxyRes = restClient.proxyRemoteMedia(node, secret, "https://fal.media/files/img.png", "default") as RestResult.Success
        assertArrayEquals(imgBytes, proxyRes.value)
        server.takeRequest()

        // 8. /api/chat/file-upload
        server.enqueue(
            MockResponse.Builder()
                .body("""{"ok":true,"path":"/home/ast/.hermes/uploads/notes.txt","size":5,"staged_upload":{"profile_home":"/home/ast/.hermes","path":"uploads/notes.txt"}}""")
                .build(),
        )
        val uploadRes = restClient.uploadChatFile(
            node = node,
            secret = secret,
            fileName = "notes.txt",
            mimeType = "text/plain",
            bytes = "hello".toByteArray(),
            profile = "default",
        ) as RestResult.Success
        assertTrue(uploadRes.value["ok"]?.jsonPrimitive?.booleanOrNull == true)
        assertNotNull(uploadRes.value["staged_upload"]?.jsonObject)
        val uploadReq = server.takeRequest()
        assertTrue(uploadReq.headers["Content-Type"].orEmpty().contains("multipart/form-data"))
    }
}
