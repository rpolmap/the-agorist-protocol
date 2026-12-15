extends Node
## Central signal hub.

@warning_ignore("unused_signal")
signal raid_triggered
@warning_ignore("unused_signal")
signal dialogue_requested(node_id: String)
@warning_ignore("unused_signal")
signal zone_changed(new_zone: String)
@warning_ignore("unused_signal")
signal notification(text: String)
@warning_ignore("unused_signal")
signal act_changed(new_act: int)
@warning_ignore("unused_signal")
signal interact_requested
@warning_ignore("unused_signal")
signal zone_cycle_requested
