# 부드러운 캐주얼 일러스트 — 제미나이 프롬프트

픽셀아트 대신 **깔끔한 캐주얼 일러스트**로 바꾸기 위한 프롬프트입니다. 1~2번(서울 배경, 내 차 SUV)은 시험판으로 이미 넣었고, 3번부터가 나머지 그림입니다.
프롬프트 본문은 영어(생성 품질이 더 안정적), 설명은 한국어입니다.

## 받은 그림 넣는 법 (모든 그림 공통)

1. 받은 파일을 **아래 표의 파일 이름 그대로** `design/smooth-art/originals/`에 넣습니다(.png/.webp/.jpg 모두 됨).
2. 알려 주시면 제가 `node design/smooth-art/make-smooth.cjs`로 배경 지우기·자르기·크기 맞추기·워터마크 지우기를 하고 게임에 넣습니다.
3. 스타일을 맞추려면 **이미 넣은 새 그림을 참고 이미지로 첨부**하세요: 배경은 `design/smooth-art/originals/seoul.png`, 차·장애물은 `design/smooth-art/originals/car_rear_1.png`.

| 파일 이름 | 그림 | 비율 |
|---|---|---|
| `seoul` | 서울 배경 (완료) | 16:9 |
| `tokyo` / `newyork` / `paris` | 도시 배경 | 16:9 |
| `car_rear_1` | 내 차 SUV (완료) | 1:1 |
| `car_rear_2` / `car_rear_3` / `car_rear_4` | 내 차 스포츠카 / 세단 / 승합차 | 1:1 |
| `traffic_rear_sedan` / `traffic_rear_suv` / `traffic_rear_bus` / `traffic_rear_truck` | 장애물 차량 4종 (새 디자인) | 1:1 |
| `hw_cone` / `hw_barrier` | 라바콘 / 바리케이드 | 1:1 |
| `home_portrait` | 타이틀 화면 | 9:16 |

## 미리 보기

웹에서 `?art=smooth`를 붙이면 새 스타일로 봅니다. 도로는 이미 부드럽게 그려지고, 그림은 `web/assets/smooth/`에 같은 파일 이름이 있으면 그것을, 없으면 기존 픽셀아트를 씁니다.
- 로컬: `http://localhost:8123/?art=smooth`
- 기존 스타일과 비교: 주소에서 `?art=smooth`만 빼면 됩니다.

## 1. 도시 배경 — 서울 (노을)

게임에서 쓰는 방식은 기존 배경과 같습니다(`design/city-backdrops/gemini-prompts.md`의 0번 표). 구도 조건은 그대로 두고 **스타일만** 바꿨습니다.

1. 제미나이 **이미지 생성**에서 아래 블록 전체를 한 번에 입력합니다.
2. 비율은 **16:9(가장 넓은 것)**, 해상도는 가장 높게.
3. 받은 파일을 `design/smooth-art/originals/seoul.png`(또는 .webp)로 넣어 주세요. 3:1로 자르기, 좌우 이음, 아래 띠 색 맞추기는 제가 합니다.

```text
Create a wide horizontal panorama, aspect ratio 16:9 (the widest available), highest resolution.

STYLE: clean, friendly casual mobile-game illustration — smooth vector-like shapes with soft anti-aliased edges, gentle gradients, rounded silhouettes, and a soft flat-shaded look (think modern casual racing or runner games). NOT pixel art: no visible pixels, no dithering, no 1-pixel outlines. No heavy black outlines; at most thin, slightly darker same-hue edges. A straight-on, side-view skyline seen from far away at ground level, exactly at the horizon line. Simplified, tidy buildings with few details. Muted, slightly desaturated buildings with soft atmospheric haze toward the horizon (farther layers lighter and closer to the horizon color), so bright foreground game sprites stand out against it.

COMPOSITION (very important):
- Seamless horizontal tiling: the far-left edge must continue naturally into the far-right edge (same skyline height, same sky colors, no landmark cut in half at the borders).
- Put ALL buildings and landmarks in the LOWER 55% of the image. The UPPER 45% is open sky only: a smooth gradient with a few soft rounded clouds.
- Around 25%-50% of the width keep the skyline LOW and SIMPLE (low buildings, trees, an open avenue gap) — a road will visually run into the city here.
- Hero landmark at about 15%-30% of the width; one or two secondary landmarks at about 55%-70%; the rest is a rhythm of small and medium buildings. Do not repeat the same landmark twice.
- The BOTTOM 8% of the image is a plain, uninterrupted, perfectly flat horizontal strip of a single solid ground color (given below). Nothing crosses it.
- Nothing in the foreground: no road, no cars, no people, no animals, no lamp posts, no fences in front of the skyline.

CITY: Seoul, South Korea, at sunset.
SKY: warm dusk gradient from soft violet at the top, through pink and coral, to a soft salmon-orange at the horizon (horizon color about #D58E86). A few rounded peach-pink clouds lit from below.
GROUND STRIP (bottom 8%): flat green #5DB86A.
HERO (15%-30% width): Namsan hill with N Seoul Tower — a soft rounded purple-green hill with the slim tower and its round observation deck on top.
SECONDARY (55%-70% width): Lotte World Tower — a very tall, slender, gently tapering glass tower — beside a few mid-rise office blocks; far right edge: the tiered roof of a traditional gate (Sungnyemun style) with upswept eaves.
FILL: simple Korean apartment blocks with soft window grids, low hanok houses with gray curved tiled roofs in the low middle section (25%-50% width), a few round-canopy trees. A few warm-lit windows. Colors: dusty lavender, plum and warm gray buildings.

DO NOT INCLUDE: pixel art, any readable text, logos, signage letters, watermarks, UI, borders, frames, people, vehicles, lens flare, photo-realism, heavy outlines.
```

## 2. 내 차 — SUV (뒷모습)

게임에서는 차를 **정확히 뒤에서** 본 모습만 씁니다. 배경은 제가 지우기 쉽도록 단색으로 받습니다.

1. 아래 블록을 입력합니다. 참고 이미지로 지금 차(`web/assets/rear/car_rear_1.png`)를 첨부하면 모양(빨간 SUV, 지붕 짐, 뒤쪽 스페어타이어)을 맞추기 좋습니다.
2. 비율은 **1:1**, 해상도는 가장 높게.
3. 받은 파일을 `design/smooth-art/originals/car_rear_1.png`로 넣어 주세요. 배경 지우기, 여백 자르기, 크기 맞추기는 제가 합니다.

```text
A single game sprite, aspect ratio 1:1, highest resolution.

SUBJECT: a cute, chunky red SUV seen EXACTLY from directly behind at road level (pure rear view, perfectly symmetric, no perspective to either side, camera at the height of the rear window). Roof rack with a couple of luggage bags, a spare tire mounted on the tailgate, two red tail lights, a simple license plate with NO text, dark rounded tires visible at the bottom.

STYLE: clean, friendly casual mobile-game illustration — smooth vector-like shapes, soft anti-aliased edges, gentle gradients and soft highlights, slightly rounded toy-like proportions. NOT pixel art: no visible pixels, no dithering. Thin darker same-hue edges at most, no thick black outlines.

FRAMING: the whole car centered, filling about 80% of the width, nothing cropped, a little empty margin on all sides. A soft contact shadow is NOT needed (the game draws its own).

BACKGROUND: a perfectly flat, uniform pure white (#FFFFFF) background with nothing else — no floor, no shadow, no gradient, no scenery.

DO NOT INCLUDE: text, logos, watermarks, people, other vehicles, road, scenery, side view, three-quarter view.
```

---

## 3. 도시 배경 — 도쿄·뉴욕·파리

서울과 똑같이, **공통 블록** 뒤에 **도시 블록** 하나를 이어 붙여 한 번에 입력합니다. 16:9, 가장 높은 해상도.
아래 땅 색(GROUND STRIP)은 게임의 새 잔디색과 맞춘 값이라 바꾸지 마세요.

### 공통 블록 (세 도시 모두 맨 앞)

```text
Create a wide horizontal panorama, aspect ratio 16:9 (the widest available), highest resolution.

STYLE: clean, friendly casual mobile-game illustration — smooth vector-like shapes with soft anti-aliased edges, gentle gradients, rounded silhouettes, and a soft flat-shaded look (think modern casual racing or runner games). NOT pixel art: no visible pixels, no dithering, no 1-pixel outlines. No heavy black outlines; at most thin, slightly darker same-hue edges. A straight-on, side-view skyline seen from far away at ground level, exactly at the horizon line. Simplified, tidy buildings with few details. Muted, slightly desaturated buildings with soft atmospheric haze toward the horizon (farther layers lighter and closer to the horizon color), so bright foreground game sprites stand out against it. Match the style of the attached Seoul reference image.

COMPOSITION (very important):
- Seamless horizontal tiling: the far-left edge must continue naturally into the far-right edge (same skyline height, same sky colors, no landmark cut in half at the borders).
- Put ALL buildings and landmarks in the LOWER 55% of the image. The UPPER 45% is open sky only: a smooth gradient with a few soft rounded clouds, none touching the top edge.
- Around 25%-50% of the width keep the skyline LOW and SIMPLE (low buildings, trees, an open avenue gap) — a road will visually run into the city here.
- Hero landmark at about 15%-30% of the width; one or two secondary landmarks at about 55%-70%; the rest is a rhythm of small and medium buildings. Do not repeat the same landmark twice.
- The BOTTOM 8% of the image is a plain, uninterrupted, perfectly flat horizontal strip of a single solid ground color (given below). Nothing crosses it.
- Nothing in the foreground: no road, no cars, no people, no animals, no lamp posts, no fences in front of the skyline.

DO NOT INCLUDE: pixel art, any readable text, logos, signage letters, watermarks, UI, borders, frames, people, vehicles, lens flare, photo-realism, heavy outlines.
```

### 도쿄 — 맑은 오후 (파일 이름 `tokyo`)

```text
CITY: Tokyo, Japan, clear late afternoon.
SKY: calm light-blue gradient, deeper blue at the top fading to pale blue-white at the horizon (horizon color about #A3B8DA). A few soft rounded white clouds.
GROUND STRIP (bottom 8%): flat green #73B88D.
HERO (15%-30% width): Tokyo Tower — a friendly red-orange and white lattice tower with two observation decks, lattice simplified into clean shapes.
SECONDARY (55%-70% width): Tokyo Skytree (tall slim silver tower) and a cluster of rounded modern glass towers, one with a pointed top and one curved cocoon-shaped tower; snow-capped Mount Fuji far away as a pale lavender rounded triangle low between buildings (very faint, behind everything).
FILL: medium-height city blocks with flat rooftops and small water tanks, a small pagoda-style roof and a few round sakura trees with pale pink blossoms in the low middle section (25%-50% width). Colors: cool grays, blue-whites, soft teal glass, small red accents.
```

### 뉴욕 — 맑은 낮 (파일 이름 `newyork`)

```text
CITY: New York City, USA, clear sunny day.
SKY: bright blue gradient, deeper at the top to a light cyan-blue at the horizon (horizon color about #9DCBE6). A few soft rounded white clouds.
GROUND STRIP (bottom 8%): flat green #71BE91.
HERO (15%-30% width): the Empire State Building (stepped Art Deco tower with a tall spire) with the Chrysler Building (silver sunburst crown) just behind it, slightly smaller, both simplified into clean rounded shapes.
SECONDARY (55%-70% width): One World Trade Center (tall tapered glass tower with spire) and a few glass skyscrapers; at the far right edge the stone towers and cables of the Brooklyn Bridge, low and simple.
FILL: brownstone row houses and mid-rise brick buildings with round rooftop water towers in the low middle section (25%-50% width), a few round trees. Colors: warm tan, soft brick red, steel blue glass, cream stone — slightly muted.
```

### 파리 — 밤 (파일 이름 `paris`)

```text
CITY: Paris, France, at night.
SKY: deep night gradient from dark navy at the top to blue-teal at the horizon (horizon color about #2B556B), a few small soft stars in the upper half, a thin crescent moon, very few soft dark clouds.
GROUND STRIP (bottom 8%): flat deep green #4E996A.
HERO (15%-30% width): the Eiffel Tower lit warm gold, lattice simplified into clean shapes, with a faint soft glow.
SECONDARY (55%-70% width): the Arc de Triomphe (cream stone, softly lit from below) and the twin towers of Notre-Dame at the far right edge, low and simple.
FILL: cream stone Haussmann apartment buildings with gray mansard roofs and chimneys; many small warm-yellow lit windows; a low row of round street trees with a soft warm street glow in the low middle section (25%-50% width). Colors: navy, slate blue, cream, warm yellow lights — muted, not neon.
```

## 4. 내 차 3대 — 스포츠카·세단·승합차

SUV와 같은 방식입니다. 1:1, 흰 배경. 참고 이미지로 `design/smooth-art/originals/car_rear_1.png`(새 SUV)를 첨부하면 선 굵기와 질감이 맞습니다.
**공통 블록** 뒤에 **차 블록** 하나를 이어 붙입니다.

### 공통 블록 (차·장애물 모두 맨 앞)

```text
A single game sprite, aspect ratio 1:1, highest resolution.

VIEW: seen EXACTLY from directly behind at road level — a pure rear view, perfectly symmetric, no perspective to either side, camera at the height of the rear window. Tires visible at the bottom, sitting on an invisible flat ground line.

STYLE: clean, friendly casual mobile-game illustration matching the attached reference — smooth vector-like shapes, soft anti-aliased edges, gentle gradients and soft highlights, slightly rounded toy-like proportions, thin dark same-hue outline. NOT pixel art: no visible pixels, no dithering.

FRAMING: the whole subject centered, filling about 80% of the width, nothing cropped, a little empty margin on all sides. No shadow on the ground (the game draws its own).

BACKGROUND: a perfectly flat, uniform pure white (#FFFFFF) background with nothing else — no floor, no shadow, no gradient, no scenery.

DO NOT INCLUDE: text or numbers (license plates are blank), logos, brand badges, watermarks, clearly visible people, other vehicles, road, scenery, side view, three-quarter view.
```

### 스포츠카 (파일 이름 `car_rear_2`)

```text
SUBJECT: a low, wide sporty coupe in deep blue with two white racing stripes running over the roof and the trunk, a small rear spoiler, wide slim red tail lights, twin round exhaust tips, wide low tires.
```

### 세단 (파일 이름 `car_rear_3`)

```text
SUBJECT: a cheerful retro-style compact sedan in warm mustard yellow, rounded trunk, round red tail lights, a shiny chrome bumper, a driver's head visible through the rear window only as a soft dark silhouette.
```

### 승합차 (파일 이름 `car_rear_4`)

```text
SUBJECT: a tall, boxy, friendly minivan in white with an orange and blue stripe across the back, a big rear window, a roof rail, tall narrow red tail lights.
```

## 5. 장애물 차량 4종 — 새 디자인

지금의 차들을 다시 그리는 대신 **새로 디자인한** 차들입니다. 내 차(빨강·파랑·노랑·흰색)와 헷갈리지 않게 색을 겹치지 않게 골랐고, 크기 차이가 한눈에 보이도록 실루엣을 다르게 했습니다.
게임은 종류별로 화면 폭과 충돌 폭을 따로 정하니, **종류(세단·SUV·버스·트럭)와 크기 순서만** 지켜 주시면 됩니다.
위 **공통 블록** 뒤에 아래 블록 하나를 이어 붙입니다.

### 세단 (파일 이름 `traffic_rear_sedan`)

```text
SUBJECT: a smooth modern hatchback-sedan in mint green, rounded roof, a full-width light bar connecting the two tail lights, a small roof antenna. Friendly and compact.
```

### SUV (파일 이름 `traffic_rear_suv`)

```text
SUBJECT: a rounded family crossover SUV in soft lavender purple with a black roof, roof rails, vertical tail lights, a small rear wiper, slightly taller than a sedan.
```

### 버스 (파일 이름 `traffic_rear_bus`)

```text
SUBJECT: a big friendly city bus in teal and cream (teal lower half, cream upper half), a large dark rear window with a simple route display panel showing NO text, two rows of round tail lights, an engine grille at the bottom. Clearly wider and taller than a car.
```

### 트럭 (파일 이름 `traffic_rear_truck`)

```text
SUBJECT: a chunky delivery box truck with a tall plain orange cargo box (no text, no logo), a roll-up rear door with horizontal ribs, a yellow-and-black striped bumper guard, small tail lights at the bottom corners. The tallest vehicle, taller than the bus.
```

## 6. 라바콘·바리케이드

같은 **공통 블록**을 쓰고(정면에서 본 모습), 아래 블록 하나를 이어 붙입니다.

### 라바콘 (파일 이름 `hw_cone`)

```text
SUBJECT: a single traffic cone seen from the front: bright orange with two white reflective bands, a square dark base, a small round amber warning light on top. Tall and narrow, friendly rounded edges.
```

### 바리케이드 (파일 이름 `hw_barrier`)

```text
SUBJECT: a road-work barrier seen from the front: a sturdy yellow plastic block barrier with a white-and-red chevron panel across the middle, a small round amber warning light on top, wider than tall, friendly rounded edges.
```

## 7. 타이틀 화면 (파일 이름 `home_portrait`)

앱을 켜면 처음 나오는 세로 그림입니다. 게임이 위쪽에 "LANE DASH" 글자를, 아래쪽에 PLAY 버튼을 얹으니 그 자리는 비워 둡니다. 참고 이미지로 새 서울 배경과 새 SUV를 함께 첨부하세요.
비율 **9:16**, 가장 높은 해상도. (지금 타이틀 그림의 한글 간판은 새 그림에서는 넣지 않습니다. 영어 화면에서도 어색하지 않게.)

```text
A vertical mobile game title-screen background, aspect ratio 9:16, highest resolution.

STYLE: clean, friendly casual mobile-game illustration matching the attached references — smooth vector-like shapes, soft gradients, rounded silhouettes, thin same-hue outlines. NOT pixel art.

SCENE: looking straight down a wide five-lane highway from just behind a small red SUV (the attached car, seen exactly from behind), the road running straight ahead to the horizon at about 35% from the top. At the horizon, the Seoul skyline at sunset from the attached reference: Namsan hill with N Seoul Tower on the left, Lotte World Tower on the right, low hanok roofs and round trees in between. Warm dusk sky from violet to coral to peach. Green grass on both sides of the road, white edge lines, yellow dashed lane lines, coral-and-cream curbs.

LAYOUT (very important):
- TOP 30%: mostly open sky with soft clouds and the tops of the landmarks — a game logo will be placed here, keep it calm.
- The red SUV is small, centered horizontally, at about 85% from the top.
- Around 70%-80% from the top keep the road plain and uncluttered — a big PLAY button will sit there.
- At most one or two small distant cars far up the road.

DO NOT INCLUDE: any text, letters, logos, UI, buttons, signage with writing, watermarks, people, pixel art.
```
