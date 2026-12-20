package de.christophprenissl.talkbackdeveloperutil.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

abstract class CoverageSummary : DefaultTask() {
    private companion object {
        const val LOAD_EXTERNAL_DTD = "http://apache.org/xml/features/nonvalidating/load-external-dtd"
        const val PACKAGE_ROOT = "de/christophprenissl/talkbackdeveloperutil"
        const val APP_LABEL = "(app)"
        const val NOT_AVAILABLE = "n/a"
        const val LINE = "LINE"
        const val BRANCH = "BRANCH"
        const val INSTRUCTION = "INSTRUCTION"
    }

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val report: RegularFileProperty

    @get:OutputFile
    abstract val summary: RegularFileProperty

    @TaskAction
    fun write() {
        val markdown = render(parse(report.get().asFile))
        summary.get().asFile.writeText(markdown)
        logger.lifecycle(markdown)
    }

    private fun parse(file: File): Element {
        val factory = DocumentBuilderFactory.newInstance()
        factory.setFeature(LOAD_EXTERNAL_DTD, false)
        return factory.newDocumentBuilder().parse(file).documentElement
    }

    private fun render(report: Element): String {
        val totals = counters(report)
        val rows = report.children("package")
            .map { PackageRow(packageLabel(it.getAttribute("name")), counters(it)) }
            .filter { LINE in it.counters }
            .sortedByDescending { it.counters.getValue(LINE).missed }
        return buildString {
            appendLine("## Test coverage")
            appendLine()
            appendLine("**${percentage(totals[LINE])} of lines** covered by the unit tests.")
            appendLine()
            appendLine("| Package | Lines | Branches | Instructions | Lines missed |")
            appendLine("|---|---:|---:|---:|---:|")
            rows.forEach { appendLine("| `${it.label}` | ${cells(it.counters)} | ${it.counters.getValue(LINE).missed} |") }
            appendLine("| **Total** | ${cells(totals)} | ${totals[LINE]?.missed ?: 0} |")
        }
    }

    private fun cells(counters: Map<String, Counter>) =
        listOf(LINE, BRANCH, INSTRUCTION).joinToString(" | ") { percentage(counters[it]) }

    private fun percentage(counter: Counter?): String {
        val total = (counter?.covered ?: 0) + (counter?.missed ?: 0)
        if (counter == null || total == 0) return NOT_AVAILABLE
        return String.format(Locale.ROOT, "%.1f%%", 100.0 * counter.covered / total)
    }

    private fun packageLabel(name: String) =
        name.removePrefix(PACKAGE_ROOT).trim('/').replace('/', '.').ifEmpty { APP_LABEL }

    private fun counters(element: Element): Map<String, Counter> =
        element.children("counter").associate {
            it.getAttribute("type") to Counter(it.getAttribute("covered").toInt(), it.getAttribute("missed").toInt())
        }

    private fun Element.children(tagName: String): List<Element> =
        (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>().filter { it.tagName == tagName }

    private class Counter(val covered: Int, val missed: Int)

    private class PackageRow(val label: String, val counters: Map<String, Counter>)
}
