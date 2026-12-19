import { common } from '@kit.AbilityKit';
import { preferences } from '@kit.ArkData';
import { formBindingData, formProvider } from '@kit.FormKit';
import {
  MoviePilotRepository,
  NativeWidgetBackground,
  NativeWidgetReadGuard,
  NativeWidgetReadStatus,
  MpTransferHistoryItem,
  formatByteSize,
  formatSpeed,
  nativeWidgetSampleTime,
  nativeWidgetScopeForIdentity,
  nativeWidgetSessionEnvelope,
  moviePilotCoreText
} from '@moviepilot/core_rust_bridge';

/** 已放置卡片的用户布局偏好与系统表单绑定。 */
interface ActiveFormBinding {
  formId: string;
  formName: string;
  dimension: string;
  content: string;
  showMediaNames: boolean;
}

/** 卡片读取层返回的作用域快照与用户可见状态。 */
interface WidgetSnapshotReadResult {
  snapshot: Record<string, Object> | null;
  state: string;
}

const SECURE_PREF_NAME: string = 'mp_harmony_secure_store';
const KEY_ACTIVE_BINDINGS: string = 'mp_active_form_bindings_v1';
const KEY_ACTIVE_WIDGET_SCOPE: string = 'mp_active_widget_scope_v1';
const KEY_ACTIVE_WIDGET_GENERATION: string = 'mp_active_widget_generation_v1';
const KEY_MAIN_SNAPSHOT: string = 'mp_widget_snapshot_v1';
const KEY_NOW_PLAYING: string = 'mp_now_playing_widget_v1';
const KEY_PLUGIN_SNAPSHOTS: string = 'mp_plugin_widgets_snapshots_v1';
const KEY_PLUGIN_RUNTIME_MAP: string = 'mp_plugin_runtime_widgets_v1';
const KEY_WIDGET_READ_BLOCK: string = 'mp_widget_read_block_v1';

/** 仅接纳普通对象，拒绝数组和空值进入卡片字段读取。 */
function asRec(val: Object | null | undefined): Record<string, Object> | null {
  if (val !== null && val !== undefined && typeof val === 'object' && !Array.isArray(val)) {
    return val as Record<string, Object>;
  }
  return null;
}

/** 读取字符串字段，并将缺失值与空值统一为调用方默认值。 */
function strVal(obj: Record<string, Object> | null, key: string, fallback: string = ''): string {
  if (!obj || obj[key] === undefined || obj[key] === null) {
    return fallback;
  }
  const s = String(obj[key]);
  return s === 'null' ? fallback : s;
}

/** 读取有限数值，拒绝无效数字污染卡片统计。 */
function numVal(obj: Record<string, Object> | null, key: string, fallback: number = 0): number {
  if (!obj || obj[key] === undefined || obj[key] === null) {
    return fallback;
  }
  const n = Number(obj[key]);
  return Number.isFinite(n) ? n : fallback;
}

/** 兼容布尔值与字符串表示，缺失字段使用显式默认值。 */
function boolVal(obj: Record<string, Object> | null, key: string, fallback: boolean = false): boolean {
  if (!obj || obj[key] === undefined || obj[key] === null) {
    return fallback;
  }
  if (typeof obj[key] === 'boolean') {
    return obj[key] as boolean;
  }
  return String(obj[key]).toLowerCase() === 'true';
}

/** 安全解析持久化快照，损坏数据返回不可用而不抛向表单投影。 */
function parseJson(raw: string): Object | null {
  try {
    if (!raw || raw.trim().length === 0) { return null; }
    return JSON.parse(raw) as Object;
  } catch {
    return null;
  }
}

/** 生成当前本地时间，仅用于卡片展示，不作为期限判断依据。 */
function currentHhMm(): string {
  const now = new Date();
  const hh = `${now.getHours()}`.padStart(2, '0');
  const mm = `${now.getMinutes()}`.padStart(2, '0');
  return `${hh}:${mm}`;
}

/** 构造主体卡片统一统计字段及强调色。 */
function makeMainMetric(id: string, title: string, value: string, tone: string = 'default'): Record<string, Object> {
  const m: Record<string, Object> = {};
  m['id'] = id;
  m['title'] = title;
  m['value'] = value;
  m['tone'] = tone;
  return m;
}

/**
 * 鸿蒙主应用侧桌面服务卡片全量同步服务：
 * - 在主应用启动、回到前台或收到播控指令时，静默拉取主体 4 类快照（`overview`/`downloads`/`imports`/`subscriptions`）；
 * - 写入 `mp_harmony_secure_store` 并通过 `formProvider.updateForm` 即时刷新全部已放置桌面卡片。
 */
export class HarmonyWidgetSyncService {
  private static instance: HarmonyWidgetSyncService | null = null;
  private syncing: boolean = false;
  private lastSyncEpochMs: number = 0;
  private resyncRequested: boolean = false;
  private cleanupFlush: Promise<void> = Promise.resolve();

  /** 获取桌面卡片同步服务全局单例。 */
  static shared(): HarmonyWidgetSyncService {
    if (!HarmonyWidgetSyncService.instance) {
      HarmonyWidgetSyncService.instance = new HarmonyWidgetSyncService();
    }
    return HarmonyWidgetSyncService.instance;
  }

  /** 注销、切实例或认证失效时清掉全部私有快照，只保留卡片布局和已放置登记。 */
  async clearWidgetPrivateSnapshots(context: common.Context): Promise<void> {
    // 独立标记先同步撤销；Preferences 删除或 flush 失败不能恢复旧会话读取。
    let revokeFailed = false;
    try { NativeWidgetReadGuard.revoke(context); } catch { revokeFailed = true; }
    const background = NativeWidgetBackground.disable(context).catch(() => { revokeFailed = true; });
    try {
      const pref = preferences.getPreferencesSync(context, { name: SECURE_PREF_NAME });
      pref.putSync(KEY_WIDGET_READ_BLOCK, 'logged_out');
      for (const key of [KEY_ACTIVE_WIDGET_SCOPE, KEY_ACTIVE_WIDGET_GENERATION, KEY_MAIN_SNAPSHOT,
        KEY_NOW_PLAYING, KEY_PLUGIN_SNAPSHOTS, KEY_PLUGIN_RUNTIME_MAP]) {
        try { pref.deleteSync(key); } catch { /* 独立撤销标记仍拒绝读取；继续删除其他键。 */ }
      }
      // 新会话提交必须等待全部旧清理落盘，不能让较晚完成的旧 flush 覆盖新快照。
      const flush = pref.flush().catch((): void => {});
      this.cleanupFlush = Promise.all([this.cleanupFlush, flush]).then((): void => {});
    } catch { /* 独立耐久撤销标记仍拒绝私有读取，下次启动继续尽力清理。 */ }
    await this.cleanupFlush;
    await this.refreshAllActiveForms(context);
    await background;
    if (revokeFailed) { throw new Error(moviePilotCoreText('卡片隐私状态未能持久化，请重试退出或清除应用数据')); }
  }

  /** 在主应用已登录态下执行节流静默全量同步并刷新全部桌面卡片。 */
  async syncAll(context: common.Context, force: boolean = false): Promise<void> {
    // 认证恢复仅由根页面负责；后台同步不能在注销清理期间读回旧持久令牌。
    const repo = MoviePilotRepository.shared();
    const generation = repo.nativePasskeySession();
    if (repo.token.length === 0 || repo.baseUrl.length === 0 || generation < 0) {
      await this.clearWidgetPrivateSnapshots(context);
      return;
    }
    if (this.syncing) { this.resyncRequested = true; return; }
    const nowMs = Date.now();
    if (!force && nowMs - this.lastSyncEpochMs < 20000) {
      await this.refreshAllActiveForms(context);
      return;
    }
    this.syncing = true;
    let sessionGenerationForSync: number = -1;
    let expectedScopeForSync: string = '';
    try {
      sessionGenerationForSync = generation;
      const sessionToken = repo.token;
      const sessionServer = repo.baseUrl;
      const sessionUser = repo.userName;

      const pref = await preferences.getPreferences(context, SECURE_PREF_NAME);
      const scope = await nativeWidgetScopeForIdentity(repo.baseUrl, repo.userName);
      expectedScopeForSync = scope;
      if (!this.isCurrentWidgetSession(repo, sessionGenerationForSync, sessionToken, sessionServer, sessionUser)) {
        return;
      }
      const mainSnapshot = await this.syncMainSnapshot(repo, scope, sessionGenerationForSync, sessionToken, sessionServer, sessionUser);
      await this.cleanupFlush;
      if (!this.isCurrentWidgetSession(repo, sessionGenerationForSync, sessionToken, sessionServer, sessionUser)) {
        return;
      }
      // 同步批次内没有 await，注销和换账号不能在身份检查与写入之间插入。
      pref.putSync(KEY_ACTIVE_WIDGET_SCOPE, scope);
      pref.putSync(KEY_ACTIVE_WIDGET_GENERATION, sessionGenerationForSync);
      pref.putSync(KEY_MAIN_SNAPSHOT, JSON.stringify(mainSnapshot));
      // 清掉旧版本遗留的插件小组件快照，插件卡片已下线。
      try { pref.deleteSync(KEY_PLUGIN_SNAPSHOTS); } catch { /* ignore */ }
      try { pref.deleteSync(KEY_PLUGIN_RUNTIME_MAP); } catch { /* ignore */ }
      pref.deleteSync(KEY_WIDGET_READ_BLOCK);
      await pref.flush();
      if (!this.isCurrentWidgetSession(repo, sessionGenerationForSync, sessionToken, sessionServer, sessionUser)) { return; }
      NativeWidgetReadGuard.activate(context, scope, sessionGenerationForSync, Number(mainSnapshot['expiresAt']));
      this.lastSyncEpochMs = Date.now();
      await this.refreshAllActiveForms(context);
    } catch {
      // 保留最后有效快照但标记 stale，卡片读取层会显示明确的过期/失败状态。
      const currentRepo = MoviePilotRepository.shared();
      if (expectedScopeForSync.length > 0 && sessionGenerationForSync >= 0 &&
        currentRepo.nativePasskeySession() === sessionGenerationForSync) {
        await this.markSnapshotsStale(context, expectedScopeForSync, sessionGenerationForSync);
        await this.refreshAllActiveForms(context);
      }
    } finally {
      this.syncing = false;
      if (this.resyncRequested) {
        this.resyncRequested = false;
        this.syncAll(context, true).catch(() => {});
      }
    }
  }

  /** 只允许初始捕获的地址、账号、令牌与认证代次继续提交快照。 */
  private isCurrentWidgetSession(
    repo: MoviePilotRepository,
    generation: number,
    token: string,
    server: string,
    user: string
  ): boolean {
    return token.length > 0 && repo.nativePasskeySession() === generation &&
      repo.token === token && repo.baseUrl === server && repo.userName === user;
  }

  /** 网络刷新失败时保留旧数据并写入 stale 状态，禁止把失败伪装成新鲜快照。 */
  private async markSnapshotsStale(context: common.Context, expectedScope: string, expectedGeneration: number): Promise<void> {
    try {
      const pref = await preferences.getPreferences(context, SECURE_PREF_NAME);
      if (String(pref.getSync(KEY_ACTIVE_WIDGET_SCOPE, '') ?? '') !== expectedScope ||
        Number(pref.getSync(KEY_ACTIVE_WIDGET_GENERATION, -1)) !== expectedGeneration ||
        !NativeWidgetReadGuard.allows(context, expectedScope, expectedGeneration)) { return; }
      for (const key of [KEY_MAIN_SNAPSHOT, KEY_NOW_PLAYING]) {
        const raw = String(pref.getSync(key, '') ?? '');
        const obj = asRec(parseJson(raw));
        if (obj && strVal(obj, 'scope', '') === expectedScope) {
          obj['state'] = 'stale';
          pref.putSync(key, JSON.stringify(obj));
        }
      }
      await pref.flush();
    } catch {
      // 保留旧数据，卡片读取层仍会按作用域和期限拒绝无效内容。
    }
  }

  /** 乐观翻转正在播放卡片状态并立即刷新桌面卡片。 */
  async applyNowPlayingCommand(context: common.Context, audioCmd: string, pluginId: string = ''): Promise<void> {
    try {
      const pref = await preferences.getPreferences(context, SECURE_PREF_NAME);
      const scope = String(await pref.get(KEY_ACTIVE_WIDGET_SCOPE, '') ?? '');
      const generation = Number(await pref.get(KEY_ACTIVE_WIDGET_GENERATION, -1));
      if (!NativeWidgetReadGuard.allows(context, scope, generation)) { return; }
      const raw = String(await pref.get(KEY_NOW_PLAYING, '') ?? '');
      if (raw.length > 2) {
        const obj = this.readWidgetSnapshot(raw, scope, generation).snapshot;
        if (obj && boolVal(obj, 'active', false)) {
          const curPid = strVal(obj, 'pluginId', strVal(obj, 'plugin_id', ''));
          if (pluginId.length === 0 || curPid.length === 0 || curPid === pluginId) {
            if (audioCmd === 'togglePlayPause') {
              obj['isPlaying'] = !boolVal(obj, 'isPlaying', boolVal(obj, 'is_playing', false));
            } else if (audioCmd === 'toggleLike' && boolVal(obj, 'hasLike', boolVal(obj, 'has_like', false))) {
              obj['liked'] = !boolVal(obj, 'liked', false);
            }
            obj['updatedAt'] = Date.now();
            if (!NativeWidgetReadGuard.allows(context, scope, generation)) { return; }
            pref.putSync(KEY_NOW_PLAYING, JSON.stringify(obj));
            await pref.flush();
          }
        }
      }
      await this.refreshAllActiveForms(context);
    } catch {
      // ignore optimistic sync failure
    }
  }

  /** 遍历 `'mp_active_form_bindings_v1'` 中记录的全部桌面卡片并触发 `formProvider.updateForm`。 */
  async refreshAllActiveForms(context: common.Context): Promise<void> {
    try {
      const pref = await preferences.getPreferences(context, SECURE_PREF_NAME);
      // 获取句柄后在同一同步批次读取，避免注销插入到字段读取和授权检查之间。
      const rawBindings = String(pref.getSync(KEY_ACTIVE_BINDINGS, '') ?? '');
      if (rawBindings.length < 2) { return; }
      const mapObj = asRec(parseJson(rawBindings));
      if (!mapObj) { return; }
      const mainRaw = String(pref.getSync(KEY_MAIN_SNAPSHOT, '') ?? '');
      const npRaw = String(pref.getSync(KEY_NOW_PLAYING, '') ?? '');
      const activeScope = String(pref.getSync(KEY_ACTIVE_WIDGET_SCOPE, '') ?? '');
      const activeGeneration = Number(pref.getSync(KEY_ACTIVE_WIDGET_GENERATION, -1));
      const readStatus = this.widgetReadStatus(context, pref, activeScope, activeGeneration);

      const formIds = Object.keys(mapObj);
      for (let i = 0; i < formIds.length; i++) {
        const fid = formIds[i];
        const rec = asRec(mapObj[fid]);
        if (!rec) { continue; }
        const binding: ActiveFormBinding = {
          formId: fid,
          formName: strVal(rec, 'formName', 'MoviePilotWidget'),
          dimension: strVal(rec, 'dimension', '2*4'),
          content: strVal(rec, 'content', 'overview'),
          showMediaNames: boolVal(rec, 'showMediaNames', true)
        };
        let payload = this.buildPayloadForBinding(binding, mainRaw, npRaw,
          activeScope, activeGeneration, readStatus);
        // 推送前复核撤销与期限，跳过已有更新版本的过期投影。
        if (readStatus !== 'logged_out') {
          const latestStatus = this.widgetReadStatus(context, pref, activeScope, activeGeneration);
          if (readStatus === 'expired' && latestStatus === 'allowed') { continue; }
          if (latestStatus !== readStatus) {
            payload = this.buildPayloadForBinding(binding, '', '', '', -1, latestStatus);
          }
        }
        formProvider.updateForm(fid, formBindingData.createFormBindingData(payload)).catch(() => {});
      }
    } catch {
      // ignore form refresh failure
    }
  }

  /** 同步复核卡片读取作用域与耐久撤销状态，调用方不得在检查与推送之间等待异步操作。 */
  private widgetReadStatus(
    context: common.Context,
    pref: preferences.Preferences,
    scope: string,
    generation: number
  ): NativeWidgetReadStatus {
    if (scope.length === 0 || String(pref.getSync(KEY_ACTIVE_WIDGET_SCOPE, '') ?? '') !== scope ||
      Number(pref.getSync(KEY_ACTIVE_WIDGET_GENERATION, -1)) !== generation ||
      String(pref.getSync(KEY_WIDGET_READ_BLOCK, '') ?? '') === 'logged_out') {
      return 'logged_out';
    }
    return NativeWidgetReadGuard.status(context, scope, generation);
  }

  /** 验证卡片快照的账号作用域和有效期，区分登出、过期与刷新失败状态。 */
  private readWidgetSnapshot(raw: string, activeScope: string, activeGeneration: number,
    readStatus: NativeWidgetReadStatus = 'allowed'): WidgetSnapshotReadResult {
    if (readStatus !== 'allowed') { return { snapshot: null, state: readStatus }; }
    const envelope = asRec(parseJson(raw));
    if (activeScope.length === 0) { return { snapshot: null, state: 'logged_out' }; }
    if (!envelope || strVal(envelope, 'scope', '') !== activeScope || numVal(envelope, 'generation', -1) !== activeGeneration) {
      return { snapshot: null, state: 'unavailable' };
    }
    if (numVal(envelope, 'expiresAt', 0) <= Date.now()) { return { snapshot: null, state: 'expired' }; }
    const state = strVal(envelope, 'state', 'ready');
    if (state !== 'ready' && state !== 'stale') { return { snapshot: null, state: 'expired' }; }
    return { snapshot: envelope, state: state };
  }

  /** 完整采集主体四类卡片数据，全部关键接口成功后才交给同步入口统一提交。 */
  private async syncMainSnapshot(
    repo: MoviePilotRepository,
    scope: string,
    generation: number,
    token: string,
    server: string,
    user: string
  ): Promise<Record<string, Object>> {
    const pair = await Promise.all([
      repo.fetchDashboardStats(undefined, true),
      repo.get(['dashboard', 'cpu']),
      repo.fetchDownloads(true),
      repo.fetchTransferHistory(1, 20, undefined, true),
      repo.fetchSubscriptions(true)
    ]);

    const stats = pair[0];
    if (pair[1].status < 200 || pair[1].status >= 300) { throw new Error(moviePilotCoreText('CPU 统计读取失败（HTTP %@）', pair[1].status)); }
    const cpuRoot = parseJson(pair[1].body);
    const cpuRec = asRec(cpuRoot);
    const cpuValue = typeof cpuRoot === 'number' ? cpuRoot : Number(cpuRec?.['data']);
    if (!Number.isFinite(cpuValue)) {
      throw new Error(moviePilotCoreText('CPU 统计响应格式无效'));
    }
    const cpuPercent = cpuValue;
    const downloads = pair[2];
    const history = pair[3];
    const subscriptions = pair[4];

    const nowTime = currentHhMm();
    const serverName = repo.baseUrl.replace(/^https?:\/\//, '').split('/')[0] || 'MoviePilot';
    const freeBytes = Math.max(0, stats.storageTotalBytes - stats.storageUsedBytes);

    const overview: Record<string, Object> = {};
    overview['title'] = '系统概览';
    overview['updatedAt'] = nowTime;
    const overviewMetrics: Record<string, Object>[] = [
      makeMainMetric('cpu', moviePilotCoreText('CPU 占用'), `${cpuPercent.toFixed(1)}%`, cpuPercent >= 85 ? 'warning' : 'accent'),
      makeMainMetric('memory', moviePilotCoreText('内存占用'), `${stats.memoryPercent.toFixed(1)}%`, stats.memoryPercent >= 85 ? 'warning' : 'default'),
      makeMainMetric('dl', moviePilotCoreText('下载速度'), formatSpeed(stats.downloadSpeed), 'success'),
      makeMainMetric('ul', moviePilotCoreText('上传速度'), formatSpeed(stats.uploadSpeed), 'default'),
      makeMainMetric('used', moviePilotCoreText('已用存储'), formatByteSize(stats.storageUsedBytes), 'default'),
      makeMainMetric('free', moviePilotCoreText('剩余空间'), stats.storageTotalBytes > 0 ? formatByteSize(freeBytes) : '—', 'default')
    ];
    const emptyItems: Record<string, Object>[] = [];
    overview['metrics'] = overviewMetrics;
    overview['items'] = emptyItems;

    const dlItems: Record<string, Object>[] = [];
    for (let i = 0; i < Math.min(6, downloads.length); i++) {
      const t = downloads[i];
      const normProg = Math.max(0, Math.min(1, t.progress > 1 ? t.progress / 100 : t.progress));
      const subParts: string[] = [];
      if (t.dlspeed.length > 0) { subParts.push(t.dlspeed); }
      if (t.leftTime.length > 0) { subParts.push(moviePilotCoreText('剩余 %@', t.leftTime)); }
      dlItems.push({
        'id': t.hash || `dl-${i}`,
        'title': t.name || t.title,
        'subtitle': subParts.join(' · '),
        'progress': normProg
      });
    }
    const downloadsSec: Record<string, Object> = {};
    downloadsSec['title'] = '下载状态';
    downloadsSec['updatedAt'] = nowTime;
    const dlMetrics: Record<string, Object>[] = [
      makeMainMetric('dlSpeed', moviePilotCoreText('下载速度'), formatSpeed(stats.downloadSpeed), 'success'),
      makeMainMetric('ulSpeed', moviePilotCoreText('上传速度'), formatSpeed(stats.uploadSpeed), 'default'),
      makeMainMetric('freeSpace', moviePilotCoreText('剩余空间'), stats.storageTotalBytes > 0 ? formatByteSize(freeBytes) : '—', 'default'),
      makeMainMetric('count', moviePilotCoreText('活跃任务'), `${downloads.length}`, 'accent')
    ];
    downloadsSec['metrics'] = dlMetrics;
    downloadsSec['items'] = dlItems;

    const okHistory = history.filter((h: MpTransferHistoryItem) => h.status);
    const importItems: Record<string, Object>[] = [];
    for (let i = 0; i < Math.min(6, okHistory.length); i++) {
      const h = okHistory[i];
      const parts: string[] = [];
      if (h.year.length > 0) { parts.push(h.year); }
      if (h.type.length > 0) { parts.push(h.type); }
      const se = `${h.seasons} ${h.episodes}`.trim();
      if (se.length > 0) { parts.push(se); }
      if (h.date.length > 0) { parts.push(h.date); }
      importItems.push({
        'id': `imp-${h.id}-${i}`,
        'title': h.title,
        'subtitle': parts.join(' · ')
      });
    }
    const totalMedia = stats.movieCount + stats.tvCount + (stats.musicCount ?? 0);
    const importsSec: Record<string, Object> = {};
    importsSec['title'] = moviePilotCoreText('近期入库');
    importsSec['updatedAt'] = nowTime;
    const importMetrics: Record<string, Object>[] = [
      makeMainMetric('count', moviePilotCoreText('总入库'), `${totalMedia}`, 'accent'),
      makeMainMetric('movie', moviePilotCoreText('电影'), `${stats.movieCount}`, 'default'),
      makeMainMetric('tv', moviePilotCoreText('电视剧'), `${stats.tvCount}`, 'default'),
      makeMainMetric('music', moviePilotCoreText('音乐'), `${stats.musicCount ?? 0}`, 'default')
    ];
    importsSec['metrics'] = importMetrics;
    importsSec['items'] = importItems;

    let movieSubs = 0;
    let tvSubs = 0;
    for (let i = 0; i < subscriptions.length; i++) {
      const s = subscriptions[i];
      const lower = s.type.toLowerCase();
      if (lower.includes('电视') || lower === 'tv' || lower === 'series') {
        tvSubs++;
      } else {
        movieSubs++;
      }
    }
    const subItems: Record<string, Object>[] = [];
    for (let i = 0; i < Math.min(6, subscriptions.length); i++) {
      const s = subscriptions[i];
      const done = Math.max(0, s.totalEpisode - s.lackEpisode);
      const row: Record<string, Object> = {};
      row['id'] = `sub-${s.id}-${i}`;
      row['title'] = s.name;
      row['subtitle'] = s.totalEpisode > 0 ? moviePilotCoreText('%@ · %@/%@ 集', s.type || '剧集', done, s.totalEpisode) : (s.type || '电影');
      if (s.totalEpisode > 0) {
        row['progress'] = Math.max(0, Math.min(1, done / s.totalEpisode));
      }
      subItems.push(row);
    }
    const subscriptionsSec: Record<string, Object> = {};
    subscriptionsSec['title'] = '订阅';
    subscriptionsSec['updatedAt'] = nowTime;
    const subMetrics: Record<string, Object>[] = [
      makeMainMetric('count', moviePilotCoreText('总订阅'), `${subscriptions.length}`, 'accent'),
      makeMainMetric('movie', moviePilotCoreText('电影'), `${movieSubs}`, 'default'),
      makeMainMetric('tv', moviePilotCoreText('电视剧'), `${tvSubs}`, 'default')
    ];
    subscriptionsSec['metrics'] = subMetrics;
    subscriptionsSec['items'] = subItems;

    const fullSnap: Record<string, Object> = {};
    fullSnap['server'] = serverName;
    fullSnap['movies'] = stats.movieCount;
    fullSnap['tvs'] = stats.tvCount;
    fullSnap['music'] = stats.musicCount ?? 0;
    fullSnap['speed'] = formatSpeed(stats.downloadSpeed);
    fullSnap['updatedAt'] = nowTime;
    fullSnap['scope'] = scope;
    fullSnap['state'] = 'ready';
    const sessionEnvelope = nativeWidgetSessionEnvelope(scope, generation, Date.now(), token);
    fullSnap['generation'] = sessionEnvelope.generation;
    fullSnap['generatedAt'] = sessionEnvelope.generatedAt;
    fullSnap['expiresAt'] = sessionEnvelope.expiresAt;
    fullSnap['overview'] = overview;
    fullSnap['downloads'] = downloadsSec;
    fullSnap['imports'] = importsSec;
    fullSnap['subscriptions'] = subscriptionsSec;

    if (!this.isCurrentWidgetSession(repo, generation, token, server, user)) { throw new Error(moviePilotCoreText('小组件会话已切换')); }
    return fullSnap;
  }

  /** 按绑定布局投影经过作用域、认证代次和期限校验的主体与正在播放卡片数据。 */
  private buildPayloadForBinding(
    binding: ActiveFormBinding,
    mainRaw: string,
    npRaw: string,
    activeScope: string,
    activeGeneration: number,
    readStatus: NativeWidgetReadStatus
  ): Record<string, Object> {
    if (binding.formName === 'MoviePilotNowPlayingWidget') {
      const out: Record<string, Object> = {
        'formId': binding.formId,
        'dimension': binding.dimension,
        'active': false,
        'pluginId': '',
        'pluginName': '',
        'title': '',
        'artist': '',
        'album': '',
        'lyrics': '',
        'artworkUrl': '',
        'isPlaying': false,
        'liked': false,
        'hasLike': false,
        'canNext': true,
        'canPrevious': true,
        'durationMs': 0,
        'positionMs': 0
      };
      const read = this.readWidgetSnapshot(npRaw, activeScope, activeGeneration, readStatus);
      out['snapshotState'] = read.state;
      out['statusText'] = this.widgetStatusText(read.state);
      const snap = read.snapshot;
      if (snap) {
        out['active'] = boolVal(snap, 'active', false);
        out['pluginId'] = strVal(snap, 'pluginId', strVal(snap, 'plugin_id', ''));
        out['pluginName'] = strVal(snap, 'pluginName', strVal(snap, 'plugin_name', ''));
        out['title'] = strVal(snap, 'title', '');
        out['artist'] = strVal(snap, 'artist', '');
        out['album'] = strVal(snap, 'album', '');
        out['lyrics'] = strVal(snap, 'lyrics', '');
        out['artworkUrl'] = strVal(snap, 'artworkUrl', strVal(snap, 'artwork_path', ''));
        out['isPlaying'] = boolVal(snap, 'isPlaying', boolVal(snap, 'is_playing', false));
        out['liked'] = boolVal(snap, 'liked', false);
        out['hasLike'] = boolVal(snap, 'hasLike', boolVal(snap, 'has_like', false));
        out['canNext'] = boolVal(snap, 'canNext', boolVal(snap, 'can_next', true));
        out['canPrevious'] = boolVal(snap, 'canPrevious', boolVal(snap, 'can_prev', true));
        out['durationMs'] = Math.max(0, Math.trunc(numVal(snap, 'durationMs', numVal(snap, 'duration_ms', 0))));
        out['positionMs'] = Math.max(0, Math.trunc(numVal(snap, 'positionMs', numVal(snap, 'position_ms', 0))));
      }
      return out;
    }

    // 主体卡片
    const content = ['overview', 'downloads', 'imports', 'subscriptions'].includes(binding.content)
      ? binding.content
      : 'overview';
    const deepLink = content === 'downloads'
      ? 'moviepilot://downloading'
      : (content === 'imports' ? 'moviepilot://history' : (content === 'subscriptions' ? 'moviepilot://subscribe' : 'moviepilot://dashboard'));
    const title = content === 'downloads'
      ? moviePilotCoreText('下载状态')
      : (content === 'imports' ? moviePilotCoreText('近期入库') : (content === 'subscriptions' ? '订阅' : moviePilotCoreText('系统概览')));

    const out: Record<string, Object> = {
      'formId': binding.formId,
      'dimension': binding.dimension,
      'content': content,
      'title': title,
      'deepLink': deepLink,
      'showMediaNames': binding.showMediaNames,
      'server': 'MoviePilot',
      'movies': 0,
      'tvs': 0,
      'speed': '0 B/s',
      'updatedAt': '',
      'metricsJson': '[]',
      'itemsJson': '[]'
    };
    const read = this.readWidgetSnapshot(mainRaw, activeScope, activeGeneration, readStatus);
    out['snapshotState'] = read.state;
    out['statusText'] = this.widgetStatusText(read.state);
    const snap = read.snapshot;
    if (snap) {
      out['server'] = strVal(snap, 'server', 'MoviePilot');
      out['movies'] = Math.trunc(numVal(snap, 'movies', 0));
      out['tvs'] = Math.trunc(numVal(snap, 'tvs', 0));
      out['speed'] = strVal(snap, 'speed', '0 B/s');
      const sampledAt = nativeWidgetSampleTime(numVal(snap, 'generatedAt', 0));
      out['updatedAt'] = sampledAt || strVal(snap, 'updatedAt', '');
      const sec = asRec(snap[content]);
      if (sec) {
        out['title'] = strVal(sec, 'title', title);
        if (!sampledAt) { out['updatedAt'] = strVal(sec, 'updatedAt', strVal(snap, 'updatedAt', '')); }
        out['metricsJson'] = Array.isArray(sec['metrics']) ? JSON.stringify(sec['metrics']) : '[]';
        const rawItems = Array.isArray(sec['items']) ? (sec['items'] as Object[]) : [];
        const items: Record<string, Object>[] = [];
        for (let i = 0; i < rawItems.length; i++) {
          const r = asRec(rawItems[i]);
          if (!r) { continue; }
          const row: Record<string, Object> = {
            'id': strVal(r, 'id', `item-${i}`),
            'title': binding.showMediaNames ? strVal(r, 'title', moviePilotCoreText('项目 %@', i + 1)) : moviePilotCoreText('项目 %@', i + 1),
            'subtitle': binding.showMediaNames ? strVal(r, 'subtitle', '') : ''
          };
          if (r['progress'] !== undefined && r['progress'] !== null) {
            row['progress'] = numVal(r, 'progress', 0);
          }
          items.push(row);
        }
        out['itemsJson'] = JSON.stringify(items);
      }
    }
    return out;
  }

  /** 把卡片私有数据状态转换为清晰且一致的用户提示。 */
  private widgetStatusText(state: string): string {
    if (state === 'stale') { return moviePilotCoreText('刷新失败，显示上次有效数据'); }
    if (state === 'expired') { return moviePilotCoreText('数据已过期，请打开应用刷新'); }
    if (state === 'logged_out') { return moviePilotCoreText('登录后显示私有数据'); }
    if (state === 'unavailable') { return moviePilotCoreText('暂时无法读取当前账号的小组件数据，请打开应用刷新'); }
    return '';
  }
}
