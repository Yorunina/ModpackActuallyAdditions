# KubeJS 坐标和范围查询

`MAAPos` 和 `EntityQuery` 是 MAA 注册的脚本全局对象。更新 MAA 及启动脚本后须完整重启。不要修改 Minecraft 对象的原型，也不必根据 `typeof pos.x` 猜类型。

## 坐标

```js
function offsetUp(pos, height) {
    const p = MAAPos.xyz(pos)
    return new Vec3d(p.x, p.y + height, p.z)
}
```

`pos` 可传 `BlockPos`、`Vec3i`、`Vec3d`、实体或 `MAAPos.xyz` 的返回值。实体按当前位置取值，不是眼睛坐标。`xyz` 返回只读快照，不是能跟随实体移动的引用。不要传普通 JS 对象或数组。

| 接口 | 用途 | 输入 `new Vec3d(-1.1, 2.9, -0.1)` 的结果 |
|---|---|---|
| `MAAPos.xyz(pos)` | 统一读 `.x/.y/.z` 数值，不改变精度 | `(-1.1, 2.9, -0.1)` |
| `MAAPos.vec(pos)` | 原生向量；整数坐标不加偏移 | `(-1.1, 2.9, -0.1)` |
| `MAAPos.block(pos)` | 所在方块，三个分量向下取整 | `(-2, 2, -1)` |
| `MAAPos.center(pos)` | 所在方块的中心向量 | `(-1.5, 2.5, -0.5)` |

`MAAPos.vec` 和 `MAAPos.block` 返回原生对象，各自的 `.x()` 与 `.x` 约定不变。原主包的 `ConvertVec3d2BlockPos` 为兼容已有脚本仍向零截断；上述输入会得到 `(-1, 2, 0)`。新代码要定位方块时请用 `MAAPos.block`。

## 查询

```js
const pos = player.position()
const players = EntityQuery.players(level, pos, 16)
const champions = EntityQuery.living(level, pos, 16, NBTFilter.notEmpty('champion'))
const nearest = EntityQuery.nearestItem(level, pos, 16)
if (nearest != null) NavigateWithDegrade(mob, nearest.position(), 1)
```

- `entities`、`living`、`players`、`items` 接受 `(level, pos, radius[, nbt])`，返回 Java List。用 `.forEach(...)`、`.size()`、`.isEmpty()`。`living` 和 `players` 仅选存活目标，常规范围查询排除旁观者。过滤器匹配 KubeJS `persistentData`，见 [NBTFilter](kubejs-entity-tick.md)。
- `nonPlayers(level, pos, radius)` 选存活的非玩家生物；`monsters(level, pos, radius)` 额外要求 KubeJS 的 `isMonster()`；`livingExcept(level, pos, radius, first[, second])` 按实体身份排除一个或两个目标。它们不接收 NBT 条件。
- `firstItem(level, pos, radius, filter)` 按原顺序取首个掉落物，不按距离排序。`filter` 传物品栈时只比物品种类，不比数量和标签；传 `null` 时不限种类。没有命中则返回 `null`。
- `nearest`、`nearestLiving`、`nearestItem` 使用 `(level, pos, radius[, nbt])`，返回单个目标或 `null`。距离相同保留先遇到的目标。`nearestPlayer(level, pos, radius)` 直接沿用原版最近玩家规则和传入的原始坐标，不接受 NBT 条件。
- `tamed(level, owner, radius)` 从主人的方块坐标查找，按 `OwnableEntity.getOwner()` 匹配。当前整合包的模块化傀儡也实现了该接口。
- 球形查询包含半径边界。为了复现旧脚本，传 `BlockPos` 时按整数坐标建候选盒，按方块中心测距；传 `Vec3d`、实体或 `xyz` 快照时两步都按精确坐标。不要先把方块坐标转为快照再查询，除非要改变测距原点。希望两步都用方块中心时显式传 `MAAPos.center(pos)`。
- 需要脚本条件或 JS 数组时用主包的 `GetLivingWithinRadius(level, pos, radius, (level, e) => ...)`、`GetEntityWithinRadius` 等。`GetItemEntityWithinRadius` 仍返回 Java List。`GetNearestEntity` 的 JS 条件仍按候选盒顺序执行，保留旧回调语义。旧版 `...Vec3d` 名称是别名，查询、导航和 `SpawnLootAtLocation` 不再需要按坐标类型选择函数。
