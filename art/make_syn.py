from PIL import Image, ImageDraw

S = 4
W, H = 620, 220
img = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

W_ = (255, 255, 255, 255)
T = 34

def stroke(points, width=T, color=W_):
    d.line([(x * S, y * S) for x, y in points], fill=color, width=width * S, joint="curve")

# S
stroke([(146, 58), (44, 58), (44, 97), (124, 97), (124, 143), (22, 143)])
# Y
stroke([(198, 58), (272, 112)])
stroke([(346, 58), (272, 112)])
stroke([(272, 100), (272, 152)])
# N
stroke([(394, 150), (394, 58), (516, 150), (516, 58)])

img = img.resize((W, H), Image.LANCZOS)
img.save("art/syn-mark.png")
print("ok")
