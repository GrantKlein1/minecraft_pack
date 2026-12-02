"""Shared helpers for the pipeline tools (Pillow only)."""
from __future__ import annotations

import os
import random


def parse_hex(s: str):
    s = str(s).strip().lstrip("#")
    if len(s) == 3:
        s = "".join(c * 2 for c in s)
    return int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16)


def to_hex(c):
    return "#{:02X}{:02X}{:02X}".format(*c[:3])


def shade(c, f):
    """f>1 lighter, f<1 darker; keeps hue roughly."""
    if f >= 1:
        return tuple(min(255, int(v + (255 - v) * (f - 1))) for v in c[:3])
    return tuple(max(0, int(v * f)) for v in c[:3])


def ramp(base, steps=4):
    """dark .. light ramp from one base colour (index 1 == base)."""
    b = parse_hex(base) if isinstance(base, str) else tuple(base)
    return [shade(b, 0.62), b, shade(b, 1.18), shade(b, 1.38)][:steps]


def pixels(im):
    f = getattr(im, "get_flattened_data", None)
    return list(f()) if f else list(im.getdata())


def rng_for(*keys):
    return random.Random("|".join(str(k) for k in keys))


def ensure_dir(path):
    d = os.path.dirname(os.path.abspath(path))
    os.makedirs(d, exist_ok=True)


def load_yaml(path):
    try:
        import yaml
    except ImportError as e:  # pragma: no cover
        raise SystemExit("PyYAML missing: pip install pyyaml") from e
    with open(path, encoding="utf-8") as f:
        return yaml.safe_load(f)
