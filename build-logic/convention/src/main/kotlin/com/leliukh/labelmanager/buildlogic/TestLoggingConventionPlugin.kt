package com.leliukh.labelmanager.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.AbstractTestTask
import org.gradle.api.tasks.testing.TestDescriptor
import org.gradle.api.tasks.testing.TestListener
import org.gradle.api.tasks.testing.TestResult
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.registerIfAbsent
import org.gradle.kotlin.dsl.withType

/**
 * The test output of a module and its `testAll` task.
 *
 * Every kind of test task, the JVM and Android ones as well as Kotlin/Native ones, prints every test
 * and a summary, and adds its totals to the [TestOverviewService].
 *
 * `testAll` is empty here; whoever knows the unit test tasks of a module makes it depend on them.
 * `./gradlew testAll` then runs the unit tests of the whole project. It runs them even when nothing
 * changed, so the overview is always the result of that run.
 */
class TestLoggingConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            val overview =
                gradle.sharedServices.registerIfAbsent("testOverview", TestOverviewService::class) {}
            val runAlways =
                gradle.startParameter.taskNames.any { it.substringAfterLast(':') == TEST_ALL }

            tasks.register(TEST_ALL) {
                group = "verification"
                description = "Runs all unit tests, even when nothing changed."
            }
            tasks.withType<AbstractTestTask>().configureEach {
                testLogging {
                    events(TestLogEvent.PASSED, TestLogEvent.SKIPPED, TestLogEvent.FAILED)
                    exceptionFormat = TestExceptionFormat.FULL
                }
                usesService(overview)
                addTestListener(TestSummaryListener(path) { overview.get().add(it) })
                if (runAlways) {
                    outputs.upToDateWhen { false }
                    outputs.cacheIf { false }
                }
            }
        }
    }
}

internal const val TEST_ALL = "testAll"

/** Prints the totals of the test task [taskPath] once its root suite finishes and [report]s them. */
private class TestSummaryListener(
    private val taskPath: String,
    private val report: (TestTotals) -> Unit,
) : TestListener {

    override fun beforeSuite(suite: TestDescriptor) = Unit

    override fun beforeTest(testDescriptor: TestDescriptor) = Unit

    override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) = Unit

    override fun afterSuite(suite: TestDescriptor, result: TestResult) {
        if (suite.parent != null) return
        val totals =
            TestTotals(
                taskPath = taskPath,
                tests = result.testCount,
                passed = result.successfulTestCount,
                failed = result.failedTestCount,
                skipped = result.skippedTestCount,
            )
        val seconds = (result.endTime - result.startTime) / 1000.0
        println(
            "$taskPath ${result.resultType}: ${totals.tests} tests, ${totals.passed} passed, " +
                "${totals.failed} failed, ${totals.skipped} skipped in ${"%.1f".format(seconds)} s"
        )
        report(totals)
    }
}
