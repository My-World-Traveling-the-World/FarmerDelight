# 农夫乐事-次时代（harvestkit）

休闲农场厨房模组，目标版本为 Minecraft 1.21.1 + Fabric。Java 源码按领域分包：`core`、`crop`、`processing`、`cooking`、`compatibility`。

下文按当前仓库中的类型整理继承 / 实现关系，并用汉语说明每个类型做什么。`abstract` 表示抽象基类，具体设备不得直接实例化基类。

---

## 1. 入口

| 类型 | 关系 | 说明 |
|---|---|---|
| `HarvestKit` | `implements ModInitializer` | 公共初始化入口。加载配置并依次注册方块、物品、作物目录、方块实体、配方、界面、创造栏、进度条件和网络。 |
| `HarvestKitClient` | `implements ClientModInitializer` | 客户端入口。绑定烹饪界面，并把作物方块设为镂空渲染。 |
| `HarvestKitDataGenerator` | `implements DataGeneratorEntrypoint` | 数据生成入口。当前创建各生成器实例，尚未把它们挂到 Fabric 数据提供器。 |

---

## 2. 继承与实现总览

Minecraft / Fabric 自带类型写在箭头左侧，本模组类型写在右侧。

### 2.1 加工方块

```mermaid
classDiagram
    Block <|-- BlockWithEntity
    BlockWithEntity <|-- BaseProcessingBlock
    BaseProcessingBlock <|-- HeatProcessingBlock
    HeatProcessingBlock <|-- HearthMountedBlock
    HeatProcessingBlock <|-- BakingOvenBlock
    BaseProcessingBlock <|-- DryingRackBlock
    BaseProcessingBlock <|-- PressBarrelBlock
    BaseProcessingBlock <|-- FermentationBarrelBlock
    BaseProcessingBlock <|-- AgingBarrelBlock
    HearthMountedBlock <|-- WokBlock
    HearthMountedBlock <|-- StewPotBlock
    HearthMountedBlock <|-- SteamerBlock
    HearthMountedBlock <|-- GrillBlock
    Block <|-- HearthBlock
```

灶台 `HearthBlock` 直接继承原版 `Block`，只负责供热。被动加工设备继承 `BaseProcessingBlock`。加热烹饪设备走 `HeatProcessingBlock`：烘焙炉自带炉膛；炒锅、炖锅、蒸架、烧烤架还必须放在灶台上。

### 2.2 加工方块实体

```mermaid
classDiagram
    BlockEntity <|-- BaseProcessingBlockEntity
    BaseProcessingBlockEntity <|-- TimedRecipeBlockEntity
    TimedRecipeBlockEntity <|-- PassiveProcessingBlockEntity
    TimedRecipeBlockEntity <|-- HeatProcessingBlockEntity
    PassiveProcessingBlockEntity <|-- DryingRackBlockEntity
    PassiveProcessingBlockEntity <|-- PressBarrelBlockEntity
    PassiveProcessingBlockEntity <|-- FermentationBarrelBlockEntity
    PassiveProcessingBlockEntity <|-- AgingBarrelBlockEntity
    HeatProcessingBlockEntity <|-- WokBlockEntity
    HeatProcessingBlockEntity <|-- StewPotBlockEntity
    HeatProcessingBlockEntity <|-- SteamerBlockEntity
    HeatProcessingBlockEntity <|-- GrillBlockEntity
    HeatProcessingBlockEntity <|-- BakingOvenBlockEntity
    SimpleInventory <|-- ProcessingInventory
```

物品栏、进度、存档和 tick 由方块实体基类统一处理。风干架、压榨桶、发酵桶、陈化桶走被动加工；五种烹饪设备走加热加工。

### 2.3 作物、配方与界面

```mermaid
classDiagram
    CropBlock <|-- HarvestKitCropBlock

    Recipe <|-- HarvestRecipe
    HarvestRecipe <|.. SimpleProcessingRecipe
    HarvestRecipe <|.. CookingRecipe

    RecipeInput <|.. HarvestRecipeInput
    HarvestRecipeInput <|-- CookingRecipeInput

    RecipeSerializer <|.. SimpleProcessingRecipeSerializer
    RecipeSerializer <|.. CookingRecipeSerializer

    ScreenHandler <|-- CookingMenu
    HandledScreen <|-- CookingScreen
```

`HarvestRecipe` 是本模组配方的公共接口。预处理配方和烹饪配方都实现它。烹饪输入在通用加工输入上多带一个站点字段。

### 2.4 无自定义父类的类型

下列类型不继承本模组或原版业务基类，只作为 `record`、`enum` 或普通工具类存在：

- `record`：`SizedIngredient`、`CropDefinition`、`SeasoningRule`、`ProcessingProgressPayload`
- `enum`：`ProcessingKind`、`CookingStation`、`CropCategory`
- 普通类：各类注册表、配置、数据生成器、网络入口、兼容占位，以及 `ProcessingProgress`、`RecipeInputFactory`、`RecipeMatchUtil`

---

## 3. 加工模块 `processing`

### 3.1 基类 `processing.base`

| 类型 | 关系 | 说明 |
|---|---|---|
| `BaseProcessingBlock` | `abstract`，继承原版 `BlockWithEntity` | 加工方块公共逻辑：创建方块实体、服务端 ticker、右键占位、破坏时掉落物品栏，工作状态使用原版 `lit`。 |
| `HeatProcessingBlock` | `abstract`，继承 `BaseProcessingBlock` | 加热加工方块。默认检查下方热源；自带热源的设备可覆盖 `requiresExternalHeat()`。 |
| `BaseProcessingBlockEntity` | `abstract`，继承原版 `BlockEntity` | 加工方块实体公共逻辑：物品栏、进度、NBT、掉落、比较器与服务端 tick。默认找不到配方，由具体设备查询。 |
| `TimedRecipeBlockEntity` | `abstract`，继承 `BaseProcessingBlockEntity` | 强调“匹配配方 → 计时 → 完成”。提供配方时长读取和当前配方是否仍匹配。 |
| `PassiveProcessingBlockEntity` | `abstract`，继承 `TimedRecipeBlockEntity` | 被动加工实体。不需要热源；子类可要求露天或通风。 |
| `HeatProcessingBlockEntity` | `abstract`，继承 `TimedRecipeBlockEntity` | 加热加工实体。没有热源时暂停进度，并按是否在加工更新 `lit`。 |
| `ProcessingInventory` | 继承原版 `SimpleInventory` | 加工设备物品栏。约定末槽为输出槽，并判断产物能否放入。 |
| `ProcessingProgress` | 无继承 | 保存当前 tick 与总时长，支持开始、推进、重置和从存档恢复。 |

`BaseProcessingBlockEntity` 内部还有私有辅助类 `ItemStackMerger`，只负责把产物合并进输出槽。

### 3.2 被动加工设备

| 类型 | 关系 | 说明 |
|---|---|---|
| `DryingRackBlock` | 继承 `BaseProcessingBlock` | 风干架方块。被动把生鲜加工成干货。 |
| `DryingRackBlockEntity` | 继承 `PassiveProcessingBlockEntity` | 风干架实体。要求露天，按烘干配方计时。 |
| `PressBarrelBlock` | 继承 `BaseProcessingBlock` | 压榨桶方块。把油料或水果加工成植物油、果汁或果浆。 |
| `PressBarrelBlockEntity` | 继承 `PassiveProcessingBlockEntity` | 压榨桶实体。 |
| `FermentationBarrelBlock` | 继承 `BaseProcessingBlock` | 发酵桶方块。同时承担腌菜与果酒发酵。 |
| `FermentationBarrelBlockEntity` | 继承 `PassiveProcessingBlockEntity` | 发酵桶实体。 |
| `AgingBarrelBlock` | 继承 `BaseProcessingBlock` | 陈化木桶方块。按陈化配方把新酒加工成成品酒。 |
| `AgingBarrelBlockEntity` | 继承 `PassiveProcessingBlockEntity` | 陈化木桶实体。 |

### 3.3 配方 `processing.recipe`

| 类型 | 关系 | 说明 |
|---|---|---|
| `HarvestRecipe` | `interface`，继承原版 `Recipe<HarvestRecipeInput>` | 本模组加工配方公共接口。统一加工时间和展示产物，并给出 `craft`、`getResult`、`fits` 的默认实现。 |
| `HarvestRecipeInput` | `implements RecipeInput` | 把设备物品栏快照成只读槽位列表。 |
| `SimpleProcessingRecipe` | `record`，`implements HarvestRecipe` | 轻量加工配方。烘干、压榨、腌制、酿酒、陈化共用，用 `kind` 区分。 |
| `SimpleProcessingRecipeSerializer` | `implements RecipeSerializer<SimpleProcessingRecipe>` | 轻量加工配方序列化器。当前编解码仍是占位。 |
| `SizedIngredient` | `record` | 带数量的原料。补足原版 `Ingredient` 不能表达个数的缺口。 |
| `RecipeInputFactory` | 无继承，工具类 | 从物品栏复制槽位，构造不会改到真实库存的配方输入。 |
| `ProcessingKind` | `enum` | 轻量加工种类：`DRYING` 风干、`PRESSING` 压榨、`PICKLING` 腌制、`BREWING` 酿酒、`AGING` 陈化。 |

---

## 4. 烹饪模块 `cooking`

### 4.1 方块 `cooking.block`

| 类型 | 关系 | 说明 |
|---|---|---|
| `HearthBlock` | 继承原版 `Block` | 灶台。本模组的加热底座，自身不加工配方。用打火石或火焰弹点燃后，才能给上方工作方块供热。 |
| `HearthMountedBlock` | `abstract`，继承 `HeatProcessingBlock` | 只能放在灶台上的工作方块。热源只认下方已点燃的灶台。 |
| `WokBlock` | 继承 `HearthMountedBlock` | 炒锅方块。放在灶台上的快炒设备。 |
| `StewPotBlock` | 继承 `HearthMountedBlock` | 炖锅方块。用于汤、炖菜与杂煲。 |
| `SteamerBlock` | 继承 `HearthMountedBlock` | 蒸架方块。用于蒸蔬菜、根茎与半成品。 |
| `GrillBlock` | 继承 `HearthMountedBlock` | 烧烤架方块。用于烤蔬菜、菌菇与烤串。 |
| `BakingOvenBlock` | 继承 `HeatProcessingBlock` | 烘焙炉方块。用于派、面包与点心。自带炉膛，无需放在灶台上。 |

### 4.2 方块实体 `cooking.entity`

| 类型 | 关系 | 说明 |
|---|---|---|
| `WokBlockEntity` | 继承 `HeatProcessingBlockEntity` | 炒锅实体，站点为 `WOK`。 |
| `StewPotBlockEntity` | 继承 `HeatProcessingBlockEntity` | 炖锅实体，站点为 `STEW_POT`。 |
| `SteamerBlockEntity` | 继承 `HeatProcessingBlockEntity` | 蒸架实体，站点为 `STEAMER`。 |
| `GrillBlockEntity` | 继承 `HeatProcessingBlockEntity` | 烧烤架实体，站点为 `GRILL`。 |
| `BakingOvenBlockEntity` | 继承 `HeatProcessingBlockEntity` | 烘焙炉实体，站点为 `BAKING_OVEN`。 |

### 4.3 配方与菜单

| 类型 | 关系 | 说明 |
|---|---|---|
| `CookingRecipe` | `record`，`implements HarvestRecipe` | 五种烹饪设备共用的配方。通过 `station` 过滤，并带主料、调料、产物、容器返还和时长。 |
| `CookingRecipeInput` | 继承 `HarvestRecipeInput` | 烹饪输入。在通用加工输入上附带当前站点。 |
| `CookingRecipeSerializer` | `implements RecipeSerializer<CookingRecipe>` | 烹饪配方序列化器。当前编解码仍是占位。 |
| `CookingStation` | `enum` | 烹饪站点：炒锅、炖锅、蒸架、烧烤架、烘焙炉。 |
| `SeasoningRule` | `record` | 调料规则。`optional` 为真时，缺少该调料仍可产出基础菜品。 |
| `CookingMenu` | 继承原版 `ScreenHandler` | 烹饪菜单。加热设备共用槽位：前三格输入，末槽输出，再接玩家物品栏。 |
| `CookingScreen` | 继承原版 `HandledScreen<CookingMenu>` | 烹饪界面。当前绘制基础背景，后续再换独立 GUI 贴图。 |

---

## 5. 作物模块 `crop`

| 类型 | 关系 | 说明 |
|---|---|---|
| `HarvestKitCropBlock` | 继承原版 `CropBlock` | 通用作物方块。生长、骨粉、光照、湿度和收获全部沿用原版作物逻辑。种子通过 `Supplier` 延迟解析。 |
| `CropDefinition` | `record` | 一种作物的身份信息：ID、分类、作物方块、种子、果实。 |
| `CropCategory` | `enum` | 作物分类：叶菜、瓜果茄果、根茎、豆科、菌菇、浆果、香料。 |
| `CropCatalog` | 无继承，工具类 | 以 `CropDefinition` 为单一数据源的作物目录，供注册、掉落和数据生成读取。 |
| `ModCrops` | 无继承，注册表 | 为每种作物登记一块作物方块、一种种子和一种果实。生长规则不在这里另写。 |

当前已登记叶菜、瓜果茄果、根茎、豆类和浆果；`CropCategory` 中的菌菇与香料尚未挂到目录。

---

## 6. 核心模块 `core`

### 6.1 注册表 `core.registry`

这些类型都不继承业务基类，只负责把内容写入游戏注册表。

| 类型 | 说明 |
|---|---|
| `ModIdentifier` | 构造 `harvestkit` 命名空间下的资源位置，避免散落硬编码字符串。 |
| `ModBlocks` | 登记风干架、压榨桶、发酵桶、陈化桶、灶台和五种烹饪方块。 |
| `ModItems` | 登记方块物品，以及盐、植物油、果汁、醋、酒瓶。食物属性直接使用原版 `FoodComponent`。 |
| `ModBlockEntities` | 为每个加工方块登记独立的 `BlockEntityType`。灶台没有方块实体。 |
| `ModRecipeTypes` | 登记 `simple_processing` 与 `cooking` 两种配方类型。 |
| `ModRecipeSerializers` | 登记与配方类型对应的序列化器。 |
| `ModScreenHandlers` | 登记烹饪菜单，并在客户端绑定 `CookingScreen`。 |
| `ModCreativeTabs` | 登记创造模式标签页，放入设备、调料、酒类以及作物种子和果实。 |
| `ModCriteria` | 自定义进度条件的占位注册表，当前尚未接入具体触发器。 |

### 6.2 配置、网络、工具与数据生成

| 类型 | 关系 | 说明 |
|---|---|---|
| `HarvestKitConfig` | 无继承 | 模组配置。当前保留陈化开关和并行加工开关，加载仍使用代码默认值。 |
| `ConfigCodec` | 无继承 | 把磁盘配置映射到 `HarvestKitConfig` 的占位编解码器。 |
| `ModNetworking` | 无继承 | 网络注册入口。数据包登记尚未接线。 |
| `ProcessingProgressPayload` | `record` | 加工进度同步包。把服务端进度推给正在查看该方块的客户端。当前尚未实现 `CustomPayload`。 |
| `RecipeMatchUtil` | 无继承，工具类 | 按数量和 `Ingredient` 判断一组输入是否满足配方，顺序无关。 |
| `CropModelGenerator` | 无继承 | 作物模型与方块状态 JSON 生成器，当前仅保留入口。 |
| `CropLootTableGenerator` | 无继承 | 作物战利品表生成器，当前仅保留入口。 |
| `CropRecipeGenerator` | 无继承 | 作物基础配方生成器，例如种子合成，当前仅保留入口。 |
| `CropTagGenerator` | 无继承 | 按作物分类写出标签，当前仅保留入口。 |
| `ProcessingRecipeGenerator` | 无继承 | 预处理与烹饪配方生成器，当前仅保留入口。 |
| `LanguageGenerator` | 无继承 | 中英文本地化键生成器，当前仅保留入口。 |

---

## 7. 兼容模块 `compatibility`

| 类型 | 关系 | 说明 |
|---|---|---|
| `RecipeViewerPlugin` | 无继承 | 配方查看器兼容占位，后续对接 EMI / REI / JEI。 |
| `ModMenuBridge` | 无继承 | ModMenu 兼容占位。`isAvailable()` 当前返回 `false`。 |

---

## 8. 方块与方块实体对照

每种加工方块都有独立方块类和方块实体类，公共流程走基类。

| 方块 | 方块实体 | 加工方式 |
|---|---|---|
| `DryingRackBlock` | `DryingRackBlockEntity` | 被动，需露天 |
| `PressBarrelBlock` | `PressBarrelBlockEntity` | 被动 |
| `FermentationBarrelBlock` | `FermentationBarrelBlockEntity` | 被动 |
| `AgingBarrelBlock` | `AgingBarrelBlockEntity` | 被动 |
| `WokBlock` | `WokBlockEntity` | 加热，放在灶台上 |
| `StewPotBlock` | `StewPotBlockEntity` | 加热，放在灶台上 |
| `SteamerBlock` | `SteamerBlockEntity` | 加热，放在灶台上 |
| `GrillBlock` | `GrillBlockEntity` | 加热，放在灶台上 |
| `BakingOvenBlock` | `BakingOvenBlockEntity` | 加热，自带炉膛 |
| `HearthBlock` | 无 | 只供热，不加工配方 |
| `HarvestKitCropBlock` | 无 | 原版作物生长与收获 |
