plugins {
    `java-library`
}

group = "com.hfstudio.minopp"

tasks.withType<Jar>().configureEach {
    from("../LICENSE.txt")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(17))
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}
