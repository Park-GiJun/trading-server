import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

internal val Project.tradingCatalog: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun Project.catalogVersion(alias: String): String =
    tradingCatalog.findVersion(alias).orElseThrow { IllegalStateException("catalog 에 버전 '$alias' 가 없다") }.requiredVersion

internal fun Project.catalogLibrary(alias: String): Provider<MinimalExternalModuleDependency> =
    tradingCatalog.findLibrary(alias).orElseThrow { IllegalStateException("catalog 에 라이브러리 '$alias' 가 없다") }
