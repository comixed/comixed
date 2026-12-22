plugins {
    `java-library`
    alias(libs.plugins.maven.publish)
}

dependencies {
    api(platform(libs.spring.boot.bom))

    api(project(":comixed-model"))

    implementation(libs.spring.boot.autoconfigure)
    implementation(libs.spring.boot.persistence)

    implementation(libs.log4j.api)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    compileOnly(libs.jspecify)
}

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)
    signAllPublications()

    pom {
        name.set("comixed-plugins")
        description.set("A digital comic book management system.")
        url.set("http://www.comixedproject.org")

        licenses {
            license {
                name.set("GPLv3")
                url.set("https://www.gnu.org/licenses/gpl-3.0.en.html")
                distribution.set("repo")
            }
        }

        developers {
            developer {
                id.set("mcpierce")
                name.set("Darryl L. Pierce")
                url.set("https://github.com/mcpierce")
            }
        }

        scm {
            url.set("https://github.com/comixed/comixed")
            connection.set("scm:git:git@github.com:comixed/comixed.git")
            developerConnection.set("scm:git:git@github.com:comixed/comixed.git")
        }
    }
}
