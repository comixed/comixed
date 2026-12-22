plugins {
    `java-library`
}

dependencies {
    api(platform(libs.spring.boot.bom))

    api(project(":comixed-model"))

    implementation(libs.spring.context)
    implementation(libs.spring.messaging)

    implementation(libs.jackson.core)
    implementation(libs.jackson.databind)

    implementation(libs.log4j.api)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
