
"""Writes the Agorist Protocol world save (Java 1.21.1) with no dependencies.
Usage: python3 build_map.py <output_folder>"""
import gzip, io, pathlib, random, struct, sys, time, uuid, zlib

DV, FLOOR, SIZE, SPACING = 3955, 63, 48, 256

# ---- NBT (python type -> tag) ----
class Byte(int): pass
class Long(int): pass
class Float(float): pass
class Longs(list): pass
class Ints(list): pass

def tag(v):
    if isinstance(v, Byte): return 1
    if isinstance(v, Long): return 4
    if isinstance(v, int): return 3
    if isinstance(v, Float): return 5
    if isinstance(v, float): return 6
    if isinstance(v, str): return 8
    if isinstance(v, Longs): return 12
    if isinstance(v, Ints): return 11
    if isinstance(v, list): return 9
    return 10

def name(s):
    b = s.encode()
    return struct.pack(">H", len(b)) + b

def payload(v):
    t = tag(v)
    if t in (1, 3, 4, 5, 6):
        return struct.pack(">" + {1:"b",3:"i",4:"q",5:"f",6:"d"}[t], v)
    if t == 8: return name(v)
    if t in (11, 12):
        return struct.pack(f">i{len(v)}{'i' if t == 11 else 'q'}", len(v), *v)
    if t == 9:
        return struct.pack(">bi", tag(v[0]) if v else 0, len(v)) + b"".join(map(payload, v))
    return b"".join(
        bytes([tag(x)]) + name(k) + payload(x)
        for k, x in v.items()
    ) + b"\0"

def nbt(root):
    return b"\x0a\0\0" + payload(root)

# ---- map design ----
blocks = {}

def put(x, y, z, b):
    blocks[x, y, z] = "minecraft:" + b

def fill(x1, z1, x2, z2, y, b):
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            put(x, y, z, b)

def ring(x1, z1, x2, z2, b, h, doors=True):
    """Roofless walls, so the inside reads from above."""
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if x not in (x1, x2) and z not in (z1, z2):
                continue
            if doors and (
                abs(x - (x1 + x2) // 2) <= 1
                or abs(z - (z1 + z2) // 2) <= 1
            ):
                continue
            for y in range(1, h + 1):
                put(x, FLOOR + y, z, b)

def room(o, x, z, w, d, wall, floor):
    fill(o+x, z, o+x+w-1, z+d-1, FLOOR, floor)
    ring(o+x, z, o+x+w-1, z+d-1, wall, 2)
    put(o+x+1, FLOOR+1, z+1, "barrel")
    put(o+x+w-2, FLOOR+1, z+d-2, "lantern")

def district(i):
    o, rnd = i * SPACING, random.Random(i)
    base, mix, wall = [
        ("gray_concrete", "andesite", "stone_bricks"),
        ("black_concrete", "polished_deepslate", "deepslate_tiles"),
        ("coarse_dirt", "grass_block", "spruce_planks"),
        ("blue_concrete", "blue_concrete", "iron_block")
    ][i]

    for x in range(SIZE):
        for z in range(SIZE):
            put(o+x, FLOOR, z, mix if rnd.random() < .2 else base)

    ring(o, 0, o+SIZE-1, SIZE-1, wall, 3, doors=False)

    if i == 0:
        fill(o+1, 39, o+46, 46, FLOOR, "water")
        for k in range(1, 47):
            put(o+k, FLOOR-1, 0, "stone")
        fill(o+1, 39, o+46, 46, FLOOR-1, "stone")
        fill(o+14, 36, o+16, 45, FLOOR, "spruce_planks")

        for n, c in enumerate(["red", "cyan", "orange", "lime", "blue", "yellow"]):
            x, z = 6 + (n % 3) * 14, 4 if n < 3 else 30
            for y in (1, 2):
                fill(o+x, z, o+x+8, z+3, FLOOR+y, c + "_terracotta")

        room(o, 14, 14, 11, 11, "bricks", "oak_planks")
        room(o, 27, 17, 10, 10, "quartz_block", "white_concrete")

        for dx, dz in ((0,0),(1,0),(-1,0),(0,1),(0,-1)):
            put(o+32+dx, FLOOR, 24+dz, "red_concrete")

        for x in (8, 12, 38):
            fill(o+x, 14, o+x+1, 14, FLOOR+1, "barrel")

    elif i == 1:
        for k in range(2, 46):
            for c in (12, 24, 36):
                put(o+k, FLOOR, c, "sea_lantern" if k % 6 == 0 else "cyan_concrete")

        for x in range(6, 43, 6):
            for z in (6, 7, 8, 30, 31, 32, 40, 41, 42):
                for y in (1, 2):
                    put(o+x, FLOOR+y, z, "observer")

        room(o, 19, 15, 11, 9, "tinted_glass", "polished_blackstone")

    elif i == 2:
        fill(o+1, 22, o+46, 26, FLOOR, "dirt_path")
        room(o, 20, 9, 13, 12, "stripped_oak_log", "spruce_planks")
        room(o, 5, 32, 9, 8, "cobblestone", "stone")
        room(o, 34, 33, 9, 8, "cobblestone", "stone")
        fill(o+19, 33, o+29, 42, FLOOR, "farmland")
        fill(o+19, 33, o+29, 42, FLOOR+1, "wheat")

        for _ in range(45):
            x = rnd.randrange(2, 46)
            z = rnd.choice([rnd.randrange(2, 7), rnd.randrange(44, 46)])
            put(o+x, FLOOR+1, z, "oak_leaves[persistent=true]")

    else:
        fill(o+1, 1, o+46, 46, FLOOR, "water")
        fill(o+1, 1, o+46, 46, FLOOR-1, "prismarine")
        fill(o+2, 18, o+14, 30, FLOOR, "smooth_stone")
        fill(o+14, 23, o+34, 25, FLOOR, "spruce_planks")
        fill(o+16, 12, o+30, 23, FLOOR, "smooth_stone")
        fill(o+32, 17, o+45, 31, FLOOR, "smooth_stone")
        fill(o+22, 25, o+24, 34, FLOOR, "spruce_planks")
        fill(o+16, 34, o+32, 43, FLOOR, "light_gray_concrete")

        for x in range(18, 31, 3):
            fill(o+x, 36, o+x+1, 41, FLOOR+1, "daylight_detector")

        for x, z in ((2,18),(14,30),(16,12),(30,12),(45,17),(45,31)):
            put(o+x, FLOOR+1, z, "lantern")

    # Sparse warm light sources: lanterns mark important routes and
    # gathering points; individual torches provide smaller pools of light.
    # All lights are placed as real world blocks, so Minecraft's block-light
    # system can illuminate nearby terrain when the shader is enabled.
    def lantern(x, z):
        put(o+x, FLOOR+1, z, "lantern")

    def torch(x, z):
        put(o+x, FLOOR+1, z, "torch")

    if i == 0:
        # Market / waterfront district: light the main approaches and rooms.
        for x, z in ((5, 18), (12, 27), (24, 18), (39, 27),
                     (5, 34), (22, 34), (39, 18)):
            lantern(x, z)
        for x, z in ((18, 13), (25, 14), (38, 31), (10, 36)):
            torch(x, z)

    elif i == 1:
        # Industrial district: widely spaced lights along the long lanes.
        for x, z in ((5, 5), (23, 5), (42, 5), (5, 20),
                     (42, 20), (5, 44), (23, 44), (42, 44)):
            lantern(x, z)
        for x, z in ((14, 12), (34, 12), (14, 36), (34, 36)):
            torch(x, z)

    elif i == 2:
        # Village: lanterns flank the dirt road and light the farm buildings.
        for x, z in ((8, 21), (17, 27), (29, 21), (39, 27),
                     (18, 31), (31, 31)):
            lantern(x, z)
        for x, z in ((12, 20), (24, 20), (36, 20),
                     (12, 27), (24, 27), (36, 27),
                     (19, 8), (33, 38)):
            torch(x, z)

    else:
        # Waterfront / industrial platform: keep lights on solid walkways.
        for x, z in ((3, 18), (14, 30), (16, 11), (30, 11),
                     (45, 17), (45, 31), (20, 35), (28, 35)):
            lantern(x, z)
        for x, z in ((8, 18), (14, 25), (34, 25), (40, 31)):
            torch(x, z)

    # Gold = onward; copper = back.
    for present, x, b in (
        (i > 0, 4, "waxed_copper_block"),
        (i < 3, 43, "gold_block")
    ):
        if present:
            fill(o+x-1, 23, o+x+1, 25, FLOOR, b)
            for y in (1, 2):
                put(o+x, FLOOR+y, 24, "air")

# ---- entities ----
NPCS = [
    (0,"vex","Vex",19.5,19.5,"cleric"),
    (0,"mara","Mara",31.5,21.5,"farmer"),
    (1,"ada","Ada",24.5,20.5,"librarian"),
    (2,"ivo","Ivo",26.5,18.5,"cartographer"),
    (3,"sol","Sol",22.5,18.5,"toolsmith")
]

def villager(i, key, label, x, z, job):
    u = uuid.uuid5(uuid.NAMESPACE_DNS, key).bytes
    return {
        "id": "minecraft:villager",
        "UUID": Ints(struct.unpack(">4i", u)),
        "Pos": [float(i*SPACING + x), float(FLOOR+1), float(z)],
        "Motion": [0.0, 0.0, 0.0],
        "Rotation": [Float(0), Float(0)],
        "NoAI": Byte(1),
        "Invulnerable": Byte(1),
        "Silent": Byte(1),
        "PersistenceRequired": Byte(1),
        "CustomNameVisible": Byte(1),
        "CustomName": '{"text":"%s [E]","font":"agoristprotocol:ospixel","color":"gold"}' % label,
        "VillagerData": {
            "profession": "minecraft:" + job,
            "level": 5,
            "type": "minecraft:plains"
        },
        "Tags": ["agorist_npc"]
    }

# ---- chunks and regions ----
def state(s):
    if "[" not in s:
        return {"Name": s}
    n, props = s[:-1].split("[")
    return {"Name": n, "Properties": dict(p.split("=") for p in props.split(","))}

def chunk(cx, cz):
    sections = []
    for sy in (3, 4):
        cells = [
            blocks.get((cx*16+x, sy*16+y, cz*16+z), "minecraft:air")
            for y in range(16)
            for z in range(16)
            for x in range(16)
        ]
        pal = sorted(set(cells))
        states = {"palette": [state(p) for p in pal]}

        if len(pal) > 1:
            bits = max(4, (len(pal)-1).bit_length())
            per = 64 // bits
            index = {p: n for n, p in enumerate(pal)}
            data = Longs()

            for s in range(0, 4096, per):
                v = 0
                for n, c in enumerate(cells[s:s+per]):
                    v |= index[c] << (n*bits)
                data.append(v - (1 << 64) if v >= 1 << 63 else v)

            states["data"] = data

        sections.append({
            "Y": Byte(sy),
            "block_states": states,
            "biomes": {"palette": ["minecraft:the_void"]}
        })

    return {
        "DataVersion": DV,
        "xPos": cx,
        "yPos": -4,
        "zPos": cz,
        "Status": "minecraft:full",
        "sections": sections
    }

def region(path, chunks):
    locs = bytearray(4096)
    times = bytearray(4096)
    body = bytearray()
    sector = 2

    for (cx, cz), data in chunks.items():
        comp = zlib.compress(nbt(data))
        rec = struct.pack(">iB", len(comp)+1, 2) + comp
        n = (len(rec)+4095) // 4096
        k = 4 * ((cx & 31) + (cz & 31) * 32)
        locs[k:k+4] = struct.pack(">I", sector << 8 | n)
        times[k:k+4] = struct.pack(">I", int(time.time()))
        body += rec.ljust(n*4096, b"\0")
        sector += n

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(bytes(locs + times + body))

def level():
    flat = {
        "type": "minecraft:flat",
        "settings": {
            "biome": "minecraft:the_void",
            "features": Byte(0),
            "lakes": Byte(0),
            "layers": [{"block": "minecraft:air", "height": 1}],
            "structure_overrides": []
        }
    }

    return {"Data": {
        "version": 19133,
        "DataVersion": DV,
        "LevelName": "The Agorist Protocol",
        "initialized": Byte(1),
        "Version": {
            "Id": DV,
            "Name": "1.21.1",
            "Series": "main",
            "Snapshot": Byte(0)
        },
        "GameType": 2,
        "Difficulty": Byte(0),
        "allowCommands": Byte(0),
        "hardcore": Byte(0),
        "SpawnX": 19,
        "SpawnY": FLOOR+1,
        "SpawnZ": 27,
        "Time": Long(0),
        "DayTime": Long(0),
        "LastPlayed": Long(int(time.time()*1000)),
        "LevelName": "The Agorist Protocol",
        "DataPacks": {
            "Enabled": ["vanilla"],
            "Disabled": []
        },
        "WorldGenSettings": {
            "seed": Long(0),
            "generate_features": Byte(0),
            "bonus_chest": Byte(0),
            "dimensions": {
                "minecraft:overworld": {
                    "type": "minecraft:overworld",
                    "generator": flat
                },
                "minecraft:the_nether": {
                    "type": "minecraft:the_nether",
                    "generator": {
                        "type": "minecraft:noise",
                        "settings": "minecraft:nether",
                        "biome_source": {
                            "type": "minecraft:fixed",
                            "biome": "minecraft:nether_wastes"
                        }
                    }
                },
                "minecraft:the_end": {
                    "type": "minecraft:the_end",
                    "generator": {
                        "type": "minecraft:noise",
                        "settings": "minecraft:end",
                        "biome_source": {
                            "type": "minecraft:the_end"
                        }
                    }
                }
            }
        },
        "GameRules": {},
        "Player": {},
        "SpawnAngle": Float(0),
        "WanderingTraderSpawnChance": 0,
        "WanderingTraderSpawnDelay": 0,
        "WanderingTraderId": [0,0,0,0],
        "ScheduledEvents": [],
        "DataVersion": DV
    }}

def main():
    out = pathlib.Path(sys.argv[1] if len(sys.argv)>1 else "TheAgoristProtocol")
    out.mkdir(parents=True, exist_ok=True)

    for i in range(4):
        district(i)

    chunks = {}
    for cx in range(16):
        for cz in range(3):
            if any(
                (cx*16+x, y, cz*16+z) in blocks
                for x in range(16) for y in range(48, 80) for z in range(16)
            ):
                chunks[cx, cz] = chunk(cx, cz)

    # Split chunks into the appropriate region files.
    grouped = {}
    for (cx, cz), data in chunks.items():
        grouped.setdefault((cx//32, cz//32), {})[cx, cz] = data

    for (rx, rz), group in grouped.items():
        region(out / "region" / f"r.{rx}.{rz}.mca", group)

    entities = {}
    for i, key, label, x, z, job in NPCS:
        cx = int(i*SPACING+x)//16
        cz = int(z)//16
        entities.setdefault((cx, cz), []).append(
            villager(i, key, label, x, z, job)
        )

    for (cx, cz), values in entities.items():
        data = {
            "DataVersion": DV,
            "Position": [cx, cz],
            "Entities": values
        }
        region(
            out / "entities" / f"r.{cx//32}.{cz//32}.mca",
            {(cx, cz): data}
        )

    # The client recognises this marker and activates the game.
    (out / "agorist_map.txt").write_text(
        "The Agorist Protocol map marker\n",
        encoding="utf-8"
    )
    (out / "level.dat").write_bytes(gzip.compress(nbt(level())))

    print("Map generated:", out.resolve())

if __name__ == "__main__":
    main()
