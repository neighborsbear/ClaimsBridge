# Claims Bridge

[Open Parties and Claims](https://modrinth.com/mod/open-parties-and-claims)의 땅 보호가 정착지, 열기구, 배와 함께 제대로 작동하게 하는 호환 모드입니다. Minecraft 1.21.1, NeoForge 21.1.100 이상에서 씁니다.

Open Parties and Claims(0.33.0 이상)는 꼭 필요합니다. 나머지는 설치되어 있을 때만 연결됩니다.

| 모드 | 하는 일 |
| --- | --- |
| MineColonies 1.1.1300 이상 | 플레이어의 정착지 창설을 막습니다. 이미 있는 정착지에서 무엇을 할 수 있는지 설정으로 정하고, 시작 왕국은 부술 수 없게 지킵니다. 정착지와 마을의 땅은 개인이 차지할 수 없습니다. |
| Hot Air Balloons 0.0.31 이상 | 열기구를 놓은 사람을 주인으로 기억합니다. 풍선 부분을 눌러 보호를 우회하던 것도 막습니다. |
| Small Ships 2.0.2 이상 | 배를 놓거나 지은 사람을 주인으로 기억합니다. 짐칸, 대포, 조선소, 포탄도 땅 보호를 따릅니다. |
| Colony Dynasty 0.2.0 이상 | 양위, 후계, 반란, 관직으로 정착지를 손에 넣는 길을 막습니다. Colony Dynasty 자체는 바꾸지 않으며, 설정에서 끌 수 있습니다. |

## 기본 규칙

- **정착지**: 아무도 새로 세울 수 없습니다. 주민과 이야기하기, 상자 열기, 공격하기, 건물 부수기까지 됩니다. 정착지를 운영하는 권한은 주지 않습니다.
- **시작 왕국**: 문을 쓰고 주민과 이야기할 수 있지만 부수기, 놓기, 폭파, 상자 열기는 안 됩니다.
- **탈것**: 주인은 남의 땅에서도 자기 탈것을 타고 가져갈 수 있습니다. 주인이 타고 있으면 같은 파티원도 탈 수 있습니다. 남의 탈것은 그 땅의 규칙을 따르고, 주인 없는 땅에서는 보호하지 않습니다.
- 운영자(OP 2단계 이상)는 정착지를 세울 수 있습니다.

모두 `config/claims_bridge-common.toml`에서 바꿀 수 있습니다. 부수는 약탈을 막으려면 `settlementActions`에서 `BREAK_BLOCKS`, `BREAK_HUTS`, `PLACE_BLOCKS`, `FILL_BUCKET`, `EXPLODE`를 빼면 됩니다.

## 개인 땅 한도

한도는 Open Parties and Claims의 설정입니다. 서버를 한 번 켠 뒤 `config/openpartiesandclaims-server.toml`에서 아래 값을 고칩니다. 기본값은 500입니다.

```toml
maxPlayerClaims = 50
```

정착지의 땅은 이 수에 들어가지 않습니다. 아무도 차지하지 않은 땅은 보호되지 않습니다.

## 시작 왕국 만들기

1. 운영자 계정으로 정착지를 세웁니다. 주인은 계속 이 계정이어야 합니다. MineColonies의 `maxdistancefromworldspawn`(기본 30000)보다 먼 곳에는 운영자도 세울 수 없습니다.
2. `/oclaims server-claim-mode`를 치고 정착지 중심을 포함해 왕국 전체를 서버 땅으로 차지합니다. **중심이 서버 땅인 정착지가 시작 왕국입니다.** 끝나면 같은 명령으로 모드를 끕니다.
3. `world/serverconfig/openpartiesandclaims-server-claim-config.toml`에서 방문자에게 열어 줄 것을 `"E"`(모두)로 바꿉니다.

```toml
[playerConfig.claims.protection.exceptions.groups.block.interact]
    Doors = "E"
    Controls = "E"
```

`Chests`를 열면 물건을 가져갈 수 있고, `blocksByPlayers`를 열면 부술 수 있으니 그대로 두세요. 주민과의 대화는 이 모드가 따로 열어 줍니다.

## 알아 둘 점

- MineColonies는 기본 설정(`turnoffexplosionsincolonies`)에서 정착지 안의 폭발이 블록을 부수지 않게 합니다. 폭발로도 부수게 하려면 그 설정을 바꾸세요.
- 이 모드를 넣기 전에 놓인 탈것에는 주인이 없습니다. 다시 놓으면 기록됩니다.
- 다른 모드의 탈것은 엔티티 태그 `claims_bridge:ownable_vehicles`에, 차지할 수 없는 구조물은 구조물 태그 `claims_bridge:unclaimable`에 추가할 수 있습니다.
- 다른 모드에서는 `VehicleOwnership.getOwner`와 `setOwner`로 주인을 읽고 쓸 수 있습니다.

## 빌드와 시험

```
./gradlew build
./gradlew runGameTestServer
```

MIT 라이선스입니다. 연결하는 모드의 코드나 파일은 들어 있지 않습니다.
