plugins {
    java
    id("com.gradleup.shadow") version "9.6.1"
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.21"
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

dependencies {
    paperweight.paperDevBundle("26.2.build.+")
    compileOnly("net.luckperms:api:5.5")

    implementation("com.zaxxer:HikariCP:7.1.0")
    implementation("org.flywaydb:flyway-core:13.2.0")
    implementation("org.flywaydb:flyway-database-postgresql:13.2.0")
    implementation("org.postgresql:postgresql:42.7.13")

    testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.3")
    testImplementation("org.testcontainers:postgresql:1.21.4")
}

tasks {
    test {
        useJUnitPlatform()
    }

    processResources {
        filesMatching(listOf("paper-plugin.yml")) {
            expand("version" to project.version)
        }
    }

    shadowJar {
        duplicatesStrategy = org.gradle.api.file.DuplicatesStrategy.INCLUDE
        archiveBaseName.set("PrisonCore")
        archiveClassifier.set("")
        relocate("com.zaxxer.hikari", "com.olympusprison.prisoncore.libs.hikari")
        relocate("org.flywaydb", "com.olympusprison.prisoncore.libs.flyway")
        mergeServiceFiles()
    }

    build {
        dependsOn(shadowJar)
    }
}
