# Create: Refine

为 Create（机械动力）加工流程提供可配置的装备精炼系统。CR 是 Create Probability Tuning（CPT）的附属 Mod；CPT 负责共享概率曲线与加工次数历史，CR 负责装备精炼配方、属性效果和 CR 专属失败处理。

## 支持目标

| Loader | Minecraft | 工程目录 |
|---|---|---|
| Forge | 1.20.1 | [forge/1.20.1](forge/1.20.1/) |

## 配方与概率

- 每条精炼配方通过 Minecraft 物品标签限定输入类别，例如枪械和近战武器使用不同标签。
- 默认 `create_refine:firearms` 标签通过可选项匹配 TaCZ 的通用枪械物品；`create_refine:melee_weapons_and_tools` 汇总原版武器和工具标签。整合包作者可用数据包扩展分类。
- CR JSON 为每条精炼配方保存成功概率和条件失败概率二元组；曲线由 CPT 的 `ProbabilityCurve` 计算，加工次数由 CPT 的 `ProcessData` 保存。
- CPT 的 `SUCCESS` 映射到 CR 的普通成功或大成功，`MISS` 继续保留物品并累计 CPT 加工次数，`FAILURE` 交给 CR 配置的 `failure_handler` 处理。
- CR 默认注册 `create_refine:refinement_failure`：失败时按配方中的 `d` 和 `destruction.type` 决定毁坏；未毁坏时应用 `failure_numeric` / `failure_traits`，先结算每次加工的普通 `fee`，再追加仅失败时扣除的 `failure_fee`。未配置处理器时 CPT 继续使用默认消耗输入行为。
- 大成功率 `c`、条件毁坏率 `d`、属性效果与普通手续费仍由 CR 配方 JSON 配置；失败概率的计算曲线和次数历史不再由 CR 自己实现。
- 装备适配器必须在扣费、抽概率和修改加工历史之前，确认目标物品确实支持该属性。
- `failure_fee` 可省略或设为空数组；需要额外失败磨损时，使用与 `fee` 相同的条目格式，例如 `[{"type":"durability","mode":"flat","value":100}]`。该费用与普通 `fee` 叠加，只在失败结果保留装备时结算。

当前工程仍处于开发和本地验收阶段。单步机械压机的世界物品与传送带入口有源码接入；盆式加工、其他机器路线、真实装备属性适配及游戏内验收仍未完成。

## 依赖与构建

目标环境为 Minecraft 1.20.1、Forge 47.x、Create 6.0.8、Java 17。运行时必须安装 CPT 1.x；CR 当前针对 CPT 1.0.0 编译，Forge 依赖范围限制为 `[1.0.0,2.0.0)`，且不把 CPT 类打包进自身 JAR。

先构建 CPT，默认要求两个仓库为同级目录：

```sh
cd ../CreateProbabilityTuning/forge/1.20.1
./gradlew build
cd ../../../CreateRefine/forge/1.20.1
./gradlew clean build
```

Windows PowerShell：

```powershell
cd ..\CreateProbabilityTuning\forge\1.20.1
.\gradlew.bat build
cd ..\..\..\CreateRefine\forge\1.20.1
.\gradlew.bat clean build
```

如果 CPT 仓库不在默认同级目录，给 CR 构建传入 CPT JAR 路径：

```sh
./gradlew clean build -Pcpt_jar=/absolute/path/to/createprobabilitytuning-1.0.0.jar
```

Windows PowerShell 示例：

```powershell
.\gradlew.bat clean build -Pcpt_jar="D:\path\to\createprobabilitytuning-1.0.0.jar"
```

## 许可

本项目使用 MIT License。第三方 Mod 仍按各自上游许可分发。
