plugins {
    kotlin("jvm") version "2.0.21"
}

group = "nukinderuru"
version = "1.0-SNAPSHOT"

kotlin {
    jvmToolchain(21)
}

sourceSets {
    main {
        kotlin.srcDir("src")
    }
    test {
        kotlin.srcDir("tests")
    }
}
