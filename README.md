# Open Parties and Claims Bridge

[Open Parties and Claims](https://modrinth.com/mod/open-parties-and-claims)의 땅 보호가 정착지, 배, 열기구, 수레와 함께 제대로 작동하게 하는 호환 모드입니다. Minecraft 1.21.1, NeoForge 21.1.100 이상에서 씁니다.

Open Parties and Claims를 만든 사람과는 관계없는 비공식 애드온입니다.

Open Parties and Claims(0.33.0 이상)는 꼭 필요합니다. 나머지는 설치되어 있을 때만 연결됩니다.

| 모드 | 하는 일 |
| --- | --- |
| Colony Dynasty 0.2.0 이상 | 시작 왕국에 두고 간 배, 열기구, 수레, 길들인 동물을 주인만 쓸 수 있게 지킵니다. 왕국 안에서는 플레이어끼리 다치게 할 수 없습니다. 왕국과 사람이 사는 마을의 땅은 개인이 차지할 수 없습니다. |
| Small Ships 2.0.2 이상 | 배를 놓거나 지은 사람을 주인으로 기억합니다. 짐칸, 대포, 조선소, 포탄도 땅 보호를 따릅니다. |
| Not So Small Ships 1.0.0 이상 | 짓기 시작한 사람이 배의 주인이 됩니다. 갑판에 놓은 상자와 닻도 배와 함께 지켜집니다. |
| Hot Air Balloons 0.0.31 이상 | 열기구를 놓은 사람을 주인으로 기억합니다. 풍선 부분을 눌러 보호를 우회하던 것도 막습니다. |
| Icy's Better Horses 2.5.0 이상 | 말에서 떼어 놓은 수레도 말 주인의 것으로 남습니다. 단축키로 보호를 우회해 짐을 여는 것을 막습니다. |
| Boundless Atlas, Map Atlases | 지도 화면에 땅과 파티 버튼을 넣습니다. |
| MineColonies 1.1.1300 이상 | 정착지에서 누구나 할 수 있는 일을 설정으로 정합니다. 정착지의 땅은 개인이 차지할 수 없습니다. |

## 기본 규칙

| 곳 | 부수기 | 남의 배, 열기구, 수레 | 플레이어끼리의 싸움 |
| --- | --- | --- | --- |
| 시작 왕국 | 안 됨 (Colony Dynasty가 막음) | 못 씀 | 안 됨 |
| 다른 마을과 정착지 | 됨 | 쓸 수 있음 | 됨 |
| 개인 땅 | 땅 주인의 설정을 따름 | 못 씀 | 됨 (땅 주인이 막을 수 있음) |
| 그 밖의 땅 | 됨 | 쓸 수 있음 | 됨 |

- 주인은 어느 땅에서든 자기 탈것을 쓰고 가져갈 수 있습니다.
- 주인이 타고 있으면 같은 파티원도 탈 수 있습니다. 시작 왕국에서 친구를 태우려면 먼저 파티를 맺으세요. Icy's Better Horses에서 믿는 사람으로 등록해도 시작 왕국에서 함께 쓸 수 있습니다.
- Open Parties and Claims의 기본값에서는 파티원이 서로의 개인 땅에서 부수기와 상자 열기를 모두 할 수 있습니다.
- 정착지를 세우거나 왕이 되는 것은 이 모드가 막지 않습니다. Colony Dynasty의 `realm.playerFounding`과 `realm.playerKings`를 `false`로 두세요.

- 땅 주인과 그 파티원도 자기 땅에 있는 남의 배, 열기구, 수레, 길들인 말을 쓰거나 부술 수 없습니다. 치우고 싶으면 그 청크를 놓아주세요. 주인 없는 땅에서는 누구나 쓸 수 있습니다.

## 설정

위의 규칙은 모두 켜고 끌 수 있습니다. 서버에서는 `config/claims_bridge-common.toml`을 고치고, 혼자 하는 월드에서는 모드 목록의 **설정**에서 바꿉니다. 서버에 접속한 채로 게임 화면에서 바꾼 규칙은 그 서버에 적용되지 않습니다.

| 설정 | 기본 | 하는 일 |
| --- | --- | --- |
| `settlements.preventKingdomClaims` | 켜짐 | 시작 왕국의 땅을 가질 수 없음 |
| `settlements.preventSettlementClaims` | 켜짐 | 정착지와 사람이 사는 마을의 땅을 가질 수 없음 |
| `settlements.preventStructureClaims` | 켜짐 | 마을 구조물의 땅을 가질 수 없음 |
| `settlements.settlementsSkipPlayerClaims` | 켜짐 | 커지는 정착지가 개인 땅을 건너뜀 |
| `settlements.visitorRules` | 켜짐 | 정착지에서 아래 두 목록을 따름. 끄면 MineColonies의 원래 권한을 씀 |
| `settlements.settlementActions` | 부수기까지 | 정착지에서 누구나 할 수 있는 일 |
| `settlements.kingdomActions` | 쓰기만 | 서버 땅으로 지정한 정착지에서 할 수 있는 일 |
| `startingKingdom.guardVehicles` | 켜짐 | 시작 왕국에 둔 배, 열기구, 수레를 지킴 |
| `startingKingdom.guardAnimals` | 켜짐 | 시작 왕국에 둔 길들인 동물을 지킴 |
| `startingKingdom.pvp` | 꺼짐 | 시작 왕국에서 플레이어끼리 싸울 수 있음 |
| `vehicles.ownersKeepVehicles` | 켜짐 | 주인은 남의 땅에서도 자기 탈것을 씀 |
| `vehicles.guardFromLandOwners` | 켜짐 | 땅 주인도 남의 배, 열기구, 수레를 못 씀 |
| `vehicles.guardMountsFromLandOwners` | 켜짐 | 땅 주인도 남의 길들인 말을 못 씀 |
| `vehicles.partyBoardsWithOwner` | 켜짐 | 주인이 타고 있으면 파티원도 탈 수 있음 |
| `vehicles.horseTrustCounts` | 켜짐 | Icy's Better Horses에서 믿는 사람도 쓸 수 있음 |
| `vehicles.operatorsBypass` | 켜짐 | 크리에이티브 모드의 운영자는 제한 없음 |

지도의 버튼은 각자 `config/claims_bridge-client.toml`에서 숨길 수 있고, 여는 키는 조작 설정에서 바꿉니다. 땅 한도, 눌러서 차지할 수 있는 거리, 개인 땅에서 막는 일은 Open Parties and Claims의 설정입니다.

MineColonies 정착지에서 부수는 약탈을 막으려면 `settlementActions`에서 `BREAK_BLOCKS`, `BREAK_HUTS`, `PLACE_BLOCKS`, `FILL_BUCKET`, `EXPLODE`를 빼면 됩니다.

## 땅과 파티 화면

`J` 키를 누르거나 지도 화면의 **땅과 파티** 버튼을 누르면 열립니다. 명령어 없이 마우스로 모두 할 수 있습니다. 지도 버튼은 Boundless Atlas와 Map Atlases의 지도에 나옵니다. 두 모드가 없어도 `J` 키로 쓸 수 있습니다.

- 주변 지도에서 왼쪽 버튼으로 누르거나 끌면 내 땅이 되고, 오른쪽 버튼으로 누르거나 끌면 놓아줍니다.
- 오른쪽 칸에서 파티를 만들고, 접속한 사람을 초대하고, 받은 초대를 수락합니다.
- Open Parties and Claims의 주요 안내와 메뉴를 한국어로 보여 줍니다.

## 개인 땅 한도

한도는 Open Parties and Claims의 설정입니다. 서버를 한 번 켠 뒤 `config/openpartiesandclaims-server.toml`에서 아래 값을 고칩니다. 기본값은 500입니다.

```toml
maxPlayerClaims = 50
```

정착지의 땅은 이 수에 들어가지 않습니다. 아무도 차지하지 않은 땅은 보호되지 않습니다.

## 시작 왕국

새 월드를 만들기 전에 `config/colonydynasty-common.toml`에서 `start.kingdom`을 `true`로 두면 Colony Dynasty가 왕국을 만들고 지킵니다. 이 모드는 그 범위를 그대로 따르므로 따로 땅을 지정하지 않아도 됩니다. `start.protection`을 끄면 이 모드의 보호도 함께 꺼집니다. Open Parties and Claims의 서버 땅으로 덮으면 문과 작업대까지 막히니 덮지 마세요.

Colony Dynasty 없이 MineColonies 정착지를 왕국으로 쓰려면, 운영자가 정착지를 세우고 `/oclaims server-claim-mode`로 중심을 포함한 전체를 서버 땅으로 지정합니다. 중심이 서버 땅인 정착지는 `kingdomActions`에 적힌 것만 할 수 있습니다.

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

Colony Dynasty와 Not So Small Ships까지 함께 시험하려면 `-PextraMods=jar경로,jar경로`를 붙입니다. `runPlayServer`, `runPlayCaptain`, `runPlayRaider`를 함께 켜면 두 명이 접속한 서버에서 실제 패킷으로 시험합니다. 서버에 `-Pscene=screens`를 붙이면 땅과 파티 화면의 버튼을 시험하며, 이때는 Map Atlases를 함께 넣어야 합니다.

코드는 MIT 라이선스입니다. 연결하는 모드의 코드는 들어 있지 않습니다. 로고(`claims_bridge.png`)는 Open Parties and Claims의 아이콘에 다리를 그려 넣은 것이라 그 모드와 같은 LGPL-3.0-only를 따릅니다(`LICENSE-logo`).
