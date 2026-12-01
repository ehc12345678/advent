import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
	//id("org.springframework.boot") version "2.4.0"
	//id("io.spring.dependency-management") version "1.0.10.RELEASE"
	kotlin("jvm") version "2.2.21"
	//kotlin("plugin.spring") version "1.4.10"
}

group = "com.advent"
version = "0.0.1-SNAPSHOT"
java.sourceCompatibility = JavaVersion.VERSION_17

repositories {
	mavenCentral()
}

dependencies {
	//implementation("org.springframework.boot:spring-boot-starter")
	implementation(kotlin("reflect"))
	implementation("org.jgrapht:jgrapht-core:1.5.2")
	testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
	testImplementation("org.hamcrest:hamcrest:2.2")
	//testImplementation("org.springframework.boot:spring-boot-starter-test")
}

kotlin {
	compilerOptions {
		freeCompilerArgs.add("-Xjsr305=strict")
		jvmTarget.set(JvmTarget.JVM_17)
	}
}

tasks.withType<Test> {
	useJUnitPlatform()
}
