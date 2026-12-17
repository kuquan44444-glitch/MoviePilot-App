/**
 * 非 struct 层（仓库、协议、插件宿主与小组件同步）的固定文案入口。
 *
 * 资源与当前界面语言由 entry 层在主窗口出现时注册解析器；未注册
 * （单元测试、小组件进程早期）时回退中文键本身并按序填充占位符，
 * 因此既有中文断言与日志语义保持不变。动态内容只作参数传入，
 * 不把服务器或用户文字当翻译键。
 */
export type MoviePilotCoreTextResolver = (key: string, args: (string | number)[]) => string;

let coreTextResolver: MoviePilotCoreTextResolver | null = null;
let coreLocaleTag: string = 'zh-CN';

/** 注册或替换当前语言的解析器，主窗口/卡片 Ability 重建时由 entry 层再次调用。 */
export function registerMoviePilotCoreText(resolver: MoviePilotCoreTextResolver, localeTag: string = 'zh-CN'): void {
  coreTextResolver = resolver;
  setMoviePilotLocale(localeTag);
}

/** 更新当前界面语言标识，供插件宿主、通知与格式化代码共用，避免写死中文。 */
export function setMoviePilotLocale(localeTag: string): void {
  coreLocaleTag = localeTag === 'zh-TW' || localeTag === 'en-US' || localeTag === 'vi-VN' ? localeTag : 'zh-CN';
}

/** 当前界面语言标识（未注册时为简体中文回退）。 */
export function moviePilotCurrentLocale(): string {
  return coreLocaleTag;
}

/** 无资源时的占位符填充：%@ 与 %d 按序消费参数，%% 还原为 %。 */
function formatFallback(key: string, args: (string | number)[]): string {
  let out = '';
  let index = 0;
  let i = 0;
  while (i < key.length) {
    const c = key.charAt(i);
    if (c === '%' && i + 1 < key.length) {
      const next = key.charAt(i + 1);
      if (next === '%') {
        out += '%';
        i += 2;
        continue;
      }
      if (next === '@' || next === 'd') {
        if (index < args.length) {
          out += String(args[index]);
          index++;
        }
        i += 2;
        continue;
      }
    }
    out += c;
    i++;
  }
  return out;
}

/** 读取固定文案；解析器缺失或异常时回退键本身。 */
export function moviePilotCoreText(key: string, ...args: (string | number)[]): string {
  if (!coreTextResolver) {
    return formatFallback(key, args);
  }
  try {
    return coreTextResolver(key, args);
  } catch {
    return formatFallback(key, args);
  }
}
