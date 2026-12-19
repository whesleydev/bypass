from PIL import Image, ImageDraw
import math

S = 2048                      # 4x supersample of 512
def grad(size, top, bottom):
    w, h = size
    g = Image.new("RGB", (1, h))
    px = g.load()
    for y in range(h):
        t = y / max(1, h - 1)
        px[0, y] = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
    return g.resize((w, h), Image.BILINEAR)

def rounded_mask(size, radius):
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size[0] - 1, size[1] - 1], radius=radius, fill=255)
    return m

def circle_mask(size):
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).ellipse([0, 0, size[0] - 1, size[1] - 1], fill=255)
    return m

def diagonal_gradient(size, c1, c2):
    g = Image.new("RGB", size)
    px = g.load()
    w, h = size
    for y in range(h):
        for x in range(0, w, 1):
            t = (x / w + (1 - y / h)) / 2
            px[x, y] = tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(3))
    return g

def build(shape):
    canvas = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    mask = circle_mask((S, S)) if shape == "round" else rounded_mask((S, S), int(S * 0.225))
    bg = grad((S, S), (18, 21, 26), (7, 8, 10)).convert("RGBA")
    canvas.paste(bg, (0, 0), mask)

    d = ImageDraw.Draw(canvas)
    bar_w = int(S * 0.075)
    bar_h = int(S * 0.49)
    top = int(S * 0.255)
    inset = int(S * 0.155)
    white = (240, 244, 248, 255)
    d.rounded_rectangle([inset, top, inset + bar_w, top + bar_h], radius=bar_w // 2, fill=white)
    d.rounded_rectangle([S - inset - bar_w, top, S - inset, top + bar_h], radius=bar_w // 2, fill=white)

    arrow = Image.new("L", (S, S), 0)
    ad = ImageDraw.Draw(arrow)
    x1, y1 = int(S * 0.295), int(S * 0.705)
    x2, y2 = int(S * 0.705), int(S * 0.325)
    hw = int(S * 0.031)
    hl = int(S * 0.105)
    dx, dy = x2 - x1, y2 - y1
    ln = math.hypot(dx, dy)
    ux, uy = dx / ln, dy / ln
    nx, ny = -uy, ux
    bx, by = x2 - ux * hl, y2 - uy * hl
    pts = [
        (x1 + nx * hw, y1 + ny * hw),
        (bx + nx * hw, by + ny * hw),
        (bx + nx * hw * 2.3, by + ny * hw * 2.3),
        (x2, y2),
        (bx - nx * hw * 2.3, by - ny * hw * 2.3),
        (bx - nx * hw, by - ny * hw),
        (x1 - nx * hw, y1 - ny * hw),
    ]
    ad.polygon(pts, fill=255)
    r = hw
    ad.ellipse([x1 - r, y1 - r, x1 + r, y1 + r], fill=255)

    tint = diagonal_gradient((S, S), (56, 189, 248), (99, 102, 241)).convert("RGBA")
    tint.putalpha(arrow)
    canvas.alpha_composite(tint)
    return canvas

for shape, name in (("square", "logo-clean.png"), ("round", "logo-clean-round.png")):
    img = build(shape)
    img.resize((512, 512), Image.LANCZOS).save("art/" + name)
    print("ok", name)
