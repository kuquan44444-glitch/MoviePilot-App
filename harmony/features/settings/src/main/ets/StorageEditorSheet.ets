import { common, Want } from '@kit.AbilityKit';
import { pasteboard } from '@kit.BasicServicesKit';
import {
  MoviePilotRepository,
  MpAdminStorageConfig,
  MpStorageCatalogOption,
  adminStorageReference,
  isStorageConfigured,
  moviePilotCoreText
} from '@moviepilot/core_rust_bridge';
import {
  CinematicPanel,
  HarmonyAppearanceStore,
  HarmonyEntityLogo,
  HarmonyFormDivider,
  HarmonyFormInputRow,
  HarmonyFormSectionHeader,
  HarmonyFormToggleRow,
  HarmonySheetHeader,
  HarmonyThemeColors,
  NativeAdaptiveBadge,
  NativeAdaptivePill,
  mpPrimaryText,
  mpSecondaryText,
  harmonyText
} from '@moviepilot/design_system';
import {
  availableStorageCatalogForAdd,
  buildAlistConfigPayload,
  buildRcloneConfigPayload,
  buildSmbConfigPayload,
  buildStorageInstancesPayload,
  defaultRcloneFilepath,
  detectAlistLoginMode,
  generateNextCustomStorageType,
  generateStorageInstanceId,
  generateUniqueStorageName,
  readConfigString,
  readConfigStringList,
  storageTypeDisplayName,
  validateSmbShares
} from './StorageManagementHelper';

/**
 * 存储实例新增、重命名与分类型配置/授权半模态弹窗：
 * - `mode === 'add'`：从目录新增内置存储或创建自定义类型存储；
 * - `mode === 'config'`：按存储类型展示本地说明、阿里云盘扫码、115 OAuth、RClone INI、OpenList/AList、SMB 或自定义编辑；
 * - `mode === 'rename'`：仅修改实例显示名称，不覆盖连接凭据。
 */
@Component
export struct StorageEditorSheet {
  @StorageLink(HarmonyAppearanceStore.KEY_LOCALE) locale: string = 'zh-CN';

  @StorageLink(HarmonyAppearanceStore.KEY_IS_DARK) isDark: boolean = true;
  @StorageLink(HarmonyAppearanceStore.KEY_ACCENT_HEX) accentHex: string = '#317AF7';
  @Prop initialMode: string = 'add';
  @Prop initialStorage: MpAdminStorageConfig | null = null;
  @Prop existingStorages: MpAdminStorageConfig[] = [];
  @Prop catalog: MpStorageCatalogOption[] = [];
  onClose: () => void = () => {};
  onChanged: (message: string) => void = () => {};

  @State private mode: string = 'add';
  @State private activeStorage: MpAdminStorageConfig | null = null;
  @State private storagesCopy: MpAdminStorageConfig[] = [];
  @State private busy: boolean = false;
  @State private feedback: string = '';
  @State private feedbackErr: boolean = false;

  // 新增自定义存储表单
  @State private showCustomCreate: boolean = false;
  @State private customType: string = '';
  @State private customName: string = '';

  // 重命名 / 自定义存储名称草稿
  @State private renameDraft: string = '';

  // 阿里云盘扫码状态
  @State private alipanQrUrl: string = '';
  @State private alipanQrContent: string = '';
  @State private alipanTip: string = '请使用阿里云盘 App 扫码授权';
  @State private alipanError: boolean = false;

  // 115 OAuth 授权状态
  @State private u115AuthUrl: string = '';
  @State private u115Tip: string = '请点击下方按钮打开 115 授权页面完成登录';
  @State private u115Error: boolean = false;
  @State private u115Polling: boolean = false;

  // RClone 配置草稿
  @State private rcloneFilepath: string = '';
  @State private rcloneContent: string = '';

  // OpenList / AList 配置草稿
  @State private alistUrl: string = '';
  @State private alistLoginMode: string = 'username';
  @State private alistUsername: string = '';
  @State private alistPassword: string = '';
  @State private alistToken: string = '';

  // SMB 配置草稿
  @State private smbHost: string = '';
  @State private smbPort: string = '';
  @State private smbMultiShare: boolean = false;
  @State private smbShare: string = '';
  @State private smbSharesText: string = '';
  @State private smbUsername: string = '';
  @State private smbPassword: string = '';
  @State private smbDomain: string = '';

  private pollTimer: number = -1;
  private sessionGen: number = 0;
  private disposed: boolean = false;

  aboutToAppear(): void {
    this.disposed = false;
    this.storagesCopy = this.existingStorages.slice();
    this.mode = this.initialMode;
    this.activeStorage = this.initialStorage;
    if (this.mode === 'add') {
      this.customType = generateNextCustomStorageType(this.storagesCopy);
      this.customName = '';
      this.showCustomCreate = false;
    } else if (this.activeStorage !== null) {
      this.prepareStorageDraft(this.activeStorage);
    }
  }

  aboutToDisappear(): void {
    this.disposed = true;
    this.stopPolling();
  }

  private stopPolling(): void {
    this.sessionGen += 1;
    if (this.pollTimer >= 0) {
      clearTimeout(this.pollTimer);
      this.pollTimer = -1;
    }
    this.u115Polling = false;
  }

  /** 根据目标存储类型初始化对应草稿并按需启动扫码/OAuth 会话。 */
  private prepareStorageDraft(item: MpAdminStorageConfig): void {
    this.stopPolling();
    this.feedback = '';
    this.feedbackErr = false;
    this.renameDraft = item.name;
    const ref = adminStorageReference(item);
    const cfg = item.config;

    if (item.type === 'alipan') {
      this.alipanQrUrl = '';
      this.alipanQrContent = '';
      this.alipanTip = moviePilotCoreText('正在获取阿里云盘授权二维码…');
      this.alipanError = false;
      this.startAlipanQrFlow(ref);
    } else if (item.type === 'u115') {
      this.u115AuthUrl = '';
      this.u115Tip = moviePilotCoreText('正在获取 115 授权链接…');
      this.u115Error = false;
      this.fetchU115AuthUrl(ref);
    } else if (item.type === 'rclone') {
      this.rcloneFilepath = readConfigString(cfg, 'filepath', defaultRcloneFilepath(ref));
      this.rcloneContent = readConfigString(cfg, 'content', '[MP]\ntype = \n');
    } else if (item.type === 'alist' || item.type === 'alistgo') {
      this.alistUrl = readConfigString(cfg, 'url');
      this.alistLoginMode = detectAlistLoginMode(cfg);
      this.alistUsername = readConfigString(cfg, 'username');
      this.alistPassword = readConfigString(cfg, 'password');
      this.alistToken = readConfigString(cfg, 'token');
    } else if (item.type === 'smb') {
      this.smbHost = readConfigString(cfg, 'host');
      this.smbPort = readConfigString(cfg, 'port');
      const sharesList = readConfigStringList(cfg, 'shares');
      this.smbMultiShare = sharesList !== null;
      const singleShare = readConfigString(cfg, 'share', sharesList && sharesList.length > 0 ? sharesList[0] : '');
      this.smbShare = singleShare;
      this.smbSharesText = sharesList !== null ? sharesList.join('\n') : singleShare;
      this.smbUsername = readConfigString(cfg, 'username');
      this.smbPassword = readConfigString(cfg, 'password');
      this.smbDomain = readConfigString(cfg, 'domain');
    }
  }

  /** 从目录新增内置存储实例并立即保存，非本地存储自动进入配置/授权页。 */
  private async addCatalogStorage(opt: MpStorageCatalogOption): Promise<void> {
    if (this.busy) { return; }
    this.busy = true;
    this.feedback = '';
    this.feedbackErr = false;
    try {
      const id = generateStorageInstanceId(opt.type, this.storagesCopy);
      const baseName = opt.nameI18n || opt.name || storageTypeDisplayName(opt.type);
      const uniqueName = generateUniqueStorageName(baseName, this.storagesCopy);
      const created: MpAdminStorageConfig = {
        id: id,
        type: opt.type,
        name: uniqueName,
        config: {},
        rawConfigJson: '{}'
      };
      const nextList = this.storagesCopy.slice();
      nextList.push(created);
      await MoviePilotRepository.shared().saveStorageInstances(buildStorageInstancesPayload(nextList));
      const reloaded = await MoviePilotRepository.shared().fetchAdminStorages();
      if (this.disposed) { return; }
      this.storagesCopy = reloaded;
      const matched = reloaded.find((s: MpAdminStorageConfig) => adminStorageReference(s) === id) ?? created;
      if (opt.type === 'local') {
        this.onChanged(harmonyText(this.locale, this.getUIContext(), '已新增存储「%@」', uniqueName));
        this.onClose();
      } else {
        this.activeStorage = matched;
        this.mode = 'config';
        this.prepareStorageDraft(matched);
        this.onChanged(`已新增存储「${uniqueName}」，请继续完成配置`);
      }
    } catch (error) {
      this.feedbackErr = true;
      this.feedback = (error as Error).message || harmonyText(this.locale, this.getUIContext(), '新增存储失败');
    } finally {
      this.busy = false;
    }
  }

  /** 创建自定义类型存储实例（仅新建时可编辑类型）。 */
  private async addCustomStorage(): Promise<void> {
    if (this.busy) { return; }
    const cleanType = this.customType.trim();
    const cleanName = this.customName.trim();
    if (cleanType.length === 0 || cleanName.length === 0) {
      this.feedbackErr = true;
      this.feedback = harmonyText(this.locale, this.getUIContext(), '请填写存储类型与显示名称');
      return;
    }
    this.busy = true;
    this.feedback = '';
    this.feedbackErr = false;
    try {
      const id = generateStorageInstanceId(cleanType, this.storagesCopy);
      const created: MpAdminStorageConfig = {
        id: id,
        type: cleanType,
        name: cleanName,
        config: {},
        rawConfigJson: '{}'
      };
      const nextList = this.storagesCopy.slice();
      nextList.push(created);
      await MoviePilotRepository.shared().saveStorageInstances(buildStorageInstancesPayload(nextList));
      if (this.disposed) { return; }
      this.onChanged(harmonyText(this.locale, this.getUIContext(), '已新增自定义存储「%@」', cleanName));
      this.onClose();
    } catch (error) {
      this.feedbackErr = true;
      this.feedback = (error as Error).message || harmonyText(this.locale, this.getUIContext(), '新增自定义存储失败');
    } finally {
      this.busy = false;
    }
  }

  /** 保存存储实例重命名（调用 `/api/v1/storage/instances`，不触碰连接凭据）。 */
  private async saveRename(): Promise<void> {
    if (this.busy || !this.activeStorage) { return; }
    const nextName = this.renameDraft.trim();
    if (nextName.length === 0) {
      this.feedbackErr = true;
      this.feedback = harmonyText(this.locale, this.getUIContext(), '存储名称不能为空');
      return;
    }
    this.busy = true;
    this.feedback = '';
    this.feedbackErr = false;
    try {
      const targetRef = adminStorageReference(this.activeStorage);
      const nextList: MpAdminStorageConfig[] = [];
      for (let i = 0; i < this.storagesCopy.length; i++) {
        const cur = this.storagesCopy[i];
        if (adminStorageReference(cur) === targetRef) {
          nextList.push({
            id: cur.id,
            type: cur.type,
            name: nextName,
            config: cur.config,
            rawConfigJson: cur.rawConfigJson
          });
        } else {
          nextList.push(cur);
        }
      }
      await MoviePilotRepository.shared().saveStorageInstances(buildStorageInstancesPayload(nextList));
      if (this.disposed) { return; }
      this.onChanged(harmonyText(this.locale, this.getUIContext(), '已更新存储名称为「%@」', nextName));
      this.onClose();
    } catch (error) {
      this.feedbackErr = true;
      this.feedback = (error as Error).message || harmonyText(this.locale, this.getUIContext(), '保存名称失败');
    } finally {
      this.busy = false;
    }
  }

  /** 启动阿里云盘二维码生成与 3 秒状态轮询。 */
  private async startAlipanQrFlow(storageRef: string): Promise<void> {
    this.stopPolling();
    const gen = this.sessionGen;
    this.alipanQrUrl = '';
    this.alipanQrContent = '';
    this.alipanError = false;
    this.alipanTip = moviePilotCoreText('正在生成阿里云盘授权二维码…');
    try {
      const res = await MoviePilotRepository.shared().manageStorage(storageRef, 'generate_qrcode', {});
      if (this.disposed || gen !== this.sessionGen) { return; }
      if (!res.success || !res.data) {
        this.alipanError = true;
        this.alipanTip = res.message || moviePilotCoreText('获取二维码失败');
        return;
      }
      const codeUrl = readConfigString(res.data, 'codeUrl');
      const codeContent = readConfigString(res.data, 'codeContent');
      this.alipanQrUrl = codeUrl;
      this.alipanQrContent = codeContent;
      this.alipanTip = moviePilotCoreText('请使用阿里云盘 App 扫描二维码完成授权');
      this.pollTimer = setTimeout(() => { this.pollAlipanLogin(gen, storageRef); }, 3000);
    } catch (error) {
      if (this.disposed || gen !== this.sessionGen) { return; }
      this.alipanError = true;
      this.alipanTip = (error as Error).message || moviePilotCoreText('获取二维码失败');
    }
  }

  /** 轮询阿里云盘扫码状态（`WaitLogin`/`ScanSuccess` 继续，`LoginSuccess` 完成）。 */
  private async pollAlipanLogin(gen: number, storageRef: string): Promise<void> {
    if (this.disposed || gen !== this.sessionGen) { return; }
    try {
      const res = await MoviePilotRepository.shared().manageStorage(storageRef, 'check_login', {});
      if (this.disposed || gen !== this.sessionGen) { return; }
      const status = res.data ? readConfigString(res.data, 'status') : '';
      const tip = res.data ? readConfigString(res.data, 'tip') : res.message;
      if (tip.length > 0) { this.alipanTip = tip; }
      if (status === 'LoginSuccess') {
        this.alipanError = false;
        this.stopPolling();
        this.onChanged(harmonyText(this.locale, this.getUIContext(), '阿里云盘授权成功'));
        this.onClose();
      } else if (status === 'WaitLogin' || status === 'ScanSuccess') {
        this.alipanError = false;
        this.pollTimer = setTimeout(() => { this.pollAlipanLogin(gen, storageRef); }, 3000);
      } else {
        this.alipanError = true;
        if (this.alipanTip.length === 0) { this.alipanTip = moviePilotCoreText('二维码已失效，请点击刷新二维码'); }
      }
    } catch (error) {
      if (this.disposed || gen !== this.sessionGen) { return; }
      this.alipanError = true;
      this.alipanTip = (error as Error).message || moviePilotCoreText('检查扫码状态失败');
    }
  }

  /** 获取 115 网盘 OAuth 授权地址。 */
  private async fetchU115AuthUrl(storageRef: string): Promise<void> {
    this.stopPolling();
    const gen = this.sessionGen;
    this.u115AuthUrl = '';
    this.u115Error = false;
    this.u115Tip = moviePilotCoreText('正在获取 115 OAuth 授权地址…');
    try {
      const res = await MoviePilotRepository.shared().manageStorage(storageRef, 'generate_auth_url', {});
      if (this.disposed || gen !== this.sessionGen) { return; }
      const url = res.data ? readConfigString(res.data, 'authUrl') : '';
      if (!res.success || url.length === 0) {
        this.u115Error = true;
        this.u115Tip = res.message || moviePilotCoreText('获取 115 授权链接失败');
        return;
      }
      this.u115AuthUrl = url;
      this.u115Tip = moviePilotCoreText('请点击下方按钮在系统浏览器中授权，完成后将自动同步状态');
    } catch (error) {
      if (this.disposed || gen !== this.sessionGen) { return; }
      this.u115Error = true;
      this.u115Tip = (error as Error).message || moviePilotCoreText('获取 115 授权链接失败');
    }
  }

  /** 通过系统浏览器打开 115 OAuth 授权页面并开启 2 秒状态轮询；失败时支持复制链接兜底。 */
  private openU115AuthInBrowser(): void {
    if (!this.activeStorage || this.u115AuthUrl.trim().length === 0) { return; }
    const storageRef = adminStorageReference(this.activeStorage);
    try {
      const ctx = this.getUIContext().getHostContext() as common.UIAbilityContext;
      const want: Want = {
        action: 'ohos.want.action.viewData',
        entities: ['entity.system.browsable'],
        uri: this.u115AuthUrl.trim()
      };
      ctx.startAbility(want).then(() => {
        this.startU115Polling(storageRef);
      }).catch(() => {
        this.copyTextFallback(this.u115AuthUrl.trim(), harmonyText(this.locale, this.getUIContext(), '无法直接拉起浏览器，已复制授权链接到剪贴板'));
        this.startU115Polling(storageRef);
      });
    } catch {
      this.copyTextFallback(this.u115AuthUrl.trim(), harmonyText(this.locale, this.getUIContext(), '无法直接拉起浏览器，已复制授权链接到剪贴板'));
      this.startU115Polling(storageRef);
    }
  }

  private startU115Polling(storageRef: string): void {
    this.stopPolling();
    const gen = this.sessionGen;
    this.u115Polling = true;
    this.u115Error = false;
    this.u115Tip = moviePilotCoreText('等待 115 授权完成…');
    this.pollTimer = setTimeout(() => { this.pollU115Login(gen, storageRef); }, 2000);
  }

  /** 轮询 115 OAuth 登录状态（`2` 成功，`-1` 失败/过期，`0`/`1` 等待）。 */
  private async pollU115Login(gen: number, storageRef: string): Promise<void> {
    if (this.disposed || gen !== this.sessionGen) { return; }
    try {
      const res = await MoviePilotRepository.shared().manageStorage(storageRef, 'check_login', {});
      if (this.disposed || gen !== this.sessionGen) { return; }
      const rawStatus = res.data ? res.data['status'] : undefined;
      const statusNum = typeof rawStatus === 'number' ? rawStatus : Number(rawStatus ?? 0);
      const tip = res.data ? readConfigString(res.data, 'tip') : res.message;
      if (statusNum === 2) {
        this.u115Error = false;
        this.stopPolling();
        this.onChanged(harmonyText(this.locale, this.getUIContext(), '115 网盘授权成功'));
        this.onClose();
      } else if (statusNum === -1) {
        this.u115Error = true;
        this.u115Tip = tip || moviePilotCoreText('授权已过期或失败，请重新获取授权链接');
        this.stopPolling();
      } else {
        this.u115Error = false;
        if (tip.length > 0) { this.u115Tip = tip; }
        this.pollTimer = setTimeout(() => { this.pollU115Login(gen, storageRef); }, 2000);
      }
    } catch (error) {
      if (this.disposed || gen !== this.sessionGen) { return; }
      this.u115Error = true;
      this.u115Tip = (error as Error).message || moviePilotCoreText('检查 115 授权状态失败');
      this.stopPolling();
    }
  }

  private copyTextFallback(text: string, okMsg: string): void {
    try {
      const pbData = pasteboard.createData(pasteboard.MIMETYPE_TEXT_PLAIN, text);
      pasteboard.getSystemPasteboard().setData(pbData);
      this.feedbackErr = false;
      this.feedback = okMsg;
    } catch {
      this.feedbackErr = true;
      this.feedback = harmonyText(this.locale, this.getUIContext(), '复制到剪贴板失败');
    }
  }

  /** 保存当前表单配置（合并编辑字段进原始 `config`，保留未知扩展键）。 */
  private async saveCurrentConfig(): Promise<void> {
    if (this.busy || !this.activeStorage) { return; }
    const item = this.activeStorage;
    const ref = adminStorageReference(item);

    if (item.type === 'local' || (item.type !== 'rclone' && item.type !== 'alist' && item.type !== 'alistgo' && item.type !== 'smb' && item.type !== 'alipan' && item.type !== 'u115')) {
      await this.saveRename();
      return;
    }
    if (item.type === 'alipan' || item.type === 'u115') {
      this.onChanged(harmonyText(this.locale, this.getUIContext(), '已刷新存储「%@」', item.name));
      this.onClose();
      return;
    }

    let conf: Record<string, Object> = {};
    if (item.type === 'rclone') {
      conf = buildRcloneConfigPayload(item.config, this.rcloneFilepath, this.rcloneContent);
    } else if (item.type === 'alist' || item.type === 'alistgo') {
      conf = buildAlistConfigPayload(
        item.config,
        this.alistUrl,
        this.alistLoginMode,
        this.alistUsername,
        this.alistPassword,
        this.alistToken
      );
    } else if (item.type === 'smb') {
      const err = validateSmbShares(this.smbMultiShare, this.smbSharesText);
      if (err.length > 0) {
        this.feedbackErr = true;
        this.feedback = err;
        return;
      }
      conf = buildSmbConfigPayload(
        item.config,
        this.smbHost,
        this.smbPort,
        this.smbMultiShare,
        this.smbShare,
        this.smbSharesText,
        this.smbUsername,
        this.smbPassword,
        this.smbDomain
      );
    }

    this.busy = true;
    this.feedback = '';
    this.feedbackErr = false;
    try {
      const params: Record<string, Object> = {};
      params['conf'] = conf;
      const res = await MoviePilotRepository.shared().manageStorage(ref, 'save_config', params);
      if (this.disposed) { return; }
      if (!res.success) {
        this.feedbackErr = true;
        this.feedback = res.message || harmonyText(this.locale, this.getUIContext(), '保存存储配置失败');
        return;
      }
      this.onChanged(harmonyText(this.locale, this.getUIContext(), '已保存「%@」配置', item.name));
      this.onClose();
    } catch (error) {
      this.feedbackErr = true;
      this.feedback = (error as Error).message || harmonyText(this.locale, this.getUIContext(), '保存存储配置失败');
    } finally {
      this.busy = false;
    }
  }

  /** 二次确认并重置当前存储配置（`reset_config`）。 */
  private confirmResetConfig(): void {
    if (!this.activeStorage || this.busy) { return; }
    const item = this.activeStorage;
    const ref = adminStorageReference(item);
    this.getUIContext().showAlertDialog({
      title: harmonyText(this.locale, this.getUIContext(), '重置存储配置'),
      message: harmonyText(this.locale, this.getUIContext(), '确定重置「%@」的连接配置与授权状态吗？', `${item.name}`),
      autoCancel: true,
      primaryButton: { value: harmonyText(this.locale, this.getUIContext(), '取消'), action: () => {} },
      secondaryButton: {
        value: harmonyText(this.locale, this.getUIContext(), '确认重置'),
        fontColor: '#E84855',
        action: () => {
          this.busy = true;
          this.stopPolling();
          MoviePilotRepository.shared().manageStorage(ref, 'reset_config', {}).then((res) => {
            this.busy = false;
            if (this.disposed) { return; }
            if (!res.success) {
              this.feedbackErr = true;
              this.feedback = res.message || harmonyText(this.locale, this.getUIContext(), '重置配置失败');
              return;
            }
            this.onChanged(harmonyText(this.locale, this.getUIContext(), '已重置「%@」配置', item.name));
            this.onClose();
          }).catch((error: Error) => {
            this.busy = false;
            this.feedbackErr = true;
            this.feedback = error.message || harmonyText(this.locale, this.getUIContext(), '重置配置失败');
          });
        }
      }
    });
  }

  private headerTitle(): string {
    if (this.mode === 'add') { return this.showCustomCreate ? moviePilotCoreText('新增自定义存储') : moviePilotCoreText('新增存储'); }
    if (this.mode === 'rename') { return harmonyText(this.locale, this.getUIContext(), '重命名存储'); }
    if (this.activeStorage) {
      return `${this.activeStorage.name} · ${storageTypeDisplayName(this.activeStorage.type, this.catalog)}`;
    }
    return harmonyText(this.locale, this.getUIContext(), '存储配置');
  }

  private headerActionText(): string {
    if (this.mode === 'add') { return this.showCustomCreate ? (this.busy ? moviePilotCoreText('创建中') : moviePilotCoreText('创建')) : ''; }
    if (this.mode === 'rename') { return this.busy ? moviePilotCoreText('保存中') : moviePilotCoreText('保存'); }
    if (this.activeStorage && (this.activeStorage.type === 'alipan' || this.activeStorage.type === 'u115')) {
      return harmonyText(this.locale, this.getUIContext(), '完成');
    }
    return this.busy ? moviePilotCoreText('保存中') : moviePilotCoreText('保存');
  }

  private headerActionEnabled(): boolean {
    if (this.busy) { return false; }
    if (this.mode === 'add') {
      return this.showCustomCreate && this.customType.trim().length > 0 && this.customName.trim().length > 0;
    }
    if (this.mode === 'rename') {
      return this.renameDraft.trim().length > 0;
    }
    if (this.activeStorage && this.activeStorage.type === 'smb') {
      return validateSmbShares(this.smbMultiShare, this.smbSharesText).length === 0;
    }
    return true;
  }

  build() {
    Column({ space: 12 }) {
      HarmonySheetHeader({
        title: this.headerTitle(),
        cancelText: this.mode === 'add' && this.showCustomCreate ? harmonyText(this.locale, this.getUIContext(), '返回') : harmonyText(this.locale, this.getUIContext(), '关闭'),
        actionText: this.headerActionText(),
        actionEnabled: this.headerActionEnabled(),
        onCancel: () => {
          if (this.mode === 'add' && this.showCustomCreate) {
            this.showCustomCreate = false;
            this.feedback = '';
          } else {
            this.stopPolling();
            this.onClose();
          }
        },
        onAction: () => {
          if (this.mode === 'add' && this.showCustomCreate) {
            this.addCustomStorage();
          } else if (this.mode === 'rename') {
            this.saveRename();
          } else {
            this.saveCurrentConfig();
          }
        }
      })

      if (this.feedback.length > 0) {
        Text(harmonyText(this.locale, this.getUIContext(), this.feedback))
          .fontSize(12.5)
          .fontColor(this.feedbackErr ? '#E84855' : '#34C759')
          .width('100%')
      }

      Scroll() {
        Column({ space: 14 }) {
          if (this.mode === 'add') {
            this.buildAddView()
          } else if (this.mode === 'rename') {
            this.buildRenameView()
          } else if (this.activeStorage !== null) {
            this.buildConfigView(this.activeStorage)
          }
        }
        .width('100%')
        .padding({ bottom: 24 })
      }
      .align(Alignment.Top)
      .scrollBar(BarState.Off)
      .layoutWeight(1)
      .width('100%')
    }
    .padding(20)
    .width('100%')
    .height('100%')
  }

  @Builder
  private buildAddView() {
    if (!this.showCustomCreate) {
      HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), '选择存储类型') })
      Column({ space: 10 }) {
        ForEach(availableStorageCatalogForAdd(this.catalog, this.storagesCopy), (opt: MpStorageCatalogOption) => {
          CinematicPanel({ panelPadding: 14, cornerRadius: 16 }) {
            Row({ space: 12 }) {
              HarmonyEntityLogo({ kind: 'storage', value: opt.type, logoSize: 32, cornerRadius: 8 })
              Column({ space: 2 }) {
                Text(opt.nameI18n || opt.name || storageTypeDisplayName(opt.type))
                  .fontSize(15).fontWeight(FontWeight.Medium).fontColor(mpPrimaryText(this.isDark))
                Text(opt.remote ? harmonyText(this.locale, this.getUIContext(), '远程存储 · %@', opt.type) : harmonyText(this.locale, this.getUIContext(), '本机文件系统'))
                  .fontSize(12).fontColor(mpSecondaryText(this.isDark))
              }.alignItems(HorizontalAlign.Start).layoutWeight(1)
              NativeAdaptiveBadge({ text: harmonyText(this.locale, this.getUIContext(), '添加'), tintHex: this.accentHex })
            }
            .width('100%')
            .onClick(() => { this.addCatalogStorage(opt); })
          }
        }, (opt: MpStorageCatalogOption) => `add_st_${opt.type}`)
      }.width('100%')

      HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), '自定义 / 插件存储') })
      CinematicPanel({ panelPadding: 14, cornerRadius: 16 }) {
        Row({ space: 12 }) {
          HarmonyEntityLogo({ kind: 'storage', value: 'custom', logoSize: 32, cornerRadius: 8 })
          Column({ space: 2 }) {
            Text(harmonyText(this.locale, this.getUIContext(), '自定义存储'))
              .fontSize(15).fontWeight(FontWeight.Medium).fontColor(mpPrimaryText(this.isDark))
            Text(harmonyText(this.locale, this.getUIContext(), '自定义类型标识与名称，适配第三方存储插件'))
              .fontSize(12).fontColor(mpSecondaryText(this.isDark))
          }.alignItems(HorizontalAlign.Start).layoutWeight(1)
          SymbolGlyph($r('sys.symbol.chevron_forward')).fontSize(15).fontColor([mpSecondaryText(this.isDark)])
        }
        .width('100%')
        .onClick(() => {
          this.customType = generateNextCustomStorageType(this.storagesCopy);
          this.customName = '';
          this.showCustomCreate = true;
        })
      }
    } else {
      HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), '自定义存储信息') })
      CinematicPanel({ panelPadding: 0, cornerRadius: 18 }) {
        Column() {
          HarmonyFormInputRow({
            label: harmonyText(this.locale, this.getUIContext(), '存储类型'),
            value: this.customType,
            placeholder: harmonyText(this.locale, this.getUIContext(), '例如：custom1（创建后不可修改）'),
            onChange: (v: string) => { this.customType = v; }
          })
          HarmonyFormDivider()
          HarmonyFormInputRow({
            label: harmonyText(this.locale, this.getUIContext(), '显示名称'),
            value: this.customName,
            placeholder: harmonyText(this.locale, this.getUIContext(), '例如：插件网盘'),
            onChange: (v: string) => { this.customName = v; }
          })
        }.width('100%')
      }
      Text(harmonyText(this.locale, this.getUIContext(), '提示：存储类型仅在创建时可编辑，后续只能修改显示名称。'))
        .fontSize(12).fontColor(mpSecondaryText(this.isDark)).width('100%')
    }
  }

  @Builder
  private buildRenameView() {
    HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), '存储实例名称') })
    CinematicPanel({ panelPadding: 0, cornerRadius: 18 }) {
      Column() {
        HarmonyFormInputRow({
          label: harmonyText(this.locale, this.getUIContext(), '显示名称'),
          value: this.renameDraft,
          placeholder: harmonyText(this.locale, this.getUIContext(), '输入存储名称'),
          onChange: (v: string) => { this.renameDraft = v; }
        })
      }.width('100%')
    }
    if (this.activeStorage) {
      Text(harmonyText(this.locale, this.getUIContext(), '存储类型：%@ · ID：%@', `${storageTypeDisplayName(this.activeStorage.type, this.catalog)}`, `${adminStorageReference(this.activeStorage)}`))
        .fontSize(12).fontColor(mpSecondaryText(this.isDark)).width('100%')
    }
  }

  @Builder
  private buildConfigView(item: MpAdminStorageConfig) {
    if (item.type === 'local') {
      CinematicPanel({ panelPadding: 14, cornerRadius: 16 }) {
        Column({ space: 8 }) {
          Row({ space: 10 }) {
            HarmonyEntityLogo({ kind: 'storage', value: 'local', logoSize: 28, cornerRadius: 6 })
            Text(harmonyText(this.locale, this.getUIContext(), '本地存储无需额外连接配置')).fontSize(14.5).fontWeight(FontWeight.Medium).fontColor(mpPrimaryText(this.isDark))
          }.width('100%')
          Text(harmonyText(this.locale, this.getUIContext(), '可在此修改本地存储的显示名称，目录映射与整理均直接使用服务端本地路径。'))
            .fontSize(12).fontColor(mpSecondaryText(this.isDark)).lineHeight(18).width('100%')
        }
      }
      CinematicPanel({ panelPadding: 0, cornerRadius: 18 }) {
        HarmonyFormInputRow({
          label: harmonyText(this.locale, this.getUIContext(), '显示名称'),
          value: this.renameDraft,
          placeholder: harmonyText(this.locale, this.getUIContext(), '本地存储'),
          onChange: (v: string) => { this.renameDraft = v; }
        })
      }
    } else if (item.type === 'alipan') {
      CinematicPanel({ panelPadding: 16, cornerRadius: 18 }) {
        Column({ space: 12 }) {
          Row({ space: 8 }) {
            HarmonyEntityLogo({ kind: 'storage', value: 'alipan', logoSize: 24, cornerRadius: 6 })
            Text(harmonyText(this.locale, this.getUIContext(), '阿里云盘扫码授权')).fontSize(15).fontWeight(FontWeight.Bold).fontColor(mpPrimaryText(this.isDark)).layoutWeight(1)
            NativeAdaptiveBadge({
              text: isStorageConfigured(item) ? harmonyText(this.locale, this.getUIContext(), '已配置') : harmonyText(this.locale, this.getUIContext(), '未配置'),
              tintHex: isStorageConfigured(item) ? '#34C759' : '#F29B38'
            })
          }.width('100%')

          if (this.alipanQrUrl.length > 0) {
            Image(this.alipanQrUrl)
              .width(200).height(200).borderRadius(12)
              .backgroundColor(Color.White).padding(8)
              .objectFit(ImageFit.Contain)
          } else if (this.alipanQrContent.length > 0) {
            QRCode(this.alipanQrContent)
              .width(200).height(200)
              .backgroundColor(Color.White).padding(8).borderRadius(12)
          } else {
            LoadingProgress().width(36).height(36).color(this.accentHex)
          }

          Text(this.alipanTip)
            .fontSize(12.5)
            .fontColor(this.alipanError ? '#E84855' : mpSecondaryText(this.isDark))
            .textAlign(TextAlign.Center)
            .width('100%')

          Row({ space: 10 }) {
            Button(harmonyText(this.locale, this.getUIContext(), '刷新二维码'))
              .layoutWeight(1).height(40).borderRadius(20)
              .backgroundColor(HarmonyAppearanceStore.withAlpha(this.accentHex, this.isDark ? '2C' : '18'))
              .fontColor(this.accentHex).fontWeight(FontWeight.Bold)
              .onClick(() => { this.startAlipanQrFlow(adminStorageReference(item)); })
            Button(harmonyText(this.locale, this.getUIContext(), '重置配置'))
              .layoutWeight(1).height(40).borderRadius(20)
              .backgroundColor(HarmonyThemeColors.softDangerBg(this.isDark))
              .fontColor('#E84855').fontWeight(FontWeight.Bold)
              .onClick(() => { this.confirmResetConfig(); })
          }.width('100%')
        }.alignItems(HorizontalAlign.Center).width('100%')
      }
    } else if (item.type === 'u115') {
      CinematicPanel({ panelPadding: 16, cornerRadius: 18 }) {
        Column({ space: 12 }) {
          Row({ space: 8 }) {
            HarmonyEntityLogo({ kind: 'storage', value: 'u115', logoSize: 24, cornerRadius: 6 })
            Text(harmonyText(this.locale, this.getUIContext(), '115 网盘 OAuth 授权')).fontSize(15).fontWeight(FontWeight.Bold).fontColor(mpPrimaryText(this.isDark)).layoutWeight(1)
            NativeAdaptiveBadge({
              text: isStorageConfigured(item) ? harmonyText(this.locale, this.getUIContext(), '已配置') : harmonyText(this.locale, this.getUIContext(), '未配置'),
              tintHex: isStorageConfigured(item) ? '#34C759' : '#F29B38'
            })
          }.width('100%')

          Text(this.u115Tip)
            .fontSize(12.5)
            .fontColor(this.u115Error ? '#E84855' : mpSecondaryText(this.isDark))
            .lineHeight(18)
            .width('100%')

          Button(this.u115Polling ? harmonyText(this.locale, this.getUIContext(), '授权检查中（可再次打开）') : harmonyText(this.locale, this.getUIContext(), '打开 115 授权页面'))
            .width('100%').height(42).borderRadius(21)
            .backgroundColor(this.accentHex).fontColor(Color.White).fontWeight(FontWeight.Bold)
            .enabled(this.u115AuthUrl.length > 0)
            .onClick(() => { this.openU115AuthInBrowser(); })

          Row({ space: 10 }) {
            Button(harmonyText(this.locale, this.getUIContext(), '复制授权链接'))
              .layoutWeight(1).height(38).borderRadius(19)
              .backgroundColor(HarmonyThemeColors.chipFill(this.isDark))
              .fontColor(mpPrimaryText(this.isDark)).fontSize(13)
              .enabled(this.u115AuthUrl.length > 0)
              .onClick(() => {
                this.copyTextFallback(this.u115AuthUrl, harmonyText(this.locale, this.getUIContext(), '已复制 115 授权链接，完成后请返回此页'));
                this.startU115Polling(adminStorageReference(item));
              })
            Button(harmonyText(this.locale, this.getUIContext(), '重新获取'))
              .layoutWeight(1).height(38).borderRadius(19)
              .backgroundColor(HarmonyThemeColors.chipFill(this.isDark))
              .fontColor(this.accentHex).fontSize(13)
              .onClick(() => { this.fetchU115AuthUrl(adminStorageReference(item)); })
          }.width('100%')

          Button(harmonyText(this.locale, this.getUIContext(), '重置配置'))
            .width('100%').height(40).borderRadius(20)
            .backgroundColor(HarmonyThemeColors.softDangerBg(this.isDark))
            .fontColor('#E84855').fontWeight(FontWeight.Bold)
            .onClick(() => { this.confirmResetConfig(); })
        }.width('100%')
      }
    } else if (item.type === 'rclone') {
      HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), 'RClone 配置文件') })
      CinematicPanel({ panelPadding: 0, cornerRadius: 18 }) {
        Column() {
          HarmonyFormInputRow({
            label: harmonyText(this.locale, this.getUIContext(), '配置路径'),
            value: this.rcloneFilepath,
            placeholder: '/moviepilot/.config/rclone/rclone.conf',
            onChange: (v: string) => { this.rcloneFilepath = v; }
          })
        }.width('100%')
      }
      HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), '配置内容（INI）') })
      CinematicPanel({ panelPadding: 12, cornerRadius: 18 }) {
        TextArea({ text: this.rcloneContent, placeholder: '[MP]\ntype = webdav\n...' })
          .width('100%')
          .height(220)
          .fontSize(13)
          .fontColor(mpPrimaryText(this.isDark))
          .backgroundColor(Color.Transparent)
          .onChange((v: string) => { this.rcloneContent = v; })
      }
      Button(harmonyText(this.locale, this.getUIContext(), '重置 RClone 配置'))
        .width('100%').height(42).borderRadius(21)
        .backgroundColor(HarmonyThemeColors.softDangerBg(this.isDark))
        .fontColor('#E84855').fontWeight(FontWeight.Bold)
        .onClick(() => { this.confirmResetConfig(); })
    } else if (item.type === 'alist' || item.type === 'alistgo') {
      HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), '%@ 服务器', `${storageTypeDisplayName(item.type)}`) })
      CinematicPanel({ panelPadding: 0, cornerRadius: 18 }) {
        Column() {
          HarmonyFormInputRow({
            label: harmonyText(this.locale, this.getUIContext(), '服务地址'),
            value: this.alistUrl,
            placeholder: 'http://127.0.0.1:5244',
            onChange: (v: string) => { this.alistUrl = v; }
          })
        }.width('100%')
      }
      HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), '认证方式') })
      Row({ space: 8 }) {
        NativeAdaptivePill({
          title: harmonyText(this.locale, this.getUIContext(), '账号密码'),
          selected: this.alistLoginMode === 'username',
          onTap: () => { this.alistLoginMode = 'username'; }
        })
        NativeAdaptivePill({
          title: harmonyText(this.locale, this.getUIContext(), '令牌 Token'),
          selected: this.alistLoginMode === 'token',
          onTap: () => { this.alistLoginMode = 'token'; }
        })
        NativeAdaptivePill({
          title: harmonyText(this.locale, this.getUIContext(), '游客模式'),
          selected: this.alistLoginMode === 'guest',
          onTap: () => { this.alistLoginMode = 'guest'; }
        })
      }.width('100%')

      if (this.alistLoginMode === 'username') {
        CinematicPanel({ panelPadding: 0, cornerRadius: 18 }) {
          Column() {
            HarmonyFormInputRow({
              label: harmonyText(this.locale, this.getUIContext(), '用户名'),
              value: this.alistUsername,
              placeholder: harmonyText(this.locale, this.getUIContext(), '输入用户名'),
              onChange: (v: string) => { this.alistUsername = v; }
            })
            HarmonyFormDivider()
            HarmonyFormInputRow({
              label: harmonyText(this.locale, this.getUIContext(), '密码'),
              value: this.alistPassword,
              placeholder: harmonyText(this.locale, this.getUIContext(), '输入密码'),
              isPassword: true,
              onChange: (v: string) => { this.alistPassword = v; }
            })
          }.width('100%')
        }
      } else if (this.alistLoginMode === 'token') {
        CinematicPanel({ panelPadding: 0, cornerRadius: 18 }) {
          HarmonyFormInputRow({
            label: 'API Token',
            value: this.alistToken,
            placeholder: harmonyText(this.locale, this.getUIContext(), '输入访问令牌'),
            isPassword: true,
            onChange: (v: string) => { this.alistToken = v; }
          })
        }
      }

      Button(harmonyText(this.locale, this.getUIContext(), '重置配置'))
        .width('100%').height(42).borderRadius(21)
        .backgroundColor(HarmonyThemeColors.softDangerBg(this.isDark))
        .fontColor('#E84855').fontWeight(FontWeight.Bold)
        .onClick(() => { this.confirmResetConfig(); })
    } else if (item.type === 'smb') {
      HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), 'SMB 服务器与共享') })
      CinematicPanel({ panelPadding: 0, cornerRadius: 18 }) {
        Column() {
          HarmonyFormInputRow({
            label: harmonyText(this.locale, this.getUIContext(), '主机地址'),
            value: this.smbHost,
            placeholder: '192.168.1.100',
            onChange: (v: string) => { this.smbHost = v; }
          })
          HarmonyFormDivider()
          HarmonyFormInputRow({
            label: harmonyText(this.locale, this.getUIContext(), '端口（选填）'),
            value: this.smbPort,
            placeholder: harmonyText(this.locale, this.getUIContext(), '默认 445'),
            onChange: (v: string) => { this.smbPort = v; }
          })
          HarmonyFormDivider()
          HarmonyFormToggleRow({
            label: harmonyText(this.locale, this.getUIContext(), '启用多共享目录模式'),
            checked: this.smbMultiShare,
            onChange: (v: boolean) => { this.smbMultiShare = v; }
          })
          if (!this.smbMultiShare) {
            HarmonyFormDivider()
            HarmonyFormInputRow({
              label: harmonyText(this.locale, this.getUIContext(), '共享名称'),
              value: this.smbShare,
              placeholder: 'shared_folder',
              onChange: (v: string) => { this.smbShare = v; }
            })
          }
        }.width('100%')
      }

      if (this.smbMultiShare) {
        HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), '多共享目录名称（每行一个）') })
        CinematicPanel({ panelPadding: 12, cornerRadius: 18 }) {
          Column({ space: 6 }) {
            TextArea({ text: this.smbSharesText, placeholder: 'video\ndownloads' })
              .width('100%')
              .height(100)
              .fontSize(13.5)
              .fontColor(mpPrimaryText(this.isDark))
              .backgroundColor(Color.Transparent)
              .onChange((v: string) => { this.smbSharesText = v; })
            if (validateSmbShares(this.smbMultiShare, this.smbSharesText).length > 0) {
              Text(validateSmbShares(this.smbMultiShare, this.smbSharesText))
                .fontSize(12).fontColor('#E84855').width('100%')
            }
          }.width('100%')
        }
      }

      HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), '身份凭据') })
      CinematicPanel({ panelPadding: 0, cornerRadius: 18 }) {
        Column() {
          HarmonyFormInputRow({
            label: harmonyText(this.locale, this.getUIContext(), '用户名'),
            value: this.smbUsername,
            placeholder: harmonyText(this.locale, this.getUIContext(), '输入用户名'),
            onChange: (v: string) => { this.smbUsername = v; }
          })
          HarmonyFormDivider()
          HarmonyFormInputRow({
            label: harmonyText(this.locale, this.getUIContext(), '密码'),
            value: this.smbPassword,
            placeholder: harmonyText(this.locale, this.getUIContext(), '输入密码'),
            isPassword: true,
            onChange: (v: string) => { this.smbPassword = v; }
          })
          HarmonyFormDivider()
          HarmonyFormInputRow({
            label: harmonyText(this.locale, this.getUIContext(), '域名（选填）'),
            value: this.smbDomain,
            placeholder: 'WORKGROUP',
            onChange: (v: string) => { this.smbDomain = v; }
          })
        }.width('100%')
      }

      Button(harmonyText(this.locale, this.getUIContext(), '重置 SMB 配置'))
        .width('100%').height(42).borderRadius(21)
        .backgroundColor(HarmonyThemeColors.softDangerBg(this.isDark))
        .fontColor('#E84855').fontWeight(FontWeight.Bold)
        .onClick(() => { this.confirmResetConfig(); })
    } else {
      // 自定义 / 插件存储：只读类型 + 可编辑名称
      HarmonyFormSectionHeader({ title: harmonyText(this.locale, this.getUIContext(), '自定义存储信息') })
      CinematicPanel({ panelPadding: 0, cornerRadius: 18 }) {
        Column() {
          Row() {
            Text(harmonyText(this.locale, this.getUIContext(), '存储类型')).fontSize(14).fontColor(mpSecondaryText(this.isDark)).layoutWeight(1)
            Text(item.type).fontSize(14).fontColor(mpPrimaryText(this.isDark))
          }.width('100%').padding({ left: 16, right: 16, top: 14, bottom: 14 })
          HarmonyFormDivider()
          HarmonyFormInputRow({
            label: harmonyText(this.locale, this.getUIContext(), '显示名称'),
            value: this.renameDraft,
            placeholder: harmonyText(this.locale, this.getUIContext(), '输入存储名称'),
            onChange: (v: string) => { this.renameDraft = v; }
          })
        }.width('100%')
      }
      Text(harmonyText(this.locale, this.getUIContext(), '提示：自定义存储类型不可更改，高级参数请由对应存储插件配置。'))
        .fontSize(12).fontColor(mpSecondaryText(this.isDark)).width('100%')
    }
  }
}
