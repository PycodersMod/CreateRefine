# Create: Refine

为 Create（机械动力）加工流程提供可配置的装备精炼系统。

## 支持目标

| Loader | Minecraft | 工程目录 |
|---|---|---|
| Forge | 1.20.1 | [forge/1.20.1](forge/1.20.1/) |

## 项目方向

- 每条精炼配方通过 Minecraft 物品标签限定输入类别，例如枪械和近战武器使用不同标签。
- 成功概率和条件失败概率分别使用 `(初始概率, 变化内容)` 二元组；变化内容是数组时按离散增量计算，是函数表达式时按连续增量计算。
- 先抽取成功概率 `p`，仅在未成功时使用条件失败概率 `q` 分配“未命中”和“失败”。CR 的大成功率 `c`、毁坏率 `d` 为固定条件概率。
- 所有平衡数值由 `config/create_refine.json` 配置，不在算法中写死。
- 装备适配器必须在扣费、抽概率和修改加工历史之前，确认目标物品确实支持该属性。

当前工程处于开发阶段；尚未完成 Create 机器加工、真实装备 NBT、多人游戏及发布验收。

## 依赖与构建

目标环境为 Minecraft 1.20.1、Forge 47.x、Create 6.0.8、Java 17。依赖 Mod 不随仓库分发。

在 `forge/1.20.1/` 目录运行：

```sh
./gradlew clean build
```

Windows PowerShell：

```powershell
.\gradlew.bat clean build
```

## 许可

本项目使用 MIT License。第三方 Mod 仍按各自上游许可分发。
