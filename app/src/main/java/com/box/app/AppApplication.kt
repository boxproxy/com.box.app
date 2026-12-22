package com.box.app

import android.app.Application
import android.content.res.Configuration
import android.content.Context
import android.util.Log
import com.box.app.data.AppIconManager
import com.topjohnwu.superuser.Shell
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.langs.textmate.registry.model.ThemeModel
import io.github.rosemoe.sora.langs.textmate.registry.provider.AssetsFileResolver
import org.eclipse.tm4e.core.registry.IThemeSource

class AppApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        configureRootShell()
        if (!isMainProcess()) {
            return
        }
        AppIconManager.syncAppliedIcon(applicationContext)
        initTextMate()
    }

    private fun configureRootShell() {
        Shell.enableVerboseLogging = BuildConfig.DEBUG
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setContext(applicationContext)
                .setFlags(Shell.FLAG_MOUNT_MASTER)
                .setTimeout(60)
        )
    }

    private fun isMainProcess(): Boolean {
        return getProcessName() == packageName
    }

    companion object {
        private const val TAG = "BoxAppTextMate"

        @Volatile
        lateinit var appContext: Context
            private set
    }

    private fun initTextMate() {
        runCatching {
            FileProviderRegistry.getInstance().addFileProvider(AssetsFileResolver(assets))
        }.exceptionOrNull()?.let { Log.w(TAG, "Failed to register TextMate assets", it) }

        val themeRegistry = ThemeRegistry.getInstance()
        loadTextMateTheme(themeRegistry, name = "darcula", dark = true)
        loadTextMateTheme(themeRegistry, name = "light", dark = false)

        val isNightMode =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        runCatching {
            themeRegistry.setTheme(if (isNightMode) "darcula" else "light")
        }.exceptionOrNull()?.let { Log.w(TAG, "Failed to set default TextMate theme", it) }
        runCatching {
            GrammarRegistry.getInstance().loadGrammars("textmate/languages.json")
        }.exceptionOrNull()?.let { Log.w(TAG, "Failed to load TextMate grammars", it) }
    }

    private fun loadTextMateTheme(
        themeRegistry: ThemeRegistry,
        name: String,
        dark: Boolean
    ) {
        runCatching {
            val path = "textmate/$name.json"
            val stream = FileProviderRegistry.getInstance().tryGetInputStream(path) ?: return
            val source = IThemeSource.fromInputStream(stream, path, null)
            themeRegistry.loadTheme(ThemeModel(source, name).apply { isDark = dark })
        }.exceptionOrNull()?.let { Log.w(TAG, "Failed to load TextMate theme: $name", it) }
    }
}
