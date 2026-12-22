plugins {
    `java-library`
}

dependencies {
    api(platform(libs.spring.boot.bom))

    api(project(":comixed-model"))
    api(project(":comixed-repositories"))

    implementation(libs.spring.boot)
    implementation(libs.spring.context)
    implementation(libs.spring.web)

    implementation(libs.tika.core)
    implementation(libs.commons.compress)
    implementation(libs.junrar)
    implementation(libs.xz)
    implementation(libs.imageio.webp)

    implementation(libs.jackson.dataformat.xml)

    implementation(libs.commons.io)
    implementation(libs.commons.csv)

    implementation(libs.log4j.api)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.h2)
    testImplementation(libs.spring.test.dbunit)
    testImplementation(libs.dbunit)

    testRuntimeOnly(libs.junit.platform.launcher)
}
