package com.moviepilot.rustbridge

/**
 * 非 Compose 层（仓库、协议、插件宿主、通知与小组件）的固定文案入口。
 *
 * 资源与当前界面语言由 design-system 层在启动及切换语言时注册解析器；
 * 未注册（单元测试、进程早期）时回退中文键本身并按序填充占位符，
 * 因此既有中文断言与日志语义保持不变。动态内容只作参数传入，
 * 不把服务器或用户文字当翻译键。
 */
object MoviePilotCoreText {
    /** 解析器签名：共享文案键加位置参数，返回当前语言文案。 */
    fun interface Resolver {
        fun resolve(key: String, arguments: Array<out Any>): String
    }

    @Volatile
    private var resolver: Resolver? = null

    @Volatile
    private var localeTag: String = "zh-CN"

    /** 注册或替换当前语言的解析器，切换语言时由界面层再次调用。 */
    fun register(resolver: Resolver, localeTag: String = "zh-CN") {
        this.resolver = resolver
        this.localeTag = when (localeTag) {
            "zh-CN", "zh-TW", "en-US", "vi-VN" -> localeTag
            else -> "zh-CN"
        }
    }

    /** 当前界面语言标识，供插件宿主、通知与格式化代码共用，避免写死中文。 */
    fun currentLocaleTag(): String = localeTag

    /** 读取固定文案；解析器缺失或异常时回退键本身。 */
    fun text(key: String, vararg arguments: Any): String {
        val current = resolver ?: return formatFallback(key, arguments)
        return try {
            current.resolve(key, arguments)
        } catch (_: Exception) {
            formatFallback(key, arguments)
        }
    }

    /** 无资源时的占位符填充：%@ 与 %d 按序消费参数，%% 还原为 %。 */
    internal fun formatFallback(key: String, arguments: Array<out Any>): String {
        if (arguments.isEmpty()) return key.replace("%%", "%")
        val out = StringBuilder()
        var index = 0
        var i = 0
        while (i < key.length) {
            val c = key[i]
            if (c == '%' && i + 1 < key.length) {
                when (key[i + 1]) {
                    '%' -> {
                        out.append('%')
                        i += 2
                        continue
                    }
                    '@', 'd' -> {
                        if (index < arguments.size) out.append(arguments[index++])
                        i += 2
                        continue
                    }
                }
            }
            out.append(c)
            i++
        }
        return out.toString()
    }
}

/** 非 Compose 代码读取当前界面语言固定文案的简写。 */
fun moviePilotCoreText(key: String, vararg arguments: Any): String =
    MoviePilotCoreText.text(key, *arguments)
