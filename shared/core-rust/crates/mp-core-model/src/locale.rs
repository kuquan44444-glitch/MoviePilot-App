//! Rust 内核面向用户文案的语言选择与翻译表。
//!
//! 内核默认仍返回简体中文键（`description_zh`、`engine_label_zh` 等字段保持
//! FFI 兼容），平台层用各自的词条系统本地化；需要直接在 Rust 侧得到译文的
//! 调用方使用本模块的 `localized` / `localized_format`，译文与
//! `shared/l10n/app.strings.json` 中同名键保持一致。

/// 内核支持的界面语言。
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Default)]
pub enum CoreLocale {
    /// 简体中文（默认，键本身）。
    #[default]
    ZhHans,
    /// 繁體中文。
    ZhHant,
    /// English。
    En,
    /// Tiếng Việt。
    Vi,
}

impl CoreLocale {
    /// 从 BCP-47 语言标签解析，无法识别时回退简体中文。
    pub fn from_tag(tag: &str) -> Self {
        let lower = tag.trim().to_ascii_lowercase();
        if lower.starts_with("zh-tw") || lower.starts_with("zh-hk") || lower.starts_with("zh-mo")
            || lower.starts_with("zh-hant")
        {
            Self::ZhHant
        } else if lower.starts_with("en") {
            Self::En
        } else if lower.starts_with("vi") {
            Self::Vi
        } else {
            Self::ZhHans
        }
    }

    /// 返回规范 BCP-47 标签。
    pub fn tag(self) -> &'static str {
        match self {
            Self::ZhHans => "zh-CN",
            Self::ZhHant => "zh-TW",
            Self::En => "en-US",
            Self::Vi => "vi-VN",
        }
    }
}

/// 翻译表：(简体键, 繁體, English, Tiếng Việt)，占位符为 `%@`。
const TABLE: &[(&str, &str, &str, &str)] = &[
    // 播放内核与路由标签
    ("AVPlayer 原生", "AVPlayer 原生", "AVPlayer Native", "AVPlayer gốc"),
    ("MPV 全能", "MPV 全能", "MPV Enhanced", "MPV toàn năng"),
    ("VLCKit 兼容", "VLCKit 相容", "VLCKit Legacy", "VLCKit tương thích"),
    ("Media3 原生", "Media3 原生", "Media3 Native", "Media3 gốc"),
    ("IJK 增强", "IJK 增強", "IJK Enhanced", "IJK tăng cường"),
    ("STRM 直链", "STRM 直連", "STRM Direct", "Liên kết trực tiếp STRM"),
    ("局域网直连", "區域網直連", "LAN Direct", "Kết nối trực tiếp mạng nội bộ"),
    ("外网直连", "外網直連", "WAN Direct", "Kết nối trực tiếp từ mạng ngoài"),
    ("后台中转", "背景中轉", "Proxy", "Chuyển tiếp nền"),
    // 订阅与资源促销
    ("监控中", "監控中", "Monitoring", "Đang theo dõi"),
    ("2X免费", "2X免費", "2X free", "Miễn phí 2X"),
    ("免费", "免費", "Free", "Miễn phí"),
    ("普通", "普通", "Regular", "Thông thường"),
    // Cron 摘要
    ("未设置定时周期", "未設定定時週期", "No schedule set", "Chưa đặt lịch định kỳ"),
    ("自定义调度表达式", "自訂排程表達式", "Custom schedule expression", "Biểu thức lịch tùy chỉnh"),
    ("自定义调度（%@ 段）", "自訂排程（%@ 段）", "Custom schedule (%@ fields)", "Lịch tùy chỉnh (%@ trường)"),
    ("自定义表达式：%@", "自訂表達式：%@", "Custom expression: %@", "Biểu thức tùy chỉnh: %@"),
    ("每 %@ 分钟执行一次", "每 %@ 分鐘執行一次", "Runs every %@ minutes", "Chạy mỗi %@ phút"),
    ("每 %@ 小时的第 %@ 分执行", "每 %@ 小時的第 %@ 分執行", "Runs every %@ hours at minute %@", "Chạy mỗi %@ giờ vào phút %@"),
    ("每天 %@:%@ 执行", "每天 %@:%@ 執行", "Runs daily at %@:%@", "Chạy hằng ngày lúc %@:%@"),
    ("每月最后一天 %@:%@ 执行", "每月最後一天 %@:%@ 執行", "Runs on the last day of each month at %@:%@", "Chạy vào ngày cuối mỗi tháng lúc %@:%@"),
    ("分:%@ 时:%@ 日:%@ 月:%@ 周:%@", "分:%@ 時:%@ 日:%@ 月:%@ 週:%@", "Minute:%@ Hour:%@ Day:%@ Month:%@ Weekday:%@", "Phút:%@ Giờ:%@ Ngày:%@ Tháng:%@ Thứ:%@"),
    // 端点与传输错误
    ("端点路径不能为空或超过 64 段", "端點路徑不能為空或超過 64 段", "Endpoint path must not be empty or exceed 64 segments", "Đường dẫn điểm cuối không được trống hoặc vượt quá 64 đoạn"),
    ("端点路径包含非法段：%@", "端點路徑包含非法段：%@", "Endpoint path contains an invalid segment: %@", "Đường dẫn điểm cuối chứa đoạn không hợp lệ: %@"),
    ("构造后的地址超出了实例源路径边界", "建構後的地址超出了執行個體來源路徑邊界", "The constructed URL escapes the instance origin path", "URL đã tạo vượt ra ngoài đường dẫn nguồn của máy chủ"),
    ("网络连接失败：%@", "網路連線失敗：%@", "Network connection failed: %@", "Kết nối mạng thất bại: %@"),
    ("请求超时", "請求逾時", "Request timeout", "Thời gian chờ yêu cầu"),
    ("请求已取消", "請求已取消", "Request cancelled", "Yêu cầu đã bị hủy"),
    ("拒绝跨源重定向", "拒絕跨來源重新導向", "Cross-origin redirect refused", "Đã từ chối chuyển hướng khác nguồn"),
    // 服务地址错误
    ("服务地址不能为空", "服務地址不能為空", "Server address must not be empty", "Địa chỉ máy chủ không được để trống"),
    ("仅支持 http 或 https 协议", "僅支援 http 或 https 協定", "Only http or https is supported", "Chỉ hỗ trợ giao thức http hoặc https"),
    ("服务地址缺少合法主机名", "服務地址缺少合法主機名", "Server address is missing a valid host name", "Địa chỉ máy chủ thiếu tên máy hợp lệ"),
    ("服务地址不允许内嵌用户名或密码", "服務地址不允許內嵌使用者名稱或密碼", "Server address must not embed a username or password", "Địa chỉ máy chủ không được chứa tên đăng nhập hoặc mật khẩu"),
    ("服务地址格式无效：%@", "服務地址格式無效：%@", "Invalid server address format: %@", "Định dạng địa chỉ máy chủ không hợp lệ: %@"),
    ("无效路径转义", "無效路徑逸出", "Invalid path escape", "Ký tự thoát đường dẫn không hợp lệ"),
    // 通行密钥错误
    ("已取消通行密钥验证", "已取消通行密鑰驗證", "Passkey verification cancelled", "Đã hủy xác minh khóa truy cập"),
    ("通行密钥验证已过期，请重新尝试。", "通行密鑰驗證已過期，請重新嘗試。", "Passkey verification expired. Please try again.", "Xác minh khóa truy cập đã hết hạn, vui lòng thử lại."),
    ("当前连接或系统不支持通行密钥，请使用 HTTPS 地址和支持的系统。", "目前連線或系統不支援通行密鑰，請使用 HTTPS 地址和支援的系統。", "Passkeys are not supported by this connection or system. Use an HTTPS address and a supported system.", "Kết nối hoặc hệ thống hiện tại không hỗ trợ khóa truy cập, hãy dùng địa chỉ HTTPS và hệ thống được hỗ trợ."),
    ("请更新实例的前端资源后，再使用 App 通行密钥登录。", "請更新執行個體的前端資源後，再使用 App 通行密鑰登入。", "Update the instance frontend assets before signing in with an app passkey.", "Hãy cập nhật tài nguyên giao diện của máy chủ trước khi đăng nhập bằng khóa truy cập trong ứng dụng."),
    ("通行密钥验证结果无效，请重新尝试。", "通行密鑰驗證結果無效，請重新嘗試。", "Invalid passkey verification result. Please try again.", "Kết quả xác minh khóa truy cập không hợp lệ, vui lòng thử lại."),
    ("未能完成通行密钥验证，请重新尝试。", "未能完成通行密鑰驗證，請重新嘗試。", "Could not complete passkey verification. Please try again.", "Không thể hoàn tất xác minh khóa truy cập, vui lòng thử lại."),
    // STRM / 深链错误
    ("STRM 文件体积超出 64KB 安全上限", "STRM 檔案體積超出 64KB 安全上限", "STRM file exceeds the 64 KB safety limit", "Tệp STRM vượt quá giới hạn an toàn 64 KB"),
    ("STRM 文件包含二进制数据，非有效直链文本", "STRM 檔案包含二進位資料，非有效直連文字", "STRM file contains binary data and is not valid direct-link text", "Tệp STRM chứa dữ liệu nhị phân, không phải văn bản liên kết trực tiếp hợp lệ"),
    ("STRM 文件未包含有效的播放地址", "STRM 檔案未包含有效的播放地址", "STRM file does not contain a valid playback URL", "Tệp STRM không chứa địa chỉ phát hợp lệ"),
    ("STRM 播放地址不是合法的 HTTP/HTTPS URL", "STRM 播放地址不是合法的 HTTP/HTTPS URL", "STRM playback address is not a valid HTTP/HTTPS URL", "Địa chỉ phát STRM không phải URL HTTP/HTTPS hợp lệ"),
    ("STRM 直链仅支持 http 或 https 协议", "STRM 直連僅支援 http 或 https 協定", "STRM direct links only support http or https", "Liên kết trực tiếp STRM chỉ hỗ trợ giao thức http hoặc https"),
    ("STRM 播放地址缺少有效主机名", "STRM 播放地址缺少有效主機名", "STRM playback address is missing a valid host name", "Địa chỉ phát STRM thiếu tên máy hợp lệ"),
    ("STRM 播放地址禁止内嵌账号或密码凭据", "STRM 播放地址禁止內嵌帳號或密碼憑證", "STRM playback address must not embed account or password credentials", "Địa chỉ phát STRM không được chứa thông tin đăng nhập hoặc mật khẩu"),
    // 外部播放器错误
    ("外部播放器 URL 模板不能为空", "外部播放器 URL 範本不能為空", "External player URL template must not be empty", "Mẫu URL trình phát bên ngoài không được để trống"),
    ("无效的媒体播放链接", "無效的媒體播放連結", "Invalid media playback link", "Liên kết phát phương tiện không hợp lệ"),
    ("外部播放器仅支持安全 HTTP(S) 媒体链接", "外部播放器僅支援安全 HTTP(S) 媒體連結", "External players only support secure HTTP(S) media links", "Trình phát bên ngoài chỉ hỗ trợ liên kết phương tiện HTTP(S) an toàn"),
    ("禁止向外部播放器传递包含内嵌凭据的链接", "禁止向外部播放器傳遞包含內嵌憑證的連結", "Links with embedded credentials must not be passed to external players", "Không được truyền liên kết chứa thông tin đăng nhập cho trình phát bên ngoài"),
    ("外部播放器 URL Scheme 格式非法", "外部播放器 URL Scheme 格式非法", "Invalid external player URL scheme format", "Định dạng scheme URL của trình phát bên ngoài không hợp lệ"),
    ("不允许使用该危险协议呼起外部应用", "不允許使用該危險協定呼叫外部應用程式", "This dangerous protocol must not be used to open external apps", "Không được dùng giao thức nguy hiểm này để mở ứng dụng bên ngoài"),
    // 弹幕与 FFI 错误
    ("弹幕 JSON 解析失败：%@", "彈幕 JSON 解析失敗：%@", "Failed to parse danmaku JSON: %@", "Phân tích JSON đạn mạc thất bại: %@"),
    ("弹幕过滤选项 JSON 解析失败：%@", "彈幕過濾選項 JSON 解析失敗：%@", "Failed to parse danmaku filter options JSON: %@", "Phân tích JSON tùy chọn lọc đạn mạc thất bại: %@"),
    ("弹幕时间线序列化失败：%@", "彈幕時間線序列化失敗：%@", "Failed to serialize danmaku timeline: %@", "Tuần tự hóa dòng thời gian đạn mạc thất bại: %@"),
    ("无效地址：%@", "無效地址：%@", "Invalid address: %@", "Địa chỉ không hợp lệ: %@"),
    ("无效端点：%@", "無效端點：%@", "Invalid endpoint: %@", "Điểm cuối không hợp lệ: %@"),
    ("JSON 解析错误：%@", "JSON 解析錯誤：%@", "JSON parse error: %@", "Lỗi phân tích JSON: %@"),
];

/// 按语言返回键的译文，未收录的键原样返回。
pub fn localized(key: &str, locale: CoreLocale) -> &str {
    for (zh, hant, en, vi) in TABLE {
        if *zh == key {
            return match locale {
                CoreLocale::ZhHans => zh,
                CoreLocale::ZhHant => hant,
                CoreLocale::En => en,
                CoreLocale::Vi => vi,
            };
        }
    }
    key
}

/// 按语言返回带 `%@` 占位符的格式化译文，占位不足时保留原样。
pub fn localized_format(key: &str, locale: CoreLocale, args: &[&str]) -> String {
    let template = localized(key, locale);
    let mut out = String::with_capacity(template.len());
    let mut rest = template;
    let mut index = 0;
    while let Some(pos) = rest.find("%@") {
        out.push_str(&rest[..pos]);
        if index < args.len() {
            out.push_str(args[index]);
            index += 1;
        } else {
            out.push_str("%@");
        }
        rest = &rest[pos + 2..];
    }
    out.push_str(rest);
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_locale_tags_and_translates() {
        assert_eq!(CoreLocale::from_tag("zh-TW"), CoreLocale::ZhHant);
        assert_eq!(CoreLocale::from_tag("en-US"), CoreLocale::En);
        assert_eq!(CoreLocale::from_tag("vi-VN"), CoreLocale::Vi);
        assert_eq!(CoreLocale::from_tag("fr-FR"), CoreLocale::ZhHans);
        assert_eq!(localized("监控中", CoreLocale::En), "Monitoring");
        assert_eq!(
            localized_format("每 %@ 分钟执行一次", CoreLocale::Vi, &["15"]),
            "Chạy mỗi 15 phút"
        );
        assert_eq!(localized("未收录", CoreLocale::En), "未收录");
    }
}
