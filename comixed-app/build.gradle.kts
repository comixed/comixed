import java.net.InetAddress
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Properties

plugins {
    java
    alias(libs.plugins.spring.boot)
}

springBoot {
    mainClass.set("org.comixedproject.ComiXedApp")
}

dependencies {
    implementation(platform(libs.spring.boot.bom))

    implementation(project(":comixed-plugins"))
    implementation(project(":comixed-batch"))
    implementation(project(":comixed-http"))
    implementation(project(":comixed-rest"))
    implementation(project(":comixed-webui"))

    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.batch.jdbc)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.security.config)
    implementation(libs.spring.boot.h2console)
    implementation(libs.jakarta.annotation)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    runtimeOnly(libs.h2)
    runtimeOnly(libs.hsqldb)
    runtimeOnly(libs.mysql.connector.j)
    runtimeOnly(libs.mariadb.java.client)
    runtimeOnly(libs.postgresql)
    runtimeOnly(libs.spring.boot.starter.liquibase)

    testImplementation(libs.spring.boot.starter.actuator.test)
}

/**
 * Generate the build metadata consumed by ReleaseService.
 *
 * These build-details.* properties are generated directly from Git
 * during Gradle resource processing.
 */
val generatedBuildDetailsDirectory =
    layout.buildDirectory.dir("generated/resources/build-details")

val repositoryDirectory = rootProject.projectDir
val applicationVersion = project.version.toString()

val generateBuildDetails = tasks.register("generateBuildDetails") {
    val outputFile = generatedBuildDetailsDirectory.map {
        it.file("build-details.properties")
    }

    outputs.file(outputFile)
    outputs.upToDateWhen { false }

    doLast {
        fun git(vararg arguments: String, required: Boolean = true): String {
            val process = ProcessBuilder("git", *arguments)
                .directory(repositoryDirectory)
                .redirectErrorStream(true)
                .start()

            val output = process.inputStream.bufferedReader().use {
                it.readText().trim()
            }

            val exitCode = process.waitFor()

            if (required && exitCode != 0) {
                error("Git command failed: git ${arguments.joinToString(" ")}")
            }

            return if (exitCode == 0) output else ""
        }

        val timestampFormat =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss")

        val properties = Properties()

        val branch = git("rev-parse", "--abbrev-ref", "HEAD")
        val buildTime = LocalDateTime.now().format(timestampFormat)
        val commitEpoch = git("show", "-s", "--format=%ct", "HEAD").toLong()
        val commitTime = Instant.ofEpochSecond(commitEpoch)
            .atZone(ZoneId.systemDefault())
            .format(timestampFormat)

        properties.setProperty("build-details.branch", branch)
        properties.setProperty(
            "build-details.build.host",
            InetAddress.getLocalHost().hostName
        )
        properties.setProperty("build-details.build.time", buildTime)
        properties.setProperty(
            "build-details.build.user.email",
            git("config", "user.email", required = false)
        )
        properties.setProperty(
            "build-details.build.user.name",
            git("config", "user.name", required = false)
        )
        properties.setProperty("build-details.build.version", applicationVersion)
        properties.setProperty("build-details.commit.time", commitTime)
        properties.setProperty(
            "build-details.dirty",
            git("status", "--porcelain").isNotEmpty().toString()
        )
        properties.setProperty(
            "build-details.remote.origin.url",
            git("config", "--get", "remote.origin.url", required = false)
        )

        val file = outputFile.get().asFile
        file.parentFile.mkdirs()

        file.writer().use {
            properties.store(it, "ComiXed build details")
        }
    }
}

sourceSets {
    main {
        resources.srcDir(generatedBuildDetailsDirectory)
    }
}

tasks.named("processResources") {
    dependsOn(generateBuildDetails)
}
