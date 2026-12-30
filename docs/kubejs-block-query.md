# KubeJS 服务端方块查询

`BlockQuery` 在 Java 内遍历并测试方块，只有匹配时才调用脚本。查询同步完成，不会把世界读取移到其他线程。修改 MAA 后请完整重启。

```js
const ore = BlockFilter.tag('forge:ores')
const pos = BlockQuery.nearest(level, player, 8, ore)
const hasChest = BlockQuery.exists(level, player, [6, 2, 6], BlockFilter.id('minecraft:chest'))
const crops = BlockFilter.and(BlockFilter.tag('minecraft:crops'), BlockFilter.bonemealable())
const total = BlockQuery.count(level, player, [4, 1, 4], crops)
```

下表前三个参数分别是服务端世界、中心坐标和各轴半径。搜索边界以 `MAAPos.block` 取得的方块为中心，负小数向下取整。半径 `r` 等价于 `[r, r, r]`，每轴为 0 到 512 的整数。范围是含两端的长方体，不是球；上限并不代表适宜的搜索规模，尤其不要把大体积扫描放在每刻事件里。

| 方法（省略前三个参数） | 顺序及结果 |
|---|---|
| `forEach(filter, [limit,] callback)` | 按 `BlockPos.withinManhattan` 的曼哈顿距离顺序遍历，不是按直线距离排序，返回命中数。上限只限制命中数，非正数立即返回。 |
| `forEachBox(filter, callback)` | 按 X 外层、Y 中层、Z 内层的递增顺序逐格处理，返回命中数。 |
| `exists(filter)` | 首个命中即返回 `true`，否则为 `false`。 |
| `count(filter)` | 只计数，不创建结果列表。 |
| `nearest(filter)` | 比较三维直线距离，返回最近的 `BlockPos`，没有命中则返回 `null`。 |
| `forEachIncludingUnloaded(filter, limit, callback)` | 仅用于明确允许读取未加载区块的场景。与探知胃袋旧版一致，直接读取方块，可能加载区块。 |

表内除最后一项外只主动读取已加载区块。全部跳过世界构建高度外的位置。回调接收 `(pos, state)`；坐标是不可变副本，状态取自本次命中。先处理当前格再读取下一格，回调修改相邻方块会影响后续结果。不要在回调外保存状态后再当作最新值使用。

## 最近目标、方向和逐圈处理

`forEachRing(level, center, radius, filter, callback)` 只在中心所在的水平面搜索已加载区块。顺序为中心、外圈、再向外一圈；同一圈的 X 和 Z 沿用 `0, +1, -1, +2, -2, ...` 的交错顺序，角落不重复。木灵灵质在调用前单独对 Y 向上取整。收获分支用 `supportsBonemeal()` 判断是否支持催熟，不把它误作已经检查通过的 `bonemealable()`。收获资格依据催熟前的状态，同次长成不立即收获。

`nearest(level, center, radius, filter)` 与 `nearestForMob(mob, radius, filter)` 都按起点到目标方块中心的三维直线距离选最近目标，不优先同层，也不是寻路距离。传方块坐标时以方块中心为起点；向量、实体和坐标快照使用精确坐标，移动到同一格内的不同位置也可能改变结果。等距时保留曼哈顿遍历先遇到的目标。没有命中返回 `null`。

`nearestForMob` 在筛选前排除生物活动范围外的位置，保留孵化腔可读取未加载区块的规则。孵化腔的 `[6, 2, 6]` 表示在 X、Z 各 ±6、Y ±2 的范围内查找目标方块，产出点在该方块上方。冷却和掉落仍由脚本控制。

```js
const machines = BlockFilter.ids(['minecraft:hopper', 'create:belt'])
const target = BlockQuery.nearestForMob(mob, [6, 2, 6], machines)
const front = BlockFilter.and(machines, BlockFilter.inFrontOf(mob, 6, 2))
const nearestAhead = BlockQuery.nearestForMob(mob, [6, 2, 6], front)
```

`inFrontOf` 使用创建过滤器时的所在方块与水平朝向。前向距离含 0 和最大深度，左右各取指定半宽，高度由查询决定。移动或转向后重新创建过滤器。列出目标时与 `forEach` 组合，不要用遍历首项代替最近查询。

`BlockFilter.excluding(pos)` 排除指定方块，不占命中上限。Tetra 方块探知用它跳过破坏点；探知胃袋不跳过中心。

`BlockFilter.id`、`ids` 按注册名匹配，列表去重、忽略不存在的注册名。`tag` 使用不带 `#` 的方块标签名。`property('age', '7')` 按方块状态属性的序列化值匹配；缺少属性或值不合法时不命中。`isAir()`、`hasBlockEntity()` 分别检查空气和方块状态是否带方块实体。`and`、`or`、`not` 支持组合并短路。

```js
const targets = BlockFilter.and(BlockFilter.ids(revealBlockList), BlockFilter.not(BlockFilter.isAir()))
BlockQuery.forEachIncludingUnloaded(level, player.blockPosition(), [16, 32, 16], targets, 64, (pos, state) => {
    // 按顺序处理高亮和掉落
})

BlockQuery.forEachBox(level, player.blockPosition(), [radius, 1, radius], BlockFilter.bonemealable(), (pos, state) => {
    TryBonemeal(level, pos, player, 'minecraft:happy_villager', true, state)
})
```

`bonemealable()` 只检查方块是否支持骨粉且当前可以被催熟，不做成功率判定、不施肥。主包 `TryBonemeal` 的可选末参仅供该筛选器的同步命中回调使用；应用骨粉仍走原物品钩子，粒子只在成功时生成。其他调用方省略末参，沿用原来的检查和自然生长路径。
