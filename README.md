# MythicalMagnet

Plugin for the Mythical Magnet item. Right-click to turn it on/off and it pulls your drops to you. Shift + right-click opens a whitelist/blacklist menu.

## Features
- Toggle with right-click or `/magnet on` / `/magnet off`
- Only pulls your own items
- Whitelist or blacklist which items get pulled
- If your inventory is full, items land at your feet
- Works with Nexo (`mythical_magnet`), but Nexo isn't required

## Config
Settings are in `config.yml`. With Nexo you can also set them on the item:
```yaml
mythical_magnet:
  Mechanics:
    magnet:
      radius: 8
```

## Commands
- `/magnet` - open the menu
- `/magnet on|off|toggle`
- `/magnet give <player>` - admin
- `/magnet reload` - admin
