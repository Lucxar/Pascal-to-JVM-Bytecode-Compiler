plugins {
    id("java")
    id("antlr")
    id("application")
}

group = "com.wiegand.luca"
version = "1.0.0"

repositories {
    mavenCentral()
}

// Jasmin Output-Verzeichnisse
val jasminOutputDir = file("${project.projectDir}/output/jasmin")
val classOutputDir = file("${project.projectDir}/output/classes")

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    antlr("org.antlr:antlr4:4.13.2")
    implementation("org.antlr:antlr4-runtime:4.13.2")
    
    // Jasmin JAR aus libs/ Ordner einbinden
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))
}

tasks.test {
    useJUnitPlatform()

    jvmArgs("-Xss64m", "-Xmx2g")

    maxParallelForks = 1

    testLogging {
        events("passed", "skipped", "failed", "standardOut", "standardError")
        showStandardStreams = true
        showExceptions = true
        showStackTraces = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

application {
    mainClass.set("com.wiegand.luca.StupsCompiler")
}

tasks.generateGrammarSource {
    arguments = arguments + listOf("-visitor", "-package", "com.wiegand.luca")
    outputDirectory = layout.buildDirectory.dir("generated/sources/antlr/main/com/wiegand/luca").get().asFile
}

sourceSets.main {
    java.srcDir(layout.buildDirectory.dir("generated/sources/antlr/main"))
}

tasks.compileJava {
    dependsOn(tasks.generateGrammarSource)
}

// Task zum Erstellen der Jasmin Output-Verzeichnisse
tasks.register("createOutputDirs") {
    doLast {
        jasminOutputDir.mkdirs()
        classOutputDir.mkdirs()
        println("Created output directories:")
        println("  Jasmin: $jasminOutputDir")
        println("  Classes: $classOutputDir")
    }
}

// Task zum Bereinigen der Jasmin Output-Verzeichnisse
tasks.register<Delete>("cleanOutput") {
    delete(jasminOutputDir)
    delete(classOutputDir)
}

// Clean-Task erweitern
tasks.clean {
    dependsOn("cleanOutput")
}
