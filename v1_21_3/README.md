# v1_21_3 版本适配模组

Minecraft 1.21.3 Fabric 模组，依赖 Core 翻译核心库，提供游戏内翻译功能。

## 功能清单

### 聊天翻译
- **手动翻译按钮**: 每条聊天消息末尾显示 `[翻译]` 按钮，点击翻译
- **自动翻译**: 选项开启后新消息自动翻译（`Options.autoChat`）
- **翻译中提示**: 翻译过程显示 `[翻译中]`，完成后替换为译文
- **点击重新翻译**: 点击翻译结果可重新翻译
- **聊天格式支持**: 通过 `TranslatorManager.format` 控制消息解析（none / normal / hypixel）

### HUD 翻译
- **计分板翻译** (`InGameHudForScoreboardMixin`): `Options.autoScoreboard` 控制
- **BossBar 翻译** (`BossBarHudMixin`): `Options.autoBossBar` 控制
- **Title/Subtitle 翻译** (`InGameHudForTitleMixin`): `Options.autoTitle` 控制
- **Tooltip 翻译** (`DrawContextMixinTooltip`): 鼠标悬停物品时在旁边显示译文，`Options.autoTooltip` 控制

### 世界翻译
- **实体名称翻译** (`EntityRendererMixin`): 范围内实体名称自动翻译
- **玩家名称翻译**: `Options.autoPlayerName` 控制（子选项，需开启 `autoEntityName`）
- **告示牌翻译** (`SignTextMixin` + `SignBlockEntityRendererMixin`): 
  - `Options.autoSign` 控制
  - `Options.signCombine` 控制是否合并多行翻译
- **TextDisplay 实体翻译** (`TextDisplayEntityMixin`): 范围内展示实体文本翻译

### 命令系统
| 命令 | 功能 |
|------|------|
| `/translate <文本>` | 手动翻译一段文本 |
| `/translate-re <文本>` | 反向翻译 |
| `/transconfig language [from] [to]` | 查看/设置源语言和目标语言 |
| `/transconfig chat-format [format]` | 查看/设置聊天格式（none/normal/hypixel） |
| `/transconfig clearcache` | 清空翻译缓存和熔断记录 |
| `/transconfig reload` | 重新加载所有配置文件 |
| `/transconfig config` | 打开 ModMenu 配置界面 |
| `/transconfig config json` | 打开 JSON 直接编辑界面 |

### 快捷键
| 按键 | 功能 |
|------|------|
| `U` | 打开翻译选项界面 (`OptionsScreen`) |
| `O` | 触发 OCR 截图翻译 |

### OCR 截图翻译
- 按 `O` 键截图并通过翻译器 OCR API 翻译
- 结果叠加显示在截图上，每段文字用红色半透明矩形标出

### 书本翻译
- **成书翻译** (`BookScreenMixin`): 阅读成书时显示 `[翻译]` 按钮
- **书与笔翻译** (`BookEditScreenMixin`): 编辑时显示 `[翻译]` 按钮

### 配置界面
- **OptionsScreen**: 游戏内选项界面，控制各项翻译开关
- **ConfigJsonScreen**: 直接编辑 config.json 的界面
- **ModMenu 集成** (`ModMenuApiImpl`): Cloth Config 配置界面

---

## 待办事项

### ⚠️ ModMenu 集成需重构
以下文件因 Core API 变更（LLMManager 删除、Translator 基类重构）当前有编译错误，
需重新设计 ModMenu 配置逻辑：

- `modmenu/ModMenuApiImpl.java` — 大量引用已删除的 `LLMManager`，
  使用不存在的 `TranslatorManager.getCurrent()`、`setTranslator()`、`getFrom()`、`setFrom()` 等
- `translator/BaiduTranslatorModMenuImpl.java` — 直接访问私有字段 `appId`、`appKey`、`delayTime`
- `translator/YouDaoTranslatorModMenuImpl.java` — 直接访问私有字段 `appId`、`appKey`

### 已删除的废弃模块
- `LLMTranslatorImpl.java` — 依赖已删除的 core `LLMTranslator`、`LLMManager`
- `LLMConfigCommand.java` — 依赖已删除的 core `LLMManager`

### 本次 API 适配修改
| 文件 | 修改 |
|------|------|
| `TranslatorMod.java` | 移除 `LLMConfigCommand` import |
| `BaiduTranslatorImpl.java` | `setDelayTime`→`setQPS`, `setConfig`→`setAppId`/`setAppKey`, 移除无效 `@Override` |
| `YouDaoTranslatorImpl.java` | `setConfig`→`setAppId`/`setAppKey`, 移除无效 `@Override` |
| `ConfigJsonScreen.java` | `saveConfig(object)`→`readResourceFile`, `loadAllConfigs(object)`→`loadConfig(str)` |
| `OcrHandler.java` | `TranslateService.ocrtrans`→`TranslatorManager.ocrtrans` |
| `BookEditScreenMixin.java` | `cachedTranslate`→`translate().join()`, `TranslateException`→`Exception` |
| `BookScreenMixin.java` | 同上 |
| `TranslatorArgumentType.java` | 移除无效 `LLMTranslator` import |
| `mixin/hud/TranslateHelper.java` | **新建** — 桥接 Minecraft Text 和 TranslateService |
| Core `BaiduTranslator.java` | 新增 `setAppId`/`setAppKey`/`setQPS` |
| Core `YouDaoTranslator.java` | 新增 `setAppId`/`setAppKey`/`setQPS` |

### 设计决策
- **TranslateHelper 独立于 core**: 因其依赖 Minecraft `Text` 类，属于平台相关代码
- **ModMenu 暂不动**: 等确定新的配置管理方案后再统一修改
- **命令注册 `register()` 保留但不再 @Override**: 方法目前未被调用（命令注册改用 JSON 配置），保留以备后续命令集成
