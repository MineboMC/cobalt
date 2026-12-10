# Cobalt
Like crack for minecraft plugins.

# Download
Publish Cobalt to your local Maven repository with `./gradlew publishToMavenLocal`, then add it as a dependency.

Gradle (Kotlin DSL):
```kotlin
repositories {
    mavenLocal()
}

dependencies {
    compileOnly("net.minebo:cobalt:1.0-DEV")
}
```

Maven:
```xml
<dependencies>
    <dependency>
        <groupId>net.minebo</groupId>
        <artifactId>cobalt</artifactId>
        <version>1.0-DEV</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

# Compilation
Compilation requires the following to be fulfilled:
* [Java 21](http://www.oracle.com/technetwork/java/javase/downloads/index.html "Java 21 Link")

# Updates
This plugin is provided "as is", which means no updates or new features are guaranteed. We will do our best to keep updating and pushing new updates, and you are more than welcome to contribute your time as well and make pull requests for bug fixes.

Once these tasks have been taken care of, compilation via `./gradlew build` will result in `build/libs/cobalt-1.0-DEV.jar` being created. The Gradle wrapper downloads the right Gradle version for you.

# License
This software is available under the following licenses:
* MIT License