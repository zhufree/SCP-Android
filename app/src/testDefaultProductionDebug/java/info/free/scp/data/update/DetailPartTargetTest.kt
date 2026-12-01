package info.free.scp.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class DetailPartTargetTest {
    @get:Rule val temp = TemporaryFolder()

    private val live get() = File(temp.root, "scp_detail_v2.db")
    private val candidate get() = File(temp.root, "scp-update-test.db")

    @Test fun publishesPreparedDatabaseWithoutOldSidecarsOrUserDataChanges() {
        val old = writeOldFamily()
        val info = temp.newFile("scp_info.db").apply { writeText("saved history and favorites") }
        val prefs = File(temp.newFolder("shared_prefs"), "app.xml").apply { writeText("saved preferences") }
        val hashes = listOf(info, prefs).map { sha256(it) }

        withDetailPartTarget(live, ready = false, { candidate }) { file ->
            assertEquals(candidate, file)
            assertEquals(old, liveFamily())
            file.writeText("new body")
            File(file.path + "-wal").writeText("checkpointed WAL")
        }

        assertEquals(mapOf("" to "new body"), liveFamily())
        assertFalse(candidate.exists())
        assertFalse(File(candidate.path + "-wal").exists())
        assertEquals(hashes, listOf(info, prefs).map { sha256(it) })
    }

    @Test fun createInitializeMergeOrCheckpointFailureKeepsTheOldFamily() {
        val old = writeOldFamily()
        for (failedStep in listOf("create", "initialize", "merge", "checkpoint")) {
            val failure = IOException(failedStep)
            assertSame(failure, assertThrows(IOException::class.java) {
                withDetailPartTarget(live, ready = false, {
                    if (failedStep == "create") throw failure
                    candidate.apply { createNewFile() }
                }) { file ->
                    if (failedStep == "initialize") throw failure
                    file.writeText("schema")
                    if (failedStep == "merge") throw failure
                    file.appendText(" first part")
                    File(file.path + "-wal").writeText("new pages")
                    throw failure
                }
            })
            assertEquals(old, liveFamily())
            assertFalse(candidate.exists())
            assertFalse(File(candidate.path + "-wal").exists())
        }
    }

    @Test fun emptyCandidateCannotReplaceTheOldDatabase() {
        val old = writeOldFamily()
        assertThrows(IllegalArgumentException::class.java) {
            withDetailPartTarget(live, ready = false, { candidate.apply { createNewFile() } }) {}
        }
        assertEquals(old, liveFamily())
    }

    @Test fun retryAfterInterruptionClearsRemainingSidecarsBeforePublishing() {
        writeOldFamily()
        // The process can stop after removing the main file and any subset of sidecars.
        deleteFile(live)
        deleteFile(File(live.path + "-wal"))
        assertTrue(File(live.path + "-journal").exists())

        withDetailPartTarget(live, ready = false, { candidate }) { it.writeText("retry body") }

        assertEquals(mapOf("" to "retry body"), liveFamily())
    }

    @Test fun failedSidecarRemovalPreventsPublishingUntilRetry() {
        live.writeText("old body")
        val wal = File(live.path + "-wal").apply { mkdir() }
        val blocker = File(wal, "blocked").apply { writeText("removal fails") }
        assertThrows(IllegalStateException::class.java) {
            withDetailPartTarget(live, ready = false, { candidate }) { it.writeText("new body") }
        }
        assertFalse(live.exists())
        assertTrue(wal.exists())
        deleteFile(blocker)

        withDetailPartTarget(live, ready = false, { candidate }) { it.writeText("retry body") }

        assertEquals(mapOf("" to "retry body"), liveFamily())
    }

    @Test fun readyDatabaseMergesInPlaceAndKeepsItsExistingRowsAndSidecars() {
        val old = writeOldFamily()
        withDetailPartTarget(live, ready = true, { error("Ready libraries do not use a temporary file") }) {
            assertEquals(live, it)
            it.appendText(" merged")
        }

        assertEquals(old + ("" to "old merged"), liveFamily())
    }

    private fun writeOldFamily(): Map<String, String> {
        for (suffix in listOf("") + databaseSidecars) {
            File(live.path + suffix).writeText("old$suffix")
        }
        return liveFamily()
    }

    private fun liveFamily(): Map<String, String> = buildMap {
        for (suffix in listOf("") + databaseSidecars) {
            val member = File(live.path + suffix)
            if (member.isFile) put(suffix, member.readText())
        }
    }
}
