plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = "com.example.aiadvent"
version = "1.0.0"

dependencies {
    // Ktor for HTTP client
    implementation("io.ktor:ktor-client-core:2.3.12")
    implementation("io.ktor:ktor-client-cio:2.3.12")
    implementation("io.ktor:ktor-client-content-negotiation:2.3.12")
    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.12")
    
    // Ktor for HTTP server
    implementation("io.ktor:ktor-server-core:2.3.12")
    implementation("io.ktor:ktor-server-netty:2.3.12")
    implementation("io.ktor:ktor-server-content-negotiation:2.3.12")
    implementation("io.ktor:ktor-server-cors:2.3.12")
    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.12")
    
    // Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")
    
    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.0")
}

tasks.test {
    useJUnitPlatform()
    enabled = true
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    kotlinOptions {
        jvmTarget = "11"
    }
}

application {
    mainClass.set("com.example.aiadvent.mcp.MainKt")
}

// Задача для запуска Chat API сервера
tasks.register<JavaExec>("runChatApi") {
    group = "application"
    description = "Запуск Chat API сервера"
    mainClass.set("com.example.aiadvent.mcp.api.ChatApiMainKt")
    classpath = sourceSets["main"].runtimeClasspath
    jvmArgs = listOf("-Xmx512m", "-Xms256m")
}

tasks.run.configure {
    jvmArgs = listOf("-Xmx2g", "-Xms512m")
    standardInput = System.`in`
}

// Настройка shadow JAR для Chat API
tasks.register<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowChatApiJar") {
    group = "build"
    description = "Создает fat JAR для Chat API сервера"
    archiveBaseName.set("chat-api")
    archiveClassifier.set("")
    archiveVersion.set("")
    
    from(sourceSets.main.get().output)
    configurations = listOf(project.configurations.runtimeClasspath.get())
    
    manifest {
        attributes(mapOf("Main-Class" to "com.example.aiadvent.mcp.api.ChatApiMainKt"))
    }
    
    // Исключаем файлы, которые не нужны для Chat API
    exclude("META-INF/*.SF")
    exclude("META-INF/*.DSA")
    exclude("META-INF/*.RSA")
}

// Настройка обычного shadowJar (для MCP сервера)
tasks.shadowJar {
    archiveBaseName.set("mcp-server")
}

