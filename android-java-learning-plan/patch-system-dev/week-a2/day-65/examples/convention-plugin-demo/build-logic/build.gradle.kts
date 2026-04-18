plugins {
    `kotlin-dsl`
}

group = "com.example.buildlogic"

repositories {
    google()
    mavenCentral()
    maven { url = uri("https://maven.aliyun.com/repository/public") }
}

dependencies {
    compileOnly("com.android.tools.build:gradle:8.2.0")
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "my.convention.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "my.convention.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
    }
}
