package com.moviepilot.app

import android.app.Application
import com.moviepilot.designsystem.NativeAppLanguage
import com.moviepilot.designsystem.NativeLanguagePreferences
import com.moviepilot.designsystem.moviePilotStringsFor
import com.moviepilot.rustbridge.MoviePilotCoreText
import com.moviepilot.rustbridge.MoviePilotRepository

/**
 * MoviePilot 进程级应用容器：Activity、前台服务和 WorkManager 在同一进程内共享认证会话。
 * 进程被系统回收后，仓库仍按既有“保持登录”策略从安全存储恢复。
 */
class MoviePilotApplication : Application() {
    val repository: MoviePilotRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        MoviePilotRepository.shared(this)
    }

    override fun onCreate() {
        super.onCreate()
        // 进程级最早注册核心文案解析器：后台服务、通知、WorkManager 与小组件
        // 在 MainActivity 挂载前也能按已保存/系统语言读取固定文案；
        // 界面壳挂载后会按活动实例语言再次注册校正。
        val earlyLanguage = NativeLanguagePreferences(this).storedOrPending()
            ?: NativeAppLanguage.preferredIn(
                List(resources.configuration.locales.size()) {
                    resources.configuration.locales[it].toLanguageTag()
                },
            )
        val earlyStrings = moviePilotStringsFor(this, earlyLanguage)
        MoviePilotCoreText.register({ key, arguments -> earlyStrings.text(key, *arguments) }, earlyLanguage.tag)
        AndroidPushProvider.ensureChannels(this)
    }
}
