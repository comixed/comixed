plugins {
    `java-library`
}

dependencies {
    api(platform(libs.spring.boot.bom))

    api(project(":comixed-services"))
    api(project(":comixed-batch"))
    api(project(":comixed-plugins"))
    api(project(":comixed-auth"))
    api(project(":comixed-opds"))

    implementation(libs.spring.boot.starter.security)
    implementation(libs.spring.security.core)
    implementation(libs.spring.session.jdbc)

    implementation(libs.commons.io)

    implementation(libs.jackson.core)
    implementation(libs.jackson.databind)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
