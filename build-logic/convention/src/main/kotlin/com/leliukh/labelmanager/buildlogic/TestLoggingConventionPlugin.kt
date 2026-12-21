package com.leliukh.labelmanager.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.AbstractTestTask
import org.gradle.api.tasks.testing.TestDescriptor
import org.gradle.api.tasks.testing.TestListener
import org.gradle.api.tasks.testing.TestResult
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.gradle.kotlin.dsl.withType

/**
 * Prints every test and a summary per test task, so a run shows what ran, not only BUILD SUCCESSFUL.
 *
 * It covers every kind of test task, the JVM and Android ones as well as Kotlin/Native ones such as
 * the tests in the iOS simulator.
 */
class TestLoggingConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        target.tasks.withType<AbstractTestTask>().configureEach {
            testLogging {
                events(TestLogEvent.PASSED, TestLogEvent.SKIPPED, TestLogEvent.FAILED)
                exceptionFormat = TestExceptionFormat.FULL
            }
            addTestListener(TestSummaryListener(path))
        }
    }
}

/** Prints the totals of the test task [taskPath] once its root suite finishes. */
private class TestSummaryListener(private val taskPath: String) : TestListener {

    override fun beforeSuite(suite: TestDescriptor) = Unit

    override fun beforeTest(testDescriptor: TestDescriptor) = Unit

    override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) = Unit

    override fun afterSuite(suite: TestDescriptor, result: TestResult) {
        if (suite.parent != null) return
        val seconds = (result.endTime - result.startTime) / 1000.0
        println(
            "$taskPath ${result.resultType}: ${result.testCount} tests, " +
                "${result.successfulTestCount} passed, ${result.failedTestCount} failed, " +
                "${result.skippedTestCount} skipped in ${"%.1f".format(seconds)} s"
        )
    }
}
