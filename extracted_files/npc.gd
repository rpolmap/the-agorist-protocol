extends Node2D
class_name NPC

var npc_id: String = "npc"
var display_name: String = "Unknown"
var dialogue_root: String = ""
var color: Color = Color(0.9, 0.4, 0.6)

func get_dialogue_root() -> String:
	return dialogue_root

func _draw() -> void:
	draw_rect(Rect2(-8, -12, 16, 20), color)
	draw_rect(Rect2(-6, -16, 12, 6), Color(0.85, 0.75, 0.65))
	draw_rect(Rect2(-8, -12, 16, 20), color.darkened(0.3), false, 1.0)
	draw_string(ThemeDB.fallback_font, Vector2(-20, -22), display_name,
		HORIZONTAL_ALIGNMENT_LEFT, -1, 12, Color(0.9, 0.9, 0.7))
