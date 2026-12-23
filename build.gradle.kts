plugins { id("payin.kotlin-library") apply false }

// Vem no classpath do plugin acima, na versão do catálogo.
apply(plugin = "org.cyclonedx.bom")

group = "payin.commons"

// O plugin é um build incluído: sem isto, o pipeline não o verificaria nem publicaria.
listOf("ktlintCheck", "publish").forEach { name ->
    tasks.register(name) { dependsOn(gradle.includedBuild("gradle-plugin").task(":$name")) }
}
