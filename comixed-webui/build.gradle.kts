import com.github.gradle.node.pnpm.task.PnpmInstallTask
import com.github.gradle.node.pnpm.task.PnpmTask
import org.gradle.api.tasks.Copy
import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
  `java-library`
  alias(libs.plugins.node)
}

java {
  toolchain {
    languageVersion.set(JavaLanguageVersion.of(25))
  }
}

val frontendDir = layout.buildDirectory.dir("frontend")

val versionCatalog = project.extensions
  .getByType<VersionCatalogsExtension>()
  .named("libs")

val nodeVersion = versionCatalog.findVersion("node").get().requiredVersion
val configuredPnpmVersion = versionCatalog.findVersion("pnpm").get().requiredVersion

node {
  version.set(nodeVersion)
  pnpmVersion.set(configuredPnpmVersion)
  download.set(true)
  nodeProjectDir.set(frontendDir)
  workDir.set(layout.buildDirectory.dir("nodejs"))
}

sourceSets {
  main {
    resources.srcDir(layout.buildDirectory.dir("angular"))
  }
}

/*
 * Prepare an isolated frontend workspace. The source package.json is
 * copied with the Gradle project version substituted, leaving the
 * checked-in file untouched.
 */
tasks.register<Copy>("prepareFrontend") {
  inputs.property("frontendVersion", project.version.toString())

  into(frontendDir)

  from(projectDir) {
    include(
      "src/**",
      "public/**",
      "eslint.config.js",
      "pnpm-lock.yaml",
      "pnpm-workspace.yaml",
      "tsconfig*.json"
    )
  }

  from("angular.json") {
    filter { line ->
      line.replace(
        "\"base\": \"build/angular/static\"",
        "\"base\": \"../angular/static\""
      )
    }
  }

  from("package.json") {
    filter { line ->
      line.replace("\${project.version}", project.version.toString())
    }
  }
}

tasks.named<PnpmInstallTask>("pnpmInstall") {
  dependsOn("prepareFrontend")
  args.set(listOf("--frozen-lockfile"))
}

tasks.register<PnpmTask>("lintFrontend") {
  dependsOn("pnpmInstall")
  pnpmCommand.set(listOf("run", "lint"))
  workingDir.set(frontendDir)
}

tasks.register<PnpmTask>("buildFrontend") {
  dependsOn("pnpmInstall")
  pnpmCommand.set(listOf("run", "build"))
  args.set(listOf("--configuration", "production"))
  workingDir.set(frontendDir)

  inputs.files(
    frontendDir.map {
      listOf(
        it.file("package.json").asFile,
        it.file("pnpm-lock.yaml").asFile,
        it.file("pnpm-workspace.yaml").asFile,
        it.file("angular.json").asFile,
        it.file("tsconfig.json").asFile,
        it.file("tsconfig.app.json").asFile
      )
    }
  )
  inputs.dir(frontendDir.map { it.dir("src") })
  inputs.dir(frontendDir.map { it.dir("public") })

  outputs.dir(layout.buildDirectory.dir("angular"))
}

tasks.register<PnpmTask>("testFrontend") {
  dependsOn("pnpmInstall")
  pnpmCommand.set(listOf("run", "test"))
  workingDir.set(frontendDir)
}

tasks.named("processResources") {
  dependsOn("buildFrontend")
}

tasks.named("check") {
  dependsOn("lintFrontend", "testFrontend")
}
