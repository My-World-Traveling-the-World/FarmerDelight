# 丰饶 Harvest Kit 开发规则

本文件适用于整个仓库。项目使用 Java 21、Minecraft 1.21.1 和 Fabric。Java 包名为 `farmerdelight`，资源命名空间为 `harvestkit`。

## 按任务选择规范

本地 `skills/` 受 Git 忽略。目录存在时先阅读对应的 `SKILL.md`，其他工作副本可直接按下列规则执行。

- 修改 Java 或 Python 注释时参考 [开发注释规范](skills/dev-comment-conventions/SKILL.md)。
- 编写或审查 Java 时同时参考 [Java 可读性规范](skills/java-readable-conventions/SKILL.md)。
- 绘制或检查像素贴图时参考 [像素画规范](skills/harvestkit-pixel-art/SKILL.md)。先核对资源 ID、尺寸和渲染方式，选一张代表图按原尺寸检查轮廓、明暗和材质，再批量展开。

## 注释与代码

- 中文说明类的职责、协作关系和设计取舍。公开、受保护、包可见的方法、构造器和接口方法写 Javadoc。私有方法涉及算法、兼容规则或特殊副作用时也要说明。
- 每个参数用 `@param` 写明含义、有效范围、单位和空值约定。有返回值时用 `@return` 说明业务含义及特殊值。只用 `@throws` 记录调用方需要处理的异常及触发条件。Python 的 docstring 对应使用 `Args`、`Returns` 和 `Raises`。
- 枚举类型、枚举值和常量分别说明用途。可调数值注明单位和增减影响。分支、循环、提前退出、兜底与偏移计算在语句上方说明原因，避免逐行复述。改实现时同步修正过时注释。
- 类型用 PascalCase，方法和变量用 camelCase，常量用大写下划线并体现单位。注册名、语言键、模型和贴图沿用同一词根，资源路径用 snake_case。
- 入口负责初始化，注册类负责登记，玩法放在对应领域包。公共逻辑不能依赖客户端渲染类。玩法参数沿用已有配置机制，表现常量留在使用处。

## 食物贴图与建模

- 同一食物允许同时保留物品贴图和立体模型。所有可摆放食物都要保留两套资源，新增或重新生成模型时不得删除、覆盖独立图标。
- 物品栏和手持使用二维图标。令 `models/item/<id>.json` 继承 `minecraft:item/generated`，将 `layer0` 指向 `harvestkit:item/<id>`，对应 `textures/item/<id>.png`。
- 摆放到地面后通过 `blockstates/<id>.json` 引用 `models/block/<id>.json` 的立体模型。修改资源或生成脚本后，分别检查图标和摆放模型的引用、材质与朝向。

## 修改与验证

- 先查看工作区差异，保留用户已有修改。只改任务相关文件。纯注释任务保持代码行为、资源和存档格式不变。未经要求不提交、不推送、不升级主要依赖。
- 使用项目 Gradle Wrapper 和 JDK 21。Java 修改可在 Windows 下运行 `.\gradlew.bat compileJava compileGametestJava`。涉及玩法时按改动范围验证 `src/gametest` 中的相关场景。Python 脚本先检查语法，注意生成脚本可能覆盖模型资源。
- 完成前检查 `git diff --check` 和实际差异，说明验证结果及未验证项。
