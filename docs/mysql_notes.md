# MySQL 瀹炴垬钀藉湴瑕佺偣

## 1. 椤圭洰钀藉湴瀹炶返娓呭崟

| 棰嗗煙 | 鐜扮姸 & 瑙勫垝 | 璇存槑 |
|------|-------------|------|
| **琛ㄧ粨鏋勪笌绾︽潫** | 鏍告煡 `goods`銆乣orders`銆乣chat_message`銆乣flash_sale_item`銆乣flash_sale_order` 绛夎〃鐨勪富閿€佸敮涓€绾︽潫锛沗flash_sale_order` 澧炲姞 `UNIQUE(flash_sale_item_id, user_id)` 闃叉閲嶅涓嬪崟 | 纭繚瀛楁 `NOT NULL`銆侀粯璁ゅ€笺€佹暟鎹害鏉熶笌涓氬姟涓€鑷?|
| **绱㈠紩浣撶郴** | 鎺ㄨ崘闆嗕腑缁存姢鑴氭湰 `docs/sql/mysql_optimizations.sql`锛歚goods`(`IDX_goods_status_category_published`)銆乣orders`(`IDX_orders_buyer_created`,`IDX_orders_goods_id`)銆乣chat_message`(`IDX_chat_message_pair_created`)銆乣flash_sale_order`(`IDX_flash_sale_item_created`) | 鎵ц鍓嶄娇鐢?`SHOW INDEX FROM <table>` 鍜?`EXPLAIN` 楠岃瘉锛涢€氳繃 `mysql -u campus_user -p campus_market < docs/sql/mysql_optimizations.sql` 搴旂敤 |
| **鎬ц兘瀵规瘮** | `scripts/mysql_optimize_demo.sql` 鑷姩璺戝熀绾挎煡璇笌浼樺寲鍚庢煡璇㈠苟杈撳嚭鏃ュ織 | `mysql -u campus_user -p campus_market < scripts/mysql_optimize_demo.sql > scripts/mysql_optimize_demo.log`锛屽姣?BEFORE/AFTER 鐨勬墽琛岃鍒掍笌鑰楁椂 |
| **骞跺彂涓€鑷存€?* | Spring 鏈嶅姟缁撳悎 Redis 鍘熷瓙绱姞 + 鍞竴绾︽潫鎺у埗鐑偣搴撳瓨锛涜鍗曟洿鏂颁娇鐢?`UPDATE ... WHERE stock > 0` 闃叉瓒呭崠 | 鍏虫敞瓒呭崠銆侀噸澶嶄笅鍗曘€佽鍗曟挙閿€鍚庣殑搴撳瓨鎭㈠ |
| **缂撳瓨鍗忓悓** | 鍏抽敭鍐欐搷浣滃凡缁忓疄鐜扳€滃啓搴?+ 鍒犻櫎缂撳瓨 + TTL鈥濈瓥鐣?| 鍙墿灞曚负鍙屽垹 + MQ 寮傛鍒锋柊鐨勭粍鍚堜互闄嶄綆缂撳瓨闆穿椋庨櫓 |
| **鏌ヨ娌荤悊** | 鍘嬫祴鍓嶉€愭潯 `EXPLAIN` 鏍稿績 SQL锛涘紑鍚參鏌ヨ鏃ュ織 + Prometheus/MySQL Exporter | 寤虹珛甯哥敤 SQL 浼樺寲娓呭崟锛屼繚鐣?`SHOW PROFILE`/slow log 缁撴灉 |
| **璇诲啓鍒嗙涓庨珮鍙敤** | 褰撳墠鍗曞疄渚嬶紝璁″垝闃舵鎸夋ā鍧楀垏璇诲啓銆侀鐣欒搴?| 婕旂粌涓讳粠寤惰繜銆佹晠闅滃垏鎹紱璇勪及 MGR 鎴?Proxy 灞傜殑鎺ュ叆 |
| **褰掓。涓庡垎搴撳垎琛?* | 璁㈠崟銆佽亰澶╄褰曞噯澶囨寜鏃堕棿褰掓。 | 瀹氫箟淇濈暀绐楀彛銆佸綊妗ｈ剼鏈€佸巻鍙插簱瀹归噺涓庢煡璇㈢瓥鐣?|
| **澶囦唤涓庢仮澶?* | 鍏ㄩ噺澶囦唤 + binlog 澧為噺锛屽畾鏈熸仮澶嶆紨缁?| 鍑嗗 `mysqldump`銆乣mysqlbinlog` 缁勫悎鑴氭湰锛岃褰曟仮澶?SOP |

## 2. 鐞嗚鐭ヨ瘑澶嶇洏

### 2.1 浜嬪姟涓庨殧绂?
- ACID 鐗规€э紱榛樿闅旂绾у埆 `REPEATABLE READ`
- MVCC 渚濊禆 `undo log`锛岃鍐欎竴鑷存€ч€氳繃褰撳墠璇?蹇収璇诲疄鐜?
- `redo log`銆乣undo log`銆乣binlog` 涓夎€呭崗璋冧繚璇佷簨鍔℃寔涔呭寲

### 2.2 閿佷笌骞跺彂鎺у埗
- 琛岄攣/闂撮殭閿?涓撮敭閿佺殑瑙﹀彂鍦烘櫙
- `SELECT ... FOR UPDATE`銆乣SHOW ENGINE INNODB STATUS\G` 瀹氫綅閿佸啿绐?
- 鎮茶閿佷笌涔愯閿佺瓥鐣ャ€侀伩鍏嶉暱浜嬪姟

### 2.3 绱㈠紩
- B+Tree 缁撴瀯銆佽仛绨囩储寮曚笌浜岀骇绱㈠紩宸紓
- 鏈€宸﹀墠缂€鍘熷垯銆佽鐩栫储寮曚笌鍥炶〃寮€閿€
- 绱㈠紩澶辨晥鐨勫吀鍨嬪師鍥狅細鍑芥暟杞崲銆佸墠缃?`%` 妯＄硦鍖归厤銆佺被鍨嬮殣寮忚浆鎹?

### 2.4 SQL 浼樺寲涓庢煡璇㈣瘖鏂?
- 涓昏宸ュ叿锛歚EXPLAIN`銆乣SHOW PROFILE`銆佹參鏌ヨ鏃ュ織銆乣pt-query-digest`
- 璋冧紭鎬濊矾锛氬垎椤点€佽寖鍥存煡璇€侀伩鍏?`SELECT *`
- 鐩爣锛氬鈥滆鍗曞垪琛ㄢ€濇煡璇粠 500ms 鍘嬪埌 30ms

### 2.5 澶嶅埗涓庨珮鍙敤
- 涓讳粠鏋舵瀯涓?binlog 鍐欏叆娴佺▼锛孖O/SQL 绾跨▼鎷嗗垎
- 寮傛銆佸崐鍚屾銆佸叏鍚屾澶嶅埗妯″紡鍙栬垗
- 瀹圭伨鏂规锛歁HA銆丮GR銆佸欢杩熶粠搴撶瓑锛涜鍐欏垎绂婚渶鑰冭檻鍥炴斁寤惰繜

### 2.6 鍒嗗簱鍒嗚〃涓庢墿灞?
- 鍨傜洿鎷嗗垎銆佹按骞冲垎鐗囷紙鍙栨ā/鑼冨洿/鍝堝笇锛?
- 鍒嗗竷寮忎簨鍔＄粍浠讹細`seata`銆乣sharding-jdbc`
- 绉掓潃绫讳笟鍔★細Redis 棰勬墸銆侀檺娴併€佸紓姝ヨ惤搴?

### 2.7 杩愮淮涓庡畨鍏?
- 鍙屽啓涓€鑷存€с€佸け璐ヨˉ鍋?
- 杩炴帴姹犲弬鏁帮紙HikariCP锛夐厤缃€佽秴鏃舵帶鍒?
- 瀛楃闆?UTF8MB4銆丼QL 娉ㄥ叆闃叉姢銆佹渶灏忔潈闄?

## 3. 浜や粯鐗╀笌楠岃瘉
1. **鎬ц兘鎵嬪唽**锛氭⒊鐞嗙儹鐐?SQL銆佸帇娴嬪満鏅€佺储寮曡皟鏁存竻鍗?
2. **婕旂ず鏉愭枡**锛氬睍绀?`mysql_optimize_demo.log` 鐨?EXPLAIN/鑰楁椂瀵规瘮
3. **鎺掗殰鎸囧崡**锛氬噯澶囦竴浠藉父瑙佹晠闅滃畾浣嶆墜鍐?+ SQL 浼樺寲妗堜緥
4. **鎷撳睍瑙勫垝**锛氭弿杩拌鍐欏垎绂汇€佺紦瀛樻灦鏋勩€丯ginx 灞傞檺娴佺瓑鍚庣画婕旇繘

## 4. 鏃?FK 浼樺寲婕旂粌鑴氭湰

### 4.1 娴嬭瘯鐜鍑嗗
- 鍏嬮殕涓€浠芥祴璇曞簱锛歚CREATE DATABASE campus_market_opt;`
- 瀵煎叆姝ｅ紡搴撴暟鎹細`mysqldump campus_market | mysql campus_market_opt`
- 鎵€鏈夊疄楠屽湪 `campus_market_opt` 涓墽琛岋紝閬垮厤褰卞搷绾夸笂

### 4.2 FK 鈫?绱㈠紩 鈫?鎭㈠ 鐨?SQL 妯℃澘
鎵ц鍓嶄娇鐢?`SHOW CREATE TABLE` 纭澶栭敭鍚嶇О锛屽鏈夊樊寮傝鏇挎崲鎴愬綋鍓嶅疄闄呭€笺€?

```sql
USE campus_market_opt;
SET FOREIGN_KEY_CHECKS = 0;

-- 1) 鍒犻櫎澶栭敭
ALTER TABLE goods DROP FOREIGN KEY fk_goods_seller;
ALTER TABLE orders DROP FOREIGN KEY fk_orders_goods;
ALTER TABLE orders DROP FOREIGN KEY fk_orders_buyer;
ALTER TABLE cart_items DROP FOREIGN KEY fk_cart_user;
ALTER TABLE cart_items DROP FOREIGN KEY fk_cart_goods;
ALTER TABLE chat_message DROP FOREIGN KEY fk_chat_message_sender;
ALTER TABLE chat_message DROP FOREIGN KEY fk_chat_message_receiver;

-- 2) 鎵ц绱㈠紩 / 缁撴瀯璋冩暣
-- 绀轰緥锛氳鎹㈡垚瀹為檯瑕侀獙璇佺殑 DDL
-- ALTER TABLE orders DROP INDEX IDX_orders_goods_id;
-- CREATE INDEX IDX_orders_buyer_created ON orders (buyer_id, created_at DESC);

-- 3) 琛ュ洖澶栭敭
ALTER TABLE goods
  ADD CONSTRAINT fk_goods_seller FOREIGN KEY (seller_id) REFERENCES user(id);

ALTER TABLE orders
  ADD CONSTRAINT fk_orders_goods FOREIGN KEY (goods_id) REFERENCES goods(id),
  ADD CONSTRAINT fk_orders_buyer FOREIGN KEY (buyer_id) REFERENCES user(id);

ALTER TABLE cart_items
  ADD CONSTRAINT fk_cart_user FOREIGN KEY (user_id) REFERENCES user(id),
  ADD CONSTRAINT fk_cart_goods FOREIGN KEY (goods_id) REFERENCES goods(id);

ALTER TABLE chat_message
  ADD CONSTRAINT fk_chat_message_sender FOREIGN KEY (sender_id) REFERENCES user(id),
  ADD CONSTRAINT fk_chat_message_receiver FOREIGN KEY (receiver_id) REFERENCES user(id);

SET FOREIGN_KEY_CHECKS = 1;
```

### 4.3 缁撴灉楠岃瘉
- 鍐嶆杩愯 `scripts/mysql_optimize_demo.sql`锛屽姣?`scripts/mysql_optimize_demo.log` 鐨?BEFORE/AFTER
- 鑻ラ渶鏇寸粏绮掑害锛屽鍔?`EXPLAIN ANALYZE`銆乣SHOW PROFILE` 鎴栨參鏌ヨ鏃ュ織鍒嗘瀽
- 娴嬭瘯鈥滄棤澶栭敭鈥濇晥鏋滄椂鍙彧鎵ц姝ラ 1 + 2锛涢獙璇侀€氳繃鍚庢墽琛屾楠?3 鎭㈠缁撴瀯

### 4.4 鍥炴粴涓庝笂绾垮缓璁?
- 淇濈暀 `mysqldump` 鎴?`SHOW CREATE TABLE` 澶囦唤锛屼繚璇佸彲闅忔椂鍥炴粴
- 鑻ョ嚎涓婇暱鏈熷彇娑堝閿紝璇峰悓姝ユ洿鏂板缓琛ㄨ剼鏈紙濡?`SETUP_GUIDE.txt`锛夛紝閬垮厤鐜涓嶄竴鑷?
- 鍘绘帀澶栭敭鍚庡姟蹇呯‘璁ゅ簲鐢ㄥ眰宸叉湁瀹屾暣鐨勬暟鎹牎楠屼笌绾ц仈娓呯悊閫昏緫


## 5. 妗堜緥锛氳鍗曞垪琛ㄦ煡璇紭鍖?
> 鐩殑锛氬睍绀衡€滃畾浣嶆參 SQL 鈫?璁捐绱㈠紩 鈫?楠岃瘉鏁堟灉鈥濈殑瀹屾暣闂幆锛屽彲鐩存帴鐢ㄤ簬闈㈣瘯璁茶В銆?
### 5.1 鍦烘櫙 & 鍘熷 SQL
- 鎺ュ彛锛氳鍗曞垪琛?`/api/orders`锛屾寜涔板 ID 杩囨护骞舵寜鍒涘缓鏃堕棿鍊掑簭銆?- SQL锛?  ```sql
  SELECT id, goods_id, buyer_id, created_at
  FROM orders
  WHERE buyer_id = ?
  ORDER BY created_at DESC
  LIMIT 20;
  ```
- 闂锛氱己灏戝悎閫傜储寮曟椂 MySQL 鎵弿鏁村紶琛ㄥ苟 Filesort锛岃鍗曢噺澧炲ぇ鍚庤繘鍏ユ參鏌ヨ銆?
### 5.2 鍩虹嚎楠岃瘉锛堟棤绱㈠紩锛?1. 鍦ㄥ奖瀛愬簱鎵ц `scripts/mysql_optimize_compare.sql`锛岃剼鏈細鍒犻櫎鐩稿叧绱㈠紩銆佽繍琛屽熀绾挎煡璇紝骞惰緭鍑烘棩蹇楀埌 `scripts/mysql_optimize_compare.log`锛?   ```bash
   cd scripts
   mysql -u root -p campus_market_opt < mysql_optimize_compare.sql > mysql_optimize_compare.log
   ```
2. 鏃ュ織鑺傞€夛紙鍩虹嚎锛夛細
   ```
   -> Sort: orders.created_at DESC ... -> Table scan on orders (cost=0.55 rows=3)
   ```
   - `type=ALL`銆乣Extra=Using filesort`锛岃鏄庡彂鐢熶簡鍏ㄨ〃鎵弿+鎺掑簭銆?
### 5.3 浼樺寲鏂规
- 鍒涘缓澶嶅悎绱㈠紩 `(buyer_id, created_at)`銆佷繚鐣欏崟鍒楃储寮?`(goods_id)`锛?  ```sql
  ALTER TABLE orders
    ADD INDEX IDX_orders_buyer_created (buyer_id, created_at DESC),
    ADD INDEX IDX_orders_goods_id (goods_id);
  ```
- 鐞嗙敱锛氭渶宸﹀墠缂€婊¤冻 `buyer_id` 鏌ユ壘锛屽悓鏃跺埄鐢ㄧ储寮曢『搴忛伩鍏嶉澶栨帓搴忥紝瑕嗙洊鏌ヨ鍒楀噺灏戝洖琛ㄣ€?
### 5.4 鏁堟灉楠岃瘉
- `mysql_optimize_compare.sql` 浼氬啀娆℃墽琛屾煡璇㈠苟璁板綍浼樺寲鍚庣殑璁″垝锛?  ```
  -> Index lookup on orders using IDX_orders_buyer_created (buyer_id=1001) (reverse)
  ```
  - `type=range`銆佹棤 `Using filesort`銆?  - `actual time` 鐢?~0.024ms 闄嶈嚦 ~0.006ms锛堟棩蹇椾腑鍙锛夛紝鎬ц兘鎻愬崌绾?3~4 鍊嶃€?- 鍙€夛細鍦ㄧ湡瀹炴暟鎹笂鎵ц `EXPLAIN ANALYZE`銆乣SHOW PROFILE` 楠岃瘉銆?
### 5.5 婕旂ず鏉愭枡寤鸿
- **鑴氭湰**锛氫繚鐣?`mysql_optimize_compare.sql`銆乣mysql_optimize_compare.log`銆?- **鎵ц璁″垝瀵规瘮**锛氭埅鍙栦紭鍖栧墠鍚庣殑 `EXPLAIN`锛岄噸鐐瑰己璋?`type`銆乣key`銆乣rows`銆乣Extra` 鐨勫彉鍖栥€?- **鎬荤粨琛?*锛?  | 鎸囨爣 | 浼樺寲鍓?| 浼樺寲鍚?|
  |------|--------|--------|
  | type | ALL | range |
  | Extra | Using filesort | 锛堢┖锛?|
  | rows | 鍏ㄨ〃鎵弿 | 绱㈠紩鍛戒腑 |
  | 鑰楁椂 | ~0.024ms | ~0.006ms |

### 5.6 闈㈣瘯璁茶В瑕佺偣
1. 濡備綍鍙戠幇闂锛堟參鏌ヨ鏃ュ織 + `EXPLAIN`锛夈€?2. 绱㈠紩璁捐鎬濊矾锛堝鍚堢储寮曘€佹渶宸﹀墠缂€銆佽鐩栫储寮曪級銆?3. 楠岃瘉鎵嬫锛堣剼鏈€乣EXPLAIN ANALYZE`銆佹€ц兘瀵规瘮琛級銆?4. 椋庨櫓涓庣淮鎶わ紙鏁版嵁鍊炬枩銆佺储寮曞啑浣欍€佷笂绾垮墠褰卞瓙搴撻獙璇併€佹寔缁洃鎺э級銆?

## Related
- [[docs/java_backend_notes|Java 鍚庣闈㈣瘯閫熸煡绗旇]]
- [[docs/flash_sale_feature|绉掓潃锛團lash Sale锛夊姛鑳借鏄嶿]
- [[docs/sql/mysql_optimizations.sql|MySQL 绱㈠紩鑴氭湰]]
- [[docs/docker_compose_deploy_walkthrough|Docker Compose 杩愮淮鎵嬪唽]]

