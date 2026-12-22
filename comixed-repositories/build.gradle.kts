plugins {
    `java-library`
}

dependencies {
    api(platform(libs.spring.boot.bom))

    api(project(":comixed-model"))
    api(libs.spring.data.jpa)

    implementation(libs.log4j.api)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    testImplementation(libs.spring.boot.starter.data.jpa.test)
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.h2)
    testImplementation(libs.database.rider.junit5)

    testRuntimeOnly(libs.junit.platform.launcher)
}
