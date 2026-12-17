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

/** 资源管理器最小结构接口，避免 design_system 依赖具体 Ability 类型。 */
export interface HarmonyStringResourceManager {
  getOverrideConfiguration(): HarmonyResourceConfiguration;
  getOverrideResourceManager(configuration: HarmonyResourceConfiguration): HarmonyStringResourceManager;
  getStringByNameSync(name: string, ...args: (string | number)[]): string;
}

/** 资源覆盖配置最小结构接口，只改语言字段。 */
export interface HarmonyResourceConfiguration {
  locale: string;
}

/** Ability 上下文最小结构接口，只取资源管理器。 */
interface HarmonyAbilityContextLike {
  resourceManager: HarmonyStringResourceManager;
}

function harmonyTextWithManager(locale: string, manager: HarmonyStringResourceManager | null | undefined,
  key: string, ...args: (string | number)[]): string {
  const name = moviePilotStringResources.get(key);
  if (!name || !manager) { return formatHarmonyFallback(key, args); }
  try {
    const configuration = manager.getOverrideConfiguration();
    configuration.locale = locale.replace('-', '_');
    return manager.getOverrideResourceManager(configuration).getStringByNameSync(name, ...args);
  } catch {
    return formatHarmonyFallback(key, args);
  }
}

function formatHarmonyFallback(key: string, args: (string | number)[]): string {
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

/** 通过窗口的资源管理器读取已选语言，避免改变系统或其他应用的语言。 */
export function harmonyText(locale: string, uiContext: UIContext, key: string, ...args: (string | number)[]): string {
  const host = uiContext.getHostContext();
  const manager = host ? (host as Object as HarmonyAbilityContextLike).resourceManager : null;
  return harmonyTextWithManager(locale, manager, key, ...args);
}

let harmonyHostContext: UIContext | null = null;
let harmonyAbilityManager: HarmonyStringResourceManager | null = null;

/** 主窗口出现时登记 UI 上下文，供无 struct 的设计系统代码读取当前语言文案。 */
export function registerHarmonyHostContext(uiContext: UIContext): void {
  harmonyHostContext = uiContext;
}

/**
 * 登记 Ability 上下文的资源管理器：EntryAbility 冷启动、后台通知与
 * FormExtensionAbility 卡片进程没有主窗口 UIContext 时也能本地化。
 */
export function registerHarmonyAbilityContext(context: Object): void {
  try {
    harmonyAbilityManager = (context as HarmonyAbilityContextLike).resourceManager ?? null;
  } catch {
    harmonyAbilityManager = null;
  }
}

/**
 * 无 struct 场景读取当前语言文案：语言取 AppStorage 的活动实例设置，
 * 资源管理器取已登记的主窗口或 Ability 上下文；未登记时回退中文键并填充占位符。
 */
export function harmonyCoreText(key: string, ...args: (string | number)[]): string {
  const locale = AppStorage.get<string>('mp_locale') ?? 'zh-CN';
  if (harmonyHostContext) {
    return harmonyText(locale, harmonyHostContext, key, ...args);
  }
  if (harmonyAbilityManager) {
    return harmonyTextWithManager(locale, harmonyAbilityManager, key, ...args);
  }
  return formatHarmonyFallback(key, args);
}
