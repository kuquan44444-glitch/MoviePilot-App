import MoviePilotCore
import SwiftUI
import WidgetKit

/// 单一原生扩展注册桌面主体、锁屏状态、正在播放与插件四类小组件。
@main
struct MoviePilotWidgets: WidgetBundle {
  /// 系统组件库自行选择尺寸，App 不自动添加到用户桌面或锁屏。
  var body: some Widget {
    MoviePilotHomeWidget()
    MoviePilotStatusWidget()
  }
}

/// Bản rút gọn dùng widget tĩnh: không đọc cấu hình máy chủ/App Group nên không lỗi cấu hình khi ký ESign.
struct MoviePilotShortcutEntry: TimelineEntry { let date: Date }

struct MoviePilotShortcutProvider: TimelineProvider {
  func placeholder(in context: Context) -> MoviePilotShortcutEntry { .init(date: Date()) }
  func getSnapshot(in context: Context, completion: @escaping (MoviePilotShortcutEntry) -> Void) {
    completion(.init(date: Date()))
  }
  func getTimeline(in context: Context, completion: @escaping (Timeline<MoviePilotShortcutEntry>) -> Void) {
    completion(Timeline(entries: [.init(date: Date())], policy: .never))
  }
}

struct MoviePilotShortcutWidgetView: View {
  let entry: MoviePilotShortcutEntry
  @Environment(\.widgetFamily) private var family
  var body: some View {
    Group {
      if family == .accessoryInline {
        Label(L10n.text("发现"), systemImage: "film")
      } else if family == .accessoryCircular {
        Image(systemName: "film.fill").font(.title2)
      } else {
        VStack(alignment: .leading, spacing: 10) {
          Text("MoviePilot").font(.headline)
          shortcut("发现", icon: "film", url: "moviepilot://discover")
          shortcut("搜索", icon: "magnifyingglass", url: "moviepilot://search")
          shortcut("稍后观看", icon: "bookmark", url: "moviepilot://subscribe")
          if family == .systemLarge || family == .accessoryRectangular {
            shortcut("历史记录", icon: "clock.arrow.circlepath", url: "moviepilot://subscribe")
          }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
      }
    }
    .containerBackground(.background, for: .widget)
    .widgetURL(URL(string: "moviepilot://discover"))
  }
  private func shortcut(_ key: String, icon: String, url: String) -> some View {
    Link(destination: URL(string: url)!) {
      Label(L10n.text(key), systemImage: icon).font(.subheadline.weight(.semibold))
    }
  }
}

struct MoviePilotHomeWidget: Widget {
  var body: some WidgetConfiguration {
    StaticConfiguration(kind: "MoviePilotHome", provider: MoviePilotShortcutProvider()) {
      MoviePilotShortcutWidgetView(entry: $0)
    }
    .configurationDisplayName("MoviePilot")
    .description("发现")
    .supportedFamilies([.systemSmall, .systemMedium, .systemLarge])
  }
}

struct MoviePilotStatusWidget: Widget {
  var body: some WidgetConfiguration {
    StaticConfiguration(kind: "MoviePilotStatus", provider: MoviePilotShortcutProvider()) {
      MoviePilotShortcutWidgetView(entry: $0)
    }
    .configurationDisplayName("MoviePilot")
    .description("发现")
    .supportedFamilies([.accessoryInline, .accessoryCircular, .accessoryRectangular])
  }
}

/// 固定音频播控桌面小组件，展示正在播放的插件歌曲、封面、同步歌词与播控按钮。
struct MoviePilotNowPlayingWidget: Widget {
  /// 使用系统交互式 Intent 直接触发播放/暂停、切歌与喜欢操作。
  var body: some WidgetConfiguration {
    StaticConfiguration(
      kind: "MoviePilotNowPlaying", provider: MoviePilotNowPlayingProvider()
    ) {
      MoviePilotNowPlayingWidgetView(entry: $0)
    }
    .configurationDisplayName("MoviePilot 正在播放")
    .description("查看正在播放的插件音频、专辑封面与歌词，并快捷控制播放。")
    .supportedFamilies([.systemSmall, .systemMedium, .systemLarge])
  }
}

/// 插件预设与声明式自定义布局桌面小组件。
struct MoviePilotPluginWidget: Widget {
  /// 支持选择已启用插件的数据指标、进度列表、海报横幅或自定义交互卡片。
  var body: some WidgetConfiguration {
    AppIntentConfiguration(
      kind: "MoviePilotPlugin", intent: MoviePilotPluginConfiguration.self,
      provider: MoviePilotPluginProvider()
    ) {
      MoviePilotPluginWidgetView(entry: $0)
    }
    .configurationDisplayName("MoviePilot 插件")
    .description("将已启用插件的实时指标、列表或自定义交互卡片固定到桌面。")
    .supportedFamilies([.systemSmall, .systemMedium, .systemLarge])
  }
}
