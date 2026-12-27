# 超级小爱模型 API（LSPosed 模块）

> 把超级小爱的模型请求切换到你自己的大模型 API —— 支持 OpenAI Chat Completions、Responses 与 Anthropic Messages 协议，保留小爱原生的流式输出、多轮历史与工具调用链路。

---

## 一、这是什么

这是一个独立的 **LSPosed 模块**，只做一件事：**替换超级小爱背后的大模型 API**。

它源自 [MiAIPlus](https://github.com/astoHu1/MiAIPlus) 项目。原项目把「自定义模型 API」「控屏」「MCP」「Eta 桥接」等功能深度交织在一起，本模块把**只属于模型替换的那条链路**完整剥离出来，去掉与其无关的权限、入口和设置页，做成一个轻量、专注的模块。

被移除的只是独立的设置 UI 与无关入口；模型替换所需的 85 个 Java 类**逐行保留**，以保证在小爱上的真实可用性。

---

## 二、功能特性

- **完整协议支持**：OpenAI Chat Completions、Responses、Anthropic Messages，`auto` 模式下自动选择
- **配置档案**：可自定义名称保存整套配置（地址／密钥／模型／协议／档位），随时切换、增删
- **模型列表拉取**：填入服务地址与密钥后一键获取可用模型，点选即填
- **推理档位**：按模型支持的档位选择（default / low / medium / high 等）
- **原生链路保留**：流式输出、多轮上下文、工具调用全部沿用小爱自身实现
- **跟随系统深浅色**：设置页基于 Miuix 官方组件，与 HyperOS 观感一致
- **体积友好**：R8 优化后仅 **2.7 MB**

---

## 三、支持的版本

模块采用**精确版本门禁**，只有版本号与 `versionCode` 同时匹配才会装载 hook，其余版本主动放弃（**不会导致小爱崩溃**，表现为「装了但不生效」）：

| 超级小爱版本 | versionCode |
| --- | --- |
| 8.2.65.4714 | 508002065 |
| 8.2.66.8912 | 508002066 |
| 8.3.30.4420 | 508003030 |
| 8.3.50.9319 | 508003050 |
| **8.4.30.1022** | **508004030** |

> 当前最新适配版本为 **8.4.30.1022（508004030）**。小爱每次 OTA 都会重排混淆类名，模块不靠版本前缀或类存在性猜兼容；版本名与 versionCode 必须同时精确匹配。

---

## 四、安装与使用

### 环境要求

- **LSPosed**：必须是支持 **API 102** 的版本（模块声明 `minApiVersion=102`）
- **系统**：HyperOS 3+（miclaw）
- 需要开启 Zygisk

### 步骤

1. 安装本 APK
2. 打开 **LSPosed → 模块**，找到「小爱模型 API」并启用
3. 作用域保持默认（已内置 `com.miui.voiceassist`，**无需手动勾选**）
4. 打开模块自带的设置页（桌面图标「小爱模型 API」）：
   - 勾选 **用外部模型替换小爱主模型**
   - 填写 **服务地址**、**API 密钥**、**模型名称**
   - **模型协议** 建议先选 `自动（推荐）`
   - **推理档位** 按模型支持情况选择
   - 点 **保存配置**
   - 可先点 **获取模型** 验证地址与密钥是否可用
5. **重启小爱**（或在 LSPosed 中对本模块执行「热重载」）后生效

### 配置档案怎么用

填好一套配置后，在「配置名称」里起个名字，点 **保存为配置**，整套参数就会被存下来。之后：

- 点 **选择配置** 即可在已保存的档案间切换（就地展开列表，选中即生效）
- 点 **删除配置** 移除当前档案

激活某个档案时，它的地址／密钥／模型／协议／档位／开关会写回当前生效配置。

---

## 五、注意事项（重要，请务必看完）

### 1. 修改 API 后，界面仍显示「专家模式」—— 这是正常的

**在 8.3.50.9319 和 8.4.30.1022 上，修改大模型 API 后，小爱界面依然会显示「专家」标签。**

**但请求确实已经走了你配置的模型**，功能完全正常。

这个标签是宿主资源里的固定文案（`string/ai_mode_expert`），与「当前用的是哪个模型」没有绑定关系。由于小爱 UI 层的相关方法在 8.3.50 及 8.4.30 中均未作为模型替换主链路处理，**目前暂未处理这个显示问题**。

一句话：**看到「专家」不用管，实际生效的是你的模型。**

### 2. 其余已知限制（均不影响模型替换）

| 项 | 表现 |
| --- | --- |
| 控屏接管 | `controlApp` 未被 hook（8.3.50 已移出 `UIAgentServiceForOSBot`；8.4.30 仍为非模型可选链路） |
| 原生推理档位浮窗 | 不出现 |
| 语音 `needTts` 覆盖 | 可能不精确 |

诊断日志里的 `unguarded=` 会列出缺失的 UI guard，属预期现象。

### 3. 其他

- 本模块**只改模型 API**，不做控屏、MCP、导航等其它功能
- 配置只写入模块应用私有 `SharedPreferences`，小爱进程通过 `ContentProvider` 跨进程读取，**密钥不会写进小爱的文件**

---

## 六、开发说明

### 由来

本模块基于 [MiAIPlus](https://github.com/astoHu1/MiAIPlus) 修改。原项目的模型替换链路与工具注入、会话路由、推理档位等逻辑深度耦合，因此这里保留了全部相关 Java 类，仅剥离独立的 Kotlin 设置 UI 与无关权限入口。

### 适配过程

仓库当前包含以下适配版本：

- 8.3.50.9319（`508003050`）
- **8.4.30.1022（`508004030`，当前最新）**

8.4.30.1022 的适配借助了：

- **[Eta](https://github.com/Mangi-11/Eta)**：在设备上做逆向分析、类名提取、签名核对与构建验证
- **MT 管理器的 MCP 服务**：直接打开 APK 工作区，检索 dex 结构、读取 smali、交叉引用定位混淆类

适配过程中确认了几个关键点：

- **8.3.50**：OkHttp / Okio 整包重排：`mi2.* → ni2.*`、`fj2.* → gj2.*`（`mi2` 在 8.3.50 已被蓝牙模块占用，不能按包名猜）
- **8.3.50**：记忆摘要 HTTP getter 迁移：`ur.e0 → ur.i0`
- **8.4.30**：OkHttp / Okio 恢复为 `okhttp3.*` / `okio.*`，LLM 客户端和模型配置类重新命名，并将记忆摘要请求迁移到 `com.aios.osbot.memory.claw.common.cloudapiservice.LlmService.u(...)`
- **方法级差异**：`UIAgentServiceForOSBot.controlApp` 已移走、`StandardEditInputView.updateAiModeChip` 签名变化、`qq1.f$a` 类消失 —— 这些非模型链路均按可选阶段处理，不影响模型 API 替换主链路

另外把「非模型链路」的 hook 全部改为**分层容错**：单个组件在 OTA 后改名，不再拖垮整包。

### 设置界面

设置页基于 **[Miuix](https://github.com/compose-miuix-ui/miuix)**（Compose Multiplatform）官方组件实现，直接消费 `top.yukonga.miuix.kmp:miuix-ui` 与 `miuix-preference`：`Scaffold`、`TopAppBar`、`Card`、`SmallTitle`、`SwitchPreference`、`ArrowPreference`、`TextField`、`Button`。形状、配色、排版与动效均由库本身提供。

> 踩坑记录：Miuix 的 `WindowDropdownPreference` / `OverlayDropdownPreference` 在 `Scaffold` 默认 `popupHost` 下会抛 `No NavigationEventDispatcher`（缺少 Compose `NavHost`），因此选择器改为行内展开；`CardDefaults.InsideMargin` 默认为 `0.dp`，卡片内容需显式加内边距。

### 体积优化

开启 R8 后从 29.3 MB 降至 **2.7 MB**。`proguard-rules.pro` 中的 keep 规则不可删 —— LSPosed 按全名加载入口类与 Hook 回调，漏掉任一条都会「装了但不生效」。

---

## 七、致谢

感谢以下项目与工具：

- [**MiAIPlus**](https://github.com/astoHu1/MiAIPlus) —— 本模块的上游，模型替换链路的原始实现
- **[Eta](https://github.com/Mangi-11/Eta)** —— 设备端逆向分析、构建与验证环境
- **[Miuix](https://github.com/compose-miuix-ui/miuix)** —— 设置界面的 UI 组件库
- **MT 管理器** —— 提供 MCP 服务，用于 APK 工作区分析
- **[LSPosed](https://github.com/LSPosed/LSPosed)** —— 框架支持

---

## 八、免责声明

- 本模块仅供**学习与个人使用**，请勿用于商业用途
- 使用前请自行评估风险，**刷机、装模块有风险，请务必备份**
- 因使用本模块导致的任何设备问题、账号问题或数据丢失，作者不承担责任
- 请遵守你所在地区的法律法规及服务提供方的使用条款

---

> 如果这个模块对你有帮助，欢迎在社区反馈使用体验。遇到问题时，附上**小爱版本号**与**模块诊断信息**（`profile` / `phase` / `unguarded`）会更容易定位。
