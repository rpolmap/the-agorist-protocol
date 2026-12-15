extends Node
## Local save/load + Base64 export/import (no cloud).

const SAVE_PATH := "user://agorist_save.json"
const SLOT_PATHS := [
	"user://agorist_slot_1.json",
	"user://agorist_slot_2.json",
	"user://agorist_slot_3.json"
]

func _slot_path(slot: int) -> String:
	return SAVE_PATH if slot == 0 else SLOT_PATHS[slot - 1]

func save_game(slot: int = 0) -> bool:
	var f := FileAccess.open(_slot_path(slot), FileAccess.WRITE)
	if f == null:
		return false
	f.store_string(JSON.stringify(GameState.to_dict(), "  "))
	f.close()
	return true

func load_game(slot: int = 0) -> bool:
	var path := _slot_path(slot)
	if not FileAccess.file_exists(path):
		return false
	var f := FileAccess.open(path, FileAccess.READ)
	if f == null:
		return false
	var text := f.get_as_text()
	f.close()
	var parsed = JSON.parse_string(text)
	if typeof(parsed) != TYPE_DICTIONARY:
		return false
	GameState.from_dict(parsed)
	return true

func has_save(slot: int = 0) -> bool:
	return FileAccess.file_exists(_slot_path(slot))

func export_save_base64() -> String:
	var json_str := JSON.stringify(GameState.to_dict())
	return Marshalls.raw_to_base64(json_str.to_utf8_buffer())

func import_save_base64(b64: String) -> bool:
	b64 = b64.strip_edges()
	var bytes := Marshalls.base64_to_raw(b64)
	if bytes.size() == 0:
		return false
	var parsed = JSON.parse_string(bytes.get_string_from_utf8())
	if typeof(parsed) != TYPE_DICTIONARY:
		return false
	if int(parsed.get("version", 0)) < 1:
		return false
	GameState.from_dict(parsed)
	save_game(0)
	return true

func export_to_file() -> String:
	var path := "user://agorist_save_export.txt"
	var f := FileAccess.open(path, FileAccess.WRITE)
	if f == null:
		return ""
	f.store_string(export_save_base64())
	f.close()
	return path
