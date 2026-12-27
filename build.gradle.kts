import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.5.0"
    `maven-publish`
    `java-library`
    id("org.jreleaser") version "1.27.0"
}

group = "com.lotsofpixelsstudios"
version = System.getenv("GITHUB_REF")?.removePrefix("refs/tags/") ?: "0.1-local"   //use tag name as version

dependencies {
    implementation("com.lotsofpixelsstudios:monstera:0.6.0-rc1")

    implementation("org.jetbrains.kotlin:kotlin-stdlib")

    // https://mvnrepository.com/artifact/com.google.code.gson/gson
    implementation("com.google.code.gson:gson:2.15.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")

    // https://mvnrepository.com/artifact/ch.qos.logback/logback-classic
    implementation("ch.qos.logback:logback-classic:1.6.10")
    // https://mvnrepository.com/artifact/org.slf4j/slf4j-api
    implementation("org.slf4j:slf4j-api:2.0.20")

    //test
    testImplementation(kotlin("test"))
    implementation("org.skyscreamer:jsonassert:1.5.3")

    testImplementation("org.jsoup:jsoup:1.24.1")
}

//build with JDK 27, but emit bytecode and use APIs of Java 25 LTS
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(27)
    }
    withJavadocJar()
    withSourcesJar()
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_25
        freeCompilerArgs.add("-Xjdk-release=25")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
}

//set the version in the resource files to access it from projects
gradle.taskGraph.whenReady {
    layout
        .projectDirectory
        .asFile
        .resolve("src")
        .resolve("main")
        .resolve("resources")
        .resolve("monstera-stdlib_version")
        .writeText(version.toString())
}

tasks.test {
    useJUnitPlatform()
    enabled = true
}

repositories {
    mavenCentral()
}

jreleaser {
    release {
        github {
            skipTag = true
            skipRelease = true
        }
    }
    signing {
        setActive("ALWAYS")
        armored = true
    }
    deploy {
        maven {
            //Portal Publisher API
            mavenCentral {
                register("sonatype") {
                    setActive("ALWAYS")
                    url = "https://central.sonatype.com/api/v1/publisher"
                    stagingRepository(layout.buildDirectory.dir("staging-deploy").get().asFile.path)
                }
            }
        }
    }
}

publishing {
    publications {
        register("release", MavenPublication::class) {
            from(components["java"])
            pom {
                name = "monstera-stdlib"
                description = "Additional functionality to monstera."
                url = "https://github.com/LotsOfPixelsStudios/monstera-stdlib"
                developers {
                    developer {
                        id = "12rcu"
                        name = "Matthias Klenz"
                    }
                }
                licenses {
                    license {
                        name = "Apache 2.0"
                        url = "http://www.apache.org/licenses/"
                    }
                }
                scm {
                    connection.set("scm:git:git://github.com:LotsOfPixelsStudios/monstera-stdlib.git")
                    developerConnection.set("scm:git:ssh://github.com:LotsOfPixelsStudios/monstera-stdlib.git")
                    url.set("https://github.com/LotsOfPixelsStudios/monstera-stdlib")
                }
            }
        }
    }
    repositories {
        maven {
            url = layout.buildDirectory.dir("staging-deploy").get().asFile.toURI()
        }
    }
}
