import math
import random
import sys

W, H = 1920, 1200
rnd = random.Random(int(sys.argv[2]) if len(sys.argv) > 2 else 4417)

fills = []  # γεμάτα σχήματα (σταγόνες, κηλίδες)
strokes = []  # γραμμές: (d, πάχος)

def f(v):
    """Ένα δεκαδικό, χωρίς το .0: μικρότερο αρχείο."""
    s = f"{v:.1f}"
    return s[:-2] if s.endswith(".0") else s

def catmull(points, closed=False):
    """Ομαλή καμπύλη (Catmull-Rom σε Bézier) που περνά από όλα τα σημεία."""
    pts = points[:]
    n = len(pts)
    if n < 2:
        return ""
    d = [f"M{f(pts[0][0])} {f(pts[0][1])}"]
    rng = range(n) if closed else range(n - 1)
    for i in rng:
        p0 = pts[(i - 1) % n] if closed else pts[max(i - 1, 0)]
        p1 = pts[i % n]
        p2 = pts[(i + 1) % n] if closed else pts[i + 1]
        p3 = pts[(i + 2) % n] if closed else pts[min(i + 2, n - 1)]
        c1 = (p1[0] + (p2[0] - p0[0]) / 6, p1[1] + (p2[1] - p0[1]) / 6)
        c2 = (p2[0] - (p3[0] - p1[0]) / 6, p2[1] - (p3[1] - p1[1]) / 6)
        d.append(f"C{f(c1[0])} {f(c1[1])} {f(c2[0])} {f(c2[1])} {f(p2[0])} {f(p2[1])}")
    if closed:
        d.append("Z")
    return "".join(d)

def walk(x, y, steps, step_len, turn):

    a = rnd.uniform(0, 2 * math.pi)
    pts = [(x, y)]
    for _ in range(steps):
        a += rnd.gauss(0, turn)
        if rnd.random() < 0.08:
            a += rnd.uniform(-1.6, 1.6)
        length = step_len * rnd.uniform(0.6, 1.4)
        x += math.cos(a) * length
        y += math.sin(a) * length
        # η πεταμένη μπογιά τρέμει: μικρή πλάγια απόκλιση σε κάθε σημείο
        pts.append((x + rnd.gauss(0, step_len * 0.08), y + rnd.gauss(0, step_len * 0.08)))
    return pts

def dot(x, y, r):
    """Μια σταγόνα· όσες πέφτουν έξω από τον καμβά παραλείπονται."""
    if -10 < x < W + 10 and -10 < y < H + 10:
        fills.append(f'<circle cx="{round(x)}" cy="{round(y)}" r="{f(r * 1.35)}"/>')

def blob(x, y, r):
    """Μια ακανόνιστη κηλίδα."""
    n = rnd.randint(14, 20)
    pts = []
    for i in range(n):
        a = 2 * math.pi * i / n
        rr = r * 1.25 * rnd.uniform(0.82, 1.18)
        pts.append((x + math.cos(a) * rr, y + math.sin(a) * rr))
    fills.append(f'<path d="{catmull(pts, closed=True)}"/>')

def drip(x, y, width):
    """Μπογιά που τρέχει προς τα κάτω και τελειώνει σε σταγόνα."""
    length = rnd.uniform(18, 120)
    pts = [(x, y)]
    cx, cy = x, y
    for _ in range(4):
        cy += length / 4
        cx += rnd.gauss(0, 1.5)
        pts.append((cx, cy))
    strokes.append((catmull(pts[:3]), width))
    strokes.append((catmull(pts[2:]), max(width * 0.55, 0.8)))
    dot(cx, cy + width * 0.4, width * rnd.uniform(0.7, 1.1))

def speckle_near(pts, prob, sigma):
    """Ψιχάλες γύρω από μια γραμμή."""
    for x, y in pts:
        if rnd.random() < prob:
            for _ in range(rnd.randint(1, 3)):
                dot(x + rnd.gauss(0, sigma), y + rnd.gauss(0, sigma), 0.5 + rnd.random() ** 2.5 * 2.6)

def line(width_range, steps_range, step_len, turn, chunk=4):
    """Μια γραμμή μπογιάς, σε κομμάτια με διαφορετικό πάχος."""
    x = rnd.uniform(-80, W + 80)
    # λίγο πυκνότερα επάνω, όπως σε τοίχο που βάφτηκε από ψηλά
    y = H * (rnd.random() ** 1.25) - 40
    pts = walk(x, y, rnd.randint(*steps_range), step_len, turn)
    base = rnd.uniform(*width_range)
    i = 0
    while i < len(pts) - 1:
        part = pts[i:i + chunk + 1]
        strokes.append((catmull(part), base * rnd.uniform(0.35, 1.5)))
        i += chunk
    return pts, base

# λεπτές κλωστές, συχνά σε χαλαρές δέσμες (σαν ιστός)
for _ in range(24):
    pts, _ = line((0.5, 1.1), (20, 50), 26, 0.3, chunk=5)
    for _ in range(rnd.choice([0, 0, 1, 1, 2])):
        spread = rnd.uniform(0.15, 0.6)
        copy = [(x + rnd.gauss(0, 1.2) + i * spread, y + rnd.gauss(0, 1.2) - i * spread * 0.7) for i, (x, y) in enumerate(pts)]
        start = rnd.randint(0, len(copy) // 3)
        strokes.append((catmull(copy[start:start + rnd.randint(6, 20)]), rnd.uniform(0.4, 0.8)))
    speckle_near(pts, 0.3, 9)

# μεσαίες γραμμές
for _ in range(15):
    pts, w = line((1.3, 3.2), (14, 34), 28, 0.4, chunk=2)
    speckle_near(pts, 0.5, 11)
    for x, y in pts:
        if rnd.random() < 0.07:
            drip(x, y, w * 0.9)

# χοντρές γραμμές, με κηλίδες όπου μαζεύτηκε η μπογιά
for _ in range(5):
    pts, w = line((3.5, 7.0), (8, 18), 26, 0.45, chunk=2)
    speckle_near(pts, 0.6, 18)
    for x, y in pts:
        if rnd.random() < 0.22:
            blob(x, y, w * rnd.uniform(0.9, 1.5))
        if rnd.random() < 0.18:
            drip(x, y, w * 0.6)

# εκρήξεις: κηλίδα με σταγόνες και ακτίνες γύρω της
for _ in range(6):
    cx, cy = rnd.uniform(0, W), H * (rnd.random() ** 1.2)
    r = rnd.uniform(5, 15)
    blob(cx, cy, r)
    for _ in range(rnd.randint(18, 40)):
        a = rnd.uniform(0, 2 * math.pi)
        dist = r * rnd.uniform(1.4, 6.5)
        dot(cx + math.cos(a) * dist, cy + math.sin(a) * dist, max(0.6, r * 0.35 * (1.6 - dist / (r * 6.5))))
    for _ in range(rnd.randint(5, 11)):
        a = rnd.uniform(0, 2 * math.pi)
        l1, l2 = r * rnd.uniform(0.8, 1.2), r * rnd.uniform(2.5, 5.5)
        strokes.append((f"M{f(cx + math.cos(a) * l1)} {f(cy + math.sin(a) * l1)}L{f(cx + math.cos(a) * l2)} {f(cy + math.sin(a) * l2)}", rnd.uniform(0.6, 1.8)))
    if rnd.random() < 0.6:
        drip(cx, cy + r * 0.6, r * 0.35)

# μεμονωμένες κηλίδες και σταγόνες
for _ in range(15):
    x, y = rnd.uniform(0, W), H * (rnd.random() ** 1.2)
    r = rnd.uniform(2.5, 11)
    blob(x, y, r)
    if rnd.random() < 0.35:
        drip(x, y + r * 0.5, r * 0.45)

# σύντομες πινελιές: βαρύ κεφάλι που λεπταίνει
for _ in range(16):
    x, y = rnd.uniform(0, W), H * (rnd.random() ** 1.2)
    pts = walk(x, y, rnd.randint(3, 6), rnd.uniform(10, 22), 0.25)
    w = rnd.uniform(2.5, 6)
    for i in range(len(pts) - 1):
        strokes.append((catmull(pts[i:i + 2]), max(w * (1 - i / len(pts)), 0.6)))
    speckle_near(pts, 0.6, 7)

# ψιλή ψιχάλα σε όλο τον τοίχο
for _ in range(280):
    dot(rnd.uniform(0, W), H * (rnd.random() ** 1.15), rnd.uniform(0.5, 1.8))

stroke_paths = "".join(f'<path d="{d}" stroke-width="{f(w * 1.7)}"/>' for d, w in strokes)
svg = (
    f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">'
    f'<g fill="#000">{"".join(fills)}</g>'
    f'<g fill="none" stroke="#000" stroke-linecap="round" stroke-linejoin="round">{stroke_paths}</g>'
    "</svg>\n"
)
with open(sys.argv[1], "w", encoding="utf-8") as out:
    out.write(svg)
print(len(svg), "bytes,", len(fills), "fills,", len(strokes), "strokes")
