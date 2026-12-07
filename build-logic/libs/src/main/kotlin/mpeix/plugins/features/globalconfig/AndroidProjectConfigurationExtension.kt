package mpeix.plugins.features.globalconfig

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Action
import org.gradle.api.Project
import org.gradle.api.artifacts.dsl.DependencyHandler
import org.gradle.api.provider.Property
import java.io.Serializable

abstract class AndroidProjectConfigurationExtension : Serializable {

    abstract val targetSdk: Property<Int>
    abstract val compileSdk: Property<String>
    abstract val minSdk: Property<Int>
    abstract val buildToolsVersion: Property<String>
    abstract val coreLibraryDesugaringVersion: Property<String>

    abstract val defaultComposeDependencies: Property<Action<DependencyHandler>>
    fun defaultComposeDependencies(action: Action<DependencyHandler>) =
        defaultComposeDependencies.set(action)

    abstract val defaultAndroidDependencies: Property<Action<DependencyHandler>>
    fun defaultAndroidDependencies(action: Action<DependencyHandler>) =
        defaultAndroidDependencies.set(action)

    abstract val defaultDependencies: Property<Action<DependencyHandler>>
    fun defaultDependencies(action: Action<DependencyHandler>) =
        defaultDependencies.set(action)

    internal val resolvedCompileSdk: String
        get() = compileSdk.orNull ?: targetSdk.get().toString()

    internal val compileSdkMajorVersion: Int
        get() = resolvedCompileSdk.substringBefore('.').toInt()

    internal val compileSdkMinorVersion: Int?
        get() = resolvedCompileSdk.substringAfter('.', "").toIntOrNull()

    internal fun finalize() {
        require(targetSdk.isPresent) { "Property `targetSdk` must be set via `androidProjectConfiguration` extension in the root project" }
        targetSdk.finalizeValue()
        compileSdk.finalizeValue()
        compileSdk.orNull?.let { value ->
            require(value.matches(CompileSdkVersionRegex)) {
                "Property `compileSdk` must be in `<major>` or `<major>.<minor>` format, got `$value`"
            }
        }
        require(minSdk.isPresent) { "Property `minSdk` must be set via `androidProjectConfiguration` extension in the root project" }
        minSdk.finalizeValue()
        require(buildToolsVersion.isPresent) { "Property `buildToolsVersion` must be set via `androidProjectConfiguration` extension in the root project" }
        buildToolsVersion.finalizeValue()
        require(coreLibraryDesugaringVersion.isPresent) { "Property `coreLibraryDesugaringVersion` must be set via `androidProjectConfiguration` extension in the root project" }
        coreLibraryDesugaringVersion.finalizeValue()
    }
}

private val CompileSdkVersionRegex = Regex("""^\d+(\.\d+)?$""")

internal fun Project.registerAndroidProjectConfigurationExtension() {
    assert(project == rootProject) {
        "Extension `androidProjectConfiguration` can be registered only in the root project"
    }
    val ext = extensions.create(
        /* name = */ "androidProjectConfiguration",
        /* type = */ AndroidProjectConfigurationExtension::class.java
    )
    afterEvaluate { ext.finalize() }
}

internal fun Project.getAndroidProjectConfiguration(): AndroidProjectConfigurationExtension =
    rootProject.extensions.getByType(AndroidProjectConfigurationExtension::class.java)

context(androidExt: ApplicationExtension)
internal fun setupCompileSdk(config: AndroidProjectConfigurationExtension) {
    val minorVersion = config.compileSdkMinorVersion
    if (minorVersion == null) {
        androidExt.compileSdk = config.compileSdkMajorVersion
    } else {
        androidExt.compileSdk {
            version = release(config.compileSdkMajorVersion) {
                minorApiLevel = minorVersion
            }
        }
    }
}

context(androidExt: LibraryExtension)
internal fun setupCompileSdk(config: AndroidProjectConfigurationExtension) {
    val minorVersion = config.compileSdkMinorVersion
    if (minorVersion == null) {
        androidExt.compileSdk = config.compileSdkMajorVersion
    } else {
        androidExt.compileSdk {
            version = release(config.compileSdkMajorVersion) {
                minorApiLevel = minorVersion
            }
        }
    }
}
