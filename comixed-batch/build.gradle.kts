plugins {
    `java-library`
}

dependencies {
    api(platform(libs.spring.boot.bom))

    api(project(":comixed-model"))
    api(project(":comixed-adaptors"))
    api(project(":comixed-services"))
    api(project(":comixed-messaging"))
    api(project(":comixed-metadata"))

    api(libs.spring.batch.core)
    api(libs.spring.context)
    api(libs.spring.tx)

    api(libs.jakarta.annotation)
    api(libs.jspecify)

    implementation(libs.commons.io)
    implementation(libs.log4j.api)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.junit.jupiter)

    testRuntimeOnly(libs.junit.platform.launcher)
}
