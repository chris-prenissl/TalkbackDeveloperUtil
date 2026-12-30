import de.christophprenissl.talkbackdeveloperutil.buildlogic.CoverageSummary
import org.gradle.testing.jacoco.plugins.JacocoPlugin
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    jacoco
}

val jacocoVersion = libs.versions.jacoco.get()

jacoco {
    toolVersion = jacocoVersion
}

subprojects {
    plugins.withType<JacocoPlugin> {
        extensions.configure<JacocoPluginExtension> { toolVersion = jacocoVersion }
    }
    afterEvaluate {
        if (!pluginManager.hasPlugin("jacoco")) {
            throw GradleException("Project $path must apply the jacoco plugin so its tests count in the coverage report.")
        }
    }
}

fun Project.hasTests() = projectDir.resolve("src").listFiles().orEmpty().any {
    it.isDirectory && it.name.lowercase().endsWith("test")
}

val measuredDirectories = subprojects.map { it.projectDir } + file("buildSrc")

val coverageReport = tasks.register<JacocoReport>("coverageReport") {
    group = "verification"
    description = "Runs the unit tests and writes one merged JaCoCo coverage report of every module."
    dependsOn(subprojects.filter { it.hasTests() }.map { it.tasks.withType<Test>() })
    dependsOn(subprojects.map { module -> module.tasks.matching { it.name == "compileKotlin" || it.name == "compileKotlinJvm" } })
    executionData.setFrom(subprojects.map { module -> fileTree(module.layout.buildDirectory.dir("jacoco")) { include("*.exec") } })
    classDirectories.setFrom(
        measuredDirectories
            .flatMap { listOf(it.resolve("build/classes/kotlin/jvm/main"), it.resolve("build/classes/kotlin/main")) }
            .map { directory -> fileTree(directory) { exclude("**/generated/resources/**", "**/ComposableSingletons*") } },
    )
    sourceDirectories.setFrom(
        measuredDirectories.flatMap { directory ->
            listOf("commonMain", "jvmMain", "main").map { directory.resolve("src/$it/kotlin") }
        },
    )
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
    finalizedBy("coverageSummary")
}

tasks.register<CoverageSummary>("coverageSummary") {
    group = "verification"
    description = "Prints the coverage table of the last coverageReport and writes it as Markdown next to the report."
    report.set(coverageReport.map { it.reports.xml.outputLocation.get() })
    summary.set(layout.buildDirectory.file("reports/jacoco/coverageReport/summary.md"))
    outputs.upToDateWhen { false }
}
