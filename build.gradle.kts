plugins {
    java
    id("com.gradleup.shadow") version "9.0.0"
}

group = "com.adventureprefix"
version = "0.1.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/releases/")
}

val paperApiVersion = "1.21.8-R0.1-SNAPSHOT"

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperApiVersion")
    compileOnly("me.clip:placeholderapi:2.11.6")

    implementation("com.zaxxer:HikariCP:6.2.1")
    implementation("org.xerial:sqlite-jdbc:3.49.1.0")
    implementation("com.mysql:mysql-connector-j:9.2.0")

    testImplementation("io.papermc.paper:paper-api:$paperApiVersion")
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.processResources {
    val props = mapOf("version" to project.version)
    inputs.properties(props)
    filesMatching(listOf("plugin.yml", "paper-plugin.yml")) {
        expand(props)
    }
}

tasks.shadowJar {
    archiveClassifier.set("")
    mergeServiceFiles()
    val base = "com.adventureprefix.libs"
    relocate("com.zaxxer.hikari", "$base.hikari")
    relocate("com.mysql", "$base.mysql")
    relocate("google.protobuf", "$base.protobuf")
    // NOTE: org.sqlite is intentionally NOT relocated. sqlite-jdbc's native (JNI) methods are
    // bound to the original package name, so relocating it causes UnsatisfiedLinkError. Paper
    // isolates each plugin's classloader, so leaving it unrelocated is safe.
}

tasks.build {
    dependsOn(tasks.shadowJar)
}
