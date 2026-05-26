# Core 翻译核心模块

## 架构设计

```
┌─────────────────────────────────────────────┐
│              外部调用入口                      │
│     TranslatorConfig.loadConfig(json)        │
└─────────────────┬───────────────────────────┘
                  │ 解析JSON，创建Translator实例
                  ▼
┌─────────────────────────────────────────────┐
│            TranslatorManager                 │
│  管理所有翻译器实例，工厂模式创建翻译器         │
│  提供 reinitialize() 热重启能力               │
└─────────────────┬───────────────────────────┘
                  │ 注入翻译器列表
                  ▼
┌─────────────────────────────────────────────┐
│            TranslateService                  │
│  统一翻译入口，内置：                          │
│  ├─ 缓存 (ResultCache)                       │
│  ├─ 熔断 (ErrorFuse)                         │
│  ├─ 请求合并 (PendingTasks)                   │
│  ├─ 令牌桶限流 (TokenBucket)                  │
│  └─ 数字脱水/还原 (Mask/Restore)              │
└─────────────────┬───────────────────────────┘
                  │ 调度到具体翻译器
                  ▼
┌─────────────────────────────────────────────┐
│              Translator (基类)                │
│  ├─ BaiduTranslator   → 百度翻译API          │
│  └─ YouDaoTranslator  → 有道翻译API          │
└─────────────────────────────────────────────┘
```

## 核心设计思想

### 1. JSON配置驱动
提供一个统一的JSON配置入口，调用配置方法后自动调整翻译配置。

### 2. 多实例支持
同一个翻译提供商（如百度翻译）可以通过不同的 `appId`/`appKey` 创建多个实例，实现负载均衡和故障切换。

### 3. 热重启
JSON配置更新后，翻译服务自动重启令牌池，无需重启整个应用。

## JSON配置格式

```json
{
  "from": "auto",
  "to": "zh_cn",
  "format": "none",
  "translators": [
    {
      "type": "baidu",
      "appId": "your_baidu_appid_1",
      "appKey": "your_baidu_appkey_1",
      "qps": 5,
      "enabled": true
    },
    {
      "type": "baidu",
      "appId": "your_baidu_appid_2",
      "appKey": "your_baidu_appkey_2",
      "qps": 1,
      "enabled": true
    },
    {
      "type": "youdao",
      "appId": "your_youdao_appid",
      "appKey": "your_youdao_appkey",
      "qps": 3,
      "enabled": false
    }
  ]
}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| `from` | string | 源语言，如 `auto`、`en_us`、`zh_cn` |
| `to` | string | 目标语言，如 `zh_cn`、`en_us` |
| `format` | string | 聊天格式，如 `none`、`normal`、`hypixel` |
| `translators` | array | 翻译器实例列表 |
| `translators[].type` | string | 翻译器类型：`baidu` / `youdao` |
| `translators[].appId` | string | API的AppId |
| `translators[].appKey` | string | API的AppKey |
| `translators[].qps` | int | 每秒请求数限制，默认1 |
| `translators[].enabled` | bool | 是否启用，默认true |

## 翻译流程

### 调用入口
```java
// 1. 加载配置（自动重启服务）
TranslatorConfig.loadConfig(jsonString);

// 2. 统一翻译入口
CompletableFuture<String> future = TranslateService.translate("Hello world", "chat");
```

### 内部处理流程
```
translate(text, source)
  ├─ 1. 不可翻译检查 (空白/纯数字/已是目标语言)
  │    └─ 跳过 → 返回原文
  ├─ 2. 缓存命中检查
  │    └─ 命中 → 返回缓存结果
  ├─ 3. 熔断检查 (ErrorFuse)
  │    └─ 已熔断 → 返回失败
  ├─ 4. 数字脱水 (包含数字时)
  │    └─ 提取数字→翻译模板→还原数字
  ├─ 5. 请求合并 (PendingTasks)
  │    └─ 相同请求只发一次
  └─ 6. 令牌桶调度
       ├─ 从令牌池获取翻译器
       ├─ 执行翻译
       └─ 延时归还令牌（QPS控制）
```

### 故障处理
- **熔断**: 翻译失败后，该文本在2秒内不会重试
- **故障切换**: 令牌池中任意翻译器失败，自然由其他翻译器接管
- **缓存**: 翻译成功后缓存结果，避免重复请求

## 已移除的废弃模块
- `LLMManager` - 大模型管理器（已废弃）
- `BingTranslator` - 必应翻译（已废弃，API不可用）
- `LLMTranslator` - 大模型翻译器（已废弃）
