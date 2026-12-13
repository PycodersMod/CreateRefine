# Create: Refine

为 Create（机械动力）加工流程提供可配置的装备精炼系统。

## 支持目标

| Loader | Minecraft | 工程目录 |
|---|---|---|
| Forge | 1.20.1 | [forge/1.20.1](forge/1.20.1/) |

## 项目方向

每条配方通过 Minecraft 物品标签限定装备类别。成功概率与条件失败概率使用“初始概率 + 变化内容”二元组，变化内容可写为离散数组或连续函数表达式。先抽取成功概率 p，再用条件失败概率 q 分配未成功结果；大成功率 c、毁坏率 d 为固定条件概率。平衡数值放在配置文件中，装备属性由适配器真实验证和修改。

当前工程处于开发阶段，尚未完成 Create 机器加工、真实装备 NBT、多人游戏及发布验收。

目标环境：Minecraft 1.20.1、Forge 47.x、Create 6.0.8、Java 17。依赖 Mod 不随仓库分发。

在 `forge/1.20.1/` 运行 `./gradlew clean build`；Windows PowerShell 使用 `./gradlew.bat clean build`。

本项目使用 MIT License。