import {
  HarmonyAppearanceStore,
  HarmonyPageHeader,
  harmonyText,
  mpPrimaryText
} from '@moviepilot/design_system';

/**
 * 鸿蒙「更多」一级主页面（精简版）：仅保留音乐与设置入口，
 * 资源搜索、下载、文件、插件、工作流与系统工具入口已移除。
 */
@Component
export struct HarmonyMoreHubPage {
  @StorageLink(HarmonyAppearanceStore.KEY_LOCALE) locale: string = 'zh-CN';
  @StorageLink(HarmonyAppearanceStore.KEY_IS_DARK) isDark: boolean = true;
  @StorageLink(HarmonyAppearanceStore.KEY_PURE_BLACK) pureBlack: boolean = false;
  onSelectRoute: (routeId: string) => void = () => {};

  private baseCardBg(): string {
    if (this.isDark) {
      return this.pureBlack ? '#12FFFFFF' : '#18FFFFFF';
    }
    return '#C8FFFFFF';
  }

  private neutralBorderColor(): string {
    return this.isDark ? '#1CFFFFFF' : '#10000000';
  }

  /** 右侧双叠紧凑横卡（站点资源 / 文件管理） */
  @Builder
  private compactHorizontalBentoCard(routeId: string, title: string, symbolName: string, tintHex: string) {
    Row({ space: 10 }) {
      SymbolGlyph($r(symbolName))
        .fontSize(21)
        .fontColor([tintHex])
      Text(harmonyText(this.locale, this.getUIContext(), title))
        .fontSize(15)
        .fontWeight(FontWeight.Medium)
        .fontColor(mpPrimaryText(this.isDark))
        .maxLines(1)
        .textOverflow({ overflow: TextOverflow.Ellipsis })
        .layoutWeight(1)
      SymbolGlyph($r('sys.symbol.chevron_forward'))
        .fontSize(14)
        .fontColor([this.isDark ? '#80FFFFFF' : '#73000000'])
    }
    .width('100%')
    .height(68)
    .padding({ left: 14, right: 12 })
    .borderRadius(20)
    .backgroundColor(this.baseCardBg())
    .border({ width: 0.75, color: this.neutralBorderColor(), radius: 20 })
    .hoverEffect(HoverEffect.Highlight)
    .accessibilityText(harmonyText(this.locale, this.getUIContext(), title))
    .onClick(() => this.onSelectRoute(routeId))
  }

  build() {
    Column() {
      HarmonyPageHeader({
        title: harmonyText(this.locale, this.getUIContext(), '更多'),
        primarySymbol: 'sys.symbol.gearshape',
        primaryAccessibility: harmonyText(this.locale, this.getUIContext(), '系统设置'),
        onPrimaryClick: () => this.onSelectRoute('settings')
      })

      Scroll() {
        Column({ space: 14 }) {
          this.compactHorizontalBentoCard('music', harmonyText(this.locale, this.getUIContext(), '音乐'),
            'sys.symbol.music', '#F58FBD')
          this.compactHorizontalBentoCard('settings', harmonyText(this.locale, this.getUIContext(), '设置'),
            'sys.symbol.gearshape', '#317AF7')
        }
        .padding({ left: 16, right: 16, top: 8, bottom: 128 })
      }
      .align(Alignment.Top)
      .scrollBar(BarState.Off)
      .layoutWeight(1)
    }
    .width('100%')
    .height('100%')
  }
}
