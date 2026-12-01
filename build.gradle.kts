plugins {
    kotlin("multiplatform") version "2.4.21"
    `maven-publish`

    id("io.kotest") version "6.2.7"
    id("com.google.devtools.ksp") version "2.3.14"
    id("org.jetbrains.dokka") version "2.3.0"
    id("dev.detekt") version "2.0.0-alpha.6"
}

group = "dk.rohdef.rfjs"
version = providers.exec {
    workingDir(rootProject.projectDir)
    commandLine("python3", rootProject.file("scripts/semver.py"))
}.standardOutput.asText.get().trim()

description = "A simple JavaScript parser for data extraction and analysis"

tasks.register("printVersion") {
    doLast { println(project.version) }
}

detekt {
    source.setFrom("src")
    baseline = file("detekt-baseline.xml")
}

repositories {
    mavenLocal()
    mavenCentral()
}

kotlin {
    applyDefaultHierarchyTemplate()
    jvm {
        testRuns["test"].executionTask.configure {
            useJUnitPlatform()
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation("io.github.oshai:kotlin-logging:8.0.7")
            implementation("io.arrow-kt:arrow-core:2.3.0")
        }

        commonTest.dependencies {
            implementation("io.kotest:kotest-assertions-arrow:6.2.7")
            implementation("io.kotest:kotest-assertions-core:6.2.7")
            implementation("io.kotest:kotest-framework-engine:6.2.7")
        }

        jvmMain.dependencies {
            implementation("com.github.mpe85:grampa:1.7.0")
        }

        jvmTest.dependencies {
            implementation("io.kotest:kotest-runner-junit5:6.2.7")
            implementation("org.apache.logging.log4j:log4j-api:3.0.0-beta3")
            implementation("org.apache.logging.log4j:log4j-core:3.0.0-beta3")
            implementation("org.apache.logging.log4j:log4j-slf4j2-impl:3.0.0-beta2")
            implementation("org.slf4j:slf4j-api:2.0.20")
        }
    }

    jvmToolchain(25)
}

val javadocJar = tasks.register<Jar>("javadocJar") {
    archiveClassifier.set("javadoc")
    from(tasks.dokkaGeneratePublicationHtml.flatMap { it.outputDirectory })
}

publishing {
    publications.withType<MavenPublication>().configureEach {
        artifact(javadocJar)
        pom {
            name.set("RF Simple JS")
            description.set(project.description)
        }
    }
}

tasks.named("assemble") {
    dependsOn(javadocJar, "jvmSourcesJar")
}