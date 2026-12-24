# World 7, The Giant's Bones

The plan is `design/worlds/w07_bone_orchard.py`. This page only says how it is built.

- **Rib Village** (`village`) is one giant: his backbone is the street, houses stand between his ribs, the forge is in the middle, the kitchen in his hips, the table for spells in his skull. One arrives between the legs. **The Village Gardens** (`gardens`) begin right behind that place: four beds to water (`find:garden_bed`), tomatoes on ropes, two free beds, Barney's barn. Overgrown gardens repeat over the land.
- **Land.** Every dungeon and small place has its own kind of land (`around()`). The zones `orchard`, `gardens` and `rib_hills` carry the ids of the plan: the class trial counts in `orchard`, Bone Amber lies in `rib_hills`.
- **Giant Bone** drops from every bone block (`long_bone`, `weathered_bone`, `mossy_vertebra`). **Medlars** hang under the leaves of the `medlar_tree`, a click or a blow picks them.
- **The Boar Farm** is a hall under the open sky, its yards have bone walls. The Boar Queen gets stuck on any wall.
- **The Giant's Skull** stands on a rock with a gap of 15 blocks all around, 32 deep. Three bridges of the Bone Grower reach across. Blocks, pearls and gliders do not work over it (`BoneOrchard.gap`, `noShortcut`). Its walls hold until the first door was opened, so nobody digs in from the side. A stair leads out of the gap.
- **The Compost Pit** needs the Herb Mask for its door and for its air. Whoever has the mask in the bag puts it on by itself.
- **The Bone Grower** (`grow`): a bridge three wide and six long, crouching a wall of three by three. One minute, never used up. What stood there comes back, also after a crash (`Grown`).
- **The Giant's Coat**: the row of buttons is a stair, seams lead to six pockets, one heap with Fishhooks in each. The fourth pocket also has the chest with the Finger Cannon.
- **The Giant's Hand** (`giants_hand`): the altar is the stone table at the foot of the arm. The Bone Giant (`anniversary`) runs along his five lanes himself (points `lane0_0` to `lane4_1`), later across the floor, then five copies (`bone_copy`) stand around him; only he has the dark ring.
- **Pea Soup** heals (an effect of the food) and holds one in place for five minutes (`BoneOrchard.soup`, full knockback resistance).
