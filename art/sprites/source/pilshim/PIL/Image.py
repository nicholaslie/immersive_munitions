"""Minimal numpy-only stand-in for the few Pillow calls the sprite source uses, so it runs under Blender's Python
(numpy, no Pillow). build.py puts this folder on sys.path only when real Pillow is missing."""
import builtins, struct, zlib
import numpy as np

NEAREST = 0


class Image:
    def __init__(self, a):
        self.a = np.ascontiguousarray(a, np.uint8)       # H, W, 4 (RGBA)

    @property
    def size(self):
        return self.a.shape[1], self.a.shape[0]

    def getbbox(self):
        ys, xs = np.nonzero(self.a[..., 3])
        if xs.size == 0:
            return None
        return int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1

    def crop(self, box):
        """Like Pillow: areas outside the image come back transparent."""
        x0, y0, x1, y1 = box
        out = np.zeros((y1 - y0, x1 - x0, 4), np.uint8)
        h, w = self.a.shape[:2]
        sx0, sy0, sx1, sy1 = max(x0, 0), max(y0, 0), min(x1, w), min(y1, h)
        if sx1 > sx0 and sy1 > sy0:
            out[sy0 - y0:sy1 - y0, sx0 - x0:sx1 - x0] = self.a[sy0:sy1, sx0:sx1]
        return Image(out)

    def paste(self, im, xy, mask=None):
        x, y = xy
        src = im.a
        h, w = src.shape[:2]
        H, W = self.a.shape[:2]
        dx0, dy0, dx1, dy1 = max(x, 0), max(y, 0), min(x + w, W), min(y + h, H)
        if dx1 <= dx0 or dy1 <= dy0:
            return
        part = src[dy0 - y:dy1 - y, dx0 - x:dx1 - x]
        if mask is None:
            self.a[dy0:dy1, dx0:dx1] = part
        else:   # hard-edged sprites: copy where the mask is opaque
            m = mask.a[dy0 - y:dy1 - y, dx0 - x:dx1 - x, 3] > 0
            self.a[dy0:dy1, dx0:dx1][m] = part[m]

    def resize(self, size, resample=NEAREST):
        w, h = size
        H, W = self.a.shape[:2]
        ys = (np.arange(h) * H // h)
        xs = (np.arange(w) * W // w)
        return Image(self.a[ys][:, xs])

    def save(self, path):
        h, w = self.a.shape[:2]
        raw = b"".join(b"\x00" + self.a[y].tobytes() for y in range(h))

        def chunk(t, d):
            return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)

        with builtins.open(path, "wb") as f:
            f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                    + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def fromarray(a, mode="RGBA"):
    return Image(a)


def new(mode, size, color=(0, 0, 0, 0)):
    w, h = size
    a = np.zeros((h, w, 4), np.uint8)
    a[...] = color if len(color) == 4 else (*color, 255)
    return Image(a)


def open(path):
    raise NotImplementedError("reading PNGs isn't needed by the sprite source")
