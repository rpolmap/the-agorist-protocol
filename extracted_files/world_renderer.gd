extends Node2D
class_name WorldRenderer
## Procedural pixel-art tile renderer. Needs zero external assets.

const TILE_SIZE: int = 32
const ZONE_LAYOUTS := {
	"underbelly":  {"size": Vector2i(40, 22), "default": "floor"},
	"mesh":        {"size": Vector2i(40, 22), "default": "node"},
	"borderlands": {"size": Vector2i(40, 22), "default": "sand"},
	"high_seas":   {"size": Vector2i(40, 22), "default": "water"}
}
const BLOCKED := ["wall", "water", "market", "vendor"]

const TILE_COLORS := {
	"floor":  Color(0.15, 0.14, 0.20),
	"wall":   Color(0.07, 0.07, 0.11),
	"water":  Color(0.06, 0.10, 0.16),
	"market": Color(0.22, 0.18, 0.14),
	"vendor": Color(0.35, 0.28, 0.10),
	"alley":  Color(0.10, 0.10, 0.14),
	"node":   Color(0.10, 0.18, 0.24),
	"sand":   Color(0.28, 0.24, 0.18),
	"road":   Color(0.18, 0.18, 0.22),
	"grass":  Color(0.12, 0.20, 0.12)
}

var world_size: Vector2i = Vector2i(40, 22)
var tiles: Array = []
var current_zone: String = "underbelly"

func _ready() -> void:
	add_to_group("world")
	EventBus.zone_changed.connect(set_zone)
	set_zone("underbelly")

func set_zone(zone_id: String) -> void:
	if not ZONE_LAYOUTS.has(zone_id):
		zone_id = "underbelly"
	current_zone = zone_id
	GameState.zone = zone_id
	world_size = ZONE_LAYOUTS[zone_id]["size"]
	_generate_layout(zone_id)
	queue_redraw()

func is_walkable(pos: Vector2) -> bool:
	var tx: int = int(floor(pos.x / TILE_SIZE))
	var ty: int = int(floor(pos.y / TILE_SIZE))
	if tx < 0 or ty < 0 or tx >= world_size.x or ty >= world_size.y:
		return false
	return not (tiles[ty][tx] in BLOCKED)

func _generate_layout(zone_id: String) -> void:
	tiles.clear()
	for y in range(world_size.y):
		var row: Array = []
		for x in range(world_size.x):
			row.append(ZONE_LAYOUTS[zone_id]["default"])
		tiles.append(row)

	var rng := RandomNumberGenerator.new()
	rng.seed = hash(zone_id)

	match zone_id:
		"underbelly":
			for y in range(world_size.y):
				for x in range(world_size.x):
					if y < 2 or y >= world_size.y - 2 or x < 2 or x >= world_size.x - 2:
						tiles[y][x] = "wall"
			for col in [10, 20, 30]:
				for y in range(3, world_size.y - 3):
					tiles[y][col] = "alley"
			for i in range(9):
				var mx := 4 + i * 4
				if mx + 2 < world_size.x - 2:
					tiles[5][mx] = "market"
					tiles[6][mx] = "vendor"
					tiles[5][mx + 1] = "market"
		"mesh":
			for y in range(world_size.y):
				for x in range(world_size.x):
					if y < 2 or y >= world_size.y - 2 or x < 2 or x >= world_size.x - 2:
						tiles[y][x] = "wall"
					elif x % 6 == 0 and y % 6 == 0:
						tiles[y][x] = "floor"
		"borderlands":
			for y in range(world_size.y):
				for x in range(world_size.x):
					if y == 10:
						tiles[y][x] = "road"
					elif rng.randf() < 0.08:
						tiles[y][x] = "grass"
		"high_seas":
			for y in range(world_size.y):
				for x in range(world_size.x):
					if y == 10 or y == 11:
						tiles[y][x] = "floor"

func _draw() -> void:
	for y in range(world_size.y):
		for x in range(world_size.x):
			var t: String = tiles[y][x]
			var col: Color = TILE_COLORS.get(t, Color.BLACK)
			var rect := Rect2(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE)
			draw_rect(rect, col)
			draw_rect(rect, col.darkened(0.18), false, 1.0)
	draw_rect(Rect2(0, 0, world_size.x * TILE_SIZE, 2), Color(0.3, 0.8, 0.6, 0.05))
