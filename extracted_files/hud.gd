extends Control
class_name HUD

var location_label: Label
var networth_label: Label
var gold_label: Label
var contraband_label: Label
var reputation_label: Label
var heat_label: Label
var collapse_label: Label
var act_label: Label
var notification_label: Label
var zone_label: Label

var _notif_timer: float = 0.0

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_build_ui()
	GameState.state_changed.connect(_refresh)
	EventBus.notification.connect(show_notification)
	EventBus.act_changed.connect(_on_act_changed)
	_refresh()

func _build_ui() -> void:
	var panel := PanelContainer.new()
	panel.position = Vector2(12, 12)
	panel.custom_minimum_size = Vector2(360, 220)
	panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var style := StyleBoxFlat.new()
	style.bg_color = Color(0.04, 0.04, 0.08, 0.88)
	style.border_color = Color(0.15, 0.75, 0.45)
	style.set_border_width_all(2)
	style.set_corner_radius_all(4)
	style.set_content_margin_all(10)
	panel.add_theme_stylebox_override("panel", style)
	add_child(panel)

	var vbox := VBoxContainer.new()
	vbox.mouse_filter = Control.MOUSE_FILTER_IGNORE
	panel.add_child(vbox)

	var title := Label.new()
	title.text = "THE AGORIST PROTOCOL"
	title.add_theme_color_override("font_color", Color(0.15, 0.9, 0.55))
	title.add_theme_font_size_override("font_size", 15)
	vbox.add_child(title)

	zone_label = _mk_label(vbox, "Zone: -", Color(0.7, 0.85, 0.95))
	location_label = _mk_label(vbox, "Location: -", Color(0.85, 0.85, 0.85))
	networth_label = _mk_label(vbox, "XMR-X: 0", Color(0.95, 0.80, 0.30))
	gold_label = _mk_label(vbox, "Gold: 0g", Color(1.0, 0.85, 0.20))
	contraband_label = _mk_label(vbox, "Contraband: 0", Color(0.90, 0.55, 0.45))
	reputation_label = _mk_label(vbox, "Reputation: 50", Color(0.40, 0.85, 1.00))
	heat_label = _mk_label(vbox, "Heat: 0%", Color(1.00, 0.35, 0.25))
	collapse_label = _mk_label(vbox, "Collapse: 0.0%", Color(0.75, 1.00, 0.55))
	act_label = _mk_label(vbox, "ACT I", Color(0.95, 0.90, 0.60))

	notification_label = Label.new()
	notification_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	notification_label.anchor_left = 0.0
	notification_label.anchor_top = 1.0
	notification_label.anchor_right = 1.0
	notification_label.anchor_bottom = 1.0
	notification_label.offset_left = 12
	notification_label.offset_top = -40
	notification_label.offset_right = -12
	notification_label.offset_bottom = -12
	notification_label.add_theme_color_override("font_color", Color(0.95, 0.95, 0.75))
	notification_label.add_theme_font_size_override("font_size", 14)
	add_child(notification_label)

	var btns := VBoxContainer.new()
	btns.anchor_left = 1.0
	btns.anchor_right = 1.0
	btns.anchor_top = 1.0
	btns.anchor_bottom = 1.0
	btns.offset_left = -130
	btns.offset_right = -12
	btns.offset_bottom = -48
	btns.grow_horizontal = Control.GROW_DIRECTION_BEGIN
	btns.grow_vertical = Control.GROW_DIRECTION_BEGIN
	add_child(btns)
	_mk_button(btns, "Talk (E)", func(): EventBus.interact_requested.emit())
	_mk_button(btns, "Zone (Z)", func(): EventBus.zone_cycle_requested.emit())
	_mk_button(btns, "Save", _on_save)
	_mk_button(btns, "Load", _on_load)

func _mk_button(parent: Node, text: String, cb: Callable) -> void:
	var b := Button.new()
	b.text = text
	b.focus_mode = Control.FOCUS_NONE
	b.custom_minimum_size = Vector2(118, 50)
	b.add_theme_font_size_override("font_size", 16)
	b.pressed.connect(cb)
	parent.add_child(b)

func _on_save() -> void:
	show_notification("Game saved." if SaveSystem.save_game() else "Save failed.")

func _on_load() -> void:
	if not SaveSystem.load_game():
		show_notification("No save found.")
		return
	var pos: Vector2 = GameState.position_in_zone
	EventBus.zone_changed.emit(GameState.zone)
	var p = get_tree().get_first_node_in_group("player")
	if p != null:
		p.position = pos
	GameState.position_in_zone = pos
	show_notification("Game loaded.")

func _mk_label(parent: Node, text: String, color: Color) -> Label:
	var l := Label.new()
	l.text = text
	l.add_theme_color_override("font_color", color)
	l.add_theme_font_size_override("font_size", 12)
	parent.add_child(l)
	return l

func _refresh() -> void:
	if zone_label == null:
		return
	var zone_names := {
		"underbelly": "The Underbelly",
		"mesh": "The Mesh",
		"borderlands": "The Borderlands",
		"high_seas": "The High Seas"
	}
	zone_label.text = "Zone: %s" % zone_names.get(GameState.zone, GameState.zone)
	location_label.text = "Location: %s" % GameState.location
	networth_label.text = "XMR-X: %.2f" % GameState.net_worth_xmr
	gold_label.text = "Gold: %.1fg" % GameState.gold_grams
	contraband_label.text = "Contraband: %.1f" % GameState.contraband_value
	reputation_label.text = "Reputation: %.0f" % GameState.reputation
	heat_label.text = "Heat: %.0f%%" % GameState.heat
	collapse_label.text = "Collapse: %.1f%%" % GameState.collapse_index
	var numerals := ["I", "II", "III", "IV", "V"]
	act_label.text = "ACT %s" % numerals[clampi(GameState.act, 1, 5) - 1]

func show_notification(text: String) -> void:
	if notification_label:
		notification_label.text = "> " + text
		_notif_timer = 4.0

func _on_act_changed(new_act: int) -> void:
	show_notification("Act %d: The Great Unbundling progresses." % new_act)

func _process(delta: float) -> void:
	if _notif_timer > 0.0:
		_notif_timer -= delta
		if _notif_timer <= 0.0 and notification_label:
			notification_label.text = ""
