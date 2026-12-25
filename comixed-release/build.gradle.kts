import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.bundling.Tar
import org.gradle.api.tasks.bundling.Zip

plugins {
    base
}

val h2Runtime = configurations.create("h2Runtime") {
    isCanBeConsumed = false
    isCanBeResolved = true
}

val winsw = configurations.create("winsw") {
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies {
    add("h2Runtime", enforcedPlatform(libs.spring.boot.bom))
    add("h2Runtime", libs.h2)
    add("winsw", "${libs.winsw.get()}:bin@exe")
}

val releaseVersion = providers.gradleProperty("releaseVersion").get()

val applicationJar =
    rootProject.layout.projectDirectory.file(
        "comixed-app/build/libs/comixed-app-$releaseVersion.jar"
    )

val releaseStagingDirectory =
    layout.buildDirectory.dir("release")

val windowsStagingDirectory =
    layout.buildDirectory.dir("windows-installer")

fun replaceProjectVersion(line: String): String =
    line.replace("\${project.version}", releaseVersion)

val stageRelease = tasks.register<Sync>("stageRelease") {
    dependsOn(":comixed-app:bootJar")

    into(releaseStagingDirectory)

    from(applicationJar) {
        into("bin")
    }

    from(h2Runtime) {
        into("lib")
    }

    from(rootProject.file("comixed-app/src/main/resources/application.properties")) {
        into("config")
        rename { "application.properties-example" }
    }

    from(rootProject.projectDir) {
        into("docs")
        include(
            "CONFIGURATION.md",
            "CONTRIBUTORS.md",
            "LICENSE",
            "QUICKSTART.md",
            "README.md",
            "UPGRADING.md",
            "NOTES.md"
        )
    }

    from("src/main/assembly/scripts") {
        into("bin")
        include("*.sh")
        filter { line ->
            replaceProjectVersion(line)
        }
        filePermissions {
            unix("755")
        }
    }

    from("src/main/assembly/scripts/run.bat") {
        into("bin")
        filter { line ->
            replaceProjectVersion(line)
        }
        filePermissions {
            unix("755")
        }
    }
}

tasks.register<Zip>("releaseZip") {
    dependsOn(stageRelease)

    from(releaseStagingDirectory) {
        into("comixed-release")

        eachFile {
            if (path.startsWith("comixed-release/bin/") && name.endsWith(".sh")) {
                permissions {
                    unix("755")
                }
            }
        }
    }

    archiveBaseName.set("comixed-release")
    archiveVersion.set(releaseVersion)
    archiveExtension.set("zip")

    destinationDirectory.set(
        rootProject.layout.buildDirectory.dir("distributions")
    )
}

tasks.register<Tar>("releaseTar") {
    dependsOn(stageRelease)

    from(releaseStagingDirectory) {
        into("comixed-release")
    }

    archiveBaseName.set("comixed-release")
    archiveVersion.set(releaseVersion)
    archiveExtension.set("tar.gz")

    compression = Compression.GZIP

    destinationDirectory.set(
        rootProject.layout.buildDirectory.dir("distributions")
    )
}

val windowsDocumentation = listOf(
    "CONTRIBUTORS.md",
    "LICENSE",
    "QUICKSTART.md",
    "README.md",
    "UPGRADING.md"
)

val stageWindowsInstaller =
    tasks.register<Sync>("stageWindowsInstaller") {
        dependsOn(":comixed-app:bootJar")

        into(windowsStagingDirectory)

        from(applicationJar) {
            into("bin")
        }

        from("src/main/assembly/scripts/run.bat") {
            into("bin")
            filter { line ->
                replaceProjectVersion(line)
            }
        }

        from(winsw) {
            into("bin")
            rename {
                "comixed-service.exe"
            }
        }

        from("src/main/windows/comixed-service.xml") {
            into("bin")
            filter { line ->
                replaceProjectVersion(line)
            }
        }

        from(h2Runtime) {
            into("lib")
        }

        from(rootProject.projectDir) {
            into("docs")
            include(windowsDocumentation)
        }

        from("src/main/windows/comixed.nsi") {
            filter { line ->
                replaceProjectVersion(line)
            }
        }

        doLast {
            windowsDocumentation.forEach { filename ->
                val stagedFile = windowsStagingDirectory
                    .get()
                    .file("docs/$filename")
                    .asFile

                check(stagedFile.isFile) {
                    "Required Windows installer documentation is missing: $stagedFile"
                }
            }
        }
    }

tasks.named("assemble") {
    dependsOn(
        "releaseZip",
        "releaseTar",
        stageWindowsInstaller
    )
}

tasks.register<Delete>("cleanDistributions") {
    delete(rootProject.layout.buildDirectory.dir("distributions"))
}
