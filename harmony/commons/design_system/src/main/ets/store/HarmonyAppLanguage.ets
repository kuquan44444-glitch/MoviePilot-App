import i18n from '@ohos.i18n';
import { moviePilotStringResources } from './GeneratedStringResources';

/** 原生语言选择器的稳定标识、自称和短标签。 */
export interface HarmonyLocaleOption {
  code: string;
  label: string;
  shortLabel: string;
}

export const HARMONY_LOCALE_OPTIONS: HarmonyLocaleOption[] = [
  { code: 'zh-CN', label: '简体中文', shortLabel: '简体' },
  { code: 'zh-TW', label: '繁體中文', shortLabel: '繁體' },
  { code: 'en-US', label: 'English', shortLabel: 'EN' },
  { code: 'vi-VN', label: 'Tiếng Việt', shortLabel: 'VI' }
];

/** 读取系统首选语言顺序，供未设置语言的实例回退。 */
export function harmonySystemLanguages(fallback: string = ''): string[] {
  try {
    return i18n.System.getPreferredLanguageList();
  } catch {
    return [fallback];
  }
}

/** 返回受支持的选项，用于显示已有表单右侧的值。 */
export function harmonyLocaleOption(code: string): HarmonyLocaleOption {
  return HARMONY_LOCALE_OPTIONS.find((option: HarmonyLocaleOption) => option.code === code)
    ?? HARMONY_LOCALE_OPTIONS[0];
}

/** 通过窗口的资源管理器读取已选语言，避免改变系统或其他应用的语言。 */
export function harmonyText(locale: string, uiContext: UIContext, key: string, ...args: (string | number)[]): string {
  const name = moviePilotStringResources.get(key);
  const manager = uiContext.getHostContext()?.resourceManager;
  if (!name || !manager) { return key; }
  try {
    const configuration = manager.getOverrideConfiguration();
    configuration.locale = locale.replace('-', '_');
    return manager.getOverrideResourceManager(configuration).getStringByNameSync(name, ...args);
  } catch {
    return key;
  }
}

let harmonyHostContext: UIContext | null = null;

/** 主窗口出现时登记 UI 上下文，供无 struct 的设计系统代码读取当前语言文案。 */
export function registerHarmonyHostContext(uiContext: UIContext): void {
  harmonyHostContext = uiContext;
}

/**
 * 无 struct 场景读取当前语言文案：语言取 AppStorage 的活动实例设置，
 * 资源管理器取已登记的主窗口上下文；未登记时回退中文键并填充占位符。
 */
export function harmonyCoreText(key: string, ...args: (string | number)[]): string {
  const locale = AppStorage.get<string>('mp_locale') ?? 'zh-CN';
  if (!harmonyHostContext) {
    let out = '';
    let index = 0;
    let i = 0;
    while (i < key.length) {
      const c = key.charAt(i);
      if (c === '%' && i + 1 < key.length) {
        const next = key.charAt(i + 1);
        if (next === '%') { out += '%'; i += 2; continue; }
        if (next === '@' || next === 'd') {
          if (index < args.length) { out += String(args[index]); index++; }
          i += 2;
          continue;
        }
      }
      out += c;
      i++;
    }
    return out;
  }
  return harmonyText(locale, harmonyHostContext, key, ...args);
}
