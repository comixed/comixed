plugins {
    `java-library`
}

dependencies {
    api(platform(libs.spring.boot.bom))

    api(project(":comixed-services"))

    api(libs.spring.boot.http.converter)
    api(libs.spring.webmvc)
    api(libs.jakarta.servlet)

    implementation(libs.jackson.dataformat.xml)
    implementation(libs.spring.context)
    implementation(libs.spring.tx)
    implementation(libs.log4j.api)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    testImplementation(project(":comixed-adaptors"))
    testImplementation(project(":comixed-auth"))

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.spring.security.test)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.junit.jupiter)

    testRuntimeOnly(libs.junit.platform.launcher)
}
