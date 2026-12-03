# Tài Liệu Tham Khảo Đầy Đủ Tất Cả Các Chỉ Số & Hiệu Ứng (1.21.1)

Tài liệu này liệt kê đầy đủ **tất cả các chỉ số (Entity Attributes)** và **hiệu ứng (Status Effects)** liên quan trong hệ sinh thái Vanilla Minecraft 1.21.1 + RPG Series / Spell Engine, luôn ghi rõ **`namespace:name`** để tránh nhầm lẫn.

---

## ⚠️ Lưu Ý Quan Trọng: Phân Biệt 2 Chỉ Số `evasion_chance`

Trong game có **2 chỉ số cùng tên `evasion_chance`** đến từ 2 mod khác nhau với cơ chế hoàn toàn khác nhau:

| ID Đầy Đủ (`namespace:name`) | Mod Nguồn | Tên Gốc (EN) | Cơ Chế Hoạt Động |
| :--- | :--- | :--- | :--- |
| **`spell_engine:evasion_chance`** | **Spell Engine** | *Evasion Chance* | **Né hoàn toàn (Dodge):** Xác suất (%) né tránh 100% sát thương từ các đòn đánh có thể né (evadable attacks). |
| **`extraspellattributes:evasion_chance`** | **Extra Spell Attributes** | *Evasion Chance* | **Đánh sượt (Glancing):** Hệ số/xác suất chuyển đòn đánh trúng thành đòn đánh sượt (giảm sát thương nhận vào), tính kết hợp với `extraspellattributes:evasion_rating`. |

---

## 1. Vanilla Minecraft 1.21.1 (`minecraft`)

### 1.1. Chỉ số chung (`minecraft:generic.*`)
| ID Đầy Đủ (`namespace:name`) | Tên Tiếng Việt / EN | Mô Tả Chi Tiết |
| :--- | :--- | :--- |
| `minecraft:generic.max_health` | Máu tối đa (*Max Health*) | Tổng lượng máu tối đa (mặc định `20.0` = 10 tim). |
| `minecraft:generic.max_absorption` | Hấp thụ tối đa (*Max Absorption*) | Lượng tim vàng (Absorption) tối đa có thể tích trữ. |
| `minecraft:generic.armor` | Giáp (*Armor*) | Giảm sát thương vật lý nhận vào. |
| `minecraft:generic.armor_toughness` | Độ bền giáp (*Armor Toughness*) | Giữ hiệu quả giảm sát thương của Giáp trước các đòn đánh cực mạnh. |
| `minecraft:generic.attack_damage` | Sát thương tay (*Attack Damage*) | Sát thương cận chiến cơ bản (mặc định `1.0` tay không). |
| `minecraft:generic.attack_speed` | Tốc đánh (*Attack Speed*) | Số đòn đánh tối đa mỗi giây (mặc định `4.0`). Hồi đòn = `1 / attack_speed` giây. |
| `minecraft:generic.attack_knockback` | Đẩy lùi (*Attack Knockback*) | Lực đẩy lùi mục tiêu khi đánh cận chiến. |
| `minecraft:generic.knockback_resistance` | Kháng đẩy lùi (*Knockback Resistance*) | Giảm bị hất văng khi trúng đòn (từ `0.0` đến `1.0` = 100%). |
| `minecraft:generic.explosion_knockback_resistance` | Kháng đẩy lùi nổ (*Explosion Knockback Resistance*) | Giảm bị hất văng bởi vụ nổ. |
| `minecraft:generic.movement_speed` | Tốc chạy (*Movement Speed*) | Tốc độ di chuyển mặt đất (mặc định `0.1` = 100%, ~4.32 ô/giây). |
| `minecraft:generic.movement_efficiency` | Hiệu suất di chuyển (*Movement Efficiency*) | Giảm hình phạt chậm trên địa hình khó (cát linh hồn, khối mật ong...). |
| `minecraft:generic.flying_speed` | Tốc bay (*Flying Speed*) | Tốc độ bay (áp dụng cho mob bay / thực thể bay). |
| `minecraft:generic.jump_strength` | Lực nhảy (*Jump Strength*) | Độ cao cú nhảy (mặc định `0.42` ở người chơi/ngựa). |
| `minecraft:generic.safe_fall_distance` | Khoảng rơi an toàn (*Safe Fall Distance*) | Số block rơi xuống tối đa không bị mất máu (mặc định `3.0`). |
| `minecraft:generic.fall_damage_multiplier` | Hệ số sát thương rơi (*Fall Damage Multiplier*) | Nhân lượng sát thương khi rơi (mặc định `1.0`). |
| `minecraft:generic.gravity` | Trọng lực (*Gravity*) | Lực hút kéo thực thể xuống (mặc định `0.08`). |
| `minecraft:generic.step_height` | Độ cao bước (*Step Height*) | Độ cao block có thể bước thẳng lên không cần nhảy (mặc định `0.6`). |
| `minecraft:generic.scale` | Kích thước (*Scale*) | Tỷ lệ kích thước cơ thể & hitbox (mặc định `1.0`). |
| `minecraft:generic.oxygen_bonus` | Thưởng oxy (*Oxygen Bonus*) | Kéo dài thời gian thở dưới nước. |
| `minecraft:generic.burning_time` | Thời gian cháy (*Burning Time*) | Hệ số thời gian bị thiêu đốt khi dính lửa (mặc định `1.0`). |
| `minecraft:generic.luck` | May mắn (*Luck*) | Ảnh hưởng bảng loot (câu cá, rương kho báu...). |
| `minecraft:generic.follow_range` | Tầm phát hiện (*Follow Range*) | Khoảng cách tối đa mob phát hiện/đuổi theo mục tiêu. |

### 1.2. Chỉ số riêng của Người chơi (`minecraft:player.*`) & Mob
| ID Đầy Đủ (`namespace:name`) | Tên Tiếng Việt / EN | Mô Tả Chi Tiết |
| :--- | :--- | :--- |
| `minecraft:player.block_break_speed` | Tốc độ đào (*Block Break Speed*) | Hệ số tốc độ phá block (mặc định `1.0`). |
| `minecraft:player.mining_efficiency` | Hiệu suất đào (*Mining Efficiency*) | Tốc độ cộng thêm khi dùng đúng công cụ. |
| `minecraft:player.submerged_mining_speed` | Tốc độ đào dưới nước (*Submerged Mining Speed*) | Hệ số tốc độ đào khi ngập trong nước (mặc định `0.2`). |
| `minecraft:player.sneaking_speed` | Tốc độ lén (*Sneaking Speed*) | Hệ số tốc độ di chuyển khi giữ phím Shift/ngồi (mặc định `0.3`). |
| `minecraft:player.block_interaction_range` | Tầm với block (*Block Interaction Range*) | Khoảng cách tối đa đặt/tương tác block (mặc định `4.5` ô). |
| `minecraft:player.entity_interaction_range` | Tầm đánh thực thể (*Entity Interaction Range*) | Khoảng cách tối đa đánh/tương tác mob (mặc định `3.0` ô). |
| `minecraft:zombie.spawn_reinforcements` | Triệu hồi viện binh (*Spawn Reinforcements*) | Tỷ lệ Zombie gọi thêm đồng bọn khi bị đánh. |

---

## 2. Spell Engine (`spell_engine`)

### 2.1. Chỉ số (Attributes)
| ID Đầy Đủ (`namespace:name`) | Tên Gốc (EN) | Mô Tả Chi Tiết |
| :--- | :--- | :--- |
| `spell_engine:evasion_chance` | *Evasion Chance* | Xác suất (%) **né hoàn toàn** các đòn đánh có thể né. *(Phân biệt với `extraspellattributes:evasion_chance`)*. |
| `spell_engine:healing_taken` | *Healing Taken* | Hệ số (%) lượng máu hồi phục nhận vào (mặc định `100%`). |
| `spell_engine:damage_taken` | *Damage Taken* | Hệ số (%) tổng sát thương nhận vào (mặc định `100%`; `< 100%` là giảm sát thương). |

### 2.2. Hiệu ứng (Status Effects)
| ID Đầy Đủ (`namespace:name`) | Tên Gốc (EN) | Mô Tả Chi Tiết |
| :--- | :--- | :--- |
| `spell_engine:stun` | *Stunned* | Choáng: Không thể di chuyển hoặc hành động. |
| `spell_engine:immobilize` | *Immobilized* | Trói chân: Không thể di chuyển hoặc nhảy. |
| `spell_engine:bleed` | *Bleed* | Chảy máu: Mất máu theo thời gian, mất nhanh hơn khi di chuyển. |
| `spell_engine:energy` | *Energy* | Vũ khí đang cầm rực cháy năng lượng. |

---

## 3. Spell Power (`spell_power`)

### 3.1. Cơ chế phép thuật (Mechanics)
| ID Đầy Đủ (`namespace:name`) | Tên Gốc (EN) | Mô Tả Chi Tiết |
| :--- | :--- | :--- |
| `spell_power:critical_chance` | *Spell Critical Chance* | Xác suất (%) phép thuật gây chí mạng (mặc định `5%`, base nội bộ `100`). |
| `spell_power:critical_damage` | *Spell Critical Damage* | Hệ số sát thương/hồi phục khi phép chí mạng (mặc định `150%` = 1.5x). |
| `spell_power:haste` | *Spell Haste* | Tăng tốc độ niệm phép (cast speed) và giảm hồi chiêu một số phép. |
| `spell_power:resistance.generic` | *Spell Resistance* | Kháng phép chung: Giảm sát thương phép thuật nhận vào. |

### 3.2. Sức mạnh hệ nguyên tố (Spell Schools)
Tất cả các hệ dưới đây đều có dạng `spell_power:<tên_hệ>`:

| ID Đầy Đủ (`namespace:name`) | Tên Gốc (EN) | Ghi Chú |
| :--- | :--- | :--- |
| `spell_power:generic` | *Spell Power* | Khuếch đại chung cho **tất cả** mọi hệ phép. |
| `spell_power:arcane` | *Arcane Spell Power* | Hệ Huyền bí |
| `spell_power:fire` | *Fire Spell Power* | Hệ Lửa |
| `spell_power:frost` | *Frost Spell Power* | Hệ Băng |
| `spell_power:healing` | *Healing Power* | Hệ Hồi phục |
| `spell_power:lightning` | *Lightning Spell Power* | Hệ Sét |
| `spell_power:soul` | *Soul Spell Power* | Hệ Linh hồn |
| `spell_power:air` | *Air Spell Power* | Hệ Gió |
| `spell_power:water` | *Water Spell Power* | Hệ Nước |
| `spell_power:earth` | *Earth Spell Power* | Hệ Đất |
| `spell_power:blood` | *Blood Spell Power* | Hệ Máu |
| `spell_power:nature` | *Nature Spell Power* | Hệ Tự nhiên |
| `spell_power:shadow` | *Shadow Spell Power* | Hệ Bóng tối |
| `spell_power:holy` | *Holy Spell Power* | Hệ Thánh quang |
| `spell_power:unholy` | *Unholy Spell Power* | Hệ Tà ác |

*(Các hiệu ứng Potion/Status Effect tương ứng của Spell Power cũng dùng cùng ID `spell_power:<tên>`, riêng `critical_chance` có tên hiệu ứng là **Spell Volatility** và `critical_damage` là **Amplify Spell**).*

---

## 4. Critical Strike (`critical_strike`)

| Loại | ID Đầy Đủ (`namespace:name`) | Tên Gốc (EN) | Mô Tả Chi Tiết |
| :--- | :--- | :--- | :--- |
| Attribute | `critical_strike:chance` | *Critical Hit Chance* | Xác suất (%) gây đòn chí mạng vật lý/tầm xa (cần cầm vũ khí cho cận chiến). |
| Attribute | `critical_strike:damage` | *Critical Hit Damage* | Tổng % sát thương khi đòn vật lý/tầm xa chí mạng (mặc định `150%`). |
| Effect | `critical_strike:chance` | *Critical Hit* | Hiệu ứng tăng tỷ lệ chí mạng. |
| Effect | `critical_strike:damage` | *Critical Impact* | Hiệu ứng tăng sát thương chí mạng. |

---

## 5. Extra Spell Attributes (`extraspellattributes`)

### 5.1. Né (Glancing) & Chặn phép (Suppression)
| ID Đầy Đủ (`namespace:name`) | Tên Gốc (EN) | Mô Tả Chi Tiết |
| :--- | :--- | :--- |
| `extraspellattributes:evasion_rating` | *Evasion Rating* | Điểm né tránh (Glancing), dùng để tính toán xác suất đánh sượt. |
| `extraspellattributes:evasion_chance` | *Evasion Chance* | Hệ số/xác suất đánh sượt (Glancing Blows). *(Khác với `spell_engine:evasion_chance`)*. |
| `extraspellattributes:suppression_rating` | *Suppression Rating* | Điểm chặn phép (Spell Suppression). |
| `extraspellattributes:suppression_chance` | *Suppression Chance* | Hệ số chặn/giảm sát thương phép thuật nhận vào. |

### 5.2. Phòng thủ, Hồi phục & Cơ chế đặc biệt
| ID Đầy Đủ (`namespace:name`) | Tên Gốc (EN) | Mô Tả Chi Tiết |
| :--- | :--- | :--- |
| `extraspellattributes:reabsorption` | *Reabsorption* | Tạo lớp khiên tim vàng (Absorption) có khả năng tự hồi lại sau vài giây không nhận sát thương. |
| `extraspellattributes:determination` | *Damage Taken Recouped over 4 seconds* | Hồi lại một phần sát thương đã nhận vào máu trong vòng 4 giây. |
| `extraspellattributes:aureate` | *Physical Damage Mitigated Recouped as Reabsorption* | Chuyển một phần sát thương vật lý đã giảm trừ thành lớp khiên Reabsorption. |
| `extraspellattributes:endurance` | *Endurance* | Cơ chế giảm sát thương theo ngưỡng máu thấp (kích hoạt hiệu ứng *Thickened Blood*). |
| `extraspellattributes:fortitude` | *Fortitude* | Tăng sức chống chịu / hiệu quả phòng thủ và hồi phục cho giáp nặng. |
| `extraspellattributes:cull` | *Threshold to Cull or Be Culled* | Ngưỡng máu kết liễu mục tiêu ngay lập tức (hoặc bị kết liễu). |
| `extraspellattributes:brittle` | *Brittle Barrier* | Cơ chế lá chắn mỏng manh (tăng rủi ro / sát thương phá vỡ). |
| `extraspellattributes:dissolution` | *Dissolution Gained Per Damage Taken* | Tích tụ *Dissolution* trong 4 giây khi nhận sát thương; giữ trạng thái đầy máu trong thời gian hiệu lực trước khi sát thương dồn lại. |
| `extraspellattributes:inevitability` | *Inevitability gained per second* | Tích tụ mỗi giây; mỗi cộng dồn tăng `+10%` Spell Crit Damage, tối đa `+100%`. |
| `extraspellattributes:serenity` | *Serenity (Deprecated)* | *(Đã lỗi thời / Ngừng sử dụng)*. |
| `extraspellattributes:defi` | *Defiance (Deprecated)* | *(Đã lỗi thời / Ngừng sử dụng)*. |

### 5.3. Chỉ số cốt lõi (Core RPG Stats)
| ID Đầy Đủ (`namespace:name`) | Tên Gốc (EN) | Mô Tả Chi Tiết |
| :--- | :--- | :--- |
| `extraspellattributes:physique` | *Physique* | Thể chất: Tăng các chỉ số thiên về sức mạnh vật lý, máu và giáp. |
| `extraspellattributes:finesse` | *Finesse* | Khéo léo: Tăng các chỉ số thiên về tốc độ, né tránh và chính xác. |
| `extraspellattributes:attunement` | *Attunement* | Hòa hợp phép: Tăng các chỉ số thiên về sức mạnh phép thuật và chí mạng phép. |

### 5.4. Chuyển đổi sát thương (Damage Conversion)
| ID Đầy Đủ (`namespace:name`) | Tên Gốc (EN) | Mô Tả Chi Tiết |
| :--- | :--- | :--- |
| `extraspellattributes:converttofire` | *Attack Damage gained as Fire Power* | Chuyển Sát thương tay thành Fire Power. |
| `extraspellattributes:convertfromfire` | *Fire Power Attribute gained as Attack Damage* | Chuyển Fire Power thành Sát thương tay. |
| `extraspellattributes:converttoarcane` | *Attack Damage gained as Arcane Power* | Chuyển Sát thương tay thành Arcane Power. |
| `extraspellattributes:convertfromarcane` | *Arcane Power Attribute gained as Attack Damage* | Chuyển Arcane Power thành Sát thương tay. |
| `extraspellattributes:converttofrost` | *Attack Damage gained as Frost Power* | Chuyển Sát thương tay thành Frost Power. |
| `extraspellattributes:convertfromfrost` | *Frost Power Attribute gained as Attack Damage* | Chuyển Frost Power thành Sát thương tay. |
| `extraspellattributes:converttoheal` | *Attack Damage gained as Healing Power* | Chuyển Sát thương tay thành Healing Power. |

### 5.5. Hiệu ứng (Status Effects) của Extra Spell Attributes
| ID Đầy Đủ (`namespace:name`) | Tên Gốc (EN) | Mô Tả Chi Tiết |
| :--- | :--- | :--- |
| `extraspellattributes:dissolution` | *Dissolution* | Trạng thái Dissolution (trì hoãn sát thương nhận vào). |
| `extraspellattributes:inevitability` | *Inevitability* | Cộng dồn tăng Spell Crit Damage (+10%/stack, tối đa +100%). |
| `extraspellattributes:endurance_window` | *Thickened Blood* | Cửa sổ hiệu ứng phòng thủ kích hoạt từ chỉ số Endurance. |

---

## 6. Các Mod RPG Series Mở Rộng Phổ Biến Khác

*(Chỉ xuất hiện nếu bạn cài thêm các mod tương ứng)*

| Mod | ID Đầy Đủ (`namespace:name`) | Mô Tả Chi Tiết |
| :--- | :--- | :--- |
| **More RPG Library / Berserker** | `more_rpg_classes:rage_modifier` *(hoặc `mrpg_lib:rage_modifier`, `berserker_rpg:rage_modifier`, `spell_power:rage`)* | **Rage Power (Cuồng Nộ):** Tăng sát thương cận chiến dựa theo % máu đã mất. |
| **Combat Roll** | `combatroll:distance` | Khoảng cách lộn né (roll) tính bằng block (mặc định `3`). |
| **Ranged Weapon API** | `ranged_weapon:damage`, `ranged_weapon:haste`, `ranged_weapon:pull` | Sát thương, tốc độ và lực kéo của vũ khí tầm xa (cung/nỏ). |
