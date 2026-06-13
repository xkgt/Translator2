# 开发文档

本文档面向开发者，描述 Translator2 项目的模块架构、交互方式和扩展机制。

---

## 目录

1. [整体架构](#整体架构)
2. [模块说明](#模块说明)
   - [core 模块](#core-模块)
   - [版本模块 (v1_21_3 / v1_18_2)](#版本模块)
3. [模块交互流程](#模块交互流程)
4. [构建系统](#构建系统)
5. [扩展指南](#扩展指南)
   - [添加新的翻译器](#添加新的翻译器)
   - [适配新的 Minecraft 版本](#适配新的-minecraft-版本)
   - [扩展翻译拦截点](#扩展翻译拦截点)

---

## 整体架构

```
┌───────────────────────────────────────────────────────┐
│                    Minecraft 客户端                      │
└─────────────────────────┬─────────────────────────────┘
                          │ Mixin 注入
                          ▼
┌───────────────────────────────────────────────────────┐
│              版本模块 (v1_21_3 / v1_18_2)               │
│  ┌─────────┐ ┌──────────┐ ┌────────┐ ┌───────────┐   │
│  │  Mixin  │ │ Handler  │ │Command │ │  ModMenu  │   │
│  └────┬────┘ └─────┬────┘ └───┬────┘ └─────┬─────┘   │
│       │             │          │             │         │
│       └─────────────┴──────────┴─────────────┘         │
│                          │                             │
│              TranslateOptions (选项桥接)                 │
│              TranslatorMod (模组入口)                    │
└──────────────────────────┬────────────────────────────┘
                           │ 调用 core API
                           ▼
┌───────────────────────────────────────────────────────┐
│                    core 模块（纯Java库）                  │
│  ┌──────────────────┐  ┌────────────────────┐         │
│  │ TranslatorConfig │──│ TranslatorManager  │         │
│  │  (JSON配置管理)   │  │ (工厂+生命周期)     │         │
│  └────────┬─────────┘  └────────┬───────────┘         │
│           │                      │                     │
│           ▼                      ▼                     │
│  ┌──────────────────────────────────────────┐         │
│  │           TranslateService               │         │
│  │  缓存 │ 熔断 │ 请求合并 │ 令牌桶限流        │         │
│  └────────────────────┬─────────────────────┘         │
│                       │                               │
│           ┌───────────┼───────────┐                   │
│           ▼           ▼           ▼                   │
│    ┌───────────┐┌──────────┐┌───────────┐            │
│    │  Baidu    ││  YouDao  ││  OpenAI   │            │
│    │Translator ││Translator││Translator │            │
│    └───────────┘└──────────┘└───────────┘            │
└───────────────────────────────────────────────────────┘
```

---

## 模块说明

### core 模块

**定位**：纯 Java 翻译引擎库，不依赖任何 Minecraft / Fabric API，可独立测试和复用。

**包结构** `kgg.translator`：

| 类/包 | 职责 |
|--------|------|
| `TranslateService` | 统一翻译入口。提供异步翻译 API，内置缓存、熔断、请求合并、令牌桶限流、数字脱水/还原 |
| `TranslatorConfig` | JSON 配置文件管理器。负责加载/保存 `config.json`，以及 `language.json`、`chat-format.json` 等资源文件 |
| `TranslatorManager` | 翻译器工厂与实例管理。维护已注册的 Builder 映射，根据 type 字段创建翻译器实例 |
| `CoreOptions` | 选项数据层（POJO），存储所有翻译开关的布尔值/整数值，支持 JSON 序列化/反序列化 |
| `translator/Translator` | 翻译器抽象基类。定义 `translate()`、`readConfig()`、`writeConfig()`、`isConfigured()` 等行为契约 |
| `translator/BaiduTranslator` | 百度翻译 API 实现 |
| `translator/YouDaoTranslator` | 有道翻译 API 实现 |
| `translator/OpenAITranslator` | OpenAI API 实现（支持工具调用模式与自定义提示词） |
| `translator/Source` | 翻译来源枚举（CHAT、TITLE 等），用于日志区分 |
| `parser/LanguageParser` | 语言代码映射（`zh_cn` → 各翻译器平台的语言代码） |
| `parser/ChatFormatParser` | 聊天格式解析器（正则匹配提取用户消息部分） |
| `exception/` | 自定义异常：`TranslateException`、`NoTranslatorException`、`ErrorCodeException` |
| `ocrtrans/ResRegion` | OCR 翻译结果区域数据类 |
| `util/ConfigUtil` | 配置文件 I/O 工具 |
| `util/RequestUtil` | HTTP 请求工具 |
| `util/MinecraftStringUtil` | 文本可翻译性判断 |

**核心设计**：

1. **JSON 配置驱动** — 一个 JSON 文件完整描述翻译语言、格式、翻译器列表及其参数
2. **多实例支持** — 同一翻译器类型可创建多个实例（不同 API Key），实现负载均衡
3. **热重载** — `loadConfig()` 后自动重建令牌池，无需重启应用
4. **版本化令牌桶** — 每次 `reinitializePool()` 递增版本号，旧令牌自动过期

---

### 版本模块

版本模块（`v1_21_3`、`v1_18_2`）是 Minecraft 版本专用的 Fabric Mod 实现，负责与 Minecraft 客户端交互。

**包结构** `kgg.translator`：

| 包/类 | 职责 |
|--------|------|
| `TranslatorMod` | Mod 入口（`ClientModInitializer`），注册命令、事件、快捷键，加载配置 |
| `TranslateOptions` | 选项桥接层，将 `CoreOptions` 的数据包装为 Minecraft `SimpleOption`，实现 UI 双向绑定 |
| `command/` | 游戏内命令实现（`/translate`、`/transconfig`） |
| `handler/` | 功能处理器 |
| ↳ `ChatHandler` | 聊天消息翻译（自动翻译 / 点击翻译） |
| ↳ `TooltipHandler` | 物品提示框翻译 |
| ↳ `OcrHandler` | 屏幕 OCR 翻译 |
| ↳ `KeyBindingHandler` | 快捷键注册 |
| ↳ `TranslateHelper` | 翻译辅助工具 |
| ↳ `SignHelper` | 标牌翻译辅助 |
| `mixin/` | Mixin 注入点 |
| ↳ `chat/` | 聊天 HUD 消息拦截 |
| ↳ `hud/` | 标题、计分板、Boss 血条、聊天屏幕 |
| ↳ `screen/` | 书本编辑/阅读界面 |
| ↳ `world/` | 实体名称、标牌、展示实体 |
| ↳ `DrawContextMixinTooltip` | 提示框渲染拦截 |
| `screen/` | 自定义界面（翻译选项、OCR 界面、JSON 配置编辑） |
| `modmenu/` | ModMenu 配置界面集成（Cloth Config 构建） |
| `event/` | 自定义 Fabric 事件 |
| ↳ `TranslatorConfigRegisterEvent` | 翻译器配置项注册事件（用于第三方扩展） |
| ↳ `OptionsScreenAddBodyEvent` | 选项界面扩展事件 |
| `util/` | 版本相关工具（如 `TextUtil`） |

---

## 模块交互流程

### 启动流程

```
TranslatorMod.onInitializeClient()
  ├─ 创建 config/translator/ 目录
  ├─ 注册客户端命令
  ├─ 注册错误码解析器（ErrorCodeException.setResolver）
  ├─ TranslateOptions.init() — 初始化 SimpleOption
  ├─ ClientLifecycleEvents.CLIENT_STARTED →
  │    ├─ TranslatorConfig.loadAllConfigs()
  │    │    ├─ 加载 language.json → LanguageParser
  │    │    ├─ 加载 chat-format.json → ChatFormatParser
  │    │    ├─ 加载 prompt.md
  │    │    └─ 加载 config.json → 创建翻译器实例 → 重建令牌池
  │    └─ TranslateOptions.applyConfig() — core数据 → SimpleOption
  └─ ClientLifecycleEvents.CLIENT_STOPPING →
       └─ TranslatorConfig.saveConfig() — 持久化配置
```

### 翻译调用流程

```
[Mixin 拦截游戏文本] 
    → Handler (ChatHandler/TooltipHandler/...)
        → TranslateService.translate(text, source)
            ├─ 不可翻译检查（空白/纯数字/已是目标语言）→ 返回原文
            ├─ 缓存命中 → 返回缓存
            ├─ 熔断检查 → 已熔断则失败
            ├─ 数字脱水（含数字时提取数字→翻译模板→还原数字）
            ├─ 请求合并（相同请求只发一次）
            └─ 令牌桶调度
                 ├─ 从令牌池阻塞获取 Token
                 ├─ TranslatorManager.translate(translator, text, from, to)
                 │    ├─ LanguageParser 转换语言代码
                 │    └─ translator.translate() — 实际 HTTP API 调用
                 └─ 延时归还令牌（QPS 控制）
```

### 配置同步流程

```
[ModMenu UI 修改选项]
    → SimpleOption.onChange → CoreOptions.INSTANCE.xxx = value
    
[命令 /transconfig language en zh_cn]
    → TranslatorConfig.from/to 赋值
    → TranslatorConfig.saveConfig()

[JSON配置热重载]
    → TranslatorConfig.loadConfig(json)
        → 重建翻译器实例列表
        → TranslatorManager.reinitialize(newList)
            → TranslateService.reinitializePool() — 令牌池版本+1，旧令牌失效
```

---

## 构建系统

### Gradle 多模块结构

```
settings.gradle       — 声明 :core, :v1_21_3, :v1_18_2
build.gradle (root)   — 统一子项目配置
├─ core/build.gradle      — java-library 插件，纯 Java
├─ v1_21_3/build.gradle   — fabric-loom 插件
└─ v1_18_2/build.gradle   — fabric-loom 插件
```

### 依赖关系

```
v1_21_3  ─┐
           ├── implementation project(':core')  (非传递)
v1_18_2  ─┘
```

- `core` 不依赖 Minecraft/Fabric，使用 `java-library` 插件
- 版本模块通过 `implementation project(path: ':core', configuration: 'default')` 依赖 core
- **不传递**：core 的依赖（Gson、Guava 等）由 Fabric Mod 运行时自带，无需传递

### 打包机制

根 `build.gradle` 统一配置：
- `remapJar` 任务将 core 的编译产物（classes + resources）合并进版本模块的 jar
- core 是纯 Java 库，类名不涉及 intermediary 映射，remapJar 原样打包
- 最终输出：`build/lib/Translator-{mcVersion}-{modVersion}.jar`

### 技术栈

| 组件 | 版本 |
|------|------|
| Java | 21 |
| Gradle | Wrapper 管理 |
| Fabric Loom | 1.16-SNAPSHOT |
| Gson | 2.11.0 |
| Guava | 33.3.1-jre |
| Log4j2 | 2.24.1 |
| Commons IO | 2.18.0 |
| JUnit 5 | 5.10.2 |
| Mockito | 5.11.0 |

---

## 扩展指南

### 添加新的翻译器

1. **在 core 模块创建翻译器类**，继承 `Translator`：

```java
package kgg.translator.translator;

public class MyTranslator extends Translator {
    private String apiKey;
    
    @Override
    public String translate(String text, String from, String to, String source) throws IOException {
        // 实现翻译逻辑
    }
    
    @Override
    public String getName() { return "my_translator"; }
    
    @Override
    public boolean isConfigured() { return apiKey != null && !apiKey.isEmpty(); }
    
    @Override
    public void readConfig(JsonObject obj) {
        super.readConfig(obj);  // 读取 enabled
        apiKey = obj.has("apiKey") ? obj.get("apiKey").getAsString() : null;
    }
    
    @Override
    public void writeConfig(JsonObject obj) {
        super.writeConfig(obj);  // 写入 enabled
        if (apiKey != null) obj.addProperty("apiKey", apiKey);
    }
}
```

2. **注册到 TranslatorManager**（在 `TranslatorManager` 的 static 块中）：

```java
TRANSLATOR_BUILDER.put("my_translator", MyTranslator::new);
```

或通过外部注册（如模组初始化时）：

```java
TranslatorManager.registerBuilder("my_translator", MyTranslator::new);
```

3. **在 language.json 中添加语言映射**（如果翻译器使用非标准语言代码）：

```json
{
  "my_translator": {
    "zh_cn": "zh",
    "en_us": "en"
  }
}
```

4. **在 ModMenu 配置界面添加 UI**（可选，通过事件注册）：

```java
TranslatorConfigRegisterEvent.EVENT.register((entryBuilder, category, translator) -> {
    if (translator instanceof MyTranslator my) {
        category.addEntry(entryBuilder.startStrField(Text.literal("API Key"), my.getApiKey())
            .setSaveConsumer(my::setApiKey)
            .build());
    }
});
```

---

### 适配新的 Minecraft 版本

1. **创建新的版本模块目录**（如 `v26_1_2/`）

2. **从最近的版本模块复制**，作为起点：
   - `build.gradle` — 更新 Fabric Loom 版本和依赖
   - `gradle.properties` — 更新 minecraft_version、yarn_mappings、loader_version
   - `src/main/` — Java 源码和资源

3. **在根 `settings.gradle` 中注册**：
   ```groovy
   include(":v26_1_2")
   ```

4. **适配 API 变更**：
   - Mixin 目标方法签名可能变化，需根据新版 Yarn 映射调整
   - `SimpleOption` 等 Minecraft API 可能有行为变化
   - 保持 `TranslateOptions` → `CoreOptions` 的桥接模式不变

5. **约束**：
   - 所有版本适配工作限定在版本模块内，**禁止修改 core 模块**
   - 通过 `CoreOptions.INSTANCE.xxx` 直接访问选项数据

---

### 扩展翻译拦截点

要翻译游戏中新的文本位置：

1. **创建 Mixin 类**，注入目标方法：

```java
@Mixin(TargetClass.class)
public class TargetClassMixin {
    @Inject(method = "renderText", at = @At("HEAD"))
    private void onRenderText(String text, CallbackInfo ci) {
        // 拦截文本
    }
}
```

2. **在 `translator.mixins.json` 中注册** Mixin 类

3. **创建对应的 Handler**（如有复杂逻辑），调用 `TranslateService`：

```java
// 异步翻译
TranslateService.translate(text, Source.CUSTOM).whenComplete((result, ex) -> {
    if (result != null) { /* 使用翻译结果 */ }
});

// 同步兜底（适用于渲染回调中需要立即返回值的场景）
String result = TranslateService.translateImmediately(text, Source.CUSTOM, translatedText -> {
    // 翻译完成后回调刷新
});
```

4. **在 `CoreOptions` 中添加开关**（可选）：
   - 在 `CoreOptions` 添加 `public boolean autoXxx = false;`
   - 在版本模块的 `TranslateOptions` 添加对应 `SimpleOption`
   - 在 `applyConfig()` 中同步

---

## 配置文件说明

所有配置存放在游戏目录的 `config/translator/` 下：

| 文件 | 用途 |
|------|------|
| `config.json` | 主配置文件（翻译语言、翻译器列表、选项） |
| `language.json` | 语言代码映射（统一代码 → 各翻译器平台代码） |
| `chat-format.json` | 聊天格式正则列表（提取用户消息部分） |
| `prompt.md` | OpenAI 翻译器的系统提示词模板 |

### config.json 格式

```json
{
  "from": "auto",
  "to": "zh_cn",
  "format": "none",
  "translators": [
    {
      "type": "baidu",
      "appId": "xxx",
      "appKey": "xxx",
      "qps": 5,
      "enabled": true
    },
    {
      "type": "openai",
      "apiKey": "sk-xxx",
      "model": "gpt-4o-mini",
      "qps": 3,
      "enabled": true
    }
  ],
  "options": {
    "chatTip": false,
    "autoChat": true,
    "autoTooltip": false,
    "autoTitle": false,
    "autoScoreboard": false,
    "autoBossBar": false,
    "distance": 30,
    "autoEntityName": false,
    "autoPlayerName": false,
    "autoSign": false,
    "signCombine": true
  }
}
```
