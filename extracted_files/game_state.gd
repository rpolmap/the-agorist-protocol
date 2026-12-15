extends Node

signal state_changed
signal heat_changed(value: float)
signal collapse_changed(value: float)

var location: String = "Docklands Container Market, New Veridia"
var net_worth_xmr: float = 0.0
var gold_grams: float = 0.0
var contraband_value: float = 0.0
var reputation: float = 50.0
var heat: float = 5.0
var collapse_index: float = 0.0
var act: int = 1
var inventory: Array = []
var assets: Array = []
var flags: Dictionary = {}
var completed_quests: Array = []
var zone: String = "underbelly"
var position_in_zone: Vector2 = Vector2(640, 360)

const SAVE_VERSION: int = 1

func _ready() -> void:
	reset_new_game()

func reset_new_game() -> void:
	location = "Docklands Container Market, New Veridia"
	net_worth_xmr = 42.0
	gold_grams = 0.0
	contraband_value = 0.0
	reputation = 50.0
	heat = 5.0
	collapse_index = 0.0
	act = 1
	inventory = [
		{"id": "encrypted_phone", "name": "Encrypted Phone", "type": "tool", "value": 3.0},
		{"id": "lockpick_kit", "name": "Lockpick Kit", "type": "tool", "value": 1.0}
	]
	assets = []
	flags = {"met_vex": false, "opening_choice": ""}
	completed_quests = []
	zone = "underbelly"
	position_in_zone = Vector2(640, 360)
	_emit_all()

func _emit_all() -> void:
	state_changed.emit()

func change_heat(amount: float) -> void:
	heat = clampf(heat + amount, 0.0, 100.0)
	if heat >= 100.0:
		heat = 60.0
		EventBus.raid_triggered.emit()
	_emit_all()
	heat_changed.emit(heat)

func change_collapse(amount: float) -> void:
	collapse_index = clampf(collapse_index + amount, 0.0, 100.0)
	_update_act()
	_emit_all()
	collapse_changed.emit(collapse_index)

func _update_act() -> void:
	var new_act: int = 1
	if collapse_index >= 90.0: new_act = 5
	elif collapse_index >= 70.0: new_act = 4
	elif collapse_index >= 45.0: new_act = 3
	elif collapse_index >= 20.0: new_act = 2
	if new_act != act:
		act = new_act
		EventBus.act_changed.emit(act)

func change_xmr(amount: float) -> void:
	net_worth_xmr = maxf(0.0, net_worth_xmr + amount)
	_emit_all()

func change_gold(amount: float) -> void:
	gold_grams = maxf(0.0, gold_grams + amount)
	_emit_all()

func change_reputation(amount: float) -> void:
	reputation = clampf(reputation + amount, 0.0, 100.0)
	_emit_all()

func change_contraband(amount: float) -> void:
	contraband_value = maxf(0.0, contraband_value + amount)
	_emit_all()

func add_inventory(item: Dictionary) -> void:
	inventory.append(item)
	if item.has("value"):
		contraband_value += float(item["value"])
	_emit_all()

func remove_inventory(item_id: String) -> bool:
	for i in range(inventory.size()):
		if str(inventory[i].get("id", "")) == item_id:
			var it: Dictionary = inventory[i]
			if it.has("value"):
				contraband_value = maxf(0.0, contraband_value - float(it["value"]))
			inventory.remove_at(i)
			_emit_all()
			return true
	return false

func has_item(item_id: String) -> bool:
	for it in inventory:
		if str(it.get("id", "")) == item_id:
			return true
	return false

func set_flag(key: String, value = true) -> void:
	flags[key] = value
	_emit_all()

func get_flag(key: String, default = null):
	return flags.get(key, default)

func complete_quest(quest_id: String) -> void:
	if quest_id not in completed_quests:
		completed_quests.append(quest_id)
		_emit_all()

func is_quest_completed(quest_id: String) -> bool:
	return quest_id in completed_quests

func to_dict() -> Dictionary:
	return {
		"version": SAVE_VERSION,
		"location": location,
		"net_worth_xmr": net_worth_xmr,
		"gold_grams": gold_grams,
		"contraband_value": contraband_value,
		"reputation": reputation,
		"heat": heat,
		"collapse_index": collapse_index,
		"act": act,
		"inventory": inventory.duplicate(true),
		"assets": assets.duplicate(true),
		"flags": flags.duplicate(true),
		"completed_quests": completed_quests.duplicate(true),
		"zone": zone,
		"position_in_zone": [position_in_zone.x, position_in_zone.y]
	}

func from_dict(d: Dictionary) -> void:
	location = str(d.get("location", "Docklands, New Veridia"))
	net_worth_xmr = clampf(float(d.get("net_worth_xmr", 0.0)), 0.0, 1e12)
	gold_grams = clampf(float(d.get("gold_grams", 0.0)), 0.0, 1e9)
	contraband_value = clampf(float(d.get("contraband_value", 0.0)), 0.0, 1e12)
	reputation = clampf(float(d.get("reputation", 50.0)), 0.0, 100.0)
	heat = clampf(float(d.get("heat", 0.0)), 0.0, 100.0)
	collapse_index = clampf(float(d.get("collapse_index", 0.0)), 0.0, 100.0)
	act = clampi(int(d.get("act", 1)), 1, 5)
	inventory = d.get("inventory", [])
	assets = d.get("assets", [])
	flags = d.get("flags", {})
	completed_quests = d.get("completed_quests", [])
	zone = str(d.get("zone", "underbelly"))
	var pos = d.get("position_in_zone", [640, 360])
	if typeof(pos) == TYPE_ARRAY and pos.size() >= 2:
		position_in_zone = Vector2(float(pos[0]), float(pos[1]))
	_emit_all()
