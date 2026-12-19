import MoviePilotCore
import SwiftUI
import WidgetKit

/// 单一原生扩展注册桌面主体与锁屏状态两类静态小组件。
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
