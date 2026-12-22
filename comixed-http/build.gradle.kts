plugins {
    `java-library`
}

dependencies {
    api(platform(libs.spring.boot.bom))

    api(project(":comixed-model"))
    api(project(":comixed-services"))
    api(project(":comixed-auth"))

    api(libs.spring.messaging)
    api(libs.spring.websocket)
    api(libs.spring.security.messaging)

    implementation(libs.spring.context)
    implementation(libs.log4j.api)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.junit.jupiter)

    testRuntimeOnly(libs.junit.platform.launcher)
}
