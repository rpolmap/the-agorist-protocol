extends Control
class_name DialogueUI

var story_data: Dictionary = {}
var current_node: Dictionary = {}
var current_id: String = ""

var panel: PanelContainer
var title_label: Label
var text_label: RichTextLabel
var choices_box: VBoxContainer

func _ready() -> void:
	add_to_group("dialogue")
	visible = false
	_load_story_data()
	_build_ui()

func _load_story_data() -> void:
	story_data = {}
	if not FileAccess.file_exists("res://data/story_data.json"):
		return
	var f := FileAccess.open("res://data/story_data.json", FileAccess.READ)
	if f == null:
		return
	var parsed = JSON.parse_string(f.get_as_text())
	f.close()
	story_data = parsed if typeof(parsed) == TYPE_DICTIONARY else {}

func _build_ui() -> void:
	panel = PanelContainer.new()
	panel.anchor_left = 0.10
	panel.anchor_top = 0.50
	panel.anchor_right = 0.90
	panel.anchor_bottom = 0.95
	var style := StyleBoxFlat.new()
	style.bg_color = Color(0.03, 0.04, 0.07, 0.96)
	style.border_color = Color(0.25, 0.85, 0.55)
	style.set_border_width_all(2)
	style.set_corner_radius_all(4)
	style.set_content_margin_all(16)
	panel.add_theme_stylebox_override("panel", style)
	add_child(panel)

	var vbox := VBoxContainer.new()
	panel.add_child(vbox)

	title_label = Label.new()
	title_label.add_theme_color_override("font_color", Color(0.30, 0.95, 0.60))
	title_label.add_theme_font_size_override("font_size", 16)
	vbox.add_child(title_label)

	text_label = RichTextLabel.new()
	text_label.bbcode_enabled = true
	text_label.fit_content = true
	text_label.custom_minimum_size = Vector2(0, 90)
	text_label.add_theme_color_override("default_color", Color(0.90, 0.90, 0.85))
	text_label.add_theme_font_size_override("normal_font_size", 15)
	vbox.add_child(text_label)

	choices_box = VBoxContainer.new()
	vbox.add_child(choices_box)

func start_dialogue(node_id: String) -> void:
	if not story_data.has("dialogues") or not story_data["dialogues"].has(node_id):
		EventBus.notification.emit("No dialogue entry for '%s'" % node_id)
		return
	current_id = node_id
	current_node = story_data["dialogues"][node_id]
	visible = true
	_display_node()

func _display_node() -> void:
	title_label.text = "> %s" % current_node.get("speaker", "???")
	text_label.text = current_node.get("text", "...")
	for c in choices_box.get_children():
		c.queue_free()
	var choices: Array = current_node.get("choices", [])
	if choices.is_empty():
		var btn := Button.new()
		btn.text = "[Close]"
		btn.custom_minimum_size = Vector2(0, 44)
		btn.pressed.connect(_close)
		choices_box.add_child(btn)
		return
	for i in range(choices.size()):
		var ch: Dictionary = choices[i]
		var btn := Button.new()
		btn.text = str(ch.get("text", "..."))
		btn.custom_minimum_size = Vector2(0, 44)
		btn.pressed.connect(_on_choice.bind(i))
		choices_box.add_child(btn)

func _on_choice(idx: int) -> void:
	var choices: Array = current_node.get("choices", [])
	if idx < 0 or idx >= choices.size():
		return
	var ch: Dictionary = choices[idx]
	if ch.has("conditions") and not _check_conditions(ch["conditions"]):
		EventBus.notification.emit("Requirements not met.")
		return
	if ch.has("effects"):
		_apply_effects(ch["effects"])
	var next_id: String = str(ch.get("next", ""))
	if next_id == "" or next_id == "END":
		_close()
	elif story_data["dialogues"].has(next_id):
		current_node = story_data["dialogues"][next_id]
		current_id = next_id
		_display_node()
	else:
		_close()

func _check_conditions(conds: Dictionary) -> bool:
	for k in conds:
		var v = conds[k]
		match k:
			"min_reputation":
				if GameState.reputation < float(v): return false
			"max_heat":
				if GameState.heat > float(v): return false
			"min_xmr":
				if GameState.net_worth_xmr < float(v): return false
			"min_collapse":
				if GameState.collapse_index < float(v): return false
			"flag":
				if not GameState.get_flag(str(v), false): return false
	return true

func _apply_effects(effects: Dictionary) -> void:
	if effects.has("xmr"):        GameState.change_xmr(float(effects["xmr"]))
	if effects.has("gold"):       GameState.change_gold(float(effects["gold"]))
	if effects.has("heat"):       GameState.change_heat(float(effects["heat"]))
	if effects.has("reputation"): GameState.change_reputation(float(effects["reputation"]))
	if effects.has("collapse"):   GameState.change_collapse(float(effects["collapse"]))
	if effects.has("flag"):       GameState.set_flag(str(effects["flag"]), true)
	if effects.has("location"):   GameState.location = str(effects["location"])
	if effects.has("quest_complete"): GameState.complete_quest(str(effects["quest_complete"]))
	if effects.has("add_item"):
		var id := str(effects["add_item"])
		GameState.add_inventory({
			"id": id, "name": id.capitalize(),
			"type": "misc", "value": float(effects.get("item_value", 5.0))
		})

func _close() -> void:
	visible = false
	current_node = {}
