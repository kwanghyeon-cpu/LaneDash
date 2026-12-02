# 부드러운 캐주얼 일러스트 — 제미나이 프롬프트 (시험판: 서울 배경 + 내 차 SUV)

픽셀아트 대신 **깔끔한 캐주얼 일러스트**로 바꿔 보기 위한 시험용 프롬프트입니다. 우선 두 장만 받아서 게임에 넣어 보고, 방향이 맞으면 나머지(도시 3곳, 차 3대, 다른 차 4종, 라바콘·바리케이드, 타이틀 화면)도 같은 스타일로 만듭니다.
프롬프트 본문은 영어(생성 품질이 더 안정적), 설명은 한국어입니다.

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

## 3. 다음 단계 (시험판이 마음에 들면)

- 같은 스타일로 도쿄·뉴욕·파리 배경, 차 3대(스포츠카·세단·승합차), 다른 차 4종(세단·SUV·버스·트럭), 라바콘·바리케이드, 타이틀 화면 프롬프트를 만듭니다.
- 앱 렌더러(`HighwayScreen.kt`)에도 같은 부드러운 도로를 옮기고, 스타일 전환을 정식으로 바꿉니다.
- 스토어 설명·스크린샷·카드뉴스의 "레트로 픽셀아트" 문구를 새 스타일에 맞춥니다.
