# Bluetooth link between the app and the AT-Buddy device

How a phone finds a board, gets its permission and receives the readings. For the short version, see [How it works](../README.md#how-it-works).

| Side | Code |
|---|---|
| Device | [`phone_link.h`](../esp32-T-P/phone_link.h) (who can use the board), [`ble_server.h`](../esp32-T-P/ble_server.h) (Bluetooth), [`ble_packet.h`](../esp32-T-P/ble_packet.h) (reading) |
| App, package [`data`](../Altitudtracker/shared/src/commonMain/kotlin/com/puzzlebench/ai/altitudtracker/data) | `LinkProtocol.kt`, `BluetoothAltitudeLink.kt`, `SensorPacket.kt` |

The format is defined on the device side. The tests of both sides check the same sample bytes, so change both together.

## Service

The device is the Bluetooth Low Energy server and accepts one phone at a time. It announces the service UUID, and its name in the scan response, because both do not fit in one message. The app searches by the UUID, not by the name.

All the UUIDs have the form `7a1e000X-8d2c-4b6f-9a35-1f0c5e2d7b90`:

| X | Characteristic | Operations | Use |
|---|---|---|---|
| 1 | (service) | | |
| 2 | Reading | Notify | The reading, once per second |
| 3 | Simulation | Write | One byte: the case to simulate, or 0 to go back to the real readings |
| 4 | Link | Write, notify | Linking and name of the board |

## First link

```mermaid
sequenceDiagram
    actor User
    participant App
    participant Device as AT-Buddy device

    User->>App: Connect
    App->>Device: Search by service UUID
    Device-->>App: Name, such as AT-Buddy-F2A
    User->>App: Chooses the board
    App->>Device: Connect and turn on the Link notifications
    App->>Device: HELLO + key of the phone
    Note over Device: Unknown key: shows a random code
    Device-->>App: CODE_NEEDED + name
    User->>App: Types the 4 digits
    App->>Device: CODE + digits
    alt Correct code
        Note over Device: Saves the key in flash memory
        Device-->>App: READY + name
        Note over App: Remembers the board
        loop Every second
            Device-->>App: Reading, 20 bytes
        end
    else Wrong code
        Device-->>App: WRONG_CODE + name
        Note over Device: The third mistake changes the code
    end
```

- **Key of the phone:** 16 random bytes, created the first time the app needs them and kept on the phone. The device recognizes the phone by this key, not by its Bluetooth address.
- **Time limit:** a phone that is not linked 90 seconds after connecting is disconnected, so that it does not block the only connection. Typing a wrong code does not restart the time.
- **Memory:** the device keeps the last four linked phones. A fifth one replaces the oldest.
- **Permission:** it belongs to one connection. Until the answer is `READY`, the device sends no readings and ignores simulation and name changes.

## Next connections

```mermaid
sequenceDiagram
    participant App
    participant Device as AT-Buddy device

    App->>Device: Search the remembered board and connect
    App->>Device: HELLO + key of the phone
    Note over Device: Known key: no code
    Device-->>App: READY + name
    loop Every second
        Device-->>App: Reading, 20 bytes
    end
    Note over App,Device: The connection drops
    Note over App: Keeps the last values, marked as not live
    Note over Device: Announces itself again
    loop Until it connects
        App->>Device: Connect, with 3 seconds between attempts
    end
    App->>Device: HELLO + key of the phone
    Device-->>App: READY + name
```

`HELLO` goes first on every connection, also after a drop.

## States of the app

`MonitorViewModel` turns the events of the link into these states:

```mermaid
stateDiagram-v2
    [*] --> Disconnected
    Disconnected --> Searching: Connect
    Searching --> Connecting: board found
    Searching --> Disconnected: not found in 15 s
    Connecting --> Connected: connected
    Connecting --> Disconnected: failed
    Connected --> Reconnecting: connection lost
    Reconnecting --> Connected: connected again
    Connected --> Disconnected: Disconnect, or no code in time
    Reconnecting --> Disconnected: Disconnect
```

The code is asked for inside *Connected* (`codeStep`): needed, checking or wrong. The person can also press Cancel while searching or connecting.

## Messages

All the numbers are little-endian.

### Link: from the app

| First byte | Message | Then | Accepted |
|---|---|---|---|
| 1 | `HELLO` | Key of the phone, 16 bytes | Always |
| 2 | `CODE` | Code, uint32 | After `HELLO`, if not linked yet |
| 3 | `NAME` | New name, UTF-8, 1 to 19 bytes | Only from a linked phone |

### Link: answer of the device

One status byte and the current name of the board, up to 20 bytes in total.

| First byte | Status |
|---|---|
| 1 | `CODE_NEEDED` |
| 2 | `READY` |
| 3 | `WRONG_CODE` |

### Reading

20 bytes, the most that fits in one notification without negotiating a larger size.

| Byte | Content | Type |
|---|---|---|
| 0 | Version of the format, 1 | uint8 |
| 1 | Flags | bits |
| 2 | Alert level, 1 to 5, or 0 if unknown | uint8 |
| 3 | Sea level advice: 0 none, 1 moderate, 2 moderate to high | uint8 |
| 4 | Temperature, 0.1 °C | int16 |
| 6 | Altitude, m | int16 |
| 8 | Altitude of last night (origin), m | int16 |
| 10 | Highest point, m | int16 |
| 12 | Sleeping altitude, m | int16 |
| 14 | Accumulated ascent, m | int16 |
| 16 | Pressure, 0.1 hPa | uint16 |
| 18 | Nights in a row above 2,500 m | uint8 |
| 19 | Simulated case, from 1, or 0 for real data | uint8 |

| Flag | Meaning |
|---|---|
| Bit 0 | The temperature is valid |
| Bit 1 | Altitude, pressure and level are valid |
| Bit 2 | At least one night was recorded |
| Bit 3 | A rest night is suggested |
| Bit 4 | 24 hours without recording a night |

The device calculates the alert level. The app only shows it. If the version is not 1, or the altitude is valid but the level is not from 1 to 5, the app disconnects and says that the board is not compatible.

## Security

The code avoids mix-ups between boards: whoever links a phone must see the display. It is not protection against an attacker, because the messages, including the key of the phone, travel without encryption.
