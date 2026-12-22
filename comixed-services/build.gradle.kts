plugins {
    `java-library`
}

dependencies {
    api(platform(libs.spring.boot.bom))

    api(project(":comixed-state"))
    api(project(":comixed-repositories"))
    api(project(":comixed-adaptors"))
    api(project(":comixed-metadata"))
    api(project(":comixed-plugins"))
    api(project(":comixed-messaging"))

    api(libs.spring.data.commons)
    implementation(libs.spring.web)

    implementation(libs.spring.context)
    implementation(libs.spring.batch.core)

    implementation(libs.commons.io)
    implementation(libs.hibernate.core)

    implementation(libs.jackson.core)
    implementation(libs.jackson.databind)

    implementation(libs.jsoup)
    implementation(libs.rome)

    implementation(libs.log4j.api)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.junit.jupiter)
    testImplementation(libs.spring.test)

    testImplementation(libs.okhttp)
    testImplementation(libs.mockwebserver)

    testRuntimeOnly(libs.junit.platform.launcher)
    testCompileOnly(libs.lombok)
}
