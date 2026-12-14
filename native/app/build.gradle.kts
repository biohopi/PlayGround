plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val gdxVersion = "1.14.2"
val natives by configurations.creating

android {
    namespace = "com.biohopi.streetlegends"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.biohopi.streetlegends"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

    sourceSets.getByName("main").jniLibs.srcDir(layout.buildDirectory.dir("generated/jniLibs"))
}

dependencies {
    implementation("com.badlogicgames.gdx:gdx:$gdxVersion")
    implementation("com.badlogicgames.gdx:gdx-backend-android:$gdxVersion")

    add(natives.name, "com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-arm64-v8a")
    add(natives.name, "com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-armeabi-v7a")
}

tasks.register("copyAndroidNatives") {
    val outputDir = layout.buildDirectory.dir("generated/jniLibs")
    outputs.dir(outputDir)
    doLast {
        val destination = outputDir.get().asFile
        project.delete(destination)
        natives.files.forEach { artifact ->
            val abi = when {
                artifact.name.contains("arm64-v8a") -> "arm64-v8a"
                artifact.name.contains("armeabi-v7a") -> "armeabi-v7a"
                else -> return@forEach
            }
            project.copy {
                from(project.zipTree(artifact)) {
                    include("**/*.so")
                    eachFile { path = name }
                    includeEmptyDirs = false
                }
                into(destination.resolve(abi))
            }
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn("copyAndroidNatives")
}
