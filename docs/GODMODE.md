# God mode for playtesting

Stay in Adventure mode so enemies can see and target you normally. Run these commands in game.

| Command | Effect |
| --- | --- |
| `/warmind god on` | Block incoming damage events for yourself until you disconnect or turn protection off. |
| `/warmind god status` | Check your protection without changing it. |
| `/warmind god off` | Return to normal damage rules. |

`/warmind godmode` is an alias. The command uses normal Warmind command access. Enabling protection also requires `warmind.god`. No other player is affected. Protection resets on disconnect or plugin shutdown. Course changes and test clear do not switch it off.

The damage filter leaves game mode, visibility, targeting, outgoing attacks and current health alone. This does not restore health, make Creative players targetable, or prevent direct health edits outside the damage system.

## Live check

Enable protection and approach a hostile skeleton in Adventure mode outside Switchback. Confirm it chases, swings and leaves health unchanged. Look for `god_block` events in the recorder. Move to safety before switching off. Verify status is off after reconnecting.
