plugins {
    `java-library`
}

dependencies {
    api(platform(libs.spring.boot.bom))

    api(project(":comixed-model"))
    api(project(":comixed-repositories"))
    api(project(":comixed-adaptors"))
    api(project(":comixed-services"))

    api(libs.spring.security.core)
    api(libs.spring.security.web)
    api(libs.spring.security.config)
    api(libs.spring.webmvc)

    implementation(libs.jackson.databind)
    implementation(libs.log4j.api)

    implementation(libs.jjwt.api)
    runtimeOnly(libs.jjwt.impl)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    implementation(libs.jakarta.servlet)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.junit.jupiter)

    testRuntimeOnly(libs.junit.platform.launcher)
}
