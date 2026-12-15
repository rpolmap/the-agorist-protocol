extends Node2D

@onready var world_renderer: WorldRenderer = $WorldRenderer
@onready var dialogue_ui: DialogueUI = $UI/DialogueUI

func _ready() -> void:
	EventBus.dialogue_requested.connect(_on_dialogue_requested)
	EventBus.raid_triggered.connect(_on_raid)
	EventBus.zone_changed.connect(_on_zone_changed)
	_spawn_vex()
	call_deferred("_opening_scene")

func _spawn_vex() -> void:
	var vex := NPC.new()
	vex.npc_id = "vex"
	vex.display_name = "Vex"
	vex.dialogue_root = "vex_intro"
	vex.color = Color(0.75, 0.30, 0.85)
	vex.position = Vector2(640, 320)
	add_child(vex)

func _opening_scene() -> void:
	if not GameState.get_flag("met_vex", false):
		EventBus.dialogue_requested.emit("vex_intro")
	else:
		EventBus.notification.emit("You are in the %s." % GameState.zone)

func _on_dialogue_requested(node_id: String) -> void:
	dialogue_ui.start_dialogue(node_id)

func _on_raid() -> void:
	GameState.change_heat(-15.0)
	GameState.change_xmr(-20.0)
	EventBus.notification.emit("GHD RAID - you paid a bribe to escape. (-15 Heat, -20 XMR-X)")

func _on_zone_changed(_new_zone: String) -> void:
	world_renderer.queue_redraw()
