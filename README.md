# 问心 Android

“问心”是一个原生 Android 专业六爻排盘客户端。当前版本采用京房八宫纳甲 / 文王六爻口径，提供可审计随机源、真太阳时、确定性专业排盘、完整经典文本、AgentLLM `c-iching` 解读和本地历史。

## 下载

可从 [GitHub Releases](https://github.com/stelee410/wenyi-android/releases/latest) 下载最新可安装 APK。

## 构建

项目使用系统 Gradle，要求 Android SDK 35 和 JDK 17+：

```bash
gradle :app:testDebugUnitTest :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n cn.wenyi.iching/.MainActivity
```

Debug APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

## Xiaomi MIX Flip 外屏

应用已声明小米 Flip 外屏启动、尺寸变化和折叠连续性支持，并针对约 `809 x 1392 px` 的外屏应用区提供窄屏单列布局。开发调试时如设备的云控名单尚未刷新，可临时执行：

```bash
adb shell wm dump -setForceDisplayCompatMode cn.wenyi.iching allowstart
```

该调试策略在手机重启后失效；正式安装包通过 Manifest 中的 `miui.continuity.policy=5` 持久声明外屏支持。

## 实现原则

- 自动模式优先从 QRandom 取得 18 个量子随机字节；失败后只使用 StrongBox KeyMint 硬件 RNG。两者都不可用时显示用户指绘熵面板，不使用 `SecureRandom` 生成卦象。
- 用户可以主动选择“指绘起卦”，跳过量子与硬件随机；轨迹、时序和压力采样经 SHA-256 提取，记录明确标记为“用户指绘熵”。
- 六爻数据在动画前一次性确定，数组顺序固定为初爻到上爻。
- 首页可以选择“快速解卦”或“专业排盘”。快速模式不生成纳甲排盘，只向 Agent 提供卦象、动爻与经典经文；专业模式生成完整排盘，并通过“本地结构化规则 → 低置信度 AgentLLM 封闭分类 → 客户端确定性映射”推荐用神。仍有歧义时必须由用户确认后才能专业解读。
- Agent 解卦等待页使用原始透明吉祥物图片：身体做明显的上下浮动、左右摇摆和呼吸缩放，双眼高光独立往返巡视；离开页面时动画立即取消。
- `ProfessionalPlateEngine` 确定性计算八宫、纳甲、六亲、世应、六神、月建、日辰、旬空、月破、日冲、五行旺衰和可解释用神候选；用神不明现时定位八纯宫伏神与对应飞神。
- `CalendarContext` 使用 `lunar-java 1.7.7` 的精确节气边界，并以 GPS 经度和 NOAA 均时差公式计算真太阳时；没有经度时明确显示未校正。
- 经典页内置 64 条卦辞、384 条爻辞、64 条大象和 384 条小象，来源与许可在页面和 APK 资产中标注。
- 记录立即保存在本机，重启后可从“记录”打开。
- 未配置 AgentLLM 时，解卦按钮会提示用户输入 API Key；Key 使用 Android Keystore 加密保存。客户端调用 `https://agentllm.linkyun.co/v1/chat/completions`，默认模型为 `c-iching`。低置信度问意辅助只发送问题文字和本地分类，不发送卦象、排盘或位置；专业解读发送结构化排盘和经典文本，并在上传前移除精确经度；快速模式不发送或补算专业排盘字段。
- GPS 权限用于显示真实位置与时间上下文；精确位置不上传，拒绝权限不影响起卦。
- 应用内置 Noto Sans SC 与标题用 Noto Serif SC 子集，字体许可见 APK 内 `assets/licenses/OFL-Noto.txt`。

完整规则口径见 [`docs/rule-engine.md`](docs/rule-engine.md)。

## 仍需服务端/产品输入的生产项

登录、云同步、支付额度和 PDF 导出仍需后续产品与服务端协议支持。

## 测试

`DivinationEngineTest` 覆盖 64 卦全量编码、动爻变化、静卦、外部随机字节映射和快速/专业历史兼容；`ProfessionalPlateEngineTest` 覆盖乾宫八阶段世应、纳甲六亲、节气干支、旬空、六神、真太阳时、用神与伏神定位；`QuestionIntentTest` 覆盖口语问意、封闭 Schema、证据落地和 LLM 越权拦截；`AgentLlmClientTest` 验证快速模式不会向 Agent 提供专业排盘；`AgentResponseFormatterTest` 覆盖 Agent 嵌套 JSON 的中文卡片格式化。测试报告生成在 `app/build/reports/tests/testDebugUnitTest/index.html`。
