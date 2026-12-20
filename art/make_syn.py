from PIL import Image, ImageDraw
import math

SS = 4
W, H = 900, 300

import os
if os.path.exists("art/syn-source.png"):
    src = Image.open("art/syn-source.png").convert("RGBA")
    px = src.load()
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = px[x, y]
            lum = max(r, g, b)
            px[x, y] = (255, 255, 255, lum if lum > 24 else 0)
    box = src.getbbox()
    if box:
        src = src.crop(box)
    scale = 300 / src.height
    src = src.resize((int(src.width * scale), 300), Image.LANCZOS)
    src.save("art/syn-mark.png")
    print("ok (fonte original)")
    raise SystemExit

img = Image.new("RGBA", (W * SS, H * SS), (0, 0, 0, 0))
d = ImageDraw.Draw(img)
WHITE = (255, 255, 255, 255)


def unit(a, b):
    dx, dy = b[0] - a[0], b[1] - a[1]
    ln = math.hypot(dx, dy) or 1.0
    return dx / ln, dy / ln


def inter(p, u, q, v):
    det = u[0] * v[1] - u[1] * v[0]
    if abs(det) < 1e-6:
        return p
    t = ((q[0] - p[0]) * v[1] - (q[1] - p[1]) * v[0]) / det
    return p[0] + u[0] * t, p[1] + u[1] * t


def thick(points, t):
    h = t / 2.0
    for a, b in zip(points, points[1:]):
        ux, uy = unit(a, b)
        nx, ny = -uy * h, ux * h
        d.polygon([((a[0] + nx) * SS, (a[1] + ny) * SS),
                   ((b[0] + nx) * SS, (b[1] + ny) * SS),
                   ((b[0] - nx) * SS, (b[1] - ny) * SS),
                   ((a[0] - nx) * SS, (a[1] - ny) * SS)], fill=WHITE)
    for i in range(1, len(points) - 1):
        p = points[i]
        u1 = unit(points[i - 1], p)
        u2 = unit(p, points[i + 1])
        n1 = (-u1[1], u1[0])
        n2 = (-u2[1], u2[0])
        for s in (1, -1):
            a1 = (p[0] + s * n1[0] * h, p[1] + s * n1[1] * h)
            a2 = (p[0] + s * n2[0] * h, p[1] + s * n2[1] * h)
            m = inter(a1, u1, a2, u2)
            d.polygon([(p[0] * SS, p[1] * SS), (a1[0] * SS, a1[1] * SS),
                       (m[0] * SS, m[1] * SS), (a2[0] * SS, a2[1] * SS)], fill=WHITE)


T = 86
TOP, BOT = 40, 260

# S
thick([(262, TOP), (58, TOP), (118, 150), (262, 150), (202, BOT), (40, BOT)], T)
# Y
thick([(300, TOP), (452, 150), (604, TOP)], T)
thick([(452, 140), (452, BOT)], T)
d.polygon([((452 - T / 2) * SS, (BOT - 4) * SS), ((452 + T / 2) * SS, (BOT - 4) * SS),
           (452 * SS, (BOT + 34) * SS)], fill=WHITE)
# N
thick([(655, BOT), (655, TOP), (830, BOT), (830, TOP)], T)

img = img.resize((W, H), Image.LANCZOS)
img.save("art/syn-mark.png")
print("ok")
