package com.leliukh.labelmanager.buildlogic

import java.util.concurrent.ConcurrentLinkedQueue
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters

/** The totals of one test task. */
internal data class TestTotals(
    val taskPath: String,
    val tests: Long,
    val passed: Long,
    val failed: Long,
    val skipped: Long,
)

/**
 * Collects the totals of the test tasks of a build and prints them together when the build ends.
 *
 * Only tasks that ran their tests are listed: a module that does not compile is missing, and the
 * build fails.
 */
abstract class TestOverviewService : BuildService<BuildServiceParameters.None>, AutoCloseable {

    private val results = ConcurrentLinkedQueue<TestTotals>()

    internal fun add(totals: TestTotals) {
        results.add(totals)
    }

    override fun close() {
        if (results.isEmpty()) return
        val sorted = results.sortedBy { it.taskPath }
        val width = sorted.maxOf { it.taskPath.length }
        val row = "%-${width}s %7s %7s %7s %8s"
        println()
        println(row.format("Test results", "tests", "passed", "failed", "skipped"))
        sorted.forEach {
            println(row.format(it.taskPath, it.tests, it.passed, it.failed, it.skipped))
        }
        println(
            row.format(
                "Total",
                sorted.sumOf { it.tests },
                sorted.sumOf { it.passed },
                sorted.sumOf { it.failed },
                sorted.sumOf { it.skipped },
            )
        )
    }
}
