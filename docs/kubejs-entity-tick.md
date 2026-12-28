# 服务端生物周期事件与 NBTFilter

`MAAEvents.entityTick(20, handler)` 按每个生物自己的年龄分发。只对部分生物执行时传 `{ interval, nbt }`，间隔必须是正整数。先检查间隔，后在 Java 中匹配 `entity.persistentData`（KubeJS 的持久化数据，不是 Forge 数据或完整存档）。回调可用 `event.entity` 和 `event.nativeEvent`。

```js
const active = NBTFilter.and(
    NBTFilter.eq('hunt.active', true),
    NBTFilter.not(NBTFilter.exists('hunt.pausedAt'))
)
MAAEvents.entityTick({ interval: 20, nbt: active }, event => {
    const entity = event.entity
})
```

- `exists(path)`：字段存在，空字符串、空列表、空复合标签也算存在。
- `notEmpty(path)`：非空字符串、列表、数组或复合标签。数值、布尔值不按容器处理。
- `eq(path, value)`：字符串、数字或布尔值相等。不会把数字字符串当数字，布尔值对应 NBT 字节 0/1。缺失字段不等于 `false`。
- `anyKey(path, keys)`：目标复合标签中存在数组所列的任一直接子键；空数组不匹配。注册时复制键名，修改原数组不会改变过滤器。
- `and(a, b, ...)`、`or(a, b, ...)`、`not(a)`：按顺序短路。`not` 取反整个结果，因而会匹配原条件因字段缺失而失败的情况。

路径只支持用点分隔的复合标签键，不支持数组下标和通配符。可以用 `filter.matches(compound)` 直接检查给定的 NBT 数据。

主包精英怪用 `NBTFilter.anyKey('champion', ChampionTickKeys)`。在 `champion_tick.js`（优先级 -1000）执行前完成 `RegistryChampionStrategy`，重载服务端脚本时重新生成周期词缀清单。原有 `{ interval: 20, tag: 'champion' }` 若只需保持旧匹配范围，改为 `{ interval: 20, nbt: NBTFilter.notEmpty('champion') }` 并保证该字段为复合标签。
