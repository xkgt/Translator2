# Translator - 翻译器

---

此模组作为游戏内的翻译工具，旨在翻译游戏中各种元素中出现的文字，同时不会更改世界数据。它可以翻译聊天栏、计分板、BOSS 血条、标题、工具提示框等位置的文字。

此项目是[旧项目](https://github.com/xkgt/Translator)的重构版本，将一个版本一个分支调整为一个版本一个模块。

## 安装需求
- Java 版本：Java 21+
- 前置 Mod：[ModMenu](https://modrinth.com/mod/modmenu)（配置界面）、[Cloth Config](https://modrinth.com/mod/cloth-config)

## 翻译功能

支持翻译游戏中的以下内容：
- 聊天消息（自动翻译 / 点击翻译）
- 物品提示框（Tooltip）
- 标题 & 副标题（Title / Subtitle）
- 计分板（Scoreboard）
- Boss 血条名称
- 书本内容（阅读 & 编辑界面）
- 实体名称 & 玩家名称
- 告示牌文字
- 屏幕 OCR 识别翻译
- 聊天格式提取

## 性能优化
- **结果缓存**：相同文本不会重复请求翻译服务
- **请求合并**：并发的相同翻译请求只发送一次
- **数字脱水**：提取文本中的数字，翻译模板后还原，提高缓存命中率
- **令牌桶限流**：按翻译器 QPS 配置自动控制请求速率
- **故障熔断**：翻译失败后短时间内不会重试，避免无效请求
- **多实例负载均衡**：同一翻译器类型可配置多个 API Key 实例，自动分发请求
- **配置热重载**：修改配置后无需重启游戏，翻译服务自动重建

## 主要特性
+ 非侵入式翻译：&nbsp;确保所有功能都不会修改游戏世界的数据。
+ 快捷键：
    - 按&nbsp;U&nbsp;键打开翻译选项；
    - 按&nbsp;O&nbsp;键启动屏幕识别。

+ 游戏内命令：
  - `/transconfig`：翻译器的配置命令，包含以下子命令：
      + `language <源语言> <目标语言>`：设置翻译的源语言和目标语言；
      + `clearcache [failed]`：清理翻译缓存和失败缓存。

  - `/translate <文本>`：翻译提供的文本的命令；
  - `/translate-re <文本>`：反向翻译命令，即从目标语言翻译回源语言。
  - `/translate config [json]`：打开配置页面

## 支持的翻译服务
- 百度翻译
- 有道翻译
- OpenAI（支持自定义提示词与工具调用模式）

用户需要自行从相应平台获取 API 密钥后，使用 ModMenu 配置对应翻译器以使用这些服务。

## 配置教程

所有配置文件位于游戏目录的 `config/translator/` 下，均可热重载（使用命令 `/transconfig reload`）。

### 聊天格式（chat-format.json）

控制如何从聊天行中提取纯消息内容（去除玩家名、前缀等），避免翻译玩家名部分。

```json
{
  "none": ["(?!)"],
  "normal": ["<[^>]{1,14}>\\s*(.*)", "\\[[^\\]]{1,14}\\]\\s*(.*)"],
  "hypixel": ["[^:]*:\\s*(.*)"]
}
```

- **格式名称**：自定义标识，可通过 `/transconfig chatformat <名称>` 切换
- **正则列表**：每个格式对应一组正则，按顺序尝试匹配，**第一个捕获组 `(...)` 即为待翻译内容**
- `none`：不提取，翻译整行
- `normal`：适用于 `<玩家名> 消息` 或 `[玩家名] 消息` 的标准格式
- `hypixel`：适用于 `xxx: 消息` 的 Hypixel 服务器格式

你可以自定义新格式，只需在 JSON 中添加一个新的键值对即可。

### 语言映射（language.json）

定义游戏内可选的语言、语言代码映射和目标语言检测规则。

```json
{
  "default": {
    "auto": "auto",
    "zh_cn": "zh",
    "en_us": "en"
  },
  "regex": {
    "zh_cn": "[\\u4e00-\\u9fa5]",
    "en_us": "^[a-zA-Z0-9\\s\\W_]+$"
  },
  "translator": {
    "有道翻译": {
      "auto": "auto",
      "zh_cn": "zh-CHS",
      "en_us": "en"
    }
  }
}
```

#### default（语言列表与代码映射）

每一个键值对代表一个可选语言：
- **左侧**（如 `zh_cn`）：语言标识，会在 `/transconfig language` 命令中作为可选项出现，并根据多语言文件（i18n）中 `language.zh_cn` 的值显示对应的语言名称
- **右侧**（如 `zh`）：该语言在翻译 API 中使用的代码

添加新语言只需在此处增加一行即可。

#### regex（目标语言检测）

用于判断文本是否已经是目标语言——如果匹配则跳过翻译，避免无意义的重复请求。例如目标语言为 `zh_cn` 时，若文本包含中文字符则认为无需翻译。

#### translator（特定翻译器代码覆盖）

某些翻译平台的语言代码与 `default` 中不同（如有道用 `zh-CHS` 而非 `zh`），在此处按翻译器名称覆盖即可。

### OpenAI 提示词（prompt.md）

控制 OpenAI 翻译器的系统提示词，支持以下模板变量：

| 变量 | 说明 |
|------|------|
| `{from}` | 源语言代码 |
| `{to}` | 目标语言代码 |
| `{source}` | 文本来源类型（chat/tooltip/title/scoreboard 等） |
| `{text}` | 待翻译文本 |

你可以自由编辑提示词来调整翻译风格、术语偏好等。修改后执行 `/transconfig reload` 生效。

## 效果图
*翻译选项界面*  
![翻译器 (Translator)-第1张图片](https://i.mcmod.cn/editor/upload/20241204/1733292192_72788_WhlH.webp)  
*原文*  
![翻译器 (Translator)-第2张图片](https://i.mcmod.cn/editor/upload/20241204/1733292211_72788_yuHd.webp)  
*翻译后*  
![翻译器 (Translator)-第3张图片](https://i.mcmod.cn/editor/upload/20241204/1733292244_72788_MeMg.webp)  
*屏幕识别后*  
![翻译器 (Translator)-第4张图片](https://i.mcmod.cn/editor/upload/20241204/1733292783_72788_WYVs.webp)  
*物品提示框*  
![翻译器 (Translator)-第5张图片](https://i.mcmod.cn/editor/upload/20241204/1733292275_72788_pRqL.webp)  
*书本*  
![翻译器 (Translator)-第6张图片](https://i.mcmod.cn/editor/upload/20241204/1733292327_72788_LvtC.webp)

---

## 特别提醒
界面翻译选项可用于翻译其他模组的屏幕界面，但是可能会引发崩溃。

## TODO
