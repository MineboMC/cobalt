plugins {
    `java-library`
    `maven-publish`
    id("com.gradleup.shadow") version "9.6.1"
}

group = "net.minebo"
version = "1.0-DEV"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io")
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://oss.sonatype.org/content/groups/public/")
    maven("https://repo.codemc.io/repository/maven-releases/")
    maven("https://repo.codemc.io/repository/maven-snapshots/")
    maven("https://repo.aikar.co/content/groups/aikar/")
    maven("https://repo.azisaba.net/repository/maven-public/")
    maven("https://maven.scijava.org/content/repositories/public/") // simpleyaml
    maven("https://repo.lunarclient.dev")
    maven("https://repo.helpch.at/releases")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    compileOnly("org.apache.logging.log4j:log4j-core:2.24.3")
    compileOnly("com.lunarclient:apollo-api:1.2.9")
    compileOnly("me.clip:placeholderapi:2.12.3")

    api("org.projectlombok:lombok:1.18.48")
    annotationProcessor("org.projectlombok:lombok:1.18.48")

    api("org.mongodb:mongodb-driver-sync:5.17.0")
    api("co.aikar:acf-paper:0.5.1-SNAPSHOT")
    api("redis.clients:jedis:5.2.0-beta4")
    api("com.google.code.gson:gson:2.11.0")
    api("org.reflections:reflections:0.10.2")
    api("com.github.retrooper:packetevents-spigot:2.14.0")
    api("me.carleslc.Simple-YAML:Simple-Yaml:1.8.4") {
        exclude(group = "me.carleslc.Simple-YAML", module = "Simple-Configuration")
    }
    api("org.apache.commons:commons-lang3:3.18.0")
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release = 21
    }

    jar {
        archiveClassifier = "plain"
    }

    shadowJar {
        archiveClassifier = ""
    }

    build {
        dependsOn(shadowJar)
    }
}

publishing {
    publications {
        create<MavenPublication>("shadow") {
            from(components["shadow"])
        }
    }
}
