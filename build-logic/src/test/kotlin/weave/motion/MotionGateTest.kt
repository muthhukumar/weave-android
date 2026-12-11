package weave.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MotionGateTest {
    @Test fun `named-in-spec blocks, approved and proposed do not`() {
        val json = """{"motions": [
            {"name": "enter", "status": "named-in-spec", "approvedOn": null},
            {"name": "exit", "status": "approved", "approvedOn": "2026-12-11"},
            {"name": "pulse", "status": "proposed", "approvedOn": null}
        ]}"""
        assertEquals(listOf("enter: status is named-in-spec, not approved"), MotionGate.problems(json))
        assertTrue(MotionGate.message(MotionGate.problems(json)).contains("Fix:"))
    }

    @Test fun `approve edits only that entry`() {
        val json = """{"motions": [
            {"name": "enter", "status": "named-in-spec", "approvedOn": null},
            {"name": "exit", "status": "named-in-spec", "approvedOn": null}
        ]}"""
        val out = MotionGate.approve(json, "exit", "2026-12-11")
        assertEquals(json.replace(
            """{"name": "exit", "status": "named-in-spec", "approvedOn": null}""",
            """{"name": "exit", "status": "approved", "approvedOn": "2026-12-11"}""",
        ), out)
        assertEquals(listOf("enter: status is named-in-spec, not approved"), MotionGate.problems(out))
    }

    @Test fun `approving an unknown motion names the known ones`() {
        val json = """{"motions": [
            {"name": "enter", "status": "named-in-spec", "approvedOn": null}
        ]}"""
        val e = runCatching { MotionGate.approve(json, "entr", "2026-12-11") }.exceptionOrNull()!!
        assertTrue(e.message!!.contains("Fix: use one of enter"))
    }

    @Test fun `the real registry parses`() {
        // Today nothing is approved yet, so a release is (correctly) blocked.
        val registry = File("../tokens/motion.json").readText()
        assertTrue(MotionGate.problems(registry).isNotEmpty())
    }
}
