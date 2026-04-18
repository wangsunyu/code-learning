# day-89 示例：AIDL 三层模式

## 文件结构

```
examples/
├── AidlThreeLayerApp.java        # 主程序入口
├── aidl/
│   └── ITtsService.java          # 模拟 AIDL 接口（Layer 1）
├── base/
│   └── TtsServiceStub.java       # 基础 Stub 实现（Layer 2）
└── impl/
    ├── TtsServiceImpl.java       # 业务实现（Layer 3）
    └── TtsEngine.java            # TTS 引擎模拟
```

## 编译与运行

```bash
cd examples
javac -d . AidlThreeLayerApp.java aidl/*.java base/*.java impl/*.java
java AidlThreeLayerApp
```

## 预期输出

```
=== AIDL 三层模式演示 ===

--- 场景 1：开始播报 ---
[TtsEngine] 引擎初始化完成
[TtsServiceStub] 播报前准备: 正在为您导航去天安门
[TtsEngine] 引擎播报: 正在为您导航去天安门
[TtsServiceStub] 播报后清理

--- 场景 2：停止播报 ---
[TtsEngine] 引擎停止

=== 三层模式总结 ===
Layer 1 (aidl): 定义 ITtsService 接口
Layer 2 (base):  TtsServiceStub 提供模板方法和通用逻辑
Layer 3 (impl):  TtsServiceImpl 实现真正的 TTS 引擎调用
Client 只依赖 Layer 1，不感知 Layer 2/3 的存在
```
