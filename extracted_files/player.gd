extends CharacterBody2D
class_name Player
## Arrow keys / WASD, or hold mouse / finger to walk. E = talk, Z = cycle zones.

const SPEED: float = 220.0
const ZONE_ORDER := ["underbelly", "mesh", "borderlands", "high_seas"]

var _pointer_down: bool = false

func _ready() -> void:
	add_to_group("player")
	if GameState.position_in_zone != Vector2.ZERO:
		position = GameState.position_in_zone
	EventBus.interact_requested.connect(_try_interact)
	EventBus.zone_cycle_requested.connect(_cycle_zone)

func _dialogue_open() -> bool:
	var d = get_tree().get_first_node_in_group("dialogue")
	return d != null and d.visible

func _physics_process(delta: float) -> void:
	if _dialogue_open():
		return
	var input := Vector2.ZERO
	if Input.is_action_pressed("ui_right"): input.x += 1
	if Input.is_action_pressed("ui_left"):  input.x -= 1
	if Input.is_action_pressed("ui_down"):  input.y += 1
	if Input.is_action_pressed("ui_up"):    input.y -= 1
	if input == Vector2.ZERO and _pointer_down and Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT):
		var to_target: Vector2 = get_global_mouse_position() - global_position
		if to_target.length() > 8.0:
			input = to_target
	if input != Vector2.ZERO:
		input = input.normalized()
		var step: Vector2 = input * SPEED * delta
		var world = get_tree().get_first_node_in_group("world")
		var nx: Vector2 = position + Vector2(step.x, 0)
		if world == null or world.is_walkable(nx):
			position = nx
		var ny: Vector2 = position + Vector2(0, step.y)
		if world == null or world.is_walkable(ny):
			position = ny
	GameState.position_in_zone = position
	queue_redraw()

func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		_pointer_down = event.pressed
	elif event is InputEventKey and event.pressed and not event.echo:
		if event.keycode == KEY_Z:
			_cycle_zone()
		elif event.keycode == KEY_E or event.keycode == KEY_SPACE:
			_try_interact()

func _cycle_zone() -> void:
	if _dialogue_open():
		return
	var idx: int = ZONE_ORDER.find(GameState.zone)
	var next_zone: String = ZONE_ORDER[(idx + 1) % ZONE_ORDER.size()]
	EventBus.zone_changed.emit(next_zone)
	position = Vector2(640, 360)
	GameState.position_in_zone = position
	EventBus.notification.emit("Zone -> %s" % next_zone)

func _try_interact() -> void:
	if _dialogue_open():
		return
	if GameState.zone != "underbelly":
		EventBus.notification.emit("Nobody to talk to here yet.")
		return
	for n in get_parent().get_children():
		if n.has_method("get_dialogue_root") and n.position.distance_to(position) < 80.0:
			EventBus.dialogue_requested.emit(n.get_dialogue_root())
			return
	EventBus.notification.emit("Nobody close enough. Walk up to Vex.")

func _draw() -> void:
	draw_rect(Rect2(-8, -12, 16, 20), Color(0.15, 0.55, 0.35))
	draw_rect(Rect2(-6, -16, 12, 6), Color(0.35, 0.30, 0.28))
	draw_rect(Rect2(-8, -12, 16, 20), Color(0.05, 0.25, 0.15), false, 1.0)
