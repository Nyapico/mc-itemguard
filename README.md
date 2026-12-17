# ItemGuard

カスタムアイテムが**バニラのレシピで素材として消費される**のを止める。

カスタムアイテムはどれも「バニラの素材 ＋ PDC」でできていて、Bukkit のレシピ照合は PDC を見ない。
そのため、めん棒（STICK・バニラレシピ97件）・鍋（IRON_INGOT・32件）・農業の全アイテム（PAPER・10件）・
宝石（IRON_NUGGET・9個で鉄インゴット）などが、そのまま素材として消えていた。

## 干渉しない作り

**止めるのはバニラのレシピ（名前空間が `minecraft`）だけ。**

`CraftingRecipe implements Keyed` なので `getKey().getNamespace()` が取れる。プラグインが
`new NamespacedKey(plugin, "…")` で登録したレシピは名前空間が自分の名前になるため、
料理の器具作成（`cookingplugin:utensil_*`）・宝石ポーチの強化（`mining:*`）・
種のクラフト（`agriculture:*`）は**例外を1件も書かずに素通しされる**。
既存プラグインのレシピ仕様には手を触れない。

## 塞いでいる経路

| イベント | 対象 |
|---|---|
| `PrepareItemCraftEvent` | 作業台・インベントリ 2x2 |
| `CrafterCraftEvent` | 1.21 のクラフター（**作業台の歯止めはここに飛ばない**） |
| `FurnaceSmeltEvent` | かまど・高炉・燻製器 |
| `FurnaceBurnEvent` | 燃料にされる（まな板・樽は木製） |
| `PrepareSmithingEvent` | 鍛冶台（ランダム武器のネザライト化） |
| `BrewEvent` | 醸造台（醤油・みりん・酢は GLASS_BOTTLE） |

**入れていないもの**: 石切台（対象マテリアルに入力が無い）、**金床**（リネーム・修理は正当な操作）、
コンポスター・村人取引（別経路。必要になったら足す）。

## 設定

`config.yml` の `protected-namespaces` に守る名前空間を並べる（plugin.yml の name を小文字にしたもの）。
**カスタムアイテムを配るプラグインを増やしたら、ここに足すこと。**
経路ごとに `block.*` で個別に止められる。設定の正は
`plugin_source_code/config/config/ItemGuard/config.yml`。

```
/itemguard reload   設定を読み直す
/itemguard check    手に持っているアイテムの PDC 名前空間と判定を表示（調査用）
```

## ビルド

```bash
bash build.sh        # dist/itemguard-<version>.jar
```

## 確認のしかた

サーバー無しで見られるぶん:

```bash
  net.domcraft.itemguard.SelfTest
```

PDC の判定と config の読み込みは Bukkit の実装が要るので、**開発サーバーで実機確認する**:

1. 宝石9個 → 作業台で鉄インゴットが**作れない**
2. 同じことをクラフターでも**作れない**
3. フライパンをかまどで**焼けない**、まな板が**燃料にならない**
4. **ポーチ強化・種クラフト・料理の器具作成は今までどおり通る**（巻き込んでいないこと）
5. バニラの鉄インゴット・紙・棒は**普通に使える**（誤爆していないこと）
6. `/itemguard check` が、カスタムアイテムで「守る対象」、バニラ品で「対象外」と出る

## 設置・アレイへの受け渡し（1.0.7 追加）

`unplaceable-namespaces`（既定: `[dombetaticket]`）に載っている名前空間の PDC キーを
1つでも持つアイテムは、ブロックとして置けず、アレイにも渡せない。名前空間は小文字で判定する。
`protected-namespaces` とは独立しているため、そちらだけに載っている BlockForge のブロックや
農業の種などは今までどおり置ける。既定の `protected-namespaces` にも `dombetaticket` を追加し、
参加券がクラフト・精錬・燃料・鍛冶・醸造の素材として消費されるのを既存の仕組みで防ぐ。

| イベント | 対象 |
|---|---|
| `BlockPlaceEvent`（`BlockMultiPlaceEvent` を含む） | `unplaceable-namespaces` のアイテムの設置（`block.placing`） |
| `PlayerInteractEntityEvent` | アレイへの受け渡し。操作した手のアイテムが対象（`block.allay`、両手対応） |

`block.placing` と `block.allay` はともに既定 `true`。`false` にするとその経路の保護を切れる。
`/itemguard reload` で名前空間・経路の設定を読み直す。`log-blocks: true` のときだけ、止めた操作をコンソールへ1行残す。
既存の設定ファイルがある場合、`protected-namespaces` のリストには `dombetaticket` を手動で追加すること。
