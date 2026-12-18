plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Version façon commune (guide du kit, § 13) : X.Y décidé ici, N = numéro de fabrication GitHub.
val numeroFabrication = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

// Clé de signature : donnée par la fabrication commune, seulement pour la branche principale.
// Sans elle (demandes de fusion, fabrication locale), l'APK est un APK d'essai, signé avec la clé
// de débogage : il s'installe à côté de l'appli, sans la remplacer.
val fichierCle: String? = System.getenv("KEYSTORE_FILE")?.takeIf { it.isNotBlank() }
val avecCle = fichierCle != null

android {
    namespace = "io.github.auborddulit.mairiepoppins"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "io.github.auborddulit.mairiepoppins"
        minSdk = 26
        targetSdk = 37
        versionCode = numeroFabrication
        versionName = "0.1.$numeroFabrication"
        manifestPlaceholders["nomAppli"] = "@string/app_name"
    }

    signingConfigs {
        if (avecCle) {
            create("publication") {
                storeFile = file(fichierCle!!)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD") ?: System.getenv("KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (avecCle) {
                signingConfig = signingConfigs.getByName("publication")
            } else {
                signingConfig = signingConfigs.getByName("debug")
                applicationIdSuffix = ".essai"
                versionNameSuffix = "-essai"
                manifestPlaceholders["nomAppli"] = "@string/app_name_essai"
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            manifestPlaceholders["nomAppli"] = "@string/app_name_essai"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        // Écran « Langue » du téléphone (Android 13 et plus) : français et anglais seulement.
        generateLocaleConfig = true
        localeFilters += listOf("en", "fr")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Prête pour F-Droid : pas de bloc de dépendances chiffré par Google dans l'APK.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    lint {
        abortOnError = true
        checkDependencies = false
    }
}

// Le journal des changements (CHANGELOG.md, à la racine) est copié dans l'APK pour l'écran « Quoi de neuf ».
abstract class CopierJournal : DefaultTask() {
    @get:InputFile
    abstract val journal: RegularFileProperty

    @get:OutputDirectory
    abstract val sortie: DirectoryProperty

    @TaskAction
    fun copier() {
        val dossier = sortie.get().asFile
        dossier.deleteRecursively()
        dossier.mkdirs()
        journal.get().asFile.copyTo(File(dossier, "CHANGELOG.md"))
    }
}

val copierJournal = tasks.register<CopierJournal>("copierJournal") {
    journal.set(layout.projectDirectory.file("../CHANGELOG.md"))
}

// Des essais relisent le vrai journal et les textes de l'appli : Gradle doit les relancer quand ils changent.
tasks.withType<Test>().configureEach {
    inputs.file(layout.projectDirectory.file("../CHANGELOG.md")).withPropertyName("journal").withPathSensitivity(PathSensitivity.NONE)
    inputs.dir(layout.projectDirectory.dir("src/main/res")).withPropertyName("textes").withPathSensitivity(PathSensitivity.RELATIVE)
}

androidComponents {
    onVariants { variante ->
        variante.sources.assets?.addGeneratedSourceDirectory(copierJournal, CopierJournal::sortie)
    }
}

dependencies {
    implementation(project(":kit-compose"))
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    // Vérifications en arrière-plan, sans services Google (Apache 2.0).
    implementation("androidx.work:work-runtime:2.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    // Lecture du HTML (texte des annonces, pages d'origine). Licence MIT.
    implementation("org.jsoup:jsoup:1.24.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    // Lecteur XML d'Android, pour lire les flux dans les essais (hors du téléphone). Licence de type BSD.
    testImplementation("net.sf.kxml:kxml2:2.3.0")
}
