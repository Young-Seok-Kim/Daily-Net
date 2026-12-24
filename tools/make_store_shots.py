"""
플레이 스토어 스크린샷·그래픽 이미지를 합성한다. (2026-12-24 v1.23.0 디자인)

입력
  tools/store-screens/NN-<이름>.png   앱 화면. 지어낸 기록만 쓴다. 개인 기록이 든 폰 캡처는 넣지 않는다
  tools/store-screens/captions.txt    한 줄에 "NN|배경|제목 첫 줄|제목 둘째 줄". 배경은 mint / ink / coral / pale
  store-listing/ko-KR/icon.png        그래픽 이미지에 쓰는 앱 아이콘
출력
  store-listing/ko-KR/screenshots/NN.png          1080×1920 (휴대전화)
  store-listing/ko-KR/screenshots-tablet/NN.png   1200×1920 (7·10인치 칸에 같은 파일)
  store-listing/ko-KR/feature-graphic.png         1024×500  (그래픽 이미지)

화면 뽑기 (디버그 빌드의 StoreShotActivity 가 실제 화면 부품에 지어낸 기록을 넣어 그린다)
  adb shell am start -S -n com.youngs.dailynet/.ui.view.StoreShotActivity -e shot home   (home/report/month/over)
  adb exec-out screencap -p > tools/store-screens/01-home.png

사용: python tools/make_store_shots.py      (저장소 루트에서. Pillow 필요)
      폰트는 tools/fonts/Pretendard-*.otf 를 찾고, 없으면 DN_FONT_DIR 환경변수를 본다.
      (Pretendard 는 저장소에 넣지 않는다)

규칙
- 배경은 단색 면. 민트는 더 쓴 날, 코랄은 더 먹은 날이라는 앱의 뜻을 그대로 따른다
- 제목은 두 줄, 왼쪽 정렬. 폰 화면은 잘리지 않고 통째로 보인다
- Play 규격: 2~8장, 16:9~9:16, 각 변 320~3840px
"""
import os
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
SCREENS = ROOT / "tools/store-screens"
LISTING = ROOT / "store-listing/ko-KR"

INK, MINT, CORAL, PALE, WHITE = "#06303F", "#5FE1B0", "#FF8A6B", "#E4F0EB", "#FFFFFF"
# 배경: (면, 글자, 폰 테두리)
THEMES = {
    "mint": (MINT, INK, INK),
    "coral": (CORAL, INK, INK),
    "pale": (PALE, INK, INK),
    "ink": (INK, WHITE, "#245C6C"),
}


def font(size: int, weight: str) -> ImageFont.FreeTypeFont:
    folder = Path(os.environ.get("DN_FONT_DIR") or ROOT / "tools/fonts")
    path = folder / f"Pretendard-{weight}.otf"
    if not path.exists():
        raise SystemExit(f"{path} 가 없다. Pretendard OTF 를 tools/fonts/ 에 두거나 DN_FONT_DIR 로 폴더를 지정한다.")
    return ImageFont.truetype(str(path), size)


def rounded(size, radius) -> Image.Image:
    k = 4
    m = Image.new("L", (size[0] * k, size[1] * k), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size[0] * k - 1, size[1] * k - 1], radius * k, fill=255)
    return m.resize(size, Image.LANCZOS)


def slide(theme: str, lines: list, screen: Path, size) -> Image.Image:
    w, h = size
    field, ink, body = THEMES[theme]
    im = Image.new("RGB", size, field)
    d = ImageDraw.Draw(im)

    ph = 1400
    scr = Image.open(screen).convert("RGB")
    pw = round(scr.width * ph / scr.height)
    x, y = (w - pw) // 2, 440
    # 제목 왼쪽 끝을 폰 왼쪽 끝보다 바깥에 두되 좌우 여백은 같게
    left = 90 if w == 1080 else 130
    for i, line in enumerate(lines):
        d.text((left, 150 + i * 108), line, font=font(88, "ExtraBold"), fill=ink, anchor="lm")

    b = 12
    im.paste(Image.new("RGB", (pw + b * 2, ph + b * 2), body), (x - b, y - b), rounded((pw + b * 2, ph + b * 2), 66))
    im.paste(scr.resize((pw, ph), Image.LANCZOS), (x, y), rounded((pw, ph), 54))
    return im


def feature_graphic() -> Image.Image:
    im = Image.new("RGB", (1024, 500), MINT)
    d = ImageDraw.Draw(im)
    icon = Image.open(LISTING / "icon.png").convert("RGB").resize((76, 76), Image.LANCZOS)
    im.paste(icon, (56, 56), rounded((76, 76), 20))
    d.text((150, 95), "데일리넷", font=font(38, "ExtraBold"), fill=INK, anchor="lm")
    for i, line in enumerate(["먹은 것과", "쓴 것을", "저울로"]):
        d.text((56, 212 + i * 76), line, font=font(66, "ExtraBold"), fill=INK, anchor="lm")
    d.text((58, 440), "사진 한 장으로 AI 칼로리 계산", font=font(24, "SemiBold"), fill=INK, anchor="lm")

    # 홈 화면의 저울을 그대로 오려 바닥에 앉힌다. 결과 면과 배경이 같은 민트라 이음새가 없다
    home = Image.open(SCREENS / "01-home.png").convert("RGB")
    mint = tuple(int(MINT[i:i + 2], 16) for i in (1, 3, 5))
    px = home.load()
    bottom = next(v for v in range(home.height // 3, home.height) if px[4, v] != mint)
    saw_h = round(home.width * 214 / 344)
    saw = home.crop((0, bottom - saw_h, home.width, bottom))
    sw = 640
    saw = saw.resize((sw, round(saw.height * sw / saw.width)), Image.LANCZOS)
    im.paste(saw, (1024 - sw + 6, 500 - saw.height))
    return im


def main() -> None:
    feature_graphic().save(LISTING / "feature-graphic.png", optimize=True)
    rows = [l.split("|") for l in (SCREENS / "captions.txt").read_text(encoding="utf-8").splitlines()
            if l.strip() and not l.startswith("#")]
    made = []
    for num, theme, *lines in rows:
        src = next(SCREENS.glob(f"{num}-*.png"), None)
        if src is None:
            raise SystemExit(f"{num}-*.png 화면이 없다")
        made.append((num, slide(theme, lines, src, (1080, 1920)), slide(theme, lines, src, (1200, 1920))))
    # 전부 만든 뒤에 바꿔 넣는다. 중간에 실패해도 기존 이미지가 남는다
    for folder, k in (("screenshots", 1), ("screenshots-tablet", 2)):
        out = LISTING / folder
        out.mkdir(parents=True, exist_ok=True)
        for p in out.glob("*.png"):
            p.unlink()
        for row in made:
            row[k].save(out / f"{row[0]}.png", optimize=True)
    print(f"{len(made)}장 + feature-graphic.png")


if __name__ == "__main__":
    main()
